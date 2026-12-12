package com.flashsphere.privatednsqs.room

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DnsProviderDao {
    @Query("SELECT * FROM dns_providers ORDER BY position ASC")
    fun observeAll(): Flow<List<DnsProvider>>

    @Query("SELECT * FROM dns_providers ORDER BY position ASC")
    suspend fun getAll(): List<DnsProvider>

    @Query("SELECT COALESCE(MAX(position), 0) + 1 FROM dns_providers")
    suspend fun nextPosition(): Int

    @Query("SELECT * FROM dns_providers WHERE id = :id")
    suspend fun getById(id: Long): DnsProvider?

    @Insert
    suspend fun insert(dnsProvider: DnsProvider): Long

    @Insert
    suspend fun insertAll(dnsProviders: List<DnsProvider>): List<Long>

    @Query("UPDATE dns_providers SET position = position + :offset WHERE position >= :fromPosition")
    suspend fun shiftPositions(fromPosition: Int, offset: Int)

    @Update(entity = DnsProvider::class)
    suspend fun update(data: DnsProviderUpdate)

    @Update(entity = DnsProvider::class)
    suspend fun updatePositions(positions: List<DnsProviderPosition>)

    @Query("UPDATE dns_providers SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE dns_providers SET shortcut_enabled = :enabled WHERE id = :id")
    suspend fun setShortcutEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM dns_providers")
    suspend fun deleteAll()

    @Delete
    suspend fun delete(dnsProvider: DnsProvider)
}
