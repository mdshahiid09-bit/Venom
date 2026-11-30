package com.venom.shahid.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phoneNumber: String,
    val relationship: String, // Friend, Brother, Mother, Sir, Boss, Custom
    val customRelationship: String = "",
    val customInstructions: String = "",
    val isFavourite: Boolean = true,
    val longTermMemoryOverride: Boolean? = null, // null = inherit global default
    val aiSummary: String = "",
    val lastSummaryUpdated: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "whatsapp_messages")
data class WhatsAppMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: Long,
    val senderName: String,
    val messageText: String,
    val isFromBot: Boolean,
    val isFlaggedFraud: Boolean = false,
    val includedInMemory: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "safety_alerts")
data class SafetyAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: Long,
    val senderName: String,
    val triggerText: String,
    val alertType: String, // OTP_CREDENTIAL, PAYMENT_SCAM, SUSPICIOUS_LINK
    val actionTaken: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // user, assistant, error
    val content: String,
    val attachedImageUri: String? = null,
    val generatedImageUrl: String? = null,
    val providerUsed: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloads")
data class DownloadItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val sourceUrl: String,
    val savedUri: String = "",
    val progress: Int = 0,
    val status: String = "IN_PROGRESS", // IN_PROGRESS, COMPLETED, FAILED
    val errorMessage: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "call_logs")
data class CallAnnouncementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val callerLabel: String,
    val rawNumber: String,
    val announcedAt: Long = System.currentTimeMillis()
)
