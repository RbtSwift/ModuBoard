// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import helium314.keyboard.latin.BuildConfig
import helium314.keyboard.latin.DictionaryDumpBroadcastReceiver
import helium314.keyboard.latin.DictionaryFacilitator
import helium314.keyboard.latin.R
import helium314.keyboard.latin.settings.DebugSettings
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.IntentUtils
import helium314.keyboard.latin.utils.LayoutType
import helium314.keyboard.latin.utils.LayoutType.Companion.displayNameId
import helium314.keyboard.latin.utils.Log
import helium314.keyboard.latin.utils.getActivity
import helium314.keyboard.settings.Setting
import helium314.keyboard.settings.dialogs.LayoutPickerDialog
import helium314.keyboard.settings.preferences.SwitchPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/* --------------------------------------------- Extras ----------------------------------------- */

@Composable
fun ModuExtrasScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current

    ModuScreen(title = "Extras", subtitle = "Extras e Sobre · para power-users", onBack = onBack) {
        ModuNote(
            "Gaveta de ajustes avançados: layouts personalizados, teclas e comportamento do motor. " +
                "Nada aqui é necessário para o uso diário.",
        )

        /* ------------------------- 1. Layouts avançados ------------------------- */
        ModuExpandableGroup(
            title = "Layouts avançados e customizados",
            subtitle = "Layouts secundários, criação e exclusão de layout próprio",
            glyph = ModuGlyph.KEYBOARD,
            initiallyExpanded = true,
        ) {
            var showMainPicker by rememberSaveable { mutableStateOf(false) }
            val mainSetting = remember {
                Setting(ctx, Settings.PREF_LAYOUT_PREFIX + LayoutType.MAIN, LayoutType.MAIN.displayNameId) { }
            }
            ModuActionRow(
                title = "Layout personalizado",
                subtitle = "Criar, carregar, editar ou excluir um layout próprio",
                onClick = { showMainPicker = true },
                leading = { ModuColoredDot(Color(0xFF26A269), glyph = ModuGlyph.WRENCH) },
            )
            if (showMainPicker) {
                LayoutPickerDialog(
                    onDismissRequest = { showMainPicker = false },
                    setting = mainSetting,
                    layoutType = LayoutType.MAIN,
                )
            }
            ModuPrefRows(LayoutType.entries.filter { it != LayoutType.MAIN }.map { Settings.PREF_LAYOUT_PREFIX + it.name })
        }

        /* ------------------------- 2. Ajustes finos de teclas ------------------- */
        ModuExpandableGroup(
            title = "Ajustes finos de teclas",
            subtitle = "Dicas, pop-ups, TLD, moedas, timestamp e retorno ao alfabético",
            glyph = ModuGlyph.SLIDERS,
        ) {
            ModuSettingsGroup(
                "Dicas e Pop-ups",
                listOf(
                    Settings.PREF_SHOW_HINTS,
                    Settings.PREF_HINT_FONT_SCALE,
                    Settings.PREF_POPUP_KEYS_HINT_ORDER,
                    Settings.PREF_POPUP_KEYS_ORDER,
                    Settings.PREF_MORE_POPUP_KEYS,
                    Settings.PREF_REMOVE_REDUNDANT_POPUPS,
                    Settings.PREF_SHOW_POPUP_HINTS,
                    Settings.PREF_SHOW_TLD_POPUP_KEYS,
                    Settings.PREF_SHOW_DPAD_KEY,
                ),
            )
            ModuSettingsGroup(
                "Teclas Especiais",
                listOf(
                    Settings.PREF_CUSTOM_CURRENCY_KEY,
                    Settings.PREF_TIMESTAMP_FORMAT,
                    Settings.PREFS_LONG_PRESS_SYMBOLS_FOR_NUMPAD,
                    Settings.PREF_ENABLE_EMOJI_ALT_PHYSICAL_KEY,
                    Settings.PREF_ENABLE_HARDWARE_KEYBOARD,
                    Settings.PREF_URL_DETECTION,
                    Settings.PREF_CUSTOM_ICON_NAMES,
                    Settings.PREF_TOOLBAR_CUSTOM_KEY_CODES,
                ),
            )
            ModuSettingsGroup(
                "Depois de espaço, voltar ao alfabético",
                listOf(
                    Settings.PREF_ABC_AFTER_SYMBOL_SPACE,
                    Settings.PREF_ABC_AFTER_NUMPAD_SPACE,
                    Settings.PREF_ABC_AFTER_EMOJI,
                    Settings.PREF_ABC_AFTER_CLIP,
                ),
            )
            ModuNote(
                "Popup keys vêm de LocaleKeyboardInfos (Normal/Principal/Mais/Todas); " +
                    "os códigos/ícones personalizados valem para a barra superior.",
            )
        }

        /* ------------------------- 3. Motor e depuração ------------------------- */
        ModuExpandableGroup(
            title = "Motor e depuração",
            subtitle = "Sugestões de contatos/apps, biblioteca de gestos e ferramentas de debug",
            glyph = ModuGlyph.WRENCH,
        ) {
            ModuSettingsGroup(
                "Sugestões e Compatibilidade",
                listOf(
                    Settings.PREF_USE_CONTACTS,
                    Settings.PREF_USE_APPS,
                    Settings.PREF_EMOJI_MAX_SDK,
                    "load_gesture_library",
                ),
            )
            SwitchPreference(
                name = "Mostrar opções de depuração",
                key = DebugSettings.PREF_SHOW_DEBUG_SETTINGS,
                default = false,
            )
            ModuDivider()
            ModuSwitchSetting(
                name = "Modo de depuração",
                key = DebugSettings.PREF_DEBUG_MODE,
                default = Defaults.PREF_DEBUG_MODE,
                description = "Versão ${BuildConfig.VERSION_NAME} · requer reinício do teclado",
            )
            ModuSwitchSetting(
                name = "Mostrar informações de sugestões",
                key = DebugSettings.PREF_SHOW_SUGGESTION_INFOS,
                default = Defaults.PREF_SHOW_SUGGESTION_INFOS,
            )
            ModuSwitchSetting(
                name = "Forçar multitoque não distinto",
                key = DebugSettings.PREF_FORCE_NON_DISTINCT_MULTITOUCH,
                default = Defaults.PREF_FORCE_NON_DISTINCT_MULTITOUCH,
            )
            ModuSwitchSetting(
                name = "Prévia de deslize",
                key = DebugSettings.PREF_SLIDING_KEY_INPUT_PREVIEW,
                default = Defaults.PREF_SLIDING_KEY_INPUT_PREVIEW,
                showDivider = false,
            )
            DictionaryFacilitator.DYNAMIC_DICTIONARY_TYPES.forEach { type ->
                ModuActionRow(
                    title = "Exportar dicionário $type",
                    subtitle = "Envia o broadcast de dump do motor",
                    onClick = {
                        val intent = Intent(DictionaryDumpBroadcastReceiver.DICTIONARY_DUMP_INTENT_ACTION)
                        intent.setPackage(ctx.packageName)
                        intent.putExtra(DictionaryDumpBroadcastReceiver.DICTIONARY_NAME_KEY, type)
                        ctx.sendBroadcast(intent)
                    },
                    leading = { ModuColoredDot(Color(0xFF64748B), glyph = ModuGlyph.DOWNLOAD) },
                )
            }
        }
    }
}

