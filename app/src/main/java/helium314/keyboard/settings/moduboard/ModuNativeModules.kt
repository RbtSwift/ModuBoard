// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.view.Gravity
import android.provider.UserDictionary
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import helium314.keyboard.latin.common.Constants.Separators
import helium314.keyboard.latin.common.FileUtils
import helium314.keyboard.latin.database.ClipboardDao
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.ChecksumCalculator
import helium314.keyboard.latin.utils.IntentUtils
import helium314.keyboard.latin.utils.JniUtils
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.latin.utils.protectedPrefs
import helium314.keyboard.settings.filePicker
import java.io.File

// ---------------------------------------------------------------------------------------------
// Módulo 5 — Digitação por Deslize
// ---------------------------------------------------------------------------------------------

/** Nome e caminho reais da biblioteca de gestos importada (ver `JniUtils`). */
private const val GESTURE_LIB_FILE = JniUtils.JNI_LIB_IMPORT_FILE_NAME

private fun gestureLibFile(context: Context) = File(context.filesDir, GESTURE_LIB_FILE)

/** Copia o arquivo validado para o local real e grava o checksum usado pelo `JniUtils`. */
private fun installGestureLib(context: Context, source: File, checksum: String): Boolean = runCatching {
    val target = gestureLibFile(context)
    target.delete()
    context.protectedPrefs().edit(commit = true) { putString(Settings.PREF_LIBRARY_CHECKSUM, checksum) }
    source.copyTo(target, overwrite = true)
    target.setReadOnly()
    source.delete()
    true
}.getOrDefault(false)

private fun removeGestureLib(context: Context): Boolean = runCatching {
    gestureLibFile(context).delete()
    context.protectedPrefs().edit(commit = true) { remove(Settings.PREF_LIBRARY_CHECKSUM) }
    true
}.getOrDefault(false)

