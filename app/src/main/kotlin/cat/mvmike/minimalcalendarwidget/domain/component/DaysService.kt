// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain.component

import android.content.Context
import android.text.Layout
import android.widget.RemoteViews
import cat.mvmike.minimalcalendarwidget.domain.Cell
import cat.mvmike.minimalcalendarwidget.domain.Colour
import cat.mvmike.minimalcalendarwidget.domain.Day
import cat.mvmike.minimalcalendarwidget.domain.Instance
import cat.mvmike.minimalcalendarwidget.domain.Variant
import cat.mvmike.minimalcalendarwidget.domain.Variant.MONTH
import cat.mvmike.minimalcalendarwidget.domain.Variant.WEEK
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem.CalendarVisibilitySelection
import cat.mvmike.minimalcalendarwidget.domain.configuration.CalendarColourOverride
import cat.mvmike.minimalcalendarwidget.domain.configuration.ColourConfigurationItem
import cat.mvmike.minimalcalendarwidget.domain.configuration.EnumConfigurationItem
import cat.mvmike.minimalcalendarwidget.domain.configuration.IntConfigurationItem.Page
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TextColour
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TextSize
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Theme
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Transparency
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TransparencyRange
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.withTransparency
import cat.mvmike.minimalcalendarwidget.domain.defaultSymbolColour
import cat.mvmike.minimalcalendarwidget.domain.getCalendars
import cat.mvmike.minimalcalendarwidget.domain.getInstances
import cat.mvmike.minimalcalendarwidget.domain.intent.ActionableView.CellDay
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
        val boldSymbols = BooleanConfigurationItem.BoldSymbols.get(context, appWidgetId)
        val instancesColour = ColourConfigurationItem.InstancesColour.get(context, appWidgetId)
        val instancesTodayColour = ColourConfigurationItem.InstancesTodayColour.get(context, appWidgetId)
        val useProviderSymbolColours = BooleanConfigurationItem.UseProviderSymbolColours.get(context, appWidgetId)
        val colourSymbolsPerEvent = useProviderSymbolColours && instancesSymbolSet.supportsPerEventColours &&
            BooleanConfigurationItem.ColourSymbolsPerEvent.get(context, appWidgetId)
        val showDeclinedEvents = BooleanConfigurationItem.ShowDeclinedEvents.get(context, appWidgetId)
        val showWeekNumber = BooleanConfigurationItem.ShowWeekNumber.get(context, appWidgetId)
        val outlineToday = BooleanConfigurationItem.OutlineToday.get(context, appWidgetId)
        val outlineColour = if (outlineToday) {
            (ColourConfigurationItem.TodayOutlineColour.get(context, appWidgetId) as? TextColour.CustomHex)?.let { Colour.Hex(it.hexColour) }
        } else {
            null
        }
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
        val calendarColours = if (useProviderSymbolColours) {
            visibleCalendars.associate { calendar ->
                val override = CalendarColourOverride(calendar.id).get(context, appWidgetId)
                calendar.id to (override?.let { Colour.Argb(GraphicResolver.getColour(it)) } ?: calendar.defaultSymbolColour())
            }
        } else {
            emptyMap()
        }
        val eventColourCalendarIds = if (useProviderSymbolColours) {
            visibleCalendarIds.filter { BooleanConfigurationItem.CalendarEventColourSelection(it).get(context, appWidgetId) }.toSet()
        } else {
            emptySet()
        }
        val mixedColour = if (useProviderSymbolColours) {
            (ColourConfigurationItem.EventsMixedColour.get(context, appWidgetId) as? TextColour.CustomHex)?.let { Colour.Hex(it.hexColour) }
        } else {
            null
        }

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
                val dayInstances = instanceSet.getInstancesForDay(currentDay, systemZoneId, showDeclinedEvents, visibleCalendarIds)
                val instanceCount = dayInstances.size
                val instancesSymbol = instancesSymbolSet.get(instanceCount)
                val defaultInstancesColour = when {
                    isToday -> instancesTodayColour.getInstancesColour(widgetTheme)
                    else -> instancesColour.getInstancesColour(widgetTheme)
                }
                val resolvedColours = if (useProviderSymbolColours) {
                    dayInstances.resolveSymbolColours(calendarColours, eventColourCalendarIds)
                } else {
                    emptyList()
                }
                val distinctColours = resolvedColours.distinct()
                val dayInstancesColour = distinctColours.singleOrNull()
                    ?: mixedColour?.takeIf { distinctColours.size > 1 }
                    ?: defaultInstancesColour
                val backgroundWithTransparency = dayCell.background
                    ?.let { GraphicResolver.getColourAsString(context, it) }
                    ?.withTransparency(
                        transparency = transparency,
                        transparencyRange = when {
                            currentDay.isWeekend() -> TransparencyRange.MODERATE
                            else -> TransparencyRange.LOW
                        }
                    )

                val dayOfMonthRemoteView = GraphicResolver.createDayLayout(context)
                val symbolCell = Cell(
                    text = instancesSymbol.toString(),
                    colour = dayInstancesColour,
                    relativeSize = instancesSymbolSet.relativeSize * textSize.relativeValue,
                    bold = true
                )
                val perEventColours = if (colourSymbolsPerEvent && distinctColours.size > 1) {
                    resolvedColours.map { it ?: defaultInstancesColour }
                } else {
                    null
                }
                val drawnSymbolView = if (perEventColours != null || boldSymbols) {
                    GraphicResolver.createDrawnSymbol(context, instancesSymbolSet, instanceCount, symbolCell, boldSymbols, perEventColours)
                } else {
                    null
                }
                val instancesSymbolRemoteView = drawnSymbolView ?: when {
                    instancesSymbolSet == SymbolSet.NONE -> null
                    instanceSet.isEmpty() -> null
                    else -> GraphicResolver.createDayLayout(context)
                }
                GraphicResolver.addDayToDaysRow(
                    context = context,
                    weekRowRemoteView = weekRowRemoteView,
                    backgroundColour = backgroundWithTransparency,
                    outlined = isToday && outlineToday,
                    outlineColour = outlineColour.takeIf { isToday },
                    cells = listOf(
                        dayOfMonthRemoteView to Cell(
                            text = currentDay.getDayOfMonthString(),
                            colour = dayCell.textColour,
                            relativeSize = textSize.relativeValue,
                            bold = isToday,
                            highlightDrawable = when {
                                isToday && !outlineToday -> widgetTheme.dayHighlightDrawable.get(
                                    text = currentDay.getDayOfMonthString(),
                                    isCentered = instancesSymbolRemoteView == null
                                )
                                else -> null
                            },
                            alignment = instancesSymbolRemoteView?.let {
                                Layout.Alignment.ALIGN_OPPOSITE
                            }
                        ),
                        instancesSymbolRemoteView to symbolCell.takeIf { drawnSymbolView == null }
                    )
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

    internal fun Set<Instance>.getInstancesForDay(
        day: Day,
        systemZoneId: ZoneId,
        includeDeclinedEvents: Boolean,
        visibleCalendarIds: Set<Int>
    ) = filter {
        it.calendarId in visibleCalendarIds
            && (includeDeclinedEvents || !it.isDeclined)
            && it.isInDay(day.dayLocalDate, systemZoneId)
    }

    internal fun List<Instance>.resolveSymbolColours(
        calendarColours: Map<Int, Colour>,
        eventColourCalendarIds: Set<Int>
    ) = sortedBy { it.id }.map { instance ->
        val useEventColour = instance.calendarId in eventColourCalendarIds
        instance.eventColour?.takeIf { useEventColour }
            ?: calendarColours[instance.calendarId]
            ?: instance.displayColour?.takeIf { useEventColour }
    }

    private fun LocalDate.toCurrentWeekAndWeekDay(
        week: Int,
        weekDay: Int
    ) = plus((week * DAYS_IN_WEEK + weekDay).toLong(), ChronoUnit.DAYS)
}