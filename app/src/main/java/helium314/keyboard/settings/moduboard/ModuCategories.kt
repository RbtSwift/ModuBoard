// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import helium314.keyboard.latin.BuildConfig
import helium314.keyboard.latin.settings.DebugSettings
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.settings.createPrefKeyForBooleanSettings
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.SettingsDestination

@Composable
fun ModuCategoryScreen(
    category: ModuCategory,
    forceAdvanced: Boolean,
    onBack: () -> Unit,
    navigate: (String) -> Unit,
    onOpenModule: (ModuModuleKey) -> Unit,
    onOpenThemeStudio: () -> Unit,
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
            ModuCategory.LANGUAGES -> LanguagesCategory(navigate, onOpenModule, forceAdvanced)
            ModuCategory.KEYBOARD_LAYOUT -> KeyboardLayoutCategory(navigate, forceAdvanced)
            ModuCategory.TYPING_CORRECTION -> TypingCategory(forceAdvanced)
            ModuCategory.APPEARANCE_THEMES -> AppearanceCategory(navigate, onOpenThemeStudio, forceAdvanced)
            ModuCategory.EMOJIS -> EmojisCategory(navigate, forceAdvanced)
            ModuCategory.TOP_BAR -> TopBarCategory(navigate, forceAdvanced)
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
private fun LanguagesCategory(navigate: (String) -> Unit, onOpenModule: (ModuModuleKey) -> Unit, forceAdvanced: Boolean) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val enabled = runCatching { helium314.keyboard.latin.utils.SubtypeSettings.getEnabledSubtypes(true).size }.getOrDefault(1)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuCard {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(ModuCategory.LANGUAGES.accent.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                        ModuIcon(ModuGlyph.GLOBE, size = 19.dp, color = ModuCategory.LANGUAGES.accent)
                    }
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("$enabled idioma(s) ativo(s)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = moduPalette().text)
                        Text("Configure idiomas, layouts e o modo multilíngue", fontSize = 12.sp, color = moduPalette().textSecondary)
                    }
                }
                Spacer(Modifier.size(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModuPillButton("Gerenciar idiomas", { navigate(SettingsDestination.Languages) }, variant = "primary", icon = ModuGlyph.GLOBE)
                    ModuPillButton("Modo Multilíngue", { onOpenModule(ModuModuleKey.MULTILINGUAL) }, variant = "secondary")
                }
            }
        }
        CategoryCard {
            ModuActionRow("Layout principal do idioma", "Escolher QWERTY, AZERTY, QWERTZ, Colemak ou Dvorak", onClick = { navigate(SettingsDestination.Languages) })
            ModuActionRow("Idiomas ativados", "Ativar ou desativar idiomas do teclado", onClick = { navigate(SettingsDestination.Languages) })
            ModuActionRow("Atalho para Modo Multilíngue", "Idiomas simultâneos e idioma por aplicativo", onClick = { onOpenModule(ModuModuleKey.MULTILINGUAL) }, divider = false)
        }
        ModuAdvancedAccordion(forceAdvanced) {
            PrefToggle(
                Settings.PREF_LOCALIZED_NUMBER_ROW,
                "Linha numérica localizada por idioma",
                Defaults.PREF_LOCALIZED_NUMBER_ROW,
                "Adaptar os numerais ao alfabeto do idioma ativo",
            )
            ModuActionRow("Teclado por aplicativo", "Salvar o idioma usado em cada app", onClick = {
                prefs.edit { putBoolean(Settings.PREF_SAVE_SUBTYPE_PER_APP, !prefs.getBoolean(Settings.PREF_SAVE_SUBTYPE_PER_APP, Defaults.PREF_SAVE_SUBTYPE_PER_APP)) }
                applyPrefChange(context, Settings.PREF_SAVE_SUBTYPE_PER_APP)
            }, trailing = {
                ModuSwitch(prefs.getBoolean(Settings.PREF_SAVE_SUBTYPE_PER_APP, Defaults.PREF_SAVE_SUBTYPE_PER_APP)) {
                    prefs.edit { putBoolean(Settings.PREF_SAVE_SUBTYPE_PER_APP, it) }
                    applyPrefChange(context, Settings.PREF_SAVE_SUBTYPE_PER_APP)
                }
            }, divider = false)
        }
    }
}

