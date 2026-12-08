package com.flashsphere.privatednsqs.util

import android.content.Context
import android.text.format.DateUtils

data class DnsConfigSchedule(
    val config: DnsConfiguration,
    val applyAtEpochMillis: Long,
)

fun DnsConfigSchedule.getFormattedApplyTime(context: Context): String {
    val flags = if (DateUtils.isToday(applyAtEpochMillis)) {
        DateUtils.FORMAT_SHOW_TIME
    } else {
        DateUtils.FORMAT_SHOW_DATE or
        DateUtils.FORMAT_ABBREV_MONTH or
        DateUtils.FORMAT_SHOW_TIME
    }
    return DateUtils.formatDateTime(context, applyAtEpochMillis, flags)
}
