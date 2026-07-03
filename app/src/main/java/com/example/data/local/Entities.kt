package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val phoneNumber: String,
    val email: String,
    val name: String,
    val username: String,
    val profilePictureUrl: String = "",
    val about: String = "Hey there! I am using imo2.",
    val onlineStatus: String = "Offline", // Online, Offline, Busy
    val lastSeen: Long = System.currentTimeMillis(),
    val isCurrentUser: Boolean = false
)

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val contactId: String,
    val name: String,
    val phoneNumber: String,
    val email: String,
    val username: String,
    val profilePictureUrl: String = "",
    val about: String = "",
    val isFavorite: Boolean = false,
    val isBlocked: Boolean = false,
    val lastSeen: Long = System.currentTimeMillis(),
    val onlineStatus: String = "Offline"
)

@Entity(tableName = "chats")
data class ChatEntity(
    @PrimaryKey val chatId: String, // Can be contactId for 1-to-1, or groupId for groups
    val isGroup: Boolean,
    val chatName: String,
    val chatPictureUrl: String = "",
    val lastMessageText: String = "",
    val lastMessageTimestamp: Long = 0,
    val unreadCount: Int = 0,
    val typingStatus: String = "" // "typing..." or empty
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val messageId: String,
    val chatId: String,
    val senderId: String,
    val senderName: String,
    val content: String, // Text content or media path
    val messageType: String, // TEXT, IMAGE, VIDEO, VOICE, FILE, LOCATION
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val isSent: Boolean = true,
    val isEdited: Boolean = false,
    val isDeleted: Boolean = false,
    val replyToMessageId: String? = null,
    val replyToMessageText: String? = null,
    val mediaUrl: String = "",
    val duration: Int = 0, // for voice/video in seconds
    val latitude: Double = 0.0, // for location sharing
    val longitude: Double = 0.0,
    val fileName: String = "",
    val fileSize: String = ""
)

@Entity(tableName = "groups")
data class GroupEntity(
    @PrimaryKey val groupId: String,
    val groupName: String,
    val description: String = "",
    val createdBy: String,
    val createdTimestamp: Long = System.currentTimeMillis(),
    val groupPictureUrl: String = "",
    val memberIdsCsv: String // Comma separated list of user IDs
)

@Entity(tableName = "calls")
data class CallHistoryEntity(
    @PrimaryKey val callId: String,
    val contactId: String,
    val contactName: String,
    val contactPictureUrl: String = "",
    val callType: String, // VOICE, VIDEO
    val direction: String, // INCOMING, OUTGOING, MISSED
    val timestamp: Long = System.currentTimeMillis(),
    val durationSeconds: Int = 0,
    val wasConnected: Boolean = true
)

@Entity(tableName = "statuses")
data class StatusEntity(
    @PrimaryKey val statusId: String,
    val userId: String,
    val username: String,
    val userPictureUrl: String = "",
    val statusType: String, // TEXT, PHOTO, VIDEO
    val content: String, // Text status content or media URL
    val caption: String = "",
    val backgroundColorHex: String = "#0D1117",
    val timestamp: Long = System.currentTimeMillis(),
    val isExpired: Boolean = false
)

@Entity(tableName = "settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1, // Single row configuration
    val isDarkMode: Boolean = true,
    val selectedLanguage: String = "en",
    val notificationsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val privacyLastSeen: String = "Everyone", // Everyone, Contacts, Nobody
    val privacyProfilePhoto: String = "Everyone",
    val privacyAbout: String = "Everyone",
    val isDataSaverEnabled: Boolean = false,
    val isLowBandwidthMode: Boolean = false
)
