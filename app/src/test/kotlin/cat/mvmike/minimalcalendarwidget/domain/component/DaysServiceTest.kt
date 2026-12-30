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
import cat.mvmike.minimalcalendarwidget.domain.component.DaysService.filterVisibleInstances
import cat.mvmike.minimalcalendarwidget.domain.component.DaysService.getInstancesForDay
import cat.mvmike.minimalcalendarwidget.domain.component.DaysService.largeDotColours
import cat.mvmike.minimalcalendarwidget.domain.component.DaysService.sharedDisplayColour
import cat.mvmike.minimalcalendarwidget.domain.configuration.ColourConfigurationItem
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TextColour
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TextSize
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Theme
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Transparency
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TransparencyRange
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
import org.junit.jupiter.api.Test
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
import java.time.ZonedDateTime
import java.time.temporal.WeekFields
import java.util.Locale

private const val MILLISECONDS_IN_A_DAY = 86400000L // 1000*3600*24 === 1D
private const val MILLISECONDS_IN_A_WEEK = 604800000L // 1000*3600*24*7 === 1W

internal class DaysServiceTest : BaseTest() {

    private val widgetRv = mockk<RemoteViews>()

    private val weekRv = mockk<RemoteViews>()

    private val dayRv = mockk<RemoteViews>()
    private val largeDotsRv = mockk<RemoteViews>()

