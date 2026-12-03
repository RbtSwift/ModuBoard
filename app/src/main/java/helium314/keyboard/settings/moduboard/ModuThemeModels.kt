// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import androidx.core.content.edit
import androidx.core.graphics.toColorInt
import helium314.keyboard.keyboard.ColorSetting
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.common.FileUtils
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.EnumMap

val moduJson = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true; isLenient = true }

// ---------------------------------------------------------------------------------------------
// Formato .modutheme (v2, retrocompatível com v1)
// ---------------------------------------------------------------------------------------------

@Serializable
data class ModuThemeColor(val name: String, val color: Int)

@Serializable
data class ModuThemeFile(
    val format: String = "modutheme",
    val version: Int = 2,
    val name: String,
    val colors: List<ModuThemeColor>,
    val keyBorders: Boolean = false,
    val keyOpacity: Int = 100,
    val backgroundDim: Int = 0,
    val hasBackgroundImage: Boolean = false,
    val id: String = "",
    val engineName: String = "",
)

const val MODU_THEME_VERSION = 2
const val PREF_MODU_THEMES = "modu_themes"

/** Nomes legados do editor de cores do HeliBoard -> tokens reais do motor. */
private val legacyThemeColorNames = mapOf(
    "accent" to ColorType.ACTION_KEY_BACKGROUND,
    "gesture" to ColorType.GESTURE_TRAIL,
    "suggestion_text" to ColorType.SUGGESTION_VALID_WORD,
    "text" to ColorType.KEY_TEXT,
    "hint_text" to ColorType.KEY_HINT_TEXT,
    "keys" to ColorType.KEY_BACKGROUND,
    "functional_keys" to ColorType.FUNCTIONAL_KEY_BACKGROUND,
    "spacebar" to ColorType.SPACE_BAR_BACKGROUND,
    "spacebar_text" to ColorType.SPACE_BAR_TEXT,
    "background" to ColorType.MAIN_BACKGROUND,
)

fun moduColorTypeOf(name: String): ColorType? {
    val normalized = name.trim().uppercase()
    ColorType.entries.firstOrNull { it.name == normalized }?.let { return it }
    return legacyThemeColorNames[name.trim().lowercase()]
}

fun ModuThemeFile.colorMap(): Map<ColorType, Int> = colors.mapNotNull { color ->
    moduColorTypeOf(color.name)?.let { it to color.color }
}.toMap()

fun moduThemeColors(map: Map<ColorType, Int>): List<ModuThemeColor> =
    ColorType.entries.mapNotNull { type -> map[type]?.let { ModuThemeColor(type.name, it) } }

fun validateThemeFile(file: ModuThemeFile?): String? {
    if (file == null) return "JSON inválido ou formato desconhecido"
    if (file.format != "modutheme") return "formato esperado: modutheme"
    if (file.version !in 1..MODU_THEME_VERSION) return "versão ${file.version} não suportada"
    if (file.name.isBlank()) return "nome do tema ausente"
    if (file.colors.isEmpty()) return "o tema não tem cores"
    if (file.keyOpacity !in 0..100) return "opacidade das teclas inválida"
    if (file.backgroundDim !in 0..80) return "escurecimento do fundo inválido"
    val invalid = file.colors.firstOrNull { moduColorTypeOf(it.name) == null }
    if (invalid != null) return "cor desconhecida: ${invalid.name}"
    return null
}

/** Exporta o tema em uso. Mantém as cores legadas e os campos novos do formato v2. */
fun buildThemeFile(prefs: SharedPreferences, themeName: String): ModuThemeFile {
    val settings = runCatching { KeyboardTheme.readUserColors(prefs, themeName) }.getOrDefault(emptyList())
    val map = linkedMapOf<ColorType, Int>()
    settings.forEach { setting ->
        val type = moduColorTypeOf(setting.name) ?: return@forEach
        setting.color?.let { map[type] = it }
    }
    return ModuThemeFile(
        name = themeName,
        colors = moduThemeColors(map),
        keyBorders = prefs.getBoolean(Settings.PREF_THEME_KEY_BORDERS, Defaults.PREF_THEME_KEY_BORDERS),
    )
}

