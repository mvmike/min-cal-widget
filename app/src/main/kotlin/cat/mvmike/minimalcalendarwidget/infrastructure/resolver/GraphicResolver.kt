// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.infrastructure.resolver

import android.content.Context
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
import android.text.style.AlignmentSpan
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import cat.mvmike.minimalcalendarwidget.R
import cat.mvmike.minimalcalendarwidget.domain.Cell
import cat.mvmike.minimalcalendarwidget.domain.Colour
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.InstanceMode
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet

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

    /**
     * One view per individually-coloured instance, grouped to rebuild the symbol set's
     * count-glyph layout. Dispatches on the set's instance mode:
     * - DOTS: a single text view with one coloured dot per instance, arranged like the
     *   count glyphs (MINIMAL, VERTICAL)
     * - WEDGES: quarter-pie slices filling a circle clockwise, with the outline on top
     *   in the mixed colour (CIRCLES)
     * - BARS: coloured bar segments stacked bottom-up (BLOCKS)
     * - GLYPHS: progression glyphs lined up horizontally (ROMAN)
     */
    fun createInstanceSymbols(
        context: Context,
        symbolSet: SymbolSet,
        colours: List<Colour.Hex>,
        textScale: Float,
        ringColour: Colour
    ): RemoteViews = when (symbolSet.instanceMode) {
        InstanceMode.DOTS -> {
            val (text, dotIndices) = requireNotNull(symbolSet.getInstanceLayout(colours.size))
            val spannable = SpannableString(text).apply {
                setExclusiveSpan(RelativeSizeSpan(symbolSet.relativeSize * textScale))
                dotIndices.forEachIndexed { index, charIndex ->
                    setExclusiveSpan(
                        ForegroundColorSpan(getColour(context, colours[index])),
                        charIndex,
                        charIndex + 1
                    )
                }
            }
            getById(context, R.layout.cell).apply {
                setTextViewText(R.id.cell, spannable)
                setTextColor(R.id.cell, getColour(context, colours.first()))
            }
        }
        InstanceMode.WEDGES -> createInstanceWedges(context, colours, ringColour)
        InstanceMode.BARS -> createInstanceBars(context, colours)
        InstanceMode.GLYPHS -> createInstanceDotRows(
            context = context,
            rows = listOf(colours.indices.toList()).map { row ->
                row.map { instanceIndex ->
                    Cell(
                        text = symbolSet.getInstanceGlyph(instanceIndex).toString(),
                        colour = colours[instanceIndex],
                        relativeSize = symbolSet.relativeSize * textScale,
                        bold = true
                    )
                }
            }
        )
        InstanceMode.MIXED_ONLY -> throw IllegalStateException("no per-instance display for ${symbolSet.name}")
    }

    private fun createInstanceDotRows(
        context: Context,
        rows: List<List<Cell>>
    ): RemoteViews {
        val container = getById(context, R.layout.instance_symbols)
        val wrap = getById(context, R.layout.instance_symbols_wrap)
        rows.forEach { row ->
            val rowView = getById(context, R.layout.instance_symbol_row)
            row.forEach { cell ->
                val symbolView = getById(context, R.layout.instance_symbol)
                cell.addToRemoteView(context, symbolView, R.id.instance_symbol)
                rowView.addView(R.id.instance_symbol_row, symbolView)
            }
            wrap.addView(R.id.instance_symbols_wrap, rowView)
        }
        container.addView(R.id.cell, wrap)
        return container
    }

    private val wedgeDrawables = listOf(
        R.drawable.instance_wedge_1,
        R.drawable.instance_wedge_2,
        R.drawable.instance_wedge_3,
        R.drawable.instance_wedge_4
    )

    private fun createInstanceWedges(
        context: Context,
        colours: List<Colour.Hex>,
        ringColour: Colour
    ): RemoteViews {
        val container = getById(context, R.layout.instance_wedges)
        colours.take(wedgeDrawables.size).forEachIndexed { index, colour ->
            val wedge = getById(context, R.layout.instance_symbol_wedge)
            wedge.setImageViewResource(R.id.instance_symbol_wedge, wedgeDrawables[index])
            wedge.setInt(R.id.instance_symbol_wedge, "setColorFilter", getColour(context, colour))
            container.addView(R.id.cell, wedge)
        }
        // the outline goes on top so it stays visible once the circle is fully filled
        val ring = getById(context, R.layout.instance_symbol_ring)
        ring.setInt(R.id.instance_symbol_ring, "setColorFilter", getColour(context, ringColour))
        container.addView(R.id.cell, ring)
        return container
    }

    private fun createInstanceBars(
        context: Context,
        colours: List<Colour.Hex>
    ): RemoteViews {
        val container = getById(context, R.layout.instance_symbols)
        val wrap = getById(context, R.layout.instance_symbols_wrap)
        colours.reversed().forEach { colour ->
            val bar = getById(context, R.layout.instance_symbol_bar)
            bar.setInt(R.id.instance_symbol_bar, "setBackgroundColor", getColour(context, colour))
            wrap.addView(R.id.instance_symbols_wrap, bar)
        }
        container.addView(R.id.cell, wrap)
        return container
    }

    // ring of opaque strips around the day row, so the border colour never sits behind
    // the translucent cell backgrounds and the widget transparency is preserved
    private fun wrapInBorder(
        context: Context,
        dayRowRemoteView: RemoteViews,
        borderColour: Int
    ): RemoteViews {
        val topStrip = getById(context, R.layout.border_strip_edge)
        val bottomStrip = getById(context, R.layout.border_strip_edge)
        val leftStrip = getById(context, R.layout.border_strip_side)
        val rightStrip = getById(context, R.layout.border_strip_side)
        listOf(topStrip, bottomStrip, leftStrip, rightStrip).forEach { strip ->
            borderColour.setAsBackground(strip, R.id.border_strip)
        }

        val middleRow = getById(context, R.layout.row_border_middle)
        listOf(leftStrip, dayRowRemoteView, rightStrip).forEach { middleRow.addView(R.id.row, it) }

        val borderRow = getById(context, R.layout.row_border)
        listOf(topStrip, middleRow, bottomStrip).forEach { borderRow.addView(R.id.row, it) }
        return borderRow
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
        val spannableString = SpannableString(text).apply {
            setExclusiveSpan(RelativeSizeSpan(relativeSize))
            alignment?.let { setExclusiveSpan(AlignmentSpan.Standard(it)) }
            if (bold) setExclusiveSpan(StyleSpan(Typeface.BOLD))
        }
        remoteView.setTextViewText(viewId, spannableString)
        remoteView.setTextColor(viewId, getColour(context, colour))
        background?.setAsBackground(remoteView, viewId)
    }

    private fun SpannableString.setExclusiveSpan(
        what: Any,
        start: Int = 0,
        end: Int = length
    ) = setSpan(what, start, end, SPAN_EXCLUSIVE_EXCLUSIVE)
}