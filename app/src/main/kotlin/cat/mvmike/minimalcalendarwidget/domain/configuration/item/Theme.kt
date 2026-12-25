// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain.configuration.item

import android.content.Context
import cat.mvmike.minimalcalendarwidget.R
import cat.mvmike.minimalcalendarwidget.domain.CellHighlightDrawableStylePack
import cat.mvmike.minimalcalendarwidget.domain.CellStylePack
import cat.mvmike.minimalcalendarwidget.domain.Colour
import java.time.DayOfWeek
import java.util.Locale

enum class Theme(
    val displayString: Int,
    val mainBackground: Colour.Resource,
    val mainTextColour: Colour,
    val dayHighlightDrawable: CellHighlightDrawableStylePack,
    val dayOutlineLayout: Int,
    private val header: CellStylePack,
    private val outOfMonth: CellStylePack,
    private val thisMonth: CellStylePack
) {
    DARK(
        displayString = R.string.dark,
        mainBackground = Colour.Resource(R.color.background_full_dark),
        mainTextColour = Colour.Resource(R.color.text_colour_dark),
        dayHighlightDrawable = CellHighlightDrawableStylePack(
            rightSingle = R.drawable.day_highlight_right_single_dark,
            rightDouble = R.drawable.day_highlight_right_double_dark,
            centeredSingle = R.drawable.day_highlight_centered_single_dark,
            centeredDouble = R.drawable.day_highlight_centered_double_dark
        ),
        dayOutlineLayout = R.layout.row_today_outline_dark,
        header = CellStylePack(
            textColour = Colour.Resource(R.color.text_colour_dark),
            saturdayBackground = Colour.Resource(R.color.background_saturday_this_month_dark),
            sundayBackground = Colour.Resource(R.color.background_sunday_this_month_dark)
        ),
        outOfMonth = CellStylePack(
            textColour = Colour.Resource(R.color.text_colour_semi_dark),
            saturdayBackground = Colour.Resource(R.color.background_saturday_dark),
            sundayBackground = Colour.Resource(R.color.background_sunday_dark)
        ),
        thisMonth = CellStylePack(
            textColour = Colour.Resource(R.color.text_colour_dark),
            weekdayBackground = Colour.Resource(R.color.background_this_month_dark),
            saturdayBackground = Colour.Resource(R.color.background_saturday_this_month_dark),
            sundayBackground = Colour.Resource(R.color.background_sunday_this_month_dark)
        )
    ),
    LIGHT(
        displayString = R.string.light,
        mainBackground = Colour.Resource(R.color.background_full_light),
        mainTextColour = Colour.Resource(R.color.text_colour_light),
        dayHighlightDrawable = CellHighlightDrawableStylePack(
            rightSingle = R.drawable.day_highlight_right_single_light,
            rightDouble = R.drawable.day_highlight_right_double_light,
            centeredSingle = R.drawable.day_highlight_centered_single_light,
            centeredDouble = R.drawable.day_highlight_centered_double_light
        ),
        dayOutlineLayout = R.layout.row_today_outline_light,
        header = CellStylePack(
            textColour = Colour.Resource(R.color.text_colour_light),
            saturdayBackground = Colour.Resource(R.color.background_saturday_this_month_light),
            sundayBackground = Colour.Resource(R.color.background_sunday_this_month_light)
        ),
        outOfMonth = CellStylePack(
            textColour = Colour.Resource(R.color.text_colour_semi_light),
            saturdayBackground = Colour.Resource(R.color.background_saturday_light),
            sundayBackground = Colour.Resource(R.color.background_sunday_light)
        ),
        thisMonth = CellStylePack(
            textColour = Colour.Resource(R.color.text_colour_light),
            weekdayBackground = Colour.Resource(R.color.background_this_month_light),
            saturdayBackground = Colour.Resource(R.color.background_saturday_this_month_light),
            sundayBackground = Colour.Resource(R.color.background_sunday_this_month_light)
        )
    );

    fun getCellHeader(dayOfWeek: DayOfWeek) = header.get(dayOfWeek)

    fun getCellDay(
        inMonth: Boolean,
        dayOfWeek: DayOfWeek
    ) = when {
        inMonth -> thisMonth
        else -> outOfMonth
    }.get(dayOfWeek)

    fun getCellWeekNumber() = outOfMonth.get(DayOfWeek.MONDAY)
}

fun getThemeDisplayValues(context: Context) =
    Theme.entries.map { it.getDisplayValue(context) }

fun Theme.getDisplayValue(context: Context) =
    context.getString(displayString).replaceFirstChar { it.titlecase(Locale.getDefault()) }