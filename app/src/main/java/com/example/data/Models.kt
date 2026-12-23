package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SocialPlatform(val displayName: String, val shortLabel: String) {
    TELEGRAM("Telegram Groups", "TG"),
    FACEBOOK("Facebook Groups", "FB"),
    WHATSAPP("WhatsApp Business", "WA");

    companion object {
        fun safeValueOf(raw: String?): SocialPlatform =
            entries.firstOrNull { it.name == raw } ?: TELEGRAM
    }
}

enum class ConnectionStatus(val label: String) {
    LINK_ADDED("Link Added"),
    NOT_CONNECTED("Not Connected"),
    CONNECTION_REQUIRED("Connection Required"),
    CONNECTED("Connected"),
    API_UNSUPPORTED("API Unsupported"),
    PERMISSION_REQUIRED("Permission Required"),
    PUBLISHING_AVAILABLE("Publishing Available"),
    MANUAL_PUBLISHING_ONLY("Manual Publishing Only"),
    CONNECTION_ERROR("Connection Error");

    companion object {
        fun safeValueOf(raw: String?): ConnectionStatus =
            entries.firstOrNull { it.name == raw } ?: LINK_ADDED
    }
}

enum class PostStatus(val label: String) {
    DRAFT("Draft"),
    SCHEDULED("Scheduled"),
    QUEUED("Queued"),
    PROCESSING("Processing"),
    PUBLISHED_API("Published via API"),
    PUBLISHED_MANUAL("Marked Published Manually"),
    FAILED("Failed"),
    MANUAL_ACTION_REQUIRED("Manual Action Required"),
    UNSUPPORTED("Unsupported"),
    CANCELLED("Cancelled");

