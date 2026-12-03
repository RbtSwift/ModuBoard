// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import android.os.Build
import android.view.inputmethod.InputMethodSubtype
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import helium314.keyboard.latin.utils.DictionaryInfoUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import helium314.keyboard.latin.BuildConfig
import helium314.keyboard.latin.settings.DebugSettings
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.settings.createPrefKeyForBooleanSettings
import helium314.keyboard.latin.utils.LayoutType
import helium314.keyboard.latin.utils.locale
import helium314.keyboard.latin.utils.mainLayoutName
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.SettingsDestination
import kotlin.math.roundToInt

@Composable
fun ModuCategoryScreen(
    category: ModuCategory,
    forceAdvanced: Boolean,
    onBack: () -> Unit,
    navigate: (String) -> Unit,
    onOpenModule: (ModuModuleKey) -> Unit,
    onOpenThemeStudio: () -> Unit,
    onEditTheme: (String) -> Unit,
    onOpenOnboarding: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val p = moduPalette()
    val context = LocalContext.current
    val prefs = context.prefs()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ModuPageHeader(category.title, category.subtitle, onBack)

        when (category) {
            ModuCategory.LANGUAGES -> LanguagesCategory(navigate, onOpenModule, onNotify, forceAdvanced)
            ModuCategory.KEYBOARD_LAYOUT -> KeyboardLayoutCategory(onNotify, forceAdvanced)
            ModuCategory.TYPING_CORRECTION -> TypingCategory(onNotify, forceAdvanced)
            ModuCategory.APPEARANCE_THEMES -> AppearanceCategory(navigate, onOpenThemeStudio, onEditTheme, onNotify, forceAdvanced)
            ModuCategory.EMOJIS -> EmojisCategory(forceAdvanced)
            ModuCategory.TOP_BAR -> TopBarCategory(forceAdvanced, onNotify)
            ModuCategory.DICTIONARIES_BACKUP -> DictionariesCategory(navigate, onNotify, forceAdvanced)
            ModuCategory.SYSTEM_ABOUT -> SystemCategory(navigate, onOpenOnboarding, onNotify, forceAdvanced)
        }
    }
}

@Composable
private fun CategoryCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    ModuCard { Column(Modifier.fillMaxWidth()) { content() } }
}

// 1 — Idiomas
@Composable
private fun LanguagesCategory(
    navigate: (String) -> Unit,
    onOpenModule: (ModuModuleKey) -> Unit,
    onNotify: (String) -> Unit,
    forceAdvanced: Boolean,
) {
    val context = LocalContext.current
    val p = moduPalette()
    var refresh by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var layoutTarget by remember { mutableStateOf<InputMethodSubtype?>(null) }
    val active = remember(refresh) { runCatching { moduActiveSubtypes() }.getOrDefault(emptyList()) }
    val languages = remember { runCatching { moduAvailableLanguages() }.getOrDefault(emptyList()) }
    val activeLocales = active.map { it.locale().toLanguageTag() }.toSet()
    fun matches(subtype: InputMethodSubtype): Boolean {
        if (query.isBlank()) return true
        val locale = subtype.locale()
        return moduSubtypeLanguageLabel(subtype).contains(query, true) ||
            locale.toLanguageTag().contains(query, true) ||
            locale.language.contains(query, true) ||
            locale.country.contains(query, true)
    }
    val activeFiltered = active.filter(::matches)
    val addable = languages.filter { it.locale().toLanguageTag() !in activeLocales && matches(it) }
    val addableShown = if (query.isBlank()) addable.take(30) else addable
    val multiOn = ModuPrefs.module(context.prefs(), ModuModuleKey.MULTILINGUAL)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuCard {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(ModuCategory.LANGUAGES.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) { ModuIcon(ModuGlyph.GLOBE, size = 19.dp, color = ModuCategory.LANGUAGES.accent) }
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (active.size == 1) "1 idioma ativo" else "${active.size} idiomas ativos",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.text,
                    )
                    Text("Toque em um idioma para trocar o layout principal", fontSize = 12.sp, color = p.textSecondary)
                }
            }
            ModuDivider()
            Box(Modifier.padding(14.dp)) {
                ModuSearchField(query, { query = it }, "Buscar por nome, código ou país")
            }
        }

        ModuSection("Idiomas ativos") {
            ModuCard {
                if (activeFiltered.isEmpty()) {
                    Row(Modifier.padding(16.dp)) {
                        Text(
                            if (active.isEmpty()) "Nenhum idioma ativo" else "Nenhum idioma ativo corresponde à busca",
                            fontSize = 12.5.sp,
                            color = p.textSecondary,
                        )
                    }
                }
                activeFiltered.forEachIndexed { index, subtype ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { layoutTarget = subtype }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(p.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) { Text(subtype.locale().language.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.accentText) }
                        Column(Modifier.weight(1f)) {
                            Text(moduSubtypeLanguageLabel(subtype), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = p.text, lineHeight = 18.sp)
                            Text(moduSubtypeLayoutLabel(subtype), fontSize = 12.sp, color = p.textSecondary, lineHeight = 16.sp)
                        }
                        ModuSwitch(checked = true, enabled = active.size > 1) {
                            if (!moduDisableSubtype(context, subtype)) {
                                onNotify("Mantenha pelo menos um idioma ativo")
                            } else {
                                refresh++
                            }
                        }
                    }
                    if (index != activeFiltered.lastIndex) ModuDivider()
                }
            }
        }

        ModuSection("Adicionar idioma") {
            ModuCard {
                if (addable.isEmpty()) {
                    Row(Modifier.padding(16.dp)) {
                        Text(
                            if (query.isBlank()) "Todos os idiomas disponíveis já estão ativos" else "Nenhum idioma encontrado",
                            fontSize = 12.5.sp,
                            color = p.textSecondary,
                        )
                    }
                }
                addableShown.forEachIndexed { index, subtype ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                moduEnableSubtype(context, subtype)
                                onNotify("${moduSubtypeLanguageLabel(subtype)} ativado")
                                refresh++
                            }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(p.surfaceAlt),
                            contentAlignment = Alignment.Center,
                        ) { Text(subtype.locale().language.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.textSecondary) }
                        Column(Modifier.weight(1f)) {
                            Text(moduSubtypeLanguageLabel(subtype), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = p.text, lineHeight = 18.sp)
                            Text(subtype.locale().toLanguageTag(), fontSize = 12.sp, color = p.textSecondary, lineHeight = 16.sp)
                        }
                        Box(
                            Modifier.size(30.dp).clip(CircleShape).background(p.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) { ModuIcon(ModuGlyph.PLUS, size = 14.dp, color = p.accentText) }
                    }
                    if (index != addableShown.lastIndex) ModuDivider()
                }
            }
        }

        ModuCard(onClick = { onOpenModule(ModuModuleKey.MULTILINGUAL) }) {
            Row(
                Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(p.accentSoft),
                    contentAlignment = Alignment.Center,
                ) { ModuIcon(ModuGlyph.LANGUAGES, size = 19.dp, color = p.accentText) }
                Column(Modifier.weight(1f)) {
                    Text("Modo Multilíngue", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                    Text(
                        if (multiOn) "Ativo · gerencie idiomas simultâneos no módulo" else "Inativo · configure idiomas simultâneos no módulo",
                        fontSize = 12.sp,
                        color = p.textSecondary,
                        lineHeight = 16.sp,
                    )
                }
                ModuIcon(ModuGlyph.CHEVRON_RIGHT, size = 16.dp, color = p.textSecondary)
            }
        }

        ModuAdvancedAccordion(forceAdvanced) {
            ModuCard {
                active.forEachIndexed { index, subtype ->
                    val localized = remember(refresh, subtype) {
                        runCatching { moduIsLocalizedNumberRow(context, subtype) }.getOrDefault(false)
                    }
                    ModuToggleRow(
                        moduSubtypeLanguageLabel(subtype),
                        "Linha numérica no alfabeto deste idioma",
                        localized,
                        divider = index != active.lastIndex,
                    ) { enabled ->
                        runCatching { moduSetLocalizedNumberRow(context, subtype, enabled) }
                        refresh++
                    }
                }
            }
        }
    }

    layoutTarget?.let { subtype ->
        ModuLayoutPickerDialog(
            title = "Layout principal",
            subtitle = "${moduSubtypeLanguageLabel(subtype)} · ${subtype.locale().toLanguageTag()}",
            layouts = runCatching { moduLayoutsForLocale(context, subtype.locale()) }.getOrDefault(emptyList()),
            selected = subtype.mainLayoutName(),
            allowDefault = false,
            onPick = { layout ->
                if (layout != null) {
                    runCatching { moduChangeMainLayout(context, subtype, layout) }
                    onNotify("Layout alterado para ${moduLayoutLabel(layout)}")
                    refresh++
                }
                layoutTarget = null
            },
            onDismiss = { layoutTarget = null },
        )
    }
}