// ---------------------------------------------------------------------------------------------
// "Meus temas": temas salvos pelo usuário
// ---------------------------------------------------------------------------------------------

@Serializable
data class ModuThemeStore(val themes: List<ModuThemeFile> = emptyList())

fun readThemeStore(prefs: SharedPreferences): ModuThemeStore {
    val raw = prefs.getString(PREF_MODU_THEMES, null) ?: return ModuThemeStore()
    return runCatching { moduJson.decodeFromString<ModuThemeStore>(raw) }.getOrDefault(ModuThemeStore())
}

fun writeThemeStore(prefs: SharedPreferences, store: ModuThemeStore) {
    prefs.edit { putString(PREF_MODU_THEMES, moduJson.encodeToString(store)) }
}

/** Insere ou substitui (pelo id) um tema salvo. */
fun upsertTheme(prefs: SharedPreferences, theme: ModuThemeFile): ModuThemeStore {
    val current = readThemeStore(prefs)
    val next = current.themes.filterNot { it.id.isNotEmpty() && it.id == theme.id }
        .filterNot { theme.id.isEmpty() && it.name.equals(theme.name, true) } + theme
    return ModuThemeStore(next).also { writeThemeStore(prefs, it) }
}

fun deleteTheme(prefs: SharedPreferences, id: String): ModuThemeStore {
    val next = ModuThemeStore(readThemeStore(prefs).themes.filterNot { it.id == id })
    writeThemeStore(prefs, next)
    return next
}

fun moduDeleteEngineTheme(prefs: SharedPreferences, engineName: String) {
    if (engineName.isBlank()) return
    prefs.edit {
        remove(Settings.PREF_USER_COLORS_PREFIX + engineName)
        remove(Settings.PREF_USER_ALL_COLORS_PREFIX + engineName)
        remove(Settings.PREF_USER_MORE_COLORS_PREFIX + engineName)
    }
}

// ---------------------------------------------------------------------------------------------
// Escrita no motor: cores, bordas, opacidade e imagem de fundo
// ---------------------------------------------------------------------------------------------

fun moduApplyAlpha(color: Int, percent: Int): Int {
    val alpha = (((color ushr 24) and 0xFF) * percent.coerceIn(0, 100) + 50) / 100
    return (alpha shl 24) or (color and 0x00FFFFFF)
}

private fun keyAlphaFor(theme: ModuThemeFile): Int = if (theme.keyBorders) theme.keyOpacity else 100

private fun buildLegacyColorSettings(theme: ModuThemeFile, colors: Map<ColorType, Int>): List<ColorSetting> {
    val keyAlpha = keyAlphaFor(theme)
    fun color(type: ColorType, alpha: Boolean = false): Int? =
        colors[type]?.let { if (alpha) moduApplyAlpha(it, keyAlpha) else it }
    return listOf(
        ColorSetting(KeyboardTheme.COLOR_ACCENT, false, color(ColorType.ACTION_KEY_BACKGROUND)),
        ColorSetting(KeyboardTheme.COLOR_GESTURE, false, color(ColorType.GESTURE_TRAIL)),
        ColorSetting(KeyboardTheme.COLOR_SUGGESTION_TEXT, false, color(ColorType.SUGGESTION_VALID_WORD)),
        ColorSetting(KeyboardTheme.COLOR_TEXT, false, color(ColorType.KEY_TEXT)),
        ColorSetting(KeyboardTheme.COLOR_HINT_TEXT, false, color(ColorType.KEY_HINT_TEXT)),
        ColorSetting(KeyboardTheme.COLOR_KEYS, false, color(ColorType.KEY_BACKGROUND, alpha = true)),
        ColorSetting(KeyboardTheme.COLOR_FUNCTIONAL_KEYS, false, color(ColorType.FUNCTIONAL_KEY_BACKGROUND, alpha = true)),
        ColorSetting(KeyboardTheme.COLOR_SPACEBAR, false, color(ColorType.SPACE_BAR_BACKGROUND, alpha = true)),
        ColorSetting(KeyboardTheme.COLOR_SPACEBAR_TEXT, false, color(ColorType.SPACE_BAR_TEXT)),
        ColorSetting(KeyboardTheme.COLOR_BACKGROUND, false, color(ColorType.MAIN_BACKGROUND)),
    )
}

