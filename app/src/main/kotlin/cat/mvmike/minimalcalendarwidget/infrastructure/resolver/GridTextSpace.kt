// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.infrastructure.resolver

import android.content.Context
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.util.TypedValue
import cat.mvmike.minimalcalendarwidget.domain.Variant
import kotlin.math.roundToInt

private const val GRID_MARGIN_DP = 3
private const val HEADER_WEIGHT = 1.2f
private const val WEEK_NUMBER_WEIGHT = 1.08f
private const val DAYS_IN_WEEK = 7
private const val CELL_TEXT_SIZE_SP = 12f
private const val FIT_STEPS = 8

internal class GridTextSpace(
    private val widthDp: Int,
    private val heightDp: Int
) {
    fun fit(
        context: Context,
        variant: Variant,
        showWeekNumber: Boolean,
        labels: Iterable<String>,
        preferredSize: Float,
        bold: Boolean = false,
        weekNumber: Boolean = false,
        splitDay: Boolean = false
    ): Float {
        val metrics = context.resources.displayMetrics
        val baseSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, CELL_TEXT_SIZE_SP, metrics).roundToInt().toFloat()
        val paint = Paint().apply {
            typeface = Typeface.create("sans-serif-light", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        val bounds = Rect()

        val fittedSize = fitWithinCell(variant, metrics.density, showWeekNumber, preferredSize, weekNumber, splitDay) { size, width, height ->
            paint.textSize = (size * baseSize).coerceAtLeast(1f)
            val font = paint.fontMetricsInt
            font.bottom - font.top <= height && labels.all { label ->
                paint.getTextBounds(label, 0, label.length, bounds)
                paint.measureText(label) <= width &&
                    maxOf(font.bottom, bounds.bottom) - minOf(font.top, bounds.top) <= height
            }
        }
        return fittedSize.coerceAtLeast(minOf(1f / baseSize, preferredSize))
    }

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