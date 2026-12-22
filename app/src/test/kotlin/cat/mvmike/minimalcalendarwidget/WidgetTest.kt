// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget

import cat.mvmike.minimalcalendarwidget.domain.Variant
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.of
import org.junit.jupiter.params.provider.MethodSource

internal class WidgetTest : BaseTest() {

    @ParameterizedTest
    @MethodSource("getVariantAndExpectedReceiverClass")
    fun getReceiverClass_shouldReturnVariantWidgetClass(
        variant: Variant,
        expectedReceiverClass: Class<out Widget>
    ) {
        val result = Widget.getReceiverClass(variant)

        assertThat(result).isEqualTo(expectedReceiverClass)
        verify { Widget.getReceiverClass(variant) }
    }

    private fun getVariantAndExpectedReceiverClass() = listOf(
        of(Variant.MONTH, MonthWidget::class.java),
        of(Variant.WEEK, WeekWidget::class.java)
    )
}