private fun buildAllColors(theme: ModuThemeFile, colors: Map<ColorType, Int>): EnumMap<ColorType, Int> {
    val keyAlpha = keyAlphaFor(theme)
    val map = EnumMap<ColorType, Int>(ColorType::class.java)
    colors.forEach { (type, value) ->
        val translucent = type == ColorType.KEY_BACKGROUND ||
            type == ColorType.FUNCTIONAL_KEY_BACKGROUND ||
            type == ColorType.SPACE_BAR_BACKGROUND
        map[type] = when {
            // Sem bordas o motor usa AllColors (PREF_USER_MORE_COLORS=2), que não aplica o estado
            // transparente do modo borderless. Deixar as teclas transparentes aqui é o que faz as
            // letras flutuarem limpas sobre a foto/sólido, como no preview do Estúdio.
            !theme.keyBorders && (type == ColorType.KEY_BACKGROUND || type == ColorType.FUNCTIONAL_KEY_BACKGROUND) -> 0
            translucent -> moduApplyAlpha(value, keyAlpha)
            else -> value
        }
    }
    return map
}

/** Arquivo interno da foto de um tema salvo (o motor usa um arquivo fixo por orientação). */
fun moduThemeSourceFile(context: Context, id: String): File {
    val filesDir = Settings.getCustomFontFile(context).parentFile ?: context.filesDir
    return File(filesDir, "modu_theme_bg_${id.ifBlank { "rascunho" }}.img")
}

fun moduThemeHasSourceImage(context: Context, id: String): Boolean =
    id.isNotBlank() && moduThemeSourceFile(context, id).isFile()

fun moduSaveThemeImage(context: Context, uri: Uri, id: String): Boolean {
    val destination = moduThemeSourceFile(context, id)
    destination.parentFile?.mkdirs()
    val copied = runCatching {
        FileUtils.copyContentUriToNewFile(uri, context, destination)
        destination.isFile && destination.length() > 0L
    }.getOrDefault(false)
    if (!copied) return false
    return runCatching { BitmapFactory.decodeFile(destination.absolutePath) != null }.getOrDefault(false)
}

fun moduDeleteThemeImage(context: Context, id: String) {
    runCatching { moduThemeSourceFile(context, id).delete() }
}

fun moduDimBitmap(bitmap: Bitmap, dimPercent: Int): Bitmap {
    val dim = dimPercent.coerceIn(0, 80)
    if (dim == 0) return bitmap
    val output = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    canvas.drawBitmap(bitmap, 0f, 0f, null)
    val paint = Paint().apply {
        color = android.graphics.Color.BLACK
        alpha = dim * 255 / 100
    }
    canvas.drawRect(0f, 0f, output.width.toFloat(), output.height.toFloat(), paint)
    return output
}

private fun writeBitmap(bitmap: Bitmap, file: File): Boolean = runCatching {
    file.parentFile?.mkdirs()
    FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    true
}.getOrDefault(false)

/** Remove a foto de fundo dos quatro arquivos do motor (dia/noite, retrato/paisagem). */
fun moduClearThemeBackground(context: Context) {
    Settings.getCustomBackgroundFile(context, false, false).delete()
    Settings.getCustomBackgroundFile(context, true, false).delete()
    Settings.getCustomBackgroundFile(context, false, true).delete()
    Settings.getCustomBackgroundFile(context, true, true).delete()
    runCatching { Settings.clearCachedBackgroundImages() }
}

private fun applyThemeBackground(context: Context, theme: ModuThemeFile) {
    val dayPortrait = Settings.getCustomBackgroundFile(context, false, false)
    val nightPortrait = Settings.getCustomBackgroundFile(context, true, false)
    if (!theme.hasBackgroundImage) {
        moduClearThemeBackground(context)
        return
    }
    val source = moduThemeSourceFile(context, theme.id)
    if (!source.isFile()) return
    val bitmap = BitmapFactory.decodeFile(source.absolutePath) ?: return
    val dimmed = moduDimBitmap(bitmap, theme.backgroundDim)
    writeBitmap(dimmed, dayPortrait)
    writeBitmap(dimmed, nightPortrait)
}