// 2 — Teclado & Layout
@Composable
private fun KeyboardLayoutCategory(onNotify: (String) -> Unit, forceAdvanced: Boolean) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    val keyboardHeightKeys = (0 until 4).map { createPrefKeyForBooleanSettings(Settings.PREF_KEYBOARD_HEIGHT_SCALE_PREFIX, it, 2) }
    val bottomRowKeys = (0 until 4).map { createPrefKeyForBooleanSettings(Settings.PREF_BOTTOM_ROW_SCALE_PREFIX, it, 2) }
    val bottomPaddingKeys = (0 until 4).map { createPrefKeyForBooleanSettings(Settings.PREF_BOTTOM_PADDING_SCALE_PREFIX, it, 2) }
    val sidePaddingKeys = (0 until 4).map { createPrefKeyForBooleanSettings(Settings.PREF_SIDE_PADDING_SCALE_PREFIX, it, 2) }
    val keyGapKeys = (0 until 4).map { createPrefKeyForBooleanSettings(Settings.PREF_KEY_GAP_SCALE_PREFIX, it, 2) }
    var refresh by remember { mutableIntStateOf(0) }
    var showSecondary by remember { mutableStateOf(false) }
    var showCustom by remember { mutableStateOf(false) }
    var numberRow by remember(refresh) { mutableStateOf(prefs.getBoolean(Settings.PREF_SHOW_NUMBER_ROW, Defaults.PREF_SHOW_NUMBER_ROW)) }
    var vibrate by remember(refresh) { mutableStateOf(prefs.getBoolean(Settings.PREF_VIBRATE_ON, Defaults.PREF_VIBRATE_ON)) }
    var sound by remember(refresh) { mutableStateOf(prefs.getBoolean(Settings.PREF_SOUND_ON, Defaults.PREF_SOUND_ON)) }
    var vibrationDuration by remember(refresh) { mutableStateOf(prefs.getInt(Settings.PREF_VIBRATION_DURATION_SETTINGS, Defaults.PREF_VIBRATION_DURATION_SETTINGS)) }
    var soundVolume by remember(refresh) { mutableStateOf(prefs.getFloat(Settings.PREF_KEYPRESS_SOUND_VOLUME, Defaults.PREF_KEYPRESS_SOUND_VOLUME)) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuCard {
            PrefScaleSlider(
                keyboardHeightKeys,
                "Altura do teclado",
                Defaults.PREF_KEYBOARD_HEIGHT_SCALE[0],
                "Ajuste o tamanho vertical das teclas",
                resetLabel = "Padrão",
                onReset = {
                    moduResetKeyboardHeight(context)
                    onNotify("Altura do teclado restaurada para 100%")
                    refresh++
                },
            )
            ModuToggleRow("Linha numérica", "Números sempre visíveis acima das letras", numberRow) {
                numberRow = it
                prefs.edit { putBoolean(Settings.PREF_SHOW_NUMBER_ROW, it) }
                applyPrefChange(context, Settings.PREF_SHOW_NUMBER_ROW)
                refresh++
            }
            ModuToggleRow("Linha numérica localizada", "Usar os numerais do idioma ativo", prefs.getBoolean(Settings.PREF_LOCALIZED_NUMBER_ROW, Defaults.PREF_LOCALIZED_NUMBER_ROW), enabled = numberRow) {
                prefs.edit { putBoolean(Settings.PREF_LOCALIZED_NUMBER_ROW, it) }
                applyPrefChange(context, Settings.PREF_LOCALIZED_NUMBER_ROW)
                refresh++
            }
            ModuToggleRow("Dicas na linha numérica", "Mostrar símbolos secundários nos números", prefs.getBoolean(Settings.PREF_SHOW_NUMBER_ROW_HINTS, Defaults.PREF_SHOW_NUMBER_ROW_HINTS), enabled = numberRow) {
                prefs.edit { putBoolean(Settings.PREF_SHOW_NUMBER_ROW_HINTS, it) }
                applyPrefChange(context, Settings.PREF_SHOW_NUMBER_ROW_HINTS)
                refresh++
            }
            ModuToggleRow("Linha numérica em símbolos", "Manter os números no teclado de símbolos", prefs.getBoolean(Settings.PREF_SHOW_NUMBER_ROW_IN_SYMBOLS, Defaults.PREF_SHOW_NUMBER_ROW_IN_SYMBOLS), enabled = numberRow, divider = false) {
                prefs.edit { putBoolean(Settings.PREF_SHOW_NUMBER_ROW_IN_SYMBOLS, it) }
                applyPrefChange(context, Settings.PREF_SHOW_NUMBER_ROW_IN_SYMBOLS)
                refresh++
            }
        }

        ModuCard {
            PrefToggle(Settings.PREF_POPUP_ON, "Pop-up ao pressionar tecla", Defaults.PREF_POPUP_ON, "Mostrar caracteres alternativos ao segurar uma tecla", divider = false)
        }

        ModuCard {
            PrefToggle(Settings.PREF_VIBRATE_ON, "Vibrar ao pressionar tecla", Defaults.PREF_VIBRATE_ON, "Retorno tátil em cada toque") {
                vibrate = it
                refresh++
            }
            SystemIntSlider(
                title = "Duração da vibração",
                value = vibrationDuration,
                range = 10..100,
                enabled = vibrate,
                unit = " ms",
                onValueChange = { newValue ->
                    vibrationDuration = newValue
                    prefs.edit { putInt(Settings.PREF_VIBRATION_DURATION_SETTINGS, newValue) }
                    applyPrefChange(context, Settings.PREF_VIBRATION_DURATION_SETTINGS)
                },
                onSystem = {
                    vibrationDuration = -1
                    prefs.edit { putInt(Settings.PREF_VIBRATION_DURATION_SETTINGS, -1) }
                    applyPrefChange(context, Settings.PREF_VIBRATION_DURATION_SETTINGS)
                },
            )
            ModuToggleRow("Vibrar no Não Perturbe", "Ignorar o modo silencioso para o retorno tátil", prefs.getBoolean(Settings.PREF_VIBRATE_IN_DND_MODE, Defaults.PREF_VIBRATE_IN_DND_MODE), enabled = vibrate, divider = false) {
                prefs.edit { putBoolean(Settings.PREF_VIBRATE_IN_DND_MODE, it) }
                applyPrefChange(context, Settings.PREF_VIBRATE_IN_DND_MODE)
                refresh++
            }
        }

        ModuCard {
            PrefToggle(Settings.PREF_SOUND_ON, "Som ao pressionar tecla", Defaults.PREF_SOUND_ON, "Clique sonoro em cada toque") {
                sound = it
                refresh++
            }
            SystemFloatSlider(
                title = "Volume do som",
                value = soundVolume,
                range = 0.05f..1f,
                enabled = sound,
                valueLabel = { if (soundVolume < 0f) "Padrão do sistema" else "${(it * 100).roundToInt()}%" },
                onValueChange = { newValue ->
                    soundVolume = newValue
                    prefs.edit { putFloat(Settings.PREF_KEYPRESS_SOUND_VOLUME, newValue) }
                    applyPrefChange(context, Settings.PREF_KEYPRESS_SOUND_VOLUME)
                },
                onSystem = {
                    soundVolume = -1f
                    prefs.edit { putFloat(Settings.PREF_KEYPRESS_SOUND_VOLUME, -1f) }
                    applyPrefChange(context, Settings.PREF_KEYPRESS_SOUND_VOLUME)
                },
                divider = false,
            )
        }

        ModuCard {
            PrefIntSlider(
                Settings.PREF_KEY_LONGPRESS_TIMEOUT,
                "Tempo de pressão prolongada",
                Defaults.PREF_KEY_LONGPRESS_TIMEOUT,
                100..1000,
                steps = 17,
                subtitle = "Tempo até abrir o pop-up de caracteres",
                divider = false,
                valueLabel = { "${it} ms" },
            )
        }

        ModuAdvancedAccordion(forceAdvanced) {
            ModuCard {
                PrefScaleSlider(
                    bottomRowKeys,
                    "Altura da linha inferior",
                    Defaults.PREF_BOTTOM_ROW_SCALE[0],
                    "Barra de espaço, shift e backspace",
                    resetLabel = "100%",
                    onReset = {
                        bottomRowKeys.forEachIndexed { index, key ->
                            prefs.edit { putFloat(key, Defaults.PREF_BOTTOM_ROW_SCALE[index]) }
                            applyPrefChange(context, key)
                        }
                        refresh++
                    },
                )
                PrefScaleSlider(
                    keyGapKeys,
                    "Espaçamento entre teclas",
                    Defaults.PREF_KEY_GAP_SCALE[0],
                    resetLabel = "100%",
                    onReset = {
                        keyGapKeys.forEachIndexed { index, key ->
                            prefs.edit { putFloat(key, Defaults.PREF_KEY_GAP_SCALE[index]) }
                            applyPrefChange(context, key)
                        }
                        refresh++
                    },
                )
                PrefScaleSlider(
                    bottomPaddingKeys,
                    "Espaçamento inferior",
                    Defaults.PREF_BOTTOM_PADDING_SCALE[0],
                    resetLabel = "100%",
                    onReset = {
                        bottomPaddingKeys.forEachIndexed { index, key ->
                            prefs.edit { putFloat(key, Defaults.PREF_BOTTOM_PADDING_SCALE[index]) }
                            applyPrefChange(context, key)
                        }
                        refresh++
                    },
                )
                PrefScaleSlider(
                    sidePaddingKeys,
                    "Espaçamento lateral",
                    Defaults.PREF_SIDE_PADDING_SCALE[0],
                    resetLabel = "100%",
                    divider = false,
                    onReset = {
                        sidePaddingKeys.forEachIndexed { index, key ->
                            prefs.edit { putFloat(key, Defaults.PREF_SIDE_PADDING_SCALE[index]) }
                            applyPrefChange(context, key)
                        }
                        refresh++
                    },
                )
            }
            ModuCard {
                PrefToggle(Settings.PREF_ABC_AFTER_SYMBOL_SPACE, "Voltar ao alfabeto após símbolo e espaço", Defaults.PREF_ABC_AFTER_SYMBOL_SPACE)
                PrefToggle(Settings.PREF_ABC_AFTER_NUMPAD_SPACE, "Voltar ao alfabeto após número e espaço", Defaults.PREF_ABC_AFTER_NUMPAD_SPACE, divider = false)
            }
            ModuCard {
                ModuActionRow(
                    "Layouts secundários",
                    "Símbolos, números, D-pad, telefone e mais",
                    onClick = { showSecondary = true },
                )
                ModuActionRow(
                    "Layouts personalizados",
                    "Criar, carregar ou excluir layouts próprios",
                    onClick = { showCustom = true },
                    divider = false,
                )
            }
        }
    }

    if (showSecondary) SecondaryLayoutsDialog(context, onDismiss = { showSecondary = false })
    if (showCustom) CustomLayoutsDialog(context, onNotify) { showCustom = false }
}

@Composable
private fun SystemIntSlider(
    title: String,
    value: Int,
    range: IntRange,
    enabled: Boolean,
    unit: String,
    onValueChange: (Int) -> Unit,
    onSystem: () -> Unit,
) {
    ModuSliderRow(
        title = title,
        subtitle = if (value < 0) "Usando o padrão do sistema" else "Ajuste manual em milissegundos",
        value = if (value < 0) range.first.toFloat() else value.toFloat(),
        range = range.first.toFloat()..range.last.toFloat(),
        steps = range.last - range.first - 1,
        valueLabel = { if (value < 0) "Padrão do sistema" else "${it.roundToInt()}$unit" },
        onValueChange = { onValueChange(it.roundToInt()) },
        enabled = enabled,
        resetLabel = "Sistema",
        onReset = onSystem,
    )
}

