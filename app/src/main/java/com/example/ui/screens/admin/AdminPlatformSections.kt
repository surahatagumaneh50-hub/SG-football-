package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminProfileDoc
import com.example.data.model.ApiConfigDoc
import com.example.data.model.BroadcastNotificationDoc
import com.example.data.model.ContentReportDoc
import com.example.data.model.PLATFORM_OWNER_EMAIL
import com.example.data.model.PlatformAdminRole
import com.example.data.model.PlatformAuditLogDoc
import com.example.data.model.PlatformMediaDoc
import com.example.data.model.PlatformNewsDoc
import com.example.data.model.PlatformSettingsDoc
import com.example.data.model.UserProfileDoc
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow

@Composable
fun AdminUsersSection(
    users: List<UserProfileDoc>,
    searchQuery: String,
    onSetStatus: (UserProfileDoc, String) -> Unit
) {
    val filtered = remember(users, searchQuery) {
        if (searchQuery.isBlank()) users else users.filter {
            it.displayName.contains(searchQuery, true) || it.email.contains(searchQuery, true) || it.userId.contains(searchQuery, true)
        }
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { AdminSectionHeader("User Management", "Moderate accounts safely without exposing private auth credentials") }
        items(filtered, key = { it.userId.ifBlank { it.id } }) { u ->
            AdminCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(u.fullName.ifBlank { u.displayName }, style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                        Text("${u.email.ifBlank { "No email synced" }} · UID: ${u.userId.take(10)}…", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                        Text("${u.accountType.ifBlank { "NORMAL USER" }} · ${u.authenticationProvider} · ${if (u.emailVerified) "Verified" else "Unverified"}", style = MaterialTheme.typography.labelSmall, color = SgPrimaryBlue)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        val effectiveStatus = u.accountStatus.ifBlank { u.status }
                        AdminStatusPill(effectiveStatus, if (effectiveStatus == "ACTIVE") SgSuccessGreen else SgLiveRed)
                        TextButton(onClick = { onSetStatus(u, if (effectiveStatus == "ACTIVE") "SUSPENDED" else "ACTIVE") }) {
                            Text(if (effectiveStatus == "ACTIVE") "Suspend" else "Reactivate")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminRolesSection(
    adminProfiles: List<AdminProfileDoc>,
    isPrimaryOwner: Boolean,
    onSaveRole: (String, String, String, PlatformAdminRole, String, String) -> Unit
) {
    var uid by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(PlatformAdminRole.MATCH_OPERATOR) }
    var status by remember { mutableStateOf("ACTIVE") }
    var notes by remember { mutableStateOf("") }

    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { AdminSectionHeader("Tournament Admins & RBAC", "10-role permission system protected by Firestore security rules") }
        item {
            AdminCard(borderColor = SgWarningYellow.copy(alpha = 0.45f)) {
                Text("Protected Owner Bootstrap", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgWarningYellow)
                Text("Primary Super Admin: $PLATFORM_OWNER_EMAIL. Users cannot self-assign admin roles; only the verified owner may delegate SUPER_ADMIN.", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
            }
        }
        item {
            AdminCard {
                Text("Assign / Update Administrator Role", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = uid, onValueChange = { uid = it }, label = { Text("Firebase Auth UID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PlatformAdminRole.entries.filter { it != PlatformAdminRole.SUPER_ADMIN || isPrimaryOwner }.forEach { r ->
                        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.title, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ACTIVE", "INVITED", "SUSPENDED").forEach { s -> FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s) }) }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Assignment Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onSaveRole(uid, email, name, role, status, notes); uid = ""; email = ""; name = "" }, enabled = uid.trim().length >= 4, modifier = Modifier.fillMaxWidth()) {
                    Text("Save Role Assignment")
                }
            }
        }
        items(adminProfiles, key = { it.uid.ifBlank { it.id } }) { a ->
            val r = PlatformAdminRole.fromRaw(a.role)
            AdminCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${a.displayName} · ${r.title}", style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                        Text("${a.email} · Perms: ${a.permissions.size}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    }
                    AdminStatusPill(a.status, if (a.status == "ACTIVE") SgSuccessGreen else SgLiveRed)
                }
            }
        }
    }
}

@Composable
fun AdminMediaCenterSection(
    media: List<PlatformMediaDoc>,
    onAddMedia: (String, String, String, String, String, Boolean) -> Unit,
    onModerate: (PlatformMediaDoc, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("https://") }
    var type by remember { mutableStateOf("PHOTO") }
    var cat by remember { mutableStateOf("Match Highlights") }
    var featured by remember { mutableStateOf(false) }

    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { AdminSectionHeader("Global Media Center", "Manage banners, photos & highlights (HTTPS URL validated)") }
        item {
            AdminCard {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Media Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Secure HTTPS URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("PHOTO", "VIDEO").forEach { t -> FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) }) }
                    Spacer(Modifier.weight(1f))
                    Text("Feature", style = MaterialTheme.typography.labelSmall, color = SgTextMain)
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }
                Button(onClick = { onAddMedia(title, "", type, cat, url, featured); title = ""; url = "https://" }, enabled = title.length >= 2 && url.startsWith("https://"), modifier = Modifier.fillMaxWidth()) { Text("Add Media Asset") }
            }
        }
        items(media, key = { it.id }) { m ->
            AdminCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("${m.title} (${m.mediaType})", style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                        Text(m.mediaUrl, style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue, maxLines = 1)
                    }
                    AdminStatusPill(m.status, when (m.status) { "APPROVED" -> SgSuccessGreen; "REJECTED" -> SgLiveRed; else -> SgWarningYellow })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { onModerate(m, "APPROVED", m.featuredFlag) }) { Text("Approve") }
                    TextButton(onClick = { onModerate(m, "REJECTED", false) }) { Text("Reject", color = SgLiveRed) }
                    TextButton(onClick = { onModerate(m, m.status, !m.featuredFlag) }) { Text(if (m.featuredFlag) "Unfeature" else "Feature") }
                }
            }
        }
    }
}

