package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FantasyCompetitionDoc
import com.example.data.model.FantasyFormations
import com.example.data.model.FantasyGameweekDoc
import com.example.data.model.FantasyScoringRulesDoc
import com.example.data.model.FantasyTeamDoc
import com.example.data.model.GlobalPlayerDoc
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
    onSaveTeam: (FantasyTeamDoc) -> Unit
) {
    BackHandler(onBack = onBack)
    val tabs = listOf("Dashboard", "My Team", "Gameweeks", "Leaderboard")
    var selectedTab by remember { mutableIntStateOf(0) }

    val activeComp = competitions.firstOrNull { it.status == "ACTIVE" } ?: competitions.firstOrNull()
    val myTeam = allTeams.firstOrNull { it.userId == currentUserId && (activeComp == null || it.competitionId == activeComp.id) }
        ?: allTeams.firstOrNull { it.userId == currentUserId }

    var teamName by remember(myTeam?.id) { mutableStateOf(myTeam?.teamName ?: "My SG XI") }
    var formation by remember(myTeam?.id) { mutableStateOf(myTeam?.formation ?: "4-3-3") }
    var selectedIds by remember(myTeam?.id) { mutableStateOf(myTeam?.playerIds.orEmpty()) }
    var captainId by remember(myTeam?.id) { mutableStateOf(myTeam?.captainPlayerId.orEmpty()) }
    var viceCaptainId by remember(myTeam?.id) { mutableStateOf(myTeam?.viceCaptainPlayerId.orEmpty()) }
    var posFilter by remember { mutableStateOf("ALL") }
    var search by remember { mutableStateOf("") }
    var lbScope by remember { mutableStateOf("Global") }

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
                Text("Free skill-based game · XP & badges only (no gambling)", style = MaterialTheme.typography.labelSmall, color = SgSuccessGreen)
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
                0 -> { // Dashboard
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, SgSuccessGreen.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.background(Brush.linearGradient(listOf(Color(0xFF08221B), Color(0xFF0A3248)))).padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(activeComp?.name ?: "SG Global Fantasy 2026/27", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                Text(activeComp?.description ?: "Build your dream XI from real SG Football database players. Captain earns x2 points!", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("My Points: ${myTeam?.totalPoints ?: 0}", style = MaterialTheme.typography.titleSmall, color = SgSuccessGreen)
                                    Text("Last GW: ${myTeam?.weeklyPoints ?: 0}", style = MaterialTheme.typography.titleSmall, color = SgSecondaryBlue)
                                }
                                if (!myTeam?.lastScoreExplanation.isNullOrBlank()) {
                                    Text(myTeam?.lastScoreExplanation.orEmpty(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                }
                                Button(
                                    onClick = { selectedTab = 1 },
                                    colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001423)),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text(if (myTeam == null) "Create My Fantasy XI" else "Manage My Team")
                                }
                            }
                        }
                    }
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Scoring Rules", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                                Text("Appearance: +${scoringRules.appearancePoints} · Assist: +${scoringRules.assistPoints} · Clean sheet (GK/DEF): +${scoringRules.cleanSheetDefGkPoints}", style = MaterialTheme.typography.bodySmall)
                                Text("Goal — FWD: +${scoringRules.goalFwdPoints} · MID: +${scoringRules.goalMidPoints} · DEF/GK: +${scoringRules.goalDefGkPoints}", style = MaterialTheme.typography.bodySmall)
                                Text("Penalty save: +${scoringRules.penaltySavePoints} · Yellow: ${scoringRules.yellowCardPoints} · Red: ${scoringRules.redCardPoints} · Own goal: ${scoringRules.ownGoalPoints}", style = MaterialTheme.typography.bodySmall)
                                Text("Captain bonus: x${scoringRules.captainMultiplier} (Vice-Captain takes over if Captain doesn't play)", style = MaterialTheme.typography.labelSmall, color = SgWarningYellow)
                            }
                        }
                    }
                }
                1 -> { // My Team Builder
                    item {
                        OutlinedTextField(
                            value = teamName,
                            onValueChange = { teamName = it.take(40) },
                            label = { Text("Fantasy Team Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Formation", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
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
                        val spec = FantasyFormations.byCode(formation)
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Selected Squad (${selectedIds.size}/${spec.total})", style = MaterialTheme.typography.titleSmall, color = SgSuccessGreen)
                                Text("Target: ${spec.gk} GK · ${spec.def} DEF · ${spec.mid} MID · ${spec.fwd} FWD. Tap C / VC below.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                selectedIds.forEach { pid ->
                                    val pl = globalPlayers.firstOrNull { it.id == pid }
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            "${pl?.fullName ?: pid} (${FantasyFormations.normalizePosition(pl?.position)})",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        FilterChip(selected = captainId == pid, onClick = { captainId = pid }, label = { Text("C") })
                                        FilterChip(selected = viceCaptainId == pid, onClick = { viceCaptainId = pid }, label = { Text("VC") })
                                    }
                                }
                                Button(
                                    onClick = {
                                        val namesMap = selectedIds.associateWith { id -> globalPlayers.firstOrNull { it.id == id }?.fullName ?: id }
                                        val posMap = selectedIds.associateWith { id -> FantasyFormations.normalizePosition(globalPlayers.firstOrNull { it.id == id }?.position) }
                                        onSaveTeam(
                                            FantasyTeamDoc(
                                                id = myTeam?.id.orEmpty(),
                                                userId = currentUserId,
                                                competitionId = activeComp?.id ?: "global",
                                                competitionName = activeComp?.name ?: "SG Global Fantasy",
                                                teamName = teamName.trim().ifBlank { "My SG XI" },
                                                formation = formation,
                                                playerIds = selectedIds,
                                                playerNames = namesMap,
                                                playerPositions = posMap,
                                                captainPlayerId = captainId.ifBlank { selectedIds.firstOrNull().orEmpty() },
                                                viceCaptainPlayerId = viceCaptainId
                                            )
                                        )
                                    },
                                    enabled = selectedIds.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fantasy_save_team_button")
                                ) {
                                    Text("Save Fantasy Team")
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            label = { Text("Search real SG Football players") },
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
                    }.take(40)
                    items(filteredPlayers, key = { it.id }) { p ->
                        val picked = p.id in selectedIds
                        val maxCap = FantasyFormations.byCode(formation).total
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (picked) SgSuccessGreen else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    selectedIds = if (picked) selectedIds - p.id
                                    else if (selectedIds.size < maxCap) selectedIds + p.id
                                    else selectedIds
                                }
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.fullName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${FantasyFormations.normalizePosition(p.position)} · ${p.teamName.ifBlank { p.nationality }}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                                }
                                if (picked) Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = SgSuccessGreen)
                                else Text("+ Add", style = MaterialTheme.typography.labelMedium, color = SgPrimaryBlue)
                            }
                        }
                    }
                }
                2 -> { // Gameweeks
                    if (gameweeks.isEmpty()) {
                        item {
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("No Gameweeks Scheduled Yet", style = MaterialTheme.typography.titleSmall)
                                    Text("Admins can schedule and lock Fantasy Gameweeks from the Super Admin panel.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    } else {
                        items(gameweeks, key = { it.id }) { gw ->
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("GW ${gw.gameweekNumber} · ${gw.label}", style = MaterialTheme.typography.titleSmall)
                                        Text(gw.deadlineLabel.ifBlank { "Deadline managed by admin" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(gw.status, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (gw.isLocked) SgWarningYellow else SgSuccessGreen)
                                }
                            }
                        }
                    }
                }
                3 -> { // Leaderboard
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Global", "Weekly", "Country").forEach { sc ->
                                FilterChip(selected = lbScope == sc, onClick = { lbScope = sc }, label = { Text(sc) })
                            }
                        }
                    }
                    val ranked = when (lbScope) {
                        "Weekly" -> allTeams.sortedByDescending { it.weeklyPoints }
                        "Country" -> allTeams.filter { it.ownerCountryCode.equals(myTeam?.ownerCountryCode.orEmpty(), ignoreCase = true) || myTeam?.ownerCountryCode.isNullOrBlank() }.sortedByDescending { it.totalPoints }
                        else -> allTeams.sortedByDescending { it.totalPoints }
                    }
                    if (ranked.isEmpty()) {
                        item { Text("No Fantasy squads on the leaderboard yet. Be the first!", style = MaterialTheme.typography.bodySmall) }
                    } else {
                        items(ranked.take(50).withIndex().toList(), key = { it.value.id }) { (idx, t) ->
                            val pts = if (lbScope == "Weekly") t.weeklyPoints else t.totalPoints
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (t.userId == currentUserId) SgSuccessGreen else MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("#${idx + 1}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = if (idx < 3) SgWarningYellow else SgSecondaryBlue, modifier = Modifier.width(36.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(t.teamName, style = MaterialTheme.typography.titleSmall)
                                        Text("${t.ownerDisplayName.ifBlank { "Manager" }} · ${t.formation}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("$pts pts", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgSuccessGreen)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
