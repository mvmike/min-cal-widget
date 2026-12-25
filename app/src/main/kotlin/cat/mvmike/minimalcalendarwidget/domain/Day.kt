// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain

import android.content.Context
import cat.mvmike.minimalcalendarwidget.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

data class Day(
    val dayLocalDate: LocalDate
) {
    fun getDayOfWeek(): DayOfWeek = dayLocalDate.dayOfWeek

    fun getDayOfMonthString() = "${dayLocalDate.dayOfMonth}"

    fun isInMonth(systemLocalDate: LocalDate) =
        dayLocalDate.year == systemLocalDate.year
            && dayLocalDate.month == systemLocalDate.month

    fun isToday(systemLocalDate: LocalDate) = dayLocalDate == systemLocalDate

    fun isWeekend() = when (getDayOfWeek()) {
        DayOfWeek.SATURDAY,
        DayOfWeek.SUNDAY -> true
        else -> false
    }
}

fun getDayOfWeekDisplayValues(context: Context) =
    DayOfWeek.entries.map { it.getDisplayValue(context) }

fun DayOfWeek.getDisplayValue(context: Context) = context
    .getString(
        when (this) {
            DayOfWeek.MONDAY -> R.string.monday
            DayOfWeek.TUESDAY -> R.string.tuesday
            DayOfWeek.WEDNESDAY -> R.string.wednesday
            DayOfWeek.THURSDAY -> R.string.thursday
            DayOfWeek.FRIDAY -> R.string.friday
            DayOfWeek.SATURDAY -> R.string.saturday
            DayOfWeek.SUNDAY -> R.string.sunday
        }
    ).replaceFirstChar { it.titlecase(Locale.getDefault()) }

fun DayOfWeek.getAbbreviatedDisplayValue(context: Context) = context
    .getString(
        when (this) {
            DayOfWeek.MONDAY -> R.string.monday_abb
            DayOfWeek.TUESDAY -> R.string.tuesday_abb
            DayOfWeek.WEDNESDAY -> R.string.wednesday_abb
            DayOfWeek.THURSDAY -> R.string.thursday_abb
            DayOfWeek.FRIDAY -> R.string.friday_abb
            DayOfWeek.SATURDAY -> R.string.saturday_abb
            DayOfWeek.SUNDAY -> R.string.sunday_abb
        }
    ).uppercase(Locale.getDefault())