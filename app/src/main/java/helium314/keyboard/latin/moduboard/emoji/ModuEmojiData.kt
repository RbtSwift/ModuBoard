// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.emoji

import android.content.Context
import androidx.core.content.edit
import helium314.keyboard.latin.utils.prefs
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.Normalizer
import java.util.Locale

/**
 * Índice offline de emojis do ModuBoard, gerado a partir do Emojibase
 * (`tools/build_emojibase.py`) em `assets/emojibase/emojibase.json`.
 *
 * O arquivo já vem normalizado (sem acentos, minúsculas) para PT-BR e EN, então a
 * busca em tempo de execução é só comparação de prefixo/substring — sem rede e sem
 * dicionário auxiliar.
 */
@Serializable
data class ModuEmoji(
    /** O caractere do emoji. */
    val e: String,
    /** Hexcode oficial do Emojibase. */
    val h: String = "",
    /** Nome em português. */
    val pt: String = "",
    /** Nome em inglês. */
    val en: String = "",
    /** Tags normalizadas (PT + EN + shortcodes), separadas por espaço. */
    val t: String = "",
    /** Grupo oficial 0..9. */
    val g: Int = 0,
    /** Variantes de tom de pele (🏻..🏿), quando existem. */
    val k: List<String> = emptyList(),
) {
    /** Label para exibição, preferindo o português. */
    val label: String get() = pt.ifBlank { en }
}

@Serializable
data class ModuEmojiDataset(
    val source: String = "",
    val groups: List<String> = emptyList(),
    val emojis: List<ModuEmoji> = emptyList(),
)

object ModuEmojiIndex {
    const val ASSET = "emojibase/emojibase.json"
    const val MAX_RESULTS = 120

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Volatile
    private var cached: ModuEmojiDataset? = null

    /** Remove acentos e caixa alta, para comparar "coração" com "coracao". */
    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        val out = StringBuilder(decomposed.length)
        for (c in decomposed) {
            if (Character.getType(c) == Character.NON_SPACING_MARK.toInt()) continue
            out.append(c)
        }
        return out.toString().trim()
    }

    fun parse(raw: String): ModuEmojiDataset = json.decodeFromString(raw)

    fun load(context: Context): ModuEmojiDataset {
        cached?.let { return it }
        val dataset = runCatching {
            context.assets.open(ASSET).bufferedReader().use { it.readText() }
        }.map { parse(it) }.getOrElse { ModuEmojiDataset() }
        cached = dataset
        return dataset
    }

    /**
     * Busca por uma ou mais palavras, em PT-BR ou EN, sem acento. Todas as palavras
     * precisam aparecer (label com substring, tags com prefixo de palavra).
     */
    fun search(
        dataset: ModuEmojiDataset,
        query: String,
        limit: Int = MAX_RESULTS,
    ): List<ModuEmoji> {
        val tokens = normalize(query).split(' ').filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        // pontuação menor = melhor: label com prefixo, label contido, tag exata, tag com prefixo
        return dataset.emojis.asSequence()
            .mapNotNull { emoji ->
                val scores = tokens.map { token -> scoreOf(emoji, token) }
                if (scores.any { it < 0 }) null else scores.sum() to emoji
            }
            .sortedBy { it.first }
            .map { it.second }
            .take(limit)
            .toList()
    }

    /** -1 = não casa; 0..3 = qualidade da correspondência (menor é melhor). */
    private fun scoreOf(emoji: ModuEmoji, token: String): Int {
        val label = if (emoji.pt.isBlank() && emoji.en.isBlank()) "" else normalize("${emoji.pt} ${emoji.en}")
        if (label.startsWith(token)) return 0
        if (label.contains(token)) return 1
        val tags = emoji.t
        var start = 0
        var best = -1
        while (start < tags.length) {
            val end = tags.indexOf(' ', start).let { if (it < 0) tags.length else it }
            val length = end - start
            if (length >= token.length && tags.regionMatches(start, token, 0, token.length)) {
                val score = if (length == token.length) 1 else 2
                best = if (best < 0) score else minOf(best, score)
                if (best == 1) return best
            }
            start = end + 1
        }
        return best
    }

    fun inGroup(dataset: ModuEmojiDataset, group: Int): List<ModuEmoji> =
        dataset.emojis.filter { it.g == group }

    fun byCharacter(dataset: ModuEmojiDataset): Map<String, ModuEmoji> =
        dataset.emojis.associateBy { it.e }

    /** Recentes são um array JSON simples de strings (emoji). */
    fun parseRecents(raw: String): List<String> =
        runCatching { json.decodeFromString<List<String>>(raw.ifBlank { "[]" }) }.getOrElse { emptyList() }

    fun encodeRecents(emojis: List<String>): String =
        Json.encodeToString(emojis)

    /** Índice do tom de pele configurado (0 = neutro, 1..5 = tons). */
    fun skinIndex(skin: String): Int {
        val tones = listOf("🏻", "🏼", "🏽", "🏾", "🏿")
        val index = tones.indexOf(skin)
        return if (index < 0) 0 else index + 1
    }

    /** Emoji já com o tom de pele aplicado; cai no neutro quando não há variantes. */
    fun withSkin(emoji: ModuEmoji, skinIndex: Int): String =
        if (skinIndex in 1..5 && emoji.k.size >= 5) emoji.k[skinIndex - 1] else emoji.e
}

/** Recentes do painel de emojis, persistidos em `moduboard_emoji_recents`. */
object ModuEmojiRecents {
    const val KEY = "moduboard_emoji_recents"
    const val MAX = 36

    /** Regra pura (testável): move o emoji para o topo e corta no limite. */
    fun merge(existing: List<String>, emoji: String, max: Int = MAX): List<String> {
        if (emoji.isEmpty()) return existing
        val list = existing.filter { it != emoji }.toMutableList()
        list.add(0, emoji)
        return list.take(max)
    }

    fun load(context: Context): List<String> = runCatching {
        ModuEmojiIndex.parseRecents(context.prefs().getString(KEY, "[]").orEmpty())
    }.getOrElse { emptyList() }

    fun add(context: Context, emoji: String) {
        val updated = merge(load(context), emoji)
        context.prefs().edit { putString(KEY, ModuEmojiIndex.encodeRecents(updated)) }
    }

    fun clear(context: Context) {
        context.prefs().edit { putString(KEY, "[]") }
    }
}