@Composable
private fun SystemFloatSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    valueLabel: (Float) -> String,
    onValueChange: (Float) -> Unit,
    onSystem: () -> Unit,
    divider: Boolean = true,
) {
    ModuSliderRow(
        title = title,
        subtitle = if (value < 0f) "Usando o padrão do sistema" else null,
        value = if (value < 0f) range.start else value,
        range = range,
        valueLabel = valueLabel,
        onValueChange = onValueChange,
        enabled = enabled,
        divider = divider,
        resetLabel = "Sistema",
        onReset = onSystem,
    )
}

@Composable
private fun SecondaryLayoutsDialog(context: android.content.Context, onDismiss: () -> Unit) {
    var picker by remember { mutableStateOf<LayoutType?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    val prefs = context.prefs()
    val titles = mapOf(
        LayoutType.SYMBOLS to "Símbolos",
        LayoutType.MORE_SYMBOLS to "Mais símbolos",
        LayoutType.FUNCTIONAL to "Teclas funcionais",
        LayoutType.NUMBER to "Números",
        LayoutType.NUMBER_ROW to "Linha numérica",
        LayoutType.NUMPAD to "Teclado numérico",
        LayoutType.NUMPAD_LANDSCAPE to "Teclado numérico em paisagem",
        LayoutType.DPAD to "D-pad",
        LayoutType.PHONE to "Telefone",
        LayoutType.PHONE_SYMBOLS to "Símbolos do telefone",
    )
    ModuDialog("Layouts secundários", "Escolha o layout real de cada teclado do motor", onDismiss) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState()),
        ) {
            ModuPrefMap.secondaryLayoutTypes.forEachIndexed { index, type ->
                val current = remember(refresh, type) { runCatching { moduDefaultLayout(type, prefs) }.getOrDefault("") }
                ModuActionRow(
                    titles[type] ?: type.name,
                    if (current.isBlank()) "Padrão do motor" else moduLayoutDisplayName(current, context),
                    valueText = if (current.isBlank()) "Padrão" else moduLayoutLabel(current),
                    onClick = { picker = type },
                    divider = index != ModuPrefMap.secondaryLayoutTypes.lastIndex,
                )
            }
        }
        ModuDialogActions("Fechar", null, onDismiss, dismissLabel = "Fechar")
    }
    picker?.let { type ->
        ModuLayoutPickerDialog(
            title = titles[type] ?: type.name,
            subtitle = "Layout usado neste teclado",
            layouts = runCatching { moduLayoutsForType(context, type) }.getOrDefault(emptyList()),
            selected = runCatching { moduDefaultLayout(type, context.prefs()) }.getOrDefault(""),
            allowDefault = true,
            onPick = { layout ->
                runCatching { moduSetDefaultLayout(context, type, layout) }
                refresh++
                picker = null
            },
            onDismiss = { picker = null },
        )
    }
}

@Composable
private fun CustomLayoutsDialog(
    context: android.content.Context,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var refresh by remember { mutableIntStateOf(0) }
    var createOpen by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Pair<LayoutType, java.io.File>?>(null) }
    val custom = remember(refresh) { runCatching { moduAllCustomLayouts(context) }.getOrDefault(emptyList()) }
    val mainLocale = remember(refresh) { runCatching { moduActiveSubtypes().firstOrNull()?.locale() }.getOrNull() ?: java.util.Locale.US }
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.use { it.reader().readText() } ?: return@runCatching
            val displayName = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val index = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && index >= 0) c.getString(index) else null
            }?.substringBeforeLast('.') ?: "Importado"
            if (!helium314.keyboard.latin.utils.LayoutUtilsCustom.checkLayout(content, context)) {
                onNotify("Arquivo de layout inválido")
                return@runCatching
            }
            val name = moduCreateCustomLayout(context, LayoutType.MAIN, displayName, content, mainLocale)
            if (name == null) {
                onNotify("Não foi possível carregar o layout")
            } else {
                runCatching { moduActiveSubtypes().firstOrNull()?.let { moduChangeMainLayout(context, it, name) } }
                onNotify("Layout \"$displayName\" carregado")
                refresh++
            }
        }.onFailure { onNotify("Falha ao ler o arquivo") }
    }

    ModuDialog("Layouts personalizados", "Arquivos locais do motor HeliBoard", onDismiss) {
        Column(Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
            if (custom.isEmpty()) {
                Row(Modifier.padding(vertical = 10.dp)) {
                    Text("Nenhum layout personalizado criado ainda", fontSize = 12.5.sp, color = moduPalette().textSecondary)
                }
            }
            custom.forEach { (type, file) ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            helium314.keyboard.latin.utils.LayoutUtilsCustom.getDisplayName(file.name),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = moduPalette().text,
                        )
                        Text(
                            if (type == LayoutType.MAIN) "Layout principal" else type.name.lowercase().replace('_', ' '),
                            fontSize = 11.5.sp,
                            color = moduPalette().textSecondary,
                        )
                    }
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).background(moduPalette().danger.copy(alpha = 0.12f))
                            .clickable { deleteTarget = type to file },
                        contentAlignment = Alignment.Center,
                    ) { ModuIcon(ModuGlyph.TRASH, size = 15.dp, color = moduPalette().danger) }
                }
                ModuDivider()
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModuPillButton("Criar layout", { createOpen = true }, variant = "primary", icon = ModuGlyph.PLUS, modifier = Modifier.weight(1f))
            ModuPillButton("Carregar", { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }, variant = "secondary", modifier = Modifier.weight(1f))
        }
        ModuDialogActions("Fechar", null, onDismiss, dismissLabel = "Fechar")
    }

    if (createOpen) {
        ModuCustomLayoutCreateDialog(
            title = "Criar layout personalizado",
            onDismiss = { createOpen = false },
            validate = { runCatching { helium314.keyboard.latin.utils.LayoutUtilsCustom.checkLayout(it, context) }.getOrDefault(false) },
            onSave = { name, content ->
                val created = moduCreateCustomLayout(context, LayoutType.MAIN, name, content, mainLocale)
                if (created == null) {
                    onNotify("Não foi possível salvar o layout")
                } else {
                    runCatching { moduActiveSubtypes().firstOrNull()?.let { moduChangeMainLayout(context, it, created) } }
                    onNotify("Layout \"$name\" criado")
                    refresh++
                    createOpen = false
                }
            },
        )
    }

    deleteTarget?.let { (type, file) ->
        ModuConfirmDialog(
            "Excluir layout",
            "O layout \"${helium314.keyboard.latin.utils.LayoutUtilsCustom.getDisplayName(file.name)}\" será removido dos teclados que o usam.",
            "Excluir",
            onConfirm = {
                runCatching { moduDeleteCustomLayout(context, type, file) }
                onNotify("Layout excluído")
                deleteTarget = null
                refresh++
            },
            onDismiss = { deleteTarget = null },
        )
    }
}

// 3 — Escrita & Correção
@Composable
private fun TypingCategory(onNotify: (String) -> Unit, forceAdvanced: Boolean) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var refresh by remember { mutableIntStateOf(0) }
    var autoCorrection by remember(refresh) { mutableStateOf(prefs.getBoolean(Settings.PREF_AUTO_CORRECTION, Defaults.PREF_AUTO_CORRECTION)) }
    var confidence by remember(refresh) { mutableStateOf(prefs.getFloat(Settings.PREF_AUTO_CORRECT_CONFIDENCE, Defaults.PREF_AUTO_CORRECT_CONFIDENCE)) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuCard {
            ModuToggleRow("Correção automática", "Corrigir palavras comuns enquanto você digita", autoCorrection) {
                autoCorrection = it
                prefs.edit { putBoolean(Settings.PREF_AUTO_CORRECTION, it) }
                applyPrefChange(context, Settings.PREF_AUTO_CORRECTION)
                refresh++
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Confiança da correção automática",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (autoCorrection) p.text else p.textSecondary,
                )
                Text(
                    "Nível de agressividade ao substituir palavras",
                    fontSize = 12.sp,
                    color = p.textSecondary,
                )
                Box(Modifier.alpha(if (autoCorrection) 1f else 0.45f)) {
                    ModuSegmented(
                        options = ModuPrefMap.confidenceLevels.map { it.first to it.first },
                        selected = ModuPrefMap.nearestConfidence(confidence),
                        onSelect = { label ->
                            if (!autoCorrection) return@ModuSegmented
                            val newValue = ModuPrefMap.confidenceLevels.first { it.first == label }.second
                            confidence = newValue
                            prefs.edit { putFloat(Settings.PREF_AUTO_CORRECT_CONFIDENCE, newValue) }
                            applyPrefChange(context, Settings.PREF_AUTO_CORRECT_CONFIDENCE)
                            refresh++
                        },
                    )
                }
            }
            ModuDivider()
            PrefToggle(Settings.PREF_BACKSPACE_REVERTS_AUTOCORRECT, "Backspace desfaz a correção", Defaults.PREF_BACKSPACE_REVERTS_AUTOCORRECT, "Restaura a palavra original ao apagar")
            PrefToggle(Settings.PREF_BLOCK_POTENTIALLY_OFFENSIVE, "Bloquear palavras ofensivas", Defaults.PREF_BLOCK_POTENTIALLY_OFFENSIVE, "Ocultar sugestões potencialmente ofensivas", divider = false)
        }

        ModuCard {
            PrefToggle(Settings.PREF_KEY_USE_DOUBLE_SPACE_PERIOD, "Ponto final com dois espaços", Defaults.PREF_KEY_USE_DOUBLE_SPACE_PERIOD, "Inserir ponto ao pressionar espaço duas vezes")
            PrefToggle(Settings.PREF_AUTOSPACE_AFTER_PUNCTUATION, "Espaço automático após pontuação", Defaults.PREF_AUTOSPACE_AFTER_PUNCTUATION)
            PrefToggle(Settings.PREF_AUTOSPACE_AFTER_SUGGESTION, "Espaço automático após sugestão", Defaults.PREF_AUTOSPACE_AFTER_SUGGESTION, divider = false)
        }

        ModuCard {
            PrefToggle(Settings.PREF_SHOW_SUGGESTIONS, "Mostrar sugestões", Defaults.PREF_SHOW_SUGGESTIONS, "Barra de sugestões acima do teclado")
            PrefToggle(Settings.PREF_BIGRAM_PREDICTIONS, "Sugestões da próxima palavra", Defaults.PREF_BIGRAM_PREDICTIONS, "Prever a palavra seguinte pelo contexto")
            PrefToggle(Settings.PREF_SPELLCHECK_SUGGEST, "Sugestões do corretor ortográfico", Defaults.PREF_SPELLCHECK_SUGGEST, enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU, divider = false)
        }

        ModuAdvancedAccordion(forceAdvanced) {
            ModuCard {
                PrefToggle(Settings.PREF_MORE_AUTO_CORRECTION, "Mais correção automática", Defaults.PREF_MORE_AUTO_CORRECTION, "Corrigir também palavras menos comuns")
                PrefToggle(Settings.PREF_AUTOCORRECT_CAPITALIZED_SUGGESTION, "Corrigir sugestões capitalizadas", Defaults.PREF_AUTOCORRECT_CAPITALIZED_SUGGESTION)
                PrefToggle(Settings.PREF_SHIFT_REMOVES_AUTOSPACE, "Shift remove o espaço automático", Defaults.PREF_SHIFT_REMOVES_AUTOSPACE)
                PrefToggle(Settings.PREF_ALWAYS_SHOW_SUGGESTIONS, "Sempre mostrar sugestões", Defaults.PREF_ALWAYS_SHOW_SUGGESTIONS)
                PrefToggle(Settings.PREF_ALWAYS_SHOW_SUGGESTIONS_EXCEPT_WEB_TEXT, "Não mostrar sempre em campos web", Defaults.PREF_ALWAYS_SHOW_SUGGESTIONS_EXCEPT_WEB_TEXT)
                PrefToggle(Settings.PREF_CENTER_SUGGESTION_TEXT_TO_ENTER, "Sempre usar a sugestão central", Defaults.PREF_CENTER_SUGGESTION_TEXT_TO_ENTER)
                PrefToggle(Settings.PREF_SUGGEST_PUNCTUATION, "Sugestões de pontuação", Defaults.PREF_SUGGEST_PUNCTUATION)
                PrefToggle(Settings.PREF_URL_DETECTION, "Detecção de URLs", Defaults.PREF_URL_DETECTION, "Ajustar o teclado ao digitar endereços web", divider = false)
            }
        }
    }
}

