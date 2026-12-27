package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CompetitionInfo
import com.example.data.model.CountryDoc
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.MatchDetailItem
import com.example.data.model.MatchStatus
import com.example.data.model.NewsArticle
import com.example.data.model.UserPreferencesDoc
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgBgMain
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@Composable
fun FinishOnboardingBanner(
    onFinishSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth().testTag("finish_onboarding_banner")
    ) {
        Row(
            modifier = Modifier
                .background(Brush.horizontalGradient(listOf(Color(0xFF0A1D36), SgAccentBlue.copy(alpha = 0.45f))))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SgSecondaryBlue, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text("Personalise SG Football", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                Text("Pick your favourite countries, teams & players to customise your Home feed.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
            }
            Button(
                onClick = onFinishSetup,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = SgBgMain),
                modifier = Modifier.heightIn(min = 48.dp).testTag("finish_setup_cta")
            ) {
                Text("Set Up", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun PersonalizedQuickAccessSection(
    favTeams: List<GlobalTeamDoc>,
    favPlayers: List<GlobalPlayerDoc>,
    onOpenTeam: (String, String) -> Unit,
    onOpenPlayer: (String, String) -> Unit,
    onEditPreferences: () -> Unit
) {
    if (favTeams.isEmpty() && favPlayers.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeaderRow(
            title = "QUICK ACCESS",
            leadingIcon = Icons.Default.Favorite,
            leadingTint = SgPrimaryBlue,
            actionLabel = "Edit",
            onActionClick = onEditPreferences
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(favTeams, key = { "qa_t_${it.id}" }) { t ->
                Surface(
                    onClick = { onOpenTeam(t.id, t.name) },
                    shape = RoundedCornerShape(14.dp),
                    color = SgCard,
                    border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.35f)),
                    modifier = Modifier.width(106.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AssociationOrTeamLogo(t.name, t.shortName, t.logoUrl, t.primaryColorHex, size = 40.dp)
                        Text(t.shortName.ifBlank { t.name }, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            items(favPlayers, key = { "qa_p_${it.id}" }) { p ->
                Surface(
                    onClick = { onOpenPlayer(p.id, p.fullName) },
                    shape = RoundedCornerShape(14.dp),
                    color = SgCard,
                    border = BorderStroke(1.dp, SgSecondaryBlue.copy(alpha = 0.35f)),
                    modifier = Modifier.width(106.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PlayerAvatarOrDefault(p.fullName, p.photoUrl, size = 40.dp)
                        Text(p.fullName.substringAfterLast(" "), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun PersonalizedMyCountriesSection(
    countries: List<CountryDoc>,
    competitions: List<CompetitionInfo>,
    matches: List<MatchDetailItem>,
    onOpenLeague: (String) -> Unit,
    onOpenMatch: (String) -> Unit,
    onEditCountries: () -> Unit
) {
    if (countries.isEmpty()) return
    val countryNames = remember(countries) { countries.map { it.name.lowercase() }.toSet() }
    val matchingComps = remember(competitions, countryNames) {
        competitions.filter { c -> countryNames.any { c.country.contains(it, ignoreCase = true) } }
    }
    val matchingMatches = remember(matches, countryNames) {
        matches.filter { m -> countryNames.any { m.country.contains(it, ignoreCase = true) } }.take(4)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeaderRow(
            title = "MY COUNTRIES",
            leadingIcon = Icons.Default.Flag,
            leadingTint = SgWarningYellow,
            actionLabel = "Edit",
            onActionClick = onEditCountries
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(countries, key = { "mc_${it.effectiveId}" }) { c ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SgCard,
                    border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CountryFlagBadge(c.name, c.countryCode, c.flagUrl, size = 24.dp)
                        Text(c.name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    }
                }
            }
        }
        if (matchingComps.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(matchingComps, key = { "mcc_${it.id}" }) { comp ->
                    LeagueLogoTile(competition = comp, onClick = { onOpenLeague(comp.id) })
                }
            }
        }
        if (matchingMatches.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            matchingMatches.take(2).forEach { m ->
                MiniMatchHighlightRow(match = m, onClick = { onOpenMatch(m.id) })
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun PersonalizedMyTeamsSection(
    favTeams: List<GlobalTeamDoc>,
    matches: List<MatchDetailItem>,
    news: List<NewsArticle>,
    onOpenTeam: (String, String) -> Unit,
    onOpenMatch: (String) -> Unit,
    onOpenNews: () -> Unit,
    onEditTeams: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeaderRow(
            title = "MY TEAMS",
            leadingIcon = Icons.Default.Groups,
            leadingTint = SgPrimaryBlue,
            actionLabel = "Edit",
            onActionClick = onEditTeams
        )
        if (favTeams.isEmpty()) {
            EmptyPersonalizationCard(
                icon = Icons.Default.Groups,
                message = "Follow clubs or national teams to track their live scores, upcoming fixtures & results right here.",
                ctaLabel = "Choose Teams",
                onClick = onEditTeams
            )
        } else {
            val favNames = remember(favTeams) { favTeams.map { it.name.lowercase() }.toSet() }
            val favIds = remember(favTeams) { favTeams.map { it.id }.toSet() }
            val teamMatches = remember(matches, favNames, favIds) {
                matches.filter { m ->
                    m.homeTeam.id in favIds || m.awayTeam.id in favIds ||
                        m.homeTeam.name.lowercase() in favNames || m.awayTeam.name.lowercase() in favNames
                }.take(4)
            }
            val teamNews = remember(news, favNames) {
                news.filter { a -> favNames.any { n -> a.title.contains(n, ignoreCase = true) || a.summary.contains(n, ignoreCase = true) } }.take(2)
            }
            if (teamMatches.isNotEmpty()) {
                teamMatches.forEach { m ->
                    MiniMatchHighlightRow(match = m, onClick = { onOpenMatch(m.id) })
                }
            } else {
                Text(
                    text = "No scheduled fixtures for your followed teams yet. Tap any team card above to view its profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            if (teamNews.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                teamNews.forEach { a ->
                    Surface(
                        onClick = onOpenNews,
                        shape = RoundedCornerShape(12.dp),
                        color = SgBgSecondary,
                        border = BorderStroke(1.dp, SgBorder),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text("TEAM NEWS", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                            Text(a.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun PersonalizedMyPlayersSection(
    favPlayers: List<GlobalPlayerDoc>,
    onOpenPlayer: (String, String) -> Unit,
    onEditPlayers: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeaderRow(
            title = "MY PLAYERS",
            leadingIcon = Icons.Default.Person,
            leadingTint = SgSuccessGreen,
            actionLabel = "Edit",
            onActionClick = onEditPlayers
        )
        if (favPlayers.isEmpty()) {
            EmptyPersonalizationCard(
                icon = Icons.Default.Person,
                message = "Follow players from the global database to track their goals, assists, appearances and matches.",
                ctaLabel = "Choose Players",
                onClick = onEditPlayers
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(favPlayers, key = { "mp_${it.id}" }) { p ->
                    Surface(
                        onClick = { onOpenPlayer(p.id, p.fullName) },
                        shape = RoundedCornerShape(16.dp),
                        color = SgCard,
                        border = BorderStroke(1.dp, SgSuccessGreen.copy(alpha = 0.4f)),
                        modifier = Modifier.width(184.dp)
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PlayerAvatarOrDefault(p.fullName, p.photoUrl, size = 40.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(p.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${p.effectivePrimaryPosition()} · ${p.teamName.ifBlank { "Free Agent" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                MiniStatPill("${p.careerGoals}", "G", SgPrimaryBlue)
                                MiniStatPill("${p.careerAssists}", "A", SgSuccessGreen)
                                MiniStatPill("${p.careerAppearances}", "APP", SgSecondaryBlue)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun YourFootballFeedSection(
    prefs: UserPreferencesDoc?,
    countries: List<CountryDoc>,
    favTeams: List<GlobalTeamDoc>,
    favPlayers: List<GlobalPlayerDoc>,
    matches: List<MatchDetailItem>,
    news: List<NewsArticle>,
    onOpenMatch: (String) -> Unit,
    onOpenNews: () -> Unit,
    onEditPreferences: () -> Unit
) {
    if (prefs == null || (countries.isEmpty() && favTeams.isEmpty() && favPlayers.isEmpty())) return
    val favTeamNames = remember(favTeams) { favTeams.map { it.name.lowercase() }.toSet() }
    val countryNames = remember(countries) { countries.map { it.name.lowercase() }.toSet() }

    val prioritizedNews = remember(news, favTeamNames, countryNames, favPlayers) {
        val playerNames = favPlayers.map { it.fullName.lowercase() }
        news.sortedByDescending { a ->
            var score = 0
            if (favTeamNames.any { a.title.contains(it, true) || a.summary.contains(it, true) }) score += 3
            if (playerNames.any { a.title.contains(it, true) || a.summary.contains(it, true) }) score += 3
            if (countryNames.any { a.title.contains(it, true) || a.summary.contains(it, true) }) score += 1
            score
        }.take(3)
    }

    val liveOrUpcomingFav = remember(matches, favTeamNames, countryNames) {
        matches.filter { m ->
            favTeamNames.contains(m.homeTeam.name.lowercase()) ||
                favTeamNames.contains(m.awayTeam.name.lowercase()) ||
                countryNames.any { m.country.contains(it, true) }
        }.sortedByDescending { it.status == MatchStatus.LIVE }.take(2)
    }

    if (prioritizedNews.isEmpty() && liveOrUpcomingFav.isEmpty()) return

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeaderRow(
            title = "YOUR FOOTBALL FEED",
            leadingIcon = Icons.Default.AutoAwesome,
            leadingTint = SgSecondaryBlue,
            actionLabel = "Preferences",
            onActionClick = onEditPreferences
        )
        liveOrUpcomingFav.forEach { m ->
            MiniMatchHighlightRow(match = m, onClick = { onOpenMatch(m.id) })
        }
        prioritizedNews.forEach { article ->
            Surface(
                onClick = onOpenNews,
                shape = RoundedCornerShape(14.dp),
                color = SgCard,
                border = BorderStroke(1.dp, SgBorder),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(42.dp)
                            .background(SgPrimaryBlue, RoundedCornerShape(2.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(article.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                        Text(article.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${article.author} · ${article.dateLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun MiniMatchHighlightRow(
    match: MatchDetailItem,
    onClick: () -> Unit
) {
    val isLive = match.status == MatchStatus.LIVE
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = SgCard,
        border = BorderStroke(1.dp, if (isLive) SgLiveRed.copy(alpha = 0.5f) else SgBorder),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(match.competitionName, style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue, maxLines = 1)
                Text(
                    "${match.homeTeam.name} vs ${match.awayTeam.name}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (isLive || match.status == MatchStatus.FINISHED) {
                    Text(
                        "${match.homeScore} - ${match.awayScore}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isLive) SgLiveRed else Color.White
                    )
                    Text(if (isLive) "LIVE ${match.minute}'" else "FT", style = MaterialTheme.typography.labelSmall, color = if (isLive) SgLiveRed else MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(match.timeLabel.ifBlank { match.dateLabel }, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                    Text(match.dateLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun MiniStatPill(value: String, label: String, color: Color) {
    Surface(shape = RoundedCornerShape(8.dp), color = color.copy(alpha = 0.14f)) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyPersonalizationCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String,
    ctaLabel: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SgBgSecondary,
        border = BorderStroke(1.dp, SgBorder),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = SgSecondaryBlue, modifier = Modifier.size(26.dp))
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            OutlinedButton(
                onClick = onClick,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.6f)),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(ctaLabel, maxLines = 1)
            }
        }
    }
}
