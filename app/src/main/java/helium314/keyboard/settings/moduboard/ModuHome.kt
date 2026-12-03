// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import helium314.keyboard.latin.BuildConfig
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.SubtypeSettings
import helium314.keyboard.latin.utils.prefs

// ---------------------------------------------------------------------------------------------
// Textos derivados das preferências reais (subtítulos dinâmicos do grid)
// ---------------------------------------------------------------------------------------------

fun themeDisplayName(prefs: android.content.SharedPreferences): String =
    when (readString(prefs, Settings.PREF_THEME_COLORS, "light")) {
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
        else -> readString(prefs, ModuPrefs.THEME_NAME, readString(prefs, Settings.PREF_THEME_COLORS, "light").replaceFirstChar { it.uppercase() })
    }

fun themeDisplayName(context: Context): String = themeDisplayName(context.prefs())

fun categorySubtitle(
    category: ModuCategory,
    context: Context,
    status: ModuImeStatus,
    dictionaryCount: Int,
    personalWords: Int = 0,
): String {
    val prefs = context.prefs()
    return when (category) {
        ModuCategory.LANGUAGES ->
            "${status.enabledLanguages} ${if (status.enabledLanguages == 1) "ativo" else "ativos"} · ${status.layout}"
        ModuCategory.KEYBOARD_LAYOUT -> {
            val height = Math.round(Settings.readHeightScale(prefs, false, false) * 100)
            val numberRow = readBool(prefs, Settings.PREF_SHOW_NUMBER_ROW, Defaults.PREF_SHOW_NUMBER_ROW)
            "$height% · ${if (numberRow) "Linha numérica" else "Compacto"}"
        }
        ModuCategory.TYPING_CORRECTION -> when {
            !readBool(prefs, Settings.PREF_AUTO_CORRECTION, Defaults.PREF_AUTO_CORRECTION) -> "Correção pausada"
            else -> {
                val confidence = readFloat(prefs, Settings.PREF_AUTO_CORRECT_CONFIDENCE, Defaults.PREF_AUTO_CORRECT_CONFIDENCE)
                ModuPrefMap.confidenceHomeLabel(confidence)
            }
        }
        ModuCategory.APPEARANCE_THEMES -> themeDisplayName(prefs)
        ModuCategory.EMOJIS -> ModuEmoji.homeSubtitle(
            readBool(prefs, Settings.PREF_SHOW_EMOJI_KEY, Defaults.PREF_SHOW_EMOJI_KEY),
            readBool(prefs, Settings.PREF_INLINE_EMOJI_SEARCH, Defaults.PREF_INLINE_EMOJI_SEARCH),
        )
        ModuCategory.TOP_BAR -> {
            val aiEnabled = ModuPrefs.module(prefs, ModuModuleKey.AI_ASSISTANT)
            val visibleNames = ModuToolbarCatalog.visibleKeys(aiEnabled).map { it.name }.toSet()
            val pinned = enabledToolbarCount(
                mergeToolbarKeys(
                    parseToolbarKeys(readString(prefs, Settings.PREF_PINNED_TOOLBAR_KEYS, Defaults.PREF_PINNED_TOOLBAR_KEYS)),
                    ModuToolbarCatalog.names,
                ).filter { it.name in visibleNames }
            )
            ModuToolbarCatalog.homeSubtitle(readString(prefs, Settings.PREF_TOOLBAR_MODE, Defaults.PREF_TOOLBAR_MODE), pinned)
        }
        ModuCategory.DICTIONARIES_BACKUP ->
            "$dictionaryCount dicionários · $personalWords ${if (personalWords == 1) "palavra" else "palavras"}"
        ModuCategory.SYSTEM_ABOUT -> "v${BuildConfig.VERSION_NAME} · Open-source"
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
    val system = rememberImeStatus()
    val dictionaryCount = rememberDictionaryCount()
    val personalWords = rememberPersonalWordCount()
    val appearance by ModuAppearance.mode.collectAsState()

    val aiEnabled = ModuPrefs.module(prefs, ModuModuleKey.AI_ASSISTANT)
    val aiProvider = ModuPrefs.aiProvider(prefs)
    val themeName = themeDisplayName(prefs)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 4.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Cabeçalho: logo oficial + nome + busca circular
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            ModuLogo(32.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                "ModuBoard",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
                color = p.text,
                modifier = Modifier.weight(1f),
            )
            if (readBool(prefs, Settings.PREF_SHOW_SETUP_WIZARD_ICON, true)) {
                CircleHeaderButton(ModuGlyph.WAND, contentDescription = "Assistente de configuração", onClick = onOpenOnboarding)
                Spacer(Modifier.width(8.dp))
            }
            CircleHeaderButton(ModuGlyph.SEARCH, contentDescription = "Busca global", onClick = onOpenSearch)
        }

        // Card Hero
        ModuCard(borderColor = p.border) {
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "ModuBoard",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.text,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(if (system.active) p.greenSoft else p.amberSoft)
                            .clickable {
                                if (!system.enabled) {
                                    onNotify("Ative o ModuBoard na lista de teclados do sistema")
                                    onOpenOnboarding()
                                } else if (!system.selected) {
                                    onNotify("Escolha o ModuBoard como teclado atual")
                                    showImePicker(context)
                                } else {
                                    openImeSystemSettings(context)
                                }
                            }
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        ModuIcon(
                            if (system.active) ModuGlyph.CHECK else ModuGlyph.INFO,
                            size = 13.dp,
                            color = if (system.active) p.green else p.amber,
                        )
                        Text(
                            if (system.active) "Ativo no Sistema" else "Não ativado",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (system.active) p.green else p.amber,
                            maxLines = 1,
                        )
                    }
                }

                Column(
                    Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    KeyboardHeroIllustration(
                        Modifier.widthIn(max = 300.dp).padding(horizontal = 4.dp),
                        aiEnabled,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            system.activeLanguage,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.text,
                        )
                        Text(" · ", fontSize = 14.5.sp, color = p.textSecondary)
                        Text(
                            system.layout,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.accentText,
                        )
                    }
                    Spacer(Modifier.height(3.dp))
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
                        options = ModuAppearanceMode.entries.map { it.label to it.id },
                        selected = appearance.id,
                        onSelect = { id ->
                            val mode = ModuAppearanceMode.from(id)
                            ModuAppearance.set(context, mode)
                            onNotify("Aparência: ${mode.label}")
                        },
                        modifier = Modifier.fillMaxWidth(0.92f),
                        glyphs = listOf(ModuGlyph.MONITOR, ModuGlyph.SUN, ModuGlyph.MOON),
                    )
                }
            }
        }

        // Faixa do Estúdio de Temas
        ModuCard(onClick = onOpenThemeStudio, borderColor = p.border) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(p.accentSoft),
                    contentAlignment = Alignment.Center,
                ) { ModuIcon(ModuGlyph.PALETTE, size = 18.dp, color = p.accentText) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Estúdio de Temas", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                    Text(
                        "Atual: $themeName",
                        fontSize = 12.sp,
                        color = p.textSecondary,
                        lineHeight = 15.sp,
                        maxLines = 2,
                    )
                }
                Spacer(Modifier.width(8.dp))
                ModuPillButton("Personalizar", onOpenThemeStudio, variant = "outline")
            }
        }

        // Grid 2×4 das categorias
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ModuCategory.entries.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { category ->
                        CategoryTile(
                            category = category,
                            subtitle = categorySubtitle(category, context, system, dictionaryCount, personalWords),
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenCategory(category) },
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CircleHeaderButton(glyph: ModuGlyph, contentDescription: String, onClick: () -> Unit) {
    val p = moduPalette()
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(p.surface)
            .border(1.dp, p.border, CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .clickable(onClickLabel = contentDescription) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        ModuIcon(glyph, size = 18.dp, color = if (glyph == ModuGlyph.WAND) p.accentText else p.text)
    }
}

@Composable
private fun CategoryTile(category: ModuCategory, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    val p = moduPalette()
    val textColor = category.textColor(p.dark)
    Box(
        modifier
            .height(118.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(category.accent.copy(alpha = if (p.dark) 0.15f else 0.08f))
            .border(1.dp, category.accent.copy(alpha = if (p.dark) 0.26f else 0.22f), RoundedCornerShape(18.dp))
            .clickable { onClick() }
    ) {
        // Marca d'água grande no canto inferior direito
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 2.dp)) {
            ModuIcon(
                category.glyph,
                size = 62.dp,
                color = category.accent.copy(alpha = if (p.dark) 0.22f else 0.18f),
                strokeWidth = 1.5.dp,
            )
        }
        Column(Modifier.fillMaxSize().padding(13.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(
                    category.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                    lineHeight = 17.sp,
                    maxLines = 2,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    subtitle,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = p.textSecondary,
                    lineHeight = 14.sp,
                    maxLines = 2,
                )
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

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
    var showResetDialog by remember { mutableStateOf(false) }
    val activeCount = remember(refresh) { ModuModuleState.activeCount(prefs) }
    val exclusive = remember { moduModule(ModuModuleKey.AI_ASSISTANT) }
    val natives = remember { ModuModules.filterNot { it.exclusive } }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("Módulos", fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp, color = p.text)
                Text(
                    "$activeCount de ${ModuModules.size} módulos ativos",
                    fontSize = 12.5.sp,
                    color = p.textSecondary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Row(
                Modifier
                    .clip(CircleShape)
                    .clickable { showResetDialog = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                ModuIcon(ModuGlyph.RESET, size = 14.dp, color = p.accentText)
                Text("Redefinir padrão", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.accentText)
            }
        }

        ModuSection("Módulo Exclusivo") {
            val isOn = ModuModuleState.isEnabled(prefs, exclusive.key)
            ModuCard(
                onClick = { onOpenModule(exclusive.key) },
                container = p.accent.copy(alpha = if (p.dark) 0.14f else 0.07f),
                borderColor = p.accent.copy(alpha = if (p.dark) 0.35f else 0.30f),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(exclusive.accent),
                        contentAlignment = Alignment.Center,
                    ) { ModuIcon(exclusive.glyph, size = 21.dp, color = Color.White) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(exclusive.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(top = 2.dp),
                        ) {
                            ModuIcon(ModuGlyph.SPARKLES, size = 11.dp, color = p.accentText)
                            Text(
                                exclusive.badge,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = p.accentText,
                            )
                        }
                        Text(
                            exclusive.description,
                            fontSize = 12.5.sp,
                            color = p.textSecondary,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    ModuSwitch(isOn) { enabled ->
                        ModuModuleState.setEnabled(prefs, exclusive.key, enabled)
                        refresh++
                        onNotify(if (enabled) "Assistente de IA ativado" else "Assistente de IA desativado")
                    }
                    Spacer(Modifier.width(4.dp))
                    ModuIcon(ModuGlyph.CHEVRON_RIGHT, size = 15.dp, color = p.textSecondary)
                }
            }
        }

        ModuSection("Módulos Nativos") {
            ModuCard {
                natives.forEachIndexed { index, module ->
                    val isOn = ModuModuleState.isEnabled(prefs, module.key)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpenModule(module.key) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(module.accent.copy(alpha = if (isOn) 1f else 0.65f)),
                            contentAlignment = Alignment.Center,
                        ) { ModuIcon(module.glyph, size = 18.dp, color = Color.White) }
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                module.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = p.text,
                                lineHeight = 18.sp,
                            )
                            Text(
                                module.description,
                                fontSize = 12.sp,
                                color = p.textSecondary,
                                lineHeight = 16.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 1.dp),
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        ModuSwitch(isOn) { enabled ->
                            ModuModuleState.setEnabled(prefs, module.key, enabled)
                            refresh++
                        }
                        Spacer(Modifier.width(4.dp))
                        ModuIcon(ModuGlyph.CHEVRON_RIGHT, size = 15.dp, color = p.textSecondary)
                    }
                    if (index != natives.lastIndex) ModuDivider()
                }
            }
        }
    }
    if (showResetDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Redefinir padrão") },
            text = { Text("Restaurar os 10 módulos para o estado padrão de fábrica? (${ModuModuleDefaults.activeCount()} ativos)") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    ModuModuleState.resetToDefaults(prefs)
                    ENGINE_KEYS.forEach { key -> applyPrefChange(context, key) }
                    refresh++
                    showResetDialog = false
                    onNotify("Módulos restaurados ao padrão (${ModuModuleState.activeCount(prefs)} de ${ModuModules.size} ativos)")
                }) { Text("Redefinir") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showResetDialog = false }) { Text("Cancelar") }
            },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Onboarding em 3 passos
