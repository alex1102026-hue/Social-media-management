package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.FACEBOOK_UNSUPPORTED_NOTICE
import com.example.data.MediaType
import com.example.data.RecurrenceType
import com.example.data.SocialGroup
import com.example.data.SocialPlatform
import com.example.data.WHATSAPP_POLICY_NOTICE
import com.example.ui.components.GlassCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.PolicyNoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.connectionStatusColor
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.CardNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StatusManual
import com.example.ui.theme.StatusSuccessApi
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.VioletPurple
import java.util.Calendar
import java.util.TimeZone

@Composable
fun ComposerScreen(
    groups: List<SocialGroup>,
    preselectedIds: Set<String>,
    defaultTimezone: String,
    hasTelegramSession: Boolean,
    isBusy: Boolean,
    onSubmitPost: (
        title: String?,
        content: String,
        mediaType: MediaType,
        mediaLabel: String?,
        mediaUri: String?,
        selectedGroups: List<SocialGroup>,
        recurrence: RecurrenceType,
        timezone: String,
        scheduledAtMillis: Long,
        actionMode: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onNavigateToGroups: () -> Unit,
    onNavigateToQueue: () -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var mediaType by remember { mutableStateOf(MediaType.NONE) }
    var mediaUri by remember { mutableStateOf<Uri?>(null) }
    var selectedGroupIds by remember(preselectedIds) { mutableStateOf(preselectedIds) }
    var recurrence by remember { mutableStateOf(RecurrenceType.ONCE) }
    var timezone by remember(defaultTimezone) { mutableStateOf(defaultTimezone.ifBlank { TimeZone.getDefault().id }) }
    var showTzMenu by remember { mutableStateOf(false) }
    var scheduledAtMillis by remember { mutableLongStateOf(System.currentTimeMillis() + 3600_000L) }
    var showSummaryDialog by remember { mutableStateOf<String?>(null) } // "SCHEDULE" or "PUBLISH_NOW"

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            mediaUri = uri
            mediaType = MediaType.IMAGE
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            mediaUri = uri
            mediaType = MediaType.VIDEO
        }
    }

    val selectedGroups = remember(groups, selectedGroupIds) {
        groups.filter { it.id in selectedGroupIds }
    }
    val hasFacebookSelected = selectedGroups.any { it.platformEnum() == SocialPlatform.FACEBOOK }
    val hasWhatsAppSelected = selectedGroups.any { it.platformEnum() == SocialPlatform.WHATSAPP }
    val hasUnverifiedTelegram = selectedGroups.any {
        it.platformEnum() == SocialPlatform.TELEGRAM && (!it.canAttemptTelegramApi || !hasTelegramSession)
    }

    val timezones = remember { listOf("UTC", "America/New_York", "America/Los_Angeles", "Europe/London", "Europe/Berlin", "Asia/Dubai", "Asia/Kolkata", "Asia/Tokyo", "Asia/Dhaka") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Post Composer",
                subtitle = "Create once, review platform compatibility, and schedule honestly"
            )
        }

        // Content Card
        item {
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Post Title (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("composer_title_input")
                    )
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("Post Content *") },
                        placeholder = { Text("Write your announcement, launch update, or community post...") },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth().testTag("composer_content_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${content.length} / 4000 chars",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (content.length > 4096) {
                            Text("Telegram limit exceeded", color = StatusWarning, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    // Zero-permission Android Photo Picker buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.weight(1f).testTag("pick_image_button")
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Image")
                        }
                        OutlinedButton(
                            onClick = {
                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            },
                            modifier = Modifier.weight(1f).testTag("pick_video_button")
                        ) {
                            Icon(Icons.Outlined.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Video")
                        }
                    }

                    if (mediaUri != null) {
                        Surface(
                            color = ObsidianBg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AsyncImage(
                                    model = mediaUri,
                                    contentDescription = "Selected media preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${mediaType.label} attached",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Note: Telegram Bot direct text API sends text only in this build; media is saved for manual publishing.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusWarning
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        mediaUri = null
                                        mediaType = MediaType.NONE
                                    }
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Remove media")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Destination Group Selection
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Target Groups (${selectedGroups.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = {
                            val eligible = groups.filter { it.canAttemptTelegramApi }.map { it.id }.toSet()
                            selectedGroupIds = if (eligible.isNotEmpty()) eligible else groups.map { it.id }.toSet()
                        }
                    ) {
                        Icon(Icons.Rounded.SelectAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Select Eligible")
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (groups.isEmpty()) {
                    Text(
                        text = "No saved groups yet. Add destinations in Group Manager first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onNavigateToGroups) {
                        Text("Open Group Manager")
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        groups.forEach { g ->
                            val checked = g.id in selectedGroupIds
                            Surface(
                                color = if (checked) VioletPurple.copy(alpha = 0.14f) else ObsidianBg.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (checked) VioletPurple.copy(alpha = 0.55f) else GlassBorder.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedGroupIds = if (checked) selectedGroupIds - g.id else selectedGroupIds + g.id
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { c ->
                                            selectedGroupIds = if (c) selectedGroupIds + g.id else selectedGroupIds - g.id
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = g.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        StatusPill(
                                            text = g.statusEnum().label,
                                            color = connectionStatusColor(g.statusEnum())
                                        )
                                    }
                                    PlatformBadge(g.platformEnum())
                                }
                            }
                        }
                    }
                }
            }
        }

        // Honest Compatibility Warnings
        if (hasFacebookSelected || hasWhatsAppSelected || hasUnverifiedTelegram || mediaType != MediaType.NONE) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasFacebookSelected) {
                        PolicyNoticeBanner(FACEBOOK_UNSUPPORTED_NOTICE, StatusManual)
                    }
                    if (hasWhatsAppSelected) {
                        PolicyNoticeBanner(WHATSAPP_POLICY_NOTICE, StatusManual)
                    }
                    if (hasUnverifiedTelegram) {
                        PolicyNoticeBanner(
                            "One or more selected Telegram groups lack a verified chat ID or active session Bot token. Those jobs will be marked Manual Action Required.",
                            ElectricBlue
                        )
                    }
                }
            }
        }

        // Schedule, Recurrence & Timezone
        item {
            GlassCard {
                Text(
                    text = "Schedule & Recurrence",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = scheduledAtMillis }
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    cal.set(y, m, d)
                                    scheduledAtMillis = cal.timeInMillis
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Date", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = scheduledAtMillis }
                            TimePickerDialog(
                                context,
                                { _, h, min ->
                                    cal.set(Calendar.HOUR_OF_DAY, h)
                                    cal.set(Calendar.MINUTE, min)
                                    scheduledAtMillis = cal.timeInMillis
                                },
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                true
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Time", maxLines = 1)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Scheduled for: ${formatTimestamp(scheduledAtMillis, timezone)} ($timezone)",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricBlue
                )

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RecurrenceType.entries.forEach { r ->
                        FilterChip(
                            selected = recurrence == r,
                            onClick = { recurrence = r },
                            label = { Text(r.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VioletPurple.copy(alpha = 0.25f),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showTzMenu = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Timezone: $timezone")
                }
                DropdownMenu(
                    expanded = showTzMenu,
                    onDismissRequest = { showTzMenu = false }
                ) {
                    timezones.forEach { tz ->
                        DropdownMenuItem(
                            text = { Text(tz) },
                            onClick = {
                                timezone = tz
                                showTzMenu = false
                            }
                        )
                    }
                }
            }
        }

        // Action Buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { showSummaryDialog = "PUBLISH_NOW" },
                    enabled = !isBusy && content.isNotBlank() && selectedGroups.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPurple),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("publish_now_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Publish Now (API where eligible)")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onSubmitPost(
                                title.takeIf { it.isNotBlank() },
                                content,
                                mediaType,
                                mediaUri?.lastPathSegment,
                                mediaUri?.toString(),
                                selectedGroups,
                                recurrence,
                                timezone,
                                scheduledAtMillis,
                                "DRAFT",
                                {}
                            )
                        },
                        enabled = !isBusy && content.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_draft_button")
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Draft")
                    }
                    Button(
                        onClick = { showSummaryDialog = "SCHEDULE" },
                        enabled = !isBusy && content.isNotBlank() && selectedGroups.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color(0xFF041321)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("schedule_post_button")
                    ) {
                        Icon(Icons.Rounded.ScheduleSend, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Schedule")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    showSummaryDialog?.let { mode ->
        val apiReady = selectedGroups.count { it.canAttemptTelegramApi && hasTelegramSession }
        val manualNeeded = selectedGroups.size - apiReady
        AlertDialog(
            onDismissRequest = { showSummaryDialog = null },
            containerColor = CardNavy,
            title = { Text(if (mode == "PUBLISH_NOW") "Confirm Publish Now" else "Confirm Schedule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${selectedGroups.size} destination(s) selected:",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text("• $apiReady eligible for official Telegram Bot API delivery", color = StatusSuccessApi, style = MaterialTheme.typography.bodySmall)
                    Text("• $manualNeeded marked Manual Action Required", color = StatusManual, style = MaterialTheme.typography.bodySmall)
                    Text("Schedule: ${formatTimestamp(scheduledAtMillis, timezone)} • ${recurrence.label}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSummaryDialog = null
                        onSubmitPost(
                            title.takeIf { it.isNotBlank() },
                            content,
                            mediaType,
                            mediaUri?.lastPathSegment,
                            mediaUri?.toString(),
                            selectedGroups,
                            recurrence,
                            timezone,
                            scheduledAtMillis,
                            mode,
                            onNavigateToQueue
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPurple)
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSummaryDialog = null }) { Text("Cancel") }
            }
        )
    }
}
