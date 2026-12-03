// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.SettingsDestination
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------------------------------------
// Busca global
// ---------------------------------------------------------------------------------------------

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ModuSearchOverlay(
    onClose: () -> Unit,
    onSelect: (ModuSearchItem) -> Unit,
) {
    val p = moduPalette()
    val index = remember { moduSearchIndex() }
    var query by remember { mutableStateOf("") }
    val results = remember(query) { searchModuItems(index, query) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        runCatching { focus.requestFocus() }
        keyboard?.show()
    }
    DisposableEffect(Unit) { onDispose { keyboard?.hide() } }

    Surface(Modifier.fillMaxSize(), color = p.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuBackButton(onClose)
                Row(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.surface)
                        .border(1.dp, p.accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ModuIcon(ModuGlyph.SEARCH, size = 16.dp, color = p.textSecondary)
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text("Buscar ajustes, módulos e temas", fontSize = 13.5.sp, color = p.textSecondary, maxLines = 1)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 14.sp, color = p.text),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(p.accent),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focus),
                        )
                    }
                    if (query.isNotEmpty()) {
                        Box(
                            Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(p.surfaceAlt)
                                .clickable { query = "" },
                            contentAlignment = Alignment.Center,
                        ) { ModuIcon(ModuGlyph.CLOSE, size = 12.dp, color = p.textSecondary) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (query.isBlank()) {
                Text(
                    "Busque por altura, foto, AMOLED, emojis, teclas fixadas, códigos, IA, backup ou qualquer ajuste avançado.",
                    fontSize = 12.5.sp,
                    color = p.textSecondary,
                    lineHeight = 17.sp,
                )
                Spacer(Modifier.height(14.dp))
                Text("Sugestões", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
                Spacer(Modifier.height(8.dp))
                androidx.compose.foundation.layout.FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    moduSearchChips.forEach { suggestion ->
                        Text(
                            suggestion,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = p.accentText,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(p.accentSoft)
                                .clickable { query = suggestion }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            } else {
                Text(
                    if (results.isEmpty()) "Nenhum resultado" else "${results.size} resultado" + if (results.size == 1) "" else "s",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textSecondary,
                )
                Spacer(Modifier.height(8.dp))
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    results.forEach { item ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    keyboard?.hide()
                                    onClose()
                                    onSelect(item)
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                        ) {
                            Box(
                                Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(p.surfaceAlt),
                                contentAlignment = Alignment.Center,
                            ) { ModuIcon(item.glyph, size = 17.dp, color = p.accentText) }
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        item.title,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = p.text,
                                        maxLines = 2,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (item.isAdvanced) {
                                        Text(
                                            "avançado",
                                            fontSize = 9.5.sp,
                                            color = p.accentText,
                                            maxLines = 1,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(p.accentSoft)
                                                .padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(item.subtitle, fontSize = 11.5.sp, color = p.textSecondary, lineHeight = 15.sp, maxLines = 2)
                                Text(item.breadcrumb, fontSize = 10.5.sp, color = p.textSecondary, lineHeight = 14.sp, maxLines = 1)
                            }
                        }
                        ModuDivider()
                    }
                    if (results.isEmpty()) {
                        Column(
                            Modifier.fillMaxWidth().padding(top = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                Modifier.size(48.dp).clip(CircleShape).background(p.surfaceAlt),
                                contentAlignment = Alignment.Center,
                            ) { ModuIcon(ModuGlyph.SEARCH, size = 22.dp, color = p.textSecondary) }
                            Text("Nenhum ajuste encontrado", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                            Text(
                                "Tente outra palavra: nomes, sinônimos ou termos em inglês também funcionam.",
                                fontSize = 12.sp,
                                color = p.textSecondary,
                                lineHeight = 16.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Teste de teclado
// ---------------------------------------------------------------------------------------------

@Composable
fun ModuKeyboardTestOverlay(onClose: () -> Unit) {
    val context = LocalContext.current
    val p = moduPalette()
    var text by remember { mutableStateOf("") }
    var focused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    // Abre já focado para o teclado aparecer sem toque extra, e limpa foco/alça do cursor ao sair.
    LaunchedEffect(Unit) {
        runCatching { focus.requestFocus() }
        keyboard?.show()
    }
    DisposableEffect(Unit) {
        onDispose {
            keyboard?.hide()
            focusManager.clearFocus(force = true)
        }
    }
    val close: () -> Unit = {
        keyboard?.hide()
        focusManager.clearFocus(force = true)
        onClose()
    }

    Surface(Modifier.fillMaxSize(), color = p.background) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ModuPageHeader("Testar Teclado", "Campo limpo e isolado, sem vazamento de cursor", close)
            ModuCard {
                Column(Modifier.padding(16.dp)) {
                    Text("Digite aqui", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(p.surfaceAlt)
                            .border(1.5.dp, if (focused) p.accent else p.border, RoundedCornerShape(12.dp))
                            .clickable { focus.requestFocus() }
                            .padding(12.dp),
                    ) {
                        if (text.isEmpty()) {
                            Text("Toque para posicionar o cursor e use o teclado do ModuBoard.", fontSize = 13.sp, color = p.textSecondary)
                        }
                        BasicTextField(
                            value = text,
                            onValueChange = { text = it },
                            textStyle = TextStyle(fontSize = 15.sp, color = p.text),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(p.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focus)
                                .onFocusChanged { focused = it.isFocused },
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModuPillButton("Escolher teclado", { showImePicker(context) }, icon = ModuGlyph.KEYBOARD)
                        ModuPillButton("Limpar", { text = "" }, variant = "secondary")
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Com o módulo de IA ativo, toque no ícone de IA na barra superior do teclado para abrir o Slot Superior acima das teclas.",
                        fontSize = 11.5.sp,
                        color = p.textSecondary,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Backup .modubackup
// ---------------------------------------------------------------------------------------------

@Serializable
data class ModuBackupEntry(val type: String, val value: String)

@Serializable
data class ModuPersonalWord(
    val word: String,
    val shortcut: String? = null,
    val locale: String? = null,
    val frequency: Int = 250,
    /** id do provedor UserDictionary; -1 em backups antigos (não é restaurado). */
    val id: Long = -1,
)

@Serializable
data class ModuBackupFile(
    val format: String = "modubackup",
    val version: Int = 2,
    val createdAt: String,
    val entries: Map<String, ModuBackupEntry>,
    val themes: List<ModuThemeFile> = emptyList(),
    val personalWords: List<ModuPersonalWord> = emptyList(),
)

private val skippedBackupKeys = setOf(
    Settings.PREF_VERSION_CODE,
    Settings.PREF_RECENT_EMOJIS,
    Settings.PREF_LAST_SHOWN_EMOJI_CATEGORY_ID,
    Settings.PREF_LAST_SHOWN_EMOJI_CATEGORY_PAGE_ID,
    ModuPrefs.LAST_BACKUP,
    ModuPrefs.AI_KEY,
    // Temas salvos viajam no campo `themes` para respeitar o checkbox "Temas salvos".
    helium314.keyboard.settings.moduboard.PREF_MODU_THEMES,
)

fun buildBackup(prefs: android.content.SharedPreferences): ModuBackupFile =
    buildBackup(null, prefs)

fun buildBackup(context: android.content.Context?, prefs: android.content.SharedPreferences): ModuBackupFile {
    val entries = LinkedHashMap<String, ModuBackupEntry>()
    prefs.all.forEach { (key, value) ->
        if (key in skippedBackupKeys) return@forEach
        when (value) {
            is Boolean -> entries[key] = ModuBackupEntry("bool", value.toString())
            is Int -> entries[key] = ModuBackupEntry("int", value.toString())
            is Long -> entries[key] = ModuBackupEntry("long", value.toString())
            is Float -> entries[key] = ModuBackupEntry("float", value.toString())
            is String -> entries[key] = ModuBackupEntry("string", value)
            is Set<*> -> entries[key] = ModuBackupEntry("stringset", value.filterIsInstance<String>().joinToString("\u001F"))
        }
    }
    val themes = runCatching { readThemeStore(prefs).themes }.getOrDefault(emptyList())
    val personalWords = if (context == null) emptyList() else readPersonalDictionaryWords(context)
    val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
    return ModuBackupFile(createdAt = stamp, entries = entries, themes = themes, personalWords = personalWords)
}

fun readPersonalDictionaryWords(context: android.content.Context): List<ModuPersonalWord> = runCatching {
    val result = mutableListOf<ModuPersonalWord>()
    val cursor = context.contentResolver.query(
        android.provider.UserDictionary.Words.CONTENT_URI,
        arrayOf(
            android.provider.UserDictionary.Words._ID,
            android.provider.UserDictionary.Words.WORD,
            android.provider.UserDictionary.Words.SHORTCUT,
            android.provider.UserDictionary.Words.LOCALE,
            android.provider.UserDictionary.Words.FREQUENCY,
        ),
        null, null, null,
    )
    cursor?.use {
        val idIdx = it.getColumnIndex(android.provider.UserDictionary.Words._ID)
        val wordIdx = it.getColumnIndex(android.provider.UserDictionary.Words.WORD)
        val shortcutIdx = it.getColumnIndex(android.provider.UserDictionary.Words.SHORTCUT)
        val localeIdx = it.getColumnIndex(android.provider.UserDictionary.Words.LOCALE)
        val freqIdx = it.getColumnIndex(android.provider.UserDictionary.Words.FREQUENCY)
        while (it.moveToNext()) {
            val word = if (wordIdx >= 0) it.getString(wordIdx) else null
            if (word.isNullOrBlank()) continue
            result += ModuPersonalWord(
                word = word,
                shortcut = if (shortcutIdx >= 0) it.getString(shortcutIdx) else null,
                locale = if (localeIdx >= 0) it.getString(localeIdx) else null,
                frequency = if (freqIdx >= 0) it.getInt(freqIdx) else 250,
                id = if (idIdx >= 0) it.getLong(idIdx) else -1L,
            )
        }
    }
    result
}.getOrDefault(emptyList())

fun validateBackup(file: ModuBackupFile?): String? {
    if (file == null) return "JSON inválido ou formato desconhecido"
    if (file.format != "modubackup") return "formato esperado: modubackup"
    if (file.version !in 1..2) return "versão ${file.version} não suportada"
    if (file.entries.isEmpty()) return "o backup está vazio"
    return null
}

fun restoreBackup(context: Context, file: ModuBackupFile) {
    restoreBackup(context, file, restorePrefs = true, restoreThemes = true, restorePersonal = true)
}

fun restoreBackup(
    context: Context,
    file: ModuBackupFile,
    restorePrefs: Boolean = true,
    restoreThemes: Boolean = true,
    restorePersonal: Boolean = true,
) {
    val prefs = context.prefs()
    if (restorePrefs) {
        prefs.edit {
            file.entries.forEach { (key, entry) ->
                if (key in skippedBackupKeys) return@forEach
                when (entry.type) {
                    "bool" -> entry.value.toBooleanStrictOrNull()?.let { putBoolean(key, it) }
                    "int" -> entry.value.toIntOrNull()?.let { putInt(key, it) }
                    "long" -> entry.value.toLongOrNull()?.let { putLong(key, it) }
                    "float" -> entry.value.toFloatOrNull()?.let { putFloat(key, it) }
                    "string" -> putString(key, entry.value)
                    "stringset" -> putStringSet(key, entry.value.split('\u001F').filter { it.isNotEmpty() }.toSet())
                }
            }
        }
        file.entries.keys.forEach { applyPrefChange(context, it) }
    }
    if (restoreThemes) {
        writeThemeStore(prefs, helium314.keyboard.settings.moduboard.ModuThemeStore(file.themes))
    }
    if (restorePersonal) {
        file.personalWords.forEach { pw ->
            runCatching {
                android.provider.UserDictionary.Words.addWord(
                    context, pw.word, pw.frequency, pw.shortcut, pw.locale?.let { java.util.Locale.forLanguageTag(it) },
                )
            }
        }
    }
}

@Composable
fun ModuBackupExportDialog(onDismiss: () -> Unit, onExported: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    val scope = rememberCoroutineScope()
    val backup = remember { buildBackup(context, prefs) }
    var error by remember { mutableStateOf<String?>(null) }
    val stamp = remember { SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date()) }
    // octet-stream evita o SAF anexar ".json" ao nome e mantém a extensão .modubackup.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) { writeTextToUri(context, uri, moduJson.encodeToString(backup)) }
            withContext(Dispatchers.Main) {
                if (ok) {
                    onExported(stamp)
                    onDismiss()
                } else {
                    error = "Não foi possível gravar o arquivo"
                }
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surface,
        title = { Text("Exportar .modubackup", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${backup.entries.size} preferências · ${backup.themes.size} temas · ${backup.personalWords.size} palavras.", fontSize = 13.sp, color = p.textSecondary)
                Text("Chaves secretas (API key da IA) não são incluídas por segurança.", fontSize = 11.5.sp, color = p.textSecondary)
                if (error != null) Text(error!!, fontSize = 12.sp, color = p.danger)
            }
        },
        confirmButton = {
            TextButton(onClick = { launcher.launch("ModuBoard_$stamp.modubackup") }) {
                Text("Escolher destino", color = p.accentText, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = p.textSecondary) }
        },
    )
}

@Composable
fun ModuBackupImportDialog(onDismiss: () -> Unit, onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val p = moduPalette()
    val scope = rememberCoroutineScope()
    var parsed by remember { mutableStateOf<ModuBackupFile?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reading by remember { mutableStateOf(false) }
    var restorePrefs by remember { mutableStateOf(true) }
    var restoreThemes by remember { mutableStateOf(true) }
    var restorePersonal by remember { mutableStateOf(true) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        reading = true
        scope.launch {
            val text = withContext(Dispatchers.IO) { readTextFromUri(context, uri) }
            val file = runCatching { moduJson.decodeFromString<ModuBackupFile>(text ?: "") }.getOrNull()
            val validation = validateBackup(file)
            parsed = if (validation == null) file else null
            error = validation
            reading = false
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surface,
        title = { Text("Restaurar .modubackup", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (parsed == null) {
                    Text("Escolha o arquivo .modubackup. Uma prévia aparece antes de aplicar.", fontSize = 13.sp, color = p.textSecondary)
                } else {
                    val file = parsed!!
                    Text("Prévia do backup", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                    Text("Criado em: ${file.createdAt} · v${file.version}", fontSize = 12.5.sp, color = p.textSecondary)
                    Text("${file.entries.size} preferências · ${file.themes.size} temas · ${file.personalWords.size} palavras", fontSize = 12.5.sp, color = p.textSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = restorePrefs, onCheckedChange = { restorePrefs = it })
                        Text("Configurações", color = p.text)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = restoreThemes, onCheckedChange = { restoreThemes = it })
                        Text("Temas salvos", color = p.text)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = restorePersonal, onCheckedChange = { restorePersonal = it })
                        Text("Dicionário pessoal", color = p.text)
                    }
                    Text("As preferências atuais serão substituídas pelas do arquivo.", fontSize = 11.5.sp, color = p.danger)
                }
                if (reading) Text("Lendo arquivo…", fontSize = 12.sp, color = p.textSecondary)
                if (error != null) Text(error!!, fontSize = 12.sp, color = p.danger)
            }
        },
        confirmButton = {
            val file = parsed
            if (file != null) {
                TextButton(onClick = {
                    restoreBackup(context, file, restorePrefs, restoreThemes, restorePersonal)
                    onNotify("Backup restaurado · reabra o teclado para aplicar")
                    onDismiss()
                }) { Text("Restaurar agora", color = p.accentText, fontWeight = FontWeight.SemiBold) }
            } else {
                TextButton(onClick = { launcher.launch(arrayOf("application/json", "text/plain", "*/*")) }) {
                    Text("Escolher arquivo", color = p.accentText, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = p.textSecondary) } },
    )
}

// ---------------------------------------------------------------------------------------------
// Utilidades de arquivo
// ---------------------------------------------------------------------------------------------

fun writeTextToUri(context: Context, uri: Uri, text: String): Boolean = runCatching {
    context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
    true
}.getOrDefault(false)

fun readTextFromUri(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
}.getOrNull()
