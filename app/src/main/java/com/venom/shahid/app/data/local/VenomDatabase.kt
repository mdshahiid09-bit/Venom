package com.venom.shahid.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ContactEntity::class,
        WhatsAppMessageEntity::class,
        SafetyAlertEntity::class,
        ChatMessageEntity::class,
        DownloadItemEntity::class,
        CallAnnouncementEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VenomDatabase : RoomDatabase() {
    abstract fun contactDao(): ContactDao
    abstract fun whatsAppMessageDao(): WhatsAppMessageDao
    abstract fun safetyAlertDao(): SafetyAlertDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun downloadDao(): DownloadDao
    abstract fun callAnnouncementDao(): CallAnnouncementDao

    companion object {
        @Volatile
        private var INSTANCE: VenomDatabase? = null

        fun getInstance(context: Context): VenomDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VenomDatabase::class.java,
                    "venom_assistant.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
