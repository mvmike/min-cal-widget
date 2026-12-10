// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain

import android.content.Context
import cat.mvmike.minimalcalendarwidget.domain.configuration.CalendarColourConfigurationItem
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.CalendarResolver

data class Calendar(
    val id: Int,
    val accountName: String,
    val displayName: String,
    val isPrimary: Boolean,
    val isVisible: Boolean,
    val color: Int? = null
)

fun getCalendars(
    context: Context
): List<Calendar> = when (CalendarResolver.isReadCalendarPermitted(context)) {
    true -> CalendarResolver.getCalendars(context = context)
    else -> emptyList()
}

/**
 * Colour of the given calendar, resolved by order of preference: the user's override,
 * the colour provided by the calendar provider, or a stable colour derived from its id.
 */
fun Calendar.getColourOrDefault(
    context: Context,
    appWidgetId: Int
): Colour.Hex = CalendarColourConfigurationItem
    .CalendarColourOverride(id)
    .get(context, appWidgetId)
    ?: color?.toHexColour()
    ?: deterministicColour(id)