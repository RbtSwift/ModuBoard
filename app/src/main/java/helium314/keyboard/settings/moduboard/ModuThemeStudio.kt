// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import helium314.keyboard.latin.moduboard.theme.ModuTheme
import helium314.keyboard.latin.moduboard.theme.ModuThemeEngine
import helium314.keyboard.latin.moduboard.theme.ModuThemeGradient
import helium314.keyboard.latin.moduboard.theme.ModuThemeJson
import helium314.keyboard.latin.moduboard.theme.ModuThemeStore
import helium314.keyboard.settings.SettingsActivity
import helium314.keyboard.latin.utils.getActivity
import java.io.File

/* --------------------------------------------------------------------------------------------- */
/* Estúdio de criação/edição de temas (Fase 8)                                                    */
/* --------------------------------------------------------------------------------------------- */

private val SWATCHES = listOf(
    "#FFFFFF", "#F2F3F5", "#E7EAF0", "#D9DEE7",
    "#FF6EA0", "#E01B24", "#E66100", "#F5C211",
    "#26A269", "#0891B2", "#6366F1", "#8B5CF6",
    "#1E1E1E", "#2A2A2A", "#333333", "#000000",
)

private val KEY_STYLES = listOf(
    ModuTheme.STYLE_ROUNDED to "Arredondado",
    ModuTheme.STYLE_FLAT to "Sem bordas",
    ModuTheme.STYLE_PILL to "Pílula",
    ModuTheme.STYLE_RETRO to "Retrô",
    ModuTheme.STYLE_GLASS to "Vidro",
)

private val GAP_OPTIONS = listOf(
    ModuTheme.GAP_COMPACT to "Compacto",
    ModuTheme.GAP_STANDARD to "Padrão",
    ModuTheme.GAP_ROOMY to "Folgado",
)

private val FONT_OPTIONS = listOf(
    ModuTheme.FONT_SANS to "Padrão",
    ModuTheme.FONT_ROUNDED to "Arredondada",
    ModuTheme.FONT_MONO to "Mono",
    ModuTheme.FONT_BOLD to "Negrito",
)

private val EFFECT_OPTIONS = listOf(
    ModuTheme.EFFECT_DEFAULT to "Padrão",
    ModuTheme.EFFECT_GLOW to "Brilho",
    ModuTheme.EFFECT_POPUP to "Pop-up",
    ModuTheme.EFFECT_MINIMAL to "Minimal",
)

