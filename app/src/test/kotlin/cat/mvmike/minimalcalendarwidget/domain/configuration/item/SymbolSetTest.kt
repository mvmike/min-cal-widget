// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain.configuration.item

import cat.mvmike.minimalcalendarwidget.BaseTest
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet.BINARY
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet.BLOCKS
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet.CIRCLES
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet.MINIMAL
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet.NONE
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet.NUMBERS
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet.ROMAN
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet.VERTICAL
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.of
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.MethodSource

internal class SymbolSetTest : BaseTest() {

    @ParameterizedTest
    @EnumSource(value = SymbolSet::class)
    fun get_shouldReturnEmptyCharacter_whenNoInstances(symbolSet: SymbolSet) {
        assertThat(symbolSet.get(0)).isEqualTo(' ')
    }

    @ParameterizedTest
    @CsvSource(
        "MINIMAL,1,·",
        "MINIMAL,6,◈",
        "MINIMAL,7,◈",
        "VERTICAL,4,⁞",
        "VERTICAL,5,|",
        "CIRCLES,1,◔",
        "CIRCLES,4,●",
        "CIRCLES,5,๑",
        "BLOCKS,1,▁",
        "BLOCKS,4,▄",
        "BLOCKS,9,▅",
        "NUMBERS,5,5",
        "NUMBERS,9,9",
        "NUMBERS,10,+",
        "NUMBERS,11,+",
        "ROMAN,2,Ⅱ",
        "ROMAN,10,Ⅹ",
        "ROMAN,11,∾",
        "ROMAN,100,∾",
        "BINARY,1,☱",
        "BINARY,8,※",
        "BINARY,9,※",
        "NONE,1,' '",
        "NONE,3,' '",
        "NONE,99,' '"
    )
    fun get_shouldReturnExpectedCharacter(
        symbolSet: SymbolSet,
        numberOfInstances: Int,
        expectedCharacter: Char
    ) {
        assertThat(symbolSet.get(numberOfInstances)).isEqualTo(expectedCharacter)
    }

    @ParameterizedTest
    @MethodSource("getSymbolSetsWithInstanceCountsAndExpectedRows")
    fun getInstanceRows_shouldReturnRowsOfInstanceIndicesRebuildingTheCountGlyphLayout(
        symbolSet: SymbolSet,
        count: Int,
        expectedRows: List<List<Int>>
    ) {
        assertThat(symbolSet.getInstanceRows(count)).isEqualTo(expectedRows)
    }

    @Test
    fun getInstanceRows_shouldReturnNullForZeroInstancesAndSetsWithoutArrangements() {
        SymbolSet.entries.forEach { symbolSet ->
            assertThat(symbolSet.getInstanceRows(0)).isNull()
        }
        assertThat(CIRCLES.getInstanceRows(2)).isNull()
        assertThat(BLOCKS.getInstanceRows(2)).isNull()
        assertThat(NUMBERS.getInstanceRows(2)).isNull()
        assertThat(ROMAN.getInstanceRows(2)).isNull()
        assertThat(BINARY.getInstanceRows(2)).isNull()
        assertThat(NONE.getInstanceRows(1)).isNull()
    }

    @ParameterizedTest
    @MethodSource("getSymbolSetsWithModesAndMaxInstances")
    fun instanceModeAndMaxInstances_shouldMatchTheSetCapabilities(
        symbolSet: SymbolSet,
        expectedMode: InstanceMode,
        expectedMaxInstances: Int
    ) {
        assertThat(symbolSet.instanceMode).isEqualTo(expectedMode)
        assertThat(symbolSet.maxInstances).isEqualTo(expectedMaxInstances)
    }

    private fun getSymbolSetsWithInstanceCountsAndExpectedRows() = listOf(
        // MINIMAL rebuilds its count glyph layouts: 1 centered, 2 stacked, 1 over 2, 2x2
        of(MINIMAL, 1, listOf(listOf(0))),
        of(MINIMAL, 2, listOf(listOf(0), listOf(1))),
        of(MINIMAL, 3, listOf(listOf(0), listOf(1, 2))),
        of(MINIMAL, 4, listOf(listOf(0, 1), listOf(2, 3))),
        // VERTICAL stacks every dot
        of(VERTICAL, 1, listOf(listOf(0))),
        of(VERTICAL, 2, listOf(listOf(0), listOf(1))),
        of(VERTICAL, 3, listOf(listOf(0), listOf(1), listOf(2))),
        of(VERTICAL, 4, listOf(listOf(0), listOf(1), listOf(2), listOf(3)))
    )

    private fun getSymbolSetsWithModesAndMaxInstances() = listOf(
        of(MINIMAL, InstanceMode.DOTS, 4),
        of(VERTICAL, InstanceMode.DOTS, 4),
        of(CIRCLES, InstanceMode.WEDGES, 4),
        of(BLOCKS, InstanceMode.BARS, 4),
        of(NUMBERS, InstanceMode.MIXED_ONLY, 0),
        of(ROMAN, InstanceMode.COLUMNS, 3),
        of(BINARY, InstanceMode.MIXED_ONLY, 0),
        of(NONE, InstanceMode.MIXED_ONLY, 0)
    )

    @ParameterizedTest
    @CsvSource(
        "MINIMAL,1.0",
        "VERTICAL,1.0",
        "CIRCLES,1.0",
        "BLOCKS,1.0",
        "NUMBERS,0.6",
        "ROMAN,0.6",
        "BINARY,0.8",
        "NONE,1.0"
    )
    fun relativeSize_shouldBeReducedForDenseSymbolSets(
        symbolSet: SymbolSet,
        expectedRelativeSize: Float
    ) {
        assertThat(symbolSet.relativeSize).isEqualTo(expectedRelativeSize)
    }

    @ParameterizedTest
    @CsvSource(
        "MINIMAL,· ∶ ∴ ∷ ◇ ◈",
        "VERTICAL,· ∶ ⁝ ⁞ |",
        "CIRCLES,◔ ◑ ◕ ● ๑",
        "BLOCKS,▁ ▂ ▃ ▄ ▅",
        "NUMBERS,1 2 3 4 5 6 7 8 9 +",
        "ROMAN,Ⅰ Ⅱ Ⅲ Ⅳ Ⅴ Ⅵ Ⅶ Ⅷ Ⅸ Ⅹ ∾",
        "BINARY,☱ ☲ ☳ ☴ ☵ ☶ ☷ ※",
        "NONE,' '"
    )
    fun getDisplayValue_shouldJoinSymbolsWithSpaces(
        symbolSet: SymbolSet,
        expectedDisplayValue: String
    ) {
        assertThat(symbolSet.getDisplayValue()).isEqualTo(expectedDisplayValue)
    }

    @Test
    fun getSymbolSetDisplayValues_shouldReturnDisplayValueOfEverySymbolSet() {
        assertThat(getSymbolSetDisplayValues()).containsExactly(
            "· ∶ ∴ ∷ ◇ ◈",
            "· ∶ ⁝ ⁞ |",
            "◔ ◑ ◕ ● ๑",
            "▁ ▂ ▃ ▄ ▅",
            "1 2 3 4 5 6 7 8 9 +",
            "Ⅰ Ⅱ Ⅲ Ⅳ Ⅴ Ⅵ Ⅶ Ⅷ Ⅸ Ⅹ ∾",
            "☱ ☲ ☳ ☴ ☵ ☶ ☷ ※",
            " "
        )
    }
}