@Composable
fun AdminNewsSection(
    articles: List<PlatformNewsDoc>,
    onPublish: (String, String, String, String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Breaking News") }
    var featured by remember { mutableStateOf(true) }
    var showPreview by remember { mutableStateOf(false) }

    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { AdminSectionHeader("News & Homepage Control", "Publish breaking news, banners & featured stories with live preview") }
        item {
            AdminCard {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Headline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Short Summary") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Full Article Body") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Pin to Homepage Hero", color = SgTextMain)
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showPreview = !showPreview }, modifier = Modifier.weight(1f)) { Text(if (showPreview) "Hide Preview" else "Preview") }
                    Button(onClick = { onPublish(title, summary, content, category, "DRAFT", featured) }, enabled = title.length >= 2 && content.length >= 2, modifier = Modifier.weight(1f)) { Text("Save Draft") }
                    Button(onClick = { onPublish(title, summary, content, category, "PUBLISHED", featured); title = ""; summary = ""; content = "" }, enabled = title.length >= 2 && content.length >= 2, modifier = Modifier.weight(1f)) { Text("Publish") }
                }
                if (showPreview && title.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF0A1424), border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.5f)), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp)) {
                            AdminStatusPill("PREVIEW · $category", SgPrimaryBlue)
                            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                            Text(summary.ifBlank { content.take(120) }, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                        }
                    }
                }
            }
        }
        items(articles, key = { it.id }) { a ->
            AdminCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(a.title, style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                        Text("${a.category} · ${a.authorName}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                    }
                    AdminStatusPill(a.status, if (a.status == "PUBLISHED") SgSuccessGreen else SgWarningYellow)
                }
            }
        }
    }
}

