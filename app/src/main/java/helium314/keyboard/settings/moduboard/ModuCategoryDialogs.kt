// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import helium314.keyboard.latin.utils.LayoutUtilsCustom

@Composable
fun ModuDialog(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = moduPalette()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .imePadding(),
            shape = RoundedCornerShape(24.dp),
            color = p.surface,
        ) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = p.text)
                    if (subtitle != null) Text(subtitle, fontSize = 12.5.sp, color = p.textSecondary, lineHeight = 16.sp)
                }
                content()
            }
        }
    }
}

@Composable
fun ModuDialogActions(
    confirmLabel: String,
    onConfirm: (() -> Unit)?,
    onDismiss: () -> Unit,
    dismissLabel: String = "Cancelar",
    danger: Boolean = false,
    enabled: Boolean = true,
) {
    val p = moduPalette()
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .clip(CircleShape)
                .clickable { onDismiss() }
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) { Text(dismissLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary) }
        if (onConfirm != null) {
            Spacer(Modifier.width(6.dp))
            Row(
                Modifier
                    .clip(CircleShape)
                    .background((if (danger) p.danger.copy(alpha = 0.14f) else p.accent).copy(alpha = if (enabled) 1f else 0.45f))
                    .clickable(enabled = enabled) { onConfirm() }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Text(
                    confirmLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (danger) p.danger else p.textOnAccent,
                )
            }
        }
    }
}

@Composable
fun ModuSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val p = moduPalette()
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(p.surfaceAlt)
            .border(1.dp, p.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ModuIcon(ModuGlyph.SEARCH, size = 16.dp, color = p.textSecondary)
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, fontSize = 13.sp, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 13.sp, color = p.text),
                cursorBrush = SolidColor(p.accent),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Box(
                Modifier.size(22.dp).clip(CircleShape).background(p.surface).clickable { onValueChange("") },
                contentAlignment = Alignment.Center,
            ) { ModuIcon(ModuGlyph.CLOSE, size = 12.dp, color = p.textSecondary) }
        }
    }
}

@Composable
fun ModuChoiceRow(
    title: String,
    subtitle: String? = null,
    selected: Boolean,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    divider: Boolean = true,
) {
    val p = moduPalette()
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (selected) p.accent else Color.Transparent)
                .border(1.5.dp, if (selected) p.accent else p.border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) ModuIcon(ModuGlyph.CHECK, size = 12.dp, color = p.textOnAccent, strokeWidth = 2.4.dp)
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = p.text, lineHeight = 18.sp)
            if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = p.textSecondary, lineHeight = 16.sp)
        }
        trailing?.invoke()
    }
    if (divider) ModuDivider()
}

/** Diálogo de escolha de layout (principal de um idioma ou de um tipo secundário). */
@Composable
fun ModuLayoutPickerDialog(
    title: String,
    subtitle: String?,
    layouts: List<String>,
    selected: String?,
    allowDefault: Boolean,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var query by remember { mutableStateOf("") }
    val filtered = layouts.filter { query.isBlank() || it.contains(query, true) || moduLayoutDisplayName(it, context).contains(query, true) }
    ModuDialog(title, subtitle, onDismiss) {
        ModuSearchField(query, { query = it }, "Buscar layout")
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 400.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            if (allowDefault) {
                ModuChoiceRow("Padrão", "Usar o layout padrão do idioma", selected == null, onClick = {
                    onPick(null)
                })
            }
            filtered.forEach { name ->
                ModuChoiceRow(
                    moduLayoutLabel(name),
                    if (LayoutUtilsCustom.isCustomLayout(name)) "Layout personalizado" else null,
                    selected == name,
                    onClick = { onPick(name) },
                )
            }
        }
        ModuDialogActions("Fechar", null, onDismiss, dismissLabel = "Fechar")
    }
}

@Composable
fun ModuConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModuDialog(title, null, onDismiss) {
        Text(message, fontSize = 13.sp, color = moduPalette().textSecondary, lineHeight = 18.sp)
        ModuDialogActions(confirmLabel, onConfirm, onDismiss, danger = true)
    }
}

/** Editor de texto em Compose usado para criar layouts personalizados. */
@Composable
fun ModuCustomLayoutCreateDialog(
    title: String,
    onDismiss: () -> Unit,
    onSave: (name: String, content: String) -> Unit,
    validate: (String) -> Boolean,
) {
    val p = moduPalette()
    var name by remember { mutableStateOf("") }
    var content by remember {
        mutableStateOf(
            listOf(
                "q w e r t y u i o p",
                "a s d f g h j k l",
                "shift z x c v b n m backspace",
            ).joinToString("\n")
        )
    }
    val validContent = validate(content)
    val canSave = name.isNotBlank() && validContent
    ModuDialog(title, "Use a notação simples (uma linha por fileira) ou JSON do HeliBoard.", onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Nome do layout", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.surfaceAlt)
                    .border(1.dp, p.border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 13.5.sp, color = p.text),
                    cursorBrush = SolidColor(p.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Conteúdo", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.surfaceAlt)
                    .border(1.dp, if (validContent) p.border else p.danger.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .padding(10.dp),
            ) {
                BasicTextField(
                    value = content,
                    onValueChange = { content = it },
                    textStyle = TextStyle(fontSize = 12.sp, color = p.text, lineHeight = 16.sp),
                    cursorBrush = SolidColor(p.accent),
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                )
            }
            Text(
                if (validContent) "Layout válido" else "Layout inválido — ajuste as linhas antes de salvar",
                fontSize = 11.5.sp,
                color = if (validContent) p.green else p.danger,
                fontWeight = FontWeight.Medium,
            )
        }
        ModuDialogActions(
            "Salvar layout",
            onConfirm = { if (canSave) onSave(name.trim(), content) },
            onDismiss = onDismiss,
        )
    }
}