/**
 * Grava cores, bordas, opacidade e imagem no motor do HeliBoard e ativa o tema.
 * Retorna o nome interno usado nas preferências do motor.
 */
fun applyModuTheme(context: Context, theme: ModuThemeFile, reload: Boolean = true): String {
    val prefs = context.prefs()
    val engineName = theme.engineName.ifBlank { theme.name }
    val colors = theme.colorMap()
    runCatching {
        KeyboardTheme.writeUserColors(prefs, engineName, buildLegacyColorSettings(theme, colors))
        KeyboardTheme.writeUserMoreColors(prefs, engineName, 2)
        KeyboardTheme.writeUserAllColors(prefs, engineName, buildAllColors(theme, colors))
    }
    prefs.edit {
        putString(Settings.PREF_THEME_COLORS, engineName)
        putString(Settings.PREF_THEME_COLORS_NIGHT, engineName)
        putBoolean(Settings.PREF_THEME_KEY_BORDERS, theme.keyBorders)
        putString(ModuPrefs.THEME_NAME, theme.name)
    }
    runCatching { applyThemeBackground(context, theme) }
    if (reload) {
        runCatching { Settings.clearCachedBackgroundImages() }
        runCatching { KeyboardSwitcher.getInstance().setThemeNeedsReload() }
    }
    return engineName
}

fun applyThemeFile(prefs: SharedPreferences, file: ModuThemeFile) {
    val context = Settings.getCurrentContext() ?: return
    applyModuTheme(context, file)
    upsertTheme(prefs, file)
}

/** Paleta efetiva do tema em uso (inclui presets e cores derivadas do motor). */
fun moduReadEffectiveColors(context: Context): Map<ColorType, Int> = runCatching {
    val colors = KeyboardTheme.getColorsForCurrentTheme(context)
    ColorType.entries.associateWith { colors.get(it) }
}.getOrDefault(emptyMap())

// ---------------------------------------------------------------------------------------------
// Presets da galeria
// ---------------------------------------------------------------------------------------------

data class ModuGalleryPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val enginePreset: String?,
    val colors: Map<ColorType, Int>,
    val keyBorders: Boolean,
    val dark: Boolean,
    val requiresDynamicColor: Boolean = false,
)

private fun presetColors(
    background: Int,
    key: Int,
    functional: Int,
    accent: Int,
    text: Int,
    hint: Int,
    spaceBar: Int = key,
    spaceBarText: Int = hint,
    suggestion: Int = text,
    gesture: Int = accent,
    navBar: Int = background,
    strip: Int = background,
    extra: Map<ColorType, Int> = emptyMap(),
): Map<ColorType, Int> = linkedMapOf(
    ColorType.MAIN_BACKGROUND to background,
    ColorType.KEY_BACKGROUND to key,
    ColorType.FUNCTIONAL_KEY_BACKGROUND to functional,
    ColorType.ACTION_KEY_BACKGROUND to accent,
    ColorType.ACTION_KEY_POPUP_KEYS_BACKGROUND to accent,
    ColorType.KEY_TEXT to text,
    ColorType.KEY_HINT_TEXT to hint,
    ColorType.SPACE_BAR_BACKGROUND to spaceBar,
    ColorType.SPACE_BAR_TEXT to spaceBarText,
    ColorType.SUGGESTION_VALID_WORD to suggestion,
    ColorType.GESTURE_TRAIL to gesture,
    ColorType.NAVIGATION_BAR to navBar,
    ColorType.STRIP_BACKGROUND to strip,
) + extra

