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
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.children
import androidx.preference.forEach
import cat.mvmike.minimalcalendarwidget.R
import cat.mvmike.minimalcalendarwidget.application.RedrawWidgetUseCase
import cat.mvmike.minimalcalendarwidget.domain.Calendar
import cat.mvmike.minimalcalendarwidget.domain.Colour
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem.CalendarEventColourSelection
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem.CalendarVisibilitySelection
import cat.mvmike.minimalcalendarwidget.domain.configuration.BooleanConfigurationItem.DefaultVisibleCalendars
import cat.mvmike.minimalcalendarwidget.domain.configuration.CalendarColourConfigurationItem
import cat.mvmike.minimalcalendarwidget.domain.configuration.getConfigurationName
import cat.mvmike.minimalcalendarwidget.domain.getCalendars
import cat.mvmike.minimalcalendarwidget.domain.getColourOrDefault
import cat.mvmike.minimalcalendarwidget.infrastructure.activity.PermissionsActivity
import cat.mvmike.minimalcalendarwidget.infrastructure.preference.MultilineColourPreference
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.CalendarResolver.hasEventColours
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.CalendarResolver.isReadCalendarPermitted
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.GraphicResolver
import com.skydoves.colorpickerview.ColorPickerDialog
import com.skydoves.colorpickerview.listeners.ColorEnvelopeListener

private const val CALENDAR_COLOUR_OVERRIDE_PREFIX = "CALENDAR_COLOUR_OVERRIDE_"

private const val CALENDAR_EVENT_COLOUR_SELECTION_PREFIX = "CALENDAR_EVENT_COLOUR_SELECTION_"

@Keep
class CalendarSelectionSettingsFragment :
    PreferenceFragmentCompat(),
    OnSharedPreferenceChangeListener {

    private val appWidgetId
        get() = requireArguments().getInt(EXTRA_APPWIDGET_ID)

    // event colour availability is only queried once per screen creation
    private val hasEventColoursByCalendarId = mutableMapOf<Int, Boolean>()

    private val colourPreferencesByCalendarId = mutableMapOf<Int, MultilineColourPreference>()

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
        updateCalendarColourSwatch(p1)
        RedrawWidgetUseCase.execute(requireContext())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        preferenceManager.sharedPreferences?.unregisterOnSharedPreferenceChangeListener(this)
    }

    private fun fillInstanceCalendarSelection(context: Context) {
        val defaultCalendarVisibility = getDefaultCalendarVisibility()

        // always reset all calendar selection preferences since we could have changes in accounts/calendars
        preferenceScreen.children
            .filterNot { it.key == DefaultVisibleCalendars.key }
            .forEach { preferenceScreen.removePreference(it) }
        hasEventColoursByCalendarId.clear()
        colourPreferencesByCalendarId.clear()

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

                    preferenceCategory.addPreference(createCalendarColourPreference(context, calendar))
                    if (isEventColourAvailable(calendar)) {
                        preferenceCategory.addPreference(
                            createEventColourPreference(context, calendar, calendarEventColourSelection = CalendarEventColourSelection(calendar.id))
                        )
                    }
                }
            }
    }

    private fun createCalendarColourPreference(
        context: Context,
        calendar: Calendar
    ): Preference {
        val calendarColourOverride = CalendarColourConfigurationItem.CalendarColourOverride(calendar.id)
        val colourPreference = MultilineColourPreference(preferenceScreen.context)
        colourPreference.key = calendarColourOverride.key
        colourPreference.title = context.getString(R.string.calendar_colour)
        colourPreference.isIconSpaceReserved = false
        colourPreference.swatchColour = GraphicResolver.getColour(
            calendar.getColourOrDefault(context, appWidgetId)
        )
        colourPreferencesByCalendarId[calendar.id] = colourPreference
        colourPreference.setOnPreferenceClickListener {
            val effectiveColour = calendar.getColourOrDefault(context, appWidgetId)
            val builder = ColorPickerDialog
                .Builder(context)
                .setTitle(R.string.calendar_colour)
                .setPositiveButton(
                    android.R.string.ok,
                    ColorEnvelopeListener { envelope, _ ->
                        calendarColourOverride.set(
                            context,
                            appWidgetId,
                            Colour.Hex("#${envelope.hexCode}")
                        )
                    }
                ).setNegativeButton(android.R.string.cancel) { dialog, _ ->
                    dialog.dismiss()
                }.attachAlphaSlideBar(true)
                .attachBrightnessSlideBar(true)
                .setNeutralButton(R.string.reset_calendar_colour) { _, _ ->
                    calendarColourOverride.reset(context, appWidgetId)
                }
            builder.colorPickerView.setInitialColor(GraphicResolver.getColour(effectiveColour))
            builder.show()
            true
        }
        return colourPreference
    }

    private fun createEventColourPreference(
        context: Context,
        calendar: Calendar,
        calendarEventColourSelection: CalendarEventColourSelection
    ): Preference = CheckBoxPreference(preferenceScreen.context).apply {
        key = calendarEventColourSelection.key
        title = context.getString(R.string.show_event_colours)
        isIconSpaceReserved = false
        isChecked = calendarEventColourSelection.get(context, appWidgetId)
    }

    private fun updateInstanceCalendarSelection() {
        val defaultCalendarVisibility = getDefaultCalendarVisibility()
        preferenceScreen.forEach { account ->
            when (account) {
                is PreferenceCategory -> account.forEach { preference ->
                    (preference as? CheckBoxPreference)?.let { checkBox ->
                        val isVisibilityCheckBox = checkBox.key
                            ?.startsWith(CALENDAR_EVENT_COLOUR_SELECTION_PREFIX) != true
                        if (isVisibilityCheckBox) {
                            checkBox.isEnabled = !defaultCalendarVisibility
                        }
                    }
                }
                else -> {}
            }
        }
    }

    private fun updateCalendarColourSwatch(changedKey: String?) {
        val calendarId = changedKey
            ?.takeIf { it.startsWith(CALENDAR_COLOUR_OVERRIDE_PREFIX) }
            ?.removePrefix(CALENDAR_COLOUR_OVERRIDE_PREFIX)
            ?.toIntOrNull()
            ?: return
        val calendar = getCalendars(requireContext()).find { it.id == calendarId } ?: return
        colourPreferencesByCalendarId[calendarId]?.swatchColour = GraphicResolver.getColour(
            calendar.getColourOrDefault(requireContext(), appWidgetId)
        )
    }

    private fun isEventColourAvailable(calendar: Calendar) = hasEventColoursByCalendarId
        .getOrPut(calendar.id) { hasEventColours(requireContext(), calendar.id) }

    private fun getDefaultCalendarVisibility() = preferenceManager
        .findPreference<CheckBoxPreference>(DefaultVisibleCalendars.key)
        ?.isChecked == true
}