/** Editor visual com prévia ao vivo das teclas, barra superior e dicas. */
@Composable
fun ModuThemeStudioScreen(
    initial: ModuTheme,
    isNew: Boolean,
    initialName: String? = null,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    var draft by remember { mutableStateOf(initial.sanitized().let { t -> if (isNew) t.copy(id = "", builtin = false) else t }) }
    var name by remember { mutableStateOf(initialName ?: draft.name) }
    var author by remember { mutableStateOf(draft.author.ifBlank { "ModuBoard" }) }

    fun save() {
        val toSave = draft.copy(
            name = name.ifBlank { "Meu Tema" },
            author = author.ifBlank { "ModuBoard" },
            builtin = false,
            id = if (isNew) "" else draft.id,
        )
        val stored = ModuThemeStore.save(ctx, toSave)
        ModuThemeEngine.apply(ctx, stored)
        writePref(ctx, ModuThemeStore.PREF_ACTIVE_THEME) { }
        Toast.makeText(ctx, "\"${stored.name}\" aplicado", Toast.LENGTH_SHORT).show()
        onBack()
    }

    ModuScreen(
        title = if (isNew) "Criar Novo Tema" else "Editar Tema",
        subtitle = "Estúdio de Temas",
        onBack = onBack,
        actions = {
            ModuPillButton(text = "Salvar", onClick = { save() })
        },
    ) {
        ModuGroup(title = "Prévia ao Vivo") {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ModuKeyboardPreview(theme = draft.copy(name = name, author = author))
                ModuNote("Barra superior, teclas normais/funcionais, Enter em accent, dicas de canto e rastro do swipe seguem o que você ajustar abaixo.")
            }
        }

        ModuGroup(title = "Identidade") {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StudioTextField("Nome do tema", name) { name = it.take(60) }
                StudioTextField("Autor", author) { author = it.take(60) }
            }
        }

        ModuGroup(title = "Cores & Fundo") {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                StudioColorField("Fundo do teclado", draft.background) { draft = draft.copy(background = it) }
                StudioColorField("Teclas comuns", draft.keyBackground) { draft = draft.copy(keyBackground = it) }
                StudioColorField("Teclas funcionais", draft.functionalKeyBackground) { draft = draft.copy(functionalKeyBackground = it) }
                StudioColorField("Texto principal", draft.textColor) { draft = draft.copy(textColor = it) }
                StudioColorField("Dicas secundárias", draft.hintColor) { draft = draft.copy(hintColor = it) }
                StudioColorField("Destaque (Accent)", draft.accent) { draft = draft.copy(accent = it) }
                StudioColorField("Borda das teclas", draft.borderColor) { draft = draft.copy(borderColor = it) }
            }
            ModuDivider()
            val gradient = draft.gradient ?: ModuThemeGradient()
            ModuSwitchRow(
                title = "Gradiente no fundo",
                subtitle = "Substitui a cor sólida por duas paradas de cor",
                checked = gradient.enabled,
                onCheckedChange = { draft = draft.copy(gradient = gradient.copy(enabled = it)) },
                showDivider = false,
            )
            if (gradient.enabled) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    StudioChips(
                        label = "Tipo",
                        options = listOf(
                            ModuThemeGradient.TYPE_LINEAR to "Linear",
                            ModuThemeGradient.TYPE_RADIAL to "Radial",
                        ),
                        selected = gradient.type,
                    ) { draft = draft.copy(gradient = gradient.copy(type = it)) }
                    StudioColorField("Cor inicial", gradient.startColor) {
                        draft = draft.copy(gradient = gradient.copy(startColor = it))
                    }
                    StudioColorField("Cor final", gradient.endColor) {
                        draft = draft.copy(gradient = gradient.copy(endColor = it))
                    }
                }
            }
        }

        ModuGroup(title = "Formato & Estrutura") {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                StudioChips("Estilo da tecla", KEY_STYLES, draft.keyStyle) {
                    draft = draft.copy(keyStyle = it)
                }
                StudioSlider(
                    label = "Arredondamento dos cantos",
                    value = draft.cornerRadius.toFloat(),
                    valueLabel = "${draft.cornerRadius}dp",
                    range = 0f..24f,
                    steps = 23,
                ) { draft = draft.copy(cornerRadius = it.toInt()) }
                StudioChips("Espaçamento", GAP_OPTIONS, draft.gap) { draft = draft.copy(gap = it) }
            }
            ModuDivider()
            ModuSwitchRow(
                title = "Sombra / relevo 3D",
                subtitle = "Deslocamento sutil abaixo de cada tecla",
                checked = draft.shadow,
                onCheckedChange = { draft = draft.copy(shadow = it) },
                showDivider = false,
            )
        }

        ModuGroup(title = "Tipografia & Efeitos") {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                StudioChips("Fonte nas teclas", FONT_OPTIONS, draft.fontStyle) {
                    draft = draft.copy(fontStyle = it)
                }
                StudioChips("Efeito ao tocar", EFFECT_OPTIONS, draft.touchEffect) {
                    draft = draft.copy(touchEffect = it)
                }
                StudioColorField(
                    "Cor do rastro",
                    draft.trailColor.ifBlank { draft.accent },
                ) { draft = draft.copy(trailColor = it) }
                StudioSlider(
                    label = "Espessura do rastro",
                    value = draft.trailWidth,
                    valueLabel = "${(draft.trailWidth * 100).toInt()}%",
                    range = 0.5f..2f,
                    steps = 14,
                ) { draft = draft.copy(trailWidth = it) }
            }
        }

        ModuPillButton(
            text = "Salvar e Aplicar",
            onClick = { save() },
            modifier = Modifier.fillMaxWidth(),
        )
        ModuNote("O tema fica em Meus Temas (filesDir/themes) e pode ser exportado como .modutheme.")
    }
}

/* ------------------------------- controles do estúdio ---------------------------------------- */

