// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.application

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.util.Log
import android.widget.RemoteViews
import cat.mvmike.minimalcalendarwidget.R
import cat.mvmike.minimalcalendarwidget.Widget
import cat.mvmike.minimalcalendarwidget.application.system.MigrateConfigurationUseCase
import cat.mvmike.minimalcalendarwidget.domain.Variant
import cat.mvmike.minimalcalendarwidget.domain.component.DaysHeaderService
import cat.mvmike.minimalcalendarwidget.domain.component.DaysService
import cat.mvmike.minimalcalendarwidget.domain.component.LayoutService
import cat.mvmike.minimalcalendarwidget.domain.component.MonthAndYearHeaderService
import cat.mvmike.minimalcalendarwidget.domain.configuration.EnumConfigurationItem
import cat.mvmike.minimalcalendarwidget.domain.configuration.PercentageConfigurationItem
import cat.mvmike.minimalcalendarwidget.domain.configuration.isFirstDayOfWeekLocalePreferenceEnabled
import cat.mvmike.minimalcalendarwidget.domain.intent.ActionableView.ConfigurationIcon
import cat.mvmike.minimalcalendarwidget.domain.intent.ActionableView.MonthAndYearHeader
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.GridTextSpace
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.SystemResolver
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.SystemResolver.getSystemFirstDayOfWeek
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val LOG_TAG = "RedrawWidgetUseCase"
private val redrawCoroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
    Log.w(LOG_TAG, "Failed to update app widget", throwable)
}
private val redrawScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

object RedrawWidgetUseCase {

    fun execute(
        context: Context
    ) = Variant.entries.forEach { variant ->
        execute(
            context = context,
            variant = variant
        )
    }

    fun execute(
        context: Context,
        appWidgetId: Int
    ) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val providerClassName = runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId)?.provider?.className }.getOrNull()
        val variant = Variant.entries.firstOrNull { Widget.getReceiverClass(it).name == providerClassName } ?: return
        execute(
            context = context,
            appWidgetManager = appWidgetManager,
            appWidgetId = appWidgetId,
            variant = variant
        )
    }

    fun execute(
        context: Context,
        appWidgetId: Int,
        variant: Variant
    ) = execute(
        context = context,
        appWidgetManager = AppWidgetManager.getInstance(context),
        appWidgetId = appWidgetId,
        variant = variant
    )

    fun execute(
        context: Context,
        variant: Variant
    ) {
        val name = ComponentName(context, Widget.getReceiverClass(variant))
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val appWidgetIds = runCatching { appWidgetManager.getAppWidgetIds(name) }.getOrNull()
        appWidgetIds?.let {
            execute(
                context = context,
                appWidgetManager = appWidgetManager,
                appWidgetIds = appWidgetIds,
                variant = variant
            )
        }
    }

    fun execute(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
        variant: Variant
    ) = appWidgetIds.forEach { appWidgetId ->
        execute(
            context = context,
            appWidgetManager = appWidgetManager,
            appWidgetId = appWidgetId,
            variant = variant
        )
    }

    fun execute(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        variant: Variant
    ) = runCatching {
        MigrateConfigurationUseCase.execute(context, appWidgetManager)

        val widgetRemoteView = RemoteViews(
            context.packageName,
            when (variant) {
                Variant.MONTH -> R.layout.widget_month
                Variant.WEEK -> R.layout.widget_week
            }
        )
        widgetRemoteView.removeAllViews(R.id.calendar_days_layout)

        ConfigurationIcon.addListener(context, widgetRemoteView, appWidgetId, variant)
        MonthAndYearHeader.addListener(context, widgetRemoteView, appWidgetId, variant)

        val systemLocalDate = SystemResolver.getSystemLocalDate()
        val textSize = PercentageConfigurationItem.WidgetTextSize.get(context, appWidgetId)
        val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        val gridTextSpace = if (width > 0 && height > 0) GridTextSpace(width, height) else null
        val widgetTheme = EnumConfigurationItem.WidgetTheme.get(context, appWidgetId)
        val transparency = PercentageConfigurationItem.WidgetTransparency.get(context, appWidgetId)
        val firstDayOfWeek = when {
            isFirstDayOfWeekLocalePreferenceEnabled() -> getSystemFirstDayOfWeek()
            else -> EnumConfigurationItem.FirstDayOfWeek.get(context, appWidgetId)
        }

        LayoutService.draw(
            context = context,
            widgetRemoteView = widgetRemoteView,
            widgetTheme = widgetTheme,
            transparency = transparency
        )
        MonthAndYearHeaderService.draw(
            context = context,
            widgetRemoteView = widgetRemoteView,
            appWidgetId = appWidgetId,
            variant = variant,
            systemLocalDate = systemLocalDate,
            textSize = textSize,
            widgetTheme = widgetTheme
        )
        DaysHeaderService.draw(
            context = context,
            widgetRemoteView = widgetRemoteView,
            appWidgetId = appWidgetId,
            variant = variant,
            firstDayOfWeek = firstDayOfWeek,
            widgetTheme = widgetTheme,
            transparency = transparency,
            textSize = textSize,
            textSpace = gridTextSpace
        )
        DaysService.draw(
            context = context,
            widgetRemoteView = widgetRemoteView,
            appWidgetId = appWidgetId,
            variant = variant,
            systemLocalDate = systemLocalDate,
            firstDayOfWeek = firstDayOfWeek,
            widgetTheme = widgetTheme,
            transparency = transparency,
            textSize = textSize,
            textSpace = gridTextSpace
        )

        redrawScope.launch(redrawCoroutineExceptionHandler) {
            appWidgetManager.updateAppWidget(appWidgetId, widgetRemoteView)
        }
    }.onFailure { throwable ->
        Log.w(LOG_TAG, "Failed to redraw app widget $appWidgetId", throwable)
    }
}