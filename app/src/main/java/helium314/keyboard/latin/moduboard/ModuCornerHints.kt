// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import helium314.keyboard.keyboard.Key
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.settings.Settings

/**
 * Desenha os rótulos discretos dos cantos nas teclas e realça o canto alvo
 * enquanto o dedo arrasta. Só roda com `moduboard_module_gestures` ativo.
 *
 * As cores vêm do tema atual do teclado (`mColors`), então Claro, Escuro e
 * AMOLED funcionam sem tabela própria: o texto usa `KEY_TEXT` com alfa suave e o
 * destaque usa o accent do ModuBoard.
 */
object ModuCornerHints {
    private const val HINT_ALPHA = 0x70
    private const val ACTIVE_BG_ALPHA = 0x33

    @JvmStatic
    fun draw(canvas: Canvas, key: Key, paint: Paint, activeCorner: Int) {
        if (!ModuCorners.enabled()) return
        if (key.isSpacer) return
        val letter = ModuCorners.letterFor(key.code, key.label)
        if (letter == '\u0000') return

        val width = key.drawWidth.toFloat()
        val height = key.height.toFloat()
        if (width <= 0f || height <= 0f) return

        val textSize = (height * 0.20f).coerceIn(8f, 15f)
        val margin = (height * 0.08f).coerceIn(2f, 6f)
        val showHints = ModuCorners.hintsVisible()
        val baseColor = Settings.getValues().mColors.get(ColorType.KEY_TEXT)
        // accent do tema ativo (Enter, Ctrl/Alt armados, rastro e destaques)
        val accent = Settings.getValues().mColors.get(ColorType.ACTION_KEY_BACKGROUND)
        val softColor = (baseColor and 0x00FFFFFF) or (HINT_ALPHA shl 24)

        paint.reset()
        paint.isAntiAlias = true
        paint.textSize = textSize

        for (corner in ModuCorners.NW..ModuCorners.SE) {
            val label = ModuCorners.labelFor(letter, corner) ?: continue
            val active = corner == activeCorner
            if (!showHints && !active) continue

            val atTop = corner == ModuCorners.NW || corner == ModuCorners.NE
            val atLeft = corner == ModuCorners.NW || corner == ModuCorners.SW
            val baseline = if (atTop) textSize + margin else height - margin
            paint.textAlign = if (atLeft) Paint.Align.LEFT else Paint.Align.RIGHT
            val x = if (atLeft) margin else width - margin

            if (active) {
                paint.setColor((accent and 0x00FFFFFF) or (ACTIVE_BG_ALPHA shl 24))
                val textWidth = paint.measureText(label)
                val left = if (atLeft) x - 2f else x - textWidth - 2f
                val top = baseline - textSize
                canvas.drawRoundRect(
                    RectF(left - 2f, top - 1f, left + textWidth + 4f, baseline + 2f),
                    4f, 4f, paint,
                )
                paint.setColor(accent)
            } else {
                paint.setColor(softColor)
            }
            canvas.drawText(label, x, baseline, paint)
        }
    }
}
