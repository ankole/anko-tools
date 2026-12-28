package ru.koleboshin.tools.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonToolTest {
    @Test
    fun validObjectStats() {
        val r = JsonTool.parse("{\"a\":1,\"b\":[true,null,{\"c\":\"x\"}]}")
        assertTrue(r is JsonOutcome.Ok)
        r as JsonOutcome.Ok
        assertEquals(3, r.stats.keys)
        assertEquals(3, r.stats.depth)
    }

    @Test
    fun formatAndMinifyRoundTrip() {
        val text = "{\"name\":\"koleboshin.ru\",\"tools\":[\"json\",\"dns\"]}"
        val r = JsonTool.parse(text) as JsonOutcome.Ok
        val pretty = JsonTool.format(r.value, "  ")
        assertTrue(pretty.contains("\n"))
        assertTrue(JsonTool.minify(r.value) == text)
        val r2 = JsonTool.parse(pretty) as JsonOutcome.Ok
        assertEquals(JsonTool.minify(r.value), JsonTool.minify(r2.value))
    }

    @Test
    fun trailingCommaGivesPosition() {
        val r = JsonTool.parse("{\n  \"a\": 1,\n}")
        assertTrue(r is JsonOutcome.Err)
        r as JsonOutcome.Err
        assertEquals(3, r.line)
        assertTrue(r.message.contains("ключ"))
    }

    @Test
    fun leadingZeroRejected() {
        assertTrue(JsonTool.parse("{\"a\": 01}") is JsonOutcome.Err)
    }

    @Test
    fun invalidEscapeRejected() {
        assertTrue(JsonTool.parse("\"a\\x\"") is JsonOutcome.Err)
    }

    @Test
    fun unicodeEscapesDecoded() {
        val r = JsonTool.parse("\"\\u043f\\u0440\\u0438\\u0432\\u0435\\u0442\"") as JsonOutcome.Ok
        assertEquals("привет", (r.value as JsonValue.Str).value)
    }

    @Test
    fun unclosedStringRejected() {
        assertTrue(JsonTool.parse("\"abc") is JsonOutcome.Err)
    }

    @Test
    fun emptyAndWhitespaceRejected() {
        assertTrue(JsonTool.parse("") is JsonOutcome.Err)
        assertTrue(JsonTool.parse("   ") is JsonOutcome.Err)
    }
}

class IdnToolTest {
    @Test
    fun cyrillicToPunycodeAndBack() {
        val a = IdnTool.toAscii("пример.рф")
        assertTrue(a.ok)
        assertEquals("xn--e1afmkfd.xn--p1ai", a.value)
        val u = IdnTool.toUnicode("xn--e1afmkfd.xn--p1ai")
        assertTrue(u.ok)
        assertEquals("пример.рф", u.value)
    }

    @Test
    fun stripsSchemeAndPath() {
        val a = IdnTool.toAscii("https://пример.рф/path")
        assertEquals("xn--e1afmkfd.xn--p1ai", a.value)
    }

    @Test
    fun emptyRejected() {
        assertFalse(IdnTool.toAscii("").ok)
    }
}

class SpfGeneratorTest {
    @Test
    fun buildsRecord() {
        val out = SpfGenerator.build("95.79.30.160 10.0.0.1", true, false, "~all")
        assertEquals("v=spf1 ip4:95.79.30.160 ip4:10.0.0.1 include:_spf.yandex.net ~all", out.record)
        assertTrue(out.invalid.isEmpty())
    }

    @Test
    fun reportsInvalidAndIpv6() {
        val out = SpfGenerator.build("bad-address\n2001:db8::1", false, true, "-all")
        assertEquals(listOf("bad-address"), out.invalid)
        assertTrue(out.record.contains("ip6:2001:db8::1"))
        assertTrue(out.record.contains("include:_spf.mail.ru -all"))
    }

    @Test
    fun emptyHasHint() {
        val out = SpfGenerator.build("", false, false, "~all")
        assertEquals("v=spf1 ~all", out.record)
        assertTrue(out.hint.isNotEmpty())
    }
}

class SocialLinksTest {
    @Test
    fun normalizesNick() {
        assertEquals("ankole", SocialLinks.normalizeNick("https://t.me/ankole"))
        assertEquals("ankole", SocialLinks.normalizeNick("@ankole"))
        assertEquals("ankole", SocialLinks.normalizeNick(" t.me/ankole "))
    }

    @Test
    fun normalizesPhone() {
        assertEquals("79001234567", SocialLinks.normalizePhone("8 (900) 123-45-67"))
        assertEquals("79001234567", SocialLinks.normalizePhone("+7 900 123 45 67"))
        assertEquals("79001234567", SocialLinks.normalizePhone("9001234567"))
        assertEquals("", SocialLinks.normalizePhone("12345"))
    }

    @Test
    fun buildsLinks() {
        val r = SocialLinks.build("ankole", "")
        assertTrue(r.links.any { it.url == "https://t.me/ankole" })
        assertTrue(r.links.any { it.url == "https://vk.com/ankole" })
        assertFalse(r.links.any { it.url.contains("wa.me") })

        val p = SocialLinks.build("", "89001234567")
        assertTrue(p.links.any { it.url == "https://wa.me/79001234567" })
        assertTrue(p.links.any { it.url == "https://t.me/+79001234567" })
        assertTrue(p.notes.any { it.name == "MAX" })
    }
}
