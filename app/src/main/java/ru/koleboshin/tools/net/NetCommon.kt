package ru.koleboshin.tools.net

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object NetCommon {
    const val USER_AGENT = "Mozilla/5.0 (Linux; Android) koleboshin-tools/0.2"

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    val noRedirectClient: OkHttpClient by lazy {
        client.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    /** Добавляет https://, если схема не указана. */
    fun normalizeUrl(raw: String): String {
        val value = raw.trim()
        if (value.isEmpty()) return ""
        return if (value.startsWith("http://", ignoreCase = true) ||
            value.startsWith("https://", ignoreCase = true)
        ) value else "https://$value"
    }
}
