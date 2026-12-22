// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.infrastructure.activity

import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.widget.Toast
import cat.mvmike.minimalcalendarwidget.BaseTest
import cat.mvmike.minimalcalendarwidget.R
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.verify
import org.junit.jupiter.api.Test

internal class CalendarActivityTest : BaseTest() {

    @Test
    fun start_shouldLaunchCalendarActivityAtStartTime() {
        val baseTimeUri = mockk<Uri>()
        val timeUri = mockk<Uri>()
        mockkStatic(Uri::class, ContentUris::class)
        every { Uri.withAppendedPath(CalendarContract.CONTENT_URI, "time") } returns baseTimeUri
        every { ContentUris.withAppendedId(baseTimeUri, systemInstant.toEpochMilli()) } returns timeUri
        every { anyConstructed<Intent>().setData(timeUri) } returns intent
        every { intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK) } returns intent
        justRun { context.startActivity(intent) }

        CalendarActivity.start(context, systemInstant)

        verify { CalendarActivity.start(context, systemInstant) }
        verify { Uri.withAppendedPath(CalendarContract.CONTENT_URI, "time") }
        verify { ContentUris.withAppendedId(baseTimeUri, systemInstant.toEpochMilli()) }
        verify { anyConstructed<Intent>().setData(timeUri) }
        verify { intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK) }
        verify { context.startActivity(intent) }
        confirmVerified(baseTimeUri, timeUri)
    }

    @Test
    fun start_shouldShowToastWhenNoCalendarApplicationFound() {
        val baseTimeUri = mockk<Uri>()
        val timeUri = mockk<Uri>()
        val toast = mockk<Toast>()
        mockkStatic(Uri::class, ContentUris::class, Toast::class)
        every { Uri.withAppendedPath(CalendarContract.CONTENT_URI, "time") } returns baseTimeUri
        every { ContentUris.withAppendedId(baseTimeUri, systemInstant.toEpochMilli()) } returns timeUri
        every { anyConstructed<Intent>().setData(timeUri) } returns intent
        every { intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK) } returns intent
        every { context.startActivity(intent) } throws ActivityNotFoundException()
        every { Toast.makeText(context, R.string.no_calendar_application, Toast.LENGTH_SHORT) } returns toast
        justRun { toast.show() }

        CalendarActivity.start(context, systemInstant)

        verify { CalendarActivity.start(context, systemInstant) }
        verify { Uri.withAppendedPath(CalendarContract.CONTENT_URI, "time") }
        verify { ContentUris.withAppendedId(baseTimeUri, systemInstant.toEpochMilli()) }
        verify { anyConstructed<Intent>().setData(timeUri) }
        verify { intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK) }
        verify { context.startActivity(intent) }
        verify { Toast.makeText(context, R.string.no_calendar_application, Toast.LENGTH_SHORT) }
        verify { toast.show() }
        confirmVerified(baseTimeUri, timeUri, toast)
    }
}