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
import ru.koleboshin.tools.net.OgOutcome
import ru.koleboshin.tools.net.OgTool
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
fun OgScreen(onBack: () -> Unit) {
    var url by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf<OgOutcome?>(null) }
    val scope = rememberCoroutineScope()

    ToolScaffold("Open Graph", "OG", onBack) {
        EuTextField(url, { url = it; outcome = null }, placeholder = "https://example.com/page", label = "Адрес страницы")
        Spacer(Modifier.height(10.dp))
        EuButton(
            text = if (loading) "Проверяю…" else "Проверить",
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading
        ) {
            if (loading) return@EuButton
            loading = true
            scope.launch {
                outcome = OgTool.check(url)
                loading = false
            }
        }

        val result = outcome
        if (result == null) {
            Spacer(Modifier.height(14.dp))
            EuNote("Показывает, как страница выглядит в превью соцсетей и мессенджеров: og:title, og:description, og:image и их размеры. Страница загружается напрямую с телефона.")
        } else {
            Spacer(Modifier.height(12.dp))
            when (result) {
                is OgOutcome.Err -> EuPanel {
                    Text(result.message, fontFamily = JuraFamily, fontSize = 14.sp, lineHeight = 20.sp, color = Eu.ErrorText)
                }
                is OgOutcome.Ok -> {
                    EuNote("HTTP ${result.status} · ${result.finalUrl}")
                    Spacer(Modifier.height(8.dp))
                    EuPanel {
                        Text("ЗАГОЛОВОК", fontFamily = MonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = Eu.Muted)
                        Spacer(Modifier.height(4.dp))
                        SelectionContainer {
                            Text(
                                result.title.ifEmpty { "(пусто)" },
                                fontFamily = JuraFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                                lineHeight = 24.sp,
                                color = Eu.Ink
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    EuPanel {
                        Text("МЕТА-ТЕГИ", fontFamily = MonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = Eu.Muted)
                        Spacer(Modifier.height(6.dp))
                        if (result.fields.isEmpty()) {
                            Text("Мета-теги Open Graph и Twitter Card не найдены", fontFamily = JuraFamily, fontSize = 14.sp, color = Eu.Muted)
                        } else {
                            SelectionContainer {
                                Column {
                                    result.fields.forEach { field ->
                                        Text(field.key, fontFamily = MonoFamily, fontSize = 10.sp, color = Eu.Accent)
                                        Text(field.value, fontFamily = MonoFamily, fontSize = 12.5.sp, lineHeight = 18.sp, color = Eu.Ink)
                                        Spacer(Modifier.height(6.dp))
                                    }
                                }
                            }
                        }
                    }
                    val image = result.image
                    if (image != null) {
                        Spacer(Modifier.height(8.dp))
                        EuPanel {
                            Text("КАРТИНКА OG", fontFamily = MonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = Eu.Muted)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${image.width} × ${image.height} px" + (image.mime?.let { " · $it" } ?: ""),
                                fontFamily = OswaldFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 20.sp,
                                color = Eu.Ink
                            )
                            Spacer(Modifier.height(4.dp))
                            SelectionContainer {
                                Text(image.url, fontFamily = MonoFamily, fontSize = 11.sp, lineHeight = 16.sp, color = Eu.Muted)
                            }
                        }
                    }
                    if (result.warnings.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        EuPanel {
                            Text("ЗАМЕЧАНИЯ", fontFamily = MonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = Eu.Accent)
                            Spacer(Modifier.height(4.dp))
                            result.warnings.forEach { warning ->
                                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                                    Text("·", fontFamily = MonoFamily, fontSize = 14.sp, color = Eu.Accent, modifier = Modifier.width(12.dp))
                                    Text(warning, fontFamily = JuraFamily, fontSize = 13.5.sp, lineHeight = 19.sp, color = Eu.Ink, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(8.dp))
                        EuPanel {
                            Text("Замечаний нет — Open Graph заполнен полностью.", fontFamily = JuraFamily, fontSize = 14.sp, color = Eu.Mint)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        EuNote("Берутся meta og:* и twitter:*. Если og:image не указана, превью в соцсетях будет без картинки.")
        Spacer(Modifier.height(20.dp))
    }
}
