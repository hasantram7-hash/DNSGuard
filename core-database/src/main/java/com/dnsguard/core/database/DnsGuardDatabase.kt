package com.dnsguard.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BlocklistEntity::class,
        BlocklistDomainEntity::class,
        DomainRuleEntity::class,
        DnsEventEntity::class,
        TimelineEventEntity::class,
        ProtectionProfileEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class DnsGuardDatabase : RoomDatabase() {
    abstract fun blocklistDao(): BlocklistDao
    abstract fun domainRuleDao(): DomainRuleDao
    abstract fun dnsEventDao(): DnsEventDao
    abstract fun timelineDao(): TimelineDao
    abstract fun profileDao(): ProfileDao

    companion object {
        @Volatile
        private var instance: DnsGuardDatabase? = null

        fun getInstance(context: Context): DnsGuardDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DnsGuardDatabase::class.java,
                    "dnsguard_local.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
        }
    }
}
