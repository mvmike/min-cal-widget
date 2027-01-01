// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain.component

import android.content.Context
import android.widget.RemoteViews
import cat.mvmike.minimalcalendarwidget.domain.Cell
import cat.mvmike.minimalcalendarwidget.domain.Variant
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TextSize
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Theme
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Transparency
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TransparencyRange
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.withTransparency
import cat.mvmike.minimalcalendarwidget.domain.getAbbreviatedDisplayValue
import cat.mvmike.minimalcalendarwidget.domain.intent.ActionableView.RowHeader
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.GraphicResolver
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.GridTextSpace
import java.time.DayOfWeek
import java.util.Collections

object DaysHeaderService {

    internal fun draw(
        context: Context,
        widgetRemoteView: RemoteViews,
        appWidgetId: Int,
        variant: Variant,
        firstDayOfWeek: DayOfWeek,
        widgetTheme: Theme,
        transparency: Transparency,
        textSize: TextSize,
        textSpace: GridTextSpace? = null
    ) {
        val daysHeaderRow: RemoteViews = GraphicResolver.createDaysHeaderRow(context)
        val showWeekNumber = BooleanConfigurationItem.ShowWeekNumber.get(context, appWidgetId)
        val labels = getRotatedDaysOfWeek(firstDayOfWeek).associateWith {
            it.getAbbreviatedDisplayValue(context).take(textSize.dayHeaderLabelLength)
        }
        val labelSize = if (textSpace == null) {
            textSize.relativeValue
        } else {
            GraphicResolver.fitGridText(context, textSpace, variant, showWeekNumber, labels.values, textSize.relativeValue)
        }

        if (showWeekNumber) {
            val cellHeader = widgetTheme.getCellHeader(DayOfWeek.MONDAY)
            GraphicResolver.addWeekNumberToDaysHeaderRow(
                context = context,
                daysHeaderRowRemoteView = daysHeaderRow,
                cell = Cell(
                    text = " ",
                    colour = cellHeader.textColour,
                    relativeSize = textSize.relativeValue
                )
            )
        }

        labels.forEach { (dayOfWeek, label) ->
            val cellHeader = widgetTheme.getCellHeader(dayOfWeek)
            val backgroundWithTransparency = cellHeader.background
                ?.let { GraphicResolver.getColourAsString(context, it) }
                ?.withTransparency(
                    transparency = transparency,
                    transparencyRange = TransparencyRange.MODERATE
                )

            GraphicResolver.addDayToDaysHeaderRow(
                context = context,
                daysHeaderRowRemoteView = daysHeaderRow,
                dayHeaderBackgroundColour = backgroundWithTransparency,
                cell = Cell(
                    text = label,
                    colour = cellHeader.textColour,
                    relativeSize = labelSize
                )
            )
        }

        RowHeader.addListener(context, daysHeaderRow, appWidgetId, variant)
        GraphicResolver.addToWidget(
            widgetRemoteView = widgetRemoteView,
            remoteView = daysHeaderRow
        )
    }

    fun getRotatedDaysOfWeek(firstDayOfWeek: DayOfWeek): List<DayOfWeek> {
        val daysOfWeek = DayOfWeek.entries.toMutableList()
        Collections.rotate(daysOfWeek, -firstDayOfWeek.ordinal)
        return daysOfWeek.toList()
    }
}