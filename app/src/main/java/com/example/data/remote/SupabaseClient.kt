// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.remote

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object SupabaseClient {

    private val rawUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trim('"', '\'').trimEnd('/')

    private val rawKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim().trim('"', '\'')

    /** True only for legacy 3-part JWT anon keys (`eyJ...`). Modern `sb_publishable_...` keys are non-JWTs and belong exclusively in the `apikey` header. */
    internal fun isLegacyJwtKey(key: String): Boolean = key.split('.').size == 3

    /** Reject secret/service keys so client APKs can never accidentally ship privileged credentials. */
    internal fun isForbiddenSecretKey(key: String): Boolean =
        key.startsWith("sb_secret_", ignoreCase = true)

    fun isConfigured(): Boolean {
        return rawUrl.startsWith("https://", ignoreCase = true) &&
            !rawUrl.contains("YOUR_PROJECT_REF", ignoreCase = true) &&
            rawKey.length > 20 &&
            !rawKey.contains("YOUR_SUPABASE_ANON_KEY", ignoreCase = true) &&
            !isForbiddenSecretKey(rawKey)
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    val api: SupabaseApi? by lazy {
        if (!isConfigured()) return@lazy null

        val authInterceptor = Interceptor { chain ->
            val key = rawKey
            val builder = chain.request().newBuilder()
                .addHeader("apikey", key)
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "application/json")
            // Per Supabase docs: send Authorization: Bearer ONLY for legacy JWT keys, never for sb_publishable_ keys.
            if (isLegacyJwtKey(key)) {
                builder.addHeader("Authorization", "Bearer $key")
            }
            chain.proceed(builder.build())
        }

        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl("$rawUrl/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseApi::class.java)
    }
}
