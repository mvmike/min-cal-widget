// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain.configuration.item

import cat.mvmike.minimalcalendarwidget.BaseTest
import cat.mvmike.minimalcalendarwidget.R
import io.mockk.every
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource

internal class SymbolSetTest : BaseTest() {

    @ParameterizedTest
    @EnumSource(value = SymbolSet::class)
    fun get_shouldReturnEmptyCharacter_whenNoOrNegativeInstances(symbolSet: SymbolSet) {
        assertThat(symbolSet.get(0)).isEqualTo(' ')
        assertThat(symbolSet.get(-1)).isEqualTo(' ')
        assertThat(symbolSet.get(Int.MIN_VALUE)).isEqualTo(' ')
    }

    @ParameterizedTest
    @CsvSource(
        "MINIMAL,1,·",
        "MINIMAL,6,◈",
        "MINIMAL,7,◈",
        "LARGE_DOTS,1,·",
        "LARGE_DOTS,4,∷",
        "LARGE_DOTS,5,◇",
        "LARGE_DOTS,8,◈",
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
        "BINARY,☱ ☲ ☳ ☴ ☵ ☶ ☷ ※"
    )
    fun getDisplayValue_shouldJoinSymbolsWithSpaces(
        symbolSet: SymbolSet,
        expectedDisplayValue: String
    ) {
        assertThat(symbolSet.getDisplayValue(context)).isEqualTo(expectedDisplayValue)
    }

    @Test
    fun getDisplayValue_shouldReturnLocalizedNoneLabel_whenNone() {
        every { context.getString(R.string.none) } returns "none"

        assertThat(SymbolSet.NONE.getDisplayValue(context)).isEqualTo("None")
        verify { context.getString(R.string.none) }
    }

    @Test
    fun getSymbolSetDisplayValues_shouldReturnDisplayValueOfEverySymbolSet() {
        every { context.getString(R.string.none) } returns "none"
        every { context.getString(R.string.large_dots) } returns "Large dots"

        assertThat(getSymbolSetDisplayValues(context)).containsExactly(
            "· ∶ ∴ ∷ ◇ ◈",
            "Large dots",
            "· ∶ ⁝ ⁞ |",
            "◔ ◑ ◕ ● ๑",
            "▁ ▂ ▃ ▄ ▅",
            "1 2 3 4 5 6 7 8 9 +",
            "Ⅰ Ⅱ Ⅲ Ⅳ Ⅴ Ⅵ Ⅶ Ⅷ Ⅸ Ⅹ ∾",
            "☱ ☲ ☳ ☴ ☵ ☶ ☷ ※",
            "None"
        )
        verify { context.getString(R.string.none) }
        verify { context.getString(R.string.large_dots) }
    }
}