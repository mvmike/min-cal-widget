// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.infrastructure.resolver

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
import android.text.style.AlignmentSpan
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.widget.RemoteViews
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import cat.mvmike.minimalcalendarwidget.R
import cat.mvmike.minimalcalendarwidget.domain.Cell
import cat.mvmike.minimalcalendarwidget.domain.Colour
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.InstanceMode
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet

object GraphicResolver {

    private const val FULL_CELL_SYMBOL_SOURCE_SIZE_SP = 20f
    private const val BOLD_DOT_CANVAS_SIZE_DP = 16f
    private const val BOLD_DOT_GAP_PX = 1.5f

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
        cells: List<Pair<RemoteViews?, Cell?>>,
        borderColour: Int? = null
    ) {
        val dayRowRemoteView = getById(context, R.layout.row)
        backgroundColour?.setAsBackground(dayRowRemoteView, R.id.row)
        cells.forEach { (cellRemoteView, cell) ->
            cellRemoteView?.let {
                cell?.addToRemoteView(context, it, R.id.cell)
                dayRowRemoteView.addView(R.id.row, it)
            }
        }
        when {
            borderColour != null ->
                weekRowRemoteView.addView(R.id.row, wrapInBorder(context, dayRowRemoteView, borderColour))
            else -> weekRowRemoteView.addView(R.id.row, dayRowRemoteView)
        }
    }

    /** Colour regions of the original glyph while retaining its size, baseline and antialiasing. */
    fun createInstanceSymbols(
        context: Context,
        symbolSet: SymbolSet,
        colours: List<Colour.Hex>,
        ringColour: Colour,
        relativeSize: Float,
        stretchToCell: Boolean = false
    ): RemoteViews {
        val glyph = symbolSet.get(colours.size).toString()
        if (stretchToCell && symbolSet.instanceMode == InstanceMode.DOTS) {
            return createBoldDotSymbol(
                context = context,
                symbolSet = symbolSet,
                instanceCount = colours.size,
                colours = colours.map { getColour(it) },
                glyph = glyph
            )
        }
        val cell = Cell(glyph, ringColour, relativeSize, bold = true)
        val bitmap = createGlyphBitmap(
            context = context,
            cell = cell,
            textColour = Color.WHITE,
            sourceTextSizeSp = FULL_CELL_SYMBOL_SOURCE_SIZE_SP.takeIf { stretchToCell },
            includeOverflowHeight = !stretchToCell
        )
        colourGlyph(bitmap, symbolSet, colours.map { getColour(it) }, getColour(context, ringColour))

        return getById(context, getInstanceSymbolLayout(symbolSet, stretchToCell)).apply {
            setImageViewBitmap(R.id.cell, bitmap)
            setContentDescription(R.id.cell, glyph)
        }
    }

    /** Render a supported symbol at the full size of its day cell. */
    fun createBoldSymbol(
        context: Context,
        symbolSet: SymbolSet,
        instanceCount: Int,
        colour: Colour,
        relativeSize: Float
    ): RemoteViews {
        val glyph = symbolSet.get(instanceCount).toString()
        val instanceRows = symbolSet.getInstanceRows(instanceCount)
        if (symbolSet.instanceMode == InstanceMode.DOTS && instanceRows != null) {
            return createBoldDotSymbol(
                context = context,
                symbolSet = symbolSet,
                instanceCount = instanceCount,
                colours = List(instanceCount) { getColour(context, colour) },
                glyph = glyph
            )
        }
        val bitmap = createGlyphBitmap(
            context = context,
            cell = Cell(glyph, colour, relativeSize, bold = true),
            textColour = getColour(context, colour),
            sourceTextSizeSp = FULL_CELL_SYMBOL_SOURCE_SIZE_SP,
            includeOverflowHeight = false
        )
        return getById(context, R.layout.instance_symbol_full_cell).apply {
            setImageViewBitmap(R.id.cell, bitmap)
            setContentDescription(R.id.cell, glyph)
        }
    }

    private fun createBoldDotSymbol(
        context: Context,
        symbolSet: SymbolSet,
        instanceCount: Int,
        colours: List<Int>,
        glyph: String
    ): RemoteViews {
        val rows = requireNotNull(symbolSet.getInstanceRows(instanceCount))
        val maxRows = requireNotNull(symbolSet.getInstanceRows(symbolSet.maxInstances))
        val maxColumns = maxRows.maxOf { it.size }
        val densityScale = context.resources.displayMetrics.density
        val canvasSize = (BOLD_DOT_CANVAS_SIZE_DP * densityScale).toInt().coerceAtLeast(1)
        val dotSize = minOf(
            (canvasSize - BOLD_DOT_GAP_PX * (maxColumns - 1)) / maxColumns,
            (canvasSize - BOLD_DOT_GAP_PX * (maxRows.size - 1)) / maxRows.size
        )
        val bitmap = Bitmap.createBitmap(canvasSize, canvasSize, Bitmap.Config.ARGB_8888)
        bitmap.density = context.resources.displayMetrics.densityDpi
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rowsHeight = rows.size * dotSize + (rows.size - 1) * BOLD_DOT_GAP_PX
        val top = (canvasSize - rowsHeight) / 2f
        rows.forEachIndexed { rowIndex, row ->
            val rowWidth = row.size * dotSize + (row.size - 1) * BOLD_DOT_GAP_PX
            val left = (canvasSize - rowWidth) / 2f
            row.forEachIndexed { columnIndex, instanceIndex ->
                paint.color = colours[instanceIndex]
                canvas.drawCircle(
                    left + columnIndex * (dotSize + BOLD_DOT_GAP_PX) + dotSize / 2f,
                    top + rowIndex * (dotSize + BOLD_DOT_GAP_PX) + dotSize / 2f,
                    dotSize / 2f,
                    paint
                )
            }
        }
        return getById(context, R.layout.instance_symbol_bold_dots).apply {
            setImageViewBitmap(R.id.cell, bitmap)
            setContentDescription(R.id.cell, glyph)
        }
    }

    private fun getInstanceSymbolLayout(
        symbolSet: SymbolSet,
        expanded: Boolean
    ) = when {
        !expanded -> R.layout.instance_symbol
        symbolSet.instanceMode == InstanceMode.DOTS -> R.layout.instance_symbol_bold_dots
        else -> R.layout.instance_symbol_full_cell
    }

    private fun createGlyphBitmap(
        context: Context,
        cell: Cell,
        textColour: Int,
        sourceTextSizeSp: Float? = null,
        includeOverflowHeight: Boolean
    ): Bitmap {
        val textView = (LayoutInflater.from(context).inflate(R.layout.cell, null) as TextView).apply {
            sourceTextSizeSp?.let { setTextSize(TypedValue.COMPLEX_UNIT_SP, it) }
            text = cell.styledText()
            setTextColor(textColour)
            measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
            // Some fallback glyphs (notably blocks) extend below the font's measured line box.
            val extraHeight = if (includeOverflowHeight) 2 * textSize.toInt() else 0
            measure(
                View.MeasureSpec.makeMeasureSpec(measuredWidth, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(measuredHeight + extraHeight, View.MeasureSpec.EXACTLY)
            )
            layout(0, 0, measuredWidth, measuredHeight)
        }
        return Bitmap.createBitmap(textView.width, textView.height, Bitmap.Config.ARGB_8888).also { bitmap ->
            bitmap.density = context.resources.displayMetrics.densityDpi
            textView.draw(Canvas(bitmap))
        }
    }

    private fun colourGlyph(
        bitmap: Bitmap,
        symbolSet: SymbolSet,
        colours: List<Int>,
        outlineColour: Int
    ) {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val bounds = Rect()
        pixels.forEachIndexed { index, pixel ->
            if (Color.alpha(pixel) != 0) {
                val x = index % width
                val y = index / width
                bounds.union(x, y, x + 1, y + 1)
            }
        }

        val rows = symbolSet.getInstanceRows(colours.size).orEmpty()
        pixels.forEachIndexed { index, pixel ->
            val coverage = Color.alpha(pixel)
            if (coverage != 0) {
                val x = (index % width + 0.5f - bounds.left) / bounds.width()
                val y = (index / width + 0.5f - bounds.top) / bounds.height()
                val instanceIndex = when (symbolSet.instanceMode) {
                    InstanceMode.DOTS -> {
                        val row = rows[(y * rows.size).toInt()]
                        row[(x * row.size).toInt()]
                    }
                    InstanceMode.WEDGES -> when {
                        x >= 0.5f -> if (y < 0.5f) 0 else 1
                        else -> if (y >= 0.5f) 2 else 3
                    }
                    InstanceMode.BARS -> colours.lastIndex - (y * colours.size).toInt()
                    InstanceMode.COLUMNS -> (x * colours.size).toInt()
                    InstanceMode.MIXED_ONLY -> error("no per-instance display for ${symbolSet.name}")
                }
                // In an unfilled circle quadrant the glyph only has outline pixels.
                val colour = colours.getOrElse(instanceIndex) { outlineColour }
                val alpha = coverage * Color.alpha(colour) / 255
                pixels[index] = (colour and 0x00FFFFFF) or (alpha shl 24)
            }
        }
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    }

    // Overlay the border so the day and symbol keep the same space as in an unmarked cell.
    private fun wrapInBorder(
        context: Context,
        dayRowRemoteView: RemoteViews,
        borderColour: Int
    ): RemoteViews = getById(context, R.layout.row_border).apply {
        addView(R.id.border_content, dayRowRemoteView)
        listOf(R.id.border_top, R.id.border_bottom, R.id.border_start, R.id.border_end).forEach { stripId ->
            borderColour.setAsBackground(this, stripId)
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
        is Colour.Hex -> getColour(colour)
        is Colour.Resource -> ContextCompat.getColor(context, colour.value)
    }

    fun Int.setAsBackground(
        remoteViews: RemoteViews,
        viewId: Int
    ) = remoteViews.setInt(viewId, "setBackgroundColor", this)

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
        remoteView.setTextViewText(viewId, styledText())
        remoteView.setTextColor(viewId, getColour(context, colour))
        background?.setAsBackground(remoteView, viewId)
    }

    private fun Cell.styledText() = SpannableString(text).apply {
        setExclusiveSpan(RelativeSizeSpan(relativeSize))
        alignment?.let { setExclusiveSpan(AlignmentSpan.Standard(it)) }
        if (bold) setExclusiveSpan(StyleSpan(Typeface.BOLD))
    }

    private fun SpannableString.setExclusiveSpan(
        what: Any,
        start: Int = 0,
        end: Int = length
    ) = setSpan(what, start, end, SPAN_EXCLUSIVE_EXCLUSIVE)
}
