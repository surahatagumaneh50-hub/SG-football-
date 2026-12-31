package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.FantasyAuditLogDoc
import com.example.data.model.FantasyCompetitionDoc
import com.example.data.model.FantasyCompetitionStatuses
import com.example.data.model.FantasyCompetitionTypes
import com.example.data.model.FantasyFormations
import com.example.data.model.FantasyGameweekDoc
import com.example.data.model.FantasyGameweekSnapshotDoc
import com.example.data.model.FantasyGameweekStatuses
import com.example.data.model.FantasyPlayerPriceDoc
import com.example.data.model.FantasyPrivateLeagueDoc
import com.example.data.model.FantasyScoringRulesDoc
import com.example.data.model.FantasyTeamDoc
import com.example.data.model.GlobalPlayerDoc
import com.example.domain.FantasyRulesEngine
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminFantasyDashboard(
    competitions: List<FantasyCompetitionDoc>,
    gameweeks: List<FantasyGameweekDoc>,
    scoringRules: FantasyScoringRulesDoc,
    allTeams: List<FantasyTeamDoc>,
    globalPlayers: List<GlobalPlayerDoc>,
    playerPrices: Map<String, FantasyPlayerPriceDoc>,
    privateLeagues: List<FantasyPrivateLeagueDoc>,
    snapshots: List<FantasyGameweekSnapshotDoc>,
    auditLogs: List<FantasyAuditLogDoc>,
    onSaveCompetition: (FantasyCompetitionDoc) -> Unit,
    onSaveGameweek: (FantasyGameweekDoc) -> Unit,
    onLockGameweek: (FantasyGameweekDoc) -> Unit,
    onSaveScoringRules: (FantasyScoringRulesDoc) -> Unit,
    onSavePlayerPrice: (FantasyPlayerPriceDoc) -> Unit,
    onRevokeLeagueInvite: (String) -> Unit
) {
    val subSections = listOf(
        "Overview", "Competitions", "Gameweeks", "Players",
        "Prices", "Scoring Rules", "Transfers", "Participants",
        "Private Leagues", "Leaderboards", "Statistics", "Reports",
        "Settings", "Audit Logs"
    )
    var tab by remember { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Fantasy Football Control Center", style = MaterialTheme.typography.titleLarge, color = SgSuccessGreen)
        Text("Entertainment-only · No gambling, betting, deposits, or cash prizes", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)

        // Single-row scrollable navigation so form controls stay visible above the fold
        LazyRow(
            contentPadding = PaddingValues(end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(subSections) { idx, label ->
                FilterChip(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    label = { Text(label, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SgPrimaryBlue.copy(alpha = 0.22f),
                        selectedLabelColor = SgPrimaryBlue
                    ),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_fantasy_tab_$idx")
                )
            }
        }

        when (tab) {
            0 -> { // Overview
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Competitions", "${competitions.size}", SgPrimaryBlue, Modifier.weight(1f))
                    AdminKpiCard("Gameweeks", "${gameweeks.size}", SgSecondaryBlue, Modifier.weight(1f))
                    AdminKpiCard("Squads", "${allTeams.size}", SgSuccessGreen, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Private Leagues", "${privateLeagues.size}", SgWarningYellow, Modifier.weight(1f))
                    AdminKpiCard("GW Snapshots", "${snapshots.size}", SgPrimaryBlue, Modifier.weight(1f))
                    AdminKpiCard("Audit Logs", "${auditLogs.size}", SgSecondaryBlue, Modifier.weight(1f))
                }
                Button(
                    onClick = { tab = 1 },
                    colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001423)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_fantasy_quick_add_comp")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Competition")
                }
            }
            1 -> { // Competitions (2-step wizard + toggle button + clear Next Step)
                var showAddForm by remember { mutableStateOf(competitions.isEmpty()) }
                var wizardStep by remember { mutableIntStateOf(1) } // 1 = Basic Info, 2 = Rules & Confirm
                var compName by remember { mutableStateOf("") }
                var shortCode by remember { mutableStateOf("") }
                var season by remember { mutableStateOf("2026/27") }
                var compType by remember { mutableStateOf("CUSTOM") }
                var compStatus by remember { mutableStateOf(FantasyCompetitionStatuses.ACTIVE) }
                var budget by remember { mutableStateOf("100") }
                var squadSize by remember { mutableStateOf("15") }
                var maxPerTeam by remember { mutableStateOf("3") }
                var freeTransfers by remember { mutableStateOf("1") }
                var autoSubs by remember { mutableStateOf(true) }
                var description by remember { mutableStateOf("") }
                var lastCreatedName by remember { mutableStateOf<String?>(null) }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Competitions (${competitions.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (showAddForm) {
                                showAddForm = false
                            } else {
                                wizardStep = 1
                                lastCreatedName = null
                                showAddForm = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (showAddForm) MaterialTheme.colorScheme.surfaceVariant else SgSuccessGreen,
                            contentColor = if (showAddForm) MaterialTheme.colorScheme.onSurface else Color(0xFF001423)
                        ),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_fantasy_toggle_add_comp")
                    ) {
                        Icon(
                            if (showAddForm) Icons.Default.Close else Icons.Default.Add,
                            contentDescription = if (showAddForm) "Close form" else "Add Competition",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (showAddForm) "Close" else "Add Competition")
                    }
                }

                lastCreatedName?.let { created ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SgSuccessGreen.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SgSuccessGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SgSuccessGreen)
                                Text("Created \"$created\"!", style = MaterialTheme.typography.titleSmall, color = SgSuccessGreen)
                            }
                            Text("Ready for the next step? Schedule your first Gameweek and deadline.", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { tab = 2 },
                                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_fantasy_next_to_gw")
                                ) {
                                    Text("Next: Gameweeks")
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        lastCreatedName = null
                                        wizardStep = 1
                                        showAddForm = true
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Add Another") }
                            }
                        }
                    }
                }

                if (showAddForm) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, SgSuccessGreen.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    if (wizardStep == 1) "Add Competition · Step 1 of 2" else "Add Competition · Step 2 of 2",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SgSuccessGreen
                                )
                                Text(
                                    if (wizardStep == 1) "Basic Info" else "Rules & Save",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SgSecondaryBlue
                                )
                            }
                            LinearProgressIndicator(
                                progress = { if (wizardStep == 1) 0.5f else 1f },
                                color = SgSuccessGreen,
                                trackColor = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (wizardStep == 1) {
                                OutlinedTextField(
                                    value = compName,
                                    onValueChange = { compName = it.take(100) },
                                    label = { Text("Competition Name *") },
                                    placeholder = { Text("e.g. SG Premier Fantasy") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("admin_fantasy_comp_name_input")
                                )
                                Text("Competition Type", style = MaterialTheme.typography.labelLarge, color = SgSecondaryBlue)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    itemsIndexed(FantasyCompetitionTypes.all) { _, (code, lbl) ->
                                        FilterChip(
                                            selected = compType == code,
                                            onClick = { compType = code },
                                            label = { Text(lbl, maxLines = 1) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = shortCode,
                                        onValueChange = { shortCode = it.uppercase().take(12) },
                                        label = { Text("Short Code") },
                                        placeholder = { Text("SGPL") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = season,
                                        onValueChange = { season = it.take(20) },
                                        label = { Text("Season") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Text("Initial Status", style = MaterialTheme.typography.labelLarge, color = SgSecondaryBlue)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val startStatuses = listOf(
                                        FantasyCompetitionStatuses.ACTIVE,
                                        FantasyCompetitionStatuses.REGISTRATION_OPEN,
                                        FantasyCompetitionStatuses.UPCOMING,
                                        FantasyCompetitionStatuses.DRAFT
                                    )
                                    itemsIndexed(startStatuses) { _, st ->
                                        FilterChip(
                                            selected = compStatus == st,
                                            onClick = { compStatus = st },
                                            label = { Text(st.replace("_", " "), maxLines = 1) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                Button(
                                    onClick = { wizardStep = 2 },
                                    enabled = compName.trim().length >= 2,
                                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_fantasy_comp_next_step")
                                ) {
                                    Text("Next Step: Rules & Budget")
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            } else {
                                Text(
                                    "Competition: ${compName.trim()} (${FantasyCompetitionTypes.label(compType)} · $season)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SgSecondaryBlue
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = budget,
                                        onValueChange = { budget = it },
                                        label = { Text("Budget (cr)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = squadSize,
                                        onValueChange = { squadSize = it },
                                        label = { Text("Squad (11–15)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = maxPerTeam,
                                        onValueChange = { maxPerTeam = it },
                                        label = { Text("Max/Club") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = freeTransfers,
                                        onValueChange = { freeTransfers = it },
                                        label = { Text("Free Trf/GW") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = description,
                                    onValueChange = { description = it.take(300) },
                                    label = { Text("Description (optional)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Enable Automatic Substitutions", style = MaterialTheme.typography.bodySmall)
                                    Switch(checked = autoSubs, onCheckedChange = { autoSubs = it })
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { wizardStep = 1 },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Back")
                                    }
                                    Button(
                                        onClick = {
                                            val cleanName = compName.trim()
                                            if (cleanName.length >= 2) {
                                                onSaveCompetition(
                                                    FantasyCompetitionDoc(
                                                        name = cleanName,
                                                        shortCode = shortCode.trim(),
                                                        season = season.trim().ifBlank { "2026/27" },
                                                        competitionType = compType,
                                                        budget = (budget.toDoubleOrNull() ?: 100.0).coerceIn(50.0, 200.0),
                                                        squadSize = (squadSize.toLongOrNull() ?: 15L).coerceIn(11L, 15L),
                                                        maxPlayersPerTeam = (maxPerTeam.toLongOrNull() ?: 3L).coerceIn(1L, 11L),
                                                        freeTransfersPerGw = (freeTransfers.toLongOrNull() ?: 1L).coerceIn(0L, 15L),
                                                        autoSubsEnabled = autoSubs,
                                                        status = compStatus,
                                                        description = description.trim().ifBlank {
                                                            "Free entertainment-only Fantasy Football. Earn XP & digital badges — no gambling, betting, deposits, or cash prizes."
                                                        }
                                                    )
                                                )
                                                lastCreatedName = cleanName
                                                compName = ""
                                                shortCode = ""
                                                description = ""
                                                wizardStep = 1
                                                showAddForm = false
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001423)),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_fantasy_create_comp_button")
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Create Competition")
                                    }
                                }
                            }
                        }
                    }
                }

                if (competitions.isEmpty() && !showAddForm) {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("No Fantasy competitions yet", style = MaterialTheme.typography.titleSmall)
                            Text("Tap Add Competition above to launch your first league or tournament.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                competitions.forEach { c ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(c.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${FantasyCompetitionTypes.label(c.competitionType)} · ${c.status} · Budget ${c.effectiveBudget()} cr · Max ${c.maxPlayersPerTeam}/club", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                                }
                                OutlinedButton(onClick = {
                                    val next = if (c.status == FantasyCompetitionStatuses.ACTIVE) FantasyCompetitionStatuses.PAUSED else FantasyCompetitionStatuses.ACTIVE
                                    onSaveCompetition(c.copy(status = next))
                                }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text(if (c.status == FantasyCompetitionStatuses.ACTIVE) "Pause" else "Activate")
                                }
                            }
                            TextButton(
                                onClick = { tab = 2 },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Next Step: Manage Gameweeks", color = SgPrimaryBlue)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
            2 -> { // Gameweeks
                var gwLabel by remember { mutableStateOf("Gameweek ${gameweeks.size + 1}") }
                var gwDeadline by remember { mutableStateOf("") }
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Schedule Gameweek", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                        OutlinedTextField(value = gwLabel, onValueChange = { gwLabel = it }, label = { Text("Gameweek Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = gwDeadline, onValueChange = { gwDeadline = it }, label = { Text("Deadline Label (e.g. Fri 18:00 UTC)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            val activeId = competitions.firstOrNull()?.id ?: "global"
                            onSaveGameweek(
                                FantasyGameweekDoc(
                                    competitionId = activeId,
                                    gameweekNumber = (gameweeks.size + 1).toLong(),
                                    label = gwLabel,
                                    deadlineLabel = gwDeadline,
                                    status = FantasyGameweekStatuses.OPEN
                                )
                            )
                        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Add Open Gameweek") }
                    }
                }
                gameweeks.forEach { gw ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("GW ${gw.gameweekNumber}: ${gw.label} (${gw.status})", style = MaterialTheme.typography.titleSmall)
                            Text("Snapshot taken: ${gw.snapshotTaken} · Scoring: ${gw.scoringStatus}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!gw.isLocked) {
                                    Button(onClick = { onLockGameweek(gw) }, colors = ButtonDefaults.buttonColors(containerColor = SgWarningYellow, contentColor = Color(0xFF001423))) {
                                        Text("Lock + Snapshot")
                                    }
                                } else {
                                    OutlinedButton(onClick = { onSaveGameweek(gw.copy(status = FantasyGameweekStatuses.OPEN)) }) { Text("Reopen") }
                                }
                                OutlinedButton(onClick = { onSaveGameweek(gw.copy(status = FantasyGameweekStatuses.COMPLETED, resultsPublished = true)) }) { Text("Publish") }
                            }
                        }
                    }
                }
            }
            3 -> { // Players
                var pSearch by remember { mutableStateOf("") }
                OutlinedTextField(value = pSearch, onValueChange = { pSearch = it }, label = { Text("Search Global SG Players") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                globalPlayers.filter { pSearch.isBlank() || it.fullName.contains(pSearch, ignoreCase = true) || it.teamName.contains(pSearch, ignoreCase = true) }.take(40).forEach { p ->
                    val pr = FantasyRulesEngine.resolvePlayerPrice(p, playerPrices)
                    val avail = playerPrices[p.id]?.availability ?: "AVAILABLE"
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${p.fullName} (${FantasyFormations.normalizePosition(p.position)} · ${p.teamName.ifBlank { p.nationality }})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text("$pr cr · $avail", style = MaterialTheme.typography.labelSmall, color = SgWarningYellow)
                    }
                }
            }
            4 -> { // Player Prices
                var pSearch by remember { mutableStateOf("") }
                var selectedPlayer by remember { mutableStateOf<GlobalPlayerDoc?>(null) }
                var priceInput by remember { mutableStateOf("6.0") }
                var avail by remember { mutableStateOf("AVAILABLE") }
                OutlinedTextField(value = pSearch, onValueChange = { pSearch = it }, label = { Text("Select player to price") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                selectedPlayer?.let { sp ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, SgPrimaryBlue), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Edit: ${sp.fullName} (${FantasyFormations.normalizePosition(sp.position)})", style = MaterialTheme.typography.titleSmall)
                            OutlinedTextField(value = priceInput, onValueChange = { priceInput = it }, label = { Text("Virtual Price (3.0–20.0 cr)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("AVAILABLE", "DOUBTFUL", "INJURED", "SUSPENDED").forEach { st ->
                                    FilterChip(selected = avail == st, onClick = { avail = st }, label = { Text(st) })
                                }
                            }
                            Button(onClick = {
                                val nextPrice = (priceInput.toDoubleOrNull() ?: 6.0).coerceIn(3.0, 20.0)
                                val prev = playerPrices[sp.id]?.price ?: FantasyFormations.defaultPriceForPosition(sp.position)
                                onSavePlayerPrice(
                                    FantasyPlayerPriceDoc(
                                        id = sp.id,
                                        playerId = sp.id,
                                        playerName = sp.fullName,
                                        position = FantasyFormations.normalizePosition(sp.position),
                                        price = nextPrice,
                                        previousPrice = prev,
                                        availability = avail
                                    )
                                )
                                selectedPlayer = null
                            }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Save Price & Availability") }
                        }
                    }
                }
                globalPlayers.filter { pSearch.isBlank() || it.fullName.contains(pSearch, ignoreCase = true) }.take(25).forEach { p ->
                    val cur = FantasyRulesEngine.resolvePlayerPrice(p, playerPrices)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().clickable {
                            selectedPlayer = p
                            priceInput = cur.toString()
                            avail = playerPrices[p.id]?.availability ?: "AVAILABLE"
                        }
                    ) {
                        Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(p.fullName, style = MaterialTheme.typography.bodySmall)
                            Text("$cur cr · Tap to edit", style = MaterialTheme.typography.labelSmall, color = SgPrimaryBlue)
                        }
                    }
                }
            }
            5 -> { // Scoring Rules
                var appUnder by remember(scoringRules.appearanceUnder60Points) { mutableStateOf(scoringRules.appearanceUnder60Points.toString()) }
                var app60 by remember(scoringRules.appearance60PlusPoints) { mutableStateOf(scoringRules.appearance60PlusPoints.toString()) }
                var gGk by remember(scoringRules.goalGkPoints) { mutableStateOf(scoringRules.goalGkPoints.toString()) }
                var gDef by remember(scoringRules.goalDefPoints) { mutableStateOf(scoringRules.goalDefPoints.toString()) }
                var gMid by remember(scoringRules.goalMidPoints) { mutableStateOf(scoringRules.goalMidPoints.toString()) }
                var gFwd by remember(scoringRules.goalFwdPoints) { mutableStateOf(scoringRules.goalFwdPoints.toString()) }
                var assist by remember(scoringRules.assistPoints) { mutableStateOf(scoringRules.assistPoints.toString()) }
                var capMult by remember(scoringRules.captainMultiplier) { mutableStateOf(scoringRules.captainMultiplier.toString()) }
                var bonusOn by remember(scoringRules.bonusPointsEnabled) { mutableStateOf(scoringRules.bonusPointsEnabled) }

                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Scoring Rules Engine (v${scoringRules.version})", style = MaterialTheme.typography.titleMedium, color = SgWarningYellow)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = appUnder, onValueChange = { appUnder = it }, label = { Text("<60m App") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = app60, onValueChange = { app60 = it }, label = { Text("60+m App") }, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = gGk, onValueChange = { gGk = it }, label = { Text("GK Goal") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = gDef, onValueChange = { gDef = it }, label = { Text("DEF Goal") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = gMid, onValueChange = { gMid = it }, label = { Text("MID Goal") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = gFwd, onValueChange = { gFwd = it }, label = { Text("FWD Goal") }, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = assist, onValueChange = { assist = it }, label = { Text("Assist") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = capMult, onValueChange = { capMult = it }, label = { Text("Captain x") }, modifier = Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Enable Bonus / POTM Points", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = bonusOn, onCheckedChange = { bonusOn = it })
                        }
                        Button(onClick = {
                            onSaveScoringRules(
                                scoringRules.copy(
                                    appearanceUnder60Points = appUnder.toLongOrNull() ?: 1L,
                                    appearance60PlusPoints = app60.toLongOrNull() ?: 2L,
                                    goalGkPoints = gGk.toLongOrNull() ?: 10L,
                                    goalDefPoints = gDef.toLongOrNull() ?: 6L,
                                    goalMidPoints = gMid.toLongOrNull() ?: 5L,
                                    goalFwdPoints = gFwd.toLongOrNull() ?: 4L,
                                    assistPoints = assist.toLongOrNull() ?: 3L,
                                    captainMultiplier = (capMult.toLongOrNull() ?: 2L).coerceIn(1L, 3L),
                                    bonusPointsEnabled = bonusOn
                                )
                            )
                        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Save Scoring Rules") }
                    }
                }
            }
            6 -> { // Transfers
                Text("Total Squads Active: ${allTeams.size} · Total GW Transfers Logged: ${allTeams.sumOf { it.transfersUsedThisGw }}", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                allTeams.filter { it.transfersUsedThisGw > 0L }.forEach { t ->
                    Text("• ${t.teamName} (${t.ownerDisplayName}): ${t.transfersUsedThisGw} used, ${t.freeTransfersRemaining} free left", style = MaterialTheme.typography.bodySmall)
                }
            }
            7 -> { // Participants
                Text("All Fantasy Participants (${allTeams.size})", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                allTeams.forEach { t ->
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(t.teamName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text("${t.ownerDisplayName} · ${t.formation} · ${t.playerIds.size} players · ${t.budgetUsed} cr", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                            }
                            Text("${t.totalPoints} pts", style = MaterialTheme.typography.labelLarge, color = SgSuccessGreen)
                        }
                    }
                }
            }
            8 -> { // Private Leagues
                Text("Private Leagues (${privateLeagues.size})", style = MaterialTheme.typography.titleSmall, color = SgWarningYellow)
                privateLeagues.forEach { lg ->
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(lg.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text("Owner: ${lg.ownerName} · ${lg.memberUids.size} members · ${if (lg.inviteRevoked) "REVOKED" else "ACTIVE"}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                            }
                            if (!lg.inviteRevoked) {
                                OutlinedButton(onClick = { onRevokeLeagueInvite(lg.id) }) { Text("Revoke", color = SgLiveRed) }
                            }
                        }
                    }
                }
            }
            9 -> { // Leaderboards
                FantasyRulesEngine.buildLeaderboardRows(allTeams).take(30).forEach { r ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("#${r.rank} ${r.teamName} (${r.displayName})", style = MaterialTheme.typography.bodySmall)
                        Text("${r.points} pts", style = MaterialTheme.typography.labelLarge, color = SgSuccessGreen)
                    }
                }
            }
            10 -> { // Statistics
                val avgPts = if (allTeams.isEmpty()) 0.0 else allTeams.map { it.totalPoints }.average()
                Text("Average Squad Points: ${"%.1f".format(avgPts)}", style = MaterialTheme.typography.titleSmall, color = SgSuccessGreen)
                val pickCounts = mutableMapOf<String, Int>()
                allTeams.forEach { t -> t.playerIds.distinct().forEach { pid -> pickCounts[pid] = (pickCounts[pid] ?: 0) + 1 } }
                pickCounts.entries.sortedByDescending { it.value }.take(10).forEach { (pid, count) ->
                    val name = globalPlayers.firstOrNull { it.id == pid }?.fullName ?: pid
                    Text("• $name — picked by $count squad${if (count > 1) "s" else ""}", style = MaterialTheme.typography.bodySmall)
                }
            }
            11 -> { // Reports / Integrity
                val missingCaptain = allTeams.filter { it.captainPlayerId.isBlank() }
                val drafts = allTeams.filter { it.isDraft }
                Text("Integrity Checks", style = MaterialTheme.typography.titleSmall, color = SgWarningYellow)
                Text("• Squads missing Captain: ${missingCaptain.size}", style = MaterialTheme.typography.bodySmall)
                Text("• Unsubmitted Draft Squads: ${drafts.size}", style = MaterialTheme.typography.bodySmall)
                Text("• Locked GW Snapshots Stored: ${snapshots.size}", style = MaterialTheme.typography.bodySmall)
            }
            12 -> { // Settings
                Surface(shape = RoundedCornerShape(14.dp), color = SgSuccessGreen.copy(alpha = 0.12f), border = BorderStroke(1.dp, SgSuccessGreen), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Compliance Lock: ACTIVE", style = MaterialTheme.typography.titleSmall, color = SgSuccessGreen)
                        Text("Virtual credits, XP, and digital badges only. Gambling, betting, wagering, cash prizes, and deposits are strictly disabled across Android & Web.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            13 -> { // Audit Logs
                if (auditLogs.isEmpty()) {
                    Text("No Fantasy admin actions logged yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    auditLogs.forEach { log ->
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp)) {
                                Text("${log.action} · ${log.targetType}", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
                                Text(log.summary, style = MaterialTheme.typography.bodySmall)
                                Text("By ${log.actorName.ifBlank { log.actorUid }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = modifier) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = color)
            Spacer(Modifier.width(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
