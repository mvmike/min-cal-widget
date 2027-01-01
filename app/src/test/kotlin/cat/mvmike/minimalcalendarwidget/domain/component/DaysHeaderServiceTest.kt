// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain.component

import android.widget.RemoteViews
import cat.mvmike.minimalcalendarwidget.BaseTest
import cat.mvmike.minimalcalendarwidget.R
import cat.mvmike.minimalcalendarwidget.domain.Cell
import cat.mvmike.minimalcalendarwidget.domain.Variant
import cat.mvmike.minimalcalendarwidget.domain.component.DaysHeaderService.getRotatedDaysOfWeek
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TextSize
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Theme
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Theme.DARK
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Theme.LIGHT
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Transparency
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TransparencyRange
import cat.mvmike.minimalcalendarwidget.domain.intent.ActionableView
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.GraphicResolver
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.GridTextSpace
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.verify
import io.mockk.verifyOrder
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.of
import org.junit.jupiter.params.provider.MethodSource
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY

internal class DaysHeaderServiceTest : BaseTest() {

    private val widgetRv = mockk<RemoteViews>()

    private val daysHeaderRowRv = mockk<RemoteViews>()

    @ParameterizedTest
    @MethodSource("getFirstDayOfWeekAndThemeAndTextSizeWithExpectedOutput")
    fun draw_shouldAddViewBasedOnCurrentConfigAndTextSize(
        variant: Variant,
        firstDayOfWeek: DayOfWeek,
        widgetTheme: Theme,
        transparency: Transparency,
        textSize: TextSize,
        showWeekNumber: Boolean,
        expectedDayHeaders: List<String>
    ) {
        mockkObject(ActionableView.RowHeader)
        mockShowWeekNumber(showWeekNumber)
        every { GraphicResolver.createDaysHeaderRow(context) } returns daysHeaderRowRv
        val rotatedWeekDays = getRotatedDaysOfWeek(firstDayOfWeek)
        rotatedWeekDays.forEach {
            mockTransparency(widgetTheme.getCellHeader(it).background, transparency, TransparencyRange.MODERATE)
            val resourceAndTranslation = it.getExpectedResourceIdAndTranslation()
            every { context.getString(resourceAndTranslation.first) } returns resourceAndTranslation.second
        }
        justRun { GraphicResolver.addWeekNumberToDaysHeaderRow(context, daysHeaderRowRv, any()) }
        justRun { GraphicResolver.addDayToDaysHeaderRow(context, daysHeaderRowRv, any(), any()) }
        justRun { GraphicResolver.addToWidget(widgetRv, daysHeaderRowRv) }
        justRun { ActionableView.RowHeader.addListener(context, daysHeaderRowRv, appWidgetId, variant) }
        val textSpace = GridTextSpace(widthDp = 200, heightDp = 100).takeIf { showWeekNumber }
        val sharedSize = if (textSpace == null) {
            textSize.relativeValue
        } else {
            val fittedSize = textSize.relativeValue / 2
            every {
                GraphicResolver.fitGridText(
                    context,
                    textSpace,
                    variant,
                    showWeekNumber,
                    match { it.toList() == expectedDayHeaders },
                    textSize.relativeValue
                )
            } returns fittedSize
            fittedSize
        }

        DaysHeaderService.draw(context, widgetRv, appWidgetId, variant, firstDayOfWeek, widgetTheme, transparency, textSize, textSpace)

        verifyShowWeekNumber()
        if (textSpace != null) {
            verify(exactly = 1) {
                GraphicResolver.fitGridText(context, textSpace, variant, showWeekNumber, match { it.toList() == expectedDayHeaders }, textSize.relativeValue)
            }
        }
        verify(exactly = 1) { GraphicResolver.createDaysHeaderRow(context) }
        rotatedWeekDays.forEach {
            verify { context.getString(it.getExpectedResourceIdAndTranslation().first) }
            verifyTransparency(widgetTheme.getCellHeader(it).background, transparency, TransparencyRange.MODERATE)
        }
        verifyOrder {
            if (showWeekNumber) {
                GraphicResolver.addWeekNumberToDaysHeaderRow(
                    context = context,
                    daysHeaderRowRemoteView = daysHeaderRowRv,
                    cell = Cell(
                        text = " ",
                        colour = widgetTheme.getCellHeader(MONDAY).textColour,
                        relativeSize = textSize.relativeValue
                    )
                )
            }
            rotatedWeekDays.zip(expectedDayHeaders).forEach {
                GraphicResolver.addDayToDaysHeaderRow(
                    context = context,
                    daysHeaderRowRemoteView = daysHeaderRowRv,
                    dayHeaderBackgroundColour = widgetTheme.getCellHeader(it.first).background?.value,
                    cell = Cell(
                        text = it.second,
                        colour = widgetTheme.getCellHeader(it.first).textColour,
                        relativeSize = sharedSize
                    )
                )
            }
        }
        verify(exactly = 1) { ActionableView.RowHeader.addListener(context, daysHeaderRowRv, appWidgetId, variant) }
        verify(exactly = 1) { GraphicResolver.addToWidget(widgetRv, daysHeaderRowRv) }
        confirmVerified(widgetRv, daysHeaderRowRv)
    }

