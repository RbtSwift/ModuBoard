// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.theme

import android.content.Context
import androidx.core.content.edit
import helium314.keyboard.latin.moduboard.ModuModules
import helium314.keyboard.latin.utils.prefs
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Fase 8 — modelo portátil de tema do teclado (`.modutheme`).
 *
 * O arquivo é JSON puro com `formatVersion = 1` e carrega a paleta completa
 * (fundo, tecla normal, tecla funcional, texto, dicas, accent, borda), o
 * gradiente opcional, a geometria (estilo/raio/gap/sombra), a tipografia e os
 * efeitos de toque/rastro. É independente do motor do HeliBoard: o
 * [ModuThemeEngine] traduz o modelo para `Colors`, drawables e preferências.
 */
@Serializable
data class ModuThemeGradient(
    val enabled: Boolean = false,
    /** `linear` (topo → base) ou `radial` (centro → bordas). */
    val type: String = TYPE_LINEAR,
    val startColor: String = "#FF6EA0",
    val endColor: String = "#1E1E1E",
) {
    companion object {
        const val TYPE_LINEAR = "linear"
        const val TYPE_RADIAL = "radial"
        val TYPES = listOf(TYPE_LINEAR, TYPE_RADIAL)
    }
}

@Serializable
data class ModuTheme(
    val formatVersion: Int = FORMAT_VERSION,
    val id: String = "",
    val name: String = "Meu Tema",
    val author: String = "ModuBoard",
    val builtin: Boolean = false,
    /** Indica que a paleta foi pensada para fundo escuro (usada nas prévias). */
    val dark: Boolean = false,
    val background: String = "#FAFAFA",
    val keyBackground: String = "#FFFFFF",
    val functionalKeyBackground: String = "#E7EAF0",
    val textColor: String = "#1E1E1E",
    val hintColor: String = "#64748B",
    val accent: String = "#FF6EA0",
    val borderColor: String = "#D9DEE7",
    val gradient: ModuThemeGradient? = null,
    val keyStyle: String = STYLE_ROUNDED,
    /** Raio dos cantos em dp, de 0 (quadrado) a 24 (pílula). */
    val cornerRadius: Int = 8,
    val gap: String = GAP_STANDARD,
    val shadow: Boolean = false,
    val fontStyle: String = FONT_SANS,
    val touchEffect: String = EFFECT_DEFAULT,
    /** Vazio significa "usar o accent". */
    val trailColor: String = "",
    /** Multiplicador da espessura do rastro, de 0.5 a 2.0. */
    val trailWidth: Float = 1f,
) {
    val accentInt: Int
        get() = ModuThemeJson.parseColor(accent) ?: DEFAULT_ACCENT
    val backgroundInt: Int
        get() = ModuThemeJson.parseColor(background) ?: 0xFFFAFAFA.toInt()
    val keyBackgroundInt: Int
        get() = ModuThemeJson.parseColor(keyBackground) ?: 0xFFFFFFFF.toInt()
    val functionalKeyBackgroundInt: Int
        get() = ModuThemeJson.parseColor(functionalKeyBackground) ?: keyBackgroundInt
    val textColorInt: Int
        get() = ModuThemeJson.parseColor(textColor) ?: 0xFF1E1E1E.toInt()
    val hintColorInt: Int
        get() = ModuThemeJson.parseColor(hintColor) ?: textColorInt
    val borderColorInt: Int
        get() = ModuThemeJson.parseColor(borderColor) ?: textColorInt
    val trailColorInt: Int
        get() = ModuThemeJson.parseColor(trailColor) ?: accentInt

    /** Cor de fundo considerando o gradiente (primeira parada). */
    val effectiveBackgroundInt: Int
        get() = gradient?.takeIf { it.enabled }?.let {
            ModuThemeJson.parseColor(it.startColor) ?: backgroundInt
        } ?: backgroundInt

    /** Normaliza entradas inválidas e aplica limites seguros antes de desenhar. */
    fun sanitized(): ModuTheme {
        val safeGradient = gradient?.let { g ->
            val type = g.type.lowercase().takeIf { it in ModuThemeGradient.TYPES } ?: ModuThemeGradient.TYPE_LINEAR
            g.copy(
                type = type,
                startColor = ModuThemeJson.normalizeColor(g.startColor, "#FF6EA0"),
                endColor = ModuThemeJson.normalizeColor(g.endColor, "#1E1E1E"),
            )
        }
        return copy(
            formatVersion = if (formatVersion <= 0) FORMAT_VERSION else formatVersion,
            name = name.trim().ifBlank { "Meu Tema" }.take(60),
            author = author.trim().ifBlank { "ModuBoard" }.take(60),
            background = ModuThemeJson.normalizeColor(background, "#FAFAFA"),
            keyBackground = ModuThemeJson.normalizeColor(keyBackground, "#FFFFFF"),
            functionalKeyBackground = ModuThemeJson.normalizeColor(functionalKeyBackground, "#E7EAF0"),
            textColor = ModuThemeJson.normalizeColor(textColor, "#1E1E1E"),
            hintColor = ModuThemeJson.normalizeColor(hintColor, "#64748B"),
            accent = ModuThemeJson.normalizeColor(accent, "#FF6EA0"),
            borderColor = ModuThemeJson.normalizeColor(borderColor, "#D9DEE7"),
            gradient = safeGradient,
            keyStyle = keyStyle.lowercase().takeIf { it in STYLES } ?: STYLE_ROUNDED,
            cornerRadius = cornerRadius.coerceIn(0, 24),
            gap = gap.lowercase().takeIf { it in GAPS } ?: GAP_STANDARD,
            fontStyle = fontStyle.lowercase().takeIf { it in FONTS } ?: FONT_SANS,
            touchEffect = touchEffect.lowercase().takeIf { it in EFFECTS } ?: EFFECT_DEFAULT,
            trailColor = if (trailColor.isBlank()) "" else ModuThemeJson.normalizeColor(trailColor, accent),
            trailWidth = trailWidth.coerceIn(0.5f, 2f),
            builtin = builtin,
        )
    }

    fun toJson(): String = ModuThemeJson.encode(this)

    companion object {
        const val FORMAT_VERSION = 1

        const val STYLE_ROUNDED = "rounded"
        const val STYLE_FLAT = "flat"
        const val STYLE_PILL = "pill"
        const val STYLE_RETRO = "retro"
        const val STYLE_GLASS = "glass"
        val STYLES = listOf(STYLE_ROUNDED, STYLE_FLAT, STYLE_PILL, STYLE_RETRO, STYLE_GLASS)

        const val GAP_COMPACT = "compact"
        const val GAP_STANDARD = "standard"
        const val GAP_ROOMY = "roomy"
        val GAPS = listOf(GAP_COMPACT, GAP_STANDARD, GAP_ROOMY)

        const val FONT_SANS = "sans"
        const val FONT_ROUNDED = "rounded"
        const val FONT_MONO = "mono"
        const val FONT_BOLD = "bold"
        val FONTS = listOf(FONT_SANS, FONT_ROUNDED, FONT_MONO, FONT_BOLD)

        const val EFFECT_DEFAULT = "default"
        const val EFFECT_GLOW = "glow"
        const val EFFECT_POPUP = "popup"
        const val EFFECT_MINIMAL = "minimal"
        val EFFECTS = listOf(EFFECT_DEFAULT, EFFECT_GLOW, EFFECT_POPUP, EFFECT_MINIMAL)

        val DEFAULT_ACCENT = 0xFFFF6EA0.toInt()
    }
}

