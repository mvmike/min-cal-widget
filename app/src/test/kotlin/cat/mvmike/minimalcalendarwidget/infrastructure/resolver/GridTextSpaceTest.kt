// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.infrastructure.resolver

import cat.mvmike.minimalcalendarwidget.domain.Variant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.within
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource

internal class GridTextSpaceTest {

    @ParameterizedTest
    @EnumSource(Variant::class)
    fun fitWithinCell_shouldKeepPreferredSizeWhenTextFits(variant: Variant) {
        val textSpace = GridTextSpace(widthDp = 240, heightDp = 160)

        val fittedSize = textSpace.fitWithinCell(variant, 1f, showWeekNumber = false, preferredSize = 1.8f) { size, width, height ->
            size * 15 <= width && size * 9 <= height
        }

        assertThat(fittedSize).isEqualTo(1.8f)
    }

    @ParameterizedTest
    @CsvSource("MONTH, 0.81", "WEEK, 1.8")
    fun fitWithinCell_shouldAllowForTheNumberOfRows(variant: Variant, expectedSize: Float) {
        val textSpace = GridTextSpace(widthDp = 240, heightDp = 94)

        val fittedSize = textSpace.fitWithinCell(variant, 1f, showWeekNumber = false, preferredSize = 1.8f) { size, _, height ->
            size * 12 <= height
        }

        assertThat(fittedSize).isCloseTo(expectedSize, within(0.01f))
    }

    @ParameterizedTest
    @CsvSource(
        "false, false, false, 1.6",
        "true, false, false, 1.48",
        "true, true, false, 0.61",
        "true, false, true, 0.64"
    )
    fun fitWithinCell_shouldAllowForWeekNumberAndSplitCellWidths(
        showWeekNumber: Boolean,
        weekNumber: Boolean,
        splitDay: Boolean,
        expectedSize: Float
    ) {
        val textSpace = GridTextSpace(widthDp = 132, heightDp = 120)

        val fittedSize = textSpace.fitWithinCell(Variant.WEEK, 1f, showWeekNumber, 1.8f, weekNumber, splitDay) { size, width, _ ->
            size * 10 <= width
        }

        assertThat(fittedSize).isCloseTo(expectedSize, within(0.01f))
    }
}