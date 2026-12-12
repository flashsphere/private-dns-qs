package com.flashsphere.privatednsqs.room

import android.os.Parcelable
import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.flashsphere.privatednsqs.room.DnsProvider.Companion.TABLE_NAME
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Parcelize
@Serializable
@Entity(
    tableName = TABLE_NAME,
    indices = [
        Index(value = ["hostname", "position"])
    ],
)
data class DnsProvider(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "hostname", collate = ColumnInfo.NOCASE)
    val hostname: String,
    @ColumnInfo(name = "label", collate = ColumnInfo.NOCASE)
    val label: String? = null,
    @ColumnInfo(name = "shortcut_enabled", defaultValue = "0")
    val shortcutEnabled: Boolean = false,
    @ColumnInfo(name = "enabled", defaultValue = "1")
    val enabled: Boolean = true,
    @ColumnInfo(name = "icon")
    val icon: String? = null,
    @ColumnInfo(name = "position", index = true)
    val position: Int = 0,
) : Parcelable {
    companion object {
        const val TABLE_NAME = "dns_providers"
    }
}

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
