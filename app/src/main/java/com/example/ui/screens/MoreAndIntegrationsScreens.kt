package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppNotification
import com.example.data.ConnectedAccount
import com.example.data.ConnectionStatus
import com.example.data.FACEBOOK_UNSUPPORTED_NOTICE
import com.example.data.PostStatus
import com.example.data.PublishingJob
import com.example.data.PublishingSource
import com.example.data.SocialGroup
import com.example.data.SocialPlatform
import com.example.data.SocialPost
import com.example.data.TELEGRAM_SECURITY_NOTICE
import com.example.data.WHATSAPP_POLICY_NOTICE
import com.example.ui.TelegramSessionState
import com.example.ui.components.DualBarPoint
import com.example.ui.components.DualSeriesBarChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.PolicyNoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.connectionStatusColor
import com.example.ui.components.formatTimestamp
import com.example.ui.components.postStatusColor
import com.example.ui.theme.CardNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusManual
import com.example.ui.theme.StatusPurple
import com.example.ui.theme.StatusSuccessApi
import com.example.ui.theme.VioletPurple

@Composable
fun MoreHubScreen(
    unreadNotifications: Int,
    onNavigate: (String) -> Unit
) {
    val sections = listOf(
        Triple("connected_accounts", "Connected Accounts", "Official Telegram Bot setup, FB & WA eligibility"),
        Triple("calendar", "Calendar & Scheduler", "Monthly grid view of scheduled & manual reminders"),
        Triple("history", "Post History & Drafts", "Verified API deliveries vs manual confirmations"),
        Triple("analytics", "Analytics", "Success rate, platform stats & activity charts"),
        Triple("notifications", "Notifications ($unreadNotifications unread)", "Publishing outcomes, reminders & security alerts"),
        Triple("guide", "Platform Integration Guide", "Official API policies and setup instructions"),
        Triple("admin", "Super Admin Console", "RBAC roles, subscriptions, queue health & logs"),
        Triple("security", "Security Center & Audit Logs", "2FA preparation, session & immutable logs"),
        Triple("settings", "Workspace Settings", "Profile, timezone preferences & sign out"),
    )
    val icons = listOf(
        Icons.Outlined.Hub,
        Icons.Outlined.CalendarMonth,
        Icons.Outlined.History,
        Icons.Outlined.Analytics,
        Icons.Outlined.Notifications,
        Icons.Outlined.MenuBook,
        Icons.Outlined.AdminPanelSettings,
        Icons.Outlined.Security,
        Icons.Outlined.Settings,
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = "Command Center",
                subtitle = "Integrations, analytics, governance & settings"
            )
            Spacer(Modifier.height(6.dp))
        }

        items(sections.indices.toList()) { idx ->
            val (route, title, subtitle) = sections[idx]
            Surface(
                color = CardNavy,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, GlassBorder.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(route) }
                    .testTag("more_nav_$route")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(VioletPurple.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icons[idx],
                            contentDescription = title,
                            tint = ElectricBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun ConnectedAccountsScreen(
    accounts: List<ConnectedAccount>,
    telegramSession: TelegramSessionState,
    onVerifyTelegramBot: (String) -> Unit,
    onClearTelegramToken: () -> Unit,
) {
    var botTokenInput by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Connected Accounts",
                subtitle = "Genuine API verification with zero secret leakage"
            )
        }

        // Official Telegram Bot API Setup Card
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlatformBadge(SocialPlatform.TELEGRAM)
                        Text("Official Telegram Bot API", style = MaterialTheme.typography.titleMedium)
                    }
                    StatusPill(
                        text = if (telegramSession.hasSessionToken) "Bot Verified" else "Setup Required",
                        color = if (telegramSession.hasSessionToken) StatusSuccessApi else StatusManual
                    )
                }

                Spacer(Modifier.height(10.dp))
                PolicyNoticeBanner(TELEGRAM_SECURITY_NOTICE, ElectricBlue)
                Spacer(Modifier.height(12.dp))

                if (telegramSession.botInfo != null) {
                    Surface(
                        color = StatusSuccessApi.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusSuccessApi.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = StatusSuccessApi)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "@${telegramSession.botInfo.username} (${telegramSession.botInfo.firstName})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StatusSuccessApi
                                )
                                Text(
                                    "ID: ${telegramSession.botInfo.id} • Can join groups: ${telegramSession.botInfo.canJoinGroups}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                OutlinedTextField(
                    value = botTokenInput,
                    onValueChange = { botTokenInput = it },
                    label = { Text("Session BotFather Token (memory only)") },
                    leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showToken = !showToken }) {
                            Icon(
                                if (showToken) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = "Toggle token visibility"
                            )
                        }
                    },
                    visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("telegram_token_input")
                )

                if (!telegramSession.lastError.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = telegramSession.lastError,
                        color = StatusDanger,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (!telegramSession.lastVerificationMessage.isNullOrBlank() && telegramSession.lastError == null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = telegramSession.lastVerificationMessage,
                        color = StatusSuccessApi,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onVerifyTelegramBot(botTokenInput) },
                        enabled = !telegramSession.isVerifying && botTokenInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPurple),
                        modifier = Modifier.weight(1f).testTag("verify_telegram_bot_button")
                    ) {
                        if (telegramSession.isVerifying) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Test Connection")
                        }
                    }
                    if (telegramSession.hasSessionToken) {
                        OutlinedButton(onClick = {
                            botTokenInput = ""
                            onClearTelegramToken()
                        }) {
                            Text("Clear Token")
                        }
                    }
                }
            }
        }

        // Facebook Groups Honest Status
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PlatformBadge(SocialPlatform.FACEBOOK)
                        Text("Facebook Groups", style = MaterialTheme.typography.titleMedium)
                    }
                    StatusPill("API Unsupported", StatusDanger)
                }
                Spacer(Modifier.height(10.dp))
                PolicyNoticeBanner(FACEBOOK_UNSUPPORTED_NOTICE, StatusManual)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Supported workflow: save group URLs, organize categories, compose content, schedule reminders, copy post, open group, and confirm manual publishing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // WhatsApp Business Honest Status
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PlatformBadge(SocialPlatform.WHATSAPP)
                        Text("WhatsApp Business", style = MaterialTheme.typography.titleMedium)
                    }
                    StatusPill("Eligibility Required", StatusManual)
                }
                Spacer(Modifier.height(10.dp))
                PolicyNoticeBanner(WHATSAPP_POLICY_NOTICE, StatusManual)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Setup checklist: Verified Meta Business account → WhatsApp Business Platform API approval → Official template/group eligibility verification. Until enabled, ordinary group links remain Manual Publishing Only.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (accounts.isNotEmpty()) {
            item { SectionHeader("Saved Integration Records") }
            items(accounts, key = { it.id }) { acct ->
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(acct.accountLabel, style = MaterialTheme.typography.titleSmall)
                        StatusPill(
                            acct.statusEnum().label,
                            connectionStatusColor(acct.statusEnum())
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        acct.eligibilityStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                    if (!acct.handleOrId.isNullOrBlank()) {
                        Text("Handle: ${acct.handleOrId}", style = MaterialTheme.typography.labelSmall, color = StatusSuccessApi)
                    }
                }
            }
        }
    }
}

