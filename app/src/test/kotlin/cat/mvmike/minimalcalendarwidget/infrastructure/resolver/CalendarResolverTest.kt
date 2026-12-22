// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.infrastructure.resolver

import android.Manifest.permission.READ_CALENDAR
import android.content.pm.PackageManager.PERMISSION_DENIED
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.database.Cursor
import android.provider.CalendarContract
import android.provider.CalendarContract.Attendees.ATTENDEE_STATUS_ACCEPTED
import android.provider.CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED
import android.provider.CalendarContract.Attendees.ATTENDEE_STATUS_NONE
import android.provider.CalendarContract.Attendees.ATTENDEE_STATUS_TENTATIVE
import android.provider.CalendarContract.Calendars.CONTENT_URI
import androidx.core.content.ContextCompat
import cat.mvmike.minimalcalendarwidget.BaseTest
import cat.mvmike.minimalcalendarwidget.domain.Calendar
import cat.mvmike.minimalcalendarwidget.domain.Colour
import cat.mvmike.minimalcalendarwidget.domain.Instance.AllDayInstance
import cat.mvmike.minimalcalendarwidget.domain.Instance.TimedInstance
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.time.LocalDate
import java.time.ZonedDateTime

internal class CalendarResolverTest : BaseTest() {

    private val begin = 1657097518736
    private val end = 1659775918428

    private val cursor = mockk<Cursor>()
    private val orangeDisplayColour = 0xFFFFA500.toInt()
    private val greenDisplayColour = 0xFF00FF00.toInt()
    private val transparentDisplayColour = 0x00000000
    private val zeroAlphaOrangeDisplayColour = 0x00FFA500

    private val instanceCursors = listOf(
        InstanceCursor(1, 10, 1657097518736, 1659775918428, null, ATTENDEE_STATUS_ACCEPTED, 0, displayColour = orangeDisplayColour),
        InstanceCursor(2, 20, 1657065600000, 1657152000000, "America/Los_Angeles", ATTENDEE_STATUS_NONE, 1, displayColour = greenDisplayColour),
        InstanceCursor(3, 30, 1657097518738, 1659775918430, "CET", ATTENDEE_STATUS_DECLINED, 0),
        InstanceCursor(
            4,
            40,
            1657097518738,
            1659775918430,
            "America/Los_Angeles",
            ATTENDEE_STATUS_TENTATIVE,
            0,
            displayColour = transparentDisplayColour
        ),
        InstanceCursor(
            5,
            50,
            1657097518736,
            1659775918428,
            "Mars/Olympus_Mons",
            ATTENDEE_STATUS_ACCEPTED,
            0,
            displayColour = zeroAlphaOrangeDisplayColour
        ),
        InstanceCursor(6, 60, 1657065600000, 1657065600000, "UTC", ATTENDEE_STATUS_NONE, 0),
        InstanceCursor(7, 70, 1657065600000, 1657065600000, null, ATTENDEE_STATUS_NONE, 1)
    )

    private val calendarCursors = listOf(
        CalendarCursor(1, "First Account", "Calendar 1", 1, 0xFF4285F4.toInt()),
        CalendarCursor(2, "First Account", "Calendar 2", 1, 0xFF0F9D58.toInt()),
        CalendarCursor(3, "Second Account", "Calendar A", 0, null),
        CalendarCursor(4, "Third Account", "Calendar $", 1, 0xFFDB4437.toInt()),
        CalendarCursor(5, null, null, 1, transparentDisplayColour),
        CalendarCursor(6, "Fourth Account", "Calendar 0", 1, zeroAlphaOrangeDisplayColour)
    )

    @ParameterizedTest
    @CsvSource(
        "$PERMISSION_GRANTED,true",
        "$PERMISSION_DENIED,false"
    )
    fun isReadCalendarPermitted_shouldCheckReadCalendarPermission(
        permissionResult: Int,
        expected: Boolean
    ) {
        mockkStatic(ContextCompat::class)
        every { ContextCompat.checkSelfPermission(context, READ_CALENDAR) } returns permissionResult

        val result = CalendarResolver.isReadCalendarPermitted(context)

        assertThat(result).isEqualTo(expected)
        verify { ContextCompat.checkSelfPermission(context, READ_CALENDAR) }
        verify { CalendarResolver.isReadCalendarPermitted(context) }
    }

