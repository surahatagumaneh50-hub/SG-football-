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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DetailedPosition
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.MatchDetailItem
import com.example.data.model.MatchEventType
import com.example.data.model.MatchStatus
import com.example.data.model.PlayerStatisticsDoc
import com.example.data.model.PlayerStatus
import com.example.data.model.PlayerTransferDoc
import com.example.data.model.PreferredFoot
import com.example.data.model.ProfileHelpers
import com.example.data.model.ProfileMediaDoc
import com.example.data.model.TeamPlayerLinkDoc
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MediaGallerySection
import com.example.ui.components.PlayerPortraitAvatar
import com.example.ui.components.PositionBadgeChip
import com.example.ui.components.ProfileStatCard
import com.example.ui.components.TeamLogoCircle
import com.example.ui.components.TransferPlayerDialog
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
fun PlayerDetailsScreen(
    player: GlobalPlayerDoc,
    currentTeam: GlobalTeamDoc?,
    allGlobalTeams: List<GlobalTeamDoc>,
    allMatches: List<MatchDetailItem>,
    playerHistory: List<TeamPlayerLinkDoc>,
    playerTransfers: List<PlayerTransferDoc>,
    playerStatsDocs: List<PlayerStatisticsDoc>,
    mediaItems: List<ProfileMediaDoc>,
    canEdit: Boolean,
    isUploading: Boolean,
    onBack: () -> Unit,
    onEditPlayer: () -> Unit,
    onOpenTeam: (teamId: String, teamName: String) -> Unit,
    onOpenMatch: (matchId: String) -> Unit,
    onPickUploadMedia: (Uri, (String) -> Unit) -> Unit,
    onAddMedia: (title: String, desc: String, mediaType: String, category: String, url: String) -> Unit,
    onDeleteMedia: (String) -> Unit,
    onTransferPlayer: (toTeam: GlobalTeamDoc, newShirtNumber: Int, season: String, transferType: String, feeLabel: String, notes: String) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val tabs = listOf("Overview", "Statistics", "Matches", "Career", "Media")
    var selectedTab by remember { mutableIntStateOf(0) }
    var showTransferDialog by remember { mutableStateOf(false) }

    val primaryPos = player.effectivePrimaryPosition()
    val isGk = DetailedPosition.isGoalkeeper(primaryPos)
    val flag = ProfileHelpers.countryFlagEmoji(player.nationality)
    val calculatedAge = ProfileHelpers.calculateAgeFromDob(player.dateOfBirth, player.age.toInt())
    val teamAccentHex = currentTeam?.primaryColorHex ?: "#00A8FF"
    val teamColor = parseHexColor(teamAccentHex, SgPrimaryBlue)
    val statusEnum = PlayerStatus.fromRaw(player.status)

    val playerMatches = remember(allMatches, player.teamId, player.teamName, player.fullName) {
        allMatches.filter { m ->
            val teamMatch = (player.teamId.isNotBlank() && (m.homeTeam.id == player.teamId || m.awayTeam.id == player.teamId)) ||
                (player.teamName.isNotBlank() && (m.homeTeam.name.equals(player.teamName, true) || m.awayTeam.name.equals(player.teamName, true)))
            val eventMatch = m.events.any { it.playerName.equals(player.fullName, true) }
            teamMatch || eventMatch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SgBgMain),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // HERO PLAYER HEADER
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(teamColor.copy(alpha = 0.35f), SgAccentBlue.copy(alpha = 0.25f), SgBgMain)))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("player_detail_back_button")) {
                            Surface(color = Color.Black.copy(alpha = 0.4f), shape = RoundedCornerShape(999.dp)) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.padding(8.dp))
                            }
                        }
                        if (player.shirtNumber > 0) {
                            Surface(
                                color = SgBgSecondary.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "#${player.shirtNumber}",
                                    color = SgPrimaryBlue,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        PlayerPortraitAvatar(
                            fullName = player.fullName,
                            photoUrl = player.photoUrl,
                            shirtNumber = player.shirtNumber,
                            primaryHex = teamAccentHex,
                            size = 96.dp
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = player.fullName.ifBlank { "Unnamed Player" },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = SgTextMain,
                                maxLines = 2
                            )
                            if (player.nationality.isNotBlank()) {
                                Text("$flag ${player.nationality}", style = MaterialTheme.typography.bodyMedium, color = SgTextSecondary)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                PositionBadgeChip(primaryPos, isPrimary = true)
                                player.secondaryPositions.take(4).forEach { sec ->
                                    PositionBadgeChip(sec, isPrimary = false)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    // Current team clickable pill + quick attributes
                    Surface(
                        color = SgCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SgBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = player.teamId.isNotBlank() || player.teamName.isNotBlank()) {
                                        onOpenTeam(player.teamId, player.teamName)
                                    }
                                    .testTag("player_current_team_link")
                            ) {
                                TeamLogoCircle(
                                    name = currentTeam?.name ?: player.teamName,
                                    shortName = currentTeam?.shortName.orEmpty(),
                                    logoUrl = currentTeam?.logoUrl.orEmpty(),
                                    primaryHex = teamAccentHex,
                                    size = 34.dp,
                                    borderWidth = 1.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Current Team", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                    Text(
                                        text = currentTeam?.name ?: player.teamName.ifBlank { "Free Agent" },
                                        color = SgSecondaryBlue,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                color = (if (statusEnum == PlayerStatus.ACTIVE) SgSuccessGreen else SgWarningYellow).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, (if (statusEnum == PlayerStatus.ACTIVE) SgSuccessGreen else SgWarningYellow).copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = statusEnum.label,
                                    color = if (statusEnum == PlayerStatus.ACTIVE) SgSuccessGreen else SgWarningYellow,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (calculatedAge > 0) QuickAttrPill("Age $calculatedAge")
                        if (player.heightCm > 0) QuickAttrPill("${player.heightCm} cm")
                        QuickAttrPill("${PreferredFoot.fromRaw(player.preferredFoot).label} Foot")
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (canEdit) {
                            Button(
                                onClick = onEditPlayer,
                                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.2f).heightIn(min = 48.dp).testTag("edit_player_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("EDIT PLAYER", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { showTransferDialog = true },
                                border = BorderStroke(1.dp, SgSecondaryBlue),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("transfer_player_button")
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = SgSecondaryBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("TRANSFER", color = SgSecondaryBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        Surface(
                            onClick = {
                                shareProfileText(
                                    context,
                                    "${player.fullName} — SG Football Profile",
                                    "${player.fullName} (#${player.shirtNumber}, $primaryPos)\nTeam: ${player.teamName.ifBlank { "Free Agent" }}\nNationality: ${player.nationality}\nCareer Goals: ${player.careerGoals} | Assists: ${player.careerAssists}"
                                )
                            },
                            color = SgCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SgBorder),
                            modifier = Modifier.size(48.dp).testTag("share_player_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Share, contentDescription = "Share profile", tint = SgTextMain, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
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
                        modifier = Modifier.testTag("player_tab_${title.lowercase()}")
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // TAB BODY
        item {
            AnimatedContent(targetState = selectedTab, label = "player_tab_content") { tab ->
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (tab) {
                        0 -> PlayerOverviewTab(player, calculatedAge, primaryPos)
                        1 -> PlayerStatisticsTab(player, playerStatsDocs, isGk)
                        2 -> PlayerMatchesTab(player, playerMatches, onOpenMatch)
                        3 -> PlayerCareerTab(player, playerHistory, playerTransfers, onOpenTeam)
                        4 -> MediaGallerySection(
                            items = mediaItems,
                            canEdit = canEdit,
                            isUploading = isUploading,
                            onPickUpload = onPickUploadMedia,
                            onAddMedia = onAddMedia,
                            onDeleteMedia = onDeleteMedia
                        )
                    }
                }
            }
        }
    }

    if (showTransferDialog) {
        TransferPlayerDialog(
            player = player,
            currentTeamId = player.teamId,
            currentTeamName = currentTeam?.name ?: player.teamName,
            allTeams = allGlobalTeams,
            onDismiss = { showTransferDialog = false },
            onConfirm = { dest, shirt, season, type, fee, notes ->
                onTransferPlayer(dest, shirt, season, type, fee, notes)
                showTransferDialog = false
            }
        )
    }
}

@Composable
private fun QuickAttrPill(text: String) {
    Surface(color = SgCard, shape = RoundedCornerShape(999.dp), border = BorderStroke(1.dp, SgBorder)) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = SgTextMain, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

@Composable
private fun PlayerOverviewTab(player: GlobalPlayerDoc, age: Int, primaryPos: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProfileStatCard("Apps", "${player.careerAppearances}", SgTextMain, Modifier.weight(1f))
        ProfileStatCard("Goals", "${player.careerGoals}", SgPrimaryBlue, Modifier.weight(1f))
        ProfileStatCard("Assists", "${player.careerAssists}", SgSuccessGreen, Modifier.weight(1f))
        ProfileStatCard("Mins", "${player.careerMinutesPlayed}", SgSecondaryBlue, Modifier.weight(1f))
    }
    Surface(color = SgCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Player Biography", style = MaterialTheme.typography.titleSmall, color = SgTextMain, fontWeight = FontWeight.Bold)
            Text(
                text = player.bio.ifBlank { "No biography added yet. Team managers can update this profile via Edit Player." },
                style = MaterialTheme.typography.bodyMedium,
                color = SgTextSecondary
            )
        }
    }
    Surface(color = SgCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Personal & Tactical Info", style = MaterialTheme.typography.titleSmall, color = SgTextMain, fontWeight = FontWeight.Bold)
            PlayerInfoRow(Icons.Default.Shield, "Position", "${DetailedPosition.fromRaw(primaryPos).fullName} ($primaryPos)")
            if (player.secondaryPositions.isNotEmpty()) {
                PlayerInfoRow(Icons.Default.DirectionsRun, "Secondary Positions", player.secondaryPositions.joinToString(", "))
            }
            PlayerInfoRow(Icons.Default.Cake, "Date of Birth / Age", listOfNotNull(player.dateOfBirth.takeIf { it.isNotBlank() }, age.takeIf { it > 0 }?.let { "$it yrs" }).joinToString(" · ").ifBlank { "Not specified" })
            if (player.heightCm > 0) PlayerInfoRow(Icons.Default.Height, "Height", "${player.heightCm} cm")
            PlayerInfoRow(Icons.Default.SportsSoccer, "Preferred Foot", PreferredFoot.fromRaw(player.preferredFoot).label)
            if (player.socialLinks.isNotBlank()) PlayerInfoRow(Icons.Default.Share, "Social Links", player.socialLinks)
        }
    }
}

@Composable
private fun PlayerInfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = SgTextMain)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerStatisticsTab(player: GlobalPlayerDoc, docs: List<PlayerStatisticsDoc>, isGk: Boolean) {
    val filters = listOf("Career", "Current Tournament", "Season", "Team")
    var selectedFilter by remember { mutableStateOf("Career") }

    val filtered = remember(selectedFilter, docs) {
        when (selectedFilter) {
            "Current Tournament" -> docs.filter { it.scopeType.equals("TOURNAMENT", true) }
            "Season" -> docs.filter { it.scopeType.equals("SEASON", true) }
            "Team" -> docs.filter { it.scopeType.equals("TEAM", true) }
            else -> emptyList()
        }
    }

    val apps = if (selectedFilter == "Career" || filtered.isEmpty()) player.careerAppearances else filtered.sumOf { it.appearances }
    val starts = if (selectedFilter == "Career" || filtered.isEmpty()) player.careerStarts else filtered.sumOf { it.starts }
    val mins = if (selectedFilter == "Career" || filtered.isEmpty()) player.careerMinutesPlayed else filtered.sumOf { it.minutesPlayed }
    val goals = if (selectedFilter == "Career" || filtered.isEmpty()) player.careerGoals else filtered.sumOf { it.goals }
    val assists = if (selectedFilter == "Career" || filtered.isEmpty()) player.careerAssists else filtered.sumOf { it.assists }
    val yc = if (selectedFilter == "Career" || filtered.isEmpty()) player.careerYellowCards else filtered.sumOf { it.yellowCards }
    val rc = if (selectedFilter == "Career" || filtered.isEmpty()) player.careerRedCards else filtered.sumOf { it.redCards }
    val penGoals = if (selectedFilter == "Career" || filtered.isEmpty()) player.careerPenaltyGoals else filtered.sumOf { it.penaltyGoals }
    val fkGoals = if (selectedFilter == "Career" || filtered.isEmpty()) player.careerFreeKickGoals else filtered.sumOf { it.freeKickGoals }
    val cleanSheets = if (selectedFilter == "Career" || filtered.isEmpty()) player.careerCleanSheets else filtered.sumOf { it.cleanSheets }
    val saves = if (selectedFilter == "Career" || filtered.isEmpty()) player.careerSaves else filtered.sumOf { it.saves }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        filters.forEach { f ->
            FilterChip(
                selected = selectedFilter == f,
                onClick = { selectedFilter = f },
                label = { Text(f, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SgPrimaryBlue.copy(alpha = 0.24f),
                    selectedLabelColor = SgPrimaryBlue
                )
            )
        }
    }
    if (selectedFilter != "Career" && filtered.isEmpty()) {
        Text("No scoped breakdown logged for $selectedFilter yet — showing career totals.", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProfileStatCard("Appearances", "$apps", SgTextMain, Modifier.weight(1f))
        ProfileStatCard("Starts", "$starts", SgSecondaryBlue, Modifier.weight(1f))
        ProfileStatCard("Minutes", "$mins", SgTextMain, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProfileStatCard("Goals", "$goals", SgPrimaryBlue, Modifier.weight(1f))
        ProfileStatCard("Assists", "$assists", SgSuccessGreen, Modifier.weight(1f))
        ProfileStatCard("Yellow", "$yc", SgWarningYellow, Modifier.weight(1f))
        ProfileStatCard("Red", "$rc", SgLiveRed, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProfileStatCard("Pen Goals", "$penGoals", SgPrimaryBlue, Modifier.weight(1f))
        ProfileStatCard("FK Goals", "$fkGoals", SgSecondaryBlue, Modifier.weight(1f))
    }
    if (isGk || cleanSheets > 0 || saves > 0) {
        Text("Goalkeeping", style = MaterialTheme.typography.labelMedium, color = SgWarningYellow, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileStatCard("Clean Sheets", "$cleanSheets", SgSuccessGreen, Modifier.weight(1f))
            ProfileStatCard("Saves", "$saves", SgWarningYellow, Modifier.weight(1f))
        }
    }
}

@Composable
private fun PlayerMatchesTab(player: GlobalPlayerDoc, matches: List<MatchDetailItem>, onOpenMatch: (String) -> Unit) {
    if (matches.isEmpty()) {
        EmptyStateView(icon = Icons.Default.SportsSoccer, title = "No match records yet", subtitle = "Upcoming fixtures and match-by-match stats will appear here.")
        return
    }
    matches.forEach { m ->
        val pEvents = m.events.filter { it.playerName.equals(player.fullName, true) }
        val goals = pEvents.count { it.type == MatchEventType.GOAL || it.type == MatchEventType.PENALTY }
        val yellows = pEvents.count { it.type == MatchEventType.YELLOW_CARD }
        val reds = pEvents.count { it.type == MatchEventType.RED_CARD }
        Surface(
            onClick = { onOpenMatch(m.id) },
            color = SgCard,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, if (m.status == MatchStatus.LIVE) SgLiveRed else SgBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(m.competitionName, style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue, modifier = Modifier.weight(1f))
                    Text(if (m.status == MatchStatus.LIVE) "LIVE ${m.minute}'" else m.dateLabel, style = MaterialTheme.typography.labelSmall, color = if (m.status == MatchStatus.LIVE) SgLiveRed else SgTextSecondary)
                }
                Text("${m.homeTeam.name} ${m.homeScore} - ${m.awayScore} ${m.awayTeam.name}", style = MaterialTheme.typography.bodyMedium, color = SgTextMain, fontWeight = FontWeight.Bold)
                if (pEvents.isNotEmpty()) {
                    Text(
                        text = buildList {
                            if (goals > 0) add("⚽ $goals Goal${if (goals > 1) "s" else ""}")
                            if (yellows > 0) add("🟨 $yellows")
                            if (reds > 0) add("🟥 $reds")
                        }.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = SgSuccessGreen
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerCareerTab(
    player: GlobalPlayerDoc,
    history: List<TeamPlayerLinkDoc>,
    transfers: List<PlayerTransferDoc>,
    onOpenTeam: (String, String) -> Unit
) {
    if (player.achievements.isNotEmpty()) {
        Surface(color = SgCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = SgWarningYellow, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Achievements & Trophies", style = MaterialTheme.typography.titleSmall, color = SgTextMain, fontWeight = FontWeight.Bold)
                }
                player.achievements.forEach { Text("🏆 $it", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary) }
            }
        }
    }

    Text("CLUB TIMELINE", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue, fontWeight = FontWeight.Bold)
    if (history.isEmpty() && player.previousTeams.isEmpty()) {
        Surface(color = SgCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(player.teamName.ifBlank { "Free Agent" }, color = SgTextMain, fontWeight = FontWeight.Bold)
                Text("Current Club · #${player.shirtNumber} · ${player.effectivePrimaryPosition()}", color = SgTextSecondary, style = MaterialTheme.typography.labelSmall)
            }
        }
    } else {
        history.forEach { h ->
            Surface(
                onClick = { onOpenTeam(h.teamId, h.teamName) },
                color = SgCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (h.active) SgPrimaryBlue else SgBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(h.teamName, color = SgTextMain, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${h.joinedDate.ifBlank { "—" }} → ${if (h.active) "Present" else h.leftDate.ifBlank { "Former" }} · #${h.shirtNumber} (${h.position})",
                            color = SgTextSecondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    if (h.active) {
                        Text("CURRENT", color = SgSuccessGreen, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (history.isEmpty()) {
            player.previousTeams.forEach { prev ->
                Surface(color = SgCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
                    Text(prev, color = SgTextMain, modifier = Modifier.padding(14.dp), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (transfers.isNotEmpty()) {
        Text("TRANSFER HISTORY", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue, fontWeight = FontWeight.Bold)
        transfers.forEach { tr ->
            Surface(color = SgCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("${tr.fromTeamName.ifBlank { "Free Agent" }} → ${tr.toTeamName}", color = SgTextMain, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("${tr.season} · ${tr.transferType} · ${tr.feeLabel}", color = SgPrimaryBlue, style = MaterialTheme.typography.labelSmall)
                    if (tr.notes.isNotBlank()) Text(tr.notes, color = SgTextSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
