package com.flashsphere.privatednsqs.util

import android.content.res.Resources
import android.os.Parcelable
import com.flashsphere.privatednsqs.util.DnsConfiguration.Auto
import com.flashsphere.privatednsqs.util.DnsConfiguration.Off
import com.flashsphere.privatednsqs.util.DnsConfiguration.On
import kotlinx.parcelize.Parcelize

sealed class DnsConfiguration: Parcelable {
    abstract val mode: DnsMode

    @Parcelize
    object Off : DnsConfiguration() {
        override val mode get() = DnsMode.Off
    }

    @Parcelize
    object Auto : DnsConfiguration() {
        override val mode get() = DnsMode.Auto
    }

    @Parcelize
    data class On(val hostname: String, val label: String?, val icon: String?) : DnsConfiguration(), Parcelable {
        override val mode get() = DnsMode.On
    }
}

fun DnsConfiguration.toLabel(resources: Resources): String {
    return when (this) {
        is Off,
        is Auto -> resources.getString(mode.labelResId)
        is On -> when {
            !label.isNullOrBlank() -> label
            hostname.isNotBlank() -> hostname
            else -> resources.getString(mode.labelResId)
        }
    }
}
