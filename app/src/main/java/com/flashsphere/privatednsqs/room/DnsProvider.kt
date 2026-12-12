package com.flashsphere.privatednsqs.room

import android.os.Parcelable
import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Parcelize
@Serializable
@Entity(tableName = "dns_providers")
data class DnsProvider(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "hostname")
    val hostname: String,
    @ColumnInfo(name = "label")
    val label: String? = null,
    @ColumnInfo(name = "shortcut_enabled", defaultValue = "0")
    val shortcutEnabled: Boolean = false,
    @ColumnInfo(name = "enabled", defaultValue = "1")
    val enabled: Boolean = true,
    @ColumnInfo(name = "icon")
    val icon: String? = null,
    @ColumnInfo(name = "position", index = true)
    val position: Int = 0,
) : Parcelable

data class DnsProviderPosition(
    val id: Long,
    val position: Int
)

data class DnsProviderUpdate(
    val id: Long,
    val hostname: String,
    val label: String?,
    val icon: String?,
)
