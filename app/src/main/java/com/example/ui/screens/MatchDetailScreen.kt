package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LiveClockBadge
import com.example.ui.components.LiveScoreboardClockPanel
import com.example.ui.components.rememberMatchClockSnapshot
import com.example.data.model.MatchDetailItem
import com.example.data.model.MatchEventType
import com.example.data.model.MatchStatus
import com.example.data.model.StandingRow
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PitchFormationView
import com.example.ui.components.StandingsTableCard
import com.example.ui.components.StatComparisonBar
import com.example.ui.components.TeamCrestBadge
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@Composable
fun MatchDetailScreen(
    match: MatchDetailItem,
    standings: List<StandingRow>,
    publishedLineups: List<com.example.data.model.MatchLineupDoc> = emptyList(),
    publishedLineupPlayers: List<com.example.data.model.LineupPlayerDoc> = emptyList(),
    matchSubstitutions: List<com.example.data.model.MatchSubstitutionDoc> = emptyList(),
    onBack: () -> Unit,
    onWatchLive: (MatchDetailItem) -> Unit
) {
    BackHandler(onBack = onBack)
    val tabs = listOf("Overview", "Lineups", "Statistics", "Commentary", "H2H", "Standings")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Hero Scoreboard Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFF0C2144), SgCard)))
                .padding(bottom = 14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(match.competitionName, style = MaterialTheme.typography.titleSmall, color = SgSecondaryBlue)
                        Text("${match.dateLabel} · ${match.stadium}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                    }
                }

                val clockSnap = rememberMatchClockSnapshot(match)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        TeamCrestBadge(match.homeTeam.shortName, match.homeTeam.primaryColorHex, 54.dp, match.homeTeam.secondaryColorHex)
                        Spacer(Modifier.height(6.dp))
                        Text(match.homeTeam.name, style = MaterialTheme.typography.titleSmall, color = Color.White, textAlign = TextAlign.Center)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(
                            text = if (match.status == MatchStatus.SCHEDULED) "VS" else "${match.homeScore} - ${match.awayScore}",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp),
                            color = Color.White
                        )
                        if (match.status == MatchStatus.LIVE) {
                            LiveClockBadge(snapshot = clockSnap, compact = false)
                        } else if (match.halfTimeScore.isNotBlank()) {
                            Text("HT: ${match.halfTimeScore}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                        } else {
                            LiveClockBadge(snapshot = clockSnap, compact = true, showStoppageChip = false)
                        }
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        TeamCrestBadge(match.awayTeam.shortName, match.awayTeam.primaryColorHex, 54.dp, match.awayTeam.secondaryColorHex)
                        Spacer(Modifier.height(6.dp))
                        Text(match.awayTeam.name, style = MaterialTheme.typography.titleSmall, color = Color.White, textAlign = TextAlign.Center)
                    }
                }

                if (match.status == MatchStatus.LIVE) {
                    LiveScoreboardClockPanel(
                        snapshot = clockSnap,
                        isSyncPending = match.isSyncPending,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                if (match.hasAuthorizedStream) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        Button(
                            onClick = { onWatchLive(match) },
                            colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                            shape = RoundedCornerShape(50.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(match.streamBroadcaster.ifBlank { "Official Stream Guide" }, style = MaterialTheme.typography.labelLarge)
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
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                InfoMiniStat(Icons.Default.Stadium, "Stadium", match.stadium)
                                InfoMiniStat(Icons.Default.Timer, "Referee", match.referee)
                            }
                        }
                    }
                    if (match.events.isEmpty()) {
                        item {
                            EmptyStateView(Icons.Default.Timer, "No Match Events Yet", "Events such as goals, cards, VAR checks, and substitutions will appear here.")
                        }
                    } else {
                        items(match.events) { ev ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (ev.extraMinute > 0) "${ev.minute}+${ev.extraMinute}'" else "${ev.minute}'",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SgPrimaryBlue,
                                        modifier = Modifier.width(44.dp)
                                    )
                                    val badgeColor = when (ev.type) {
                                        MatchEventType.GOAL, MatchEventType.PENALTY -> SgSuccessGreen
                                        MatchEventType.YELLOW_CARD -> SgWarningYellow
                                        MatchEventType.RED_CARD -> SgLiveRed
                                        MatchEventType.SUBSTITUTION -> SgPrimaryBlue
                                        MatchEventType.VAR -> SgSecondaryBlue
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(badgeColor.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when (ev.type) {
                                            MatchEventType.SUBSTITUTION -> Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = badgeColor, modifier = Modifier.size(16.dp))
                                            else -> Icon(Icons.Default.SportsSoccer, contentDescription = null, tint = badgeColor, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ev.playerName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        if (ev.secondaryText.isNotBlank()) {
                                            Text(ev.secondaryText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Text(
                                        text = if (ev.isHome) match.homeTeam.shortName else match.awayTeam.shortName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SgSecondaryBlue
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    val pubHome = publishedLineups.firstOrNull { it.teamSide.equals("HOME", true) && it.status == "PUBLISHED" }
                    val pubAway = publishedLineups.firstOrNull { it.teamSide.equals("AWAY", true) && it.status == "PUBLISHED" }
                    val hasPublished = pubHome != null || pubAway != null
                    if (!hasPublished && match.homeLineup.isEmpty()) {
                        item {
                            EmptyStateView(Icons.Default.SportsSoccer, "Lineups Pending", "Starting elevens and formations will be published before kickoff.")
                        }
                    } else if (hasPublished) {
                        if (pubHome != null) {
                            val homePs = publishedLineupPlayers.filter { it.teamSide.equals("HOME", true) }
                            val homeBench = homePs.filter { it.role == "SUBSTITUTE" }
                            item {
                                Text("${match.homeTeam.name} (${pubHome.formation})${if (pubHome.coachName.isNotBlank()) " · Coach: ${pubHome.coachName}" else ""}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                                Spacer(Modifier.height(6.dp))
                                com.example.ui.components.PublishedLineupPitch(homePs, pubHome.formation, pubHome.teamColorHex.ifBlank { match.homeTeam.primaryColorHex })
                                if (homeBench.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text("Substitutes: ${homeBench.joinToString { "#${it.shirtNumber} ${it.fullName}${if (it.subbedOnMinute >= 0) " (▲${it.subbedOnMinute}')" else ""}" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        if (pubAway != null) {
                            val awayPs = publishedLineupPlayers.filter { it.teamSide.equals("AWAY", true) }
                            val awayBench = awayPs.filter { it.role == "SUBSTITUTE" }
                            item {
                                Spacer(Modifier.height(10.dp))
                                Text("${match.awayTeam.name} (${pubAway.formation})${if (pubAway.coachName.isNotBlank()) " · Coach: ${pubAway.coachName}" else ""}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgSuccessGreen)
                                Spacer(Modifier.height(6.dp))
                                com.example.ui.components.PublishedLineupPitch(awayPs, pubAway.formation, pubAway.teamColorHex.ifBlank { match.awayTeam.primaryColorHex })
                                if (awayBench.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text("Substitutes: ${awayBench.joinToString { "#${it.shirtNumber} ${it.fullName}${if (it.subbedOnMinute >= 0) " (▲${it.subbedOnMinute}')" else ""}" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        if (matchSubstitutions.isNotEmpty()) {
                            item {
                                Spacer(Modifier.height(8.dp))
                                Text("SUBSTITUTIONS (${matchSubstitutions.size})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue)
                            }
                            items(matchSubstitutions) { sub ->
                                com.example.ui.components.SubstitutionRowBadge(
                                    playerOffNumber = sub.playerOffNumber.toInt(),
                                    playerOffName = sub.playerOffName,
                                    playerOnNumber = sub.playerOnNumber.toInt(),
                                    playerOnName = sub.playerOnName,
                                    minuteLabel = com.example.domain.MatchClockEngine.formatEventMinute(sub.minute.toInt(), sub.extraMinute.toInt()),
                                    reason = sub.teamName.take(12)
                                )
                            }
                        }
                    } else {
                        item {
                            Text("${match.homeTeam.name} (${match.homeFormation}) · Coach: ${match.homeTeam.coachName}", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                            Spacer(Modifier.height(6.dp))
                            PitchFormationView(match.homeLineup, match.homeTeam.primaryColorHex, match.homeFormation)
                            if (match.homeBench.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Subs: ${match.homeBench.joinToString()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        item {
                            Spacer(Modifier.height(10.dp))
                            Text("${match.awayTeam.name} (${match.awayFormation}) · Coach: ${match.awayTeam.coachName}", style = MaterialTheme.typography.titleSmall, color = SgSuccessGreen)
                            Spacer(Modifier.height(6.dp))
                            PitchFormationView(match.awayLineup, match.awayTeam.primaryColorHex, match.awayFormation)
                            if (match.awayBench.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Subs: ${match.awayBench.joinToString()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                2 -> {
                    if (match.stats.isEmpty()) {
                        item {
                            EmptyStateView(Icons.Default.Timer, "No Statistics Yet", "Possession, shots, corners, fouls, and saves update once kickoff starts.")
                        }
                    } else {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(match.homeTeam.shortName, style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                                        Text("TEAM STATS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(match.awayTeam.shortName, style = MaterialTheme.typography.titleSmall, color = SgSuccessGreen)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    match.stats.forEach { StatComparisonBar(it) }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    if (match.commentary.isEmpty()) {
                        item {
                            EmptyStateView(Icons.Default.Timer, "Commentary Unavailable", "Live text commentary will appear here during the match.")
                        }
                    } else {
                        items(match.commentary) { c ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (c.isHighlight) SgAccentBlue.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (c.isHighlight) SgPrimaryBlue.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp)) {
                                    Text(c.minute, style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue, modifier = Modifier.width(38.dp))
                                    Text(c.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
                4 -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Head-to-Head Summary", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(12.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    H2HStatPill(match.homeTeam.shortName, match.h2h.homeWins, SgPrimaryBlue)
                                    H2HStatPill("Draws", match.h2h.draws, SgWarningYellow)
                                    H2HStatPill(match.awayTeam.shortName, match.h2h.awayWins, SgSuccessGreen)
                                }
                                Spacer(Modifier.height(12.dp))
                                match.h2h.recentMeetings.forEach { scoreLine ->
                                    Text(scoreLine, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 3.dp))
                                }
                            }
                        }
                    }
                }
                5 -> {
                    item { StandingsTableCard(standings) }
                }
            }
        }
    }
}

@Composable
private fun InfoMiniStat(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun H2HStatPill(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$count", style = MaterialTheme.typography.displayMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
