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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.koleboshin.tools.net.DnsTool
import ru.koleboshin.tools.net.MailCheck
import ru.koleboshin.tools.net.MailOutcome
import ru.koleboshin.tools.net.MailTool
import ru.koleboshin.tools.ui.Eu
import ru.koleboshin.tools.ui.EuButton
import ru.koleboshin.tools.ui.EuNote
import ru.koleboshin.tools.ui.EuPanel
import ru.koleboshin.tools.ui.EuTextField
import ru.koleboshin.tools.ui.JuraFamily
import ru.koleboshin.tools.ui.MonoFamily
import ru.koleboshin.tools.ui.ToolScaffold

@Composable
fun MailScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var domain by rememberSaveable { mutableStateOf("") }
    var selector by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf<MailOutcome?>(null) }
    val scope = rememberCoroutineScope()

    ToolScaffold("Почта домена", "MAIL", onBack) {
        EuTextField(domain, { domain = it; outcome = null }, placeholder = "example.ru", label = "Домен")
        Spacer(Modifier.height(8.dp))
        EuTextField(selector, { selector = it }, placeholder = "необязательно: mail, dkim, s1…", label = "Селектор DKIM")
        Spacer(Modifier.height(10.dp))
        EuButton(
            text = if (loading) "Проверяю…" else "Проверить почту домена",
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading
        ) {
            if (loading) return@EuButton
            loading = true
            val systemServers = DnsTool.systemServers(context)
            scope.launch {
                outcome = MailTool.check(domain, selector, systemServers)
                loading = false
            }
        }

        val result = outcome
        if (result == null) {
            Spacer(Modifier.height(14.dp))
            EuNote("Проверяются DNS-записи домена: MX (куда идёт почта), SPF и DMARC в TXT, DKIM по селектору. Если селектор не указан — проверяются частые (mail, default, dkim, google, selector1…).")
        } else {
            Spacer(Modifier.height(12.dp))
            when (result) {
                is MailOutcome.Err -> EuPanel {
                    Text(result.message, fontFamily = JuraFamily, fontSize = 14.sp, lineHeight = 20.sp, color = Eu.ErrorText)
                    if (result.detail.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        EuNote(result.detail)
                    }
                }
                is MailOutcome.Ok -> {
                    EuNote("${result.domain} · ${result.elapsedMs} мс")
                    Spacer(Modifier.height(8.dp))
                    result.checks.forEach { check ->
                        MailCheckPanel(check)
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        EuNote("Запросы идут напрямую с телефона к DNS-серверам провайдера. Наличие записи ещё не гарантирует доставку — проверьте письмом.")
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun MailCheckPanel(check: MailCheck) {
    EuPanel {
        Text(check.title.uppercase(), fontFamily = MonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = Eu.Muted)
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (check.ok) "ЕСТЬ" else "НЕТ",
            fontFamily = MonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            color = if (check.ok) Eu.Accent else Eu.ErrorText
        )
        if (check.records.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            SelectionContainer {
                Column {
                    check.records.forEach { record ->
                        Text(record, fontFamily = MonoFamily, fontSize = 12.5.sp, lineHeight = 18.sp, color = Eu.Ink)
                        Spacer(Modifier.height(3.dp))
                    }
                }
            }
        }
        if (check.note.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(check.note, fontFamily = JuraFamily, fontSize = 13.sp, lineHeight = 18.sp, color = Eu.Muted)
        }
    }
}
