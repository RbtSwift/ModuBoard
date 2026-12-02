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

private val moduJson = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

// ---------------------------------------------------------------------------------------------
// Busca global
// ---------------------------------------------------------------------------------------------

@Composable
fun ModuSearchOverlay(
    onClose: () -> Unit,
    onSelect: (ModuSearchItem) -> Unit,
) {
    val p = moduPalette()
    val index = remember { moduSearchIndex() }
    var query by remember { mutableStateOf("") }
    val results = remember(query) { searchModuItems(index, query) }

    Surface(Modifier.fillMaxSize(), color = p.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuBackButton(onClose)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar configurações, módulos e ajustes", fontSize = 13.sp, color = p.textSecondary) },
                    singleLine = true,
                    leadingIcon = { ModuIcon(ModuGlyph.SEARCH, size = 16.dp, color = p.textSecondary) },
                    textStyle = TextStyle(fontSize = 14.sp, color = p.text),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = p.accent,
                        unfocusedBorderColor = p.border,
                        focusedContainerColor = p.surface,
                        unfocusedContainerColor = p.surface,
                        cursorColor = p.accent,
                    ),
                )
            }
            Spacer(Modifier.height(12.dp))
            if (query.isBlank()) {
                Text(
                    "Busque por idiomas, autocorreção, temas, emojis, clipboard, IA, backup ou qualquer ajuste avançado.",
                    fontSize = 12.5.sp,
                    color = p.textSecondary,
                )
                Spacer(Modifier.height(14.dp))
                Text("Sugestões", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
                Spacer(Modifier.height(8.dp))
                listOf("emoji", "autocorreção", "tema", "clipboard", "ia", "backup").forEach { suggestion ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { query = suggestion }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ModuIcon(ModuGlyph.SEARCH, size = 14.dp, color = p.textSecondary)
                        Text(suggestion, fontSize = 13.5.sp, color = p.text)
                    }
                }
            } else {
                Text(
                    "${results.size} resultado(s)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textSecondary,
                )
                Spacer(Modifier.height(8.dp))
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    results.forEach { item ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onClose()
                                    onSelect(item)
                                }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = p.text, modifier = Modifier.weight(1f))
                                if (item.isAdvanced) {
                                    Text(
                                        "avançado",
                                        fontSize = 10.5.sp,
                                        color = p.accentText,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(p.accentSoft)
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(item.subtitle, fontSize = 12.sp, color = p.textSecondary, maxLines = 2)
                            Text(item.breadcrumb, fontSize = 10.5.sp, color = p.textSecondary)
                        }
                        ModuDivider()
                    }
                    if (results.isEmpty()) {
                        Text(
                            "Nada encontrado. Tente outra palavra ou remova acentos.",
                            fontSize = 12.5.sp,
                            color = p.textSecondary,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Estúdio de Temas
// ---------------------------------------------------------------------------------------------

@Serializable
data class ModuThemeColor(val name: String, val color: Int)

@Serializable
data class ModuThemeFile(
    val format: String = "modutheme",
    val version: Int = 1,
    val name: String,
    val colors: List<ModuThemeColor>,
)

private data class GalleryTheme(val id: String, val name: String, val background: Color, val key: Color, val accent: Color, val dark: Boolean)

private val paletteThemes = listOf(
    GalleryTheme("light", "Padrão Adwaita", Color(0xFFEFEFF2), Color.White, Color(0xFFFF6EA0), false),
    GalleryTheme("dark", "Adwaita Escuro", Color(0xFF1E1E1E), Color(0xFF303030), Color(0xFFFF6EA0), true),
    GalleryTheme("black", "AMOLED Preto Puro", Color(0xFF000000), Color(0xFF141414), Color(0xFFFF6EA0), true),
    GalleryTheme("dynamic", "Material Dinâmico", Color(0xFFFBEAF0), Color.White, Color(0xFFFF6EA0), false),
    GalleryTheme("pink", "Rosa ModuBoard", Color(0xFFFDE7EF), Color(0xFFFFFFFF), Color(0xFFD93870), false),
    GalleryTheme("ocean", "Oceano", Color(0xFFE8F1F8), Color(0xFFFFFFFF), Color(0xFF1C71D8), false),
    GalleryTheme("forest", "Floresta", Color(0xFFE9F5EC), Color(0xFFFFFFFF), Color(0xFF26A269), false),
    GalleryTheme("indigo", "Índigo", Color(0xFFECEDFA), Color(0xFFFFFFFF), Color(0xFF6366F1), false),
    GalleryTheme("violette", "Violeta", Color(0xFFF3EAF7), Color(0xFFFFFFFF), Color(0xFF813D9C), false),
    GalleryTheme("sand", "Areia", Color(0xFFF7F1E6), Color(0xFFFFFFFF), Color(0xFFB5832A), false),
    GalleryTheme("brown", "Marrom", Color(0xFFF2EAE4), Color(0xFFFFFFFF), Color(0xFF8B5A3C), false),
    GalleryTheme("chocolate", "Chocolate", Color(0xFF2A2320), Color(0xFF3A302B), Color(0xFFE2B77E), true),
    GalleryTheme("cloudy", "Nublado", Color(0xFFE9EDF0), Color(0xFFF7FAFC), Color(0xFF5B7C99), false),
    GalleryTheme("darker", "Escuro Profundo", Color(0xFF141414), Color(0xFF262626), Color(0xFFFF6EA0), true),
    GalleryTheme("blue_gray", "Cinza Azulado", Color(0xFFE7EDF2), Color(0xFFFFFFFF), Color(0xFF2E6B9E), false),
)

@Composable
fun ModuThemeStudioOverlay(
    onClose: () -> Unit,
    navigate: (String) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var current by remember { mutableStateOf(readString(prefs, Settings.PREF_THEME_COLORS, Defaults.PREF_THEME_COLORS)) }
    val scope = rememberCoroutineScope()
    var importError by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = buildThemeFile(prefs, current)
                val ok = withContext(Dispatchers.IO) { writeTextToUri(context, uri, moduJson.encodeToString(payload)) }
                withContext(Dispatchers.Main) {
                    onNotify(if (ok) "Tema exportado como .modutheme" else "Não foi possível exportar o tema")
                }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) { readTextFromUri(context, uri) }
                val parsed = runCatching { moduJson.decodeFromString<ModuThemeFile>(text ?: "") }.getOrNull()
                val validation = validateThemeFile(parsed)
                if (validation != null) {
                    importError = validation
                } else {
                    applyThemeFile(prefs, parsed!!)
                    current = parsed.name
                    onNotify("Tema importado: ${parsed.name}")
                }
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = p.background) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ModuPageHeader("Estúdio de Temas", "Galeria, .modutheme e cores do teclado", onClose)

            ModuCard {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Tema atual", fontSize = 12.5.sp, color = p.textSecondary)
                        Text(themeDisplayName(prefs), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                    }
                    ModuPillButton("Editor completo", { navigate(SettingsDestination.Colors + current) }, icon = ModuGlyph.PALETTE)
                }
            }

            ModuSection("Galeria") {
                paletteThemes.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { theme ->
                            ThemeTile(theme, theme.id == current, Modifier.weight(1f)) {
                                prefs.edit { putString(Settings.PREF_THEME_COLORS, theme.id) }
                                if (readBool(prefs, Settings.PREF_THEME_DAY_NIGHT, Defaults.PREF_THEME_DAY_NIGHT)) {
                                    prefs.edit { putString(Settings.PREF_THEME_COLORS_NIGHT, theme.id) }
                                }
                                current = theme.id
                                applyPrefChange(context, Settings.PREF_THEME_COLORS)
                                onNotify("Tema: ${theme.name}")
                            }
                        }
                    }
                }
            }

            ModuSection("Meus temas (.modutheme)") {
                ModuCard {
                    ModuActionRow("Exportar tema atual", "Salvar uma cópia .modutheme", onClick = {
                        exportLauncher.launch("${current}.modutheme")
                    })
                    ModuActionRow("Importar .modutheme", "Aplicar um tema de outro aparelho", onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    })
                    ModuActionRow("Copiar tema", "Copia o JSON do tema atual", onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("modutheme", moduJson.encodeToString(buildThemeFile(prefs, current))))
                        onNotify("Tema copiado para a área de transferência")
                    }, divider = false)
                }
            }
            if (importError != null) {
                Text("Arquivo inválido: $importError", fontSize = 12.sp, color = p.danger)
            }
            Text(
                "Cores editáveis no editor completo: fundo, teclas, teclas funcionais, barra de espaço, textos, dicas e trilha de gestos.",
                fontSize = 11.5.sp,
                color = p.textSecondary,
            )
        }
    }
}