    @ParameterizedTest
    @MethodSource("getFirstDayOfWeekAndExpectedRotatedDaysOfWeek")
    fun getRotatedDaysOfWeek_shouldReturnDaysOfWeekBasedOnFirstDayOfWeek(
        firstDayOfWeek: DayOfWeek,
        expectedRotatedDayOfWeek: List<DayOfWeek>
    ) {
        assertThat(getRotatedDaysOfWeek(firstDayOfWeek)).isEqualTo(expectedRotatedDayOfWeek)
    }

    private fun getFirstDayOfWeekAndThemeAndTextSizeWithExpectedOutput() = Variant.entries.flatMap { variant ->
        listOf(
            of(variant, MONDAY, DARK, Transparency(10), TextSize(40), false, listOf("MON", "DOO", "WED", "THU", "FRI", "SAT", "SUN")),
            of(variant, TUESDAY, DARK, Transparency(20), TextSize(40), true, listOf("DOO", "WED", "THU", "FRI", "SAT", "SUN", "MON")),
            of(variant, WEDNESDAY, DARK, Transparency(20), TextSize(40), false, listOf("WED", "THU", "FRI", "SAT", "SUN", "MON", "DOO")),
            of(variant, THURSDAY, DARK, Transparency(30), TextSize(40), true, listOf("THU", "FRI", "SAT", "SUN", "MON", "DOO", "WED")),
            of(variant, FRIDAY, DARK, Transparency(90), TextSize(40), false, listOf("FRI", "SAT", "SUN", "MON", "DOO", "WED", "THU")),
            of(variant, SATURDAY, DARK, Transparency(15), TextSize(40), true, listOf("SAT", "SUN", "MON", "DOO", "WED", "THU", "FRI")),
            of(variant, SUNDAY, DARK, Transparency(20), TextSize(40), false, listOf("SUN", "MON", "DOO", "WED", "THU", "FRI", "SAT")),
            of(variant, MONDAY, DARK, Transparency(0), TextSize(15), true, listOf("M", "D", "W", "T", "F", "S", "S")),
            of(variant, TUESDAY, DARK, Transparency(55), TextSize(15), false, listOf("D", "W", "T", "F", "S", "S", "M")),
            of(variant, WEDNESDAY, DARK, Transparency(15), TextSize(15), true, listOf("W", "T", "F", "S", "S", "M", "D")),
            of(variant, THURSDAY, DARK, Transparency(20), TextSize(15), false, listOf("T", "F", "S", "S", "M", "D", "W")),
            of(variant, FRIDAY, DARK, Transparency(20), TextSize(15), true, listOf("F", "S", "S", "M", "D", "W", "T")),
            of(variant, SATURDAY, DARK, Transparency(20), TextSize(15), false, listOf("S", "S", "M", "D", "W", "T", "F")),
            of(variant, SUNDAY, DARK, Transparency(20), TextSize(15), true, listOf("S", "M", "D", "W", "T", "F", "S")),
            of(variant, MONDAY, LIGHT, Transparency(80), TextSize(40), true, listOf("MON", "DOO", "WED", "THU", "FRI", "SAT", "SUN")),
            of(variant, TUESDAY, LIGHT, Transparency(5), TextSize(40), false, listOf("DOO", "WED", "THU", "FRI", "SAT", "SUN", "MON")),
            of(variant, WEDNESDAY, LIGHT, Transparency(20), TextSize(40), true, listOf("WED", "THU", "FRI", "SAT", "SUN", "MON", "DOO")),
            of(variant, THURSDAY, LIGHT, Transparency(20), TextSize(40), false, listOf("THU", "FRI", "SAT", "SUN", "MON", "DOO", "WED")),
            of(variant, FRIDAY, LIGHT, Transparency(20), TextSize(40), true, listOf("FRI", "SAT", "SUN", "MON", "DOO", "WED", "THU")),
            of(variant, SATURDAY, LIGHT, Transparency(20), TextSize(40), false, listOf("SAT", "SUN", "MON", "DOO", "WED", "THU", "FRI")),
            of(variant, SUNDAY, LIGHT, Transparency(20), TextSize(40), true, listOf("SUN", "MON", "DOO", "WED", "THU", "FRI", "SAT")),
            of(variant, MONDAY, LIGHT, Transparency(20), TextSize(15), false, listOf("M", "D", "W", "T", "F", "S", "S")),
            of(variant, TUESDAY, LIGHT, Transparency(20), TextSize(15), true, listOf("D", "W", "T", "F", "S", "S", "M")),
            of(variant, WEDNESDAY, LIGHT, Transparency(15), TextSize(15), false, listOf("W", "T", "F", "S", "S", "M", "D")),
            of(variant, THURSDAY, LIGHT, Transparency(100), TextSize(15), true, listOf("T", "F", "S", "S", "M", "D", "W")),
            of(variant, FRIDAY, LIGHT, Transparency(0), TextSize(15), false, listOf("F", "S", "S", "M", "D", "W", "T")),
            of(variant, SATURDAY, LIGHT, Transparency(20), TextSize(15), true, listOf("S", "S", "M", "D", "W", "T", "F")),
            of(variant, SUNDAY, LIGHT, Transparency(20), TextSize(15), false, listOf("S", "M", "D", "W", "T", "F", "S"))
        )
    }

