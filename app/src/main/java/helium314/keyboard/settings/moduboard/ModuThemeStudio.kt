// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.core.graphics.toColorInt
import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------------------------
// Seleção da galeria
// ---------------------------------------------------------------------------------------------

sealed interface ModuThemeSelection {
    val displayName: String
    val colors: Map<ColorType, Int>
    val dark: Boolean

    data class Saved(val theme: ModuThemeFile) : ModuThemeSelection {
        override val displayName: String get() = theme.name
        override val colors: Map<ColorType, Int> get() = theme.colorMap()
        override val dark: Boolean
            get() = isDarkColorInt(theme.colorMap()[ColorType.MAIN_BACKGROUND] ?: 0xFFEFEFF2.toInt())
    }

    data class Preset(val preset: ModuGalleryPreset) : ModuThemeSelection {
        override val displayName: String get() = preset.name
        override val colors: Map<ColorType, Int> get() = preset.colors
        override val dark: Boolean get() = preset.dark
    }
}

fun isDarkColorInt(color: Int): Boolean {
    val r = (color ushr 16) and 0xFF
    val g = (color ushr 8) and 0xFF
    val b = color and 0xFF
    return (0.299 * r + 0.587 * g + 0.114 * b) < 140
}

fun resolveThemeSelection(store: ModuThemeStore, prefs: SharedPreferences): ModuThemeSelection {
    val key = prefs.getString(Settings.PREF_THEME_COLORS, Defaults.PREF_THEME_COLORS)
    moduPresetByEngineId(key)?.let { return ModuThemeSelection.Preset(it) }
    store.themes.firstOrNull { it.engineName == key }?.let { return ModuThemeSelection.Saved(it) }
    // Presets sem preset do motor (AMOLED, Adwaita Escuro, Rosa, Oceano) recebem um nome interno
    // gerado. Sem este segundo passo o carrossel voltava a marcar "Padrão" após aplicá-los.
    val displayName = prefs.getString(ModuPrefs.THEME_NAME, null)
    if (!displayName.isNullOrBlank()) {
        store.themes.firstOrNull { it.name == displayName }?.let { return ModuThemeSelection.Saved(it) }
        moduGalleryPresets.firstOrNull { it.enginePreset == null && it.name == displayName }
            ?.let { return ModuThemeSelection.Preset(it) }
    }
    return ModuThemeSelection.Preset(moduGalleryPresets.first())
}

/**
 * Cores de partida do Estúdio. Presets e temas salvos usam as cores originais; só temas legados do
 * motor caem nas cores efetivas (que podem ter alpha já gravado para o modo sem bordas).
 */
fun studioBaseColors(context: Context, prefs: SharedPreferences): Map<ColorType, Int> {
    val key = prefs.getString(Settings.PREF_THEME_COLORS, Defaults.PREF_THEME_COLORS)
    moduPresetByEngineId(key)?.let { return it.colors }
    val store = readThemeStore(prefs)
    store.themes.firstOrNull { it.engineName == key }?.let { return it.colorMap() }
    val name = prefs.getString(ModuPrefs.THEME_NAME, null)
    if (!name.isNullOrBlank()) {
        store.themes.firstOrNull { it.name == name }?.let { return it.colorMap() }
        moduGalleryPresets.firstOrNull { it.enginePreset == null && it.name == name }?.let { return it.colors }
    }
    return moduReadEffectiveColors(context)
}

fun applyThemeSelection(context: Context, selection: ModuThemeSelection, borders: Boolean) {
    when (selection) {
        is ModuThemeSelection.Saved -> {
            val theme = selection.theme.copy(keyBorders = borders)
            applyModuTheme(context, theme)
            upsertTheme(context.prefs(), theme)
        }
        is ModuThemeSelection.Preset -> applyGalleryPreset(context, selection.preset, borders)
    }
}

// ---------------------------------------------------------------------------------------------
// Prévia ao vivo do teclado
// ---------------------------------------------------------------------------------------------

