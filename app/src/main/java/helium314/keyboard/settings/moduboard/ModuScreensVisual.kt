// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.latin.common.Constants.Separators
import helium314.keyboard.latin.moduboard.ModuCorners
import helium314.keyboard.latin.moduboard.voice.ModuVoice
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.ToolbarKey
import helium314.keyboard.latin.utils.defaultToolbarPref
import helium314.keyboard.latin.utils.prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/* ------------------------------------------- Aparência ---------------------------------------- */

private data class KeyScheme(val id: String, val title: String, val subtitle: String)

private val KEY_SCHEMES = listOf(
    KeyScheme("moduboard", "ModuBoard", "Superfícies Adwaita neutras com destaque #FF6EA0"),
    KeyScheme("dark", "ModuBoard Escuro", "Grafite com destaque rosa suave"),
    KeyScheme("black", "AMOLED Preto Puro", "Fundo #000000 para economia em telas OLED"),
    KeyScheme("pink", "Rosa (nativo)", "Tema rosa original do HeliBoard"),
    KeyScheme("dynamic", "Material Dinâmico", "Tons adaptativos do papel de parede (Android 12+)"),
)

private fun applyKeyScheme(context: Context, id: String) {
    val prefs = context.prefs()
    prefs.edit {
        when (id) {
            "moduboard" -> {
                putString(Settings.PREF_THEME_COLORS, KeyboardTheme.THEME_LIGHT)
                putString(Settings.PREF_THEME_COLORS_NIGHT, KeyboardTheme.THEME_DARK)
            }
            "dark" -> {
                putString(Settings.PREF_THEME_COLORS, KeyboardTheme.THEME_DARKER)
                putString(Settings.PREF_THEME_COLORS_NIGHT, KeyboardTheme.THEME_DARKER)
            }
            "black" -> {
                putString(Settings.PREF_THEME_COLORS, KeyboardTheme.THEME_BLACK)
                putString(Settings.PREF_THEME_COLORS_NIGHT, KeyboardTheme.THEME_BLACK)
            }
            "pink" -> {
                putString(Settings.PREF_THEME_COLORS, KeyboardTheme.THEME_PINK)
                putString(Settings.PREF_THEME_COLORS_NIGHT, KeyboardTheme.THEME_PINK)
            }
            "dynamic" -> {
                putString(Settings.PREF_THEME_COLORS, KeyboardTheme.THEME_DYNAMIC)
                putString(Settings.PREF_THEME_COLORS_NIGHT, KeyboardTheme.THEME_DYNAMIC)
            }
        }
    }
    KeyboardSwitcher.getInstance().setThemeNeedsReload()
    writePref(context, ModuPrefKeys.THEME_MODE) { } // força notificação de mudança
}

