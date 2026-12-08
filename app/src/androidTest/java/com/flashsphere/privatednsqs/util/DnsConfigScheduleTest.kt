package com.flashsphere.privatednsqs.util

import android.content.Context
import android.text.format.DateFormat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class DnsConfigScheduleTest {
    private lateinit var context: Context
    private lateinit var originalLocale: Locale
    private val zoneId = ZoneId.systemDefault()

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
    }

    @After
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun getFormattedApplyTime_same_day() {
        val epochMillis = LocalDate.now(zoneId)
            .atTime(LocalTime.of(14, 30))
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()

        val schedule = DnsConfigSchedule(DnsConfiguration.Auto, epochMillis)
        val actual  = schedule.getFormattedApplyTime(context).normalizeSpaces()
        val expected = if (DateFormat.is24HourFormat(context)) "14:30" else "2:30 PM"

        assertThat(actual).isEqualTo(expected)
    }

    @Test
    fun getFormattedApplyTime_diff_date_same_year() {
        val today = LocalDate.now(zoneId)
        val otherDay = if (today.dayOfYear == 1) today.plusDays(1) else today.minusDays(1)
        val epochMillis = otherDay
            .atTime(LocalTime.of(14, 30))
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()

        val schedule = DnsConfigSchedule(DnsConfiguration.Auto, epochMillis)
        val actual  = schedule.getFormattedApplyTime(context).normalizeSpaces()
        val expectedDate = otherDay.format(getDateTimeFormatter("MMMd"))
        val expectedTime = if (DateFormat.is24HourFormat(context)) "14:30" else "2:30 PM"
        val expected = "$expectedDate, $expectedTime"

        assertThat(actual).isEqualTo(expected)
    }

    @Test
    fun getFormattedApplyTime_diff_year() {
        val nextYearDate = LocalDate.now(zoneId)
            .plusYears(1)
        val epochMillis = nextYearDate
            .atTime(LocalTime.of(14, 30))
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()

        val schedule = DnsConfigSchedule(DnsConfiguration.Auto, epochMillis)
        val actual  = schedule.getFormattedApplyTime(context).normalizeSpaces()
        val expectedDate = nextYearDate.format(getDateTimeFormatter("MMMd yyyy"))
        val expectedTime = if (DateFormat.is24HourFormat(context)) "14:30" else "2:30 PM"
        val expected = "$expectedDate, $expectedTime"

        assertThat(actual).isEqualTo(expected)
    }

    private fun getDateTimeFormatter(datePattern: String): DateTimeFormatter {
        val locale = Locale.getDefault()
        return DateTimeFormatter.ofPattern(
            DateFormat.getBestDateTimePattern(locale, datePattern),
            locale
        )
    }
}

private fun String.normalizeSpaces(): String = replace('\u202F', ' ').replace('\u00A0', ' ')
