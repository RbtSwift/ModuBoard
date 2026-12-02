// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import helium314.keyboard.latin.moduboard.theme.ModuTheme
import helium314.keyboard.latin.moduboard.theme.ModuThemeEngine
import helium314.keyboard.latin.moduboard.theme.ModuThemeJson
import helium314.keyboard.latin.moduboard.theme.ModuThemeStore
import helium314.keyboard.latin.moduboard.theme.ModuThemes
import helium314.keyboard.latin.utils.prefs

/**
 * Galeria de temas da tela Aparência (Fase 8): quatro temas de fábrica com
 * prévia real das teclas, "Meus Temas" com aplicar/editar/duplicar/exportar/
 * excluir e os botões de criar e importar `.modutheme`.
 */
@Composable
fun ModuThemeGallery(onEdit: (ModuTheme, Boolean) -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var pendingExport by remember { mutableStateOf<ModuTheme?>(null) }
    var pendingShare by remember { mutableStateOf<ModuTheme?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<ModuTheme?>(null) }

    val night = ModuThemeStore.isNight(ctx)
    val builtIns = remember(tick, night) { ModuThemes.builtIn(night).map { id -> ModuThemeEngine.previewTheme(ctx, id.id, night) } }
    val userThemes = remember(tick) { ModuThemeStore.list(ctx) }
    val activeId = remember(tick) { ModuThemeStore.activeId(ctx) }

    fun apply(theme: ModuTheme) {
        ModuThemeEngine.apply(ctx, theme)
        tick++
        writePref(ctx, ModuThemeStore.PREF_ACTIVE_THEME) { }
        Toast.makeText(ctx, "\"${theme.name}\" aplicado", Toast.LENGTH_SHORT).show()
    }

    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ModuThemeJson.MIME)
    ) { uri ->
        val theme = pendingExport
        pendingExport = null
        if (uri != null && theme != null) {
            val ok = exportThemeToUri(ctx, theme, uri)
            Toast.makeText(
                ctx,
                if (ok) "Tema exportado como ${ModuThemeJson.fileName(theme)}" else "Não foi possível exportar",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val theme = importThemeFromUri(ctx, uri)
        if (theme == null) {
            importError = "O arquivo não é um .modutheme válido (JSON com formatVersion 1)."
            return@rememberLauncherForActivityResult
        }
        val stored = ModuThemeStore.save(ctx, theme)
        ModuThemeEngine.apply(ctx, stored)
        tick++
        writePref(ctx, ModuThemeStore.PREF_ACTIVE_THEME) { }
        Toast.makeText(ctx, "\"${stored.name}\" importado e aplicado", Toast.LENGTH_SHORT).show()
    }

    ModuGroup(title = "Temas do Teclado") {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            builtIns.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { theme ->
                        ThemeCard(
                            theme = theme,
                            selected = activeId == theme.id,
                            modifier = Modifier.weight(1f),
                            onClick = { apply(theme) },
                        )
                    }
                    if (row.size == 1) Box(Modifier.weight(1f))
                }
            }
            ModuNote("Claro e Escuro adaptáveis, AMOLED puro, Minimal sem bordas e Material Dinâmico do papel de parede.")
        }
    }

    ModuGroup(title = "Meus Temas") {
        if (userThemes.isEmpty()) {
            Column(Modifier.padding(16.dp)) {
                ModuNote("Nenhum tema seu ainda. Crie no estúdio ou importe um arquivo .modutheme.")
            }
        } else {
            userThemes.forEachIndexed { index, theme ->
                ThemeUserRow(
                    theme = theme,
                    selected = activeId == theme.id,
                    onApply = { apply(theme.copy(builtin = false)) },
                    onEdit = { onEdit(theme, false) },
                    onDuplicate = {
                        val copy = theme.copy(id = "", name = "${theme.name} (cópia)")
                        val stored = ModuThemeStore.save(ctx, copy)
                        tick++
                        Toast.makeText(ctx, "\"${stored.name}\" criado", Toast.LENGTH_SHORT).show()
                    },
                    onExport = {
                        pendingExport = theme
                        createLauncher.launch(ModuThemeJson.fileName(theme))
                    },
                    onShare = { pendingShare = theme },
                    onDelete = { deleteTarget = theme },
                    showDivider = index < userThemes.size - 1,
                )
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        ModuPillButton(
            text = "Criar Novo Tema",
            onClick = { onEdit(ModuThemes.moduboard(night).copy(id = "", builtin = false), true) },
            modifier = Modifier.weight(1f),
        )
        ModuPillButton(
            text = "Importar Tema",
            onClick = { openLauncher.launch(arrayOf(ModuThemeJson.MIME, "application/json", "text/plain")) },
            filled = false,
            modifier = Modifier.weight(1f),
        )
    }

    androidx.compose.runtime.LaunchedEffect(pendingShare) {
        val theme = pendingShare ?: return@LaunchedEffect
        shareTheme(ctx, theme)
        pendingShare = null
    }

    if (importError != null) {
        AlertDialog(
            onDismissRequest = { importError = null },
            title = { Text("Importar tema") },
            text = { Text(importError!!) },
            confirmButton = {
                TextButton(onClick = { importError = null }) { Text("Fechar") }
            },
        )
    }

    deleteTarget?.let { theme ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Excluir tema") },
            text = { Text("Remover \"${theme.name}\" de Meus Temas?") },
            confirmButton = {
                TextButton(onClick = {
                    ModuThemeStore.delete(ctx, theme.id)
                    tick++
                    writePref(ctx, ModuThemeStore.PREF_ACTIVE_THEME) { }
                    deleteTarget = null
                }) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun ThemeCard(
    theme: ModuTheme,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = moduColors()
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(c.card)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) c.accent else c.border,
                RoundedCornerShape(14.dp),
            )
            .clickable { onClick() }
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ModuKeyboardPreview(theme = theme, hints = false)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = theme.name,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(c.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    ModuGlyphIcon(ModuGlyph.CHECK, Color.White, Modifier.size(10.dp), 2.6.dp)
                }
            }
        }
    }
}

@Composable
private fun ThemeUserRow(
    theme: ModuTheme,
    selected: Boolean,
    onApply: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    showDivider: Boolean,
) {
    val c = moduColors()
    Column {
        ModuActionRow(
            title = theme.name,
            subtitle = "${theme.author} · ${theme.keyStyle} · ${theme.cornerRadius}dp · v${theme.formatVersion}",
            onClick = onApply,
            leading = { ModuColoredDot(theme.composeAccent(), glyph = ModuGlyph.PALETTE) },
            trailing = if (selected) {
                { ModuGlyphIcon(ModuGlyph.CHECK, c.accent, Modifier.size(18.dp), 2.2.dp) }
            } else null,
            showDivider = false,
        )
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemeSmallAction("Editar", onEdit)
                ThemeSmallAction("Duplicar", onDuplicate)
                ThemeSmallAction("Exportar", onExport)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemeSmallAction("Compartilhar", onShare)
                ThemeSmallAction("Excluir", onDelete, danger = true)
            }
        }
        if (showDivider) ModuDivider()
    }
}

@Composable
private fun ThemeSmallAction(text: String, onClick: () -> Unit, danger: Boolean = false) {
    val c = moduColors()
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (danger) Color(0xFFE01B24) else c.accentText,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(if (danger) Color(0x1FE01B24) else c.accentSoft)
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 5.dp),
    )
}
