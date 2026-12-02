// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import helium314.keyboard.latin.LatinIME
import helium314.keyboard.latin.R
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.moduboard.ModuBoardBridge
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.settings.SettingsActivity
import java.lang.ref.WeakReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Orquestra o Assistente de IA sobre o teclado: captura a seleção (ou o texto antes do
 * cursor), abre o painel, chama o provedor em `Dispatchers.IO` e aplica o resultado no
 * campo ativo pelo `InputConnection`.
 */
object ModuAiHost {
    private const val MAX_SOURCE_CHARS = 4000
    private const val MAX_SELECTION_CHARS = 4000

    private var imeRef: WeakReference<LatinIME>? = null
    private var panel: ModuAiPanel? = null
    private var panelHost: ViewGroup? = null
    private val hiddenChildren = mutableListOf<Pair<View, Int>>()
    private var scope: CoroutineScope? = null

    private var source = ""
    private var fromSelection = false

    fun attach(ime: LatinIME) {
        imeRef = WeakReference(ime)
    }

    fun detach() {
        closePanel()
        imeRef = null
    }

    /** Toque no ícone ✨ da barra superior. */
    fun onAiTapped(context: Context) {
        val ime = imeRef?.get() ?: return
        if (panel != null) {
            closePanel()
            return
        }
        val inputView = ime.moduInputView as? ViewGroup ?: return

        val selection = ModuBoardBridge.selectedText(MAX_SELECTION_CHARS)?.takeIf { it.isNotBlank() }
        fromSelection = selection != null
        source = selection ?: ModuBoardBridge.textBeforeCursor(MAX_SOURCE_CHARS).orEmpty()

        val ui = buildPanel(context)
        panel = ui
        attachPanel(inputView, ui)

        ui.setPrompts(ModuAiAction.entries.toList(), ModuAi.loadPrompts(context))
        when {
            source.isNotBlank() -> ui.setTip(
                if (fromSelection) "Texto selecionado · ${source.length} caracteres"
                else "Lendo o texto antes do cursor · ${source.length} caracteres"
            )
            else -> ui.setTip("Nenhum texto no campo — descreva o que você quer gerar")
        }
        if (!ModuAi.hasCredentials(context)) {
            ui.showError("Configure o provedor e a API Key em Módulos → Assistente de IA para começar.")
        }
    }

    private fun buildPanel(context: Context): ModuAiPanel {
        val colors = Settings.getValues().mColors
        return ModuAiPanel(
            context = context,
            panelBackground = colors.get(ColorType.STRIP_BACKGROUND),
            textColor = colors.get(ColorType.KEY_TEXT),
            accent = helium314.keyboard.latin.moduboard.theme.ModuThemeEngine.accentOf(colors),
            onClose = { closePanel() },
            onQuickAction = { action -> run(action.label, action.instruction) },
            onPrompt = { prompt -> run(prompt.label, prompt.instruction) },
            onCommand = { command -> run(command.take(80), command) },
            onReplace = { applyResult(replace = true) },
            onInsertBelow = { applyResult(replace = false) },
            onCopy = { copyResult() },
            onPasteCommand = { readClipboard(context) },
        )
    }

    /**
     * O painel entra dentro do frame do teclado, escondendo só a barra de sugestões e as
     * teclas. Esconder o frame inteiro deixava o painel desenhado mas sem receber toque
     * (a janela do IME ficava sem uma view tocável em baixo).
     */
    private fun attachPanel(inputView: ViewGroup, ui: ModuAiPanel) {
        val frame = inputView.findViewById<ViewGroup>(R.id.main_keyboard_frame) ?: return
        panelHost = frame
        // altura do teclado antes de esconder as teclas: o painel ocupa exatamente a mesma
        // área, então o corpo do resultado rola e os botões nunca ficam cortados
        val height = frame.height.takeIf { it > 0 } ?: ViewGroup.LayoutParams.WRAP_CONTENT
        hideChild(frame, R.id.strip_container)
        hideChild(frame, R.id.keyboard_view_wrapper)
        frame.addView(
            ui,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height),
        )
        ui.fitToNavigationBar()
        frame.requestLayout()
    }

    private fun hideChild(frame: ViewGroup, id: Int) {
        val child = frame.findViewById<View>(id) ?: return
        hiddenChildren += child to child.visibility
        child.visibility = View.GONE
    }

    /** Gera a resposta para [label] com a instrução [instruction]. */
    fun run(label: String, instruction: String) {
        val ui = panel ?: return
        val context = Settings.getCurrentContext()
        val config = ModuAi.config(context)
        if (!ModuAi.hasCredentials(context)) {
            ui.showError("Configure o provedor e a API Key em Módulos → Assistente de IA.")
            return
        }
        ui.showLoading(label)
        val scope = scope ?: CoroutineScope(SupervisorJob() + Dispatchers.Main).also { scope = it }
        scope.launch {
            val result = ModuAiClient.complete(config, instruction, source)
            if (ui !== panel) return@launch
            result.fold(
                onSuccess = { text -> lastResult = text; ui.showResult(text) },
                onFailure = { error -> ui.showError(error.message ?: "Não foi possível gerar o texto") },
            )
        }
    }

    private var lastResult: String? = null

    private fun applyResult(replace: Boolean) {
        val text = lastResult?.takeIf { it.isNotBlank() } ?: return
        if (replace) {
            ModuBoardBridge.replaceCaptured(source, fromSelection, text)
        } else {
            ModuBoardBridge.insertBelow(source, fromSelection, text)
        }
        closePanel()
    }

    private fun copyResult() {
        val text = lastResult?.takeIf { it.isNotBlank() } ?: return
        val context = Settings.getCurrentContext()
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("ModuBoard IA", text))
        }
        panel?.showNotice("Texto copiado para a área de transferência")
    }

    private fun readClipboard(context: Context): String? = runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
    }.getOrNull()

    /** Remove o painel e devolve a área das teclas. */
    fun closePanel() {
        panel?.let { view -> (view.parent as? ViewGroup)?.removeView(view) }
        panel = null
        lastResult = null
        hiddenChildren.forEach { (view, visibility) -> view.visibility = visibility }
        hiddenChildren.clear()
        panelHost?.requestLayout()
        panelHost = null
        scope?.cancel()
        scope = null
        (imeRef?.get()?.moduInputView as? ViewGroup)?.let { it.requestLayout() }
    }

    /** Atalho "abrir configurações do módulo" usado quando falta configurar a chave. */
    fun openSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(context, SettingsActivity::class.java)
                    .putExtra(SettingsActivity.EXTRA_MODUBOARD_SCREEN, SettingsActivity.MODUBOARD_SCREEN_MODULES)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}
