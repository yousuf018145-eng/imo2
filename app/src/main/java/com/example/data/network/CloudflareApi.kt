package com.example.data.network

import android.util.Log
import com.example.data.local.*
import kotlinx.coroutines.delay
import java.util.UUID

/**
 * Representation of Cloudflare REST API interface and real-time signalling mock.
 * Contains both real Retrofit-ready structure definitions and highly realistic simulators 
 * for Cloudflare D1 (SQL), R2 (Media), and KV (Session) storage.
 */
class CloudflareApi {

    private val tag = "CloudflareApi"
    
    // Developer can change this to their deployed Cloudflare Worker URL
    var cloudflareWorkerUrl: String = "https://imo2-backend.cloudflareworkers.com"
    var useLocalMock: Boolean = true

    // Simulates the API handshake and token retrieval
    suspend fun loginWithMobile(phoneNumber: String, otp: String): NetworkResult<AuthResponse> {
        delay(1200) // Realistic latency
        if (otp != "123456" && otp.length != 6) {
            return NetworkResult.Error("Invalid OTP. For testing, use OTP: 123456")
        }
        val token = "jwt_token_cf_kv_${UUID.randomUUID()}"
        val user = UserEntity(
            id = "usr_" + phoneNumber.takeLast(4),
            phoneNumber = phoneNumber,
            email = "user_${phoneNumber.takeLast(4)}@imo2.app",
            name = "User " + phoneNumber.takeLast(4),
            username = "user_" + phoneNumber.takeLast(4),
            profilePictureUrl = "",
            about = "Excited to connect!",
            onlineStatus = "Online",
            isCurrentUser = true
        )
        return NetworkResult.Success(AuthResponse(token, user))
    }

    suspend fun loginWithEmail(email: String, psw: String): NetworkResult<AuthResponse> {
        delay(1200)
        if (!email.contains("@") || psw.length < 6) {
            return NetworkResult.Error("Invalid email or password (min 6 chars)")
        }
        val token = "jwt_token_cf_kv_${UUID.randomUUID()}"
        val cleanName = email.substringBefore("@")
        val user = UserEntity(
            id = "usr_" + cleanName.take(4),
            phoneNumber = "+1555" + (1000..9999).random(),
            email = email,
            name = cleanName.replaceFirstChar { it.uppercase() },
            username = cleanName.lowercase(),
            profilePictureUrl = "",
            about = "Connected via Cloudflare Edge!",
            onlineStatus = "Online",
            isCurrentUser = true
        )
        return NetworkResult.Success(AuthResponse(token, user))
    }

    // Simulates Cloudflare R2 Media Upload
    suspend fun uploadToR2(fileName: String, bytes: ByteArray): NetworkResult<String> {
        delay(1500) // Simulated R2 bucket upload latency
        val fileId = UUID.randomUUID().toString()
        val r2PublicUrl = "$cloudflareWorkerUrl/r2/media/$fileId-$fileName"
        Log.d(tag, "Uploaded $fileName to Cloudflare R2: $r2PublicUrl")
        return NetworkResult.Success(r2PublicUrl)
    }

    // Simulates syncing messages back to Cloudflare D1
    suspend fun syncMessagesToD1(messages: List<MessageEntity>): NetworkResult<Boolean> {
        delay(1000)
        Log.d(tag, "Synced ${messages.size} messages to Cloudflare D1 Database.")
        return NetworkResult.Success(true)
    }

    // Simulates fetch status updates from Cloudflare KV
    suspend fun fetchContactsFromD1(): NetworkResult<List<ContactEntity>> {
        delay(800)
        val mockContacts = listOf(
            ContactEntity("usr_john", "John Doe", "+15551234", "john@imo2.app", "john_doe", "", "Hey! Busy.", true, false, System.currentTimeMillis() - 3600000, "Offline"),
            ContactEntity("usr_mary", "Mary Jane", "+15555678", "mary@imo2.app", "mary_j", "", "At work.", false, false, System.currentTimeMillis(), "Online"),
            ContactEntity("usr_alex", "Alex Smith", "+15559012", "alex@imo2.app", "alex_s", "", "Using imo2!", true, false, System.currentTimeMillis() - 100000, "Online"),
            ContactEntity("usr_emma", "Emma Watson", "+15553456", "emma@imo2.app", "emma_w", "", "Do not disturb.", false, true, System.currentTimeMillis() - 72000000, "Offline") // Blocked
        )
        return NetworkResult.Success(mockContacts)
    }
}

sealed class NetworkResult<out T> {
    data class Success<out T>(val data: T) : NetworkResult<T>()
    data class Error(val message: String) : NetworkResult<Nothing>()
    object Loading : NetworkResult<Nothing>()
}

data class AuthResponse(
    val token: String,
    val user: UserEntity
)
