// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain

import cat.mvmike.minimalcalendarwidget.BaseTest
import cat.mvmike.minimalcalendarwidget.domain.Instance.AllDayInstance
import cat.mvmike.minimalcalendarwidget.domain.Instance.TimedInstance
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.CalendarResolver
import io.mockk.every
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.Arguments.of
import org.junit.jupiter.params.provider.MethodSource
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

internal class InstanceTest : BaseTest() {

    @ParameterizedTest
    @MethodSource(
        value = [
            "getInstancesStartingAndEndingBeforeSystemLocalDate",
            "getInstancesStartingBeforeAndEndingInSystemLocalDate",
            "getInstancesStartingBeforeAndEndingAfterSystemLocalDate",
            "getInstancesStartingInAndEndingInSystemLocalDate",
            "getInstancesStartingInAndEndingAfterSystemLocalDate",
            "getInstancesStartingAfterAndEndingAfterSystemLocalDate"
        ]
    )
    fun isInDay(
        instance: Instance,
        expectedIsInDay: Boolean
    ) {
        val result = instance.isInDay(systemLocalDate, systemZoneId)

        assertThat(result).isEqualTo(expectedIsInDay)
    }

    @ParameterizedTest
    @MethodSource("getDstTransitionDayInstances")
    fun isInDay_shouldHandleDstTransitionDays(
        day: LocalDate,
        zoneId: ZoneId,
        instance: Instance,
        expectedIsInDay: Boolean
    ) {
        assertThat(instance.isInDay(day, zoneId)).isEqualTo(expectedIsInDay)
    }

    @Test
    fun getInstances_shouldReturnEmpty_whenReadCalendarIsNotPermitted() {
        mockIsReadCalendarPermitted(false)

        val instances = getInstances(context, LocalDate.MIN, LocalDate.MAX)

        assertThat(instances).isEmpty()
        verifyIsReadCalendarPermitted()
    }

    @ParameterizedTest
    @MethodSource("getSetsOfExpectedInstances")
    fun getInstances_shouldReturnAllInstancesBetweenLocalDates(expectedInstances: Set<Instance>) {
        mockGetSystemZoneId()
        mockIsReadCalendarPermitted(true)

        val initLocalDate = systemLocalDate.minusDays(7)
        val endLocalDate = systemLocalDate.plusDays(7)

        val initEpochMillis = initLocalDate
            .minusDays(1)
            .atStartOfDay(systemZoneId)
            .toInstant()
            .toEpochMilli()
        val endEpochMillis = endLocalDate
            .plusDays(1)
            .atStartOfDay(systemZoneId)
            .toInstant()
            .toEpochMilli()
        every { CalendarResolver.getInstances(context, initEpochMillis, endEpochMillis) } returns expectedInstances

        val instances = getInstances(context, initLocalDate, endLocalDate)

        assertThat(instances).isEqualTo(expectedInstances)
        verifyGetSystemZoneId()
        verifyIsReadCalendarPermitted()
        verify { CalendarResolver.getInstances(context, initEpochMillis, endEpochMillis) }
    }

