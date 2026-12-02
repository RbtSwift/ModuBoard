// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.voice

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import helium314.keyboard.latin.utils.dpToPx

/**
 * Painel compacto de voz no estilo Adwaita do ModuBoard (destaque `#FF6EA0`).
 * Substitui a área das teclas enquanto a captura está aberta, com tempo
 * decorrido, visualizador de nível em tempo real e ações Cancelar/Concluir.
 */
class ModuVoicePanel(
    context: Context,
    private val background: Int,
    private val textColor: Int,
    /** Accent do tema ativo (Fase 8); substitui o rosa fixo. */
    private val accent: Int,
    private val onCancel: () -> Unit,
    private val onFinish: () -> Unit,
    private val onOpenSettings: () -> Unit,
) : LinearLayout(context) {

    /**
     * Reserva o espaço da barra de navegação embaixo do painel. O listener de insets nem
     * sempre é chamado dentro da janela do IME; o recurso do sistema serve de reserva.
     */
    fun fitToNavigationBar() {
        post {
            val fromInsets =
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                    rootWindowInsets?.getInsets(android.view.WindowInsets.Type.navigationBars())?.bottom ?: 0
                } else {
                    @Suppress("DEPRECATION") rootWindowInsets?.systemWindowInsetBottom ?: 0
                }
            val system = android.content.res.Resources.getSystem()
            val id = system.getIdentifier("navigation_bar_height", "dimen", "android")
            val fromResource = if (id > 0) system.getDimensionPixelSize(id) else 0
            setPadding(dp(18), dp(34), dp(18), dp(16) + maxOf(fromInsets, fromResource, dp(24)))
        }
    }

    private val titleView: TextView
    private val elapsedView: TextView
    private val statusView: TextView
    private val meter: LevelMeter
    private val cancelButton: TextView
    private val finishButton: TextView
    private val settingsButton: TextView

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_VERTICAL
        setBackgroundColor(background)
        setPadding(dp(18), dp(34), dp(18), dp(16))
        requestApplyInsets()

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleView = TextView(context).apply {
            text = "Voz Offline"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(accent)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            letterSpacing = 0.02f
        }
        elapsedView = TextView(context).apply {
            text = "0:00"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(textColor)
            alpha = 0.75f
        }
        header.addView(titleView, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(elapsedView)
        addView(header)

        statusView = TextView(context).apply {
            text = "Fale agora…"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTextColor(textColor)
            alpha = 0.7f
            setPadding(0, dp(2), 0, dp(10))
        }
        addView(statusView)

        meter = LevelMeter(context, accent).apply {
            visibility = VISIBLE
        }
        addView(meter, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46)))

        val actions = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.END
            setPadding(0, dp(12), 0, 0)
        }
        settingsButton = actionButton("Baixar modelo", filled = true).apply {
            visibility = GONE
            setOnClickListener { onOpenSettings() }
        }
        cancelButton = actionButton("Cancelar", filled = false).apply {
            setOnClickListener { onCancel() }
        }
        finishButton = actionButton("Concluir", filled = true).apply {
            setOnClickListener { onFinish() }
        }
        actions.addView(settingsButton)
        actions.addView(cancelButton)
        actions.addView(finishButton)
        addView(actions)
    }

    private fun dp(value: Int): Int = value.dpToPx(resources)

    private fun actionButton(label: String, filled: Boolean): TextView = TextView(context).apply {
        text = label
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
        gravity = Gravity.CENTER
        setPadding(dp(18), dp(9), dp(18), dp(9))
        setTextColor(if (filled) Color.WHITE else accent)
        background = GradientDrawable().apply {
            cornerRadius = dp(11).toFloat() * 2
            if (filled) setColor(accent) else {
                setColor(Color.TRANSPARENT)
                setStroke(dp(1).coerceAtLeast(2), accent)
            }
        }
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        params.marginStart = dp(8)
        layoutParams = params
    }

    // ---- estados do painel ----

    fun showListening() {
        statusView.text = "Fale agora…"
        statusView.visibility = VISIBLE
        meter.visibility = VISIBLE
        elapsedView.visibility = VISIBLE
        settingsButton.visibility = GONE
        cancelButton.visibility = VISIBLE
        finishButton.visibility = VISIBLE
        finishButton.isEnabled = true
        finishButton.alpha = 1f
    }

    fun updateLevel(level: Float) {
        meter.level = level
    }

    fun updateElapsed(millis: Int) {
        elapsedView.text = ModuSpeech.formatElapsed(millis)
    }

    fun showTranscribing() {
        statusView.text = "Transcrevendo…"
        meter.level = 0f
        meter.visibility = INVISIBLE
        settingsButton.visibility = GONE
        finishButton.isEnabled = false
        finishButton.alpha = 0.55f
        cancelButton.text = "Fechar"
    }

    fun showMessage(message: String) {
        statusView.text = message
        statusView.visibility = VISIBLE
        meter.visibility = INVISIBLE
        settingsButton.visibility = GONE
        finishButton.isEnabled = false
        finishButton.alpha = 0.55f
        cancelButton.text = "Fechar"
    }

    /** Estado em que ainda falta baixar o modelo: aviso com atalho para a configuração. */
    fun showMissingModel(modelTitle: String) {
        titleView.text = "Voz Offline"
        statusView.text = "Modelo “$modelTitle” não baixado. Baixe em Módulos para usar a voz local."
        statusView.visibility = VISIBLE
        elapsedView.visibility = GONE
        meter.visibility = INVISIBLE
        settingsButton.visibility = VISIBLE
        finishButton.visibility = GONE
        cancelButton.text = "Cancelar"
    }

    fun showPermissionNeeded() {
        statusView.text = "Permissão de microfone necessária. Conceda o acesso e toque no microfone de novo."
        meter.visibility = INVISIBLE
        settingsButton.visibility = GONE
        finishButton.visibility = GONE
        cancelButton.text = "Fechar"
    }

    /** Visualizador de nível: barras verticais simétricas em torno do centro. */
    private class LevelMeter(context: Context, color: Int) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        private val barCount = 28
        var level: Float = 0f
            set(value) {
                field = value.coerceIn(0f, 1f)
                invalidate()
            }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return
            val gap = w / barCount
            val barWidth = gap * 0.45f
            val centerY = h / 2f
            for (i in 0 until barCount) {
                // desenho simétrico: pico no centro, caudas nas pontas
                val distance = kotlin.math.abs(i - (barCount - 1) / 2f) / ((barCount - 1) / 2f)
                val shape = (1f - distance * 0.75f)
                val height = (h * 0.12f + h * 0.78f * level * shape).coerceAtMost(h)
                val left = i * gap + (gap - barWidth) / 2f
                canvas.drawRoundRect(
                    left,
                    centerY - height / 2f,
                    left + barWidth,
                    centerY + height / 2f,
                    barWidth / 2f,
                    barWidth / 2f,
                    paint,
                )
            }
        }
    }

}
