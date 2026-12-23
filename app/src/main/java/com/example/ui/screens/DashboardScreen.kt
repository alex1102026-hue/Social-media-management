package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Drafts
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppNotification
import com.example.data.AuditLog
import com.example.data.ConnectionStatus
import com.example.data.PostStatus
import com.example.data.PublishingJob
import com.example.data.PublishingSource
import com.example.data.SocialGroup
import com.example.data.SocialPlatform
import com.example.data.SocialPost
import com.example.data.UserProfile
import com.example.ui.components.DualBarPoint
import com.example.ui.components.DualSeriesBarChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.components.platformColor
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    groups: List<SocialGroup>,
    posts: List<SocialPost>,
    jobs: List<PublishingJob>,
    notifications: List<AppNotification>,
    auditLogs: List<AuditLog>,
    hasTelegramSession: Boolean,
    onCreatePost: () -> Unit,
    onAddGroup: () -> Unit,
    onConnectPlatform: () -> Unit,
    onSchedulePost: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenQueue: () -> Unit,
) {
    val apiPublished = remember(jobs) {
        jobs.count { it.statusEnum() == PostStatus.PUBLISHED_API && it.sourceEnum() == PublishingSource.API_VERIFIED }
    }
    val manualPublished = remember(jobs) {
        jobs.count { it.statusEnum() == PostStatus.PUBLISHED_MANUAL || it.sourceEnum() == PublishingSource.MANUAL_CONFIRMED }
    }
    val scheduledCount = remember(jobs) {
        jobs.count { it.statusEnum() in listOf(PostStatus.SCHEDULED, PostStatus.QUEUED, PostStatus.PROCESSING, PostStatus.MANUAL_ACTION_REQUIRED) }
    }
    val failedCount = remember(jobs) { jobs.count { it.statusEnum() == PostStatus.FAILED } }
    val draftCount = remember(posts) { posts.count { it.statusEnum() == PostStatus.DRAFT } }
    val verifiedGroupsCount = remember(groups) {
        groups.count { it.statusEnum() == ConnectionStatus.PUBLISHING_AVAILABLE }
    }
    val unreadNotifs = remember(notifications) { notifications.count { !it.read } }

    val chartPoints = remember(jobs) { buildWeeklyChartPoints(jobs) }
    val upcomingJobs = remember(jobs) {
        jobs.filter {
            it.statusEnum() in listOf(PostStatus.SCHEDULED, PostStatus.QUEUED, PostStatus.MANUAL_ACTION_REQUIRED)
        }.sortedBy { it.scheduledAtMillis }.take(4)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Header Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_network),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xEE060913),
                                    Color(0xCC0D1328),
                                    Color(0x771E1442)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "POSTMASTER PRO",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricBlue
                            )
                            Text(
                                text = "Welcome, ${profile?.displayName?.substringBefore(" ") ?: "Operator"}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("dashboard_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotifs > 0) {
                                        Badge(containerColor = VioletPurple) {
                                            Text("$unreadNotifs", color = Color.White)
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = "Notifications",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = if (profile?.queuePaused == true) "Queue Paused" else "Queue Active",
                            color = if (profile?.queuePaused == true) StatusManual else StatusSuccessApi
                        )
                        StatusPill(
                            text = if (hasTelegramSession) "TG Bot Live" else "TG Token Idle",
                            color = if (hasTelegramSession) ElectricBlue else Color(0xFF94A3B8)
                        )
                        StatusPill(
                            text = profile?.planEnum()?.label ?: "Free",
                            color = VioletPurple
                        )
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            SectionHeader(title = "Quick Actions")
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.EditNote,
                    label = "Create Post",
                    tint = VioletPurple,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_create_post"),
                    onClick = onCreatePost
                )
                QuickActionTile(
                    icon = Icons.Rounded.GroupAdd,
                    label = "Add Group",
                    tint = ElectricBlue,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_group"),
                    onClick = onAddGroup
                )
                QuickActionTile(
                    icon = Icons.Rounded.Link,
                    label = "Connect",
                    tint = StatusSuccessApi,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_connect_platform"),
                    onClick = onConnectPlatform
                )
                QuickActionTile(
                    icon = Icons.Rounded.ScheduleSend,
                    label = "Schedule",
                    tint = StatusManual,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_schedule_post"),
                    onClick = onSchedulePost
                )
            }
        }

        // KPI Grid
        item {
            SectionHeader(
                title = "Publishing Overview",
                subtitle = "API-verified deliveries and manual confirmations stay strictly separated"
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        label = "Total Posts",
                        value = "${posts.size}",
                        accent = ElectricBlue,
                        icon = Icons.Outlined.CalendarMonth,
                        footnote = "$draftCount drafts",
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Published via API",
                        value = "$apiPublished",
                        accent = StatusSuccessApi,
                        icon = Icons.Rounded.Verified,
                        footnote = "Verified response",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        label = "Manual Confirmed",
                        value = "$manualPublished",
                        accent = StatusManual,
                        icon = Icons.Outlined.TouchApp,
                        footnote = "User confirmed",
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Scheduled / Pending",
                        value = "$scheduledCount",
                        accent = StatusPurple,
                        icon = Icons.Outlined.Schedule,
                        footnote = "$failedCount failed",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        label = "Saved Groups",
                        value = "${groups.size}",
                        accent = ElectricBlue,
                        icon = Icons.Outlined.Groups,
                        footnote = "$verifiedGroupsCount API ready",
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Failed / Drafts",
                        value = "$failedCount / $draftCount",
                        accent = if (failedCount > 0) StatusDanger else StatusPurple,
                        icon = if (failedCount > 0) Icons.Outlined.ErrorOutline else Icons.Outlined.Drafts,
                        footnote = "1 verified platform",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Daily Analytics Chart
        item {
            GlassCard {
                SectionHeader(
                    title = "7-Day Activity",
                    subtitle = "No mixed or simulated publishing counts"
                )
                Spacer(Modifier.height(14.dp))
                DualSeriesBarChart(points = chartPoints)
            }
        }

        // Platform Breakdown
        item {
            GlassCard {
                SectionHeader(
                    title = "Platform Capabilities",
                    subtitle = "Honest group counts by official API support"
                )
                Spacer(Modifier.height(12.dp))
                val totalGroups = groups.size.coerceAtLeast(1)
                SocialPlatform.entries.forEach { platform ->
                    val count = groups.count { it.platformEnum() == platform }
                    val apiLabel = when (platform) {
                        SocialPlatform.TELEGRAM -> if (hasTelegramSession) "Official Bot API Active" else "Bot Token Setup Ready"
                        SocialPlatform.FACEBOOK -> "Manual Publishing Only"
                        SocialPlatform.WHATSAPP -> "API Eligibility Required"
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PlatformBadge(platform)
                                Text(
                                    text = platform.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "$count groups",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { count.toFloat() / totalGroups.toFloat() },
                            color = platformColor(platform),
                            trackColor = GlassBorder.copy(alpha = 0.3f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Text(
                            text = apiLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Upcoming Scheduled Jobs
        item {
            SectionHeader(
                title = "Upcoming Queue",
                subtitle = "Next scheduled or manual-reminder items",
                trailing = {
                    Surface(
                        color = CardNavy,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.clickable(onClick = onOpenQueue)
                    ) {
                        Text(
                            text = "View All",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            )
        }

        if (upcomingJobs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Hub,
                    title = "No upcoming jobs yet",
                    message = "Add your social group links and schedule a post to populate the queue."
                )
            }
        } else {
            items(upcomingJobs, key = { it.id }) { job ->
                GlassCard(modifier = Modifier.clickable(onClick = onOpenQueue)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlatformBadge(job.platformEnum())
                            Text(
                                text = job.groupName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusPill(
                            text = job.statusEnum().label,
                            color = postStatusColor(job.statusEnum())
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = job.postContentPreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${formatTimestamp(job.scheduledAtMillis, job.timezone)} • ${job.recurrenceEnum().label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                }
            }
        }

        // Recent Activity
        if (auditLogs.isNotEmpty()) {
            item {
                SectionHeader(title = "Recent Activity")
            }
            items(auditLogs.take(5), key = { it.id }) { log ->
                Surface(
                    color = CardNavy.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GlassBorder.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(VioletPurple.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = VioletPurple,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = log.action.replace("_", " "),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = log.details ?: log.resourceType,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        color = CardNavy,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, GlassBorder.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun buildWeeklyChartPoints(jobs: List<PublishingJob>): List<DualBarPoint> {
    val fmt = SimpleDateFormat("EEE", Locale.getDefault())
    val dayFmt = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
    val cal = Calendar.getInstance()
    val days = (6 downTo 0).map { offset ->
        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
        dayFmt.format(c.time) to fmt.format(c.time)
    }
    return days.map { (key, label) ->
        val matching = jobs.filter {
            val ts = it.publishedAtMillis ?: it.scheduledAtMillis
            ts > 0L && dayFmt.format(Date(ts)) == key
        }
        DualBarPoint(
            label = label,
            apiCount = matching.count { it.statusEnum() == PostStatus.PUBLISHED_API && it.sourceEnum() == PublishingSource.API_VERIFIED },
            manualCount = matching.count { it.statusEnum() == PostStatus.PUBLISHED_MANUAL || it.sourceEnum() == PublishingSource.MANUAL_CONFIRMED },
            failedCount = matching.count { it.statusEnum() == PostStatus.FAILED }
        )
    }
}
