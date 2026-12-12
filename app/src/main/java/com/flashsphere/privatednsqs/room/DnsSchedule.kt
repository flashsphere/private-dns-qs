package com.flashsphere.privatednsqs.room

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.flashsphere.privatednsqs.util.DnsMode
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "dns_schedule")
data class DnsSchedule(
    @PrimaryKey
    val id: Int = SINGLE_ROW_ID,
    @ColumnInfo(name = "mode")
    val mode: DnsMode,
    @ColumnInfo(name = "hostname", collate = ColumnInfo.NOCASE)
    val hostname: String? = null,
    @ColumnInfo(name = "apply_at_epoch_ms")
    val applyAtEpochMillis: Long,
) {
    init {
        require(id == SINGLE_ROW_ID) { "Only a single record (id = $SINGLE_ROW_ID) is allowed" }
    }

    companion object {
        const val SINGLE_ROW_ID = 1
    }
}
