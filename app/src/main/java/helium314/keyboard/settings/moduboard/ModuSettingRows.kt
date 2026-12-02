// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import helium314.keyboard.settings.Setting
import helium314.keyboard.settings.SettingsActivity
import helium314.keyboard.settings.preferences.SwitchPreference

/**
 * Renderiza itens do catálogo do motor dentro de um cartão do ModuBoard. Cada
 * `Setting.Preference()` traz o controle certo (switch, slider, lista, editor) e grava
 * nas mesmas chaves usadas pelo teclado — nada de tela legada.
 */
@Composable
fun ModuPrefRows(keys: List<String>) {
    val container = runCatching { SettingsActivity.settingsContainer }.getOrNull()
    val settings: List<Setting> = keys.mapNotNull { key -> runCatching { container?.get(key) }.getOrNull() }
    if (settings.isEmpty()) {
        Text(
            text = "Nenhum ajuste disponível neste aparelho.",
            fontSize = 12.sp,
            color = moduColors().subtle,
            modifier = Modifier.padding(16.dp),
        )
        return
    }
    settings.forEachIndexed { index, setting ->
        key(setting.key) { setting.Preference() }
        if (index < settings.lastIndex) ModuDivider()
    }
}

/** Cartão com título + itens do catálogo do motor. */
@Composable
fun ModuSettingsGroup(title: String?, keys: List<String>) {
    val container = runCatching { SettingsActivity.settingsContainer }.getOrNull()
    val available = keys.filter { key -> runCatching { container?.get(key) }.getOrNull() != null }
    if (available.isEmpty()) return
    ModuGroup(title = title) { ModuPrefRows(available) }
}

/** Item avulso para preferências fora do catálogo (depuração e chaves do ModuBoard). */
@Composable
fun ModuSwitchSetting(
    name: String,
    key: String,
    default: Boolean,
    description: String? = null,
    showDivider: Boolean = true,
    onCheckedChange: (Boolean) -> Unit = {},
) {
    SwitchPreference(
        name = name,
        key = key,
        default = default,
        description = description,
        onCheckedChange = onCheckedChange,
    )
    if (showDivider) ModuDivider()
}

/** Grupo expansível usado na gaveta de Extras. */
@Composable
fun ModuExpandableGroup(
    title: String,
    subtitle: String,
    initiallyExpanded: Boolean = false,
    glyph: ModuGlyph = ModuGlyph.SLIDERS,
    content: @Composable () -> Unit,
) {
    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }
    val c = moduColors()
    ModuGroup {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ModuColoredDot(c.accent, glyph = glyph)
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                Text(subtitle, fontSize = 12.sp, color = c.subtle)
            }
            ModuGlyphIcon(
                if (expanded) ModuGlyph.CHEVRON_DOWN else ModuGlyph.CHEVRON_RIGHT,
                c.subtle,
                Modifier.size(16.dp),
                2.2.dp,
            )
        }
        if (expanded) {
            ModuDivider()
            content()
        }
    }
}
