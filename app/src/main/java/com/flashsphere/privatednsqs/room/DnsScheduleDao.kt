package com.flashsphere.privatednsqs.room

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DnsScheduleDao {
    @Query("SELECT * FROM dns_schedule WHERE id = ${DnsSchedule.SINGLE_ROW_ID}")
    fun observe(): Flow<DnsSchedule?>

    @Query("SELECT * FROM dns_schedule WHERE id = ${DnsSchedule.SINGLE_ROW_ID}")
    suspend fun get(): DnsSchedule?

    @Upsert
    suspend fun save(dnsSchedule: DnsSchedule)

    @Query("DELETE FROM dns_schedule WHERE id = ${DnsSchedule.SINGLE_ROW_ID}")
    suspend fun delete()
}
