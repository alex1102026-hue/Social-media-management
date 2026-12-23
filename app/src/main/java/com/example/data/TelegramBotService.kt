package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class TelegramBotInfo(
    val id: Long,
    val username: String,
    val firstName: String,
    val canJoinGroups: Boolean,
)

data class TelegramChatInfo(
    val id: String,
    val title: String,
    val type: String,
)

data class TelegramSendResult(
    val messageId: String,
    val chatId: String,
    val dateEpochSeconds: Long,
)

/**
 * Direct client for the official Telegram Bot API (https://api.telegram.org).
 * Security notes:
 * - Bot tokens are never hardcoded or logged.
 * - Tokens are accepted purely at runtime and never persisted to Firestore.
 * - Production unattended scheduling should execute these calls from server-side Edge/Cloud Functions.
 */
class TelegramBotService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun getMe(botToken: String): Result<TelegramBotInfo> = withContext(Dispatchers.IO) {
        val cleanToken = botToken.trim()
        if (cleanToken.isBlank() || !cleanToken.contains(":")) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid BotFather token (format: 123456:ABC...)"))
        }
        try {
            val request = Request.Builder()
                .url("https://api.telegram.org/bot$cleanToken/getMe")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val json = JSONObject(rawBody.ifBlank { "{}" })
                if (!response.isSuccessful || !json.optBoolean("ok", false)) {
                    val desc = json.optString("description", "Telegram API rejected token (HTTP ${response.code})")
                    return@withContext Result.failure(IllegalStateException(desc))
                }
                val res = json.getJSONObject("result")
                Result.success(
                    TelegramBotInfo(
                        id = res.optLong("id", 0L),
                        username = res.optString("username", ""),
                        firstName = res.optString("first_name", "Telegram Bot"),
                        canJoinGroups = res.optBoolean("can_join_groups", true)
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(sanitizeMessage(e.message, cleanToken)))
        }
    }

    suspend fun getChat(botToken: String, chatId: String): Result<TelegramChatInfo> = withContext(Dispatchers.IO) {
        val cleanToken = botToken.trim()
        val cleanChatId = chatId.trim()
        if (cleanToken.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Telegram bot token is required for this session."))
        }
        if (cleanChatId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Target chat ID (e.g. -1001234567890 or @channelname) is required."))
        }
        try {
            val payload = JSONObject().put("chat_id", cleanChatId).toString()
            val request = Request.Builder()
                .url("https://api.telegram.org/bot$cleanToken/getChat")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val json = JSONObject(rawBody.ifBlank { "{}" })
                if (!response.isSuccessful || !json.optBoolean("ok", false)) {
                    val desc = json.optString("description", "Bot cannot access chat (HTTP ${response.code})")
                    return@withContext Result.failure(IllegalStateException(desc))
                }
                val res = json.getJSONObject("result")
                Result.success(
                    TelegramChatInfo(
                        id = res.opt("id")?.toString() ?: cleanChatId,
                        title = res.optString("title", res.optString("username", cleanChatId)),
                        type = res.optString("type", "group")
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(sanitizeMessage(e.message, cleanToken)))
        }
    }

    suspend fun sendMessage(
        botToken: String,
        chatId: String,
        text: String
    ): Result<TelegramSendResult> = withContext(Dispatchers.IO) {
        val cleanToken = botToken.trim()
        val cleanChatId = chatId.trim()
        if (cleanToken.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Configure your session Telegram Bot token in Connected Accounts first."))
        }
        if (cleanChatId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Missing Telegram target chat ID."))
        }
        if (text.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Post text cannot be empty."))
        }
        try {
            val payload = JSONObject()
                .put("chat_id", cleanChatId)
                .put("text", text.take(4096))
                .put("disable_web_page_preview", false)
                .toString()
            val request = Request.Builder()
                .url("https://api.telegram.org/bot$cleanToken/sendMessage")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val json = JSONObject(rawBody.ifBlank { "{}" })
                if (!response.isSuccessful || !json.optBoolean("ok", false)) {
                    val desc = json.optString("description", "Telegram API failed (HTTP ${response.code})")
                    return@withContext Result.failure(IllegalStateException(desc))
                }
                val res = json.getJSONObject("result")
                val messageId = res.optLong("message_id", -1L)
                if (messageId <= 0L) {
                    return@withContext Result.failure(IllegalStateException("Telegram API did not return a valid message_id."))
                }
                Result.success(
                    TelegramSendResult(
                        messageId = messageId.toString(),
                        chatId = cleanChatId,
                        dateEpochSeconds = res.optLong("date", System.currentTimeMillis() / 1000L)
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(sanitizeMessage(e.message, cleanToken)))
        }
    }

    private fun sanitizeMessage(message: String?, token: String): String {
        val raw = message ?: "Network error contacting official Telegram Bot API"
        return if (token.isNotBlank()) raw.replace(token, "[REDACTED]") else raw
    }
}
