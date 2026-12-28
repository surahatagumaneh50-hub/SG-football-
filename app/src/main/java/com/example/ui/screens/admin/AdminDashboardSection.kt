package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BroadcastOnHome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminNavSection
import com.example.data.model.ContentReportDoc
import com.example.data.model.MatchStatus
import com.example.data.model.PlatformAuditLogDoc
import com.example.data.model.PlatformMediaDoc
import com.example.data.model.TournamentDoc
import com.example.data.model.TournamentMatchDoc
import com.example.data.model.TournamentPlayerDoc
import com.example.data.model.TournamentTeamDoc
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
fun AdminDashboardSection(
    users: List<UserProfileDoc>,
    tournaments: List<TournamentDoc>,
    selectedTournament: TournamentDoc? = null,
    teams: List<TournamentTeamDoc>,
    players: List<TournamentPlayerDoc>,
    matches: List<TournamentMatchDoc>,
    media: List<PlatformMediaDoc>,
    reports: List<ContentReportDoc>,
    auditLogs: List<PlatformAuditLogDoc>,
    onNavigate: (AdminNavSection) -> Unit,
    onOpenMatch: (String) -> Unit
) {
    val context = LocalContext.current
    val activeTournament = selectedTournament ?: tournaments.firstOrNull()
    val activeUsers = users.count { it.status == "ACTIVE" }
    val activeTournaments = tournaments.count { it.status == "ACTIVE" || it.status == "PUBLISHED" }
    val pendingTournaments = tournaments.count { it.status == "DRAFT" }
    val liveMatches = matches.count { it.status == MatchStatus.LIVE.name }
    val finishedMatches = matches.count { it.status == MatchStatus.FINISHED.name }
    val upcomingMatches = matches.count { it.status == MatchStatus.SCHEDULED.name }
    val totalGoals = matches.sumOf { (it.homeScore + it.awayScore).toInt() }
    val totalPenalties = players.sumOf { it.penalties.toInt() }
    val openReports = reports.count { it.status == "OPEN" }
    val pendingMedia = media.count { it.status == "PENDING" }
    val liveUrlsActive = tournaments.count { it.visibility == "PUBLIC" && it.livePreviewEnabled }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "SG Control Center",
                subtitle = "Version 1.0 Final · Unified live broadcast, tournaments, database & community hub",
                trailing = {
                    Button(
                        onClick = { onNavigate(AdminNavSection.LIVE_CONTROL) },
                        colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed, contentColor = Color.White),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.LiveTv, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Live ($liveMatches)")
                    }
                }
            )
        }

        // Featured Live Preview Broadcast URL Card
        if (activeTournament != null) {
            item {
                val url = activeTournament.buildLivePreviewUrl()
                val isPublicLive = activeTournament.visibility == "PUBLIC" && activeTournament.livePreviewEnabled
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0A1D3B),
                    border = BorderStroke(1.dp, if (isPublicLive) SgPrimaryBlue.copy(alpha = 0.65f) else SgWarningYellow.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0A1D3B), Color(0xFF071226))
                                )
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(if (isPublicLive) SgSuccessGreen else SgWarningYellow))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("TOURNAMENT LIVE PREVIEW URL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue)
                                    Text(activeTournament.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            TextButton(onClick = { onNavigate(AdminNavSection.LIVE_PREVIEW) }) {
                                Text("Configure", color = SgPrimaryBlue)
                            }
                        }
                        Text(
                            url,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { copyLivePreviewUrl(context, url) },
                                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy Link", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = { shareLivePreviewUrl(context, activeTournament, url) },
                                border = BorderStroke(1.dp, SgSecondaryBlue.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share", color = Color.White, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = { openLivePreviewInBrowser(context, url) },
                                border = BorderStroke(1.dp, SgSuccessGreen.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = SgSuccessGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Watch", color = SgSuccessGreen, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // One-Tap Quick Actions
        item {
            AdminCard {
                Text("Quick Actions", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickActionTile("Live Score", Icons.Default.LiveTv, SgLiveRed, Modifier.weight(1f)) { onNavigate(AdminNavSection.LIVE_CONTROL) }
                    QuickActionTile("Watch URLs", Icons.Default.BroadcastOnHome, SgPrimaryBlue, Modifier.weight(1f)) { onNavigate(AdminNavSection.LIVE_PREVIEW) }
                    QuickActionTile("Schedule", Icons.Default.Schedule, SgSecondaryBlue, Modifier.weight(1f)) { onNavigate(AdminNavSection.MATCHES) }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickActionTile("Tournaments", Icons.Default.EmojiEvents, SgWarningYellow, Modifier.weight(1f)) { onNavigate(AdminNavSection.TOURNAMENTS) }
                    QuickActionTile("Broadcast", Icons.Default.NotificationsActive, SgSuccessGreen, Modifier.weight(1f)) { onNavigate(AdminNavSection.NOTIFICATIONS) }
                    QuickActionTile("Approvals", Icons.Default.FactCheck, SgPrimaryBlue, Modifier.weight(1f)) { onNavigate(AdminNavSection.CONTENT_REVIEWS) }
                }
            }
        }

        // Organized Control Hubs (6 easy-to-scan categories)
        item {
            AdminCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Control Hubs", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                    AdminStatusPill("V1.0 FINAL", SgSuccessGreen)
                }
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubShortcutCard("Tournaments & Matches", "${tournaments.size} cups · ${matches.size} games", Icons.Default.EmojiEvents, SgPrimaryBlue, Modifier.weight(1f)) { onNavigate(AdminNavSection.TOURNAMENTS) }
                        HubShortcutCard("Football Database", "Countries, Teams & Players", Icons.Default.Storage, SgSuccessGreen, Modifier.weight(1f)) { onNavigate(AdminNavSection.DB_OVERVIEW) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubShortcutCard("Community & Content", "News, Polls, Fantasy, XP", Icons.Default.PermMedia, SgSecondaryBlue, Modifier.weight(1f)) { onNavigate(AdminNavSection.PUBLISHER_DASHBOARD) }
                        HubShortcutCard("Growth & Safety", "$openReports reports · Ads", Icons.Default.Campaign, SgWarningYellow, Modifier.weight(1f)) { onNavigate(AdminNavSection.ADS_MANAGER) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubShortcutCard("Users & Roles", "${users.size} users · RBAC", Icons.Default.AdminPanelSettings, SgPrimaryBlue, Modifier.weight(1f)) { onNavigate(AdminNavSection.USERS_ROLES) }
                        HubShortcutCard("System & AI Studio", "Settings, API & Audit", Icons.Default.Settings, SgSecondaryBlue, Modifier.weight(1f)) { onNavigate(AdminNavSection.PLATFORM_SETTINGS) }
                    }
                }
            }
        }

        // KPI Grid Rows
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Active Users", "$activeUsers / ${users.size}", SgPrimaryBlue, Icons.Default.People, Modifier.weight(1f)) { onNavigate(AdminNavSection.USERS_ROLES) }
                    AdminKpiCard("Live Watch URLs", "$liveUrlsActive / ${tournaments.size}", SgSuccessGreen, Icons.Default.BroadcastOnHome, Modifier.weight(1f)) { onNavigate(AdminNavSection.LIVE_PREVIEW) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Active / Draft Cups", "$activeTournaments / $pendingTournaments", SgWarningYellow, Icons.Default.EmojiEvents, Modifier.weight(1f)) { onNavigate(AdminNavSection.TOURNAMENTS) }
                    AdminKpiCard("Live / Upcoming", "$liveMatches / $upcomingMatches", SgLiveRed, Icons.Default.LiveTv, Modifier.weight(1f)) { onNavigate(AdminNavSection.LIVE_CONTROL) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Teams / Players", "${teams.size} / ${players.size}", SgSecondaryBlue, Icons.Default.Groups, Modifier.weight(1f)) { onNavigate(AdminNavSection.TEAMS) }
                    AdminKpiCard("Goals / Penalties", "$totalGoals / $totalPenalties", SgSuccessGreen, Icons.Default.SportsScore, Modifier.weight(1f)) { onNavigate(AdminNavSection.GOALS_EVENTS) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Pending Media", "$pendingMedia", SgPrimaryBlue, Icons.Default.PermMedia, Modifier.weight(1f)) { onNavigate(AdminNavSection.MEDIA_CENTER) }
                    AdminKpiCard("Open Reports", "$openReports", SgLiveRed, Icons.Default.Report, Modifier.weight(1f)) { onNavigate(AdminNavSection.REPORTS) }
                }
            }
        }

        // V1.0 Final Readiness Checklist
        item {
            val checks = listOf(
                Triple("At least 1 public tournament active", activeTournaments > 0, AdminNavSection.TOURNAMENTS),
                Triple("Public live preview URL enabled", liveUrlsActive > 0, AdminNavSection.LIVE_PREVIEW),
                Triple("Matches scheduled for tracking", matches.isNotEmpty(), AdminNavSection.MATCHES),
                Triple("No unresolved safety reports", openReports == 0, AdminNavSection.REPORTS)
            )
            AdminCard(borderColor = SgSuccessGreen.copy(alpha = 0.35f)) {
                Text("Version 1.0 Launch Readiness", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgSuccessGreen)
                Spacer(Modifier.height(6.dp))
                checks.forEach { (label, ok, target) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(target) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (ok) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (ok) SgSuccessGreen else SgWarningYellow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodySmall, color = SgTextMain, modifier = Modifier.weight(1f))
                        Text(if (ok) "Ready" else "Review", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (ok) SgSuccessGreen else SgWarningYellow)
                    }
                }
            }
        }

        // Charts
        item {
            AdminCard {
                Text("Match Status Distribution", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                Spacer(Modifier.height(10.dp))
                AdminDonutChart(
                    segments = listOf(
                        Triple("Live", liveMatches.toFloat(), SgLiveRed),
                        Triple("Upcoming", upcomingMatches.toFloat(), SgPrimaryBlue),
                        Triple("Completed", finishedMatches.toFloat(), SgSuccessGreen),
                        Triple("Other", matches.count { it.status !in listOf("LIVE", "SCHEDULED", "FINISHED") }.toFloat(), SgWarningYellow)
                    ),
                    centerLabel = "${matches.size}"
                )
            }
        }

        // Live Match Monitoring
        item {
            AdminCard(borderColor = if (liveMatches > 0) SgLiveRed.copy(alpha = 0.5f) else SgBorder) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Live Match Monitoring", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                    TextButton(onClick = { onNavigate(AdminNavSection.LIVE_CONTROL) }) { Text("Open Console") }
                }
                val liveList = matches.filter { it.status == MatchStatus.LIVE.name }
                if (liveList.isEmpty()) {
                    Text("No live matches currently running in the selected tournament.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                } else {
                    liveList.forEach { m ->
                        val clockSnap = com.example.ui.components.rememberMatchClockSnapshot(m)
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${m.homeTeamName} ${m.homeScore} - ${m.awayScore} ${m.awayTeamName}", style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    com.example.ui.components.LiveClockBadge(snapshot = clockSnap, compact = true)
                                    Text("${clockSnap.periodLabel} · ${m.venue}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary, maxLines = 1)
                                }
                            }
                            TextButton(onClick = { onOpenMatch(m.id); onNavigate(AdminNavSection.LIVE_CONTROL) }) { Text("Control") }
                        }
                        HorizontalDivider(color = SgBorder)
                    }
                }
            }
        }

        // Recent Audit Activities
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Recent Administrative Activities", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                TextButton(onClick = { onNavigate(AdminNavSection.AUDIT_LOGS) }) { Text("View All") }
            }
        }
        if (auditLogs.isEmpty()) {
            item {
                AdminCard {
                    Text("No administrative actions logged yet. Actions performed here are saved immutably to platformAuditLogs.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                }
            }
        } else {
            items(auditLogs.take(6), key = { it.id }) { log ->
                AdminCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(log.action, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                        AdminStatusPill(log.entityType, SgSecondaryBlue)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${log.actorName}: ${log.newValue.ifBlank { log.reason }}", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier.height(64.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun HubShortcutCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0E1626),
        border = BorderStroke(1.dp, SgBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SgTextMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
