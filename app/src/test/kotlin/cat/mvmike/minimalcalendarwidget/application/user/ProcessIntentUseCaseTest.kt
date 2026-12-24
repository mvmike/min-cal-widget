// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.application.user

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetManager.ACTION_APPWIDGET_UPDATE
import android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID
import cat.mvmike.minimalcalendarwidget.BaseTest
import cat.mvmike.minimalcalendarwidget.Widget
import cat.mvmike.minimalcalendarwidget.application.RedrawWidgetUseCase
import cat.mvmike.minimalcalendarwidget.domain.Variant
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet
import cat.mvmike.minimalcalendarwidget.domain.intent.AutoUpdate
import cat.mvmike.minimalcalendarwidget.domain.intent.AutoUpdate.ACTION_AUTO_UPDATE
import cat.mvmike.minimalcalendarwidget.infrastructure.activity.CalendarActivity
import cat.mvmike.minimalcalendarwidget.infrastructure.activity.ConfigurationActivity
import cat.mvmike.minimalcalendarwidget.infrastructure.activity.PermissionsActivity
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.verify
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource
import java.time.Instant.ofEpochSecond

private const val MONTH_AND_YEAR_HEADER_CLICK_ACTION = "action.mincal.month_and_year_header_click"
private const val PREVIOUS_ICON_CLICK_ACTION = "action.mincal.previous_icon_click"
private const val NEXT_ICON_CLICK_ACTION = "action.mincal.next_icon_click"
private const val ROW_HEADER_CLICK_ACTION = "action.mincal.row_header_click"
private const val CELL_DAY_CLICK_ACTION = "action.mincal.cell_day_click"

internal class ProcessIntentUseCaseTest : BaseTest() {

    @ParameterizedTest
    @CsvSource(
        "MONTH,",
        "WEEK,",
        "MONTH,$ACTION_APPWIDGET_UPDATE",
        "WEEK,$ACTION_APPWIDGET_UPDATE",
        "MONTH,some_random_intent_action",
        "WEEK,some_random_intent_action",
        "MONTH,''",
        "WEEK,''"
    )
    fun execute_shouldDoNothing_whenNoActionableViewIntent(
        variant: Variant,
        intentAction: String?
    ) {
        mockIntent(intentAction)

        ProcessIntentUseCase.execute(context, variant, intent)

        verifyIntentAction()
    }

    @ParameterizedTest
    @CsvSource(
        "MONTH,0",
        "WEEK,0",
        "MONTH,1",
        "WEEK,-2"
    )
    fun execute_shouldResetNonZeroPagesAndRedrawVariantWidgets_whenAutoUpdateIntent(
        variant: Variant,
        currentPage: Int
    ) {
        mockIntent(ACTION_AUTO_UPDATE)
        val appWidgetManager = mockk<AppWidgetManager>()
        mockkStatic(AppWidgetManager::class)
        every { AppWidgetManager.getInstance(context) } returns appWidgetManager
        every { appWidgetManager.getAppWidgetIds(any()) } returns intArrayOf(appWidgetId)
        mockPage(currentPage)
        mockkObject(RedrawWidgetUseCase)
        mockkObject(AutoUpdate)

        justRun { RedrawWidgetUseCase.execute(context, variant) }

        ProcessIntentUseCase.execute(context, variant, intent)

        verifyIntentAction()
        verify { AppWidgetManager.getInstance(context) }
        verify { appWidgetManager.getAppWidgetIds(any()) }
        verify { Widget.getReceiverClass(variant) }
        verifyPage()
        if (currentPage != 0) {
            verifySetPage(0)
        }
        verify { RedrawWidgetUseCase.execute(context, variant) }
        confirmVerified(appWidgetManager, RedrawWidgetUseCase, AutoUpdate)
    }