/* ---------------------------------------------- Sobre ----------------------------------------- */

@Composable
fun ModuAboutScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = moduColors()
    val scope = rememberCoroutineScope()
    var savedMessage by remember { mutableStateOf<String?>(null) }
    val saveLog = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            runCatching {
                ctx.getActivity()?.contentResolver?.openOutputStream(uri)?.use { os ->
                    os.writer().use { writer ->
                        val logcat = Runtime.getRuntime().exec("logcat -d -b all *:W").inputStream
                            .use { it.reader().readText() }
                        val internal = Log.getLog().joinToString("\n")
                        writer.write(logcat + "\n\n" + internal)
                    }
                }
            }
            savedMessage = "Log salvo"
        }
    }

    ModuScreen(title = "Sobre", subtitle = "Extras e Sobre", onBack = onBack) {
        Surface(shape = RoundedCornerShape(24.dp), color = c.card, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_moduboard_icon),
                    contentDescription = "ModuBoard",
                    modifier = Modifier
                        .size(84.dp)
                        .background(Color.Transparent)
                        .padding(2.dp),
                )
                Text("ModuBoard", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.text)
                Text("Teclado Android do ecossistema ModuDock", fontSize = 12.5.sp, color = c.subtle)
                Text(
                    "Versão ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.accentText,
                )
            }
        }

        ModuGroup(title = "Licença") {
            ModuActionRow(
                title = "GNU GPL-3.0",
                subtitle = "Software livre, derivado do HeliBoard (GPL-3.0)",
                onClick = {
                    runCatching {
                        ctx.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.gnu.org/licenses/gpl-3.0.html")),
                        )
                    }
                },
                leading = { ModuColoredDot(Color(0xFF26A269), glyph = ModuGlyph.INFO) },
                showDivider = false,
            )
        }

        ModuGroup(title = "Créditos e Base do Projeto") {
            ModuActionRow(
                title = "HeliBoard",
                subtitle = "Chassi de teclado open-source mantido por Helium314 e colaboradores",
                onClick = {
                    runCatching {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Helium314/HeliBoard")))
                    }
                },
                leading = { ModuColoredDot(Color(0xFF3584E4), glyph = ModuGlyph.BOOK) },
            )
            ModuActionRow(
                title = "Emojibase",
                subtitle = "Nomes e tags de emojis em PT-BR e EN (MIT)",
                onClick = {
                    runCatching {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/milesj/emojibase")))
                    }
                },
                leading = { ModuColoredDot(Color(0xFFF59E0B), glyph = ModuGlyph.EMOJI) },
            )
            ModuActionRow(
                title = "GitHub do ModuBoard",
                subtitle = "Código-fonte, releases e issues",
                onClick = {
                    runCatching {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/RbtSwift/ModuBoard")))
                    }
                },
                leading = { ModuColoredDot(Color(0xFFFF6EA0), glyph = ModuGlyph.BLOCKS) },
                showDivider = false,
            )
        }

        ModuGroup(title = "Diagnóstico") {
            ModuActionRow(
                title = "Salvar log",
                subtitle = "Exporta o logcat e o log interno para um arquivo .txt",
                onClick = {
                    val date = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Calendar.getInstance().time)
                    val intent = IntentUtils.getResolvableTypeIntent(ctx, "text/plain")
                        .setAction(Intent.ACTION_CREATE_DOCUMENT)
                        .putExtra(Intent.EXTRA_TITLE, "ModuBoard_log_$date.txt")
                    saveLog.launch(intent)
                },
                leading = { ModuColoredDot(Color(0xFF64748B), glyph = ModuGlyph.DOWNLOAD) },
                showDivider = false,
            )
        }

        savedMessage?.let { ModuNote(it) }
    }
}
