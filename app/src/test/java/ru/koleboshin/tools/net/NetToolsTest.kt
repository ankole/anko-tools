package ru.koleboshin.tools.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetCommonTest {
    @Test
    fun addsSchemeWhenMissing() {
        assertEquals("https://example.com", NetCommon.normalizeUrl("example.com"))
        assertEquals("http://example.com/a", NetCommon.normalizeUrl("http://example.com/a"))
        assertEquals("https://example.com/x?y=1", NetCommon.normalizeUrl("  https://example.com/x?y=1  "))
        assertEquals("", NetCommon.normalizeUrl("   "))
    }
}

class RedirectStatusTest {
    @Test
    fun knownCodes() {
        assertEquals("Moved Permanently", RedirectTool.statusText(301))
        assertEquals("Found", RedirectTool.statusText(302))
        assertEquals("Permanent Redirect", RedirectTool.statusText(308))
        assertEquals("Not Found", RedirectTool.statusText(404))
        assertEquals("", RedirectTool.statusText(299))
    }
}

class DnsNormalizeTest {
    @Test
    fun stripsSchemePathAndPunycode() {
        assertEquals("example.com", DnsTool.normalizeDomain("https://Example.com/path?x=1"))
        assertEquals("xn--e1afmkfd.xn--p1ai", DnsTool.normalizeDomain("пример.рф"))
        assertEquals("example.com", DnsTool.normalizeDomain("example.com."))
        assertNull(DnsTool.normalizeDomain("   "))
    }
}

class SslHostTest {
    @Test
    fun parsesHostAndPort() {
        assertEquals("example.com" to 443, SslTool.parseHost("example.com"))
        assertEquals("example.com" to 443, SslTool.parseHost("https://example.com/path"))
        assertEquals("example.com" to 443, SslTool.parseHost("http://example.com"))
        assertEquals("example.com" to 8443, SslTool.parseHost("https://example.com:8443/path"))
        assertNull(SslTool.parseHost(""))
    }
}

class OgParseTest {
    @Test
    fun parsesMetaAndResolvesImage() {
        val html = """
            <html><head>
            <title>Page title</title>
            <meta property="og:title" content="OG Title">
            <meta property="og:description" content="Desc">
            <meta property="og:image" content="/img/cover.png">
            <meta name="twitter:card" content="summary_large_image">
            <link rel="canonical" href="/page">
            </head><body></body></html>
        """.trimIndent()
        val parsed = OgTool.parseHtml(html, "https://example.com/page")
        assertEquals("OG Title", parsed.title)
        assertEquals("https://example.com/img/cover.png", parsed.imageUrl)
        assertTrue(parsed.fields.any { it.key == "og:title" && it.value == "OG Title" })
        assertTrue(parsed.fields.any { it.key == "twitter:card" && it.value == "summary_large_image" })
        assertTrue(parsed.fields.any { it.key == "canonical" && it.value == "https://example.com/page" })
        assertTrue(parsed.warnings.isEmpty())
    }

    @Test
    fun warnsWhenTagsMissing() {
        val parsed = OgTool.parseHtml("<html><head><title>No tags</title></head><body>x</body></html>", "https://example.com/")
        assertEquals("No tags", parsed.title)
        assertNull(parsed.imageUrl)
        assertTrue(parsed.warnings.any { it.contains("og:title") })
        assertTrue(parsed.warnings.any { it.contains("og:image") })
    }
}
