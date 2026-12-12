package com.flashsphere.privatednsqs.room

import androidx.room3.Embedded

data class DnsScheduleWithProvider(
    @Embedded(prefix = "s_") val schedule: DnsSchedule,
    @Embedded val provider: DnsProvider?,
)
