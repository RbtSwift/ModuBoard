// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import helium314.keyboard.latin.utils.UncachedInputMethodManagerUtils
import helium314.keyboard.latin.utils.prefs
import kotlinx.coroutines.delay

private val MODU_ACCENT = Color(0xFFFF6EA0)

/** Marca o onboarding como visto para nunca mais aparecer. */
fun dismissModuOnboarding(context: Context) {
    context.prefs().edit { putBoolean("moduboard_onboarding_dismissed", true) }
}

fun shouldShowModuOnboarding(context: Context, imm: InputMethodManager): Boolean {
    if (context.prefs().getBoolean("moduboard_onboarding_dismissed", false)) return false
    return !UncachedInputMethodManagerUtils.isThisImeEnabled(context, imm) ||
        !UncachedInputMethodManagerUtils.isThisImeCurrent(context, imm)
}

private fun openImeSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

/**
 * Configuração inicial do ModuBoard: dois passos nativos do Android com indicador
 * de concluído. Quando ambos ficam prontos (ou o usuário toca em
 * "Ir para Configurações") a tela inicial é liberada.
 */
@Composable
fun ModuOnboarding(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val imm = remember { ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager }
    var imeEnabled by remember { mutableStateOf(UncachedInputMethodManagerUtils.isThisImeEnabled(ctx, imm)) }
    var imeCurrent by remember { mutableStateOf(UncachedInputMethodManagerUtils.isThisImeCurrent(ctx, imm)) }

    LaunchedEffect(Unit) {
        while (true) {
            imeEnabled = UncachedInputMethodManagerUtils.isThisImeEnabled(ctx, imm)
            imeCurrent = UncachedInputMethodManagerUtils.isThisImeCurrent(ctx, imm)
            if (imeEnabled && imeCurrent) {
                dismissModuOnboarding(ctx)
                onDone()
                break
            }
            delay(600)
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MODU_ACCENT),
                contentAlignment = Alignment.Center,
            ) {
                Text("M", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 26.sp)
            }
            Text(
                text = "Bem-vindo ao ModuBoard",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Um teclado modular: abre limpo, como o Gboard, e você liga só os módulos que quiser depois.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            ModuStepCard(
                number = 1,
                title = "Ativar o ModuBoard",
                subtitle = "Nas configurações de métodos de entrada do Android",
                done = imeEnabled,
                onClick = { openImeSettings(ctx) },
            )
            ModuStepCard(
                number = 2,
                title = "Selecionar como teclado ativo",
                subtitle = "Escolha ModuBoard no seletor de teclados",
                done = imeCurrent,
                onClick = { runCatching { imm.showInputMethodPicker() } },
            )
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    dismissModuOnboarding(ctx)
                    onDone()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = MODU_ACCENT),
            ) {
                Text("Ir para Configurações", modifier = Modifier.padding(vertical = 6.dp))
            }
            TextButton(
                onClick = { if (imeEnabled) runCatching { imm.showInputMethodPicker() } else openImeSettings(ctx) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (imeEnabled) "Escolher teclado" else "Abrir configurações de teclado")
            }
        }
    }
}

@Composable
private fun ModuStepCard(
    number: Int,
    title: String,
    subtitle: String,
    done: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (done) Color(0xFF26A269) else MaterialTheme.colorScheme.outlineVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (done) "✓" else number.toString(),
                color = if (done) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = if (done) "Pronto" else "Abrir",
            style = MaterialTheme.typography.labelLarge,
            color = if (done) Color(0xFF26A269) else MODU_ACCENT,
        )
    }
}
