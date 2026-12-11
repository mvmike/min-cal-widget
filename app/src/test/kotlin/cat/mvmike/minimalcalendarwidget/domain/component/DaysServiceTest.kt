// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain.component

import android.text.Layout
import android.widget.RemoteViews
import cat.mvmike.minimalcalendarwidget.BaseTest
import cat.mvmike.minimalcalendarwidget.domain.Calendar
import cat.mvmike.minimalcalendarwidget.domain.Cell
import cat.mvmike.minimalcalendarwidget.domain.Colour
import cat.mvmike.minimalcalendarwidget.domain.Day
import cat.mvmike.minimalcalendarwidget.domain.Instance
import cat.mvmike.minimalcalendarwidget.domain.Instance.AllDayInstance
import cat.mvmike.minimalcalendarwidget.domain.Instance.TimedInstance
import cat.mvmike.minimalcalendarwidget.domain.Variant
import cat.mvmike.minimalcalendarwidget.domain.component.DaysService.getInstancesOfDay
import cat.mvmike.minimalcalendarwidget.domain.configuration.ColourConfigurationItem
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TextColour
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TextSize
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Theme
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Transparency
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TransparencyRange
import cat.mvmike.minimalcalendarwidget.domain.deterministicColour
import cat.mvmike.minimalcalendarwidget.domain.intent.ActionableView
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.CalendarResolver
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.GraphicResolver
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.of
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.MethodSource
import java.time.DayOfWeek
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.Instant
import java.time.Instant.ofEpochSecond
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.WeekFields

private const val MILLISECONDS_IN_A_WEEK = 604800000L // 1000*3600*24*7 === 1W

internal class DaysServiceTest : BaseTest() {

    private val widgetRv = mockk<RemoteViews>()

    private val weekRv = mockk<RemoteViews>()

    private val dayRv = mockk<RemoteViews>()