// 4 — Aparência & Temas
@Composable
private fun AppearanceCategory(
    navigate: (String) -> Unit,
    onOpenThemeStudio: () -> Unit,
    onEditTheme: (String) -> Unit,
    onNotify: (String) -> Unit,
    forceAdvanced: Boolean,
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var refresh by remember { mutableIntStateOf(0) }
    val store = remember(refresh) { readThemeStore(prefs) }
    val currentKey = readString(prefs, Settings.PREF_THEME_COLORS, Defaults.PREF_THEME_COLORS)
    var selection by remember { mutableStateOf<ModuThemeSelection?>(null) }
    val activeSelection = selection ?: remember(store, currentKey) { resolveThemeSelection(store, prefs) }
    var borders by remember { mutableStateOf(prefs.getBoolean(Settings.PREF_THEME_KEY_BORDERS, Defaults.PREF_THEME_KEY_BORDERS)) }
    var showIcons by remember { mutableStateOf(false) }
    // Ligar/desligar bordas muda o alpha das teclas; só gravar o switch deixava o teclado real
    // com a translucidez antiga até reaplicar o tema.
    fun setKeyBorders(enabled: Boolean) {
        borders = enabled
        prefs.edit { putBoolean(Settings.PREF_THEME_KEY_BORDERS, enabled) }
        val key = readString(prefs, Settings.PREF_THEME_COLORS, Defaults.PREF_THEME_COLORS)
        val themeStore = readThemeStore(prefs)
        val display = prefs.getString(ModuPrefs.THEME_NAME, null)
        val saved = themeStore.themes.firstOrNull { it.engineName == key }
            ?: display?.let { name -> themeStore.themes.firstOrNull { it.name == name } }
        val preset = moduPresetByEngineId(key)
            ?: display?.let { name -> moduGalleryPresets.firstOrNull { it.enginePreset == null && it.name == name } }
        when {
            saved != null -> applyThemeSelection(context, ModuThemeSelection.Saved(saved), enabled)
            preset != null -> applyThemeSelection(context, ModuThemeSelection.Preset(preset), enabled)
            else -> applyPrefChange(context, Settings.PREF_THEME_KEY_BORDERS)
        }
        refresh++
    }
    var showSpaceText by remember { mutableStateOf(false) }
    var spaceText by remember { mutableStateOf(readString(prefs, Settings.PREF_SPACE_BAR_TEXT, Defaults.PREF_SPACE_BAR_TEXT)) }

    val landscapeLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ok = runCatching {
            helium314.keyboard.latin.common.FileUtils.copyContentUriToNewFile(
                uri, context, Settings.getCustomBackgroundFile(context, false, true)
            )
            helium314.keyboard.latin.common.FileUtils.copyContentUriToNewFile(
                uri, context, Settings.getCustomBackgroundFile(context, true, true)
            )
            Settings.clearCachedBackgroundImages()
            helium314.keyboard.keyboard.KeyboardSwitcher.getInstance().setThemeNeedsReload()
            true
        }.getOrDefault(false)
        onNotify(if (ok) "Imagem de paisagem definida" else "Não foi possível ler a imagem")
        refresh++
    }
    val fontLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val target = Settings.getCustomFontFile(context)
        val ok = runCatching {
            helium314.keyboard.latin.common.FileUtils.copyContentUriToNewFile(uri, context, target)
            android.graphics.Typeface.createFromFile(target) != null
        }.getOrDefault(false)
        if (!ok) {
            runCatching { target.delete() }
            onNotify("Fonte inválida — use um .ttf ou .otf")
        } else {
            helium314.keyboard.keyboard.KeyboardTypeface.clearCache()
            applyPrefChange(context, ModuPrefs.THEME_NAME)
            onNotify("Fonte personalizada aplicada")
        }
        refresh++
    }

    CompositionLocalProvider(LocalModuRefresh provides refresh) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ModuCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Aparência do aplicativo", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
                    val appAppearance by ModuAppearance.mode.collectAsState()
                    ModuSegmented(
                        options = ModuAppearanceMode.entries.map { it.label to it.id },
                        selected = appAppearance.id,
                        onSelect = { ModuAppearance.set(context, ModuAppearanceMode.from(it)) },
                        modifier = Modifier.fillMaxWidth(),
                        glyphs = listOf(ModuGlyph.MONITOR, ModuGlyph.SUN, ModuGlyph.MOON),
                    )
                }
            }

            ModuCard {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(ModuCategory.APPEARANCE_THEMES.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) { ModuIcon(ModuGlyph.PALETTE, size = 19.dp, color = ModuCategory.APPEARANCE_THEMES.accent) }
                    Column(Modifier.weight(1f)) {
                        Text("Tema atual: ${themeDisplayName(prefs)}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                        Text("Galeria visual, prévia e Estúdio de Temas", fontSize = 12.sp, color = p.textSecondary)
                    }
                }
                ModuDivider()
                Column(Modifier.padding(12.dp)) {
                    ModuThemeGallery(
                        store = store,
                        selection = activeSelection,
                        borders = borders,
                        onBordersChange = { setKeyBorders(it) },
                        onSelect = { selection = it },
                        onCreate = onOpenThemeStudio,
                        onEdit = { theme -> onEditTheme(theme.id) },
                        onDelete = { theme ->
                            deleteTheme(prefs, theme.id)
                            moduDeleteThemeImage(context, theme.id)
                            if (theme.engineName == currentKey) {
                                moduDeleteEngineTheme(prefs, theme.engineName)
                                prefs.edit {
                                    putString(Settings.PREF_THEME_COLORS, Defaults.PREF_THEME_COLORS)
                                    putString(ModuPrefs.THEME_NAME, "Padrão (Adwaita)")
                                }
                                applyGalleryPreset(context, moduGalleryPresets.first(), borders)
                            }
                            selection = null
                            onNotify("Tema \"${theme.name}\" excluído")
                            refresh++
                        },
                        onApply = {
                            applyThemeSelection(context, activeSelection, borders)
                            selection = activeSelection
                            onNotify("Tema aplicado: ${activeSelection.displayName}")
                            refresh++
                        },
                    )
                }
            }

            CategoryCard {
                PrefSelect(
                    Settings.PREF_THEME_STYLE,
                    "Estilo do tema",
                    Defaults.PREF_THEME_STYLE,
                    listOf("Arredondado" to "Rounded", "Material" to "Material", "Plano (Holo)" to "Holo"),
                )
                ModuToggleRow(
                    "Bordas das teclas",
                    "Delimita as teclas no teclado real",
                    borders,
                ) { enabled -> setKeyBorders(enabled) }
                PrefSelect(
                    Settings.PREF_ICON_STYLE,
                    "Estilo dos ícones",
                    Defaults.PREF_ICON_STYLE(prefs),
                    listOf("Material" to "Material", "Arredondado" to "Rounded", "Holo" to "Holo"),
                )
                ModuActionRow(
                    "Estúdio de Temas",
                    "Criar, editar e exportar temas .modutheme",
                    onClick = onOpenThemeStudio,
                    divider = false,
                )
            }

            ModuAdvancedAccordion(forceAdvanced) {
                ModuCard {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        PrefToggle(
                            Settings.PREF_THEME_DAY_NIGHT,
                            "Cores claro e noturno separadas",
                            Defaults.PREF_THEME_DAY_NIGHT,
                            "Usa a paleta noturna quando o sistema escurece",
                        )
                    }
                    PrefToggle(
                        Settings.PREF_NAVBAR_COLOR,
                        "Cor da barra de navegação",
                        Defaults.PREF_NAVBAR_COLOR,
                        "Acompanha a cor do tema no teclado",
                    )
                    ModuActionRow(
                        if (Settings.getCustomBackgroundFile(context, false, true).isFile()) "Trocar imagem de paisagem" else "Imagem de fundo em paisagem",
                        "Foto separada, usada só com o teclado deitado",
                        onClick = { landscapeLauncher.launch(arrayOf("image/*")) },
                    )
                    if (Settings.getCustomBackgroundFile(context, false, true).isFile()) {
                        ModuActionRow(
                            "Remover imagem de paisagem",
                            "Volta a usar a foto do modo retrato",
                            onClick = {
                                Settings.getCustomBackgroundFile(context, false, true).delete()
                                Settings.getCustomBackgroundFile(context, true, true).delete()
                                Settings.clearCachedBackgroundImages()
                                runCatching { helium314.keyboard.keyboard.KeyboardSwitcher.getInstance().setThemeNeedsReload() }
                                onNotify("Imagem de paisagem removida")
                                refresh++
                            },
                        )
                    }
                    PrefToggle(
                        Settings.PREF_ACCENT_SHIFTED_ICON,
                        "Ícone de Shift deslocado",
                        Defaults.PREF_ACCENT_SHIFTED_ICON,
                    )
                    ModuActionRow(
                        "Personalizar ícones",
                        "Escolher o desenho de cada tecla",
                        onClick = {
                            runCatching { helium314.keyboard.keyboard.internal.KeyboardIconsSet.instance.loadIcons(context) }
                            showIcons = true
                        },
                    )
                    ModuActionRow(
                        "Texto da barra de espaço",
                        if (spaceText.isBlank()) "Padrão: rótulo do idioma" else spaceText,
                        onClick = { showSpaceText = true },
                    )
                    ModuActionRow(
                        "Fonte personalizada",
                        if (Settings.getCustomFontFile(context).isFile()) "Fonte carregada · toque para trocar" else "Escolher um arquivo .ttf ou .otf",
                        onClick = { fontLauncher.launch(arrayOf("font/*", "application/octet-stream", "*/*")) },
                    )
                    if (Settings.getCustomFontFile(context).isFile()) {
                        ModuActionRow(
                            "Remover fonte personalizada",
                            "Voltar para a fonte padrão do teclado",
                            onClick = {
                                runCatching { Settings.getCustomFontFile(context).delete() }
                                helium314.keyboard.keyboard.KeyboardTypeface.clearCache()
                                applyPrefChange(context, ModuPrefs.THEME_NAME)
                                onNotify("Fonte personalizada removida")
                                refresh++
                            },
                        )
                    }
                    PrefFloatSlider(
                        Settings.PREF_FONT_SCALE,
                        "Escala da fonte do teclado",
                        Defaults.PREF_FONT_SCALE,
                        0.8f..1.3f,
                        steps = 9,
                        valueLabel = { percentLabel(it * 100f) },
                    )
                    PrefFloatSlider(
                        Settings.PREF_HINT_FONT_SCALE,
                        "Escala da fonte das dicas",
                        Defaults.PREF_HINT_FONT_SCALE,
                        0.7f..1.3f,
                        steps = 11,
                        valueLabel = { percentLabel(it * 100f) },
                        divider = false,
                    )
                }
            }
        }
    }

    if (showIcons) {
        helium314.keyboard.settings.dialogs.CustomizeIconsDialog(Settings.PREF_CUSTOM_ICON_NAMES) {
            showIcons = false
            refresh++
        }
    }

    if (showSpaceText) {
        SpaceBarTextDialog(
            initial = spaceText,
            onDismiss = { showSpaceText = false },
            onConfirm = { value ->
                spaceText = value
                prefs.edit { putString(Settings.PREF_SPACE_BAR_TEXT, value) }
                applyPrefChange(context, Settings.PREF_SPACE_BAR_TEXT)
                onNotify(if (value.isBlank()) "Texto da barra de espaço restaurado" else "Texto da barra de espaço atualizado")
                showSpaceText = false
                refresh++
            },
        )
    }
}

