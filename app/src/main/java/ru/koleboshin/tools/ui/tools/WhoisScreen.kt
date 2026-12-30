package ru.koleboshin.tools.ui.tools

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.koleboshin.tools.net.WhoisOutcome
import ru.koleboshin.tools.net.WhoisTool
import ru.koleboshin.tools.ui.Eu
import ru.koleboshin.tools.ui.EuButton
import ru.koleboshin.tools.ui.EuNote
import ru.koleboshin.tools.ui.EuPanel
import ru.koleboshin.tools.ui.EuTextField
import ru.koleboshin.tools.ui.JuraFamily
import ru.koleboshin.tools.ui.MonoFamily
import ru.koleboshin.tools.ui.ToolScaffold
import ru.koleboshin.tools.ui.rememberCopy

@Composable
fun WhoisScreen(onBack: () -> Unit) {
    var domain by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf<WhoisOutcome?>(null) }
    val scope = rememberCoroutineScope()
    val copy = rememberCopy()

    ToolScaffold("WHOIS", "WHOIS", onBack) {
        EuTextField(domain, { domain = it; outcome = null }, placeholder = "example.ru", label = "Домен")
        Spacer(Modifier.height(10.dp))
        EuButton(
            text = if (loading) "Запрашиваю…" else "Проверить WHOIS",
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading
        ) {
            if (loading) return@EuButton
            loading = true
            scope.launch {
                outcome = WhoisTool.lookup(domain)
                loading = false
            }
        }

        val result = outcome
        if (result == null) {
            Spacer(Modifier.height(14.dp))
            EuNote("Запрос идёт напрямую с телефона на whois.iana.org и WHOIS-сервер зоны (порт 43). Регистратор, даты, статус и NS-серверы домена.")
        } else {
            Spacer(Modifier.height(12.dp))
            when (result) {
                is WhoisOutcome.Err -> EuPanel {
                    Text(result.message, fontFamily = JuraFamily, fontSize = 14.sp, lineHeight = 20.sp, color = Eu.ErrorText)
                    if (result.detail.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        EuNote(result.detail)
                    }
                }
                is WhoisOutcome.Ok -> {
                    EuNote("${result.domain} · сервер ${result.server} · ${result.elapsedMs} мс")
                    Spacer(Modifier.height(8.dp))
                    if (result.fields.isEmpty()) {
                        EuPanel {
                            Text("WHOIS-ответ получен, но известных полей в нём нет — смотрите текст ниже.", fontFamily = JuraFamily, fontSize = 14.sp, color = Eu.Muted)
                        }
                        Spacer(Modifier.height(8.dp))
                    } else {
                        EuPanel(modifier = Modifier.padding(bottom = 8.dp)) {
                            SelectionContainer {
                                Column {
                                    result.fields.forEach { field ->
                                        Text(field.label.uppercase(), fontFamily = MonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = Eu.Muted)
                                        Text(field.value, fontFamily = MonoFamily, fontWeight = FontWeight.Medium, fontSize = 13.5.sp, lineHeight = 19.sp, color = Eu.Ink)
                                        Spacer(Modifier.height(6.dp))
                                    }
                                }
                            }
                        }
                    }
                    EuPanel {
                        Text("ОТВЕТ WHOIS ЦЕЛИКОМ", fontFamily = MonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = Eu.Muted)
                        Spacer(Modifier.height(6.dp))
                        SelectionContainer {
                            Text(result.raw, fontFamily = MonoFamily, fontSize = 11.5.sp, lineHeight = 16.sp, color = Eu.Ink)
                        }
                        Spacer(Modifier.height(8.dp))
                        EuButton("Копировать ответ", modifier = Modifier.fillMaxWidth(), primary = false, height = 38.dp, fontSize = 12) {
                            copy(result.raw)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        EuNote("WHOIS работает не для всех зон. Если порт 43 закрыт мобильным оператором или Wi-Fi — будет ошибка соединения, попробуйте другую сеть.")
        Spacer(Modifier.height(20.dp))
    }
}