    @ParameterizedTest
    @MethodSource("getDaysDrawInputVariablesAndExpectedOutput")
    fun draw_shouldReturnSafeDateSpanOfSystemTimeZoneInstances(
        variant: Variant,
        testProperties: DrawDaysUseCaseTestProperties
    ) {
        mockkObject(ActionableView.CellDay)
        mockGetSystemLocalDate(testProperties.systemLocalDate)
        mockGetSystemZoneId()
        mockAllowPagination(testProperties.allowPagination)
        if (testProperties.allowPagination) {
            mockPage(testProperties.page)
        }
        mockIsReadCalendarPermitted(true)

        every {
            CalendarResolver.getInstances(
                context = context,
                begin = testProperties.expectedInstancesQueryInitEpochMillis,
                end = testProperties.expectedInstancesQueryEndEpochMillis
            )
        } returns testProperties.systemInstances
        if (variant == Variant.MONTH) {
            mockFocusOnCurrentWeek(testProperties.focusOnCurrentWeek)
        }
        mockInstancesSymbolSet(testProperties.instancesSymbolSet)
        mockCustomRendering(testProperties.customRendering)
        mockEnableColorSupport(testProperties.enableColorSupport)
        mockBoldSymbols(testProperties.boldSymbols)
        if (testProperties.instancesColour is TextColour.SystemAccent) {
            mockGetRuntimeSDK(31)
        }
        mockInstancesColour(testProperties.instancesColour)
        mockInstancesColour(testProperties.instancesTodayColour, ColourConfigurationItem.InstancesTodayColour)
        val mixedColour = testProperties.eventsMixedColour ?: testProperties.instancesColour
        mockInstancesColour(mixedColour, ColourConfigurationItem.EventsMixedColour)
        mockShowDeclinedEvents(testProperties.showDeclinedEvents)
        mockShowWeekNumber(testProperties.showWeekNumber)
        mockDefaultVisibleCalendars(testProperties.defaultVisibleCalendars)
        testProperties.systemCalendars.forEach {
            mockCalendarVisibilitySelection(it.id, testProperties.visibleCalendarIds.contains(it.id))
        }
        every { CalendarResolver.getCalendars(context) } returns testProperties.systemCalendars
        getVisibleCalendarIds(testProperties).forEach { calendarId ->
            mockCalendarColourOverride(
                colour = testProperties.calendarColourOverrides[calendarId],
                calendarId = calendarId
            )
            mockCalendarEventColourSelection(
                calendarId,
                testProperties.calendarEventColourSelections[calendarId] ?: false
            )
        }

        every { GraphicResolver.createDaysRow(context) } returns weekRv

        val expectedBackground = random.nextInt()
        every { GraphicResolver.getColourAsString(context, any()) } returns "transparentBackground"
        every { GraphicResolver.getColour(any<Colour.Hex>()) } returns expectedBackground

        val symbolsRv = mockk<RemoteViews>()
        val boldSymbolsRv = mockk<RemoteViews>()
        every {
            GraphicResolver.createInstanceSymbols(context, any(), any(), any(), any(), any())
        } returns symbolsRv
        every {
            GraphicResolver.createBoldSymbol(context, any(), any(), any(), any())
        } returns boldSymbolsRv

        val expectedTodayBorderColour = random.nextInt() or 0xFF000000.toInt()
        every {
            GraphicResolver.getColour(
                context,
                testProperties.instancesTodayColour.getInstancesColour(testProperties.widgetTheme)
            )
        } returns when {
            testProperties.hasTodayBorder -> expectedTodayBorderColour
            // alpha 0 → today's marking is invisible
            else -> 0
        }

        every { GraphicResolver.createDayLayout(context) } returns dayRv
        justRun {
            GraphicResolver.addWeekNumberToDaysRow(
                context = context,
                weekRowRemoteView = weekRv,
                weekNumberRemoteView = dayRv,
                cell = any()
            )
            GraphicResolver.addDayToDaysRow(
                context = context,
                weekRowRemoteView = weekRv,
                backgroundColour = any(),
                cells = any(),
                borderColour = any()
            )
        }
        justRun {
            ActionableView.CellDay.addListener(
                context = any(),
                remoteViews = any(),
                appWidgetId = any(),
                variant = any(),
                startOfDay = any()
            )
        }
        justRun { GraphicResolver.addToWidget(widgetRv, weekRv) }

        DaysService.draw(
            context = context,
            widgetRemoteView = widgetRv,
            appWidgetId = appWidgetId,
            variant = variant,
            firstDayOfWeek = testProperties.firstDayOfWeek,
            widgetTheme = testProperties.widgetTheme,
            transparency = testProperties.transparency,
            textSize = testProperties.textSize
        )

        verifyGetSystemLocalDate()
        verifyGetSystemZoneId(times = 2)
        verifyAllowPagination()
        if (testProperties.allowPagination) {
            verifyPage()
        }
        verifyIsReadCalendarPermitted()
        verify {
            CalendarResolver.getInstances(
                context = context,
                begin = testProperties.expectedInstancesQueryInitEpochMillis,
                end = testProperties.expectedInstancesQueryEndEpochMillis
            )
        }

        verifyShowDeclinedEvents()
        verifyDefaultVisibleCalendars()
        if (!testProperties.defaultVisibleCalendars) {
            testProperties.systemCalendars.forEach { verifyCalendarVisibilitySelection(it.id) }
        }
        if (variant == Variant.MONTH) {
            verifyFocusOnCurrentWeek()
        }
        verifyInstancesSymbolSet()
        verifyCustomRendering()
        verifyEnableColorSupport()
        verifyBoldSymbols()
        verifyInstancesColour()
        verifyInstancesColour(ColourConfigurationItem.InstancesTodayColour)
        if (testProperties.eventsMixedColour != null) {
            verifyInstancesColour(ColourConfigurationItem.EventsMixedColour)
        } else {
            verify(atLeast = 0, atMost = 1) { sharedPreferences.getString(ColourConfigurationItem.EventsMixedColour.key, null) }
        }
        if (testProperties.instancesColour is TextColour.SystemAccent) {
            verifyGetRuntimeSDK()
        }
        verifyShowWeekNumber()
        getVisibleCalendarIds(testProperties).forEach { calendarId ->
            verifyCalendarColourOverride(calendarId)
            verifyCalendarEventColourSelection(calendarId)
        }

        verify(exactly = variant.numWeeks) { GraphicResolver.createDaysRow(context) }

        if (testProperties.showWeekNumber) {
            val weekFields = WeekFields.of(testProperties.firstDayOfWeek, 1)
            for (week in 0 until variant.numWeeks) {
                val weekNumber = testProperties.expectedFirstDay.plusDays((week * 7).toLong()).get(weekFields.weekOfWeekBasedYear())
                val weekNumberCell = testProperties.widgetTheme.getCellWeekNumber()

                verify {
                    GraphicResolver.createDayLayout(context)
                    GraphicResolver.addWeekNumberToDaysRow(
                        context = context,
                        weekRowRemoteView = weekRv,
                        weekNumberRemoteView = dayRv,
                        cell = Cell(
                            text = "$weekNumber",
                            colour = weekNumberCell.textColour,
                            relativeSize = testProperties.textSize.relativeValue * 0.6f
                        )
                    )
                }
            }
        }

        val expectedDayProperties = readTestResourceCsvFile(testProperties.expectedDayPropertiesResourcePath)
            .map { DayProperties(it, systemZoneId) }
            .let {
                when (variant) {
                    Variant.MONTH -> it
                    Variant.WEEK -> it.drop(7).take(7)
                }
            }
        expectedDayProperties.forEach { expectedDayProperties ->
            val cellDay = testProperties.widgetTheme.getCellDay(expectedDayProperties.isInMonth, expectedDayProperties.dayOfWeek)
            val expectedDayBackground = cellDay.background?.let { expectedBackground }
            val expectedSymbolRowColours = testProperties.expectedDaySpanColours[expectedDayProperties.toLocalDate(systemZoneId)]
                ?.takeIf { testProperties.enableColorSupport }
            val date = expectedDayProperties.toLocalDate(systemZoneId)
            val expectedSymbolColour = if (testProperties.expectedDayColours != null) {
                testProperties.expectedDayColours[date] ?: testProperties.instancesColour.getInstancesColour(testProperties.widgetTheme)
            } else {
                expectedFixtureColour(testProperties, date)
            }
            val boldInstanceCount = (1..testProperties.instancesSymbolSet.maxInstances)
                .firstOrNull {
                    testProperties.instancesSymbolSet.get(it).toString() == expectedDayProperties.instancesSymbol
                }?.takeIf { testProperties.boldSymbols && testProperties.instancesSymbolSet.supportsBoldRendering }
            val shouldUseBoldRendering = boldInstanceCount != null
            val instancesSymbolViewExpected = when {
                expectedSymbolRowColours != null -> true
                testProperties.instancesSymbolSet == SymbolSet.NONE -> false
                testProperties.systemInstances.isEmpty() -> false
                else -> true
            }
            val expectedInstancesSymbolRemoteView = when {
                expectedSymbolRowColours != null -> symbolsRv
                shouldUseBoldRendering -> boldSymbolsRv
                !instancesSymbolViewExpected -> null
                else -> dayRv
            }
            val expectedSymbolCells = when {
                expectedSymbolRowColours != null -> null
                shouldUseBoldRendering -> null
                !instancesSymbolViewExpected -> null
                else -> Cell(
                    text = expectedDayProperties.instancesSymbol,
                    colour = expectedSymbolColour,
                    relativeSize = testProperties.textSize.relativeValue * testProperties.instancesSymbolSet.relativeSize,
                    bold = true
                )
            }

            cellDay.background?.let {
                verify {
                    GraphicResolver.getColourAsString(context, it)
                    val transparencyRange = when (expectedDayProperties.dayOfWeek) {
                        SATURDAY -> TransparencyRange.MODERATE
                        SUNDAY -> TransparencyRange.MODERATE
                        else -> TransparencyRange.LOW
                    }
                    GraphicResolver.getColour(Colour.Hex("#${testProperties.transparency.getAlphaInHex(transparencyRange)}ground"))
                }
            }

            verify {
                CalendarResolver.getCalendars(context)
                GraphicResolver.createDayLayout(context)
                if (expectedSymbolRowColours == null) {
                    if (shouldUseBoldRendering) {
                        GraphicResolver.createBoldSymbol(
                            context = context,
                            symbolSet = testProperties.instancesSymbolSet,
                            instanceCount = requireNotNull(boldInstanceCount),
                            colour = expectedSymbolColour,
                            relativeSize = testProperties.textSize.relativeValue * testProperties.instancesSymbolSet.relativeSize
                        )
                    } else {
                        GraphicResolver.createDayLayout(context)
                    }
                }
                expectedSymbolRowColours?.let { rowColours ->
                    val ringColour = requireNotNull(testProperties.eventsMixedColour)
                        .getInstancesColour(testProperties.widgetTheme)
                    GraphicResolver.createInstanceSymbols(
                        context = context,
                        symbolSet = testProperties.instancesSymbolSet,
                        colours = rowColours,
                        ringColour = ringColour,
                        relativeSize = testProperties.textSize.relativeValue * testProperties.instancesSymbolSet.relativeSize,
                        bold = shouldUseBoldRendering
                    )
                }
                GraphicResolver.addDayToDaysRow(
                    context = context,
                    weekRowRemoteView = weekRv,
                    backgroundColour = expectedDayBackground,
                    cells = listOf(
                        dayRv to Cell(
                            text = expectedDayProperties.dayOfMonth,
                            colour = cellDay.textColour,
                            relativeSize = testProperties.textSize.relativeValue,
                            bold = expectedDayProperties.isToday,
                            alignment = expectedInstancesSymbolRemoteView?.let {
                                Layout.Alignment.ALIGN_OPPOSITE
                            }
                        ),
                        expectedInstancesSymbolRemoteView to expectedSymbolCells
                    ),
                    borderColour = when {
                        expectedDayProperties.isToday && testProperties.hasTodayBorder -> expectedTodayBorderColour
                        else -> null
                    }
                )
                ActionableView.CellDay.addListener(
                    context = context,
                    remoteViews = arrayOf(dayRv, expectedInstancesSymbolRemoteView),
                    appWidgetId = appWidgetId,
                    variant = variant,
                    startOfDay = expectedDayProperties.startOfDay
                )
            }
            if (expectedDayProperties.isToday) {
                verify {
                    GraphicResolver.getColour(
                        context,
                        testProperties.instancesTodayColour.getInstancesColour(testProperties.widgetTheme)
                    )
                }
            }
        }
        verify(exactly = variant.numWeeks) { GraphicResolver.addToWidget(widgetRv, weekRv) }
        confirmVerified(widgetRv, weekRv, dayRv, symbolsRv, boldSymbolsRv)
    }