@Composable
fun ModuAppearanceScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val themeMode = rememberStringPref(ModuPrefKeys.THEME_MODE, ModuPrefKeys.THEME_SYSTEM)
    val scheme = rememberStringPref(Settings.PREF_THEME_COLORS, KeyboardTheme.THEME_LIGHT)
    val borders = rememberBoolPref(Settings.PREF_THEME_KEY_BORDERS, Defaults.PREF_THEME_KEY_BORDERS)
    val heightKey = Settings.PREF_KEYBOARD_HEIGHT_SCALE_PREFIX + "_false_false"
    val height = rememberFloatPref(heightKey, 1f)

    val selectedScheme = when (scheme) {
        KeyboardTheme.THEME_DARK, KeyboardTheme.THEME_DARKER -> "dark"
        KeyboardTheme.THEME_BLACK -> "black"
        KeyboardTheme.THEME_PINK -> "pink"
        KeyboardTheme.THEME_DYNAMIC -> "dynamic"
        else -> "moduboard"
    }

    ModuScreen(title = "Aparência", subtitle = "Visual e Layout do Teclado", onBack = onBack) {
        ModuGroup(title = "Tema do Aplicativo") {
            Column(Modifier.padding(16.dp)) {
                ModuThemePicker(themeMode) { setModuThemeMode(ctx, it) }
            }
            ModuDivider()
            ModuNote("Claro e Escuro valem para o ModuBoard; o teclado segue o sistema quando o modo é Sistema.")
        }

        ModuGroup(title = "Esquema de Cores das Teclas") {
            KEY_SCHEMES.forEachIndexed { index, item ->
                val selected = item.id == selectedScheme
                ModuActionRow(
                    title = item.title,
                    subtitle = item.subtitle,
                    onClick = { applyKeyScheme(ctx, item.id) },
                    leading = {
                        val dot = when (item.id) {
                            "moduboard" -> Color(0xFFFF6EA0)
                            "dark" -> Color(0xFF4D4D4D)
                            "black" -> Color(0xFF000000)
                            "pink" -> Color(0xFFE662A0)
                            else -> Color(0xFF6750A4)
                        }
                        ModuColoredDot(dot, glyph = ModuGlyph.PALETTE)
                    },
                    trailing = if (selected) {
                        {
                            ModuGlyphIcon(
                                ModuGlyph.CHECK,
                                moduColors().accent,
                                Modifier.size(18.dp),
                                2.2.dp,
                            )
                        }
                    } else null,
                    showDivider = index < KEY_SCHEMES.size - 1,
                )
            }
        }

        ModuGroup(title = "Geometria e Bordas") {
            ModuSwitchRow(
                title = "Mostrar bordas nas teclas",
                subtitle = "Delimita cada tecla com contorno e leve relevo",
                checked = borders.value,
                onCheckedChange = {
                    borders.set(ctx, it)
                    KeyboardSwitcher.getInstance().setThemeNeedsReload()
                },
            )
            ModuSliderRow(
                title = "Altura do teclado",
                subtitle = "Ajuste proporcional em relação à altura padrão",
                value = height.value,
                valueRange = 0.8f..1.2f,
                steps = 7,
                valueLabel = "${(height.value * 100).toInt()}%",
                onValueChange = { height.set(ctx, it, commit = false) },
                onValueChangeFinished = {
                    height.set(ctx, height.value)
                    KeyboardSwitcher.getInstance().setThemeNeedsReload()
                },
                minLabel = "80%",
                maxLabel = "120%",
                showDivider = false,
            )
        }
    }
}

/* ------------------------------------- Barra de Ferramentas ----------------------------------- */

private fun toolbarKeyEnabled(prefs: android.content.SharedPreferences, key: ToolbarKey): Boolean =
    prefs.getString(Settings.PREF_TOOLBAR_KEYS, defaultToolbarPref)!!
        .split(Separators.ENTRY)
        .any { it.substringBefore(Separators.KV) == key.name && it.endsWith("true") }

private fun setToolbarKeys(context: Context, keys: List<ToolbarKey>, enabled: Boolean) {
    val prefs = context.prefs()
    val entries = prefs.getString(Settings.PREF_TOOLBAR_KEYS, defaultToolbarPref)!!
        .split(Separators.ENTRY)
        .map { entry ->
            val name = entry.substringBefore(Separators.KV)
            if (keys.any { it.name == name }) name + Separators.KV + enabled else entry
        }
    prefs.edit { putString(Settings.PREF_TOOLBAR_KEYS, entries.joinToString(Separators.ENTRY)) }
    KeyboardSwitcher.getInstance().setThemeNeedsReload()
    writePref(context, Settings.PREF_TOOLBAR_KEYS) { }
}

