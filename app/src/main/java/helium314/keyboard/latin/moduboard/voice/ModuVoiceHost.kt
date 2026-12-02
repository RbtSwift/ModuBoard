// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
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
import kotlinx.coroutines.withContext

/**
 * Orquestra o fluxo do microfone offline: permissão → modelo → painel de captura
 * sobre o teclado → transcrição em `Dispatchers.IO` → `InputConnection.commitText`.
 */
object ModuVoiceHost {
    private var imeRef: WeakReference<LatinIME>? = null
    private var panel: ModuVoicePanel? = null
    private var recorder: ModuVoiceRecorder? = null
    private var panelHost: ViewGroup? = null
    private val hiddenChildren = mutableListOf<Pair<View, Int>>()
    private var scope: CoroutineScope? = null

    fun attach(ime: LatinIME) {
        imeRef = WeakReference(ime)
    }

    fun detach() {
        closePanel()
        imeRef = null
    }

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    /** Toque no microfone da barra superior. */
    fun onMicTapped(context: Context) {
        val ime = imeRef?.get() ?: return
        closePanel()
        val inputView = ime.moduInputView as? ViewGroup ?: return
        val model = ModuVoice.selectedModel(context)
        val panel = buildPanel(context)
        this.panel = panel
        attachPanel(inputView, panel)
        if (!ModuVoice.isDownloaded(context, model)) {
            panel.showMissingModel(model.title)
        } else if (!hasPermission(context)) {
            panel.showPermissionNeeded()
            requestPermission(context)
        } else {
            startCapture(panel)
        }
    }

    private fun buildPanel(context: Context): ModuVoicePanel {
        val colors = Settings.getValues().mColors
        return ModuVoicePanel(
            context = context,
            background = colors.get(ColorType.STRIP_BACKGROUND),
            textColor = colors.get(ColorType.KEY_TEXT),
            accent = helium314.keyboard.latin.moduboard.theme.ModuThemeEngine.accentOf(colors),
            onCancel = { closePanel() },
            onFinish = { finishCapture() },
            onOpenSettings = {
                closePanel()
                openVoiceSettings(context)
            },
        )
    }

    /**
     * O painel de gravação entra dentro do frame do teclado: esconder o frame inteiro
     * deixava o painel desenhado mas sem receber toque algum.
     */
    private fun attachPanel(inputView: ViewGroup, panel: ModuVoicePanel) {
        val frame = inputView.findViewById<ViewGroup>(R.id.main_keyboard_frame) ?: return
        panelHost = frame
        // mesma altura do teclado: o painel substitui as teclas sem cortar botões
        val height = frame.height.takeIf { it > 0 } ?: ViewGroup.LayoutParams.WRAP_CONTENT
        hideChild(frame, R.id.strip_container)
        hideChild(frame, R.id.keyboard_view_wrapper)
        frame.addView(
            panel,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height),
        )
        panel.fitToNavigationBar()
        frame.requestLayout()
    }

    private fun hideChild(frame: ViewGroup, id: Int) {
        val child = frame.findViewById<View>(id) ?: return
        hiddenChildren += child to child.visibility
        child.visibility = View.GONE
    }

    private fun startCapture(panel: ModuVoicePanel) {
        val context = Settings.getCurrentContext()
        val recorder = ModuVoiceRecorder(
            onLevel = { level -> panel.post { panel.updateLevel(level) } },
            onElapsed = { millis -> panel.post { panel.updateElapsed(millis) } },
        )
        if (!recorder.start()) {
            panel.showMessage("Não foi possível abrir o microfone")
            return
        }
        this.recorder = recorder
        panel.showListening()
    }

    private fun finishCapture() {
        val rec = recorder ?: return
        val panel = panel ?: return
        recorder = null
        val samples = rec.stopAndCollect()
        if (samples.isEmpty()) {
            panel.showMessage("Nenhum áudio capturado")
            return
        }
        val context = Settings.getCurrentContext()
        val model = ModuVoice.selectedModel(context)
        val language = ModuVoice.language(context)
        panel.showTranscribing()

        val scope = scope ?: CoroutineScope(SupervisorJob() + Dispatchers.Main).also { scope = it }
        scope.launch {
            val result = ModuWhisperEngine.transcribe(
                modelPath = ModuVoice.file(context, model).absolutePath,
                pcm = samples,
                language = language,
            )
            if (panel !== this@ModuVoiceHost.panel) return@launch
            result.fold(
                onSuccess = { raw ->
                    val inserted = ModuSpeech.withSmartSpacing(
                        ModuBoardBridge.textBeforeCursor(80),
                        raw,
                    )
                    if (inserted.isEmpty()) {
                        panel.showMessage("Nada reconhecido — tente falar mais perto do microfone")
                    } else {
                        ModuBoardBridge.commit(inserted)
                        closePanel()
                    }
                },
                onFailure = { error ->
                    panel.showMessage("Falha na transcrição: ${error.message ?: "erro desconhecido"}")
                },
            )
        }
    }

    /** Remove o painel, libera o microfone e devolve a área das teclas. */
    fun closePanel() {
        recorder?.cancel()
        recorder = null
        val inputView = imeRef?.get()?.moduInputView as? ViewGroup
        panel?.let { view ->
            (view.parent as? ViewGroup)?.removeView(view)
        }
        panel = null
        hiddenChildren.forEach { (view, visibility) -> view.visibility = visibility }
        hiddenChildren.clear()
        panelHost?.requestLayout()
        panelHost = null
        scope?.cancel()
        scope = null
        if (inputView != null) inputView.requestLayout()
    }

    private fun requestPermission(context: Context) {
        runCatching {
            context.startActivity(
                Intent(context, ModuVoicePermissionActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    private fun openVoiceSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(context, SettingsActivity::class.java)
                    .putExtra(SettingsActivity.EXTRA_MODUBOARD_SCREEN, SettingsActivity.MODUBOARD_SCREEN_MODULES)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}