@Composable
fun AdminNotificationsSection(
    broadcasts: List<BroadcastNotificationDoc>,
    onSend: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("MATCH_START") }
    var audience by remember { mutableStateOf("ALL_USERS") }
    var targetId by remember { mutableStateOf("") }

    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { AdminSectionHeader("Notification Control", "Broadcast live match, tournament & breaking news alerts (FCM console for background push)") }
        item {
            AdminCard {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Alert Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message Body") }, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("MATCH_START", "GOAL", "PENALTY", "RED_CARD", "HALF_TIME", "FULL_TIME", "TOURNAMENT", "NEWS")) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("ALL_USERS", "TOURNAMENT_FOLLOWERS", "TEAM_FOLLOWERS", "SINGLE_USER")) { a ->
                        FilterChip(selected = audience == a, onClick = { audience = a }, label = { Text(a) })
                    }
                }
                if (audience != "ALL_USERS") {
                    OutlinedTextField(value = targetId, onValueChange = { targetId = it }, label = { Text("Target ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onSend(title, body, category, audience, targetId); title = ""; body = "" }, enabled = title.length >= 2 && body.length >= 2, modifier = Modifier.fillMaxWidth()) { Text("Send Broadcast") }
            }
        }
        items(broadcasts, key = { it.id }) { b ->
            AdminCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(b.title, style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                    AdminStatusPill(b.audience, SgPrimaryBlue)
                }
                Text(b.body, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
            }
        }
    }
}