@Composable
fun ModuThemePreview(
    colors: Map<ColorType, Int>,
    borders: Boolean,
    keyOpacity: Int,
    backgroundImage: Bitmap?,
    backgroundDim: Int,
    modifier: Modifier = Modifier,
    showNumberRow: Boolean = true,
    fontSize: androidx.compose.ui.unit.TextUnit = 8.5.sp,
) {
    val background = Color(colors[ColorType.MAIN_BACKGROUND] ?: 0xFFEFEFF2.toInt())
    val keyColor = Color(colors[ColorType.KEY_BACKGROUND] ?: 0xFFFFFFFF.toInt())
    val functional = Color(colors[ColorType.FUNCTIONAL_KEY_BACKGROUND] ?: colors[ColorType.KEY_BACKGROUND] ?: 0xFFE4E7EB.toInt())
    val accent = Color(colors[ColorType.ACTION_KEY_BACKGROUND] ?: 0xFFFF6EA0.toInt())
    val textColor = Color(colors[ColorType.KEY_TEXT] ?: 0xFF1E1E1E.toInt())
    val hintColor = Color(colors[ColorType.KEY_HINT_TEXT] ?: (colors[ColorType.KEY_TEXT] ?: 0xFF1E1E1E.toInt()))
    val stripColor = Color(colors[ColorType.STRIP_BACKGROUND] ?: colors[ColorType.MAIN_BACKGROUND] ?: 0xFFEFEFF2.toInt())
    val spaceColor = Color(colors[ColorType.SPACE_BAR_BACKGROUND] ?: colors[ColorType.KEY_BACKGROUND] ?: 0xFFFFFFFF.toInt())
    val alpha = if (borders) keyOpacity.coerceIn(0, 100) / 100f else 0f
    val accentText = if (isDarkColorInt(colors[ColorType.ACTION_KEY_BACKGROUND] ?: 0xFFFF6EA0.toInt())) Color.White else Color.Black

    Box(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(background),
    ) {
        if (backgroundImage != null) {
            Image(
                bitmap = backgroundImage.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (backgroundDim > 0) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = backgroundDim.coerceIn(0, 80) / 100f)),
                )
            }
        }
        Column(Modifier.fillMaxSize().padding(7.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.weight(0.62f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(3) {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(stripColor.copy(alpha = if (borders) 0.85f else 0.5f)),
                    )
                }
            }
            if (showNumberRow) {
                Row(Modifier.weight(0.95f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (number in listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")) {
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            Text(number, fontSize = fontSize * 0.9f, color = hintColor, maxLines = 1)
                        }
                    }
                }
            }
            listOf("qwertyuiop", "asdfghjkl", "zxcvbnm").forEach { row ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    row.forEach { letter ->
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(5.dp))
                                .background(keyColor.copy(alpha = alpha)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(letter.toString(), fontSize = fontSize, color = textColor, maxLines = 1)
                        }
                    }
                }
            }
            Row(Modifier.weight(1.05f), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                PreviewKey(1.4f, "⇧", functional, textColor, alpha, fontSize)
                PreviewKey(1.4f, "?123", functional, textColor, alpha, fontSize)
                PreviewKey(1f, "☺", functional, textColor, alpha, fontSize)
                Box(
                    Modifier
                        .weight(4f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(5.dp))
                        .background(spaceColor.copy(alpha = alpha)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("espaço", fontSize = fontSize * 0.9f, color = hintColor, maxLines = 1)
                }
                PreviewKey(1.8f, "⏎", accent, accentText, 1f, fontSize)
            }
        }
    }
}

@Composable
fun ModuThemeThumb(
    colors: Map<ColorType, Int>,
    backgroundImage: Bitmap?,
    backgroundDim: Int,
    modifier: Modifier = Modifier,
) {
    val background = Color(colors[ColorType.MAIN_BACKGROUND] ?: 0xFFEFEFF2.toInt())
    val keyColor = Color(colors[ColorType.KEY_BACKGROUND] ?: 0xFFFFFFFF.toInt())
    val functional = Color(colors[ColorType.FUNCTIONAL_KEY_BACKGROUND] ?: colors[ColorType.KEY_BACKGROUND] ?: 0xFFE4E7EB.toInt())
    val accent = Color(colors[ColorType.ACTION_KEY_BACKGROUND] ?: 0xFFFF6EA0.toInt())
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(background)) {
        if (backgroundImage != null) {
            Image(
                bitmap = backgroundImage.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (backgroundDim > 0) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = backgroundDim.coerceIn(0, 80) / 100f)))
            }
        }
        Column(
            Modifier.fillMaxSize().padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(10, 9, 8).forEach { count ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(count) {
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(keyColor),
                        )
                    }
                }
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.weight(1.4f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(functional))
                Box(Modifier.weight(4f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(keyColor))
                Box(Modifier.weight(1.6f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(accent))
            }
        }
    }
}

