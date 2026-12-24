// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.infrastructure.fragment

import android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID
import android.content.Context
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.os.Bundle
import androidx.annotation.Keep
import androidx.preference.CheckBoxPreference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.children
import androidx.preference.forEach
import cat.mvmike.minimalcalendarwidget.R
import cat.mvmike.minimalcalendarwidget.application.RedrawWidgetUseCase
import cat.mvmike.minimalcalendarwidget.domain.Calendar
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem.CalendarVisibilitySelection
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem.DefaultVisibleCalendars
import cat.mvmike.minimalcalendarwidget.domain.configuration.getConfigurationName
import cat.mvmike.minimalcalendarwidget.domain.getCalendars
import cat.mvmike.minimalcalendarwidget.infrastructure.activity.PermissionsActivity
import cat.mvmike.minimalcalendarwidget.infrastructure.preference.MultilineCheckBoxPreference
import cat.mvmike.minimalcalendarwidget.infrastructure.preference.createColourSwatchDrawable
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.CalendarResolver.isReadCalendarPermitted

@Keep
class CalendarSelectionSettingsFragment :
    PreferenceFragmentCompat(),
    OnSharedPreferenceChangeListener {

    private val appWidgetId
        get() = requireArguments().getInt(EXTRA_APPWIDGET_ID)

    private var calendarsByKey: Map<String, Calendar> = emptyMap()

    override fun onCreatePreferences(
        savedInstanceState: Bundle?,
        rootKey: String?
    ) {
        val context = requireContext()
        if (!isReadCalendarPermitted(context)) {
            PermissionsActivity.start(context)
            activity?.supportFragmentManager?.popBackStack()
            return
        }

        preferenceManager.sharedPreferencesName = getConfigurationName(appWidgetId)
        setPreferencesFromResource(R.xml.preferences_calendars, rootKey)
        fillInstanceCalendarSelection(context)
    }

    override fun onResume() {
        super.onResume()
        preferenceManager.sharedPreferences?.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onPause() {
        super.onPause()
        preferenceManager.sharedPreferences?.unregisterOnSharedPreferenceChangeListener(this)
    }

    override fun onSharedPreferenceChanged(
        p0: SharedPreferences?,
        p1: String?
    ) {
        val context = requireContext()
        if (p1 == DefaultVisibleCalendars.key) {
            if (!getDefaultCalendarVisibility()) {
                seedCustomCalendarVisibilityIfUnconfigured(context)
            }
            updateInstanceCalendarSelection(context)
        }
        RedrawWidgetUseCase.execute(context, appWidgetId)
    }

    private fun seedCustomCalendarVisibilityIfUnconfigured(context: Context) {
        val calendars = calendarsByKey.values
        if (calendars.none { CalendarVisibilitySelection(it.id).isConfigured(context, appWidgetId) }) {
            calendars.forEach { calendar ->
                CalendarVisibilitySelection(calendar.id).set(context, appWidgetId, calendar.isVisible)
            }
        }
    }

    private fun fillInstanceCalendarSelection(context: Context) {
        val defaultCalendarVisibility = getDefaultCalendarVisibility()

        // always reset all calendar selection preferences since we could have changes in accounts/calendars
        preferenceScreen.children
            .filterNot { it.key == DefaultVisibleCalendars.key }
            .toList()
            .forEach { preferenceScreen.removePreference(it) }

        val calendars = getCalendars(context)
        calendarsByKey = calendars.associateBy { CalendarVisibilitySelection(it.id).key }

        calendars
            .groupBy { it.accountName }
            .forEach { (accountName, accountCalendars) ->
                val preferenceCategory = PreferenceCategory(preferenceScreen.context)
                preferenceCategory.title = accountName
                preferenceCategory.isIconSpaceReserved = false
                preferenceScreen.addPreference(preferenceCategory)

                accountCalendars.forEach { calendar ->
                    val calendarVisibilitySelection = CalendarVisibilitySelection(calendar.id)
                    val checkBoxPreference = MultilineCheckBoxPreference(preferenceScreen.context)
                    checkBoxPreference.title = calendar.displayName
                    checkBoxPreference.key = calendarVisibilitySelection.key
                    checkBoxPreference.icon = calendar.colour?.let {
                        createColourSwatchDrawable(preferenceScreen.context, it.value)
                    }
                    applyCalendarSelectionState(
                        context = context,
                        checkBoxPreference = checkBoxPreference,
                        calendar = calendar,
                        defaultCalendarVisibility = defaultCalendarVisibility
                    )
                    preferenceCategory.addPreference(checkBoxPreference)
                }
            }
    }

    private fun updateInstanceCalendarSelection(context: Context) {
        val defaultCalendarVisibility = getDefaultCalendarVisibility()
        preferenceScreen.forEach { account ->
            when (account) {
                is PreferenceCategory -> account.forEach { preference ->
                    val calendarCheckBoxPreference = (preference as CheckBoxPreference)
                    val calendar = calendarsByKey[calendarCheckBoxPreference.key] ?: return@forEach
                    applyCalendarSelectionState(
                        context = context,
                        checkBoxPreference = calendarCheckBoxPreference,
                        calendar = calendar,
                        defaultCalendarVisibility = defaultCalendarVisibility
                    )
                }
                else -> {}
            }
        }
    }

    private fun applyCalendarSelectionState(
        context: Context,
        checkBoxPreference: CheckBoxPreference,
        calendar: Calendar,
        defaultCalendarVisibility: Boolean
    ) {
        checkBoxPreference.isPersistent = false
        checkBoxPreference.isChecked = if (defaultCalendarVisibility) {
            calendar.isVisible
        } else {
            CalendarVisibilitySelection(calendar.id).get(context, appWidgetId)
        }
        checkBoxPreference.isPersistent = !defaultCalendarVisibility
        checkBoxPreference.isEnabled = !defaultCalendarVisibility
    }

    private fun getDefaultCalendarVisibility() = preferenceManager
        .findPreference<CheckBoxPreference>(DefaultVisibleCalendars.key)
        ?.isChecked == true
}