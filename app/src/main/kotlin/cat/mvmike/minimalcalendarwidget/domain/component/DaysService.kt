// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain.component

import android.content.Context
import android.text.Layout
import android.widget.RemoteViews
import cat.mvmike.minimalcalendarwidget.domain.Calendar
import cat.mvmike.minimalcalendarwidget.domain.Cell
import cat.mvmike.minimalcalendarwidget.domain.Colour
import cat.mvmike.minimalcalendarwidget.domain.Day
import cat.mvmike.minimalcalendarwidget.domain.Instance
import cat.mvmike.minimalcalendarwidget.domain.Variant
import cat.mvmike.minimalcalendarwidget.domain.Variant.MONTH
import cat.mvmike.minimalcalendarwidget.domain.Variant.WEEK
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem.CalendarEventColourSelection
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem.CalendarVisibilitySelection
import cat.mvmike.minimalcalendarwidget.domain.configuration.ColourConfigurationItem
import cat.mvmike.minimalcalendarwidget.domain.configuration.EnumConfigurationItem
import cat.mvmike.minimalcalendarwidget.domain.configuration.IntConfigurationItem.Page
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TextSize
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Theme
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Transparency
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TransparencyRange
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.withTransparency
import cat.mvmike.minimalcalendarwidget.domain.deterministicColour
import cat.mvmike.minimalcalendarwidget.domain.getCalendars
import cat.mvmike.minimalcalendarwidget.domain.getColourOrDefault
import cat.mvmike.minimalcalendarwidget.domain.getInstances
import cat.mvmike.minimalcalendarwidget.domain.intent.ActionableView.CellDay
import cat.mvmike.minimalcalendarwidget.domain.toHexColour
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.GraphicResolver
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.SystemResolver
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields

object DaysService {

    private const val DAYS_IN_WEEK = 7
    private const val WEEK_NUMBER_RELATIVE_SIZE = 0.6f
    private const val MAX_SHOWN_INSTANCES = 4