    @Test
    fun getInstances_shouldReturnEmptySetWhenQueryReturnsNullCursor() {
        mockkStatic(CalendarContract.Instances::class)
        every {
            CalendarContract.Instances.query(context.contentResolver, instanceQueryFields, begin, end)
        } returns null

        val result = CalendarResolver.getInstances(context, begin, end)

        assertThat(result).isEmpty()
        verify { context.contentResolver }
        verify { CalendarResolver.getInstances(context, begin, end) }
    }

    @Test
    fun getCalendars_shouldReturnEmptyListWhenQueryReturnsNullCursor() {
        every { CalendarResolver.getCalendars(context) } answers { callOriginal() }
        every {
            context.contentResolver.query(CONTENT_URI, calendarQueryFields, null, null, "calendar_displayName DESC")
        } returns null

        val result = CalendarResolver.getCalendars(context)

        assertThat(result).isEmpty()
        verify { context.contentResolver }
        verify {
            context.contentResolver.query(
                CONTENT_URI,
                calendarQueryFields,
                null,
                null,
                "calendar_displayName DESC"
            )
        }
        verify { CalendarResolver.getCalendars(context) }
    }

    @Test
    fun getInstances_shouldReturnEmptySetWhenQueryCannotBeExecuted() {
        mockkStatic(CalendarContract.Instances::class)
        every {
            CalendarContract.Instances.query(context.contentResolver, instanceQueryFields, begin, end)
        } throws RuntimeException("some exception when querying instances")

        val result = CalendarResolver.getInstances(context, begin, end)

        assertThat(result).isEmpty()
        verify { context.contentResolver }
        verify { CalendarResolver.getInstances(context, begin, end) }
    }

    @Test
    fun getCalendars_shouldReturnEmptySetWhenQueryCannotBeExecuted() {
        every { CalendarResolver.getCalendars(context) } answers { callOriginal() }
        every {
            context.contentResolver.query(CONTENT_URI, calendarQueryFields, null, null, "calendar_displayName DESC")
        } throws RuntimeException("some exception when querying calendars")

        val result = CalendarResolver.getCalendars(context)

        assertThat(result).isEmpty()
        verify { context.contentResolver }
        verify {
            context.contentResolver.query(
                CONTENT_URI,
                calendarQueryFields,
                null,
                null,
                "calendar_displayName DESC"
            )
        }
        verify { CalendarResolver.getCalendars(context) }
    }

    @Test
    fun getInstances_shouldReturnEmptySetWhenMovingCursorThrowsException() {
        mockkStatic(CalendarContract.Instances::class)
        every {
            CalendarContract.Instances.query(context.contentResolver, instanceQueryFields, begin, end)
        } returns cursor
        every { cursor.moveToNext() } throws RuntimeException("some exception whilst moving cursor")
        justRun { cursor.close() }

        val result = CalendarResolver.getInstances(context, begin, end)

        assertThat(result).isEmpty()
        verify { context.contentResolver }
        verify { CalendarResolver.getInstances(context, begin, end) }
        verify { cursor.moveToNext() }
        verify { cursor.close() }
    }

    @Test
    fun getCalendars_shouldReturnEmptySetWhenMovingCursorThrowsException() {
        every { CalendarResolver.getCalendars(context) } answers { callOriginal() }
        every {
            context.contentResolver.query(CONTENT_URI, calendarQueryFields, null, null, "calendar_displayName DESC")
        } returns cursor
        every { cursor.moveToNext() } throws RuntimeException("some exception whilst moving cursor")
        justRun { cursor.close() }

        val result = CalendarResolver.getCalendars(context)

        assertThat(result).isEmpty()
        verify { context.contentResolver }
        verify { CalendarResolver.getCalendars(context) }
        verify { cursor.moveToNext() }
        verify { cursor.close() }
    }

