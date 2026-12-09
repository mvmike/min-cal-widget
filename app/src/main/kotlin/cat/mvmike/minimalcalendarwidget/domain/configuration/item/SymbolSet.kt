// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain.configuration.item

private const val INSTANCES_SYMBOLS_EMPTY = ' '

/** How a day with individually-coloured instances draws its symbols. */
enum class InstanceMode {
    /** One coloured dot per instance, arranged like the count glyphs. */
    DOTS,

    /** One coloured quarter-pie wedge per instance, filling a circle clockwise. */
    WEDGES,

    /** One coloured bar segment per instance, stacked bottom-up. */
    BARS,

    /** One coloured progression glyph per instance, lined up horizontally. */
    GLYPHS,

    /** Individually-coloured instances cannot be displayed; always use the mixed colour. */
    MIXED_ONLY
}

enum class SymbolSet(
    val relativeSize: Float = 1f,
    private val values: CharArray,
    val instanceMode: InstanceMode,
    val maxInstances: Int,
    // dot-arrangement sets rebuild their count glyphs (1 centered, 2 stacked, 1 over 2, 2x2)
    // from individual dots, so up to four instances can each carry their own colour
    private val arrangements: List<String>? = null
) {
    MINIMAL(
        instanceMode = InstanceMode.DOTS,
        maxInstances = 4,
        values = charArrayOf('·', '∶', '∴', '∷', '◇', '◈'),
        arrangements = listOf("·", "·\n·", "·\n· ·", "· ·\n· ·")
    ),
    VERTICAL(
        instanceMode = InstanceMode.DOTS,
        maxInstances = 4,
        values = charArrayOf('·', '∶', '⁝', '⁞', '|'),
        arrangements = listOf("·", "·\n·", "·\n·\n·", "·\n·\n·\n·")
    ),
    CIRCLES(
        instanceMode = InstanceMode.WEDGES,
        maxInstances = 4,
        values = charArrayOf('◔', '◑', '◕', '●', '๑')
    ),
    BLOCKS(
        instanceMode = InstanceMode.BARS,
        maxInstances = 4,
        values = charArrayOf('▁', '▂', '▃', '▄', '▅')
    ),
    NUMBERS(
        relativeSize = 0.6f,
        instanceMode = InstanceMode.MIXED_ONLY,
        maxInstances = 0,
        values = charArrayOf('1', '2', '3', '4', '5', '6', '7', '8', '9', '+')
    ),
    ROMAN(
        relativeSize = 0.6f,
        instanceMode = InstanceMode.GLYPHS,
        maxInstances = 3,
        values = charArrayOf('Ⅰ', 'Ⅱ', 'Ⅲ', 'Ⅳ', 'Ⅴ', 'Ⅵ', 'Ⅶ', 'Ⅷ', 'Ⅸ', 'Ⅹ', '∾')
    ),
    BINARY(
        relativeSize = 0.8f,
        instanceMode = InstanceMode.BARS,
        maxInstances = 3,
        values = charArrayOf('☱', '☲', '☳', '☴', '☵', '☶', '☷', '※')
    ),
    NONE(
        instanceMode = InstanceMode.MIXED_ONLY,
        maxInstances = 0,
        values = charArrayOf(' ')
    );

    internal fun getMaxValue() = values.size - 1

    fun get(numOfInstances: Int): Char = when (numOfInstances) {
        0 -> INSTANCES_SYMBOLS_EMPTY
        in 1..getMaxValue() -> values[numOfInstances - 1]
        else -> values[getMaxValue()]
    }

    /**
     * Rows of instance indices that rebuild the set's count-glyph layout for [count]
     * individually-coloured instances (e.g. MINIMAL 3 -> one dot over two dots). Null when
     * the set cannot express [count] instances.
     */
    fun getInstanceRows(count: Int): List<List<Int>>? = when {
        count <= 0 -> null
        arrangements != null -> arrangements.getOrNull(count - 1)?.let { arrangement ->
            var instanceIndex = 0
            arrangement.split("\n").map { line ->
                line
                    .withIndex()
                    .filter { it.value == values[0] }
                    .map { instanceIndex++ }
            }
        }
        count <= values.size -> listOf((0 until count).toList())
        else -> null
    }

    /**
     * Glyph shown for a single instance within [getInstanceRows]: dot-arrangement sets
     * repeat their dot, the remaining sets line up their progression glyphs.
     */
    fun getInstanceGlyph(instanceIndex: Int): Char = when (arrangements) {
        null -> values[instanceIndex.coerceIn(0, getMaxValue())]
        else -> values[0]
    }

    fun getDisplayValue() = values.joinToString(" ")
}

fun getSymbolSetDisplayValues() =
    SymbolSet.entries.map { it.getDisplayValue() }