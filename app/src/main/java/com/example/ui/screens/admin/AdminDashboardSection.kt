package com.example.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
    teams: List<TournamentTeamDoc>,
    players: List<TournamentPlayerDoc>,
    matches: List<TournamentMatchDoc>,
    media: List<PlatformMediaDoc>,
    reports: List<ContentReportDoc>,
    auditLogs: List<PlatformAuditLogDoc>,
    onNavigate: (AdminNavSection) -> Unit,
    onOpenMatch: (String) -> Unit
) {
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Super Admin Dashboard",
                subtitle = "Real-time SG Football platform telemetry & command overview",
                trailing = {
                    Button(
                        onClick = { onNavigate(AdminNavSection.LIVE_CONTROL) },
                        colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed, contentColor = Color.White)
                    ) {
                        Text("Live Center ($liveMatches)")
                    }
                }
            )
        }

        // KPI Grid Rows (compact 2-column for phones & wide cards)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Registered Users", "${users.size}", SgPrimaryBlue, Icons.Default.People, Modifier.weight(1f)) { onNavigate(AdminNavSection.USERS_ROLES) }
                    AdminKpiCard("Active Users", "$activeUsers", SgSuccessGreen, Icons.Default.CheckCircle, Modifier.weight(1f)) { onNavigate(AdminNavSection.USERS_ROLES) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Tournaments", "${tournaments.size}", SgSecondaryBlue, Icons.Default.EmojiEvents, Modifier.weight(1f)) { onNavigate(AdminNavSection.TOURNAMENTS) }
                    AdminKpiCard("Active / Draft", "$activeTournaments / $pendingTournaments", SgWarningYellow, Icons.Default.EmojiEvents, Modifier.weight(1f)) { onNavigate(AdminNavSection.TOURNAMENTS) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Teams (Selected)", "${teams.size}", SgPrimaryBlue, Icons.Default.Groups, Modifier.weight(1f)) { onNavigate(AdminNavSection.TEAMS) }
                    AdminKpiCard("Players (Selected)", "${players.size}", SgSuccessGreen, Icons.Default.Person, Modifier.weight(1f)) { onNavigate(AdminNavSection.PLAYERS) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Live Matches", "$liveMatches", SgLiveRed, Icons.Default.LiveTv, Modifier.weight(1f)) { onNavigate(AdminNavSection.LIVE_CONTROL) }
                    AdminKpiCard("Matches Done/Up", "$finishedMatches / $upcomingMatches", SgSecondaryBlue, Icons.Default.SportsSoccer, Modifier.weight(1f)) { onNavigate(AdminNavSection.MATCHES) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Goals Recorded", "$totalGoals", SgSuccessGreen, Icons.Default.SportsScore, Modifier.weight(1f)) { onNavigate(AdminNavSection.GOALS_EVENTS) }
                    AdminKpiCard("Penalties", "$totalPenalties", SgWarningYellow, Icons.Default.Flag, Modifier.weight(1f)) { onNavigate(AdminNavSection.PENALTIES) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Media Uploads", "${media.size}", SgPrimaryBlue, Icons.Default.PermMedia, Modifier.weight(1f)) { onNavigate(AdminNavSection.MEDIA_CENTER) }
                    AdminKpiCard("Open Reports", "$openReports", SgLiveRed, Icons.Default.Report, Modifier.weight(1f)) { onNavigate(AdminNavSection.REPORTS) }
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

        item {
            AdminCard {
                Text("Tournament Format Breakdown", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                Spacer(Modifier.height(8.dp))
                val formatBars = listOf(
                    "LGE" to tournaments.count { it.format == "LEAGUE" }.toFloat(),
                    "UCL" to tournaments.count { it.format == "CHAMPIONS_LEAGUE" }.toFloat(),
                    "WC" to tournaments.count { it.format == "WORLD_CUP" }.toFloat(),
                    "KO" to tournaments.count { it.format == "KNOCKOUT" }.toFloat(),
                    "SW" to tournaments.count { it.format == "SWISS" }.toFloat()
                )
                AdminBarChart(items = formatBars, barColor = SgPrimaryBlue)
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

        // Pending Approvals Alert
        item {
            AdminCard(borderColor = if (openReports > 0 || pendingMedia > 0 || pendingTournaments > 0) SgWarningYellow.copy(alpha = 0.5f) else SgBorder) {
                Text("Pending Approvals & Moderation", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgWarningYellow)
                Spacer(Modifier.height(6.dp))
                Text("• Draft Tournaments awaiting publication: $pendingTournaments", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                Text("• Media items awaiting review: $pendingMedia", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                Text("• Open content/user reports: $openReports", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
            }
        }

        // Recent Audit Activities
        item {
            Text("Recent Administrative Activities", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
        }
        if (auditLogs.isEmpty()) {
            item {
                AdminCard {
                    Text("No administrative actions logged yet. Actions performed here are saved immutably to platformAuditLogs.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                }
            }
        } else {
            items(auditLogs.take(8), key = { it.id }) { log ->
                AdminCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(log.action, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                        AdminStatusPill(log.entityType, SgSecondaryBlue)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${log.actorName}: ${log.newValue.ifBlank { log.reason }}", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                    if (log.reason.isNotBlank()) {
                        Text("Reason: ${log.reason}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                    }
                }
            }
        }
    }
}
