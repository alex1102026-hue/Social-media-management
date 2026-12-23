package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FACEBOOK_UNSUPPORTED_NOTICE
import com.example.data.SocialGroup
import com.example.data.SocialPlatform
import com.example.data.WHATSAPP_POLICY_NOTICE
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.PolicyNoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.connectionStatusColor
import com.example.ui.theme.CardNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusManual
import com.example.ui.theme.StatusSuccessApi
import com.example.ui.theme.VioletPurple

@Composable
fun GroupsScreen(
    groups: List<SocialGroup>,
    selectedIds: Set<String>,
    hasTelegramSession: Boolean,
    onSelectionChange: (Set<String>) -> Unit,
    onSaveGroup: (
        existingId: String?,
        name: String,
        platform: SocialPlatform,
        groupUrl: String,
        category: String,
        notes: String?,
        telegramChatId: String?,
        memberCountHint: Long?,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteGroup: (SocialGroup) -> Unit,
    onVerifyTelegramGroup: (SocialGroup) -> Unit,
    onComposeWithSelected: () -> Unit,
    initialOpenAddDialog: Boolean = false,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var filterPlatform by remember { mutableStateOf<SocialPlatform?>(null) }
    var showEditor by remember { mutableStateOf(initialOpenAddDialog) }
    var editingGroup by remember { mutableStateOf<SocialGroup?>(null) }
    var deleteCandidate by remember { mutableStateOf<SocialGroup?>(null) }

    val filteredGroups = remember(groups, searchQuery, filterPlatform) {
        groups.filter { g ->
            val matchesPlatform = filterPlatform == null || g.platformEnum() == filterPlatform
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                g.name.lowercase().contains(q) ||
                g.category.lowercase().contains(q) ||
                g.groupUrl.lowercase().contains(q)
            matchesPlatform && matchesQuery
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingGroup = null
                    showEditor = true
                },
                containerColor = VioletPurple,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_group_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add group link")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = "Group Link Manager",
                    subtitle = "Pasting a link never auto-connects or fakes API access"
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search groups, categories, or URLs...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("groups_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterPlatform == null,
                        onClick = { filterPlatform = null },
                        label = { Text("All (${groups.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VioletPurple.copy(alpha = 0.25f),
                            selectedLabelColor = Color.White
                        )
                    )
                    SocialPlatform.entries.forEach { platform ->
                        val count = groups.count { it.platformEnum() == platform }
                        FilterChip(
                            selected = filterPlatform == platform,
                            onClick = { filterPlatform = if (filterPlatform == platform) null else platform },
                            label = { Text("${platform.shortLabel} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue.copy(alpha = 0.22f),
                                selectedLabelColor = ElectricBlue
                            )
                        )
                    }
                }
            }

            if (selectedIds.isNotEmpty()) {
                item {
                    Surface(
                        color = VioletPurple.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, VioletPurple.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedIds.size} selected",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { onSelectionChange(emptySet()) }) {
                                    Text("Clear")
                                }
                                Button(
                                    onClick = onComposeWithSelected,
                                    colors = ButtonDefaults.buttonColors(containerColor = VioletPurple),
                                    modifier = Modifier.testTag("compose_selected_groups_button")
                                ) {
                                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Create Post")
                                }
                            }
                        }
                    }
                }
            }

            if (filteredGroups.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Groups,
                        title = "No saved groups yet",
                        message = "Paste a Facebook Group, Telegram Group, or WhatsApp Group link to organize destinations and view real connection requirements.",
                        action = {
                            Button(
                                onClick = {
                                    editingGroup = null
                                    showEditor = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = VioletPurple)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Add First Group")
                            }
                        }
                    )
                }
            } else {
                items(filteredGroups, key = { it.id }) { group ->
                    val isSelected = selectedIds.contains(group.id)
                    val status = group.statusEnum()
                    GlassCard(
                        modifier = Modifier.clickable {
                            onSelectionChange(
                                if (isSelected) selectedIds - group.id else selectedIds + group.id
                            )
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    onSelectionChange(
                                        if (checked) selectedIds + group.id else selectedIds - group.id
                                    )
                                }
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = group.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    PlatformBadge(group.platformEnum())
                                }
                                StatusPill(
                                    text = status.label,
                                    color = connectionStatusColor(status)
                                )
                                Text(
                                    text = "${group.category} • ${group.groupUrl}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!group.telegramChatId.isNullOrBlank()) {
                                    Text(
                                        text = "Chat ID: ${group.telegramChatId}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricBlue
                                    )
                                }
                                Text(
                                    text = group.publishingCapability,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (group.platformEnum() == SocialPlatform.FACEBOOK) StatusManual else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (group.platformEnum() == SocialPlatform.TELEGRAM && !group.botVerified && hasTelegramSession) {
                                        OutlinedButton(
                                            onClick = { onVerifyTelegramGroup(group) },
                                            border = BorderStroke(1.dp, StatusSuccessApi)
                                        ) {
                                            Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp), tint = StatusSuccessApi)
                                            Spacer(Modifier.width(4.dp))
                                            Text("Verify Bot", color = StatusSuccessApi, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    IconButton(
                                        onClick = {
                                            runCatching {
                                                val url = if (group.groupUrl.startsWith("http")) group.groupUrl else "https://${group.groupUrl}"
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Outlined.OpenInNew, contentDescription = "Open group link", tint = ElectricBlue)
                                    }
                                    IconButton(
                                        onClick = {
                                            editingGroup = group
                                            showEditor = true
                                        }
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit group", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { deleteCandidate = group }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove group", tint = StatusDanger)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showEditor) {
        GroupEditorDialog(
            existing = editingGroup,
            onDismiss = { showEditor = false },
            onSave = { name, platform, url, cat, notes, chatId, members ->
                onSaveGroup(editingGroup?.id, name, platform, url, cat, notes, chatId, members) {
                    showEditor = false
                }
            }
        )
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = CardNavy,
            title = { Text("Remove Group?") },
            text = { Text("Remove \"${target.name}\" from your destinations? Past publishing history remains intact.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteGroup(target)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusDanger)
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun GroupEditorDialog(
    existing: SocialGroup?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        platform: SocialPlatform,
        groupUrl: String,
        category: String,
        notes: String?,
        telegramChatId: String?,
        memberCountHint: Long?
    ) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var platform by remember(existing) { mutableStateOf(existing?.platformEnum() ?: SocialPlatform.TELEGRAM) }
    var groupUrl by remember(existing) { mutableStateOf(existing?.groupUrl.orEmpty()) }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "Community") }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var telegramChatId by remember(existing) { mutableStateOf(existing?.telegramChatId.orEmpty()) }
    var membersText by remember(existing) { mutableStateOf(existing?.memberCountHint?.toString().orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardNavy,
        title = { Text(if (existing == null) "Add Group Link" else "Edit Group") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SocialPlatform.entries.forEach { p ->
                        FilterChip(
                            selected = platform == p,
                            onClick = { platform = p },
                            label = { Text(p.shortLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VioletPurple.copy(alpha = 0.25f),
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                when (platform) {
                    SocialPlatform.FACEBOOK -> PolicyNoticeBanner(FACEBOOK_UNSUPPORTED_NOTICE, StatusManual)
                    SocialPlatform.WHATSAPP -> PolicyNoticeBanner(WHATSAPP_POLICY_NOTICE, StatusManual)
                    SocialPlatform.TELEGRAM -> PolicyNoticeBanner(
                        "A Telegram invite link alone does not grant posting permission. Add your bot to the group and provide the target chat ID.",
                        ElectricBlue
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; validationError = null },
                    label = { Text("Custom Group Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("group_name_input")
                )
                OutlinedTextField(
                    value = groupUrl,
                    onValueChange = { groupUrl = it; validationError = null },
                    label = { Text("Group URL / Invite Link *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("group_url_input")
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (platform == SocialPlatform.TELEGRAM) {
                    OutlinedTextField(
                        value = telegramChatId,
                        onValueChange = { telegramChatId = it },
                        label = { Text("Telegram Chat ID (optional, e.g. -100...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = membersText,
                    onValueChange = { membersText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Estimated Members (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (validationError != null) {
                    Text(validationError.orEmpty(), color = StatusDanger, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank() || groupUrl.isBlank()) {
                        validationError = "Group name and URL are required."
                        return@Button
                    }
                    onSave(
                        name,
                        platform,
                        groupUrl,
                        category.ifBlank { "General" },
                        notes.takeIf { it.isNotBlank() },
                        telegramChatId.takeIf { it.isNotBlank() },
                        membersText.toLongOrNull()
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = VioletPurple),
                modifier = Modifier.testTag("save_group_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Group")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
