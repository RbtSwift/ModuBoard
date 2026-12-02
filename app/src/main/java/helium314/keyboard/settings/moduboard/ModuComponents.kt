// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/* --------------------------------------------------------------------------------------------- */
/* Ícones (glifos de traço, desenhados em Compose para não depender de assets externos)           */
/* --------------------------------------------------------------------------------------------- */

enum class ModuGlyph {
    GLOBE, SPELL, BOOK, PALETTE, TOOLBAR, KEYBOARD, BLOCKS, SLIDERS, WRENCH, INFO,
    SEARCH, CHEVRON_RIGHT, CHEVRON_LEFT, MONITOR, SUN, MOON, CHECK, CLOSE, DOWNLOAD, UPLOAD,
    SPARKLES, EMOJI, CHEVRON_DOWN,
}

@Composable
fun ModuGlyphIcon(
    glyph: ModuGlyph,
    tint: Color,
    modifier: Modifier = Modifier,
    stroke: Dp = 1.8.dp,
) {
    Canvas(modifier) {
        val s = size.minDimension
        val u = s / 24f
        val w = stroke.toPx()
        val line: (Float, Float, Float, Float) -> Unit = { x1, y1, x2, y2 ->
            drawLine(tint, Offset(x1 * u, y1 * u), Offset(x2 * u, y2 * u), w, StrokeCap.Round)
        }
        val dot: (Float, Float, Float) -> Unit = { cx, cy, r ->
            drawCircle(tint, r * u, Offset(cx * u, cy * u))
        }
        val ring: (Float, Float, Float) -> Unit = { cx, cy, r ->
            drawCircle(tint, r * u, Offset(cx * u, cy * u), style = Stroke(w))
        }
        val roundRect: (Float, Float, Float, Float, Float) -> Unit = { x, y, rw, rh, r ->
            drawRoundRect(
                tint,
                topLeft = Offset(x * u, y * u),
                size = Size(rw * u, rh * u),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(r * u),
                style = Stroke(w),
            )
        }
        when (glyph) {
            ModuGlyph.GLOBE -> {
                ring(12f, 12f, 8.4f)
                drawOval(
                    tint,
                    topLeft = Offset(8.2f * u, 3.6f * u),
                    size = Size(7.6f * u, 16.8f * u),
                    style = Stroke(w),
                )
                line(3.8f, 12f, 20.2f, 12f)
            }
            ModuGlyph.SPELL -> {
                line(4f, 16.5f, 8.4f, 5.5f)
                line(8.4f, 5.5f, 12.8f, 16.5f)
                line(5.6f, 12.6f, 11.2f, 12.6f)
                line(13.4f, 18.2f, 16f, 20.8f)
                line(16f, 20.8f, 21f, 15.2f)
            }
            ModuGlyph.BOOK -> {
                roundRect(4f, 4f, 16f, 16f, 2.4f)
                line(12f, 4f, 12f, 20f)
            }
            ModuGlyph.PALETTE -> {
                ring(12f, 12f, 8.4f)
                dot(9.2f, 9.4f, 1.3f)
                dot(14.6f, 8.8f, 1.3f)
                dot(15.4f, 14.2f, 1.3f)
            }
            ModuGlyph.TOOLBAR -> {
                roundRect(3f, 5f, 18f, 14f, 3f)
                line(3.2f, 10.6f, 20.8f, 10.6f)
                dot(7.4f, 7.8f, 0.7f)
                dot(12f, 7.8f, 0.7f)
                dot(16.6f, 7.8f, 0.7f)
                line(8.4f, 15f, 15.6f, 15f)
            }
            ModuGlyph.KEYBOARD -> {
                roundRect(2.6f, 6.4f, 18.8f, 11.2f, 2.6f)
                dot(6.8f, 10.4f, 0.8f)
                dot(10.4f, 10.4f, 0.8f)
                dot(14f, 10.4f, 0.8f)
                dot(17.4f, 10.4f, 0.8f)
                dot(8.6f, 13.8f, 0.8f)
                dot(12.2f, 13.8f, 0.8f)
                dot(15.8f, 13.8f, 0.8f)
            }
            ModuGlyph.BLOCKS -> {
                roundRect(3.4f, 3.4f, 7.6f, 7.6f, 2f)
                roundRect(13f, 3.4f, 7.6f, 7.6f, 2f)
                roundRect(3.4f, 13f, 7.6f, 7.6f, 2f)
                roundRect(13f, 13f, 7.6f, 7.6f, 2f)
            }
            ModuGlyph.SLIDERS -> {
                line(4f, 7f, 20f, 7f)
                dot(9f, 7f, 2f)
                line(4f, 12f, 20f, 12f)
                dot(15f, 12f, 2f)
                line(4f, 17f, 20f, 17f)
                dot(7f, 17f, 2f)
            }
            ModuGlyph.WRENCH -> {
                line(5f, 19f, 12.6f, 11.4f)
                drawArc(
                    tint,
                    startAngle = 40f,
                    sweepAngle = 280f,
                    useCenter = false,
                    topLeft = Offset(11.4f * u, 3.2f * u),
                    size = Size(9.4f * u, 9.4f * u),
                    style = Stroke(w),
                )
            }
            ModuGlyph.INFO -> {
                ring(12f, 12f, 8.4f)
                dot(12f, 8.2f, 1.1f)
                line(12f, 11.6f, 12f, 16.4f)
            }
            ModuGlyph.SEARCH -> {
                ring(10.6f, 10.6f, 6.4f)
                line(15.4f, 15.4f, 20.4f, 20.4f)
            }
            ModuGlyph.CHEVRON_RIGHT -> {
                line(9.4f, 5.6f, 15.8f, 12f)
                line(15.8f, 12f, 9.4f, 18.4f)
            }
            ModuGlyph.CHEVRON_DOWN -> {
                line(5.6f, 9.4f, 12f, 15.8f)
                line(12f, 15.8f, 18.4f, 9.4f)
            }
            ModuGlyph.CHEVRON_LEFT -> {
                line(14.6f, 5.6f, 8.2f, 12f)
                line(8.2f, 12f, 14.6f, 18.4f)
            }
            ModuGlyph.MONITOR -> {
                roundRect(3f, 4.6f, 18f, 12.4f, 2.2f)
                line(9f, 20f, 15f, 20f)
                line(12f, 17f, 12f, 20f)
            }
            ModuGlyph.SUN -> {
                ring(12f, 12f, 4.4f)
                for (i in 0 until 8) {
                    val a = Math.toRadians((i * 45).toDouble())
                    val cx = 12f
                    val cy = 12f
                    line(
                        cx + (6.6f * cos(a)).toFloat(), cy + (6.6f * sin(a)).toFloat(),
                        cx + (9.2f * cos(a)).toFloat(), cy + (9.2f * sin(a)).toFloat(),
                    )
                }
            }
            ModuGlyph.MOON -> {
                val path = Path().apply {
                    moveTo(15.4f * u, 4.2f * u)
                    cubicTo(9.6f * u, 5.2f * u, 6.6f * u, 10.4f * u, 8.4f * u, 15.2f * u)
                    cubicTo(9.8f * u, 18.8f * u, 13.4f * u, 20.2f * u, 16.6f * u, 19.2f * u)
                    cubicTo(12.2f * u, 17.2f * u, 10.4f * u, 11.4f * u, 13.4f * u, 7.4f * u)
                    close()
                }
                drawPath(path, tint, style = Stroke(w))
            }
            ModuGlyph.CHECK -> {
                line(5.4f, 12.4f, 10f, 17f)
                line(10f, 17f, 18.6f, 7.4f)
            }
            ModuGlyph.CLOSE -> {
                line(6.4f, 6.4f, 17.6f, 17.6f)
                line(17.6f, 6.4f, 6.4f, 17.6f)
            }
            ModuGlyph.DOWNLOAD -> {
                line(12f, 4f, 12f, 15.4f)
                line(7.6f, 11.4f, 12f, 15.8f)
                line(16.4f, 11.4f, 12f, 15.8f)
                line(4.6f, 19.4f, 19.4f, 19.4f)
            }
            ModuGlyph.EMOJI -> {
                ring(12f, 12f, 8.6f)
                dot(9.2f, 9.6f, 1.1f)
                dot(14.8f, 9.6f, 1.1f)
                drawArc(
                    tint,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(7.6f * u, 10.6f * u),
                    size = Size(8.8f * u, 8.8f * u),
                    style = Stroke(w),
                )
            }
            ModuGlyph.SPARKLES -> {
                line(9f, 3f, 9f, 13f)
                line(4f, 8f, 14f, 8f)
                line(17.5f, 13.5f, 17.5f, 20.5f)
                line(14f, 17f, 21f, 17f)
                dot(18.6f, 4.4f, 1.1f)
            }
            ModuGlyph.UPLOAD -> {
                line(12f, 19.6f, 12f, 8.2f)
                line(7.6f, 12.4f, 12f, 8f)
                line(16.4f, 12.4f, 12f, 8f)
                line(4.6f, 4.4f, 19.4f, 4.4f)
            }
        }
    }
}