// 2 — Teclado & Layout
@Composable
private fun KeyboardLayoutCategory(navigate: (String) -> Unit, forceAdvanced: Boolean) {
    val keyboardHeightKeys = (0 until 4).map { createPrefKeyForBooleanSettings(Settings.PREF_KEYBOARD_HEIGHT_SCALE_PREFIX, it, 2) }
    val bottomRowKeys = (0 until 4).map { createPrefKeyForBooleanSettings(Settings.PREF_BOTTOM_ROW_SCALE_PREFIX, it, 2) }
    val bottomPaddingKeys = (0 until 4).map { createPrefKeyForBooleanSettings(Settings.PREF_BOTTOM_PADDING_SCALE_PREFIX, it, 2) }
    val sidePaddingKeys = (0 until 8).map { createPrefKeyForBooleanSettings(Settings.PREF_SIDE_PADDING_SCALE_PREFIX, it, 3) }
    val keyGapKeys = (0 until 4).map { createPrefKeyForBooleanSettings(Settings.PREF_KEY_GAP_SCALE_PREFIX, it, 2) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CategoryCard {
            PrefScaleSlider(keyboardHeightKeys, "Altura do teclado", 1f, "Retrato, paisagem e dobráveis", 0.8f..1.3f, steps = 9)
            PrefToggle(Settings.PREF_SHOW_NUMBER_ROW, "Linha numérica", Defaults.PREF_SHOW_NUMBER_ROW, "Mostrar números acima das letras")
            PrefToggle(Settings.PREF_SHOW_NUMBER_ROW_HINTS, "Dicas na linha numérica", Defaults.PREF_SHOW_NUMBER_ROW_HINTS, "Símbolos de pressão longa")
            PrefToggle(Settings.PREF_SHOW_NUMBER_ROW_IN_SYMBOLS, "Linha numérica em símbolos", Defaults.PREF_SHOW_NUMBER_ROW_IN_SYMBOLS)
            PrefToggle(Settings.PREF_SHOW_NUMBER_ROW_HINTS.let { Settings.PREF_LOCALIZED_NUMBER_ROW }, "Linha numérica localizada", Defaults.PREF_LOCALIZED_NUMBER_ROW)
            PrefToggle(Settings.PREF_POPUP_ON, "Pop-up ao pressionar a tecla", Defaults.PREF_POPUP_ON, "Ampliação acima do dedo", divider = false)
        }
        CategoryCard {
            PrefToggle(Settings.PREF_VIBRATE_ON, "Vibração ao digitar", Defaults.PREF_VIBRATE_ON)
            PrefIntSlider(
                Settings.PREF_VIBRATION_DURATION_SETTINGS,
                "Duração da vibração",
                Defaults.PREF_VIBRATION_DURATION_SETTINGS,
                -1..60,
                subtitle = "Sistema usa o padrão do aparelho",
                valueLabel = { if (it < 0) "Sistema" else "$it ms" },
            )
            PrefToggle(Settings.PREF_VIBRATE_IN_DND_MODE, "Vibrar em Não Perturbe", Defaults.PREF_VIBRATE_IN_DND_MODE)
            PrefToggle(Settings.PREF_SOUND_ON, "Som ao digitar", Defaults.PREF_SOUND_ON)
            PrefFloatSlider(
                Settings.PREF_KEYPRESS_SOUND_VOLUME,
                "Volume do som",
                Defaults.PREF_KEYPRESS_SOUND_VOLUME,
                -0.01f..1f,
                subtitle = "Sistema usa o volume de mídia",
                valueLabel = { if (it < 0f) "Sistema" else percentLabel(it * 100f) },
            )
            PrefIntSlider(Settings.PREF_KEY_LONGPRESS_TIMEOUT, "Tempo de pressão prolongada", Defaults.PREF_KEY_LONGPRESS_TIMEOUT, 150..600, steps = 8, valueLabel = { "$it ms" }, subtitle = "Atraso para abrir as teclas alternativas", )
        }
        ModuAdvancedAccordion(forceAdvanced) {
            PrefScaleSlider(bottomRowKeys, "Altura da linha inferior", 1f, "Barra de espaço e teclas funcionais", 0.8f..1.3f, steps = 9)
            PrefScaleSlider(keyGapKeys, "Espaçamento entre teclas", 1f, null, 0.5f..1.5f, steps = 9)
            PrefScaleSlider(bottomPaddingKeys, "Espaçamento inferior", 0f, "Área abaixo da última linha", 0f..1f, steps = 9)
            PrefScaleSlider(sidePaddingKeys, "Espaçamento lateral", 0f, "Margens esquerda e direita", 0f..1f, steps = 9)
            PrefToggle(Settings.PREF_ABC_AFTER_SYMBOL_SPACE, "Voltar ao alfabético após símbolo", false)
            PrefToggle(Settings.PREF_ABC_AFTER_NUMPAD_SPACE, "Voltar ao alfabético após número", false)
            ModuActionRow("Layouts secundários", "Símbolos, números, D-pad e telefone", onClick = { navigate(SettingsDestination.Layouts) })
            ModuActionRow("Layouts personalizados", "Criar, carregar ou excluir layouts", onClick = { navigate(SettingsDestination.Layouts) }, divider = false)
        }
    }
}

