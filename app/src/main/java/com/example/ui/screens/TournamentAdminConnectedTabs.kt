package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.EligibilityStatus
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.RegistrationStatus
import com.example.data.model.SquadRole
import com.example.data.model.TournamentDoc
import com.example.data.model.TournamentMatchDoc
import com.example.data.model.TournamentPlayerDoc
import com.example.data.model.TournamentTeamDoc
import com.example.ui.components.TeamCrestBadge
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

fun LazyListScope.connectedTeamsTabContent(
    tournament: TournamentDoc,
    teams: List<TournamentTeamDoc>,
    matches: List<TournamentMatchDoc>,
    globalTeams: List<GlobalTeamDoc>,
    globalPlayers: List<GlobalPlayerDoc>,
    isBusy: Boolean,
    teamMode: String,
    onChangeMode: (String) -> Unit,
    onCreateGlobalTeamAndRegister: (
        name: String, shortName: String, logoUrl: String, country: String, city: String,
        description: String, email: String, contact: String, managerName: String,
        stadium: String, primaryHex: String, secondaryHex: String, groupName: String
    ) -> Unit,
    onLinkExistingTeam: (GlobalTeamDoc, groupName: String, linkSquad: Boolean) -> Unit,
    onBulkImport: (String) -> Unit,
    onRequestRemoveTeam: (TournamentTeamDoc, Int) -> Unit,
    onOpenTeam: (teamId: String, teamName: String) -> Unit = { _, _ -> }
) {
    item {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "EXISTING" to "Add Existing",
                "CREATE" to "Create New Team",
                "IMPORT" to "Import Teams"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = teamMode == key,
                    onClick = { onChangeMode(key) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SgPrimaryBlue,
                        selectedLabelColor = Color(0xFF001423)
                    ),
                    modifier = Modifier.testTag("team_mode_${key.lowercase()}")
                )
            }
        }
    }

    when (teamMode) {
        "EXISTING" -> item {
            AddExistingTeamPanel(
                tournament = tournament,
                registeredTeams = teams,
                globalTeams = globalTeams,
                globalPlayers = globalPlayers,
                isBusy = isBusy,
                onLinkTeam = onLinkExistingTeam
            )
        }
        "CREATE" -> item {
            CreateNewGlobalTeamPanel(
                defaultCountry = tournament.country,
                isBusy = isBusy,
                onCreate = onCreateGlobalTeamAndRegister
            )
        }
        "IMPORT" -> item {
            BulkImportTeamsPanel(isBusy = isBusy, onImport = onBulkImport)
        }
    }

    val activeTeams = teams.filter { it.registrationStatus != "REMOVED" }
    val withdrawnTeams = teams.filter { it.registrationStatus == "REMOVED" }

    item {
        Text(
            "Participating Teams (${activeTeams.size}/${tournament.maxTeams})",
            style = MaterialTheme.typography.titleMedium,
            color = SgPrimaryBlue,
            modifier = Modifier.padding(top = 8.dp)
        )
    }

    items(activeTeams, key = { it.id }) { team ->
        val playedMatches = matches.count {
            (it.homeTeamId == team.id || it.awayTeamId == team.id) && it.status == "FINISHED"
        }
        Surface(
            onClick = { onOpenTeam(team.globalTeamId.ifBlank { team.id }, team.name) },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                TeamCrestBadge(team.shortName, team.primaryColorHex, 36.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(team.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    val idLabel = if (team.globalTeamId.isNotBlank()) "Global ID ${team.globalTeamId.take(6)}" else "Legacy"
                    Text(
                        "Grp ${team.groupName.ifBlank { "-" }} · ${team.country.ifBlank { "Intl" }} · $idLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (playedMatches > 0) {
                        Text("$playedMatches finished match(es)", style = MaterialTheme.typography.labelSmall, color = SgWarningYellow)
                    }
                }
                IconButton(onClick = { onRequestRemoveTeam(team, playedMatches) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove team from tournament", tint = SgLiveRed)
                }
            }
        }
    }

    if (withdrawnTeams.isNotEmpty()) {
        item {
            Text(
                "Withdrawn (History Preserved)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        items(withdrawnTeams, key = { "w_${it.id}" }) { team ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TeamCrestBadge(team.shortName, team.primaryColorHex, 30.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("${team.name} — Withdrawn (global profile intact)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AddExistingTeamPanel(
    tournament: TournamentDoc,
    registeredTeams: List<TournamentTeamDoc>,
    globalTeams: List<GlobalTeamDoc>,
    globalPlayers: List<GlobalPlayerDoc>,
    isBusy: Boolean,
    onLinkTeam: (GlobalTeamDoc, String, Boolean) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var previewTeam by remember { mutableStateOf<GlobalTeamDoc?>(null) }
    var groupName by remember { mutableStateOf("A") }
    var linkSquad by remember { mutableStateOf(true) }

    val registeredGlobalIds = remember(registeredTeams) {
        registeredTeams.filter { it.registrationStatus != "REMOVED" }.mapNotNull { it.globalTeamId.takeIf(String::isNotBlank) }.toSet()
    }
    val matches = remember(query, globalTeams) {
        val q = query.trim().lowercase()
        globalTeams.filter {
            q.isBlank() ||
                it.name.lowercase().contains(q) ||
                it.country.lowercase().contains(q) ||
                it.id.lowercase().contains(q) ||
                it.managerName.lowercase().contains(q)
        }.take(12)
    }

    if (previewTeam != null) {
        val gt = previewTeam!!
        val squad = globalPlayers.filter { it.teamId == gt.id }
        AlertDialog(
            onDismissRequest = { previewTeam = null },
            title = { Text("Connect ${gt.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TeamCrestBadge(gt.shortName, gt.primaryColorHex, 40.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(gt.name, style = MaterialTheme.typography.titleSmall)
                            Text("${gt.country.ifBlank { "Intl" }} · ID: ${gt.id.take(10)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (gt.description.isNotBlank()) Text(gt.description, style = MaterialTheme.typography.bodySmall)
                    Text("Manager: ${gt.managerName.ifBlank { "TBD" }} · Stadium: ${gt.stadium.ifBlank { "TBD" }}", style = MaterialTheme.typography.bodySmall)
                    Text("Registered global players: ${squad.size}", style = MaterialTheme.typography.labelLarge, color = SgSecondaryBlue)
                    OutlinedTextField(value = groupName, onValueChange = { groupName = it.take(4) }, label = { Text("Assign Group (e.g. A)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = linkSquad, onCheckedChange = { linkSquad = it })
                        Text("Copy squad references into this tournament (independent squad)", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("No duplicate global team or player records are created.", style = MaterialTheme.typography.labelSmall, color = SgSuccessGreen)
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        onLinkTeam(gt, groupName, linkSquad)
                        previewTeam = null
                    }
                ) { Text("Connect Team") }
            },
            dismissButton = { TextButton(onClick = { previewTeam = null }) { Text("Cancel") } }
        )
    }

    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Search Global SG Team Database", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                label = { Text("Name, country, Team ID, or manager") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("search_global_teams_input")
            )
            if (matches.isEmpty()) {
                Text(
                    "No matching global teams found yet. Use \"Create New Team\" to register a reusable global club.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                matches.forEach { gt ->
                    val alreadyAdded = gt.id in registeredGlobalIds
                    Surface(
                        onClick = { if (!alreadyAdded) previewTeam = gt },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            TeamCrestBadge(gt.shortName, gt.primaryColorHex, 32.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(gt.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("${gt.country.ifBlank { "Intl" }} · Mgr: ${gt.managerName.ifBlank { "TBD" }} · #${gt.id.take(6)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (alreadyAdded) {
                                Text("LINKED", style = MaterialTheme.typography.labelSmall, color = SgSuccessGreen)
                            } else {
                                Icon(Icons.Default.Link, contentDescription = "Connect team", tint = SgPrimaryBlue)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateNewGlobalTeamPanel(
    defaultCountry: String,
    isBusy: Boolean,
    onCreate: (String, String, String, String, String, String, String, String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var shortName by remember { mutableStateOf("") }
    var logoUrl by remember { mutableStateOf("") }
    var country by remember { mutableStateOf(defaultCountry) }
    var city by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var manager by remember { mutableStateOf("") }
    var stadium by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("A") }
    var primaryHex by remember { mutableStateOf("#00A8FF") }
    var secondaryHex by remember { mutableStateOf("#FFFFFF") }

    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Create New Global Team & Link", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
            Text("Saves once to the global SG Football registry and connects automatically to this tournament.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Team Name*") }, singleLine = true, modifier = Modifier.weight(2f).testTag("admin_team_name_input"))
                OutlinedTextField(value = shortName, onValueChange = { shortName = it.take(5).uppercase() }, label = { Text("Code") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = group, onValueChange = { group = it.take(4) }, label = { Text("Grp") }, singleLine = true, modifier = Modifier.weight(0.7f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = manager, onValueChange = { manager = it }, label = { Text("Manager") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = stadium, onValueChange = { stadium = it }, label = { Text("Stadium") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Team Email") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact Phone") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = logoUrl, onValueChange = { logoUrl = it }, label = { Text("Logo URL (optional https://)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf("#00A8FF", "#FF304F", "#00D26A", "#FFC928", "#7B2FF7", "#38BDF8").forEach { hex ->
                    FilterChip(selected = primaryHex == hex, onClick = { primaryHex = hex }, label = { Text(hex.take(5)) })
                }
            }
            Button(
                onClick = {
                    if (name.trim().length >= 2) {
                        onCreate(name, shortName, logoUrl, country, city, desc, email, contact, manager, stadium, primaryHex, secondaryHex, group)
                        name = ""; shortName = ""; logoUrl = ""; city = ""; desc = ""; email = ""; contact = ""; manager = ""; stadium = ""
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                modifier = Modifier.fillMaxWidth().testTag("admin_add_team_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Create Global Team & Connect")
            }
        }
    }
}

@Composable
private fun BulkImportTeamsPanel(isBusy: Boolean, onImport: (String) -> Unit) {
    var bulkText by remember { mutableStateOf("") }
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Bulk Import Teams (CSV / Lines)", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
            Text("One team per line: Name, Code, Country, Group", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = bulkText,
                onValueChange = { bulkText = it },
                label = { Text("e.g. Lions FC, LFC, England, A") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (bulkText.isNotBlank()) {
                        onImport(bulkText)
                        bulkText = ""
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Import & Connect Teams")
            }
        }
    }
}

fun LazyListScope.connectedPlayersTabContent(
    tournament: TournamentDoc,
    teams: List<TournamentTeamDoc>,
    players: List<TournamentPlayerDoc>,
    globalPlayers: List<GlobalPlayerDoc>,
    isBusy: Boolean,
    playerMode: String,
    onChangeMode: (String) -> Unit,
    onCreateGlobalPlayer: (TournamentTeamDoc, String, String, String, String, Int, String, Int, String, String) -> Unit,
    onLinkExistingPlayer: (TournamentTeamDoc, GlobalPlayerDoc, Int, String) -> Unit,
    onEditSquadPlayer: (TournamentPlayerDoc) -> Unit,
    onAddGoal: (TournamentPlayerDoc) -> Unit,
    onRemovePlayerFromSquad: (TournamentPlayerDoc) -> Unit,
    onOpenPlayer: (playerId: String, playerName: String) -> Unit = { _, _ -> }
) {
    val activeTeams = teams.filter { it.registrationStatus != "REMOVED" }
    if (activeTeams.isEmpty()) {
        item { Text("Add or connect a team first before managing tournament squads.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        return
    }

    item {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("EXISTING" to "Add Existing Player", "CREATE" to "Register New Player").forEach { (key, label) ->
                FilterChip(
                    selected = playerMode == key,
                    onClick = { onChangeMode(key) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SgPrimaryBlue,
                        selectedLabelColor = Color(0xFF001423)
                    )
                )
            }
        }
    }

    item {
        if (playerMode == "EXISTING") {
            AddExistingPlayerPanel(activeTeams, globalPlayers, isBusy, onLinkExistingPlayer)
        } else {
            RegisterNewGlobalPlayerPanel(activeTeams, isBusy, onCreateGlobalPlayer)
        }
    }

    item {
        Text(
            "Tournament Squad Registrations (${players.size})",
            style = MaterialTheme.typography.titleMedium,
            color = SgPrimaryBlue,
            modifier = Modifier.padding(top = 8.dp)
        )
    }

    items(players, key = { it.id }) { p ->
        Surface(
            onClick = { onOpenPlayer(p.globalPlayerId.ifBlank { p.id }, p.fullName) },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${p.fullName} (#${p.shirtNumber} ${p.position})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("${p.teamName} · ${p.goals}G ${p.assists}A · ${SquadRole.fromRaw(p.squadRole).label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { onAddGoal(p) }) { Text("+1G") }
                    IconButton(onClick = { onEditSquadPlayer(p) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit squad role & status", tint = SgPrimaryBlue)
                    }
                    IconButton(onClick = { onRemovePlayerFromSquad(p) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove from squad", tint = SgLiveRed)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusChipSmall(RegistrationStatus.fromRaw(p.registrationStatus).label, when (p.registrationStatus) { "APPROVED" -> SgSuccessGreen; "REJECTED" -> SgLiveRed; else -> SgWarningYellow })
                    StatusChipSmall(EligibilityStatus.fromRaw(p.eligibilityStatus).label, when (p.eligibilityStatus) { "ELIGIBLE" -> SgPrimaryBlue; "SUSPENDED", "INJURED" -> SgLiveRed; else -> SgWarningYellow })
                }
            }
        }
    }
}

@Composable
private fun StatusChipSmall(text: String, color: Color) {
    Surface(shape = RoundedCornerShape(6.dp), color = color.copy(alpha = 0.16f)) {
        Text(text, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = color, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
    }
}

@Composable
private fun AddExistingPlayerPanel(
    teams: List<TournamentTeamDoc>,
    globalPlayers: List<GlobalPlayerDoc>,
    isBusy: Boolean,
    onLink: (TournamentTeamDoc, GlobalPlayerDoc, Int, String) -> Unit
) {
    var selectedTeam by remember(teams) { mutableStateOf(teams.first()) }
    var query by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("RESERVE") }

    val filtered = remember(query, globalPlayers) {
        val q = query.trim().lowercase()
        globalPlayers.filter {
            q.isBlank() ||
                it.fullName.lowercase().contains(q) ||
                it.nationality.lowercase().contains(q) ||
                it.teamName.lowercase().contains(q)
        }.take(10)
    }

    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Connect Existing Global Player", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                teams.forEach { tm ->
                    FilterChip(selected = selectedTeam.id == tm.id, onClick = { selectedTeam = tm }, label = { Text(tm.shortName) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                SquadRole.entries.forEach { sr ->
                    FilterChip(selected = selectedRole == sr.name, onClick = { selectedRole = sr.name }, label = { Text(sr.label) })
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                label = { Text("Search player name, country, or club") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (filtered.isEmpty()) {
                Text("No global players match. Use \"Register New Player\" to create one.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                filtered.forEach { gp ->
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${gp.fullName} (#${gp.shirtNumber} ${gp.position})", style = MaterialTheme.typography.titleSmall)
                                Text("${gp.nationality.ifBlank { "Intl" }} · Career: ${gp.careerGoals}G", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(enabled = !isBusy, onClick = { onLink(selectedTeam, gp, gp.shirtNumber.toInt(), selectedRole) }) {
                                Text("Add")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegisterNewGlobalPlayerPanel(
    teams: List<TournamentTeamDoc>,
    isBusy: Boolean,
    onCreate: (TournamentTeamDoc, String, String, String, String, Int, String, Int, String, String) -> Unit
) {
    var selectedTeam by remember(teams) { mutableStateOf(teams.first()) }
    var name by remember { mutableStateOf("") }
    var photo by remember { mutableStateOf("") }
    var nat by remember { mutableStateOf("") }
    var pos by remember { mutableStateOf("FWD") }
    var num by remember { mutableStateOf("9") }
    var dob by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("22") }
    var bio by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("STARTING_XI") }

    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Register Global Player & Add to Squad", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                teams.forEach { tm ->
                    FilterChip(selected = selectedTeam.id == tm.id, onClick = { selectedTeam = tm }, label = { Text(tm.shortName) })
                }
            }
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nat, onValueChange = { nat = it }, label = { Text("Nationality") }, singleLine = true, modifier = Modifier.weight(1.4f))
                OutlinedTextField(value = num, onValueChange = { num = it }, label = { Text("#") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.7f))
                OutlinedTextField(value = age, onValueChange = { age = it }, label = { Text("Age") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.8f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("GK", "DEF", "MID", "FWD").forEach { p ->
                    FilterChip(selected = pos == p, onClick = { pos = p }, label = { Text(p) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                SquadRole.entries.forEach { sr ->
                    FilterChip(selected = role == sr.name, onClick = { role = sr.name }, label = { Text(sr.label) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("DOB (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = photo, onValueChange = { photo = it }, label = { Text("Photo URL") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (name.trim().length >= 2) {
                        onCreate(selectedTeam, name, photo, nat, pos, num.toIntOrNull() ?: 10, dob, age.toIntOrNull() ?: 22, bio, role)
                        name = ""; nat = ""; dob = ""; photo = ""; bio = ""
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Create & Register Player") }
        }
    }
}
