package com.example.ui.screens.profiles

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.DetailedPosition
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.MatchDetailItem
import com.example.data.model.MatchStatus
import com.example.data.model.ProfileHelpers
import com.example.data.model.ProfileMediaDoc
import com.example.data.model.TeamCategory
import com.example.data.model.TeamPlayerLinkDoc
import com.example.data.model.TeamStatisticsDoc
import com.example.data.model.TeamStatus
import com.example.data.model.TournamentDoc
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MediaGallerySection
import com.example.ui.components.PlayerPortraitAvatar
import com.example.ui.components.PositionBadgeChip
import com.example.ui.components.ProfileStatCard
import com.example.ui.components.TeamLogoCircle
import com.example.ui.components.TransferPlayerDialog
import com.example.ui.components.VerifiedClubBadge
import com.example.ui.components.parseHexColor
import com.example.ui.components.shareProfileText
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgBgMain
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamDetailsScreen(
    team: GlobalTeamDoc,
    squadLinks: List<TeamPlayerLinkDoc>,
    allGlobalPlayers: List<GlobalPlayerDoc>,
    allGlobalTeams: List<GlobalTeamDoc>,
    allMatches: List<MatchDetailItem>,
    allTournaments: List<TournamentDoc>,
    teamStatsDocs: List<TeamStatisticsDoc>,
    mediaItems: List<ProfileMediaDoc>,
    currentUserId: String?,
    canEdit: Boolean,
    isUploading: Boolean,
    onBack: () -> Unit,
    onEditTeam: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenPlayer: (playerId: String, playerName: String) -> Unit,
    onOpenMatch: (matchId: String) -> Unit,
    onOpenTournament: (tournamentId: String) -> Unit,
    onPickUploadMedia: (Uri, (String) -> Unit) -> Unit,
    onAddMedia: (title: String, desc: String, mediaType: String, category: String, url: String) -> Unit,
    onDeleteMedia: (String) -> Unit,
    onRegisterNewPlayer: (
        fullName: String,
        nationality: String,
        primaryPosition: String,
        secondaryPositions: List<String>,
        shirtNumber: Int,
        dob: String,
        heightCm: Int,
        preferredFoot: String,
        photoUrl: String,
        bio: String
    ) -> Unit,
    onAddExistingPlayer: (player: GlobalPlayerDoc, shirtNumber: Int, position: String) -> Unit,
    onUpdateSquadMember: (link: TeamPlayerLinkDoc, shirtNumber: Int, position: String, isCaptain: Boolean, isViceCaptain: Boolean) -> Unit,
    onRemovePlayerFromSquad: (link: TeamPlayerLinkDoc) -> Unit,
    onTransferPlayer: (player: GlobalPlayerDoc, toTeam: GlobalTeamDoc, newShirtNumber: Int, season: String, transferType: String, feeLabel: String, notes: String) -> Unit,
    teamNews: List<com.example.data.model.TeamNewsDoc> = emptyList(),
    onManageTeam: (() -> Unit)? = null
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val tabs = listOf("Overview", "Squad", "Matches", "Statistics", "Tournaments", "Media", "News")
    var selectedTab by remember { mutableIntStateOf(0) }
    var showRegisterDialog by remember { mutableStateOf(false) }
    var showAddExistingDialog by remember { mutableStateOf(false) }
    var editingLink by remember { mutableStateOf<TeamPlayerLinkDoc?>(null) }
    var transferTarget by remember { mutableStateOf<GlobalPlayerDoc?>(null) }

    val primaryColor = parseHexColor(team.primaryColorHex, SgPrimaryBlue)
    val isFollowing = currentUserId != null && team.followerUids.contains(currentUserId)
    val flag = ProfileHelpers.countryFlagEmoji(team.country)

    val teamMatches = remember(allMatches, team.id, team.name) {
        allMatches.filter { m ->
            m.homeTeam.id == team.id || m.awayTeam.id == team.id ||
                m.homeTeam.name.equals(team.name, ignoreCase = true) ||
                m.awayTeam.name.equals(team.name, ignoreCase = true)
        }
    }

    val computedStats = remember(teamMatches, team.id, team.name, teamStatsDocs) {
        val finished = teamMatches.filter { it.status == MatchStatus.FINISHED }
        var played = 0; var wins = 0; var draws = 0; var losses = 0; var gf = 0; var ga = 0; var cs = 0
        finished.forEach { m ->
            val isHome = m.homeTeam.id == team.id || m.homeTeam.name.equals(team.name, true)
            val myGoals = if (isHome) m.homeScore else m.awayScore
            val oppGoals = if (isHome) m.awayScore else m.homeScore
            played++; gf += myGoals; ga += oppGoals
            if (oppGoals == 0) cs++
            when {
                myGoals > oppGoals -> wins++
                myGoals == oppGoals -> draws++
                else -> losses++
            }
        }
        if (played == 0 && teamStatsDocs.isNotEmpty()) {
            teamStatsDocs.forEach { s ->
                played += s.played.toInt(); wins += s.wins.toInt(); draws += s.draws.toInt()
                losses += s.losses.toInt(); gf += s.goalsFor.toInt(); ga += s.goalsAgainst.toInt(); cs += s.cleanSheets.toInt()
            }
        }
        listOf(played, wins, draws, losses, gf, ga, cs)
    }

    val displaySquad = remember(squadLinks, allGlobalPlayers, team.id, team.name) {
        val activeLinks = squadLinks.filter { it.active }
        if (activeLinks.isNotEmpty()) activeLinks else {
            allGlobalPlayers.filter {
                it.teamId == team.id || (team.name.isNotBlank() && it.teamName.equals(team.name, true))
            }.map { p ->
                TeamPlayerLinkDoc(
                    id = "fallback_${p.id}",
                    teamId = team.id,
                    teamName = team.name,
                    playerId = p.id,
                    playerName = p.fullName,
                    photoUrl = p.photoUrl,
                    nationality = p.nationality,
                    shirtNumber = p.shirtNumber,
                    position = p.effectivePrimaryPosition(),
                    secondaryPositions = p.secondaryPositions,
                    active = true
                )
            }
        }
    }

    val teamTournaments = remember(allTournaments, teamMatches) {
        val compIds = teamMatches.map { it.competitionId }.toSet()
        allTournaments.filter { it.id in compIds }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SgBgMain),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // HERO COVER + OVERLAPPING LOGO
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .background(
                            Brush.linearGradient(listOf(primaryColor.copy(alpha = 0.6f), SgAccentBlue.copy(alpha = 0.5f), SgBgSecondary))
                        )
                ) {
                    if (ProfileHelpers.isValidHttpsUrl(team.coverImageUrl)) {
                        AsyncImage(
                            model = team.coverImageUrl,
                            contentDescription = "${team.name} cover image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent, SgBgMain.copy(alpha = 0.92f))))
                    )
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .testTag("team_detail_back_button")
                    ) {
                        Surface(color = Color.Black.copy(alpha = 0.45f), shape = RoundedCornerShape(999.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.padding(8.dp))
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp)
                        .offset(y = 36.dp)
                ) {
                    TeamLogoCircle(
                        name = team.name,
                        shortName = team.shortName,
                        logoUrl = team.logoUrl,
                        primaryHex = team.primaryColorHex,
                        size = 86.dp,
                        borderColor = SgBgMain,
                        borderWidth = 4.dp
                    )
                }
            }
            Spacer(Modifier.height(44.dp))
        }

        // IDENTITY & ACTION BUTTONS
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = team.name.ifBlank { "Unnamed Club" },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = SgTextMain,
                        maxLines = 2,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (team.verified) VerifiedClubBadge()
                }
                if (team.nickname.isNotBlank()) {
                    Text(
                        text = "\"${team.nickname}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SgSecondaryBlue
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (team.country.isNotBlank()) {
                        MetaPill("$flag ${team.country}")
                    }
                    if (team.city.isNotBlank()) MetaPill(team.city)
                    if (team.foundedYear > 0) MetaPill("Est. ${team.foundedYear}")
                    MetaPill(TeamCategory.fromRaw(team.category).label, accent = SgPrimaryBlue)
                    val statusEnum = TeamStatus.fromRaw(team.status)
                    MetaPill(statusEnum.label, accent = if (statusEnum == TeamStatus.ACTIVE) SgSuccessGreen else SgLiveRed)
                }
                if (team.stadium.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Stadium, contentDescription = null, tint = SgTextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(team.stadium, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    }
                }
                Spacer(Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canEdit) {
                        Button(
                            onClick = onEditTeam,
                            colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("edit_team_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("EDIT TEAM", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onToggleFollow,
                        border = BorderStroke(1.dp, if (isFollowing) SgSuccessGreen else SgPrimaryBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("follow_team_button")
                    ) {
                        Icon(
                            if (isFollowing) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = if (isFollowing) SgSuccessGreen else SgPrimaryBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isFollowing) "FOLLOWING (${team.followerCount})" else "FOLLOW",
                            color = if (isFollowing) SgSuccessGreen else SgPrimaryBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                    Surface(
                        onClick = {
                            shareProfileText(
                                context,
                                "Check out ${team.name} on SG Football",
                                "${team.name} (${team.country.ifBlank { "Global" }})\nStadium: ${team.stadium.ifBlank { "TBD" }}\nCategory: ${TeamCategory.fromRaw(team.category).label}\nFollowed on SG Football"
                            )
                        },
                        color = SgCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SgBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("share_team_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Share, contentDescription = "Share team", tint = SgTextMain, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                if (canEdit && onManageTeam != null) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onManageTeam,
                        border = BorderStroke(1.dp, SgSecondaryBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_team_management_btn")
                    ) {
                        Text("OPEN TEAM MANAGEMENT DASHBOARD", color = SgSecondaryBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // TABS
        item {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = SgBgSecondary,
                contentColor = SgPrimaryBlue,
                edgePadding = 12.dp,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = SgPrimaryBlue
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == index) SgPrimaryBlue else SgTextSecondary,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("team_tab_${title.lowercase()}")
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // TAB CONTENT
        item {
            AnimatedContent(targetState = selectedTab, label = "team_tab_content") { tab ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (tab) {
                        0 -> TeamOverviewTab(team, displaySquad.size, computedStats)
                        1 -> TeamSquadTab(
                            squad = displaySquad,
                            canEdit = canEdit,
                            onOpenPlayer = onOpenPlayer,
                            onRegisterNew = { showRegisterDialog = true },
                            onAddExisting = { showAddExistingDialog = true },
                            onManageMember = { editingLink = it }
                        )
                        2 -> TeamMatchesTab(teamMatches, onOpenMatch)
                        3 -> TeamStatisticsTab(computedStats, teamStatsDocs)
                        4 -> TeamTournamentsTab(team, teamTournaments, onOpenTournament)
                        5 -> MediaGallerySection(
                            items = mediaItems,
                            canEdit = canEdit,
                            isUploading = isUploading,
                            onPickUpload = onPickUploadMedia,
                            onAddMedia = onAddMedia,
                            onDeleteMedia = onDeleteMedia
                        )
                        6 -> {
                            val pubNews = teamNews.filter { it.status == "PUBLISHED" }
                            if (pubNews.isEmpty()) {
                                EmptyStateView(
                                    icon = Icons.Default.SportsSoccer,
                                    title = "No team news yet",
                                    subtitle = "Official announcements and match previews appear here."
                                )
                            } else {
                                pubNews.forEach { n ->
                                    Surface(
                                        color = SgCard,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, SgBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(n.category.replace('_', ' '), style = MaterialTheme.typography.labelSmall, color = SgPrimaryBlue, fontWeight = FontWeight.Bold)
                                            Text(n.title, style = MaterialTheme.typography.titleSmall, color = SgTextMain, fontWeight = FontWeight.Bold)
                                            if (n.summary.isNotBlank()) Text(n.summary, style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                                            Text(n.body, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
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

    if (showRegisterDialog) {
        RegisterNewPlayerDialog(
            team = team,
            isUploading = isUploading,
            onPickUpload = onPickUploadMedia,
            onDismiss = { showRegisterDialog = false },
            onCreate = { fullName, nationality, primaryPos, secPos, shirt, dob, height, foot, photo, bio ->
                onRegisterNewPlayer(fullName, nationality, primaryPos, secPos, shirt, dob, height, foot, photo, bio)
                showRegisterDialog = false
            }
        )
    }

    if (showAddExistingDialog) {
        AddExistingPlayerDialog(
            allGlobalPlayers = allGlobalPlayers,
            currentSquadPlayerIds = displaySquad.map { it.playerId }.toSet(),
            onDismiss = { showAddExistingDialog = false },
            onAdd = { p, shirt, pos ->
                onAddExistingPlayer(p, shirt, pos)
                showAddExistingDialog = false
            }
        )
    }

    editingLink?.let { link ->
        EditSquadMemberDialog(
            link = link,
            onDismiss = { editingLink = null },
            onSave = { shirt, pos, isC, isVC ->
                onUpdateSquadMember(link, shirt, pos, isC, isVC)
                editingLink = null
            },
            onRemove = {
                onRemovePlayerFromSquad(link)
                editingLink = null
            },
            onTransfer = {
                editingLink = null
                transferTarget = allGlobalPlayers.firstOrNull { it.id == link.playerId }
                    ?: GlobalPlayerDoc(id = link.playerId, teamId = team.id, teamName = team.name, fullName = link.playerName, shirtNumber = link.shirtNumber, primaryPosition = link.position)
            }
        )
    }

    transferTarget?.let { p ->
        TransferPlayerDialog(
            player = p,
            currentTeamId = team.id,
            currentTeamName = team.name,
            allTeams = allGlobalTeams,
            onDismiss = { transferTarget = null },
            onConfirm = { dest, shirt, season, type, fee, notes ->
                onTransferPlayer(p, dest, shirt, season, type, fee, notes)
                transferTarget = null
            }
        )
    }
}

@Composable
private fun MetaPill(text: String, accent: Color = SgTextSecondary) {
    Surface(
        color = if (accent == SgTextSecondary) SgCard else accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, if (accent == SgTextSecondary) SgBorder else accent.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            color = accent,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun TeamOverviewTab(team: GlobalTeamDoc, squadCount: Int, stats: List<Int>) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProfileStatCard("Squad", "$squadCount", SgPrimaryBlue, Modifier.weight(1f))
        ProfileStatCard("Played", "${stats[0]}", SgTextMain, Modifier.weight(1f))
        ProfileStatCard("Wins", "${stats[1]}", SgSuccessGreen, Modifier.weight(1f))
        ProfileStatCard("Goals", "${stats[4]}", SgSecondaryBlue, Modifier.weight(1f))
    }
    InfoCard("About the Club", team.description.ifBlank { "Official SG Football club profile. Club managers can add a description from Edit Team." })
    if (team.clubHistory.isNotBlank()) {
        InfoCard("Club History", team.clubHistory)
    }
    Surface(color = SgCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Club Details & Contact", style = MaterialTheme.typography.titleSmall, color = SgTextMain, fontWeight = FontWeight.Bold)
            DetailRow(Icons.Default.LocationCity, "Location", listOf(team.city, team.country).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "Not specified" })
            DetailRow(Icons.Default.Stadium, "Stadium", team.stadium.ifBlank { "Not specified" })
            DetailRow(Icons.Default.CalendarMonth, "Founded", if (team.foundedYear > 0) "${team.foundedYear}" else "Not specified")
            if (team.website.isNotBlank()) DetailRow(Icons.Default.Language, "Website", team.website)
            if (team.email.isNotBlank()) DetailRow(Icons.Default.Mail, "Email", team.email)
            if (team.contact.isNotBlank()) DetailRow(Icons.Default.Phone, "Phone", team.contact)
            if (team.socialLinks.isNotBlank()) DetailRow(Icons.Default.Share, "Social Links", team.socialLinks)
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Surface(color = SgCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = SgTextMain, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = SgTextSecondary)
        }
    }
}

@Composable
private fun DetailRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = SgTextMain)
        }
    }
}

@Composable
private fun TeamSquadTab(
    squad: List<TeamPlayerLinkDoc>,
    canEdit: Boolean,
    onOpenPlayer: (String, String) -> Unit,
    onRegisterNew: () -> Unit,
    onAddExisting: () -> Unit,
    onManageMember: (TeamPlayerLinkDoc) -> Unit
) {
    if (canEdit) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onRegisterNew,
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("register_new_player_button")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("New Player", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = onAddExisting,
                border = BorderStroke(1.dp, SgPrimaryBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("add_existing_player_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Existing", color = SgPrimaryBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
    if (squad.isEmpty()) {
        EmptyStateView(icon = Icons.Default.Groups, title = "No squad players yet", subtitle = "Registered players and shirt numbers will appear here.")
    } else {
        val grouped = listOf("Goalkeepers", "Defenders", "Midfielders", "Forwards").mapNotNull { grp ->
            val list = squad.filter { DetailedPosition.fromRaw(it.position).group == grp }.sortedBy { it.shirtNumber }
            if (list.isEmpty()) null else grp to list
        }
        grouped.forEach { (grp, members) ->
            Text(grp.uppercase(), style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue, fontWeight = FontWeight.Bold)
            members.forEach { m ->
                Surface(
                    onClick = { onOpenPlayer(m.playerId, m.playerName) },
                    color = SgCard,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SgBorder),
                    modifier = Modifier.fillMaxWidth().testTag("squad_player_${m.playerId}")
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        PlayerPortraitAvatar(m.playerName, m.photoUrl, m.shirtNumber, size = 48.dp, showNumberBadge = true)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(m.playerName, color = SgTextMain, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (m.isCaptain) MetaPill("C", accent = SgWarningYellow)
                                if (m.isViceCaptain) MetaPill("VC", accent = SgSecondaryBlue)
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PositionBadgeChip(m.position)
                                if (m.nationality.isNotBlank()) {
                                    Text("${ProfileHelpers.countryFlagEmoji(m.nationality)} ${m.nationality}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                }
                            }
                        }
                        if (canEdit && !m.id.startsWith("fallback_")) {
                            IconButton(onClick = { onManageMember(m) }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Manage squad member", tint = SgTextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamMatchesTab(matches: List<MatchDetailItem>, onOpenMatch: (String) -> Unit) {
    if (matches.isEmpty()) {
        EmptyStateView(icon = Icons.Default.SportsSoccer, title = "No matches yet", subtitle = "Live, upcoming, and finished club fixtures appear here.")
        return
    }
    matches.forEach { m ->
        Surface(
            onClick = { onOpenMatch(m.id) },
            color = SgCard,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, if (m.status == MatchStatus.LIVE) SgLiveRed else SgBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(m.competitionName, style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue, modifier = Modifier.weight(1f))
                    Text(
                        text = if (m.status == MatchStatus.LIVE) "LIVE ${m.minute}'" else "${m.dateLabel} · ${m.timeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (m.status == MatchStatus.LIVE) SgLiveRed else SgTextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(m.homeTeam.name, color = SgTextMain, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Surface(color = SgBgSecondary, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = if (m.status == MatchStatus.SCHEDULED) "vs" else "${m.homeScore} - ${m.awayScore}",
                            color = SgTextMain,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    Text(m.awayTeam.name, color = SgTextMain, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                }
            }
        }
    }
}

@Composable
private fun TeamStatisticsTab(stats: List<Int>, docs: List<TeamStatisticsDoc>) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProfileStatCard("Played", "${stats[0]}", SgTextMain, Modifier.weight(1f))
        ProfileStatCard("Wins", "${stats[1]}", SgSuccessGreen, Modifier.weight(1f))
        ProfileStatCard("Draws", "${stats[2]}", SgWarningYellow, Modifier.weight(1f))
        ProfileStatCard("Losses", "${stats[3]}", SgLiveRed, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProfileStatCard("Goals For", "${stats[4]}", SgPrimaryBlue, Modifier.weight(1f))
        ProfileStatCard("Conceded", "${stats[5]}", SgLiveRed, Modifier.weight(1f))
        ProfileStatCard("Clean Sheets", "${stats[6]}", SgSuccessGreen, Modifier.weight(1f))
    }
    docs.forEach { doc ->
        Surface(color = SgCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("${doc.tournamentName.ifBlank { doc.season }} (${doc.scopeType})", style = MaterialTheme.typography.titleSmall, color = SgSecondaryBlue, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("P ${doc.played} · W ${doc.wins} · D ${doc.draws} · L ${doc.losses} · GF ${doc.goalsFor} · GA ${doc.goalsAgainst} · CS ${doc.cleanSheets}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
            }
        }
    }
}

@Composable
private fun TeamTournamentsTab(team: GlobalTeamDoc, tournaments: List<TournamentDoc>, onOpenTournament: (String) -> Unit) {
    if (team.achievements.isNotEmpty()) {
        InfoCard("Achievements & Trophies", team.achievements.joinToString("\n") { "🏆 $it" })
    }
    if (tournaments.isEmpty()) {
        EmptyStateView(icon = Icons.Default.EmojiEvents, title = "No tournament history yet", subtitle = "Current and past competitions will display here.")
    } else {
        tournaments.forEach { t ->
            Surface(
                onClick = { onOpenTournament(t.id) },
                color = SgCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SgBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = SgWarningYellow, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t.name, color = SgTextMain, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${t.season} · ${t.status}", color = SgTextSecondary, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
