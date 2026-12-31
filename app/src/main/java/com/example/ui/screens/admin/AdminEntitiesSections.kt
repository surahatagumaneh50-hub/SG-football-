package com.example.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.data.remote.SgFootballRepository
import com.example.ui.components.EditMatchDetailsDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CompetitionDoc
import com.example.data.model.RefereeDoc
import com.example.data.model.TournamentDoc
import com.example.data.model.TournamentFormat
import com.example.data.model.TournamentMatchDoc
import com.example.data.model.TournamentPlayerDoc
import com.example.data.model.TournamentStatus
import com.example.data.model.TournamentTeamDoc
import com.example.domain.TournamentEngine
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow

@Composable
fun AdminTournamentsSection(
    tournaments: List<TournamentDoc>,
    selectedTournamentId: String?,
    searchQuery: String,
    onSelect: (String) -> Unit,
    onCreateQuick: (String, String, String, String) -> Unit,
    onUpdateStatus: (TournamentDoc, String) -> Unit,
    onDelete: (TournamentDoc) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("International") }
    var fmt by remember { mutableStateOf(TournamentFormat.LEAGUE.name) }
    var confirmDelete by remember { mutableStateOf<TournamentDoc?>(null) }

    if (confirmDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete Tournament?") },
            text = { Text("Delete '${confirmDelete?.name}'? This action is recorded in audit logs.") },
            confirmButton = {
                Button(colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed, contentColor = Color.White), onClick = {
                    onDelete(confirmDelete!!); confirmDelete = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } }
        )
    }

    val filtered = remember(tournaments, searchQuery) {
        if (searchQuery.isBlank()) tournaments else tournaments.filter { it.name.contains(searchQuery, true) || it.country.contains(searchQuery, true) }
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { AdminSectionHeader("Tournament Management", "Create, publish, suspend, archive & oversee all formats") }
        item {
            AdminCard {
                Text("Quick Create Tournament", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tournament Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Short Code") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TournamentFormat.entries) { f ->
                        FilterChip(selected = fmt == f.name, onClick = { fmt = f.name }, label = { Text(f.title) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onCreateQuick(name, code, fmt, country); name = ""; code = "" }, enabled = name.trim().length >= 2, modifier = Modifier.fillMaxWidth()) {
                    Text("+ Create Tournament")
                }
            }
        }
        items(filtered, key = { it.id }) { t ->
            val selected = t.id == selectedTournamentId
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val isLiveUrl = t.visibility == "PUBLIC" && t.livePreviewEnabled
            AdminCard(borderColor = if (selected) SgPrimaryBlue else SgBorder) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                        Text("${TournamentFormat.fromRaw(t.format).title} · ${t.country} · ${t.season}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (isLiveUrl) {
                            AdminStatusPill("LIVE URL", SgPrimaryBlue)
                        }
                        AdminStatusPill(t.status, when (t.status) { "ACTIVE", "PUBLISHED" -> SgSuccessGreen; "SUSPENDED" -> SgLiveRed; else -> SgWarningYellow })
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { OutlinedButton(onClick = { onSelect(t.id) }) { Text(if (selected) "Active ✓" else "Select") } }
                    item {
                        OutlinedButton(onClick = { shareLivePreviewUrl(ctx, t, t.buildLivePreviewUrl()) }) {
                            Text("Share URL")
                        }
                    }
                    items(listOf(TournamentStatus.PUBLISHED, TournamentStatus.ACTIVE, TournamentStatus.SUSPENDED, TournamentStatus.ARCHIVED)) { st ->
                        TextButton(onClick = { onUpdateStatus(t, st.name) }) { Text(st.label) }
                    }
                    item { TextButton(onClick = { confirmDelete = t }) { Text("Delete", color = SgLiveRed) } }
                }
            }
        }
    }
}

