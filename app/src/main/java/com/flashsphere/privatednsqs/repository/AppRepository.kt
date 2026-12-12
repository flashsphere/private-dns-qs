package com.flashsphere.privatednsqs.repository

import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import androidx.room3.withWriteTransaction
import com.flashsphere.privatednsqs.room.AppDatabase
import com.flashsphere.privatednsqs.room.DnsProvider
import com.flashsphere.privatednsqs.room.DnsProviderPosition
import com.flashsphere.privatednsqs.room.DnsProviderUpdate
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class AppRepository @Inject constructor(
    private val db: AppDatabase,
) {
    private val dnsProviderDao = db.dnsProviderDao()
    
    fun getDnsProvidersFlow(): Flow<List<DnsProvider>> {
        return dnsProviderDao.observeAll()
    }

    suspend fun getDnsProviders(): List<DnsProvider> {
        return dnsProviderDao.getAll()
    }

    suspend fun addDnsProviders(dnsProviders: List<DnsProvider>): List<DnsProvider> {
        if (dnsProviders.isEmpty()) return emptyList()

        return db.withWriteTransaction {
            val startPosition = dnsProviderDao.nextPosition()
            val positioned = dnsProviders.mapIndexed { index, provider ->
                provider.copy(position = startPosition + index)
            }
            val ids = dnsProviderDao.insertAll(positioned)
            positioned.zip(ids) { provider, id ->
                provider.copy(id = id)
            }
        }
    }

    suspend fun addDnsProvider(dnsProvider: DnsProvider): DnsProvider {
        return db.withWriteTransaction {
            val nextPosition = dnsProviderDao.nextPosition()
            val targetPosition = if (dnsProvider.position <= 0) {
                nextPosition
            } else {
                dnsProvider.position.coerceAtMost(nextPosition)
            }

            if (targetPosition < nextPosition) {
                dnsProviderDao.shiftPositions(targetPosition, 1)
            }

            val positioned = dnsProvider.copy(position = targetPosition)
            val id = dnsProviderDao.insert(positioned)

            positioned.copy(id = id)
        }
    }

    suspend fun updateDnsProvider(dnsProvider: DnsProvider) {
        dnsProviderDao.update(DnsProviderUpdate(
            id = dnsProvider.id,
            hostname = dnsProvider.hostname,
            label = dnsProvider.label,
            icon = dnsProvider.icon,
        ))
    }

    suspend fun removeDnsProvider(dnsProvider: DnsProvider) {
        db.withWriteTransaction {
            dnsProviderDao.delete(dnsProvider)
            dnsProviderDao.shiftPositions(dnsProvider.position, -1)
        }
    }

    suspend fun updatePositions(dnsProviders: List<DnsProvider>) {
        val positions = dnsProviders.mapIndexed { index, item ->
            DnsProviderPosition(id = item.id, position = index + 1)
        }
        dnsProviderDao.updatePositions(positions)
    }

    suspend fun setDnsProviderEnabled(id: Long, enabled: Boolean) {
        dnsProviderDao.setEnabled(id, enabled)
    }

    suspend fun setDnsProviderShortcutEnabled(id: Long, enabled: Boolean) {
        dnsProviderDao.setShortcutEnabled(id, enabled)
    }

    suspend fun replaceAllDnsProviders(dnsProviders: List<DnsProvider>) {
        db.withWriteTransaction {
            dnsProviderDao.deleteAll()
            addDnsProviders(dnsProviders)
        }
    }

    suspend fun migrateDnsProviderSequence(currentId: Long) {
        require(currentId >= 0) { "currentId must be at least 0" }
        db.useWriterConnection { conn ->
            conn.immediateTransaction {
                usePrepared("DELETE FROM sqlite_sequence WHERE name = ?") { stmt ->
                    stmt.bindText(1, DnsProvider.TABLE_NAME)
                    stmt.step()
                }
                usePrepared("INSERT INTO sqlite_sequence (name, seq) VALUES (?, ?)") { stmt ->
                    stmt.bindText(1, DnsProvider.TABLE_NAME)
                    stmt.bindLong(2, currentId)
                    stmt.step()
                }
            }
        }
    }
}
