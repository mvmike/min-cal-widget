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

    /** One coloured vertical bar per instance, lined up side by side. */
    COLUMNS,

    /** Individually-coloured instances cannot be displayed; always use the mixed colour. */
    MIXED_ONLY
}

enum class SymbolSet(
    val relativeSize: Float = 1f,
    private val values: CharArray,
    val instanceMode: InstanceMode,
    val maxInstances: Int,
    val supportsBoldRendering: Boolean = false,
    // Each digit is an event index, listed in its visual row from left to right.
    private val arrangements: List<String>? = null
) {
    MINIMAL(
        instanceMode = InstanceMode.DOTS,
        maxInstances = 4,
        supportsBoldRendering = true,
        values = charArrayOf('·', '∶', '∴', '∷', '◇', '◈'),
        arrangements = listOf("0", "0\n1", "0\n12", "01\n23")
    ),
    VERTICAL(
        instanceMode = InstanceMode.DOTS,
        maxInstances = 4,
        supportsBoldRendering = true,
        values = charArrayOf('·', '∶', '⁝', '⁞', '|'),
        arrangements = listOf("0", "0\n1", "0\n1\n2", "0\n1\n2\n3")
    ),
    CIRCLES(
        instanceMode = InstanceMode.WEDGES,
        maxInstances = 4,
        supportsBoldRendering = true,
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
        instanceMode = InstanceMode.COLUMNS,
        maxInstances = 3,
        values = charArrayOf('Ⅰ', 'Ⅱ', 'Ⅲ', 'Ⅳ', 'Ⅴ', 'Ⅵ', 'Ⅶ', 'Ⅷ', 'Ⅸ', 'Ⅹ', '∾')
    ),
    BINARY(
        relativeSize = 0.8f,
        instanceMode = InstanceMode.MIXED_ONLY,
        maxInstances = 0,
        values = charArrayOf('☱', '☲', '☳', '☴', '☵', '☶', '☷', '※')
    ),
    BRAILLE(
        instanceMode = InstanceMode.DOTS,
        maxInstances = 8,
        supportsBoldRendering = true,
        values = charArrayOf('⠁', '⠉', '⠋', '⠛', '⠟', '⠿', '⡿', '⣿', '⧗'),
        arrangements = listOf(
            "0",
            "01",
            "01\n2",
            "01\n23",
            "01\n23\n4",
            "01\n23\n45",
            "01\n23\n45\n6",
            "01\n23\n45\n67"
        )
    ),
    BRAILLE_COLUMNS(
        instanceMode = InstanceMode.DOTS,
        maxInstances = 8,
        supportsBoldRendering = true,
        values = charArrayOf('⠁', '⠃', '⠇', '⡇', '⡏', '⡟', '⡿', '⣿', '⧗'),
        arrangements = listOf(
            "0",
            "0\n1",
            "0\n1\n2",
            "0\n1\n2\n3",
            "04\n1\n2\n3",
            "04\n15\n2\n3",
            "04\n15\n26\n3",
            "04\n15\n26\n37"
        )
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
     * individually-coloured instances (e.g. MINIMAL 3 -> one dot over two dots). Null
     * when the set cannot express [count] instances this way.
     */
    fun getInstanceRows(count: Int): List<List<Int>>? = when {
        count <= 0 || arrangements == null -> null
        else -> arrangements.getOrNull(count - 1)?.let { arrangement ->
            arrangement.lines().map { row -> row.map(Char::digitToInt) }
        }
    }

    fun getDisplayValue() = values.joinToString(" ")
}

fun getSymbolSetDisplayValues() =
    SymbolSet.entries.map { it.getDisplayValue() }
