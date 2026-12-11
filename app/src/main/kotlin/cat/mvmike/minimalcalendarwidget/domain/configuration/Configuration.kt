// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain.configuration

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.core.content.edit
import cat.mvmike.minimalcalendarwidget.domain.Colour
import cat.mvmike.minimalcalendarwidget.domain.Percentage
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Calendar
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.SymbolSet
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TextColour
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TextSize
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Theme
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Transparency
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.getCalendarDisplayValues
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.getDisplayValue
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.getSymbolSetDisplayValues
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.getThemeDisplayValues
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.hexColourFromStoredValue
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.instancesDefaultTextColour
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.textColourFromStoredValue
import cat.mvmike.minimalcalendarwidget.domain.getDayOfWeekDisplayValues
import cat.mvmike.minimalcalendarwidget.domain.getDisplayValue
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.SystemResolver
import java.lang.Enum.valueOf
import java.time.DayOfWeek

const val PREFERENCE_KEY = "mincal_prefs"

sealed class ConfigurationItem<E>(
    internal open val key: String,
    internal open val defaultValue: E
) {
    abstract fun get(context: Context, appWidgetId: Int): E
}

sealed class BooleanConfigurationItem(
    override val key: String,
    override val defaultValue: Boolean = false
) : ConfigurationItem<Boolean>(
        key = key,
        defaultValue = defaultValue
    ) {

    override fun get(context: Context, appWidgetId: Int) =
        getConfiguration(context, appWidgetId).getBoolean(key, defaultValue)

    data class CalendarVisibilitySelection(
        val calendarId: Int
    ) : BooleanConfigurationItem(
            key = "CALENDAR_VISIBILITY_SELECTION_$calendarId"
        )

    data class CalendarEventColourSelection(
        val calendarId: Int
    ) : BooleanConfigurationItem(
            key = "CALENDAR_EVENT_COLOUR_SELECTION_$calendarId"
        )

    // Keep the stored key so existing widgets retain their rendering preference.
    data object CustomRendering : BooleanConfigurationItem(
        key = "EVENT_COLOURS",
        defaultValue = true
    )

    data object EnableColorSupport : BooleanConfigurationItem(
        key = "ENABLE_COLOR_SUPPORT",
        defaultValue = true
    )

    data object BoldSymbols : BooleanConfigurationItem(
        key = "BOLD_SYMBOLS"
    )

    data object DefaultVisibleCalendars : BooleanConfigurationItem(
        key = "DEFAULT_VISIBLE_CALENDARS",
        defaultValue = true
    )

    data object ShowDeclinedEvents : BooleanConfigurationItem(
        key = "SHOW_DECLINED_EVENTS"
    )

    data object FocusOnCurrentWeek : BooleanConfigurationItem(
        key = "FOCUS_ON_CURRENT_WEEK"
    )

    data object ShowWeekNumber : BooleanConfigurationItem(
        key = "SHOW_WEEK_NUMBER"
    )

    data object AllowPagination : BooleanConfigurationItem(
        key = "ALLOW_PAGINATION"
    )
}

sealed class IntConfigurationItem(
    override val key: String,
    override val defaultValue: Int = 0
) : ConfigurationItem<Int>(
        key = key,
        defaultValue = defaultValue
    ) {

    override fun get(context: Context, appWidgetId: Int) =
        getConfiguration(context, appWidgetId).getInt(key, defaultValue)

    data object Page : IntConfigurationItem(
        key = "PAGE"
    ) {
        fun decrement(context: Context, appWidgetId: Int) =
            set(context, appWidgetId, get(context, appWidgetId).minus(1))

        fun increment(context: Context, appWidgetId: Int) =
            set(context, appWidgetId, get(context, appWidgetId).plus(1))

        fun reset(context: Context, appWidgetId: Int) =
            set(context, appWidgetId, defaultValue)

        private fun set(context: Context, appWidgetId: Int, value: Int) =
            getConfiguration(context, appWidgetId).edit { putInt(key, value) }
    }
}