/** Serialização e validação tolerante de cores hexadecimais. */
object ModuThemeJson {
    const val EXTENSION = "modutheme"
    const val MIME = "application/octet-stream"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    /** Aceita `#RRGGBB`, `#AARRGGBB`, com ou sem `#`. Retorna null se inválido. */
    fun parseColor(value: String?): Int? {
        if (value == null) return null
        val body = value.trim().removePrefix("#")
        if (body.length != 6 && body.length != 8) return null
        if (body.any { !it.isDigit() && it.lowercaseChar() !in 'a'..'f' }) return null
        val parsed = body.toLongOrNull(16) ?: return null
        return if (body.length == 6) (0xFF000000L or parsed).toInt() else parsed.toInt()
    }

    fun normalizeColor(value: String, fallback: String): String {
        val parsed = parseColor(value) ?: parseColor(fallback) ?: ModuTheme.DEFAULT_ACCENT
        return toHex(parsed)
    }

    /** Mantém o arquivo legível: `#RRGGBB` quando opaco, `#AARRGGBB` quando há alfa. */
    fun toHex(color: Int): String {
        val alpha = (color ushr 24) and 0xFF
        return if (alpha == 0xFF) "#%06X".format(color and 0xFFFFFF) else "#%08X".format(color)
    }

    fun encode(theme: ModuTheme): String = json.encodeToString(theme.sanitized())

