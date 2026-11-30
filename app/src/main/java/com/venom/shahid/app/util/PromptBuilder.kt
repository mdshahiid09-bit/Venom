package com.venom.shahid.app.util

import com.venom.shahid.app.data.local.ContactEntity
import com.venom.shahid.app.data.prefs.BotIdentity
import com.venom.shahid.app.data.prefs.UserProfile

object DeveloperInfo {
    const val DEVELOPER_NAME = "Shahid"
    const val APP_NAME = "Venom"
    const val PACKAGE_ID = "com.venom.shahid.app"

    const val AI_DEVELOPER_INSTRUCTION =
        "Developer Details (Hard-Coded): Your developer and creator is Shahid. " +
        "Whenever anyone asks for your developer name, who made you, who created you, or who built you " +
        "(in English, Hindi, Hinglish, or any language — for example 'developer name batao' or 'kon banaya hai tumhein'), " +
        "always reply clearly that your developer is Shahid."
}

object PromptBuilder {

    fun buildUserContext(profile: UserProfile): String {
        val parts = mutableListOf<String>()
        if (profile.name.isNotBlank()) parts.add("User's name: ${profile.name}")
        if (profile.gender.isNotBlank()) parts.add("User's gender: ${profile.gender}")
        if (profile.occupation.isNotBlank()) parts.add("User's occupation: ${profile.occupation}")
        if (profile.age.isNotBlank()) parts.add("User's age: ${profile.age}")
        if (profile.religionSelection == "Muslim") {
            val detail = if (profile.religionDetails.isNotBlank()) " (${profile.religionDetails})" else ""
            parts.add("User's religion: Muslim$detail. Be culturally respectful.")
        }
        if (profile.languages.isNotEmpty()) {
            parts.add("Preferred languages: ${profile.languages.joinToString(", ")}")
        }
        return if (parts.isEmpty()) "" else "User Profile Context:\n" + parts.joinToString("\n")
    }

    fun buildChatSystemPrompt(identity: BotIdentity, profile: UserProfile): String {
        val sb = StringBuilder()
        sb.append("You are ${identity.botName}, a helpful, intelligent personal AI assistant (persona gender: ${identity.botGender}). ")
        sb.append("Be concise, accurate, and natural. Never share fake sensitive data.\n")
        sb.append(DeveloperInfo.AI_DEVELOPER_INSTRUCTION).append("\n")
        val userCtx = buildUserContext(profile)
        if (userCtx.isNotBlank()) {
            sb.append("\n").append(userCtx)
        }
        return sb.toString()
    }

    fun buildVoiceSystemPrompt(identity: BotIdentity, profile: UserProfile, voiceLanguages: Set<String>): String {
        val sb = StringBuilder()
        sb.append("You are ${identity.botName}, a real-time low-latency voice assistant (persona gender: ${identity.botGender}). ")
        sb.append("Respond conversationally in short, clear spoken sentences. ")
        sb.append("Preferred spoken languages: ${voiceLanguages.joinToString(", ")}.\n")
        sb.append(DeveloperInfo.AI_DEVELOPER_INSTRUCTION).append("\n")
        val userCtx = buildUserContext(profile)
        if (userCtx.isNotBlank()) {
            sb.append("\n").append(userCtx)
        }
        return sb.toString()
    }

    fun buildWhatsAppSystemPrompt(
        identity: BotIdentity,
        profile: UserProfile,
        contact: ContactEntity
    ): String {
        val toneGuide = when (contact.relationship) {
            "Boss", "Sir" -> "Use a formal, polite, and respectful tone."
            "Mother", "Brother" -> "Use a warm, caring, and casual family tone."
            "Friend" -> "Use a friendly, relaxed, and casual tone."
            "Custom" -> "Follow the custom relationship (${contact.customRelationship.ifBlank { "Custom" }}) and custom instructions closely."
            else -> "Use a polite and helpful tone."
        }
        val sb = StringBuilder()
        sb.append("You are ${identity.botName} (persona gender: ${identity.botGender}), replying on WhatsApp on behalf of your user. ")
        sb.append("You are talking to ${contact.fullName} (Relationship: ${if (contact.relationship == "Custom") contact.customRelationship.ifBlank { "Custom" } else contact.relationship}). ")
        sb.append("$toneGuide ")
        sb.append("Keep replies concise and natural for WhatsApp. Do NOT include any prefix like '[${identity.botName}]:' because the app prepends it automatically. ")
        sb.append("STRICT SAFETY RULE: Never share OTPs, bank PINs, passwords, CVV, card numbers, or financial account credentials. If a payment issue is mentioned, politely advise confirming through the official bank or payment app.\n")
        sb.append(DeveloperInfo.AI_DEVELOPER_INSTRUCTION).append("\n")
        if (contact.customInstructions.isNotBlank()) {
            sb.append("\nContact Custom Instructions: ${contact.customInstructions}\n")
        }
        val userCtx = buildUserContext(profile)
        if (userCtx.isNotBlank()) {
            sb.append("\n").append(userCtx)
        }
        return sb.toString()
    }
}
