package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppNotification
import com.example.data.AuditLog
import com.example.data.ConnectedAccount
import com.example.data.ConnectionStatus
import com.example.data.MediaType
import com.example.data.NotificationCategory
import com.example.data.PostStatus
import com.example.data.PostmasterRepository
import com.example.data.PublishingJob
import com.example.data.PublishingSource
import com.example.data.RecurrenceType
import com.example.data.SocialGroup
import com.example.data.SocialPlatform
import com.example.data.SocialPost
import com.example.data.TelegramBotInfo
import com.example.data.TelegramBotService
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class TelegramSessionState(
    val hasSessionToken: Boolean = false,
    val isVerifying: Boolean = false,
    val botInfo: TelegramBotInfo? = null,
    val lastVerificationMessage: String? = null,
    val lastError: String? = null,
)

class PostmasterViewModel(
    private val repository: PostmasterRepository,
    private val telegramService: TelegramBotService = TelegramBotService(),
    val currentUserId: String,
    val currentUserName: String,
    val currentUserEmail: String,
    val currentUserPhotoUrl: String?,
) : ViewModel() {

    // Bot token stays strictly in runtime memory — NEVER stored in Firestore or logs.
    private var sessionTelegramBotToken: String = ""

    private val _telegramSession = MutableStateFlow(TelegramSessionState())
    val telegramSession: StateFlow<TelegramSessionState> = _telegramSession.asStateFlow()

    private val _selectedGroupIdsForComposer = MutableStateFlow<Set<String>>(emptySet())
    val selectedGroupIdsForComposer: StateFlow<Set<String>> = _selectedGroupIdsForComposer.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).asUiState("Failed to load workspace profile")

    val groupsState: StateFlow<UiState<List<SocialGroup>>> =
        repository.observeGroups(currentUserId).asUiState("Failed to load groups")

    val accountsState: StateFlow<UiState<List<ConnectedAccount>>> =
        repository.observeConnectedAccounts(currentUserId).asUiState("Failed to load platform integrations")

    val postsState: StateFlow<UiState<List<SocialPost>>> =
        repository.observePosts(currentUserId).asUiState("Failed to load posts")

    val jobsState: StateFlow<UiState<List<PublishingJob>>> =
        repository.observeJobs(currentUserId).asUiState("Failed to load publishing queue")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId).asUiState("Failed to load notifications")

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        repository.observeAuditLogs(currentUserId).asUiState("Failed to load audit logs")

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized(
                userId = currentUserId,
                displayName = currentUserName,
                email = currentUserEmail,
                photoUrl = currentUserPhotoUrl
            ).onFailure { err ->
                emitMessage(err.message ?: "Could not initialize workspace")
            }
        }
    }

    private fun <T> Flow<T>.asUiState(defaultError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, defaultError, rootError)
                emit(UiState.Error(rootError.message ?: defaultError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private fun emitMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun setComposerSelectedGroups(ids: Set<String>) {
        _selectedGroupIdsForComposer.value = ids
    }

    fun saveGroup(
        existingId: String?,
        name: String,
        platform: SocialPlatform,
        groupUrl: String,
        category: String,
        notes: String?,
        telegramChatId: String?,
        memberCountHint: Long?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            var verified = false
            if (platform == SocialPlatform.TELEGRAM && !telegramChatId.isNullOrBlank() && sessionTelegramBotToken.isNotBlank()) {
                val chatRes = telegramService.getChat(sessionTelegramBotToken, telegramChatId)
                verified = chatRes.isSuccess
            }
            repository.upsertGroup(
                userId = currentUserId,
                existingId = existingId,
                name = name,
                platform = platform,
                groupUrl = groupUrl,
                category = category,
                notes = notes,
                telegramChatId = telegramChatId,
                botVerified = verified,
                memberCountHint = memberCountHint
            ).onSuccess {
                val statusMsg = when (platform) {
                    SocialPlatform.FACEBOOK -> "Saved Facebook group (Manual Publishing Only — official API unavailable)."
                    SocialPlatform.WHATSAPP -> "Saved WhatsApp link (Manual fallback until Business API eligible)."
                    SocialPlatform.TELEGRAM -> if (verified) "Telegram group verified & Publishing Available!" else "Telegram link saved. Verify Bot & chat ID to enable API publishing."
                }
                emitMessage(statusMsg)
                onDone()
            }.onFailure {
                emitMessage(it.message ?: "Failed to save group")
            }
            _isBusy.value = false
        }
    }

    fun deleteGroup(group: SocialGroup) {
        viewModelScope.launch {
            repository.deleteGroup(currentUserId, group.id, group.name)
                .onSuccess {
                    _selectedGroupIdsForComposer.value = _selectedGroupIdsForComposer.value - group.id
                    emitMessage("Removed ${group.name}")
                }
                .onFailure { emitMessage(it.message ?: "Failed to remove group") }
        }
    }

    fun verifyTelegramBot(tokenInput: String) {
        val token = tokenInput.trim()
        if (token.isBlank()) {
            _telegramSession.value = _telegramSession.value.copy(
                lastError = "Paste a BotFather token to test the official Telegram Bot API."
            )
            return
        }
        viewModelScope.launch {
            _telegramSession.value = _telegramSession.value.copy(
                isVerifying = true,
                lastError = null,
                lastVerificationMessage = null
            )
            telegramService.getMe(token).onSuccess { info ->
                sessionTelegramBotToken = token
                _telegramSession.value = TelegramSessionState(
                    hasSessionToken = true,
                    isVerifying = false,
                    botInfo = info,
                    lastVerificationMessage = "Verified @${info.username} via api.telegram.org/getMe",
                    lastError = null
                )
                repository.updateTelegramAccountStatus(
                    userId = currentUserId,
                    handleOrId = "@${info.username}",
                    status = ConnectionStatus.CONNECTED,
                    eligibility = "Official Bot API Verified (Session Active)",
                    capabilities = "Can send text posts to verified Telegram groups where @${info.username} is added and chat ID is configured.",
                    notes = "Token held in memory for this session only."
                )
                repository.writeAuditLog(currentUserId, "TELEGRAM_BOT_VERIFIED", "ACCOUNT", "acct_telegram", "Verified bot @${info.username}")
                emitMessage("Telegram Bot @${info.username} verified!")
            }.onFailure { err ->
                _telegramSession.value = _telegramSession.value.copy(
                    isVerifying = false,
                    lastError = err.message ?: "Verification failed"
                )
                repository.updateTelegramAccountStatus(
                    userId = currentUserId,
                    handleOrId = null,
                    status = ConnectionStatus.CONNECTION_ERROR,
                    eligibility = "Verification Failed",
                    capabilities = "Check bot token format and network access to api.telegram.org.",
                    notes = err.message
                )
                emitMessage("Bot verification failed: ${err.message}")
            }
        }
    }

    fun clearTelegramSessionToken() {
        sessionTelegramBotToken = ""
        _telegramSession.value = TelegramSessionState(
            lastVerificationMessage = "Session token cleared from memory."
        )
        viewModelScope.launch {
            repository.updateTelegramAccountStatus(
                userId = currentUserId,
                handleOrId = null,
                status = ConnectionStatus.CONNECTION_REQUIRED,
                eligibility = "Session Token Cleared",
                capabilities = "Re-enter your BotFather token to test or publish via official Telegram Bot API.",
                notes = "No bot token stored in Firestore."
            )
        }
        emitMessage("Telegram session token cleared.")
    }

    fun verifyTelegramGroup(group: SocialGroup) {
        if (sessionTelegramBotToken.isBlank()) {
            emitMessage("Verify your Telegram Bot token in Connected Accounts first.")
            return
        }
        val chatId = group.telegramChatId?.trim().orEmpty()
        if (chatId.isBlank()) {
            emitMessage("Edit this group and add its numeric Telegram chat ID (e.g. -100...).")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            telegramService.getChat(sessionTelegramBotToken, chatId).onSuccess { chatInfo ->
                repository.upsertGroup(
                    userId = currentUserId,
                    existingId = group.id,
                    name = group.name,
                    platform = SocialPlatform.TELEGRAM,
                    groupUrl = group.groupUrl,
                    category = group.category,
                    notes = group.notes,
                    telegramChatId = chatInfo.id,
                    botVerified = true,
                    memberCountHint = group.memberCountHint
                )
                repository.addNotification(
                    currentUserId,
                    "Telegram Group Verified",
                    "Official Bot API confirmed access to ${chatInfo.title} (${chatInfo.id}).",
                    NotificationCategory.CONNECTION
                )
                emitMessage("Verified ${chatInfo.title} — Publishing Available!")
            }.onFailure { err ->
                emitMessage("Cannot verify chat: ${err.message}")
            }
            _isBusy.value = false
        }
    }

    fun createPost(
        title: String?,
        content: String,
        mediaType: MediaType,
        mediaLabel: String?,
        mediaUri: String?,
        selectedGroups: List<SocialGroup>,
        recurrence: RecurrenceType,
        timezone: String,
        scheduledAtMillis: Long,
        actionMode: String, // "DRAFT", "SCHEDULE", "PUBLISH_NOW"
        onSuccess: () -> Unit = {}
    ) {
        if (content.isBlank()) {
            emitMessage("Please enter post content.")
            return
        }
        if (actionMode != "DRAFT" && selectedGroups.isEmpty()) {
            emitMessage("Select at least one target group.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val existingJobsCount = (jobsState.value as? UiState.Success)?.data?.size?.toLong() ?: 0L
            val initialPostStatus = when (actionMode) {
                "DRAFT" -> PostStatus.DRAFT
                "PUBLISH_NOW" -> PostStatus.PROCESSING
                else -> PostStatus.SCHEDULED
            }
            val result = repository.createPostAndJobs(
                userId = currentUserId,
                title = title,
                content = content,
                mediaType = mediaType,
                mediaLabel = mediaLabel,
                mediaUri = mediaUri,
                selectedGroups = selectedGroups,
                recurrence = recurrence,
                timezone = timezone,
                scheduledAtMillis = scheduledAtMillis,
                postStatus = initialPostStatus,
                queueStartPosition = existingJobsCount
            )
            result.onSuccess { (postId, createdJobs) ->
                if (actionMode == "DRAFT") {
                    emitMessage("Saved as draft.")
                } else if (actionMode == "SCHEDULE") {
                    val manualCount = createdJobs.count { it.statusEnum() == PostStatus.MANUAL_ACTION_REQUIRED }
                    val autoCount = createdJobs.size - manualCount
                    repository.addNotification(
                        currentUserId,
                        "Post Scheduled",
                        "$autoCount API-eligible job(s) queued; $manualCount marked Manual Action Required.",
                        NotificationCategory.UPCOMING
                    )
                    emitMessage("Scheduled ${createdJobs.size} destination(s). $manualCount need manual action.")
                } else {
                    // PUBLISH_NOW: genuinely invoke official Telegram Bot API only for verified Telegram groups!
                    var apiPublished = 0
                    var manualRequired = 0
                    var failedCount = 0
                    val messageText = buildString {
                        if (!title.isNullOrBlank()) {
                            append(title.trim())
                            append("\n\n")
                        }
                        append(content.trim())
                    }
                    for (job in createdJobs) {
                        val targetGroup = selectedGroups.firstOrNull { it.id == job.groupId }
                        if (targetGroup != null && targetGroup.canAttemptTelegramApi && sessionTelegramBotToken.isNotBlank()) {
                            val sendRes = telegramService.sendMessage(
                                sessionTelegramBotToken,
                                targetGroup.telegramChatId.orEmpty(),
                                messageText
                            )
                            sendRes.onSuccess { res ->
                                apiPublished++
                                repository.updateJobStatus(
                                    userId = currentUserId,
                                    jobId = job.id,
                                    status = PostStatus.PUBLISHED_API,
                                    source = PublishingSource.API_VERIFIED,
                                    apiMessageId = res.messageId,
                                    publishedAtMillis = res.dateEpochSeconds * 1000L
                                )
                                repository.addNotification(
                                    currentUserId,
                                    "Published via Telegram API",
                                    "Delivered to ${job.groupName} (message_id #${res.messageId}).",
                                    NotificationCategory.PUBLISHED
                                )
                            }.onFailure { err ->
                                failedCount++
                                repository.updateJobStatus(
                                    userId = currentUserId,
                                    jobId = job.id,
                                    status = PostStatus.FAILED,
                                    source = PublishingSource.NONE,
                                    lastError = err.message ?: "Telegram API error",
                                    retryCount = 1L
                                )
                                repository.addNotification(
                                    currentUserId,
                                    "Publishing Failed",
                                    "${job.groupName}: ${err.message}",
                                    NotificationCategory.FAILED
                                )
                            }
                        } else {
                            manualRequired++
                            repository.updateJobStatus(
                                userId = currentUserId,
                                jobId = job.id,
                                status = PostStatus.MANUAL_ACTION_REQUIRED,
                                source = PublishingSource.NONE,
                                lastError = if (targetGroup?.platformEnum() == SocialPlatform.TELEGRAM) {
                                    "Bot token not active in this session or group chat ID unverified."
                                } else {
                                    "Automatic API publishing unavailable for this platform. Use Manual Publishing Assistant."
                                }
                            )
                        }
                    }
                    val finalPostStatus = when {
                        apiPublished > 0 && failedCount == 0 && manualRequired == 0 -> PostStatus.PUBLISHED_API
                        failedCount > 0 && apiPublished == 0 -> PostStatus.FAILED
                        manualRequired > 0 -> PostStatus.MANUAL_ACTION_REQUIRED
                        else -> PostStatus.PUBLISHED_API
                    }
                    repository.updatePostStatus(currentUserId, postId, finalPostStatus)
                    emitMessage("Result: $apiPublished via API, $manualRequired manual action, $failedCount failed.")
                }
                _selectedGroupIdsForComposer.value = emptySet()
                onSuccess()
            }.onFailure {
                emitMessage(it.message ?: "Failed to create post")
            }
            _isBusy.value = false
        }
    }

    fun markJobPublishedManually(job: PublishingJob) {
        viewModelScope.launch {
            repository.updateJobStatus(
                userId = currentUserId,
                jobId = job.id,
                status = PostStatus.PUBLISHED_MANUAL,
                source = PublishingSource.MANUAL_CONFIRMED,
                publishedAtMillis = System.currentTimeMillis()
            ).onSuccess {
                repository.writeAuditLog(
                    currentUserId,
                    "JOB_MARKED_MANUAL_PUBLISHED",
                    "JOB",
                    job.id,
                    "User confirmed manual publish to ${job.groupName} (${job.platform})"
                )
                emitMessage("Marked as Published Manually (distinct from API publishing).")
            }.onFailure { emitMessage(it.message ?: "Could not update job") }
        }
    }

    fun retryJob(job: PublishingJob) {
        viewModelScope.launch {
            val groups = (groupsState.value as? UiState.Success)?.data.orEmpty()
            val targetGroup = groups.firstOrNull { it.id == job.groupId }
            if (targetGroup != null && targetGroup.canAttemptTelegramApi && sessionTelegramBotToken.isNotBlank()) {
                val sendRes = telegramService.sendMessage(
                    sessionTelegramBotToken,
                    targetGroup.telegramChatId.orEmpty(),
                    job.postContentPreview
                )
                sendRes.onSuccess { res ->
                    repository.updateJobStatus(
                        userId = currentUserId,
                        jobId = job.id,
                        status = PostStatus.PUBLISHED_API,
                        source = PublishingSource.API_VERIFIED,
                        apiMessageId = res.messageId,
                        publishedAtMillis = res.dateEpochSeconds * 1000L
                    )
                    emitMessage("Retry succeeded via Telegram API (#${res.messageId})!")
                }.onFailure { err ->
                    repository.updateJobStatus(
                        userId = currentUserId,
                        jobId = job.id,
                        status = PostStatus.FAILED,
                        lastError = err.message,
                        retryCount = job.retryCount + 1L
                    )
                    emitMessage("Retry failed: ${err.message}")
                }
            } else {
                emitMessage("Cannot auto-retry without active Telegram Bot session token & verified group. Use Manual Assistant instead.")
            }
        }
    }

    fun cancelJob(job: PublishingJob) {
        viewModelScope.launch {
            repository.updateJobStatus(
                userId = currentUserId,
                jobId = job.id,
                status = PostStatus.CANCELLED
            ).onSuccess {
                emitMessage("Cancelled job for ${job.groupName}")
            }.onFailure { emitMessage(it.message ?: "Cancel failed") }
        }
    }

    fun rescheduleJob(job: PublishingJob, newMillis: Long, recurrence: RecurrenceType) {
        viewModelScope.launch {
            repository.updateJobStatus(
                userId = currentUserId,
                jobId = job.id,
                status = if (job.platformEnum() == SocialPlatform.TELEGRAM) PostStatus.SCHEDULED else PostStatus.MANUAL_ACTION_REQUIRED,
                scheduledAtMillis = newMillis,
                recurrence = recurrence
            ).onSuccess {
                emitMessage("Rescheduled ${job.groupName}")
            }.onFailure { emitMessage(it.message ?: "Reschedule failed") }
        }
    }

    fun moveJobPosition(job: PublishingJob, delta: Int, allJobs: List<PublishingJob>) {
        val sorted = allJobs.sortedBy { it.queuePosition }
        val index = sorted.indexOfFirst { it.id == job.id }
        val targetIndex = index + delta
        if (index == -1 || targetIndex !in sorted.indices) return
        val other = sorted[targetIndex]
        viewModelScope.launch {
            repository.updateJobStatus(currentUserId, job.id, job.statusEnum(), queuePosition = other.queuePosition)
            repository.updateJobStatus(currentUserId, other.id, other.statusEnum(), queuePosition = job.queuePosition)
        }
    }

    fun toggleQueuePaused(currentPaused: Boolean) {
        viewModelScope.launch {
            repository.updateProfilePreferences(currentUserId, queuePaused = !currentPaused)
                .onSuccess {
                    emitMessage(if (!currentPaused) "Queue paused" else "Queue resumed")
                }
                .onFailure { emitMessage(it.message ?: "Failed to update queue state") }
        }
    }

    fun updateTimezone(timezone: String) {
        viewModelScope.launch {
            repository.updateProfilePreferences(currentUserId, timezone = timezone)
                .onSuccess { emitMessage("Timezone updated to $timezone") }
        }
    }

    fun toggleTwoFactorPrep(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateProfilePreferences(currentUserId, twoFactorEnabled = enabled)
                .onSuccess {
                    repository.writeAuditLog(currentUserId, "TWO_FACTOR_PREF_CHANGED", "SECURITY", currentUserId, "2FA preparation toggled to $enabled")
                    emitMessage(if (enabled) "2FA readiness enabled (configure in Firebase Console)." else "2FA readiness disabled.")
                }
        }
    }

    fun markNotificationRead(notification: AppNotification) {
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, notification.id, true)
        }
    }

    fun markAllNotificationsRead(notifications: List<AppNotification>) {
        viewModelScope.launch {
            notifications.filter { !it.read }.forEach {
                repository.markNotificationRead(currentUserId, it.id, true)
            }
            emitMessage("All notifications marked as read.")
        }
    }

    fun deleteDraftPost(post: SocialPost) {
        viewModelScope.launch {
            repository.deletePost(currentUserId, post.id)
                .onSuccess { emitMessage("Draft deleted") }
        }
    }

    private companion object {
        const val TAG = "PostmasterVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
