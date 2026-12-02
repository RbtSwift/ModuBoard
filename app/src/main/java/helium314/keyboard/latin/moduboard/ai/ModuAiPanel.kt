// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.ai

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.WindowInsets
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import helium314.keyboard.latin.utils.dpToPx

/**
 * Painel do Assistente de IA que substitui a área das teclas, no visual Adwaita do
 * ModuBoard (destaque `#FF6EA0`).
 *
 * O campo de comando livre não usa `EditText`: a janela do teclado não é focável, então
 * um campo real ali nunca receberia texto digitado. Em vez disso o painel troca a
 * prévia por um teclado compacto próprio, que escreve direto no comando.
 */
class ModuAiPanel(
    context: Context,
    private val panelBackground: Int,
    private val textColor: Int,
    /** Accent do tema ativo (Fase 8); substitui o rosa fixo. */
    private val accent: Int,
    private val onClose: () -> Unit,
    private val onQuickAction: (ModuAiAction) -> Unit,
    private val onPrompt: (ModuAiPrompt) -> Unit,
    private val onCommand: (String) -> Unit,
    private val onReplace: () -> Unit,
    private val onInsertBelow: () -> Unit,
    private val onCopy: () -> Unit,
    private val onPasteCommand: () -> String?,
) : LinearLayout(context) {

    private val errorColor = 0xFFE01B24.toInt()

    private val chipsScroll: HorizontalScrollView
    private val chipsRow: LinearLayout
    private val commandField: TextView
    private val commandRow: LinearLayout
    private val resultView: TextView
    private val resultScroll: ScrollView
    private val actionsRow: LinearLayout
    private val typingPad: LinearLayout
    private val tipView: TextView

    private val command = StringBuilder()
    private var shift = false
    private var hasResult = false

    init {
        orientation = VERTICAL
        setBackgroundColor(panelBackground)
        setPadding(dp(16), dp(32), dp(16), dp(10))
        // a janela do IME vai até a barra de navegação: sem isso os botões caem em cima
        // da área de gestos e o toque é do sistema, não do painel
        requestApplyInsets()

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(context).apply {
            text = "Assistente de IA"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(accent)
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.02f
        }
        val close = TextView(context).apply {
            text = "✕"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(textColor)
            alpha = 0.7f
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(2), dp(2), dp(2))
            contentDescription = "Fechar o assistente de IA"
            setOnClickListener { onClose() }
        }
        header.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(close)
        addView(header)

        tipView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            setTextColor(textColor)
            alpha = 0.6f
            setPadding(0, dp(1), 0, dp(8))
        }
        addView(tipView)

        chipsRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        chipsScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(chipsRow)
        }
        addView(chipsScroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)))

        commandRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, 0)
        }
        commandField = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(textColor)
            alpha = 0.75f
            text = "Instrução livre — toque para digitar"
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setBackground(rounded(dp(12), transparent = true))
            setOnClickListener { showTyping() }
            contentDescription = "Instrução livre para o assistente de IA"
        }
        val generate = actionButton("Gerar", filled = true) { submitCommand() }
        commandRow.addView(commandField, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(8)
        })
        commandRow.addView(generate)
        addView(commandRow)

        val body = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(0, dp(8), 0, 0)
        }
        addView(body, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        resultView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(textColor)
            setLineSpacing(dp(2).toFloat(), 1f)
            text = "Selecione um texto e escolha uma ação, ou escreva uma instrução livre."
        }
        resultScroll = ScrollView(context).apply {
            isFillViewport = true
            addView(resultView)
        }
        body.addView(resultScroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        typingPad = buildTypingPad(context)
        typingPad.visibility = GONE
        body.addView(typingPad, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        actionsRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            // alinhado à esquerda: o atalho de troca de teclado do sistema fica no
            // canto inferior direito e cobria o botão "Copiar"
            gravity = Gravity.START
            setPadding(0, dp(6), 0, 0)
            visibility = GONE
        }
        actionsRow.addView(actionButton("Substituir", filled = true) { onReplace() })
        actionsRow.addView(actionButton("Inserir abaixo", filled = false) { onInsertBelow() })
        actionsRow.addView(actionButton("Copiar", filled = false) { onCopy() })
        addView(actionsRow)
    }

    // ------------------------------------------------------------------ API do host

    /**
     * Reserva o espaço da barra de navegação embaixo do painel. O listener de insets nem
     * sempre é chamado dentro da janela do IME, então calculamos também pelo recurso do
     * sistema e usamos o maior valor encontrado.
     */
    fun fitToNavigationBar() {
        post {
            val fromInsets =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    rootWindowInsets?.getInsets(WindowInsets.Type.navigationBars())?.bottom ?: 0
                } else {
                    @Suppress("DEPRECATION") rootWindowInsets?.systemWindowInsetBottom ?: 0
                }
            val system = android.content.res.Resources.getSystem()
            val id = system.getIdentifier("navigation_bar_height", "dimen", "android")
            val fromResource = if (id > 0) system.getDimensionPixelSize(id) else 0
            setPadding(dp(16), dp(32), dp(16), dp(10) + maxOf(fromInsets, fromResource, dp(24)))
        }
    }

    fun setPrompts(quick: List<ModuAiAction>, prompts: List<ModuAiPrompt>) {
        chipsRow.removeAllViews()
        quick.forEach { action ->
            chipsRow.addView(chip(action.label) { onQuickAction(action) })
        }
        prompts.forEach { prompt ->
            chipsRow.addView(chip(prompt.label) { onPrompt(prompt) })
        }
    }

    fun setTip(text: String) {
        tipView.text = text
    }

    fun showLoading(label: String) {
        hasResult = false
        actionsRow.visibility = GONE
        resultView.setTextColor(textColor)
        resultView.alpha = 0.7f
        resultView.text = "Gerando com “$label”…"
        resultScroll.scrollTo(0, 0)
    }

    fun showResult(text: String) {
        hasResult = text.isNotBlank()
        resultView.alpha = 1f
        resultView.setTextColor(textColor)
        resultView.text = text
        actionsRow.visibility = if (hasResult) VISIBLE else GONE
        resultScroll.scrollTo(0, 0)
    }

    fun showError(message: String) {
        hasResult = false
        actionsRow.visibility = GONE
        resultView.alpha = 1f
        resultView.setTextColor(errorColor)
        resultView.text = message
        resultScroll.scrollTo(0, 0)
    }

    fun showNotice(message: String) {
        hasResult = false
        actionsRow.visibility = GONE
        resultView.alpha = 0.75f
        resultView.setTextColor(textColor)
        resultView.text = message
    }

    // ------------------------------------------------------------------ comando livre

    private fun showTyping() {
        chipsScroll.visibility = GONE
        commandRow.visibility = GONE
        resultScroll.visibility = GONE
        actionsRow.visibility = GONE
        typingPad.visibility = VISIBLE
        updateCommandView()
    }

    private fun hideTyping() {
        typingPad.visibility = GONE
        chipsScroll.visibility = VISIBLE
        commandRow.visibility = VISIBLE
        resultScroll.visibility = VISIBLE
        if (hasResult) actionsRow.visibility = VISIBLE
    }

    private fun submitCommand() {
        val text = command.toString().trim()
        hideTyping()
        if (text.isEmpty()) {
            showNotice("Escreva uma instrução para o assistente")
            return
        }
        onCommand(text)
    }

    private fun updateCommandView() {
        if (command.isEmpty()) {
            commandField.text = "Instrução livre — toque para digitar"
            commandField.alpha = 0.75f
        } else {
            commandField.text = command.toString()
            commandField.alpha = 1f
        }
    }

    private fun buildTypingPad(context: Context): LinearLayout {
        val pad = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(0, dp(4), 0, 0)
            setBackgroundColor(panelBackground)
        }
        val rows = listOf(
            listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
            listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
            listOf("⇧", "z", "x", "c", "v", "b", "n", "m", "⌫"),
            listOf(",", ".", "?", "!", "espaço", "Colar"),
        )
        rows.forEach { labels ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                setPadding(0, dp(2), 0, 0)
            }
            labels.forEach { label ->
                val weight = when (label) {
                    "espaço" -> 2.4f
                    "Colar" -> 1.4f
                    else -> 1f
                }
                row.addView(typingKey(label), LinearLayout.LayoutParams(0, dp(40), weight).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                })
            }
            pad.addView(row)
        }
        return pad
    }

    private fun typingKey(label: String): TextView = TextView(context).apply {
        text = if (label.length == 1 && shift) label.uppercase() else label
        setTextSize(TypedValue.COMPLEX_UNIT_SP, if (label.length == 1 || label == "⇧" || label == "⌫") 15f else 12.5f)
        setTextColor(textColor)
        gravity = Gravity.CENTER
        setBackground(rounded(dp(9), transparent = true))
        setOnClickListener {
            when (label) {
                "⇧" -> {
                    shift = !shift
                    rebuildTypingKeys()
                }
                "⌫" -> {
                    if (command.isNotEmpty()) command.deleteCharAt(command.length - 1)
                    updateCommandView()
                }
                "espaço" -> {
                    command.append(' ')
                    updateCommandView()
                }
                "Colar" -> {
                    onPasteCommand()?.takeIf { it.isNotBlank() }?.let { command.append(it) }
                    updateCommandView()
                }
                else -> {
                    command.append(if (shift) label.uppercase() else label)
                    if (shift) shift = false
                    updateCommandView()
                    rebuildTypingKeys()
                }
            }
        }
    }

    private fun rebuildTypingKeys() {
        for (rowIndex in 0 until typingPad.childCount) {
            val row = typingPad.getChildAt(rowIndex) as? LinearLayout ?: continue
            for (keyIndex in 0 until row.childCount) {
                val key = row.getChildAt(keyIndex) as? TextView ?: continue
                val label = key.text.toString()
                if (label.length == 1 && label.lowercase() != label.uppercase()) {
                    key.text = if (shift) label.uppercase() else label.lowercase()
                }
            }
        }
    }

    // ------------------------------------------------------------------ estilos

    private fun dp(value: Int): Int = value.dpToPx(resources)

    private fun rounded(radius: Int, transparent: Boolean): GradientDrawable = GradientDrawable().apply {
        cornerRadius = radius.toFloat() * 2
        if (transparent) {
            setColor((accent and 0x00FFFFFF) or 0x14000000)
            setStroke(dp(1), (accent and 0x00FFFFFF) or 0x55000000)
        } else {
            setColor(accent)
        }
    }

    private fun chip(label: String, action: () -> Unit): TextView = TextView(context).apply {
        text = label
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
        setTextColor(accent)
        gravity = Gravity.CENTER
        setPadding(dp(14), dp(8), dp(14), dp(8))
        setBackground(GradientDrawable().apply {
            cornerRadius = dp(14).toFloat() * 2
            setColor((accent and 0x00FFFFFF) or 0x18000000)
            setStroke(dp(1), (accent and 0x00FFFFFF) or 0x66000000)
        })
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { marginEnd = dp(6) }
    }

    private fun actionButton(label: String, filled: Boolean, action: () -> Unit): TextView = TextView(context).apply {
        text = label
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        gravity = Gravity.CENTER
        setPadding(dp(16), dp(9), dp(16), dp(9))
        setTextColor(if (filled) android.graphics.Color.WHITE else accent)
        setBackground(
            if (filled) rounded(dp(11), transparent = false) else GradientDrawable().apply {
                cornerRadius = dp(11).toFloat() * 2
                setColor(android.graphics.Color.TRANSPARENT)
                setStroke(dp(1).coerceAtLeast(2), accent)
            },
        )
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { marginStart = dp(8) }
    }

}