    @Test
    fun getInstances_shouldSkipInvalidInstance() {
        mockkStatic(CalendarContract.Instances::class)
        every {
            CalendarContract.Instances.query(context.contentResolver, instanceQueryFields, begin, end)
        } returns cursor
        every { cursor.moveToNext() } returnsMany listOf(true, true, false)
        every { cursor.getInt(0) } returnsMany listOf(instanceCursors[0].id, instanceCursors[1].id)
        every { cursor.getInt(1) } returnsMany listOf(instanceCursors[0].calendarId, instanceCursors[1].calendarId)
        every { cursor.getLong(2) } throws RuntimeException("some weird error") andThen instanceCursors[1].start
        every { cursor.getLong(3) } returns instanceCursors[1].end
        every { cursor.getString(4) } returns instanceCursors[1].zoneId
        every { cursor.getInt(5) } returns instanceCursors[1].status
        every { cursor.getInt(6) } returns instanceCursors[1].allDay
        every { cursor.isNull(7) } returns false
        every { cursor.getInt(7) } returns instanceCursors[1].displayColour!!
        justRun { cursor.close() }

        val result = CalendarResolver.getInstances(context, begin, end)

        assertThat(result).containsExactlyInAnyOrder(
            AllDayInstance(
                id = 2,
                calendarId = 20,
                isDeclined = false,
                start = LocalDate.parse("2022-07-06"),
                end = LocalDate.parse("2022-07-06"),
                displayColour = Colour.Argb(greenDisplayColour)
            )
        )
        verify { context.contentResolver }
        verify { CalendarResolver.getInstances(context, begin, end) }
        verify(exactly = 3) { cursor.moveToNext() }
        verify { cursor.close() }
    }

    @Test
    fun getCalendars_shouldSkipInvalidCalendar() {
        every { CalendarResolver.getCalendars(context) } answers { callOriginal() }
        every {
            context.contentResolver.query(CONTENT_URI, calendarQueryFields, null, null, "calendar_displayName DESC")
        } returns cursor
        every { cursor.moveToNext() } returnsMany listOf(true, true, false)
        every { cursor.getInt(0) } returnsMany listOf(calendarCursors[0].id, calendarCursors[1].id)
        every { cursor.getString(1) } returnsMany listOf(calendarCursors[0].accountName, calendarCursors[1].accountName)
        every { cursor.getString(2) } throws RuntimeException("some weird error") andThen calendarCursors[1].displayName
        every { cursor.getInt(3) } returns calendarCursors[1].isVisible
        every { cursor.isNull(4) } returns false
        every { cursor.getInt(4) } returns calendarCursors[1].colour!!
        justRun { cursor.close() }

        val result = CalendarResolver.getCalendars(context)

        assertThat(result).containsExactlyInAnyOrder(
            Calendar(
                id = 2,
                accountName = "First Account",
                displayName = "Calendar 2",
                isVisible = true,
                colour = Colour.Argb(0xFF0F9D58.toInt())
            )
        )
        verify { context.contentResolver }
        verify { CalendarResolver.getCalendars(context) }
        verify(exactly = 3) { cursor.moveToNext() }
        verify { cursor.close() }
    }

    @Test
    fun getInstances_shouldFetchAllInstances() {
        mockkStatic(CalendarContract.Instances::class)
        every {
            CalendarContract.Instances.query(context.contentResolver, instanceQueryFields, begin, end)
        } returns cursor
        every { cursor.moveToNext() } returnsMany instanceCursors.map { true }.plus(false)
        every { cursor.getInt(0) } returnsMany instanceCursors.map { it.id }
        every { cursor.getInt(1) } returnsMany instanceCursors.map { it.calendarId }
        every { cursor.getLong(2) } returnsMany instanceCursors.map { it.start }
        every { cursor.getLong(3) } returnsMany instanceCursors.map { it.end }
        every { cursor.getString(4) } returnsMany instanceCursors.filter { it.allDay == 0 }.map { it.zoneId }
        every { cursor.getInt(5) } returnsMany instanceCursors.map { it.status }
        every { cursor.getInt(6) } returnsMany instanceCursors.map { it.allDay }
        every { cursor.isNull(7) } returnsMany instanceCursors.map { it.displayColour == null }
        every { cursor.getInt(7) } returnsMany instanceCursors.mapNotNull { it.displayColour }
        justRun { cursor.close() }
        mockGetSystemZoneId()

        val result = CalendarResolver.getInstances(context, begin, end)

        assertThat(result).containsExactlyInAnyOrder(
            TimedInstance(
                id = 1,
                calendarId = 10,
                isDeclined = false,
                start = ZonedDateTime.parse("2022-07-06T11:51:58.736+03:00[Europe/Moscow]"),
                end = ZonedDateTime.parse("2022-08-06T11:51:58.427+03:00[Europe/Moscow]"),
                displayColour = Colour.Argb(orangeDisplayColour)
            ),
            AllDayInstance(
                id = 2,
                calendarId = 20,
                isDeclined = false,
                start = LocalDate.parse("2022-07-06"),
                end = LocalDate.parse("2022-07-06"),
                displayColour = Colour.Argb(greenDisplayColour)
            ),
            TimedInstance(
                id = 3,
                calendarId = 30,
                isDeclined = true,
                start = ZonedDateTime.parse("2022-07-06T10:51:58.738+02:00[CET]"),
                end = ZonedDateTime.parse("2022-08-06T10:51:58.429+02:00[CET]")
            ),
            TimedInstance(
                id = 4,
                calendarId = 40,
                isDeclined = false,
                start = ZonedDateTime.parse("2022-07-06T01:51:58.738-07:00[America/Los_Angeles]"),
                end = ZonedDateTime.parse("2022-08-06T01:51:58.429-07:00[America/Los_Angeles]")
            ),
            TimedInstance(
                id = 5,
                calendarId = 50,
                isDeclined = false,
                start = ZonedDateTime.parse("2022-07-06T11:51:58.736+03:00[Europe/Moscow]"),
                end = ZonedDateTime.parse("2022-08-06T11:51:58.427+03:00[Europe/Moscow]")
            ),
            TimedInstance(
                id = 6,
                calendarId = 60,
                isDeclined = false,
                start = ZonedDateTime.parse("2022-07-06T00:00:00Z[UTC]"),
                end = ZonedDateTime.parse("2022-07-06T00:00:00Z[UTC]")
            ),
            AllDayInstance(
                id = 7,
                calendarId = 70,
                isDeclined = false,
                start = LocalDate.parse("2022-07-06"),
                end = LocalDate.parse("2022-07-06")
            )
        )
        verify { context.contentResolver }
        verify { CalendarResolver.getInstances(context, begin, end) }
        verifyGetSystemZoneId(times = 2)
        verify(exactly = instanceCursors.size + 1) { cursor.moveToNext() }
        verify { cursor.close() }
    }