    @ParameterizedTest
    @CsvSource(
        "2022-02-24,MONDAY,2022-02-14",
        "2022-02-27,MONDAY,2022-02-14",
        "2022-02-28,MONDAY,2022-02-21",
        "2022-02-28,TUESDAY,2022-02-15",
        "2022-03-01,TUESDAY,2022-02-22",
        "2022-01-01,WEDNESDAY,2021-12-22",
        "2022-01-01,SATURDAY,2021-12-25",
        "2022-02-20,SUNDAY,2022-02-13",
        "2022-02-25,SUNDAY,2022-02-13",
        "2022-02-26,SUNDAY,2022-02-13",
        "2022-02-27,SUNDAY,2022-02-20"
    )
    fun getFocusedOnCurrentWeekInitialLocalDate_shouldReturnWidgetInitialDate(
        systemLocalDate: LocalDate,
        firstDayOfWeek: DayOfWeek,
        expectedInitialLocalDate: LocalDate
    ) {
        val result = DaysService.getFocusedOnCurrentWeekInitialLocalDate(systemLocalDate, firstDayOfWeek)

        assertThat(result).isEqualTo(expectedInitialLocalDate)
    }

    @ParameterizedTest
    @CsvSource(
        "2022-02-24,MONDAY,2022-02-21",
        "2022-02-27,MONDAY,2022-02-21",
        "2022-02-28,MONDAY,2022-02-28",
        "2022-02-28,TUESDAY,2022-02-22",
        "2022-03-01,TUESDAY,2022-03-01",
        "2022-01-01,WEDNESDAY,2021-12-29",
        "2022-01-01,SATURDAY,2022-01-01",
        "2022-02-20,SUNDAY,2022-02-20",
        "2022-02-25,SUNDAY,2022-02-20",
        "2022-02-26,SUNDAY,2022-02-20",
        "2022-02-27,SUNDAY,2022-02-27"
    )
    fun getCurrentWeekInitialLocalDate_shouldReturnWidgetInitialDate(
        systemLocalDate: LocalDate,
        firstDayOfWeek: DayOfWeek,
        expectedInitialLocalDate: LocalDate
    ) {
        val result = DaysService.getCurrentWeekInitialLocalDate(systemLocalDate, firstDayOfWeek)

        assertThat(result).isEqualTo(expectedInitialLocalDate)
    }

