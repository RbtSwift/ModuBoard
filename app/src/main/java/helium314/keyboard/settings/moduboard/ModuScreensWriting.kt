// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.SubtypeLocaleUtils.displayName
import helium314.keyboard.latin.utils.SubtypeLocaleUtils.getMainLayoutDisplayName
import helium314.keyboard.latin.utils.SubtypeSettings
import helium314.keyboard.latin.utils.locale
import helium314.keyboard.latin.utils.mainLayoutName
import helium314.keyboard.latin.utils.prefs
import java.util.Locale

/* -------------------------------------- Idiomas & Layouts ------------------------------------- */

@Composable
fun ModuLanguagesScreen(onBack: () -> Unit, onOpenFullLanguages: () -> Unit) {
    val ctx = LocalContext.current
    val c = moduColors()
    var tick by remember { mutableIntStateOf(0) }
    val prefs = ctx.prefs()
    val enabled = remember(tick) { SubtypeSettings.getEnabledSubtypes(true) }

    ModuScreen(
        title = "Idiomas & Layouts",
        subtitle = "Escrita e Idiomas",
        onBack = onBack,
    ) {
        ModuGroup(title = "Idiomas Ativos") {
            enabled.forEachIndexed { index, subtype ->
                val layout = subtype.mainLayoutName()?.let { getMainLayoutDisplayName(it) }
                ModuSwitchRow(
                    title = subtype.displayName(),
                    subtitle = layout ?: "Layout padrão",
                    checked = true,
                    onCheckedChange = { on ->
                        if (!on && enabled.size > 1 && SubtypeSettings.removeEnabledSubtype(ctx, subtype)) tick++
                    },
                    showDivider = index < enabled.size - 1,
                )
            }
        }

        ModuGroup(title = "Comportamento Multilíngue") {
            ModuActionRow(
                title = "Sugestões em todos os idiomas ativos",
                subtitle = "Automático no HeliBoard com ${enabled.size} idioma(s): prevê e corrige sem trocar de layout",
                onClick = { },
                leading = { ModuColoredDot(0xFF3584E4.toInt().let { androidx.compose.ui.graphics.Color(it) }, glyph = ModuGlyph.GLOBE) },
                showDivider = false,
            )
        }

        ModuGroup(title = "Adicionar Idioma") {
            val candidates = listOf(
                Locale.forLanguageTag("pt-BR"),
                Locale.forLanguageTag("en-US"),
                Locale.forLanguageTag("es-ES"),
            )
            val pending = candidates.filter { locale ->
                enabled.none { it.locale().language == locale.language && it.locale().country == locale.country }
            }
            if (pending.isEmpty()) {
                ModuNote("Todos os idiomas sugeridos já estão ativos.")
            } else {
                pending.forEachIndexed { index, locale ->
                    val subtype = SubtypeSettings.getResourceSubtypesForLocale(locale).firstOrNull()
                    val label = locale.getDisplayName(Locale.forLanguageTag("pt-BR"))
                        .replaceFirstChar { it.uppercase() }
                    ModuActionRow(
                        title = label,
                        subtitle = if (subtype != null) "Adicionar ao teclado" else "Dicionário indisponível",
                        onClick = {
                            if (subtype != null) {
                                SubtypeSettings.addEnabledSubtype(prefs, subtype)
                                tick++
                            }
                        },
                        leading = { ModuColoredDot(0xFF3584E4.toInt().let { androidx.compose.ui.graphics.Color(it) }, glyph = ModuGlyph.GLOBE) },
                        showDivider = index < pending.size - 1,
                    )
                }
            }
        }

        ModuPillButton(
            text = "Gerenciar idiomas e layouts (completo)",
            onClick = onOpenFullLanguages,
            filled = false,
            modifier = Modifier.fillMaxWidth(),
        )
        ModuNote("O gerenciador completo do HeliBoard permite criar subtipos por layout (QWERTY, Colemak, Dvorak) e adicionar idiomas que ainda não estão na lista rápida. Cor: ${c.accentText}.")
    }
}

/* -------------------------------------- Correção de texto ------------------------------------- */

