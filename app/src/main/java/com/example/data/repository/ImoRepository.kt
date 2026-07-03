package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.*
import com.example.data.network.CloudflareApi
import com.example.data.network.NetworkResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class ImoRepository(context: Context) {

    private val database = AppDatabase.getDatabase(context)
    private val cloudflareApi = CloudflareApi()
    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    // DAOs
    val userDao = database.userDao()
    val contactDao = database.contactDao()
    val chatDao = database.chatDao()
    val messageDao = database.messageDao()
    val groupDao = database.groupDao()
    val callDao = database.callDao()
    val statusDao = database.statusDao()
    val settingsDao = database.settingsDao()

    // Public Flows
    val currentUser: Flow<UserEntity?> = userDao.getCurrentUser()
    val allChats: Flow<List<ChatEntity>> = chatDao.getAllChats()
    val allContacts: Flow<List<ContactEntity>> = contactDao.getAllContacts()
    val favoriteContacts: Flow<List<ContactEntity>> = contactDao.getFavorites()
    val blockedContacts: Flow<List<ContactEntity>> = contactDao.getBlocked()
    val callHistory: Flow<List<CallHistoryEntity>> = callDao.getAllCalls()
    val activeStatuses: Flow<List<StatusEntity>> = statusDao.getAllActiveStatuses()
    val appSettings: Flow<AppSettingsEntity?> = settingsDao.getSettings()

    init {
        // Initialize App Settings default row if not present
        repositoryScope.launch {
            val settings = settingsDao.getSettingsSync()
            if (settings == null) {
                settingsDao.insertSettings(AppSettingsEntity())
            }
            // Automatically expire old statuses on startup
            expireOldStatuses()
        }
    }

    fun getMessages(chatId: String): Flow<List<MessageEntity>> {
        return messageDao.getMessagesForChat(chatId)
    }

    suspend fun loginWithMobile(phone: String, otp: String): NetworkResult<UserEntity> {
        return when (val result = cloudflareApi.loginWithMobile(phone, otp)) {
            is NetworkResult.Success -> {
                val user = result.data.user
                userDao.insertUser(user)
                prepopulateDatabase(user.id)
                NetworkResult.Success(user)
            }
            is NetworkResult.Error -> NetworkResult.Error(result.message)
            else -> NetworkResult.Error("Unknown error")
        }
    }

    suspend fun loginWithEmail(email: String, psw: String): NetworkResult<UserEntity> {
        return when (val result = cloudflareApi.loginWithEmail(email, psw)) {
            is NetworkResult.Success -> {
                val user = result.data.user
                userDao.insertUser(user)
                prepopulateDatabase(user.id)
                NetworkResult.Success(user)
            }
            is NetworkResult.Error -> NetworkResult.Error(result.message)
            else -> NetworkResult.Error("Unknown error")
        }
    }

    suspend fun logout() {
        userDao.clearAllUsers()
    }

    // Messaging operations
    suspend fun sendMessage(
        chatId: String,
        content: String,
        messageType: String = "TEXT",
        mediaUrl: String = "",
        replyToId: String? = null,
        replyToText: String? = null,
        lat: Double = 0.0,
        lng: Double = 0.0,
        fileName: String = "",
        fileSize: String = "",
        duration: Int = 0
    ) {
        val currentUserSync = userDao.getCurrentUserSync() ?: return
        val messageId = "msg_" + UUID.randomUUID().toString().take(8)
        
        val newMessage = MessageEntity(
            messageId = messageId,
            chatId = chatId,
            senderId = currentUserSync.id,
            senderName = currentUserSync.name,
            content = content,
            messageType = messageType,
            timestamp = System.currentTimeMillis(),
            isRead = false,
            isSent = true,
            replyToMessageId = replyToId,
            replyToMessageText = replyToText,
            mediaUrl = mediaUrl,
            duration = duration,
            latitude = lat,
            longitude = lng,
            fileName = fileName,
            fileSize = fileSize
        )

        messageDao.insertMessage(newMessage)

        // Update local chat info
        val chatText = when (messageType) {
            "TEXT" -> content
            "IMAGE" -> "📷 Image"
            "VIDEO" -> "📹 Video"
            "VOICE" -> "🎵 Voice Message ($duration s)"
            "FILE" -> "📁 File: $fileName"
            "LOCATION" -> "📍 Location shared"
            else -> content
        }
        chatDao.updateLastMessage(chatId, chatText, System.currentTimeMillis(), 0)

        // Simulate a rapid response in local sync
        simulateRemoteReply(chatId, messageType)
    }

    private suspend fun simulateRemoteReply(chatId: String, userMsgType: String) {
        repositoryScope.launch {
            delay(2000)
            val chat = chatDao.getChatById(chatId) ?: return@launch
            if (chat.isGroup) {
                // Group response
                val replies = listOf(
                    "Awesome!",
                    "That sounds perfect! 👍",
                    "Let's catch up later on a call.",
                    "Cloudflare edge functions are really fast! 🚀",
                    "Can you send that location again?"
                )
                val replyText = replies.random()
                val msgId = "msg_" + UUID.randomUUID().toString().take(8)
                val replyMessage = MessageEntity(
                    messageId = msgId,
                    chatId = chatId,
                    senderId = "usr_alex",
                    senderName = "Alex Smith",
                    content = replyText,
                    messageType = "TEXT",
                    timestamp = System.currentTimeMillis()
                )
                messageDao.insertMessage(replyMessage)
                chatDao.updateLastMessage(chatId, replyText, System.currentTimeMillis(), 1)
            } else {
                // One-to-one response
                val replies = listOf(
                    "Hey! I'm around. Let's do a video call? 📹",
                    "Got it, thanks!",
                    "Awesome! imo2 calling quality is super crisp. 🔊",
                    "Let me check and get back to you shortly.",
                    "No problem! Let's talk later.",
                    "Check out my new photo status!"
                )
                val replyText = replies.random()
                val msgId = "msg_" + UUID.randomUUID().toString().take(8)
                val replyMessage = MessageEntity(
                    messageId = msgId,
                    chatId = chatId,
                    senderId = chatId, // Sent by the contact
                    senderName = chat.chatName,
                    content = replyText,
                    messageType = "TEXT",
                    timestamp = System.currentTimeMillis()
                )
                messageDao.insertMessage(replyMessage)
                chatDao.updateLastMessage(chatId, replyText, System.currentTimeMillis(), 1)
            }
        }
    }

    suspend fun editMessage(messageId: String, newContent: String) {
        messageDao.updateMessageText(messageId, newContent)
    }

    suspend fun deleteMessage(messageId: String) {
        messageDao.deleteMessage(messageId)
    }

    suspend fun markChatAsRead(chatId: String) {
        val currentUserSync = userDao.getCurrentUserSync()
        if (currentUserSync != null) {
            messageDao.markMessagesAsRead(chatId, currentUserSync.id)
        }
        chatDao.markChatAsRead(chatId)
    }

    // Contacts
    suspend fun addContact(name: String, phoneNumber: String, email: String, username: String) {
        val newId = "usr_" + username.lowercase().take(6)
        val newContact = ContactEntity(
            contactId = newId,
            name = name,
            phoneNumber = phoneNumber,
            email = email,
            username = username,
            isFavorite = false,
            isBlocked = false,
            onlineStatus = "Offline",
            lastSeen = System.currentTimeMillis()
        )
        contactDao.insertContact(newContact)

        // Create a matching chat
        val newChat = ChatEntity(
            chatId = newId,
            isGroup = false,
            chatName = name,
            lastMessageText = "Start conversing now!",
            lastMessageTimestamp = System.currentTimeMillis()
        )
        chatDao.insertChat(newChat)
    }

    suspend fun toggleFavoriteContact(contactId: String) {
        val contact = contactDao.getContactById(contactId) ?: return
        val updated = contact.copy(isFavorite = !contact.isFavorite)
        contactDao.insertContact(updated)
    }

    suspend fun toggleBlockContact(contactId: String) {
        val contact = contactDao.getContactById(contactId) ?: return
        val updated = contact.copy(isBlocked = !contact.isBlocked)
        contactDao.insertContact(updated)
    }

    // Calls
    suspend fun addCall(contactId: String, callType: String, direction: String, durationSeconds: Int = 0, wasConnected: Boolean = true) {
        val contact = contactDao.getContactById(contactId)
        val name = contact?.name ?: "Unknown Contact"
        val pic = contact?.profilePictureUrl ?: ""

        val newCall = CallHistoryEntity(
            callId = "call_" + UUID.randomUUID().toString().take(8),
            contactId = contactId,
            contactName = name,
            contactPictureUrl = pic,
            callType = callType,
            direction = direction,
            timestamp = System.currentTimeMillis(),
            durationSeconds = durationSeconds,
            wasConnected = wasConnected
        )
        callDao.insertCall(newCall)
    }

    suspend fun clearCallHistory() {
        callDao.clearCallHistory()
    }

    // Status
    suspend fun addStatus(statusType: String, content: String, caption: String = "", bgColorHex: String = "#0D1117") {
        val user = userDao.getCurrentUserSync() ?: return
        val statusId = "stat_" + UUID.randomUUID().toString().take(8)
        val status = StatusEntity(
            statusId = statusId,
            userId = user.id,
            username = user.name,
            userPictureUrl = user.profilePictureUrl,
            statusType = statusType,
            content = content,
            caption = caption,
            backgroundColorHex = bgColorHex,
            timestamp = System.currentTimeMillis()
        )
        statusDao.insertStatus(status)
    }

    suspend fun expireOldStatuses() {
        // Expiry period is 24 hours
        val expiryThreshold = System.currentTimeMillis() - (24 * 60 * 60 * 1000)
        statusDao.expireStatuses(expiryThreshold)
    }

    suspend fun deleteStatus(statusId: String) {
        statusDao.deleteStatus(statusId)
    }

    // Settings
    suspend fun updateSettings(settings: AppSettingsEntity) {
        settingsDao.insertSettings(settings)
    }

    // Sync mock cloudflare network connection
    suspend fun uploadToCloudflareR2(fileName: String, bytes: ByteArray): String? {
        return when (val result = cloudflareApi.uploadToR2(fileName, bytes)) {
            is NetworkResult.Success -> result.data
            else -> null
        }
    }

    suspend fun syncWithCloudflareD1() {
        val chats = chatDao.getAllChatsSync()
        Log.d("CloudflareSync", "Syncing ${chats.size} chat lists and local tables to Cloudflare D1.")
        cloudflareApi.syncMessagesToD1(emptyList())
    }

    // Prepopulate DB with initial conversations & statuses so the user immediately gets a real experience!
    private suspend fun prepopulateDatabase(currentUserId: String) {
        // 1. Insert initial contacts
        val contacts = listOf(
            ContactEntity("usr_john", "John Doe", "+15551234", "john@imo2.app", "john_doe", "", "Hey! Busy.", true, false, System.currentTimeMillis() - 3600000, "Offline"),
            ContactEntity("usr_mary", "Mary Jane", "+15555678", "mary@imo2.app", "mary_j", "", "At work.", false, false, System.currentTimeMillis(), "Online"),
            ContactEntity("usr_alex", "Alex Smith", "+15559012", "alex@imo2.app", "alex_s", "", "Using imo2!", true, false, System.currentTimeMillis() - 100000, "Online"),
            ContactEntity("usr_emma", "Emma Watson", "+15553456", "emma@imo2.app", "emma_w", "", "Do not disturb.", false, false, System.currentTimeMillis() - 72000000, "Offline")
        )
        contactDao.insertContacts(contacts)

        // 2. Insert initial chats
        val chats = listOf(
            ChatEntity("usr_john", false, "John Doe", "", "Hey, can we catch up on video?", System.currentTimeMillis() - 1000 * 60 * 15, 1),
            ChatEntity("usr_mary", false, "Mary Jane", "", "Attached is the project plan document.", System.currentTimeMillis() - 1000 * 60 * 30, 0),
            ChatEntity("usr_alex", false, "Alex Smith", "", "Awesome video call quality on imo2! 📞", System.currentTimeMillis() - 1000 * 60 * 5, 0),
            ChatEntity("grp_design", true, "imo2 Core Team", "", "Alex: Cloudflare D1 SQL schemas deployed successfully!", System.currentTimeMillis() - 1000 * 60 * 2, 2)
        )
        for (chat in chats) {
            chatDao.insertChat(chat)
        }

        // 3. Insert initial messages for John Doe
        val messagesJohn = listOf(
            MessageEntity("mj1", "usr_john", "usr_john", "John Doe", "Hey there! Long time no see.", "TEXT", System.currentTimeMillis() - 1000 * 60 * 60),
            MessageEntity("mj2", "usr_john", currentUserId, "You", "Hey John! Yes, absolutely. How are you doing?", "TEXT", System.currentTimeMillis() - 1000 * 60 * 45),
            MessageEntity("mj3", "usr_john", "usr_john", "John Doe", "I am doing great! Testing this brand new imo2 app.", "TEXT", System.currentTimeMillis() - 1000 * 60 * 30),
            MessageEntity("mj4", "usr_john", "usr_john", "John Doe", "Hey, can we catch up on video?", "TEXT", System.currentTimeMillis() - 1000 * 60 * 15, replyToMessageId = "mj2", replyToMessageText = "Hey John! Yes, absolutely.")
        )
        for (msg in messagesJohn) {
            messageDao.insertMessage(msg)
        }

        // Messages for Mary Jane (sharing files, etc.)
        val messagesMary = listOf(
            MessageEntity("mm1", "usr_mary", "usr_mary", "Mary Jane", "Hello! Here are the wireframes and spec file.", "TEXT", System.currentTimeMillis() - 1000 * 60 * 40),
            MessageEntity("mm2", "usr_mary", "usr_mary", "Mary Jane", "imo2_prd.pdf", "FILE", System.currentTimeMillis() - 1000 * 60 * 30, fileName = "imo2_prd.pdf", fileSize = "1.2 MB")
        )
        for (msg in messagesMary) {
            messageDao.insertMessage(msg)
        }

        // Messages for Alex Smith (sharing location and calling feedback)
        val messagesAlex = listOf(
            MessageEntity("ma1", "usr_alex", "usr_alex", "Alex Smith", "Here is our conference location:", "TEXT", System.currentTimeMillis() - 1000 * 60 * 20),
            MessageEntity("ma2", "usr_alex", "usr_alex", "Alex Smith", "Tech Center, Silicon Valley", "LOCATION", System.currentTimeMillis() - 1000 * 60 * 18, latitude = 37.7749, longitude = -122.4194),
            MessageEntity("ma3", "usr_alex", currentUserId, "You", "Thanks, I will be joining in 5 mins.", "TEXT", System.currentTimeMillis() - 1000 * 60 * 10),
            MessageEntity("ma4", "usr_alex", "usr_alex", "Alex Smith", "Awesome video call quality on imo2! 📞", "TEXT", System.currentTimeMillis() - 1000 * 60 * 5)
        )
        for (msg in messagesAlex) {
            messageDao.insertMessage(msg)
        }

        // Messages for Group
        val groupMessages = listOf(
            MessageEntity("mg1", "grp_design", "usr_john", "John Doe", "Hey team! Is everyone ready for the Cloudflare deploy?", "TEXT", System.currentTimeMillis() - 1000 * 60 * 15),
            MessageEntity("mg2", "grp_design", "usr_mary", "Mary Jane", "Yes, R2 media and KV sessions are configured.", "TEXT", System.currentTimeMillis() - 1000 * 60 * 10),
            MessageEntity("mg3", "grp_design", "usr_alex", "Alex Smith", "Alex: Cloudflare D1 SQL schemas deployed successfully!", "TEXT", System.currentTimeMillis() - 1000 * 60 * 2)
        )
        for (msg in groupMessages) {
            messageDao.insertMessage(msg)
        }

        // 4. Insert status updates
        val status1 = StatusEntity(
            statusId = "stat_j",
            userId = "usr_john",
            username = "John Doe",
            statusType = "PHOTO",
            content = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e", // generic beach sunset
            caption = "Amazing weekend escape! 🌅",
            timestamp = System.currentTimeMillis() - 2 * 3600 * 1000
        )
        val status2 = StatusEntity(
            statusId = "stat_m",
            userId = "usr_mary",
            username = "Mary Jane",
            statusType = "TEXT",
            content = "Coding with Cloudflare workers is so fast! 💻🚀",
            caption = "",
            backgroundColorHex = "#E17055",
            timestamp = System.currentTimeMillis() - 4 * 3600 * 1000
        )
        statusDao.insertStatus(status1)
        statusDao.insertStatus(status2)

        // 5. Add call histories
        addCall("usr_john", "VIDEO", "INCOMING", 120)
        addCall("usr_alex", "VOICE", "OUTGOING", 450)
        addCall("usr_emma", "VIDEO", "MISSED", 0, wasConnected = false)
    }
}
