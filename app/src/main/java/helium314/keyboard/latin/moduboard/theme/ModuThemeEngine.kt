// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.theme

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.core.content.edit
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.common.Colors
import helium314.keyboard.latin.common.DynamicColors
import helium314.keyboard.latin.moduboard.ModuModules
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.settings.createPrefKeyForBooleanSettings
import helium314.keyboard.latin.utils.prefs

/**
 * Fase 8 — motor de temas do ModuBoard.
 *
 * Resolve o tema ativo (fábrica, do usuário ou importado), aplica geometria e
 * efeitos nas preferências do motor e envolve o `Colors` do HeliBoard num
 * [ModuThemeColors] que desenha fundo/gradiente, formato das teclas, bordas,
 * textos, dicas, accent e rastro do swipe.
 */
object ModuThemeEngine {

    private const val FALLBACK_ACCENT = 0xFFFF6EA0.toInt()

    // cache curto: typeface()/accent() são chamados a cada tecla desenhada
    @Volatile private var cacheValid = false
    @Volatile private var cacheId: String? = null
    @Volatile private var cacheNight = false
    @Volatile private var cacheTheme: ModuTheme? = null

    /* ---------------------------------------- resolução -------------------------------------- */

    /** Tema escolhido pelo usuário; `null` mantém o visual nativo do HeliBoard. */
    @JvmStatic
    fun activeTheme(context: Context): ModuTheme? {
        val id = ModuThemeStore.activeId(context)
        if (id == null) {
            cacheValid = false
            cacheTheme = null
            return null
        }
        val night = ModuThemeStore.isNight(context)
        if (cacheValid && cacheId == id && cacheNight == night) return cacheTheme
        val resolved = ModuThemes.builtInById(id, night)?.let {
            if (id == ModuThemes.BUILTIN_DYNAMIC) dynamicTheme(context, night) else it
        } ?: ModuThemeStore.list(context).firstOrNull { it.id == id }
        cacheId = id
        cacheNight = night
        cacheTheme = resolved
        cacheValid = true
        return resolved
    }

    @JvmStatic
    fun invalidateCache() {
        cacheValid = false
    }

    /** Tema ativo ou o padrão da fábrica — usado pela UI e pelas prévias. */
    @JvmStatic
    fun resolved(context: Context): ModuTheme =
        activeTheme(context) ?: ModuThemes.moduboard(ModuThemeStore.isNight(context))

    @JvmStatic
    fun isActive(context: Context, id: String): Boolean = ModuThemeStore.activeId(context) == id

    @JvmStatic
    fun wrap(context: Context, base: Colors): Colors {
        val theme = activeTheme(context) ?: return base
        return ModuThemeColors(context, base, theme)
    }

    /** Accent do tema ativo (ou o accent do motor quando nada foi escolhido). */
    @JvmStatic
    fun accent(context: Context): Int =
        activeTheme(context)?.accentInt ?: accentOf(Settings.getValues().mColors)

    @JvmStatic
    fun accentOf(colors: Colors): Int =
        runCatching { colors.get(ColorType.ACTION_KEY_BACKGROUND) }.getOrDefault(FALLBACK_ACCENT)

    @JvmStatic
    fun panelBackgroundOf(colors: Colors): Int =
        runCatching { colors.get(ColorType.STRIP_BACKGROUND) }.getOrDefault(0xFF1E1E1E.toInt())

    @JvmStatic
    fun panelTextOf(colors: Colors): Int =
        runCatching { colors.get(ColorType.KEY_TEXT) }.getOrDefault(0xFFF3F4F6.toInt())

    /** Escala do rastro do swipe (multiplicador do tema ativo). */
    @JvmStatic
    fun trailScale(): Float {
        val context = Settings.getCurrentContext() ?: return 1f
        return runCatching { activeTheme(context)?.trailWidth ?: 1f }.getOrDefault(1f)
    }

    /** Fonte das teclas definida pelo tema; `null` mantém a fonte nativa. */
    @JvmStatic
    fun typeface(): Typeface? {
        val context = Settings.getCurrentContext() ?: return null
        val style = runCatching { activeTheme(context)?.fontStyle }.getOrNull() ?: return null
        return runCatching {
            when (style) {
                ModuTheme.FONT_ROUNDED -> Typeface.create("sans-serif-rounded", Typeface.NORMAL)
                ModuTheme.FONT_MONO -> Typeface.MONOSPACE
                ModuTheme.FONT_BOLD -> Typeface.DEFAULT_BOLD
                else -> null
            }
        }.getOrNull()
    }

    /* ---------------------------------------- aplicação -------------------------------------- */

