// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import helium314.keyboard.latin.settings.Settings

/* --------------------------------- Dicionários e Memória -------------------------------------- */

@Composable
fun ModuMemoryScreen(
    onBack: () -> Unit,
    onOpenPersonalDictionaries: () -> Unit,
    onOpenDictionaries: () -> Unit,
) {
    val ctx = LocalContext.current

    ModuScreen(title = "Dicionários e Memória", subtitle = "Módulos e Memória", onBack = onBack) {
        // Backup/restauração .modubackup (Fase 6)
        ModuMemoryBackupCard()

        ModuGroup(title = "Dicionário Pessoal") {
            ModuActionRow(
                title = "Abrir dicionário pessoal",
                subtitle = "Idioma, palavra, atalho, peso — salvar e excluir entradas",
                onClick = onOpenPersonalDictionaries,
                leading = { ModuCategoryIcon(ModuCategory.MEMORY) },
            )
            ModuDivider()
            ModuPrefRows(
                listOf(
                    Settings.PREF_KEY_USE_PERSONALIZED_DICTS,
                    Settings.PREF_ADD_TO_PERSONAL_DICTIONARY,
                ),
            )
        }

        ModuGroup(title = "Dicionários .dict") {
            ModuActionRow(
                title = "Gerenciar dicionários",
                subtitle = "Idiomas disponíveis, adicionar novo, interno/principal/adicionais, detalhes e remover",
                onClick = onOpenDictionaries,
                leading = { ModuColoredDot(Color(0xFF0D9488), glyph = ModuGlyph.BOOK) },
                showDivider = false,
            )
        }

        ModuSettingsGroup(
            "Privacidade",
            listOf(Settings.PREF_ALWAYS_INCOGNITO_MODE),
        )

        ModuSettingsGroup(
            "Backup completo",
            listOf("backup_restore"),
        )

        ModuNote(
            "O .modubackup guarda aprendizado, dicionário pessoal e preferências; os dicionários .dict " +
                "continuam gerenciados pelo motor e podem ser adicionados sem sair do app.",
        )
    }
}