@Composable
internal fun GlideModule(enabled: Boolean, forceAdvanced: Boolean, onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var refresh by remember { mutableIntStateOf(0) }
    var pendingLib by remember { mutableStateOf<File?>(null) }
    var confirmRemove by remember { mutableStateOf(false) }

    val libLoaded = JniUtils.sHaveGestureLib
    val libFilePresent = remember(refresh) { gestureLibFile(context).exists() }

    // Fluxo real do HeliBoard: copia o .so para um temporário, calcula o SHA-256 e só então instala.
    val launcher = filePicker { uri ->
        runCatching {
            val temp = File(context.filesDir, "tmplib")
            FileUtils.copyContentUriToNewFile(uri, context, temp)
            val checksum = ChecksumCalculator.checksum(temp) ?: ""
            if (checksum == JniUtils.expectedDefaultChecksum()) {
                if (installGestureLib(context, temp, checksum)) {
                    refresh++
                    onNotify("Biblioteca importada — reinicie o ModuBoard para ativá-la")
                } else {
                    temp.delete()
                    onNotify("Não foi possível gravar a biblioteca")
                }
            } else {
                pendingLib = temp
            }
        }.onFailure {
            onNotify("Arquivo inválido: escolha um $GESTURE_LIB_FILE compatível")
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuCard(
            container = when {
                libLoaded -> p.green.copy(alpha = if (p.dark) 0.16f else 0.10f)
                else -> p.surface
            },
            borderColor = if (libLoaded) p.green.copy(alpha = 0.45f) else p.border,
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.size(34.dp).clip(CircleShape)
                            .background(if (libLoaded) p.green else p.surfaceAlt),
                        contentAlignment = Alignment.Center,
                    ) {
                        ModuIcon(
                            if (libLoaded) ModuGlyph.CHECK else ModuGlyph.GLIDE,
                            size = 17.dp,
                            color = if (libLoaded) androidx.compose.ui.graphics.Color.White else p.textSecondary,
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            when {
                                libLoaded -> "Biblioteca de deslize ativa"
                                libFilePresent -> "Biblioteca importada, aguardando reinício"
                                else -> "Biblioteca de deslize ausente"
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.text,
                            lineHeight = 18.sp,
                        )
                        Text(
                            when {
                                libLoaded -> "O motor de gestos está carregado neste aparelho."
                                libFilePresent -> "Feche e reabra o ModuBoard para carregar o arquivo .so."
                                else -> "Este build não inclui a biblioteca nativa de gestos."
                            },
                            fontSize = 12.sp,
                            color = p.textSecondary,
                            lineHeight = 16.sp,
                        )
                    }
                }
                if (!libLoaded) {
                    Text(
                        "A digitação por deslize precisa de uma biblioteca nativa ($GESTURE_LIB_FILE) " +
                            "compatível com ${Build.SUPPORTED_ABIS.firstOrNull() ?: "este aparelho"}. " +
                            "Sem ela, o deslize não reconhece palavras — as opções abaixo continuam válidas.",
                        fontSize = 11.5.sp,
                        color = p.textSecondary,
                        lineHeight = 16.sp,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModuPillButton(
                        if (libFilePresent) "Substituir biblioteca (.so)" else "Carregar biblioteca (.so)",
                        onClick = {
                            val intent = IntentUtils.getResolvableTypeIntent(context, "application/octet-stream")
                                .setAction(Intent.ACTION_OPEN_DOCUMENT)
                            runCatching { launcher.launch(intent) }
                                .onFailure { onNotify("Nenhum gerenciador de arquivos disponível") }
                        },
                    )
                    if (libFilePresent) {
                        ModuPillButton(
                            "Remover biblioteca",
                            onClick = { confirmRemove = true },
                            variant = "danger",
                            icon = ModuGlyph.TRASH,
                        )
                    }
                }
            }
        }

        ModuleCard {
            PrefToggle(
                Settings.PREF_GESTURE_PREVIEW_TRAIL,
                "Mostrar trilha do deslize",
                Defaults.PREF_GESTURE_PREVIEW_TRAIL,
                "Desenha o caminho do dedo sobre as teclas",
                enabled = enabled,
            )
            PrefToggle(
                Settings.PREF_GESTURE_FLOATING_PREVIEW_TEXT,
                "Prévia flutuante da palavra",
                Defaults.PREF_GESTURE_FLOATING_PREVIEW_TEXT,
                "Mostra a palavra reconhecida acima do dedo",
                enabled = enabled,
            )
            PrefToggle(
                Settings.PREF_GESTURE_FLOATING_PREVIEW_DYNAMIC,
                "Prévia dinâmica",
                Defaults.PREF_GESTURE_FLOATING_PREVIEW_DYNAMIC,
                "Segue a preferência de animações do sistema",
                enabled = enabled,
                onChanged = { value ->
                    val followSystem = value == Settings.readGestureDynamicPreviewDefault(context)
                    prefs.edit { putBoolean(Settings.PREF_GESTURE_DYNAMIC_PREVIEW_FOLLOW_SYSTEM, followSystem) }
                },
            )
            PrefToggle(
                Settings.PREF_GESTURE_SPACE_AWARE,
                "Respeitar espaços entre palavras",
                Defaults.PREF_GESTURE_SPACE_AWARE,
                "Não adiciona espaço onde já existe um",
                enabled = enabled,
            )
            PrefToggle(
                Settings.PREF_AUTOSPACE_BEFORE_GESTURE_TYPING,
                "Espaço automático antes do deslize",
                Defaults.PREF_AUTOSPACE_BEFORE_GESTURE_TYPING,
                enabled = enabled,
            )
            PrefToggle(
                Settings.PREF_AUTOSPACE_AFTER_GESTURE_TYPING,
                "Espaço automático após o deslize",
                Defaults.PREF_AUTOSPACE_AFTER_GESTURE_TYPING,
                enabled = enabled,
                divider = false,
            )
        }

        ModuAdvancedAccordion(forceOpen = forceAdvanced) {
            ModuleCard {
                PrefIntSlider(
                    Settings.PREF_GESTURE_TRAIL_FADEOUT_DURATION,
                    "Duração da trilha",
                    Defaults.PREF_GESTURE_TRAIL_FADEOUT_DURATION,
                    100..1900,
                    steps = 179,
                    subtitle = "Tempo até a trilha desaparecer",
                    enabled = enabled,
                    valueLabel = { "$it ms" },
                )
                PrefIntSlider(
                    Settings.PREF_GESTURE_FAST_TYPING_COOLDOWN,
                    "Intervalo de digitação rápida",
                    Defaults.PREF_GESTURE_FAST_TYPING_COOLDOWN,
                    0..500,
                    steps = 49,
                    subtitle = "Pausa mínima após digitar antes de aceitar um deslize",
                    enabled = enabled,
                    valueLabel = { if (it <= 0) "Instantâneo" else "$it ms" },
                )
                ModuActionRow(
                    "Restaurar padrões do deslize",
                    "Trilha, prévia, espaço automático e tempos",
                    onClick = {
                        prefs.edit {
                            putBoolean(Settings.PREF_GESTURE_PREVIEW_TRAIL, Defaults.PREF_GESTURE_PREVIEW_TRAIL)
                            putBoolean(Settings.PREF_GESTURE_FLOATING_PREVIEW_TEXT, Defaults.PREF_GESTURE_FLOATING_PREVIEW_TEXT)
                            putBoolean(Settings.PREF_GESTURE_FLOATING_PREVIEW_DYNAMIC, Settings.readGestureDynamicPreviewDefault(context))
                            putBoolean(Settings.PREF_GESTURE_SPACE_AWARE, Defaults.PREF_GESTURE_SPACE_AWARE)
                            putBoolean(Settings.PREF_AUTOSPACE_BEFORE_GESTURE_TYPING, Defaults.PREF_AUTOSPACE_BEFORE_GESTURE_TYPING)
                            putBoolean(Settings.PREF_AUTOSPACE_AFTER_GESTURE_TYPING, Defaults.PREF_AUTOSPACE_AFTER_GESTURE_TYPING)
                            putInt(Settings.PREF_GESTURE_FAST_TYPING_COOLDOWN, Defaults.PREF_GESTURE_FAST_TYPING_COOLDOWN)
                            putInt(Settings.PREF_GESTURE_TRAIL_FADEOUT_DURATION, Defaults.PREF_GESTURE_TRAIL_FADEOUT_DURATION)
                        }
                        ModuAdvancedKeys.forEach { applyPrefChange(context, it) }
                        refresh++
                        onNotify("Padrões do deslize restaurados")
                    },
                )
                ModuActionRow(
                    "Biblioteca de gestos (.so)",
                    if (libFilePresent) "Arquivo importado — remover ou substituir" else "Nenhum arquivo importado",
                    onClick = {
                        if (libFilePresent) {
                            confirmRemove = true
                        } else {
                            val intent = IntentUtils.getResolvableTypeIntent(context, "application/octet-stream")
                                .setAction(Intent.ACTION_OPEN_DOCUMENT)
                            runCatching { launcher.launch(intent) }
                                .onFailure { onNotify("Nenhum gerenciador de arquivos disponível") }
                        }
                    },
                    divider = false,
                )
            }
        }

        if (!enabled) {
            Text(
                "Ative a digitação por deslize para liberar estes ajustes.",
                fontSize = 11.5.sp,
                color = p.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    pendingLib?.let { temp ->
        ModuDialog(
            "Biblioteca diferente da esperada",
            null,
            onDismiss = { temp.delete(); pendingLib = null },
        ) {
            Text(
                "O arquivo não corresponde ao checksum esperado para " +
                    "${Build.SUPPORTED_ABIS.firstOrNull() ?: "este aparelho"}. " +
                    "Usar mesmo assim pode impedir o teclado de carregar a biblioteca.",
                fontSize = 12.5.sp,
                color = p.textSecondary,
                lineHeight = 17.sp,
            )
            ModuDialogActions(
                confirmLabel = "Usar mesmo assim",
                onConfirm = {
                    val checksum = ChecksumCalculator.checksum(temp) ?: ""
                    val ok = installGestureLib(context, temp, checksum)
                    pendingLib = null
                    refresh++
                    onNotify(
                        if (ok) "Biblioteca importada — reinicie o ModuBoard para ativá-la"
                        else "Não foi possível gravar a biblioteca"
                    )
                },
                onDismiss = { temp.delete(); pendingLib = null },
            )
        }
    }

    if (confirmRemove) {
        ModuConfirmDialog(
            title = "Remover biblioteca de deslize?",
            message = "O arquivo $GESTURE_LIB_FILE será apagado. A digitação por deslize deixa de reconhecer palavras até você importar outra biblioteca.",
            confirmLabel = "Remover",
            onConfirm = {
                val ok = removeGestureLib(context)
                confirmRemove = false
                refresh++
                onNotify(if (ok) "Biblioteca removida — reinicie o ModuBoard" else "Não foi possível remover a biblioteca")
            },
            onDismiss = { confirmRemove = false },
        )
    }
}

private val ModuAdvancedKeys = listOf(
    Settings.PREF_GESTURE_PREVIEW_TRAIL,
    Settings.PREF_GESTURE_FLOATING_PREVIEW_TEXT,
    Settings.PREF_GESTURE_FLOATING_PREVIEW_DYNAMIC,
    Settings.PREF_GESTURE_SPACE_AWARE,
    Settings.PREF_AUTOSPACE_BEFORE_GESTURE_TYPING,
    Settings.PREF_AUTOSPACE_AFTER_GESTURE_TYPING,
    Settings.PREF_GESTURE_FAST_TYPING_COOLDOWN,
    Settings.PREF_GESTURE_TRAIL_FADEOUT_DURATION,
)

// ---------------------------------------------------------------------------------------------
// Módulo 6 — Teclas Pop-up & Símbolos
// ---------------------------------------------------------------------------------------------

data class PopupOrderEntry(val name: String, val enabled: Boolean)

/** Lê o formato real do motor: `chave:booleano|chave:booleano|…` (`Separators.KV` / `ENTRY`). */
fun parsePopupOrder(raw: String): List<PopupOrderEntry> =
    raw.split(Separators.ENTRY).mapNotNull { entry ->
        val name = entry.substringBefore(Separators.KV).trim()
        if (name.isEmpty()) null
        else PopupOrderEntry(name, entry.substringAfter(Separators.KV, "true").trim().toBoolean())
    }.distinctBy { it.name }

fun serializePopupOrder(entries: List<PopupOrderEntry>): String =
    entries.joinToString(Separators.ENTRY) { it.name + Separators.KV + it.enabled }

fun movePopupOrder(entries: List<PopupOrderEntry>, from: Int, to: Int): List<PopupOrderEntry> {
    if (from !in entries.indices || to !in entries.indices || from == to) return entries
    return entries.toMutableList().also { it.add(to, it.removeAt(from)) }
}

/** Nome amigável das fontes reais de pop-up/dica do motor. */
fun popupOrderLabel(name: String): String = when (name) {
    "language_priority" -> "Acentos do idioma (prioridade)"
    "number" -> "Linha de números"
    "symbols" -> "Símbolos do layout"
    "layout" -> "Variantes do layout"
    "language" -> "Acentos do idioma (complementares)"
    else -> name.replace('_', ' ')
}

@Composable
internal fun KeyPopupsModule(enabled: Boolean, forceAdvanced: Boolean, onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var refresh by remember { mutableIntStateOf(0) }
    var orderEditor by remember { mutableStateOf<String?>(null) }

    val order = remember(refresh) {
        parsePopupOrder(readString(prefs, Settings.PREF_POPUP_KEYS_ORDER, Defaults.PREF_POPUP_KEYS_ORDER))
    }
    val hintOrder = remember(refresh) {
        parsePopupOrder(readString(prefs, Settings.PREF_POPUP_KEYS_HINT_ORDER, Defaults.PREF_POPUP_KEYS_HINT_ORDER))
    }
    fun summary(entries: List<PopupOrderEntry>): String =
        entries.filter { it.enabled }.joinToString(" › ") { popupOrderLabel(it.name) }.ifEmpty { "Nenhuma fonte ativa" }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuleCard {
            PrefSelect(
                Settings.PREF_MORE_POPUP_KEYS,
                "Mais teclas pop-up",
                Defaults.PREF_MORE_POPUP_KEYS,
                listOf(
                    "Apenas as do layout" to "normal",
                    "Variantes muito comuns (padrão)" to "main",
                    "Variantes comuns" to "more",
                    "Todas as variantes" to "all",
                ),
                subtitle = "Quanto o teclado adiciona ao segurar uma letra",
                enabled = enabled,
            )
            PrefToggle(
                Settings.PREF_SHOW_POPUP_HINTS,
                "Dicas nas teclas de pop-up",
                Defaults.PREF_SHOW_POPUP_HINTS,
                "Rótulos menores nos pop-ups",
                enabled = enabled,
            )
            PrefToggle(
                Settings.PREF_REMOVE_REDUNDANT_POPUPS,
                "Remover pop-ups redundantes",
                Defaults.PREF_REMOVE_REDUNDANT_POPUPS,
                "Evita repetir a própria letra no pop-up",
                enabled = enabled,
            )
            PrefToggle(
                Settings.PREF_SHOW_TLD_POPUP_KEYS,
                "Domínios .com e .br na tecla de ponto",
                Defaults.PREF_SHOW_TLD_POPUP_KEYS,
                "Sugere sufixos de site ao digitar endereços",
                enabled = enabled,
                divider = false,
            )
        }

        ModuleCard {
            ModuActionRow(
                "Ordem das teclas pop-up",
                summary(order),
                onClick = { orderEditor = Settings.PREF_POPUP_KEYS_ORDER },
                enabled = enabled,
            )
            ModuActionRow(
                "Ordem das dicas nas teclas",
                summary(hintOrder),
                onClick = { orderEditor = Settings.PREF_POPUP_KEYS_HINT_ORDER },
                enabled = enabled,
                divider = false,
            )
        }

        ModuAdvancedAccordion(forceOpen = forceAdvanced) {
            ModuleCard {
                PrefToggle(
                    Settings.PREF_POPUP_ON,
                    "Pop-up ao segurar a tecla",
                    Defaults.PREF_POPUP_ON,
                    "Abre as variantes com pressão longa",
                    enabled = enabled,
                )
                PrefFloatSlider(
                    Settings.PREF_HINT_FONT_SCALE,
                    "Tamanho das dicas",
                    Defaults.PREF_HINT_FONT_SCALE,
                    0.5f..1.5f,
                    subtitle = "Mesma escala usada em Aparência & Temas",
                    enabled = enabled,
                    valueLabel = { percentLabel(it * 100f) },
                )
                ModuActionRow(
                    "Restaurar padrão das fontes",
                    "Ordem e dicas voltam ao padrão de fábrica",
                    onClick = {
                        prefs.edit {
                            remove(Settings.PREF_POPUP_KEYS_ORDER)
                            remove(Settings.PREF_POPUP_KEYS_HINT_ORDER)
                        }
                        applyPrefChange(context, Settings.PREF_POPUP_KEYS_ORDER)
                        applyPrefChange(context, Settings.PREF_POPUP_KEYS_HINT_ORDER)
                        refresh++
                        onNotify("Ordem de pop-ups e dicas restaurada")
                    },
                    divider = false,
                )
            }
        }

        if (!enabled) {
            Text(
                "Ative as dicas nas teclas para configurar pop-ups e símbolos.",
                fontSize = 11.5.sp,
                color = p.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    orderEditor?.let { key ->
        val isHint = key == Settings.PREF_POPUP_KEYS_HINT_ORDER
        ModuPopupOrderDialog(
            prefKey = key,
            title = if (isHint) "Ordem das dicas nas teclas" else "Ordem das teclas pop-up",
            subtitle = "Use ↑ e ↓ para reordenar e os interruptores para incluir ou remover fontes",
            default = if (isHint) Defaults.PREF_POPUP_KEYS_HINT_ORDER else Defaults.PREF_POPUP_KEYS_ORDER,
            onDismiss = { orderEditor = null },
            onNotify = onNotify,
            onChanged = { refresh++ },
        )
    }
}

@Composable
private fun ModuPopupOrderDialog(
    prefKey: String,
    title: String,
    subtitle: String,
    default: String,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit,
    onChanged: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var entries by remember {
        mutableStateOf(parsePopupOrder(readString(prefs, prefKey, default)).ifEmpty { parsePopupOrder(default) })
    }

    fun persist(list: List<PopupOrderEntry>) {
        entries = list
        prefs.edit { putString(prefKey, serializePopupOrder(list)) }
        applyPrefChange(context, prefKey)
        onChanged()
    }

    ModuDialog(title, subtitle, onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            entries.forEachIndexed { index, entry ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "${index + 1}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textSecondary,
                        modifier = Modifier.width(16.dp),
                    )
                    Text(
                        popupOrderLabel(entry.name),
                        fontSize = 13.sp,
                        color = if (entry.enabled) p.text else p.textSecondary,
                        lineHeight = 17.sp,
                        modifier = Modifier.weight(1f),
                    )
                    ArrowButton("↑", enabled = index > 0) {
                        persist(movePopupOrder(entries, index, index - 1))
                    }
                    ArrowButton("↓", enabled = index < entries.lastIndex) {
                        persist(movePopupOrder(entries, index, index + 1))
                    }
                    ModuSwitch(entry.enabled) { checked ->
                        val updated = entries.toMutableList()
                        updated[index] = entry.copy(enabled = checked)
                        persist(updated)
                    }
                }
                if (index != entries.lastIndex) ModuDivider()
            }
        }
        ModuDialogActions(
            confirmLabel = "Restaurar padrão",
            onConfirm = {
                prefs.edit { remove(prefKey) }
                applyPrefChange(context, prefKey)
                entries = parsePopupOrder(default)
                onChanged()
                onNotify("Ordem restaurada ao padrão")
            },
            onDismiss = {
                onDismiss()
                onNotify("Ordem salva")
            },
            dismissLabel = "Fechar",
        )
    }
}

@Composable
private fun ArrowButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    val p = moduPalette()
    Box(
        Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(p.surfaceAlt)
            .border(1.dp, p.border, CircleShape)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) p.text else p.textSecondary.copy(alpha = 0.4f),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Módulo 7 — Teclado Dividido & Uma Mão
// ---------------------------------------------------------------------------------------------

@Composable
internal fun SplitModule(enabled: Boolean, forceAdvanced: Boolean, onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var refresh by remember { mutableIntStateOf(0) }

    val oneHanded = remember(refresh) { ModuModuleState.oneHandedEnabled(prefs) }
    val splitPortrait = remember(refresh) { prefs.getBoolean(Settings.PREF_ENABLE_SPLIT_KEYBOARD, Defaults.PREF_ENABLE_SPLIT_KEYBOARD) }
    val splitLandscape = remember(refresh) {
        prefs.getBoolean(Settings.PREF_ENABLE_SPLIT_KEYBOARD_LANDSCAPE, Defaults.PREF_ENABLE_SPLIT_KEYBOARD)
    }
    val gravity = remember(refresh) {
        prefs.getInt(ModuModuleState.oneHandedGravityKeys.first(), Defaults.PREF_ONE_HANDED_GRAVITY)
    }
    val spacerPortrait = remember(refresh) {
        readFloat(prefs, splitSpacerKey(landscape = false), Defaults.PREF_SPLIT_SPACER_SCALE[0])
    }
    val spacerLandscape = remember(refresh) {
        readFloat(prefs, splitSpacerKey(landscape = true), Defaults.PREF_SPLIT_SPACER_SCALE[1])
    }
    val scale = remember(refresh) {
        readFloat(prefs, ModuModuleState.oneHandedScaleKeys.first(), Defaults.PREF_ONE_HANDED_SCALE)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuSection("Modo uma mão") {
            ModuleCard {
                ModuToggleRow(
                    "Ativar modo uma mão",
                    "Encosta o teclado na lateral escolhida para digitar com um dedo",
                    oneHanded,
                    true,
                ) { value ->
                    prefs.edit { ModuModuleState.oneHandedModeKeys.forEach { putBoolean(it, value) } }
                    ModuModuleState.oneHandedModeKeys.forEach { applyPrefChange(context, it) }
                    refresh++
                    onNotify(if (value) "Modo uma mão ativado" else "Modo uma mão desativado")
                }
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        "Lado preferido",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (oneHanded) p.text else p.textSecondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    ModuSegmented(
                        options = listOf("Esquerda" to "left", "Direita" to "right"),
                        selected = if (gravity == Gravity.LEFT) "left" else "right",
                        onSelect = { side ->
                            val value = if (side == "left") Gravity.LEFT else Gravity.RIGHT
                            prefs.edit { ModuModuleState.oneHandedGravityKeys.forEach { putInt(it, value) } }
                            ModuModuleState.oneHandedGravityKeys.forEach { applyPrefChange(context, it) }
                            refresh++
                            onNotify(if (side == "left") "Lado: esquerda" else "Lado: direita")
                        },
                    )
                }
                ModuDivider()
                ModuSliderRow(
                    title = "Largura do modo uma mão",
                    subtitle = "Valores menores deixam o teclado mais largo",
                    value = scale,
                    range = 0f..1f,
                    valueLabel = { percentLabel(it * 100f) },
                    enabled = oneHanded,
                    resetLabel = "Redefinir",
                    onReset = {
                        prefs.edit { ModuModuleState.oneHandedScaleKeys.forEach { remove(it) } }
                        ModuModuleState.oneHandedScaleKeys.forEach { applyPrefChange(context, it) }
                        refresh++
                        onNotify("Largura do modo uma mão redefinida")
                    },
                    onValueChange = { newValue ->
                        prefs.edit { ModuModuleState.oneHandedScaleKeys.forEach { putFloat(it, newValue) } }
                        ModuModuleState.oneHandedScaleKeys.forEach { applyPrefChange(context, it) }
                        refresh++
                    },
                    divider = false,
                )
            }
        }

        ModuSection("Teclado dividido") {
            ModuleCard {
                PrefToggle(
                    Settings.PREF_ENABLE_SPLIT_KEYBOARD,
                    "Dividir em retrato",
                    Defaults.PREF_ENABLE_SPLIT_KEYBOARD,
                    "Duas metades com espaço no centro",
                    enabled = enabled,
                    onChanged = { refresh++ },
                )
                ModuSliderRow(
                    title = "Espaçador central (retrato)",
                    subtitle = "Largura da área vazia entre as metades",
                    value = spacerPortrait,
                    range = 0.5f..2f,
                    valueLabel = { percentLabel(it * 100f) },
                    enabled = enabled && splitPortrait,
                    resetLabel = "Redefinir",
                    onReset = {
                        prefs.edit { remove(splitSpacerKey(landscape = false)) }
                        applyPrefChange(context, splitSpacerKey(landscape = false))
                        refresh++
                        onNotify("Espaçador de retrato redefinido")
                    },
                    onValueChange = { newValue ->
                        prefs.edit { putFloat(splitSpacerKey(landscape = false), newValue) }
                        applyPrefChange(context, splitSpacerKey(landscape = false))
                        refresh++
                    },
                )
                PrefToggle(
                    Settings.PREF_ENABLE_SPLIT_KEYBOARD_LANDSCAPE,
                    "Dividir em paisagem",
                    Defaults.PREF_ENABLE_SPLIT_KEYBOARD,
                    "Útil em telas largas e tablets",
                    enabled = enabled,
                    onChanged = { refresh++ },
                )
                ModuSliderRow(
                    title = "Espaçador central (paisagem)",
                    subtitle = "Largura da área vazia entre as metades",
                    value = spacerLandscape,
                    range = 0.5f..2f,
                    valueLabel = { percentLabel(it * 100f) },
                    enabled = enabled && splitLandscape,
                    resetLabel = "Redefinir",
                    onReset = {
                        prefs.edit { remove(splitSpacerKey(landscape = true)) }
                        applyPrefChange(context, splitSpacerKey(landscape = true))
                        refresh++
                        onNotify("Espaçador de paisagem redefinido")
                    },
                    onValueChange = { newValue ->
                        prefs.edit { putFloat(splitSpacerKey(landscape = true), newValue) }
                        applyPrefChange(context, splitSpacerKey(landscape = true))
                        refresh++
                    },
                    divider = false,
                )
            }
        }

        ModuAdvancedAccordion(forceOpen = forceAdvanced) {
            ModuleCard {
                PrefToggle(
                    Settings.PREF_ENABLE_SPLIT_KEYBOARD_FOLDED,
                    "Dividir em aparelhos dobráveis",
                    Defaults.PREF_ENABLE_SPLIT_KEYBOARD,
                    "Metade em cada tela ao usar o aparelho aberto",
                    enabled = enabled,
                )
                PrefToggle(
                    Settings.PREF_ENABLE_SPLIT_KEYBOARD_FOLDED_LANDSCAPE,
                    "Dividir em dobráveis na horizontal",
                    Defaults.PREF_ENABLE_SPLIT_KEYBOARD,
                    enabled = enabled,
                )
                ModuActionRow(
                    "Ver teclado no teste",
                    "Abra o campo de teste para conferir o modo ativo",
                    onClick = { onNotify("Abra Testar Teclado para ver o modo aplicado") },
                    divider = false,
                )
            }
        }

        if (!enabled) {
            Text(
                "Ative o modo ergonômico para aplicar dividido ou uma mão.",
                fontSize = 11.5.sp,
                color = p.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Módulo 8 — Privacidade & Incógnito
// ---------------------------------------------------------------------------------------------

private val ModuPrivacyKeys = listOf(
    Settings.PREF_KEY_USE_PERSONALIZED_DICTS,
    Settings.PREF_ADD_TO_PERSONAL_DICTIONARY,
    Settings.PREF_USE_CONTACTS,
    Settings.PREF_USE_APPS,
    Settings.PREF_ALWAYS_INCOGNITO_MODE,
)

@Composable
internal fun PrivacyModule(enabled: Boolean, forceAdvanced: Boolean, onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var refresh by remember { mutableIntStateOf(0) }
    var confirmWords by remember { mutableStateOf(false) }
    var confirmClips by remember { mutableStateOf(false) }
    var contactsAllowed by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val contactPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        contactsAllowed = granted
        if (granted) {
            prefs.edit { putBoolean(Settings.PREF_USE_CONTACTS, true) }
            applyPrefChange(context, Settings.PREF_USE_CONTACTS)
            onNotify("Dicionário de contatos ativado")
        } else {
            onNotify("Permissão de contatos negada")
        }
        refresh++
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuCard(
            container = if (enabled) p.green.copy(alpha = if (p.dark) 0.14f else 0.08f) else p.surface,
            borderColor = if (enabled) p.green.copy(alpha = 0.4f) else p.border,
        ) {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(if (enabled) p.green else p.surfaceAlt),
                    contentAlignment = Alignment.Center,
                ) {
                    ModuIcon(
                        ModuGlyph.EYE_OFF,
                        size = 17.dp,
                        color = if (enabled) androidx.compose.ui.graphics.Color.White else p.textSecondary,
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        if (enabled) "Modo incógnito ativo" else "Modo incógnito desligado",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.text,
                    )
                    Text(
                        if (enabled) {
                            "O teclado não aprende palavras novas, não salva sugestões personalizadas e " +
                                "não registra o que você digita enquanto estiver ativo."
                        } else {
                            "Ligando o interruptor acima, o teclado para de aprender e de guardar o que você digita."
                        },
                        fontSize = 12.sp,
                        color = p.textSecondary,
                        lineHeight = 16.sp,
                    )
                }
            }
        }

        ModuleCard {
            PrefToggle(
                Settings.PREF_KEY_USE_PERSONALIZED_DICTS,
                "Aprender palavras digitadas",
                Defaults.PREF_KEY_USE_PERSONALIZED_DICTS,
                "Usa um histórico personalizado nas sugestões",
                enabled = enabled,
            )
            PrefToggle(
                Settings.PREF_ADD_TO_PERSONAL_DICTIONARY,
                "Adicionar palavras automaticamente",
                Defaults.PREF_ADD_TO_PERSONAL_DICTIONARY,
                "Salva palavras novas no dicionário pessoal",
                enabled = enabled,
            )
            PrefToggle(
                Settings.PREF_USE_CONTACTS,
                "Usar dicionário de contatos",
                Defaults.PREF_USE_CONTACTS,
                if (contactsAllowed) "Requer acesso aos contatos do aparelho" else "Permissão de contatos ainda não concedida",
                enabled = enabled,
                onChanged = { value ->
                    if (value && !contactsAllowed) {
                        prefs.edit { putBoolean(Settings.PREF_USE_CONTACTS, false) }
                        refresh++
                        contactPermission.launch(Manifest.permission.READ_CONTACTS)
                    } else {
                        refresh++
                    }
                },
            )
            PrefToggle(
                Settings.PREF_USE_APPS,
                "Sugerir nomes de aplicativos",
                Defaults.PREF_USE_APPS,
                "Usa os apps instalados como dicionário",
                enabled = enabled,
                divider = false,
            )
        }

        ModuSection("Ações rápidas") {
            ModuleCard {
                ModuActionRow(
                    "Limpar palavras aprendidas",
                    "Remove as palavras do dicionário pessoal",
                    danger = true,
                    onClick = { confirmWords = true },
                )
                ModuActionRow(
                    "Limpar histórico da área de transferência",
                    "Mantém os itens fixados",
                    danger = true,
                    onClick = { confirmClips = true },
                    divider = false,
                )
            }
        }

        ModuAdvancedAccordion(forceOpen = forceAdvanced) {
            ModuleCard {
                PrefToggle(
                    Settings.PREF_BLOCK_POTENTIALLY_OFFENSIVE,
                    "Bloquear palavras ofensivas",
                    Defaults.PREF_BLOCK_POTENTIALLY_OFFENSIVE,
                    "Evita sugestões ofensivas",
                    enabled = enabled,
                )
                PrefToggle(
                    Settings.PREF_BIGRAM_PREDICTIONS,
                    "Prever a próxima palavra",
                    Defaults.PREF_BIGRAM_PREDICTIONS,
                    "Usa pares de palavras aprendidos no aparelho",
                    enabled = enabled,
                )
                ModuActionRow(
                    "Ajustes de privacidade do Android",
                    "Permissões de contatos e apps ficam nas configurações do sistema",
                    onClick = {
                        val intent = Intent(android.provider.Settings.ACTION_PRIVACY_SETTINGS)
                        runCatching { context.startActivity(intent) }
                            .onFailure { onNotify("Configurações de privacidade indisponíveis neste aparelho") }
                    },
                    divider = false,
                )
            }
        }

        if (!enabled) {
            Text(
                "Ative o modo incógnito para suspender aprendizado e histórico.",
                fontSize = 11.5.sp,
                color = p.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    if (confirmWords) {
        ModuConfirmDialog(
            title = "Limpar palavras aprendidas?",
            message = "Todas as palavras do dicionário pessoal serão removidas. Temas, layouts e preferências não são afetados.",
            confirmLabel = "Limpar",
            onConfirm = {
                runCatching { context.contentResolver.delete(UserDictionary.Words.CONTENT_URI, null, null) }
                confirmWords = false
                onNotify("Palavras aprendidas removidas")
            },
            onDismiss = { confirmWords = false },
        )
    }

    if (confirmClips) {
        ModuConfirmDialog(
            title = "Limpar histórico de cópias?",
            message = "Os itens copiados não fixados serão removidos do histórico da área de transferência.",
            confirmLabel = "Limpar",
            onConfirm = {
                val removed = runCatching {
                    val dao = ClipboardDao.getInstance(context)
                    dao?.clearNonPinned()
                    true
                }.getOrDefault(false)
                confirmClips = false
                onNotify(if (removed) "Histórico de cópias limpo" else "Nada para limpar no histórico")
            },
            onDismiss = { confirmClips = false },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Módulo 9 — Teclado Físico
// ---------------------------------------------------------------------------------------------

@Composable
internal fun PhysicalModule(enabled: Boolean, forceAdvanced: Boolean, onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val p = moduPalette()
    var refresh by remember { mutableIntStateOf(0) }
    val androidSettings = remember {
        Intent(android.provider.Settings.ACTION_HARD_KEYBOARD_SETTINGS)
            .resolveActivity(context.packageManager) != null
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuleCard {
            PrefToggle(
                Settings.PREF_ENABLE_HARDWARE_KEYBOARD,
                "Suporte a teclado físico",
                Defaults.PREF_ENABLE_HARDWARE_KEYBOARD,
                "Bluetooth ou USB conectado ao aparelho",
                onChanged = { refresh++ },
            )
            PrefToggle(
                Settings.PREF_SHOW_ONLY_TOOLBAR_WITH_HARDWARE_KEYBOARD,
                "Mostrar só a barra superior com teclado físico",
                Defaults.PREF_SHOW_ONLY_TOOLBAR_WITH_HARDWARE_KEYBOARD,
                "Esconde as teclas na tela, mantendo sugestões e atalhos",
                enabled = enabled,
            )
            PrefToggle(
                Settings.PREF_ENABLE_EMOJI_ALT_PHYSICAL_KEY,
                "Alt + tecla abre emojis",
                Defaults.PREF_ENABLE_EMOJI_ALT_PHYSICAL_KEY,
                "Atalho de emoji no teclado externo",
                enabled = enabled,
                divider = false,
            )
        }

        ModuAdvancedAccordion(forceOpen = forceAdvanced) {
            ModuleCard {
                PrefToggle(
                    Settings.PREF_SHOW_SUGGESTIONS,
                    "Sugestões com teclado físico",
                    Defaults.PREF_SHOW_SUGGESTIONS,
                    "Mostra a barra de sugestões ao digitar no hardware",
                    enabled = enabled,
                )
                ModuActionRow(
                    "Configurações de teclado físico do Android",
                    if (androidSettings) "Layout, idioma e atalhos definidos pelo sistema" else "Não disponível neste aparelho",
                    onClick = {
                        runCatching { context.startActivity(Intent(android.provider.Settings.ACTION_HARD_KEYBOARD_SETTINGS)) }
                            .onFailure { onNotify("Configurações de teclado físico indisponíveis") }
                    },
                    enabled = androidSettings,
                    divider = false,
                )
            }
        }

        Text(
            "Layout, repetição de teclas e atalhos globais continuam sendo definidos pelo Android. " +
                "Aqui você controla como o ModuBoard se comporta quando um teclado físico está conectado.",
            fontSize = 11.5.sp,
            color = p.textSecondary,
            lineHeight = 16.sp,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        if (!enabled) {
            Text(
                "Ative o suporte a teclado físico para liberar estes ajustes.",
                fontSize = 11.5.sp,
                color = p.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}
