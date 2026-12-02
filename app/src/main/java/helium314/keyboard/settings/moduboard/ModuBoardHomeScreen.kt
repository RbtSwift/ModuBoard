// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import android.content.Intent
import android.provider.Settings as AndroidSettings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import helium314.keyboard.latin.R
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.utils.SubtypeLocaleUtils.displayName
import helium314.keyboard.latin.utils.SubtypeLocaleUtils.getMainLayoutDisplayName
import helium314.keyboard.latin.utils.mainLayoutName
import helium314.keyboard.latin.utils.SubtypeSettings
import helium314.keyboard.latin.utils.UncachedInputMethodManagerUtils
import helium314.keyboard.latin.utils.getActivity
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.SettingsActivity
import kotlinx.coroutines.delay

/** Resumo dos idiomas habilitados, no formato "Português (Brasil) - QWERTY". */
fun enabledLanguagesSummary(): String {
    val subtypes = SubtypeSettings.getEnabledSubtypes(true)
    if (subtypes.isEmpty()) return "Nenhum idioma ativado"
    val primary = subtypes.first()
    val layout = primary.mainLayoutName()?.let { getMainLayoutDisplayName(it) }
    val name = primary.displayName()
    val base = if (layout != null) "$name - $layout" else name
    return if (subtypes.size > 1) "$base (+${subtypes.size - 1})" else base
}

fun primaryLanguageLabel(): String {
    val primary = SubtypeSettings.getEnabledSubtypes(true).firstOrNull() ?: return "Português (Brasil) - QWERTY"
    val layout = primary.mainLayoutName()?.let { getMainLayoutDisplayName(it) }
    return if (layout != null) "${primary.displayName()} - $layout" else primary.displayName()
}

/** Escreve o tema do app e mantém o teclado sincronizado (Sistema = segue o sistema). */
fun setModuThemeMode(context: Context, mode: String) {
    context.prefs().edit {
        putString(ModuPrefKeys.THEME_MODE, mode)
        putBoolean(Settings.PREF_THEME_DAY_NIGHT, mode == ModuPrefKeys.THEME_SYSTEM)
    }
    KeyboardSwitcher.getInstance().setThemeNeedsReload()
    (context.getActivity() as? SettingsActivity)?.recreate()
}