// 3 — Escrita & Correção
@Composable
private fun TypingCategory(forceAdvanced: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CategoryCard {
            PrefToggle(Settings.PREF_AUTO_CORRECTION, "Autocorreção", Defaults.PREF_AUTO_CORRECTION, "Corrige palavras enquanto você digita")
            PrefFloatSlider(
                Settings.PREF_AUTO_CORRECT_CONFIDENCE,
                "Confiança da autocorreção",
                Defaults.PREF_AUTO_CORRECT_CONFIDENCE,
                0f..1f,
                subtitle = "Quanto mais alta, mais agressiva",
                valueLabel = {
                    val mode = when {
                        it <= 0.4f -> "Moderada"
                        it <= 0.8f -> "Alta"
                        else -> "Agressiva"
                    }
                    "$mode · ${percentLabel(it * 100f)}"
                },
            )
            PrefToggle(Settings.PREF_BACKSPACE_REVERTS_AUTOCORRECT, "Backspace desfaz a correção", Defaults.PREF_BACKSPACE_REVERTS_AUTOCORRECT)
            PrefToggle(Settings.PREF_BLOCK_POTENTIALLY_OFFENSIVE, "Bloquear palavras ofensivas", Defaults.PREF_BLOCK_POTENTIALLY_OFFENSIVE)
            PrefToggle(Settings.PREF_KEY_USE_DOUBLE_SPACE_PERIOD, "Ponto com dois espaços", Defaults.PREF_KEY_USE_DOUBLE_SPACE_PERIOD, "Dois toques na barra de espaço inserem ponto final")
            PrefToggle(Settings.PREF_AUTOSPACE_AFTER_PUNCTUATION, "Espaço automático após pontuação", Defaults.PREF_AUTOSPACE_AFTER_PUNCTUATION)
            PrefToggle(Settings.PREF_AUTOSPACE_AFTER_SUGGESTION, "Espaço automático após sugestão", Defaults.PREF_AUTOSPACE_AFTER_SUGGESTION, divider = false)
        }
        CategoryCard {
            PrefToggle(Settings.PREF_SHOW_SUGGESTIONS, "Mostrar sugestões", Defaults.PREF_SHOW_SUGGESTIONS)
            PrefToggle(Settings.PREF_BIGRAM_PREDICTIONS, "Sugestões de próxima palavra", Defaults.PREF_BIGRAM_PREDICTIONS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PrefToggle(Settings.PREF_SPELLCHECK_SUGGEST, "Corretor ortográfico do sistema", Defaults.PREF_SPELLCHECK_SUGGEST, divider = false)
            }
        }
        ModuAdvancedAccordion(forceAdvanced) {
            PrefToggle(Settings.PREF_MORE_AUTO_CORRECTION, "Mais autocorreção", Defaults.PREF_MORE_AUTO_CORRECTION)
            PrefToggle(Settings.PREF_AUTOCORRECT_CAPITALIZED_SUGGESTION, "Corrigir palavras capitalizadas", Defaults.PREF_AUTOCORRECT_CAPITALIZED_SUGGESTION)
            PrefToggle(Settings.PREF_AUTOCORRECT_SHORTCUTS, "Autocorrigir atalhos do expansor", Defaults.PREF_AUTOCORRECT_SHORTCUTS)
            PrefToggle(Settings.PREF_SHIFT_REMOVES_AUTOSPACE, "Shift remove o espaço automático", Defaults.PREF_SHIFT_REMOVES_AUTOSPACE)
            PrefToggle(Settings.PREF_ALWAYS_SHOW_SUGGESTIONS, "Sempre mostrar sugestões", Defaults.PREF_ALWAYS_SHOW_SUGGESTIONS)
            PrefToggle(Settings.PREF_ALWAYS_SHOW_SUGGESTIONS_EXCEPT_WEB_TEXT, "Exceto em campos web", Defaults.PREF_ALWAYS_SHOW_SUGGESTIONS_EXCEPT_WEB_TEXT)
            PrefToggle(Settings.PREF_CENTER_SUGGESTION_TEXT_TO_ENTER, "Sempre usar a sugestão central", Defaults.PREF_CENTER_SUGGESTION_TEXT_TO_ENTER)
            PrefToggle(Settings.PREF_SUGGEST_PUNCTUATION, "Sugestões de pontuação", Defaults.PREF_SUGGEST_PUNCTUATION)
            PrefToggle(Settings.PREF_URL_DETECTION, "Detecção de URLs", Defaults.PREF_URL_DETECTION, divider = false)
        }
    }
}

