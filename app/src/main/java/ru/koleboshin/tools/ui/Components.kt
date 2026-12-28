package ru.koleboshin.tools.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Прямоугольник со срезанными углами (как clip-path на сайте). */
class CutShape(
    private val cut: Dp = 10.dp,
    private val cutTopLeft: Boolean = false,
    private val cutTopRight: Boolean = true,
    private val cutBottomLeft: Boolean = true,
    private val cutBottomRight: Boolean = false
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val c = with(density) { cut.toPx() }.coerceAtMost(minOf(size.width, size.height) / 3f)
        val path = Path()
        if (cutTopLeft) {
            path.moveTo(0f, c)
            path.lineTo(c, 0f)
        } else {
            path.moveTo(0f, 0f)
        }
        if (cutTopRight) {
            path.lineTo(size.width - c, 0f)
            path.lineTo(size.width, c)
        } else {
            path.lineTo(size.width, 0f)
        }
        if (cutBottomRight) {
            path.lineTo(size.width, size.height - c)
            path.lineTo(size.width - c, size.height)
        } else {
            path.lineTo(size.width, size.height)
        }
        if (cutBottomLeft) {
            path.lineTo(c, size.height)
            path.lineTo(0f, size.height - c)
        } else {
            path.lineTo(0f, size.height)
        }
        path.close()
        return Outline.Generic(path)
    }
}

val ButtonCutShape = CutShape(10.dp, cutTopLeft = false, cutTopRight = true, cutBottomLeft = true, cutBottomRight = false)
val CardCutShape = CutShape(14.dp, cutTopLeft = false, cutTopRight = false, cutBottomLeft = false, cutBottomRight = true)

@Composable
fun EuButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    height: Dp = 48.dp,
    fontSize: Int = 14,
    onClick: () -> Unit
) {
    val shape = if (primary) ButtonCutShape else RectangleShape
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (primary) Eu.Accent else Color.Transparent)
            .border(1.dp, if (primary) Eu.Accent else Eu.Border, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(),
            fontFamily = OswaldFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSize.sp,
            letterSpacing = 0.8.sp,
            color = if (primary) Eu.AccentInk else Eu.Accent,
            maxLines = 1
        )
    }
}

@Composable
fun EuTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    label: String? = null,
    singleLine: Boolean = true,
    minHeight: Dp = 50.dp,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Column(modifier) {
        if (label != null) {
            Text(
                text = label.uppercase(),
                fontFamily = MonoFamily,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                color = Eu.Muted,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = TextStyle(fontFamily = MonoFamily, fontSize = 14.sp, lineHeight = 20.sp, color = Eu.Ink),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            cursorBrush = SolidColor(Eu.Accent),
            modifier = Modifier.fillMaxWidth().heightIn(min = minHeight),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minHeight)
                        .background(Eu.Surface.copy(alpha = 0.7f))
                        .border(1.dp, Eu.BorderSoft)
                        .padding(horizontal = 12.dp, vertical = if (singleLine) 0.dp else 10.dp),
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
                ) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            fontFamily = MonoFamily,
                            fontSize = 14.sp,
                            color = Eu.Muted.copy(alpha = 0.45f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    inner()
                }
            }
        )
    }
}

