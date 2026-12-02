// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import helium314.keyboard.latin.moduboard.theme.ModuTheme
import helium314.keyboard.latin.moduboard.theme.ModuThemeGradient
import helium314.keyboard.latin.moduboard.theme.ModuThemeJson

/** Converte um hex do `.modutheme` em `Color` do Compose (fallback transparente). */
fun moduThemeColor(hex: String, fallback: Color = Color.Transparent): Color =
    ModuThemeJson.parseColor(hex)?.let { Color(it) } ?: fallback

fun ModuTheme.composeBackground() = moduThemeColor(background, Color(0xFFFAFAFA))
fun ModuTheme.composeKey() = moduThemeColor(keyBackground, Color.White)
fun ModuTheme.composeFunctional() = moduThemeColor(functionalKeyBackground, composeKey())
fun ModuTheme.composeText() = moduThemeColor(textColor, Color(0xFF1E1E1E))
fun ModuTheme.composeHint() = moduThemeColor(hintColor, composeText())
fun ModuTheme.composeAccent() = moduThemeColor(accent, Color(0xFFFF6EA0))
fun ModuTheme.composeBorder() = moduThemeColor(borderColor, composeText())

/**
 * Prévia real das teclas em miniatura: fundo (sólido ou gradiente), barra
 * superior, três fileiras com teclas normais/funcionais/Enter, dicas de canto
 * e o rastro do swipe na cor do accent.
 */
@Composable
fun ModuKeyboardPreview(
    theme: ModuTheme,
    modifier: Modifier = Modifier,
    roundedOuter: Boolean = true,
    hints: Boolean = true,
) {
    val outer = if (roundedOuter) 12.dp else 0.dp
    val gradient = theme.gradient
    val brush = if (gradient != null && gradient.enabled) {
        val start = moduThemeColor(gradient.startColor, theme.composeBackground())
        val end = moduThemeColor(gradient.endColor, theme.composeBackground())
        if (gradient.type == ModuThemeGradient.TYPE_RADIAL) {
            Brush.radialGradient(listOf(start, end))
        } else {
            Brush.linearGradient(listOf(start, end))
        }
    } else {
        Brush.linearGradient(listOf(theme.composeBackground(), theme.composeBackground()))
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(118.dp)
            .clip(RoundedCornerShape(outer))
            .background(brush)
    ) {
        Canvas(Modifier.fillMaxWidth().height(118.dp)) {
            drawKeyboardMock(theme, hints)
        }
    }
}

