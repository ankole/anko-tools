package ru.koleboshin.tools

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ru.koleboshin.tools.ui.Eu
import ru.koleboshin.tools.ui.HomeScreen
import ru.koleboshin.tools.ui.KoleboshinTheme
import ru.koleboshin.tools.ui.tools.DnsScreen
import ru.koleboshin.tools.ui.tools.JsonToolScreen
import ru.koleboshin.tools.ui.tools.LinksScreen
import ru.koleboshin.tools.ui.tools.OgScreen
import ru.koleboshin.tools.ui.tools.PunycodeScreen
import ru.koleboshin.tools.ui.tools.RedirectScreen
import ru.koleboshin.tools.ui.tools.SpfScreen
import ru.koleboshin.tools.ui.tools.SslScreen
import ru.koleboshin.tools.ui.tools.WhoisScreen
import ru.koleboshin.tools.ui.tools.MailScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Рисуем под системными полосами (на Android 15 это принудительно), но контент
        // сдвигаем за пределы статус-бара, выреза экрана и клавиатуры.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            KoleboshinTheme {
                KoleboshinApp()
            }
        }
    }
}

@Composable
private fun KoleboshinApp() {
    var screen by rememberSaveable { mutableStateOf("home") }
    BackHandler(enabled = screen != "home") { screen = "home" }
    Box(Modifier.fillMaxSize().background(Eu.Bg)) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            when (screen) {
                "json" -> JsonToolScreen(onBack = { screen = "home" })
                "punycode" -> PunycodeScreen(onBack = { screen = "home" })
                "links" -> LinksScreen(onBack = { screen = "home" })
                "spf" -> SpfScreen(onBack = { screen = "home" })
                "dig" -> DnsScreen(onBack = { screen = "home" })
                "redirect" -> RedirectScreen(onBack = { screen = "home" })
                "og" -> OgScreen(onBack = { screen = "home" })
                "ssl" -> SslScreen(onBack = { screen = "home" })
                "whois" -> WhoisScreen(onBack = { screen = "home" })
                "mail" -> MailScreen(onBack = { screen = "home" })
                else -> HomeScreen(onOpen = { screen = it })
            }
        }
    }
}