sealed class EnumConfigurationItem<E : Enum<E>>(
    override val key: String,
    override val defaultValue: E,
    private val enumClass: Class<E>
) : ConfigurationItem<E>(
        key = key,
        defaultValue = defaultValue
    ) {

    override fun get(context: Context, appWidgetId: Int): E = valueOf(
        enumClass,
        getConfiguration(context, appWidgetId).getString(key, defaultValue.name)!!
    )

    fun getKeys() = getEnumConstants().map { it.name }.toTypedArray()

    fun getCurrentKey(context: Context, appWidgetId: Int) = get(context, appWidgetId).name

    internal open fun getEnumConstants() = enumClass.enumConstants!!

    abstract fun getDisplayValues(context: Context): List<String>

    abstract fun getCurrentDisplayValue(context: Context, appWidgetId: Int): String

    data object WidgetTheme : EnumConfigurationItem<Theme>(
        key = "WIDGET_THEME",
        enumClass = Theme::class.java,
        defaultValue = Theme.DARK
    ) {
        override fun getDisplayValues(context: Context) = getThemeDisplayValues(context)

        override fun getCurrentDisplayValue(context: Context, appWidgetId: Int) = get(context, appWidgetId).getDisplayValue(context)
    }

    data object WidgetCalendar : EnumConfigurationItem<Calendar>(
        key = "WIDGET_CALENDAR",
        enumClass = Calendar::class.java,
        defaultValue = Calendar.GREGORIAN
    ) {
        override fun getDisplayValues(context: Context) = getCalendarDisplayValues(context)

        override fun getCurrentDisplayValue(context: Context, appWidgetId: Int) = get(context, appWidgetId).getDisplayValue(context)
    }

    data object FirstDayOfWeek : EnumConfigurationItem<DayOfWeek>(
        key = "FIRST_DAY_OF_WEEK",
        enumClass = DayOfWeek::class.java,
        defaultValue = DayOfWeek.MONDAY
    ) {
        override fun getDisplayValues(context: Context): List<String> = getDayOfWeekDisplayValues(context)

        override fun getCurrentDisplayValue(context: Context, appWidgetId: Int) = get(context, appWidgetId).getDisplayValue(context)
    }

    data object InstancesSymbolSet : EnumConfigurationItem<SymbolSet>(
        key = "INSTANCES_SYMBOL_SET",
        enumClass = SymbolSet::class.java,
        defaultValue = SymbolSet.MINIMAL
    ) {
        override fun getDisplayValues(context: Context) = getSymbolSetDisplayValues()

        override fun getCurrentDisplayValue(context: Context, appWidgetId: Int) = get(context, appWidgetId).getDisplayValue()
    }
}

sealed class ColourConfigurationItem(
    override val key: String,
    override val defaultValue: TextColour
) : ConfigurationItem<TextColour>(
        key = key,
        defaultValue = defaultValue
    ) {

    override fun get(context: Context, appWidgetId: Int) =
        textColourFromStoredValue(getConfiguration(context, appWidgetId).getString(key, null), defaultValue)

    fun set(context: Context, appWidgetId: Int, value: TextColour) =
        getConfiguration(context, appWidgetId).edit { putString(key, value.getStoredValue()) }

    fun clear(context: Context, appWidgetId: Int) =
        getConfiguration(context, appWidgetId).edit { remove(key) }

    data object InstancesColour : ColourConfigurationItem(
        key = "INSTANCES_COLOUR",
        defaultValue = instancesDefaultTextColour()
    )

    data object InstancesTodayColour : ColourConfigurationItem(
        key = "INSTANCES_TODAY_COLOUR",
        defaultValue = TextColour.InstancesTodayDefault
    )

    data object EventsMixedColour : ColourConfigurationItem(
        key = "EVENTS_MIXED_COLOUR",
        defaultValue = instancesDefaultTextColour()
    ) {
        // unset mixed colour follows the instances colour
        override fun get(context: Context, appWidgetId: Int): TextColour =
            textColourFromStoredValue(
                getConfiguration(context, appWidgetId).getString(key, null),
                default = InstancesColour.get(context, appWidgetId)
            )
    }
}

