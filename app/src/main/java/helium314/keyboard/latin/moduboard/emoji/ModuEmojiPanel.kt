// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.emoji

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Painel de emojis do teclado, alimentado pelo índice offline do Emojibase.
 *
 * Herda as cores do tema ativo (fundo, texto e accent) e ocupa a área das teclas, com o
 * rodapé `ABC`/`⌫` sempre acima da barra de gestos — a mesma correção de insets da 1.0.2.
 */
class ModuEmojiPanel(
    context: Context,
    private val panelBackground: Int,
    private val keyBackground: Int,
    private val textColor: Int,
    private val accent: Int,
    private val dataset: ModuEmojiDataset,
    recents: List<String>,
    private val initialSkin: Int,
    private val emojiScale: Float,
    private val onClose: () -> Unit,
    private val onCommit: (String) -> Unit,
    private val onDelete: () -> Unit,
    private val onSkinChanged: (String) -> Unit,
) : FrameLayout(context) {

    private val byChar: Map<String, ModuEmoji> = ModuEmojiIndex.byCharacter(dataset)
    private val tones = listOf("🏻", "🏼", "🏽", "🏾", "🏿")

    /** Grupos exibidos nas abas; "Componentes" (índice 2) não é uma categoria de uso. */
    private val visibleGroups: List<Int> = dataset.groups.indices.filter { it != 2 }

    private val main: LinearLayout
    private val searchBox: TextView
    private val keypad: LinearLayout
    private val tabsScroll: HorizontalScrollView
    private val tabsRow: LinearLayout
    private val grid: EmojiGridView
    private val overlay: LinearLayout

    private var skin = initialSkin
    private var searchMode = false
    private var query = StringBuilder()
    private var currentGroup = -1
    private var recentList: List<String> = recents
    private val tabChips = mutableListOf<TextView>()

    init {
        setBackgroundColor(panelBackground)

        main = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(6))
        }
        addView(main, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        /* ---------------------------------- busca ---------------------------------- */
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        searchBox = TextView(context).apply {
            text = "🔍  Buscar emoji em PT ou EN"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(textColor)
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = rounded(keyBackground, 18f)
            isSingleLine = true
            setOnClickListener { toggleSearchMode() }
        }
        header.addView(searchBox, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val clear = TextView(context).apply {
            text = "✕"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            setOnClickListener { if (query.isEmpty()) onClose() else clearQuery() }
        }
        header.addView(clear, LinearLayout.LayoutParams(dp(38), dp(34)))
        main.addView(header, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        /* --------------------------------- teclado --------------------------------- */
        keypad = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            visibility = GONE
            setPadding(0, dp(6), 0, 0)
        }
        listOf("qwertyuiop", "asdfghjkl", "zxcvbnm").forEach { row ->
            val line = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            row.forEach { char ->
                line.addView(keypadKey(char.toString()) { typeChar(char) }, keyParams())
            }
            keypad.addView(line, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(30)))
        }
        val lastRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        lastRow.addView(keypadKey("␣") { typeChar(' ') }, keyParams(weight = 2f))
        lastRow.addView(keypadKey("⌫") { backspaceQuery() }, keyParams(weight = 2f))
        keypad.addView(lastRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(30)))
        main.addView(keypad, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        /* ---------------------------------- abas ----------------------------------- */
        tabsScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
        }
        tabsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        tabsScroll.addView(tabsRow, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)))
        main.addView(tabsScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(34)))
        buildTabs()

        /* ---------------------------------- grade ---------------------------------- */
        grid = EmojiGridView(context).apply {
            onPick = { emoji -> commit(emoji) }
            onLongPick = { emoji, x, y -> showSkinPopup(emoji, x, y) }
            accentColor = accent
            textColorFallback = textColor
        }
        main.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        /* ---------------------------------- rodapé --------------------------------- */
        val footer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, 0)
        }
        footer.addView(
            footerButton("ABC") { onClose() },
            LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(6) },
        )
        footer.addView(
            footerButton("⌫") { onDelete() },
            LinearLayout.LayoutParams(0, dp(42), 1f),
        )
        main.addView(footer, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        /* --------------------------- popup de tons de pele -------------------------- */
        overlay = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(keyBackground, 22f)
            setPadding(dp(8), dp(6), dp(8), dp(6))
            visibility = GONE
        }
        addView(overlay, LayoutParams(LayoutParams.WRAP_CONTENT, dp(52)))

        selectGroup(if (recentList.isEmpty()) 1 else 0)
    }

    /* ------------------------------------ API ------------------------------------ */

    fun fitToNavigationBar() {
        post {
            val fromInsets =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    rootWindowInsets?.getInsets(WindowInsets.Type.navigationBars())?.bottom ?: 0
                } else {
                    @Suppress("DEPRECATION")
                    rootWindowInsets?.systemWindowInsetBottom ?: 0
                }
            val system = resources
            val id = system.getIdentifier("navigation_bar_height", "dimen", "android")
            val fromResource = if (id > 0) system.getDimensionPixelSize(id) else 0
            main.setPadding(dp(10), dp(8), dp(10), dp(6) + maxOf(fromInsets, fromResource, dp(24)))
        }
    }

    /** Abre já filtrado por uma palavra (usado pelas sugestões de emojis do teclado). */
    fun prefillSearch(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        searchMode = true
        keypad.visibility = GONE
        tabsScroll.visibility = GONE
        query = StringBuilder(cleaned.take(24))
        runSearch()
        updateTabStyles()
    }

    /* ---------------------------------- internals --------------------------------- */

    private fun buildTabs() {
        tabChips.clear()
        tabsRow.removeAllViews()
        val labels = buildList {
            add("🕘")
            visibleGroups.forEach { index -> add(categoryEmoji(index) + " " + shortName(dataset.groups[index])) }
        }
        labels.forEachIndexed { index, label ->
            val chip = TextView(context).apply {
                text = label
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setPadding(dp(10), dp(6), dp(10), dp(6))
                isSingleLine = true
                setOnClickListener { selectGroup(index) }
            }
            tabChips.add(chip)
            tabsRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30)))
        }
        updateTabStyles()
    }

    private fun categoryEmoji(group: Int): String = when (group) {
        0 -> "😀"
        1 -> "🧑"
        3 -> "🐻"
        4 -> "🍔"
        5 -> "✈️"
        6 -> "⚽"
        7 -> "💡"
        8 -> "🔣"
        9 -> "🏳️"
        else -> "•"
    }

    private fun shortName(name: String): String = when (name) {
        "Rostos e Emoções" -> "Rostos"
        "Pessoas e Corpo" -> "Pessoas"
        "Animais e Natureza" -> "Animais"
        "Comidas e Bebidas" -> "Comidas"
        "Viagens e Lugares" -> "Viagens"
        "Atividades" -> "Atividades"
        "Objetos" -> "Objetos"
        "Símbolos" -> "Símbolos"
        "Bandeiras" -> "Bandeiras"
        else -> name
    }

    private fun updateTabStyles() {
        tabChips.forEachIndexed { index, chip ->
            val selected = !searchMode && index == currentGroup
            chip.setTextColor(if (selected) accent else textColor)
            chip.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            chip.background = if (selected) rounded(withAlpha(accent, 0.18f), 14f) else null
        }
    }

    private fun selectGroup(index: Int) {
        searchMode = false
        query = StringBuilder()
        keypad.visibility = GONE
        tabsScroll.visibility = VISIBLE
        searchBox.text = "🔍  Buscar emoji em PT ou EN"
        currentGroup = index
        updateTabStyles()
        val items = if (index == 0) {
            recentList.map { byChar[it] ?: ModuEmoji(e = it) }
        } else {
            ModuEmojiIndex.inGroup(dataset, visibleGroups.getOrElse(index - 1) { 0 })
        }
        grid.setEmojis(items, skin)
        grid.scrollToTop()
    }

    private fun toggleSearchMode() {
        searchMode = !searchMode
        keypad.visibility = if (searchMode) VISIBLE else GONE
        tabsScroll.visibility = if (searchMode) GONE else VISIBLE
        if (searchMode) {
            query = StringBuilder()
            searchBox.text = "Busque: digite abaixo (PT/EN)"
            grid.setEmojis(emptyList(), skin)
        } else {
            selectGroup(currentGroup.coerceAtLeast(0))
        }
        updateTabStyles()
    }

    private fun clearQuery() {
        query = StringBuilder()
        searchBox.text = "Busque: digite abaixo (PT/EN)"
        grid.setEmojis(emptyList(), skin)
    }

    private fun typeChar(char: Char) {
        if (query.length >= 32) return
        query.append(char)
        runSearch()
    }

    private fun backspaceQuery() {
        if (query.isEmpty()) return
        query.deleteCharAt(query.length - 1)
        runSearch()
    }

    private fun runSearch() {
        searchBox.text = "🔍  ${query.ifEmpty { "Buscar emoji em PT ou EN" }}"
        grid.setEmojis(ModuEmojiIndex.search(dataset, query.toString()), skin)
        grid.scrollToTop()
    }

    private fun commit(emoji: ModuEmoji) {
        val text = ModuEmojiIndex.withSkin(emoji, skin)
        onCommit(text)
        recentList = ModuEmojiRecents.merge(recentList, emoji.e)
        overlay.visibility = GONE
    }

    private fun showSkinPopup(emoji: ModuEmoji, anchorX: Int, anchorY: Int) {
        if (emoji.k.isEmpty()) return
        overlay.removeAllViews()
        val variants = listOf(emoji.e) + emoji.k
        variants.forEachIndexed { index, variant ->
            val cell = TextView(context).apply {
                text = variant
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
                gravity = Gravity.CENTER
                isClickable = true
                setOnClickListener {
                    val tone = if (index == 0) "" else tones.getOrElse(index - 1) { "" }
                    onSkinChanged(tone)
                    skin = index
                    onCommit(variant)
                    recentList = ModuEmojiRecents.merge(recentList, emoji.e)
                    this@ModuEmojiPanel.overlay.visibility = GONE
                }
            }
            overlay.addView(cell, LinearLayout.LayoutParams(dp(44), dp(44)))
        }
        overlay.visibility = VISIBLE
        overlay.post {
            val width = overlay.measuredWidth.takeIf { it > 0 } ?: dp(44 * variants.size)
            val minX = dp(4).toFloat()
            val maxX = max(minX, (this.width - width - dp(4)).toFloat())
            val x = (anchorX - width / 2f).coerceIn(minX, maxX)
            val y = (main.height - dp(110)).coerceAtLeast(dp(60)).toFloat()
            overlay.x = x
            overlay.y = y
        }
    }

    /* ----------------------------------- views ----------------------------------- */

    private fun keypadKey(label: String, onClick: () -> Unit): TextView = TextView(context).apply {
        text = label
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        setTextColor(textColor)
        background = rounded(keyBackground, 8f)
        isClickable = true
        setOnClickListener { onClick() }
    }

    private fun keyParams(weight: Float = 1f) = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight)
        .apply { marginStart = dp(2); marginEnd = dp(2); topMargin = dp(2); bottomMargin = dp(2) }

    private fun footerButton(label: String, onClick: () -> Unit): TextView = TextView(context).apply {
        text = label
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        setTextColor(if (label == "ABC") accent else textColor)
        typeface = Typeface.DEFAULT_BOLD
        background = rounded(withAlpha(keyBackground, 0.9f), 14f)
        isClickable = true
        setOnClickListener { onClick() }
    }

    private fun rounded(color: Int, radiusDp: Float) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(radiusDp).toFloat()
        setColor(color)
    }

    private fun withAlpha(color: Int, alpha: Float): Int =
        (color and 0x00FFFFFF) or ((alpha * 255).roundToInt().coerceIn(0, 255) shl 24)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private fun dp(value: Float): Int = (value * resources.displayMetrics.density).roundToInt()
}