@Composable
fun ModuBoardHomeScreen(
    onOpenCategory: (ModuCategory) -> Unit,
    onOpenFullSettings: () -> Unit,
) {
    val ctx = LocalContext.current
    val c = moduColors()
    val imm = remember { ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager }

    val themeMode = rememberStringPref(ModuPrefKeys.THEME_MODE, ModuPrefKeys.THEME_SYSTEM)
    val heightKey = Settings.PREF_KEYBOARD_HEIGHT_SCALE_PREFIX + "_false_false"
    val height = rememberFloatPref(heightKey, 1f)
    val vibrate = rememberBoolPref(Settings.PREF_VIBRATE_ON, Defaults.PREF_VIBRATE_ON)
    val vibrationDuration = rememberIntPref(Settings.PREF_VIBRATION_DURATION_SETTINGS, 18)

    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var testOpen by rememberSaveable { mutableStateOf(false) }
    var refreshTick by remember { mutableStateOf(0) }

    val imeEnabled = remember(refreshTick) { UncachedInputMethodManagerUtils.isThisImeEnabled(ctx, imm) }
    val imeCurrent = remember(refreshTick) { UncachedInputMethodManagerUtils.isThisImeCurrent(ctx, imm) }
    val enabledSubtypes = SubtypeSettings.getEnabledSubtypes(true)
    val modulesActive = remember(refreshTick) { activeModuleCount(ctx) }

    val results = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) emptyList() else ModuCategory.entries.filter { cat ->
            cat.title.lowercase().contains(q) || cat.subtitle.lowercase().contains(q) ||
                cat.group.lowercase().contains(q) || cat.keywords.any { it.contains(q) }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
    ) {
        /* Cabeçalho */
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                // PNG raster: painterResource não aceita o XML do adaptive icon
                painter = painterResource(R.drawable.ic_moduboard_icon),
                contentDescription = null,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Text(
                text = "ModuBoard",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = c.text,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (searchOpen) c.accentSoft else c.card)
                    .border(1.dp, if (searchOpen) c.accent else c.border, CircleShape)
                    .clickable {
                        searchOpen = !searchOpen
                        if (!searchOpen) query = ""
                    },
                contentAlignment = Alignment.Center,
            ) {
                ModuGlyphIcon(
                    if (searchOpen) ModuGlyph.CLOSE else ModuGlyph.SEARCH,
                    if (searchOpen) c.accentText else c.text,
                    Modifier.size(19.dp),
                    2.dp,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (searchOpen) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar configurações (ex: autocorreção, altura, vibração)", fontSize = 13.sp) },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(fontSize = 13.5.sp, color = c.text),
                    shape = RoundedCornerShape(percent = 50),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.accent,
                        unfocusedBorderColor = c.border,
                        focusedContainerColor = c.card,
                        unfocusedContainerColor = c.card,
                        cursorColor = c.accent,
                    ),
                )
            }

            when {
                searchOpen && query.trim().isNotEmpty() -> {
                    if (results.isEmpty()) {
                        ModuGroup {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                ModuGlyphIcon(ModuGlyph.SEARCH, c.subtle, Modifier.size(28.dp))
                                Text(
                                    "Nenhuma configuração encontrada",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.text,
                                    modifier = Modifier.padding(top = 10.dp),
                                )
                                Text(
                                    "Tente buscar por idiomas, tema, vibração, emojis ou backup.",
                                    fontSize = 12.5.sp,
                                    color = c.subtle,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    } else {
                        ModuGroup(title = "Resultados para \"${query.trim()}\" (${results.size})") {
                            results.forEachIndexed { index, cat ->
                                ModuActionRow(
                                    title = cat.title,
                                    subtitle = "${cat.group} · ${cat.subtitle}",
                                    onClick = {
                                        searchOpen = false
                                        query = ""
                                        onOpenCategory(cat)
                                    },
                                    leading = { ModuCategoryIcon(cat) },
                                    showDivider = index < results.size - 1,
                                )
                            }
                        }
                    }
                }
                else -> {
                    HeroCard(
                        imeEnabled = imeEnabled,
                        imeCurrent = imeCurrent,
                        themeMode = themeMode,
                        heightPercent = (height.value * 100).toInt(),
                        vibrate = vibrate.value,
                        vibrationMs = if (vibrationDuration.value > 0) vibrationDuration.value else 18,
                        onTest = { testOpen = true },
                        onTheme = { setModuThemeMode(ctx, it) },
                        onOpenImeSettings = {
                            runCatching {
                                ctx.startActivity(Intent(AndroidSettings.ACTION_INPUT_METHOD_SETTINGS))
                            }
                        },
                        onPickIme = { runCatching { imm.showInputMethodPicker() } },
                    )

                    ModuGroup(title = "Escrita e Idiomas") {
                        ModuActionRow(
                            title = "Idiomas & Layouts",
                            subtitle = enabledLanguagesSummary(),
                            onClick = { onOpenCategory(ModuCategory.LANGUAGES) },
                            leading = { ModuCategoryIcon(ModuCategory.LANGUAGES) },
                        )
                        ModuActionRow(
                            title = "Correção de texto",
                            subtitle = "Autocorreção, sugestões e capitalização",
                            onClick = { onOpenCategory(ModuCategory.CORRECTION) },
                            leading = { ModuCategoryIcon(ModuCategory.CORRECTION) },
                        )
                        ModuActionRow(
                            title = "Dicionários",
                            subtitle = "Dicionário pessoal e aprendizado",
                            onClick = { onOpenCategory(ModuCategory.DICTIONARIES) },
                            leading = { ModuCategoryIcon(ModuCategory.DICTIONARIES) },
                            showDivider = false,
                        )
                    }

                    ModuGroup(title = "Visual e Layout do Teclado") {
                        ModuActionRow(
                            title = "Aparência",
                            subtitle = "Temas do teclado, bordas e altura",
                            onClick = { onOpenCategory(ModuCategory.APPEARANCE) },
                            leading = { ModuCategoryIcon(ModuCategory.APPEARANCE) },
                        )
                        ModuActionRow(
                            title = "Barra de Ferramentas",
                            subtitle = "Atalhos rápidos acima das teclas",
                            onClick = { onOpenCategory(ModuCategory.TOOLBAR) },
                            leading = { ModuCategoryIcon(ModuCategory.TOOLBAR) },
                        )
                        ModuActionRow(
                            title = "Layouts secundários",
                            subtitle = "Linha numérica, teclas extras e emojis",
                            onClick = { onOpenCategory(ModuCategory.SECONDARY) },
                            leading = { ModuCategoryIcon(ModuCategory.SECONDARY) },
                        )
                        ModuActionRow(
                            title = "Módulos",
                            subtitle = "$modulesActive de ${MODU_MODULES.size} módulos ativos",
                            onClick = { onOpenCategory(ModuCategory.MODULES) },
                            leading = { ModuCategoryIcon(ModuCategory.MODULES) },
                            showDivider = false,
                        )
                    }

                    ModuGroup(title = "Preferências e Sistema") {
                        ModuActionRow(
                            title = "Preferências",
                            subtitle = "Som, vibração e gestos de deslizar",
                            onClick = { onOpenCategory(ModuCategory.PREFERENCES) },
                            leading = { ModuCategoryIcon(ModuCategory.PREFERENCES) },
                        )
                        ModuActionRow(
                            title = "Avançado",
                            subtitle = "Backup, depuração e comportamento",
                            onClick = { onOpenCategory(ModuCategory.ADVANCED) },
                            leading = { ModuCategoryIcon(ModuCategory.ADVANCED) },
                        )
                        ModuActionRow(
                            title = "Sobre",
                            subtitle = "Versão, licença open-source e créditos",
                            onClick = { onOpenCategory(ModuCategory.ABOUT) },
                            leading = { ModuCategoryIcon(ModuCategory.ABOUT) },
                            showDivider = false,
                        )
                    }

                    ModuActionRow(
                        title = "Todas as configurações do HeliBoard",
                        subtitle = "Telas originais: gestos, dicionários, layouts, depuração",
                        onClick = onOpenFullSettings,
                        leading = { ModuColoredDot(Color(0xFF64748B), glyph = ModuGlyph.SLIDERS) },
                        showDivider = false,
                    )
                }
            }
        }
    }

    if (testOpen) {
        ModuTestSheet(
            onDismiss = { testOpen = false },
            onOpenAppearance = {
                testOpen = false
                onOpenCategory(ModuCategory.APPEARANCE)
            },
            languages = enabledSubtypes.size,
        )
    }
    // revalida status do IME quando a tela volta a compor
    LaunchedEffect(Unit) { refreshTick++ }
}