@Composable
private fun RowScope.PreviewKey(
    weight: Float,
    label: String,
    background: Color,
    textColor: Color,
    alpha: Float,
    fontSize: androidx.compose.ui.unit.TextUnit,
) {
    Box(
        Modifier
            .weight(weight)
            .fillMaxHeight()
            .clip(RoundedCornerShape(5.dp))
            .background(background.copy(alpha = alpha)),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = fontSize, color = textColor, maxLines = 1)
    }
}

// ---------------------------------------------------------------------------------------------
// Seletor de cores em Compose
// ---------------------------------------------------------------------------------------------

private val moduQuickPalette = listOf(
    0xFF000000, 0xFF1E1E1E, 0xFF3A3A3A, 0xFF64748B, 0xFF9CA3AF, 0xFFFFFFFF,
    0xFFFF6EA0, 0xFFD93870, 0xFFB82358, 0xFF6366F1, 0xFF1C71D8, 0xFF2E6B9E,
    0xFF26A269, 0xFF1D7A4F, 0xFF8FF0A4, 0xFFE66100, 0xFFB54B00, 0xFFFFBE6F,
    0xFF813D9C, 0xFFDC8ADD, 0xFFFDE7EF, 0xFFE8F1F8, 0xFFF7F1E6, 0xFFF4F6F9,
).map { it.toInt() }

@Composable
fun ModuColorPickerDialog(
    title: String,
    initialColor: Int,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit,
) {
    val p = moduPalette()
    val hsv = remember(initialColor) {
        val array = FloatArray(3)
        AndroidColor.colorToHSV(initialColor, array)
        array
    }
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var saturation by remember { mutableFloatStateOf(hsv[1] * 100f) }
    var brightness by remember { mutableFloatStateOf(hsv[2] * 100f) }
    var alphaPercent by remember { mutableIntStateOf((initialColor ushr 24) and 0xFF) }
    fun current(): Int = AndroidColor.HSVToColor(
        alphaPercent.coerceIn(0, 255),
        floatArrayOf(hue.coerceIn(0f, 360f), (saturation / 100f).coerceIn(0f, 1f), (brightness / 100f).coerceIn(0f, 1f)),
    )
    val colorInt = current()
    var hex by remember { mutableStateOf("#%06X".format(colorInt and 0xFFFFFF)) }
    fun syncHex() {
        hex = "#%06X".format(current() and 0xFFFFFF)
    }

    ModuDialog(title, "Paleta rápida, espectro HSV ou código hexadecimal", onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(colorInt))
                    .border(1.5.dp, p.border, CircleShape),
            )
            Column(Modifier.weight(1f)) {
                Text("Cor atual", fontSize = 12.sp, color = p.textSecondary)
                Text(hex, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = p.text)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            moduQuickPalette.chunked(6).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { swatch ->
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(swatch))
                                .border(1.dp, p.border, CircleShape)
                                .clickable {
                                    val array = FloatArray(3)
                                    AndroidColor.colorToHSV(swatch, array)
                                    hue = array[0]
                                    saturation = array[1] * 100f
                                    brightness = array[2] * 100f
                                    syncHex()
                                },
                        )
                    }
                }
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 240.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            ModuSliderRow(
                title = "Matiz",
                value = hue,
                range = 0f..360f,
                steps = 71,
                valueLabel = { "${it.roundToInt()}°" },
                onValueChange = { hue = it; syncHex() },
            )
            ModuSliderRow(
                title = "Saturação",
                value = saturation,
                range = 0f..100f,
                steps = 19,
                valueLabel = { "${it.roundToInt()}%" },
                onValueChange = { saturation = it; syncHex() },
            )
            ModuSliderRow(
                title = "Brilho",
                value = brightness,
                range = 0f..100f,
                steps = 19,
                valueLabel = { "${it.roundToInt()}%" },
                onValueChange = { brightness = it; syncHex() },
            )
            ModuSliderRow(
                title = "Opacidade",
                value = alphaPercent.toFloat(),
                range = 0f..255f,
                steps = 0,
                valueLabel = { "${(it / 255f * 100).roundToInt()}%" },
                onValueChange = { alphaPercent = it.roundToInt() },
                divider = false,
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(p.surfaceAlt)
                .border(1.dp, p.border, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("#RRGGBB", fontSize = 12.sp, color = p.textSecondary)
            BasicTextField(
                value = hex,
                onValueChange = { value ->
                    hex = value
                    val digits = value.trim().removePrefix("#")
                    if (digits.length == 6 && digits.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
                        runCatching { ("#$digits").toColorInt() }.getOrNull()?.let { parsed ->
                            val array = FloatArray(3)
                            AndroidColor.colorToHSV(parsed, array)
                            hue = array[0]
                            saturation = array[1] * 100f
                            brightness = array[2] * 100f
                        }
                    }
                },
                singleLine = true,
                textStyle = TextStyle(fontSize = 13.sp, color = p.text),
                cursorBrush = SolidColor(p.accent),
                modifier = Modifier.weight(1f),
            )
        }
        ModuDialogActions("Aplicar cor", { onPick(current()) }, onDismiss)
    }
}

