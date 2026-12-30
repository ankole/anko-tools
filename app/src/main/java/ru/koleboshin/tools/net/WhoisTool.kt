package ru.koleboshin.tools.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

data class WhoisField(val label: String, val value: String)

sealed interface WhoisOutcome {
    data class Ok(
        val domain: String,
        val server: String,
        val fields: List<WhoisField>,
        val raw: String,
        val elapsedMs: Long
    ) : WhoisOutcome

    data class Err(val message: String, val detail: String = "") : WhoisOutcome
}

/**
 * WHOIS по протоколу RFC 3912: порт 43, запрос — домен + CRLF, ответ — текст до закрытия соединения.
 * Сначала спрашиваем whois.iana.org про зону, затем — сервер зоны; если он дал referral — идём по нему.
 */
object WhoisTool {
    private const val IANA = "whois.iana.org"
    private const val TIMEOUT_MS = 8000
    private const val MAX_HOPS = 3

    /** Значение «whois:» из ответа IANA, например whois.tcinet.ru */
    fun referralServer(response: String): String? =
        Regex("(?im)^whois:\\s*(\\S+)").find(response)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }

    /** Referral из ответа WHOIS-сервера зоны: refer: / Registrar WHOIS Server: */
    fun registrarReferral(response: String): String? =
        Regex("(?im)^(?:refer|registrar\\s+whois\\s+server):\\s*(\\S+)")
            .find(response)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }

    private val LABELS: Map<String, String> = mapOf(
        "domain name" to "Домен",
        "domain" to "Домен",
        "registrar" to "Регистратор",
        "registrar url" to "Сайт регистратора",
        "registrar whois server" to "WHOIS регистратора",
        "creation date" to "Создан",
        "created" to "Создан",
        "created on" to "Создан",
        "registry expiry date" to "Оплачен до",
        "paid-till" to "Оплачен до",
        "expiration date" to "Оплачен до",
        "expiration time" to "Оплачен до",
        "updated date" to "Обновлён",
        "last-updated" to "Обновлён",
        "changed" to "Обновлён",
        "domain status" to "Статус",
        "state" to "Статус",
        "name server" to "NS",
        "nserver" to "NS",
        "dnssec" to "DNSSEC",
        "org" to "Организация",
        "organization" to "Организация",
        "person" to "Владелец",
        "registrant" to "Владелец",
        "admin contact" to "Админ-контакт",
        "admin-contact" to "Админ-контакт",
        "registrant country" to "Страна",
        "registrar abuse contact email" to "Abuse-email"
    )

    /** Разбор текста WHOIS в поля «подпись — значение» (только известные ключи, порядок сохраняется). */
    fun parseFields(raw: String): List<WhoisField> {
        val result = mutableListOf<WhoisField>()
        for (line in raw.lineSequence()) {
            val idx = line.indexOf(':')
            if (idx <= 0) continue
            val key = line.substring(0, idx).trim().lowercase()
            val value = line.substring(idx + 1).trim()
            if (value.isEmpty()) continue
            val label = LABELS[key] ?: continue
            result += WhoisField(label, value)
        }
        return result
    }

    private fun query(server: String, request: String): String {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(server, 43), TIMEOUT_MS)
            socket.soTimeout = TIMEOUT_MS
            socket.getOutputStream().write((request.trim() + "\r\n").toByteArray(Charsets.ISO_8859_1))
            socket.getOutputStream().flush()
            val bytes = socket.getInputStream().readBytes()
            return String(bytes, Charsets.UTF_8).replace("\r\n", "\n").replace('\r', '\n').trim()
        }
    }

    suspend fun lookup(rawDomain: String): WhoisOutcome = withContext(Dispatchers.IO) {
        val domain = DnsTool.normalizeDomain(rawDomain)
            ?: return@withContext WhoisOutcome.Err("Введите корректное доменное имя, например example.com")
        if (!domain.contains('.')) {
            return@withContext WhoisOutcome.Err("Укажите домен вместе с зоной, например example.ru")
        }
        val tld = domain.substringAfterLast('.')
        val started = System.nanoTime()

        try {
            val iana = query(IANA, tld)
            val zoneServer = referralServer(iana)
                ?: return@withContext WhoisOutcome.Err(
                    "WHOIS для зоны .$tld не найден",
                    "whois.iana.org не сообщил сервер для этой зоны."
                )
            var server = zoneServer
            var response = query(server, domain)
            var hop = 1
            val visited = mutableSetOf(server.lowercase())
            while (hop < MAX_HOPS) {
                val next = registrarReferral(response) ?: break
                if (next.lowercase() in visited) break
                visited += next.lowercase()
                val referred = try {
                    query(next, domain)
                } catch (e: Exception) {
                    break
                }
                if (referred.isBlank()) break
                server = next
                response = referred
                hop++
            }
            val elapsed = (System.nanoTime() - started) / 1_000_000
            if (response.isBlank()) {
                return@withContext WhoisOutcome.Err("WHOIS-сервер $server вернул пустой ответ")
            }
            WhoisOutcome.Ok(domain, server, parseFields(response), response, elapsed)
        } catch (e: Exception) {
            WhoisOutcome.Err(
                "Не удалось получить WHOIS-ответ",
                (e.message ?: e.javaClass.simpleName) + ". Проверьте интернет: порт 43 иногда закрыт у мобильного оператора."
            )
        }
    }
}
