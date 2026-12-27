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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppStrings
import com.example.data.model.CompetitionInfo
import com.example.data.model.PlayerLeaderboardEntry
import com.example.data.model.TournamentDoc
import com.example.data.model.TournamentFormat
import com.example.data.model.TournamentStatus
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.TeamCrestBadge
import com.example.ui.theme.SgAccentBlue
import com.example.data.model.AiDisplayTarget
import com.example.data.model.AiFeatureDoc
import com.example.data.model.PlatformAdDoc
import com.example.data.model.SgAdPlacement
import com.example.ui.components.PublishedAiFeaturesSlot
import com.example.ui.components.SgAdSlotBanner
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@Composable
fun TournamentsScreen(
    strings: AppStrings,
    isAuthenticated: Boolean,
    myTournamentsState: UiState<List<TournamentDoc>>,
    publicTournamentsState: UiState<List<TournamentDoc>>,
    competitions: List<CompetitionInfo>,
    playerLeaderboard: List<PlayerLeaderboardEntry>,
    onCreateTournament: () -> Unit,
    onOpenTournament: (TournamentDoc) -> Unit,
    onOpenLeague: (String) -> Unit,
    onSignInPrompt: () -> Unit,
    activeAds: List<PlatformAdDoc> = emptyList(),
    onAdImpression: (String) -> Unit = {},
    onAdClick: (PlatformAdDoc) -> Unit = {},
    publishedAiFeatures: List<AiFeatureDoc> = emptyList()
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("My Cups", "Public", "Leaderboards")

    Column(modifier = Modifier.fillMaxSize()) {
        // Header + Prominent + CREATE TOURNAMENT CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Tournaments", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                        Text("Create, manage & follow competitions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (isAuthenticated) onCreateTournament() else onSignInPrompt()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("create_tournament_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.createTournament, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                }
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = SgPrimaryBlue
        ) {
            tabs.forEachIndexed { i, label ->
                Tab(
                    selected = selectedTab == i,
                    onClick = { selectedTab = i },
                    text = { Text(label, maxLines = 1) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (activeAds.isNotEmpty()) {
                item {
                    SgAdSlotBanner(
                        ads = activeAds,
                        placement = SgAdPlacement.TOURNAMENTS,
                        onImpression = onAdImpression,
                        onClickAd = onAdClick
                    )
                }
            }
            if (publishedAiFeatures.isNotEmpty()) {
                item {
                    PublishedAiFeaturesSlot(
                        features = publishedAiFeatures,
                        target = AiDisplayTarget.TOURNAMENT_PAGES
                    )
                }
            }
            when (selectedTab) {
                0 -> {
                    if (!isAuthenticated) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.EmojiEvents,
                                title = "Sign in to Manage Tournaments",
                                subtitle = "Create League, World Cup, Champions League, Swiss or Knockout tournaments saved to Cloud Firestore.",
                                actionLabel = strings.signInWithGoogle,
                                onAction = onSignInPrompt
                            )
                        }
                    } else {
                        when (myTournamentsState) {
                            is UiState.Loading -> item {
                                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = SgPrimaryBlue)
                                }
                            }
                            is UiState.Error -> item {
                                EmptyStateView(Icons.Default.EmojiEvents, "Could Not Load", myTournamentsState.message)
                            }
                            is UiState.Success -> {
                                if (myTournamentsState.data.isEmpty()) {
                                    item {
                                        EmptyStateView(
                                            icon = Icons.Default.EmojiEvents,
                                            title = "No Tournaments Yet",
                                            subtitle = "Launch your first competition with automatic fixtures, live standings, and squad stats.",
                                            actionLabel = "+ Create Tournament",
                                            onAction = onCreateTournament
                                        )
                                    }
                                } else {
                                    items(myTournamentsState.data, key = { it.id }) { t ->
                                        TournamentSummaryCard(t, isMine = true, onClick = { onOpenTournament(t) })
                                    }
                                }
                            }
                        }
                    }

                    if (competitions.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text("Official Competitions", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(competitions) { comp ->
                                    Surface(
                                        onClick = { onOpenLeague(comp.id) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.width(150.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(comp.shortName, style = MaterialTheme.typography.labelSmall, color = SgPrimaryBlue)
                                            Text(comp.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${comp.country} · ${comp.formatLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (!isAuthenticated) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.Public,
                                title = "Public Community Cups",
                                subtitle = "Sign in with Google to browse and follow live cloud-hosted tournaments from organizers.",
                                actionLabel = strings.signInWithGoogle,
                                onAction = onSignInPrompt
                            )
                        }
                    } else {
                        when (publicTournamentsState) {
                            is UiState.Loading -> item {
                                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = SgPrimaryBlue)
                                }
                            }
                            is UiState.Error -> item {
                                EmptyStateView(Icons.Default.Public, "Could Not Load", publicTournamentsState.message)
                            }
                            is UiState.Success -> {
                                if (publicTournamentsState.data.isEmpty()) {
                                    item {
                                        EmptyStateView(
                                            icon = Icons.Default.Public,
                                            title = "No Public Tournaments Yet",
                                            subtitle = "Publish a tournament with Public visibility so anyone on SG Football can follow it.",
                                            actionLabel = "+ Create Tournament",
                                            onAction = onCreateTournament
                                        )
                                    }
                                } else {
                                    items(publicTournamentsState.data, key = { it.id }) { t ->
                                        TournamentSummaryCard(t, isMine = false, onClick = { onOpenTournament(t) })
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        Text("Player Statistics Center", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    }
                    if (playerLeaderboard.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.Star,
                                title = "No Player Stats Yet",
                                subtitle = "Register players in your tournaments to track real goals, assists, cards, and career statistics."
                            )
                        }
                    } else {
                        item {
                            LeaderboardBlock("Top Goalscorers", playerLeaderboard.sortedByDescending { it.goals }.take(5)) { "${it.goals} G" }
                        }
                        item {
                            LeaderboardBlock("Top Assists", playerLeaderboard.sortedByDescending { it.assists }.take(5)) { "${it.assists} A" }
                        }
                        item {
                            LeaderboardBlock("Goals + Assists", playerLeaderboard.sortedByDescending { it.goals + it.assists }.take(5)) { "${it.goals + it.assists} G+A" }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TournamentSummaryCard(
    t: TournamentDoc,
    isMine: Boolean,
    onClick: () -> Unit
) {
    val format = TournamentFormat.fromRaw(t.format)
    val status = TournamentStatus.fromRaw(t.status)
    val statusColor = when (status) {
        TournamentStatus.ACTIVE -> SgSuccessGreen
        TournamentStatus.PUBLISHED -> SgPrimaryBlue
        TournamentStatus.COMPLETED -> SgWarningYellow
        TournamentStatus.SUSPENDED -> SgLiveRed
        TournamentStatus.ARCHIVED -> MaterialTheme.colorScheme.outline
        TournamentStatus.DRAFT -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tournament_card_${t.id}")
    ) {
        Box(
            modifier = Modifier
                .background(Brush.horizontalGradient(listOf(Color(0xFF131D2E), Color(0xFF0E2340))))
                .padding(14.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(SgPrimaryBlue, SgAccentBlue))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t.name, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${format.title} · ${t.season}", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = statusColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                    ) {
                        Text(status.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = statusColor, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = SgSecondaryBlue, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${t.maxTeams} Teams", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                    }
                    Text(if (t.visibility == "PUBLIC") "Public" else "Private", style = MaterialTheme.typography.bodySmall, color = if (t.visibility == "PUBLIC") SgSuccessGreen else SgLiveRed)
                    if (isMine) {
                        Text("Organizer", style = MaterialTheme.typography.labelSmall, color = SgWarningYellow)
                    }
                    if (t.country.isNotBlank()) {
                        Text(t.country, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.65f))
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardBlock(
    title: String,
    entries: List<PlayerLeaderboardEntry>,
    metricProvider: (PlayerLeaderboardEntry) -> String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, contentDescription = null, tint = SgWarningYellow, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.height(8.dp))
            entries.forEachIndexed { idx, p ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${idx + 1}", style = MaterialTheme.typography.labelLarge, color = SgSecondaryBlue, modifier = Modifier.width(22.dp))
                    TeamCrestBadge(p.teamName.take(3), p.teamColorHex, 26.dp)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
                        Text("${p.teamName} · ${p.appearances} apps", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(metricProvider(p), style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                }
            }
        }
    }
}
