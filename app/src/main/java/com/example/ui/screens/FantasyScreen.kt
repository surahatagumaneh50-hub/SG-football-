package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AchievementDefinitionDoc
import com.example.data.model.DefaultXpSystem
import com.example.data.model.FantasyCompetitionDoc
import com.example.data.model.FantasyFormations
import com.example.data.model.FantasyGameweekDoc
import com.example.data.model.FantasyLeagueMemberDoc
import com.example.data.model.FantasyPlayerPointDoc
import com.example.data.model.FantasyPlayerPriceDoc
import com.example.data.model.FantasyPrivateLeagueDoc
import com.example.data.model.FantasyScoringRulesDoc
import com.example.data.model.FantasyTeamDoc
import com.example.data.model.FantasyTransferDoc
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.UserAchievementDoc
import com.example.domain.FantasyRulesEngine
import com.example.ui.screens.fantasy.FantasyAchievementsContent
import com.example.ui.screens.fantasy.FantasyGameweeksContent
import com.example.ui.screens.fantasy.FantasyHomeContent
import com.example.ui.screens.fantasy.FantasyLeaderboardsContent
import com.example.ui.screens.fantasy.FantasyLeaguesContent
import com.example.ui.screens.fantasy.FantasyPitchView
import com.example.ui.screens.fantasy.FantasyRulesContent
import com.example.ui.screens.fantasy.FantasyStatsContent
import com.example.ui.screens.fantasy.FantasyTransfersContent
import com.example.ui.screens.fantasy.SelectedPlayerActionCard
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FantasyScreen(
    currentUserId: String,
    competitions: List<FantasyCompetitionDoc>,
    gameweeks: List<FantasyGameweekDoc>,
    scoringRules: FantasyScoringRulesDoc,
    allTeams: List<FantasyTeamDoc>,
    globalPlayers: List<GlobalPlayerDoc>,
    onBack: () -> Unit,
    onSaveTeam: (FantasyTeamDoc) -> Unit,
    playerPrices: Map<String, FantasyPlayerPriceDoc> = emptyMap(),
    playerPoints: List<FantasyPlayerPointDoc> = emptyList(),
    myTransfers: List<FantasyTransferDoc> = emptyList(),
    privateLeagues: List<FantasyPrivateLeagueDoc> = emptyList(),
    leagueMembers: List<FantasyLeagueMemberDoc> = emptyList(),
    badgeDefinitions: List<AchievementDefinitionDoc> = DefaultXpSystem.defaultBadges,
    userAchievements: List<UserAchievementDoc> = emptyList(),
    lastIssuedLeagueCode: String? = null,
    onClearIssuedLeagueCode: () -> Unit = {},
    onExecuteTransfer: (
        team: FantasyTeamDoc,
        outId: String, outName: String, outPrice: Double,
        inId: String, inName: String, inPrice: Double, inPos: String, inTeamId: String,
        gwNum: Long, isFree: Boolean, penalty: Long, newUsed: Double, newRem: Double
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onCancelTransfer: (String) -> Unit = {},
    onCreatePrivateLeague: (name: String, desc: String, compId: String, compName: String, requiresApproval: Boolean) -> Unit = { _, _, _, _, _ -> },
    onJoinPrivateLeague: (rawCode: String, compId: String) -> Unit = { _, _ -> },
    onRotateLeagueCode: (leagueId: String, revokeOnly: Boolean) -> Unit = { _, _ -> },
    onUpdateLeagueMember: (leagueId: String, targetUid: String, status: String) -> Unit = { _, _, _ -> }
) {
    BackHandler(onBack = onBack)
    val tabs = listOf(
        "Home", "My Team", "Gameweeks", "Transfers",
        "Leagues", "Leaderboards", "Statistics", "Achievements", "Rules"
    )
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCompId by remember(competitions) {
        mutableStateOf(competitions.firstOrNull { it.status == "ACTIVE" }?.id ?: competitions.firstOrNull()?.id.orEmpty())
    }

    val activeComp = remember(competitions, selectedCompId) {
        competitions.firstOrNull { it.id == selectedCompId }
            ?: competitions.firstOrNull { it.status == "ACTIVE" }
            ?: competitions.firstOrNull()
            ?: FantasyCompetitionDoc(id = "global", name = "SG Global Fantasy 2026/27")
    }
    val compTeams = remember(allTeams, activeComp.id) {
        if (activeComp.id == "global" || competitions.isEmpty()) allTeams
        else allTeams.filter { it.competitionId == activeComp.id || it.competitionId.isBlank() }
    }
    val compGameweeks = remember(gameweeks, activeComp.id) {
        gameweeks.filter { it.competitionId == activeComp.id || it.competitionId == "global" || activeComp.id == "global" }
            .sortedBy { it.gameweekNumber }
    }
    val currentGw = remember(compGameweeks) {
        compGameweeks.firstOrNull { it.status == "OPEN" } ?: compGameweeks.lastOrNull()
    }
    val myTeam = remember(compTeams, currentUserId, allTeams) {
        compTeams.firstOrNull { it.userId == currentUserId }
            ?: allTeams.firstOrNull { it.userId == currentUserId }
    }
    val playersById = remember(globalPlayers) { globalPlayers.associateBy { it.id } }
    val latestPointsByPlayer = remember(playerPoints) {
        playerPoints.groupBy { it.playerId }.mapValues { (_, list) -> list.maxByOrNull { it.gameweekNumber }?.pointsTotal ?: 0L }
    }

    // Editable squad builder state synced to myTeam
    var teamName by remember(myTeam?.id) { mutableStateOf(myTeam?.teamName ?: "My SG XI") }
    var formation by remember(myTeam?.id) { mutableStateOf(myTeam?.formation ?: "4-3-3") }
    var squadIds by remember(myTeam?.id) { mutableStateOf(myTeam?.playerIds.orEmpty()) }
    var startingXiIds by remember(myTeam?.id) { mutableStateOf(myTeam?.effectiveStartingXi().orEmpty()) }
    var benchOrderIds by remember(myTeam?.id) { mutableStateOf(myTeam?.effectiveBenchOrder().orEmpty()) }
    var captainId by remember(myTeam?.id) { mutableStateOf(myTeam?.captainPlayerId.orEmpty()) }
    var viceCaptainId by remember(myTeam?.id) { mutableStateOf(myTeam?.viceCaptainPlayerId.orEmpty()) }
    var tappedPlayerId by remember { mutableStateOf<String?>(null) }
    var posFilter by remember { mutableStateOf("ALL") }
    var search by remember { mutableStateOf("") }

    val leaderboardRows = remember(compTeams) { FantasyRulesEngine.buildLeaderboardRows(compTeams) }
    val myRank = remember(leaderboardRows, myTeam?.id) { leaderboardRows.firstOrNull { it.teamId == myTeam?.id }?.rank ?: 0L }
    val userStats = remember(myTeam, compTeams, myTransfers, playerPoints) {
        FantasyRulesEngine.computeUserStats(myTeam, compTeams, myTransfers, playerPoints)
    }
    val playerAnalytics = remember(globalPlayers, compTeams, playerPoints, playerPrices) {
        FantasyRulesEngine.buildPlayerAnalytics(globalPlayers, compTeams, playerPoints, playerPrices)
    }
    val draftValidation = remember(teamName, formation, squadIds, startingXiIds, captainId, viceCaptainId, playersById, playerPrices, activeComp) {
        FantasyRulesEngine.validateSquad(
            teamName = teamName,
            formationCode = formation,
            selectedPlayerIds = squadIds,
            startingXiIds = startingXiIds,
            captainId = captainId,
            viceCaptainId = viceCaptainId,
            playersById = playersById,
            priceOverrides = playerPrices,
            competition = activeComp,
            allowDraft = false
        )
    }

    fun buildTeamPayload(isDraft: Boolean): FantasyTeamDoc {
        val namesMap = squadIds.associateWith { id -> playersById[id]?.fullName ?: id }
        val posMap = squadIds.associateWith { id -> FantasyFormations.normalizePosition(playersById[id]?.position) }
        val teamIdMap = squadIds.associateWith { id -> playersById[id]?.effectiveTeamId().orEmpty() }
        val priceMap = squadIds.associateWith { id -> FantasyRulesEngine.resolvePlayerPrice(playersById[id], playerPrices) }
        return FantasyTeamDoc(
            id = myTeam?.id.orEmpty(),
            userId = currentUserId,
            competitionId = activeComp.id.ifBlank { "global" },
            competitionName = activeComp.name.ifBlank { "SG Global Fantasy" },
            competitionType = activeComp.competitionType,
            teamName = teamName.trim().ifBlank { "My SG XI" },
            formation = formation,
            playerIds = squadIds,
            startingXiIds = startingXiIds.filter { it in squadIds },
            benchOrderIds = benchOrderIds.filter { it in squadIds && it !in startingXiIds },
            playerNames = namesMap,
            playerPositions = posMap,
            playerTeamIds = teamIdMap,
            playerPrices = priceMap,
            captainPlayerId = captainId.ifBlank { startingXiIds.firstOrNull() ?: squadIds.firstOrNull().orEmpty() },
            viceCaptainPlayerId = viceCaptainId.takeIf { it != captainId }.orEmpty(),
            budgetUsed = draftValidation.budgetUsed,
            budgetRemaining = draftValidation.budgetRemaining,
            freeTransfersRemaining = myTeam?.freeTransfersRemaining ?: activeComp.freeTransfersPerGw,
            transfersUsedThisGw = myTeam?.transfersUsedThisGw ?: 0L,
            isDraft = isDraft
        )
    }

    fun addPlayerToSquad(p: GlobalPlayerDoc) {
        val maxCap = activeComp.effectiveSquadSize()
        if (p.id in squadIds || squadIds.size >= maxCap) return
        val nextSquad = squadIds + p.id
        squadIds = nextSquad
        if (startingXiIds.size < 11) {
            startingXiIds = startingXiIds + p.id
            if (captainId.isBlank()) captainId = p.id
        } else {
            benchOrderIds = benchOrderIds + p.id
        }
    }

    fun removePlayerFromSquad(pid: String) {
        squadIds = squadIds - pid
        startingXiIds = startingXiIds - pid
        benchOrderIds = benchOrderIds - pid
        if (captainId == pid) captainId = startingXiIds.firstOrNull().orEmpty()
        if (viceCaptainId == pid) viceCaptainId = ""
        if (tappedPlayerId == pid) tappedPlayerId = null
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("fantasy_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Icon(Icons.Default.SportsSoccer, contentDescription = null, tint = SgSuccessGreen, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("SG Fantasy Football", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                Text("Virtual credits only · XP & badges (no gambling)", style = MaterialTheme.typography.labelSmall, color = SgSuccessGreen)
            }
        }

        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tabs.indices.toList()) { idx ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(tabs[idx]) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgSuccessGreen, selectedLabelColor = Color(0xFF001423)),
                    modifier = Modifier.testTag("fantasy_tab_$idx")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> item {
                    FantasyHomeContent(
                        activeComp = activeComp,
                        competitions = competitions,
                        myTeam = myTeam,
                        currentGw = currentGw,
                        overallRank = myRank,
                        topPlayers = playerPoints.sortedByDescending { it.pointsTotal }.take(5),
                        recentTransfers = myTransfers,
                        onSelectComp = { selectedCompId = it },
                        onGoTab = { selectedTab = it }
                    )
                }
                1 -> {
                    item {
                        OutlinedTextField(
                            value = teamName,
                            onValueChange = { teamName = it.take(40) },
                            label = { Text("Fantasy Team Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("fantasy_team_name_input")
                        )
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Squad ${squadIds.size}/${activeComp.effectiveSquadSize()} (XI: ${startingXiIds.size}/11)", style = MaterialTheme.typography.titleSmall, color = SgSuccessGreen)
                            Text(
                                "Budget: ${draftValidation.budgetUsed}/${activeComp.effectiveBudget()} cr",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (draftValidation.budgetRemaining < 0.0) SgLiveRed else SgWarningYellow
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "GK ${draftValidation.gkCount}/${activeComp.maxGk} · DEF ${draftValidation.defCount}/${activeComp.maxDef} · MID ${draftValidation.midCount}/${activeComp.maxMid} · FWD ${draftValidation.fwdCount}/${activeComp.maxFwd}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SgSecondaryBlue
                        )
                    }
                    item {
                        Text("Formation (8 supported)", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FantasyFormations.all.forEach { spec ->
                                FilterChip(
                                    selected = formation == spec.code,
                                    onClick = { formation = spec.code },
                                    label = { Text(spec.code) }
                                )
                            }
                        }
                    }
                    item {
                        FantasyPitchView(
                            formationCode = formation,
                            startingXiIds = startingXiIds,
                            benchOrderIds = benchOrderIds,
                            captainId = captainId,
                            viceCaptainId = viceCaptainId,
                            playersById = playersById,
                            priceOverrides = playerPrices,
                            pointsByPlayerId = latestPointsByPlayer,
                            onPlayerTap = { tappedPlayerId = it },
                            onMoveBench = { pid, dir ->
                                val idx = benchOrderIds.indexOf(pid)
                                val target = idx + dir
                                if (idx >= 0 && target in benchOrderIds.indices) {
                                    val copy = benchOrderIds.toMutableList()
                                    val tmp = copy[idx]
                                    copy[idx] = copy[target]
                                    copy[target] = tmp
                                    benchOrderIds = copy
                                }
                            },
                            onPromoteBench = { pid ->
                                val pPos = FantasyFormations.normalizePosition(playersById[pid]?.position)
                                val swapOut = startingXiIds.firstOrNull { FantasyFormations.normalizePosition(playersById[it]?.position) == pPos }
                                    ?: startingXiIds.lastOrNull()
                                if (swapOut != null) {
                                    startingXiIds = startingXiIds.map { if (it == swapOut) pid else it }
                                    benchOrderIds = benchOrderIds.map { if (it == pid) swapOut else it }
                                    if (captainId == swapOut) captainId = pid
                                }
                            }
                        )
                    }
                    tappedPlayerId?.let { pid ->
                        item {
                            val inXi = pid in startingXiIds
                            SelectedPlayerActionCard(
                                player = playersById[pid],
                                playerId = pid,
                                isInStartingXi = inXi,
                                isCaptain = pid == captainId,
                                isViceCaptain = pid == viceCaptainId,
                                price = FantasyRulesEngine.resolvePlayerPrice(playersById[pid], playerPrices),
                                availability = playerPrices[pid]?.availability ?: "AVAILABLE",
                                onSetCaptain = {
                                    if (viceCaptainId == pid) viceCaptainId = captainId
                                    captainId = pid
                                    tappedPlayerId = null
                                },
                                onSetViceCaptain = {
                                    if (captainId == pid) captainId = ""
                                    viceCaptainId = pid
                                    tappedPlayerId = null
                                },
                                onToggleBench = {
                                    if (inXi) {
                                        startingXiIds = startingXiIds - pid
                                        benchOrderIds = benchOrderIds + pid
                                        if (captainId == pid) captainId = startingXiIds.firstOrNull().orEmpty()
                                    } else if (startingXiIds.size < 11) {
                                        benchOrderIds = benchOrderIds - pid
                                        startingXiIds = startingXiIds + pid
                                    }
                                    tappedPlayerId = null
                                },
                                onRemove = { removePlayerFromSquad(pid) },
                                onDismiss = { tappedPlayerId = null }
                            )
                        }
                    }
                    item {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (draftValidation.errors.isNotEmpty()) {
                                    draftValidation.errors.forEach { err ->
                                        Text("• $err", style = MaterialTheme.typography.labelSmall, color = SgLiveRed)
                                    }
                                }
                                draftValidation.warnings.forEach { warn ->
                                    Text("⚠ $warn", style = MaterialTheme.typography.labelSmall, color = SgWarningYellow)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { onSaveTeam(buildTeamPayload(isDraft = true)) },
                                        enabled = squadIds.isNotEmpty() && teamName.trim().length >= 2,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Save Draft") }
                                    Button(
                                        onClick = { onSaveTeam(buildTeamPayload(isDraft = false)) },
                                        enabled = draftValidation.isValid,
                                        colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("fantasy_save_team_button")
                                    ) { Text("Submit XI") }
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            label = { Text("Add real SG Football players") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("ALL", "GK", "DEF", "MID", "FWD").forEach { pos ->
                                FilterChip(selected = posFilter == pos, onClick = { posFilter = pos }, label = { Text(pos) })
                            }
                        }
                    }
                    val filteredPlayers = globalPlayers.filter { p ->
                        val normPos = FantasyFormations.normalizePosition(p.position)
                        (posFilter == "ALL" || normPos == posFilter) &&
                            (search.isBlank() || p.fullName.contains(search, ignoreCase = true) || p.teamName.contains(search, ignoreCase = true))
                    }.take(45)
                    items(filteredPlayers, key = { it.id }) { p ->
                        val picked = p.id in squadIds
                        val price = FantasyRulesEngine.resolvePlayerPrice(p, playerPrices)
                        val avail = playerPrices[p.id]?.availability ?: "AVAILABLE"
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (picked) SgSuccessGreen else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { if (picked) removePlayerFromSquad(p.id) else addPlayerToSquad(p) }
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.fullName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        "${FantasyFormations.normalizePosition(p.position)} · ${p.teamName.ifBlank { p.nationality }} · $price cr${if (avail != "AVAILABLE") " · $avail" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (avail == "AVAILABLE") SgSecondaryBlue else SgWarningYellow
                                    )
                                }
                                if (picked) Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = SgSuccessGreen)
                                else Text("+ Add", style = MaterialTheme.typography.labelMedium, color = SgPrimaryBlue)
                            }
                        }
                    }
                }
                2 -> item { FantasyGameweeksContent(compGameweeks) }
                3 -> item {
                    FantasyTransfersContent(
                        myTeam = myTeam,
                        currentGw = currentGw,
                        competition = activeComp,
                        globalPlayers = globalPlayers,
                        priceOverrides = playerPrices,
                        myTransfers = myTransfers,
                        onExecuteTransfer = { outId, outName, outPrice, inId, inName, inPrice, inPos, inTeamId, isFree, penalty, newUsed, newRem ->
                            val t = myTeam ?: return@FantasyTransfersContent
                            onExecuteTransfer(t, outId, outName, outPrice, inId, inName, inPrice, inPos, inTeamId, currentGw?.gameweekNumber ?: 1L, isFree, penalty, newUsed, newRem)
                        },
                        onCancelTransfer = onCancelTransfer
                    )
                }
                4 -> item {
                    FantasyLeaguesContent(
                        currentUserId = currentUserId,
                        activeComp = activeComp,
                        privateLeagues = privateLeagues,
                        leagueMembers = leagueMembers,
                        allTeams = allTeams,
                        lastIssuedCode = lastIssuedLeagueCode,
                        onClearIssuedCode = onClearIssuedLeagueCode,
                        onCreateLeague = { name, desc, reqApp -> onCreatePrivateLeague(name, desc, activeComp.id, activeComp.name, reqApp) },
                        onJoinByCode = { code -> onJoinPrivateLeague(code, activeComp.id) },
                        onRotateCode = onRotateLeagueCode,
                        onUpdateMember = onUpdateLeagueMember
                    )
                }
                5 -> item {
                    FantasyLeaderboardsContent(
                        currentUserId = currentUserId,
                        myTeam = myTeam,
                        allTeams = compTeams,
                        privateLeagues = privateLeagues,
                        globalPlayers = globalPlayers
                    )
                }
                6 -> item { FantasyStatsContent(userStats = userStats, playerAnalytics = playerAnalytics) }
                7 -> item { FantasyAchievementsContent(badgeDefs = badgeDefinitions, userAchievements = userAchievements, myTeam = myTeam) }
                8 -> item { FantasyRulesContent(competition = activeComp, rules = scoringRules) }
            }
        }
    }
}
