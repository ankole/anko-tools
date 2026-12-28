package ru.koleboshin.tools.ui.tools

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.koleboshin.tools.core.SpfGenerator
import ru.koleboshin.tools.ui.Eu
import ru.koleboshin.tools.ui.EuButton
import ru.koleboshin.tools.ui.EuCheckbox
import ru.koleboshin.tools.ui.EuNote
import ru.koleboshin.tools.ui.EuPanel
import ru.koleboshin.tools.ui.EuSelect
import ru.koleboshin.tools.ui.EuTextField
import ru.koleboshin.tools.ui.MonoFamily
import ru.koleboshin.tools.ui.ToolScaffold
import ru.koleboshin.tools.ui.rememberCopy

@Composable
fun SpfScreen(onBack: () -> Unit) {
    var ips by rememberSaveable { mutableStateOf("") }
    var yandex by rememberSaveable { mutableStateOf(true) }
    var mailru by rememberSaveable { mutableStateOf(false) }
    var qualifier by rememberSaveable { mutableIntStateOf(0) }
    val qualifiers = listOf("~all — softfail (рекомендуется)", "-all — жёстко отклонять", "?all — нейтрально")
    val qValues = listOf("~all", "-all", "?all")
    val copy = rememberCopy()
    val out = remember(ips, yandex, mailru, qualifier) { SpfGenerator.build(ips, yandex, mailru, qValues[qualifier]) }

    ToolScaffold("SPF-генератор", "SPF", onBack) {
        EuTextField(
            value = ips,
            onValueChange = { ips = it },
            placeholder = "95.79.30.160 (по одному в строке или через запятую)",
            label = "IP-адреса отправителей",
            singleLine = false,
            minHeight = 80.dp
        )
        Spacer(Modifier.height(10.dp))
        EuCheckbox(yandex, { yandex = it }, "Яндекс 360 (include:_spf.yandex.net)")
        EuCheckbox(mailru, { mailru = it }, "VK WorkSpace / Mail.ru (include:_spf.mail.ru)")
        Spacer(Modifier.height(10.dp))
        EuSelect(qualifiers, qualifier, { qualifier = it }, label = "Финальный механизм")
        Spacer(Modifier.height(16.dp))
        EuPanel {
            Text("ЗАПИСЬ TXT ДЛЯ ДОМЕНА @", fontFamily = MonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = Eu.Muted)
            Spacer(Modifier.height(6.dp))
            SelectionContainer {
                Text(out.record, fontFamily = MonoFamily, fontSize = 15.sp, lineHeight = 22.sp, color = Eu.Accent)
            }
            Spacer(Modifier.height(8.dp))
            EuButton("Копировать", modifier = Modifier.fillMaxWidth(), primary = false, height = 38.dp, fontSize = 12) { copy(out.record) }
            Spacer(Modifier.height(6.dp))
            EuNote(out.hint, if (out.invalid.isEmpty()) Eu.Muted else Color(0xFFFF877D))
        }
        Spacer(Modifier.height(14.dp))
        EuNote("v=spf1 перечисляет, каким серверам разрешено отправлять почту от вашего домена. Если запись уже есть — объедините механизмы: двух TXT-записей v=spf1 быть не должно. Проверка получателем ограничена 10 DNS-запросами.")
        Spacer(Modifier.height(20.dp))
    }
}