@Composable
fun PostHistoryScreen(
    posts: List<SocialPost>,
    jobs: List<PublishingJob>,
    onDeleteDraft: (SocialPost) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Post History & Drafts",
                subtitle = "Verified API publications are strictly separated from manual confirmations"
            )
        }
        val drafts = posts.filter { it.statusEnum() == PostStatus.DRAFT }
        if (drafts.isNotEmpty()) {
            item { SectionHeader("Saved Drafts (${drafts.size})") }
            items(drafts, key = { it.id }) { draft ->
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill("Draft", StatusPurple)
                        IconButton(onClick = { onDeleteDraft(draft) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete draft", tint = StatusDanger)
                        }
                    }
                    if (!draft.title.isNullOrBlank()) {
                        Text(draft.title, style = MaterialTheme.typography.titleSmall)
                    }
                    Text(draft.content, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        val completed = jobs.filter {
            it.statusEnum() in listOf(PostStatus.PUBLISHED_API, PostStatus.PUBLISHED_MANUAL, PostStatus.FAILED, PostStatus.CANCELLED)
        }
        item { SectionHeader("Delivery Log (${completed.size})") }
        if (completed.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.History,
                    title = "No delivery history yet",
                    message = "Published API deliveries, manually confirmed posts, and failed attempts will appear here."
                )
            }
        } else {
            items(completed, key = { it.id }) { job ->
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlatformBadge(job.platformEnum())
                        StatusPill(job.statusEnum().label, postStatusColor(job.statusEnum()))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(job.groupName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (job.sourceEnum() == PublishingSource.API_VERIFIED) {
                            "Source: Official Telegram API (message_id #${job.apiMessageId ?: "?"})"
                        } else if (job.sourceEnum() == PublishingSource.MANUAL_CONFIRMED) {
                            "Source: Marked Published Manually by user"
                        } else {
                            "Error: ${job.lastError ?: "—"}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (job.sourceEnum() == PublishingSource.API_VERIFIED) StatusSuccessApi else StatusManual
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(job.postContentPreview, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun AnalyticsScreen(
    groups: List<SocialGroup>,
    posts: List<SocialPost>,
    jobs: List<PublishingJob>,
) {
    val apiCount = jobs.count { it.statusEnum() == PostStatus.PUBLISHED_API && it.sourceEnum() == PublishingSource.API_VERIFIED }
    val manualCount = jobs.count { it.statusEnum() == PostStatus.PUBLISHED_MANUAL || it.sourceEnum() == PublishingSource.MANUAL_CONFIRMED }
    val failedCount = jobs.count { it.statusEnum() == PostStatus.FAILED }
    val apiAttempts = apiCount + failedCount
    val apiSuccessRate = if (apiAttempts > 0) "${(apiCount * 100) / apiAttempts}%" else "—"

    val platformPoints = SocialPlatform.entries.map { p ->
        DualBarPoint(
            label = p.shortLabel,
            apiCount = jobs.count { it.platformEnum() == p && it.statusEnum() == PostStatus.PUBLISHED_API },
            manualCount = jobs.count { it.platformEnum() == p && it.statusEnum() == PostStatus.PUBLISHED_MANUAL },
            failedCount = jobs.count { it.platformEnum() == p && it.statusEnum() == PostStatus.FAILED }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Analytics",
                subtitle = "Zero inflated metrics — API verified vs manual confirmed"
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard("API Verified", "$apiCount", StatusSuccessApi, Icons.Rounded.Verified, Modifier.weight(1f))
                KpiMetricCard("Manual Confirmed", "$manualCount", StatusManual, Icons.Rounded.CheckCircle, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard("API Success Rate", apiSuccessRate, ElectricBlue, Icons.Outlined.Analytics, Modifier.weight(1f))
                KpiMetricCard("Saved Groups", "${groups.size}", VioletPurple, Icons.Outlined.Hub, Modifier.weight(1f))
            }
        }
        item {
            GlassCard {
                SectionHeader("Platform Breakdown", "Per-platform verified vs manual deliveries")
                Spacer(Modifier.height(12.dp))
                DualSeriesBarChart(points = platformPoints)
            }
        }
        item {
            GlassCard {
                SectionHeader("Transparency Summary")
                Spacer(Modifier.height(6.dp))
                Text("• Total Posts Authored: ${posts.size}", style = MaterialTheme.typography.bodySmall)
                Text("• Total Jobs Queued/Tracked: ${jobs.size}", style = MaterialTheme.typography.bodySmall)
                Text("• Failed API Attempts: $failedCount", style = MaterialTheme.typography.bodySmall, color = if (failedCount > 0) StatusDanger else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onMarkRead: (AppNotification) -> Unit,
    onMarkAllRead: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = "Notifications",
                subtitle = "${notifications.count { !it.read }} unread",
                trailing = {
                    if (notifications.any { !it.read }) {
                        OutlinedButton(onClick = onMarkAllRead) {
                            Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Read All")
                        }
                    }
                }
            )
        }
        if (notifications.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Notifications,
                    title = "All caught up",
                    message = "Publishing confirmations, manual reminders, and security events appear here."
                )
            }
        } else {
            items(notifications, key = { it.id }) { n ->
                GlassCard(
                    modifier = Modifier.clickable { if (!n.read) onMarkRead(n) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = n.categoryEnum().label,
                            color = if (!n.read) ElectricBlue else Color(0xFF94A3B8)
                        )
                        if (!n.read) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(VioletPurple)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(n.title, style = MaterialTheme.typography.titleSmall)
                    Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
