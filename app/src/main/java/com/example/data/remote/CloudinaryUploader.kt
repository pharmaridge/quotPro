// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.remote

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.example.BuildConfig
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
 * Free-tier unsigned Cloudinary uploader for BuildAhia images
 * (shop/business logos, product photos, tool photos, advert banners).
 *
 * No API Secret is stored on the device: configure CLOUDINARY_CLOUD_NAME and
 * an unsigned CLOUDINARY_UPLOAD_PRESET in `.env` (or AI Studio Secrets panel).
 */
object CloudinaryUploader {
    private const val MAX_IMAGE_BYTES = 5 * 1024 * 1024 // 5 MB client safety cap

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    fun cloudName(): String = BuildConfig.CLOUDINARY_CLOUD_NAME.trim().takeUnless {
        it.isEmpty() || it.startsWith("YOUR_", ignoreCase = true)
    }.orEmpty()

    fun uploadPreset(): String = BuildConfig.CLOUDINARY_UPLOAD_PRESET.trim().takeUnless {
        it.isEmpty() || it.startsWith("YOUR_", ignoreCase = true)
    }.orEmpty()

    fun isConfigured(): Boolean = cloudName().isNotEmpty() && uploadPreset().isNotEmpty()

    fun isValidImageUrl(raw: String?): Boolean {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty()) return false
        return clean.startsWith("https://", ignoreCase = true)
    }

    /**
     * Inserts Cloudinary auto-format/quality optimization transforms when serving
     * a Cloudinary delivery URL to conserve free-tier bandwidth credits.
     */
    fun optimizedDeliveryUrl(rawUrl: String?, widthPx: Int = 800): String {
        val clean = rawUrl?.trim().orEmpty()
        if (clean.isEmpty() || !clean.startsWith("https://", ignoreCase = true)) return ""
        val marker = "/image/upload/"
        if (!clean.contains("res.cloudinary.com", ignoreCase = true) || !clean.contains(marker)) {
            return clean
        }
        if (clean.contains("/image/upload/f_auto")) return clean
        val clamped = widthPx.coerceIn(120, 1600)
        return clean.replace(marker, "${marker}f_auto,q_auto,w_${clamped},c_limit/")
    }

    suspend fun uploadImageUri(
        context: Context,
        uri: Uri,
        folder: String = "buildahia"
    ): Result<String> = withContext(Dispatchers.IO) {
        val cloud = cloudName()
        val preset = uploadPreset()
        if (cloud.isEmpty() || preset.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Cloudinary is not configured yet. Set CLOUDINARY_CLOUD_NAME and CLOUDINARY_UPLOAD_PRESET or paste an HTTPS image URL."
                )
            )
        }
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)?.lowercase()?.takeIf { it.startsWith("image/") }
                ?: "image/jpeg"
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)?.ifBlank { "jpg" } ?: "jpg"
            val bytes = resolver.openInputStream(uri)?.use { stream ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_IMAGE_BYTES) {
                        throw IllegalArgumentException("Image exceeds 5 MB limit. Pick a smaller image.")
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: return@withContext Result.failure(IllegalStateException("Could not read selected image."))

            if (bytes.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Selected image is empty."))
            }

            val safeFolder = folder.trim().replace(Regex("[^a-zA-Z0-9_/-]"), "").ifBlank { "buildahia" }
            val fileBody = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", "upload_${System.currentTimeMillis()}.$ext", fileBody)
                .addFormDataPart("upload_preset", preset)
                .addFormDataPart("folder", safeFolder)
                .build()

            val endpoint = "https://api.cloudinary.com/v1_1/$cloud/image/upload"
            val request = Request.Builder()
                .url(endpoint)
                .post(multipart)
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching {
                        JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
                    }.getOrDefault("")
                    return@withContext Result.failure(
                        IllegalStateException(msg.ifBlank { "Cloudinary upload failed (${response.code})." })
                    )
                }
                val json = JSONObject(body)
                val secureUrl = json.optString("secure_url").trim()
                if (!secureUrl.startsWith("https://", ignoreCase = true)) {
                    return@withContext Result.failure(
                        IllegalStateException("Cloudinary did not return a valid HTTPS image URL.")
                    )
                }
                Result.success(secureUrl)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