@Composable
fun EuSelect(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    height: Dp = 50.dp
) {
    var expanded by remember { mutableStateOf(false) }
    var widthPx by remember { mutableIntStateOf(0) }
    Column(modifier) {
        if (label != null) {
            Text(
                text = label.uppercase(),
                fontFamily = MonoFamily,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                color = Eu.Muted,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        Box(Modifier.fillMaxWidth().onSizeChanged { widthPx = it.width }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height)
                    .background(Eu.Surface.copy(alpha = 0.7f))
                    .border(1.dp, if (expanded) Eu.Accent else Eu.BorderSoft)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = options.getOrElse(selectedIndex) { "" },
                    fontFamily = MonoFamily,
                    fontSize = 14.sp,
                    color = Eu.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Chevron(open = expanded)
            }
            val widthDp = with(LocalDensity.current) { widthPx.toDp() }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.width(widthDp).background(Eu.Surface).border(1.dp, Eu.Border)
            ) {
                options.forEachIndexed { index, option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = (if (index == selectedIndex) "▸ " else "") + option,
                                fontFamily = MonoFamily,
                                fontSize = 13.sp,
                                color = if (index == selectedIndex) Eu.Accent else Eu.Ink
                            )
                        },
                        onClick = {
                            onSelect(index)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun Chevron(open: Boolean) {
    Canvas(Modifier.size(12.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            if (open) {
                moveTo(w * 0.12f, h * 0.72f)
                lineTo(w * 0.5f, h * 0.30f)
                lineTo(w * 0.88f, h * 0.72f)
            } else {
                moveTo(w * 0.12f, h * 0.30f)
                lineTo(w * 0.5f, h * 0.72f)
                lineTo(w * 0.88f, h * 0.30f)
            }
        }
        drawPath(
            path = path,
            color = Eu.Accent,
            style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Square, join = StrokeJoin.Miter)
        )
    }
}

@Composable
fun EuCheckbox(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    label: String = "",
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.clip(RectangleShape).clickable { onChange(!checked) }.padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(RectangleShape)
                .background(if (checked) Eu.Accent else Eu.Surface.copy(alpha = 0.85f))
                .border(1.dp, if (checked) Eu.Accent else Eu.Border),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Canvas(Modifier.size(14.dp)) {
                    val w = size.width
                    val h = size.height
                    val path = Path().apply {
                        moveTo(w * 0.12f, h * 0.52f)
                        lineTo(w * 0.40f, h * 0.80f)
                        lineTo(w * 0.90f, h * 0.20f)
                    }
                    drawPath(
                        path = path,
                        color = Eu.AccentInk,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Square, join = StrokeJoin.Miter)
                    )
                }
            }
        }
        if (label.isNotEmpty()) {
            Text(
                text = label,
                fontFamily = JuraFamily,
                fontSize = 15.sp,
                color = Eu.Ink,
                modifier = Modifier.padding(start = 10.dp)
            )
        }
    }
}

@Composable
fun EuTopBar() {
    val context = LocalContext.current
    val version = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Eu.Surface)
            .drawBehind {
                drawLine(Eu.Border, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("koleboshin", fontFamily = OswaldFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Eu.Ink)
        Text(".ru", fontFamily = OswaldFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Eu.Accent)
        Spacer(Modifier.width(10.dp))
        Text("新世紀", fontFamily = OswaldFamily, fontSize = 11.sp, color = Eu.Muted)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.size(7.dp).clip(CircleShape).background(Eu.Mint))
        Spacer(Modifier.width(6.dp))
        Text("SYSTEM ONLINE", fontFamily = MonoFamily, fontSize = 10.sp, letterSpacing = 0.8.sp, color = Eu.Muted)
        Spacer(Modifier.weight(1f))
        if (version.isNotEmpty()) {
            Text("v$version", fontFamily = MonoFamily, fontSize = 10.sp, color = Eu.Muted)
        }
    }
}

@Composable
fun ToolScaffold(
    title: String,
    kanji: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxSize().background(Eu.Bg)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(RectangleShape).clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Text("←", fontFamily = MonoFamily, fontSize = 20.sp, color = Eu.Accent)
            }
            Spacer(Modifier.width(4.dp))
            Text(kanji, fontFamily = OswaldFamily, fontSize = 14.sp, color = Eu.Accent, modifier = Modifier.padding(end = 8.dp))
            Text(
                text = title.uppercase(),
                fontFamily = OswaldFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                color = Eu.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            content = content
        )
    }
}

@Composable
fun EuPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardCutShape)
            .background(Brush.verticalGradient(listOf(Eu.Surface2, Eu.Surface)))
            .border(1.dp, Eu.BorderSoft, CardCutShape)
            .padding(14.dp),
        content = content
    )
}

@Composable
fun EuNote(text: String, color: Color = Eu.Muted, modifier: Modifier = Modifier) {
    Text(text = text, fontFamily = MonoFamily, fontSize = 11.sp, lineHeight = 16.sp, color = color, modifier = modifier)
}

@Composable
fun EuResultBlock(label: String, value: String, modifier: Modifier = Modifier, onCopy: () -> Unit) {
    EuPanel(modifier) {
        Text(label.uppercase(), fontFamily = MonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = Eu.Muted)
        Spacer(Modifier.height(6.dp))
        SelectionContainer {
            Text(value, fontFamily = MonoFamily, fontSize = 15.sp, color = Eu.Ink)
        }
        Spacer(Modifier.height(8.dp))
        EuButton("Копировать", modifier = Modifier.fillMaxWidth(), primary = false, height = 38.dp, fontSize = 12, onClick = onCopy)
    }
}

@Composable
fun rememberCopy(): (String) -> Unit {
    val clipboard = LocalClipboardManager.current
    return { text -> clipboard.setText(AnnotatedString(text)) }
}

@Composable
fun SpacedRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = { content() }
    )
}