val moduGalleryPresets: List<ModuGalleryPreset> = listOf(
    ModuGalleryPreset(
        id = "light",
        name = "Padrão (Adwaita)",
        subtitle = "Claro e neutro",
        enginePreset = KeyboardTheme.THEME_LIGHT,
        colors = presetColors(
            background = "#EFEFF2".toColorInt(),
            key = "#FFFFFF".toColorInt(),
            functional = "#E4E7EB".toColorInt(),
            accent = "#FF6EA0".toColorInt(),
            text = "#1E1E1E".toColorInt(),
            hint = "#6B7280".toColorInt(),
        ),
        keyBorders = false,
        dark = false,
    ),
    ModuGalleryPreset(
        id = "amoled",
        name = "AMOLED Preto Puro",
        subtitle = "Preto real, ideal para OLED",
        enginePreset = null,
        colors = presetColors(
            background = "#000000".toColorInt(),
            key = "#141414".toColorInt(),
            functional = "#1C1C1C".toColorInt(),
            accent = "#FF6EA0".toColorInt(),
            text = "#FFFFFF".toColorInt(),
            hint = "#B0B0B0".toColorInt(),
            navBar = "#000000".toColorInt(),
            strip = "#000000".toColorInt(),
            extra = mapOf(
                ColorType.EMOJI_SEARCH_BACKGROUND to "#000000".toColorInt(),
                ColorType.MORE_SUGGESTIONS_BACKGROUND to "#000000".toColorInt(),
                ColorType.POPUP_KEYS_BACKGROUND to "#1C1C1C".toColorInt(),
                ColorType.KEY_PREVIEW_BACKGROUND to "#1C1C1C".toColorInt(),
            ),
        ),
        keyBorders = false,
        dark = true,
    ),
    ModuGalleryPreset(
        id = "dynamic",
        name = "Material Dinâmico",
        subtitle = "Cores do papel de parede (Android 12+)",
        enginePreset = KeyboardTheme.THEME_DYNAMIC,
        colors = presetColors(
            background = "#F6F2F7".toColorInt(),
            key = "#FFFFFF".toColorInt(),
            functional = "#EADFEF".toColorInt(),
            accent = "#FF6EA0".toColorInt(),
            text = "#1C1B1F".toColorInt(),
            hint = "#5F5A66".toColorInt(),
        ),
        keyBorders = false,
        dark = false,
        requiresDynamicColor = true,
    ),
    ModuGalleryPreset(
        id = "adwaita_dark",
        name = "Adwaita Escuro",
        subtitle = "Escuro confortável",
        enginePreset = null,
        colors = presetColors(
            background = "#1E1E1E".toColorInt(),
            key = "#2E2E2E".toColorInt(),
            functional = "#3A3A3A".toColorInt(),
            accent = "#FF6EA0".toColorInt(),
            text = "#F3F4F6".toColorInt(),
            hint = "#9CA3AF".toColorInt(),
            navBar = "#1E1E1E".toColorInt(),
        ),
        keyBorders = true,
        dark = true,
    ),
    ModuGalleryPreset(
        id = "pink_modu",
        name = "Rosa ModuBoard",
        subtitle = "A identidade do ModuBoard",
        enginePreset = null,
        colors = presetColors(
            background = "#FDE7EF".toColorInt(),
            key = "#FFFFFF".toColorInt(),
            functional = "#F6D3E1".toColorInt(),
            accent = "#D93870".toColorInt(),
            text = "#1E1E1E".toColorInt(),
            hint = "#9D5A74".toColorInt(),
        ),
        keyBorders = false,
        dark = false,
    ),
    ModuGalleryPreset(
        id = "ocean",
        name = "Oceano",
        subtitle = "Azul calmo",
        enginePreset = null,
        colors = presetColors(
            background = "#E8F1F8".toColorInt(),
            key = "#FFFFFF".toColorInt(),
            functional = "#D3E4F2".toColorInt(),
            accent = "#1C71D8".toColorInt(),
            text = "#10233A".toColorInt(),
            hint = "#54708C".toColorInt(),
        ),
        keyBorders = false,
        dark = false,
    ),
)

fun moduPresetByEngineId(id: String?): ModuGalleryPreset? =
    moduGalleryPresets.firstOrNull { it.enginePreset != null && it.enginePreset == id }