@Composable
private fun SpaceBarTextDialog(initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var value by remember { mutableStateOf(initial) }
    val p = moduPalette()
    ModuDialog("Texto da barra de espaço", "Deixe em branco para usar o padrão do idioma", onDismiss) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                .background(p.surfaceAlt)
                .border(1.dp, p.border, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.5.sp, color = p.text),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(p.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        ModuDialogActions("Salvar", { onConfirm(value.trim()) }, onDismiss)
    }
}

// 5 — Emojis
@Composable
private fun EmojisCategory(forceAdvanced: Boolean) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var refresh by remember { mutableIntStateOf(0) }
    var skinTone by remember(refresh) {
        mutableStateOf(readString(prefs, Settings.PREF_EMOJI_SKIN_TONE, Defaults.PREF_EMOJI_SKIN_TONE))
    }
    var emojiScale by remember(refresh) {
        mutableStateOf(prefs.getFloat(Settings.PREF_EMOJI_FONT_SCALE, Defaults.PREF_EMOJI_FONT_SCALE))
    }
    var showLayoutPicker by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuCard {
            PrefToggle(
                Settings.PREF_SHOW_EMOJI_KEY,
                "Tecla dedicada de emoji",
                Defaults.PREF_SHOW_EMOJI_KEY,
                "Tecla de emoji na fileira inferior",
            )
            PrefToggle(
                Settings.PREF_INLINE_EMOJI_SEARCH,
                "Busca integrada de emojis",
                Defaults.PREF_INLINE_EMOJI_SEARCH,
                "Encontre emojis digitando o nome em português",
            )
            PrefToggle(
                Settings.PREF_SUGGEST_EMOJIS,
                "Sugestões de emojis na barra",
                Defaults.PREF_SUGGEST_EMOJIS,
                "Sugestões de emojis enquanto você digita",
                divider = false,
            )
        }

        ModuCard {
            ModuSkinTonePicker(skinTone) { value ->
                skinTone = value
                prefs.edit { putString(Settings.PREF_EMOJI_SKIN_TONE, value) }
                applyPrefChange(context, Settings.PREF_EMOJI_SKIN_TONE)
                refresh++
            }
            ModuDivider()
            ModuSliderRow(
                title = "Escala da fonte de emojis",
                subtitle = "Tamanho dos emojis nas teclas",
                value = emojiScale,
                range = 0.75f..1.35f,
                steps = 11,
                valueLabel = { percentLabel(it * 100f) },
                onValueChange = { value ->
                    emojiScale = value
                    prefs.edit { putFloat(Settings.PREF_EMOJI_FONT_SCALE, value) }
                    applyPrefChange(context, Settings.PREF_EMOJI_FONT_SCALE)
                },
                resetLabel = "Redefinir",
                onReset = {
                    emojiScale = 1f
                    prefs.edit { putFloat(Settings.PREF_EMOJI_FONT_SCALE, 1f) }
                    applyPrefChange(context, Settings.PREF_EMOJI_FONT_SCALE)
                },
                divider = false,
            )
        }

        ModuAdvancedAccordion(forceAdvanced) {
            ModuCard {
                EmojiVersionRow(refresh) { refresh++ }
                ModuEmojiFontRow {
                    refresh++
                }
                PrefToggle(Settings.PREF_EMOJI_KEY_FIT, "Ajustar emoji à tecla", Defaults.PREF_EMOJI_KEY_FIT, "Redimensiona o emoji para caber na tecla")
                PrefToggle(
                    Settings.PREF_SHOW_EMOJI_DESCRIPTIONS,
                    "Descrições de emojis",
                    Defaults.PREF_SHOW_EMOJI_DESCRIPTIONS,
                    "Leitor de tela e busca usam a descrição do emoji",
                )
                PrefToggle(Settings.PREF_ABC_AFTER_EMOJI, "Voltar ao alfabético após emoji", Defaults.PREF_ABC_AFTER_EMOJI, "Ao escolher um emoji, o teclado volta para as letras")
                ModuActionRow(
                    "Layout da linha inferior de emojis",
                    "Escolha o desenho das categorias e ações",
                    valueText = moduLayoutLabel(moduEmojiBottomLayoutDefault(prefs)),
                    onClick = { showLayoutPicker = true },
                    divider = false,
                )
            }
        }

        ModuCard(onClick = null) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(androidx.compose.foundation.shape.CircleShape).background(p.accentSoft),
                    contentAlignment = Alignment.Center,
                ) { ModuIcon(ModuGlyph.SMILE, size = 19.dp, color = p.accentText) }
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Prévia no teclado real", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                    Text(
                        if (prefs.getBoolean(Settings.PREF_INLINE_EMOJI_SEARCH, Defaults.PREF_INLINE_EMOJI_SEARCH))
                            "A busca de emojis em português aparece acima do painel nativo."
                        else "A busca integrada está desligada nas opções acima.",
                        fontSize = 12.sp,
                        color = p.textSecondary,
                        lineHeight = 16.sp,
                    )
                }
            }
        }
    }

    if (showLayoutPicker) {
        ModuLayoutPickerDialog(
            title = "Linha inferior de emojis",
            subtitle = "Layout usado embaixo do painel de emojis",
            layouts = remember { moduEmojiBottomLayouts(context) },
            selected = moduEmojiBottomLayoutDefault(prefs),
            allowDefault = false,
            onPick = { name ->
                if (name != null) {
                    moduSetDefaultLayout(context, LayoutType.EMOJI_BOTTOM, name)
                    refresh++
                }
                showLayoutPicker = false
            },
            onDismiss = { showLayoutPicker = false },
        )
    }
}

