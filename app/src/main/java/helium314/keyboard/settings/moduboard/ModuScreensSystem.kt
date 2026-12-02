// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.core.content.edit
import helium314.keyboard.keyboard.KeyboardActionListener
import helium314.keyboard.latin.BuildConfig
import helium314.keyboard.latin.R
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.IntentUtils
import helium314.keyboard.latin.utils.JniUtils
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.preferences.backupLauncher
import helium314.keyboard.settings.preferences.restoreLauncher
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/* ------------------------------------------ Preferências -------------------------------------- */

@Composable
fun ModuPreferencesScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val vibrate = rememberBoolPref(Settings.PREF_VIBRATE_ON, Defaults.PREF_VIBRATE_ON)
    val duration = rememberIntPref(Settings.PREF_VIBRATION_DURATION_SETTINGS, 18)
    val sound = rememberBoolPref(Settings.PREF_SOUND_ON, Defaults.PREF_SOUND_ON)
    val popup = rememberBoolPref(Settings.PREF_POPUP_ON, Defaults.PREF_POPUP_ON)
    val gesture = rememberBoolPref(Settings.PREF_GESTURE_INPUT, Defaults.PREF_GESTURE_INPUT)
    val prefs = ctx.prefs()
    val spaceSwipe = rememberStringPref(
        Settings.PREF_SPACE_HORIZONTAL_SWIPE,
        Defaults.PREF_SPACE_HORIZONTAL_SWIPE,
    )
    val trackpadOn = spaceSwipe == KeyboardActionListener.SwipeAction.MOVE_CURSOR.name
    val durationDisplay = if (duration.value > 0) duration.value else 18

    ModuScreen(title = "Preferências", subtitle = "Preferências e Sistema", onBack = onBack) {
        ModuGroup(title = "Retorno Tátil e Sonoro") {
            ModuSwitchRow(
                title = "Vibrar ao tocar nas teclas",
                subtitle = "Retorno háptico sutil a cada toque",
                checked = vibrate.value,
                onCheckedChange = { vibrate.set(ctx, it) },
            )
            ModuSliderRow(
                title = "Intensidade da vibração",
                subtitle = "Duração do pulso háptico em milissegundos",
                value = durationDisplay.toFloat(),
                valueRange = 0f..60f,
                steps = 11,
                valueLabel = "${durationDisplay}ms",
                enabled = vibrate.value,
                onValueChange = { duration.set(ctx, it.toInt(), commit = false) },
                onValueChangeFinished = { duration.set(ctx, duration.value) },
                minLabel = "0ms",
                maxLabel = "60ms",
            )
            ModuSwitchRow(
                title = "Som ao pressionar teclas",
                subtitle = "Reproduz o clique acústico do sistema ao digitar",
                checked = sound.value,
                onCheckedChange = { sound.set(ctx, it) },
            )
            ModuSwitchRow(
                title = "Pop-up ao pressionar tecla",
                subtitle = "Mostra o caractere ampliado acima do dedo durante o toque",
                checked = popup.value,
                onCheckedChange = { popup.set(ctx, it) },
                showDivider = false,
            )
        }

        ModuGroup(title = "Gestos de Deslizar") {
            ModuSwitchRow(
                title = "Digitação por deslize (Glide typing)",
                subtitle = if (JniUtils.sHaveGestureLib) "Deslize o dedo entre as letras para formar palavras" else "Biblioteca de gestos não instalada",
                checked = gesture.value,
                enabled = JniUtils.sHaveGestureLib,
                onCheckedChange = { gesture.set(ctx, it) },
            )
            ModuSwitchRow(
                title = "Deslizar na barra de espaço para mover o cursor",
                subtitle = "Arraste horizontalmente sobre a barra de espaço para navegar no texto",
                checked = trackpadOn,
                onCheckedChange = { on ->
                    prefs.edit {
                        putString(
                            Settings.PREF_SPACE_HORIZONTAL_SWIPE,
                            if (on) KeyboardActionListener.SwipeAction.MOVE_CURSOR.name
                            else KeyboardActionListener.SwipeAction.NONE.name,
                        )
                    }
                    writePref(ctx, Settings.PREF_SPACE_HORIZONTAL_SWIPE) { }
                },
                showDivider = false,
            )
        }

        ModuNote("Vibração e som usam as chaves nativas (vibrate_on, vibration_duration_settings, sound_on); o cursor na barra de espaço é horizontal_space_swipe.")
    }
}

/* --------------------------------------------- Avançado --------------------------------------- */