/* --------------------------------------------------------------------------------------------- */
/* Categorias (mesmo índice de busca do protótipo)                                                */
/* --------------------------------------------------------------------------------------------- */

enum class ModuCategory(
    val route: String,
    val group: String,
    val title: String,
    val subtitle: String,
    val keywords: List<String>,
    val glyph: ModuGlyph,
    val lightBg: Long,
    val lightFg: Long,
    val darkBg: Long,
    val darkFg: Long,
) {
    LANGUAGES(
        route = "moduboard/languages", group = "Escrita e Idiomas", title = "Idiomas",
        subtitle = "Idiomas ativos, layout principal, idioma secundário e tecla de troca",
        keywords = listOf("idiomas", "idioma", "layout", "layouts", "qwerty", "colemak", "dvorak", "multilíngue", "globo", "secundário", "por aplicativo", "troca de idioma"),
        glyph = ModuGlyph.GLOBE, lightBg = 0x243584E4, lightFg = 0xFF2868B8, darkBg = 0x3362A0EA, darkFg = 0xFF7EB5F3,
    ),
    TYPING(
        route = "moduboard/typing", group = "Escrita e Idiomas", title = "Digitação e Tamanho",
        subtitle = "Altura, espaçamentos, fontes, linha numérica, som e vibração",
        keywords = listOf("digitação", "tamanho", "altura", "espaçamento", "fonte", "teclas", "linha numérica", "números", "som", "volume", "vibração", "popup", "pop-up", "pressão prolongada", "hint", "dicas"),
        glyph = ModuGlyph.KEYBOARD, lightBg = 0x2426A269, lightFg = 0xFF1D7A4F, darkBg = 0x3357E389, darkFg = 0xFF8FF0A4,
    ),
    CORRECTION(
        route = "moduboard/correction", group = "Escrita e Idiomas", title = "Correção e Sugestões",
        subtitle = "Autocorreção, regras de espaço, sugestões e corretor ortográfico",
        keywords = listOf("correção", "autocorreção", "sugestões", "capitalização", "maiúscula", "ponto final", "espaço duplo", "espaço automático", "ofensivas", "backspace", "confiança", "pontuação", "corretor", "spell checker", "próxima palavra", "web"),
        glyph = ModuGlyph.SPELL, lightBg = 0x246366F1, lightFg = 0xFF4F46E5, darkBg = 0x33818CF8, darkFg = 0xFFA5B4FC,
    ),
    APPEARANCE(
        route = "moduboard/appearance", group = "Visual, Emojis e Barra", title = "Aparência e Temas",
        subtitle = "Galeria, estúdio .modutheme, fundo, fontes e bordas",
        keywords = listOf("aparência", "tema", "temas", "claro", "escuro", "sistema", "cores", "amoled", "modutheme", "estúdio", "galeria", "imagem de fundo", "fundo", "fonte personalizada", "borda", "ícones", "shift", "barra de navegação", "barra de espaço"),
        glyph = ModuGlyph.PALETTE, lightBg = 0x24D93870, lightFg = 0xFFB82358, darkBg = 0x33F472B6, darkFg = 0xFFF9A8D4,
    ),
    EMOJIS(
        route = "moduboard/emojis", group = "Visual, Emojis e Barra", title = "Emojis",
        subtitle = "Central Emojibase offline, tom de pele, fontes e sugestões",
        keywords = listOf("emoji", "emojis", "emojibase", "tom de pele", "pele", "recentes", "fonte de emoji", "descrições", "sugestões de emoji", "emoticon", "smiley"),
        glyph = ModuGlyph.EMOJI, lightBg = 0x24F59E0B, lightFg = 0xFFB45309, darkBg = 0x33FBBF24, darkFg = 0xFFFDE68A,
    ),
    TOOLBAR(
        route = "moduboard/toolbar", group = "Visual, Emojis e Barra", title = "Barra Superior",
        subtitle = "Modo da barra, teclas fixadas e ocultação automática",
        keywords = listOf("barra superior", "barra de ferramentas", "toolbar", "atalhos", "teclas", "fixadas", "fixar", "ocultar", "deslize", "direção", "teclado físico", "sugestões"),
        glyph = ModuGlyph.TOOLBAR, lightBg = 0x24E66100, lightFg = 0xFFC25100, darkBg = 0x33FB923C, darkFg = 0xFFFFBE6F,
    ),
    MODULES(
        route = "moduboard/modules", group = "Módulos e Memória", title = "Módulos",
        subtitle = "Dez extensões nativas do teclado",
        keywords = listOf("módulos", "extensões", "calculadora", "dev", "terminal", "uma mão", "gestos", "voz", "whisper", "ia", "assistente", "clipboard", "área de transferência", "touchpad", "cursor", "split", "teclado dividido", "glide", "deslize"),
        glyph = ModuGlyph.BLOCKS, lightBg = 0x24FF6EA0, lightFg = 0xFFD93870, darkBg = 0x33FF6EA0, darkFg = 0xFFFF8BB3,
    ),
    MEMORY(
        route = "moduboard/memory", group = "Módulos e Memória", title = "Dicionários e Memória",
        subtitle = "Backup .modubackup, dicionário pessoal, .dict e modo anônimo",
        keywords = listOf("dicionários", "memória", "backup", "modubackup", "restaurar", "exportar", "importar", "dicionário pessoal", "palavras", "atalho", "peso", "dict", "anônimo", "incógnito", "privacidade"),
        glyph = ModuGlyph.BOOK, lightBg = 0x240891B2, lightFg = 0xFF0E7490, darkBg = 0x3322D3EE, darkFg = 0xFF67E8F9,
    ),
    EXTRAS(
        route = "moduboard/extras", group = "Extras e Sobre", title = "Extras",
        subtitle = "Layouts avançados, ajustes finos de teclas e motor",
        keywords = listOf("extras", "avançado", "layouts", "símbolos", "numpad", "d-pad", "popup", "tld", "moedas", "timestamp", "hardware", "url", "depuração", "debug", "dicionários dinâmicos", "contatos", "apps", "gesture library"),
        glyph = ModuGlyph.SLIDERS, lightBg = 0x2464748B, lightFg = 0xFF475569, darkBg = 0x3394A3B8, darkFg = 0xFFCBD5E1,
    ),
    ABOUT(
        route = "moduboard/about", group = "Extras e Sobre", title = "Sobre",
        subtitle = "Versão, licença, créditos, GitHub e salvar log",
        keywords = listOf("sobre", "versão", "licença", "open-source", "créditos", "gpl", "heliboard", "github", "log", "salvar log"),
        glyph = ModuGlyph.INFO, lightBg = 0x243584E4, lightFg = 0xFF2868B8, darkBg = 0x3362A0EA, darkFg = 0xFF7EB5F3,
    ),
}

