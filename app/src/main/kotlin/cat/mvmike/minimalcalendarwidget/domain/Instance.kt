// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain

import android.content.Context
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.CalendarResolver
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.SystemResolver
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

sealed class Instance(
    open val id: Int,
    open val calendarId: Int,
    open val isDeclined: Boolean,
    open val displayColour: Colour.Argb?
) {
    abstract fun isInDay(
        day: LocalDate,
        dayZoneId: ZoneId
    ): Boolean

    data class TimedInstance(
        override val id: Int,
        override val calendarId: Int,
        override val isDeclined: Boolean,
        val start: ZonedDateTime,
        val end: ZonedDateTime,
        override val displayColour: Colour.Argb? = null
    ) : Instance(
            id = id,
            calendarId = calendarId,
            isDeclined = isDeclined,
            displayColour = displayColour
        ) {
        override fun isInDay(day: LocalDate, dayZoneId: ZoneId): Boolean {
            val startOfDay = day.atStartOfDay(dayZoneId)
            val startOfNextDay = day.plusDays(1).atStartOfDay(dayZoneId)

            return start.isBefore(startOfNextDay) && !end.isBefore(startOfDay)
        }
    }

    data class AllDayInstance(
        override val id: Int,
        override val calendarId: Int,
        override val isDeclined: Boolean,
        val start: LocalDate,
        val end: LocalDate,
        override val displayColour: Colour.Argb? = null
    ) : Instance(
            id = id,
            calendarId = calendarId,
            isDeclined = isDeclined,
            displayColour = displayColour
        ) {
        override fun isInDay(day: LocalDate, dayZoneId: ZoneId): Boolean =
            !start.isAfter(day) && !end.isBefore(day)
    }
}

fun getInstances(
    context: Context,
    from: LocalDate,
    to: LocalDate
): Set<Instance> = when (CalendarResolver.isReadCalendarPermitted(context)) {
    true -> {
        val systemZoneId = SystemResolver.getSystemZoneId()
        CalendarResolver.getInstances(
            context = context,
            begin = from.minusDays(1).atStartOfDayInMillis(systemZoneId),
            end = to.plusDays(1).atStartOfDayInMillis(systemZoneId)
        )
    }
    else -> emptySet()
}

private fun LocalDate.atStartOfDayInMillis(zoneId: ZoneId) =
    atStartOfDay(zoneId).toInstant().toEpochMilli()