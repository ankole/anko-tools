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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.koleboshin.tools.net.DnsOutcome
import ru.koleboshin.tools.net.DnsTool
import ru.koleboshin.tools.ui.Eu
import ru.koleboshin.tools.ui.EuButton
import ru.koleboshin.tools.ui.EuNote
import ru.koleboshin.tools.ui.EuPanel
import ru.koleboshin.tools.ui.EuSelect
import ru.koleboshin.tools.ui.EuTextField
import ru.koleboshin.tools.ui.JuraFamily
import ru.koleboshin.tools.ui.MonoFamily
import ru.koleboshin.tools.ui.ToolScaffold

@Composable
fun DnsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var domain by rememberSaveable { mutableStateOf("") }
    var typeIndex by rememberSaveable { mutableIntStateOf(0) }
    var server by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf<DnsOutcome?>(null) }
    val scope = rememberCoroutineScope()

    ToolScaffold("DNS-запросы", "DNS", onBack) {
        EuTextField(domain, { domain = it; outcome = null }, placeholder = "example.com", label = "Домен")
        Spacer(Modifier.height(8.dp))
        EuSelect(DnsTool.TYPE_OPTIONS, typeIndex, { typeIndex = it }, label = "Тип записи")
        Spacer(Modifier.height(8.dp))
        EuTextField(server, { server = it }, placeholder = "системный (или 1.1.1.1)", label = "DNS-сервер")
        Spacer(Modifier.height(10.dp))
        EuButton(
            text = if (loading) "Запрашиваю…" else "Запросить",
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading
        ) {
            if (loading) return@EuButton
            loading = true
            val typeOption = DnsTool.TYPE_OPTIONS[typeIndex]
            val systemServers = DnsTool.systemServers(context)
            scope.launch {
                outcome = DnsTool.lookup(domain, typeOption, server, systemServers)
                loading = false
            }
        }

        val result = outcome
        if (result == null) {
            Spacer(Modifier.height(14.dp))
            EuNote("Запрос идёт напрямую с телефона к DNS-серверу: системному, указанному в поле или резервному (1.1.1.1, 8.8.8.8).")
        } else {
            Spacer(Modifier.height(12.dp))
            when (result) {
                is DnsOutcome.Err -> EuPanel {
                    Text(result.message, fontFamily = JuraFamily, fontSize = 14.sp, lineHeight = 20.sp, color = Eu.ErrorText)
                    if (result.detail.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        EuNote(result.detail)
                    }
                }
                is DnsOutcome.Ok -> {
                    EuNote("Сервер: ${result.server} · ${result.elapsedMs} мс")
                    Spacer(Modifier.height(8.dp))
                    if (result.rows.isEmpty()) {
                        EuPanel {
                            Text("Записей этого типа не найдено", fontFamily = JuraFamily, fontSize = 14.sp, color = Eu.Muted)
                        }
                    } else {
                        result.rows.groupBy { it.type }.forEach { (type, rows) ->
                            EuPanel(modifier = Modifier.padding(bottom = 8.dp)) {
                                Text(type, fontFamily = MonoFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.sp, color = Eu.Accent)
                                Spacer(Modifier.height(4.dp))
                                SelectionContainer {
                                    Column {
                                        rows.forEach { row ->
                                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                                Text(
                                                    text = row.value,
                                                    fontFamily = MonoFamily,
                                                    fontSize = 13.5.sp,
                                                    lineHeight = 19.sp,
                                                    color = Eu.Ink,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text("TTL ${row.ttl}", fontFamily = MonoFamily, fontSize = 10.sp, color = Eu.Muted)
                                            }
                                            Spacer(Modifier.height(2.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        EuNote("В «Все основные» входят A, AAAA, CNAME, MX, TXT, NS, SOA и CAA. Для домена с кириллицей введите его в Unicode или Punycode.")
        Spacer(Modifier.height(20.dp))
    }
}