    @ParameterizedTest
    @CsvSource(
        "2018-01-26,MONDAY,2018-01-01",
        "2018-01-26,TUESDAY,2017-12-26",
        "2018-01-26,WEDNESDAY,2017-12-27",
        "2018-01-26,THURSDAY,2017-12-28",
        "2018-01-26,FRIDAY,2017-12-29",
        "2018-01-26,SATURDAY,2017-12-30",
        "2018-01-26,SUNDAY,2017-12-31",
        "2005-02-19,WEDNESDAY,2005-01-26",
        "2027-03-05,SUNDAY,2027-02-28",
        "2099-04-30,MONDAY,2099-03-30",
        "2000-05-01,SATURDAY,2000-04-29",
        "1998-06-02,WEDNESDAY,1998-05-27",
        "1992-07-07,TUESDAY,1992-06-30",
        "2018-08-01,FRIDAY,2018-07-27",
        "1987-09-12,FRIDAY,1987-08-28",
        "2017-10-01,THURSDAY,2017-09-28",
        "1000-11-12,SATURDAY,1000-11-01",
        "1994-12-13,THURSDAY,1994-12-01",
        "2021-02-13,MONDAY,2021-02-01",
        "2021-03-13,MONDAY,2021-03-01"
    )
    fun getNaturalMonthInitialLocalDate_shouldReturnWidgetInitialDate(
        systemLocalDate: LocalDate,
        firstDayOfWeek: DayOfWeek,
        expectedInitialLocalDate: LocalDate
    ) {
        val result = DaysService.getNaturalMonthInitialLocalDate(systemLocalDate, firstDayOfWeek)

        assertThat(result).isEqualTo(expectedInitialLocalDate)
    }

    @ParameterizedTest
    @CsvSource(
        "2018-11-26,1,1",
        "2018-11-27,0,0",
        "2018-11-28,1,1",
        "2018-11-29,1,1",
        "2018-11-30,0,0",
        "2018-12-01,0,0",
        "2018-12-02,0,0",
        "2018-12-03,1,1",
        "2018-12-04,1,1",
        "2018-12-05,0,0",
        "2018-12-06,2,2",
        "2018-12-07,1,1",
        "2018-12-08,0,0",
        "2018-12-09,0,0",
        "2018-12-10,3,3",
        "2018-12-11,1,1",
        "2018-12-12,0,0",
        "2018-12-13,0,0",
        "2018-12-14,0,0",
        "2018-12-15,0,0",
        "2018-12-16,0,0",
        "2018-12-17,0,0",
        "2018-12-18,1,0",
        "2018-12-19,0,0",
        "2018-12-20,0,0",
        "2018-12-21,0,0",
        "2018-12-22,0,0",
        "2018-12-23,0,0",
        "2018-12-24,0,0",
        "2018-12-25,0,0",
        "2018-12-26,0,0",
        "2018-12-27,1,1",
        "2018-12-28,0,0",
        "2018-12-29,0,0",
        "2018-12-30,3,2",
        "2018-12-31,0,0",
        "2019-01-01,1,1",
        "2019-01-02,2,2",
        "2019-01-03,2,2",
        "2019-01-04,2,2",
        "2019-01-05,8,7",
        "2019-01-06,2,2"
    )
    fun getNumberOfInstances_shouldReturnEventsInDayAndConsideringDeclinedEvents(
        localDate: LocalDate,
        expectedNumberOfInstancesWithDeclinedEvents: Int,
        expectedNumberOfInstancesWithoutDeclinedEvents: Int
    ) {
        val day = Day(localDate)
        val systemInstances = getSystemInstances()
        val visibleCalendarIds = getSystemCalendars().filter { it.isVisible }.map { it.id }.toSet()

        val numberOfInstancesWithDeclinedEvents = systemInstances
            .getInstancesOfDay(day, systemZoneId, true, visibleCalendarIds)
            .size
        val numberOfInstancesWithoutDeclinedEvents = systemInstances
            .getInstancesOfDay(day, systemZoneId, false, visibleCalendarIds)
            .size

        assertThat(numberOfInstancesWithDeclinedEvents).isEqualTo(expectedNumberOfInstancesWithDeclinedEvents)
        assertThat(numberOfInstancesWithoutDeclinedEvents).isEqualTo(expectedNumberOfInstancesWithoutDeclinedEvents)
    }

    private fun getSystemInstances(): Set<Instance> = (
        readTestResourceCsvFile("/system_all_day_instances.csv").map {
            AllDayInstance(
                id = random.nextInt(),
                calendarId = it[0].toInt(),
                isDeclined = it[1].toBoolean(),
                start = LocalDate.parse(it[2]),
                end = LocalDate.parse(it[3])
            )
        } + readTestResourceCsvFile("/system_timed_instances.csv").map {
            TimedInstance(
                id = random.nextInt(),
                calendarId = it[0].toInt(),
                isDeclined = it[1].toBoolean(),
                start = ZonedDateTime.parse(it[2]),
                end = ZonedDateTime.parse(it[3])
            )
        }
    ).toSet()