@Composable
private fun EmojiVersionRow(refreshKey: Int, onChanged: () -> Unit) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val stored = remember(refreshKey) {
        if (prefs.contains(Settings.PREF_EMOJI_MAX_SDK)) prefs.getInt(Settings.PREF_EMOJI_MAX_SDK, 0) else null
    }
    val options = remember {
        listOf("Padrão do sistema" to ModuEmoji.SYSTEM_DEFAULT_VERSION) +
            ModuEmoji.versions.map { it.label to it.sdk.toString() }
    }
    ModuSelectRow(
        title = "Versões máximas do emoji",
        subtitle = "Emojis que o teclado pode exibir; automático detecta do sistema",
        value = stored?.toString() ?: ModuEmoji.SYSTEM_DEFAULT_VERSION,
        options = options,
        onSelect = { value ->
            prefs.edit {
                if (value == ModuEmoji.SYSTEM_DEFAULT_VERSION) remove(Settings.PREF_EMOJI_MAX_SDK)
                else putInt(Settings.PREF_EMOJI_MAX_SDK, value.toInt())
            }
            applyPrefChange(context, Settings.PREF_EMOJI_MAX_SDK)
            onChanged()
        },
    )
}

// 6 — Barra Superior
@Composable
private fun TopBarCategory(forceAdvanced: Boolean, onNotify: (String) -> Unit = {}) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var refresh by remember { mutableIntStateOf(0) }
    var showKeys by remember { mutableStateOf(false) }
    var showPinned by remember { mutableStateOf(false) }
    var showCodes by remember { mutableStateOf(false) }
    val mode = readString(prefs, Settings.PREF_TOOLBAR_MODE, Defaults.PREF_TOOLBAR_MODE)
    val aiEnabled = ModuPrefs.module(prefs, ModuModuleKey.AI_ASSISTANT)
    val visible = ModuToolbarCatalog.visibleKeys(aiEnabled)
    val toolbarStates = remember(refresh) {
        mergeToolbarKeys(
            parseToolbarKeys(readString(prefs, Settings.PREF_TOOLBAR_KEYS, Defaults.PREF_TOOLBAR_KEYS)),
            ModuToolbarCatalog.names,
        )
    }
    val pinnedStates = remember(refresh) {
        mergeToolbarKeys(
            parseToolbarKeys(readString(prefs, Settings.PREF_PINNED_TOOLBAR_KEYS, Defaults.PREF_PINNED_TOOLBAR_KEYS)),
            ModuToolbarCatalog.names,
        )
    }
    fun count(states: List<ModuToolbarKeyState>): Int =
        states.count { it.enabled && visible.any { info -> info.name == it.name } }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Modo da barra superior", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                Text(
                    "Escolha o que aparece acima das teclas",
                    fontSize = 12.sp,
                    color = p.textSecondary,
                )
            }
            ModuDivider()
            ModuToolbarModeSelector(mode) { value ->
                prefs.edit { putString(Settings.PREF_TOOLBAR_MODE, value) }
                if (value == "HIDDEN") prefs.edit { putBoolean(Settings.PREF_TOOLBAR_HIDING_GLOBAL, true) }
                applyPrefChange(context, Settings.PREF_TOOLBAR_MODE)
                refresh++
            }
        }

        if (mode == "HIDDEN") {
            ModuCard {
                PrefToggle(
                    Settings.PREF_TOOLBAR_HIDING_GLOBAL,
                    "Ocultar globalmente",
                    Defaults.PREF_TOOLBAR_HIDING_GLOBAL,
                    "Mantém a barra escondida mesmo em apps que a mostrariam",
                    divider = false,
                )
            }
        }

        ModuCard {
            ModuActionRow(
                title = "Escolher e ordenar teclas",
                subtitle = "Ative, desative e reordene com as setas",
                valueText = "${count(toolbarStates)} ativas",
                onClick = { showKeys = true },
            )
            ModuActionRow(
                title = "Teclas fixadas",
                subtitle = "Sempre visíveis quando há sugestões",
                valueText = "${count(pinnedStates)} fixadas",
                onClick = { showPinned = true },
                divider = false,
            )
        }

        ModuAdvancedAccordion(forceAdvanced) {
            ModuCard {
                PrefToggle(
                    Settings.PREF_QUICK_PIN_TOOLBAR_KEYS,
                    "Fixar rapidamente",
                    Defaults.PREF_QUICK_PIN_TOOLBAR_KEYS,
                    "Pressão longa na tecla fixa ou desafixa",
                )
                PrefToggle(Settings.PREF_AUTO_SHOW_TOOLBAR, "Mostrar automaticamente", Defaults.PREF_AUTO_SHOW_TOOLBAR, "Mostra a barra ao digitar")
                PrefToggle(Settings.PREF_AUTO_HIDE_TOOLBAR, "Ocultar automaticamente", Defaults.PREF_AUTO_HIDE_TOOLBAR, "Esconde a barra sem uso")
                PrefToggle(
                    Settings.PREF_VARIABLE_TOOLBAR_DIRECTION,
                    "Direção variável",
                    Defaults.PREF_VARIABLE_TOOLBAR_DIRECTION,
                    "Ajusta o sentido da barra ao idioma",
                )
                PrefToggle(
                    Settings.PREF_SHOW_ONLY_TOOLBAR_WITH_HARDWARE_KEYBOARD,
                    "Apenas com teclado físico",
                    Defaults.PREF_SHOW_ONLY_TOOLBAR_WITH_HARDWARE_KEYBOARD,
                    "Exibe a barra somente com teclado Bluetooth ou USB",
                )
                ModuActionRow(
                    title = "Personalizar códigos das teclas",
                    subtitle = "Código do Android enviado por cada tecla",
                    onClick = { showCodes = true },
                    divider = false,
                )
            }
        }
    }

    if (showKeys) {
        ModuToolbarKeysDialog(
            title = "Teclas da barra",
            subtitle = "Ordem e visibilidade das teclas acima do teclado",
            prefKey = Settings.PREF_TOOLBAR_KEYS,
            defaultValue = Defaults.PREF_TOOLBAR_KEYS,
            aiEnabled = aiEnabled,
            onDismiss = { showKeys = false; refresh++ },
            onNotify = { msg -> onNotify(msg); refresh++ },
        )
    }
    if (showPinned) {
        ModuToolbarKeysDialog(
            title = "Teclas fixadas",
            subtitle = "Aparecem sempre junto das sugestões",
            prefKey = Settings.PREF_PINNED_TOOLBAR_KEYS,
            defaultValue = Defaults.PREF_PINNED_TOOLBAR_KEYS,
            aiEnabled = aiEnabled,
            onDismiss = { showPinned = false; refresh++ },
            onNotify = { msg -> onNotify(msg); refresh++ },
        )
    }
    if (showCodes) {
        ModuToolbarCodesDialog(
            aiEnabled = aiEnabled,
            onDismiss = { showCodes = false; refresh++ },
            onNotify = { msg -> onNotify(msg); refresh++ },
        )
    }
}

