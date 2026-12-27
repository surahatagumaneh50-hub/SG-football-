package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OnlinePrediction
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MatchDetailItem
import com.example.data.model.MatchEventDoc
import com.example.data.model.MatchEventType
import com.example.data.model.MatchStatus
import com.example.data.model.PlayerMatchRating
import com.example.data.model.SpecialMatchThemeConfig
import com.example.data.model.StandingRow
import com.example.domain.PlayerRatingEngine
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LiveClockBadge
import com.example.ui.components.LiveScoreboardClockPanel
import com.example.ui.components.PitchFormationView
import com.example.ui.components.SpecialMatchThemeBanner
import com.example.ui.components.StandingsTableCard
import com.example.ui.components.StatComparisonBar
import com.example.ui.components.TeamCrestBadge
import com.example.ui.components.rememberMatchClockSnapshot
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
    liveEventDocs: List<MatchEventDoc> = emptyList(),
    playerRatingOverrides: Map<String, Double> = emptyMap(),
    isAdmin: Boolean = false,
    onOverrideRating: (playerId: String, playerName: String, rating: Double) -> Unit = { _, _, _ -> },
    predictionsEnabled: Boolean = true,
    hasExistingPrediction: Boolean = false,
    onPredict: (() -> Unit)? = null,
    onBack: () -> Unit,
    onWatchLive: (MatchDetailItem) -> Unit,
    onOpenTeam: (teamId: String, teamName: String) -> Unit = { _, _ -> },
    onOpenPlayer: (playerId: String, playerName: String) -> Unit = { _, _ -> },
    specialMatchTheme: SpecialMatchThemeConfig? = null
) {
    BackHandler(onBack = onBack)
    val tabs = listOf("Overview", "Lineups", "Statistics", "Commentary", "H2H", "Standings", "Player Ratings")
    var selectedTab by remember { mutableIntStateOf(0) }
    var overrideTarget by remember { mutableStateOf<PlayerMatchRating?>(null) }
    var overrideSliderValue by remember { mutableFloatStateOf(7.0f) }

    val computedRatings = remember(liveEventDocs, publishedLineupPlayers, match.homeScore, match.awayScore, match.minute, playerRatingOverrides) {
        PlayerRatingEngine.computeRatings(
            events = liveEventDocs,
            lineupPlayers = publishedLineupPlayers,
            homeShort = match.homeTeam.shortName,
            awayShort = match.awayTeam.shortName,
            homeScore = match.homeScore,
            awayScore = match.awayScore,
            matchMinute = match.minute.coerceAtLeast(if (match.status == MatchStatus.FINISHED) 90 else 1),
            adminOverrides = playerRatingOverrides
        )
    }
    val motm = computedRatings.firstOrNull { it.isManOfTheMatch }

    overrideTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { overrideTarget = null },
            title = { Text("Adjust Player Rating") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${target.playerName} (${target.teamShort})", style = MaterialTheme.typography.titleSmall)
                    Text("Calculated: ${String.format("%.1f", target.rating)} · ${target.breakdownNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Override: ${String.format("%.1f", overrideSliderValue)} / 10.0", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                    Slider(
                        value = overrideSliderValue,
                        onValueChange = { overrideSliderValue = (kotlin.math.round(it * 10f) / 10f) },
                        valueRange = 1f..10f,
                        colors = SliderDefaults.colors(thumbColor = SgPrimaryBlue, activeTrackColor = SgPrimaryBlue)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onOverrideRating(target.playerId, target.playerName, overrideSliderValue.toDouble())
                    overrideTarget = null
                }) { Text("Save Override") }
            },
            dismissButton = {
                TextButton(onClick = { overrideTarget = null }) { Text("Cancel") }
            }
        )
    }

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
                    if (match.status == MatchStatus.LIVE) {
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = SgLiveRed,
                            modifier = Modifier.padding(end = 10.dp)
                        ) {
                            Text(
                                "● LIVE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (specialMatchTheme != null) {
                    SpecialMatchThemeBanner(
                        theme = specialMatchTheme,
                        homeShort = match.homeTeam.shortName,
                        awayShort = match.awayTeam.shortName,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                val clockSnap = rememberMatchClockSnapshot(match)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenTeam(match.homeTeam.id, match.homeTeam.name) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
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
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenTeam(match.awayTeam.id, match.awayTeam.name) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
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

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                ) {
                    if (match.hasAuthorizedStream) {
                        Button(
                            onClick = { onWatchLive(match) },
                            colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                            shape = RoundedCornerShape(50.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(match.streamBroadcaster.ifBlank { "Official Stream Guide" }, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (match.status == MatchStatus.SCHEDULED && predictionsEnabled && onPredict != null) {
                        OutlinedButton(
                            onClick = onPredict,
                            shape = RoundedCornerShape(50.dp),
                            border = BorderStroke(1.dp, SgWarningYellow),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SgWarningYellow),
                            modifier = Modifier.height(48.dp).testTag("match_center_predict_button")
                        ) {
                            Icon(Icons.Default.OnlinePrediction, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (hasExistingPrediction) "EDIT PICK" else "PREDICT", style = MaterialTheme.typography.labelLarge)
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
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    InfoMiniStat(Icons.Default.Stadium, "Stadium", match.stadium.ifBlank { "N/A" })
                                    InfoMiniStat(Icons.Default.Timer, "Referee", match.referee.ifBlank { "N/A" })
                                }
                                if (match.attendance.isNotBlank()) {
                                    InfoMiniStat(Icons.Default.People, "Attendance", match.attendance)
                                }
                            }
                        }
                    }
                    if (motm != null) {
                        item {
                            Surface(
                                onClick = { onOpenPlayer(motm.playerId, motm.playerName) },
                                shape = RoundedCornerShape(14.dp),
                                color = SgWarningYellow.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, SgWarningYellow.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Star, contentDescription = "Man of the Match", tint = SgWarningYellow, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("MAN OF THE MATCH", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgWarningYellow)
                                        Text("${motm.playerName} (${motm.teamShort}) · ${motm.breakdownNote}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Surface(shape = RoundedCornerShape(8.dp), color = SgWarningYellow) {
                                        Text(String.format("%.1f", motm.rating), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color(0xFF080B10), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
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
                                onClick = {
                                    if (ev.type != MatchEventType.HALF_TIME && ev.type != MatchEventType.FULL_TIME && ev.type != MatchEventType.VAR) {
                                        onOpenPlayer("", ev.playerName)
                                    }
                                },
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
                                com.example.ui.components.PublishedLineupPitch(
                                    players = homePs,
                                    formationLabel = pubHome.formation,
                                    teamColorHex = pubHome.teamColorHex.ifBlank { match.homeTeam.primaryColorHex },
                                    onPlayerClick = { lp -> onOpenPlayer(lp.playerId, lp.fullName) }
                                )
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
                                com.example.ui.components.PublishedLineupPitch(
                                    players = awayPs,
                                    formationLabel = pubAway.formation,
                                    teamColorHex = pubAway.teamColorHex.ifBlank { match.awayTeam.primaryColorHex },
                                    onPlayerClick = { lp -> onOpenPlayer(lp.playerId, lp.fullName) }
                                )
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
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Official Team Statistics", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Verified data unavailable — displaying N/A rather than invented figures.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    listOf("Possession", "Total Shots", "Shots on Target", "Shots off Target", "Corners", "Fouls", "Yellow Cards", "Red Cards", "Offsides", "Passes", "Pass Accuracy", "Saves", "Expected Goals (xG)").forEach { label ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("N/A", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                            Text("N/A", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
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
                6 -> { // Player Ratings
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Transparent Rating Formula", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                                Text(PlayerRatingEngine.FORMULA_SUMMARY, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Derived from recorded match events & lineup minutes — never random estimates.", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                            }
                        }
                    }
                    if (computedRatings.isEmpty()) {
                        item {
                            EmptyStateView(
                                Icons.Default.Star,
                                "Player Ratings Pending",
                                "Ratings calculate automatically once lineups are published or live match events are recorded."
                            )
                        }
                    } else {
                        items(computedRatings, key = { "${it.teamSide}_${it.playerId}" }) { r ->
                            val badgeColor = when {
                                r.rating >= 8.0 -> SgSuccessGreen
                                r.rating >= 7.0 -> SgPrimaryBlue
                                r.rating >= 6.0 -> SgWarningYellow
                                else -> SgLiveRed
                            }
                            Surface(
                                onClick = { onOpenPlayer(r.playerId, r.playerName) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (r.isManOfTheMatch) SgWarningYellow.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (r.isManOfTheMatch) SgWarningYellow.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(badgeColor.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(String.format("%.1f", r.rating), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = badgeColor)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(r.playerName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                            if (r.isManOfTheMatch) {
                                                Text("★ MOTM", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgWarningYellow)
                                            }
                                        }
                                        Text(
                                            "${r.teamShort} · ${if (r.shirtNumber > 0) "#${r.shirtNumber} · " else ""}${r.position} · ${r.minutesPlayed}'",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "${r.breakdownNote}${if (r.isAdminOverride) " · Admin Verified" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SgSecondaryBlue
                                        )
                                    }
                                    if (isAdmin) {
                                        IconButton(
                                            onClick = {
                                                overrideTarget = r
                                                overrideSliderValue = r.rating.toFloat()
                                            }
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Override rating", tint = SgPrimaryBlue, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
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