    private fun getSystemCalendars(): List<Calendar> =
        readTestResourceCsvFile("/system_calendars.csv").map {
            Calendar(
                id = it[0].toInt(),
                accountName = it[1],
                displayName = it[2],
                isPrimary = it[3].toBoolean(),
                isVisible = it[4].toBoolean()
            )
        }

    private fun getEventColourInstances(): Set<Instance> = setOf(
        TimedInstance(
            id = 1,
            calendarId = 1,
            isDeclined = false,
            start = ZonedDateTime.parse("2018-11-27T10:00:00+03:00"),
            end = ZonedDateTime.parse("2018-11-27T11:00:00+03:00"),
            color = 0xFFFF0000.toInt()
        ),
        TimedInstance(
            id = 2,
            calendarId = 1,
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-05T10:00:00+03:00"),
            end = ZonedDateTime.parse("2018-12-05T11:00:00+03:00"),
            color = 0xFFFF0000.toInt()
        ),
        TimedInstance(
            id = 3,
            calendarId = 2,
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-05T20:00:00+03:00"),
            end = ZonedDateTime.parse("2018-12-05T21:00:00+03:00")
        ),
        TimedInstance(
            id = 4,
            calendarId = 2,
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-06T10:00:00+03:00"),
            end = ZonedDateTime.parse("2018-12-06T11:00:00+03:00")
        ),
        TimedInstance(
            id = 5,
            calendarId = 1,
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-07T09:00:00+03:00"),
            end = ZonedDateTime.parse("2018-12-07T10:00:00+03:00"),
            color = 0xFFFF0000.toInt()
        ),
        TimedInstance(
            id = 6,
            calendarId = 2,
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-07T10:00:00+03:00"),
            end = ZonedDateTime.parse("2018-12-07T11:00:00+03:00")
        ),
        TimedInstance(
            id = 7,
            calendarId = 1,
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-07T11:00:00+03:00"),
            end = ZonedDateTime.parse("2018-12-07T12:00:00+03:00"),
            color = 0xFFFF0000.toInt()
        ),
        TimedInstance(
            id = 8,
            calendarId = 2,
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-07T12:00:00+03:00"),
            end = ZonedDateTime.parse("2018-12-07T13:00:00+03:00")
        ),
        TimedInstance(
            id = 9,
            calendarId = 1,
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-07T13:00:00+03:00"),
            end = ZonedDateTime.parse("2018-12-07T14:00:00+03:00"),
            color = 0xFFFF0000.toInt()
        ),
        TimedInstance(
            id = 10,
            calendarId = 2,
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-12T10:00:00+03:00"),
            end = ZonedDateTime.parse("2018-12-12T11:00:00+03:00")
        ),
        TimedInstance(
            id = 11,
            calendarId = 2,
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-12T12:00:00+03:00"),
            end = ZonedDateTime.parse("2018-12-12T13:00:00+03:00")
        )
    )

    private fun getEventColourCalendars(): List<Calendar> = listOf(
        Calendar(
            id = 1,
            accountName = "account",
            displayName = "Calendar 1",
            isPrimary = true,
            isVisible = true,
            color = 0xFF123456.toInt()
        ),
        Calendar(
            id = 2,
            accountName = "account",
            displayName = "Calendar 2",
            isPrimary = false,
            isVisible = true
        )
    )

    private fun getVisibleCalendarIds(testProperties: DrawDaysUseCaseTestProperties): Set<Int> = testProperties.systemCalendars
        .filter {
            when {
                testProperties.defaultVisibleCalendars -> it.isVisible
                else -> it.id in testProperties.visibleCalendarIds
            }
        }.map { it.id }
        .toSet()

    private fun expectedFixtureColour(
        testProperties: DrawDaysUseCaseTestProperties,
        date: LocalDate
    ): Colour {
        val calendarIds = getVisibleCalendarIds(testProperties)
        val dayCalendars = testProperties.systemInstances
            .filter { testProperties.showDeclinedEvents || !it.isDeclined }
            .filter { it.isInDay(date, systemZoneId) }
            .map { it.calendarId }
            .filter { it in calendarIds }
            .toSet()
        if (!testProperties.enableColorSupport && dayCalendars.isNotEmpty()) {
            return testProperties.instancesColour.getInstancesColour(testProperties.widgetTheme)
        }
        return dayCalendars.singleOrNull()?.let { deterministicColour(it) }
            ?: testProperties.instancesColour.getInstancesColour(testProperties.widgetTheme)
    }

