// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain.configuration

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

private const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"

internal class PreferencesXmlTest {

    @Test
    fun preferencesXml_shouldMatchConfigurationKeysAndDefaults() {
        val preferences = parsePreferences(File("src/main/res/xml/preferences.xml")) +
            parsePreferences(File("src/main/res/xml/preferences_calendars.xml"))

        val expectedBooleanItems = listOf(
            BooleanConfigurationItem.DefaultVisibleCalendars,
            BooleanConfigurationItem.ShowDeclinedEvents,
            BooleanConfigurationItem.FocusOnCurrentWeek,
            BooleanConfigurationItem.ShowWeekNumber,
            BooleanConfigurationItem.AllowPagination,
            BooleanConfigurationItem.UnderlineToday,
            BooleanConfigurationItem.OutlineToday,
            BooleanConfigurationItem.UseEventColours
        )
        expectedBooleanItems.forEach { item ->
            val xmlDefault = preferences[item.key]
            assertThat(preferences).containsKey(item.key)
            assertThat(xmlDefault?.toBoolean() ?: false)
                .describedAs("Default value mismatch for ${item.key}")
                .isEqualTo(item.defaultValue)
        }

        val expectedEnumItems = listOf(
            EnumConfigurationItem.WidgetTheme,
            EnumConfigurationItem.WidgetCalendar,
            EnumConfigurationItem.FirstDayOfWeek,
            EnumConfigurationItem.InstancesSymbolSet
        )
        expectedEnumItems.forEach { item ->
            assertThat(preferences)
                .describedAs("Enum preference ${item.key}")
                .containsEntry(item.key, item.defaultValue.name)
        }

        val expectedPercentageItems = listOf(
            PercentageConfigurationItem.WidgetTransparency,
            PercentageConfigurationItem.WidgetTextSize
        )
        expectedPercentageItems.forEach { item ->
            assertThat(preferences)
                .describedAs("Percentage preference ${item.key}")
                .containsEntry(item.key, item.defaultValue.value.toString())
        }

        val expectedColourItems = listOf(
            ColourConfigurationItem.InstancesColour,
            ColourConfigurationItem.InstancesTodayColour
        )
        expectedColourItems.forEach { item ->
            assertThat(preferences).containsKey(item.key)
        }
    }

    private fun parsePreferences(file: File): Map<String, String?> {
        val document = DocumentBuilderFactory
            .newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(file)
        val elements = document.getElementsByTagName("*")
        return buildMap {
            for (i in 0 until elements.length) {
                val element = elements.item(i) as? Element ?: continue
                val key = element.getAttributeNS(ANDROID_NAMESPACE, "key")
                if (key.isNotEmpty()) {
                    val defaultValue = element.getAttributeNS(ANDROID_NAMESPACE, "defaultValue").ifEmpty { null }
                    put(key, defaultValue)
                }
            }
        }
    }
}