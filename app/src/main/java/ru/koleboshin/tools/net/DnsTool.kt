package ru.koleboshin.tools.net

import android.content.Context
import android.net.ConnectivityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xbill.DNS.Lookup
import org.xbill.DNS.Name
import org.xbill.DNS.Record
import org.xbill.DNS.SimpleResolver
import org.xbill.DNS.TXTRecord
import org.xbill.DNS.Type
import java.net.IDN
import java.net.InetAddress
import java.time.Duration

data class DnsRow(val type: String, val value: String, val ttl: Long)

sealed interface DnsOutcome {
    data class Ok(val rows: List<DnsRow>, val server: String, val elapsedMs: Long) : DnsOutcome
    data class Err(val message: String, val detail: String = "") : DnsOutcome
}

object DnsTool {
    val MAIN_TYPES = listOf("A", "AAAA", "CNAME", "MX", "TXT", "NS", "SOA", "CAA")
    val TYPE_OPTIONS = listOf("Все основные", "A", "AAAA", "CNAME", "MX", "TXT", "NS", "SOA", "CAA", "SRV")

    private val TYPE_CODES = mapOf(
        "A" to Type.A,
        "AAAA" to Type.AAAA,
        "CNAME" to Type.CNAME,
        "MX" to Type.MX,
        "TXT" to Type.TXT,
        "NS" to Type.NS,
        "SOA" to Type.SOA,
        "CAA" to Type.CAA,
        "SRV" to Type.SRV
    )

    fun normalizeDomain(raw: String): String? {
        var value = raw.trim()
        value = value.replace(Regex("^https?://", RegexOption.IGNORE_CASE), "")
        value = value.substringBefore('/').substringBefore('?').substringBefore('#').trimEnd('.')
        if (value.isEmpty()) return null
        return try {
            IDN.toASCII(value, IDN.ALLOW_UNASSIGNED).lowercase()
        } catch (e: Exception) {
            null
        }
    }

    fun systemServers(context: Context): List<InetAddress> {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return emptyList()
            val props = cm.getLinkProperties(network) ?: return emptyList()
            props.dnsServers.filter { it.hostAddress != null && !it.isLoopbackAddress }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun lookup(
        rawDomain: String,
        typeOption: String,
        serverInput: String,
        systemServers: List<InetAddress>
    ): DnsOutcome = withContext(Dispatchers.IO) {
        val domain = normalizeDomain(rawDomain)
            ?: return@withContext DnsOutcome.Err("Введите корректное доменное имя, например example.com")
        val dnsName = try {
            Name.fromString("$domain.")
        } catch (e: Exception) {
            return@withContext DnsOutcome.Err("Некорректное доменное имя")
        }
        val codes: List<Int> = if (typeOption == "Все основные") {
            MAIN_TYPES.map { TYPE_CODES.getValue(it) }
        } else {
            listOf(TYPE_CODES[typeOption] ?: return@withContext DnsOutcome.Err("Неизвестный тип записи: $typeOption"))
        }

        val custom = serverInput.trim()
        val resolvers = buildList {
            if (custom.isNotEmpty()) {
                try {
                    val resolver = SimpleResolver(custom)
                    resolver.setTimeout(Duration.ofSeconds(6))
                    add(resolver to "DNS $custom")
                } catch (e: Exception) {
                    // разберём ошибку ниже
                }
            } else {
                for (address in systemServers) {
                    try {
                        val resolver = SimpleResolver(address)
                        resolver.setTimeout(Duration.ofSeconds(5))
                        add(resolver to (address.hostAddress ?: "системный DNS"))
                    } catch (e: Exception) {
                    }
                }
                for (fallback in listOf("1.1.1.1", "8.8.8.8")) {
                    try {
                        val resolver = SimpleResolver(fallback)
                        resolver.setTimeout(Duration.ofSeconds(5))
                        add(resolver to fallback)
                    } catch (e: Exception) {
                    }
                }
            }
        }
        if (resolvers.isEmpty()) {
            return@withContext DnsOutcome.Err(
                if (custom.isNotEmpty()) "Не удалось разобрать адрес DNS-сервера: $custom" else "Нет доступных DNS-серверов. Проверьте подключение к сети."
            )
        }

        val started = System.nanoTime()
        var lastProblem = ""
        for ((resolver, label) in resolvers) {
            val rows = mutableListOf<DnsRow>()
            var nxdomain = false
            var timeout = false
            for (code in codes) {
                val lookup = Lookup(dnsName, code)
                lookup.setResolver(resolver)
                try {
                    lookup.setCache(null)
                    val records: Array<Record>? = lookup.run()
                    if (records != null) {
                        for (record in records) {
                            rows += DnsRow(Type.string(record.type), formatRecord(record), record.ttl)
                        }
                    } else {
                        when (lookup.result) {
                            Lookup.HOST_NOT_FOUND -> nxdomain = true
                            Lookup.TRY_AGAIN -> timeout = true
                            Lookup.UNRECOVERABLE -> lastProblem = "DNS-сервер отклонил запрос"
                        }
                    }
                } catch (e: Exception) {
                    timeout = true
                    lastProblem = e.message ?: "ошибка DNS-запроса"
                }
            }
            if (rows.isNotEmpty()) {
                val elapsed = (System.nanoTime() - started) / 1_000_000
                return@withContext DnsOutcome.Ok(rows, label, elapsed)
            }
            if (nxdomain) {
                return@withContext DnsOutcome.Err("Домен не существует (NXDOMAIN)", "сервер: $label")
            }
            if (timeout) {
                lastProblem = "DNS-сервер $label не ответил"
                continue
            }
            // Сервер ответил, но записей этого типа нет
            val elapsed = (System.nanoTime() - started) / 1_000_000
            return@withContext DnsOutcome.Ok(emptyList(), label, elapsed)
        }
        DnsOutcome.Err(
            lastProblem.ifEmpty { "Не удалось получить ответ от DNS-серверов" },
            "Проверьте подключение к интернету или укажите другой DNS-сервер."
        )
    }

    private fun formatRecord(record: Record): String {
        return try {
            if (record is TXTRecord) {
                record.strings.joinToString(" ")
            } else {
                record.rdataToString()
            }
        } catch (e: Exception) {
            record.toString()
        }
    }
}