@Composable
fun ModuAdvancedScreen(
    onBack: () -> Unit,
    onOpenFullSettings: () -> Unit,
    onOpenHeliAdvanced: () -> Unit,
    onOpenMemoryBackup: () -> Unit,
) {
    val ctx = LocalContext.current
    val incognito = rememberBoolPref(Settings.PREF_ALWAYS_INCOGNITO_MODE, Defaults.PREF_ALWAYS_INCOGNITO_MODE)
    val actionIcons = rememberBoolPref(ModuPrefKeys.ACTION_ICONS_ON_ENTER, true)
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val backup = backupLauncher { error = it }
    val restore = restoreLauncher { error = it }

    fun launchBackup() {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Calendar.getInstance().time)
        val intent = IntentUtils.getResolvableTypeIntent(ctx, "application/zip")
            .setAction(Intent.ACTION_CREATE_DOCUMENT)
            .putExtra(Intent.EXTRA_TITLE, "ModuBoard_backup_$date.zip")
        backup.launch(intent)
    }

    fun launchRestore() {
        val intent = IntentUtils.getResolvableTypeIntent(ctx, "application/zip")
            .setAction(Intent.ACTION_OPEN_DOCUMENT)
        restore.launch(intent)
    }

    ModuScreen(title = "Avançado", subtitle = "Preferências e Sistema", onBack = onBack) {
        ModuGroup(title = "Backup e Restauração") {
            ModuActionRow(
                title = "Exportar configurações",
                subtitle = "Gera um .zip com preferências, dicionários e layout atual",
                onClick = { launchBackup() },
                leading = { ModuColoredDot(Color(0xFF0D9488), glyph = ModuGlyph.DOWNLOAD) },
            )
            ModuActionRow(
                title = "Importar configurações",
                subtitle = "Restaura o backup preservando o que existir no aparelho",
                onClick = { launchRestore() },
                leading = { ModuColoredDot(Color(0xFF6366F1), glyph = ModuGlyph.UPLOAD) },
            )
            ModuActionRow(
                title = "Memória de escrita (.modubackup)",
                subtitle = "Exportar ou restaurar aprendizado, dicionário pessoal e preferências",
                onClick = onOpenMemoryBackup,
                leading = { ModuColoredDot(Color(0xFFFF6EA0), glyph = ModuGlyph.UPLOAD) },
                showDivider = false,
            )
        }

        if (error != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = moduColors().card,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = error.orEmpty().drop(1),
                    color = Color(0xFFC01C28),
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }

        ModuGroup(title = "Privacidade e Comportamento") {
            ModuSwitchRow(
                title = "Modo incógnito automático em campos de senha",
                subtitle = "Desativa aprendizado e histórico de sugestões em campos sensíveis",
                checked = incognito.value,
                onCheckedChange = { incognito.set(ctx, it) },
            )
            ModuSwitchRow(
                title = "Mostrar ícones de ação no Enter",
                subtitle = "Sugere Enviar, Buscar e Concluir conforme o campo (flag do ModuBoard)",
                checked = actionIcons.value,
                onCheckedChange = { actionIcons.set(ctx, it) },
                showDivider = false,
            )
        }

        ModuGroup(title = "Configurações do Motor") {
            ModuActionRow(
                title = "Tela avançada do HeliBoard",
                subtitle = "Depuração, gestos, coleta de dados e bibliotecas",
                onClick = onOpenHeliAdvanced,
                leading = { ModuCategoryIcon(ModuCategory.ADVANCED) },
            )
            ModuActionRow(
                title = "Todas as configurações",
                subtitle = "Lista completa de telas do teclado",
                onClick = onOpenFullSettings,
                leading = { ModuColoredDot(Color(0xFF64748B), glyph = ModuGlyph.SLIDERS) },
                showDivider = false,
            )
        }
    }
}

/* ---------------------------------------------- Sobre ----------------------------------------- */

@Composable
fun ModuAboutScreen(onBack: () -> Unit, onOpenHeliAbout: () -> Unit) {
    val ctx = LocalContext.current
    val c = moduColors()

    ModuScreen(title = "Sobre", subtitle = "Preferências e Sistema", onBack = onBack) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = c.card,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(
                    // PNG raster: painterResource não aceita o XML do adaptive icon
                    painter = painterResource(R.drawable.ic_moduboard_icon),
                    contentDescription = "ModuBoard",
                    modifier = Modifier
                        .size(84.dp)
                        .background(Color.Transparent)
                        .padding(2.dp),
                )
                Text("ModuBoard", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.text)
                Text(
                    "Teclado Android do ecossistema ModuDock",
                    fontSize = 12.5.sp,
                    color = c.subtle,
                )
                Text(
                    "Versão ${BuildConfig.VERSION_NAME}",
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
                onClick = { },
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
                title = "ModuBoard",
                subtitle = "Design system ModuDock, telas e módulos próprios",
                onClick = {
                    runCatching {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/RbtSwift/ModuBoard")))
                    }
                },
                leading = { ModuColoredDot(Color(0xFFFF6EA0), glyph = ModuGlyph.BLOCKS) },
                showDivider = false,
            )
        }

        ModuPillButton(
            text = "Sobre o HeliBoard (tela original)",
            onClick = onOpenHeliAbout,
            filled = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