// 4 — Aparência & Temas
@Composable
private fun AppearanceCategory(navigate: (String) -> Unit, onOpenThemeStudio: () -> Unit, forceAdvanced: Boolean) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    val themeName = themeDisplayName(prefs)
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
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(ModuCategory.APPEARANCE_THEMES.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                        ModuIcon(ModuGlyph.PALETTE, size = 19.dp, color = ModuCategory.APPEARANCE_THEMES.accent)
                    }
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Tema atual: $themeName", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                        Text("Galeria, cores e estilos do teclado", fontSize = 12.sp, color = p.textSecondary)
                    }
                }
                Spacer(Modifier.size(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModuPillButton("Estúdio de Temas", onOpenThemeStudio, icon = ModuGlyph.WAND)
                    ModuPillButton("Galeria", onOpenThemeStudio, variant = "secondary", icon = ModuGlyph.PALETTE)
                }
            }
        }
        CategoryCard {
            PrefSelect(
                Settings.PREF_THEME_STYLE,
                "Estilo do tema",
                Defaults.PREF_THEME_STYLE,
                listOf("Arredondado" to "Rounded", "Material" to "Material", "Plano (Holo)" to "Holo"),
            )
            PrefToggle(Settings.PREF_THEME_KEY_BORDERS, "Bordas das teclas", Defaults.PREF_THEME_KEY_BORDERS)
            PrefSelect(
                Settings.PREF_ICON_STYLE,
                "Estilo dos ícones",
                Defaults.PREF_ICON_STYLE(prefs),
                listOf("GNOME Adwaita" to "Material", "Arredondado" to "Rounded", "Holo" to "Holo"),
            )
            ModuActionRow("Galeria de temas", "Padrão, AMOLED Preto Puro, Material Dinâmico e temas personalizados", onClick = onOpenThemeStudio, divider = false)
        }
        ModuAdvancedAccordion(forceAdvanced) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PrefToggle(Settings.PREF_THEME_DAY_NIGHT, "Cores claro e noturno separadas", Defaults.PREF_THEME_DAY_NIGHT, "Segue o modo do sistema")
            }
            ModuActionRow("Cores do tema (claro)", "Editor completo de cores", onClick = { navigate(SettingsDestination.Colors + themeName) })
            ModuActionRow("Cores do tema (noturno)", "Editor completo de cores escuras", onClick = { navigate(SettingsDestination.ColorsNight + themeName) })
            PrefToggle(Settings.PREF_ACCENT_SHIFTED_ICON, "Ícone de Shift deslocado", Defaults.PREF_ACCENT_SHIFTED_ICON)
            PrefFloatSlider(Settings.PREF_FONT_SCALE, "Escala da fonte das teclas", Defaults.PREF_FONT_SCALE, 0.8f..1.3f, steps = 9, valueLabel = { percentLabel(it * 100f) })
            PrefFloatSlider(Settings.PREF_HINT_FONT_SCALE, "Escala da fonte das dicas", Defaults.PREF_HINT_FONT_SCALE, 0.7f..1.3f, steps = 11, valueLabel = { percentLabel(it * 100f) })
            ModuActionRow("Imagem de fundo e fonte personalizada", "Retrato, paisagem e .ttf do teclado", onClick = { navigate(SettingsDestination.Appearance) }, divider = false)
        }
    }
}

