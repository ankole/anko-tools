package ru.koleboshin.tools.net

import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import org.jsoup.Jsoup
import java.io.ByteArrayOutputStream

data class OgField(val key: String, val value: String)

data class OgImage(val url: String, val width: Int, val height: Int, val mime: String?)

sealed interface OgOutcome {
    data class Ok(
        val finalUrl: String,
        val status: Int,
        val title: String,
        val fields: List<OgField>,
        val imageUrl: String?,
        val image: OgImage?,
        val warnings: List<String>
    ) : OgOutcome

    data class Err(val message: String) : OgOutcome
}

object OgTool {
    data class Parsed(
        val title: String,
        val fields: List<OgField>,
        val imageUrl: String?,
        val warnings: List<String>
    )

    fun parseHtml(html: String, baseUrl: String): Parsed {
        val doc = Jsoup.parse(html, baseUrl)
        val fields = mutableListOf<OgField>()
        var ogTitle: String? = null
        var ogDescription: String? = null
        var ogImage: String? = null
        var description: String? = null

        for (meta in doc.select("meta")) {
            val property = meta.attr("property").trim()
            val name = meta.attr("name").trim()
            val content = meta.attr("content").trim()
            if (content.isEmpty()) continue
            val propLower = property.lowercase()
            val nameLower = name.lowercase()
            if (propLower.startsWith("og:")) {
                fields += OgField(property, content)
                if (ogTitle == null && propLower == "og:title") ogTitle = content
                if (ogDescription == null && propLower == "og:description") ogDescription = content
                if (ogImage == null && propLower == "og:image") ogImage = content
            }
            if (nameLower.startsWith("twitter:")) {
                fields += OgField(name, content)
            }
            if (nameLower == "description" && description == null) description = content
        }

        doc.selectFirst("link[rel=canonical]")?.attr("href")?.trim()?.let { href ->
            if (href.isNotEmpty()) fields += OgField("canonical", resolveUrl(baseUrl, href))
        }
        description?.let { fields += OgField("description", it) }

        val pageTitle = doc.title().trim()
        val title = ogTitle ?: pageTitle
        val desc = ogDescription ?: description
        val resolvedImage = ogImage?.let { resolveUrl(baseUrl, it) }

        val warnings = mutableListOf<String>()
        if (ogTitle == null) warnings += "Не указан og:title — соцсети возьмут <title>."
        if (ogDescription == null) warnings += "Не указан og:description — превью будет без описания."
        if (ogImage == null) warnings += "Не указан og:image — у ссылки не будет картинки."
        if (title.length > 60) warnings += "Заголовок длиннее 60 символов — в превью может обрезаться."
        if ((desc?.length ?: 0) > 160) warnings += "Описание длиннее 160 символов — в превью может обрезаться."
        if (fields.none { it.key.equals("twitter:card", ignoreCase = true) }) {
            warnings += "Не указан twitter:card — X/Twitter возьмёт данные из og:*."
        }

        return Parsed(title, fields, resolvedImage, warnings)
    }

    private fun resolveUrl(baseUrl: String, value: String): String {
        val base = baseUrl.toHttpUrlOrNull() ?: return value
        return base.resolve(value)?.toString() ?: value
    }

    suspend fun check(rawUrl: String): OgOutcome = withContext(Dispatchers.IO) {
        val url = NetCommon.normalizeUrl(rawUrl)
        if (url.isEmpty()) return@withContext OgOutcome.Err("Введите адрес страницы")
        val parsedUrl = url.toHttpUrlOrNull() ?: return@withContext OgOutcome.Err("Не удалось разобрать адрес: $rawUrl")
        if (parsedUrl.scheme != "http" && parsedUrl.scheme != "https") {
            return@withContext OgOutcome.Err("Поддерживаются только http:// и https://")
        }
        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", NetCommon.USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml")
                .get()
                .build()
            NetCommon.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext OgOutcome.Err("Сервер вернул HTTP ${response.code} ${response.message}")
                }
                val body = response.body ?: return@withContext OgOutcome.Err("Пустой ответ сервера")
                val contentType = response.header("Content-Type") ?: ""
                if (contentType.isNotEmpty() && !contentType.contains("html", true) && !contentType.contains("xml", true)) {
                    return@withContext OgOutcome.Err("Ответ не похож на HTML-страницу ($contentType)")
                }
                val bytes = readLimited(body.byteStream(), 1024 * 1024)
                val charset = body.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
                val html = String(bytes, charset)
                val base = response.request.url.toString()
                val parsed = parseHtml(html, base)
                val warnings = parsed.warnings.toMutableList()
                var image: OgImage? = null
                parsed.imageUrl?.let { imgUrl ->
                    val fetched = fetchImageInfo(imgUrl)
                    image = fetched.first
                    fetched.second?.let { warnings += it }
                }
                OgOutcome.Ok(
                    finalUrl = base,
                    status = response.code,
                    title = parsed.title,
                    fields = parsed.fields,
                    imageUrl = parsed.imageUrl,
                    image = image,
                    warnings = warnings
                )
            }
        } catch (e: Exception) {
            OgOutcome.Err("Не удалось загрузить страницу: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private fun fetchImageInfo(imageUrl: String): Pair<OgImage?, String?> {
        return try {
            val url = imageUrl.toHttpUrlOrNull() ?: return null to "og:image: некорректный адрес"
            val request = Request.Builder().url(url).header("User-Agent", NetCommon.USER_AGENT).get().build()
            NetCommon.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null to "og:image не загрузилась: HTTP ${response.code}"
                val body = response.body ?: return null to "og:image: пустой ответ"
                val bytes = readLimited(body.byteStream(), 5 * 1024 * 1024)
                if (bytes.isEmpty()) return null to "og:image: пустой файл"
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                if (options.outWidth <= 0 || options.outHeight <= 0) {
                    return null to "og:image: не удалось распознать изображение"
                }
                OgImage(url.toString(), options.outWidth, options.outHeight, options.outMimeType) to null
            }
        } catch (e: Exception) {
            null to "og:image не загрузилась: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    private fun readLimited(input: java.io.InputStream, limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        input.use { stream ->
            while (out.size() < limit) {
                val want = minOf(buffer.size, limit - out.size())
                val read = stream.read(buffer, 0, want)
                if (read < 0) break
                out.write(buffer, 0, read)
            }
        }
        return out.toByteArray()
    }
}