    @Test
    fun getCalendars_shouldFetchAllCalendars() {
        every { CalendarResolver.getCalendars(context) } answers { callOriginal() }
        every {
            context.contentResolver.query(CONTENT_URI, calendarQueryFields, null, null, "calendar_displayName DESC")
        } returns cursor
        every { cursor.moveToNext() } returnsMany calendarCursors.map { true }.plus(false)
        every { cursor.getInt(0) } returnsMany calendarCursors.map { it.id }
        every { cursor.getString(1) } returnsMany calendarCursors.map { it.accountName }
        every { cursor.getString(2) } returnsMany calendarCursors.map { it.displayName }
        every { cursor.getInt(3) } returnsMany calendarCursors.map { it.isVisible }
        every { cursor.isNull(4) } returnsMany calendarCursors.map { it.colour == null }
        every { cursor.getInt(4) } returnsMany calendarCursors.mapNotNull { it.colour }
        justRun { cursor.close() }

        val result = CalendarResolver.getCalendars(context)

        assertThat(result).containsExactly(
            Calendar(
                id = 1,
                accountName = "First Account",
                displayName = "Calendar 1",
                isVisible = true,
                colour = Colour.Argb(0xFF4285F4.toInt())
            ),
            Calendar(
                id = 2,
                accountName = "First Account",
                displayName = "Calendar 2",
                isVisible = true,
                colour = Colour.Argb(0xFF0F9D58.toInt())
            ),
            Calendar(
                id = 3,
                accountName = "Second Account",
                displayName = "Calendar A",
                isVisible = false,
                colour = null
            ),
            Calendar(
                id = 4,
                accountName = "Third Account",
                displayName = "Calendar $",
                isVisible = true,
                colour = Colour.Argb(0xFFDB4437.toInt())
            ),
            Calendar(
                id = 5,
                accountName = "",
                displayName = "",
                isVisible = true,
                colour = null
            ),
            Calendar(
                id = 6,
                accountName = "Fourth Account",
                displayName = "Calendar 0",
                isVisible = true,
                colour = null
            )
        )
        verify { context.contentResolver }
        verify { CalendarResolver.getCalendars(context) }
        verify(exactly = calendarCursors.size + 1) { cursor.moveToNext() }
        verify { cursor.close() }
    }

    private data class InstanceCursor(
        val id: Int,
        val calendarId: Int,
        val start: Long,
        val end: Long,
        val zoneId: String?,
        val status: Int,
        val allDay: Int,
        val displayColour: Int? = null
    )

    private data class CalendarCursor(
        val id: Int,
        val accountName: String?,
        val displayName: String?,
        val isVisible: Int,
        val colour: Int?
    )
}