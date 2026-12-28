package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MatchStatus
import com.example.data.model.TournamentDoc
import com.example.data.model.TournamentFormat
import com.example.data.model.TournamentMatchDoc
import com.example.data.model.TournamentMediaDoc
import com.example.data.model.TournamentNewsDoc
import com.example.data.model.TournamentPlayerDoc
import com.example.data.model.TournamentTeamDoc
import com.example.domain.TournamentEngine
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StandingsTableCard
import com.example.ui.components.TeamCrestBadge
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow
import kotlin.math.abs

@Composable
fun TournamentDetailScreen(
    tournament: TournamentDoc,
    currentUserId: String?,
    teams: List<TournamentTeamDoc>,
    players: List<TournamentPlayerDoc>,
    matches: List<TournamentMatchDoc>,
    news: List<TournamentNewsDoc>,
    media: List<TournamentMediaDoc>,
    onBack: () -> Unit,
    onOpenAdmin: () -> Unit,
    onPostMessage: (String) -> Unit,
    onOpenTeam: (teamId: String, teamName: String) -> Unit = { _, _ -> },
    onOpenPlayer: (playerId: String, playerName: String) -> Unit = { _, _ -> },
    onOpenMatch: (matchId: String) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val tabs = listOf("Overview", "Matches", "Rounds", "Bracket", "Standings", "Teams", "Players", "Statistics", "Media", "News", "Information")
    var selectedTab by remember { mutableIntStateOf(0) }
    var showQrDialog by remember { mutableStateOf(false) }

    val canManage = currentUserId != null && (tournament.ownerId == currentUserId || currentUserId in tournament.memberUids)
    val standings = remember(teams, matches, tournament) {
        TournamentEngine.calculateStandings(
            teams = teams,
            matches = matches,
            winPoints = tournament.winPoints.toInt(),
            drawPoints = tournament.drawPoints.toInt(),
            lossPoints = tournament.lossPoints.toInt()
        )
    }

    if (showQrDialog) {
        val liveUrl = tournament.buildLivePreviewUrl()
        val liveCount = matches.count { it.status == MatchStatus.LIVE.name }
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text("Live Watch & Share") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    // Deterministic visual tournament QR code matrix derived from live watch URL
                    DeterministicQrGraphic(seed = liveUrl)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (tournament.livePreviewEnabled && tournament.visibility == "PUBLIC")
                            "PUBLIC LIVE URL ($liveCount live now)"
                        else
                            "Preview link (visibility: ${tournament.visibility})",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (tournament.livePreviewEnabled && tournament.visibility == "PUBLIC") SgSuccessGreen else SgWarningYellow
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Code: ${tournament.shortCode.ifBlank { tournament.id.take(8).uppercase() }}",
                        style = MaterialTheme.typography.titleSmall,
                        color = SgPrimaryBlue
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(liveUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = { com.example.ui.screens.admin.copyLivePreviewUrl(context, liveUrl) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Copy URL", maxLines = 1) }
                        androidx.compose.material3.OutlinedButton(
                            onClick = { com.example.ui.screens.admin.openLivePreviewInBrowser(context, liveUrl) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Watch Live", maxLines = 1) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    com.example.ui.screens.admin.shareLivePreviewUrl(context, tournament, liveUrl)
                    showQrDialog = false
                }) { Text("Share Link") }
            },
            dismissButton = {
                TextButton(onClick = { showQrDialog = false }) { Text("Close") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Cover Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(Color(0xFF0A1D3B), SgAccentBlue.copy(alpha = 0.7f))))
                .padding(bottom = 12.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tournament.name, style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 1)
                        Text("${TournamentFormat.fromRaw(tournament.format).title} · ${tournament.season} · ${tournament.status}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                    }
                    IconButton(onClick = { showQrDialog = true }) {
                        Icon(Icons.Default.QrCode2, contentDescription = "QR & Share", tint = Color.White)
                    }
                    if (canManage) {
                        IconButton(
                            onClick = onOpenAdmin,
                            modifier = Modifier.testTag("open_tournament_admin_button")
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin Dashboard", tint = SgWarningYellow)
                        }
                    }
                }
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = SgPrimaryBlue,
            edgePadding = 8.dp
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title, maxLines = 1) })
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> { // Overview
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            QuickCountCard("Teams", "${teams.count { it.registrationStatus != "REMOVED" }}/${tournament.maxTeams}", SgPrimaryBlue, Modifier.weight(1f))
                            QuickCountCard("Matches", "${matches.size}", SgSuccessGreen, Modifier.weight(1f))
                            QuickCountCard("Players", "${players.size}", SgWarningYellow, Modifier.weight(1f))
                        }
                    }
                    if (canManage) {
                        item {
                            Button(
                                onClick = onOpenAdmin,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Open Admin Dashboard", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    if (tournament.description.isNotBlank()) {
                        item {
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                                Text(tournament.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(14.dp))
                            }
                        }
                    }
                    if (tournament.sponsorName.isNotBlank()) {
                        item {
                            Surface(shape = RoundedCornerShape(12.dp), color = SgWarningYellow.copy(alpha = 0.14f), border = BorderStroke(1.dp, SgWarningYellow.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
                                Text("Official Sponsor: ${tournament.sponsorName}", style = MaterialTheme.typography.labelLarge, color = SgWarningYellow, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }
                    item {
                        Text("Standings Preview", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(Modifier.height(6.dp))
                        if (standings.isEmpty()) {
                            EmptyStateView(Icons.Default.EmojiEvents, "Add Teams to Begin", "Once teams are added in the Admin Dashboard, standings calculate automatically.")
                        } else {
                            StandingsTableCard(standings.take(6))
                        }
                    }
                }
                1 -> { // Matches
                    if (matches.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.SportsSoccer,
                                title = "No Fixtures Yet",
                                subtitle = "Add at least 2 teams and run the Automatic Fixture Generator in the Admin Dashboard."
                            )
                        }
                    } else {
                        items(matches, key = { it.id }) { m ->
                            TournamentMatchRow(m, onClick = { onOpenMatch("${tournament.id}:${m.id}") })
                        }
                    }
                }
                2 -> { // Rounds
                    val grouped = matches.groupBy { it.roundName }
                    if (grouped.isEmpty()) {
                        item { EmptyStateView(Icons.Default.SportsSoccer, "No Rounds Generated", "Rounds populate automatically when fixtures are created.") }
                    } else {
                        grouped.forEach { (roundName, roundMatches) ->
                            item {
                                Text(roundName, style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue, modifier = Modifier.padding(top = 6.dp))
                            }
                            items(roundMatches, key = { it.id }) { m -> TournamentMatchRow(m, onClick = { onOpenMatch("${tournament.id}:${m.id}") }) }
                        }
                    }
                }
                3 -> { // Bracket & Calendar
                    item {
                        Text("Tournament Bracket", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(Modifier.height(6.dp))
                        com.example.ui.components.KnockoutBracketViewer(
                            matches = matches,
                            onOpenMatch = { m -> onOpenMatch("${tournament.id}:${m.id}") }
                        )
                    }
                    item {
                        val conflicts = remember(matches, teams, tournament.doubleRoundRobin) {
                            TournamentEngine.detectFixtureConflicts(
                                matches = matches,
                                teams = teams.filter { it.registrationStatus != "REMOVED" },
                                doubleRoundRobin = tournament.doubleRoundRobin
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Schedule Validation", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(Modifier.height(6.dp))
                        com.example.ui.components.FixtureConflictWarningsPanel(conflicts)
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                        Text("Fixture Calendar", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(Modifier.height(6.dp))
                        com.example.ui.components.FixtureCalendarView(
                            matches = matches,
                            onOpenMatch = { m -> onOpenMatch("${tournament.id}:${m.id}") }
                        )
                    }
                }
                4 -> { // Standings
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Live Calculated Table", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            TextButton(onClick = {
                                val csv = TournamentEngine.exportStandingsCsv(tournament.name, standings)
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_SUBJECT, "${tournament.name} Standings")
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                }
                                context.startActivity(Intent.createChooser(send, "Export Standings CSV"))
                                onPostMessage("Exported standings CSV")
                            }) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Export CSV")
                            }
                        }
                    }
                    if (standings.isEmpty()) {
                        item { EmptyStateView(Icons.Default.EmojiEvents, "No Standings Yet", "Add teams and save match results to calculate points.") }
                    } else {
                        item { StandingsTableCard(standings) }
                    }
                }
                5 -> { // Teams
                    val activeTeamsList = teams.filter { it.registrationStatus != "REMOVED" }
                    if (activeTeamsList.isEmpty()) {
                        item { EmptyStateView(Icons.Default.Groups, "No Teams Registered", "Register or connect teams inside the Tournament Admin Dashboard.") }
                    } else {
                        items(activeTeamsList, key = { it.id }) { team ->
                            Surface(
                                onClick = { onOpenTeam(team.globalTeamId.ifBlank { team.id }, team.name) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    TeamCrestBadge(team.shortName, team.primaryColorHex, 40.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(team.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        val globalTag = if (team.globalTeamId.isNotBlank()) " · ID ${team.globalTeamId.take(6)}" else ""
                                        Text("${team.country} · Coach: ${team.coachName.ifBlank { "TBD" }}$globalTag", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (team.groupName.isNotBlank()) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = SgPrimaryBlue.copy(alpha = 0.16f)) {
                                            Text("Grp ${team.groupName}", style = MaterialTheme.typography.labelSmall, color = SgPrimaryBlue, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                6 -> { // Players
                    if (players.isEmpty()) {
                        item { EmptyStateView(Icons.Default.Groups, "No Players Registered", "Register squad players inside the Admin Dashboard.") }
                    } else {
                        items(players, key = { it.id }) { p ->
                            Surface(
                                onClick = { onOpenPlayer(p.globalPlayerId.ifBlank { p.id }, p.fullName) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(36.dp).background(SgAccentBlue.copy(alpha = 0.25f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                                        Text("#${p.shirtNumber}", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(p.fullName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        val squadLabel = com.example.data.model.SquadRole.fromRaw(p.squadRole).label
                                        Text("${p.teamName} · ${p.position} · $squadLabel", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("${p.goals}G / ${p.assists}A", style = MaterialTheme.typography.labelLarge, color = SgSuccessGreen)
                                }
                            }
                        }
                    }
                }
                7 -> { // Statistics
                    if (players.isEmpty()) {
                        item { EmptyStateView(Icons.Default.EmojiEvents, "No Statistics Yet", "Player stats and Golden Boot / Golden Glove awards appear after matches are recorded.") }
                    } else {
                        item {
                            val topScorer = players.maxByOrNull { it.goals }
                            val topKeeper = players.filter { it.position == "GK" }.maxByOrNull { it.cleanSheets }
                            val bestPlayer = players.maxByOrNull { it.rating }
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Tournament Awards", style = MaterialTheme.typography.titleMedium, color = SgWarningYellow)
                                    Text("Golden Boot: ${topScorer?.fullName ?: "-"} (${topScorer?.goals ?: 0} goals)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Golden Glove: ${topKeeper?.fullName ?: "-"} (${topKeeper?.cleanSheets ?: 0} clean sheets)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Best Player: ${bestPlayer?.fullName ?: "-"} (${String.format("%.1f", bestPlayer?.rating ?: 0.0)} rating)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                        items(players.sortedByDescending { it.goals + it.assists }) { p ->
                            Surface(
                                onClick = { onOpenPlayer(p.globalPlayerId.ifBlank { p.id }, p.fullName) },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(p.fullName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text(p.teamName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("${p.goals}G · ${p.assists}A · ${p.yellowCards}Y · ${p.redCards}R", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue)
                                }
                            }
                        }
                    }
                }
                8 -> { // Media
                    if (media.isEmpty()) {
                        item { EmptyStateView(Icons.Default.PhotoLibrary, "No Media Items Yet", "Add HTTPS photo or highlight video links in the Admin Dashboard.") }
                    } else {
                        items(media, key = { it.id }) { m ->
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("${m.mediaType} · ${m.category}", style = MaterialTheme.typography.labelSmall, color = SgPrimaryBlue)
                                    Text(m.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    if (m.description.isNotBlank()) Text(m.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(m.mediaUrl, style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                9 -> { // News
                    if (news.isEmpty()) {
                        item { EmptyStateView(Icons.Default.Share, "No Announcements Yet", "Publish official tournament news in the Admin Dashboard.") }
                    } else {
                        items(news, key = { it.id }) { n ->
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(n.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = SgPrimaryBlue)
                                    Text(n.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Spacer(Modifier.height(4.dp))
                                    Text(n.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    Text("By ${n.authorName}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                                }
                            }
                        }
                    }
                }
                10 -> { // Information
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Competition Information", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                                InfoLine("Format", TournamentFormat.fromRaw(tournament.format).title)
                                InfoLine("Location", "${tournament.location.ifBlank { "TBD" }}, ${tournament.country}")
                                InfoLine("Dates", "${tournament.startDate} → ${tournament.endDate}")
                                InfoLine("Registration", "${tournament.registrationMode} (Deadline: ${tournament.registrationDeadline})")
                                InfoLine("Points", "Win ${tournament.winPoints} · Draw ${tournament.drawPoints} · Loss ${tournament.lossPoints}")
                                InfoLine("Duration", "${tournament.matchDurationMinutes} minutes")
                                InfoLine("Visibility", tournament.visibility)
                                InfoLine("Rules", tournament.rulesText.ifBlank { "Standard FIFA rules" })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCountCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = modifier) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TournamentMatchRow(m: TournamentMatchDoc, onClick: () -> Unit = {}) {
    val status = MatchStatus.fromRaw(m.status)
    val clockSnap = com.example.ui.components.rememberMatchClockSnapshot(m)
    Surface(onClick = onClick, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${m.roundName} · ${m.venue}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), maxLines = 1)
                Spacer(Modifier.width(6.dp))
                com.example.ui.components.LiveClockBadge(snapshot = clockSnap, compact = true)
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TeamCrestBadge(m.homeShort.ifBlank { "H" }, m.homeColorHex, 28.dp)
                Spacer(Modifier.width(8.dp))
                Text(m.homeTeamName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f), maxLines = 1)
                Text(
                    text = if (status == MatchStatus.SCHEDULED) m.kickoffTime else "${m.homeScore} - ${m.awayScore}",
                    style = MaterialTheme.typography.titleMedium,
                    color = SgPrimaryBlue,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Text(m.awayTeamName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f), maxLines = 1)
                Spacer(Modifier.width(8.dp))
                TeamCrestBadge(m.awayShort.ifBlank { "A" }, m.awayColorHex, 28.dp)
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun DeterministicQrGraphic(seed: String) {
    val grid = 15
    Canvas(
        modifier = Modifier
            .size(160.dp)
            .background(Color.White, RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        val cell = size.width / grid
        var hash = seed.hashCode()
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val corner = (r < 4 && c < 4) || (r < 4 && c >= grid - 4) || (r >= grid - 4 && c < 4)
                val fill = if (corner) {
                    (r == 0 || r == 3 || c == 0 || c == 3 || r == grid - 1 || r == grid - 4 || c == grid - 1 || c == grid - 4)
                } else {
                    hash = hash * 31 + r * 17 + c * 13
                    abs(hash) % 3 != 0
                }
                if (fill) {
                    drawRect(Color(0xFF080B10), topLeft = Offset(c * cell, r * cell), size = Size(cell, cell))
                }
            }
        }
    }
}
