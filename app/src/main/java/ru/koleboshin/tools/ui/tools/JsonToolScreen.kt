package ru.koleboshin.tools.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.koleboshin.tools.core.JsonOutcome
import ru.koleboshin.tools.core.JsonTool
import ru.koleboshin.tools.ui.Eu
import ru.koleboshin.tools.ui.EuButton
import ru.koleboshin.tools.ui.EuNote
import ru.koleboshin.tools.ui.EuPanel
import ru.koleboshin.tools.ui.EuSelect
import ru.koleboshin.tools.ui.EuTextField
import ru.koleboshin.tools.ui.JuraFamily
import ru.koleboshin.tools.ui.OswaldFamily
import ru.koleboshin.tools.ui.ToolScaffold
import ru.koleboshin.tools.ui.rememberCopy

private val ErrorColor = Color(0xFFFF877D)

@Composable
fun JsonToolScreen(onBack: () -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    var indent by rememberSaveable { mutableIntStateOf(0) }
    var message by rememberSaveable { mutableStateOf("") }
    var ok by rememberSaveable { mutableStateOf(true) }
    val copy = rememberCopy()
    val indents = listOf("2 пробела", "4 пробела", "табуляция")
    val unit = when (indent) {
        0 -> "  "
        1 -> "    "
        else -> "\t"
    }

    fun showError(r: JsonOutcome.Err) {
        ok = false
        message = "Ошибка: ${r.message} (строка ${r.line}, столбец ${r.column})"
    }

    ToolScaffold("JSON-валидатор", "JSON", onBack) {
        EuTextField(
            value = input,
            onValueChange = { input = it; message = "" },
            placeholder = "{\"name\": \"koleboshin.ru\"}",
            label = "JSON",
            singleLine = false,
            minHeight = 180.dp
        )
        Spacer(Modifier.height(10.dp))
        EuSelect(indents, indent, { indent = it }, label = "Отступ")
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EuButton("Проверить", modifier = Modifier.weight(1f), fontSize = 13) {
                when (val r = JsonTool.parse(input)) {
                    is JsonOutcome.Ok -> {
                        ok = true
                        message = "JSON корректен · ключей: ${r.stats.keys} · глубина: ${r.stats.depth} · символов: ${r.stats.chars}"
                    }
                    is JsonOutcome.Err -> showError(r)
                }
            }
            EuButton("Форматировать", modifier = Modifier.weight(1f), primary = false, fontSize = 13) {
                when (val r = JsonTool.parse(input)) {
                    is JsonOutcome.Ok -> {
                        input = JsonTool.format(r.value, unit)
                        ok = true
                        message = "Отформатировано"
                    }
                    is JsonOutcome.Err -> showError(r)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EuButton("Сжать", modifier = Modifier.weight(1f), primary = false, fontSize = 13) {
                when (val r = JsonTool.parse(input)) {
                    is JsonOutcome.Ok -> {
                        input = JsonTool.minify(r.value)
                        ok = true
                        message = "Сжато в одну строку"
                    }
                    is JsonOutcome.Err -> showError(r)
                }
            }
            EuButton("Копировать", modifier = Modifier.weight(1f), primary = false, fontSize = 13) {
                if (input.isNotEmpty()) {
                    copy(input)
                    ok = true
                    message = "Скопировано в буфер обмена"
                }
            }
            EuButton("Очистить", modifier = Modifier.weight(1f), primary = false, fontSize = 13) {
                input = ""
                message = ""
            }
        }

        if (message.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            EuPanel {
                Text(
                    text = message,
                    fontFamily = JuraFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = if (ok) Eu.Mint else ErrorColor
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        EuNote("Проверка выполняется на устройстве — данные никуда не отправляются.")
        Spacer(Modifier.height(14.dp))
        Text("ЧТО ПРОВЕРЯЕТСЯ", fontFamily = OswaldFamily, fontSize = 15.sp, color = Eu.Ink)
        Spacer(Modifier.height(4.dp))
        Text(
            "Синтаксис по RFC 8259: двойные кавычки, без висячих запятых и комментариев, числа без ведущих нулей. При ошибке показываются строка и столбец.",
            fontFamily = JuraFamily,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = Eu.Muted
        )
        Spacer(Modifier.height(20.dp))
    }
}
