// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.moduboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import helium314.keyboard.keyboard.internal.keyboard_parser.floris.KeyCode
import helium314.keyboard.latin.LatinIME
import helium314.keyboard.latin.R
import helium314.keyboard.latin.utils.prefs

/**
 * Único componente customizado do IME: um slot acoplado no fluxo vertical, estritamente acima da
 * barra do teclado. Não sobrepõe teclas, não altera o dispatch de toque do teclado e informa sua
 * altura para o cálculo de insets do LatinIME.
 */
object ModuAiSlot {
    private const val PREF_MODULE = "modu_module_ai_assistant"
    private const val PREF_PROVIDER = "modu_ai_provider"
    private const val PREF_BASE_URL = "modu_ai_base_url"
    private const val PREF_KEY = "modu_ai_key"
    private const val PREF_MODEL = "modu_ai_model"
    private const val PREF_ACTIONS = "modu_ai_actions"

    private var ime: LatinIME? = null
    private var root: View? = null
    private var frame: ViewGroup? = null
    private var chips: LinearLayout? = null
    private var commandView: TextView? = null
    private var statusView: TextView? = null
    private var resultView: TextView? = null
    private var actionsView: View? = null

    private var shown = false
    private var capturing = false
    private var busy = false
    private var command = StringBuilder()
    private var result = ""
    private var lastSourceChars = 0
    private var lastHadSelection = false

    fun isModuleEnabled(context: Context): Boolean = context.prefs().getBoolean(PREF_MODULE, false)

    fun attach(ime: LatinIME, inputView: View) {
        this.ime = ime
        val frame = inputView.findViewById<ViewGroup>(R.id.main_keyboard_frame) ?: return
        this.frame = frame
        root?.let { old -> (old.parent as? ViewGroup)?.removeView(old) }
        val inflated = LayoutInflater.from(ime).inflate(R.layout.moduboard_ai_slot, frame, false)
        root = inflated
        frame.addView(inflated, 0)
        chips = inflated.findViewById(R.id.moduboard_ai_chips)
        commandView = inflated.findViewById(R.id.moduboard_ai_command)
        statusView = inflated.findViewById(R.id.moduboard_ai_status)
        resultView = inflated.findViewById(R.id.moduboard_ai_result)
        actionsView = inflated.findViewById(R.id.moduboard_ai_actions)
        inflated.findViewById<View>(R.id.moduboard_ai_close).setOnClickListener { close() }
        inflated.findViewById<View>(R.id.moduboard_ai_send).setOnClickListener { runFreeCommand() }
        inflated.findViewById<View>(R.id.moduboard_ai_replace).setOnClickListener { applyResult(replace = true) }
        inflated.findViewById<View>(R.id.moduboard_ai_insert).setOnClickListener { applyResult(replace = false) }
        inflated.findViewById<View>(R.id.moduboard_ai_copy).setOnClickListener { copyResult() }
        commandView?.setOnClickListener { startCapture() }
        rebuildChips()
        shown = false
        inflated.visibility = View.GONE
        updateCommandView()
        statusView?.visibility = View.GONE
        resultView?.visibility = View.GONE
        actionsView?.visibility = View.GONE
    }

    private val ModuleVisible: Boolean
        get() = runCatching { ime?.let { isModuleEnabled(it) } == true }.getOrDefault(false)

    /** Altura atual em pixels; usada pelo LatinIME para incluir o slot na região tocável. */
    fun getHeightPx(context: Context): Int {
        val view = root ?: return 0
        if (!shown || view.visibility != View.VISIBLE) return 0
        return if (view.height > 0) view.height else view.measuredHeight
    }

    fun isOpen(): Boolean = shown

    fun toggle() {
        val view = root ?: return
        if (!ModuleVisible) return
        shown = !shown
        view.visibility = if (shown) View.VISIBLE else View.GONE
        if (!shown) stopCapture()
        view.requestLayout()
        frame?.requestLayout()
        ime?.window?.window?.decorView?.requestLayout()
        ime?.updateInputViewShown()
    }

