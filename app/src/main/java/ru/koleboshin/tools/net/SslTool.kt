package ru.koleboshin.tools.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.security.cert.X509Certificate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class CertInfo(
    val subject: String,
    val issuer: String,
    val validFrom: String,
    val validTo: String,
    val daysLeft: Long,
    val serial: String,
    val signature: String,
    val sans: List<String>
)

sealed interface SslOutcome {
    data class Ok(
        val host: String,
        val tlsVersion: String,
        val cipher: String,
        val certs: List<CertInfo>,
        val warnings: List<String>
    ) : SslOutcome

    data class Err(val message: String) : SslOutcome
}

object SslTool {
    private val dateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    fun parseHost(raw: String): Pair<String, Int>? {
        val value = raw.trim()
        if (value.isEmpty()) return null
        val withScheme = if (value.contains("://")) value else "https://$value"
        val url = withScheme.toHttpUrlOrNull() ?: return null
        val port = if (url.scheme == "http" && url.port == 80) 443 else url.port
        return url.host to port
    }

    suspend fun check(rawInput: String): SslOutcome = withContext(Dispatchers.IO) {
        val parsed = parseHost(rawInput) ?: return@withContext SslOutcome.Err("Введите домен, например example.com")
        val (host, port) = parsed
        val portPart = if (port == 443) "" else ":$port"
        val url = "https://$host$portPart/"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", NetCommon.USER_AGENT)
            .header("Accept", "*/*")
            .get()
            .build()
        try {
            NetCommon.noRedirectClient.newCall(request).execute().use { response ->
                val handshake = response.handshake
                    ?: return@withContext SslOutcome.Err("Сервер не установил TLS-соединение (порт не HTTPS?)")
                val certs = handshake.peerCertificates.mapNotNull { cert ->
                    (cert as? X509Certificate)?.let { certInfo(it) }
                }
                if (certs.isEmpty()) return@withContext SslOutcome.Err("Сервер не предъявил X.509-сертификат")
                val warnings = mutableListOf<String>()
                val leaf = certs.first()
                when {
                    leaf.daysLeft < 0 -> warnings += "Сертификат истёк ${-leaf.daysLeft} дн. назад"
                    leaf.daysLeft < 14 -> warnings += "Сертификат истекает через ${leaf.daysLeft} дн."
                    leaf.daysLeft < 30 -> warnings += "Срок действия меньше 30 дней"
                }
                SslOutcome.Ok(
                    host = if (port == 443) host else "$host:$port",
                    tlsVersion = handshake.tlsVersion.javaName,
                    cipher = handshake.cipherSuite.javaName,
                    certs = certs,
                    warnings = warnings
                )
            }
        } catch (e: javax.net.ssl.SSLHandshakeException) {
            SslOutcome.Err("Ошибка TLS: ${e.message ?: "рукопожатие не удалось"}")
        } catch (e: java.net.UnknownHostException) {
            SslOutcome.Err("Не удалось найти домен: $host")
        } catch (e: Exception) {
            SslOutcome.Err("Не удалось подключиться: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private fun certInfo(cert: X509Certificate): CertInfo {
        val zone = ZoneId.systemDefault()
        val days = (cert.notAfter.time - System.currentTimeMillis()) / 86_400_000L
        val sans = try {
            cert.subjectAlternativeNames?.mapNotNull { entry ->
                val type = entry.getOrNull(0) as? Int
                val value = entry.getOrNull(1) as? String
                if ((type == 2 || type == 7) && value != null) value else null
            } ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        return CertInfo(
            subject = cert.subjectDN.name,
            issuer = cert.issuerDN.name,
            validFrom = cert.notBefore.toInstant().atZone(zone).toLocalDate().format(dateFormat),
            validTo = cert.notAfter.toInstant().atZone(zone).toLocalDate().format(dateFormat),
            daysLeft = days,
            serial = cert.serialNumber.toString(16).uppercase(),
            signature = cert.sigAlgName,
            sans = sans
        )
    }
}
