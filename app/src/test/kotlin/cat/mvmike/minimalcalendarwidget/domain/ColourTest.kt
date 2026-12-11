// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain

import cat.mvmike.minimalcalendarwidget.BaseTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.of
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.MethodSource

internal class ColourTest : BaseTest() {

    @ParameterizedTest
    @CsvSource(
        "-1,#FFFFFFFF",
        "0,#FF000000",
        "4278190080,#FF000000",
        "4294901760,#FFFF0000",
        "215487,#FF0349BF"
    )
    fun toHexColour_shouldReturnEightDigitHexString(colourInt: Long, expectedHex: String) {
        assertThat(colourInt.toInt().toHexColour()).isEqualTo(Colour.Hex(expectedHex))
    }

    @ParameterizedTest
    @CsvSource(
        "1",
        "7",
        "-3",
        "2611",
        "99999"
    )
    fun deterministicColour_shouldBeStableAndOpaque(calendarId: Int) {
        val colour = deterministicColour(calendarId)

        assertThat(colour).isEqualTo(deterministicColour(calendarId))
        assertThat(colour.value).matches("^#[0-9A-F]{8}$")
        assertThat(colour.value.substring(1, 3)).isEqualTo("FF")
    }

    @ParameterizedTest
    @MethodSource("getCalendarIdsWithExpectedHueSector")
    fun deterministicColour_shouldSpreadColoursAcrossTheHueWheel(calendarIds: List<Int>) {
        val hues = calendarIds.map { calendarId ->
            val hex = deterministicColour(calendarId).value
            val red = hex.substring(3, 5).toInt(16)
            val green = hex.substring(5, 7).toInt(16)
            val blue = hex.substring(7, 9).toInt(16)
            red to green to blue
        }

        // consecutive calendar ids are 137.5° apart, so their dominant channels must differ
        hues.zipWithNext().forEach { (first, second) ->
            assertThat(first).isNotEqualTo(second)
        }
    }

    private fun getCalendarIdsWithExpectedHueSector() = listOf(
        of(listOf(1, 2, 3, 4, 5)),
        of(listOf(2611, 2612, 2613))
    )
}