    @ParameterizedTest
    @EnumSource(value = Variant::class)
    fun execute_shouldRedrawVariantWidgets_whenAutoUpdateIntentAndAppWidgetIdsUnavailable(variant: Variant) {
        mockIntent(ACTION_AUTO_UPDATE)
        val appWidgetManager = mockk<AppWidgetManager>()
        mockkStatic(AppWidgetManager::class)
        every { AppWidgetManager.getInstance(context) } returns appWidgetManager
        every { appWidgetManager.getAppWidgetIds(any()) } throws IllegalStateException("User 0 must be unlocked")
        mockkObject(RedrawWidgetUseCase)
        mockkObject(AutoUpdate)

        justRun { RedrawWidgetUseCase.execute(context, variant) }

        ProcessIntentUseCase.execute(context, variant, intent)

        verifyIntentAction()
        verify { AppWidgetManager.getInstance(context) }
        verify { appWidgetManager.getAppWidgetIds(any()) }
        verify { Widget.getReceiverClass(variant) }
        verify { RedrawWidgetUseCase.execute(context, variant) }
        confirmVerified(appWidgetManager, RedrawWidgetUseCase, AutoUpdate)
    }

    @ParameterizedTest
    @CsvSource(
        "MONTH,action.mincal.configuration_icon_click",
        "MONTH,$MONTH_AND_YEAR_HEADER_CLICK_ACTION",
        "WEEK,$PREVIOUS_ICON_CLICK_ACTION",
        "MONTH,$NEXT_ICON_CLICK_ACTION",
        "WEEK,$ROW_HEADER_CLICK_ACTION",
        "MONTH,$CELL_DAY_CLICK_ACTION.1675886154"
    )
    fun execute_shouldDoNothing_whenInvalidAppWidgetId(
        variant: Variant,
        action: String
    ) {
        mockIntent(action)
        mockIntentAppWidgetId(INVALID_APPWIDGET_ID)

        ProcessIntentUseCase.execute(context, variant, intent)

        verifyIntentAction()
        verifyIntentAppWidgetId()
    }

    @ParameterizedTest
    @EnumSource(value = Variant::class)
    fun execute_shouldLaunchConfigurationActivity(variant: Variant) {
        mockIntent("action.mincal.configuration_icon_click")
        mockIntentAppWidgetId()
        justRun { ConfigurationActivity.start(context, appWidgetId) }

        ProcessIntentUseCase.execute(context, variant, intent)

        verifyIntentAction()
        verifyIntentAppWidgetId()
        verify { ConfigurationActivity.start(context, appWidgetId) }
    }

    @ParameterizedTest
    @CsvSource(
        "MONTH,$MONTH_AND_YEAR_HEADER_CLICK_ACTION",
        "WEEK,$PREVIOUS_ICON_CLICK_ACTION",
        "MONTH,$NEXT_ICON_CLICK_ACTION",
        "WEEK,$ROW_HEADER_CLICK_ACTION",
        "MONTH,$CELL_DAY_CLICK_ACTION.1675886154",
        "WEEK,$CELL_DAY_CLICK_ACTION.1671249586",
        "MONTH,$CELL_DAY_CLICK_ACTION.1624398458",
        "WEEK,$CELL_DAY_CLICK_ACTION.1434987405"
    )
    fun execute_shouldLaunchPermissionsActivity_whenNoPermissionsGiven(
        variant: Variant,
        action: String
    ) {
        mockIntent(action)
        mockIntentAppWidgetId()
        mockIsReadCalendarPermitted(false)
        mockInstancesSymbolSet(SymbolSet.MINIMAL)
        mockkObject(AutoUpdate)

        justRun { PermissionsActivity.start(context) }
        justRun { AutoUpdate.set(context, variant) }

        ProcessIntentUseCase.execute(context, variant, intent)

        verifyIntentAction()
        verifyIntentAppWidgetId()
        verifyIsReadCalendarPermitted()
        verifyInstancesSymbolSet()
        verify { PermissionsActivity.start(context) }
        verify { AutoUpdate.set(context, variant) }
        confirmVerified(AutoUpdate)
    }

