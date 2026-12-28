package ru.koleboshin.tools.ui.tools

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ru.koleboshin.tools.core.IdnTool
import ru.koleboshin.tools.ui.EuButton
import ru.koleboshin.tools.ui.EuNote
import ru.koleboshin.tools.ui.EuResultBlock
import ru.koleboshin.tools.ui.EuTextField
import ru.koleboshin.tools.ui.ToolScaffold
import ru.koleboshin.tools.ui.rememberCopy

@Composable
fun PunycodeScreen(onBack: () -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    var ascii by rememberSaveable { mutableStateOf("") }
    var unicode by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf("") }
    val copy = rememberCopy()

    ToolScaffold("Punycode", "IDN", onBack) {
        EuTextField(input, { input = it }, placeholder = "пример.рф", label = "Домен")
        Spacer(Modifier.height(10.dp))
        EuButton("Преобразовать", modifier = Modifier.fillMaxWidth()) {
            val a = IdnTool.toAscii(input)
            if (!a.ok) {
                error = a.error
                ascii = ""
                unicode = ""
            } else {
                val u = IdnTool.toUnicode(input)
                error = ""
                ascii = a.value
                unicode = if (u.ok) u.value else ""
            }
        }
        if (error.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            EuNote(error, Color(0xFFFF877D))
        }
        if (ascii.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            EuResultBlock("ASCII (Punycode)", ascii) { copy(ascii) }
        }
        if (unicode.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            EuResultBlock("Unicode", unicode) { copy(unicode) }
        }
        Spacer(Modifier.height(14.dp))
        EuNote("Домены с кириллицей в DNS хранятся в Punycode-виде (xn--…). Приложение переводит имя туда и обратно.")
        Spacer(Modifier.height(20.dp))
    }
}
