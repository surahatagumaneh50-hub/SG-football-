package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OnlinePrediction
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MatchDetailItem
import com.example.data.model.MatchStatus
import com.example.data.model.PredictionCalculationStatus
import com.example.data.model.PredictionDoc
import com.example.data.model.PredictionLeaderboardEntry
import com.example.data.model.TournamentDoc
import com.example.ui.components.EmptyStateView
import com.example.ui.components.TeamCrestBadge
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow
import com.example.viewmodel.PredictionsViewModel

@Composable
fun PredictionsScreen(
    predictionsVm: PredictionsViewModel,
    matches: List<MatchDetailItem>,
    tournaments: List<TournamentDoc>,
    currentUserId: String?,
    onOpenMatch: (String) -> Unit,
    onOpenPredictDialog: (MatchDetailItem) -> Unit,
    onSignInPrompt: () -> Unit
) {
    val settings by predictionsVm.settings.collectAsStateWithLifecycle()
    val userPicks by predictionsVm.userPredictions.collectAsStateWithLifecycle()
    val history by predictionsVm.userHistory.collectAsStateWithLifecycle()
    val globalBoard by predictionsVm.globalLeaderboard.collectAsStateWithLifecycle()
    val weeklyBoard by predictionsVm.weeklyLeaderboard.collectAsStateWithLifecycle()
    val monthlyBoard by predictionsVm.monthlyLeaderboard.collectAsStateWithLifecycle()
    val friendsBoard by predictionsVm.friendsLeaderboard.collectAsStateWithLifecycle()
    val achievements by predictionsVm.achievements.collectAsStateWithLifecycle()
    val challenges by predictionsVm.weeklyChallenges.collectAsStateWithLifecycle()

    val tabs = listOf("Upcoming", "My Picks", "History", "Leaderboards", "Badges")
    var selectedTab by remember { mutableIntStateOf(0) }
    var boardScope by remember { mutableStateOf("Global") }
    var selectedTournamentId by remember { mutableStateOf<String?>(null) }

    val upcoming = remember(matches, settings.eligibleCompetitionIds) {
        matches.filter { m ->
            m.status == MatchStatus.SCHEDULED &&
                (settings.eligibleCompetitionIds.isEmpty() ||
                    m.competitionId in settings.eligibleCompetitionIds ||
                    m.id.substringBefore(":") in settings.eligibleCompetitionIds)
        }
    }
    val userPoints = remember(userPicks) {
        userPicks.filter { it.statusEnum == PredictionCalculationStatus.SCORED }.sumOf { it.pointsAwarded }
    }
    val myRank = remember(globalBoard, currentUserId) {
        globalBoard.firstOrNull { it.userId == currentUserId }?.position
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Hero Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFF0A2044), SgCard)))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("SG PREDICTIONS", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                        Text("Free-to-play entertainment · Points, badges & leaderboards only", style = MaterialTheme.typography.labelSmall, color = SgSuccessGreen)
                    }
                    Surface(shape = RoundedCornerShape(50.dp), color = SgWarningYellow.copy(alpha = 0.18f)) {
                        Text(
                            if (settings.predictionsEnabled) "OPEN" else "PAUSED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SgWarningYellow,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PredKpi("Points", "$userPoints", SgPrimaryBlue, Modifier.weight(1f))
                    PredKpi("Rank", myRank?.let { "#$it" } ?: "—", SgWarningYellow, Modifier.weight(1f))
                    PredKpi("Picks", "${userPicks.size}", SgSuccessGreen, Modifier.weight(1f))
                    PredKpi("Exact", "${userPicks.count { it.exactScoreHit }}", SgSecondaryBlue, Modifier.weight(1f))
                }
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = SgPrimaryBlue,
            edgePadding = 8.dp
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(label, maxLines = 1) })
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (currentUserId.isNullOrBlank() && (selectedTab == 1 || selectedTab == 2 || selectedTab == 4)) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.OnlinePrediction,
                        title = "Sign In to Track Predictions",
                        subtitle = "Create predictions, climb the leaderboard, and unlock badges.",
                        actionLabel = "Sign In",
                        onAction = onSignInPrompt
                    )
                }
            } else {
                when (selectedTab) {
                    0 -> { // Upcoming
                        if (upcoming.isNotEmpty()) {
                            val featured = upcoming.first()
                            item {
                                Text("FEATURED MATCH", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgWarningYellow)
                                Spacer(Modifier.height(6.dp))
                                PredictionMatchCard(
                                    match = featured,
                                    existing = userPicks.firstOrNull { it.matchId == featured.id },
                                    featured = true,
                                    enabled = settings.predictionsEnabled,
                                    onOpenMatch = { onOpenMatch(featured.id) },
                                    onPredict = { onOpenPredictDialog(featured) }
                                )
                            }
                            if (upcoming.size > 1) {
                                item {
                                    Text("AVAILABLE MATCHES (${upcoming.size - 1})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue, modifier = Modifier.padding(top = 4.dp))
                                }
                                items(upcoming.drop(1), key = { it.id }) { m ->
                                    PredictionMatchCard(
                                        match = m,
                                        existing = userPicks.firstOrNull { it.matchId == m.id },
                                        featured = false,
                                        enabled = settings.predictionsEnabled,
                                        onOpenMatch = { onOpenMatch(m.id) },
                                        onPredict = { onOpenPredictDialog(m) }
                                    )
                                }
                            }
                        } else {
                            item {
                                EmptyStateView(Icons.Default.OnlinePrediction, "No Upcoming Matches Open", "Scheduled fixtures appear here automatically for predictions before kickoff.")
                            }
                        }
                    }
                    1 -> { // My Picks
                        val active = userPicks.filter { it.statusEnum == PredictionCalculationStatus.PENDING || it.statusEnum == PredictionCalculationStatus.LOCKED }
                        if (active.isEmpty()) {
                            item { EmptyStateView(Icons.Default.OnlinePrediction, "No Active Predictions", "Tap PREDICT on an upcoming match to make your call.") }
                        } else {
                            items(active, key = { it.effectiveId }) { p ->
                                UserPredictionCard(p) {
                                    matches.firstOrNull { it.id == p.matchId }?.let { onOpenPredictDialog(it) }
                                }
                            }
                        }
                    }
                    2 -> { // History
                        if (history.isEmpty()) {
                            item { EmptyStateView(Icons.Default.History, "No Scored Predictions Yet", "Results appear automatically once matches finish and official scores are confirmed.") }
                        } else {
                            items(history, key = { it.effectiveId }) { p ->
                                UserPredictionCard(p) { onOpenMatch(p.matchId) }
                            }
                        }
                    }
                    3 -> { // Leaderboards
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Global", "Weekly", "Monthly", "Tournament", "Friends").forEach { scope ->
                                    item {
                                        FilterChip(
                                            selected = boardScope == scope,
                                            onClick = { boardScope = scope },
                                            label = { Text(scope) }
                                        )
                                    }
                                }
                            }
                        }
                        if (boardScope == "Tournament" && tournaments.isNotEmpty()) {
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(tournaments, key = { it.id }) { t ->
                                        FilterChip(
                                            selected = (selectedTournamentId ?: tournaments.first().id) == t.id,
                                            onClick = { selectedTournamentId = t.id },
                                            label = { Text(t.shortCode.ifBlank { t.name.take(12) }, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                        val activeBoard = when (boardScope) {
                            "Weekly" -> weeklyBoard
                            "Monthly" -> monthlyBoard
                            "Friends" -> friendsBoard
                            "Tournament" -> {
                                val tId = selectedTournamentId ?: tournaments.firstOrNull()?.id.orEmpty()
                                if (tId.isNotBlank()) predictionsVm.tournamentLeaderboard(tId) else emptyList()
                            }
                            else -> globalBoard
                        }
                        if (activeBoard.isEmpty()) {
                            item { EmptyStateView(Icons.Default.Leaderboard, "Leaderboard Empty", "Submit predictions on upcoming fixtures to claim the top spot.") }
                        } else {
                            items(activeBoard, key = { it.userId }) { row ->
                                LeaderboardRowCard(row, isCurrentUser = row.userId == currentUserId)
                            }
                        }
                    }
                    4 -> { // Badges & Weekly Challenges
                        item {
                            Text("WEEKLY CHALLENGES", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgWarningYellow)
                        }
                        items(challenges, key = { it.id }) { c ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(c.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${c.progress}/${c.target}", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
                                    }
                                    Text(c.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    LinearProgressIndicator(
                                        progress = { (c.progress.toFloat() / c.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                                        color = if (c.progress >= c.target) SgSuccessGreen else SgPrimaryBlue,
                                        trackColor = SgCard,
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text("ACHIEVEMENTS", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue)
                        }
                        items(achievements, key = { it.id }) { a ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (a.unlocked) SgAccentBlue.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (a.unlocked) SgPrimaryBlue.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (a.unlocked) Icons.Default.Verified else Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = if (a.unlocked) SgWarningYellow else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(a.title, style = MaterialTheme.typography.titleSmall, color = if (a.unlocked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(a.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(if (a.unlocked) "UNLOCKED" else "LOCKED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (a.unlocked) SgSuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant)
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
private fun PredKpi(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(12.dp), color = SgCard, border = BorderStroke(1.dp, color.copy(alpha = 0.35f)), modifier = modifier) {
        Column(Modifier.padding(vertical = 8.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PredictionMatchCard(
    match: MatchDetailItem,
    existing: PredictionDoc?,
    featured: Boolean,
    enabled: Boolean,
    onOpenMatch: () -> Unit,
    onPredict: () -> Unit
) {
    Surface(
        onClick = onOpenMatch,
        shape = RoundedCornerShape(16.dp),
        color = if (featured) Color(0xFF102447) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (featured) SgWarningYellow.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${match.competitionName} · ${match.dateLabel}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                Text(match.timeLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgWarningYellow)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    TeamCrestBadge(match.homeTeam.shortName, match.homeTeam.primaryColorHex, 34.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(match.homeTeam.name, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
                }
                Text("VS", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue, modifier = Modifier.padding(horizontal = 8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, modifier = Modifier.weight(1f)) {
                    Text(match.awayTeam.name, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
                    Spacer(Modifier.width(8.dp))
                    TeamCrestBadge(match.awayTeam.shortName, match.awayTeam.primaryColorHex, 34.dp)
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                if (existing != null) {
                    Surface(shape = RoundedCornerShape(8.dp), color = SgSuccessGreen.copy(alpha = 0.16f)) {
                        Text(
                            "Your Pick: ${existing.predictedHomeScore}-${existing.predictedAwayScore} (${existing.outcomeEnum.shortLabel})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SgSuccessGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                } else {
                    Text("No pick yet", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    enabled = enabled,
                    onClick = onPredict,
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                    modifier = Modifier.height(48.dp).testTag("predict_button_${match.id}")
                ) {
                    Text(if (existing != null) "EDIT PICK" else "PREDICT", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun UserPredictionCard(p: PredictionDoc, onClick: () -> Unit) {
    val statusColor = when (p.statusEnum) {
        PredictionCalculationStatus.SCORED -> if (p.pointsAwarded > 0) SgSuccessGreen else SgLiveRed
        PredictionCalculationStatus.VOID -> SgWarningYellow
        PredictionCalculationStatus.LOCKED -> SgSecondaryBlue
        PredictionCalculationStatus.PENDING -> SgPrimaryBlue
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${p.homeTeamName} vs ${p.awayTeamName}", style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text("${p.competitionName} · ${p.kickoffLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Pick: ${p.predictedHomeScore}-${p.predictedAwayScore}", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
                    if (p.locked) Icon(Icons.Default.Lock, contentDescription = "Locked", tint = SgSecondaryBlue, modifier = Modifier.size(14.dp))
                    if (p.exactScoreHit) Text("EXACT!", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgWarningYellow)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    when (p.statusEnum) {
                        PredictionCalculationStatus.SCORED -> "+${p.pointsAwarded} pts"
                        PredictionCalculationStatus.VOID -> "VOID"
                        PredictionCalculationStatus.LOCKED -> "LOCKED"
                        PredictionCalculationStatus.PENDING -> "PENDING"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = statusColor
                )
            }
        }
    }
}

@Composable
private fun LeaderboardRowCard(row: PredictionLeaderboardEntry, isCurrentUser: Boolean) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isCurrentUser) SgAccentBlue.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (isCurrentUser) SgPrimaryBlue else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (row.position <= 3) SgWarningYellow.copy(alpha = 0.22f) else SgCard),
                contentAlignment = Alignment.Center
            ) {
                Text("#${row.position}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = if (row.position <= 3) SgWarningYellow else SgPrimaryBlue)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(row.username + if (isCurrentUser) " (You)" else "", style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text("${row.totalPredictions} picks · ${row.correctPredictions} right · ${row.exactScores} exact · ${row.accuracyPercent}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("${row.totalPoints} pts", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = SgSuccessGreen)
        }
    }
}
