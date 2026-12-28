package ru.koleboshin.tools.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ru.koleboshin.tools.R

object Eu {
    val Bg = Color(0xFF060405)
    val Surface = Color(0xFF0B0607)
    val Surface2 = Color(0xFF12090A)
    val Accent = Color(0xFFF08724)
    val AccentInk = Color(0xFF060405)
    val Ink = Color(0xFFF4E8DC)
    val Muted = Color(0x9EF4E8DC)
    val Mint = Color(0xFF5EE39B)
    val Alert = Color(0xFFE31C18)
    val Border = Color(0x80F08724)
    val BorderSoft = Color(0x3DF08724)
    val ErrorText = Color(0xFFFF877D)
}

val OswaldFamily = FontFamily(
    Font(R.font.oswald_600, FontWeight.SemiBold),
    Font(R.font.oswald_700, FontWeight.Bold)
)

val JuraFamily = FontFamily(
    Font(R.font.jura_400, FontWeight.Normal),
    Font(R.font.jura_600, FontWeight.SemiBold)
)

val MonoFamily = FontFamily(
    Font(R.font.jetbrains_mono_400, FontWeight.Normal),
    Font(R.font.jetbrains_mono_700, FontWeight.Bold)
)

private val EuColors = darkColorScheme(
    primary = Eu.Accent,
    onPrimary = Eu.AccentInk,
    secondary = Eu.Mint,
    onSecondary = Eu.AccentInk,
    background = Eu.Bg,
    onBackground = Eu.Ink,
    surface = Eu.Surface,
    onSurface = Eu.Ink,
    surfaceVariant = Eu.Surface2,
    onSurfaceVariant = Eu.Muted,
    outline = Eu.Border,
    error = Eu.Alert,
    onError = Eu.Ink
)

private val EuTypography = Typography(
    titleLarge = TextStyle(fontFamily = OswaldFamily, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, letterSpacing = 0.4.sp, color = Eu.Ink),
    titleMedium = TextStyle(fontFamily = OswaldFamily, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, letterSpacing = 0.2.sp, color = Eu.Ink),
    titleSmall = TextStyle(fontFamily = OswaldFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Eu.Ink),
    bodyLarge = TextStyle(fontFamily = JuraFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp, color = Eu.Ink),
    bodyMedium = TextStyle(fontFamily = JuraFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp, color = Eu.Ink),
    bodySmall = TextStyle(fontFamily = JuraFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp, color = Eu.Muted),
    labelLarge = TextStyle(fontFamily = OswaldFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 1.sp, color = Eu.Accent),
    labelMedium = TextStyle(fontFamily = MonoFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, letterSpacing = 0.6.sp, color = Eu.Muted),
    labelSmall = TextStyle(fontFamily = MonoFamily, fontWeight = FontWeight.Normal, fontSize = 10.5.sp, letterSpacing = 1.sp, color = Eu.Muted)
)

@Composable
fun KoleboshinTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EuColors,
        typography = EuTypography,
        content = content
    )
}
