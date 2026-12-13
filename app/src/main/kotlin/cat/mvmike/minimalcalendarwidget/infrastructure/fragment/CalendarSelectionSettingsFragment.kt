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
import cat.mvmike.minimalcalendarwidget.R
import cat.mvmike.minimalcalendarwidget.application.RedrawWidgetUseCase
import cat.mvmike.minimalcalendarwidget.domain.Calendar
import cat.mvmike.minimalcalendarwidget.domain.Colour
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem.CalendarEventColourSelection
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem.CalendarVisibilitySelection
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem.DefaultVisibleCalendars
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem.UseProviderSymbolColours
import cat.mvmike.minimalcalendarwidget.domain.configuration.CalendarColourOverride
import cat.mvmike.minimalcalendarwidget.domain.configuration.getConfigurationName
import cat.mvmike.minimalcalendarwidget.domain.defaultSymbolColour
import cat.mvmike.minimalcalendarwidget.domain.getCalendars
import cat.mvmike.minimalcalendarwidget.infrastructure.activity.PermissionsActivity
import cat.mvmike.minimalcalendarwidget.infrastructure.preference.MultilineColourPreference
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.CalendarResolver.isReadCalendarPermitted
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.GraphicResolver
import com.skydoves.colorpickerview.ColorPickerDialog
import com.skydoves.colorpickerview.listeners.ColorEnvelopeListener

@Keep
class CalendarSelectionSettingsFragment :
    PreferenceFragmentCompat(),
    OnSharedPreferenceChangeListener {

    private val appWidgetId
        get() = requireArguments().getInt(EXTRA_APPWIDGET_ID)
    private val visibilityPreferences = mutableListOf<CheckBoxPreference>()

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
        preferenceManager.sharedPreferences!!.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onSharedPreferenceChanged(
        p0: SharedPreferences?,
        p1: String?
    ) {
        updateInstanceCalendarSelection()
        RedrawWidgetUseCase.execute(requireContext())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        preferenceManager.sharedPreferences?.unregisterOnSharedPreferenceChangeListener(this)
    }

    private fun fillInstanceCalendarSelection(context: Context) {
        val defaultCalendarVisibility = getDefaultCalendarVisibility()
        val coloursEnabled = UseProviderSymbolColours.get(context, appWidgetId)
        visibilityPreferences.clear()

        // always reset all calendar selection preferences since we could have changes in accounts/calendars
        preferenceScreen.children
            .filterNot { it.key == DefaultVisibleCalendars.key }
            .forEach { preferenceScreen.removePreference(it) }

        getCalendars(context)
            .groupBy { it.accountName }
            .forEach { (accountName, accountCalendars) ->
                val preferenceCategory = PreferenceCategory(preferenceScreen.context)
                preferenceCategory.title = accountName
                preferenceCategory.isIconSpaceReserved = false
                preferenceScreen.addPreference(preferenceCategory)

                accountCalendars.forEach { calendar ->
                    val calendarVisibilitySelection = CalendarVisibilitySelection(calendar.id)
                    val checkBoxPreference = CheckBoxPreference(preferenceScreen.context)
                    checkBoxPreference.title = calendar.displayName
                    checkBoxPreference.key = calendarVisibilitySelection.key
                    if (defaultCalendarVisibility) {
                        checkBoxPreference.isChecked = calendar.isVisible
                        checkBoxPreference.isEnabled = false
                    } else {
                        checkBoxPreference.isChecked = calendarVisibilitySelection.get(context, appWidgetId)
                        checkBoxPreference.isEnabled = true
                    }
                    preferenceCategory.addPreference(checkBoxPreference)
                    visibilityPreferences.add(checkBoxPreference)
                    preferenceCategory.addPreference(calendarColourPreference(calendar, coloursEnabled))
                    preferenceCategory.addPreference(
                        CheckBoxPreference(preferenceScreen.context).apply {
                            val selection = CalendarEventColourSelection(calendar.id)
                            key = selection.key
                            title = context.getString(R.string.calendar_use_event_colours, calendar.displayName)
                            isIconSpaceReserved = false
                            isChecked = selection.get(context, appWidgetId)
                            isEnabled = coloursEnabled
                        }
                    )
                }
            }
    }

    private fun updateInstanceCalendarSelection() {
        val defaultCalendarVisibility = getDefaultCalendarVisibility()
        visibilityPreferences.forEach { it.isEnabled = !defaultCalendarVisibility }
    }

    private fun calendarColourPreference(calendar: Calendar, coloursEnabled: Boolean) =
        MultilineColourPreference(preferenceScreen.context).apply {
            val override = CalendarColourOverride(calendar.id)
            key = override.key
            title = context.getString(R.string.calendar_colour_for, calendar.displayName)
            isIconSpaceReserved = false
            isEnabled = coloursEnabled

            fun updateSwatch() {
                swatchColour = GraphicResolver.getColour(context, override.get(context, appWidgetId) ?: calendar.defaultSymbolColour())
            }
            updateSwatch()
            setOnPreferenceClickListener {
                val builder = ColorPickerDialog
                    .Builder(context)
                    .setTitle(title)
                    .setPositiveButton(
                        android.R.string.ok,
                        ColorEnvelopeListener { envelope, _ ->
                            override.set(context, appWidgetId, Colour.Hex("#${envelope.hexCode}"))
                            updateSwatch()
                        }
                    ).setNegativeButton(android.R.string.cancel) { dialog, _ -> dialog.dismiss() }
                    .setNeutralButton(R.string.default_colour) { _, _ ->
                        override.set(context, appWidgetId, null)
                        updateSwatch()
                    }.attachAlphaSlideBar(true)
                    .attachBrightnessSlideBar(true)
                swatchColour?.let { builder.colorPickerView.setInitialColor(it) }
                builder.show()
                true
            }
        }

    private fun getDefaultCalendarVisibility() = preferenceManager
        .findPreference<CheckBoxPreference>(DefaultVisibleCalendars.key)
        ?.isChecked == true
}