    fun draw(
        context: Context,
        widgetRemoteView: RemoteViews,
        appWidgetId: Int,
        variant: Variant,
        firstDayOfWeek: DayOfWeek,
        widgetTheme: Theme,
        transparency: Transparency,
        textSize: TextSize
    ) {
        val systemLocalDate = SystemResolver.getSystemLocalDate()
        val systemZoneId = SystemResolver.getSystemZoneId()
        val widgetLocalDate = when (BooleanConfigurationItem.AllowPagination.get(context, appWidgetId)) {
            true -> systemLocalDate.plus(Page.get(context, appWidgetId).toLong(), variant.paginationTemporalUnit)
            else -> systemLocalDate
        }
        val initialLocalDate = when (variant) {
            WEEK -> getCurrentWeekInitialLocalDate(widgetLocalDate, firstDayOfWeek)
            MONTH -> when (BooleanConfigurationItem.FocusOnCurrentWeek.get(context, appWidgetId)) {
                true -> getFocusedOnCurrentWeekInitialLocalDate(widgetLocalDate, firstDayOfWeek)
                else -> getNaturalMonthInitialLocalDate(widgetLocalDate, firstDayOfWeek)
            }
        }

        val numberOfDays = (variant.numWeeks * DAYS_IN_WEEK).toLong()

        val instanceSet = getInstances(
            context = context,
            from = initialLocalDate,
            to = initialLocalDate.plusDays(numberOfDays)
        )
        val instancesSymbolSet = EnumConfigurationItem.InstancesSymbolSet.get(context, appWidgetId)
        val instancesColour = ColourConfigurationItem.InstancesColour.get(context, appWidgetId)
        val instancesTodayColour = ColourConfigurationItem.InstancesTodayColour.get(context, appWidgetId)
        val showDeclinedEvents = BooleanConfigurationItem.ShowDeclinedEvents.get(context, appWidgetId)
        val showWeekNumber = BooleanConfigurationItem.ShowWeekNumber.get(context, appWidgetId)
        val weekFields = WeekFields.of(firstDayOfWeek, 1)
        val defaultVisibleCalendars = BooleanConfigurationItem.DefaultVisibleCalendars.get(context, appWidgetId)
        val visibleCalendars = getCalendars(context)
            .filter {
                when {
                    defaultVisibleCalendars -> it.isVisible
                    else -> CalendarVisibilitySelection(it.id).get(context, appWidgetId)
                }
            }
        val visibleCalendarIds = visibleCalendars.map { it.id }.toSet()
        val calendarColours = visibleCalendars
            .associate { it.id to getCalendarColour(context, appWidgetId, it) }
        val eventColourCalendarIds = visibleCalendars
            .filter { BooleanConfigurationItem.CalendarEventColourSelection(it.id).get(context, appWidgetId) }
            .map { it.id }
            .toSet()
        val eventsMixedColour by lazy {
            ColourConfigurationItem.EventsMixedColour.get(context, appWidgetId)
        }
        val defaultInstancesColour = instancesColour.getInstancesColour(widgetTheme)

        for (week in 0 until variant.numWeeks) {
            val weekRowRemoteView: RemoteViews = GraphicResolver.createDaysRow(context)

            if (showWeekNumber) {
                val weekNumber = initialLocalDate.toCurrentWeekAndWeekDay(week, 0).get(weekFields.weekOfWeekBasedYear())
                val weekNumberCell = widgetTheme.getCellWeekNumber()
                val weekNumberRemoteView = GraphicResolver.createDayLayout(context)
                GraphicResolver.addWeekNumberToDaysRow(
                    context = context,
                    weekRowRemoteView = weekRowRemoteView,
                    weekNumberRemoteView = weekNumberRemoteView,
                    cell = Cell(
                        text = "$weekNumber",
                        colour = weekNumberCell.textColour,
                        relativeSize = textSize.relativeValue * WEEK_NUMBER_RELATIVE_SIZE
                    )
                )
            }

            for (weekDay in 0 until DAYS_IN_WEEK) {
                val currentDay = Day(initialLocalDate.toCurrentWeekAndWeekDay(week, weekDay))
                val isToday = currentDay.isToday(systemLocalDate)
                val dayCell = widgetTheme.getCellDay(
                    inMonth = currentDay.isInMonth(widgetLocalDate),
                    dayOfWeek = currentDay.getDayOfWeek()
                )
                val instancesSymbolSetIsEmpty = instanceSet.isEmpty() || instancesSymbolSet == SymbolSet.NONE
                val numberOfInstances = instanceSet
                    .getNumberOfInstances(currentDay, systemZoneId, showDeclinedEvents, visibleCalendarIds)
                val instanceColours = when {
                    instancesSymbolSetIsEmpty || eventColourCalendarIds.isEmpty() -> null
                    else -> instanceSet.getInstancesColoursOfDay(
                        day = currentDay,
                        systemZoneId = systemZoneId,
                        includeDeclinedEvents = showDeclinedEvents,
                        visibleCalendarIds = visibleCalendarIds,
                        eventColourCalendarIds = eventColourCalendarIds,
                        calendarColours = calendarColours
                    )
                }
                // events of a day are shown one per glyph (each with its own colour) while they
                // fit; beyond that the day falls back to the count glyph in the mixed colour
                val instancesSymbolCell: Cell?
                val instancesSymbolRemoteView: RemoteViews?
                when {
                    instanceColours == null || instanceColours.distinct().size <= 1 -> {
                        instancesSymbolRemoteView = when {
                            instancesSymbolSetIsEmpty -> null
                            else -> GraphicResolver.createDayLayout(context)
                        }
                        instancesSymbolCell = when {
                            instancesSymbolRemoteView == null -> null
                            else -> Cell(
                                text = instancesSymbolSet.get(numberOfInstances).toString(),
                                colour = instanceColours?.firstOrNull() ?: defaultInstancesColour,
                                relativeSize = instancesSymbolSet.relativeSize * textSize.relativeValue,
                                bold = true
                            )
                        }
                    }
                    instanceColours.size <= MAX_SHOWN_INSTANCES -> {
                        val rows = requireNotNull(instancesSymbolSet.getInstanceRows(instanceColours.size))
                        instancesSymbolRemoteView = GraphicResolver.createInstanceSymbols(
                            context = context,
                            rows = rows.map { row ->
                                row.map { instanceIndex ->
                                    Cell(
                                        text = instancesSymbolSet.getInstanceGlyph(instanceIndex).toString(),
                                        colour = instanceColours[instanceIndex],
                                        relativeSize = instancesSymbolSet.relativeSize * textSize.relativeValue,
                                        bold = true
                                    )
                                }
                            },
                            dotInstances = instancesSymbolSet.isDotArrangement
                        )
                        instancesSymbolCell = null
                    }
                    else -> {
                        instancesSymbolRemoteView = GraphicResolver.createDayLayout(context)
                        instancesSymbolCell = Cell(
                            text = instancesSymbolSet.get(numberOfInstances).toString(),
                            colour = eventsMixedColour.getInstancesColour(widgetTheme),
                            relativeSize = instancesSymbolSet.relativeSize * textSize.relativeValue,
                            bold = true
                        )
                    }
                }
                val backgroundWithTransparency = dayCell.background
                    ?.let { GraphicResolver.getColourAsString(context, it) }
                    ?.withTransparency(
                        transparency = transparency,
                        transparencyRange = when {
                            currentDay.isWeekend() -> TransparencyRange.MODERATE
                            else -> TransparencyRange.LOW
                        }
                    )
                val todayBorderColour = when {
                    isToday ->
                        GraphicResolver
                            .getColour(context, instancesTodayColour.getInstancesColour(widgetTheme))
                            .takeIf { it.hasVisibleAlpha() }
                    else -> null
                }

                val dayOfMonthRemoteView = GraphicResolver.createDayLayout(context)
                GraphicResolver.addDayToDaysRow(
                    context = context,
                    weekRowRemoteView = weekRowRemoteView,
                    backgroundColour = backgroundWithTransparency,
                    cells = listOf(
                        dayOfMonthRemoteView to Cell(
                            text = currentDay.getDayOfMonthString(),
                            colour = dayCell.textColour,
                            relativeSize = textSize.relativeValue,
                            bold = isToday,
                            alignment = instancesSymbolRemoteView?.let {
                                Layout.Alignment.ALIGN_OPPOSITE
                            }
                        ),
                        instancesSymbolRemoteView to instancesSymbolCell
                    ),
                    borderColour = todayBorderColour
                )
                CellDay.addListener(
                    context = context,
                    remoteViews = arrayOf(dayOfMonthRemoteView, instancesSymbolRemoteView),
                    appWidgetId = appWidgetId,
                    variant = variant,
                    startOfDay = currentDay.dayLocalDate.atStartOfDay(systemZoneId).toInstant()
                )
            }

            GraphicResolver.addToWidget(
                widgetRemoteView = widgetRemoteView,
                remoteView = weekRowRemoteView
            )
        }
    }