@Composable
private fun ThemeTile(theme: GalleryTheme, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = moduPalette()
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(theme.background)
            .border(2.dp, if (selected) p.accent else p.border, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) {
                Box(Modifier.weight(1f).height(16.dp).clip(RoundedCornerShape(4.dp)).background(theme.key))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.weight(2f).height(12.dp).clip(RoundedCornerShape(4.dp)).background(theme.key))
            Box(Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(4.dp)).background(theme.accent))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                theme.name,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (theme.dark) Color(0xFFF3F4F6) else Color(0xFF1E1E1E),
                maxLines = 2,
                modifier = Modifier.weight(1f),
            )
            if (selected) ModuIcon(ModuGlyph.CHECK, size = 13.dp, color = if (theme.dark) Color(0xFF8FF0A4) else Color(0xFF1D7A4F))
        }
    }
}

fun buildThemeFile(prefs: android.content.SharedPreferences, themeName: String): ModuThemeFile {
    val colors = runCatching { KeyboardTheme.readUserColors(prefs, themeName) }.getOrDefault(emptyList())
        .mapNotNull { setting -> setting.color?.let { ModuThemeColor(setting.name, it) } }
    return ModuThemeFile(name = themeName, colors = colors)
}

fun validateThemeFile(file: ModuThemeFile?): String? {
    if (file == null) return "JSON inválido ou formato desconhecido"
    if (file.format != "modutheme") return "formato esperado: modutheme"
    if (file.version != 1) return "versão ${file.version} não suportada"
    if (file.name.isBlank()) return "nome do tema ausente"
    if (file.colors.isEmpty()) return "o tema não tem cores"
    val validNames = ColorType.entries.map { it.name }.toSet()
    val invalid = file.colors.firstOrNull { it.name.uppercase() !in validNames }
    if (invalid != null) return "cor desconhecida: ${invalid.name}"
    return null
}

