package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.TimeZone

class PostmasterRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.logFirestoreErrors(operation: OperationType, path: String, uid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operation, path)
            }
            throw error
        }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.GET, path, userId)
        )
    }

    fun observeGroups(userId: String): Flow<List<SocialGroup>> = flow {
        val path = "users/$userId/groups"
        emitAll(
            userDoc(userId).collection("groups")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SocialGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeConnectedAccounts(userId: String): Flow<List<ConnectedAccount>> = flow {
        val path = "users/$userId/connected_accounts"
        emitAll(
            userDoc(userId).collection("connected_accounts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ConnectedAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.platform }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observePosts(userId: String): Flow<List<SocialPost>> = flow {
        val path = "users/$userId/posts"
        emitAll(
            userDoc(userId).collection("posts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SocialPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeJobs(userId: String): Flow<List<PublishingJob>> = flow {
        val path = "users/$userId/publishing_jobs"
        emitAll(
            userDoc(userId).collection("publishing_jobs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublishingJob::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<PublishingJob> { it.queuePosition }.thenBy { it.scheduledAtMillis })
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val path = "users/$userId/notifications"
        emitAll(
            userDoc(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeAuditLogs(userId: String): Flow<List<AuditLog>> = flow {
        val path = "users/$userId/audit_logs"
        emitAll(
            userDoc(userId).collection("audit_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun ensureProfileInitialized(
        userId: String,
        displayName: String,
        email: String,
        photoUrl: String?
    ): Result<Unit> = runSafe(OperationType.WRITE, "users/$userId") {
        val uid = requireUserId()
        check(uid == userId) { "Session user mismatch." }
        val docRef = userDoc(uid)
        val snap = docRef.get().await()
        if (!snap.exists()) {
            val payload = buildNonNullMap(
                "userId" to uid,
                "displayName" to displayName.ifBlank { "Workspace User" }.take(120),
                "email" to email.ifBlank { "unknown@example.com" }.take(200),
                "photoUrl" to photoUrl?.take(1000),
                "role" to UserRole.EDITOR.name,
                "plan" to SubscriptionPlan.FREE.name,
                "timezone" to TimeZone.getDefault().id.take(80),
                "queuePaused" to false,
                "twoFactorEnabled" to false,
                "createdAt" to serverNow(),
                "updatedAt" to serverNow(),
            )
            docRef.set(payload).await()
            seedDefaultIntegrationRecords(uid)
            writeAuditLogInternal(uid, email, "WORKSPACE_INITIALIZED", "USER", uid, "Created workspace profile and platform readiness cards.")
            addNotificationInternal(
                uid,
                "Workspace Ready",
                "Add group links or configure an official Telegram Bot to begin scheduling. Facebook Groups & WhatsApp require manual confirmation where official APIs do not permit auto-posting.",
                NotificationCategory.ANNOUNCEMENT
            )
        }
    }

    private suspend fun seedDefaultIntegrationRecords(uid: String) {
        val accounts = listOf(
            "acct_telegram" to buildNonNullMap(
                "userId" to uid,
                "platform" to SocialPlatform.TELEGRAM.name,
                "accountLabel" to "Official Telegram Bot API",
                "connectionStatus" to ConnectionStatus.CONNECTION_REQUIRED.name,
                "eligibilityStatus" to "Ready for BotFather token setup",
                "capabilitiesSummary" to "Official Bot API supports sending text messages to groups where the bot is added as member/admin with chat ID configured.",
                "notes" to "Bot tokens remain strictly in runtime memory or server-side secrets — never persisted to Firestore.",
                "createdAt" to serverNow(),
                "updatedAt" to serverNow()
            ),
            "acct_facebook" to buildNonNullMap(
                "userId" to uid,
                "platform" to SocialPlatform.FACEBOOK.name,
                "accountLabel" to "Facebook Groups",
                "connectionStatus" to ConnectionStatus.API_UNSUPPORTED.name,
                "eligibilityStatus" to "Official Group Publishing Unavailable",
                "capabilitiesSummary" to FACEBOOK_UNSUPPORTED_NOTICE,
                "notes" to "No unauthorized scraping, cookie extraction, or browser automation is used.",
                "createdAt" to serverNow(),
                "updatedAt" to serverNow()
            ),
            "acct_whatsapp" to buildNonNullMap(
                "userId" to uid,
                "platform" to SocialPlatform.WHATSAPP.name,
                "accountLabel" to "WhatsApp Business Platform",
                "connectionStatus" to ConnectionStatus.MANUAL_PUBLISHING_ONLY.name,
                "eligibilityStatus" to "Business API Eligibility Required",
                "capabilitiesSummary" to WHATSAPP_POLICY_NOTICE,
                "notes" to "Use manual reminders and copy/open workflow for standard group invite links.",
                "createdAt" to serverNow(),
                "updatedAt" to serverNow()
            )
        )
        for ((docId, data) in accounts) {
            userDoc(uid).collection("connected_accounts").document(docId).set(data).await()
        }
    }

    suspend fun updateProfilePreferences(
        userId: String,
        timezone: String? = null,
        queuePaused: Boolean? = null,
        twoFactorEnabled: Boolean? = null,
        displayName: String? = null,
    ): Result<Unit> = runSafe(OperationType.UPDATE, "users/$userId") {
        val uid = requireUserId()
        check(uid == userId)
        val updates = buildNonNullMap(
            "displayName" to displayName?.trim()?.take(120),
            "timezone" to timezone?.trim()?.take(80),
            "queuePaused" to queuePaused,
            "twoFactorEnabled" to twoFactorEnabled,
            "updatedAt" to serverNow(),
        )
        userDoc(uid).update(updates).await()
    }

    suspend fun upsertGroup(
        userId: String,
        existingId: String?,
        name: String,
        platform: SocialPlatform,
        groupUrl: String,
        category: String,
        notes: String?,
        telegramChatId: String?,
        botVerified: Boolean = false,
        memberCountHint: Long? = null,
    ): Result<String> = runSafe(OperationType.WRITE, "users/$userId/groups") {
        val uid = requireUserId()
        check(uid == userId)
        val cleanName = name.trim().take(120)
        val cleanUrl = groupUrl.trim().take(500)
        val cleanCat = category.trim().ifBlank { "General" }.take(80)
        val cleanChatId = telegramChatId?.trim()?.takeIf { it.isNotBlank() }?.take(120)
        val cleanNotes = notes?.trim()?.takeIf { it.isNotBlank() }?.take(1000)
        require(cleanName.isNotBlank()) { "Group name is required." }
        require(cleanUrl.isNotBlank()) { "Group URL or link is required." }

        val (status, capability) = defaultGroupStatusForPlatform(platform, cleanChatId, botVerified)
        val col = userDoc(uid).collection("groups")
        val docRef = if (existingId.isNullOrBlank()) col.document() else col.document(existingId)

        if (existingId.isNullOrBlank()) {
            val payload = buildNonNullMap(
                "userId" to uid,
                "name" to cleanName,
                "platform" to platform.name,
                "groupUrl" to cleanUrl,
                "category" to cleanCat,
                "notes" to cleanNotes,
                "telegramChatId" to cleanChatId,
                "connectionStatus" to status.name,
                "publishingCapability" to capability.take(300),
                "botVerified" to botVerified,
                "memberCountHint" to memberCountHint,
                "createdAt" to serverNow(),
                "updatedAt" to serverNow()
            )
            docRef.set(payload).await()
            writeAuditLogInternal(uid, auth.currentUser?.email.orEmpty(), "GROUP_ADDED", "GROUP", docRef.id, "Added ${platform.displayName}: $cleanName (${status.label})")
        } else {
            val updates = buildNonNullMap(
                "name" to cleanName,
                "platform" to platform.name,
                "groupUrl" to cleanUrl,
                "category" to cleanCat,
                "notes" to cleanNotes,
                "telegramChatId" to cleanChatId,
                "connectionStatus" to status.name,
                "publishingCapability" to capability.take(300),
                "botVerified" to botVerified,
                "memberCountHint" to memberCountHint,
                "updatedAt" to serverNow()
            )
            docRef.update(updates).await()
            writeAuditLogInternal(uid, auth.currentUser?.email.orEmpty(), "GROUP_UPDATED", "GROUP", docRef.id, "Updated $cleanName (${status.label})")
        }
        docRef.id
    }

    suspend fun deleteGroup(userId: String, groupId: String, groupName: String): Result<Unit> =
        runSafe(OperationType.DELETE, "users/$userId/groups/$groupId") {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("groups").document(groupId).delete().await()
            writeAuditLogInternal(uid, auth.currentUser?.email.orEmpty(), "GROUP_REMOVED", "GROUP", groupId, "Removed group: $groupName")
        }

    suspend fun updateTelegramAccountStatus(
        userId: String,
        handleOrId: String?,
        status: ConnectionStatus,
        eligibility: String,
        capabilities: String,
        notes: String?
    ): Result<Unit> = runSafe(OperationType.UPDATE, "users/$userId/connected_accounts/acct_telegram") {
        val uid = requireUserId()
        check(uid == userId)
        val updates = buildNonNullMap(
            "handleOrId" to handleOrId?.take(120),
            "connectionStatus" to status.name,
            "eligibilityStatus" to eligibility.take(200),
            "capabilitiesSummary" to capabilities.take(500),
            "lastVerifiedAt" to if (status == ConnectionStatus.CONNECTED || status == ConnectionStatus.PUBLISHING_AVAILABLE) serverNow() else null,
            "notes" to notes?.take(1000),
            "updatedAt" to serverNow()
        )
        userDoc(uid).collection("connected_accounts").document("acct_telegram").update(updates).await()
    }

    suspend fun createPostAndJobs(
        userId: String,
        title: String?,
        content: String,
        mediaType: MediaType,
        mediaLabel: String?,
        mediaUri: String?,
        selectedGroups: List<SocialGroup>,
        recurrence: RecurrenceType,
        timezone: String,
        scheduledAtMillis: Long,
        postStatus: PostStatus,
        queueStartPosition: Long,
    ): Result<Pair<String, List<PublishingJob>>> = runSafe(OperationType.CREATE, "users/$userId/posts") {
        val uid = requireUserId()
        check(uid == userId)
        val cleanContent = content.trim().take(4000)
        require(cleanContent.isNotBlank()) { "Post text content is required." }

        val postRef = userDoc(uid).collection("posts").document()
        val platforms = selectedGroups.map { it.platform }.distinct().take(5)
        val postPayload = buildNonNullMap(
            "userId" to uid,
            "title" to title?.trim()?.takeIf { it.isNotBlank() }?.take(200),
            "content" to cleanContent,
            "mediaType" to mediaType.name,
            "mediaLabel" to mediaLabel?.take(200),
            "mediaUri" to mediaUri?.take(1000),
            "platforms" to platforms,
            "groupIds" to selectedGroups.map { it.id }.take(50),
            "groupNames" to selectedGroups.map { it.name }.take(50),
            "recurrence" to recurrence.name,
            "timezone" to timezone.ifBlank { "UTC" }.take(80),
            "scheduledAtMillis" to scheduledAtMillis,
            "status" to postStatus.name,
            "createdAt" to serverNow(),
            "updatedAt" to serverNow()
        )
        postRef.set(postPayload).await()

        val createdJobs = mutableListOf<PublishingJob>()
        if (postStatus != PostStatus.DRAFT) {
            var pos = queueStartPosition
            for (group in selectedGroups) {
                pos += 1L
                val jobRef = userDoc(uid).collection("publishing_jobs").document()
                val initialJobStatus = when {
                    group.platformEnum() == SocialPlatform.FACEBOOK -> PostStatus.MANUAL_ACTION_REQUIRED
                    group.platformEnum() == SocialPlatform.WHATSAPP -> PostStatus.MANUAL_ACTION_REQUIRED
                    group.canAttemptTelegramApi && postStatus == PostStatus.PROCESSING -> PostStatus.PROCESSING
                    group.canAttemptTelegramApi -> PostStatus.QUEUED
                    else -> PostStatus.MANUAL_ACTION_REQUIRED
                }
                val preview = cleanContent.take(500)
                val jobPayload = buildNonNullMap(
                    "userId" to uid,
                    "postId" to postRef.id,
                    "postTitle" to title?.trim()?.takeIf { it.isNotBlank() }?.take(200),
                    "postContentPreview" to preview,
                    "mediaType" to mediaType.name,
                    "platform" to group.platform,
                    "groupId" to group.id,
                    "groupName" to group.name.take(120),
                    "groupUrl" to group.groupUrl.take(500),
                    "queuePosition" to pos,
                    "scheduledAtMillis" to scheduledAtMillis,
                    "timezone" to timezone.ifBlank { "UTC" }.take(80),
                    "recurrence" to recurrence.name,
                    "status" to initialJobStatus.name,
                    "publishingSource" to PublishingSource.NONE.name,
                    "retryCount" to 0L,
                    "createdAt" to serverNow(),
                    "updatedAt" to serverNow()
                )
                jobRef.set(jobPayload).await()
                createdJobs.add(
                    PublishingJob(
                        id = jobRef.id,
                        userId = uid,
                        postId = postRef.id,
                        postTitle = title?.trim()?.takeIf { it.isNotBlank() },
                        postContentPreview = preview,
                        mediaType = mediaType.name,
                        platform = group.platform,
                        groupId = group.id,
                        groupName = group.name,
                        groupUrl = group.groupUrl,
                        queuePosition = pos,
                        scheduledAtMillis = scheduledAtMillis,
                        timezone = timezone,
                        recurrence = recurrence.name,
                        status = initialJobStatus.name,
                        publishingSource = PublishingSource.NONE.name
                    )
                )
            }
        }

        writeAuditLogInternal(
            uid,
            auth.currentUser?.email.orEmpty(),
            "POST_${postStatus.name}",
            "POST",
            postRef.id,
            "Saved post targeting ${selectedGroups.size} group(s)."
        )
        postRef.id to createdJobs
    }

    suspend fun updateJobStatus(
        userId: String,
        jobId: String,
        status: PostStatus,
        source: PublishingSource? = null,
        apiMessageId: String? = null,
        lastError: String? = null,
        retryCount: Long? = null,
        publishedAtMillis: Long? = null,
        scheduledAtMillis: Long? = null,
        queuePosition: Long? = null,
        recurrence: RecurrenceType? = null,
    ): Result<Unit> = runSafe(OperationType.UPDATE, "users/$userId/publishing_jobs/$jobId") {
        val uid = requireUserId()
        check(uid == userId)
        val updates = buildNonNullMap(
            "status" to status.name,
            "publishingSource" to source?.name,
            "apiMessageId" to apiMessageId?.take(120),
            "lastError" to lastError?.take(500),
            "retryCount" to retryCount,
            "publishedAtMillis" to publishedAtMillis,
            "scheduledAtMillis" to scheduledAtMillis,
            "queuePosition" to queuePosition,
            "recurrence" to recurrence?.name,
            "updatedAt" to serverNow()
        )
        userDoc(uid).collection("publishing_jobs").document(jobId).update(updates).await()
    }

    suspend fun deleteJob(userId: String, jobId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "users/$userId/publishing_jobs/$jobId") {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("publishing_jobs").document(jobId).delete().await()
        }

    suspend fun updatePostStatus(userId: String, postId: String, status: PostStatus): Result<Unit> =
        runSafe(OperationType.UPDATE, "users/$userId/posts/$postId") {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("posts").document(postId).update(
                mapOf("status" to status.name, "updatedAt" to serverNow())
            ).await()
        }

    suspend fun deletePost(userId: String, postId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "users/$userId/posts/$postId") {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("posts").document(postId).delete().await()
        }

    suspend fun markNotificationRead(userId: String, notificationId: String, read: Boolean): Result<Unit> =
        runSafe(OperationType.UPDATE, "users/$userId/notifications/$notificationId") {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("notifications").document(notificationId).update(
                mapOf("read" to read, "updatedAt" to serverNow())
            ).await()
        }

    suspend fun addNotification(
        userId: String,
        title: String,
        message: String,
        category: NotificationCategory
    ): Result<Unit> = runSafe(OperationType.CREATE, "users/$userId/notifications") {
        val uid = requireUserId()
        check(uid == userId)
        addNotificationInternal(uid, title, message, category)
    }

    private suspend fun addNotificationInternal(
        uid: String,
        title: String,
        message: String,
        category: NotificationCategory
    ) {
        val ref = userDoc(uid).collection("notifications").document()
        ref.set(
            buildNonNullMap(
                "userId" to uid,
                "title" to title.take(160),
                "message" to message.take(600),
                "category" to category.name,
                "read" to false,
                "createdAt" to serverNow(),
                "updatedAt" to serverNow()
            )
        ).await()
    }

    suspend fun writeAuditLog(
        userId: String,
        action: String,
        resourceType: String,
        resourceId: String?,
        details: String?
    ): Result<Unit> = runSafe(OperationType.CREATE, "users/$userId/audit_logs") {
        val uid = requireUserId()
        check(uid == userId)
        writeAuditLogInternal(uid, auth.currentUser?.email.orEmpty(), action, resourceType, resourceId, details)
    }

    private suspend fun writeAuditLogInternal(
        uid: String,
        actorEmail: String,
        action: String,
        resourceType: String,
        resourceId: String?,
        details: String?
    ) {
        val ref = userDoc(uid).collection("audit_logs").document()
        ref.set(
            buildNonNullMap(
                "userId" to uid,
                "actorEmail" to actorEmail.ifBlank { "user@postmaster.local" }.take(200),
                "action" to action.take(120),
                "resourceType" to resourceType.take(80),
                "resourceId" to resourceId?.take(128),
                "details" to details?.take(500),
                "createdAt" to serverNow()
            )
        ).await()
    }

    private suspend fun <T> runSafe(
        operation: OperationType,
        path: String,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, operation, path)
        Result.failure(e)
    }
}
