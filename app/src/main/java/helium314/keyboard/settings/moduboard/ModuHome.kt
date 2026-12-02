// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.core.content.edit
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.UncachedInputMethodManagerUtils
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.latin.RichInputMethodManager
import helium314.keyboard.latin.utils.SubtypeSettings
import java.util.Locale

// ---------------------------------------------------------------------------------------------
// Estado real do sistema
// ---------------------------------------------------------------------------------------------

data class ModuSystemState(val enabled: Boolean, val selected: Boolean, val activeLanguage: String, val layout: String, val enabledLanguages: Int)

fun readSystemState(context: Context): ModuSystemState {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    val enabled = UncachedInputMethodManagerUtils.isThisImeEnabled(context, imm)
    val selected = UncachedInputMethodManagerUtils.isThisImeCurrent(context, imm)
    var language = "Português (Brasil)"
    var layout = "QWERTY"
    var count = 0
    runCatching {
        val enabledSubtypes = SubtypeSettings.getEnabledSubtypes(true)
        count = enabledSubtypes.size
        val current = runCatching { RichInputMethodManager.getInstance().currentSubtype.rawSubtype }.getOrNull()
        val subtype = current ?: enabledSubtypes.firstOrNull()
        if (subtype != null) {
            val locale = Locale.forLanguageTag(subtype.locale.replace('_', '-'))
            language = locale.getDisplayName(locale).replaceFirstChar { it.uppercase() }
            val extra = subtype.extraValue ?: ""
            layout = when {
                extra.contains("AZERTY", true) -> "AZERTY"
                extra.contains("QWERTZ", true) -> "QWERTZ"
                extra.contains("COLEMAK", true) -> "Colemak"
                extra.contains("DVORAK", true) -> "Dvorak"
                else -> "QWERTY"
            }
        }
    }
    return ModuSystemState(enabled, selected, language, layout, count)
}

