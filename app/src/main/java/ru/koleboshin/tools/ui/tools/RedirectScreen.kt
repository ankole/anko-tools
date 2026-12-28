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
import ru.koleboshin.tools.net.RedirectOutcome
import ru.koleboshin.tools.net.RedirectTool
import ru.koleboshin.tools.ui.Eu
import ru.koleboshin.tools.ui.EuButton
import ru.koleboshin.tools.ui.EuNote
import ru.koleboshin.tools.ui.EuPanel
import ru.koleboshin.tools.ui.EuResultBlock
import ru.koleboshin.tools.ui.EuTextField
import ru.koleboshin.tools.ui.JuraFamily
import ru.koleboshin.tools.ui.MonoFamily
import ru.koleboshin.tools.ui.ToolScaffold
import ru.koleboshin.tools.ui.rememberCopy

@Composable
fun RedirectScreen(onBack: () -> Unit) {
    var url by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf<RedirectOutcome?>(null) }
    val scope = rememberCoroutineScope()
    val copy = rememberCopy()

    ToolScaffold("Проверка редиректов", "HTTP", onBack) {
        EuTextField(url, { url = it; outcome = null }, placeholder = "http://example.com", label = "Адрес")
        Spacer(Modifier.height(10.dp))
        EuButton(
            text = if (loading) "Проверяю…" else "Проверить",
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading
        ) {
            if (loading) return@EuButton
            loading = true
            scope.launch {
                outcome = RedirectTool.check(url)
                loading = false
            }
        }

        val result = outcome
        if (result == null) {
            Spacer(Modifier.height(14.dp))
            EuNote("Приложение пройдёт по цепочке перенаправлений (301/302/303/307/308) и покажет каждый шаг. Запросы идут напрямую с телефона на указанный адрес.")
        } else {
            Spacer(Modifier.height(12.dp))
            when (result) {
                is RedirectOutcome.Err -> EuPanel {
                    Text(result.message, fontFamily = JuraFamily, fontSize = 14.sp, lineHeight = 20.sp, color = Eu.ErrorText)
                }
                is RedirectOutcome.Ok -> {
                    val transitions = result.hops.size - 1
                    EuNote(
                        if (transitions == 0) "Перенаправлений нет · код ${result.finalStatus}"
                        else "Переходов: $transitions · итоговый код ${result.finalStatus}"
                    )
                    Spacer(Modifier.height(8.dp))
                    EuPanel {
                        result.hops.forEachIndexed { index, hop ->
                            Row(Modifier.fillMaxWidth()) {
                                val color = when {
                                    hop.status in 200..299 -> Eu.Mint
                                    hop.status in 300..399 -> Eu.Accent
                                    else -> Eu.ErrorText
                                }
                                Text(
                                    text = hop.status.toString(),
                                    fontFamily = MonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = color,
                                    modifier = Modifier.width(42.dp)
                                )
                                Column(Modifier.weight(1f)) {
                                    SelectionContainer {
                                        Text(hop.url, fontFamily = MonoFamily, fontSize = 12.5.sp, lineHeight = 18.sp, color = Eu.Ink)
                                    }
                                    val text = RedirectTool.statusText(hop.status)
                                    if (text.isNotEmpty()) {
                                        Text(text, fontFamily = MonoFamily, fontSize = 10.sp, color = Eu.Muted)
                                    }
                                    if (!hop.location.isNullOrBlank()) {
                                        Text("→ ${hop.location}", fontFamily = MonoFamily, fontSize = 11.sp, lineHeight = 16.sp, color = Eu.Accent)
                                    }
                                }
                            }
                            if (index < result.hops.size - 1) {
                                Spacer(Modifier.height(8.dp))
                                Text("↓", fontFamily = MonoFamily, fontSize = 14.sp, color = Eu.Accent, modifier = Modifier.padding(start = 16.dp))
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    EuResultBlock("Итоговый адрес", result.finalUrl) { copy(result.finalUrl) }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        EuNote("Проверяются только http:// и https://. Если схема не указана, подставляется https://.")
        Spacer(Modifier.height(20.dp))
    }
}
