// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.provider.UserDictionary
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.LayoutType
import helium314.keyboard.latin.utils.prefs
import java.util.Locale

// ---------------------------------------------------------------------------------------------
// Módulo 1 — Área de Transferência
// ---------------------------------------------------------------------------------------------

@Composable
internal fun ClipboardModule(enabled: Boolean, forceAdvanced: Boolean, onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var refresh by remember { mutableIntStateOf(0) }
    val retention = remember(refresh) {
        readInt(prefs, Settings.PREF_CLIPBOARD_HISTORY_RETENTION_TIME, Defaults.PREF_CLIPBOARD_HISTORY_RETENTION_TIME)
    }
    var useFiles by remember(refresh) { mutableStateOf(readBool(prefs, Settings.PREF_CLIPBOARD_USE_FILES, Defaults.PREF_CLIPBOARD_USE_FILES)) }
    var showKeys by remember { mutableStateOf(false) }
    var showBottomLayout by remember { mutableStateOf(false) }
    val clipboardKeys = remember(refresh) {
        mergeToolbarKeys(
            parseToolbarKeys(readString(prefs, Settings.PREF_CLIPBOARD_TOOLBAR_KEYS, Defaults.PREF_CLIPBOARD_TOOLBAR_KEYS)),
            ModuToolbarCatalog.names,
        )
    }
    val bottomLayout = remember(refresh) { Settings.readDefaultLayoutName(LayoutType.CLIPBOARD_BOTTOM, prefs) }
    val visibleClipboardNames = remember { ModuToolbarCatalog.visibleKeys(false).map { it.name }.toSet() }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuleCard {
            ModuSelectRow(
                "Tempo de retenção",
                "Por quanto tempo os itens copiados ficam disponíveis",
                retention.toString(),
                ClipboardRetentionOptions,
                onSelect = { value ->
                    val minutes = value.toIntOrNull() ?: Defaults.PREF_CLIPBOARD_HISTORY_RETENTION_TIME
                    prefs.edit { putInt(Settings.PREF_CLIPBOARD_HISTORY_RETENTION_TIME, minutes) }
                    applyPrefChange(context, Settings.PREF_CLIPBOARD_HISTORY_RETENTION_TIME)
                    refresh++
                    onNotify("Retenção: ${clipboardRetentionLabel(minutes)}")
                },
                enabled = enabled,
            )
            PrefToggle(
                Settings.PREF_CLIPBOARD_HISTORY_PINNED_FIRST,
                "Manter itens fixados",
                Defaults.PREF_CLIPBOARD_HISTORY_PINNED_FIRST,
                "Itens fixados aparecem no topo do histórico",
                enabled = enabled,
            )
            PrefToggle(
                Settings.PREF_CLIPBOARD_USE_FILES,
                "Imagens e arquivos",
                Defaults.PREF_CLIPBOARD_USE_FILES,
                "Guarda imagens e arquivos copiados",
                enabled = enabled,
                onChanged = { useFiles = it },
            )
            PrefIntSlider(
                Settings.PREF_CLIPBOARD_FILES_SIZE_LIMIT,
                "Tamanho máximo por arquivo",
                Defaults.PREF_CLIPBOARD_FILES_SIZE_LIMIT,
                1..1001,
                subtitle = "Arquivos maiores são ignorados",
                enabled = enabled && useFiles,
                valueLabel = { if (it > 1000) "Sem limite" else "$it MB" },
            )
            PrefToggle(
                Settings.PREF_SUGGEST_CLIPBOARD_CONTENT,
                "Sugerir conteúdo copiado",
                Defaults.PREF_SUGGEST_CLIPBOARD_CONTENT,
                "Mostra o que você copiou na barra de sugestões",
                enabled = enabled,
            )
            PrefToggle(
                Settings.PREF_ABC_AFTER_CLIP,
                "Voltar ao alfabético após colar",
                Defaults.PREF_ABC_AFTER_CLIP,
                "Fecha o painel de clipboard depois de colar",
                enabled = enabled,
                divider = false,
            )
        }

        ModuAdvancedAccordion(forceOpen = forceAdvanced) {
            ModuleCard {
                ModuActionRow(
                    "Teclas da barra de área de transferência",
                    "${enabledToolbarCount(clipboardKeys.filter { it.name in visibleClipboardNames })} de ${visibleClipboardNames.size} teclas ativas · reordenar",
                    onClick = { showKeys = true },
                )
                ModuActionRow(
                    "Layout da linha inferior",
                    moduLayoutLabel(bottomLayout),
                    onClick = { showBottomLayout = true },
                    divider = false,
                )
            }
        }

        if (!enabled) {
            Text(
                "Ative o histórico da área de transferência para liberar estes ajustes.",
                fontSize = 11.5.sp,
                color = p.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    if (showKeys) {
        ModuToolbarKeysDialog(
            title = "Teclas da barra de clipboard",
            subtitle = "Mesmo editor visual da Barra Superior, aplicado à barra do histórico",
            prefKey = Settings.PREF_CLIPBOARD_TOOLBAR_KEYS,
            defaultValue = Defaults.PREF_CLIPBOARD_TOOLBAR_KEYS,
            aiEnabled = ModuModuleState.isEnabled(prefs, ModuModuleKey.AI_ASSISTANT),
            onDismiss = { showKeys = false },
            onNotify = onNotify,
        )
    }
    if (showBottomLayout) {
        ModuLayoutPickerDialog(
            title = "Linha inferior da área de transferência",
            subtitle = "Layout usado abaixo do histórico de copiados",
            layouts = remember { moduLayoutsForType(context, LayoutType.CLIPBOARD_BOTTOM) },
            selected = bottomLayout,
            allowDefault = false,
            onPick = { name ->
                if (name != null) {
                    Settings.writeDefaultLayoutName(name, LayoutType.CLIPBOARD_BOTTOM, prefs)
                    applyPrefChange(context, Settings.PREF_LAYOUT_PREFIX + LayoutType.CLIPBOARD_BOTTOM.name)
                    refresh++
                    onNotify("Linha inferior: ${moduLayoutLabel(name)}")
                }
                showBottomLayout = false
            },
            onDismiss = { showBottomLayout = false },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Módulo 2 — Cursor & Touchpad
// ---------------------------------------------------------------------------------------------

@Composable
internal fun CursorModule(forceAdvanced: Boolean) {
    val context = LocalContext.current
    val prefs = context.prefs()
    var refresh by remember { mutableIntStateOf(0) }
    val horizontal = remember(refresh) {
        readString(prefs, Settings.PREF_SPACE_HORIZONTAL_SWIPE, Defaults.PREF_SPACE_HORIZONTAL_SWIPE)
    }
    val vertical = remember(refresh) {
        readString(prefs, Settings.PREF_SPACE_VERTICAL_SWIPE, Defaults.PREF_SPACE_VERTICAL_SWIPE)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuleCard {
            PrefSelect(
                Settings.PREF_SPACE_HORIZONTAL_SWIPE,
                "Deslize horizontal na barra de espaço",
                Defaults.PREF_SPACE_HORIZONTAL_SWIPE,
                ClipboardHorizontalSwipeOptions,
                subtitle = "Ação ao arrastar o dedo para os lados sobre o espaço",
                onChanged = { refresh++ },
            )
            PrefSelect(
                Settings.PREF_SPACE_VERTICAL_SWIPE,
                "Deslize vertical na barra de espaço",
                Defaults.PREF_SPACE_VERTICAL_SWIPE,
                ClipboardVerticalSwipeOptions,
                subtitle = "Ação ao arrastar o dedo para cima ou para baixo",
                onChanged = { refresh++ },
            )
            PrefToggle(
                Settings.PREF_DELETE_SWIPE,
                "Deslizar na tecla apagar",
                Defaults.PREF_DELETE_SWIPE,
                "Deslize apaga palavras inteiras (desligado apaga letra por letra)",
            )
            PrefToggle(
                Settings.PREF_TOOLBAR_SWIPE_DOWN_TO_HIDE,
                "Ocultar teclado ao deslizar para baixo",
                Defaults.PREF_TOOLBAR_SWIPE_DOWN_TO_HIDE,
                "Deslize para baixo na barra fecha o teclado",
            )
            PrefToggle(
                Settings.PREF_SHOW_DPAD_KEY,
                "Tecla D-pad",
                Defaults.PREF_SHOW_DPAD_KEY,
                "Mostra a tecla de setas na fileira inferior",
                divider = false,
            )
        }

        ModuAdvancedAccordion(forceOpen = forceAdvanced) {
            ModuleCard {
                PrefIntSlider(
                    Settings.PREF_LANGUAGE_SWIPE_DISTANCE,
                    "Distância do deslize de idioma",
                    Defaults.PREF_LANGUAGE_SWIPE_DISTANCE,
                    1..40,
                    subtitle = "Quantos passos o dedo precisa percorrer",
                    valueLabel = { "nível $it" },
                )
                PrefIntSlider(
                    Settings.PREF_TOUCHPAD_SENSITIVITY,
                    "Sensibilidade do touchpad",
                    Defaults.PREF_TOUCHPAD_SENSITIVITY,
                    10..100,
                    subtitle = "Velocidade do cursor no modo touchpad",
                    valueLabel = { "$it%" },
                )
                PrefToggle(
                    Settings.PREF_TOUCHPAD_EDGE_SCROLL,
                    "Rolagem nas bordas",
                    Defaults.PREF_TOUCHPAD_EDGE_SCROLL,
                    "Rola o texto ao deslizar na borda do touchpad",
                    divider = false,
                )
            }
        }

        ModuCard {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Resumo dos gestos", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = moduPalette().text)
                Text(
                    "Horizontal: ${swipeActionLabel(horizontal)}\nVertical: ${swipeActionLabel(vertical)}",
                    fontSize = 12.sp,
                    color = moduPalette().textSecondary,
                    lineHeight = 16.sp,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Módulo 3 — Expansor de Texto
// ---------------------------------------------------------------------------------------------

@Composable
internal fun ExpanderModule(enabled: Boolean, forceAdvanced: Boolean, onNotify: (String) -> Unit) {
    val context = LocalContext.current
    var showShortcuts by remember { mutableStateOf(false) }
    val shortcutCount = remember { readPersonalDictionaryWords(context).count { !it.shortcut.isNullOrBlank() } }
    var refresh by remember { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuleCard {
            ModuActionRow(
                "Atalhos (Atalho → Frase)",
                "$shortcutCount ${if (shortcutCount == 1) "atalho configurado" else "atalhos configurados"} no dicionário pessoal",
                onClick = { showShortcuts = true },
            )
            PrefToggle(
                Settings.PREF_AUTOCORRECT_SHORTCUTS,
                "Expansão automática de atalhos",
                Defaults.PREF_AUTOCORRECT_SHORTCUTS,
                "Digite o atalho e ele vira a frase completa",
                enabled = enabled,
                divider = false,
            )
        }

        ModuTimestampEditor(refresh, onNotify)

        ModuAdvancedAccordion(forceOpen = forceAdvanced) {
            ModuleCard {
                ModuActionRow(
                    "Restaurar formato padrão",
                    Defaults.PREF_TIMESTAMP_FORMAT,
                    onClick = {
                        context.prefs().edit { putString(Settings.PREF_TIMESTAMP_FORMAT, Defaults.PREF_TIMESTAMP_FORMAT) }
                        applyPrefChange(context, Settings.PREF_TIMESTAMP_FORMAT)
                        refresh++
                        onNotify("Formato de data/hora restaurado")
                    },
                )
                ModuActionRow(
                    "Gerenciar dicionário pessoal",
                    "Palavras, atalhos e idioma no repositório real do teclado",
                    onClick = { showShortcuts = true },
                    divider = false,
                )
            }
        }
    }

    if (showShortcuts) {
        ModuShortcutsDialog(onDismiss = { showShortcuts = false }, onNotify = onNotify)
    }
}

@Composable
private fun ModuTimestampEditor(refreshKey: Int, onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var format by remember(refreshKey) {
        mutableStateOf(readString(prefs, Settings.PREF_TIMESTAMP_FORMAT, Defaults.PREF_TIMESTAMP_FORMAT))
    }
    val valid = remember(format) { isValidTimestampFormat(format) }
    val preview = remember(format) { timestampPreview(format) }

    ModuCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Formato de data e hora", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
            Text(
                if (valid && preview != null) "Prévia: $preview" else "Formato inválido — use letras de data/hora como dd/MM/yyyy",
                fontSize = 12.sp,
                color = if (valid) p.textSecondary else p.danger,
                lineHeight = 16.sp,
            )
            OutlinedTextField(
                value = format,
                onValueChange = { new ->
                    format = new
                    if (isValidTimestampFormat(new)) {
                        prefs.edit { putString(Settings.PREF_TIMESTAMP_FORMAT, new) }
                        applyPrefChange(context, Settings.PREF_TIMESTAMP_FORMAT)
                    }
                },
                label = { Text("Formato (padrão do motor: ${Defaults.PREF_TIMESTAMP_FORMAT})", fontSize = 11.sp) },
                singleLine = true,
                isError = !valid,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.5.sp, color = p.text),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
            )
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TimestampFormatPresets.forEach { (label, value) ->
                    val selected = value == format
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(if (selected) p.accentSoft else p.surfaceAlt)
                            .clickable {
                                format = value
                                prefs.edit { putString(Settings.PREF_TIMESTAMP_FORMAT, value) }
                                applyPrefChange(context, Settings.PREF_TIMESTAMP_FORMAT)
                                onNotify("Formato: $label")
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            label,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) p.accentText else p.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuShortcutsDialog(onDismiss: () -> Unit, onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val p = moduPalette()
    var refresh by remember { mutableIntStateOf(0) }
    val shortcuts = remember(refresh) {
        readPersonalDictionaryWords(context).filter { !it.shortcut.isNullOrBlank() }
            .sortedBy { it.shortcut?.lowercase() }
    }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ModuPersonalWord?>(null) }
    var actionsFor by remember { mutableStateOf<ModuPersonalWord?>(null) }
    var deleting by remember { mutableStateOf<ModuPersonalWord?>(null) }

    ModuDialog("Atalhos", "Atalho → frase expandida, direto do dicionário pessoal", onDismiss) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${shortcuts.size} ${if (shortcuts.size == 1) "atalho" else "atalhos"}",
                fontSize = 12.sp,
                color = p.textSecondary,
                modifier = Modifier.weight(1f),
            )
            ModuPillButton("Novo atalho", { showEditor = true }, icon = ModuGlyph.PLUS)
        }
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            if (shortcuts.isEmpty()) {
                Text(
                    "Nenhum atalho configurado. Crie um como \"mbt\" → \"ModuBoard funcionando\".",
                    fontSize = 12.5.sp,
                    color = p.textSecondary,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
            shortcuts.forEach { word ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { actionsFor = word }
                        .padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).background(p.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) { ModuIcon(ModuGlyph.TYPE, size = 15.dp, color = p.accentText) }
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${word.shortcut} → ${word.word}",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = p.text,
                            lineHeight = 17.sp,
                        )
                        Text(
                            listOfNotNull(word.locale?.takeIf { it.isNotBlank() } ?: "todos os idiomas").joinToString(" · "),
                            fontSize = 11.sp,
                            color = p.textSecondary,
                        )
                    }
                    ModuIcon(ModuGlyph.CHEVRON_RIGHT, size = 14.dp, color = p.textSecondary)
                }
                ModuDivider()
            }
        }
        ModuDialogActions("Fechar", null, onDismiss, dismissLabel = "Fechar")
    }

    if (showEditor) {
        ModuShortcutEditorDialog(
            initial = null,
            onDismiss = { showEditor = false },
            onSave = { shortcut, phrase, locale ->
                saveShortcut(context, null, shortcut, phrase, locale)
                showEditor = false
                refresh++
                onNotify("Atalho criado: $shortcut → $phrase")
            },
        )
    }
    editing?.let { current ->
        ModuShortcutEditorDialog(
            initial = current,
            onDismiss = { editing = null },
            onSave = { shortcut, phrase, locale ->
                saveShortcut(context, current, shortcut, phrase, locale)
                editing = null
                refresh++
                onNotify("Atalho atualizado")
            },
        )
    }
    actionsFor?.let { current ->
        ModuDialog("${current.shortcut} → ${current.word}", current.locale?.takeIf { it.isNotBlank() }, { actionsFor = null }) {
            ModuChoiceRow("Editar atalho", "Mudar atalho, frase ou idioma", false, onClick = {
                actionsFor = null
                editing = current
            })
            ModuChoiceRow("Excluir atalho", "Remove a entrada do dicionário pessoal", false, onClick = {
                actionsFor = null
                deleting = current
            })
            ModuDialogActions("Fechar", null, { actionsFor = null }, dismissLabel = "Fechar")
        }
    }
    deleting?.let { current ->
        ModuConfirmDialog(
            title = "Excluir atalho?",
            message = "Remover “${current.shortcut} → ${current.word}” do dicionário pessoal?",
            confirmLabel = "Excluir",
            onConfirm = {
                runCatching {
                    if (current.id >= 0) {
                        context.contentResolver.delete(
                            UserDictionary.Words.CONTENT_URI,
                            "${UserDictionary.Words._ID}=?",
                            arrayOf(current.id.toString()),
                        )
                    } else {
                        context.contentResolver.delete(
                            UserDictionary.Words.CONTENT_URI,
                            "${UserDictionary.Words.WORD}=?",
                            arrayOf(current.word),
                        )
                    }
                }
                deleting = null
                refresh++
                onNotify("Atalho removido")
            },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun ModuShortcutEditorDialog(
    initial: ModuPersonalWord?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
) {
    val p = moduPalette()
    var shortcut by remember { mutableStateOf(initial?.shortcut.orEmpty()) }
    var phrase by remember { mutableStateOf(initial?.word.orEmpty()) }
    var locale by remember { mutableStateOf(initial?.locale.orEmpty()) }
    val valid = shortcut.isNotBlank() && phrase.isNotBlank()
    ModuDialog(if (initial == null) "Novo atalho" else "Editar atalho", "Atalho digitado vira a frase ao escrever", onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = shortcut,
                onValueChange = { shortcut = it.trim() },
                label = { Text("Atalho", fontSize = 11.sp) },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.5.sp, color = p.text),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
            )
            OutlinedTextField(
                value = phrase,
                onValueChange = { phrase = it },
                label = { Text("Frase expandida", fontSize = 11.sp) },
                minLines = 2,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.5.sp, color = p.text),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
            )
            OutlinedTextField(
                value = locale,
                onValueChange = { locale = it.trim() },
                label = { Text("Idioma (opcional, ex.: pt-BR)", fontSize = 11.sp) },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.5.sp, color = p.text),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
            )
            if (!valid) {
                Text("Atalho e frase não podem ficar vazios.", fontSize = 11.5.sp, color = p.danger)
            }
        }
        ModuDialogActions(
            confirmLabel = if (initial == null) "Criar atalho" else "Salvar",
            onConfirm = { if (valid) onSave(shortcut, phrase, locale) },
            onDismiss = onDismiss,
            enabled = valid,
        )
    }
}

/** Grava (ou atualiza, usando o `_ID` real) um atalho no provedor `UserDictionary`. */
internal fun saveShortcut(
    context: android.content.Context,
    current: ModuPersonalWord?,
    shortcut: String,
    phrase: String,
    locale: String,
) {
    if (shortcut.isBlank() || phrase.isBlank()) return
    val prefs = context.prefs()
    val weight = (prefs.getString(ModuPrefs.PERSONAL_DICT_WEIGHT, "250") ?: "250").toIntOrNull() ?: 250
    val localeObj = locale.takeIf { it.isNotBlank() }?.let { Locale.forLanguageTag(it) }
    runCatching {
        if (current != null && current.id >= 0) {
            val values = android.content.ContentValues().apply {
                put(UserDictionary.Words.WORD, phrase)
                put(UserDictionary.Words.SHORTCUT, shortcut)
                put(UserDictionary.Words.LOCALE, locale.takeIf { it.isNotBlank() })
            }
            val updated = context.contentResolver.update(
                UserDictionary.Words.CONTENT_URI,
                values,
                "${UserDictionary.Words._ID}=?",
                arrayOf(current.id.toString()),
            )
            if (updated <= 0) UserDictionary.Words.addWord(context, phrase, weight, shortcut, localeObj)
        } else {
            UserDictionary.Words.addWord(context, phrase, weight, shortcut, localeObj)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Módulo 4 — Modo Multilíngue
// ---------------------------------------------------------------------------------------------

@Composable
internal fun MultilingualModule(enabled: Boolean, forceAdvanced: Boolean, onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var refresh by remember { mutableIntStateOf(0) }
    var showLanguages by remember { mutableStateOf(false) }
    val subtype = remember(refresh) { selectedSettingsSubtype(prefs) }
    val secondary = remember(refresh) { secondaryLocalesOf(subtype) }
    val mainLocale = remember(refresh) { subtype.locale }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuleCard {
            ModuActionRow(
                "Idiomas secundários simultâneos",
                if (secondary.isEmpty()) "Nenhum idioma extra configurado"
                else secondary.joinToString(" · ") { it.localizedLabel() },
                onClick = { showLanguages = true },
                enabled = enabled,
            )
            PrefToggle(
                Settings.PREF_SAVE_SUBTYPE_PER_APP,
                "Salvar idioma por aplicativo",
                Defaults.PREF_SAVE_SUBTYPE_PER_APP,
                "Cada app lembra o idioma usado da última vez",
                enabled = enabled,
            )
            PrefToggle(
                Settings.PREF_SHOW_LANGUAGE_SWITCH_KEY,
                "Tecla de troca de idioma",
                Defaults.PREF_SHOW_LANGUAGE_SWITCH_KEY,
                "Mostra a tecla de idioma na fileira inferior",
                enabled = enabled,
            )
            PrefSelect(
                Settings.PREF_LANGUAGE_SWITCH_KEY,
                "Comportamento da tecla",
                Defaults.PREF_LANGUAGE_SWITCH_KEY,
                listOf(
                    "Trocar idioma" to "internal",
                    "Outros métodos de entrada" to "input_method",
                    "Alternar ambos" to "both",
                ),
                enabled = enabled,
            )
            PrefToggle(
                Settings.PREF_SPACE_TO_CHANGE_LANG,
                "Pressão longa na barra de espaço",
                Defaults.PREF_SPACE_TO_CHANGE_LANG,
                "Segurar o espaço troca o idioma",
                enabled = enabled,
                divider = false,
            )
        }

        ModuAdvancedAccordion(forceOpen = forceAdvanced) {
            ModuleCard {
                ModuActionRow(
                    "Idioma principal",
                    mainLocale.localizedLabel(),
                    valueText = null,
                    divider = true,
                )
                ModuActionRow(
                    "Limpar idiomas secundários",
                    "Volta a digitar apenas no idioma principal",
                    onClick = {
                        writeSecondaryLocales(context, subtype, emptyList())
                        refresh++
                        onNotify("Idiomas secundários removidos")
                    },
                    enabled = enabled && secondary.isNotEmpty(),
                    divider = false,
                )
            }
        }

        if (!enabled) {
            Text(
                "Ative o Modo Multilíngue para configurar os idiomas simultâneos.",
                fontSize = 11.5.sp,
                color = p.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    if (showLanguages) {
        ModuSecondaryLocalesDialog(
            mainLocale = mainLocale,
            selected = secondary,
            onDismiss = { showLanguages = false },
            onSave = { locales ->
                writeSecondaryLocales(context, subtype, locales)
                refresh++
                showLanguages = false
                onNotify(
                    if (locales.isEmpty()) "Idiomas secundários removidos"
                    else "Idiomas simultâneos: ${locales.joinToString(", ") { it.localizedLabel() }}",
                )
            },
        )
    }
}

@Composable
private fun ModuSecondaryLocalesDialog(
    mainLocale: Locale,
    selected: List<Locale>,
    onDismiss: () -> Unit,
    onSave: (List<Locale>) -> Unit,
) {
    val context = LocalContext.current
    val p = moduPalette()
    val available = remember(mainLocale) { availableSecondaryLocales(context, mainLocale) }
    var chosen by remember { mutableStateOf(selected.map { it.toLanguageTag() }.toSet()) }

    ModuDialog("Idiomas secundários", "Digitar em ${mainLocale.localizedLabel()} e mais idiomas ao mesmo tempo", onDismiss) {
        Text(
            if (available.isEmpty()) "Instale um dicionário de outro idioma em Dicionários & Backup para liberar esta lista."
            else "Mesmo alfabeto do idioma principal · salvos no subtipo real do teclado",
            fontSize = 12.sp,
            color = p.textSecondary,
            lineHeight = 16.sp,
        )
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            available.forEach { locale ->
                val tag = locale.toLanguageTag()
                val checked = tag in chosen
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { chosen = if (checked) chosen - tag else chosen + tag }
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier.size(28.dp).clip(CircleShape).background(if (checked) p.accent else p.surfaceAlt),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (checked) ModuIcon(ModuGlyph.CHECK, size = 14.dp, color = p.textOnAccent)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(locale.localizedLabel(), fontSize = 13.5.sp, color = p.text)
                        Text(tag, fontSize = 11.sp, color = p.textSecondary)
                    }
                }
                ModuDivider()
            }
        }
        ModuDialogActions(
            confirmLabel = "Salvar",
            onConfirm = { onSave(available.filter { it.toLanguageTag() in chosen }) },
            onDismiss = onDismiss,
            enabled = true,
        )
    }
}

private fun Locale.localizedLabel(): String =
    runCatching {
        getDisplayName(Locale.forLanguageTag("pt-BR")).replaceFirstChar { it.uppercase() }
    }.getOrDefault(toLanguageTag())