@Composable
fun ModuCategoryIcon(category: ModuCategory, size: Dp = 36.dp) {
    val c = moduColors()
    val bg = Color(if (c.isDark) category.darkBg else category.lightBg)
    val fg = Color(if (c.isDark) category.darkFg else category.lightFg)
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        ModuGlyphIcon(category.glyph, fg, Modifier.size(size * 0.5f))
    }
}

@Composable
fun ModuColoredDot(color: Color, size: Dp = 36.dp, glyph: ModuGlyph = ModuGlyph.BLOCKS) {
    val c = moduColors()
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = if (c.isDark) 0.22f else 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        ModuGlyphIcon(glyph, if (c.isDark) color.copy(alpha = 0.95f) else color, Modifier.size(size * 0.5f))
    }
}

/* --------------------------------------------------------------------------------------------- */
/* Estruturas de layout                                                                          */
/* --------------------------------------------------------------------------------------------- */

@Composable
fun ModuGroup(
    title: String? = null,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = moduColors()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (title != null || action != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title.orEmpty(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.subtle,
                )
                action?.invoke()
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = c.card,
            border = BorderStroke(1.dp, c.border),
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun ModuDivider(inset: Boolean = false) {
    val c = moduColors()
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = if (inset) 64.dp else 0.dp)
            .height(1.dp)
            .background(c.divider)
    )
}