// ---------------------------------------------------------------------------------------------
// Estúdio de Temas
// ---------------------------------------------------------------------------------------------

@Composable
fun ModuThemeStudioOverlay(
    editThemeId: String?,
    onClose: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    val scope = rememberCoroutineScope()
    val editing = remember(editThemeId) {
        editThemeId?.let { id -> readThemeStore(prefs).themes.firstOrNull { it.id == id } }
    }
    val themeId = remember(editing, editThemeId) { editing?.id ?: editThemeId ?: "t${System.currentTimeMillis()}" }
    var name by remember { mutableStateOf(editing?.name ?: "Meu tema") }
    val colors = remember {
        mutableStateMapOf<ColorType, Int>().apply {
            if (editing != null) putAll(editing.colorMap()) else putAll(studioBaseColors(context, prefs))
            if (isEmpty()) putAll(moduGalleryPresets.first().colors)
        }
    }
    var borders by remember { mutableStateOf(editing?.keyBorders ?: prefs.getBoolean(Settings.PREF_THEME_KEY_BORDERS, Defaults.PREF_THEME_KEY_BORDERS)) }
    var keyOpacity by remember { mutableIntStateOf(editing?.keyOpacity ?: 100) }
    var backgroundDim by remember { mutableIntStateOf(editing?.backgroundDim ?: 0) }
    var hasImage by remember { mutableStateOf(editing?.hasBackgroundImage == true || moduThemeHasSourceImage(context, themeId)) }
    var backgroundMode by remember { mutableStateOf(if (hasImage) "image" else "solid") }
    var imageVersion by remember { mutableIntStateOf(0) }
    var pickerTarget by remember { mutableStateOf<ColorType?>(null) }
    var allColorsOpen by remember { mutableStateOf(false) }

    val backgroundBitmap = remember(hasImage, imageVersion) {
        if (!hasImage) null else runCatching {
            BitmapFactory.decodeFile(moduThemeSourceFile(context, themeId).absolutePath)
        }.getOrNull()
    }

    val imageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) { moduSaveThemeImage(context, uri, themeId) }
            if (ok) {
                hasImage = true
                backgroundMode = "image"
                imageVersion++
                withContext(Dispatchers.Main) { onNotify("Foto adicionada ao tema") }
            } else {
                withContext(Dispatchers.Main) { onNotify("Não foi possível ler a imagem") }
            }
        }
    }
    // octet-stream evita o SAF anexar ".json" ao nome .modutheme
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val payload = moduJson.encodeToString(buildEditorTheme(themeId, name, colors, borders, keyOpacity, backgroundDim, hasImage, editing))
        scope.launch {
            val ok = withContext(Dispatchers.IO) { writeTextToUri(context, uri, payload) }
            withContext(Dispatchers.Main) { onNotify(if (ok) "Tema exportado como .modutheme" else "Não foi possível exportar o tema") }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) { readTextFromUri(context, uri) }
            val parsed = runCatching { moduJson.decodeFromString<ModuThemeFile>(text ?: "") }.getOrNull()
            val validation = validateThemeFile(parsed)
            if (validation != null || parsed == null) {
                withContext(Dispatchers.Main) { onNotify("Arquivo inválido: ${validation ?: "JSON"}" ) }
            } else {
                colors.clear()
                colors.putAll(parsed.colorMap())
                name = parsed.name
                borders = parsed.keyBorders
                keyOpacity = parsed.keyOpacity
                backgroundDim = parsed.backgroundDim
                hasImage = parsed.hasBackgroundImage && moduThemeHasSourceImage(context, themeId)
                backgroundMode = if (hasImage) "image" else "solid"
                imageVersion++
                withContext(Dispatchers.Main) {
                    onNotify(if (parsed.hasBackgroundImage) "Tema importado (sem a foto)" else "Tema importado para o editor")
                }
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = p.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ModuPageHeader("Estúdio de Temas", "Prévia ao vivo, cores e .modutheme", onClose)

                ModuCard {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModuThemePreview(
                            colors = colors,
                            borders = borders,
                            keyOpacity = keyOpacity,
                            backgroundImage = if (backgroundMode == "image") backgroundBitmap else null,
                            backgroundDim = backgroundDim,
                            modifier = Modifier.fillMaxWidth().height(188.dp),
                        )
                        Text(
                            if (borders) "Bordas ativas · teclas delimitadas e translúcidas" else "Bordas desligadas · letras soltas sobre o fundo",
                            fontSize = 11.sp,
                            color = p.textSecondary,
                        )
                    }
                }

                ModuSection("Fluxo fácil") {
                    ModuCard {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Nome do tema", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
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
                        ModuToggleRow(
                            "Bordas das teclas",
                            "Delimita as teclas; desligado deixa as letras flutuando",
                            borders,
                        ) { borders = it }
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Fundo do tema", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
                            ModuSegmented(
                                options = listOf("Cor sólida" to "solid", "Imagem" to "image"),
                                selected = backgroundMode,
                                onSelect = { mode ->
                                    backgroundMode = mode
                                    if (mode == "image" && !hasImage) imageLauncher.launch(arrayOf("image/*"))
                                },
                                modifier = Modifier.fillMaxWidth(),
                                glyphs = listOf(ModuGlyph.PALETTE, ModuGlyph.IMAGE),
                            )
                            if (backgroundMode == "image") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ModuPillButton(
                                        if (hasImage) "Trocar foto" else "Escolher foto da galeria",
                                        { imageLauncher.launch(arrayOf("image/*")) },
                                        icon = ModuGlyph.IMAGE,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (hasImage) {
                                        ModuPillButton(
                                            "Remover",
                                            {
                                                moduDeleteThemeImage(context, themeId)
                                                hasImage = false
                                                backgroundMode = "solid"
                                                imageVersion++
                                                onNotify("Foto removida do tema")
                                            },
                                            variant = "danger",
                                            icon = ModuGlyph.TRASH,
                                        )
                                    }
                                }
                                ModuSliderRow(
                                    title = "Escurecer fundo",
                                    subtitle = "Véu escuro para manter as letras legíveis",
                                    value = backgroundDim.toFloat(),
                                    range = 0f..80f,
                                    steps = 15,
                                    valueLabel = { "${it.roundToInt()}%" },
                                    onValueChange = { backgroundDim = it.roundToInt() },
                                    enabled = hasImage,
                                )
                                ModuSliderRow(
                                    title = "Opacidade das teclas",
                                    subtitle = if (borders) "Deixe a foto aparecer atrás das teclas" else "Ative as bordas das teclas para usar",
                                    value = keyOpacity.toFloat(),
                                    range = 15f..100f,
                                    steps = 16,
                                    valueLabel = { "${it.roundToInt()}%" },
                                    onValueChange = { keyOpacity = it.roundToInt() },
                                    enabled = borders,
                                    divider = false,
                                )
                                if (!hasImage) {
                                    Text(
                                        "Nenhuma foto escolhida ainda.",
                                        fontSize = 11.5.sp,
                                        color = p.textSecondary,
                                    )
                                }
                            }
                        }
                        ModuDivider()
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Cores principais", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                listOf(
                                    "Fundo" to ColorType.MAIN_BACKGROUND,
                                    "Teclas" to ColorType.KEY_BACKGROUND,
                                    "Destaque" to ColorType.ACTION_KEY_BACKGROUND,
                                    "Texto" to ColorType.KEY_TEXT,
                                    "Funcionais" to ColorType.FUNCTIONAL_KEY_BACKGROUND,
                                ).forEach { (label, type) ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { pickerTarget = type }
                                            .padding(vertical = 4.dp),
                                    ) {
                                        Box(
                                            Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(Color(colors[type] ?: 0xFFEFEFF2.toInt()))
                                                .border(1.5.dp, p.border, CircleShape),
                                        )
                                        Text(label, fontSize = 9.5.sp, color = p.textSecondary, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                ModuAdvancedAccordion {
                    ModuCard {
                        moduAdvancedThemeTokens.forEachIndexed { index, (label, type) ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { pickerTarget = type }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(colors[type] ?: 0xFFEFEFF2.toInt()))
                                        .border(1.dp, p.border, CircleShape),
                                )
                                Text(label, fontSize = 13.5.sp, color = p.text, modifier = Modifier.weight(1f))
                                Text("Editar", fontSize = 11.5.sp, color = p.accentText)
                            }
                            if (index != moduAdvancedThemeTokens.lastIndex) ModuDivider()
                        }
                        ModuActionRow(
                            "Todas as cores do tema",
                            "Personalize cada token de cor do motor",
                            onClick = { allColorsOpen = true },
                            divider = false,
                        )
                    }
                    ModuCard {
                        ModuActionRow("Exportar .modutheme", "Salvar uma cópia do tema", onClick = {
                            exportLauncher.launch("${name.trim().ifBlank { "tema" }}.modutheme")
                        })
                        ModuActionRow("Importar .modutheme", "Abrir um tema de outro aparelho", onClick = {
                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        })
                        ModuActionRow("Copiar tema", "Copia o JSON para a área de transferência", onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val payload = moduJson.encodeToString(buildEditorTheme(themeId, name, colors, borders, keyOpacity, backgroundDim, hasImage, editing))
                            clipboard.setPrimaryClip(ClipData.newPlainText("modutheme", payload))
                            onNotify("Tema copiado para a área de transferência")
                        }, divider = false)
                    }
                }

                Text(
                    "Salvar e aplicar grava as cores, as bordas e a foto nas preferências reais do HeliBoard e recarrega o teclado.",
                    fontSize = 11.5.sp,
                    color = p.textSecondary,
                )
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .background(p.surface)
                    .border(1.dp, p.border)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ModuPillButton(
                    "Cancelar",
                    {
                        if (editing == null) moduDeleteThemeImage(context, themeId)
                        onClose()
                    },
                    variant = "outline",
                    modifier = Modifier.weight(1f),
                )
                ModuPillButton(
                    "Salvar e Aplicar",
                    {
                        val cleanName = name.trim().ifBlank { "Meu tema" }
                        val engineName = editing?.engineName?.ifBlank { editing.name }
                            ?: KeyboardTheme.getUnusedThemeName(cleanName, prefs)
                        val theme = ModuThemeFile(
                            name = cleanName,
                            colors = moduThemeColors(colors),
                            keyBorders = borders,
                            keyOpacity = keyOpacity,
                            backgroundDim = backgroundDim,
                            hasBackgroundImage = hasImage && backgroundBitmap != null,
                            id = themeId,
                            engineName = engineName,
                        )
                        applyModuTheme(context, theme)
                        upsertTheme(prefs, theme)
                        onNotify("Tema \"$cleanName\" salvo e aplicado")
                        onClose()
                    },
                    icon = ModuGlyph.CHECK,
                    modifier = Modifier.weight(1.4f),
                )
            }
        }
    }

    pickerTarget?.let { type ->
        ModuColorPickerDialog(
            title = moduThemeTokenLabel(type),
            initialColor = colors[type] ?: 0xFFEFEFF2.toInt(),
            onDismiss = { pickerTarget = null },
            onPick = { picked ->
                colors[type] = picked
                pickerTarget = null
            },
        )
    }

    if (allColorsOpen) {
        AllThemeColorsDialog(
            colors = colors,
            onPick = { type -> allColorsOpen = false; pickerTarget = type },
            onDismiss = { allColorsOpen = false },
        )
    }
}

