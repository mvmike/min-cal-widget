// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.infrastructure.resolver

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
import android.text.style.AlignmentSpan
import android.text.style.ImageSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import cat.mvmike.minimalcalendarwidget.R
import cat.mvmike.minimalcalendarwidget.domain.Cell
import cat.mvmike.minimalcalendarwidget.domain.Colour
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.LARGE_DOT_COUNTS
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet
import kotlin.math.roundToInt

object GraphicResolver {

    // ADD VISUAL COMPONENTS TO WIDGET

    fun addToWidget(
        widgetRemoteView: RemoteViews,
        remoteView: RemoteViews
    ) = widgetRemoteView.addView(R.id.calendar_days_layout, remoteView)

    // MONTH YEAR HEADER

    fun createMonthAndYearHeader(
        context: Context,
        widgetRemoteView: RemoteViews,
        month: String,
        year: String,
        textColour: Colour,
        headerYearRelativeSize: Float,
        textRelativeSize: Float,
        allowPagination: Boolean
    ) {
        val text = "$month $year"
        val monthAndYearSpSt = SpannableString(text).apply {
            setExclusiveSpan(
                what = RelativeSizeSpan(textRelativeSize),
                end = month.length
            )
            setExclusiveSpan(
                what = RelativeSizeSpan(textRelativeSize * headerYearRelativeSize),
                start = month.length,
                end = text.length
            )
        }
        val colour = getColour(context, textColour)
        widgetRemoteView.setTextViewText(R.id.month_and_year_header, monthAndYearSpSt)
        widgetRemoteView.setTextColor(R.id.month_and_year_header, colour)
        val paginationIconsVisibility = when (allowPagination) {
            true -> View.VISIBLE
            else -> View.GONE
        }
        listOf(R.id.previous_icon, R.id.next_icon).forEach { viewId ->
            widgetRemoteView.setViewVisibility(viewId, paginationIconsVisibility)
            if (allowPagination) {
                colour.setAsColorFilter(widgetRemoteView, viewId)
            }
        }
    }

    // DAYS HEADER

    fun createDaysHeaderRow(context: Context) = getById(context, R.layout.row)

    fun addWeekNumberToDaysHeaderRow(
        context: Context,
        daysHeaderRowRemoteView: RemoteViews,
        cell: Cell
    ) {
        val dayHeaderRowRemoteView = getById(context, R.layout.row_week_number)
        val dayHeaderRemoteView = getById(context, R.layout.cell)
        cell.addToRemoteView(context, dayHeaderRemoteView, R.id.cell)
        dayHeaderRowRemoteView.addView(R.id.row_week_number, dayHeaderRemoteView)
        daysHeaderRowRemoteView.addView(R.id.row, dayHeaderRowRemoteView)
    }

    fun addDayToDaysHeaderRow(
        context: Context,
        daysHeaderRowRemoteView: RemoteViews,
        dayHeaderBackgroundColour: Int?,
        cell: Cell
    ) {
        val dayHeaderRowRemoteView = getById(context, R.layout.row)
        val dayHeaderRemoteView = getById(context, R.layout.cell)
        cell.addToRemoteView(context, dayHeaderRemoteView, R.id.cell)
        dayHeaderBackgroundColour?.setAsBackground(dayHeaderRowRemoteView, R.id.row)
        dayHeaderRowRemoteView.addView(R.id.row, dayHeaderRemoteView)
        daysHeaderRowRemoteView.addView(R.id.row, dayHeaderRowRemoteView)
    }

    // DAYs

    fun createDaysRow(context: Context) = getById(context, R.layout.row)

    fun createDayLayout(
        context: Context
    ) = getById(context, R.layout.cell)

    fun addWeekNumberToDaysRow(
        context: Context,
        weekRowRemoteView: RemoteViews,
        weekNumberRemoteView: RemoteViews,
        cell: Cell
    ) {
        val dayRowRemoteView = getById(context, R.layout.row_week_number)
        cell.addToRemoteView(context, weekNumberRemoteView, R.id.cell)
        dayRowRemoteView.addView(R.id.row_week_number, weekNumberRemoteView)
        weekRowRemoteView.addView(R.id.row, dayRowRemoteView)
    }

    fun addDayToDaysRow(
        context: Context,
        weekRowRemoteView: RemoteViews,
        backgroundColour: Int?,
        outlineLayout: Int?,
        outlineAlpha: Int?,
        cells: List<Pair<RemoteViews?, Cell?>>
    ) {
        val dayRowRemoteView = getById(context, outlineLayout ?: R.layout.row)
        backgroundColour?.setAsBackground(dayRowRemoteView, R.id.row)
        outlineAlpha?.setAsImageAlpha(dayRowRemoteView, R.id.row_outline)
        cells.forEach { (cellRemoteView, cell) ->
            cellRemoteView?.let {
                cell?.addToRemoteView(context, it, R.id.cell)
                dayRowRemoteView.addView(R.id.row, it)
            }
        }
        weekRowRemoteView.addView(R.id.row, dayRowRemoteView)
    }

