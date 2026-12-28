package ru.koleboshin.tools.core

object SpfGenerator {
    private val IPV4 = Regex("^(25[0-5]|2[0-4]\\d|1?\\d?\\d)(\\.(25[0-5]|2[0-4]\\d|1?\\d?\\d)){3}$")
    private val IPV6 = Regex("^[0-9a-fA-F:]+:[0-9a-fA-F:]+$")

    data class Out(val record: String, val invalid: List<String>, val hint: String)

    fun build(ipsText: String, yandex: Boolean, mailru: Boolean, qualifier: String): Out {
        val raw = ipsText.split(Regex("[\\s,;]+")).map { it.trim() }.filter { it.isNotEmpty() }
        val ips = mutableListOf<String>()
        val bad = mutableListOf<String>()
        for (value in raw) {
            when {
                IPV4.matches(value) -> ips += "ip4:$value"
                IPV6.matches(value) -> ips += "ip6:$value"
                else -> bad += value
            }
        }
        val parts = mutableListOf("v=spf1")
        parts += ips
        if (yandex) parts += "include:_spf.yandex.net"
        if (mailru) parts += "include:_spf.mail.ru"
        parts += qualifier

        val lookups = (if (yandex) 1 else 0) + (if (mailru) 1 else 0)
        val hint = when {
            bad.isNotEmpty() -> "Не похоже на IP: " + bad.joinToString(", ")
            lookups > 10 -> "Внимание: больше 10 DNS-запросов — часть получателей не проверит SPF."
            parts.size <= 2 -> "Добавьте хотя бы один IP или включите почтовый сервис."
            else -> "Готово: добавьте это значение как TXT-запись на хост @."
        }
        return Out(parts.joinToString(" "), bad, hint)
    }
}
