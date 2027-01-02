// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.remote

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.example.BuildConfig
import com.example.data.local.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Free-tier Cloudflare R2 image uploader for SiteSabi (10 GB free, zero egress fees).
 *
 * Dual-Storage Routing:
 * - Cloudflare R2 (THIS uploader): Shop/seller/artisan/engineer logos, products, tools, flash deals.
 * - Cloudinary Free (`CloudinaryUploader`): Advert banner images ONLY.
 *
 * Security & Subscription Lock:
 * - No R2 Access Key ID or Secret Access Key is ever stored in the Android APK.
 * - Uploads go through the SiteSabi Cloudflare R2 Worker (`R2_UPLOAD_ENDPOINT`),
 *   which verifies the caller's live Supabase session AND active paid/trial subscription.
 */
object R2MediaUploader {
    private const val MAX_IMAGE_BYTES = 5 * 1024 * 1024 // 5 MB safety cap

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    fun uploadEndpoint(): String = BuildConfig.R2_UPLOAD_ENDPOINT.trim().takeUnless {
        it.isEmpty() || it.startsWith("YOUR_", ignoreCase = true)
    }.orEmpty()

    fun publicBaseUrl(): String = BuildConfig.R2_PUBLIC_BASE_URL.trim().takeUnless {
        it.isEmpty() || it.startsWith("YOUR_", ignoreCase = true)
    }.orEmpty().trimEnd('/')

    fun isConfigured(): Boolean = uploadEndpoint().startsWith("https://", ignoreCase = true) ||
        uploadEndpoint().startsWith("http://", ignoreCase = true)

    fun isValidImageUrl(raw: String?): Boolean {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty()) return false
        return clean.startsWith("https://", ignoreCase = true) || clean.startsWith("http://", ignoreCase = true)
    }

    fun resolveDeliveryUrl(rawUrlOrKey: String?): String {
        val clean = rawUrlOrKey?.trim().orEmpty()
        if (clean.isEmpty()) return ""
        if (clean.startsWith("https://", ignoreCase = true) || clean.startsWith("http://", ignoreCase = true)) {
            return clean
        }
        val base = publicBaseUrl()
        if (base.isEmpty()) return ""
        return "$base/${clean.trimStart('/')}"
    }

    fun sanitizeFolder(folder: String): String {
        val clean = folder.trim().lowercase()
            .removePrefix("sitesabi/")
            .removePrefix("buildahia/")
        return when (clean) {
            "logos", "products", "tools", "flash-deals", "samples", "team", "misc" -> clean
            else -> "misc"
        }
    }

    suspend fun uploadImageUri(
        context: Context,
        uri: Uri,
        folder: String = "misc",
        session: UserSession? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val endpoint = uploadEndpoint()
            if (endpoint.isEmpty()) {
                throw IllegalStateException(
                    "Cloudflare R2 is not configured yet. Set R2_UPLOAD_ENDPOINT and R2_PUBLIC_BASE_URL in Secrets, or paste an HTTPS image URL."
                )
            }
            if (session == null || session.userId.isBlank() || session.sessionToken.isBlank()) {
                throw IllegalStateException("Please sign in online before uploading images to Cloudflare R2.")
            }

            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)?.lowercase().orEmpty().let { raw ->
                if (raw.startsWith("image/")) raw else "image/jpeg"
            }
            val allowedMime = when (mimeType) {
                "image/png", "image/webp", "image/jpeg" -> mimeType
                "image/jpg" -> "image/jpeg"
                else -> throw IllegalStateException("Only JPG, PNG, or WebP images are supported.")
            }
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(allowedMime) ?: "jpg"

            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Could not read selected image.")
            if (bytes.isEmpty()) {
                throw IllegalStateException("Selected image is empty.")
            }
            if (bytes.size > MAX_IMAGE_BYTES) {
                throw IllegalStateException("Image exceeds 5 MB limit. Please choose a smaller photo.")
            }

            val safeFolder = sanitizeFolder(folder)
            val fileBody = bytes.toRequestBody(allowedMime.toMediaTypeOrNull())
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("folder", safeFolder)
                .addFormDataPart("file", "upload_${System.currentTimeMillis()}.$ext", fileBody)
                .build()

            val request = Request.Builder()
                .url(endpoint)
                .header("x-user-id", session.userId)
                .header("x-session-token", session.sessionToken)
                .header("x-folder", safeFolder)
                .post(multipart)
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val json = runCatching { JSONObject(rawBody) }.getOrNull()
                if (!response.isSuccessful) {
                    val err = json?.optString("error").orEmpty()
                    throw IllegalStateException(err.ifBlank { "R2 upload failed (HTTP ${response.code})." })
                }
                val uploadedUrl = json?.optString("url").orEmpty().trim()
                val uploadedKey = json?.optString("key").orEmpty().trim()
                val resolved = resolveDeliveryUrl(uploadedUrl.ifEmpty { uploadedKey })
                if (!isValidImageUrl(resolved)) {
                    throw IllegalStateException("R2 Worker did not return a valid HTTPS image URL.")
                }
                resolved
            }
        }
    }
}
