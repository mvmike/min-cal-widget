// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.infrastructure.resolver

import android.content.Context
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.util.TypedValue
import cat.mvmike.minimalcalendarwidget.domain.Variant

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
        val gridWidth = (widthDp - 6) * metrics.density
        val gridHeight = (heightDp - 6) * metrics.density
        val rowCount = variant.numWeeks + 1
        // The title has weight 1.2; the grid has one weight unit per row.
        val rowHeight = gridHeight / (rowCount + 1.2f) - 1
        // The eight-column row starts with eight full-width children and
        // distributes the excess width according to their layout weights.
        val dayWidth = if (showWeekNumber) gridWidth * (1 - 7 / 8.08f) else gridWidth / 7
        val cellWidth = when {
            weekNumber -> gridWidth - 7 * dayWidth
            splitDay -> dayWidth / 2
            else -> dayWidth
        } - 2 * metrics.density
        val baseSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 12f, metrics)
        val paint = Paint().apply {
            typeface = Typeface.create("sans-serif-light", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        val bounds = Rect()

        fun fits(size: Float): Boolean {
            paint.textSize = size * baseSize
            val font = paint.fontMetricsInt
            return font.bottom - font.top <= rowHeight && labels.all { label ->
                paint.getTextBounds(label, 0, label.length, bounds)
                paint.measureText(label) <= cellWidth &&
                    maxOf(font.bottom, bounds.bottom) - minOf(font.top, bounds.top) <= rowHeight
            }
        }

        if (fits(preferredSize)) return preferredSize
        var lower = 0f
        var upper = preferredSize
        repeat(8) {
            val candidate = (lower + upper) / 2
            if (fits(candidate)) lower = candidate else upper = candidate
        }
        return lower.coerceAtLeast(minOf(1f / baseSize, preferredSize))
    }
}