package com.flashsphere.privatednsqs.room

import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(
    version = 2,
    entities = [DnsProvider::class, DnsSchedule::class],
    autoMigrations = [
        AutoMigration(from = 1, to = 2)
    ]
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dnsProviderDao(): DnsProviderDao
    abstract fun dnsScheduleDao(): DnsScheduleDao
}