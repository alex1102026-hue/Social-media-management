package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ConnectionStatus
import com.example.data.PostStatus
import com.example.data.SocialPlatform
import com.example.ui.theme.CardNavy
import com.example.ui.theme.CardNavyElevated
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusManual
import com.example.ui.theme.StatusPurple
import com.example.ui.theme.StatusSuccessApi
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TelegramCyan
import com.example.ui.theme.VioletPurple
import com.example.ui.theme.WhatsAppEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    accentBrush: Brush? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val bgColor = if (elevated) CardNavyElevated else CardNavy
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (accentBrush != null) {
                    Modifier.border(1.dp, accentBrush, RoundedCornerShape(18.dp))
                } else {
                    Modifier
                }
            ),
        color = bgColor.copy(alpha = 0.94f),
        shape = RoundedCornerShape(18.dp),
        border = if (accentBrush == null) BorderStroke(1.dp, GlassBorder.copy(alpha = 0.7f)) else null,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun KpiMetricCard(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    footnote: String? = null
) {
    Surface(
        modifier = modifier,
        color = CardNavy,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, GlassBorder.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!footnote.isNullOrBlank()) {
                Text(
                    text = footnote,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

fun platformColor(platform: SocialPlatform): Color = when (platform) {
    SocialPlatform.TELEGRAM -> TelegramCyan
    SocialPlatform.FACEBOOK -> FacebookBlue
    SocialPlatform.WHATSAPP -> WhatsAppEmerald
}

fun platformIcon(platform: SocialPlatform): ImageVector = when (platform) {
    SocialPlatform.TELEGRAM -> Icons.Rounded.Send
    SocialPlatform.FACEBOOK -> Icons.Rounded.Forum
    SocialPlatform.WHATSAPP -> Icons.Rounded.Chat
}

fun connectionStatusColor(status: ConnectionStatus): Color = when (status) {
    ConnectionStatus.CONNECTED, ConnectionStatus.PUBLISHING_AVAILABLE -> StatusSuccessApi
    ConnectionStatus.API_UNSUPPORTED, ConnectionStatus.CONNECTION_ERROR -> StatusDanger
    ConnectionStatus.MANUAL_PUBLISHING_ONLY, ConnectionStatus.PERMISSION_REQUIRED -> StatusManual
    ConnectionStatus.CONNECTION_REQUIRED, ConnectionStatus.LINK_ADDED -> StatusInfo
    ConnectionStatus.NOT_CONNECTED -> Color(0xFF94A3B8)
}

fun postStatusColor(status: PostStatus): Color = when (status) {
    PostStatus.PUBLISHED_API -> StatusSuccessApi
    PostStatus.PUBLISHED_MANUAL -> StatusManual
    PostStatus.FAILED, PostStatus.UNSUPPORTED -> StatusDanger
    PostStatus.MANUAL_ACTION_REQUIRED -> StatusWarning
    PostStatus.SCHEDULED, PostStatus.QUEUED, PostStatus.PROCESSING -> StatusInfo
    PostStatus.DRAFT -> StatusPurple
    PostStatus.CANCELLED -> Color(0xFF64748B)
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PlatformBadge(platform: SocialPlatform) {
    val tint = platformColor(platform)
    Surface(
        color = tint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = platformIcon(platform),
                contentDescription = platform.displayName,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = platform.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                color = tint
            )
        }
    }
}

@Composable
fun PolicyNoticeBanner(
    text: String,
    accent: Color = StatusWarning
) {
    Surface(
        color = accent.copy(alpha = 0.10f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "Policy notice",
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    action: (@Composable () -> Unit)? = null
) {
    GlassCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(VioletPurple.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (action != null) {
                Spacer(Modifier.height(4.dp))
                action()
            }
        }
    }
}

data class DualBarPoint(
    val label: String,
    val apiCount: Int,
    val manualCount: Int,
    val failedCount: Int = 0
)

/**
 * Dual-series analytics bar chart strictly separating Verified API publications
 * from User-Confirmed Manual publications.
 */
@Composable
fun DualSeriesBarChart(
    points: List<DualBarPoint>,
    modifier: Modifier = Modifier
) {
    val maxVal = (points.maxOfOrNull { maxOf(it.apiCount, it.manualCount, it.failedCount) } ?: 0).coerceAtLeast(1)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            LegendDot("API Verified", StatusSuccessApi)
            LegendDot("Manual Confirmed", StatusManual)
            LegendDot("Failed", StatusDanger)
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val gridColor = GlassBorder.copy(alpha = 0.35f)
            for (i in 0..3) {
                val y = size.height * (i / 3f)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
            if (points.isEmpty()) return@Canvas
            val groupWidth = size.width / points.size
            val barWidth = (groupWidth * 0.22f).coerceAtLeast(4f)
            val gap = barWidth * 0.25f

            points.forEachIndexed { idx, pt ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val apiH = (pt.apiCount.toFloat() / maxVal) * (size.height - 10f)
                val manH = (pt.manualCount.toFloat() / maxVal) * (size.height - 10f)
                val failH = (pt.failedCount.toFloat() / maxVal) * (size.height - 10f)

                drawRoundRect(
                    color = StatusSuccessApi,
                    topLeft = Offset(centerX - barWidth * 1.5f - gap, size.height - apiH),
                    size = Size(barWidth, apiH.coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = StatusManual,
                    topLeft = Offset(centerX - barWidth * 0.5f, size.height - manH),
                    size = Size(barWidth, manH.coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = StatusDanger,
                    topLeft = Offset(centerX + barWidth * 0.5f + gap, size.height - failH),
                    size = Size(barWidth, failH.coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

fun formatTimestamp(millis: Long, timezoneId: String = "UTC"): String {
    if (millis <= 0L) return "Not scheduled"
    val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    fmt.timeZone = TimeZone.getTimeZone(timezoneId.ifBlank { "UTC" })
    return fmt.format(Date(millis))
}

fun formatDateOnly(millis: Long): String {
    if (millis <= 0L) return "—"
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    return fmt.format(Date(millis))
}