@Composable
fun ModuActionRow(
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showDivider: Boolean = true,
) {
    val c = moduColors()
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .heightIn(min = 64.dp)
                .background(Color.Transparent)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = c.subtle,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            trailing?.invoke()
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(c.press),
                contentAlignment = Alignment.Center,
            ) {
                ModuGlyphIcon(ModuGlyph.CHEVRON_RIGHT, c.subtle, Modifier.size(16.dp), 2.2.dp)
            }
        }
        if (showDivider) ModuDivider(inset = leading != null)
    }
}

@Composable
fun ModuSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val c = moduColors()
    val thumbOffset by animateDpAsState(if (checked) 22.dp else 0.dp, label = "thumb")
    val track by animateColorAsState(if (checked) c.accent else c.switchOff, label = "track")
    Box(
        modifier = Modifier
            .width(50.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(if (enabled) track else track.copy(alpha = 0.45f))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun ModuSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    showDivider: Boolean = true,
) {
    val c = moduColors()
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { onCheckedChange(!checked) }
                .heightIn(min = 60.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) c.text else c.text.copy(alpha = 0.55f),
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = c.subtle,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            ModuSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
        }
        if (showDivider) ModuDivider(inset = leading != null)
    }
}

@Composable
fun ModuValueChip(text: String) {
    val c = moduColors()
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = c.accentText,
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(c.accentSoft)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
fun ModuSliderRow(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    valueLabel: String,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    subtitle: String? = null,
    showDivider: Boolean = true,
    enabled: Boolean = true,
    minLabel: String = valueRange.start.toInt().toString(),
    maxLabel: String = valueRange.endInclusive.toInt().toString(),
) {
    val c = moduColors()
    Column {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                    if (subtitle != null) {
                        Text(subtitle, fontSize = 12.sp, color = c.subtle, modifier = Modifier.padding(top = 2.dp))
                    }
                }
                ModuValueChip(valueLabel)
            }
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                steps = steps,
                enabled = enabled,
                onValueChangeFinished = onValueChangeFinished,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = c.accent,
                    inactiveTrackColor = c.track,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(minLabel, fontSize = 11.sp, color = c.subtle)
                Text(((valueRange.start + valueRange.endInclusive) / 2).toInt().toString(), fontSize = 11.sp, color = c.subtle)
                Text(maxLabel, fontSize = 11.sp, color = c.subtle)
            }
        }
        if (showDivider) ModuDivider()
    }
}