    /**
     * Aplica [theme]: guarda o tema do usuário em `filesDir/themes`, marca o id
     * ativo, propaga geometria/efeitos para as preferências do motor e recarrega
     * o teclado. Usado pela galeria, pelo estúdio e pela importação.
     */
    @JvmStatic
    fun apply(context: Context, theme: ModuTheme) {
        val safe = theme.sanitized()
        val stored = if (safe.builtin) {
            safe
        } else {
            ModuThemeStore.save(context, safe)
        }
        ModuThemeStore.setActiveId(context, stored.id)
        invalidateCache()

        val gapScale = when (safe.gap) {
            ModuTheme.GAP_COMPACT -> 0.6f
            ModuTheme.GAP_ROOMY -> 1.6f
            else -> 1f
        }
        context.prefs().edit {
            for (index in 0..3) {
                putFloat(createPrefKeyForBooleanSettings(Settings.PREF_KEY_GAP_SCALE_PREFIX, index, 2), gapScale)
            }
            putBoolean(Settings.PREF_THEME_KEY_BORDERS, safe.keyStyle != ModuTheme.STYLE_FLAT)
            putBoolean(Settings.PREF_POPUP_ON, safe.touchEffect != ModuTheme.EFFECT_MINIMAL)
        }
        reloadKeyboard()
    }

    /** Remove o tema ativo e volta ao comportamento nativo do HeliBoard. */
    @JvmStatic
    fun clear(context: Context) {
        ModuThemeStore.setActiveId(context, null)
        invalidateCache()
        reloadKeyboard()
    }

    @JvmStatic
    fun reloadKeyboard() {
        runCatching { KeyboardSwitcher.getInstance().setThemeNeedsReload() }
    }

    /* ---------------------------------------- dinâmico --------------------------------------- */

    /** Material Dinâmico: extrai as cores do papel de parede no Android 12+. */
    @JvmStatic
    fun dynamicTheme(context: Context, isNight: Boolean = ModuThemeStore.isNight(context)): ModuTheme {
        val placeholder = ModuThemes.dynamicPlaceholder(isNight)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return placeholder
        val colors = runCatching {
            DynamicColors(
                context,
                context.prefs().getString(Settings.PREF_THEME_STYLE, Defaults.PREF_THEME_STYLE) ?: Defaults.PREF_THEME_STYLE,
                context.prefs().getBoolean(Settings.PREF_THEME_KEY_BORDERS, Defaults.PREF_THEME_KEY_BORDERS),
                null,
            )
        }.getOrNull() ?: return placeholder
        fun hex(type: ColorType, fallback: String): String =
            runCatching { ModuThemeJson.toHex(colors.get(type)) }.getOrDefault(fallback)
        return placeholder.copy(
            background = hex(ColorType.MAIN_BACKGROUND, placeholder.background),
            keyBackground = hex(ColorType.KEY_BACKGROUND, placeholder.keyBackground),
            functionalKeyBackground = hex(ColorType.FUNCTIONAL_KEY_BACKGROUND, placeholder.functionalKeyBackground),
            textColor = hex(ColorType.KEY_TEXT, placeholder.textColor),
            hintColor = hex(ColorType.KEY_HINT_TEXT, placeholder.hintColor),
            accent = hex(ColorType.ACTION_KEY_BACKGROUND, placeholder.accent),
            borderColor = hex(ColorType.FUNCTIONAL_KEY_BACKGROUND, placeholder.borderColor),
            dark = isNight,
        )
    }

    /* ---------------------------------------- helpers --------------------------------------- */

    /** Tema de prévia para a galeria: resolve o dinâmico sem depender do tema ativo. */
    @JvmStatic
    fun previewTheme(context: Context, id: String, isNight: Boolean = ModuThemeStore.isNight(context)): ModuTheme =
        when (id) {
            ModuThemes.BUILTIN_DYNAMIC -> dynamicTheme(context, isNight)
            else -> ModuThemes.builtInById(id, isNight)
                ?: ModuThemeStore.list(context).firstOrNull { it.id == id }
                ?: ModuThemes.moduboard(isNight)
        }

    /** Nome legível do tema ativo para a tela Aparência. */
    @JvmStatic
    fun activeLabel(context: Context): String? = activeTheme(context)?.name

    /** Tamanho do key gap configurado pelo tema, para o seletor de geometria. */
    @JvmStatic
    fun gapScale(theme: ModuTheme): Float = when (theme.gap) {
        ModuTheme.GAP_COMPACT -> 0.6f
        ModuTheme.GAP_ROOMY -> 1.6f
        else -> 1f
    }

    /** Módulo de tema ligado? A Fase 8 não usa flag própria: sempre disponível. */
    fun enabled(context: Context): Boolean = true

    fun themeMode(context: Context): String =
        context.prefs().getString(ModuModules.THEME_MODE, "system") ?: "system"
}
