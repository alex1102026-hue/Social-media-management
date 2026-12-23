package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Queue
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PostStatus
import com.example.data.PublishingJob
import com.example.data.PublishingSource
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.PolicyNoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDateOnly
import com.example.ui.components.formatTimestamp
import com.example.ui.components.postStatusColor
import com.example.ui.theme.CardNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusManual
import com.example.ui.theme.StatusSuccessApi
import com.example.ui.theme.VioletPurple
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun QueueScreen(
    jobs: List<PublishingJob>,
    queuePaused: Boolean,
    onTogglePause: () -> Unit,
    onMarkManualPublished: (PublishingJob) -> Unit,
    onRetryJob: (PublishingJob) -> Unit,
    onCancelJob: (PublishingJob) -> Unit,
    onRescheduleJob: (PublishingJob, Long) -> Unit,
    onMoveJob: (PublishingJob, Int) -> Unit,
    onCopiedFeedback: (String) -> Unit,
) {
    val context = LocalContext.current
    var filterTab by remember { mutableIntStateOf(0) } // 0=Active, 1=Manual Assistant, 2=Failed, 3=All

    val activeJobs = remember(jobs) {
        jobs.filter {
            it.statusEnum() in listOf(
                PostStatus.SCHEDULED,
                PostStatus.QUEUED,
                PostStatus.PROCESSING,
                PostStatus.MANUAL_ACTION_REQUIRED
            )
        }
    }
    val manualJobs = remember(jobs) { jobs.filter { it.statusEnum() == PostStatus.MANUAL_ACTION_REQUIRED } }
    val failedJobs = remember(jobs) { jobs.filter { it.statusEnum() == PostStatus.FAILED } }

    val displayed = when (filterTab) {
        0 -> activeJobs
        1 -> manualJobs
        2 -> failedJobs
        else -> jobs
    }.sortedBy { it.queuePosition }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Post Queue & Assistant",
                subtitle = "Manage queue order, retries, and manual group publishing",
                trailing = {
                    Button(
                        onClick = onTogglePause,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (queuePaused) StatusSuccessApi else StatusManual,
                            contentColor = Color(0xFF060913)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("toggle_queue_pause_button")
                    ) {
                        Icon(
                            imageVector = if (queuePaused) Icons.Outlined.PlayCircle else Icons.Outlined.PauseCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (queuePaused) "Resume" else "Pause", style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        item {
            PolicyNoticeBanner(
                "Unattended background scheduling requires a server-side worker (e.g. Cloud Functions/Cron). This client records real schedules and executes official Telegram Bot API calls immediately when requested.",
                ElectricBlue
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    "Queue (${activeJobs.size})",
                    "Manual (${manualJobs.size})",
                    "Failed (${failedJobs.size})",
                    "All (${jobs.size})"
                )
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = filterTab == idx,
                        onClick = { filterTab = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VioletPurple.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        if (displayed.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Queue,
                    title = "No jobs in this view",
                    message = "Scheduled posts and manual publishing reminders appear here with full audit tracking."
                )
            }
        } else {
            items(displayed, key = { it.id }) { job ->
                val status = job.statusEnum()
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
                            Surface(
                                color = ObsidianBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                Text(
                                    text = "#${job.queuePosition}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricBlue,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            PlatformBadge(job.platformEnum())
                            Text(
                                text = job.groupName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(status.label, postStatusColor(status))
                        if (job.sourceEnum() == PublishingSource.API_VERIFIED) {
                            StatusPill("Verified API #${job.apiMessageId.orEmpty()}", StatusSuccessApi)
                        } else if (job.sourceEnum() == PublishingSource.MANUAL_CONFIRMED) {
                            StatusPill("Manual Confirmed", StatusManual)
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = job.postContentPreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!job.lastError.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Note: ${job.lastError}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (status == PostStatus.FAILED) StatusDanger else StatusManual
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${formatTimestamp(job.scheduledAtMillis, job.timezone)} • ${job.recurrenceEnum().label} • Retries: ${job.retryCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(10.dp))

                    // Manual Publishing Assistant Controls
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Post Content", job.postContentPreview))
                                onCopiedFeedback("Post content copied to clipboard.")
                            }
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy Post", style = MaterialTheme.typography.labelSmall)
                        }

                        if (job.groupUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val url = if (job.groupUrl.startsWith("http")) job.groupUrl else "https://${job.groupUrl}"
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Open Group", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        if (status == PostStatus.MANUAL_ACTION_REQUIRED || status == PostStatus.SCHEDULED) {
                            Button(
                                onClick = { onMarkManualPublished(job) },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusManual, contentColor = Color(0xFF060913)),
                                modifier = Modifier.testTag("mark_manual_published_${job.id}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Mark Published", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        if (status == PostStatus.FAILED) {
                            Button(
                                onClick = { onRetryJob(job) },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color(0xFF041321))
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Retry API", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    // Queue Management Actions (reorder / reschedule / cancel)
                    if (status in listOf(PostStatus.SCHEDULED, PostStatus.QUEUED, PostStatus.MANUAL_ACTION_REQUIRED)) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onMoveJob(job, -1) }) {
                                Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", tint = ElectricBlue)
                            }
                            IconButton(onClick = { onMoveJob(job, 1) }) {
                                Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", tint = ElectricBlue)
                            }
                            IconButton(
                                onClick = {
                                    val cal = Calendar.getInstance().apply { timeInMillis = if (job.scheduledAtMillis > 0L) job.scheduledAtMillis else System.currentTimeMillis() }
                                    DatePickerDialog(
                                        context,
                                        { _, y, m, d ->
                                            cal.set(y, m, d)
                                            TimePickerDialog(
                                                context,
                                                { _, h, min ->
                                                    cal.set(Calendar.HOUR_OF_DAY, h)
                                                    cal.set(Calendar.MINUTE, min)
                                                    onRescheduleJob(job, cal.timeInMillis)
                                                },
                                                cal.get(Calendar.HOUR_OF_DAY),
                                                cal.get(Calendar.MINUTE),
                                                true
                                            ).show()
                                        },
                                        cal.get(Calendar.YEAR),
                                        cal.get(Calendar.MONTH),
                                        cal.get(Calendar.DAY_OF_MONTH)
                                    ).show()
                                }
                            ) {
                                Icon(Icons.Outlined.Schedule, contentDescription = "Reschedule", tint = VioletPurple)
                            }
                            IconButton(onClick = { onCancelJob(job) }) {
                                Icon(Icons.Outlined.Cancel, contentDescription = "Cancel job", tint = StatusDanger)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
fun CalendarSchedulerScreen(
    jobs: List<PublishingJob>,
    onOpenQueue: () -> Unit,
    onCreatePost: () -> Unit,
) {
    val today = remember { Calendar.getInstance() }
    val monthLabel = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(today.time) }
    val daysInMonth = remember { today.getActualMaximum(Calendar.DAY_OF_MONTH) }
    var selectedDay by remember { mutableStateOf(today.get(Calendar.DAY_OF_MONTH)) }

    val jobsByDay = remember(jobs) {
        val cal = Calendar.getInstance()
        jobs.filter { it.scheduledAtMillis > 0L }.groupBy {
            cal.timeInMillis = it.scheduledAtMillis
            cal.get(Calendar.DAY_OF_MONTH)
        }
    }
    val selectedJobs = jobsByDay[selectedDay].orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Calendar & Scheduler",
                subtitle = monthLabel,
                trailing = {
                    Button(
                        onClick = onCreatePost,
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPurple)
                    ) {
                        Text("New Post")
                    }
                }
            )
        }

        item {
            GlassCard {
                val weekdays = listOf("S", "M", "T", "W", "T", "F", "S")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    weekdays.forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                val firstDayOffset = remember {
                    Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }.get(Calendar.DAY_OF_WEEK) - 1
                }
                val totalCells = firstDayOffset + daysInMonth
                val rows = (totalCells + 6) / 7

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - firstDayOffset + 1
                                if (dayNum in 1..daysInMonth) {
                                    val count = jobsByDay[dayNum]?.size ?: 0
                                    val isSelected = dayNum == selectedDay
                                    Surface(
                                        color = if (isSelected) VioletPurple else ObsidianBg.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (count > 0) ElectricBlue.copy(alpha = 0.7f) else GlassBorder.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clickable { selectedDay = dayNum }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = "$dayNum",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    ),
                                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (count > 0) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isSelected) Color.White else ElectricBlue)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Day $selectedDay Schedule",
                subtitle = "${selectedJobs.size} job(s)"
            )
        }

        if (selectedJobs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.CalendarMonth,
                    title = "Nothing scheduled for day $selectedDay",
                    message = "Select another highlighted date or schedule a new post."
                )
            }
        } else {
            items(selectedJobs, key = { it.id }) { job ->
                GlassCard(modifier = Modifier.clickable(onClick = onOpenQueue)) {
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
                        job.postContentPreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${formatDateOnly(job.scheduledAtMillis)} • ${formatTimestamp(job.scheduledAtMillis, job.timezone)} • ${job.recurrenceEnum().label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}