@Composable
fun ModuPillButton(
    text: String,
    onClick: () -> Unit,
    filled: Boolean = true,
    glyph: ModuGlyph? = null,
    modifier: Modifier = Modifier,
) {
    val c = moduColors()
    val bg = if (filled) c.accent else Color.Transparent
    val fg = if (filled) Color.White else c.accentText
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(bg)
            .border(1.dp, if (filled) Color.Transparent else c.border, RoundedCornerShape(percent = 50))
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (glyph != null) ModuGlyphIcon(glyph, fg, Modifier.size(16.dp))
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = fg)
    }
}

@Composable
fun ModuCircleButton(
    glyph: ModuGlyph,
    onClick: () -> Unit,
    contentDescription: String? = null,
) {
    val c = moduColors()
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(c.card)
            .border(1.dp, c.border, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        ModuGlyphIcon(glyph, c.text, Modifier.size(18.dp), 2.dp)
    }
}

/** Cabeçalho + área rolável de uma subtela no estilo Adwaita do protótipo. */
@Composable
fun ModuScreen(
    title: String,
    onBack: () -> Unit,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = moduColors()
    Column(
        Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ModuCircleButton(ModuGlyph.CHEVRON_LEFT, onBack)
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.text)
                if (subtitle != null) {
                    Text(subtitle, fontSize = 11.5.sp, color = c.subtle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            actions()
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 28.dp, top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            content = content,
        )
    }
}

