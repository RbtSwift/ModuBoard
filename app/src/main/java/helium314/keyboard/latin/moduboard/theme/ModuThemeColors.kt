// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.theme

import android.content.Context
import android.content.res.TypedArray
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.view.View
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.common.Colors
import helium314.keyboard.latin.utils.darken
import helium314.keyboard.latin.utils.isBrightColor

/**
 * Traduz um [ModuTheme] para o `Colors` do HeliBoard: fundo do teclado (sólido
 * ou gradiente), forma/raio/borda/sombra das teclas, paleta de texto e dicas,
 * accent e rastro do swipe.
 *
 * Tudo o que o tema não redefine continua delegado ao [base], então teclas de
 * emoji, popups, clipboard e barras seguem funcionando como no HeliBoard.
 */
class ModuThemeColors(
    private val context: Context,
    private val base: Colors,
    val theme: ModuTheme,
) : Colors by base {

    private val density = context.resources.displayMetrics.density

    private val keyColor = theme.keyBackgroundInt
    private val functionalColor = theme.functionalKeyBackgroundInt
    private val background = theme.backgroundInt
    private val text = theme.textColorInt
    private val hint = theme.hintColorInt
    private val accent = theme.accentInt
    private val borderColor = theme.borderColorInt

    private fun dp(value: Float): Int = (value * density + 0.5f).toInt().coerceAtLeast(0)

    /** Converte dp em px, mas nunca abaixo de 1px quando há borda. */
    private fun strokePx(value: Float): Int = (value * density + 0.5f).toInt().coerceAtLeast(1)

    private val radiusDp: Float
        get() = when (theme.keyStyle) {
            ModuTheme.STYLE_PILL -> 24f
            ModuTheme.STYLE_FLAT -> 4f
            ModuTheme.STYLE_RETRO -> minOf(theme.cornerRadius.toFloat(), 6f)
            ModuTheme.STYLE_GLASS -> maxOf(theme.cornerRadius.toFloat(), 10f)
            else -> theme.cornerRadius.toFloat()
        }

    private val insetDp: Float
        get() = when (theme.gap) {
            ModuTheme.GAP_COMPACT -> 1f
            ModuTheme.GAP_ROOMY -> 4f
            else -> 2f
        }

    private val strokeDp: Float?
        get() = when (theme.keyStyle) {
            ModuTheme.STYLE_FLAT -> null
            ModuTheme.STYLE_RETRO -> 2f
            ModuTheme.STYLE_GLASS -> 1f
            else -> 1f
        }

    private fun fill(baseColor: Int): Int = when (theme.keyStyle) {
        ModuTheme.STYLE_GLASS -> (baseColor and 0x00FFFFFF) or (0x66 shl 24)
        else -> baseColor
    }

    private fun pressedFill(baseColor: Int): Int = when (theme.touchEffect) {
        ModuTheme.EFFECT_GLOW -> (accent and 0x00FFFFFF) or (0x55 shl 24)
        ModuTheme.EFFECT_POPUP -> blend(accent, baseColor, 0.55f)
        ModuTheme.EFFECT_MINIMAL -> if (theme.keyStyle == ModuTheme.STYLE_FLAT) baseColor else darkenSoft(baseColor)
        else -> if (isBrightColor(baseColor)) darkenSoft(baseColor) else lightenSoft(baseColor)
    }

    private fun pressedStroke(): Int? = when (theme.touchEffect) {
        ModuTheme.EFFECT_GLOW -> accent
        ModuTheme.EFFECT_MINIMAL -> null
        else -> strokeColor()
    }

    private fun strokeColor(): Int? = when (theme.keyStyle) {
        ModuTheme.STYLE_FLAT -> null
        ModuTheme.STYLE_GLASS -> (0xFFFFFFFF.toInt() and 0x00FFFFFF) or (0x44 shl 24)
        ModuTheme.STYLE_RETRO -> if (isBrightColor(keyColor)) darken(borderColor) else borderColor
        else -> borderColor
    }

    private fun blend(top: Int, bottom: Int, ratio: Float): Int {
        val r = (Color.red(top) * ratio + Color.red(bottom) * (1 - ratio)).toInt()
        val g = (Color.green(top) * ratio + Color.green(bottom) * (1 - ratio)).toInt()
        val b = (Color.blue(top) * ratio + Color.blue(bottom) * (1 - ratio)).toInt()
        return Color.rgb(r, g, b)
    }

    private fun darkenSoft(color: Int): Int = blend(Color.BLACK, color, 0.12f)

    private fun lightenSoft(color: Int): Int = blend(Color.WHITE, color, 0.14f)

    private fun shape(color: Int, stroke: Int?, strokeWidthDp: Float): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(color)
            if (stroke != null) setStroke(strokePx(strokeWidthDp), stroke)
        }

    private fun keyShape(color: Int, stroke: Int?, pressed: Boolean): Drawable {
        val shapeDrawable = shape(color, stroke, strokeDp ?: 1f)
        val withShadow = if (theme.shadow && !pressed) shadowed(shapeDrawable) else shapeDrawable
        return InsetDrawable(withShadow, dp(insetDp))
    }

    /** Relevo 3D sutil: uma cópia escura deslocada 1dp abaixo da tecla. */
    private fun shadowed(front: GradientDrawable): Drawable {
        val shadow = shape(blend(Color.BLACK, keyColor, 0.28f), null, 1f)
        val layers = LayerDrawable(arrayOf(shadow, front))
        layers.setLayerInset(0, 0, dp(1f), 0, 0)
        layers.setLayerInset(1, 0, 0, 0, dp(1f))
        return layers
    }

    private fun keyDrawable(fillColor: Int, pressedColor: Int, stroke: Int?, pressedStroke: Int?): Drawable =
        StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), keyShape(pressedColor, pressedStroke, true))
            addState(intArrayOf(), keyShape(fillColor, stroke, false))
        }

    override fun selectAndColorDrawable(attr: TypedArray, color: ColorType): Drawable = when (color) {
        ColorType.KEY_BACKGROUND, ColorType.MORE_SUGGESTIONS_WORD_BACKGROUND, ColorType.CLIPBOARD_SUGGESTION_BACKGROUND ->
            keyDrawable(fill(keyColor), pressedFill(keyColor), strokeColor(), pressedStroke())
        ColorType.FUNCTIONAL_KEY_BACKGROUND ->
            keyDrawable(fill(functionalColor), pressedFill(functionalColor), strokeColor(), pressedStroke())
        ColorType.SPACE_BAR_BACKGROUND ->
            keyDrawable(fill(keyColor), pressedFill(keyColor), strokeColor(), pressedStroke())
        ColorType.ACTION_KEY_BACKGROUND, ColorType.ACTION_KEY_POPUP_KEYS_BACKGROUND ->
            keyDrawable(accent, pressedFill(accent), strokeColor(), pressedStroke())
        else -> base.selectAndColorDrawable(attr, color)
    }

    override fun get(color: ColorType): Int = when (color) {
        ColorType.KEY_BACKGROUND, ColorType.MORE_SUGGESTIONS_WORD_BACKGROUND,
        ColorType.CLIPBOARD_SUGGESTION_BACKGROUND, ColorType.SPACE_BAR_BACKGROUND,
        ColorType.MORE_SUGGESTIONS_BACKGROUND, ColorType.KEY_PREVIEW_BACKGROUND -> keyColor
        ColorType.FUNCTIONAL_KEY_BACKGROUND, ColorType.EMOJI_SEARCH_BACKGROUND,
        ColorType.POPUP_KEYS_BACKGROUND, ColorType.AUTOFILL_BACKGROUND_CHIP,
        ColorType.GESTURE_PREVIEW -> functionalColor
        ColorType.KEY_TEXT, ColorType.FUNCTIONAL_KEY_TEXT, ColorType.KEY_ICON,
        ColorType.SUGGESTION_VALID_WORD, ColorType.SUGGESTION_TYPED_WORD,
        ColorType.SUGGESTED_WORD, ColorType.MORE_SUGGESTIONS_HINT,
        ColorType.EMOJI_KEY_TEXT, ColorType.EMOJI_SEARCH_TEXT, ColorType.TOOL_BAR_KEY,
        ColorType.POPUP_KEY_TEXT, ColorType.POPUP_KEY_ICON, ColorType.KEY_PREVIEW_TEXT,
        ColorType.ONE_HANDED_MODE_BUTTON, ColorType.CLIPBOARD_SUGGESTION_ICON -> text
        ColorType.KEY_HINT_TEXT -> hint
        ColorType.SPACE_BAR_TEXT -> hint
        ColorType.ACTION_KEY_BACKGROUND, ColorType.ACTION_KEY_POPUP_KEYS_BACKGROUND,
        ColorType.CLIPBOARD_PIN, ColorType.TOOL_BAR_KEY_ENABLED_BACKGROUND,
        ColorType.EMOJI_CATEGORY_SELECTED, ColorType.TOOL_BAR_EXPAND_KEY_BACKGROUND -> accent
        ColorType.GESTURE_TRAIL -> theme.trailColorInt
        ColorType.MAIN_BACKGROUND, ColorType.NAVIGATION_BAR -> background
        // com gradiente, a barra fica transparente para deixar o fundo aparecer
        ColorType.STRIP_BACKGROUND -> if (theme.gradient?.enabled == true) Color.TRANSPARENT else background
        ColorType.SHIFT_KEY_ICON -> if (base.accentShiftedIcon) accent else text
        else -> base.get(color)
    }

    override fun setBackground(view: View, color: ColorType) {
        when (color) {
            ColorType.MAIN_BACKGROUND -> view.background = keyboardBackground()
            // a barra superior também precisa da paleta do tema (o base usaria a cor nativa)
            ColorType.STRIP_BACKGROUND -> view.background = GradientDrawable().apply {
                setColor(if (theme.gradient?.enabled == true) Color.TRANSPARENT else background)
            }
            else -> base.setBackground(view, color)
        }
    }

    /** Fundo do teclado: cor sólida, gradiente linear (topo → base) ou radial. */
    fun keyboardBackground(): Drawable {
        val gradient = theme.gradient
        if (gradient != null && gradient.enabled) {
            val start = ModuThemeJson.parseColor(gradient.startColor) ?: background
            val end = ModuThemeJson.parseColor(gradient.endColor) ?: darkenSoft(background)
            return GradientDrawable(
                if (gradient.type == ModuThemeGradient.TYPE_RADIAL) GradientDrawable.Orientation.TL_BR
                else GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(start, end),
            ).apply {
                shape = GradientDrawable.RECTANGLE
                if (gradient.type == ModuThemeGradient.TYPE_RADIAL) {
                    gradientType = GradientDrawable.RADIAL_GRADIENT
                    gradientRadius = 1.4f * context.resources.displayMetrics.heightPixels
                }
            }
        }
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(background)
        }
    }
}