/**
 * Grade de emojis desenhada em Canvas: leve o bastante para rodar dentro do IME e
 * permite rolagem, toque e toque longo sem criar centenas de Views.
 */
private class EmojiGridView(context: Context) : View(context) {

    var onPick: ((ModuEmoji) -> Unit)? = null
    var onLongPick: ((ModuEmoji, Int, Int) -> Unit)? = null
    var accentColor: Int = 0xFFFF6EA0.toInt()
    var textColorFallback: Int = 0xFFF3F4F6.toInt()

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT
    }
    private var items: List<ModuEmoji> = emptyList()
    private var skin = 0
    private var scrollY = 0f
    private val cell: Int get() = (resources.displayMetrics.density * 44).roundToInt()
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var columns = 8

    private val detector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean = true

        override fun onSingleTapUp(e: MotionEvent): Boolean {
            val index = indexAt(e.x, e.y)
            if (index != null) onPick?.invoke(items[index])
            return true
        }

        override fun onLongPress(e: MotionEvent) {
            val index = indexAt(e.x, e.y) ?: return
            onLongPick?.invoke(items[index], e.x.roundToInt(), e.y.roundToInt())
        }

        override fun onScroll(
            e1: MotionEvent?,
            e2: MotionEvent,
            distanceX: Float,
            distanceY: Float,
        ): Boolean {
            scrollY = (scrollY + distanceY).coerceIn(0f, maxScroll().toFloat())
            invalidate()
            return true
        }
    })

    fun setEmojis(list: List<ModuEmoji>, skinIndex: Int) {
        items = list
        skin = skinIndex
        invalidate()
    }

    fun scrollToTop() {
        scrollY = 0f
        invalidate()
    }

    private fun maxScroll(): Int = max(0, rows() * cell - height)

    private fun rows(): Int = (items.size + columns - 1) / columns

    private fun indexAt(x: Float, y: Float): Int? {
        if (items.isEmpty()) return null
        val col = (x / cell).toInt()
        val row = ((y + scrollY) / cell).toInt()
        if (col < 0 || col >= columns) return null
        val index = row * columns + col
        return index.takeIf { it in items.indices }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        columns = max(6, w / cell)
        scrollY = scrollY.coerceIn(0f, maxScroll().toFloat())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        columns = max(6, width / cell)
        if (items.isEmpty()) {
            hintPaint.color = withAlpha(textColorFallback, 0.6f)
            hintPaint.textSize = cell * 0.34f
            canvas.drawText(
                "Nenhum emoji encontrado",
                width / 2f,
                height / 2f,
                hintPaint,
            )
            return
        }
        paint.textSize = cell * 0.58f
        val startRow = (scrollY / cell).toInt()
        val endRow = min(rows() - 1, ((scrollY + height) / cell).toInt())
        for (row in startRow..endRow) {
            for (col in 0 until columns) {
                val index = row * columns + col
                if (index >= items.size) break
                val emoji = ModuEmojiIndex.withSkin(items[index], skin)
                val cx = col * cell + cell / 2f
                val cy = row * cell - scrollY + cell / 2f + paint.textSize / 3f
                if (cy < -cell || cy > height + cell) continue
                canvas.drawText(emoji, cx, cy, paint)
            }
        }
        // indicador de rolagem mínimo
        if (maxScroll() > 0) {
            val track = height.toFloat()
            val thumb = max(24f, track * height / (rows() * cell).toFloat())
            val offset = scrollY / maxScroll() * (track - thumb)
            paint.color = withAlpha(accentColor, 0.5f)
            canvas.drawRoundRect(
                width - cell * 0.12f,
                offset,
                width - cell * 0.04f,
                offset + thumb,
                cell * 0.04f,
                cell * 0.04f,
                paint,
            )
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            parent?.requestDisallowInterceptTouchEvent(true)
        }
        detector.onTouchEvent(event)
        return true
    }

    private fun withAlpha(color: Int, alpha: Float): Int =
        (color and 0x00FFFFFF) or ((alpha * 255).roundToInt().coerceIn(0, 255) shl 24)
}