private fun buildEditorTheme(
    id: String,
    name: String,
    colors: Map<ColorType, Int>,
    borders: Boolean,
    keyOpacity: Int,
    backgroundDim: Int,
    hasImage: Boolean,
    editing: ModuThemeFile?,
): ModuThemeFile = ModuThemeFile(
    name = name.trim().ifBlank { "Meu tema" },
    colors = moduThemeColors(colors),
    keyBorders = borders,
    keyOpacity = keyOpacity,
    backgroundDim = backgroundDim,
    hasBackgroundImage = hasImage,
    id = id,
    engineName = editing?.engineName.orEmpty(),
)

@Composable
private fun AllThemeColorsDialog(
    colors: Map<ColorType, Int>,
    onPick: (ColorType) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = moduPalette()
    var query by remember { mutableStateOf("") }
    val known = moduPrimaryThemeTokens.map { it.second } + moduAdvancedThemeTokens.map { it.second }
    val remaining = ColorType.entries.filterNot { it in known }
        .filter { query.isBlank() || moduThemeTokenLabel(it).contains(query, true) || it.name.contains(query, true) }
    ModuDialog("Todas as cores", "Tokens de cor suportados pelo motor", onDismiss) {
        ModuSearchField(query, { query = it }, "Buscar cor")
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            remaining.forEachIndexed { index, type ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onPick(type) }
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(colors[type]?.let { Color(it) } ?: p.surfaceAlt)
                            .border(1.dp, p.border, CircleShape),
                    )
                    Text(moduThemeTokenLabel(type), fontSize = 13.sp, color = p.text, modifier = Modifier.weight(1f))
                }
                if (index != remaining.lastIndex) ModuDivider()
            }
            if (remaining.isEmpty()) {
                Text("Nenhuma cor encontrada.", fontSize = 12.5.sp, color = p.textSecondary)
            }
        }
        ModuDialogActions("Fechar", null, onDismiss, dismissLabel = "Fechar")
    }
}

