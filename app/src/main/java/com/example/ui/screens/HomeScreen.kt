package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppStrings
import com.example.data.model.AiDisplayTarget
import com.example.data.model.AiFeatureDoc
import com.example.data.model.CompetitionInfo
import com.example.data.model.CountryDoc
import com.example.data.model.FeaturedBannerItem
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.MatchDetailItem
import com.example.data.model.MatchStatus
import com.example.data.model.NewsArticle
import com.example.data.model.PlatformAdDoc
import com.example.data.model.PlayerLeaderboardEntry
import com.example.data.model.SgAdPlacement
import com.example.data.model.UserPreferencesDoc
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FinishOnboardingBanner
import com.example.ui.components.LeagueLogoTile
import com.example.ui.components.LiveMatchHeroCard
import com.example.ui.components.PersonalizedMyCountriesSection
import com.example.ui.components.PersonalizedMyPlayersSection
import com.example.ui.components.PersonalizedMyTeamsSection
import com.example.ui.components.PersonalizedQuickAccessSection
import com.example.ui.components.PublishedAiFeaturesSlot
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.SgAdSlotBanner
import com.example.ui.components.UpcomingMatchRowCard
import com.example.ui.components.YourFootballFeedSection
import com.example.ui.components.parseHexColor
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@Composable
fun HomeScreen(
    strings: AppStrings,
    banners: List<FeaturedBannerItem>,
    competitions: List<CompetitionInfo>,
    matches: List<MatchDetailItem>,
    players: List<PlayerLeaderboardEntry>,
    news: List<NewsArticle>,
    reminderIds: Set<String>,
    onNavigate: (String) -> Unit,
    onOpenMatch: (String) -> Unit,
    onOpenLeague: (String) -> Unit,
    onToggleReminder: (MatchDetailItem) -> Unit,
    onWatchLive: (MatchDetailItem) -> Unit,
    onOpenPlayer: (playerId: String, playerName: String) -> Unit = { _, _ -> },
    activeAds: List<PlatformAdDoc> = emptyList(),
    onAdImpression: (String) -> Unit = {},
    onAdClick: (PlatformAdDoc) -> Unit = {},
    publishedAiFeatures: List<AiFeatureDoc> = emptyList(),
    userPreferences: UserPreferencesDoc? = null,
    countries: List<CountryDoc> = emptyList(),
    globalTeams: List<GlobalTeamDoc> = emptyList(),
    globalPlayers: List<GlobalPlayerDoc> = emptyList(),
    isAuthenticated: Boolean = false,
    onOpenTeam: (teamId: String, teamName: String) -> Unit = { _, _ -> },
    onEditPreferences: (step: Int) -> Unit = {}
) {
    val liveMatches = matches.filter { it.status == MatchStatus.LIVE }
    val upcomingMatches = matches.filter { it.status == MatchStatus.SCHEDULED }
    val topScorers = players.sortedByDescending { it.goals }.take(4)

    val favCountries = remember(countries, userPreferences?.favoriteCountryIds) {
        val ids = userPreferences?.favoriteCountryIds.orEmpty()
        ids.mapNotNull { id -> countries.firstOrNull { it.effectiveId == id } }
    }
    val favTeams = remember(globalTeams, userPreferences?.favoriteTeamIds) {
        val ids = userPreferences?.favoriteTeamIds.orEmpty()
        ids.mapNotNull { id -> globalTeams.firstOrNull { it.id == id } }
    }
    val favPlayers = remember(globalPlayers, userPreferences?.favoritePlayerIds) {
        val ids = userPreferences?.favoritePlayerIds.orEmpty()
        ids.mapNotNull { id -> globalPlayers.firstOrNull { it.id == id } }
    }
    val showFinishOnboardingBanner = isAuthenticated &&
        userPreferences?.onboardingCompleted != true &&
        userPreferences?.onboardingSkipped == true
    val hasAnyPersonalization = favCountries.isNotEmpty() || favTeams.isNotEmpty() || favPlayers.isNotEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Featured Hero Banner Carousel (original tournaments & published news)
        item {
            Spacer(Modifier.height(8.dp))
            if (banners.isNotEmpty()) {
                val pagerState = rememberPagerState(pageCount = { banners.size })
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    FeaturedHeroBanner(
                        banner = banners[page],
                        onCtaClick = { onNavigate(banners[page].targetRoute) }
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(banners.size) { index ->
                        val active = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(6.dp)
                                .width(if (active) 18.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (active) SgPrimaryBlue else MaterialTheme.colorScheme.outline)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            } else {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    FeaturedHeroBanner(
                        banner = FeaturedBannerItem(
                            id = "sg_welcome",
                            eyebrow = "SG FOOTBALL",
                            headline = "LIVE. SCORE. ENJOY.",
                            subheadline = "Create original tournaments, build your organization, register teams & players, and track real matches.",
                            ctaLabel = "Create Tournament",
                            targetRoute = "tournaments",
                            accentHex = "#00A8FF",
                            secondaryHex = "#075BCE"
                        ),
                        onCtaClick = { onNavigate("tournaments") }
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        // Self-hosted SG Ads Slot
        if (activeAds.isNotEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    SgAdSlotBanner(
                        ads = activeAds,
                        placement = SgAdPlacement.HOME,
                        onImpression = onAdImpression,
                        onClickAd = onAdClick
                    )
                }
            }
        }

        // Published AI Studio Features (HOME target)
        if (publishedAiFeatures.isNotEmpty()) {
            item {
                PublishedAiFeaturesSlot(
                    features = publishedAiFeatures,
                    target = AiDisplayTarget.HOME,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    onActionClick = { onNavigate("matches") }
                )
            }
        }

        // Personalized Onboarding Banner & Sections
        if (showFinishOnboardingBanner) {
            item {
                FinishOnboardingBanner(
                    onFinishSetup = {
                        val resumeStep = (userPreferences?.onboardingStep?.toInt() ?: 0).coerceIn(0, 3)
                        onEditPreferences(resumeStep)
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
        if (hasAnyPersonalization) {
            item {
                PersonalizedQuickAccessSection(
                    favTeams = favTeams,
                    favPlayers = favPlayers,
                    onOpenTeam = onOpenTeam,
                    onOpenPlayer = onOpenPlayer,
                    onEditPreferences = { onEditPreferences(0) }
                )
            }
            if (favCountries.isNotEmpty()) {
                item {
                    PersonalizedMyCountriesSection(
                        countries = favCountries,
                        competitions = competitions,
                        matches = matches,
                        onOpenLeague = onOpenLeague,
                        onOpenMatch = onOpenMatch,
                        onEditCountries = { onEditPreferences(0) }
                    )
                }
            }
            item {
                PersonalizedMyTeamsSection(
                    favTeams = favTeams,
                    matches = matches,
                    news = news,
                    onOpenTeam = onOpenTeam,
                    onOpenMatch = onOpenMatch,
                    onOpenNews = { onNavigate("news") },
                    onEditTeams = { onEditPreferences(1) }
                )
            }
            item {
                PersonalizedMyPlayersSection(
                    favPlayers = favPlayers,
                    onOpenPlayer = onOpenPlayer,
                    onEditPlayers = { onEditPreferences(2) }
                )
            }
            item {
                YourFootballFeedSection(
                    prefs = userPreferences,
                    countries = favCountries,
                    favTeams = favTeams,
                    favPlayers = favPlayers,
                    matches = matches,
                    news = news,
                    onOpenMatch = onOpenMatch,
                    onOpenNews = { onNavigate("news") },
                    onEditPreferences = { onEditPreferences(0) }
                )
            }
        }

        // Live Now Section
        if (liveMatches.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    title = strings.liveNow,
                    leadingIcon = Icons.Default.FiberManualRecord,
                    leadingTint = SgLiveRed,
                    actionLabel = strings.seeAll,
                    onActionClick = { onNavigate("matches") }
                )
                LiveMatchHeroCard(
                    match = liveMatches.first(),
                    watchLiveLabel = strings.watchLive,
                    onOpenMatch = { onOpenMatch(liveMatches.first().id) },
                    onWatchLive = { onWatchLive(liveMatches.first()) }
                )
                Spacer(Modifier.height(10.dp))
            }
        }

        // Top Leagues / Competitions (only original cloud items)
        if (competitions.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    title = strings.topLeagues,
                    leadingIcon = Icons.Default.EmojiEvents,
                    leadingTint = SgWarningYellow,
                    actionLabel = strings.seeAll,
                    onActionClick = { onNavigate("matches") }
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(competitions) { comp ->
                        LeagueLogoTile(competition = comp, onClick = { onOpenLeague(comp.id) })
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        // Upcoming Matches
        item {
            SectionHeaderRow(
                title = strings.upcomingMatches,
                leadingIcon = Icons.Default.CalendarMonth,
                leadingTint = SgPrimaryBlue,
                actionLabel = strings.seeAll,
                onActionClick = { onNavigate("matches") }
            )
        }
        if (upcomingMatches.isEmpty()) {
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    EmptyStateView(
                        icon = Icons.Default.CalendarMonth,
                        title = "No Scheduled Matches Yet",
                        subtitle = "Create a tournament and generate fixtures to see real upcoming matches here.",
                        actionLabel = "Go to Tournaments",
                        onAction = { onNavigate("tournaments") }
                    )
                }
            }
        } else {
            items(upcomingMatches) { match ->
                UpcomingMatchRowCard(
                    match = match,
                    reminderSet = match.id in reminderIds,
                    onOpenMatch = { onOpenMatch(match.id) },
                    onToggleReminder = { onToggleReminder(match) }
                )
            }
        }

        // Popular Tournaments Rail
        if (competitions.isNotEmpty()) {
            item {
                Spacer(Modifier.height(12.dp))
                SectionHeaderRow(
                    title = strings.popularTournaments,
                    leadingIcon = Icons.Default.Star,
                    leadingTint = SgWarningYellow,
                    actionLabel = strings.seeAll,
                    onActionClick = { onNavigate("tournaments") }
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(competitions.take(5)) { comp ->
                        PopularTournamentCard(
                            competition = comp,
                            onClick = { onOpenLeague(comp.id) }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }

        // Top Goalscorers Strip (only real registered players)
        if (topScorers.isNotEmpty()) {
            item {
                Spacer(Modifier.height(8.dp))
                SectionHeaderRow(
                    title = strings.topScorers,
                    leadingIcon = Icons.Default.TrendingUp,
                    leadingTint = SgSuccessGreen,
                    actionLabel = strings.seeAll,
                    onActionClick = { onNavigate("tournaments") }
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(topScorers) { p ->
                        Surface(
                            onClick = { onOpenPlayer(p.id, p.name) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.width(156.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(p.teamName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("${p.goals} G", style = MaterialTheme.typography.titleLarge, color = SgPrimaryBlue)
                                    Text("${p.assists} A", style = MaterialTheme.typography.titleMedium, color = SgSuccessGreen)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }

        // Latest News Preview (only published articles)
        if (news.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    title = strings.latestNews,
                    leadingIcon = Icons.Default.Newspaper,
                    leadingTint = SgSecondaryBlue,
                    actionLabel = strings.seeAll,
                    onActionClick = { onNavigate("news") }
                )
            }
            items(news.take(3)) { article ->
                Surface(
                    onClick = { onNavigate("news") },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(48.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(parseHexColor(article.accentHex))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(article.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = parseHexColor(article.accentHex))
                            Spacer(Modifier.height(2.dp))
                            Text(article.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(2.dp))
                            Text("${article.author} · ${article.dateLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedHeroBanner(
    banner: FeaturedBannerItem,
    onCtaClick: () -> Unit
) {
    val accent = parseHexColor(banner.accentHex, SgPrimaryBlue)
    val secondary = parseHexColor(banner.secondaryHex, SgAccentBlue)
    Surface(
        onClick = onCtaClick,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .height(172.dp)
            .testTag("featured_banner_${banner.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0A1633), secondary.copy(alpha = 0.85f), accent.copy(alpha = 0.55f))
                    )
                )
                .padding(18.dp)
        ) {
            // Trophy glow watermark on the right
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.16f),
                modifier = Modifier
                    .size(124.dp)
                    .align(Alignment.CenterEnd)
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.35f)
                ) {
                    Text(
                        text = banner.eyebrow,
                        style = MaterialTheme.typography.labelSmall,
                        color = SgSecondaryBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Column {
                    Text(
                        text = banner.headline,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 32.sp,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color.White
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = banner.subheadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 2
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(SgPrimaryBlue)
                            .clickable(onClick = onCtaClick)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(banner.ctaLabel, style = MaterialTheme.typography.labelLarge, color = Color(0xFF001423))
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color(0xFF001423), modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PopularTournamentCard(
    competition: CompetitionInfo,
    onClick: () -> Unit
) {
    val c1 = parseHexColor(competition.primaryColorHex, SgAccentBlue)
    val c2 = parseHexColor(competition.accentColorHex, SgPrimaryBlue)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, c2.copy(alpha = 0.35f)),
        color = Color.Transparent,
        modifier = Modifier
            .width(156.dp)
            .height(104.dp)
            .testTag("popular_tournament_${competition.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(Color(0xFF101829), c1.copy(alpha = 0.75f))))
                .padding(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = c2.copy(alpha = 0.25f),
                modifier = Modifier
                    .size(56.dp)
                    .align(Alignment.BottomEnd)
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = competition.shortName,
                    style = MaterialTheme.typography.labelSmall,
                    color = c2
                )
                Column {
                    Text(
                        text = competition.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = competition.season,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }
        }
    }
}
