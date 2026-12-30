package ru.koleboshin.tools.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WhoisToolTest {
    @Test
    fun extractsIanaAndRegistrarReferrals() {
        val iana = """
            refer: whois.tcinet.ru
            domain: RU
            whois: whois.tcinet.ru
            status: ACTIVE
        """.trimIndent()
        assertEquals("whois.tcinet.ru", WhoisTool.referralServer(iana))
        assertNull(WhoisTool.referralServer("no referral here"))
        assertEquals("whois.nic.ru", WhoisTool.registrarReferral("Registrar WHOIS Server: whois.nic.ru"))
        assertEquals("whois.example.org", WhoisTool.registrarReferral("refer: whois.example.org"))
        assertNull(WhoisTool.registrarReferral("Registrar URL: https://example.org"))
    }

    @Test
    fun parsesKnownWhoisFields() {
        val raw = """
            domain:        EXAMPLE.RU
            registrar:     RU-CENTER-RU
            created:       2010-01-01T00:00:00Z
            paid-till:     2027-01-01T00:00:00Z
            state:         REGISTERED, DELEGATED, VERIFIED
            nserver:       ns1.example.ru.
            nserver:       ns2.example.ru.
            person:        Private Person
            unknown-field: ignored
            comment without colon
        """.trimIndent()
        val fields = WhoisTool.parseFields(raw)
        assertTrue(fields.any { it.label == "Домен" && it.value == "EXAMPLE.RU" })
        assertTrue(fields.any { it.label == "Регистратор" && it.value == "RU-CENTER-RU" })
        assertTrue(fields.any { it.label == "Оплачен до" && it.value == "2027-01-01T00:00:00Z" })
        assertEquals(2, fields.count { it.label == "NS" })
        assertTrue(fields.none { it.value == "ignored" })
    }
}

class MailToolTest {
    @Test
    fun parsesMxAndGuessesProvider() {
        assertEquals(MailMx(10, "mx.yandex.net"), MailTool.parseMx("10 mx.yandex.net."))
        assertEquals(MailMx(20, "mx2.example.ru"), MailTool.parseMx("  20   mx2.example.ru "))
        assertNull(MailTool.parseMx("not a record"))
        assertNull(MailTool.parseMx("10"))
        assertEquals("Яндекс 360", MailTool.providerOf(listOf(MailMx(10, "mx.yandex.net"))))
        assertEquals("", MailTool.providerOf(listOf(MailMx(10, "mail.example.com"))))
    }

    @Test
    fun parsesDmarcPolicyAndBuildsDkimName() {
        assertEquals("quarantine", MailTool.dmarcPolicy("v=DMARC1; p=quarantine; rua=mailto:dmarc@example.com"))
        assertEquals("none", MailTool.dmarcPolicy("v=DMARC1;p=none"))
        assertEquals("reject", MailTool.dmarcPolicy("v=DMARC1; p=REJECT"))
        assertEquals("", MailTool.dmarcPolicy("v=DMARC1; rua=mailto:x"))
        assertEquals("mail._domainkey.example.com", MailTool.dkimDomainName("example.com", " mail "))
        assertEquals("s1._domainkey.example.com", MailTool.dkimDomainName("example.com", "S1"))
    }
}
