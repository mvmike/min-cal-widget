// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.infrastructure.activity

import cat.mvmike.minimalcalendarwidget.BaseTest
import cat.mvmike.minimalcalendarwidget.domain.Variant
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.of
import org.junit.jupiter.params.provider.MethodSource

internal class WidgetClickActivityTest : BaseTest() {

    @ParameterizedTest
    @MethodSource("getVariantAndExpectedActivityClass")
    fun getActivityClass_shouldReturnVariantClickActivityClass(
        variant: Variant,
        expectedActivityClass: Class<out WidgetClickActivity>
    ) {
        val result = WidgetClickActivity.getActivityClass(variant)

        assertThat(result).isEqualTo(expectedActivityClass)
        verify { WidgetClickActivity.getActivityClass(variant) }
    }

    private fun getVariantAndExpectedActivityClass() = listOf(
        of(Variant.MONTH, MonthWidgetClickActivity::class.java),
        of(Variant.WEEK, WeekWidgetClickActivity::class.java)
    )
}