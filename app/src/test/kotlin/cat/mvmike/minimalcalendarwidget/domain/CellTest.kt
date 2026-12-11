// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain

import cat.mvmike.minimalcalendarwidget.BaseTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.of
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.MethodSource
import java.time.DayOfWeek

private val TEXT_COLOUR = Colour.Resource(1000000000)
private val WEEKDAY_BACKGROUND_COLOUR = Colour.Resource(1000000001)
private val SATURDAY_BACKGROUND_COLOUR = Colour.Resource(1000000002)
private val SUNDAY_BACKGROUND_COLOUR = Colour.Resource(1000000003)

internal class CellTest : BaseTest() {

    @ParameterizedTest
    @MethodSource("getDayOfWeekWithExpectedBackground")
    fun getCellStylePack_shouldReturnSameTextColourAndDifferentBackground(
        dayOfWeek: DayOfWeek,
        expectedBackground: Colour.Resource
    ) {
        val cellStylePack = CellStylePack(
            textColour = TEXT_COLOUR,
            weekdayBackground = WEEKDAY_BACKGROUND_COLOUR,
            saturdayBackground = SATURDAY_BACKGROUND_COLOUR,
            sundayBackground = SUNDAY_BACKGROUND_COLOUR
        )

        val result = cellStylePack.get(dayOfWeek)

        assertThat(result).isEqualTo(CellStyle(TEXT_COLOUR, expectedBackground))
    }

    private fun getDayOfWeekWithExpectedBackground() = listOf(
        of(DayOfWeek.MONDAY, WEEKDAY_BACKGROUND_COLOUR),
        of(DayOfWeek.TUESDAY, WEEKDAY_BACKGROUND_COLOUR),
        of(DayOfWeek.WEDNESDAY, WEEKDAY_BACKGROUND_COLOUR),
        of(DayOfWeek.THURSDAY, WEEKDAY_BACKGROUND_COLOUR),
        of(DayOfWeek.FRIDAY, WEEKDAY_BACKGROUND_COLOUR),
        of(DayOfWeek.SATURDAY, SATURDAY_BACKGROUND_COLOUR),
        of(DayOfWeek.SUNDAY, SUNDAY_BACKGROUND_COLOUR)
    )
}