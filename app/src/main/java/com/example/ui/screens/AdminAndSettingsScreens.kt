package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AuditLog
import com.example.data.FACEBOOK_UNSUPPORTED_NOTICE
import com.example.data.PostStatus
import com.example.data.PublishingJob
import com.example.data.SocialGroup
import com.example.data.SubscriptionPlan
import com.example.data.TELEGRAM_SECURITY_NOTICE
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.WHATSAPP_POLICY_NOTICE
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.PolicyNoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CardNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusManual
import com.example.ui.theme.StatusSuccessApi
import com.example.ui.theme.VioletPurple

@Composable
fun SuperAdminScreen(
    profile: UserProfile?,
    groups: List<SocialGroup>,
    jobs: List<PublishingJob>,
    auditLogs: List<AuditLog>,
) {
    val failedCount = jobs.count { it.statusEnum() == PostStatus.FAILED }
    val pendingCount = jobs.count { it.statusEnum() in listOf(PostStatus.SCHEDULED, PostStatus.QUEUED, PostStatus.MANUAL_ACTION_REQUIRED) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Super Admin Console",
                subtitle = "RBAC matrix, queue monitoring & subscription configuration"
            )
        }

        item {
            PolicyNoticeBanner(
                "Privileged admin mutations (assigning roles, suspending other users, activating paid subscriptions) are strictly blocked by Firestore security rules unless verified via a server-side admin claim document.",
                ElectricBlue
            )
        }

        // Application Health & Queue Monitoring
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("System Health", style = MaterialTheme.typography.titleMedium)
                    StatusPill("Firestore Online", StatusSuccessApi)
                }
                Spacer(Modifier.height(10.dp))
                Text("• Your Active Role: ${profile?.roleEnum()?.label ?: "Editor"}", style = MaterialTheme.typography.bodySmall)
                Text("• Active Plan Tier: ${profile?.planEnum()?.label ?: "Free"}", style = MaterialTheme.typography.bodySmall)
                Text("• Queue State: ${if (profile?.queuePaused == true) "Paused" else "Running"}", style = MaterialTheme.typography.bodySmall)
                Text("• Monitored Groups: ${groups.size}", style = MaterialTheme.typography.bodySmall)
                Text("• Pending / Manual Jobs: $pendingCount", style = MaterialTheme.typography.bodySmall)
                Text("• Failed Jobs: $failedCount", style = MaterialTheme.typography.bodySmall, color = if (failedCount > 0) StatusDanger else MaterialTheme.colorScheme.onSurfaceVariant)
                Text("• Audit Log Entries: ${auditLogs.size}", style = MaterialTheme.typography.bodySmall)
            }
        }

        // Roles & Permissions Matrix
        item {
            SectionHeader("Roles & Permissions (RBAC)")
        }
        items(UserRole.entries) { role ->
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = VioletPurple, modifier = Modifier.size(18.dp))
                        Text(role.label, style = MaterialTheme.typography.titleSmall)
                    }
                    if (profile?.roleEnum() == role) {
                        StatusPill("Current", StatusSuccessApi)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(role.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Subscription Plans
        item {
            SectionHeader(
                title = "Subscription Plans",
                subtitle = "Paid plans require verified billing backend before activation"
            )
        }
        items(SubscriptionPlan.entries) { plan ->
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(plan.label, style = MaterialTheme.typography.titleMedium)
                        Text(plan.priceDisplay, style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                    }
                    if (profile?.planEnum() == plan) {
                        StatusPill("Active", StatusSuccessApi)
                    } else {
                        StatusPill("Billing Required", StatusManual)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "${plan.groupLimit} • ${plan.scheduledLimit} • ${plan.seatLimit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SecurityAndAuditScreen(
    profile: UserProfile?,
    auditLogs: List<AuditLog>,
    onToggleTwoFactor: (Boolean) -> Unit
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
                title = "Security Center & Audit Logs",
                subtitle = "Append-only activity history & zero-trust rules"
            )
        }

        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Two-Factor Auth Readiness", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Tracks 2FA preference; enroll hardware/TOTP MFA inside Firebase Console.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = profile?.twoFactorEnabled == true,
                        onCheckedChange = onToggleTwoFactor
                    )
                }
            }
        }

        item {
            GlassCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = StatusSuccessApi)
                    Text("Security Controls Active", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(Modifier.height(6.dp))
                Text("• Owner-scoped Firestore rules under /users/{uid}/...", style = MaterialTheme.typography.bodySmall)
                Text("• Zero-permission Android Photo Picker for media selection", style = MaterialTheme.typography.bodySmall)
                Text("• Raw Telegram bot tokens never persisted to database", style = MaterialTheme.typography.bodySmall)
                Text("• Append-only audit logs (update/delete blocked by rules)", style = MaterialTheme.typography.bodySmall)
            }
        }

        item { SectionHeader("Immutable Audit Logs (${auditLogs.size})") }
        if (auditLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Security,
                    title = "No audit events recorded yet",
                    message = "Group changes, bot verification, post creation, and manual confirmations are logged here."
                )
            }
        } else {
            items(auditLogs, key = { it.id }) { log ->
                Surface(
                    color = CardNavy,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GlassBorder.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text(log.details ?: log.resourceType, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${log.actorEmail} • ${log.resourceType}", style = MaterialTheme.typography.labelSmall, color = VioletPurple)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    profile: UserProfile?,
    onUpdateTimezone: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val timezones = listOf("UTC", "America/New_York", "America/Los_Angeles", "Europe/London", "Asia/Dubai", "Asia/Kolkata", "Asia/Dhaka", "Asia/Tokyo")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(title = "Workspace Settings", subtitle = "Account profile & preferences")
        }

        item {
            GlassCard {
                Text(profile?.displayName ?: "Workspace User", style = MaterialTheme.typography.titleLarge)
                Text(profile?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = ElectricBlue)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(profile?.roleEnum()?.label ?: "Editor", VioletPurple)
                    StatusPill(profile?.planEnum()?.label ?: "Free", StatusSuccessApi)
                }
            }
        }

        item {
            GlassCard {
                Text("Default Timezone", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    timezones.forEach { tz ->
                        val active = profile?.timezone == tz
                        OutlinedButton(
                            onClick = { onUpdateTimezone(tz) },
                            border = BorderStroke(1.dp, if (active) ElectricBlue else GlassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (active) "✓ $tz" else tz,
                                color = if (active) ElectricBlue else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(containerColor = StatusDanger),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }
}

@Composable
fun IntegrationGuideScreen() {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Platform Integration Guide",
                subtitle = "Official API requirements & supported workflows"
            )
        }
        item {
            GlassCard {
                Text("1. Telegram Groups (Supported)", style = MaterialTheme.typography.titleMedium, color = StatusSuccessApi)
                Spacer(Modifier.height(6.dp))
                Text("1) Create a bot with @BotFather and obtain your token.\n2) Add your bot to the target group as member/admin.\n3) Obtain the group chat ID (e.g., -1001234567890).\n4) Paste your token into Connected Accounts → Test Connection.\n5) Verify the group inside Group Manager.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                PolicyNoticeBanner(TELEGRAM_SECURITY_NOTICE, ElectricBlue)
            }
        }
        item {
            GlassCard {
                Text("2. Facebook Groups (Manual Only)", style = MaterialTheme.typography.titleMedium, color = StatusManual)
                Spacer(Modifier.height(6.dp))
                PolicyNoticeBanner(FACEBOOK_UNSUPPORTED_NOTICE, StatusManual)
                Spacer(Modifier.height(6.dp))
                Text("Postmaster Pro intentionally avoids browser automation, scraping, or cookie extraction. Use the Manual Publishing Assistant to copy prepared copy, open the group, and log completion.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            GlassCard {
                Text("3. WhatsApp Business Platform", style = MaterialTheme.typography.titleMedium, color = StatusManual)
                Spacer(Modifier.height(6.dp))
                PolicyNoticeBanner(WHATSAPP_POLICY_NOTICE, StatusManual)
                Spacer(Modifier.height(6.dp))
                Text("Regular invite links cannot accept automated posts. Apply for Meta WhatsApp Business Platform API eligibility and use manual reminders in the meantime.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