fun openImeSystemSettings(context: Context) {
    runCatching {
        context.startActivity(Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

fun showImePicker(context: Context) {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    runCatching { imm.showInputMethodPicker() }
}

// ---------------------------------------------------------------------------------------------
// Ilustração do teclado com Slot Superior de IA
// ---------------------------------------------------------------------------------------------

@Composable
fun KeyboardHeroIllustration(modifier: Modifier = Modifier, aiEnabled: Boolean) {
    val p = moduPalette()
    val frameBg = if (p.dark) Color(0xFF202227) else Color(0xFFF4F1F4)
    val frameBorder = if (p.dark) Color(0xFF3A3E48) else Color(0xFFE5D8E0)
    val keyBg = if (p.dark) Color(0xFF32353D) else Color(0xFFFFFFFF)
    val fnKeyBg = if (p.dark) Color(0xFF292C33) else Color(0xFFEAE0E6)
    val keyStroke = if (p.dark) Color(0xFF424651) else Color(0xFFE2D6DD)
    val slotBg = if (p.dark) Color(0xFF33202A) else Color(0xFFFFF0F5)
    val slotBorder = if (p.dark) Color(0xFF6E3550) else Color(0xFFFFC4D9)
    val accent = p.accent

    androidx.compose.foundation.Canvas(modifier.fillMaxWidth().aspectRatio(320f / 144f)) {
        val sx = size.width / 320f
        val sy = size.height / 144f
        fun line(w: Float, color: Color, x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, Offset(x1 * sx, y1 * sy), Offset(x2 * sx, y2 * sy), w * sx)

        drawRoundRect(frameBg, Offset(8 * sx, 8 * sy), Size(304 * sx, 128 * sy), CornerRadius(18 * sx))
        drawRoundRect(frameBorder, Offset(8 * sx, 8 * sy), Size(304 * sx, 128 * sy), CornerRadius(18 * sx), style = Stroke(1.5f * sx))

        val slotAlpha = if (aiEnabled) 1f else 0.45f
        drawRoundRect(slotBg.copy(alpha = slotAlpha), Offset(18 * sx, 16 * sy), Size(284 * sx, 24 * sy), CornerRadius(12 * sx))
        drawRoundRect(slotBorder.copy(alpha = slotAlpha), Offset(18 * sx, 16 * sy), Size(284 * sx, 24 * sy), CornerRadius(12 * sx), style = Stroke(1.2f * sx))
        drawCircle(accent.copy(alpha = slotAlpha), 6.5f * sx, Offset(31 * sx, 28 * sy))
        val chips = listOf(44f to 44f, 94f to 50f, 150f to 44f, 200f to 46f)
        chips.forEachIndexed { index, (x, w) ->
            drawRoundRect(keyBg.copy(alpha = slotAlpha), Offset(x * sx, 21.5f * sy), Size(w * sx, 13 * sy), CornerRadius(6.5f * sx))
            drawRoundRect(slotBorder.copy(alpha = slotAlpha), Offset(x * sx, 21.5f * sy), Size(w * sx, 13 * sy), CornerRadius(6.5f * sx), style = Stroke(0.9f * sx))
            val barColor = if (index == 0) accent else p.textSecondary
            drawRoundRect(
                barColor.copy(alpha = slotAlpha * if (index == 0) 1f else 0.7f),
                Offset((x + 8) * sx, 26.5f * sy),
                Size((w - 16) * sx, 3 * sy),
                CornerRadius(1.5f * sx),
            )
        }
        drawCircle(fnKeyBg.copy(alpha = slotAlpha), 5 * sx, Offset(288 * sx, 28 * sy))
        line(1.2f, p.textSecondary.copy(alpha = slotAlpha), 286.2f, 26.2f, 289.8f, 29.8f)
        line(1.2f, p.textSecondary.copy(alpha = slotAlpha), 289.8f, 26.2f, 286.2f, 29.8f)

        for (i in 0 until 10) {
            drawRoundRect(keyBg, Offset((18 + i * 28.8f) * sx, 48 * sy), Size(24.5f * sx, 19 * sy), CornerRadius(5.5f * sx))
            drawRoundRect(keyStroke, Offset((18 + i * 28.8f) * sx, 48 * sy), Size(24.5f * sx, 19 * sy), CornerRadius(5.5f * sx), style = Stroke(1f * sx))
        }
        for (i in 0 until 9) {
            drawRoundRect(keyBg, Offset((32 + i * 28.8f) * sx, 72 * sy), Size(24.5f * sx, 19 * sy), CornerRadius(5.5f * sx))
            drawRoundRect(keyStroke, Offset((32 + i * 28.8f) * sx, 72 * sy), Size(24.5f * sx, 19 * sy), CornerRadius(5.5f * sx), style = Stroke(1f * sx))
        }
        drawRoundRect(fnKeyBg, Offset(18 * sx, 96 * sy), Size(36 * sx, 19 * sy), CornerRadius(5.5f * sx))
        for (i in 0 until 7) {
            drawRoundRect(keyBg, Offset((59 + i * 29) * sx, 96 * sy), Size(24.5f * sx, 19 * sy), CornerRadius(5.5f * sx))
            drawRoundRect(keyStroke, Offset((59 + i * 29) * sx, 96 * sy), Size(24.5f * sx, 19 * sy), CornerRadius(5.5f * sx), style = Stroke(1f * sx))
        }
        drawRoundRect(fnKeyBg, Offset(264 * sx, 96 * sy), Size(38 * sx, 19 * sy), CornerRadius(5.5f * sx))

        drawRoundRect(fnKeyBg, Offset(18 * sx, 119 * sy), Size(40 * sx, 11.5f * sy), CornerRadius(5 * sx))
        drawRoundRect(fnKeyBg, Offset(63 * sx, 119 * sy), Size(26 * sx, 11.5f * sy), CornerRadius(5 * sx))
        drawRoundRect(keyBg, Offset(94 * sx, 119 * sy), Size(128 * sx, 11.5f * sy), CornerRadius(5.75f * sx))
        drawRoundRect(keyStroke, Offset(94 * sx, 119 * sy), Size(128 * sx, 11.5f * sy), CornerRadius(5.75f * sx), style = Stroke(1f * sx))
        drawRoundRect(p.textSecondary.copy(alpha = 0.45f), Offset(140 * sx, 123.3f * sy), Size(36 * sx, 2.8f * sy), CornerRadius(1.4f * sx))
        drawRoundRect(fnKeyBg, Offset(227 * sx, 119 * sy), Size(24 * sx, 11.5f * sy), CornerRadius(5 * sx))
        drawRoundRect(accent, Offset(256 * sx, 119 * sy), Size(46 * sx, 11.5f * sy), CornerRadius(5.75f * sx))
    }
}

@Composable
fun ModuLogo(size: androidx.compose.ui.unit.Dp = 34.dp) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFFF6EA0), Color(0xFFD93870)),
                    Offset.Zero,
                    Offset(size.value, size.value),
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val s = this.size.width / 36f
            fun key(x: Float, y: Float, alpha: Float) = drawRoundRect(
                Color.White.copy(alpha = alpha),
                Offset(x * s, y * s),
                Size(5.5f * s, 5.5f * s),
                CornerRadius(1.8f * s),
            )
            key(7f, 8f, 0.96f); key(15.25f, 8f, 0.96f); key(23.5f, 8f, 0.72f)
            key(7f, 15.5f, 0.82f); key(15.25f, 15.5f, 0.96f); key(23.5f, 15.5f, 0.96f)
            drawRoundRect(Color.White, Offset(9 * s, 23.2f * s), Size(18 * s, 4.8f * s), CornerRadius(2.4f * s))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Início
// ---------------------------------------------------------------------------------------------

@Composable
fun ModuHomeScreen(
    stateVersion: Int,
    onOpenSearch: () -> Unit,
    onOpenCategory: (ModuCategory) -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var system by remember(stateVersion) { mutableStateOf(readSystemState(context)) }
    var enabledCount by remember(stateVersion) { mutableIntStateOf(readSystemState(context).enabledLanguages) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        system = readSystemState(context)
        enabledCount = system.enabledLanguages
        if (!system.enabled) system = system.copy(enabled = UncachedInputMethodManagerUtils.isThisImeEnabled(context, context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager))
    }

    val appearance = prefs.getString(ModuPrefs.APPEARANCE, "system") ?: "system"
    val aiEnabled = ModuPrefs.module(prefs, ModuModuleKey.AI_ASSISTANT)
    val aiProvider = ModuPrefs.aiProvider(prefs)
    val themeName = themeDisplayName(context)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Cabeçalho
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ModuLogo(34.dp)
            Spacer(Modifier.size(10.dp))
            Text(
                "ModuBoard",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = p.text,
                modifier = Modifier.weight(1f),
            )
            if (!prefs.getBoolean(ModuPrefs.ONBOARDING_DONE, false)) {
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(p.surface)
                        .border(1.dp, p.border, CircleShape)
                        .clickable { onOpenOnboarding() },
                    contentAlignment = Alignment.Center,
                ) {
                    ModuIcon(ModuGlyph.WAND, size = 17.dp, color = p.accentText)
                }
                Spacer(Modifier.size(8.dp))
            }
            Box(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(p.surface)
                    .border(1.dp, p.border, CircleShape)
                    .clickable { onOpenSearch() },
                contentAlignment = Alignment.Center,
            ) {
                ModuIcon(ModuGlyph.SEARCH, size = 17.dp, color = p.text)
            }
        }

        // Card Hero
        ModuCard(Modifier.padding(top = 2.dp), container = p.surface) {
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("ModuBoard", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = p.text, modifier = Modifier.weight(1f))
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(if (system.enabled && system.selected) p.greenSoft else p.amberSoft)
                            .clickable {
                                when {
                                    !system.enabled -> {
                                        onNotify("Ative o ModuBoard na lista de teclados do sistema")
                                        openImeSystemSettings(context)
                                    }
                                    !system.selected -> showImePicker(context)
                                    else -> openImeSystemSettings(context)
                                }
                            }
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        ModuIcon(
                            if (system.enabled && system.selected) ModuGlyph.CHECK else ModuGlyph.INFO,
                            size = 13.dp,
                            color = if (system.enabled && system.selected) p.green else p.amber,
                        )
                        Text(
                            when {
                                !system.enabled -> "Ativar agora"
                                !system.selected -> "Selecionar teclado"
                                else -> "Ativo no Sistema"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (system.enabled && system.selected) p.green else p.amber,
                        )
                    }
                }

                Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    KeyboardHeroIllustration(Modifier.padding(horizontal = 8.dp), aiEnabled)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "${system.activeLanguage}  ·  ${system.layout}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.text,
                        textAlign = TextAlign.Center,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        ModuIcon(ModuGlyph.SPARKLES, size = 13.dp, color = p.accent)
                        Text(
                            if (aiEnabled) "Slot Superior de IA pronto (${aiProvider.label})" else "Slot Superior de IA desativado",
                            fontSize = 12.sp,
                            color = p.textSecondary,
                        )
                    }
                }

                ModuDivider()
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.Center) {
                    ModuSegmented(
                        listOf("Sistema" to "system", "Claro" to "light", "Escuro" to "dark"),
                        appearance,
                        {
                            prefs.edit { putString(ModuPrefs.APPEARANCE, it) }
                            onNotify("Aparência: " + when (it) {
                                "light" -> "Claro"
                                "dark" -> "Escuro"
                                else -> "Sistema"
                            })
                        },
                        Modifier.fillMaxWidth(0.9f),
                    )
                }
            }
        }

        // Estúdio de temas
        ModuCard(onClick = onOpenThemeStudio) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(p.accentSoft),
                    contentAlignment = Alignment.Center,
                ) { ModuIcon(ModuGlyph.PALETTE, size = 18.dp, color = p.accentText) }
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Estúdio de Temas", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                    Text("Atual: $themeName", fontSize = 12.sp, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                ModuPillButton("Personalizar", onOpenThemeStudio, variant = "outline")
            }
        }

        // Grade 2x4 das categorias
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ModuCategory.entries.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { category ->
                        CategoryTile(category, enabledCount, Modifier.weight(1f)) { onOpenCategory(category) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(category: ModuCategory, enabledLanguages: Int, modifier: Modifier, onClick: () -> Unit) {
    val p = moduPalette()
    val context = LocalContext.current
    val prefs = context.prefs()
    val subtitle = categorySubtitle(category, prefs, enabledLanguages)
    Column(
        modifier
            .height(112.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(category.accent.copy(alpha = if (p.dark) 0.15f else 0.08f))
            .border(1.dp, category.accent.copy(alpha = if (p.dark) 0.26f else 0.22f), RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(13.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                category.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (p.dark) category.accent.copy(alpha = 0.85f).lighten() else category.accent.darken(),
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(subtitle, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomEnd) {
            ModuIcon(
                category.glyph,
                size = 54.dp,
                color = category.accent.copy(alpha = if (p.dark) 0.35f else 0.28f),
                strokeWidth = 1.4.dp,
            )
        }
    }
}

fun categorySubtitle(category: ModuCategory, prefs: android.content.SharedPreferences, enabledLanguages: Int): String = when (category) {
    ModuCategory.LANGUAGES -> "$enabledLanguages ativos · ${readString(prefs, "modu_layout_name", "QWERTY")}"
    ModuCategory.KEYBOARD_LAYOUT -> if (readBool(prefs, Settings.PREF_SHOW_NUMBER_ROW, true)) "Linha numérica" else "Compacto"
    ModuCategory.TYPING_CORRECTION -> if (readBool(prefs, Settings.PREF_AUTO_CORRECTION, true)) "Autocorreção ativa" else "Correção pausada"
    ModuCategory.APPEARANCE_THEMES -> themeDisplayName(prefs)
    ModuCategory.EMOJIS -> if (readBool(prefs, Settings.PREF_SHOW_EMOJI_KEY, true)) "Tecla de emoji ativa" else "Painel nativo"
    ModuCategory.TOP_BAR -> {
        val mode = readString(prefs, Settings.PREF_TOOLBAR_MODE, "EXPANDABLE")
        when (mode) {
            "HIDDEN" -> "Oculta globalmente"
            "SUGGESTION_STRIP" -> "Apenas sugestões"
            "TOOLBAR_KEYS" -> "Apenas teclas"
            else -> "Teclas + sugestões"
        }
    }
    ModuCategory.DICTIONARIES_BACKUP -> "${readString(prefs, ModuPrefs.LAST_BACKUP, "Sem backup")}"
    ModuCategory.SYSTEM_ABOUT -> "v2.0.0 · GPLv3"
}

fun themeDisplayName(prefs: android.content.SharedPreferences): String = when (readString(prefs, Settings.PREF_THEME_COLORS, "light")) {
    "light" -> "Padrão Adwaita"
    "dark" -> "Adwaita Escuro"
    "black" -> "AMOLED Preto Puro"
    "dynamic" -> "Material Dinâmico"
    "pink" -> "Rosa ModuBoard"
    "ocean" -> "Oceano"
    "forest" -> "Floresta"
    "indigo" -> "Índigo"
    "violette" -> "Violeta"
    "sand" -> "Areia"
    "brown" -> "Marrom"
    "chocolate" -> "Chocolate"
    "cloudy" -> "Nublado"
    "darker" -> "Escuro Profundo"
    "blue_gray" -> "Cinza Azulado"
    "holo_white" -> "Holo Branco"
    else -> readString(prefs, Settings.PREF_THEME_COLORS, "light").replaceFirstChar { it.uppercase() }
}

fun themeDisplayName(context: Context): String = themeDisplayName(context.prefs())

private fun Color.darken(): Color = Color(red * 0.68f, green * 0.55f, blue * 0.62f, alpha)
private fun Color.lighten(): Color = Color(
    red + (1f - red) * 0.35f,
    green + (1f - green) * 0.35f,
    blue + (1f - blue) * 0.35f,
    alpha,
)

// ---------------------------------------------------------------------------------------------
// Módulos
// ---------------------------------------------------------------------------------------------

@Composable
fun ModuModulesScreen(
    stateVersion: Int,
    onOpenModule: (ModuModuleKey) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var refresh by remember { mutableIntStateOf(stateVersion) }
    val activeCount = ModuModules.count { ModuPrefs.module(prefs, it.key) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("Módulos", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = p.text)
                Text(
                    "$activeCount de ${ModuModules.size} módulos ativos no ModuBoard",
                    fontSize = 12.5.sp,
                    color = p.textSecondary,
                )
            }
            Row(
                Modifier
                    .clip(CircleShape)
                    .clickable {
                        ModuModules.forEach { ModuPrefs.setModule(prefs, it.key, false) }
                        refresh++
                        onNotify("Módulos padrão restaurados")
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                ModuIcon(ModuGlyph.RESET, size = 14.dp, color = p.accentText)
                Text("Redefinir padrão", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.accentText)
            }
        }

        ModuSection("Módulo Exclusivo") {
            val exclusive = moduModule(ModuModuleKey.AI_ASSISTANT)
            ModuCard(
                onClick = { onOpenModule(exclusive.key) },
                container = p.accent.copy(alpha = if (p.dark) 0.14f else 0.07f),
                borderColor = p.accent.copy(alpha = 0.32f),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(exclusive.accent),
                        contentAlignment = Alignment.Center,
                    ) { ModuIcon(exclusive.glyph, size = 20.dp, color = Color.White) }
                    Spacer(Modifier.size(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(exclusive.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                            Spacer(Modifier.size(6.dp))
                            ModuIcon(ModuGlyph.SPARKLES, size = 11.dp, color = p.accentText)
                            Spacer(Modifier.size(2.dp))
                            Text(exclusive.badge, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = p.accentText, maxLines = 1)
                        }
                        Text(exclusive.description, fontSize = 12.5.sp, color = p.textSecondary, lineHeight = 16.sp)
                    }
                    Spacer(Modifier.size(8.dp))
                    ModuSwitch(ModuPrefs.module(prefs, exclusive.key)) { enabled ->
                        ModuPrefs.setModule(prefs, exclusive.key, enabled)
                        refresh++
                        onNotify(if (enabled) "Assistente de IA ativado" else "Assistente de IA desativado")
                    }
                    Spacer(Modifier.size(4.dp))
                    ModuIcon(ModuGlyph.CHEVRON_RIGHT, size = 15.dp, color = p.textSecondary)
                }
            }
        }

        ModuSection("Módulos Nativos") {
            ModuCard {
                ModuModules.filterNot { it.exclusive }.forEachIndexed { index, module ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpenModule(module.key) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(module.accent.copy(alpha = if (ModuPrefs.module(prefs, module.key)) 1f else 0.62f)),
                            contentAlignment = Alignment.Center,
                        ) { ModuIcon(module.glyph, size = 17.dp, color = Color.White) }
                        Spacer(Modifier.size(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text(module.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text, maxLines = 1)
                            Text(module.description, fontSize = 11.8.sp, color = p.textSecondary, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.size(6.dp))
                        ModuSwitch(ModuPrefs.module(prefs, module.key)) { enabled ->
                            ModuPrefs.setModule(prefs, module.key, enabled)
                            refresh++
                        }
                        Spacer(Modifier.size(4.dp))
                        ModuIcon(ModuGlyph.CHEVRON_RIGHT, size = 15.dp, color = p.textSecondary)
                    }
                    if (index != ModuModules.filterNot { it.exclusive }.lastIndex) ModuDivider()
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Onboarding em 3 passos
// ---------------------------------------------------------------------------------------------

@Composable
fun ModuOnboardingScreen(
    onFinish: () -> Unit,
    onSkip: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var system by remember { mutableStateOf(readSystemState(context)) }
    var appearance by remember { mutableStateOf(prefs.getString(ModuPrefs.APPEARANCE, "system") ?: "system") }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        system = readSystemState(context)
    }
    // Um teclado já ativo no sistema entra com os dois primeiros passos concluídos.
    val step1Done = system.enabled
    val step2Done = system.enabled && system.selected
    val canFinish = step1Done && step2Done

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(top = 28.dp, bottom = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(
            Modifier
                .size(78.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(p.surface)
                .border(1.dp, p.border, RoundedCornerShape(26.dp)),
            contentAlignment = Alignment.Center,
        ) { ModuLogo(56.dp) }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Bem-vindo ao ModuBoard", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = p.text, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(
                "Siga os passos abaixo para ativar e configurar seu teclado modular no Android",
                fontSize = 13.5.sp,
                color = p.textSecondary,
                textAlign = TextAlign.Center,
            )
        }

        // Passo 1
        OnboardingStepCard(
            number = 1,
            title = "Ativar nas Configurações do Sistema",
            description = "Habilite o ModuBoard na lista de teclados disponíveis no aparelho",
            done = step1Done,
            actionLabel = "Ativar no Sistema",
            enabled = true,
            onAction = {
                onNotify("Ative o ModuBoard na lista de teclados")
                openImeSystemSettings(context)
            },
            onDoneClick = { openImeSystemSettings(context) },
        )

        // Passo 2
        OnboardingStepCard(
            number = 2,
            title = "Selecionar Método de Entrada",
            description = "Defina o ModuBoard como seu teclado principal",
            done = step2Done,
            actionLabel = "Selecionar Teclado",
            enabled = step1Done,
            onAction = { if (step1Done) showImePicker(context) },
            onDoneClick = { showImePicker(context) },
        )

        // Passo 3
        ModuCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(p.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) { Text("3", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.accentText) }
                    Spacer(Modifier.size(13.dp))
                    Column {
                        Text("Idioma e Aparência Inicial", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                        Text(
                            "Deixe o idioma principal e o tema do seu jeito antes de começar",
                            fontSize = 12.5.sp,
                            color = p.textSecondary,
                        )
                    }
                }
                Column(Modifier.padding(start = 53.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ModuIcon(ModuGlyph.GLOBE, size = 14.dp, color = p.accent)
                        Text("Idioma principal", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
                    }
                    val languages = listOf(
                        "pt-BR" to "Português (Brasil)",
                        "en-US" to "Inglês (EUA)",
                        "es-ES" to "Espanhol",
                    )
                    var selectedLanguage by remember { mutableStateOf(readString(prefs, "modu_onboarding_language", "pt-BR")) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        languages.forEach { (code, label) ->
                            val selected = selectedLanguage == code
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) p.accentSoft else p.surfaceAlt)
                                    .border(1.dp, if (selected) p.accent else p.border, RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedLanguage = code
                                        prefs.edit { putString("modu_onboarding_language", code) }
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) p.accentText else p.textSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                    Text("Aparência", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
                    ModuSegmented(
                        listOf("Sistema" to "system", "Claro" to "light", "Escuro" to "dark"),
                        appearance,
                        {
                            appearance = it
                            prefs.edit { putString(ModuPrefs.APPEARANCE, it) }
                        },
                        Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            ModuPillButton(
                "Concluir e Começar",
                onClick = {
                    prefs.edit { putBoolean(ModuPrefs.ONBOARDING_DONE, true) }
                    onFinish()
                    onNotify("ModuBoard pronto para uso!")
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = canFinish,
                icon = ModuGlyph.CHECK,
            )
            Text(
                "Pular ativação por agora",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = p.textSecondary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        prefs.edit { putBoolean(ModuPrefs.ONBOARDING_DONE, true) }
                        onSkip()
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun OnboardingStepCard(
    number: Int,
    title: String,
    description: String,
    done: Boolean,
    actionLabel: String,
    enabled: Boolean,
    onAction: () -> Unit,
    onDoneClick: () -> Unit,
) {
    val p = moduPalette()
    ModuCard(
        container = if (done) p.greenSoft.copy(alpha = if (p.dark) 0.45f else 0.35f) else p.surface,
        borderColor = if (done) p.green.copy(alpha = 0.45f) else p.border,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (done) p.green else if (enabled) p.accent else p.border),
                contentAlignment = Alignment.Center,
            ) {
                if (done) ModuIcon(ModuGlyph.CHECK, size = 20.dp, color = if (p.dark) Color(0xFF1E3A28) else Color.White)
                else Text("$number", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (enabled) Color.White else p.textSecondary)
            }
            Spacer(Modifier.size(13.dp))
            Column(Modifier.weight(1f)) {
                Text("$number. $title", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                Text(description, fontSize = 12.5.sp, color = p.textSecondary, lineHeight = 16.sp)
            }
            Spacer(Modifier.size(10.dp))
            if (done) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(p.green.copy(alpha = 0.16f))
                        .clickable { onDoneClick() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    ModuIcon(ModuGlyph.CHECK, size = 13.dp, color = p.green)
                    Text(
                        if (number == 1) "Ativado" else "Selecionado",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.green,
                    )
                }
            } else {
                ModuPillButton(actionLabel, onAction, enabled = enabled)
            }
        }
    }
}