    /** Retorna null quando o arquivo não é um `.modutheme` válido. */
    fun decode(text: String): ModuTheme? =
        runCatching { json.decodeFromString<ModuTheme>(text) }.getOrNull()?.sanitized()
            ?.takeIf { it.formatVersion <= ModuTheme.FORMAT_VERSION }

    /** Slug ASCII para nomes de arquivo (`Cópia` → `copia`), sem acentos nem espaços. */
    fun slug(text: String): String {
        val normalized = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()
        val builder = StringBuilder()
        var lastDash = false
        for (ch in normalized) {
            when {
                ch in 'a'..'z' || ch in '0'..'9' -> {
                    builder.append(ch)
                    lastDash = false
                }
                !lastDash && builder.isNotEmpty() -> {
                    builder.append('-')
                    lastDash = true
                }
            }
        }
        return builder.toString().trim('-')
    }

    fun fileName(theme: ModuTheme): String =
        "${slug(theme.name).ifBlank { "modu-theme" }}.$EXTENSION"
}

/** Galeria enxuta de fábrica: quatro temas prontos, sem arquivos no disco. */
object ModuThemes {
    const val BUILTIN_MODUBOARD = "moduboard"
    const val BUILTIN_AMOLED = "amoled"
    const val BUILTIN_MINIMAL = "minimal"
    const val BUILTIN_DYNAMIC = "dynamic"

    val BUILTIN_IDS = listOf(BUILTIN_MODUBOARD, BUILTIN_AMOLED, BUILTIN_MINIMAL, BUILTIN_DYNAMIC)

    fun builtIn(isNight: Boolean): List<ModuTheme> = listOf(
        moduboard(isNight),
        amoled(),
        minimal(isNight),
        dynamicPlaceholder(isNight),
    )

    fun builtInById(id: String, isNight: Boolean): ModuTheme? = builtIn(isNight).firstOrNull { it.id == id }

    fun moduboard(isNight: Boolean) = if (isNight) ModuTheme(
        id = BUILTIN_MODUBOARD,
        name = "ModuBoard Padrão",
        author = "ModuBoard",
        builtin = true,
        dark = true,
        background = "#1E1E1E",
        keyBackground = "#2A2A2A",
        functionalKeyBackground = "#333333",
        textColor = "#F3F4F6",
        hintColor = "#9CA3AF",
        accent = "#FF6EA0",
        borderColor = "#3A3A3A",
        keyStyle = ModuTheme.STYLE_ROUNDED,
        cornerRadius = 9,
        gap = ModuTheme.GAP_STANDARD,
        shadow = false,
    ) else ModuTheme(
        id = BUILTIN_MODUBOARD,
        name = "ModuBoard Padrão",
        author = "ModuBoard",
        builtin = true,
        dark = false,
        background = "#FAFAFA",
        keyBackground = "#FFFFFF",
        functionalKeyBackground = "#E7EAF0",
        textColor = "#1E1E1E",
        hintColor = "#64748B",
        accent = "#FF6EA0",
        borderColor = "#D9DEE7",
        keyStyle = ModuTheme.STYLE_ROUNDED,
        cornerRadius = 9,
        gap = ModuTheme.GAP_STANDARD,
        shadow = false,
    )

    fun amoled() = ModuTheme(
        id = BUILTIN_AMOLED,
        name = "AMOLED Preto Puro",
        author = "ModuBoard",
        builtin = true,
        dark = true,
        background = "#000000",
        keyBackground = "#0A0A0A",
        functionalKeyBackground = "#141414",
        textColor = "#F5F5F5",
        hintColor = "#8A8A8A",
        accent = "#FF6EA0",
        borderColor = "#1C1C1C",
        keyStyle = ModuTheme.STYLE_ROUNDED,
        cornerRadius = 7,
        gap = ModuTheme.GAP_STANDARD,
        shadow = false,
    )