/** Desenha a maquete do teclado dentro de um [DrawScope]. */
fun DrawScope.drawKeyboardMock(theme: ModuTheme, hints: Boolean = true) {
    val w = size.width
    val h = size.height
    val pad = w * 0.025f
    val radius = (theme.cornerRadius.dp.toPx()).coerceIn(0f, minOf(w, h) * 0.12f)
    val gap = when (theme.gap) {
        ModuTheme.GAP_COMPACT -> w * 0.006f
        ModuTheme.GAP_ROOMY -> w * 0.018f
        else -> w * 0.011f
    }
    val key = theme.composeKey()
    val functional = theme.composeFunctional()
    val accent = theme.composeAccent()
    val textColor = theme.composeText()
    val hintColor = theme.composeHint()
    val border = theme.composeBorder()
    val textSize = (h * 0.135f).coerceAtLeast(6f)

    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        color = textColor.toArgbCompat()
        textAlign = android.graphics.Paint.Align.CENTER
        this.textSize = textSize
        typeface = when (theme.fontStyle) {
            ModuTheme.FONT_MONO -> Typeface.MONOSPACE
            ModuTheme.FONT_ROUNDED -> Typeface.create("sans-serif-rounded", Typeface.NORMAL)
            ModuTheme.FONT_BOLD -> Typeface.DEFAULT_BOLD
            else -> Typeface.DEFAULT
        }
    }
    val hintPaint = android.graphics.Paint().apply {
        isAntiAlias = true
        color = hintColor.toArgbCompat()
        textAlign = android.graphics.Paint.Align.RIGHT
        this.textSize = textSize * 0.55f
    }

    fun radiusFor(style: String): Float = when (style) {
        ModuTheme.STYLE_PILL -> minOf(w, h) * 0.12f
        ModuTheme.STYLE_FLAT -> radius * 0.5f
        ModuTheme.STYLE_RETRO -> minOf(radius, 3.dp.toPx())
        else -> radius
    }

    // barra superior (sugestões / ferramentas)
    val stripTop = pad
    val stripHeight = h * 0.10f
    val stripWidth = w * 0.62f
    drawRoundRect(
        color = functional,
        topLeft = Offset(pad, stripTop),
        size = Size(stripWidth, stripHeight),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(stripHeight / 2f),
    )
    drawRoundRect(
        color = accent,
        topLeft = Offset(pad + stripWidth + gap * 2, stripTop),
        size = Size(w * 0.10f, stripHeight),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(stripHeight / 2f),
        alpha = 0.85f,
    )

    val rows = listOf("qwertyui", "asdfghj", "zxcvbnm")
    val rowHeight = h * 0.165f
    val top = stripTop + stripHeight + h * 0.045f
    val innerPad = w * 0.04f
    val keyRadius = radiusFor(theme.keyStyle)
    val stroke = when (theme.keyStyle) {
        ModuTheme.STYLE_FLAT -> null
        ModuTheme.STYLE_RETRO -> 1.2.dp.toPx()
        ModuTheme.STYLE_GLASS -> 0.8.dp.toPx()
        else -> 0.7.dp.toPx()
    }

    fun drawKey(
        left: Float,
        topY: Float,
        width: Float,
        height: Float,
        fill: Color,
        label: String? = null,
        hint: String? = null,
        labelColor: Color = textColor,
        borderColor: Color? = border,
    ) {
        if (theme.shadow) {
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.22f),
                topLeft = Offset(left, topY + 1.dp.toPx()),
                size = Size(width, height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(keyRadius),
            )
        }
        drawRoundRect(
            color = if (theme.keyStyle == ModuTheme.STYLE_GLASS) fill.copy(alpha = 0.55f) else fill,
            topLeft = Offset(left, topY),
            size = Size(width, height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(keyRadius),
        )
        if (stroke != null && borderColor != null) {
            drawRoundRect(
                color = borderColor.copy(alpha = if (theme.keyStyle == ModuTheme.STYLE_GLASS) 0.35f else 1f),
                topLeft = Offset(left, topY),
                size = Size(width, height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(keyRadius),
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke),
            )
        }
        if (label != null) {
            paint.color = labelColor.toArgbCompat()
            // rótulos longos (123, ⌫, ⇧) precisam de corpo menor para caber na tecla
            paint.textSize = if (label.length > 1) textSize * 0.72f else textSize
            drawContext.canvas.nativeCanvas.drawText(
                label,
                left + width / 2f,
                topY + height / 2f + paint.textSize * 0.36f,
                paint,
            )
            paint.textSize = textSize
        }
        if (hint != null && hints) {
            drawContext.canvas.nativeCanvas.drawText(
                hint,
                left + width - 3.dp.toPx(),
                topY + textSize * 0.85f,
                hintPaint,
            )
        }
    }

    rows.forEachIndexed { index, letters ->
        val sideWidth = if (index == 2) w * 0.085f else 0f
        val sideGap = if (index == 2) gap else 0f
        val left = innerPad + sideWidth + sideGap
        val right = innerPad + sideWidth + sideGap
        val area = w - left - right
        val keyWidth = (area - gap * (letters.length - 1)) / letters.length
        val y = top + index * (rowHeight + gap)
        letters.forEachIndexed { i, letter ->
            drawKey(
                left = left + i * (keyWidth + gap),
                topY = y,
                width = keyWidth,
                height = rowHeight,
                fill = key,
                label = letter.uppercase(),
                hint = if (hints && i % 3 == 0) "1" else null,
            )
        }
        if (index == 2) {
            // Shift e backspace funcionais nas pontas
            drawKey(innerPad, y, sideWidth, rowHeight, functional, "⇧", labelColor = hintColor)
            drawKey(w - innerPad - sideWidth, y, sideWidth, rowHeight, functional, "⌫", labelColor = hintColor)
        }
    }

    // linha inferior: 123 / espaço / Enter accent
    val bottom = top + 3 * (rowHeight + gap)
    val bottomHeight = h * 0.17f
    val sideKey = w * 0.15f
    drawKey(innerPad, bottom, sideKey, bottomHeight, functional, "123", labelColor = hintColor)
    drawKey(innerPad + sideKey + gap, bottom, w - 2 * innerPad - 2 * sideKey - 2 * gap, bottomHeight, key)
    drawKey(w - innerPad - sideKey, bottom, sideKey, bottomHeight, accent, "⏎")

    // rastro do swipe na cor do tema
    val trail = moduThemeColor(theme.trailColor.ifBlank { theme.accent }, accent)
    val trailWidth = (2.dp.toPx() * theme.trailWidth.coerceIn(0.5f, 2f))
    val start = Offset(w * 0.16f, top + rowHeight * 2.4f)
    val mid = Offset(w * 0.46f, top + rowHeight * 0.9f)
    val end = Offset(w * 0.78f, top + rowHeight * 2.2f)
    drawCircle(trail.copy(alpha = 0.9f), radius = trailWidth * 1.4f, center = start)
    drawCircle(trail.copy(alpha = 0.7f), radius = trailWidth * 1.2f, center = mid)
    drawCircle(trail.copy(alpha = 0.9f), radius = trailWidth * 1.4f, center = end)
}

private fun Color.toArgbCompat(): Int =
    android.graphics.Color.argb((alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())