    private fun getFirstDayOfWeekAndExpectedRotatedDaysOfWeek() = listOf(
        of(MONDAY, listOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY)),
        of(TUESDAY, listOf(TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY, MONDAY)),
        of(WEDNESDAY, listOf(WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY, MONDAY, TUESDAY)),
        of(THURSDAY, listOf(THURSDAY, FRIDAY, SATURDAY, SUNDAY, MONDAY, TUESDAY, WEDNESDAY)),
        of(FRIDAY, listOf(FRIDAY, SATURDAY, SUNDAY, MONDAY, TUESDAY, WEDNESDAY, THURSDAY)),
        of(SATURDAY, listOf(SATURDAY, SUNDAY, MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)),
        of(SUNDAY, listOf(SUNDAY, MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY))
    )

    private fun DayOfWeek.getExpectedResourceIdAndTranslation() = when (this) {
        MONDAY -> Pair(R.string.monday_abb, "MONDAY")
        TUESDAY -> Pair(R.string.tuesday_abb, "DOOMSDAY")
        WEDNESDAY -> Pair(R.string.wednesday_abb, "WEDNESDAY")
        THURSDAY -> Pair(R.string.thursday_abb, "THURSDAY")
        FRIDAY -> Pair(R.string.friday_abb, "FRIDAY")
        SATURDAY -> Pair(R.string.saturday_abb, "SATURDAY")
        SUNDAY -> Pair(R.string.sunday_abb, "SUNDAY")
    }
}