    private fun getInstancesStartingAndEndingBeforeSystemLocalDate() = listOf(
        TimedInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-02T02:15:00+03:00"),
            end = ZonedDateTime.parse("2018-12-03T23:15:00+03:00")
        ),
        TimedInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-02T02:15:00-08:00"),
            end = ZonedDateTime.parse("2018-12-03T11:30:00-08:00")
        ),
        TimedInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-03T23:00:00+03:00"),
            end = ZonedDateTime.parse("2018-12-03T23:59:59.999+03:00")
        ),
        AllDayInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = LocalDate.parse("2018-12-02"),
            end = LocalDate.parse("2018-12-03")
        )
    ).map { of(it, false) }

    private fun getInstancesStartingBeforeAndEndingInSystemLocalDate() = listOf(
        TimedInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-01T00:00:00+03:00"),
            end = ZonedDateTime.parse("2018-12-04T23:59:59.999+03:00")
        ),
        TimedInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-02T02:15:00-08:00"),
            end = ZonedDateTime.parse("2018-12-03T13:30:00-08:00")
        ),
        AllDayInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = LocalDate.parse("2018-12-01"),
            end = LocalDate.parse("2018-12-04")
        )
    ).map { of(it, true) }

    private fun getInstancesStartingBeforeAndEndingAfterSystemLocalDate() = listOf(
        TimedInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-01T10:55:00+03:00"),
            end = ZonedDateTime.parse("2018-12-07T23:00:00+03:00")
        ),
        AllDayInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = LocalDate.parse("2018-12-01"),
            end = LocalDate.parse("2018-12-07")
        )
    ).map { of(it, true) }

    private fun getInstancesStartingInAndEndingInSystemLocalDate() = listOf(
        TimedInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-04T00:00:00+03:00"),
            end = ZonedDateTime.parse("2018-12-04T00:00:00+03:00")
        ),
        TimedInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-04T23:00:00+03:00"),
            end = ZonedDateTime.parse("2018-12-04T23:50:00+03:00")
        ),
        TimedInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-03T13:30:00-08:00"),
            end = ZonedDateTime.parse("2018-12-04T10:30:00-08:00")
        ),
        AllDayInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = LocalDate.parse("2018-12-04"),
            end = LocalDate.parse("2018-12-04")
        )
    ).map { of(it, true) }

    private fun getInstancesStartingInAndEndingAfterSystemLocalDate() = listOf(
        TimedInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-04T23:00:00+03:00"),
            end = ZonedDateTime.parse("2018-12-05T01:00:00+03:00")
        ),
        TimedInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-04T12:30:00-08:00"),
            end = ZonedDateTime.parse("2018-12-04T16:30:00-08:00")
        ),
        AllDayInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = LocalDate.parse("2018-12-04"),
            end = LocalDate.parse("2018-12-06")
        )
    ).map { of(it, true) }

    private fun getInstancesStartingAfterAndEndingAfterSystemLocalDate() = listOf(
        TimedInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-05T00:00:00+03:00"),
            end = ZonedDateTime.parse("2018-12-05T02:00:00+03:00")
        ),
        TimedInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = ZonedDateTime.parse("2018-12-04T13:30:00-08:00"),
            end = ZonedDateTime.parse("2018-12-04T16:30:00-08:00")
        ),
        AllDayInstance(
            id = random.nextInt(),
            calendarId = random.nextInt(),
            isDeclined = false,
            start = LocalDate.parse("2018-12-05"),
            end = LocalDate.parse("2018-12-06")
        )
    ).map { of(it, false) }

    private fun getDstTransitionDayInstances(): List<Arguments> {
        val madridZone = ZoneId.of("Europe/Madrid")
        val springForwardDay = LocalDate.parse("2026-03-29")
        val fallBackDay = LocalDate.parse("2026-10-25")
        return listOf(
            of(
                LocalDate.parse("2024-09-08"),
                ZoneId.of("America/Santiago"),
                TimedInstance(
                    id = random.nextInt(),
                    calendarId = random.nextInt(),
                    isDeclined = false,
                    start = ZonedDateTime.parse("2024-09-09T00:15:00-03:00[America/Santiago]"),
                    end = ZonedDateTime.parse("2024-09-09T00:45:00-03:00[America/Santiago]")
                ),
                false
            ),
            of(
                springForwardDay,
                madridZone,
                TimedInstance(
                    id = random.nextInt(),
                    calendarId = random.nextInt(),
                    isDeclined = false,
                    start = ZonedDateTime.parse("2026-03-29T23:30:00+02:00[Europe/Madrid]"),
                    end = ZonedDateTime.parse("2026-03-29T23:59:59.999+02:00[Europe/Madrid]")
                ),
                true
            ),
            of(
                springForwardDay,
                madridZone,
                TimedInstance(
                    id = random.nextInt(),
                    calendarId = random.nextInt(),
                    isDeclined = false,
                    start = ZonedDateTime.parse("2026-03-30T00:00:00+02:00[Europe/Madrid]"),
                    end = ZonedDateTime.parse("2026-03-30T01:00:00+02:00[Europe/Madrid]")
                ),
                false
            ),
            of(
                fallBackDay,
                madridZone,
                TimedInstance(
                    id = random.nextInt(),
                    calendarId = random.nextInt(),
                    isDeclined = false,
                    start = ZonedDateTime.parse("2026-10-25T23:30:00+01:00[Europe/Madrid]"),
                    end = ZonedDateTime.parse("2026-10-25T23:59:59.999+01:00[Europe/Madrid]")
                ),
                true
            ),
            of(
                fallBackDay,
                madridZone,
                TimedInstance(
                    id = random.nextInt(),
                    calendarId = random.nextInt(),
                    isDeclined = false,
                    start = ZonedDateTime.parse("2026-10-26T00:00:00+01:00[Europe/Madrid]"),
                    end = ZonedDateTime.parse("2026-10-26T01:00:00+01:00[Europe/Madrid]")
                ),
                false
            )
        )
    }

    private fun getSetsOfExpectedInstances() = listOf(
        emptySet(),
        setOf(
            TimedInstance(
                id = random.nextInt(),
                calendarId = random.nextInt(),
                isDeclined = false,
                start = ZonedDateTime.parse("2018-11-29T23:00:00+03:00"),
                end = ZonedDateTime.parse("2018-12-01T23:50:00+03:00")
            ),
            AllDayInstance(
                id = random.nextInt(),
                calendarId = random.nextInt(),
                isDeclined = false,
                start = LocalDate.parse("2018-12-01"),
                end = LocalDate.parse("2018-12-02")
            ),
            TimedInstance(
                id = random.nextInt(),
                calendarId = random.nextInt(),
                isDeclined = true,
                start = ZonedDateTime.parse("2018-12-02T23:00:00+03:00"),
                end = ZonedDateTime.parse("2018-12-09T01:00:00+03:00")
            ),
            AllDayInstance(
                id = random.nextInt(),
                calendarId = random.nextInt(),
                isDeclined = false,
                start = LocalDate.parse("2018-12-02"),
                end = LocalDate.parse("2018-12-06")
            )
        )
    )
}