@Composable
fun AdminReportsSection(
    reports: List<ContentReportDoc>,
    onResolve: (ContentReportDoc, String, String) -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { AdminSectionHeader("Reports & Moderation", "Review flagged users, tournaments, matches & media") }
        if (reports.isEmpty()) {
            item { AdminCard { Text("No open content reports. Clean queue!", color = SgSuccessGreen) } }
        } else {
            items(reports, key = { it.id }) { r ->
                AdminCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${r.targetType} · ${r.targetId.take(12)}", style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                        AdminStatusPill(r.status, if (r.status == "OPEN") SgLiveRed else SgSuccessGreen)
                    }
                    Text(r.reason, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onResolve(r, "REVIEWED", "Marked under review") }) { Text("Review") }
                        TextButton(onClick = { onResolve(r, "RESOLVED", "Action taken") }) { Text("Resolve", color = SgSuccessGreen) }
                        TextButton(onClick = { onResolve(r, "DISMISSED", "No violation") }) { Text("Dismiss") }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminApiControlSection(
    configs: List<ApiConfigDoc>,
    onSaveConfig: (String, String, Boolean, Int) -> Unit
) {
    val current = configs.firstOrNull()
    var provider by remember(current) { mutableStateOf(current?.providerName ?: "Live API Proxy") }
    var status by remember(current) { mutableStateOf(current?.connectionStatus ?: "DISCONNECTED") }
    var syncEnabled by remember(current) { mutableStateOf(current?.syncEnabled ?: false) }
    var quota by remember(current) { mutableStateOf((current?.dailyQuota ?: 1000L).toString()) }

    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { AdminSectionHeader("Football Data API Control", "Zero API keys stored in Firestore or frontend — metadata only") }
        item {
            AdminCard(borderColor = SgSecondaryBlue.copy(alpha = 0.5f)) {
                Text("Security Boundary: API Secrets Stay Server-Side", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue)
                Text("Configure external football provider keys strictly in server-side Cloud Functions / Secrets panel. Only original SG Football data is displayed until a live provider is connected.", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
            }
        }
        item {
            AdminCard {
                val used = (current?.usedQuota ?: 0L).toFloat()
                val cap = (current?.dailyQuota ?: 1000L).coerceAtLeast(1L).toFloat()
                Text("Quota Usage: ${used.toInt()} / ${cap.toInt()}", style = MaterialTheme.typography.labelMedium, color = SgTextMain)
                LinearProgressIndicator(progress = { (used / cap).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), color = SgPrimaryBlue)
                OutlinedTextField(value = provider, onValueChange = { provider = it }, label = { Text("Provider Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("DISCONNECTED", "CONNECTED", "ERROR").forEach { s -> FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s) }) }
                }
                OutlinedTextField(value = quota, onValueChange = { quota = it.filter(Char::isDigit) }, label = { Text("Daily Quota") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Scheduled Sync Enabled", color = SgTextMain)
                    Switch(checked = syncEnabled, onCheckedChange = { syncEnabled = it })
                }
                Button(onClick = { onSaveConfig(provider, status, syncEnabled, quota.toIntOrNull() ?: 1000) }, modifier = Modifier.fillMaxWidth()) { Text("Save API Metadata & Check Sync") }
            }
        }
    }
}

@Composable
fun AdminAuditLogsSection(logs: List<PlatformAuditLogDoc>) {
    var filterEntity by remember { mutableStateOf("ALL") }
    val filtered = remember(logs, filterEntity) {
        if (filterEntity == "ALL") logs else logs.filter { it.entityType == filterEntity }
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AdminSectionHeader("Immutable Audit Logs", "Append-only security record (cannot be altered or deleted by clients)")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("ALL", "MATCH", "MATCH_EVENT", "PENALTY", "TOURNAMENT", "USER", "ADMIN", "MEDIA", "NEWS", "SETTINGS")) { f ->
                    FilterChip(selected = filterEntity == f, onClick = { filterEntity = f }, label = { Text(f) })
                }
            }
        }
        items(filtered, key = { it.id }) { l ->
            AdminCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(l.action, style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                    AdminStatusPill(l.entityType, SgSecondaryBlue)
                }
                Text("By: ${l.actorName} (${l.actorEmail.ifBlank { l.actorUid.take(8) }})", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                if (l.previousValue.isNotBlank() || l.newValue.isNotBlank()) {
                    Text("${l.previousValue.ifBlank { "—" }} → ${l.newValue.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                }
                if (l.reason.isNotBlank()) Text("Reason: ${l.reason}", style = MaterialTheme.typography.labelSmall, color = SgWarningYellow)
            }
        }
    }
}

@Composable
fun AdminSettingsSection(
    settings: PlatformSettingsDoc?,
    onSave: (String, String, Boolean, Boolean, Boolean, Int, Boolean) -> Unit
) {
    var name by remember(settings) { mutableStateOf(settings?.platformName ?: "SG Football") }
    var tagline by remember(settings) { mutableStateOf(settings?.tagline ?: "Live. Score. Enjoy.") }
    var maint by remember(settings) { mutableStateOf(settings?.maintenanceMode ?: false) }
    var allowReg by remember(settings) { mutableStateOf(settings?.allowNewRegistrations ?: true) }
    var allowTourn by remember(settings) { mutableStateOf(settings?.allowTournamentCreation ?: true) }
    var timeout by remember(settings) { mutableStateOf((settings?.sessionTimeoutMinutes ?: 60L).toString()) }
    var require2fa by remember(settings) { mutableStateOf(settings?.requireTwoFactorForAdmins ?: true) }

    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { AdminSectionHeader("Platform Settings", "Global SG Football identity, security & session timeout controls") }
        item {
            AdminCard {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Platform Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Tagline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = timeout, onValueChange = { timeout = it.filter(Char::isDigit) }, label = { Text("Session Timeout (min)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = SgBorder)
                ToggleRow("Maintenance Mode", maint) { maint = it }
                ToggleRow("Allow New User Registrations", allowReg) { allowReg = it }
                ToggleRow("Allow Tournament Creation", allowTourn) { allowTourn = it }
                ToggleRow("Require 2FA Policy for Admins", require2fa) { require2fa = it }
                Spacer(Modifier.height(10.dp))
                Button(onClick = { onSave(name, tagline, maint, allowReg, allowTourn, timeout.toIntOrNull() ?: 60, require2fa) }, modifier = Modifier.fillMaxWidth()) { Text("Save Platform Settings") }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SgTextMain)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