    private fun getDaysDrawInputVariablesAndExpectedOutput() = Variant.entries.flatMap { variant ->
        listOf(
            DrawDaysUseCaseTestProperties(
                systemLocalDate = systemLocalDate,
                systemInstances = getSystemInstances(),
                systemCalendars = getSystemCalendars(),
                firstDayOfWeek = MONDAY,
                widgetTheme = Theme.DARK,
                transparency = Transparency(32),
                textSize = TextSize(32),
                focusOnCurrentWeek = false,
                instancesColour = TextColour.CustomHex("#FF00CCCC"),
                instancesTodayColour = TextColour.CustomHex("#FF123456"),
                instancesSymbolSet = SymbolSet.MINIMAL,
                showDeclinedEvents = false,
                defaultVisibleCalendars = true,
                visibleCalendarIds = setOf(1, 2, 3, 4, 5),
                showWeekNumber = false,
                expectedFirstDay = LocalDate.parse("2018-11-26"),
                expectedInstancesQueryInitEpochMillis = 1543179600000,
                expectedInstancesQueryEndEpochMillis = 1546808400000,
                expectedDayPropertiesResourcePath = "/test_case/component/day/day_properties_MONDAY_MINIMAL_default_visible_calendars.csv"
            ),
            DrawDaysUseCaseTestProperties(
                systemLocalDate = systemLocalDate,
                systemInstances = getSystemInstances(),
                systemCalendars = getSystemCalendars(),
                firstDayOfWeek = MONDAY,
                widgetTheme = Theme.DARK,
                transparency = Transparency(32),
                textSize = TextSize(32),
                focusOnCurrentWeek = false,
                instancesColour = TextColour.CustomHex("#FF00CCCC"),
                instancesSymbolSet = SymbolSet.MINIMAL,
                showDeclinedEvents = false,
                defaultVisibleCalendars = true,
                visibleCalendarIds = setOf(1, 2, 3, 4, 5),
                showWeekNumber = false,
                expectedFirstDay = LocalDate.parse("2018-11-26"),
                expectedInstancesQueryInitEpochMillis = 1543179600000,
                expectedInstancesQueryEndEpochMillis = 1546808400000,
                expectedDayPropertiesResourcePath = "/test_case/component/day/day_properties_MONDAY_MINIMAL_default_visible_calendars.csv"
            ),
            DrawDaysUseCaseTestProperties(
                systemLocalDate = systemLocalDate,
                systemInstances = getSystemInstances(),
                systemCalendars = getSystemCalendars(),
                firstDayOfWeek = MONDAY,
                widgetTheme = Theme.DARK,
                transparency = Transparency(32),
                textSize = TextSize(32),
                focusOnCurrentWeek = false,
                instancesColour = TextColour.CustomHex("#FF00CCCC"),
                instancesSymbolSet = SymbolSet.MINIMAL,
                showDeclinedEvents = false,
                defaultVisibleCalendars = false,
                visibleCalendarIds = setOf(1, 2, 5),
                showWeekNumber = false,
                expectedFirstDay = LocalDate.parse("2018-11-26"),
                expectedInstancesQueryInitEpochMillis = 1543179600000,
                expectedInstancesQueryEndEpochMillis = 1546808400000,
                expectedDayPropertiesResourcePath = "/test_case/component/day/day_properties_MONDAY_MINIMAL_custom_visible_calendars_1_2_5.csv"
            ),
            DrawDaysUseCaseTestProperties(
                systemLocalDate = systemLocalDate,
                systemInstances = getSystemInstances(),
                systemCalendars = getSystemCalendars(),
                firstDayOfWeek = SUNDAY,
                widgetTheme = Theme.LIGHT,
                transparency = Transparency(32),
                textSize = TextSize(50),
                focusOnCurrentWeek = false,
                instancesColour = TextColour.CustomHex("#FFFFFF00"),
                instancesSymbolSet = SymbolSet.BINARY,
                showDeclinedEvents = false,
                defaultVisibleCalendars = true,
                visibleCalendarIds = emptySet(),
                showWeekNumber = false,
                expectedFirstDay = LocalDate.parse("2018-11-25"),
                expectedInstancesQueryInitEpochMillis = 1543093200000,
                expectedInstancesQueryEndEpochMillis = 1546722000000,
                expectedDayPropertiesResourcePath = "/test_case/component/day/day_properties_SUNDAY_BINARY_default_visible_calendars.csv"
            ),
            DrawDaysUseCaseTestProperties(
                systemLocalDate = systemLocalDate,
                systemInstances = getSystemInstances(),
                systemCalendars = getSystemCalendars(),
                firstDayOfWeek = SUNDAY,
                widgetTheme = Theme.LIGHT,
                transparency = Transparency(32),
                textSize = TextSize(50),
                focusOnCurrentWeek = false,
                instancesColour = TextColour.CustomHex("#FFFFFF00"),
                instancesSymbolSet = SymbolSet.BINARY,
                showDeclinedEvents = false,
                defaultVisibleCalendars = false,
                visibleCalendarIds = setOf(2, 4, 5),
                showWeekNumber = false,
                expectedFirstDay = LocalDate.parse("2018-11-25"),
                expectedInstancesQueryInitEpochMillis = 1543093200000,
                expectedInstancesQueryEndEpochMillis = 1546722000000,
                expectedDayPropertiesResourcePath = "/test_case/component/day/day_properties_SUNDAY_BINARY_custom_visible_calendars_2_4_5.csv"
            ),
            DrawDaysUseCaseTestProperties(
                systemLocalDate = systemLocalDate,
                systemInstances = getEventColourInstances(),
                systemCalendars = getEventColourCalendars(),
                firstDayOfWeek = MONDAY,
                widgetTheme = Theme.DARK,
                transparency = Transparency(32),
                textSize = TextSize(32),
                focusOnCurrentWeek = false,
                instancesColour = TextColour.CustomHex("#FF00CCCC"),
                instancesSymbolSet = SymbolSet.MINIMAL,
                showDeclinedEvents = false,
                defaultVisibleCalendars = true,
                visibleCalendarIds = setOf(1, 2),
                showWeekNumber = false,
                expectedFirstDay = LocalDate.parse("2018-11-26"),
                expectedInstancesQueryInitEpochMillis = 1543179600000,
                expectedInstancesQueryEndEpochMillis = 1546808400000,
                expectedDayPropertiesResourcePath = "/test_case/component/day/day_properties_MONDAY_MINIMAL_event_colours.csv",
                calendarColourOverrides = mapOf(1 to Colour.Hex("#FF999999")),
                calendarEventColourSelections = mapOf(1 to true, 2 to false),
                eventsMixedColour = TextColour.CustomHex("#FFABCDEF"),
                customRendering = true,
                expectedDayColours = mapOf(
                    LocalDate.parse("2018-11-27") to Colour.Hex("#FFFF0000"),
                    LocalDate.parse("2018-12-06") to deterministicColour(2),
                    LocalDate.parse("2018-12-07") to Colour.Hex("#FFABCDEF"),
                    LocalDate.parse("2018-12-12") to deterministicColour(2)
                ),
                expectedDaySpanColours = mapOf(
                    LocalDate.parse("2018-12-05") to listOf(Colour.Hex("#FFFF0000"), deterministicColour(2))
                )
            ),
            DrawDaysUseCaseTestProperties(
                systemLocalDate = systemLocalDate,
                systemInstances = getEventColourInstances(),
                systemCalendars = getEventColourCalendars(),
                firstDayOfWeek = MONDAY,
                widgetTheme = Theme.DARK,
                transparency = Transparency(32),
                textSize = TextSize(32),
                focusOnCurrentWeek = false,
                instancesColour = TextColour.CustomHex("#FF00CCCC"),
                instancesSymbolSet = SymbolSet.MINIMAL,
                showDeclinedEvents = false,
                defaultVisibleCalendars = true,
                visibleCalendarIds = setOf(1, 2),
                showWeekNumber = false,
                expectedFirstDay = LocalDate.parse("2018-11-26"),
                expectedInstancesQueryInitEpochMillis = 1543179600000,
                expectedInstancesQueryEndEpochMillis = 1546808400000,
                expectedDayPropertiesResourcePath = "/test_case/component/day/day_properties_MONDAY_MINIMAL_event_colours.csv",
                calendarColourOverrides = mapOf(1 to Colour.Hex("#FF999999")),
                calendarEventColourSelections = mapOf(1 to true, 2 to false),
                customRendering = true,
                enableColorSupport = false
            ),
            DrawDaysUseCaseTestProperties(
                systemLocalDate = systemLocalDate,
                systemInstances = getEventColourInstances(),
                systemCalendars = getEventColourCalendars(),
                firstDayOfWeek = MONDAY,
                widgetTheme = Theme.DARK,
                transparency = Transparency(32),
                textSize = TextSize(32),
                focusOnCurrentWeek = false,
                instancesColour = TextColour.CustomHex("#FF00CCCC"),
                instancesTodayColour = TextColour.CustomHex("#00FF0000"),
                hasTodayBorder = false,
                instancesSymbolSet = SymbolSet.MINIMAL,
                showDeclinedEvents = false,
                defaultVisibleCalendars = true,
                visibleCalendarIds = setOf(1, 2),
                showWeekNumber = false,
                expectedFirstDay = LocalDate.parse("2018-11-26"),
                expectedInstancesQueryInitEpochMillis = 1543179600000,
                expectedInstancesQueryEndEpochMillis = 1546808400000,
                expectedDayPropertiesResourcePath = "/test_case/component/day/day_properties_MONDAY_MINIMAL_event_colours.csv",
                calendarColourOverrides = mapOf(1 to Colour.Hex("#FF999999")),
                calendarEventColourSelections = mapOf(1 to true, 2 to false),
                eventsMixedColour = TextColour.CustomHex("#FFABCDEF"),
                expectedDayColours = mapOf(
                    LocalDate.parse("2018-11-27") to Colour.Hex("#FFFF0000"),
                    LocalDate.parse("2018-12-05") to Colour.Hex("#FFABCDEF"),
                    LocalDate.parse("2018-12-06") to deterministicColour(2),
                    LocalDate.parse("2018-12-07") to Colour.Hex("#FFABCDEF"),
                    LocalDate.parse("2018-12-12") to deterministicColour(2)
                )
            ),
            DrawDaysUseCaseTestProperties(
                systemLocalDate = systemLocalDate,
                systemInstances = getSystemInstances(),
                systemCalendars = getSystemCalendars(),
                firstDayOfWeek = THURSDAY,
                widgetTheme = Theme.DARK,
                transparency = Transparency(0),
                textSize = TextSize(60),
                allowPagination = true,
                page = 0,
                focusOnCurrentWeek = true,
                instancesColour = TextColour.SystemAccent,
                instancesSymbolSet = SymbolSet.NONE,
                showDeclinedEvents = true,
                defaultVisibleCalendars = true,
                visibleCalendarIds = emptySet(),
                showWeekNumber = true,
                expectedFirstDay = LocalDate.parse("2018-11-22"),
                expectedInstancesQueryInitEpochMillis = 1542834000000,
                expectedInstancesQueryEndEpochMillis = 1546462800000,
                expectedDayPropertiesResourcePath = "/test_case/component/day/day_properties_THURSDAY_NONE_default_visible_calendars.csv"
            ),
            DrawDaysUseCaseTestProperties(
                systemLocalDate = systemLocalDate.plusYears(1),
                systemInstances = emptySet(),
                systemCalendars = emptyList(),
                firstDayOfWeek = MONDAY,
                widgetTheme = Theme.DARK,
                transparency = Transparency(0),
                textSize = TextSize(60),
                allowPagination = false,
                page = 0,
                focusOnCurrentWeek = false,
                instancesColour = TextColour.SystemAccent,
                instancesSymbolSet = SymbolSet.ROMAN,
                showDeclinedEvents = true,
                defaultVisibleCalendars = true,
                visibleCalendarIds = emptySet(),
                showWeekNumber = true,
                expectedFirstDay = LocalDate.parse("2019-11-25"),
                expectedInstancesQueryInitEpochMillis = 1574629200000,
                expectedInstancesQueryEndEpochMillis = 1578258000000,
                expectedDayPropertiesResourcePath = "/test_case/component/day/day_properties_MONDAY_ROMAN_no_instances.csv"
            ),
            DrawDaysUseCaseTestProperties(
                systemLocalDate = systemLocalDate,
                systemInstances = getSystemInstances(),
                systemCalendars = getSystemCalendars(),
                firstDayOfWeek = MONDAY,
                widgetTheme = Theme.DARK,
                transparency = Transparency(32),
                textSize = TextSize(32),
                focusOnCurrentWeek = false,
                instancesColour = TextColour.CustomHex("#FF00CCCC"),
                instancesSymbolSet = SymbolSet.MINIMAL,
                showDeclinedEvents = false,
                defaultVisibleCalendars = true,
                visibleCalendarIds = setOf(1, 2, 3, 4, 5),
                showWeekNumber = false,
                boldSymbols = true,
                expectedFirstDay = LocalDate.parse("2018-11-26"),
                expectedInstancesQueryInitEpochMillis = 1543179600000,
                expectedInstancesQueryEndEpochMillis = 1546808400000,
                expectedDayPropertiesResourcePath = "/test_case/component/day/day_properties_MONDAY_MINIMAL_default_visible_calendars.csv"
            )
        ).flatMap {
            if (it.expectedDaySpanColours.isNotEmpty()) listOf(it, it.copy(boldSymbols = true)) else listOf(it)
        }.map {
            val expectedFirstDay = when (variant) {
                Variant.MONTH -> it.expectedFirstDay
                Variant.WEEK -> it.expectedFirstDay.plusWeeks(1)
            }
            val expectedInstancesQueryInitEpochMillis = when (variant) {
                Variant.MONTH -> it.expectedInstancesQueryInitEpochMillis
                Variant.WEEK -> it.expectedInstancesQueryInitEpochMillis + MILLISECONDS_IN_A_WEEK
            }
            val expectedInstancesQueryEndEpochMillis = when (variant) {
                Variant.MONTH -> it.expectedInstancesQueryEndEpochMillis
                Variant.WEEK -> expectedInstancesQueryInitEpochMillis + MILLISECONDS_IN_A_WEEK
            }
            of(
                variant,
                it.copy(
                    expectedFirstDay = expectedFirstDay,
                    expectedInstancesQueryInitEpochMillis = expectedInstancesQueryInitEpochMillis,
                    expectedInstancesQueryEndEpochMillis = expectedInstancesQueryEndEpochMillis
                )
            )
        }
    }

