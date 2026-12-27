package com.example.ui.components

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.UserNotificationDoc
import com.example.ui.theme.SgBgMain
import com.example.ui.theme.SgCardElevated
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun NotificationsCenterDialog(
    isAuthenticated: Boolean,
    notificationsEnabled: Boolean,
    hasOsPermission: Boolean,
    notifications: List<UserNotificationDoc>,
    onDismiss: () -> Unit,
    onRequestEnablePush: () -> Unit,
    onSendTestNotification: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    val filtered = remember(notifications, selectedFilter) {
        if (selectedFilter == "ALL") notifications
        else notifications.filter { it.category.equals(selectedFilter, ignoreCase = true) }
    }
    val unreadCount = remember(notifications) { notifications.count { !it.readFlag } }
    val timeFmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.US) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = SgBgMain,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Column(Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SgCardElevated)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            if (notificationsEnabled && hasOsPermission) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                            contentDescription = null,
                            tint = if (notificationsEnabled && hasOsPermission) SgSuccessGreen else SgWarningYellow
                        )
                        Column {
                            Text("NOTIFICATIONS", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = Color.White)
                            Text(
                                if (unreadCount > 0) "$unreadCount unread alerts" else "Live alerts & favourites",
                                style = MaterialTheme.typography.labelSmall,
                                color = SgTextSecondary
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (unreadCount > 0) {
                            IconButton(onClick = onMarkAllRead, modifier = Modifier.testTag("mark_all_read_btn")) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = "Mark all read", tint = SgPrimaryBlue)
                            }
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("open_notif_settings_btn")) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Notification settings", tint = Color.White)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close notifications", tint = Color.White)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Push Permission Status Card
                    item {
                        val active = notificationsEnabled && hasOsPermission
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) SgSuccessGreen.copy(alpha = 0.12f) else SgPrimaryBlue.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, if (active) SgSuccessGreen.copy(alpha = 0.5f) else SgPrimaryBlue.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        if (active) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                        contentDescription = null,
                                        tint = if (active) SgSuccessGreen else SgPrimaryBlue
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            if (active) "Push Notifications Active" else "Enable Push Notifications",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                        Text(
                                            if (active) "You'll receive alerts for goals, red cards, substitutions, tournaments & news."
                                            else "Allow notifications to get instant alerts from your favourite clubs and tournaments.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SgTextSecondary
                                        )
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (!active) {
                                        Button(
                                            onClick = onRequestEnablePush,
                                            colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("enable_push_btn")
                                        ) { Text("Allow Alerts", fontWeight = FontWeight.Bold) }
                                    }
                                    OutlinedButton(
                                        onClick = onSendTestNotification,
                                        border = BorderStroke(1.dp, SgSuccessGreen.copy(alpha = 0.7f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SgSuccessGreen),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("send_test_push_btn")
                                    ) { Text("Send Test Alert") }
                                }
                            }
                        }
                    }

                    // Category Filter Chips
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "ALL" to "All",
                                "GOAL" to "Goals",
                                "CARD" to "Cards",
                                "KICKOFF" to "Match / Subs",
                                "TOURNAMENT" to "Tournaments",
                                "NEWS" to "News"
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = selectedFilter == key,
                                    onClick = { selectedFilter = key },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SgPrimaryBlue,
                                        selectedLabelColor = Color(0xFF001423)
                                    )
                                )
                            }
                        }
                    }

                    if (!isAuthenticated) {
                        item {
                            Text(
                                "Sign in to sync your notification history and favourite club alerts across devices.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SgTextSecondary
                            )
                        }
                    } else if (filtered.isEmpty()) {
                        item {
                            Column(
                                Modifier.fillMaxWidth().padding(vertical = 36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = SgTextSecondary.copy(alpha = 0.5f), modifier = Modifier.size(40.dp))
                                Text("You're all caught up", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text("Goals, red cards, substitutions & news alerts will show here.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { n ->
                            val (accent, icon) = when (n.category.uppercase()) {
                                "GOAL" -> SgSuccessGreen to Icons.Rounded.SportsSoccer
                                "CARD" -> SgLiveRed to Icons.Rounded.Style
                                "KICKOFF" -> SgPrimaryBlue to Icons.Rounded.SwapHoriz
                                "TOURNAMENT" -> SgWarningYellow to Icons.Rounded.EmojiEvents
                                else -> SgPrimaryBlue to Icons.Rounded.Campaign
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (n.readFlag) SgCardElevated.copy(alpha = 0.65f) else SgCardElevated,
                                border = BorderStroke(1.dp, if (n.readFlag) Color.White.copy(alpha = 0.06f) else accent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { if (!n.readFlag) onMarkRead(n.id) }
                                    .testTag("notif_item_${n.id}")
                            ) {
                                Row(
                                    Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(36.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                n.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (!n.readFlag) {
                                                Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
                                            }
                                        }
                                        Text(n.body, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                                        val timeLabel = n.createdAt?.toDate()?.let { timeFmt.format(it) } ?: "Just now"
                                        Text(timeLabel, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary.copy(alpha = 0.7f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Bar
                Surface(color = SgCardElevated, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onOpenSettings) {
                            Text("Manage Favourites & Alert Types")
                        }
                        TextButton(onClick = onDismiss) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }
}
