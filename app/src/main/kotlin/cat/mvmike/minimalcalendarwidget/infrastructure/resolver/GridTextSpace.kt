// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.infrastructure.resolver

import cat.mvmike.minimalcalendarwidget.domain.Variant
import kotlin.math.roundToInt

private const val GRID_MARGIN_DP = 3
private const val HEADER_WEIGHT = 1.2f
private const val WEEK_NUMBER_WEIGHT = 1.08f
private const val DAYS_IN_WEEK = 7
private const val FIT_STEPS = 8

internal class GridTextSpace(
    private val widthDp: Int,
    private val heightDp: Int
) {
    fun fitWithinCell(
        variant: Variant,
        density: Float,
        showWeekNumber: Boolean,
        preferredSize: Float,
        weekNumber: Boolean = false,
        splitDay: Boolean = false,
        fits: (size: Float, width: Float, height: Float) -> Boolean
    ): Float {
        // Match the margins and weights in widget_month.xml, widget_week.xml, row.xml and row_week_number.xml.
        val gridMargin = 2 * (GRID_MARGIN_DP * density).roundToInt()
        val gridWidth = widthDp * density - gridMargin
        val gridHeight = heightDp * density - gridMargin
        val rowHeight = gridHeight / (variant.numWeeks + 1 + HEADER_WEIGHT) - 1
        // When showing week numbers, all eight children start at full width, then shrink according to their weights.
        val dayWidth = if (showWeekNumber) {
            gridWidth * (1 - DAYS_IN_WEEK / (DAYS_IN_WEEK + WEEK_NUMBER_WEIGHT))
        } else {
            gridWidth / DAYS_IN_WEEK
        }
        val cellWidth = when {
            weekNumber -> gridWidth - DAYS_IN_WEEK * dayWidth
            splitDay -> dayWidth / 2
            else -> dayWidth
        } - 2 * density // Leave room for the nested layouts' pixel rounding.

        if (fits(preferredSize, cellWidth, rowHeight)) return preferredSize
        var lower = 0f
        var upper = preferredSize
        repeat(FIT_STEPS) {
            val candidate = (lower + upper) / 2
            if (fits(candidate, cellWidth, rowHeight)) lower = candidate else upper = candidate
        }
        return lower
    }
}