/** Aplica um preset da galeria (direto no motor, sem criar tema em "Meus temas"). */
fun applyGalleryPreset(context: Context, preset: ModuGalleryPreset, keyBorders: Boolean): String {
    val prefs = context.prefs()
    preset.enginePreset?.let { engine ->
        prefs.edit {
            putString(Settings.PREF_THEME_COLORS, engine)
            putString(Settings.PREF_THEME_COLORS_NIGHT, engine)
            putBoolean(Settings.PREF_THEME_KEY_BORDERS, keyBorders)
            putString(ModuPrefs.THEME_NAME, preset.name)
        }
        // Presets com motor próprio não passam por applyModuTheme: sem isto a foto do tema
        // anterior continuava atrás do teclado e do painel de emojis.
        moduClearThemeBackground(context)
        runCatching { KeyboardSwitcher.getInstance().setThemeNeedsReload() }
        return engine
    }
    // Nome determinístico: reaplicar o mesmo preset não cria "AMOLED Preto Puro1/2/3…".
    val engineName = "modu_preset_${preset.id}"
    val theme = ModuThemeFile(
        name = preset.name,
        colors = moduThemeColors(preset.colors),
        keyBorders = keyBorders,
        engineName = engineName,
    )
    prefs.edit { putString(ModuPrefs.THEME_NAME, preset.name) }
    return applyModuTheme(context, theme)
}

// ---------------------------------------------------------------------------------------------
// Mapeamento das chaves reais de Aparência (testável sem Compose)
// ---------------------------------------------------------------------------------------------

data class ModuAppearanceState(
    val themeKey: String,
    val keyBorders: Boolean,
    val dayNight: Boolean,
    val navbarColor: Boolean,
    val fontScale: Float,
    val hintFontScale: Float,
    val customIcons: Boolean,
    val spaceBarText: String,
    val shiftAccentIcon: Boolean,
)

fun readAppearanceState(prefs: SharedPreferences): ModuAppearanceState = ModuAppearanceState(
    themeKey = prefs.getString(Settings.PREF_THEME_COLORS, Defaults.PREF_THEME_COLORS) ?: Defaults.PREF_THEME_COLORS,
    keyBorders = prefs.getBoolean(Settings.PREF_THEME_KEY_BORDERS, Defaults.PREF_THEME_KEY_BORDERS),
    dayNight = prefs.getBoolean(Settings.PREF_THEME_DAY_NIGHT, Defaults.PREF_THEME_DAY_NIGHT),
    navbarColor = prefs.getBoolean(Settings.PREF_NAVBAR_COLOR, Defaults.PREF_NAVBAR_COLOR),
    fontScale = prefs.getFloat(Settings.PREF_FONT_SCALE, Defaults.PREF_FONT_SCALE),
    hintFontScale = prefs.getFloat(Settings.PREF_HINT_FONT_SCALE, Defaults.PREF_HINT_FONT_SCALE),
    customIcons = prefs.contains(Settings.PREF_CUSTOM_ICON_NAMES),
    spaceBarText = prefs.getString(Settings.PREF_SPACE_BAR_TEXT, Defaults.PREF_SPACE_BAR_TEXT) ?: Defaults.PREF_SPACE_BAR_TEXT,
    shiftAccentIcon = prefs.getBoolean(Settings.PREF_ACCENT_SHIFTED_ICON, Defaults.PREF_ACCENT_SHIFTED_ICON),
)

/** Bloco de "Cores principais" do Estúdio. */
val moduPrimaryThemeTokens: List<Pair<String, ColorType>> = listOf(
    "Fundo do teclado" to ColorType.MAIN_BACKGROUND,
    "Fundo das teclas" to ColorType.KEY_BACKGROUND,
    "Destaque (Enter)" to ColorType.ACTION_KEY_BACKGROUND,
    "Texto das teclas" to ColorType.KEY_TEXT,
    "Teclas funcionais" to ColorType.FUNCTIONAL_KEY_BACKGROUND,
)

/** Tokens extras da sanfona de personalização avançada. */
val moduAdvancedThemeTokens: List<Pair<String, ColorType>> = listOf(
    "Fundo da barra de espaço" to ColorType.SPACE_BAR_BACKGROUND,
    "Texto das dicas" to ColorType.KEY_HINT_TEXT,
    "Texto das sugestões" to ColorType.SUGGESTION_VALID_WORD,
    "Texto da barra de espaço" to ColorType.SPACE_BAR_TEXT,
    "Trilha de gestos" to ColorType.GESTURE_TRAIL,
    "Barra de sugestões" to ColorType.STRIP_BACKGROUND,
    "Barra de navegação" to ColorType.NAVIGATION_BAR,
)

fun moduThemeTokenLabel(type: ColorType): String =
    (moduPrimaryThemeTokens + moduAdvancedThemeTokens).firstOrNull { it.second == type }?.first
        ?: type.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