@Composable
private fun HeroCard(
    imeEnabled: Boolean,
    imeCurrent: Boolean,
    themeMode: String,
    heightPercent: Int,
    vibrate: Boolean,
    vibrationMs: Int,
    onTest: () -> Unit,
    onTheme: (String) -> Unit,
    onOpenImeSettings: () -> Unit,
    onPickIme: () -> Unit,
) {
    val c = moduColors()
    val active = imeEnabled && imeCurrent
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = c.card,
        border = BorderStroke(1.dp, c.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("ModuBoard", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = c.text)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(if (active) c.successBg else c.accentSoft)
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            ModuGlyphIcon(
                                if (active) ModuGlyph.CHECK else ModuGlyph.INFO,
                                if (active) c.successText else c.accentText,
                                Modifier.size(12.dp),
                                2.2.dp,
                            )
                            Text(
                                if (active) "Ativo no Sistema" else if (imeEnabled) "Escolha o ModuBoard" else "Não ativado",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) c.successText else c.accentText,
                            )
                        }
                    }
                    Text(
                        text = primaryLanguageLabel(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.accentText,
                        modifier = Modifier.padding(top = 6.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Layout padrão ativo · Operação local com privacidade",
                        fontSize = 12.5.sp,
                        color = c.subtle,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ModuPillButton("Testar Teclado", onClick = onTest, glyph = ModuGlyph.KEYBOARD)
                if (!imeEnabled) {
                    ModuPillButton("Ativar no sistema", onClick = onOpenImeSettings, filled = false)
                } else if (!imeCurrent) {
                    ModuPillButton("Escolher teclado", onClick = onPickIme, filled = false)
                }
            }

            Box(
                Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(c.divider)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Altura $heightPercent% · " +
                        (if (vibrate) "Vibração ${vibrationMs}ms" else "Sem vibração") +
                        " · Tema " + when (themeMode) {
                            ModuPrefKeys.THEME_LIGHT -> "Claro"
                            ModuPrefKeys.THEME_DARK -> "Escuro"
                            else -> "Sistema"
                        },
                    fontSize = 11.5.sp,
                    color = c.subtle,
                    modifier = Modifier.weight(1f, fill = false),
                )
                ModuSegmentedTheme(themeMode, onTheme)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModuTestSheet(
    onDismiss: () -> Unit,
    onOpenAppearance: () -> Unit,
    languages: Int,
) {
    val c = moduColors()
    val ctx = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var text by rememberSaveable { mutableStateOf("Olá! Testando o ModuBoard ") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.background,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Testar Teclado", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.text)
                    Text(
                        "$languages idioma(s) ativo(s) · o teclado real aparece abaixo",
                        fontSize = 12.sp,
                        color = c.subtle,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(c.press)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    ModuGlyphIcon(ModuGlyph.CLOSE, c.text, Modifier.size(16.dp), 2.dp)
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                minLines = 2,
                placeholder = { Text("Toque nas teclas do ModuBoard para testar...", fontSize = 15.sp) },
                textStyle = LocalTextStyle.current.copy(fontSize = 15.sp, color = c.text),
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                keyboardActions = KeyboardActions(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.accent,
                    unfocusedBorderColor = c.border,
                    focusedContainerColor = if (c.isDark) Color(0xFF1E1E1E) else Color.White,
                    unfocusedContainerColor = if (c.isDark) Color(0xFF1E1E1E) else Color.White,
                    cursorColor = c.accent,
                ),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "Dica: deslize sobre as letras ou segure vogais para acentos",
                    fontSize = 11.5.sp,
                    color = c.subtle,
                    modifier = Modifier.weight(1f),
                )
                ModuPillButton("Aparência", onClick = onOpenAppearance, filled = false)
            }

            ModuNote("O teclado exibido é o ModuBoard real do sistema; alterações feitas nas telas anteriores valem na hora.")
        }
    }

    LaunchedEffect(Unit) {
        delay(260)
        focusRequester.requestFocus()
        keyboard?.show()
    }
}

/** Atalho para abrir a tela de seleção de IME (usado em outras subtelas). */
fun openImePicker(context: Context) {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    runCatching { imm.showInputMethodPicker() }
        .onFailure {
            runCatching { context.startActivity(Intent(AndroidSettings.ACTION_INPUT_METHOD_SETTINGS)) }
        }
}