@Composable
fun ModuToolbarScreen(onBack: () -> Unit, onOpenFullToolbar: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = ctx.prefs()
    val mode = rememberStringPref(Settings.PREF_TOOLBAR_MODE, Defaults.PREF_TOOLBAR_MODE)
    val toolbarEnabled = mode != "HIDDEN"

    ModuScreen(title = "Barra de Ferramentas", subtitle = "Visual e Layout do Teclado", onBack = onBack) {
        ModuGroup(title = "Barra Superior do Teclado") {
            ModuSwitchRow(
                title = "Ativar barra de ferramentas",
                subtitle = "Exibe atalhos rápidos acima das teclas e da barra de sugestões",
                checked = toolbarEnabled,
                onCheckedChange = { on ->
                    prefs.edit {
                        putString(Settings.PREF_TOOLBAR_MODE, if (on) "EXPANDABLE" else "HIDDEN")
                    }
                    KeyboardSwitcher.getInstance().setThemeNeedsReload()
                    writePref(ctx, Settings.PREF_TOOLBAR_MODE) { }
                },
                showDivider = false,
            )
        }

        val items = listOf(
            Triple("Área de Transferência", "Acesso rápido aos textos copiados recentemente", listOf(ToolbarKey.CLIPBOARD)),
            Triple("Emojis", "Abre o painel rápido de emojis", listOf(ToolbarKey.EMOJI)),
            Triple("Configurações", "Atalho direto para as preferências do ModuBoard", listOf(ToolbarKey.SETTINGS)),
            Triple("Desfazer / Refazer", "Botões para reverter ou refazer alterações no texto", listOf(ToolbarKey.UNDO, ToolbarKey.REDO)),
            Triple("Cursor de Texto", "Setas de precisão para mover o cursor caractere a caractere", listOf(ToolbarKey.LEFT, ToolbarKey.RIGHT)),
            Triple("Modo Uma Mão", "Alterna o teclado compacto à esquerda ou à direita", listOf(ToolbarKey.ONE_HANDED)),
        )

        var tick by remember { mutableIntStateOf(0) }
        ModuGroup(title = "Ícones Disponíveis na Barra") {
            items.forEachIndexed { index, item ->
                val checked = remember(tick, mode) {
                    item.third.any { toolbarKeyEnabled(prefs, it) }
                }
                ModuSwitchRow(
                    title = item.first,
                    subtitle = item.second,
                    checked = checked,
                    enabled = toolbarEnabled,
                    onCheckedChange = {
                        setToolbarKeys(ctx, item.third, it)
                        tick++
                    },
                    showDivider = index < items.size - 1,
                )
            }
        }

        ModuPillButton(
            text = "Personalizar itens (completo)",
            onClick = onOpenFullToolbar,
            filled = false,
            modifier = Modifier.fillMaxWidth(),
        )
        ModuNote("Os toggles gravam em toolbar_keys; a tela completa do HeliBoard permite reordenar, fixar e escolher o modo da barra.")
    }
}

/* ------------------------------------- Layouts secundários ------------------------------------ */

@Composable
fun ModuSecondaryScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val numberRow = rememberBoolPref(Settings.PREF_SHOW_NUMBER_ROW, Defaults.PREF_SHOW_NUMBER_ROW)
    val emojiKey = rememberBoolPref(Settings.PREF_SHOW_EMOJI_KEY, Defaults.PREF_SHOW_EMOJI_KEY)
    val langKey = rememberBoolPref(Settings.PREF_SHOW_LANGUAGE_SWITCH_KEY, Defaults.PREF_SHOW_LANGUAGE_SWITCH_KEY)
    val longPress = rememberIntPref(Settings.PREF_KEY_LONGPRESS_TIMEOUT, Defaults.PREF_KEY_LONGPRESS_TIMEOUT)

    ModuScreen(title = "Layouts secundários", subtitle = "Visual e Layout do Teclado", onBack = onBack) {
        ModuGroup(title = "Teclas Adicionais") {
            ModuSwitchRow(
                title = "Linha numérica dedicada no topo",
                subtitle = "Exibe os números de 1 a 0 permanentemente acima das letras",
                checked = numberRow.value,
                onCheckedChange = {
                    numberRow.set(ctx, it)
                    KeyboardSwitcher.getInstance().setThemeNeedsReload()
                },
            )
            ModuSwitchRow(
                title = "Tecla de emoji dedicada",
                subtitle = "Adiciona um botão exclusivo de emojis ao lado da barra de espaço",
                checked = emojiKey.value,
                onCheckedChange = {
                    emojiKey.set(ctx, it)
                    KeyboardSwitcher.getInstance().setThemeNeedsReload()
                },
            )
            ModuSwitchRow(
                title = "Tecla de troca de idioma",
                subtitle = "Mostra o ícone de globo para alternar entre os idiomas ativos",
                checked = langKey.value,
                onCheckedChange = {
                    langKey.set(ctx, it)
                    KeyboardSwitcher.getInstance().setThemeNeedsReload()
                },
                showDivider = false,
            )
        }

        ModuGroup(title = "Acentos e Símbolos Secundários") {
            ModuSliderRow(
                title = "Atraso ao pressionar e segurar",
                subtitle = "Tempo para exibir o menu de acentos e símbolos",
                value = longPress.value.toFloat(),
                valueRange = 100f..700f,
                steps = 11,
                valueLabel = "${longPress.value}ms",
                onValueChange = { longPress.set(ctx, it.toInt(), commit = false) },
                onValueChangeFinished = { longPress.set(ctx, longPress.value) },
                minLabel = "100ms",
                maxLabel = "700ms",
                showDivider = false,
            )
        }
    }
}

/* -------------------------------------------- Módulos ----------------------------------------- */

