// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain.component

import android.content.Context
import android.text.Layout
import android.widget.RemoteViews
import cat.mvmike.minimalcalendarwidget.domain.Cell
import cat.mvmike.minimalcalendarwidget.domain.Day
import cat.mvmike.minimalcalendarwidget.domain.Instance
import cat.mvmike.minimalcalendarwidget.domain.Variant
import cat.mvmike.minimalcalendarwidget.domain.Variant.MONTH
import cat.mvmike.minimalcalendarwidget.domain.Variant.WEEK
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem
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
import cat.mvmike.minimalcalendarwidget.domain.getCalendars
import cat.mvmike.minimalcalendarwidget.domain.getInstances
import cat.mvmike.minimalcalendarwidget.domain.intent.ActionableView.CellDay
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.GraphicResolver
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.GridTextSpace
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.SystemResolver
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale

object DaysService {

    private const val DAYS_IN_WEEK = 7
    private const val WEEK_NUMBER_RELATIVE_SIZE = 0.6f

    internal fun draw(
        context: Context,
        widgetRemoteView: RemoteViews,
        appWidgetId: Int,
        variant: Variant,
        systemLocalDate: LocalDate,
        firstDayOfWeek: DayOfWeek,
        widgetTheme: Theme,
        transparency: Transparency,
        textSize: TextSize,
        textSpace: GridTextSpace? = null
    ) {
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

        val instancesSymbolSet = EnumConfigurationItem.InstancesSymbolSet.get(context, appWidgetId)
        val instancesColour = ColourConfigurationItem.InstancesColour.get(context, appWidgetId).getInstancesColour(widgetTheme)
        val instancesTodayColour = ColourConfigurationItem.InstancesTodayColour.get(context, appWidgetId).getInstancesColour(widgetTheme)
        val useEventColours = BooleanConfigurationItem.UseEventColours.get(context, appWidgetId)
        val showDeclinedEvents = BooleanConfigurationItem.ShowDeclinedEvents.get(context, appWidgetId)
        val underlineToday = BooleanConfigurationItem.UnderlineToday.get(context, appWidgetId)
        val outlineToday = BooleanConfigurationItem.OutlineToday.get(context, appWidgetId)
        val weekFields = when (BooleanConfigurationItem.ShowWeekNumber.get(context, appWidgetId)) {
            true -> getWeekFields(firstDayOfWeek, SystemResolver.getSystemLocale())
            else -> null
        }
        val instanceSet = when (instancesSymbolSet) {
            SymbolSet.NONE -> emptySet()
            else -> getInstances(
                context = context,
                from = initialLocalDate,
                to = initialLocalDate.plusDays(numberOfDays)
            )
        }
        val visibleCalendarIds = when {
            instanceSet.isEmpty() -> emptySet()
            else -> {
                val defaultVisibleCalendars = BooleanConfigurationItem.DefaultVisibleCalendars.get(context, appWidgetId)
                getCalendars(context)
                    .filter {
                        when {
                            defaultVisibleCalendars -> it.isVisible
                            else -> CalendarVisibilitySelection(it.id).get(context, appWidgetId)
                        }
                    }.map { it.id }
                    .toSet()
            }
        }
        val visibleInstanceSet = instanceSet.filterVisibleInstances(visibleCalendarIds, showDeclinedEvents)
        val showSymbols = instancesSymbolSet != SymbolSet.NONE && visibleInstanceSet.isNotEmpty()
        val showWeekNumber = weekFields != null
        var dateSize = textSize.relativeValue
        if (textSpace != null) {
            dateSize = GraphicResolver.fitGridText(
                context,
                textSpace,
                variant,
                showWeekNumber,
                (1..31).map(Int::toString),
                dateSize,
                bold = true,
                splitDay = showSymbols
            )
        }
        if (showSymbols && textSpace != null) {
            val symbolSize = GraphicResolver.fitGridText(
                context,
                textSpace,
                variant,
                showWeekNumber,
                instancesSymbolSet.symbolLabels(),
                dateSize * instancesSymbolSet.relativeSize,
                bold = true,
                splitDay = true
            )
            dateSize = minOf(dateSize, symbolSize / instancesSymbolSet.relativeSize)
        }
        val preferredWeekNumberSize = textSize.relativeValue * WEEK_NUMBER_RELATIVE_SIZE
        val weekNumberSize = if (showWeekNumber && textSpace != null) {
            GraphicResolver.fitGridText(context, textSpace, variant, true, (1..53).map(Int::toString), preferredWeekNumberSize, weekNumber = true)
        } else {
            preferredWeekNumberSize
        }

        for (week in 0 until variant.numWeeks) {
            val weekRowRemoteView: RemoteViews = GraphicResolver.createDaysRow(context)

            weekFields?.let {
                val weekNumber = initialLocalDate.toCurrentWeekAndWeekDay(week, 0).get(it.weekOfWeekBasedYear())
                val weekNumberCell = widgetTheme.getCellWeekNumber()
                val weekNumberRemoteView = GraphicResolver.createDayLayout(context)
                GraphicResolver.addWeekNumberToDaysRow(
                    context = context,
                    weekRowRemoteView = weekRowRemoteView,
                    weekNumberRemoteView = weekNumberRemoteView,
                    cell = Cell(
                        text = "$weekNumber",
                        colour = weekNumberCell.textColour,
                        relativeSize = weekNumberSize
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
                val dayInstances = visibleInstanceSet.getInstancesForDay(currentDay, systemZoneId)
                val instancesSymbol = instancesSymbolSet.get(dayInstances.size)
                val dayInstancesColour = when {
                    isToday -> instancesTodayColour
                    useEventColours -> dayInstances.sharedDisplayColour() ?: instancesColour
                    else -> instancesColour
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

                val dayOfMonthRemoteView = GraphicResolver.createDayLayout(context)
                val instancesSymbolRemoteView = if (showSymbols) GraphicResolver.createDayLayout(context) else null
                val isOutlined = isToday && outlineToday
                GraphicResolver.addDayToDaysRow(
                    context = context,
                    weekRowRemoteView = weekRowRemoteView,
                    backgroundColour = backgroundWithTransparency,
                    outlineLayout = widgetTheme.dayOutlineLayout.takeIf { isOutlined },
                    outlineAlpha = transparency.getAlpha(TransparencyRange.COMPLETE).takeIf { isOutlined },
                    cells = listOf(
                        dayOfMonthRemoteView to Cell(
                            text = currentDay.getDayOfMonthString(),
                            colour = dayCell.textColour,
                            relativeSize = dateSize,
                            bold = isToday,
                            highlightDrawable = when {
                                isToday && underlineToday -> widgetTheme.dayHighlightDrawable.get(
                                    text = currentDay.getDayOfMonthString(),
                                    isCentered = instancesSymbolRemoteView == null
                                )
                                else -> null
                            },
                            alignment = instancesSymbolRemoteView?.let {
                                Layout.Alignment.ALIGN_OPPOSITE
                            }
                        ),
                        instancesSymbolRemoteView to Cell(
                            text = instancesSymbol.toString(),
                            colour = dayInstancesColour,
                            relativeSize = instancesSymbolSet.relativeSize * dateSize,
                            bold = true
                        )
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

    internal fun getWeekFields(
        firstDayOfWeek: DayOfWeek,
        locale: Locale
    ): WeekFields = WeekFields.of(
        firstDayOfWeek,
        WeekFields.of(locale).minimalDaysInFirstWeek
    )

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

    internal fun Set<Instance>.filterVisibleInstances(
        visibleCalendarIds: Set<Int>,
        includeDeclinedEvents: Boolean
    ) = filter {
        it.calendarId in visibleCalendarIds && (includeDeclinedEvents || !it.isDeclined)
    }.toSet()

    internal fun Set<Instance>.getInstancesForDay(
        day: Day,
        systemZoneId: ZoneId
    ) = filter { it.isInDay(day.dayLocalDate, systemZoneId) }

    internal fun List<Instance>.sharedDisplayColour() =
        firstOrNull()?.displayColour?.takeIf { colour -> all { it.displayColour == colour } }

    private fun LocalDate.toCurrentWeekAndWeekDay(
        week: Int,
        weekDay: Int
    ) = plus((week * DAYS_IN_WEEK + weekDay).toLong(), ChronoUnit.DAYS)
}