@Composable
internal fun StudioTextField(label: String, value: String, onChange: (String) -> Unit) {
    val c = moduColors()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ModuFieldLabel(label)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(c.press)
                .border(1.dp, c.border, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 14.sp, color = c.text),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun StudioColorField(label: String, value: String, onChange: (String) -> Unit) {
    val c = moduColors()
    val parsed = ModuThemeJson.parseColor(value)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (parsed != null) Color(parsed) else Color.Transparent)
                    .border(1.dp, c.border, RoundedCornerShape(8.dp))
            )
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.text,
                modifier = Modifier.padding(start = 10.dp).weight(1f),
            )
            Text(
                text = if (parsed != null) "ok" else "hex inválido",
                fontSize = 10.5.sp,
                color = if (parsed != null) c.successText else Color(0xFFE01B24),
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(c.press)
                .border(1.dp, if (parsed != null) c.border else Color(0xFFE01B24), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = { onChange(it.uppercase().take(9)) },
                singleLine = true,
                textStyle = TextStyle(fontSize = 13.sp, color = c.text, fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SWATCHES.take(8).forEach { hex ->
                SwatchDot(hex, selected = hex.equals(value, ignoreCase = true)) { onChange(hex) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SWATCHES.drop(8).forEach { hex ->
                SwatchDot(hex, selected = hex.equals(value, ignoreCase = true)) { onChange(hex) }
            }
        }
    }
}

@Composable
private fun SwatchDot(hex: String, selected: Boolean, onClick: () -> Unit) {
    val c = moduColors()
    val color = ModuThemeJson.parseColor(hex)?.let { Color(it) } ?: Color.Transparent
    Box(
        Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(color)
            .border(if (selected) 2.dp else 1.dp, if (selected) c.accent else c.border, RoundedCornerShape(7.dp))
            .clickable { onClick() }
    )
}

@Composable
internal fun StudioChips(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    val c = moduColors()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ModuFieldLabel(label)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { (value, text) ->
                val active = value == selected
                Text(
                    text = text,
                    fontSize = 11.5.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (active) Color.White else c.text,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (active) c.accent else c.press)
                        .border(1.dp, if (active) Color.Transparent else c.border, RoundedCornerShape(9.dp))
                        .clickable { onSelect(value) }
                        .padding(vertical = 8.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

@Composable
internal fun StudioSlider(
    label: String,
    value: Float,
    valueLabel: String,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit,
) {
    val c = moduColors()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.text, modifier = Modifier.weight(1f))
            ModuValueChip(valueLabel)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = c.accent,
                inactiveTrackColor = c.track,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )
    }
}

/* --------------------------------------------------------------------------------------------- */
/* Exportação / importação / compartilhamento                                                     */
/* --------------------------------------------------------------------------------------------- */

/** Exporta para o local escolhido pelo usuário via SAF (`CreateDocument`). */
fun exportThemeToUri(context: Context, theme: ModuTheme, uri: android.net.Uri): Boolean = runCatching {
    context.contentResolver.openOutputStream(uri)?.use { out ->
        out.write(ModuThemeJson.encode(theme).toByteArray(Charsets.UTF_8))
        out.flush()
    } != null
}.getOrDefault(false)

/** Compartilha direto pelo FileProvider já usado pelo backup. */
fun shareTheme(context: Context, theme: ModuTheme): Boolean = runCatching {
    val dir = File(context.cacheDir, "moduthemes").apply { mkdirs() }
    val file = File(dir, ModuThemeJson.fileName(theme))
    file.writeText(ModuThemeJson.encode(theme))
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.moduboard.backup", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = ModuThemeJson.MIME
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, theme.name)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "Compartilhar tema"))
    true
}.getOrDefault(false)

/** Lê e valida um `.modutheme` de qualquer URI aceita pelo `OpenDocument`. */
fun importThemeFromUri(context: Context, uri: android.net.Uri): ModuTheme? = runCatching {
    val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: return null
    ModuThemeJson.decode(text)?.copy(id = "", builtin = false)
}.getOrNull()

internal fun notifySettings(context: Context) {
    (context.getActivity() as? SettingsActivity)?.prefChanged()
}
