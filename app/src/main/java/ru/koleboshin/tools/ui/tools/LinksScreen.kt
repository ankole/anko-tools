package ru.koleboshin.tools.ui.tools

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.koleboshin.tools.core.SocialLinks
import ru.koleboshin.tools.ui.Eu
import ru.koleboshin.tools.ui.EuButton
import ru.koleboshin.tools.ui.EuNote
import ru.koleboshin.tools.ui.EuPanel
import ru.koleboshin.tools.ui.EuTextField
import ru.koleboshin.tools.ui.JuraFamily
import ru.koleboshin.tools.ui.MonoFamily
import ru.koleboshin.tools.ui.OswaldFamily
import ru.koleboshin.tools.ui.ToolScaffold
import ru.koleboshin.tools.ui.rememberCopy

private val MESSENGERS = setOf("Telegram", "WhatsApp", "Viber", "Skype")

@Composable
fun LinksScreen(onBack: () -> Unit) {
    var nick by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    val copy = rememberCopy()
    val result = remember(nick, phone) { SocialLinks.build(nick, phone) }
    val invalidPhone = phone.isNotBlank() && result.phone.isEmpty()

    ToolScaffold("Ссылки на соцсети", "LINKS", onBack) {
        EuTextField(nick, { nick = it }, placeholder = "ankole", label = "Ник / имя профиля")
        Spacer(Modifier.height(8.dp))
        EuTextField(phone, { phone = it }, placeholder = "+7 900 123-45-67", label = "Телефон", keyboardType = KeyboardType.Phone)
        if (invalidPhone) {
            Spacer(Modifier.height(6.dp))
            EuNote("Не похоже на российский номер: нужно 11 цифр (7… или 8…)", Color(0xFFFF877D))
        }

        if (result.links.isEmpty()) {
            Spacer(Modifier.height(14.dp))
            EuNote("Введите ник или телефон — готовые ссылки появятся здесь.")
        } else {
            val messengers = result.links.filter { it.platform in MESSENGERS }
            val social = result.links.filter { it.platform !in MESSENGERS }
            if (messengers.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                EuNote("МЕССЕНДЖЕРЫ", Eu.Accent)
                messengers.forEach { LinkRow(it, copy) }
            }
            if (social.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                EuNote("СОЦСЕТИ", Eu.Accent)
                social.forEach { LinkRow(it, copy) }
            }
        }

        Spacer(Modifier.height(16.dp))
        EuNote("ЕСЛИ ССЫЛКИ НЕТ", Eu.Accent)
        result.notes.forEach { note ->
            EuPanel(modifier = Modifier.padding(top = 8.dp)) {
                Text(note.name, fontFamily = OswaldFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Eu.Ink)
                Spacer(Modifier.height(4.dp))
                Text(note.text, fontFamily = JuraFamily, fontSize = 13.5.sp, lineHeight = 20.sp, color = Eu.Muted)
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun LinkRow(link: SocialLinks.Link, copy: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).border(1.dp, Eu.BorderSoft).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(link.platform, fontFamily = OswaldFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Eu.Ink)
            Text(link.url, fontFamily = MonoFamily, fontSize = 12.sp, color = Eu.Muted)
        }
        EuButton("Копировать", primary = false, height = 34.dp, fontSize = 11) { copy(link.url) }
    }
}