fun applyThemeFile(prefs: android.content.SharedPreferences, file: ModuThemeFile) {
    val settings = file.colors.map { helium314.keyboard.keyboard.ColorSetting(it.name.uppercase(), true, it.color) }
    KeyboardTheme.writeUserColors(prefs, file.name, settings)
    prefs.edit {
        putString(Settings.PREF_THEME_COLORS, file.name)
        putString(ModuPrefs.THEME_NAME, file.name)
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
data class ModuBackupFile(
    val format: String = "modubackup",
    val version: Int = 1,
    val createdAt: String,
    val entries: Map<String, ModuBackupEntry>,
)

private val skippedBackupKeys = setOf(
    Settings.PREF_VERSION_CODE,
    Settings.PREF_RECENT_EMOJIS,
    Settings.PREF_LAST_SHOWN_EMOJI_CATEGORY_ID,
    Settings.PREF_LAST_SHOWN_EMOJI_CATEGORY_PAGE_ID,
    ModuPrefs.LAST_BACKUP,
)

fun buildBackup(prefs: android.content.SharedPreferences): ModuBackupFile {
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
    val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
    return ModuBackupFile(createdAt = stamp, entries = entries)
}

fun validateBackup(file: ModuBackupFile?): String? {
    if (file == null) return "JSON inválido ou formato desconhecido"
    if (file.format != "modubackup") return "formato esperado: modubackup"
    if (file.version != 1) return "versão ${file.version} não suportada"
    if (file.entries.isEmpty()) return "o backup está vazio"
    return null
}

fun restoreBackup(context: Context, file: ModuBackupFile) {
    val prefs = context.prefs()
    prefs.edit {
        file.entries.forEach { (key, entry) ->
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

@Composable
fun ModuBackupExportDialog(onDismiss: () -> Unit, onExported: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    val scope = rememberCoroutineScope()
    val backup = remember { buildBackup(prefs) }
    var error by remember { mutableStateOf<String?>(null) }
    val stamp = remember { SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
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
                Text("${backup.entries.size} preferências serão incluídas (ajustes, temas e módulos).", fontSize = 13.sp, color = p.textSecondary)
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
    var entryCount by remember { mutableIntStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        reading = true
        scope.launch {
            val text = withContext(Dispatchers.IO) { readTextFromUri(context, uri) }
            val file = runCatching { moduJson.decodeFromString<ModuBackupFile>(text ?: "") }.getOrNull()
            val validation = validateBackup(file)
            parsed = if (validation == null) file else null
            entryCount = file?.entries?.size ?: 0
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
                    Text("Prévia do backup", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                    Text("Criado em: ${parsed!!.createdAt}", fontSize = 12.5.sp, color = p.textSecondary)
                    Text("$entryCount preferências serão aplicadas.", fontSize = 12.5.sp, color = p.textSecondary)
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
                    restoreBackup(context, file)
                    onNotify("Backup restaurado · reabra o teclado para aplicar")
                    onDismiss()
                }) { Text("Aplicar backup", color = p.accentText, fontWeight = FontWeight.SemiBold) }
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
