package ru.koleboshin.tools.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ToolInfo(
    val id: String,
    val title: String,
    val glyph: String,
    val description: String,
    val kanji: String,
    val online: Boolean = false
)

val APP_TOOLS = listOf(
    ToolInfo("json", "JSON-валидатор", "{ }", "Проверка, форматирование и статистика", "JSON"),
    ToolInfo("punycode", "Punycode", "IDN", "Домен в ASCII и обратно", "IDN"),
    ToolInfo("links", "Ссылки на соцсети", "@", "Ник или номер → готовые ссылки", "LINKS"),
    ToolInfo("spf", "SPF-генератор", "SPF", "Запись для почтовых сервисов и свой IP", "SPF"),
    ToolInfo("dig", "DNS-запросы", "DNS", "A, AAAA, MX, TXT, NS и другие записи", "DNS", online = true),
    ToolInfo("redirect", "Проверка редиректов", "HTTP", "Цепочка перенаправлений адреса", "HTTP", online = true),
    ToolInfo("og", "Open Graph", "OG", "Превью ссылки: заголовок, описание, картинка", "OG", online = true),
    ToolInfo("ssl", "SSL-сертификат", "TLS", "Срок действия, издатель, цепочка, TLS", "TLS", online = true),
    ToolInfo("whois", "WHOIS домена", "WHO", "Регистратор, даты, статус, NS", "WHOIS", online = true),
    ToolInfo("mail", "Почта домена", "MAIL", "MX, SPF, DMARC, DKIM", "MAIL", online = true)
)

@Composable
fun HomeScreen(onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val version = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }
    val offline = APP_TOOLS.count { !it.online }
    val online = APP_TOOLS.count { it.online }
    Column(Modifier.fillMaxSize().background(Eu.Bg)) {
        EuTopBar()
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("工具", fontFamily = OswaldFamily, fontSize = 16.sp, color = Eu.Accent, modifier = Modifier.padding(end = 8.dp, bottom = 2.dp))
                Text("ИНСТРУМЕНТЫ", fontFamily = OswaldFamily, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, color = Eu.Ink, letterSpacing = 0.4.sp)
            }
            Spacer(Modifier.height(2.dp))
            Text((if (version.isNotEmpty()) "v$version · " else "") + "$offline офлайн · $online с сетью", fontFamily = MonoFamily, fontSize = 10.5.sp, color = Eu.Muted)
            Spacer(Modifier.height(16.dp))

            APP_TOOLS.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { tool ->
                        ToolCard(tool = tool, onOpen = { onOpen(tool.id) }, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
            }

            Spacer(Modifier.height(6.dp))
            EuPanel {
                Text("О ПРИЛОЖЕНИИ", fontFamily = MonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = Eu.Muted)
                Spacer(Modifier.height(6.dp))
                Text(
                    "K-Tools — инструменты koleboshin.ru для телефона. Офлайн-инструменты считают всё на устройстве. Сетевым (DNS, редиректы, Open Graph, SSL, WHOIS, почта домена) нужен интернет — запросы идут напрямую с телефона к проверяемым сайтам, без промежуточных серверов.",
                    fontFamily = JuraFamily,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = Eu.Ink
                )
                Spacer(Modifier.height(8.dp))
                EuNote("Дальше: изображения, валидаторы, история проверок.")
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ToolCard(tool: ToolInfo, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(CardCutShape)
            .background(Brush.verticalGradient(listOf(Eu.Surface2, Eu.Surface)))
            .border(1.dp, Eu.BorderSoft, CardCutShape)
            .drawBehind {
                val s = 10.dp.toPx()
                val stroke = 1.5.dp.toPx()
                drawLine(Eu.Accent, Offset(0f, 0f), Offset(s, 0f), stroke)
                drawLine(Eu.Accent, Offset(0f, 0f), Offset(0f, s), stroke)
                drawLine(Eu.Accent, Offset(size.width, 0f), Offset(size.width - s, 0f), stroke)
                drawLine(Eu.Accent, Offset(size.width, 0f), Offset(size.width, s), stroke)
            }
            .clickable(onClick = onOpen)
            .padding(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RectangleShape)
                    .background(Eu.Surface.copy(alpha = 0.85f))
                    .border(1.dp, Eu.Border),
                contentAlignment = Alignment.Center
            ) {
                Text(tool.glyph, fontFamily = MonoFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Eu.Accent)
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = if (tool.online) "СЕТЬ" else "ОФЛАЙН",
                fontFamily = MonoFamily,
                fontSize = 8.5.sp,
                letterSpacing = 0.8.sp,
                color = if (tool.online) Eu.Accent else Eu.Muted,
                modifier = Modifier.border(1.dp, Eu.BorderSoft).padding(horizontal = 5.dp, vertical = 2.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(tool.title, fontFamily = OswaldFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = Eu.Ink)
        Spacer(Modifier.height(4.dp))
        Text(tool.description, fontFamily = JuraFamily, fontSize = 12.5.sp, lineHeight = 17.sp, color = Eu.Muted)
    }
}
