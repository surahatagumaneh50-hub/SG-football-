package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.CompetitionInfo
import com.example.data.model.MatchDetailItem
import com.example.data.model.MatchStatus
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LeagueLogoTile
import com.example.ui.components.LiveMatchHeroCard
import com.example.data.model.AiDisplayTarget
import com.example.data.model.AiFeatureDoc
import com.example.data.model.PlatformAdDoc
import com.example.data.model.SgAdPlacement
import com.example.ui.components.PublishedAiFeaturesSlot
import com.example.ui.components.SgAdSlotBanner
import com.example.ui.components.UpcomingMatchRowCard
import com.example.ui.theme.SgPrimaryBlue

@Composable
fun MatchesScreen(
    competitions: List<CompetitionInfo>,
    matches: List<MatchDetailItem>,
    initialCompetitionId: String? = null,
    reminderIds: Set<String>,
    watchLiveLabel: String,
    onOpenMatch: (String) -> Unit,
    onToggleReminder: (MatchDetailItem) -> Unit,
    onWatchLive: (MatchDetailItem) -> Unit,
    activeAds: List<PlatformAdDoc> = emptyList(),
    onAdImpression: (String) -> Unit = {},
    onAdClick: (PlatformAdDoc) -> Unit = {},
    publishedAiFeatures: List<AiFeatureDoc> = emptyList()
) {
    var selectedStatus by remember { mutableStateOf<MatchStatus?>(null) }
    var selectedCompId by remember(initialCompetitionId) { mutableStateOf(initialCompetitionId) }

    val filtered = remember(matches, selectedStatus, selectedCompId) {
        matches.filter { m ->
            (selectedStatus == null || m.status == selectedStatus) &&
                (selectedCompId == null || m.competitionId == selectedCompId)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Match Center", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            }

            // Status Filter Chips
            val statusOptions = listOf(null to "All") + MatchStatus.entries.map { it to it.label }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(statusOptions) { (status, label) ->
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = { selectedStatus = status },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SgPrimaryBlue,
                            selectedLabelColor = Color(0xFF001423)
                        ),
                        modifier = Modifier.testTag("match_filter_${label.lowercase()}")
                    )
                }
            }

            if (competitions.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                // Competition Filter Rail
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(competitions) { comp ->
                        LeagueLogoTile(
                            competition = comp,
                            selected = selectedCompId == comp.id,
                            onClick = {
                                selectedCompId = if (selectedCompId == comp.id) null else comp.id
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (activeAds.isNotEmpty()) {
            item {
                androidx.compose.foundation.layout.Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    SgAdSlotBanner(
                        ads = activeAds,
                        placement = SgAdPlacement.MATCHES,
                        onImpression = onAdImpression,
                        onClickAd = onAdClick
                    )
                }
            }
        }

        if (publishedAiFeatures.isNotEmpty()) {
            item {
                PublishedAiFeaturesSlot(
                    features = publishedAiFeatures,
                    target = AiDisplayTarget.MATCH_CENTER,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Default.SportsSoccer,
                    title = "No Matches Found",
                    subtitle = "Try clearing the competition or status filter to see more fixtures.",
                    actionLabel = "Reset Filters",
                    onAction = {
                        selectedStatus = null
                        selectedCompId = null
                    }
                )
            }
        } else {
            val grouped = filtered.groupBy { it.competitionName }
            grouped.forEach { (compName, compMatches) ->
                item {
                    Text(
                        text = compName,
                        style = MaterialTheme.typography.titleMedium,
                        color = SgPrimaryBlue,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                items(compMatches, key = { it.id }) { m ->
                    if (m.status == MatchStatus.LIVE) {
                        Column(modifier = Modifier.padding(bottom = 8.dp)) {
                            LiveMatchHeroCard(
                                match = m,
                                watchLiveLabel = watchLiveLabel,
                                onOpenMatch = { onOpenMatch(m.id) },
                                onWatchLive = { onWatchLive(m) }
                            )
                        }
                    } else {
                        UpcomingMatchRowCard(
                            match = m,
                            reminderSet = m.id in reminderIds,
                            onOpenMatch = { onOpenMatch(m.id) },
                            onToggleReminder = { onToggleReminder(m) }
                        )
                    }
                }
            }
        }
    }
}
