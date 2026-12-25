// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain.configuration.item

import android.content.Context
import cat.mvmike.minimalcalendarwidget.R
import java.time.LocalDate
import java.util.Locale

enum class Calendar(
    val displayString: Int
) {

    GREGORIAN(
        displayString = R.string.gregorian
    ) {
        override fun getYear(localDate: LocalDate) = "${localDate.year}"
    },

    HOLOCENE(
        displayString = R.string.holocene
    ) {
        override fun getYear(localDate: LocalDate) = "${localDate.year + 10000}"
    };

    abstract fun getYear(localDate: LocalDate): String
}

fun getCalendarDisplayValues(context: Context) =
    Calendar.entries.map { it.getDisplayValue(context) }

fun Calendar.getDisplayValue(context: Context) =
    context.getString(displayString).replaceFirstChar { it.titlecase(Locale.getDefault()) }