    fun createLargeDots(
        context: Context,
        relativeSize: Float,
        symbol: Char,
        colours: List<Colour>
    ) = getById(context, R.layout.large_dots_cell).apply {
        val size = context.resources.getDimension(R.dimen.widget_cell_text_size) * relativeSize
        val bitmap = createLargeDotsBitmap(context, size, colours.map { getColour(context, it) })
        setImageViewBitmap(R.id.cell, bitmap)
        setContentDescription(R.id.cell, symbol.toString())
    }

    fun getLargeDotsPreview(context: Context): CharSequence {
        val label = SymbolSet.LARGE_DOTS.getDisplayValue(context)
        val symbols = SymbolSet.MINIMAL.getDisplayValue(context)
        val size = context.resources.getDimension(R.dimen.large_dots_preview_size)
        val exampleColours = listOf(0xFFE53935.toInt(), 0xFF008755.toInt(), 0xFF327AF0.toInt(), 0xFFD57900.toInt())

        return SpannableString("$label  $symbols").apply {
            LARGE_DOT_COUNTS.forEach { count ->
                val start = label.length + 2 * count
                val bitmap = createLargeDotsBitmap(context, size, exampleColours.take(count))
                setExclusiveSpan(ImageSpan(context, bitmap), start, start + 1)
            }
        }
    }

    private fun createLargeDotsBitmap(context: Context, size: Float, colours: List<Int>): Bitmap {
        val pixels = size.roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(pixels, pixels, Bitmap.Config.ARGB_8888)
        bitmap.density = context.resources.displayMetrics.densityDpi
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val gap = context.resources.getDimension(R.dimen.large_dots_gap).coerceAtMost(pixels / 4f)
        val diameter = (pixels - gap) / 2f
        val step = diameter + gap
        val rows = when (colours.size) {
            1 -> listOf(1)
            2 -> listOf(1, 1)
            3 -> listOf(1, 2)
            else -> listOf(2, 2)
        }
        var index = 0
        rows.forEachIndexed { row, columns ->
            val y = (pixels - (rows.size - 1) * step) / 2f + row * step
            repeat(columns) { column ->
                val x = (pixels - (columns - 1) * step) / 2f + column * step
                paint.color = colours[index++]
                canvas.drawCircle(x, y, diameter / 2f, paint)
            }
        }
        return bitmap
    }

    // COLOUR

    fun getColourAsString(
        context: Context,
        colour: Colour.Resource
    ) = context.resources.getString(colour.value)

    fun getColour(
        colour: Colour.Hex
    ) = colour.value.toColorInt()

    fun getColour(
        context: Context,
        colour: Colour
    ) = when (colour) {
        is Colour.Argb -> colour.value
        is Colour.Hex -> getColour(colour)
        is Colour.Resource -> ContextCompat.getColor(context, colour.value)
    }

    fun Int.setAsBackground(
        remoteViews: RemoteViews,
        viewId: Int
    ) = remoteViews.setInt(viewId, "setBackgroundColor", this)

    private fun Int.setAsBackgroundResource(
        remoteViews: RemoteViews,
        viewId: Int
    ) = remoteViews.setInt(viewId, "setBackgroundResource", this)

    private fun Int.setAsColorFilter(
        remoteViews: RemoteViews,
        viewId: Int
    ) = remoteViews.setInt(viewId, "setColorFilter", this)

    private fun Int.setAsImageAlpha(
        remoteViews: RemoteViews,
        viewId: Int
    ) = remoteViews.setInt(viewId, "setImageAlpha", this)

    // INTERNAL UTILS

    private fun getById(
        context: Context,
        layoutId: Int
    ) = RemoteViews(context.packageName, layoutId)

    private fun Cell.addToRemoteView(
        context: Context,
        remoteView: RemoteViews,
        viewId: Int
    ) {
        val spannableString = SpannableString(text).apply {
            setExclusiveSpan(RelativeSizeSpan(relativeSize))
            alignment?.let { setExclusiveSpan(AlignmentSpan.Standard(it)) }
            if (bold) setExclusiveSpan(StyleSpan(Typeface.BOLD))
        }
        remoteView.setTextViewText(viewId, spannableString)
        remoteView.setTextColor(viewId, getColour(context, colour))
        highlightDrawable?.setAsBackgroundResource(remoteView, viewId)
    }

    private fun SpannableString.setExclusiveSpan(
        what: Any,
        start: Int = 0,
        end: Int = length
    ) = setSpan(what, start, end, SPAN_EXCLUSIVE_EXCLUSIVE)
}