// ---------------------------------------------------------------------------------------------
// Galeria de temas
// ---------------------------------------------------------------------------------------------

@Composable
fun ModuThemeGallery(
    store: ModuThemeStore,
    selection: ModuThemeSelection,
    borders: Boolean,
    onBordersChange: (Boolean) -> Unit,
    onSelect: (ModuThemeSelection) -> Unit,
    onCreate: () -> Unit,
    onEdit: (ModuThemeFile) -> Unit,
    onDelete: (ModuThemeFile) -> Unit,
    onApply: () -> Unit,
) {
    val p = moduPalette()
    val ctx = LocalContext.current
    var deleteTarget by remember { mutableStateOf<ModuThemeFile?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuSection("Meus temas") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "create") {
                    Column(
                        Modifier
                            .width(132.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(p.surface)
                            .border(1.5.dp, p.accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                            .clickable { onCreate() }
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(p.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) { ModuIcon(ModuGlyph.PLUS, size = 20.dp, color = p.accentText) }
                        Text("Novo tema", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.text, maxLines = 1)
                        Text("Abrir Estúdio", fontSize = 10.5.sp, color = p.textSecondary, maxLines = 1)
                    }
                }
                if (store.themes.isEmpty()) {
                    item(key = "empty") {
                        Column(
                            Modifier
                                .width(210.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(p.surfaceAlt)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("Nenhum tema salvo", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                            Text(
                                "Crie um tema no Estúdio com foto, bordas e suas cores.",
                                fontSize = 11.sp,
                                color = p.textSecondary,
                                lineHeight = 15.sp,
                            )
                        }
                    }
                }
                items(store.themes.size, key = { index -> store.themes[index].id.ifBlank { "saved$index" } }) { index ->
                    val theme = store.themes[index]
                    val selected = selection is ModuThemeSelection.Saved && selection.theme.id == theme.id
                    Column(
                        Modifier
                            .width(132.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(p.surface)
                            .border(2.dp, if (selected) p.accent else p.border, RoundedCornerShape(16.dp))
                            .clickable { onSelect(ModuThemeSelection.Saved(theme)) }
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val bitmap = remember(theme.id, theme.hasBackgroundImage) {
                            if (theme.hasBackgroundImage) runCatching {
                                BitmapFactory.decodeFile(moduThemeSourceFile(ctx, theme.id).absolutePath)
                            }.getOrNull() else null
                        }
                        ModuThemeThumb(
                            colors = theme.colorMap(),
                            backgroundImage = bitmap,
                            backgroundDim = theme.backgroundDim,
                            modifier = Modifier.fillMaxWidth().height(76.dp),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                theme.name,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = p.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) ModuIcon(ModuGlyph.CHECK, size = 13.dp, color = p.green)
                        }
                    }
                }
            }
        }

        ModuSection("Temas prontos") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                moduGalleryPresets.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { preset ->
                            val selected = selection is ModuThemeSelection.Preset && selection.preset.id == preset.id
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(p.surface)
                                    .border(2.dp, if (selected) p.accent else p.border, RoundedCornerShape(16.dp))
                                    .clickable { onSelect(ModuThemeSelection.Preset(preset)) }
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ModuThemeThumb(
                                    colors = preset.colors,
                                    backgroundImage = null,
                                    backgroundDim = 0,
                                    modifier = Modifier.fillMaxWidth().height(66.dp),
                                )
                                Text(
                                    preset.name,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = p.text,
                                    maxLines = 2,
                                    lineHeight = 13.sp,
                                )
                                Text(preset.subtitle, fontSize = 9.5.sp, color = p.textSecondary, maxLines = 1)
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        ModuSection("Prévia rápida") {
            ModuCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            selection.displayName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.text,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            when (selection) {
                                is ModuThemeSelection.Saved -> "Meu tema"
                                is ModuThemeSelection.Preset -> "Pronto"
                            },
                            fontSize = 10.5.sp,
                            color = p.accentText,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(p.accentSoft)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    val previewBitmap = if (selection is ModuThemeSelection.Saved && selection.theme.hasBackgroundImage) {
                        remember(selection.theme.id) {
                            runCatching {
                                BitmapFactory.decodeFile(moduThemeSourceFile(ctx, selection.theme.id).absolutePath)
                            }.getOrNull()
                        }
                    } else null
                    ModuThemePreview(
                        colors = selection.colors,
                        borders = borders,
                        keyOpacity = (selection as? ModuThemeSelection.Saved)?.theme?.keyOpacity ?: 100,
                        backgroundImage = previewBitmap,
                        backgroundDim = (selection as? ModuThemeSelection.Saved)?.theme?.backgroundDim ?: 0,
                        modifier = Modifier.fillMaxWidth().height(172.dp),
                    )
                    ModuToggleRow(
                        "Bordas das teclas",
                        "Aplica o mesmo estilo no teclado real",
                        borders,
                        divider = false,
                    ) { onBordersChange(it) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModuPillButton(
                            "Aplicar tema",
                            onApply,
                            icon = ModuGlyph.CHECK,
                            modifier = Modifier.weight(1f),
                        )
                        if (selection is ModuThemeSelection.Saved) {
                            ModuPillButton(
                                "Editar",
                                { onEdit(selection.theme) },
                                variant = "secondary",
                                icon = ModuGlyph.PENCIL,
                            )
                            ModuPillButton(
                                "Excluir",
                                { deleteTarget = selection.theme },
                                variant = "danger",
                                icon = ModuGlyph.TRASH,
                            )
                        }
                    }
                    if (selection is ModuThemeSelection.Preset && selection.preset.requiresDynamicColor && android.os.Build.VERSION.SDK_INT < 31) {
                        Text(
                            "Material Dinâmico exige Android 12+; neste aparelho o tema usa a paleta clara.",
                            fontSize = 11.sp,
                            color = p.textSecondary,
                        )
                    }
                }
            }
        }
    }

    deleteTarget?.let { theme ->
        ModuConfirmDialog(
            "Excluir tema",
            "O tema \"${theme.name}\" será removido de Meus temas. O teclado continua com as cores atuais até você aplicar outro tema.",
            "Excluir",
            onConfirm = {
                onDelete(theme)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
        )
    }
}
