// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.moduboard.ModuCorners
import helium314.keyboard.latin.moduboard.voice.ModuVoice
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.JniUtils
import helium314.keyboard.latin.utils.prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/* -------------------------------------------- Módulos ----------------------------------------- */

@Composable
fun ModuModulesScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = ctx.prefs()
    var tick by remember { mutableIntStateOf(0) }
    val active = remember(tick) { activeModuleCount(ctx) }

    ModuScreen(
        title = "Módulos",
        subtitle = "Módulos e Memória · $active de ${MODU_MODULES.size} ativos",
        onBack = onBack,
    ) {
        MODU_MODULES.forEach { module ->
            val key = ModuPrefKeys.module(module.key)
            var enabled by remember(tick, key) { mutableStateOf(prefs.getBoolean(key, false)) }
            ModuGroup(title = module.title) {
                ModuSwitchRow(
                    title = if (enabled) "Ativado" else "Desativado",
                    subtitle = module.description,
                    checked = enabled,
                    onCheckedChange = { on ->
                        enabled = on
                        prefs.edit { putBoolean(key, on) }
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
                                "gestures", "diagonal_gestures" -> ModuGlyph.KEYBOARD
                                "voice" -> ModuGlyph.GLOBE
                                "ai" -> ModuGlyph.SPARKLES
                                "clipboard" -> ModuGlyph.BOOK
                                "touchpad" -> ModuGlyph.CHEVRON_RIGHT
                                "split" -> ModuGlyph.KEYBOARD
                                "glide" -> ModuGlyph.PALETTE
                                else -> ModuGlyph.TOOLBAR
                            },
                        )
                    },
                    showDivider = false,
                )
                if (enabled) {
                    ModuDivider()
                    moduleSettings(module.key, tick) { tick++ }
                }
            }
        }

        ModuNote(
            "Cada módulo só ajusta o motor quando você o ativa; nada é desligado sem a sua ação. " +
                "Flags persistidas em moduboard_module_*.",
        )
    }
}

@Composable
private fun moduleSettings(key: String, tick: Int, onChanged: () -> Unit) {
    when (key) {
        "gestures" -> ModuGestureGroup(tick) { onChanged() }
        "voice" -> ModuVoiceGroup(tick = tick, onChanged = onChanged)
        "ai" -> ModuAiSettingsGroup(tick = tick, onChanged = onChanged)
        "clipboard" -> ModuPrefRows(
            listOf(
                Settings.PREF_ENABLE_CLIPBOARD_HISTORY,
                Settings.PREF_CLIPBOARD_HISTORY_RETENTION_TIME,
                Settings.PREF_CLIPBOARD_HISTORY_PINNED_FIRST,
                Settings.PREF_CLIPBOARD_USE_FILES,
                Settings.PREF_CLIPBOARD_FILES_SIZE_LIMIT,
                Settings.PREF_CLIPBOARD_TOOLBAR_KEYS,
                Settings.PREF_SUGGEST_CLIPBOARD_CONTENT,
            ),
        )
        "touchpad" -> ModuPrefRows(
            listOf(
                Settings.PREF_SPACE_HORIZONTAL_SWIPE,
                Settings.PREF_SPACE_VERTICAL_SWIPE,
                Settings.PREF_LANGUAGE_SWIPE_DISTANCE,
                Settings.PREF_TOUCHPAD_SENSITIVITY,
                Settings.PREF_TOUCHPAD_EDGE_SCROLL,
                Settings.PREF_DELETE_SWIPE,
                Settings.PREF_SPACE_TO_CHANGE_LANG,
            ),
        )
        "split" -> ModuPrefRows(
            listOf(
                Settings.PREF_ENABLE_SPLIT_KEYBOARD,
                Settings.PREF_SPLIT_SPACER_SCALE_PREFIX,
            ),
        )
        "glide" -> {
            if (!JniUtils.sHaveGestureLib) {
                Text(
                    "Biblioteca de gestos não instalada neste APK; ative os gestos ou carregue uma " +
                        "biblioteca externa em Extras → Motor e Depuração.",
                    fontSize = 12.sp,
                    color = moduColors().subtle,
                    modifier = Modifier.padding(16.dp),
                )
            }
            ModuPrefRows(
                listOf(
                    Settings.PREF_GESTURE_INPUT,
                    Settings.PREF_GESTURE_PREVIEW_TRAIL,
                    Settings.PREF_GESTURE_TRAIL_FADEOUT_DURATION,
                    Settings.PREF_GESTURE_FLOATING_PREVIEW_TEXT,
                    Settings.PREF_GESTURE_FLOATING_PREVIEW_DYNAMIC,
                    Settings.PREF_GESTURE_SPACE_AWARE,
                    Settings.PREF_GESTURE_FAST_TYPING_COOLDOWN,
                ),
            )
        }
        else -> ModuNote("Este módulo não tem ajustes próprios; ele age direto na barra superior do teclado.")
    }
}

/** Sensibilidade e dicas dos gestos diagonais. */
@Composable
private fun ModuGestureGroup(tick: Int, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = ctx.prefs()
    val sensitivity = remember(tick) { ModuCorners.sensitivity(ctx) }
    val hints = remember(tick) { prefs.getBoolean(ModuCorners.HINTS_KEY, true) }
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
                        onChanged()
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
            onChanged()
        },
        showDivider = false,
    )
    Column(Modifier.padding(16.dp)) {
        ModuGesturePreview(letter = "Q", hints = hints, corners = listOf("1", "!", "@", "#"))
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
 * barra de progresso real, idioma padrão e baixar/excluir.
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
            LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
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
        Text(
            "A transcrição roda inteira no aparelho com whisper.cpp (16 kHz mono). O modelo só é " +
                "baixado por HTTPS do repositório oficial quando você pedir.",
            color = c.accentText,
            fontSize = 12.sp,
        )
    }
}