// 7 — Dicionários & Backup
@Composable
private fun DictionariesCategory(navigate: (String) -> Unit, onNotify: (String) -> Unit, forceAdvanced: Boolean) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    val scope = rememberCoroutineScope()
    var showExport by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var showPersonal by remember { mutableStateOf(false) }
    var showDictManager by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val zipStamp = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) }
    val zipExport = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) { exportHeliboardZip(context, uri) }
            onNotify(if (ok) "Backup .zip criado" else "Não foi possível criar o .zip")
        }
    }
    val zipImport = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val error = withContext(Dispatchers.IO) { importHeliboardZip(context, uri) }
            onNotify(if (error == null) "Backup .zip do HeliBoard restaurado" else "Falha ao restaurar: $error")
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuCard {
            Column(Modifier.padding(16.dp)) {
                Text("Backup .modubackup", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                Text(
                    "Último backup: " + readString(prefs, ModuPrefs.LAST_BACKUP, "nenhum"),
                    fontSize = 12.sp,
                    color = p.textSecondary,
                )
                Spacer(Modifier.size(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModuPillButton("Exportar", { showExport = true }, icon = ModuGlyph.BOOK)
                    ModuPillButton("Restaurar", { showImport = true }, variant = "secondary", icon = ModuGlyph.RESET)
                }
                Text(
                    "Inclui preferências, temas salvos e dicionário pessoal. Chaves secretas (API key da IA) não são incluídas por segurança.",
                    fontSize = 11.5.sp,
                    color = p.textSecondary,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
        CategoryCard {
            ModuActionRow("Dicionário pessoal", "Listar palavras por idioma, adicionar e excluir", onClick = { showPersonal = true })
            ModuActionRow("Gerenciador de dicionários .dict", "Disponíveis, adicionar, principal e adicionais", onClick = { showDictManager = true }, divider = false)
        }
        ModuAdvancedAccordion(forceAdvanced) {
            PrefToggle(Settings.PREF_KEY_USE_PERSONALIZED_DICTS, "Usar dicionários personalizados", Defaults.PREF_KEY_USE_PERSONALIZED_DICTS, "Aprender palavras do seu uso")
            PrefToggle(Settings.PREF_ADD_TO_PERSONAL_DICTIONARY, "Adicionar palavras automaticamente", Defaults.PREF_ADD_TO_PERSONAL_DICTIONARY)
            PrefSelect(
                ModuPrefs.PERSONAL_DICT_WEIGHT,
                "Peso das palavras pessoais",
                "250",
                // ModuSelectRow usa (rótulo, valor): o valor gravado é o peso numérico.
                listOf("Padrão (250)" to "250", "Baixo (100)" to "100", "Alto (400)" to "400"),
                subtitle = "Frequência aplicada ao adicionar palavras",
            )
            ModuActionRow("Limpar palavras aprendidas", "Remove as palavras do dicionário pessoal", onClick = { confirmClear = true })
            ModuActionRow("Backup .zip do HeliBoard", "Compatível com o backup do HeliBoard", onClick = {
                zipExport.launch("ModuBoard_HeliBoard_$zipStamp.zip")
            })
            ModuActionRow("Restaurar .zip do HeliBoard", "Preferências, dicionários, layouts e fontes", onClick = {
                zipImport.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
            }, divider = false)
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Limpar palavras aprendidas?") },
            text = { Text("Todas as palavras do dicionário pessoal serão removidas. Temas e preferências não são afetados.") },
            confirmButton = {
                TextButton(onClick = {
                    runCatching { context.contentResolver.delete(android.provider.UserDictionary.Words.CONTENT_URI, null, null) }
                    confirmClear = false
                    onNotify("Palavras aprendidas removidas")
                }) { Text("Limpar") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancelar") } },
        )
    }
    if (showExport) {
        ModuBackupExportDialog(
            onDismiss = { showExport = false },
            onExported = { name ->
                prefs.edit { putString(ModuPrefs.LAST_BACKUP, name) }
                onNotify("Backup criado: $name")
            },
        )
    }
    if (showImport) {
        ModuBackupImportDialog(onDismiss = { showImport = false }, onNotify = onNotify)
    }
    if (showPersonal) {
        ModuPersonalDictionaryDialog(onDismiss = { showPersonal = false }, onNotify = onNotify)
    }
    if (showDictManager) {
        ModuDictionaryManagerDialog(onDismiss = { showDictManager = false }, onNotify = onNotify)
    }
}

// 8 — Sistema & Sobre
@Composable
private fun SystemCategory(navigate: (String) -> Unit, onOpenOnboarding: () -> Unit, onNotify: (String) -> Unit, forceAdvanced: Boolean) {
    val context = LocalContext.current
    val p = moduPalette()
    var showLicense by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val logStamp = remember { java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", java.util.Locale.US).format(java.util.Date()) }
    val logLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            val text = runCatching {
                val logcat = runCatching {
                    Runtime.getRuntime().exec("logcat -d -b all *:W").inputStream.bufferedReader().use { it.readText() }
                }.getOrDefault("")
                val internal = runCatching { helium314.keyboard.latin.utils.Log.getLog().joinToString("\n") }.getOrDefault("")
                buildString {
                    append("ModuBoard ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n")
                    append("Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\n\n")
                    if (internal.isNotBlank()) append(internal).append("\n\n")
                    if (logcat.isNotBlank()) append(logcat) else append("(logcat indisponível nesta versão do Android)\n")
                }
            }.getOrDefault("")
            val ok = text.isNotBlank() && runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            }.isSuccess
            withContext(Dispatchers.Main) {
                onNotify(if (ok) "Log salvo" else "Não foi possível salvar o log")
            }
        }
    }
    val dynamicExport = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) { exportDynamicDictionaries(context, uri) }
            onNotify(if (ok) "Dicionários dinâmicos exportados" else "Não foi possível exportar os dicionários")
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuCard {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                ModuLogo(46.dp)
                Spacer(Modifier.size(13.dp))
                Column(Modifier.weight(1f)) {
                    Text("ModuBoard", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.text)
                    Text("Versão ${BuildConfig.VERSION_NAME} · ${BuildConfig.VERSION_CODE}", fontSize = 12.5.sp, color = p.textSecondary)
                    Text("Teclado modular sobre o HeliBoard", fontSize = 12.sp, color = p.textSecondary)
                }
            }
        }
        CategoryCard {
            ModuActionRow("Licenças Open-Source", "GPL-3.0 · Apache-2.0 · CC-BY-SA-4.0", onClick = { showLicense = true })
            ModuActionRow("Créditos ao HeliBoard", "github.com/HeliBorg/HeliBoard", onClick = {
                openUrl(context, "https://github.com/HeliBorg/HeliBoard", onNotify)
            })
            ModuActionRow("ModuBoard no GitHub", "github.com/RbtSwift/ModuBoard", onClick = {
                openUrl(context, "https://github.com/RbtSwift/ModuBoard", onNotify)
            })
            ModuActionRow("Salvar log", "Exportar o log do teclado para um arquivo", onClick = {
                logLauncher.launch("ModuBoard_log_$logStamp.txt")
            }, divider = false)
        }
        ModuAdvancedAccordion(forceAdvanced) {
            PrefToggle(Settings.PREF_SHOW_SETUP_WIZARD_ICON, "Ícone do assistente de configuração", true, "Atalho na tela inicial para reabrir o assistente")
            ModuActionRow("Abrir Onboarding novamente", "Boas-vindas e ativação em 3 passos", onClick = onOpenOnboarding)
            PrefToggle(DebugSettings.PREF_DEBUG_MODE, "Modo depuração", Defaults.PREF_DEBUG_MODE, "Mostra detalhes internos do teclado")
            PrefToggle(DebugSettings.PREF_SHOW_SUGGESTION_INFOS, "Informações das sugestões", Defaults.PREF_SHOW_SUGGESTION_INFOS)
            PrefToggle(DebugSettings.PREF_FORCE_NON_DISTINCT_MULTITOUCH, "Multitoque não distinto", Defaults.PREF_FORCE_NON_DISTINCT_MULTITOUCH)
            PrefToggle(DebugSettings.PREF_SLIDING_KEY_INPUT_PREVIEW, "Prévia de deslize", Defaults.PREF_SLIDING_KEY_INPUT_PREVIEW)
            ModuActionRow("Exportar dicionários dinâmicos", "Salva os dicionários aprendidos em .zip", onClick = {
                dynamicExport.launch("ModuBoard_dicts_$logStamp.zip")
            }, divider = false)
        }
    }
    if (showLicense) {
        ModuLicensesDialog(onDismiss = { showLicense = false })
    }
}

private fun openUrl(context: android.content.Context, url: String, onNotify: (String) -> Unit) {
    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    val opened = runCatching { context.startActivity(intent) }.isSuccess
    if (!opened) onNotify("Nenhum navegador disponível para abrir o link")
}

private data class ModuLicenseSection(val title: String, val asset: String)

private val moduLicenseSections = listOf(
    ModuLicenseSection("GPL-3.0", "GPL-3.0.txt"),
    ModuLicenseSection("Apache-2.0", "Apache-2.0.txt"),
    ModuLicenseSection("CC-BY-SA-4.0", "CC-BY-SA-4.0.txt"),
)

private val moduLicenseSubtitles = mapOf(
    "GPL-3.0" to "ModuBoard e HeliBoard",
    "Apache-2.0" to "Componentes do Android/AOSP",
    "CC-BY-SA-4.0" to "Recursos e textos",
)