    fun close() {
        val view = root ?: return
        if (!shown) return
        shown = false
        stopCapture()
        view.visibility = View.GONE
        view.requestLayout()
        frame?.requestLayout()
        ime?.window?.window?.decorView?.requestLayout()
        ime?.updateInputViewShown()
    }

    fun detach() {
        root?.let { old -> (old.parent as? ViewGroup)?.removeView(old) }
        root = null
        frame = null
        chips = null
        commandView = null
        statusView = null
        resultView = null
        actionsView = null
        ime = null
        shown = false
        capturing = false
        busy = false
        command = StringBuilder()
        result = ""
    }

    /** Retorna true quando o código foi consumido pelo campo de comando do slot. */
    fun handleCodeInput(code: Int): Boolean {
        if (code == KeyCode.TOGGLE_AI_SLOT) {
            toggle()
            return true
        }
        if (!shown || !capturing) return false
        when {
            code == KeyCode.DELETE -> {
                if (command.isNotEmpty()) command.deleteCharAt(command.length - 1)
                updateCommandView()
                return true
            }
            code == '\n'.code -> {
                stopCapture()
                runFreeCommand()
                return true
            }
            code > 0 -> {
                command.appendCodePoint(code)
                updateCommandView()
                return true
            }
        }
        return false
    }

    private fun startCapture() {
        if (busy) return
        capturing = true
        commandView?.setBackgroundResource(R.drawable.moduboard_ai_field)
        setStatus("Digite o comando com o teclado abaixo e toque em Enviar")
        updateCommandView()
    }

    private fun stopCapture() {
        capturing = false
        updateCommandView()
    }

    private fun updateCommandView() {
        val view = commandView ?: return
        val hint = ime?.getString(R.string.modu_ai_command_hint) ?: "Peça algo à IA…"
        view.text = if (command.isEmpty()) hint else command.toString()
        view.alpha = if (command.isEmpty()) 0.7f else 1f
    }

    private fun setStatus(text: String?) {
        val view = statusView ?: return
        if (text.isNullOrBlank()) {
            view.visibility = View.GONE
        } else {
            view.visibility = View.VISIBLE
            view.text = text
        }
    }

    private fun rebuildChips() {
        val container = chips ?: return
        container.removeAllViews()
        val prefs = ime?.prefs() ?: return
        val context = ime ?: return
        actions(prefs).forEach { action ->
            val chip = TextView(context).apply {
                text = action.first
                textSize = 12.5f
                setPadding(dp(12), dp(5), dp(12), dp(5))
                setBackgroundResource(R.drawable.moduboard_ai_chip)
                isClickable = true
                isFocusable = false
                setOnClickListener { runAction(action.first, action.second) }
            }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
            params.marginEnd = dp(6)
            container.addView(chip, params)
        }
    }

    private fun dp(value: Int): Int =
        (value * (ime?.resources?.displayMetrics?.density ?: 1f)).toInt()

    private fun actions(prefs: SharedPreferences): List<Pair<String, String>> {
        val raw = prefs.getString(PREF_ACTIONS, "") ?: ""
        val defaults = listOf(
            "Corrigir" to "Corrija ortografia, acentuação e concordância mantendo o tom natural.",
            "Formalizar" to "Reescreva de forma educada, clara e profissional para e-mail ou trabalho.",
            "Resumir" to "Resuma o texto em uma frase direta preservando os pontos principais.",
            "Traduzir" to "Traduza o texto com naturalidade para o inglês mantendo a intenção original.",
        )
        if (raw.isBlank()) return defaults
        val parsed = raw.split('\u001F').mapNotNull { entry ->
            val parts = entry.split('\u001E')
            if (parts.size < 2) null else parts[0] to parts[1]
        }
        return parsed.ifEmpty { defaults }
    }

    private data class Source(val text: String, val chars: Int, val hadSelection: Boolean)

