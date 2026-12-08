package com.flashsphere.privatednsqs.datastore

import com.flashsphere.privatednsqs.util.DnsMode
import kotlinx.serialization.Serializable

@Serializable
data class DnsSchedule(
    val mode: DnsMode,
    val hostname: String? = null,
    val applyAtEpochMillis: Long,
)
