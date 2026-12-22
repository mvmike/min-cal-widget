// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.application.user

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import cat.mvmike.minimalcalendarwidget.Widget
import cat.mvmike.minimalcalendarwidget.application.RedrawWidgetUseCase
import cat.mvmike.minimalcalendarwidget.domain.Variant
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem
import cat.mvmike.minimalcalendarwidget.domain.configuration.EnumConfigurationItem.InstancesSymbolSet
import cat.mvmike.minimalcalendarwidget.domain.configuration.IntConfigurationItem.Page
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet
import cat.mvmike.minimalcalendarwidget.domain.intent.ActionableView.CellDay
import cat.mvmike.minimalcalendarwidget.domain.intent.ActionableView.CellDay.getExtraInstant
import cat.mvmike.minimalcalendarwidget.domain.intent.ActionableView.ConfigurationIcon
import cat.mvmike.minimalcalendarwidget.domain.intent.ActionableView.MonthAndYearHeader
import cat.mvmike.minimalcalendarwidget.domain.intent.ActionableView.NextIcon
import cat.mvmike.minimalcalendarwidget.domain.intent.ActionableView.PreviousIcon
import cat.mvmike.minimalcalendarwidget.domain.intent.ActionableView.RowHeader
import cat.mvmike.minimalcalendarwidget.domain.intent.AutoUpdate
import cat.mvmike.minimalcalendarwidget.domain.intent.AutoUpdate.ACTION_AUTO_UPDATE
import cat.mvmike.minimalcalendarwidget.domain.intent.getAppWidgetId
import cat.mvmike.minimalcalendarwidget.domain.intent.toActionableView
import cat.mvmike.minimalcalendarwidget.infrastructure.activity.CalendarActivity
import cat.mvmike.minimalcalendarwidget.infrastructure.activity.ConfigurationActivity
import cat.mvmike.minimalcalendarwidget.infrastructure.activity.PermissionsActivity
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.CalendarResolver.isReadCalendarPermitted
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.SystemResolver

object ProcessIntentUseCase {

    fun execute(
        context: Context,
        variant: Variant,
        intent: Intent
    ) {
        when (intent.action) {
            ACTION_AUTO_UPDATE -> {
                resetPages(context, variant)
                RedrawWidgetUseCase.execute(context, variant)
            }
            else -> {
                val actionableView = intent.toActionableView() ?: return
                val appWidgetId = intent.getAppWidgetId()
                if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
                when (actionableView) {
                    ConfigurationIcon -> ConfigurationActivity.start(context, appWidgetId)
                    MonthAndYearHeader -> context.askForPermissionsOrExecuteAndRedraw(appWidgetId, variant) {
                        when (BooleanConfigurationItem.AllowPagination.get(context, appWidgetId)) {
                            true -> Page.reset(context, appWidgetId)
                            else -> startCalendarActivity(context)
                        }
                    }
                    PreviousIcon -> context.askForPermissionsOrExecuteAndRedraw(appWidgetId, variant) { Page.decrement(context, appWidgetId) }
                    NextIcon -> context.askForPermissionsOrExecuteAndRedraw(appWidgetId, variant) { Page.increment(context, appWidgetId) }
                    RowHeader -> context.askForPermissionsOrExecuteAndRedraw(appWidgetId, variant) { startCalendarActivity(context) }
                    CellDay -> context.askForPermissionsOrExecuteAndRedraw(appWidgetId, variant) { startCalendarActivity(context, intent) }
                }
            }
        }
    }

    private fun resetPages(
        context: Context,
        variant: Variant
    ) = runCatching {
        val name = ComponentName(context, Widget.getReceiverClass(variant))
        AppWidgetManager.getInstance(context).getAppWidgetIds(name)
    }.getOrNull()?.forEach { appWidgetId ->
        if (Page.get(context, appWidgetId) != Page.defaultValue) {
            Page.reset(context, appWidgetId)
        }
    }

    private fun startCalendarActivity(context: Context) = CalendarActivity.start(
        context = context,
        startTime = SystemResolver.getSystemInstant()
    )

    private fun startCalendarActivity(
        context: Context,
        intent: Intent
    ) = CalendarActivity.start(
        context = context,
        startTime = intent.getExtraInstant()
    )

    private fun Context.askForPermissionsOrExecuteAndRedraw(appWidgetId: Int, variant: Variant, function: () -> Unit) = when {
        isReadCalendarPermitted(this) || InstancesSymbolSet.get(this, appWidgetId) == SymbolSet.NONE -> {
            function.invoke()
            RedrawWidgetUseCase.execute(this, appWidgetId, variant)
        }
        else -> PermissionsActivity.start(this)
    }.also {
        AutoUpdate.set(this, variant)
    }
}