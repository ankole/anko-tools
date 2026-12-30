package ru.koleboshin.tools.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class MailMx(val priority: Int, val host: String)

data class MailCheck(
    val code: String,
    val title: String,
    val records: List<String>,
    val ok: Boolean,
    val note: String = ""
)

sealed interface MailOutcome {
    data class Ok(val domain: String, val checks: List<MailCheck>, val elapsedMs: Long) : MailOutcome
    data class Err(val message: String, val detail: String = "") : MailOutcome
}

/**
 * Почта домена: MX, SPF, DMARC и DKIM по DNS (TXT-записи).
 * DKIM без селектора проверяется по списку частых селекторов.
 */
object MailTool {
    val COMMON_DKIM_SELECTORS = listOf("mail", "default", "dkim", "google", "selector1", "selector2", "s1", "s2", "k1", "mailru", "yandex")

    fun parseMx(row: String): MailMx? {
        val parts = row.trim().split(Regex("\\s+"), limit = 2)
        if (parts.size < 2) return null
        val priority = parts[0].toIntOrNull() ?: return null
        val host = parts[1].trim().trimEnd('.')
        if (host.isEmpty()) return null
        return MailMx(priority, host)
    }

    fun providerOf(mx: List<MailMx>): String {
        val joined = mx.joinToString(" ") { it.host.lowercase() }
        return when {
            "yandex" in joined || "ya.ru" in joined -> "Яндекс 360"
            "vk" in joined && ("mail" in joined || "work" in joined) -> "VK WorkSpace / Mail"
            "mail.ru" in joined -> "Mail.ru"
            "google" in joined || "gmail" in joined -> "Google Workspace"
            "timeweb" in joined -> "Timeweb"
            "beget" in joined -> "Beget"
            "reg.ru" in joined || "hosting.reg" in joined -> "REG.RU"
            else -> ""
        }
    }

    fun dmarcPolicy(record: String): String {
        val match = Regex("(?i)(?:^|;)\\s*p\\s*=\\s*([a-z]+)").find(record) ?: return ""
        return match.groupValues[1].lowercase()
    }

    fun dkimDomainName(domain: String, selector: String): String = "${selector.trim().lowercase()}._domainkey.$domain"

    private suspend fun txt(name: String, systemServers: List<java.net.InetAddress>): Pair<List<String>, String> {
        return when (val outcome = DnsTool.lookup(name, "TXT", "", systemServers)) {
            is DnsOutcome.Ok -> outcome.rows.map { it.value } to ""
            is DnsOutcome.Err -> emptyList<String>() to outcome.message
        }
    }

    suspend fun check(
        rawDomain: String,
        selector: String,
        systemServers: List<java.net.InetAddress>
    ): MailOutcome = withContext(Dispatchers.IO) {
        val domain = DnsTool.normalizeDomain(rawDomain)
            ?: return@withContext MailOutcome.Err("Введите корректное доменное имя, например example.com")
        if (!domain.contains('.')) {
            return@withContext MailOutcome.Err("Укажите домен вместе с зоной, например example.ru")
        }
        val started = System.nanoTime()
        val checks = mutableListOf<MailCheck>()

        // MX
        val mxOutcome = DnsTool.lookup(domain, "MX", "", systemServers)
        when (mxOutcome) {
            is DnsOutcome.Err -> {
                if (mxOutcome.message.contains("NXDOMAIN", ignoreCase = true)) {
                    return@withContext MailOutcome.Err("Домен не существует (NXDOMAIN)")
                }
                checks += MailCheck("MX", "MX", emptyList(), false, mxOutcome.message)
            }
            is DnsOutcome.Ok -> {
                val rawMx = mxOutcome.rows.map { it.value }
                val parsed = rawMx.mapNotNull { parseMx(it) }.sortedBy { it.priority }
                val provider = providerOf(parsed)
                checks += MailCheck(
                    "MX", "MX — почтовые серверы", rawMx, parsed.isNotEmpty(),
                    if (provider.isNotEmpty()) "Похоже на $provider" else ""
                )
            }
        }

        // SPF — TXT домена, начинающиеся с v=spf1
        val (domainTxt, txtErr) = txt(domain, systemServers)
        val spf = domainTxt.filter { it.trim().startsWith("v=spf1", ignoreCase = true) }
        checks += MailCheck(
            "SPF", "SPF — кто может отправлять письма", spf, spf.size == 1,
            when {
                spf.isEmpty() -> txtErr.ifEmpty { "SPF не найден" }
                spf.size > 1 -> "Найдено несколько SPF — по стандарту должен быть один"
                else -> ""
            }
        )

        // DMARC — TXT _dmarc.<domain>
        val (dmarcTxt, _) = txt("_dmarc.$domain", systemServers)
        val dmarc = dmarcTxt.filter { it.trim().startsWith("v=DMARC1", ignoreCase = true) }
        val policy = dmarc.firstOrNull()?.let { dmarcPolicy(it) } ?: ""
        checks += MailCheck(
            "DMARC", "DMARC — политика для писем", dmarc, dmarc.isNotEmpty(),
            when (policy) {
                "none" -> "p=none — только наблюдение"
                "quarantine" -> "p=quarantine — подозрительные письма в спам"
                "reject" -> "p=reject — подозрительные письма отклоняются"
                "" -> if (dmarc.isEmpty()) "DMARC не найден" else ""
                else -> "p=$policy"
            }
        )

        // DKIM — <selector>._domainkey.<domain>
        val selectors = selector.trim().lowercase().takeIf { it.isNotEmpty() }
            ?.let { listOf(it) } ?: COMMON_DKIM_SELECTORS
        val dkimRecords = mutableListOf<String>()
        val foundSelectors = mutableListOf<String>()
        for (sel in selectors) {
            val (values, _) = txt(dkimDomainName(domain, sel), systemServers)
            val record = values.firstOrNull { it.contains("v=DKIM1", ignoreCase = true) || it.contains("p=", ignoreCase = true) }
            if (record != null) {
                foundSelectors += sel
                dkimRecords += "$sel: $record"
            }
        }
        checks += MailCheck(
            "DKIM", "DKIM — подпись писем", dkimRecords, dkimRecords.isNotEmpty(),
            when {
                dkimRecords.isNotEmpty() -> "Селекторы: ${foundSelectors.joinToString(", ")}"
                selector.isNotBlank() -> "По селектору «${selector.trim()}» записи нет"
                else -> "Не найдено по частым селекторам — укажите селектор вручную"
            }
        )

        val elapsed = (System.nanoTime() - started) / 1_000_000
        MailOutcome.Ok(domain, checks, elapsed)
    }
}
