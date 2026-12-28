package ru.koleboshin.tools.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

data class RedirectHop(val url: String, val status: Int, val location: String?)

sealed interface RedirectOutcome {
    data class Ok(
        val hops: List<RedirectHop>,
        val finalUrl: String,
        val finalStatus: Int,
        val finalLocation: String? = null
    ) : RedirectOutcome

    data class Err(val message: String) : RedirectOutcome
}

object RedirectTool {
    private const val MAX_HOPS = 10

    fun statusText(code: Int): String = when (code) {
        200 -> "OK"
        201 -> "Created"
        204 -> "No Content"
        301 -> "Moved Permanently"
        302 -> "Found"
        303 -> "See Other"
        304 -> "Not Modified"
        307 -> "Temporary Redirect"
        308 -> "Permanent Redirect"
        400 -> "Bad Request"
        401 -> "Unauthorized"
        403 -> "Forbidden"
        404 -> "Not Found"
        405 -> "Method Not Allowed"
        410 -> "Gone"
        429 -> "Too Many Requests"
        500 -> "Internal Server Error"
        502 -> "Bad Gateway"
        503 -> "Service Unavailable"
        504 -> "Gateway Timeout"
        else -> ""
    }

    suspend fun check(rawUrl: String): RedirectOutcome = withContext(Dispatchers.IO) {
        val url = NetCommon.normalizeUrl(rawUrl)
        if (url.isEmpty()) return@withContext RedirectOutcome.Err("Введите адрес сайта или страницы")
        val first = url.toHttpUrlOrNull()
            ?: return@withContext RedirectOutcome.Err("Не удалось разобрать адрес: $rawUrl")
        if (first.scheme != "http" && first.scheme != "https") {
            return@withContext RedirectOutcome.Err("Поддерживаются только http:// и https://")
        }

        val hops = mutableListOf<RedirectHop>()
        val visited = mutableSetOf<String>()
        var current = first

        try {
            while (true) {
                if (!visited.add(current.toString())) {
                    return@withContext RedirectOutcome.Err("Обнаружен цикл перенаправлений: адрес уже встречался")
                }
                if (hops.size >= MAX_HOPS) {
                    return@withContext RedirectOutcome.Err("Слишком много перенаправлений (больше $MAX_HOPS) — вероятно, цикл")
                }
                val request = Request.Builder()
                    .url(current)
                    .header("User-Agent", NetCommon.USER_AGENT)
                    .header("Accept", "*/*")
                    .get()
                    .build()
                NetCommon.noRedirectClient.newCall(request).execute().use { response ->
                    val code = response.code
                    val location = response.header("Location")
                    hops += RedirectHop(current.toString(), code, location)
                    val redirect = code in setOf(301, 302, 303, 307, 308) && !location.isNullOrBlank()
                    if (!redirect) {
                        return@withContext RedirectOutcome.Ok(hops, current.toString(), code, location)
                    }
                    val next = response.request.url.resolve(location!!)
                        ?: return@withContext RedirectOutcome.Err("Сервер вернул некорректный Location: $location")
                    if (next.scheme != "http" && next.scheme != "https") {
                        return@withContext RedirectOutcome.Err("Перенаправление на неподдерживаемую схему: $location")
                    }
                    current = next
                }
            }
            @Suppress("UNREACHABLE_CODE")
            RedirectOutcome.Err("Неожиданная ошибка")
        } catch (e: Exception) {
            RedirectOutcome.Err("Не удалось подключиться: ${e.message ?: e.javaClass.simpleName}")
        }
    }
}