    internal data class DrawDaysUseCaseTestProperties(
        val systemLocalDate: LocalDate,
        val systemInstances: Set<Instance>,
        val systemCalendars: List<Calendar>,
        val firstDayOfWeek: DayOfWeek,
        val widgetTheme: Theme,
        val transparency: Transparency,
        val textSize: TextSize,
        val allowPagination: Boolean = false,
        val page: Int = 0,
        val focusOnCurrentWeek: Boolean,
        val instancesColour: TextColour,
        val instancesTodayColour: TextColour = TextColour.InstancesTodayDefault,
        val hasTodayBorder: Boolean = true,
        val eventsMixedColour: TextColour? = null,
        val customRendering: Boolean = false,
        val enableColorSupport: Boolean = true,
        val boldSymbols: Boolean = false,
        val instancesSymbolSet: SymbolSet,
        val showDeclinedEvents: Boolean,
        val defaultVisibleCalendars: Boolean,
        val visibleCalendarIds: Set<Int>,
        val showWeekNumber: Boolean,
        val calendarColourOverrides: Map<Int, Colour.Hex> = emptyMap(),
        val calendarEventColourSelections: Map<Int, Boolean> = emptyMap(),
        val expectedDayColours: Map<LocalDate, Colour>? = null,
        val expectedDaySpanColours: Map<LocalDate, List<Colour.Hex>> = emptyMap(),
        val expectedFirstDay: LocalDate,
        val expectedInstancesQueryInitEpochMillis: Long,
        val expectedInstancesQueryEndEpochMillis: Long,
        val expectedDayPropertiesResourcePath: String
    )

    internal data class DayProperties(
        val dayOfMonth: String,
        val instancesSymbol: String,
        val dayOfWeek: DayOfWeek,
        val startOfDay: Instant,
        val isInMonth: Boolean,
        val isToday: Boolean,
        val alignment: Layout.Alignment?
    ) {
        constructor(csvEntry: Array<String>, systemZoneId: ZoneId) : this(
            dayOfMonth = csvEntry[0],
            instancesSymbol = csvEntry[1],
            dayOfWeek = DayOfWeek.valueOf(csvEntry[2]),
            startOfDay = ofEpochSecond(csvEntry[3].toLong()),
            isInMonth = csvEntry[4].toBoolean(),
            isToday = csvEntry[5].toBoolean(),
            alignment = csvEntry[6].takeIf { it.isNotBlank() }?.let { Layout.Alignment.valueOf(it) }
        )

        fun toLocalDate(systemZoneId: ZoneId) = startOfDay.atZone(systemZoneId).toLocalDate()
    }
}