package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.data.local.AppStrings
import com.example.data.model.CompetitionInfo
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.MatchDetailItem
import com.example.data.model.NewsArticle
import com.example.data.model.PlayerLeaderboardEntry
import com.example.data.model.TournamentDoc
import com.example.ui.components.EmptyStateView
import com.example.ui.components.TeamCrestBadge
import com.example.ui.components.TeamLogoCircle
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue

@Composable
fun SearchScreen(
    strings: AppStrings,
    competitions: List<CompetitionInfo>,
    matches: List<MatchDetailItem>,
    players: List<PlayerLeaderboardEntry>,
    tournaments: List<TournamentDoc>,
    news: List<NewsArticle>,
    teams: List<GlobalTeamDoc> = emptyList(),
    onBack: () -> Unit,
    onOpenMatch: (String) -> Unit,
    onOpenLeague: (String) -> Unit,
    onOpenTournament: (TournamentDoc) -> Unit,
    onOpenNews: () -> Unit,
    onOpenTeam: (teamId: String, teamName: String) -> Unit = { _, _ -> },
    onOpenPlayer: (playerId: String, playerName: String) -> Unit = { _, _ -> }
) {
    BackHandler(onBack = onBack)
    var query by remember { mutableStateOf("") }
    var scopeFilter by remember { mutableStateOf("All") }
    val filters = listOf("All", "Teams", "Players", "Matches", "Leagues", "Tournaments", "News")
    val q = query.trim().lowercase()

    val mTeams = teams.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.country.lowercase().contains(q) || it.city.lowercase().contains(q) }
    val mMatches = matches.filter { q.isEmpty() || it.homeTeam.name.lowercase().contains(q) || it.awayTeam.name.lowercase().contains(q) || it.competitionName.lowercase().contains(q) }
    val mComps = competitions.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.country.lowercase().contains(q) }
    val mPlayers = players.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.teamName.lowercase().contains(q) }
    val mTournaments = tournaments.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.country.lowercase().contains(q) }
    val mNews = news.filter { q.isEmpty() || it.title.lowercase().contains(q) || it.category.lowercase().contains(q) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchHint) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
                    .testTag("global_search_input")
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filters) { f ->
                FilterChip(
                    selected = scopeFilter == f,
                    onClick = { scopeFilter = f },
                    label = { Text(f) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423))
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val noResults = mTeams.isEmpty() && mMatches.isEmpty() && mComps.isEmpty() && mPlayers.isEmpty() && mTournaments.isEmpty() && mNews.isEmpty()
            if (noResults) {
                item {
                    EmptyStateView(Icons.Default.Search, "No Results", "No matching tournaments, matches, teams, players, or news yet.")
                }
            }
            if ((scopeFilter == "All" || scopeFilter == "Teams") && mTeams.isNotEmpty()) {
                item { Text("Teams", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue) }
                items(mTeams.take(8), key = { "team_${it.id}" }) { tm ->
                    Surface(
                        onClick = { onOpenTeam(tm.id, tm.name) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().testTag("search_team_${tm.id}")
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            TeamLogoCircle(tm.name, tm.shortName, tm.logoUrl, tm.primaryColorHex, size = 32.dp, borderWidth = 1.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(tm.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(listOf(tm.city, tm.country).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "Club Profile" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("VIEW", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                        }
                    }
                }
            }
            if ((scopeFilter == "All" || scopeFilter == "Matches") && mMatches.isNotEmpty()) {
                item { Text("Matches", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue) }
                items(mMatches.take(5)) { m ->
                    Surface(onClick = { onOpenMatch(m.id) }, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            TeamCrestBadge(m.homeTeam.shortName, m.homeTeam.primaryColorHex, 26.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("${m.homeTeam.name} vs ${m.awayTeam.name}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                            Text(m.competitionName, style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                        }
                    }
                }
            }
            if ((scopeFilter == "All" || scopeFilter == "Leagues") && mComps.isNotEmpty()) {
                item { Text("Competitions", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue) }
                items(mComps.take(5)) { c ->
                    Surface(onClick = { onOpenLeague(c.id) }, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(c.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(c.country, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if ((scopeFilter == "All" || scopeFilter == "Players") && mPlayers.isNotEmpty()) {
                item { Text("Players", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue) }
                items(mPlayers.take(5)) { p ->
                    Surface(
                        onClick = { onOpenPlayer(p.id, p.name) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            TeamCrestBadge(p.teamName.take(3), p.teamColorHex, 26.dp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${p.teamName} · ${p.position.shortLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${p.goals}G / ${p.assists}A", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
                        }
                    }
                }
            }
            if ((scopeFilter == "All" || scopeFilter == "Tournaments") && mTournaments.isNotEmpty()) {
                item { Text("Cloud Tournaments", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue) }
                items(mTournaments.take(5)) { t ->
                    Surface(onClick = { onOpenTournament(t) }, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(t.format, style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                        }
                    }
                }
            }
            if ((scopeFilter == "All" || scopeFilter == "News") && mNews.isNotEmpty()) {
                item { Text("News", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue) }
                items(mNews.take(4)) { a ->
                    Surface(onClick = onOpenNews, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(a.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(a.category, style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                        }
                    }
                }
            }
        }
    }
}
