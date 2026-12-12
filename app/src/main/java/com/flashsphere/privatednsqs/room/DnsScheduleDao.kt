package com.flashsphere.privatednsqs.room

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DnsScheduleDao {
    @Query("""
        SELECT ds.id AS s_id,
               ds.mode AS s_mode,
               ds.hostname AS s_hostname,
               ds.apply_at_epoch_ms AS s_apply_at_epoch_ms,
               dp.*
        FROM dns_schedule AS ds
        LEFT JOIN dns_providers AS dp ON ds.hostname = dp.hostname
        WHERE ds.id = ${DnsSchedule.SINGLE_ROW_ID}
        ORDER BY dp.position ASC
        LIMIT 1
    """)
    fun observe(): Flow<DnsScheduleWithProvider?>

    @Query("SELECT * from dns_schedule WHERE id = ${DnsSchedule.SINGLE_ROW_ID}")
    fun get(): DnsSchedule?

    @Upsert
    suspend fun save(dnsSchedule: DnsSchedule)

    @Query("DELETE FROM dns_schedule WHERE id = ${DnsSchedule.SINGLE_ROW_ID}")
    suspend fun delete()
}