// 5 — Emojis
@Composable
private fun EmojisCategory(navigate: (String) -> Unit, forceAdvanced: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CategoryCard {
            PrefToggle(Settings.PREF_SHOW_EMOJI_KEY, "Tecla dedicada de emoji", true, "Na fileira inferior do teclado")
            PrefToggle(Settings.PREF_INLINE_EMOJI_SEARCH, "Busca integrada de emojis", Defaults.PREF_INLINE_EMOJI_SEARCH, "Encontre emojis digitando o nome")
            PrefToggle(Settings.PREF_SUGGEST_EMOJIS, "Sugestões de emojis na barra", Defaults.PREF_SUGGEST_EMOJIS, divider = false)
        }
        CategoryCard {
            PrefSelect(
                Settings.PREF_EMOJI_SKIN_TONE,
                "Tom de pele padrão",
                Defaults.PREF_EMOJI_SKIN_TONE,
                listOf(
                    "Neutro" to "",
                    "\uD83D\uDC4B Tom claro" to "\uD83C\uDFFB",
                    "\uD83D\uDC4B Tom médio-claro" to "\uD83C\uDFFC",
                    "\uD83D\uDC4B Tom médio" to "\uD83C\uDFFD",
                    "\uD83D\uDC4B Tom médio-escuro" to "\uD83C\uDFFE",
                    "\uD83D\uDC4B Tom escuro" to "\uD83C\uDFFF",
                ),
            )
            PrefFloatSlider(Settings.PREF_EMOJI_FONT_SCALE, "Escala da fonte de emojis", Defaults.PREF_EMOJI_FONT_SCALE, 0.8f..1.3f, steps = 9, valueLabel = { percentLabel(it * 100f) }, divider = false)
        }
        ModuAdvancedAccordion(forceAdvanced) {
            PrefToggle(Settings.PREF_EMOJI_KEY_FIT, "Ajustar emoji à tecla", Defaults.PREF_EMOJI_KEY_FIT)
            PrefToggle(Settings.PREF_SHOW_EMOJI_DESCRIPTIONS, "Descrições de emojis", Defaults.PREF_SHOW_EMOJI_DESCRIPTIONS, "Requer dicionário de emojis baixado")
            PrefToggle(Settings.PREF_ABC_AFTER_EMOJI, "Voltar ao alfabético após emoji", false)
            ModuActionRow("Layout da linha inferior de emojis", "Categorias, compacta ou clássica", onClick = { navigate(SettingsDestination.Layouts) })
            ModuActionRow("Fonte personalizada de emojis (.ttf)", "Escolher uma fonte de emojis no aparelho", onClick = { navigate(SettingsDestination.Appearance) })
            ModuActionRow("Dicionários de emojis", "Gerenciar pacotes de busca de emojis", onClick = { navigate(SettingsDestination.Dictionaries) }, divider = false)
        }
    }
}

// 6 — Barra Superior
@Composable
private fun TopBarCategory(navigate: (String) -> Unit, forceAdvanced: Boolean) {
    val context = LocalContext.current
    val prefs = context.prefs()
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CategoryCard {
            PrefSelect(
                Settings.PREF_TOOLBAR_MODE,
                "Modo da barra",
                readString(prefs, Settings.PREF_TOOLBAR_MODE, "EXPANDABLE"),
                listOf(
                    "Teclas + sugestões" to "EXPANDABLE",
                    "Apenas teclas" to "TOOLBAR_KEYS",
                    "Apenas sugestões" to "SUGGESTION_STRIP",
                    "Oculta" to "HIDDEN",
                ),
            )
            PrefToggle(Settings.PREF_TOOLBAR_HIDING_GLOBAL, "Ocultar globalmente", Defaults.PREF_TOOLBAR_HIDING_GLOBAL, "Esconder a barra em todos os apps")
            ModuActionRow("Escolher teclas da barra", "Ativar, desativar e reordenar", onClick = { navigate(SettingsDestination.Toolbar) })
            ModuActionRow("Teclas fixadas", "Teclas sempre visíveis na barra", onClick = { navigate(SettingsDestination.Toolbar) }, divider = false)
        }
        ModuAdvancedAccordion(forceAdvanced) {
            PrefToggle(Settings.PREF_QUICK_PIN_TOOLBAR_KEYS, "Fixar rapidamente", Defaults.PREF_QUICK_PIN_TOOLBAR_KEYS, "Pressão longa na tecla para fixar")
            PrefToggle(Settings.PREF_AUTO_SHOW_TOOLBAR, "Mostrar automaticamente", Defaults.PREF_AUTO_SHOW_TOOLBAR)
            PrefToggle(Settings.PREF_AUTO_HIDE_TOOLBAR, "Ocultar automaticamente", Defaults.PREF_AUTO_HIDE_TOOLBAR)
            PrefToggle(Settings.PREF_VARIABLE_TOOLBAR_DIRECTION, "Direção variável", Defaults.PREF_VARIABLE_TOOLBAR_DIRECTION)
            PrefToggle(Settings.PREF_SHOW_ONLY_TOOLBAR_WITH_HARDWARE_KEYBOARD, "Apenas com teclado físico", Defaults.PREF_SHOW_ONLY_TOOLBAR_WITH_HARDWARE_KEYBOARD)
            ModuActionRow("Personalizar códigos das teclas", "Atalhos de teclado para as teclas da barra", onClick = { navigate(SettingsDestination.Toolbar) }, divider = false)
        }
    }
}

