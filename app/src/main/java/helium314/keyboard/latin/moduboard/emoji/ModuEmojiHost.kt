// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.emoji

import android.content.Context
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.edit
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.R
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.moduboard.ModuBoardBridge
import helium314.keyboard.latin.moduboard.emoji.ModuEmojiIndex.skinIndex
import helium314.keyboard.latin.moduboard.theme.ModuThemeEngine
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs

/**
 * Monta o painel de emojis do Emojibase dentro de `main_keyboard_frame`, no lugar das
 * teclas, reaproveitando o cuidado da 1.0.2 com a barra de navegação.
 */
object ModuEmojiHost {
    private var panel: ModuEmojiPanel? = null
    private var host: ViewGroup? = null
    private val hiddenChildren = mutableListOf<Pair<View, Int>>()

    fun isOpen(): Boolean = panel != null

    /** Abre o painel; devolve `false` quando o teclado ainda não tem uma view viva. */
    fun open(): Boolean {
        val ime = ModuBoardBridge.ime ?: return false
        val inputView = ime.moduInputView as? ViewGroup ?: return false
        val frame = inputView.findViewById<ViewGroup>(R.id.main_keyboard_frame) ?: return false
        if (isOpen()) return true

        val context: Context = Settings.getCurrentContext()
        val colors = Settings.getValues().mColors
        val prefs = context.prefs()
        val dataset = ModuEmojiIndex.load(context)
        val skin = skinIndex(prefs.getString(Settings.PREF_EMOJI_SKIN_TONE, "") ?: "")
        val ui = ModuEmojiPanel(
            context = context,
            panelBackground = colors.get(ColorType.MAIN_BACKGROUND),
            keyBackground = colors.get(ColorType.KEY_BACKGROUND),
            textColor = colors.get(ColorType.KEY_TEXT),
            accent = ModuThemeEngine.accentOf(colors),
            dataset = dataset,
            recents = ModuEmojiRecents.load(context),
            initialSkin = skin,
            emojiScale = prefs.getFloat(Settings.PREF_EMOJI_FONT_SCALE, Defaults.PREF_EMOJI_FONT_SCALE),
            onClose = {
                close()
                KeyboardSwitcher.getInstance().resetKeyboardStateToAlphabet()
            },
            onCommit = { emoji ->
                ime.onTextInput(emoji)
                ModuEmojiRecents.add(context, emoji)
            },
            onDelete = { ime.sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) },
            onSkinChanged = { tone ->
                prefs.edit { putString(Settings.PREF_EMOJI_SKIN_TONE, tone) }
            },
        )

        panel = ui
        host = frame
        val height = frame.height.takeIf { it > 0 } ?: ViewGroup.LayoutParams.WRAP_CONTENT
        hideChild(frame, R.id.strip_container)
        // A view do teclado fica INVISIBLE (não GONE): o wrapper continua visível e a
        // região tocável do IME segue cobrindo toda a área do painel, inclusive a busca.
        hideChild(frame, R.id.keyboard_view, View.INVISIBLE)
        frame.addView(ui, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height))
        ui.fitToNavigationBar()
        if (prefs.getBoolean(Settings.PREF_SUGGEST_EMOJIS, Defaults.PREF_SUGGEST_EMOJIS)) {
            // sugestões de emojis ligadas: o painel já abre filtrado pela palavra atual
            val before = runCatching { ime.currentInputConnection?.getTextBeforeCursor(24, 0)?.toString() }.getOrNull()
            val word = before.orEmpty().takeLastWhile { it.isLetter() || it == '-' }
            if (word.length >= 2) ui.prefillSearch(word)
        }
        frame.requestLayout()
        return true
    }

    private fun hideChild(frame: ViewGroup, id: Int, visibility: Int = View.GONE) {
        val child = frame.findViewById<View>(id) ?: return
        hiddenChildren += child to child.visibility
        child.visibility = visibility
    }

    /** Remove o painel e devolve a área das teclas. */
    fun close() {
        panel?.let { view -> (view.parent as? ViewGroup)?.removeView(view) }
        panel = null
        hiddenChildren.forEach { (view, visibility) -> view.visibility = visibility }
        hiddenChildren.clear()
        host?.requestLayout()
        host = null
        (ModuBoardBridge.ime?.moduInputView as? ViewGroup)?.requestLayout()
    }

    fun detach() {
        close()
    }
}