    private fun gatherSource(): Source {
        val connection = ime?.currentInputConnection ?: return Source("", 0, false)
        val selected = runCatching { connection.getSelectedText(0)?.toString() }.getOrNull()
        if (!selected.isNullOrBlank()) return Source(selected, selected.length, true)
        val before = runCatching { connection.getTextBeforeCursor(1200, 0)?.toString() }.getOrNull().orEmpty()
        val trimmed = before.trimEnd()
        if (trimmed.isEmpty()) return Source("", 0, false)
        val capped = if (trimmed.length > 700) trimmed.takeLast(700).substringAfter(' ', trimmed.takeLast(700)) else trimmed
        return Source(capped, capped.length, false)
    }

    private fun runAction(label: String, instruction: String) {
        if (busy) return
        val source = gatherSource()
        if (source.text.isBlank()) {
            setStatus("Nada para $label — digite ou selecione um texto")
            return
        }
        lastSourceChars = source.chars
        lastHadSelection = source.hadSelection
        val prompt = "$instruction\n\nTexto:\n${source.text}"
        dispatch(prompt, "IA · $label")
    }

    private fun runFreeCommand() {
        if (busy) return
        val prompt = command.toString().trim()
        if (prompt.isEmpty()) {
            setStatus("Digite um comando para a IA")
            startCapture()
            return
        }
        val source = gatherSource()
        lastSourceChars = source.chars
        lastHadSelection = source.hadSelection
        val fullPrompt = if (source.text.isBlank()) prompt else "$prompt\n\nTexto:\n${source.text}"
        dispatch(fullPrompt, "IA · comando")
    }

    private fun dispatch(prompt: String, label: String) {
        val context = ime ?: return
        val prefs = context.prefs()
        val key = prefs.getString(PREF_KEY, "") ?: ""
        if (key.isBlank()) {
            setStatus("Configure a chave de API do Assistente de IA nas configurações do ModuBoard")
            return
        }
        val provider = AiProvider.entries.firstOrNull {
            it.label == prefs.getString(PREF_PROVIDER, AiProvider.GEMINI.label)
        } ?: AiProvider.GEMINI
        val model = prefs.getString(PREF_MODEL, provider.defaultModel)?.takeIf { it.isNotBlank() } ?: provider.defaultModel
        val baseUrl = prefs.getString(PREF_BASE_URL, "") ?: ""
        busy = true
        setStatus("$label · consultando ${provider.label}…")
        resultView?.visibility = View.GONE
        actionsView?.visibility = View.GONE
        Thread {
            val response = ModuAiClient.complete(
                AiRequest(
                    provider = provider,
                    baseUrl = baseUrl,
                    apiKey = key,
                    model = model,
                    systemPrompt = "Você é o assistente de escrita do teclado ModuBoard. Responda apenas com o texto final, sem comentários, sem aspas e sem markdown.",
                    userPrompt = prompt,
                )
            )
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                busy = false
                if (response.success) {
                    result = response.content
                    resultView?.text = result
                    resultView?.visibility = View.VISIBLE
                    actionsView?.visibility = View.VISIBLE
                    setStatus("${provider.label} · ${response.latencyMs} ms")
                } else {
                    setStatus("Erro: ${response.error}")
                }
            }
        }.start()
    }

    private fun applyResult(replace: Boolean) {
        val connection = ime?.currentInputConnection ?: return
        if (result.isBlank()) return
        if (replace) {
            if (!lastHadSelection && lastSourceChars > 0) {
                runCatching { connection.deleteSurroundingText(lastSourceChars, 0) }
            }
            connection.commitText(result, 1)
            setStatus("Resultado substituído")
        } else {
            connection.commitText(result, 1)
            setStatus("Resultado inserido")
        }
        lastSourceChars = 0
        lastHadSelection = false
    }

    private fun copyResult() {
        val context = ime ?: return
        if (result.isBlank()) return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("ModuBoard IA", result))
        setStatus("Resultado copiado")
    }

    fun hasResult(): Boolean = result.isNotBlank() && !TextUtils.isEmpty(result)
}