@Composable
fun ModuCorrectionScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val suggestions = rememberBoolPref(Settings.PREF_SHOW_SUGGESTIONS, Defaults.PREF_SHOW_SUGGESTIONS)
    val autoCorrection = rememberBoolPref(Settings.PREF_AUTO_CORRECTION, Defaults.PREF_AUTO_CORRECTION)
    val autoCap = rememberBoolPref(Settings.PREF_AUTO_CAP, Defaults.PREF_AUTO_CAP)
    val doubleSpace = rememberBoolPref(Settings.PREF_KEY_USE_DOUBLE_SPACE_PERIOD, Defaults.PREF_KEY_USE_DOUBLE_SPACE_PERIOD)
    val blockOffensive = rememberBoolPref(Settings.PREF_BLOCK_POTENTIALLY_OFFENSIVE, Defaults.PREF_BLOCK_POTENTIALLY_OFFENSIVE)

    ModuScreen(title = "Correção de texto", subtitle = "Escrita e Idiomas", onBack = onBack) {
        ModuGroup(title = "Sugestões e Autocorreção") {
            ModuSwitchRow(
                title = "Mostrar barra de sugestões",
                subtitle = "Exibe previsões de palavras e atalhos acima das teclas",
                checked = suggestions.value,
                onCheckedChange = { suggestions.set(ctx, it) },
            )
            ModuSwitchRow(
                title = "Autocorreção",
                subtitle = "Corrige erros comuns ao pressionar a barra de espaço",
                checked = autoCorrection.value,
                onCheckedChange = { autoCorrection.set(ctx, it) },
            )
            ModuSwitchRow(
                title = "Bloquear palavras ofensivas",
                subtitle = "Oculta termos impróprios das sugestões automáticas",
                checked = blockOffensive.value,
                onCheckedChange = { blockOffensive.set(ctx, it) },
                showDivider = false,
            )
        }

        ModuGroup(title = "Formatação Automática") {
            ModuSwitchRow(
                title = "Capitalização automática",
                subtitle = "Ativa Shift no início de frases e após pontuação final",
                checked = autoCap.value,
                onCheckedChange = { autoCap.set(ctx, it) },
            )
            ModuSwitchRow(
                title = "Ponto final com espaço duplo",
                subtitle = "Tocar duas vezes na barra de espaço insere um ponto seguido de espaço",
                checked = doubleSpace.value,
                onCheckedChange = { doubleSpace.set(ctx, it) },
                showDivider = false,
            )
        }

        ModuNote(
            "Valores lidos e gravados direto nas preferências do motor " +
                "(show_suggestions, auto_correction, auto_cap, use_double_space_period, block_potentially_offensive)."
        )
    }
}

/* ----------------------------------------- Dicionários ---------------------------------------- */

@Composable
fun ModuDictionariesScreen(onBack: () -> Unit, onOpenPersonalDictionaries: () -> Unit) {
    val ctx = LocalContext.current
    val learn = rememberBoolPref(Settings.PREF_KEY_USE_PERSONALIZED_DICTS, Defaults.PREF_KEY_USE_PERSONALIZED_DICTS)

    ModuScreen(title = "Dicionários", subtitle = "Escrita e Idiomas", onBack = onBack) {
        ModuGroup(title = "Aprendizado") {
            ModuSwitchRow(
                title = "Aprender palavras digitadas",
                subtitle = "Salva novas palavras usadas com frequência para melhorar as previsões",
                checked = learn.value,
                onCheckedChange = { learn.set(ctx, it) },
                showDivider = false,
            )
        }

        ModuGroup(title = "Dicionário Pessoal") {
            ModuActionRow(
                title = "Abrir dicionário pessoal",
                subtitle = "Editar palavras, atalhos e idiomas do dicionário do ModuBoard",
                onClick = onOpenPersonalDictionaries,
                leading = { ModuCategoryIcon(ModuCategory.DICTIONARIES) },
                showDivider = false,
            )
        }

        ModuMemoryBackupCard()

        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModuPillButton(
                    text = "Gerenciar dicionários",
                    onClick = onOpenPersonalDictionaries,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        ModuNote("O editor é o do próprio motor: as palavras entram em use_personalized_dicts e nos dicionários de usuário por idioma.")
    }
}