    @ParameterizedTest
    @MethodSource("getDaysDrawInputVariablesAndExpectedOutput")
    fun draw_shouldReturnSafeDateSpanOfSystemTimeZoneInstances(
        variant: Variant,
        testProperties: DrawDaysUseCaseTestProperties
    ) {
        val instancesSymbolRemoteView = when (testProperties.shouldIncludeInstancesSymbolRemoteView) {
            true -> dayRv
            else -> null
        }

        mockkObject(ActionableView.CellDay)
        mockGetSystemZoneId()
        mockAllowPagination(testProperties.allowPagination)
        if (testProperties.allowPagination) {
            mockPage(testProperties.page)
        }
        mockIsReadCalendarPermitted(testProperties.isReadCalendarPermitted)

        every {
            CalendarResolver.getInstances(
                context = context,
                begin = testProperties.expectedInstancesQueryInitEpochMillis - MILLISECONDS_IN_A_DAY,
                end = testProperties.expectedInstancesQueryEndEpochMillis + MILLISECONDS_IN_A_DAY
            )
        } returns testProperties.systemInstances
        if (variant == Variant.MONTH) {
            mockFocusOnCurrentWeek(testProperties.focusOnCurrentWeek)
        }
        mockInstancesSymbolSet(testProperties.instancesSymbolSet)
        if (testProperties.instancesColour is TextColour.SystemAccent) {
            mockGetRuntimeSDK(31)
        }
        mockInstancesColour(testProperties.instancesColour)
        mockInstancesColour(testProperties.instancesTodayColour, ColourConfigurationItem.InstancesTodayColour)
        mockUseEventColours(testProperties.useEventColours)
        mockShowDeclinedEvents(testProperties.showDeclinedEvents)
        mockShowWeekNumber(testProperties.showWeekNumber)
        if (testProperties.showWeekNumber) {
            mockGetSystemLocale(testProperties.systemLocale)
        }
        mockUnderlineToday(testProperties.underlineToday)
        mockOutlineToday(testProperties.outlineToday)
        mockDefaultVisibleCalendars(testProperties.defaultVisibleCalendars)
        testProperties.systemCalendars.forEach {
            mockCalendarVisibilitySelection(it.id, testProperties.visibleCalendarIds.contains(it.id))
        }
        every { CalendarResolver.getCalendars(context) } returns testProperties.systemCalendars

        every { GraphicResolver.createDaysRow(context) } returns weekRv

        val expectedBackground = random.nextInt()
        every { GraphicResolver.getColourAsString(context, any()) } returns "transparentBackground"
        every { GraphicResolver.getColour(any<Colour.Hex>()) } returns expectedBackground

        every { GraphicResolver.createDayLayout(context) } returns dayRv
        if (testProperties.instancesSymbolSet == SymbolSet.LARGE_DOTS) {
            every { GraphicResolver.createLargeDots(context, any(), any(), any()) } returns largeDotsRv
        }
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
                outlineLayout = any(),
                outlineAlpha = any(),
                cells = any()
            )
        }
        justRun {
            ActionableView.CellDay.addListener(
                context = context,
                remoteViews = any(),
                appWidgetId = appWidgetId,
                variant = variant,
                startOfDay = any()
            )
        }
        justRun { GraphicResolver.addToWidget(widgetRv, weekRv) }

        DaysService.draw(
            context = context,
            widgetRemoteView = widgetRv,
            appWidgetId = appWidgetId,
            variant = variant,
            systemLocalDate = testProperties.systemLocalDate,
            firstDayOfWeek = testProperties.firstDayOfWeek,
            widgetTheme = testProperties.widgetTheme,
            transparency = testProperties.transparency,
            textSize = testProperties.textSize
        )

        val queriesInstances = testProperties.instancesSymbolSet != SymbolSet.NONE && testProperties.isReadCalendarPermitted
        verifyGetSystemZoneId(times = if (queriesInstances) 2 else 1)
        verifyAllowPagination()
        if (testProperties.allowPagination) {
            verifyPage()
        }
        if (testProperties.instancesSymbolSet != SymbolSet.NONE) {
            verifyIsReadCalendarPermitted()
            if (testProperties.isReadCalendarPermitted) {
                verify {
                    CalendarResolver.getInstances(
                        context = context,
                        begin = testProperties.expectedInstancesQueryInitEpochMillis - MILLISECONDS_IN_A_DAY,
                        end = testProperties.expectedInstancesQueryEndEpochMillis + MILLISECONDS_IN_A_DAY
                    )
                }
            }
        }

        verifyShowDeclinedEvents()
        if (queriesInstances && testProperties.systemInstances.isNotEmpty()) {
            verifyDefaultVisibleCalendars()
            verify { CalendarResolver.getCalendars(context) }
            if (!testProperties.defaultVisibleCalendars) {
                testProperties.systemCalendars.forEach { verifyCalendarVisibilitySelection(it.id) }
            }
        }
        if (variant == Variant.MONTH) {
            verifyFocusOnCurrentWeek()
        }
        verifyInstancesSymbolSet()
        verifyInstancesColour()
        verifyInstancesColour(ColourConfigurationItem.InstancesTodayColour)
        verifyUseEventColours()
        if (testProperties.instancesColour is TextColour.SystemAccent) {
            verifyGetRuntimeSDK()
        }
        verifyShowWeekNumber()
        if (testProperties.showWeekNumber) {
            verifyGetSystemLocale()
        }
        verifyUnderlineToday()
        verifyOutlineToday()

        verify(exactly = variant.numWeeks) { GraphicResolver.createDaysRow(context) }

        if (testProperties.showWeekNumber) {
            val weekFields = WeekFields.of(
                testProperties.firstDayOfWeek,
                WeekFields.of(testProperties.systemLocale).minimalDaysInFirstWeek
            )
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
            .map { DayProperties(it) }
            .let {
                when (variant) {
                    Variant.MONTH -> it
                    Variant.WEEK -> it.drop(7).take(7)
                }
            }
        expectedDayProperties.forEach { expectedDayProperties ->
            val cellDay = testProperties.widgetTheme.getCellDay(expectedDayProperties.isInMonth, expectedDayProperties.dayOfWeek)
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

            val isToday = expectedDayProperties.isToday && (!testProperties.allowPagination || testProperties.page == 0)
            val isOutlined = isToday && testProperties.outlineToday
            val dotCount = "·∶∴∷".indexOf(expectedDayProperties.instancesSymbol) + 1
            val usesLargeDots = testProperties.instancesSymbolSet == SymbolSet.LARGE_DOTS && dotCount > 0
            val symbolRemoteView = if (usesLargeDots) largeDotsRv else instancesSymbolRemoteView
            val symbolSize = testProperties.textSize.relativeValue * testProperties.instancesSymbolSet.relativeSize
            if (usesLargeDots) {
                val singleColour = when {
                    isToday -> testProperties.instancesTodayColour.getInstancesColour(testProperties.widgetTheme)
                    !testProperties.useEventColours -> testProperties.instancesColour.getInstancesColour(testProperties.widgetTheme)
                    else -> expectedDayProperties.eventSymbolColour
                }
                verify {
                    GraphicResolver.createLargeDots(
                        context = context,
                        relativeSize = symbolSize,
                        symbol = expectedDayProperties.instancesSymbol,
                        colours = match { colours ->
                            colours.size == dotCount &&
                                (singleColour == null || colours.all { it == singleColour }) &&
                                (
                                    !testProperties.useEventColours || expectedDayProperties.dotColours.isEmpty() ||
                                        colours.toSet() == expectedDayProperties.dotColours
                                )
                        }
                    )
                }
            }
            verify {
                GraphicResolver.createDayLayout(context)
                GraphicResolver.addDayToDaysRow(
                    context = context,
                    weekRowRemoteView = weekRv,
                    backgroundColour = cellDay.background?.let { expectedBackground },
                    outlineLayout = testProperties.widgetTheme.dayOutlineLayout.takeIf { isOutlined },
                    outlineAlpha = testProperties.transparency.getAlpha(TransparencyRange.COMPLETE).takeIf { isOutlined },
                    cells = listOf(
                        dayRv to Cell(
                            text = expectedDayProperties.dayOfMonth,
                            colour = cellDay.textColour,
                            relativeSize = testProperties.textSize.relativeValue,
                            bold = isToday,
                            highlightDrawable = expectedDayProperties.highlightDrawable.takeIf { isToday && testProperties.underlineToday },
                            alignment = expectedDayProperties.alignment
                        ),
                        symbolRemoteView to Cell(
                            text = expectedDayProperties.instancesSymbol.toString(),
                            colour = when {
                                isToday -> testProperties.instancesTodayColour.getInstancesColour(testProperties.widgetTheme)
                                testProperties.useEventColours && expectedDayProperties.eventSymbolColour != null ->
                                    expectedDayProperties.eventSymbolColour
                                else -> testProperties.instancesColour.getInstancesColour(testProperties.widgetTheme)
                            },
                            relativeSize = symbolSize,
                            bold = true
                        ).takeUnless { usesLargeDots }
                    )
                )
                ActionableView.CellDay.addListener(
                    context = context,
                    remoteViews = arrayOf(dayRv, symbolRemoteView),
                    appWidgetId = appWidgetId,
                    variant = variant,
                    startOfDay = expectedDayProperties.startOfDay
                )
            }
        }
        verify(exactly = variant.numWeeks) { GraphicResolver.addToWidget(widgetRv, weekRv) }
        confirmVerified(widgetRv, weekRv, dayRv, largeDotsRv)
    }

    @ParameterizedTest
    @CsvSource(
        "2025-12-29,MONDAY,en,GB,1",
        "2026-01-01,MONDAY,en,GB,1",
        "2026-12-28,MONDAY,en,GB,53",
        "2026-12-31,MONDAY,en,GB,53",
        "2027-01-01,MONDAY,en,GB,53",
        "2027-01-03,MONDAY,en,GB,53",
        "2027-01-04,MONDAY,en,GB,1",
        "2022-12-26,MONDAY,es,ES,52",
        "2023-01-01,MONDAY,es,ES,52",
        "2023-01-02,MONDAY,es,ES,1",
        "2026-12-28,MONDAY,de,DE,53",
        "2027-01-01,MONDAY,ca,ES,53",
        "2027-01-01,MONDAY,fr,FR,53",
        "2026-12-27,SUNDAY,pt,PT,52",
        "2027-01-03,SUNDAY,pt,PT,1",
        "2026-12-27,SUNDAY,es,ES,52",
        "2027-01-03,SUNDAY,es,ES,1",
        "2026-12-20,SUNDAY,en,US,52",
        "2026-12-27,SUNDAY,en,US,1",
        "2027-01-01,SUNDAY,en,US,1",
        "2026-12-27,SUNDAY,en,CA,1",
        "2026-12-27,SUNDAY,ja,JP,1",
        "2026-12-28,MONDAY,ru,RU,53",
        "2027-01-01,MONDAY,ru,RU,53",
        "2026-12-28,MONDAY,zh,CN,1",
        "2027-01-01,MONDAY,zh,CN,1"
    )
    fun getWeekFields_shouldFollowRegionalWeekNumberingRules(
        localDate: LocalDate,
        firstDayOfWeek: DayOfWeek,
        language: String,
        country: String,
        expectedWeekNumber: Int
    ) {
        val weekFields = DaysService.getWeekFields(firstDayOfWeek, Locale.of(language, country))

        assertThat(localDate.get(weekFields.weekOfWeekBasedYear())).isEqualTo(expectedWeekNumber)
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
    fun getInstancesForDay_shouldReturnEventsInDayAndConsideringDeclinedEvents(
        localDate: LocalDate,
        expectedNumberOfInstancesWithDeclinedEvents: Int,
        expectedNumberOfInstancesWithoutDeclinedEvents: Int
    ) {
        val day = Day(localDate)
        val systemInstances = getSystemInstances()
        val visibleCalendarIds = getSystemCalendars().filter { it.isVisible }.map { it.id }.toSet()

        val numberOfInstancesWithDeclinedEvents = systemInstances
            .filterVisibleInstances(visibleCalendarIds, true)
            .getInstancesForDay(day, systemZoneId)
            .size
        val numberOfInstancesWithoutDeclinedEvents = systemInstances
            .filterVisibleInstances(visibleCalendarIds, false)
            .getInstancesForDay(day, systemZoneId)
            .size

        assertThat(numberOfInstancesWithDeclinedEvents).isEqualTo(expectedNumberOfInstancesWithDeclinedEvents)
        assertThat(numberOfInstancesWithoutDeclinedEvents).isEqualTo(expectedNumberOfInstancesWithoutDeclinedEvents)
    }

    @ParameterizedTest
    @MethodSource("getDisplayColourCases")
    fun sharedDisplayColour_shouldRequireAllEventsToShareAColour(colours: List<Int?>, expected: Int?) {
        val instances = colours.mapIndexed { index, colour ->
            AllDayInstance(index, 1, false, systemLocalDate, systemLocalDate, colour?.let(Colour::Argb))
        }

        assertThat(instances.sharedDisplayColour()).isEqualTo(expected?.let(Colour::Argb))
    }

    private fun getDisplayColourCases() = listOf(
        of(emptyList<Int?>(), null),
        of(listOf(null), null),
        of(listOf(-23296), -23296),
        of(listOf(-23296, -23296), -23296),
        of(listOf(-23296, -16711936), null),
        of(listOf(-23296, null), null),
        of(listOf(null, -23296), null),
        of(listOf(null, null), null)
    )

    @Test
    fun largeDotColours_shouldKeepIndividualColoursAndUseFallbackForMissingColours() {
        val blue = Colour.Argb(0xFF327AF0.toInt())
        val green = Colour.Argb(0xFF008755.toInt())
        val widgetColour = Colour.Hex("#FF123456")
        val events = listOf(
            AllDayInstance(3, 1, false, systemLocalDate, systemLocalDate, green),
            AllDayInstance(2, 1, false, systemLocalDate, systemLocalDate),
            AllDayInstance(1, 1, false, systemLocalDate, systemLocalDate, blue)
        )

        assertThat(events.largeDotColours(widgetColour, individualColours = true)).containsExactly(blue, widgetColour, green)
        assertThat(events.largeDotColours(widgetColour, individualColours = false)).containsExactly(widgetColour, widgetColour, widgetColour)
    }

    private fun getSystemInstances(): Set<Instance> = (
        readTestResourceCsvFile("/system_all_day_instances.csv").map {
            AllDayInstance(
                id = random.nextInt(),
                calendarId = it[0].toInt(),
                isDeclined = it[1].toBoolean(),
                start = LocalDate.parse(it[2]),
                end = LocalDate.parse(it[3]),
                displayColour = it[4].toIntOrNull()?.let(Colour::Argb)
            )
        } + readTestResourceCsvFile("/system_timed_instances.csv").map {
            TimedInstance(
                id = random.nextInt(),
                calendarId = it[0].toInt(),
                isDeclined = it[1].toBoolean(),
                start = ZonedDateTime.parse(it[2]),
                end = ZonedDateTime.parse(it[3]),
                displayColour = it[4].toIntOrNull()?.let(Colour::Argb)
            )
        }
    ).toSet()

    private fun getSystemCalendars(): List<Calendar> =
        readTestResourceCsvFile("/system_calendars.csv").map {
            Calendar(
                id = it[0].toInt(),
                accountName = it[1],
                displayName = it[2],
                isVisible = it[3].toBoolean()
            )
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
                shouldIncludeInstancesSymbolRemoteView = true,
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
                outlineToday = true,
                defaultVisibleCalendars = true,
                visibleCalendarIds = setOf(1, 2, 3, 4, 5),
                shouldIncludeInstancesSymbolRemoteView = true,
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
                underlineToday = false,
                defaultVisibleCalendars = false,
                visibleCalendarIds = setOf(1, 2, 5),
                shouldIncludeInstancesSymbolRemoteView = true,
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
                shouldIncludeInstancesSymbolRemoteView = true,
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
                underlineToday = false,
                outlineToday = true,
                defaultVisibleCalendars = false,
                visibleCalendarIds = setOf(2, 4, 5),
                shouldIncludeInstancesSymbolRemoteView = true,
                showWeekNumber = false,
                expectedFirstDay = LocalDate.parse("2018-11-25"),
                expectedInstancesQueryInitEpochMillis = 1543093200000,
                expectedInstancesQueryEndEpochMillis = 1546722000000,
                expectedDayPropertiesResourcePath = "/test_case/component/day/day_properties_SUNDAY_BINARY_custom_visible_calendars_2_4_5.csv"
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
                shouldIncludeInstancesSymbolRemoteView = false,
                showWeekNumber = true,
                systemLocale = Locale.US,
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
                shouldIncludeInstancesSymbolRemoteView = false,
                showWeekNumber = true,
                systemLocale = Locale.UK,
                expectedFirstDay = LocalDate.parse("2019-11-25"),
                expectedInstancesQueryInitEpochMillis = 1574629200000,
                expectedInstancesQueryEndEpochMillis = 1578258000000,
                expectedDayPropertiesResourcePath = "/test_case/component/day/day_properties_MONDAY_ROMAN_no_instances.csv"
            )
        ).let { cases ->
            cases +
                cases.first().copy(useEventColours = true) +
                cases.first().copy(instancesSymbolSet = SymbolSet.LARGE_DOTS) +
                cases.first().copy(instancesSymbolSet = SymbolSet.LARGE_DOTS, useEventColours = true) +
                cases.first().copy(
                    showDeclinedEvents = true,
                    expectedDayPropertiesResourcePath =
                        "/test_case/component/day/day_properties_MONDAY_MINIMAL_default_visible_calendars_with_declined.csv"
                ) +
                cases.last().copy(
                    systemInstances = getSystemInstances(),
                    systemCalendars = getSystemCalendars(),
                    defaultVisibleCalendars = false,
                    visibleCalendarIds = emptySet()
                ) +
                cases.last().copy(
                    isReadCalendarPermitted = false
                ) +
                cases.last().copy(
                    systemLocalDate = cases.last().systemLocalDate.minus(1, variant.paginationTemporalUnit),
                    allowPagination = true,
                    page = 1
                ) +
                cases.last().copy(
                    systemLocalDate = cases.last().systemLocalDate.plus(2, variant.paginationTemporalUnit),
                    allowPagination = true,
                    page = -2
                ) +
                cases[5].copy(
                    systemLocalDate = cases[5].systemLocalDate.minus(1, variant.paginationTemporalUnit),
                    allowPagination = true,
                    page = 1
                )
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
        val isReadCalendarPermitted: Boolean = true,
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
        val useEventColours: Boolean = false,
        val instancesSymbolSet: SymbolSet,
        val showDeclinedEvents: Boolean,
        val underlineToday: Boolean = true,
        val outlineToday: Boolean = false,
        val defaultVisibleCalendars: Boolean,
        val visibleCalendarIds: Set<Int>,
        val shouldIncludeInstancesSymbolRemoteView: Boolean,
        val showWeekNumber: Boolean,
        val systemLocale: Locale = Locale.UK,
        val expectedFirstDay: LocalDate,
        val expectedInstancesQueryInitEpochMillis: Long,
        val expectedInstancesQueryEndEpochMillis: Long,
        val expectedDayPropertiesResourcePath: String
    )

    internal data class DayProperties(
        val dayOfMonth: String,
        val instancesSymbol: Char,
        val dayOfWeek: DayOfWeek,
        val startOfDay: Instant,
        val isInMonth: Boolean,
        val isToday: Boolean,
        val highlightDrawable: Int?,
        val alignment: Layout.Alignment?,
        val eventSymbolColour: Colour.Argb?,
        val dotColours: Set<Colour.Argb>
    ) {
        constructor(csvEntry: Array<String>) : this(
            dayOfMonth = csvEntry[0],
            instancesSymbol = csvEntry[1].single(),
            dayOfWeek = DayOfWeek.valueOf(csvEntry[2]),
            startOfDay = ofEpochSecond(csvEntry[3].toLong()),
            isInMonth = csvEntry[4].toBoolean(),
            isToday = csvEntry[5].toBoolean(),
            highlightDrawable = csvEntry[6].takeIf { it.isNotBlank() }?.toInt(),
            alignment = csvEntry[7].takeIf { it.isNotBlank() }?.let { Layout.Alignment.valueOf(it) },
            eventSymbolColour = csvEntry.getOrNull(8)?.toIntOrNull()?.let(Colour::Argb),
            dotColours = csvEntry
                .getOrNull(9)
                .orEmpty()
                .split('|')
                .mapNotNull { it.toIntOrNull()?.let(Colour::Argb) }
                .toSet()
        )
    }
}