// 7 — Dicionários & Backup
@Composable
private fun DictionariesCategory(navigate: (String) -> Unit, onNotify: (String) -> Unit, forceAdvanced: Boolean) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var showExport by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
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
                    "Inclui todas as preferências, temas e módulos. Você verá uma prévia antes de aplicar.",
                    fontSize = 11.5.sp,
                    color = p.textSecondary,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
        CategoryCard {
            ModuActionRow("Dicionário pessoal", "Listar palavras por idioma, adicionar e excluir", onClick = { navigate(SettingsDestination.PersonalDictionaries) })
            ModuActionRow("Gerenciador de dicionários .dict", "Disponíveis, adicionar, principal e adicionais", onClick = { navigate(SettingsDestination.Dictionaries) }, divider = false)
        }
        ModuAdvancedAccordion(forceAdvanced) {
            PrefToggle(Settings.PREF_KEY_USE_PERSONALIZED_DICTS, "Usar dicionários personalizados", Defaults.PREF_KEY_USE_PERSONALIZED_DICTS, "Aprender palavras do seu uso")
            PrefToggle(Settings.PREF_ADD_TO_PERSONAL_DICTIONARY, "Adicionar palavras automaticamente", Defaults.PREF_ADD_TO_PERSONAL_DICTIONARY)
            ModuActionRow("Peso das palavras pessoais", "Ajuste fino no dicionário pessoal do idioma", onClick = { navigate(SettingsDestination.PersonalDictionaries) }, divider = false)
        }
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
}

// 8 — Sistema & Sobre
@Composable
private fun SystemCategory(navigate: (String) -> Unit, onOpenOnboarding: () -> Unit, onNotify: (String) -> Unit, forceAdvanced: Boolean) {
    val context = LocalContext.current
    val p = moduPalette()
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
            ModuActionRow("Licença", "GPLv3 · Apache 2.0 · CC-BY-SA 4.0", onClick = {
                runCatching {
                    context.startActivity(
                        android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.gnu.org/licenses/gpl-3.0.html"))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            })
            ModuActionRow("Créditos ao HeliBoard", "github.com/HeliBorg/HeliBoard", onClick = {
                runCatching {
                    context.startActivity(
                        android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/HeliBorg/HeliBoard"))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            })
            ModuActionRow("ModuBoard no GitHub", "github.com/RbtSwift/ModuBoard", onClick = {
                runCatching {
                    context.startActivity(
                        android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/RbtSwift/ModuBoard"))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            })
            ModuActionRow("Salvar log", "Exportar o log do teclado para um arquivo", onClick = {
                onNotify("O log é compartilhado do mesmo jeito que em Sistema & Sobre › Salvar log")
                navigate(SettingsDestination.About)
            }, divider = false)
        }
        ModuAdvancedAccordion(forceAdvanced) {
            PrefToggle(Settings.PREF_SHOW_SETUP_WIZARD_ICON, "Ícone do assistente de configuração", true, "Atalho na tela inicial para reabrir o assistente")
            ModuActionRow("Reabrir assistente de configuração", "Boas-vindas e ativação em 3 passos", onClick = onOpenOnboarding)
            PrefToggle(DebugSettings.PREF_DEBUG_MODE, "Modo depuração", Defaults.PREF_DEBUG_MODE, "Mostra detalhes internos do teclado")
            PrefToggle(DebugSettings.PREF_SHOW_SUGGESTION_INFOS, "Informações das sugestões", Defaults.PREF_SHOW_SUGGESTION_INFOS)
            PrefToggle(DebugSettings.PREF_FORCE_NON_DISTINCT_MULTITOUCH, "Multitoque não distinto", Defaults.PREF_FORCE_NON_DISTINCT_MULTITOUCH)
            PrefToggle(DebugSettings.PREF_SLIDING_KEY_INPUT_PREVIEW, "Prévia de deslize", Defaults.PREF_SLIDING_KEY_INPUT_PREVIEW)
            ModuActionRow("Exportar dicionários dinâmicos", "Depuração avançada", onClick = { navigate(SettingsDestination.Debug) }, divider = false)
        }
    }
}