/* --------------------------------------------------------------------------------------------- */
/* Seletor de tema (Sistema / Claro / Escuro)                                                     */
/* --------------------------------------------------------------------------------------------- */

@Composable
private fun ModuMiniPreview(dark: Boolean, modifier: Modifier = Modifier) {
    val c = moduColors()
    val bg = if (dark) Color(0xFF1E1E1E) else Color(0xFFF5F7FA)
    val card = if (dark) Color(0xFF2C2C2C) else Color.White
    val border = if (dark) Color(0xFF333333) else Color(0xFFE2E8F0)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth(0.72f)
                .height(5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(card)
                .border(1.dp, border, RoundedCornerShape(2.dp))
        )
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(card)
                    .border(1.dp, border, RoundedCornerShape(3.dp))
            )
            Box(
                Modifier
                    .padding(top = 3.dp)
                    .fillMaxWidth(0.65f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(c.accent.copy(alpha = if (dark) 0.35f else 0.25f))
            )
        }
    }
}

@Composable
fun ModuThemePicker(value: String, onSelect: (String) -> Unit) {
    val c = moduColors()
    val options = listOf(
        Triple(ModuPrefKeys.THEME_SYSTEM, "Sistema", ModuGlyph.MONITOR),
        Triple(ModuPrefKeys.THEME_LIGHT, "Claro", ModuGlyph.SUN),
        Triple(ModuPrefKeys.THEME_DARK, "Escuro", ModuGlyph.MOON),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEach { (id, label, _) ->
            val selected = value == id
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelect(id) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(12.dp))
                        .then(
                            if (selected) Modifier.border(2.dp, c.accent, RoundedCornerShape(12.dp))
                            else Modifier.border(1.dp, c.border, RoundedCornerShape(12.dp))
                        )
                ) {
                    if (id == ModuPrefKeys.THEME_SYSTEM) {
                        Row(Modifier.fillMaxSize()) {
                            ModuMiniPreview(dark = false, modifier = Modifier.weight(1f))
                            ModuMiniPreview(dark = true, modifier = Modifier.weight(1f))
                        }
                    } else {
                        ModuMiniPreview(dark = id == ModuPrefKeys.THEME_DARK)
                    }
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(c.accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            ModuGlyphIcon(ModuGlyph.CHECK, Color.White, Modifier.size(10.dp), 2.6.dp)
                        }
                    }
                }
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) c.accentText else c.subtle,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

/** Alternador compacto de tema usado no cartão hero da tela inicial. */
@Composable
fun ModuSegmentedTheme(value: String, onSelect: (String) -> Unit) {
    val c = moduColors()
    val options = listOf(
        ModuPrefKeys.THEME_SYSTEM to "Sistema",
        ModuPrefKeys.THEME_LIGHT to "Claro",
        ModuPrefKeys.THEME_DARK to "Escuro",
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(if (c.isDark) Color(0xFF1E1E1E) else Color(0xFFF4F6F9))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { (id, label) ->
            val active = value == id
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (active) Color.White else c.subtle,
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(if (active) c.accent else Color.Transparent)
                    .clickable { onSelect(id) }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
fun ModuFieldLabel(text: String) {
    val c = moduColors()
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = c.subtle,
        modifier = Modifier.padding(horizontal = 6.dp),
    )
}

@Composable
fun ModuNote(text: String) {
    Text(
        text = text,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 6.dp),
    )
}