sealed class CalendarColourConfigurationItem(
    override val key: String
) : ConfigurationItem<Colour.Hex?>(
        key = key,
        defaultValue = null
    ) {

    override fun get(context: Context, appWidgetId: Int): Colour.Hex? =
        hexColourFromStoredValue(getConfiguration(context, appWidgetId).getString(key, null))

    fun set(context: Context, appWidgetId: Int, colour: Colour.Hex) =
        getConfiguration(context, appWidgetId).edit { putString(key, colour.value.uppercase()) }

    fun reset(context: Context, appWidgetId: Int) =
        getConfiguration(context, appWidgetId).edit { remove(key) }

    data class CalendarColourOverride(
        val calendarId: Int
    ) : CalendarColourConfigurationItem(
            key = "CALENDAR_COLOUR_OVERRIDE_$calendarId"
        )
}

sealed class PercentageConfigurationItem<E : Percentage>(
    override val key: String,
    override val defaultValue: E
) : ConfigurationItem<E>(
        key = key,
        defaultValue = defaultValue
    ) {

    data object WidgetTransparency : PercentageConfigurationItem<Transparency>(
        key = "WIDGET_TRANSPARENCY",
        defaultValue = Transparency(20)
    ) {
        override fun get(context: Context, appWidgetId: Int) = Transparency(
            getConfiguration(context, appWidgetId).getInt(key, defaultValue.percentage)
        )
    }

    data object WidgetTextSize : PercentageConfigurationItem<TextSize>(
        key = "WIDGET_TEXT_SIZE",
        defaultValue = TextSize(40)
    ) {
        override fun get(context: Context, appWidgetId: Int) = TextSize(
            getConfiguration(context, appWidgetId).getInt(key, defaultValue.percentage)
        )
    }
}

fun isPerAppLanguagePreferenceEnabled() =
    SystemResolver.getRuntimeSDK() >= Build.VERSION_CODES.TIRAMISU

fun isFirstDayOfWeekLocalePreferenceEnabled() =
    SystemResolver.getRuntimeSDK() >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

fun getConfigurationName(appWidgetId: Int) = "${PREFERENCE_KEY}_$appWidgetId"

fun clearAllConfiguration(context: Context, appWidgetId: Int) = getConfiguration(context, appWidgetId).edit { clear() }

fun deleteConfiguration(context: Context, appWidgetId: Int) =
    context.deleteSharedPreferences(getConfigurationName(appWidgetId))

fun moveConfiguration(context: Context, fromAppWidgetIds: IntArray, toAppWidgetIds: IntArray) {
    val configurations = fromAppWidgetIds.map { getConfiguration(context, it).all }
    fromAppWidgetIds.forEach { deleteConfiguration(context, it) }
    toAppWidgetIds.zip(configurations).forEach { (appWidgetId, configuration) ->
        getConfiguration(context, appWidgetId).putAll(configuration)
    }
}

fun hasLegacyConfiguration(context: Context) = getLegacyConfiguration(context).all.isNotEmpty()

fun migrateLegacyConfiguration(context: Context, appWidgetIds: List<Int>) {
    if (appWidgetIds.isEmpty()) {
        return
    }
    val legacyConfiguration = getLegacyConfiguration(context)
    val configuration = legacyConfiguration.all
    appWidgetIds.forEach { getConfiguration(context, it).putAll(configuration) }
    legacyConfiguration.edit(commit = true) { clear() }
}

private fun SharedPreferences.putAll(configuration: Map<String, *>) = edit(commit = true) {
    configuration.forEach { (key, value) ->
        when (value) {
            is Boolean -> putBoolean(key, value)
            is Int -> putInt(key, value)
            is String -> putString(key, value)
        }
    }
}

private fun getConfiguration(context: Context, appWidgetId: Int) =
    context.getSharedPreferences(getConfigurationName(appWidgetId), Context.MODE_PRIVATE)

private fun getLegacyConfiguration(context: Context) = context.getSharedPreferences(PREFERENCE_KEY, Context.MODE_PRIVATE)