@Composable
fun ModuModulesScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = ctx.prefs()
    var tick by remember { mutableIntStateOf(0) }
    val active = remember(tick) { activeModuleCount(ctx) }

    ModuScreen(title = "Módulos", subtitle = "Visual e Layout do Teclado", onBack = onBack) {
        ModuGroup(title = "Extensões do Teclado") {
            MODU_MODULES.forEachIndexed { index, module ->
                val key = ModuPrefKeys.module(module.key)
                val state = remember(tick) {
                    ModuBoolPrefHolder(prefs.getBoolean(key, false))
                }
                ModuSwitchRow(
                    title = module.title,
                    subtitle = module.description,
                    checked = state.value,
                    onCheckedChange = { on ->
                        state.value = on
                        prefs.edit { putBoolean(key, on) }
                        // módulos implementados ajustam o motor na hora (ex.: one-handed)
                        applyModuleEffects(ctx, module.key, on)
                        tick++
                        writePref(ctx, key) { }
                    },
                    leading = {
                        ModuColoredDot(
                            Color(module.accent),
                            glyph = when (module.key) {
                                "calc" -> ModuGlyph.SLIDERS
                                "dev" -> ModuGlyph.WRENCH
                                "onehand" -> ModuGlyph.BLOCKS
                                "gestures" -> ModuGlyph.KEYBOARD
                                "diagonal_gestures" -> ModuGlyph.KEYBOARD
                                "voice" -> ModuGlyph.GLOBE
                                "ai" -> ModuGlyph.SPARKLES
                                else -> ModuGlyph.TOOLBAR
                            },
                        )
                    },
                    showDivider = index < MODU_MODULES.size - 1,
                )
            }
        }

        // Ajustes do módulo de gestos (aparecem só quando ele está ativo)
        if (remember(tick) { prefs.getBoolean(ModuPrefKeys.module("gestures"), false) }) {
            val sensitivity = remember(tick) { ModuCorners.sensitivity(ctx) }
            val hints = remember(tick) { prefs.getBoolean(ModuCorners.HINTS_KEY, true) }
            ModuGroup(title = "Gestos Diagonais") {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sensibilidade do arrasto", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ModuCorners.SENSITIVITY_SHORT to "Curto",
                            ModuCorners.SENSITIVITY_DEFAULT to "Padrão",
                            ModuCorners.SENSITIVITY_LONG to "Longo",
                        ).forEach { (id, label) ->
                            ModuPillButton(
                                text = label,
                                filled = sensitivity == id,
                                onClick = {
                                    ModuCorners.setSensitivity(ctx, id)
                                    KeyboardSwitcher.getInstance().setThemeNeedsReload()
                                    tick++
                                },
                            )
                        }
                    }
                    Text(
                        "Curto dispara com pouco movimento; Longo exige um arrasto maior antes do canto aparecer.",
                        color = moduColors().accentText,
                        fontSize = 12.sp,
                    )
                }
                ModuSwitchRow(
                    title = "Mostrar dicas nos cantos",
                    subtitle = "Rótulos discretos nas teclas com o módulo ativo",
                    checked = hints,
                    onCheckedChange = { on ->
                        prefs.edit { putBoolean(ModuCorners.HINTS_KEY, on) }
                        KeyboardSwitcher.getInstance().setThemeNeedsReload()
                        tick++
                    },
                )
                Column(Modifier.padding(16.dp)) {
                    ModuGesturePreview(
                        letter = "Q",
                        hints = hints,
                        corners = listOf("1", "!", "@", "#"),
                    )
                }
            }
        }

        // Controles da voz offline: só aparecem com o módulo ligado
        if (remember(tick) { prefs.getBoolean(ModuPrefKeys.module("voice"), false) }) {
            ModuVoiceGroup(tick = tick, onChanged = { tick++ })
        }

        // Assistente de IA: provedor, chave, modelo, teste e prompts próprios
        if (remember(tick) { prefs.getBoolean(ModuPrefKeys.module("ai"), false) }) {
            ModuAiSettingsGroup(tick = tick, onChanged = { tick++ })
        }

        ModuGroup(title = "Estado") {
            ModuActionRow(
                title = "$active de ${MODU_MODULES.size} módulos ativos",
                subtitle = "Flags persistidas em moduboard_module_*, desativadas por padrão",
                onClick = { },
                leading = { ModuCategoryIcon(ModuCategory.MODULES) },
                showDivider = false,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ModuNote("Ativos nesta versão: _calc (pílula de resultado), _dev (fileira Esc/Tab/Ctrl/Alt/setas/símbolos), _onehand (one-handed com escala ampliada), _gestures (cantos com números, símbolos e atalhos), _voice (ditado local com Whisper a partir do microfone da barra superior) e _ai (painel ✨ que corrige, reescreve, resume e traduz com o seu provedor).")
        }
    }
}