    private fun getCalendarColour(
        context: Context,
        appWidgetId: Int,
        calendar: Calendar
    ) = calendar.getColourOrDefault(context, appWidgetId)

    internal fun getFocusedOnCurrentWeekInitialLocalDate(
        systemLocalDate: LocalDate,
        firstDayOfWeek: DayOfWeek
    ): LocalDate = getCurrentWeekInitialLocalDate(systemLocalDate, firstDayOfWeek).minusWeeks(1)

    internal fun getCurrentWeekInitialLocalDate(
        systemLocalDate: LocalDate,
        firstDayOfWeek: DayOfWeek
    ): LocalDate {
        val systemLocalDateWithFirstDayOfWeek = systemLocalDate.with(firstDayOfWeek)
        return when (systemLocalDateWithFirstDayOfWeek.isAfter(systemLocalDate)) {
            true -> systemLocalDateWithFirstDayOfWeek.minusWeeks(1)
            else -> systemLocalDateWithFirstDayOfWeek
        }
    }

    internal fun getNaturalMonthInitialLocalDate(
        systemLocalDate: LocalDate,
        firstDayOfWeek: DayOfWeek
    ): LocalDate {
        val firstDayOfMonth = LocalDate.of(systemLocalDate.year, systemLocalDate.monthValue, 1)
        val difference = firstDayOfWeek.ordinal - firstDayOfMonth[ChronoField.DAY_OF_WEEK] + 1
        val adjustedInitialLocalDate = firstDayOfMonth.plus(difference.toLong(), ChronoUnit.DAYS)

        return when (adjustedInitialLocalDate[ChronoField.DAY_OF_MONTH]) {
            in 2..15 -> adjustedInitialLocalDate.minusDays(DAYS_IN_WEEK.toLong())
            else -> adjustedInitialLocalDate
        }
    }

    internal fun Set<Instance>.getNumberOfInstances(
        day: Day,
        systemZoneId: ZoneId,
        includeDeclinedEvents: Boolean,
        visibleCalendarIds: Set<Int>
    ) = count {
        it.calendarId in visibleCalendarIds
            && (includeDeclinedEvents || !it.isDeclined)
            && it.isInDay(day.dayLocalDate, systemZoneId)
    }

    private fun Set<Instance>.getInstancesColoursOfDay(
        day: Day,
        systemZoneId: ZoneId,
        includeDeclinedEvents: Boolean,
        visibleCalendarIds: Set<Int>,
        eventColourCalendarIds: Set<Int>,
        calendarColours: Map<Int, Colour.Hex>
    ): List<Colour.Hex> = filter {
        it.calendarId in visibleCalendarIds
            && (includeDeclinedEvents || !it.isDeclined)
            && it.isInDay(day.dayLocalDate, systemZoneId)
    }.map { instance ->
        when (instance.calendarId) {
            in eventColourCalendarIds -> instance.color?.toHexColour()
            else -> null
        } ?: calendarColours[instance.calendarId]
            ?: deterministicColour(instance.calendarId)
    }

    private fun Int.hasVisibleAlpha() = (this ushr 24) != 0

    private fun LocalDate.toCurrentWeekAndWeekDay(
        week: Int,
        weekDay: Int
    ) = plus((week * DAYS_IN_WEEK + weekDay).toLong(), ChronoUnit.DAYS)
}