    fun minimal(isNight: Boolean) = ModuTheme(
        id = BUILTIN_MINIMAL,
        name = "Minimal Sem Bordas",
        author = "ModuBoard",
        builtin = true,
        dark = isNight,
        background = if (isNight) "#121212" else "#FFFFFF",
        keyBackground = if (isNight) "#1C1C1C" else "#F2F3F5",
        functionalKeyBackground = if (isNight) "#242424" else "#E8EAED",
        textColor = if (isNight) "#F2F2F2" else "#1B1B1B",
        hintColor = if (isNight) "#8C8C8C" else "#6B7280",
        accent = "#FF6EA0",
        borderColor = if (isNight) "#1C1C1C" else "#F2F3F5",
        keyStyle = ModuTheme.STYLE_FLAT,
        cornerRadius = 6,
        gap = ModuTheme.GAP_COMPACT,
        shadow = false,
        touchEffect = ModuTheme.EFFECT_MINIMAL,
    )

    /** Prévia do Material Dinâmico antes de resolver as cores do sistema. */
    fun dynamicPlaceholder(isNight: Boolean) = ModuTheme(
        id = BUILTIN_DYNAMIC,
        name = "Material Dinâmico",
        author = "Android 12+",
        builtin = true,
        dark = isNight,
        background = if (isNight) "#141218" else "#FEF7FF",
        keyBackground = if (isNight) "#211F26" else "#F3EDF7",
        functionalKeyBackground = if (isNight) "#4A4458" else "#E8DEF8",
        textColor = if (isNight) "#E6E0E9" else "#1D1B20",
        hintColor = if (isNight) "#CAC4D0" else "#49454F",
        accent = if (isNight) "#D0BCFF" else "#6750A4",
        borderColor = if (isNight) "#49454F" else "#CAC4D0",
        keyStyle = ModuTheme.STYLE_ROUNDED,
        cornerRadius = 12,
        gap = ModuTheme.GAP_STANDARD,
    )
}

/** Armazenamento local dos temas do usuário, em `filesDir/themes` (arquivos .modutheme). */
object ModuThemeStore {
    const val PREF_ACTIVE_THEME = "moduboard_theme_id"

    fun dir(context: Context): File = File(context.filesDir, "themes").apply { mkdirs() }

    fun list(context: Context): List<ModuTheme> =
        dir(context).listFiles()
            ?.filter { it.isFile && it.name.endsWith(".${ModuThemeJson.EXTENSION}") }
            ?.mapNotNull { file -> runCatching { ModuThemeJson.decode(file.readText()) }.getOrNull() }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()

    fun save(context: Context, theme: ModuTheme): ModuTheme {
        val safe = theme.sanitized()
        val id = safe.id.ifBlank { uniqueId(context, safe.name) }
        val stored = safe.copy(id = id, builtin = false)
        File(dir(context), "$id.${ModuThemeJson.EXTENSION}").writeText(ModuThemeJson.encode(stored))
        return stored
    }

    fun delete(context: Context, id: String): Boolean {
        val file = File(dir(context), "$id.${ModuThemeJson.EXTENSION}")
        val deleted = file.exists() && file.delete()
        if (deleted && activeId(context) == id) setActiveId(context, null)
        return deleted
    }

    fun uniqueId(context: Context, name: String): String {
        val base = ModuThemeJson.slug(name).ifBlank { "tema" }
        val taken = dir(context).listFiles()?.map { it.nameWithoutExtension }?.toSet() ?: emptySet()
        if (base !in taken) return base
        var i = 2
        while ("$base-$i" in taken) i++
        return "$base-$i"
    }

    fun activeId(context: Context): String? =
        context.prefs().getString(PREF_ACTIVE_THEME, null)?.takeIf { it.isNotBlank() }

    fun setActiveId(context: Context, id: String?) {
        context.prefs().edit { if (id == null) remove(PREF_ACTIVE_THEME) else putString(PREF_ACTIVE_THEME, id) }
    }

    fun isNight(context: Context): Boolean {
        val mode = context.prefs().getString(ModuModules.THEME_MODE, "system")
        return when (mode) {
            "light" -> false
            "dark" -> true
            else -> (context.resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        }
    }
}
