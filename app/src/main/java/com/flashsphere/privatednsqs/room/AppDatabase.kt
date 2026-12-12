package com.flashsphere.privatednsqs.room

import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(entities = [DnsProvider::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dnsProviderDao(): DnsProviderDao
}