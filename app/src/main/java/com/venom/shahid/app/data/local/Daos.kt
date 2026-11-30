package com.venom.shahid.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY isFavourite DESC, fullName ASC")
    fun observeAll(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts WHERE isFavourite = 1")
    suspend fun getFavourites(): List<ContactEntity>

    @Query("SELECT * FROM contacts WHERE id = :id")
    fun observeById(id: Long): Flow<ContactEntity?>

    @Query("SELECT * FROM contacts WHERE id = :id")
    suspend fun getById(id: Long): ContactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(contact: ContactEntity): Long

    @Update
    suspend fun update(contact: ContactEntity)

    @Delete
    suspend fun delete(contact: ContactEntity)

    @Query("UPDATE contacts SET aiSummary = :summary, lastSummaryUpdated = :updatedAt WHERE id = :id")
    suspend fun updateSummary(id: Long, summary: String, updatedAt: Long)
}

@Dao
interface WhatsAppMessageDao {
    @Query("SELECT * FROM whatsapp_messages WHERE contactId = :contactId ORDER BY timestamp ASC")
    fun observeForContact(contactId: Long): Flow<List<WhatsAppMessageEntity>>

    @Query("SELECT * FROM whatsapp_messages WHERE contactId = :contactId ORDER BY timestamp ASC")
    suspend fun getAllForContact(contactId: Long): List<WhatsAppMessageEntity>

    @Query("SELECT * FROM whatsapp_messages WHERE contactId = :contactId AND includedInMemory = 1 ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getMemoryForContact(contactId: Long, limit: Int = 20): List<WhatsAppMessageEntity>

    @Insert
    suspend fun insert(message: WhatsAppMessageEntity): Long

    @Query("UPDATE whatsapp_messages SET includedInMemory = 0 WHERE contactId = :contactId")
    suspend fun clearMemoryForContact(contactId: Long)

    @Query("DELETE FROM whatsapp_messages WHERE contactId = :contactId")
    suspend fun deleteForContact(contactId: Long)
}

@Dao
interface SafetyAlertDao {
    @Query("SELECT * FROM safety_alerts WHERE contactId = :contactId ORDER BY timestamp DESC")
    fun observeForContact(contactId: Long): Flow<List<SafetyAlertEntity>>

    @Query("SELECT * FROM safety_alerts ORDER BY timestamp DESC LIMIT 50")
    fun observeRecent(): Flow<List<SafetyAlertEntity>>

    @Insert
    suspend fun insert(alert: SafetyAlertEntity): Long
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun observeAll(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 20): List<ChatMessageEntity>

    @Insert
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<DownloadItemEntity>>

    @Insert
    suspend fun insert(item: DownloadItemEntity): Long

    @Query("UPDATE downloads SET progress = :progress, status = :status, savedUri = :savedUri, errorMessage = :error WHERE id = :id")
    suspend fun updateStatus(id: Long, progress: Int, status: String, savedUri: String = "", error: String = "")

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CallAnnouncementDao {
    @Query("SELECT * FROM call_logs ORDER BY announcedAt DESC LIMIT 30")
    fun observeRecent(): Flow<List<CallAnnouncementEntity>>

    @Insert
    suspend fun insert(item: CallAnnouncementEntity): Long
}