    companion object {
        fun safeValueOf(raw: String?): PostStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class PublishingSource(val label: String) {
    NONE("Pending"),
    API_VERIFIED("Verified API Response"),
    MANUAL_CONFIRMED("User Confirmed Manually");

    companion object {
        fun safeValueOf(raw: String?): PublishingSource =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class RecurrenceType(val label: String) {
    ONCE("One-time"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly");

    companion object {
        fun safeValueOf(raw: String?): RecurrenceType =
            entries.firstOrNull { it.name == raw } ?: ONCE
    }
}

enum class MediaType(val label: String) {
    NONE("Text Only"),
    IMAGE("Image"),
    VIDEO("Video");

    companion object {
        fun safeValueOf(raw: String?): MediaType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class UserRole(val label: String, val summary: String) {
    SUPER_ADMIN("Super Admin", "Full platform governance, billing, RBAC, and system config"),
    ADMIN("Admin", "Manage users, integrations, failed jobs, and workspace settings"),
    MODERATOR("Moderator", "Review queue, handle manual reminders, and pause publishing"),
    EDITOR("Editor", "Create posts, manage groups, schedule and publish permitted targets"),
    VIEWER("Viewer", "Read-only access to dashboard, calendar, history, and analytics");

    companion object {
        fun safeValueOf(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: EDITOR
    }
}

enum class SubscriptionPlan(
    val label: String,
    val priceDisplay: String,
    val groupLimit: String,
    val scheduledLimit: String,
    val seatLimit: String
) {
    FREE("Free", "$0 / mo", "5 groups", "10 scheduled posts", "1 seat"),
    BASIC("Basic", "$19 / mo", "25 groups", "100 scheduled posts", "3 seats"),
    PRO("Pro", "$49 / mo", "150 groups", "1,000 scheduled posts", "10 seats"),
    ENTERPRISE("Enterprise", "$149 / mo", "Unlimited", "Unlimited", "Custom seats");

    companion object {
        fun safeValueOf(raw: String?): SubscriptionPlan =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class NotificationCategory(val label: String) {
    UPCOMING("Upcoming"),
    PUBLISHED("Published"),
    FAILED("Failed"),
    CONNECTION("Connection"),
    PERMISSION("Permission"),
    MANUAL_REMINDER("Manual Reminder"),
    SECURITY("Security"),
    ANNOUNCEMENT("Announcement");

    companion object {
        fun safeValueOf(raw: String?): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: UPCOMING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val role: String = UserRole.EDITOR.name,
    val plan: String = SubscriptionPlan.FREE.name,
    val timezone: String = "UTC",
    val queuePaused: Boolean = false,
    val twoFactorEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun roleEnum(): UserRole = UserRole.safeValueOf(role)
    fun planEnum(): SubscriptionPlan = SubscriptionPlan.safeValueOf(plan)
}

@Keep
@IgnoreExtraProperties
data class SocialGroup(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val platform: String = SocialPlatform.TELEGRAM.name,
    val groupUrl: String = "",
    val category: String = "General",
    val notes: String? = null,
    val telegramChatId: String? = null,
    val connectionStatus: String = ConnectionStatus.LINK_ADDED.name,
    val publishingCapability: String = "",
    val botVerified: Boolean = false,
    val memberCountHint: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun platformEnum(): SocialPlatform = SocialPlatform.safeValueOf(platform)
    fun statusEnum(): ConnectionStatus = ConnectionStatus.safeValueOf(connectionStatus)
    val canAttemptTelegramApi: Boolean
        get() = platformEnum() == SocialPlatform.TELEGRAM &&
            botVerified &&
            !telegramChatId.isNullOrBlank() &&
            statusEnum() == ConnectionStatus.PUBLISHING_AVAILABLE
}

@Keep
@IgnoreExtraProperties
data class ConnectedAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val platform: String = SocialPlatform.TELEGRAM.name,
    val accountLabel: String = "",
    val handleOrId: String? = null,
    val connectionStatus: String = ConnectionStatus.NOT_CONNECTED.name,
    val eligibilityStatus: String = "",
    val capabilitiesSummary: String = "",
    val lastVerifiedAt: Timestamp? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun platformEnum(): SocialPlatform = SocialPlatform.safeValueOf(platform)
    fun statusEnum(): ConnectionStatus = ConnectionStatus.safeValueOf(connectionStatus)
}

@Keep
@IgnoreExtraProperties
data class SocialPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String? = null,
    val content: String = "",
    val mediaType: String = MediaType.NONE.name,
    val mediaLabel: String? = null,
    val mediaUri: String? = null,
    val platforms: List<String> = emptyList(),
    val groupIds: List<String> = emptyList(),
    val groupNames: List<String> = emptyList(),
    val recurrence: String = RecurrenceType.ONCE.name,
    val timezone: String = "UTC",
    val scheduledAtMillis: Long? = null,
    val status: String = PostStatus.DRAFT.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun statusEnum(): PostStatus = PostStatus.safeValueOf(status)
    fun recurrenceEnum(): RecurrenceType = RecurrenceType.safeValueOf(recurrence)
    fun mediaTypeEnum(): MediaType = MediaType.safeValueOf(mediaType)
}

@Keep
@IgnoreExtraProperties
data class PublishingJob(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val postTitle: String? = null,
    val postContentPreview: String = "",
    val mediaType: String = MediaType.NONE.name,
    val platform: String = SocialPlatform.TELEGRAM.name,
    val groupId: String = "",
    val groupName: String = "",
    val groupUrl: String = "",
    val queuePosition: Long = 0L,
    val scheduledAtMillis: Long = 0L,
    val timezone: String = "UTC",
    val recurrence: String = RecurrenceType.ONCE.name,
    val status: String = PostStatus.SCHEDULED.name,
    val publishingSource: String = PublishingSource.NONE.name,
    val apiMessageId: String? = null,
    val lastError: String? = null,
    val retryCount: Long = 0L,
    val publishedAtMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun platformEnum(): SocialPlatform = SocialPlatform.safeValueOf(platform)
    fun statusEnum(): PostStatus = PostStatus.safeValueOf(status)
    fun sourceEnum(): PublishingSource = PublishingSource.safeValueOf(publishingSource)
    fun recurrenceEnum(): RecurrenceType = RecurrenceType.safeValueOf(recurrence)
    fun mediaTypeEnum(): MediaType = MediaType.safeValueOf(mediaType)
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = NotificationCategory.UPCOMING.name,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun categoryEnum(): NotificationCategory = NotificationCategory.safeValueOf(category)
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val resourceType: String = "",
    val resourceId: String? = null,
    val details: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

fun serverNow(): Any = FieldValue.serverTimestamp()

fun defaultGroupStatusForPlatform(platform: SocialPlatform, chatId: String?, botVerified: Boolean): Pair<ConnectionStatus, String> {
    return when (platform) {
        SocialPlatform.FACEBOOK -> ConnectionStatus.API_UNSUPPORTED to
            "Automatic Facebook Group publishing is not currently supported through the available official integration. You can schedule a reminder and publish manually."
        SocialPlatform.WHATSAPP -> ConnectionStatus.MANUAL_PUBLISHING_ONLY to
            "Ordinary WhatsApp group invite links do not support automatic posting. Official WhatsApp Business API eligibility required."
        SocialPlatform.TELEGRAM -> {
            if (botVerified && !chatId.isNullOrBlank()) {
                ConnectionStatus.PUBLISHING_AVAILABLE to
                    "Verified Telegram Bot connected to target chat ID. Supports official API text publishing."
            } else if (!chatId.isNullOrBlank()) {
                ConnectionStatus.PERMISSION_REQUIRED to
                    "Target chat ID saved. Verify bot membership and posting permissions via official Telegram API before publishing."
            } else {
                ConnectionStatus.CONNECTION_REQUIRED to
                    "A Telegram invite link alone does not grant posting permission. Add your bot to the group and configure its chat ID."
            }
        }
    }
}

fun buildNonNullMap(vararg pairs: Pair<String, Any?>): Map<String, Any> {
    val result = LinkedHashMap<String, Any>()
    for ((k, v) in pairs) {
        if (v != null) result[k] = v
    }
    return result
}

const val FACEBOOK_UNSUPPORTED_NOTICE =
    "Automatic Facebook Group publishing is not currently supported through the available official integration. You can schedule a reminder and publish manually."

const val WHATSAPP_POLICY_NOTICE =
    "Ordinary WhatsApp group invite links cannot be used for automated posting. Only eligible official WhatsApp Business Platform API accounts can use supported business messaging workflows."

const val TELEGRAM_SECURITY_NOTICE =
    "Bot tokens are kept strictly in runtime memory for this session and are never saved to Firestore or exposed in source code. For unattended background scheduling, deploy server-side secret storage (Cloud Functions / Edge Functions)."