    @ParameterizedTest
    @EnumSource(value = Variant::class)
    fun execute_shouldResetPageAndRedrawWidget_whenMonthAndYearHeaderClickAndAllowPaginationAndPermissionsGiven(variant: Variant) {
        mockIntent(MONTH_AND_YEAR_HEADER_CLICK_ACTION)
        mockIntentAppWidgetId()
        mockIsReadCalendarPermitted(true)
        mockAllowPagination(true)
        mockSharedPreferences()
        mockkObject(RedrawWidgetUseCase)
        mockkObject(AutoUpdate)

        justRun { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        justRun { AutoUpdate.set(context, variant) }

        ProcessIntentUseCase.execute(context, variant, intent)

        verifyIntentAction()
        verifyIntentAppWidgetId()
        verifyIsReadCalendarPermitted()
        verifyAllowPagination()
        verifySetPage(0)
        verify { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        verify { AutoUpdate.set(context, variant) }
        confirmVerified(RedrawWidgetUseCase, AutoUpdate)
    }

    @ParameterizedTest
    @EnumSource(value = Variant::class)
    fun execute_shouldLaunchCalendarActivityAndRedrawWidget_whenMonthAndYearHeaderClickAndNoPaginationAndPermissionsGiven(
        variant: Variant
    ) {
        mockIntent(MONTH_AND_YEAR_HEADER_CLICK_ACTION)
        mockIntentAppWidgetId()
        mockIsReadCalendarPermitted(true)
        mockAllowPagination(false)
        mockGetSystemInstant()
        mockkObject(RedrawWidgetUseCase)
        mockkObject(AutoUpdate)

        justRun { CalendarActivity.start(context, systemInstant) }
        justRun { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        justRun { AutoUpdate.set(context, variant) }

        ProcessIntentUseCase.execute(context, variant, intent)

        verifyIntentAction()
        verifyIntentAppWidgetId()
        verifyIsReadCalendarPermitted()
        verifyAllowPagination()
        verifyGetSystemInstant()
        verify { CalendarActivity.start(context, systemInstant) }
        verify { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        verify { AutoUpdate.set(context, variant) }
        confirmVerified(RedrawWidgetUseCase, AutoUpdate)
    }

    @ParameterizedTest
    @CsvSource(
        "MONTH,0,-1",
        "WEEK,-2,-3",
        "MONTH,4,3"
    )
    fun execute_shouldDecrementPageAndRedrawWidget_whenPreviousIconClickAndPermissionsGiven(
        variant: Variant,
        currentPage: Int,
        expectedPage: Int
    ) {
        mockIntent(PREVIOUS_ICON_CLICK_ACTION)
        mockIntentAppWidgetId()
        mockIsReadCalendarPermitted(true)
        mockPage(currentPage)
        mockkObject(RedrawWidgetUseCase)
        mockkObject(AutoUpdate)

        justRun { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        justRun { AutoUpdate.set(context, variant) }

        ProcessIntentUseCase.execute(context, variant, intent)

        verifyIntentAction()
        verifyIntentAppWidgetId()
        verifyIsReadCalendarPermitted()
        verifyPage()
        verifySetPage(expectedPage)
        verify { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        verify { AutoUpdate.set(context, variant) }
        confirmVerified(RedrawWidgetUseCase, AutoUpdate)
    }

    @ParameterizedTest
    @CsvSource(
        "MONTH,0,1",
        "WEEK,-1,0",
        "MONTH,3,4"
    )
    fun execute_shouldIncrementPageAndRedrawWidget_whenNextIconClickAndPermissionsGiven(
        variant: Variant,
        currentPage: Int,
        expectedPage: Int
    ) {
        mockIntent(NEXT_ICON_CLICK_ACTION)
        mockIntentAppWidgetId()
        mockIsReadCalendarPermitted(true)
        mockPage(currentPage)
        mockkObject(RedrawWidgetUseCase)
        mockkObject(AutoUpdate)

        justRun { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        justRun { AutoUpdate.set(context, variant) }

        ProcessIntentUseCase.execute(context, variant, intent)

        verifyIntentAction()
        verifyIntentAppWidgetId()
        verifyIsReadCalendarPermitted()
        verifyPage()
        verifySetPage(expectedPage)
        verify { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        verify { AutoUpdate.set(context, variant) }
        confirmVerified(RedrawWidgetUseCase, AutoUpdate)
    }

    @ParameterizedTest
    @EnumSource(value = Variant::class)
    fun execute_shouldLaunchCalendarActivityAndRedrawWidget_whenRowHeaderClickAndPermissionsGiven(
        variant: Variant
    ) {
        mockIntent(ROW_HEADER_CLICK_ACTION)
        mockIntentAppWidgetId()
        mockIsReadCalendarPermitted(true)
        mockGetSystemInstant()
        mockkObject(RedrawWidgetUseCase)
        mockkObject(AutoUpdate)

        justRun { CalendarActivity.start(context, systemInstant) }
        justRun { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        justRun { AutoUpdate.set(context, variant) }

        ProcessIntentUseCase.execute(context, variant, intent)

        verifyIntentAction()
        verifyIntentAppWidgetId()
        verifyIsReadCalendarPermitted()
        verifyGetSystemInstant()
        verify { CalendarActivity.start(context, systemInstant) }
        verify { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        verify { AutoUpdate.set(context, variant) }
        confirmVerified(RedrawWidgetUseCase, AutoUpdate)
    }

    @ParameterizedTest
    @EnumSource(value = Variant::class)
    fun execute_shouldResetPageAndRedrawWidget_whenMonthAndYearHeaderClickAndAllowPaginationAndNoPermissionsAndNoneSymbolSet(
        variant: Variant
    ) {
        mockIntent(MONTH_AND_YEAR_HEADER_CLICK_ACTION)
        mockIntentAppWidgetId()
        mockIsReadCalendarPermitted(false)
        mockInstancesSymbolSet(SymbolSet.NONE)
        mockAllowPagination(true)
        mockSharedPreferences()
        mockkObject(RedrawWidgetUseCase)
        mockkObject(AutoUpdate)

        justRun { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        justRun { AutoUpdate.set(context, variant) }

        ProcessIntentUseCase.execute(context, variant, intent)

        verifyIntentAction()
        verifyIntentAppWidgetId()
        verifyIsReadCalendarPermitted()
        verifyInstancesSymbolSet()
        verifyAllowPagination()
        verifySetPage(0)
        verify { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        verify { AutoUpdate.set(context, variant) }
        confirmVerified(RedrawWidgetUseCase, AutoUpdate)
    }

    @ParameterizedTest
    @EnumSource(value = Variant::class)
    fun execute_shouldLaunchCalendarActivityAndRedrawWidget_whenMonthAndYearHeaderClickAndNoPaginationAndNoPermissionsAndNoneSymbolSet(
        variant: Variant
    ) {
        mockIntent(MONTH_AND_YEAR_HEADER_CLICK_ACTION)
        mockIntentAppWidgetId()
        mockIsReadCalendarPermitted(false)
        mockInstancesSymbolSet(SymbolSet.NONE)
        mockAllowPagination(false)
        mockGetSystemInstant()
        mockkObject(RedrawWidgetUseCase)
        mockkObject(AutoUpdate)

        justRun { CalendarActivity.start(context, systemInstant) }
        justRun { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        justRun { AutoUpdate.set(context, variant) }

        ProcessIntentUseCase.execute(context, variant, intent)

        verifyIntentAction()
        verifyIntentAppWidgetId()
        verifyIsReadCalendarPermitted()
        verifyInstancesSymbolSet()
        verifyAllowPagination()
        verifyGetSystemInstant()
        verify { CalendarActivity.start(context, systemInstant) }
        verify { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        verify { AutoUpdate.set(context, variant) }
        confirmVerified(RedrawWidgetUseCase, AutoUpdate)
    }

    @ParameterizedTest
    @EnumSource(value = Variant::class)
    fun execute_shouldIncrementPageAndRedrawWidget_whenNextIconClickAndNoPermissionsGivenAndNoneSymbolSet(
        variant: Variant
    ) {
        mockIntent(NEXT_ICON_CLICK_ACTION)
        mockIntentAppWidgetId()
        mockIsReadCalendarPermitted(false)
        mockInstancesSymbolSet(SymbolSet.NONE)
        mockPage(0)
        mockkObject(RedrawWidgetUseCase)
        mockkObject(AutoUpdate)

        justRun { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        justRun { AutoUpdate.set(context, variant) }

        ProcessIntentUseCase.execute(context, variant, intent)

        verifyIntentAction()
        verifyIntentAppWidgetId()
        verifyIsReadCalendarPermitted()
        verifyInstancesSymbolSet()
        verifyPage()
        verifySetPage(1)
        verify { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        verify { AutoUpdate.set(context, variant) }
        confirmVerified(RedrawWidgetUseCase, AutoUpdate)
    }

    @ParameterizedTest
    @EnumSource(value = Variant::class)
    fun execute_shouldLaunchCalendarActivityAndRedrawWidget_whenRowHeaderClickAndNoPermissionsGivenAndNoneSymbolSet(
        variant: Variant
    ) {
        mockIntent(ROW_HEADER_CLICK_ACTION)
        mockIntentAppWidgetId()
        mockIsReadCalendarPermitted(false)
        mockInstancesSymbolSet(SymbolSet.NONE)
        mockGetSystemInstant()
        mockkObject(RedrawWidgetUseCase)
        mockkObject(AutoUpdate)

        justRun { CalendarActivity.start(context, systemInstant) }
        justRun { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        justRun { AutoUpdate.set(context, variant) }

        ProcessIntentUseCase.execute(context, variant, intent)

        verifyIntentAction()
        verifyIntentAppWidgetId()
        verifyIsReadCalendarPermitted()
        verifyInstancesSymbolSet()
        verifyGetSystemInstant()
        verify { CalendarActivity.start(context, systemInstant) }
        verify { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        verify { AutoUpdate.set(context, variant) }
        confirmVerified(RedrawWidgetUseCase, AutoUpdate)
    }

    @ParameterizedTest
    @CsvSource(
        "MONTH,$CELL_DAY_CLICK_ACTION.1675886154,1675863134",
        "WEEK,$CELL_DAY_CLICK_ACTION.1671249586,1671283934",
        "MONTH,$CELL_DAY_CLICK_ACTION.1624398458,1624455134",
        "WEEK,$CELL_DAY_CLICK_ACTION.1434987405,1434979934"
    )
    fun execute_shouldLaunchCalendarActivityOnIntentExtraAndRedrawWidget_whenIntentAndPermissionsGiven(
        variant: Variant,
        action: String,
        startTimeInstantEpochSeconds: Long
    ) {
        mockIntent(action)
        mockIntentAppWidgetId()
        val startTimeInstant = ofEpochSecond(startTimeInstantEpochSeconds)
        mockIsReadCalendarPermitted(true)
        mockGetSystemInstant()
        mockGetSystemZoneId()
        mockkObject(RedrawWidgetUseCase)
        mockkObject(AutoUpdate)

        justRun { CalendarActivity.start(context, startTimeInstant) }
        justRun { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        justRun { AutoUpdate.set(context, variant) }

        ProcessIntentUseCase.execute(context, variant, intent)

        verifyIntentAction()
        verifyIntentAppWidgetId()
        verifyIsReadCalendarPermitted()
        verifyGetSystemInstant()
        verifyGetSystemZoneId()
        verify { CalendarActivity.start(context, startTimeInstant) }
        verify { RedrawWidgetUseCase.execute(context, appWidgetId, variant) }
        verify { AutoUpdate.set(context, variant) }
        confirmVerified(RedrawWidgetUseCase, AutoUpdate)
    }
}