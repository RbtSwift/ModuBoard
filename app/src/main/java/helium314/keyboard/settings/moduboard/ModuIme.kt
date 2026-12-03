// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import helium314.keyboard.latin.utils.prefs

/**
 * Estado real do método de entrada no sistema.
 *
 * Tudo é derivado de [Context.getPackageName] (nunca de um pacote fixo do HeliBoard), então
 * funciona igual no build debug (sufixo `.debug`), no release e em flavors futuros.
 */
data class ModuImeStatus(
    val enabled: Boolean = false,
    val selected: Boolean = false,
    val activeLanguage: String = "Português (Brasil)",
    val layout: String = "QWERTY",
    val enabledLanguages: Int = 1,
) {
    /** Ativo no sistema = habilitado e escolhido como teclado atual. */
    val active: Boolean get() = enabled && selected
}

object ModuIme {
    private val _status = MutableStateFlow(ModuImeStatus())
    val status: StateFlow<ModuImeStatus> = _status.asStateFlow()

    /** Componente do serviço de IME declarado no AndroidManifest deste pacote. */
    fun serviceComponent(context: Context): ComponentName? {
        val intent = Intent("android.view.InputMethod").setPackage(context.packageName)
        val services = context.packageManager.queryIntentServices(intent, 0)
        val info = services.firstOrNull { it.serviceInfo?.packageName == context.packageName }?.serviceInfo
            ?: services.firstOrNull()?.serviceInfo
        return info?.let { ComponentName(it.packageName, it.name) }
    }

    fun isEnabled(context: Context): Boolean {
        val packageName = context.packageName
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        if (imm != null && imm.enabledInputMethodList.any { it.packageName == packageName }) return true
        // Fallback para aparelhos que atrasam a lista em cache do IMM.
        // Em targetSdk 34+ a leitura direta pode lançar SecurityException; nesse caso o IMM é a fonte.
        val enabled = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_INPUT_METHODS)
        }.getOrNull() ?: return false
        return enabled.split(':').any { entry -> entry.substringBefore('/').trim() == packageName }
    }

    fun isSelected(context: Context): Boolean {
        val current = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }.getOrNull() ?: return false
        if (current.substringBefore('/').trim() != context.packageName) return false
        val component = serviceComponent(context) ?: return true
        val servicePart = current.substringAfter('/', "")
        return when {
            servicePart.isBlank() -> true
            servicePart == component.className -> true
            else -> {
                // Alguns OEMs gravam o nome curto do serviço; confirmamos pelo IMM quando possível.
                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                val currentId = imm?.currentInputMethodInfo?.id
                currentId == null || currentId == current || currentId.substringBefore('/') == context.packageName
            }
        }
    }

    fun refresh(context: Context) {
        val enabled = isEnabled(context)
        val selected = isSelected(context)
        val info = subtypeInfo(context)
        _status.value = ModuImeStatus(
            enabled = enabled,
            selected = selected,
            activeLanguage = info.first,
            layout = info.second,
            enabledLanguages = info.third,
        )
    }

    private fun subtypeInfo(context: Context): Triple<String, String, Int> {
        var language = "Português (Brasil)"
        var layout = "QWERTY"
        var count = 1
        runCatching {
            val subtypes = helium314.keyboard.latin.utils.SubtypeSettings.getEnabledSubtypes(true)
            if (subtypes.isNotEmpty()) count = subtypes.size
            val current = runCatching {
                helium314.keyboard.latin.utils.SubtypeSettings.getSelectedSubtype(context.prefs())
            }.getOrNull() ?: runCatching {
                helium314.keyboard.latin.RichInputMethodManager.getInstance().currentSubtype.rawSubtype
            }.getOrNull() ?: subtypes.firstOrNull()
            if (current != null) {
                val locale = java.util.Locale.forLanguageTag(current.locale.replace('_', '-'))
                if (locale.language.isNotBlank()) {
                    language = locale.getDisplayName(locale).replaceFirstChar { it.uppercase() }
                }
                val extra = current.extraValue ?: ""
                layout = when {
                    extra.contains("AZERTY", true) -> "AZERTY"
                    extra.contains("QWERTZ", true) -> "QWERTZ"
                    extra.contains("COLEMAK", true) -> "Colemak"
                    extra.contains("DVORAK", true) -> "Dvorak"
                    else -> "QWERTY"
                }
            }
        }
        return Triple(language, layout, count)
    }
}

/**
 * Observa o estado do IME em tempo real. O diálogo nativo de escolha de teclado não dispara
 * `onResume`, então além do ciclo de vida assinamos os ajustes seguros e o foco da janela.
 */
@Composable
fun rememberImeStatus(): ModuImeStatus {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val status by ModuIme.status.collectAsState()

    DisposableEffect(context, view, lifecycle) {
        ModuIme.refresh(context)
        val handler = Handler(Looper.getMainLooper())
        val observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                ModuIme.refresh(context)
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.Secure.getUriFor(Settings.Secure.ENABLED_INPUT_METHODS), false, observer
            )
            context.contentResolver.registerContentObserver(
                Settings.Secure.getUriFor(Settings.Secure.DEFAULT_INPUT_METHOD), false, observer
            )
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) ModuIme.refresh(context)
        }
        lifecycle.addObserver(lifecycleObserver)
        val focusListener = android.view.ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus) ModuIme.refresh(context)
        }
        view.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)

        onDispose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
            lifecycle.removeObserver(lifecycleObserver)
            runCatching { view.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener) }
        }
    }
    return status
}

fun openImeSystemSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

fun showImePicker(context: Context) {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    runCatching { imm?.showInputMethodPicker() }
}

/** Quantidade de dicionários instalados em files/dicts/<locale>/, usada nos subtítulos dinâmicos. */
fun installedDictionaryCount(context: Context): Int = runCatching {
    helium314.keyboard.latin.utils.DictionaryInfoUtils.getCacheDirectories(context)
        .sumOf { dir -> dir.listFiles()?.count { it.isFile && it.name.endsWith(".dict", true) } ?: 0 }
}.getOrDefault(0)

/** Palavras reais do dicionário pessoal (provedor UserDictionary do Android). */
fun personalWordCount(context: Context): Int = runCatching {
    val cursor = context.contentResolver.query(
        android.provider.UserDictionary.Words.CONTENT_URI,
        arrayOf(android.provider.UserDictionary.Words._ID),
        null, null, null,
    )
    val count = cursor?.use { it.count } ?: 0
    count
}.getOrDefault(0)

@Composable
fun rememberDictionaryCount(): Int {
    val context = LocalContext.current
    return androidx.compose.runtime.remember(context) { installedDictionaryCount(context) }
}

@Composable
fun rememberPersonalWordCount(): Int {
    val context = LocalContext.current
    return androidx.compose.runtime.remember(context) { personalWordCount(context) }
}

/** Idioma persistido no onboarding (aplicado ao teclado quando o subtipo já existe). */
fun onboardingLanguage(context: Context): String =
    context.prefs().getString("modu_onboarding_language", "pt-BR") ?: "pt-BR"
