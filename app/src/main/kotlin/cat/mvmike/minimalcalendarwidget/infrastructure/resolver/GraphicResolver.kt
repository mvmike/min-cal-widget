// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.infrastructure.resolver

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
import android.text.style.AlignmentSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import cat.mvmike.minimalcalendarwidget.R
import cat.mvmike.minimalcalendarwidget.domain.Cell
import cat.mvmike.minimalcalendarwidget.domain.Colour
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
        outlined: Boolean,
        outlineColour: Colour.Hex?,
        cells: List<Pair<RemoteViews?, Cell?>>
    ) {
        val layout = if (outlined) R.layout.row_today_outline else R.layout.row
        val dayRowRemoteView = getById(context, layout)
        backgroundColour?.setAsBackground(dayRowRemoteView, R.id.row)
        cells.forEach { (cellRemoteView, cell) ->
            cellRemoteView?.let {
                cell?.addToRemoteView(context, it, R.id.cell)
                dayRowRemoteView.addView(R.id.row, it)
            }
        }
        if (outlined) {
            val colour = getColour(outlineColour ?: Colour.Hex("#FFE53935"))
            listOf(R.id.today_outline_top, R.id.today_outline_bottom, R.id.today_outline_start, R.id.today_outline_end)
                .forEach { colour.setAsBackground(dayRowRemoteView, it) }
        }
        weekRowRemoteView.addView(R.id.row, dayRowRemoteView)
    }

    fun createDrawnSymbol(
        context: Context,
        symbolSet: SymbolSet,
        count: Int,
        cell: Cell,
        bold: Boolean,
        perEventColours: List<Colour>?
    ): RemoteViews? {
        if (count !in 1..symbolSet.perEventLimit) return null
        if (perEventColours == null && (!bold || !symbolSet.supportsBoldSymbols)) return null

        val size = (context.resources.getDimension(R.dimen.cell_text_size) * cell.relativeSize).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bitmap.density = context.resources.displayMetrics.densityDpi
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = getColour(context, cell.colour) }
        val colours = perEventColours?.map { getColour(context, it) } ?: List(count) { paint.color }
        when (symbolSet) {
            SymbolSet.CIRCLES -> drawCircleSymbol(canvas, paint, colours)
            SymbolSet.BLOCKS -> drawBlocks(canvas, paint, colours)
            SymbolSet.ROMAN -> drawRomanOnes(canvas, paint, colours)
            SymbolSet.BRAILLE, SymbolSet.BRAILLE_COLUMNS -> drawBraille(context, canvas, paint, symbolSet, colours, bold)
            else -> {
                val gap = if (bold) context.resources.getDimension(R.dimen.bold_symbol_dot_gap) else canvas.width / 12f
                drawDots(canvas, paint, symbolSet, colours, gap, bold)
            }
        }
        return getById(context, R.layout.instance_symbol).apply {
            setImageViewBitmap(R.id.cell, bitmap)
            setContentDescription(R.id.cell, cell.text)
        }
    }

    private fun drawDots(canvas: Canvas, paint: Paint, symbolSet: SymbolSet, colours: List<Int>, desiredGap: Float, bold: Boolean) {
        val count = colours.size
        val rows = when {
            symbolSet == SymbolSet.VERTICAL -> List(count) { 1 }
            count == 1 -> listOf(1)
            count == 2 -> listOf(1, 1)
            count == 3 -> listOf(1, 2)
            else -> listOf(2, 2)
        }
        val tracks = if (symbolSet == SymbolSet.VERTICAL) 4 else 2
        val gap = desiredGap.coerceAtMost(canvas.width / (2f * tracks))
        val diameter = if (bold) (canvas.width - gap * (tracks - 1)) / tracks else canvas.width / 6f
        val step = diameter + gap
        val top = (canvas.height - step * (rows.size - 1)) / 2f
        var index = 0
        rows.forEachIndexed { row, columns ->
            val left = (canvas.width - step * (columns - 1)) / 2f
            repeat(columns) { column ->
                paint.color = colours[index++]
                canvas.drawCircle(left + column * step, top + row * step, diameter / 2f, paint)
            }
        }
    }

    private fun drawBraille(context: Context, canvas: Canvas, paint: Paint, symbolSet: SymbolSet, colours: List<Int>, bold: Boolean) {
        val rows = if (symbolSet == SymbolSet.BRAILLE_COLUMNS) {
            (0..3).map { listOf(it, it + 4) }
        } else {
            listOf(listOf(0, 1), listOf(2, 3), listOf(4, 5), listOf(6, 7))
        }
        val size = canvas.width.toFloat()
        val diameter = if (bold) {
            val gap = context.resources.getDimension(R.dimen.bold_symbol_dot_gap).coerceAtMost(size / 8f)
            (size - gap * 3f) / 4f
        } else {
            size / 8f
        }
        val step = (size - diameter) / 3f
        rows.forEachIndexed { row, columns ->
            columns.forEachIndexed { column, index ->
                if (index < colours.size) {
                    paint.color = colours[index]
                    canvas.drawCircle(size / 2f + (column - 0.5f) * step, diameter / 2f + row * step, diameter / 2f, paint)
                }
            }
        }
    }

    private fun drawCircleSymbol(canvas: Canvas, paint: Paint, colours: List<Int>) {
        val size = canvas.width.toFloat()
        val sweep = colours.size * 90f
        val bounds = RectF(0f, 0f, size, size)
        val outlineColour = paint.color
        canvas.drawArc(bounds, -90f, sweep, true, paint)
        if (colours.any { it != outlineColour }) {
            colours.forEachIndexed { index, colour ->
                paint.color = colour
                canvas.drawArc(bounds, -90f + index * 90f, 90f, true, paint)
            }
        }
        if (colours.size < 4) {
            paint.color = outlineColour
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = size / 12f
            bounds.inset(paint.strokeWidth / 2f, paint.strokeWidth / 2f)
            canvas.drawArc(bounds, sweep - 90f, 360f - sweep, false, paint)
        }
    }

    private fun drawBlocks(canvas: Canvas, paint: Paint, colours: List<Int>) {
        val size = canvas.width.toFloat()
        val blockHeight = size / 4f
        colours.forEachIndexed { index, colour ->
            val bottom = size - index * blockHeight
            paint.color = colour
            canvas.drawRect(0f, bottom - blockHeight, size, bottom, paint)
        }
    }

    private fun drawRomanOnes(canvas: Canvas, paint: Paint, colours: List<Int>) {
        val symbol = "Ⅰ"
        val size = canvas.width.toFloat()
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = size
        val width = paint.measureText(symbol) * colours.size
        if (width > size) paint.textSize *= size / width
        val advance = paint.measureText(symbol)
        val baseline = (size - paint.ascent() - paint.descent()) / 2f
        val left = (size - advance * colours.size) / 2f
        colours.forEachIndexed { index, colour ->
            paint.color = colour
            canvas.drawText(symbol, left + index * advance, baseline, paint)
        }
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