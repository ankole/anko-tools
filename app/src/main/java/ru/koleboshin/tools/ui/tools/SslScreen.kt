package ru.koleboshin.tools.ui.tools

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.koleboshin.tools.net.SslOutcome
import ru.koleboshin.tools.net.SslTool
import ru.koleboshin.tools.ui.Eu
import ru.koleboshin.tools.ui.EuButton
import ru.koleboshin.tools.ui.EuNote
import ru.koleboshin.tools.ui.EuPanel
import ru.koleboshin.tools.ui.EuTextField
import ru.koleboshin.tools.ui.JuraFamily
import ru.koleboshin.tools.ui.MonoFamily
import ru.koleboshin.tools.ui.OswaldFamily
import ru.koleboshin.tools.ui.ToolScaffold

@Composable
fun SslScreen(onBack: () -> Unit) {
    var host by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf<SslOutcome?>(null) }
    val scope = rememberCoroutineScope()

    ToolScaffold("SSL-сертификат", "TLS", onBack) {
        EuTextField(host, { host = it; outcome = null }, placeholder = "example.com", label = "Домен (можно с https://)")
        Spacer(Modifier.height(10.dp))
        EuButton(
            text = if (loading) "Проверяю…" else "Проверить",
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading
        ) {
            if (loading) return@EuButton
            loading = true
            scope.launch {
                outcome = SslTool.check(host)
                loading = false
            }
        }

        val result = outcome
        if (result == null) {
            Spacer(Modifier.height(14.dp))
            EuNote("Подключается к порту 443 по TLS, проверяет сертификат (срок, издатель, цепочку) и показывает версию TLS и шифр. Соединение идёт напрямую с телефона.")
        } else {
            Spacer(Modifier.height(12.dp))
            when (result) {
                is SslOutcome.Err -> EuPanel {
                    Text(result.message, fontFamily = JuraFamily, fontSize = 14.sp, lineHeight = 20.sp, color = Eu.ErrorText)
                }
                is SslOutcome.Ok -> {
                    val leaf = result.certs.first()
                    EuPanel(modifier = Modifier.padding(bottom = 8.dp)) {
                        Text(
                            text = if (result.warnings.isEmpty()) "СОЕДИНЕНИЕ ЗАЩИЩЕНО" else "СЕРТИФИКАТ ТРЕБУЕТ ВНИМАНИЯ",
                            fontFamily = MonoFamily,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            color = if (result.warnings.isEmpty()) Eu.Mint else Eu.Accent
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(result.host, fontFamily = OswaldFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = Eu.Ink)
                        Spacer(Modifier.height(4.dp))
                        Text("${result.tlsVersion} · ${result.cipher}", fontFamily = MonoFamily, fontSize = 11.sp, color = Eu.Muted)
                        result.warnings.forEach { warning ->
                            Spacer(Modifier.height(6.dp))
                            Text(warning, fontFamily = JuraFamily, fontSize = 14.sp, color = Eu.Accent)
                        }
                    }
                    EuPanel(modifier = Modifier.padding(bottom = 8.dp)) {
                        Text("СЕРТИФИКАТ", fontFamily = MonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = Eu.Muted)
                        Spacer(Modifier.height(6.dp))
                        CertRow("Кому выдан", leaf.subject)
                        CertRow("Кем выдан", leaf.issuer)
                        CertRow("Действует с", leaf.validFrom)
                        CertRow("Действует до", leaf.validTo)
                        CertRow("Осталось дней", leaf.daysLeft.toString())
                        CertRow("Подпись", leaf.signature)
                        CertRow("Серийный номер", leaf.serial)
                    }
                    if (leaf.sans.isNotEmpty()) {
                        EuPanel(modifier = Modifier.padding(bottom = 8.dp)) {
                            Text("ДОМЕНЫ В СЕРТИФИКАТЕ (SAN)", fontFamily = MonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = Eu.Muted)
                            Spacer(Modifier.height(4.dp))
                            SelectionContainer {
                                Text(leaf.sans.joinToString("\n"), fontFamily = MonoFamily, fontSize = 12.sp, lineHeight = 18.sp, color = Eu.Ink)
                            }
                        }
                    }
                    if (result.certs.size > 1) {
                        EuPanel {
                            Text("ЦЕПОЧКА", fontFamily = MonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = Eu.Muted)
                            Spacer(Modifier.height(4.dp))
                            result.certs.drop(1).forEachIndexed { index, cert ->
                                Text("${index + 1}. ${cert.subject}", fontFamily = MonoFamily, fontSize = 11.sp, lineHeight = 16.sp, color = Eu.Ink)
                                Spacer(Modifier.height(3.dp))
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        EuNote("Проверяется сертификат, который сервер отдаёт на порту 443. Доверие цепочке и совпадение имени проверяет системное хранилище Android.")
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun CertRow(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(bottom = 5.dp)) {
        Text(label.uppercase(), fontFamily = MonoFamily, fontSize = 9.5.sp, letterSpacing = 0.8.sp, color = Eu.Muted)
        SelectionContainer {
            Text(value, fontFamily = MonoFamily, fontSize = 12.sp, lineHeight = 17.sp, color = Eu.Ink)
        }
    }
}