@Composable
fun AdminMatchesSection(
    teams: List<TournamentTeamDoc>,
    matches: List<TournamentMatchDoc>,
    isBusy: Boolean = false,
    onGenerateFixtures: () -> Unit,
    onScheduleMatch: (TournamentTeamDoc, TournamentTeamDoc, String, Int, String, String, String, String) -> Unit,
    onUpdateMatchDetails: (TournamentMatchDoc, SgFootballRepository.MatchDetailsUpdate, () -> Unit) -> Unit = { _, _, cb -> cb() },
    onDeleteMatch: (TournamentMatchDoc, () -> Unit) -> Unit = { _, cb -> cb() },
    onOpenLive: (String) -> Unit
) {
    var roundName by remember { mutableStateOf("Matchday 1") }
    var date by remember { mutableStateOf("2026-12-28") }
    var time by remember { mutableStateOf("19:00") }
    var venue by remember { mutableStateOf("") }
    var ref by remember { mutableStateOf("") }
    var homeIdx by remember { mutableStateOf(0) }
    var awayIdx by remember { mutableStateOf(1) }
    var editingMatchId by remember { mutableStateOf<String?>(null) }

    editingMatchId?.let { targetId ->
        val m = matches.firstOrNull { it.id == targetId }
        if (m != null) {
            EditMatchDetailsDialog(
                match = m,
                teams = teams,
                allMatches = matches,
                isBusy = isBusy,
                onDismiss = { editingMatchId = null },
                onSave = { upd -> onUpdateMatchDetails(m, upd) { editingMatchId = null } },
                onDelete = { onDeleteMatch(m) { editingMatchId = null } }
            )
        } else {
            editingMatchId = null
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AdminSectionHeader("Matches Administration", "Bulk fixture generation & manual scheduling (duplicate-safe)", trailing = {
                Button(onClick = onGenerateFixtures, enabled = teams.size >= 2) { Text("Auto-Generate") }
            })
        }
        if (teams.size >= 2) {
            item {
                AdminCard {
                    Text("Schedule Manual Fixture", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                    Spacer(Modifier.height(6.dp))
                    Text("Home: ${teams.getOrNull(homeIdx)?.name ?: "—"} vs Away: ${teams.getOrNull(awayIdx)?.name ?: "—"}", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(teams.indices.toList()) { i -> FilterChip(selected = homeIdx == i, onClick = { homeIdx = i }, label = { Text("H: ${teams[i].shortName}") }) }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(teams.indices.toList()) { i -> FilterChip(selected = awayIdx == i, onClick = { awayIdx = i }, label = { Text("A: ${teams[i].shortName}") }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = roundName, onValueChange = { roundName = it }, label = { Text("Round") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = venue, onValueChange = { venue = it }, label = { Text("Stadium") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = ref, onValueChange = { ref = it }, label = { Text("Referee") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        enabled = homeIdx != awayIdx,
                        onClick = { onScheduleMatch(teams[homeIdx], teams[awayIdx], roundName, 1, date, time, venue, ref) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Schedule Match") }
                }
            }
        }
        items(matches, key = { it.id }) { m ->
            val clockSnap = com.example.ui.components.rememberMatchClockSnapshot(m)
            AdminCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${m.homeTeamName} ${m.homeScore}-${m.awayScore} ${m.awayTeamName}", style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                        Text("${m.roundName} · ${m.kickoffDate} ${m.kickoffTime} · ${m.venue.ifBlank { "Venue TBD" }} · Ref: ${m.referee.ifBlank { "TBD" }}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    }
                    com.example.ui.components.LiveClockBadge(snapshot = clockSnap, compact = true)
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { editingMatchId = m.id },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Edit")
                    }
                    Button(
                        onClick = { onOpenLive(m.id) },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Live Console")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminCompetitionsSection(
    competitions: List<CompetitionDoc>,
    onAdd: (String, String, String, String, String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var shortName by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("Europe") }
    var format by remember { mutableStateOf("League") }
    var featured by remember { mutableStateOf(false) }

    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { AdminSectionHeader("Competitions Registry", "Manage global leagues & featured competitions") }
        item {
            AdminCard {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Competition Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = shortName, onValueChange = { shortName = it }, label = { Text("Short") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Region") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = format, onValueChange = { format = it }, label = { Text("Format") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Feature on Homepage", color = SgTextMain)
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }
                Button(onClick = { onAdd(name, shortName, country, "2026/27", format, featured); name = ""; shortName = "" }, enabled = name.length >= 2 && shortName.length >= 2, modifier = Modifier.fillMaxWidth()) { Text("Add Competition") }
            }
        }
        items(competitions, key = { it.id }) { c ->
            AdminCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(c.name, style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                        Text("${c.shortName} · ${c.country} · ${c.formatLabel} · ${c.season}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    }
                    AdminStatusPill(if (c.featuredFlag) "FEATURED" else c.status, if (c.featuredFlag) SgWarningYellow else SgSuccessGreen)
                }
            }
        }
    }
}

@Composable
fun AdminTeamsSection(
    teams: List<TournamentTeamDoc>,
    globalTeams: List<com.example.data.model.GlobalTeamDoc> = emptyList(),
    onAddTeam: (String, String, String, String, String, String, String) -> Unit,
    onOpenTeam: (teamId: String, teamName: String) -> Unit = { _, _ -> },
    onManageTeam: (teamId: String, teamName: String) -> Unit = { _, _ -> }
) {
    var name by remember { mutableStateOf("") }
    var shortName by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("A") }
    var coach by remember { mutableStateOf("") }
    var stadium by remember { mutableStateOf("") }
    val registeredNames = remember(teams) { teams.map { it.name.lowercase() }.toSet() }
    val availableGlobal = remember(globalTeams, registeredNames) {
        globalTeams.filter { it.isActive && it.name.lowercase() !in registeredNames }
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { AdminSectionHeader("Team Management", "Connected to global registry · ${globalTeams.size} global teams · ${teams.size} in tournament") }
        if (availableGlobal.isNotEmpty()) {
            item {
                AdminCard {
                    Text("Quick-Add from Global Teams", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                    Spacer(Modifier.height(6.dp))
                    availableGlobal.take(8).forEach { gt ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("${gt.name} (${gt.shortName})", style = MaterialTheme.typography.bodyMedium, color = SgTextMain)
                                Text(gt.country.ifBlank { "Global" }, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                            }
                            TextButton(
                                onClick = {
                                    onAddTeam(
                                        gt.name,
                                        gt.shortName,
                                        gt.country.ifBlank { "International" },
                                        group,
                                        gt.managerName,
                                        gt.stadium,
                                        gt.primaryColorHex.ifBlank { "#00A8FF" }
                                    )
                                }
                            ) { Text("+ Add") }
                        }
                    }
                }
            }
        }
        item {
            AdminCard {
                Text("Or Register New Global + Tournament Team", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Team Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = shortName, onValueChange = { shortName = it }, label = { Text("Code (3-8)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = group, onValueChange = { group = it }, label = { Text("Group") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = coach, onValueChange = { coach = it }, label = { Text("Coach") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = stadium, onValueChange = { stadium = it }, label = { Text("Stadium") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onAddTeam(name, shortName, "International", group, coach, stadium, "#00A8FF"); name = ""; shortName = ""; coach = ""; stadium = "" }, enabled = name.length >= 2 && shortName.length >= 2, modifier = Modifier.fillMaxWidth()) { Text("+ Register Team (Global & Tournament)") }
            }
        }
        items(teams, key = { it.id }) { tm ->
            AdminCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${tm.name} (${tm.shortName})", style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                        Text("Group ${tm.groupName.ifBlank { "-" }} · Coach: ${tm.coachName.ifBlank { "TBD" }} · ${tm.stadium.ifBlank { "TBD" }}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onManageTeam(tm.globalTeamId.ifBlank { tm.id }, tm.name) }) { Text("Manage") }
                        TextButton(onClick = { onOpenTeam(tm.globalTeamId.ifBlank { tm.id }, tm.name) }) { Text("Profile") }
                        AdminStatusPill(if (tm.verified) "VERIFIED" else "LINKED", SgSuccessGreen)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPlayersSection(
    teams: List<TournamentTeamDoc>,
    players: List<TournamentPlayerDoc>,
    onAddPlayer: (TournamentTeamDoc, String, String, String, Int, Int) -> Unit,
    onUpdateStats: (TournamentPlayerDoc, Int, Int, Int, Int, Int, Int, Int, Double) -> Unit,
    onOpenPlayer: (playerId: String, playerName: String) -> Unit = { _, _ -> }
) {
    var teamIdx by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf("") }
    var pos by remember { mutableStateOf("FWD") }
    var shirt by remember { mutableStateOf("9") }
    var age by remember { mutableStateOf("23") }
    var editing by remember { mutableStateOf<TournamentPlayerDoc?>(null) }

    if (editing != null) {
        val p = editing!!
        var g by remember { mutableStateOf(p.goals.toString()) }
        var a by remember { mutableStateOf(p.assists.toString()) }
        var apps by remember { mutableStateOf(p.appearances.toString()) }
        var r by remember { mutableStateOf(p.rating.toString()) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Audit Stats: ${p.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = g, onValueChange = { g = it.filter(Char::isDigit) }, label = { Text("Goals") }, singleLine = true)
                    OutlinedTextField(value = a, onValueChange = { a = it.filter(Char::isDigit) }, label = { Text("Assists") }, singleLine = true)
                    OutlinedTextField(value = apps, onValueChange = { apps = it.filter(Char::isDigit) }, label = { Text("Appearances") }, singleLine = true)
                    OutlinedTextField(value = r, onValueChange = { r = it }, label = { Text("Rating (0-10)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateStats(p, g.toIntOrNull() ?: 0, a.toIntOrNull() ?: 0, apps.toIntOrNull() ?: 0, p.yellowCards.toInt(), p.redCards.toInt(), p.cleanSheets.toInt(), p.saves.toInt(), r.toDoubleOrNull() ?: 7.0)
                    editing = null
                }) { Text("Save Verified Stats") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { AdminSectionHeader("Player Administration", "Squad registration & audited stat corrections") }
        if (teams.isNotEmpty()) {
            item {
                AdminCard {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(teams.indices.toList()) { i -> FilterChip(selected = teamIdx == i, onClick = { teamIdx = i }, label = { Text(teams[i].shortName) }) }
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("GK", "DEF", "MID", "FWD").forEach { p -> FilterChip(selected = pos == p, onClick = { pos = p }, label = { Text(p) }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = shirt, onValueChange = { shirt = it.filter(Char::isDigit) }, label = { Text("Shirt #") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = age, onValueChange = { age = it.filter(Char::isDigit) }, label = { Text("Age") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { onAddPlayer(teams[teamIdx], name, "International", pos, shirt.toIntOrNull() ?: 10, age.toIntOrNull() ?: 22); name = "" }, enabled = name.length >= 2, modifier = Modifier.fillMaxWidth()) { Text("+ Register Player") }
                }
            }
        }
        items(players, key = { it.id }) { p ->
            AdminCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("#${p.shirtNumber} ${p.fullName} (${p.position})", style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                        Text("${p.teamName} · G:${p.goals} A:${p.assists} Pen:${p.penalties} YC:${p.yellowCards} RC:${p.redCards} Rt:${p.rating}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    }
                    Row {
                        TextButton(onClick = { onOpenPlayer(p.globalPlayerId.ifBlank { p.id }, p.fullName) }) { Text("Profile") }
                        TextButton(onClick = { editing = p }) { Text("Edit Stats") }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminRefereesSection(
    referees: List<RefereeDoc>,
    onAddReferee: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var nat by remember { mutableStateOf("") }
    var license by remember { mutableStateOf("FIFA International") }
    var status by remember { mutableStateOf("AVAILABLE") }

    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { AdminSectionHeader("Referee Management", "Register match officials, licenses & availability") }
        item {
            AdminCard {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Referee Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nat, onValueChange = { nat = it }, label = { Text("Nationality") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = license, onValueChange = { license = it }, label = { Text("License") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("AVAILABLE", "ASSIGNED", "UNAVAILABLE").forEach { s -> FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s) }) }
                }
                Button(onClick = { onAddReferee(name, nat, license, status); name = "" }, enabled = name.length >= 2, modifier = Modifier.fillMaxWidth()) { Text("+ Register Referee") }
            }
        }
        items(referees, key = { it.id }) { r ->
            AdminCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(r.fullName, style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                        Text("${r.nationality.ifBlank { "Global" }} · ${r.licenseLevel} · Matches: ${r.matchCount}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    }
                    AdminStatusPill(r.status, if (r.status == "AVAILABLE") SgSuccessGreen else SgWarningYellow)
                }
            }
        }
    }
}

@Composable
fun AdminStandingsSection(
    tournament: TournamentDoc?,
    teams: List<TournamentTeamDoc>,
    matches: List<TournamentMatchDoc>
) {
    val rows = remember(tournament, teams, matches) {
        if (tournament != null) {
            TournamentEngine.calculateStandings(
                teams = teams,
                matches = matches,
                winPoints = tournament.winPoints.toInt(),
                drawPoints = tournament.drawPoints.toInt(),
                lossPoints = tournament.lossPoints.toInt()
            )
        } else emptyList()
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { AdminSectionHeader("Standings Control", "Auto-calculated from confirmed match results (real-time)") }
        if (rows.isEmpty()) {
            item { AdminCard { Text("No standings data yet. Add teams and record finished matches.", color = SgTextSecondary) } }
        } else {
            item {
                AdminCard {
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                        Text("#  Team", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                        Text("P  W  D  L  GD  PTS", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                    }
                    HorizontalDivider(color = SgBorder)
                    rows.forEach { r ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${r.position}  ${r.teamName}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = SgTextMain)
                            Text("${r.played}  ${r.wins}  ${r.draws}  ${r.losses}  ${if (r.goalDifference > 0) "+" else ""}${r.goalDifference}  ${r.points}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                        }
                        HorizontalDivider(color = SgBorder.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}

@Composable
fun AdminStatisticsSection(players: List<TournamentPlayerDoc>) {
    var board by remember { mutableStateOf("SCORERS") }
    val sorted = remember(players, board) {
        when (board) {
            "ASSISTS" -> players.sortedByDescending { it.assists }
            "GA" -> players.sortedByDescending { it.goals + it.assists }
            "RATINGS" -> players.sortedByDescending { it.rating }
            "CARDS" -> players.sortedByDescending { it.yellowCards + it.redCards * 2 }
            else -> players.sortedByDescending { it.goals }
        }
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AdminSectionHeader("Statistics & Leaderboards", "Official verified tournament player leaderboards")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("SCORERS" to "Top Scorers", "ASSISTS" to "Assists", "GA" to "Goals+Assists", "RATINGS" to "Ratings", "CARDS" to "Discipline")) { (k, lbl) ->
                    FilterChip(selected = board == k, onClick = { board = k }, label = { Text(lbl) })
                }
            }
        }
        items(sorted.take(25), key = { it.id }) { p ->
            AdminCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("${p.fullName} (${p.position})", style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                        Text("${p.teamName} · Apps: ${p.appearances}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    }
                    Text(
                        when (board) {
                            "ASSISTS" -> "${p.assists} A"
                            "GA" -> "${p.goals + p.assists} G+A"
                            "RATINGS" -> String.format("%.1f", p.rating)
                            "CARDS" -> "${p.yellowCards}Y / ${p.redCards}R"
                            else -> "${p.goals} G"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = SgPrimaryBlue
                    )
                }
            }
        }
    }
}
