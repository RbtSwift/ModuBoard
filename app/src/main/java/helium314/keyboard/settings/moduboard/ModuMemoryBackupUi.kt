// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import helium314.keyboard.latin.moduboard.ModuBoardBridge
import helium314.keyboard.latin.moduboard.backup.ModuMemoryBackupManager
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val BACKUP_MIME = "application/octet-stream"

/**
 * Cartão “Memória de Escrita & Backup”, usado na tela Dicionários e no atalho
 * de Avançado. Exporta/restaura `.modubackup` com pré-visualização antes de
 * qualquer escrita.
 */
@Composable
fun ModuMemoryBackupCard(title: String = "Memória de Escrita & Backup") {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = moduColors()

    var exportHistory by remember { mutableStateOf(true) }
    var exportWords by remember { mutableStateOf(true) }
    var exportPrefs by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    var preview by remember { mutableStateOf<ModuMemoryBackupManager.Preview?>(null) }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var importHistory by remember { mutableStateOf(true) }
    var importWords by remember { mutableStateOf(true) }
    var importPrefs by remember { mutableStateOf(false) }

    fun currentOptions() = ModuMemoryBackupManager.ExportOptions(
        history = exportHistory,
        userDictionary = exportWords,
        preferences = exportPrefs,
    )

    fun shareMemory() {
        scope.launch {
            busy = true
            status = null
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    ModuMemoryBackupManager.exportToCache(
                        ctx,
                        ModuBoardBridge.ime,
                        currentOptions(),
                        ModuMemoryBackupManager.defaultFileName(),
                    )
                }
            }
            busy = false
            result.fold(
                onSuccess = { file ->
                    runCatching {
                        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.moduboard.backup", file)
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = BACKUP_MIME
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        ctx.startActivity(Intent.createChooser(send, "Compartilhar memória"))
                        status = "Backup pronto para compartilhar"
                    }.onFailure { status = "Não foi possível compartilhar: ${it.message}" }
                },
                onFailure = { status = "Falha ao exportar: ${it.message ?: "erro"}" },
            )
        }
    }

    val createDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BACKUP_MIME)
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            status = null
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    ctx.contentResolver.openOutputStream(uri)?.use { out ->
                        ModuMemoryBackupManager.export(ctx, ModuBoardBridge.ime, currentOptions(), out)
                    } ?: error("não foi possível gravar no destino escolhido")
                }
            }
            busy = false
            result.fold(
                onSuccess = { manifest ->
                    status = "Memória exportada · ${manifest.historyFileCount} histórico(s) · " +
                        "${manifest.personalWordCount} palavra(s)"
                },
                onFailure = { status = "Falha ao exportar: ${it.message ?: "erro"}" },
            )
        }
    }

    val openDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            status = null
            val result = withContext(Dispatchers.IO) {
                runCatching { ModuMemoryBackupManager.readPreview(ctx, uri) }
            }
            busy = false
            result.fold(
                onSuccess = {
                    preview = it
                    pendingUri = uri
                    importHistory = it.historyEntries > 0
                    importWords = it.personalWords > 0
                    importPrefs = it.hasPreferences
                },
                onFailure = { status = "Arquivo inválido: ${it.message ?: "não é um .modubackup"}" },
            )
        }
    }

    ModuGroup(title = title) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Salve suas palavras aprendidas, hábitos de digitação e atalhos para restaurar em outro aparelho.",
                color = c.accentText,
                fontSize = 12.sp,
            )
            Text("Incluir no exportar", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            ModuSwitchRow(
                title = "Aprendizado automático",
                subtitle = "Arquivos de histórico por idioma (gírias, nomes e frequências)",
                checked = exportHistory,
                onCheckedChange = { exportHistory = it },
            )
            ModuSwitchRow(
                title = "Dicionário pessoal e atalhos",
                subtitle = "Palavras, atalhos, locale e frequência",
                checked = exportWords,
                onCheckedChange = { exportWords = it },
            )
            ModuSwitchRow(
                title = "Configurações e módulos",
                subtitle = "Preferências do ModuBoard e idiomas ativos",
                checked = exportPrefs,
                onCheckedChange = { exportPrefs = it },
                showDivider = false,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ModuPillButton(
                    text = "Exportar Memória",
                    filled = true,
                    onClick = { if (!busy) createDocument.launch(ModuMemoryBackupManager.defaultFileName()) },
                )
                ModuPillButton(
                    text = "Importar Memória",
                    filled = false,
                    onClick = {
                        if (busy) return@ModuPillButton
                        openDocument.launch(arrayOf(BACKUP_MIME, "application/zip", "application/x-zip-compressed", "*/*"))
                    },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ModuPillButton(
                    text = "Compartilhar backup",
                    filled = false,
                    onClick = { if (!busy) shareMemory() },
                )
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }
            status?.let { Text(it, color = c.accentText, fontSize = 12.sp) }
        }
    }

    preview?.let { info ->
        AlertDialog(
            onDismissRequest = { preview = null; pendingUri = null },
            title = { Text("Restaurar memória?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(info.summary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(
                        "Backup de ${formatDate(info.manifest.createdAtIso)}" +
                            (info.manifest.deviceName.takeIf { it.isNotBlank() }?.let { " · $it" } ?: "") +
                            " · versão ${info.manifest.appVersion.ifBlank { "?" }}",
                        fontSize = 12.sp,
                    )
                    if (info.historyEntries > 0) {
                        ModuSwitchRow(
                            title = "Aprendizado histórico",
                            subtitle = "Substitui os arquivos por idioma deste aparelho",
                            checked = importHistory,
                            onCheckedChange = { importHistory = it },
                        )
                    }
                    if (info.personalWords > 0) {
                        ModuSwitchRow(
                            title = "Dicionário pessoal",
                            subtitle = "Mescla sem duplicar palavras ou atalhos existentes",
                            checked = importWords,
                            onCheckedChange = { importWords = it },
                        )
                    }
                    if (info.hasPreferences) {
                        ModuSwitchRow(
                            title = "Configurações e módulos",
                            subtitle = "Sobrescreve as preferências do ModuBoard",
                            checked = importPrefs,
                            onCheckedChange = { importPrefs = it },
                            showDivider = false,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val uri = pendingUri
                    preview = null
                    pendingUri = null
                    if (uri == null) return@TextButton
                    scope.launch {
                        busy = true
                        status = null
                        val result = withContext(Dispatchers.IO) {
                            runCatching {
                                ModuMemoryBackupManager.import(
                                    ctx,
                                    ModuBoardBridge.ime,
                                    uri,
                                    ModuMemoryBackupManager.ImportOptions(
                                        history = importHistory,
                                        userDictionary = importWords,
                                        preferences = importPrefs,
                                    ),
                                )
                            }
                        }
                        busy = false
                        result.fold(
                            onSuccess = { summary ->
                                status = "Restaurado: ${summary.historyFiles} histórico(s) · " +
                                    "${summary.wordsAdded} palavra(s) nova(s)" +
                                    if (summary.wordsSkipped > 0) " · ${summary.wordsSkipped} já existia(m)" else ""
                            },
                            onFailure = { status = "Falha ao restaurar: ${it.message ?: "erro"}" },
                        )
                    }
                }) { Text("Restaurar") }
            },
            dismissButton = {
                TextButton(onClick = { preview = null; pendingUri = null }) { Text("Cancelar") }
            },
        )
    }
}

private fun formatDate(iso: String): String = runCatching {
    Instant.parse(iso)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
}.getOrDefault(iso.ifBlank { "data desconhecida" })