// ---------------------------------------------------------------------------------------------

private data class OnboardingLanguage(val code: String, val label: String)

private val OnboardingLanguages = listOf(
    OnboardingLanguage("pt-BR", "Português (Brasil)"),
    OnboardingLanguage("en-US", "Inglês (EUA)"),
    OnboardingLanguage("es-ES", "Espanhol"),
)

/** Aplica o idioma escolhido no onboarding ao subtipo real do teclado. */
fun applyOnboardingLanguage(context: Context, code: String) {
    runCatching {
        val prefs = context.prefs()
        val subtype = SubtypeSettings.getAllAvailableSubtypes()
            .firstOrNull { it.locale.replace('_', '-').startsWith(code, true) }
            ?: return@runCatching
        if (!SubtypeSettings.isEnabled(subtype)) {
            SubtypeSettings.addEnabledSubtype(prefs, subtype)
            SubtypeSettings.reloadEnabledSubtypes(context)
        }
        SubtypeSettings.setSelectedSubtype(prefs, subtype)
    }
}

@Composable
fun ModuOnboardingScreen(
    onFinish: () -> Unit,
    onSkip: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    val system = rememberImeStatus()
    val appearance by ModuAppearance.mode.collectAsState()
    var language by remember { mutableStateOf(onboardingLanguage(context)) }

    val step1Done = system.enabled
    val step2Done = system.enabled && system.selected
    val canFinish = step1Done && step2Done

    Box(Modifier.fillMaxSize().background(p.background)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(320.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            p.heroGlow.copy(alpha = if (p.dark) 0.58f else 1f),
                            p.heroGlow.copy(alpha = if (p.dark) 0.18f else 0.55f),
                            Color.Transparent,
                        )
                    )
                )
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 28.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Box(
                Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(p.surface)
                    .border(1.dp, p.border, RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center,
            ) { ModuLogo(64.dp) }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Bem-vindo ao ModuBoard",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    color = p.text,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Siga os passos abaixo para ativar e configurar seu teclado modular no Android",
                    fontSize = 14.sp,
                    color = p.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                )
            }

            // Passo 1
            OnboardingStepCard(
                number = 1,
                title = "Ativar nas Configurações do Sistema",
                description = "Habilite o ModuBoard na lista de teclados disponíveis no aparelho",
                done = step1Done,
                doneLabel = "Ativado",
                actionLabel = "Ativar no Sistema",
                actionIcon = ModuGlyph.WAND,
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
                doneLabel = "Selecionado",
                actionLabel = "Selecionar Teclado",
                actionIcon = ModuGlyph.KEYBOARD,
                enabled = step1Done,
                dimmed = !step1Done,
                onAction = { if (step1Done) showImePicker(context) },
                onDoneClick = { showImePicker(context) },
            )

            // Passo 3: idioma + aparência
            ModuCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(p.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) { Text("3", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.accentText) }
                        Spacer(Modifier.width(13.dp))
                        Column {
                            Text("Idioma e Aparência Inicial", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                            Text(
                                "Deixe o idioma principal e o tema do seu jeito antes de começar",
                                fontSize = 12.5.sp,
                                color = p.textSecondary,
                                lineHeight = 16.sp,
                            )
                        }
                    }

                    Column(Modifier.padding(start = 0.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ModuIcon(ModuGlyph.GLOBE, size = 14.dp, color = p.accent)
                            Text("Idioma principal", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OnboardingLanguages.forEach { lang ->
                                val selected = language == lang.code
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) p.accentSoft else p.surfaceAlt)
                                        .border(1.dp, if (selected) p.accent else Color.Transparent, RoundedCornerShape(12.dp))
                                        .clickable {
                                            language = lang.code
                                            prefs.edit { putString("modu_onboarding_language", lang.code) }
                                            applyOnboardingLanguage(context, lang.code)
                                        }
                                        .padding(horizontal = 4.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        lang.label,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) p.accentText else p.textSecondary,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 14.sp,
                                    )
                                }
                            }
                        }

                        Text("Aparência do aplicativo", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
                        ModuSegmented(
                            options = ModuAppearanceMode.entries.map { it.label to it.id },
                            selected = appearance.id,
                            onSelect = { id -> ModuAppearance.set(context, ModuAppearanceMode.from(id)) },
                            modifier = Modifier.fillMaxWidth(),
                            glyphs = listOf(ModuGlyph.MONITOR, ModuGlyph.SUN, ModuGlyph.MOON),
                        )
                    }
                }
            }

            Column(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(CircleShape)
                        .background(if (canFinish) p.accent else if (p.dark) Color(0xFF343434) else Color(0xFFE2E8F0))
                        .clickable(enabled = canFinish) {
                            applyOnboardingLanguage(context, language)
                            prefs.edit { putBoolean(ModuPrefs.ONBOARDING_DONE, true) }
                            onFinish()
                            onNotify("ModuBoard ativado e pronto para uso!")
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Concluir e Começar",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (canFinish) p.textOnAccent else p.textSecondary,
                    )
                    Spacer(Modifier.width(6.dp))
                    ModuIcon(
                        ModuGlyph.CHEVRON_RIGHT,
                        size = 16.dp,
                        color = if (canFinish) p.textOnAccent else p.textSecondary,
                    )
                }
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
                            onNotify("Você pode ativar o ModuBoard tocando em \"Não ativado\"")
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun OnboardingStepCard(
    number: Int,
    title: String,
    description: String,
    done: Boolean,
    doneLabel: String,
    actionLabel: String,
    actionIcon: ModuGlyph,
    enabled: Boolean,
    dimmed: Boolean = false,
    onAction: () -> Unit,
    onDoneClick: () -> Unit,
) {
    val p = moduPalette()
    ModuCard(
        modifier = Modifier.then(if (dimmed) Modifier.alpha(0.55f) else Modifier),
        container = if (done) p.greenFill.copy(alpha = if (p.dark) 0.10f else 0.05f) else p.surface,
        borderColor = if (done) p.greenFill.copy(alpha = 0.45f) else p.border,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                done -> p.greenFill
                                enabled -> p.accent
                                else -> if (p.dark) Color(0xFF3A3A3A) else Color(0xFFE2E8F0)
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (done) {
                        ModuIcon(ModuGlyph.CHECK, size = 19.dp, color = if (p.dark) Color(0xFF12291B) else Color.White, strokeWidth = 2.6.dp)
                    } else {
                        Text(
                            "$number",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (enabled) Color.White else p.textSecondary,
                        )
                    }
                }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "$number. $title",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.text,
                        lineHeight = 19.sp,
                    )
                    Text(description, fontSize = 12.5.sp, color = p.textSecondary, lineHeight = 16.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.padding(start = 53.dp)) {
                if (done) {
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(p.greenFill.copy(alpha = if (p.dark) 0.24f else 0.14f))
                            .clickable { onDoneClick() }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        ModuIcon(ModuGlyph.CHECK, size = 14.dp, color = p.green, strokeWidth = 2.2.dp)
                        Text(doneLabel, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = p.green)
                    }
                } else {
                    ModuPillButton(actionLabel, onAction, enabled = enabled, icon = actionIcon)
                }
            }
        }
    }
}
