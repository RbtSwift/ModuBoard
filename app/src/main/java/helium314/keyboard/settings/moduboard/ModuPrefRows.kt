// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs
import kotlin.math.roundToInt

/** Incrementado depois de mudanças em massa (importar backup, trocar tema) para revalidar as linhas. */
val LocalModuRefresh = staticCompositionLocalOf { 0 }

fun applyPrefChange(context: Context, key: String) {
    runCatching { Settings.getInstance().onSharedPreferenceChanged(context.prefs(), key) }
    runCatching { KeyboardSwitcher.getInstance().setThemeNeedsReload() }
}

@Composable
fun PrefToggle(
    key: String,
    title: String,
    default: Boolean,
    subtitle: String? = null,
    enabled: Boolean = true,
    divider: Boolean = true,
    onChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val refresh = LocalModuRefresh.current
    var value by remember(key, refresh) { mutableStateOf(prefs.getBoolean(key, default)) }
    ModuToggleRow(title, subtitle, value, enabled, divider) { newValue ->
        value = newValue
        prefs.edit { putBoolean(key, newValue) }
        applyPrefChange(context, key)
        onChanged(newValue)
    }
}

@Composable
fun PrefScaleSlider(
    keys: List<String>,
    title: String,
    default: Float,
    subtitle: String? = null,
    range: ClosedFloatingPointRange<Float> = 0.8f..1.3f,
    steps: Int = 0,
    enabled: Boolean = true,
    divider: Boolean = true,
    resetLabel: String? = null,
    onReset: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val refresh = LocalModuRefresh.current
    var value by remember(keys, refresh) { mutableStateOf(prefs.getFloat(keys.first(), default)) }
    ModuSliderRow(
        title = title,
        subtitle = subtitle,
        value = value,
        range = range,
        steps = steps,
        valueLabel = { percentLabel(it * 100f) },
        onValueChange = { newValue ->
            value = newValue
            prefs.edit { keys.forEach { key -> putFloat(key, newValue) } }
            keys.forEach { applyPrefChange(context, it) }
        },
        enabled = enabled,
        divider = divider,
        resetLabel = resetLabel,
        onReset = onReset,
    )
}

@Composable
fun PrefFloatSlider(
    key: String,
    title: String,
    default: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    subtitle: String? = null,
    enabled: Boolean = true,
    divider: Boolean = true,
    valueLabel: (Float) -> String,
    onChanged: (Float) -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val refresh = LocalModuRefresh.current
    var value by remember(key, refresh) { mutableStateOf(prefs.getFloat(key, default)) }
    ModuSliderRow(title, subtitle, value, range, steps, valueLabel, enabled = enabled, divider = divider, onValueChange = { newValue ->
        value = newValue
        prefs.edit { putFloat(key, newValue) }
        applyPrefChange(context, key)
        onChanged(newValue)
    })
}

@Composable
fun PrefIntSlider(
    key: String,
    title: String,
    default: Int,
    range: IntRange,
    steps: Int = 0,
    subtitle: String? = null,
    enabled: Boolean = true,
    divider: Boolean = true,
    valueLabel: (Int) -> String,
    onChanged: (Int) -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val refresh = LocalModuRefresh.current
    var value by remember(key, refresh) { mutableStateOf(prefs.getInt(key, default)) }
    ModuSliderRow(
        title = title,
        subtitle = subtitle,
        value = value.toFloat(),
        range = range.first.toFloat()..range.last.toFloat(),
        steps = steps,
        valueLabel = { valueLabel(it.roundToInt()) },
        onValueChange = { newValue ->
            val intValue = newValue.roundToInt()
            value = intValue
            prefs.edit { putInt(key, intValue) }
            applyPrefChange(context, key)
            onChanged(intValue)
        },
        enabled = enabled,
        divider = divider,
    )
}

@Composable
fun PrefSelect(
    key: String,
    title: String,
    default: String,
    options: List<Pair<String, String>>,
    subtitle: String? = null,
    enabled: Boolean = true,
    divider: Boolean = true,
    onChanged: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val refresh = LocalModuRefresh.current
    var value by remember(key, refresh) { mutableStateOf(prefs.getString(key, default) ?: default) }
    ModuSelectRow(title, subtitle, value, options, onSelect = { newValue ->
        value = newValue
        prefs.edit { putString(key, newValue) }
        applyPrefChange(context, key)
        onChanged(newValue)
    }, enabled = enabled, divider = divider)
}

/** Preferência percentual baseada em escala 0..1 (ex.: sensibilidade do touchpad). */
@Composable
fun PrefPercent01(
    key: String,
    title: String,
    default: Float = 0.65f,
    range: ClosedFloatingPointRange<Float> = 0.1f..1f,
    subtitle: String? = null,
) {
    PrefFloatSlider(key, title, default, range, subtitle = subtitle, valueLabel = { percentLabel(it * 100f) })
}