/** Prévia estática de uma tecla com os quatro cantos do módulo de gestos. */
@Composable
private fun ModuGesturePreview(letter: String, hints: Boolean, corners: List<String>) {
    val c = moduColors()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (c.isDark) Color(0xFF2A2A2A) else Color.White),
    ) {
        Text(
            letter,
            modifier = Modifier.align(Alignment.Center),
            color = if (c.isDark) Color(0xFFECECEC) else Color(0xFF1E1E1E),
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
        )
        if (hints) {
            val soft = if (c.isDark) Color(0x99FFFFFF) else Color(0x99000000)
            Text(corners[0], Modifier.align(Alignment.TopStart).padding(10.dp), color = soft, fontSize = 11.sp)
            Text(corners[1], Modifier.align(Alignment.TopEnd).padding(10.dp), color = soft, fontSize = 11.sp)
            Text(corners[2], Modifier.align(Alignment.BottomStart).padding(10.dp), color = soft, fontSize = 11.sp)
            Text(corners[3], Modifier.align(Alignment.BottomEnd).padding(10.dp), color = soft, fontSize = 11.sp)
        }
    }
}

/**
 * Controles do modelo Whisper: seletor Rápido/Equilibrado, status do download com
 * barra de progresso real, idioma padrão e baixar/excluir. Nada fica embutido no APK.
 */
@Composable
private fun ModuVoiceGroup(tick: Int, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = moduColors()
    var modelId by remember(tick) { mutableStateOf(ModuVoice.selectedModelId(ctx)) }
    var downloading by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }

    ModuGroup(title = "Voz Offline (Whisper)") {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Modelo local", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModuVoice.MODELS.forEach { model ->
                    ModuPillButton(
                        text = "${model.title} · ${model.approxMb} MB",
                        filled = model.id == modelId,
                        onClick = {
                            if (downloading == null) {
                                ModuVoice.setSelectedModel(ctx, model.id)
                                modelId = model.id
                                message = null
                            }
                        },
                    )
                }
            }
            val model = ModuVoice.modelById(modelId)
            val downloaded = ModuVoice.isDownloaded(ctx, model)
            Text(model.hint, color = c.accentText, fontSize = 12.sp)
            Text(
                if (downloaded) "Baixado: filesDir/whisper/${model.fileName}" else "Ainda não baixado",
                fontSize = 12.sp,
            )
            if (downloading == model.id) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Baixando… $progress%", fontSize = 12.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!downloaded) {
                    ModuPillButton(
                        text = "Baixar ${model.approxMb} MB",
                        filled = true,
                        onClick = {
                            if (downloading != null) return@ModuPillButton
                            downloading = model.id
                            progress = 0
                            message = null
                            scope.launch {
                                val result = ModuVoice.download(ctx, model) { percent, _ ->
                                    withContext(Dispatchers.Main) { progress = percent }
                                }
                                result.fold(
                                    onSuccess = { message = "Modelo pronto para uso" },
                                    onFailure = { message = "Falha no download: ${it.message ?: "erro"}" },
                                )
                                downloading = null
                                onChanged()
                            }
                        },
                    )
                } else {
                    ModuPillButton(
                        text = "Excluir modelo",
                        filled = false,
                        onClick = {
                            ModuVoice.delete(ctx, model)
                            message = "Modelo removido"
                            onChanged()
                        },
                    )
                }
            }
            message?.let { Text(it, color = c.accentText, fontSize = 12.sp) }
            Text("Idioma padrão: Português (pt)", fontWeight = FontWeight.SemiBold)
            Text(
                "A transcrição roda inteira no aparelho com whisper.cpp (16 kHz mono). O modelo só é baixado por HTTPS do repositório oficial quando você pedir.",
                color = c.accentText,
                fontSize = 12.sp,
            )
        }
    }
}

/** Estado local simples para os módulos (evita recriar a preferência a cada toque). */
private class ModuBoolPrefHolder(initial: Boolean) {
    var value by mutableStateOf(initial)
}
