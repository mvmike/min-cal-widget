// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain.configuration.item

private const val INSTANCES_SYMBOLS_EMPTY = ' '

enum class SymbolSet(
    val relativeSize: Float = 1f,
    private val values: CharArray,
    val perEventLimit: Int = 0
) {
    MINIMAL(
        perEventLimit = 4,
        values = charArrayOf('·', '∶', '∴', '∷', '◇', '◈')
    ),
    VERTICAL(
        perEventLimit = 4,
        values = charArrayOf('·', '∶', '⁝', '⁞', '|')
    ),
    CIRCLES(
        perEventLimit = 4,
        values = charArrayOf('◔', '◑', '◕', '●', '๑')
    ),
    BLOCKS(
        perEventLimit = 4,
        values = charArrayOf('▁', '▂', '▃', '▄', '▅')
    ),
    NUMBERS(
        relativeSize = 0.6f,
        values = charArrayOf('1', '2', '3', '4', '5', '6', '7', '8', '9', '+')
    ),
    ROMAN(
        perEventLimit = 3,
        relativeSize = 0.6f,
        values = charArrayOf('Ⅰ', 'Ⅱ', 'Ⅲ', 'Ⅳ', 'Ⅴ', 'Ⅵ', 'Ⅶ', 'Ⅷ', 'Ⅸ', 'Ⅹ', '∾')
    ),
    BINARY(
        relativeSize = 0.8f,
        values = charArrayOf('☱', '☲', '☳', '☴', '☵', '☶', '☷', '※')
    ),
    BRAILLE(
        perEventLimit = 8,
        values = charArrayOf('⠁', '⠉', '⠋', '⠛', '⠟', '⠿', '⡿', '⣿', '⧗')
    ),
    BRAILLE_COLUMNS(
        perEventLimit = 8,
        values = charArrayOf('⠁', '⠃', '⠇', '⡇', '⡏', '⡟', '⡿', '⣿', '⧗')
    ),
    NONE(
        values = charArrayOf(' ')
    );

    private fun getMaxValue() = values.size - 1

    val supportsBoldSymbols: Boolean
        get() = this == MINIMAL || this == VERTICAL || this == CIRCLES || this == BRAILLE || this == BRAILLE_COLUMNS

    val supportsPerEventColours: Boolean
        get() = perEventLimit > 0

    fun get(numOfInstances: Int): Char = when (numOfInstances) {
        0 -> INSTANCES_SYMBOLS_EMPTY
        in 1..getMaxValue() -> values[numOfInstances - 1]
        else -> values[getMaxValue()]
    }

    fun getDisplayValue() = values.joinToString(" ")
}

fun getSymbolSetDisplayValues() =
    SymbolSet.entries.map { it.getDisplayValue() }