@Composable
private fun ModuLicensesDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val p = moduPalette()
    var sections by remember { mutableStateOf<List<Pair<ModuLicenseSection, String>>?>(null) }
    var selected by remember { mutableStateOf(moduLicenseSections.first().title) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        sections = withContext(Dispatchers.IO) {
            moduLicenseSections.map { section ->
                val text = runCatching {
                    context.assets.open("licenses/${section.asset}").bufferedReader().use { it.readText() }
                }.getOrDefault("Texto da licença indisponível neste build.")
                section to text
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Licenças Open-Source") },
        text = {
            Column(Modifier.heightIn(max = 460.dp)) {
                val loaded = sections
                if (loaded == null) {
                    Text("Carregando…", color = p.textSecondary)
                } else {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        moduLicenseSections.forEach { section ->
                            ModuPillButton(
                                section.title,
                                { selected = section.title },
                                variant = if (selected == section.title) "primary" else "secondary",
                            )
                        }
                    }
                    Text(
                        moduLicenseSubtitles[selected].orEmpty(),
                        fontSize = 12.sp,
                        color = p.textSecondary,
                    )
                    val text = loaded.firstOrNull { it.first.title == selected }?.second.orEmpty()
                    androidx.compose.foundation.layout.Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 330.dp)
                            .padding(top = 6.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Text(text, fontSize = 10.5.sp, color = p.textSecondary)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
}

// ---------------------------------------------------------------------------------------------
// Dicionário pessoal (Compose, sem tela legada)
// ---------------------------------------------------------------------------------------------
@Composable
fun ModuPersonalDictionaryDialog(onDismiss: () -> Unit, onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var refresh by remember { mutableIntStateOf(0) }
    val words = remember(refresh) { readPersonalDictionaryWords(context) }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ModuPersonalWord?>(null) }
    var deleting by remember { mutableStateOf<ModuPersonalWord?>(null) }
    var query by remember { mutableStateOf("") }
    var localeFilter by remember { mutableStateOf<String?>(null) }
    val locales = remember(words) { words.mapNotNull { it.locale?.takeIf(String::isNotBlank) }.distinct().sorted() }
    val filtered = words.filter { word ->
        (localeFilter == null || word.locale == localeFilter) &&
            (query.isBlank() || word.word.contains(query, ignoreCase = true) ||
                (word.shortcut?.contains(query, ignoreCase = true) == true))
    }
    val defaultWeight = (prefs.getString(ModuPrefs.PERSONAL_DICT_WEIGHT, "250") ?: "250").toIntOrNull() ?: 250
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
        title = { Text("Dicionário pessoal") },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Buscar palavra") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ModuPillButton("Todos", { localeFilter = null }, variant = if (localeFilter == null) "primary" else "secondary")
                    locales.forEach { locale ->
                        ModuPillButton(locale, { localeFilter = locale }, variant = if (localeFilter == locale) "primary" else "secondary")
                    }
                }
                if (filtered.isEmpty()) {
                    Text(
                        if (words.isEmpty()) "Nenhuma palavra adicionada ainda." else "Nenhuma palavra para este filtro.",
                        color = p.textSecondary,
                    )
                } else {
                    filtered.forEach { word ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { editing = word }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(word.word, color = p.text)
                                Text(
                                    listOfNotNull(
                                        word.shortcut?.takeIf { it.isNotBlank() }?.let { "atalho: $it" },
                                        word.locale,
                                    ).joinToString(" · "),
                                    fontSize = 11.sp,
                                    color = p.textSecondary,
                                )
                            }
                            IconButton(onClick = { deleting = word }) {
                                ModuIcon(ModuGlyph.TRASH, size = 16.dp, color = p.danger)
                            }
                        }
                        HorizontalDivider()
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
                    ModuIcon(ModuGlyph.PLUS, size = 16.dp, color = p.accentText)
                    Spacer(Modifier.width(6.dp))
                    Text("Adicionar palavra")
                }
            }
        },
    )
    if (showAdd) {
        ModuPersonalWordEditorDialog(
            initial = null,
            defaultLocale = localeFilter.orEmpty(),
            onDismiss = { showAdd = false },
            onSave = { word, shortcut, locale ->
                runCatching {
                    android.provider.UserDictionary.Words.addWord(
                        context, word, defaultWeight, shortcut,
                        if (locale.isBlank()) null else java.util.Locale.forLanguageTag(locale),
                    )
                }
                showAdd = false
                refresh++
                onNotify("Palavra adicionada")
            },
        )
    }
    editing?.let { current ->
        ModuPersonalWordEditorDialog(
            initial = current,
            defaultLocale = current.locale.orEmpty(),
            onDismiss = { editing = null },
            onSave = { word, shortcut, locale ->
                runCatching {
                    if (current.id >= 0) {
                        val values = android.content.ContentValues().apply {
                            put(android.provider.UserDictionary.Words.WORD, word)
                            put(android.provider.UserDictionary.Words.SHORTCUT, shortcut)
                            put(android.provider.UserDictionary.Words.LOCALE, locale.ifBlank { null })
                        }
                        val updated = context.contentResolver.update(
                            android.provider.UserDictionary.Words.CONTENT_URI,
                            values,
                            "${android.provider.UserDictionary.Words._ID}=?",
                            arrayOf(current.id.toString()),
                        )
                        if (updated <= 0) {
                            android.provider.UserDictionary.Words.addWord(
                                context, word, current.frequency, shortcut,
                                if (locale.isBlank()) null else java.util.Locale.forLanguageTag(locale),
                            )
                        }
                    } else {
                        context.contentResolver.delete(
                            android.provider.UserDictionary.Words.CONTENT_URI,
                            "${android.provider.UserDictionary.Words.WORD}=?",
                            arrayOf(current.word),
                        )
                        android.provider.UserDictionary.Words.addWord(
                            context, word, current.frequency, shortcut,
                            if (locale.isBlank()) null else java.util.Locale.forLanguageTag(locale),
                        )
                    }
                }
                editing = null
                refresh++
                onNotify("Palavra atualizada")
            },
        )
    }
    deleting?.let { current ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Excluir palavra?") },
            text = { Text("Remover “${current.word}” do dicionário pessoal?") },
            confirmButton = {
                TextButton(onClick = {
                    runCatching {
                        if (current.id >= 0) {
                            context.contentResolver.delete(
                                android.provider.UserDictionary.Words.CONTENT_URI,
                                "${android.provider.UserDictionary.Words._ID}=?",
                                arrayOf(current.id.toString()),
                            )
                        } else {
                            context.contentResolver.delete(
                                android.provider.UserDictionary.Words.CONTENT_URI,
                                "${android.provider.UserDictionary.Words.WORD}=?",
                                arrayOf(current.word),
                            )
                        }
                    }
                    deleting = null
                    refresh++
                    onNotify("Palavra removida")
                }) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun ModuPersonalWordEditorDialog(
    initial: ModuPersonalWord?,
    defaultLocale: String = "",
    onDismiss: () -> Unit,
    onSave: (String, String?, String) -> Unit,
) {
    var word by remember { mutableStateOf(initial?.word.orEmpty()) }
    var shortcut by remember { mutableStateOf(initial?.shortcut.orEmpty()) }
    var locale by remember { mutableStateOf(initial?.locale ?: defaultLocale) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Adicionar palavra" else "Editar palavra") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = word, onValueChange = { word = it }, label = { Text("Palavra") }, singleLine = true)
                OutlinedTextField(value = shortcut, onValueChange = { shortcut = it }, label = { Text("Atalho (opcional)") }, singleLine = true)
                OutlinedTextField(value = locale, onValueChange = { locale = it }, label = { Text("Idioma (ex.: pt-BR)") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (word.isNotBlank()) onSave(word.trim(), shortcut.trim().ifBlank { null }, locale.trim()) },
                enabled = word.isNotBlank(),
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

// ---------------------------------------------------------------------------------------------
// Gerenciador de dicionários .dict (Compose, sem tela legada)
// ---------------------------------------------------------------------------------------------
private fun dictionaryTypeLabel(file: java.io.File): String =
    when (file.name.substringBefore(".").lowercase()) {
        "main" -> "Principal"
        "emoji" -> "Adicionais (Emojis)"
        else -> file.name.substringBefore(".").replaceFirstChar { it.uppercase() }
    }

private fun dictionaryOrigin(context: Context, localeDir: java.io.File, file: java.io.File): String {
    val type = file.name.substringBefore(".").lowercase()
    val assets = runCatching { DictionaryInfoUtils.getAssetsDictionaryList(context)?.toList() }.getOrNull().orEmpty()
    return if (assets.any { it.equals("${type}_${localeDir.name}.dict", ignoreCase = true) }) "Embutido" else "Instalado"
}

private fun formatDictionarySize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    else -> "${bytes / 1024} KB"
}

@Composable
fun ModuDictionaryManagerDialog(onDismiss: () -> Unit, onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val p = moduPalette()
    var refresh by remember { mutableIntStateOf(0) }
    val dirs = remember(refresh) { DictionaryInfoUtils.getCacheDirectories(context) }
    var pendingUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var pendingLocale by remember { mutableStateOf(helium314.keyboard.settings.moduboard.onboardingLanguage(context)) }
    var showLocaleDialog by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf<Pair<java.io.File, java.io.File>?>(null) }
    var confirmRemove by remember { mutableStateOf<Pair<java.io.File, java.io.File>?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pendingUri = uri
            showLocaleDialog = true
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
        title = { Text("Gerenciador de dicionários .dict") },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                if (dirs.isEmpty()) {
                    Text("Nenhum dicionário instalado.", color = p.textSecondary)
                } else {
                    dirs.sortedBy { it.name }.forEach { dir ->
                        Text(
                            dir.name,
                            fontWeight = FontWeight.SemiBold,
                            color = p.text,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                        dir.listFiles()?.sortedWith(compareBy({ if (it.name.startsWith("main")) 0 else 1 }, { it.name }))?.forEach { file ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { details = dir to file }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${dictionaryTypeLabel(file)} · ${file.name}", color = p.text)
                                    Text(
                                        "${dictionaryOrigin(context, dir, file)} · ${formatDictionarySize(file.length())}",
                                        fontSize = 11.sp,
                                        color = p.textSecondary,
                                    )
                                }
                                Text("Detalhes", fontSize = 12.sp, color = p.accentText)
                            }
                            HorizontalDivider()
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = { launcher.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                    ModuIcon(ModuGlyph.PLUS, size = 16.dp, color = p.accentText)
                    Spacer(Modifier.width(6.dp))
                    Text("Adicionar dicionário")
                }
            }
        },
    )
    details?.let { (dir, file) ->
        AlertDialog(
            onDismissRequest = { details = null },
            title = { Text("Detalhes do dicionário") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Arquivo: ${file.name}", color = p.text)
                    Text("Idioma: ${dir.name}", color = p.text)
                    Text("Tipo: ${dictionaryTypeLabel(file)}", color = p.text)
                    Text("Origem: ${dictionaryOrigin(context, dir, file)}", color = p.textSecondary)
                    Text("Tamanho: ${formatDictionarySize(file.length())}", color = p.textSecondary)
                }
            },
            confirmButton = {
                TextButton(onClick = { confirmRemove = dir to file }) { Text("Remover", color = p.danger) }
            },
            dismissButton = { TextButton(onClick = { details = null }) { Text("Fechar") } },
        )
    }
    confirmRemove?.let { (dir, file) ->
        AlertDialog(
            onDismissRequest = { confirmRemove = null },
            title = { Text("Remover dicionário?") },
            text = { Text("“${file.name}” será apagado do teclado. Você pode adicionar novamente depois.") },
            confirmButton = {
                TextButton(onClick = {
                    // marca a remoção para o motor não reextrair o embutido na próxima abertura
                    val type = file.name.substringBefore(".")
                    val locale = java.util.Locale.forLanguageTag(dir.name)
                    DictionaryInfoUtils.markBundledDictionaryRemoved(context, locale, type)
                    val removed = runCatching { file.delete() }.getOrDefault(false)
                    confirmRemove = null
                    details = null
                    refresh++
                    onNotify(if (removed) "Dicionário removido" else "Não foi possível remover o dicionário")
                }) { Text("Remover") }
            },
            dismissButton = { TextButton(onClick = { confirmRemove = null }) { Text("Cancelar") } },
        )
    }
    if (showLocaleDialog) {
        AlertDialog(
            onDismissRequest = { showLocaleDialog = false },
            title = { Text("Idioma do dicionário") },
            text = {
                OutlinedTextField(
                    value = pendingLocale,
                    onValueChange = { pendingLocale = it },
                    label = { Text("Locale (ex.: pt-BR)") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val uri = pendingUri
                    var added = false
                    if (uri != null) {
                        added = runCatching {
                            val locale = java.util.Locale.forLanguageTag(pendingLocale.ifBlank { "pt-BR" })
                            val dir = DictionaryInfoUtils.getCacheDirectoryForLocale(locale, context) ?: return@runCatching false
                            val temp = java.io.File.createTempFile("modu_dict", ".dict", context.cacheDir)
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                temp.outputStream().use { out -> input.copyTo(out) }
                            }
                            val valid = DictionaryInfoUtils.getDictionaryFileHeaderOrNull(temp) != null
                            if (!valid) {
                                temp.delete()
                                return@runCatching false
                            }
                            val picked = (uri.lastPathSegment ?: "main.dict").substringAfterLast('/')
                            val type = when {
                                picked.startsWith("emoji", ignoreCase = true) -> "emoji"
                                else -> "main"
                            }
                            val target = java.io.File(dir, "$type.dict")
                            val copied = runCatching {
                                temp.inputStream().use { input -> target.outputStream().use { out -> input.copyTo(out) } }
                                true
                            }.getOrDefault(false)
                            temp.delete()
                            copied
                        }.getOrDefault(false)
                    }
                    if (added) {
                        val type = if ((pendingUri?.lastPathSegment ?: "").contains("emoji", ignoreCase = true)) "emoji" else "main"
                        DictionaryInfoUtils.clearBundledDictionaryRemoval(
                            context, java.util.Locale.forLanguageTag(pendingLocale.ifBlank { "pt-BR" }), type,
                        )
                    }
                    pendingUri = null
                    showLocaleDialog = false
                    refresh++
                    onNotify(if (added) "Dicionário adicionado" else "Arquivo .dict inválido")
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showLocaleDialog = false }) { Text("Cancelar") } },
        )
    }
}

