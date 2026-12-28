package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.foundation.layout.size
import com.example.data.remote.SgFootballRepository
import com.example.ui.components.EditMatchDetailsDialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminRole
import com.example.data.model.AuditLogDoc
import com.example.data.model.EligibilityStatus
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.MatchStatus
import com.example.data.model.RegistrationStatus
import com.example.data.model.SquadRole
import com.example.data.model.TournamentDoc
import com.example.data.model.TournamentMatchDoc
import com.example.data.model.TournamentPermission
import com.example.data.model.TournamentPlayerDoc
import com.example.data.model.TournamentStatus
import com.example.data.model.TournamentTeamDoc
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@Composable
fun TournamentAdminScreen(
    tournament: TournamentDoc,
    teams: List<TournamentTeamDoc>,
    players: List<TournamentPlayerDoc>,
    matches: List<TournamentMatchDoc>,
    auditLogs: List<AuditLogDoc>,
    globalTeams: List<GlobalTeamDoc>,
    globalPlayers: List<GlobalPlayerDoc>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCreateGlobalTeamAndRegister: (
        name: String, shortName: String, logoUrl: String, country: String, city: String,
        description: String, email: String, contact: String, managerName: String,
        stadium: String, primaryHex: String, secondaryHex: String, groupName: String
    ) -> Unit,
    onLinkExistingTeam: (GlobalTeamDoc, groupName: String, linkSquad: Boolean) -> Unit,
    onBulkImportTeams: (String) -> Unit,
    onRemoveTeamFromTournament: (TournamentTeamDoc) -> Unit,
    onCreateGlobalPlayerAndRegister: (
        team: TournamentTeamDoc, name: String, photoUrl: String, nationality: String,
        pos: String, number: Int, dob: String, age: Int, bio: String, squadRole: String
    ) -> Unit,
    onLinkExistingPlayer: (TournamentTeamDoc, GlobalPlayerDoc, Int, String) -> Unit,
    onUpdateTournamentPlayerSquad: (TournamentPlayerDoc, Int, String, String, String, String) -> Unit,
    onRemovePlayerFromSquad: (TournamentPlayerDoc) -> Unit,
    onUpdatePlayerStats: (TournamentPlayerDoc, Int, Int, Int, Int, Int, Int, Int, Double) -> Unit,
    onGenerateFixtures: () -> Unit,
    onUpdateMatchResult: (TournamentMatchDoc, Int, Int, String, Int, String) -> Unit,
    onUpdateMatchDetails: (TournamentMatchDoc, SgFootballRepository.MatchDetailsUpdate, () -> Unit) -> Unit = { _, _, cb -> cb() },
    onDeleteMatch: (TournamentMatchDoc, () -> Unit) -> Unit = { _, cb -> cb() },
    onMatchControl: (TournamentMatchDoc, com.example.domain.MatchControlAction) -> Unit = { _, _ -> },
    onSetStoppage: (TournamentMatchDoc, Int) -> Unit = { _, _ -> },
    onQuickGoal: (TournamentMatchDoc, com.example.ui.components.QuickGoalSubmission) -> Unit = { _, _ -> },
    observeMatchLineups: (String) -> Flow<List<com.example.data.model.MatchLineupDoc>> = { flowOf(emptyList()) },
    observeMatchLineupPlayers: (String) -> Flow<List<com.example.data.model.LineupPlayerDoc>> = { flowOf(emptyList()) },
    observeMatchSubstitutions: (String) -> Flow<List<com.example.data.model.MatchSubstitutionDoc>> = { flowOf(emptyList()) },
    onSaveLineup: (
        TournamentMatchDoc,
        com.example.ui.components.LineupSaveSubmission,
        com.example.data.model.MatchLineupDoc?,
        List<com.example.data.model.LineupPlayerDoc>
    ) -> Unit = { _, _, _, _ -> },
    onAddNewPlayerFromLineup: (
        com.example.ui.components.NewPlayerFromLineupRequest,
        (TournamentPlayerDoc) -> Unit
    ) -> Unit = { _, _ -> },
    onExecuteSubstitution: (TournamentMatchDoc, com.example.ui.components.LiveSubstitutionSubmission) -> Unit = { _, _ -> },
    onLiveFormationChange: (
        TournamentMatchDoc,
        com.example.data.model.MatchLineupDoc,
        List<com.example.data.model.LineupPlayerDoc>,
        String,
        Int
    ) -> Unit = { _, _, _, _, _ -> },
    onLiveCaptainChange: (
        TournamentMatchDoc,
        com.example.data.model.MatchLineupDoc,
        List<com.example.data.model.LineupPlayerDoc>,
        com.example.data.model.LineupPlayerDoc,
        Int
    ) -> Unit = { _, _, _, _, _ -> },
    onPublishNews: (title: String, summary: String, content: String, category: String) -> Unit,
    onAddMedia: (title: String, desc: String, type: String, category: String, url: String, album: String) -> Unit,
    onUpdateAdminPermissions: (uid: String, role: String, permissions: List<String>) -> Unit,
    onRevokeAdmin: (uid: String) -> Unit,
    onUpdateRequirePlayerApproval: (Boolean) -> Unit,
    onUpdateStatus: (String) -> Unit,
    onUpdateLivePreview: (enabled: Boolean, streamUrl: String, message: String, slug: String) -> Unit = { _, _, _, _ -> },
    onDeleteTournament: () -> Unit,
    onOpenTeam: (teamId: String, teamName: String) -> Unit = { _, _ -> },
    onOpenPlayer: (playerId: String, playerName: String) -> Unit = { _, _ -> },
    onRequestGlobalTeamRegistration: ((GlobalTeamDoc, message: String, code: String) -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    val context = androidx.compose.ui.platform.LocalContext.current
    val tabs = listOf("Live & Share", "Fixtures", "Teams", "Players", "Roles", "News/Media", "Audit", "Settings")
    var selectedTab by remember { mutableIntStateOf(0) }
    var showLiveViewerPreview by remember { mutableStateOf(false) }
    var showLiveQr by remember { mutableStateOf(false) }
    var showRequestGlobalTeamDialog by remember { mutableStateOf(false) }
    var teamMode by remember { mutableStateOf("EXISTING") }
    var playerMode by remember { mutableStateOf("EXISTING") }
    var editingMatch by remember { mutableStateOf<TournamentMatchDoc?>(null) }
    var editingMatchDetailsId by remember { mutableStateOf<String?>(null) }
    var editingSquadPlayer by remember { mutableStateOf<TournamentPlayerDoc?>(null) }
    var teamToRemove by remember { mutableStateOf<Pair<TournamentTeamDoc, Int>?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (showRequestGlobalTeamDialog && onRequestGlobalTeamRegistration != null) {
        com.example.ui.screens.team.RequestTeamRegistrationDialog(
            tournament = tournament,
            globalTeams = globalTeams,
            alreadyRegisteredTeamIds = teams.map { it.globalTeamId.ifBlank { it.id } }.toSet(),
            onDismiss = { showRequestGlobalTeamDialog = false },
            onSubmitRequest = { team, msg, code -> onRequestGlobalTeamRegistration(team, msg, code) },
            onRequestNewTeamFallback = { teamMode = "NEW" }
        )
    }

    if (showLiveViewerPreview) {
        com.example.ui.screens.admin.TournamentViewerPreviewDialog(
            tournament = tournament,
            teams = teams,
            matches = matches,
            onDismiss = { showLiveViewerPreview = false },
            onShare = { com.example.ui.screens.admin.shareLivePreviewUrl(context, tournament, tournament.buildLivePreviewUrl()) },
            onOpenBrowser = { com.example.ui.screens.admin.openLivePreviewInBrowser(context, tournament.buildLivePreviewUrl()) }
        )
    }

    if (showLiveQr) {
        val url = tournament.buildLivePreviewUrl()
        AlertDialog(
            onDismissRequest = { showLiveQr = false },
            title = { Text("Scan to Watch Live") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    DeterministicQrGraphic(seed = url)
                    Spacer(Modifier.height(8.dp))
                    Text(url, style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue, maxLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = { com.example.ui.screens.admin.copyLivePreviewUrl(context, url); showLiveQr = false }) { Text("Copy URL") }
            },
            dismissButton = { TextButton(onClick = { showLiveQr = false }) { Text("Close") } }
        )
    }

    editingMatchDetailsId?.let { targetId ->
        val m = matches.firstOrNull { it.id == targetId }
        if (m != null) {
            EditMatchDetailsDialog(
                match = m,
                teams = teams,
                allMatches = matches,
                isBusy = isBusy,
                onDismiss = { editingMatchDetailsId = null },
                onSave = { upd -> onUpdateMatchDetails(m, upd) { editingMatchDetailsId = null } },
                onDelete = { onDeleteMatch(m) { editingMatchDetailsId = null } }
            )
        } else {
            editingMatchDetailsId = null
        }
    }

    if (teamToRemove != null) {
        val (tm, playedCount) = teamToRemove!!
        AlertDialog(
            onDismissRequest = { teamToRemove = null },
            title = { Text("Remove ${tm.name}?") },
            text = {
                Text(
                    if (playedCount > 0) {
                        "Warning: ${tm.name} has already played $playedCount finished match(es). Removing them marks them as Withdrawn to keep standings history intact. Global team and player profiles are NEVER deleted."
                    } else {
                        "Remove ${tm.name} from ${tournament.name}? Their global SG Football team profile and player careers will remain untouched for other tournaments."
                    }
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed),
                    onClick = { onRemoveTeamFromTournament(tm); teamToRemove = null }
                ) { Text(if (playedCount > 0) "Withdraw Team" else "Remove") }
            },
            dismissButton = { TextButton(onClick = { teamToRemove = null }) { Text("Cancel") } }
        )
    }

    if (editingSquadPlayer != null) {
        val p = editingSquadPlayer!!
        var shirt by remember(p.id) { mutableStateOf(p.shirtNumber.toString()) }
        var pos by remember(p.id) { mutableStateOf(p.position) }
        var role by remember(p.id) { mutableStateOf(p.squadRole) }
        var eligibility by remember(p.id) { mutableStateOf(p.eligibilityStatus) }
        var approval by remember(p.id) { mutableStateOf(p.registrationStatus) }
        AlertDialog(
            onDismissRequest = { editingSquadPlayer = null },
            title = { Text("Squad: ${p.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = shirt, onValueChange = { shirt = it }, label = { Text("Shirt #") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    Text("Position", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("GK", "DEF", "MID", "FWD").forEach { item ->
                            FilterChip(selected = pos == item, onClick = { pos = item }, label = { Text(item) })
                        }
                    }
                    Text("Squad Role", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        SquadRole.entries.forEach { sr ->
                            FilterChip(selected = role == sr.name, onClick = { role = sr.name }, label = { Text(sr.label) })
                        }
                    }
                    Text("Eligibility", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        EligibilityStatus.entries.forEach { el ->
                            FilterChip(selected = eligibility == el.name, onClick = { eligibility = el.name }, label = { Text(el.label) })
                        }
                    }
                    Text("Registration Approval", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        RegistrationStatus.entries.forEach { rg ->
                            FilterChip(selected = approval == rg.name, onClick = { approval = rg.name }, label = { Text(rg.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateTournamentPlayerSquad(p, shirt.toIntOrNull() ?: p.shirtNumber.toInt(), pos, role, eligibility, approval)
                    editingSquadPlayer = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingSquadPlayer = null }) { Text("Cancel") } }
        )
    }

    if (editingMatch != null) {
        val m = matches.firstOrNull { it.id == editingMatch!!.id } ?: editingMatch!!
        val liveClock = com.example.ui.components.rememberMatchClockSnapshot(m)
        var hs by remember(m.id, m.homeScore) { mutableStateOf(m.homeScore.toString()) }
        var ascore by remember(m.id, m.awayScore) { mutableStateOf(m.awayScore.toString()) }
        var minute by remember(m.id) { mutableStateOf(liveClock.minuteForEvent.toString()) }
        var status by remember(m.id, m.status) { mutableStateOf(m.status) }
        var notes by remember(m.id) { mutableStateOf(m.notes) }
        var stoppageInput by remember(m.id, m.stoppageTime) { mutableStateOf(m.stoppageTime.toString()) }
        var quickGoalSide by remember(m.id) { mutableStateOf<String?>(null) }
        var showLineupBuilder by remember(m.id) { mutableStateOf(false) }
        var showSubstitutionDialog by remember(m.id) { mutableStateOf(false) }

        val matchLineups by remember(m.id) { observeMatchLineups(m.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
        val matchLineupPlayers by remember(m.id) { observeMatchLineupPlayers(m.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
        val matchSubstitutions by remember(m.id) { observeMatchSubstitutions(m.id) }.collectAsStateWithLifecycle(initialValue = emptyList())

        if (quickGoalSide != null) {
            com.example.ui.components.QuickGoalEntryDialog(
                match = m,
                teamSide = quickGoalSide!!,
                players = players,
                onDismiss = { quickGoalSide = null },
                onConfirm = { sub ->
                    onQuickGoal(m, sub)
                    quickGoalSide = null
                }
            )
        }

        if (showLineupBuilder) {
            com.example.ui.components.LineupBuilderDialog(
                match = m,
                teams = teams,
                tournamentPlayers = players,
                matchLineups = matchLineups,
                matchLineupPlayers = matchLineupPlayers,
                matchSubstitutions = matchSubstitutions,
                isBusy = isBusy,
                onDismiss = { showLineupBuilder = false },
                onSaveLineup = { sub ->
                    val existing = matchLineups.firstOrNull { it.teamSide.equals(sub.teamSide, true) }
                    val existingPs = matchLineupPlayers.filter { it.teamSide.equals(sub.teamSide, true) }
                    onSaveLineup(m, sub, existing, existingPs)
                },
                onAddNewPlayer = onAddNewPlayerFromLineup,
                onLiveFormationChange = { lineup, onPitch, newFmt, min ->
                    onLiveFormationChange(m, lineup, onPitch, newFmt, min)
                },
                onLiveCaptainChange = { lineup, allPs, newCapt, min ->
                    onLiveCaptainChange(m, lineup, allPs, newCapt, min)
                },
                onExecuteSubstitution = { sub ->
                    onExecuteSubstitution(m, sub)
                }
            )
        }

        if (showSubstitutionDialog) {
            com.example.ui.components.LiveSubstitutionDialog(
                match = m,
                lineups = matchLineups,
                lineupPlayers = matchLineupPlayers,
                onDismiss = { showSubstitutionDialog = false },
                onConfirm = { sub ->
                    onExecuteSubstitution(m, sub)
                    showSubstitutionDialog = false
                }
            )
        }

        AlertDialog(
            onDismissRequest = { editingMatch = null },
            title = { Text("${m.homeShort} vs ${m.awayShort}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.ui.components.LiveScoreboardClockPanel(snapshot = liveClock)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showLineupBuilder = true },
                            enabled = !isBusy,
                            border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SgPrimaryBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("tourn_create_lineup_button")
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (matchLineups.isNotEmpty()) "LINEUP" else "CREATE LINEUP", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                editingMatch = null
                                editingMatchDetailsId = m.id
                            },
                            enabled = !isBusy,
                            border = BorderStroke(1.dp, SgWarningYellow.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SgWarningYellow),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("tourn_edit_match_details_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("EDIT DETAILS", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                        if (m.status == "LIVE") {
                            Button(
                                onClick = { showSubstitutionDialog = true },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("tourn_substitution_button")
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("SUB", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (m.status == "LIVE") {
                        com.example.ui.components.QuickGoalButtonsRow(
                            match = m,
                            enabled = !isBusy,
                            onGoalHome = { quickGoalSide = "HOME" },
                            onGoalAway = { quickGoalSide = "AWAY" }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        when (m.status) {
                            "SCHEDULED", "POSTPONED" -> {
                                Button(
                                    onClick = { onMatchControl(m, com.example.domain.MatchControlAction.START_MATCH) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001A0C))
                                ) { Text("START MATCH") }
                            }
                            "LIVE" -> {
                                if (m.pausedFlag) {
                                    if (m.matchPhase == "HALF_TIME") {
                                        Button(
                                            onClick = { onMatchControl(m, com.example.domain.MatchControlAction.START_SECOND_HALF) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001A0C))
                                        ) { Text("START 2ND HALF") }
                                    } else {
                                        Button(
                                            onClick = { onMatchControl(m, com.example.domain.MatchControlAction.RESUME_MATCH) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001A0C))
                                        ) { Text("RESUME") }
                                    }
                                } else {
                                    Button(
                                        onClick = { onMatchControl(m, com.example.domain.MatchControlAction.PAUSE_MATCH) },
                                        colors = ButtonDefaults.buttonColors(containerColor = SgWarningYellow, contentColor = Color(0xFF1A1400))
                                    ) { Text("PAUSE") }
                                    if (m.matchPhase == "FIRST_HALF") {
                                        Button(
                                            onClick = { onMatchControl(m, com.example.domain.MatchControlAction.HALF_TIME) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423))
                                        ) { Text("HALF-TIME") }
                                    }
                                }
                                Button(
                                    onClick = { onMatchControl(m, com.example.domain.MatchControlAction.CONFIRM_FULL_TIME) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed)
                                ) { Text("FULL-TIME") }
                            }
                            else -> Unit
                        }
                    }
                    if (m.status == "LIVE") {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = stoppageInput,
                                onValueChange = { stoppageInput = it },
                                label = { Text("Stoppage +min") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = { onSetStoppage(m, stoppageInput.toIntOrNull() ?: 0) }) { Text("Set") }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = hs, onValueChange = { hs = it }, label = { Text(m.homeShort) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = ascore, onValueChange = { ascore = it }, label = { Text(m.awayShort) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minute, onValueChange = { minute = it }, label = { Text("Min") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("SCHEDULED", "LIVE", "FINISHED").forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.take(5)) })
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Match Report / Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateMatchResult(m, hs.toIntOrNull() ?: 0, ascore.toIntOrNull() ?: 0, status, minute.toIntOrNull() ?: liveClock.minuteForEvent, notes)
                    editingMatch = null
                }) { Text("Save Result") }
            },
            dismissButton = { TextButton(onClick = { editingMatch = null }) { Text("Close") } }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Tournament?") },
            text = { Text("This permanently deletes ${tournament.name}. Global teams and players are preserved.") },
            confirmButton = {
                Button(colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed), onClick = { confirmDelete = false; onDeleteTournament() }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Column {
                Text("Tournament Admin", style = MaterialTheme.typography.titleLarge, color = SgWarningYellow)
                Text("${tournament.name} · ID ${tournament.id.take(8)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        ScrollableTabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.surface, contentColor = SgPrimaryBlue, edgePadding = 8.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title, maxLines = 1) })
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (selectedTab) {
                0 -> { // Live & Share
                    item {
                        com.example.ui.screens.admin.TournamentLivePreviewControlCard(
                            tournament = tournament,
                            liveMatchCount = matches.count { it.status == MatchStatus.LIVE.name },
                            isBusy = isBusy,
                            onSave = onUpdateLivePreview,
                            onPreviewInApp = { showLiveViewerPreview = true },
                            onShowQr = { showLiveQr = true }
                        )
                    }
                }
                2 -> {
                    if (onRequestGlobalTeamRegistration != null) {
                        item {
                            OutlinedButton(
                                onClick = { showRequestGlobalTeamDialog = true },
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                            ) {
                                Text("Request Existing Global Team (Owner Approval)")
                            }
                        }
                    }
                    connectedTeamsTabContent(
                        tournament = tournament,
                        teams = teams,
                        matches = matches,
                        globalTeams = globalTeams,
                        globalPlayers = globalPlayers,
                        isBusy = isBusy,
                        teamMode = teamMode,
                        onChangeMode = { teamMode = it },
                        onCreateGlobalTeamAndRegister = onCreateGlobalTeamAndRegister,
                        onLinkExistingTeam = onLinkExistingTeam,
                        onBulkImport = onBulkImportTeams,
                        onRequestRemoveTeam = { tm, played -> teamToRemove = tm to played },
                        onOpenTeam = onOpenTeam
                    )
                }
                3 -> connectedPlayersTabContent(
                    tournament = tournament,
                    teams = teams,
                    players = players,
                    globalPlayers = globalPlayers,
                    isBusy = isBusy,
                    playerMode = playerMode,
                    onChangeMode = { playerMode = it },
                    onCreateGlobalPlayer = onCreateGlobalPlayerAndRegister,
                    onLinkExistingPlayer = onLinkExistingPlayer,
                    onEditSquadPlayer = { editingSquadPlayer = it },
                    onAddGoal = { p ->
                        onUpdatePlayerStats(p, (p.goals + 1).toInt(), p.assists.toInt(), (p.appearances + 1).toInt(), p.yellowCards.toInt(), p.redCards.toInt(), p.cleanSheets.toInt(), p.saves.toInt(), p.rating)
                    },
                    onRemovePlayerFromSquad = onRemovePlayerFromSquad,
                    onOpenPlayer = onOpenPlayer
                )
                1 -> { // Fixtures
                    val activeTeamCount = teams.count { it.registrationStatus != "REMOVED" }
                    item {
                        Button(
                            onClick = onGenerateFixtures,
                            enabled = !isBusy && activeTeamCount >= 2,
                            colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("generate_fixtures_button")
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Fixtures (${tournament.format})")
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Fixtures carry global team IDs & update only this tournament's standings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(matches, key = { it.id }) { m ->
                        val clockSnap = com.example.ui.components.rememberMatchClockSnapshot(m)
                        Surface(onClick = { editingMatch = m }, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${m.homeShort} vs ${m.awayShort} (${m.roundName})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${m.kickoffDate} ${m.kickoffTime} · ${m.venue.ifBlank { "Venue TBD" }} · Ref: ${m.referee.ifBlank { "TBD" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("${m.homeScore} - ${m.awayScore}", style = MaterialTheme.typography.titleMedium, color = SgSuccessGreen)
                                }
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    com.example.ui.components.LiveClockBadge(snapshot = clockSnap, compact = true)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedButton(
                                            onClick = { editingMatchDetailsId = m.id },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit match details", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Edit")
                                        }
                                        TextButton(
                                            onClick = { editingMatch = m },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("Clock & Score", color = SgSecondaryBlue)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                4 -> { // Granular Roles & Permissions
                    item {
                        var inviteUid by remember { mutableStateOf("") }
                        var selectedRole by remember { mutableStateOf(AdminRole.TEAM_MANAGER.name) }
                        val selectedPerms = remember { mutableStateListOf("MANAGE_TEAMS", "MANAGE_PLAYERS") }
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Assign Scoped Tournament Admin", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                                Text("Permissions apply ONLY to ${tournament.name} — never other tournaments.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedTextField(value = inviteUid, onValueChange = { inviteUid = it }, label = { Text("Collaborator User UID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    AdminRole.entries.filter { it != AdminRole.TOURNAMENT_OWNER }.forEach { role ->
                                        FilterChip(
                                            selected = selectedRole == role.name,
                                            onClick = { selectedRole = role.name },
                                            label = { Text(role.displayName) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423))
                                        )
                                    }
                                }
                                Text("Granular Permissions", style = MaterialTheme.typography.labelLarge, color = SgSecondaryBlue)
                                TournamentPermission.entries.chunked(2).forEach { pair ->
                                    Row(Modifier.fillMaxWidth()) {
                                        pair.forEach { perm ->
                                            val checked = perm.name in selectedPerms
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Checkbox(
                                                    checked = checked,
                                                    onCheckedChange = {
                                                        if (it) selectedPerms.add(perm.name) else selectedPerms.remove(perm.name)
                                                    }
                                                )
                                                Text(perm.label, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                                Button(
                                    onClick = {
                                        onUpdateAdminPermissions(inviteUid, selectedRole, selectedPerms.toList())
                                        inviteUid = ""
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Save Role & Permissions") }
                            }
                        }
                    }
                    items(tournament.adminRoles.entries.toList()) { (uid, role) ->
                        val perms = tournament.adminPermissions[uid].orEmpty()
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${uid.take(14)}… · $role", style = MaterialTheme.typography.titleSmall, color = SgWarningYellow)
                                    Text(
                                        if (uid == tournament.ownerId) "Full owner access"
                                        else if (perms.isEmpty()) "Scoped role access"
                                        else perms.joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (uid != tournament.ownerId) {
                                    TextButton(onClick = { onRevokeAdmin(uid) }) {
                                        Text("Revoke", color = SgLiveRed)
                                    }
                                }
                            }
                        }
                    }
                }
                5 -> { // News & Media
                    item {
                        var nTitle by remember { mutableStateOf("") }
                        var nContent by remember { mutableStateOf("") }
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Publish Tournament News", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                                OutlinedTextField(value = nTitle, onValueChange = { nTitle = it }, label = { Text("Headline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = nContent, onValueChange = { nContent = it }, label = { Text("Article Content") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                Button(onClick = {
                                    if (nTitle.length >= 2 && nContent.length >= 2) {
                                        onPublishNews(nTitle, nContent.take(120), nContent, "Tournament News")
                                        nTitle = ""; nContent = ""
                                    }
                                }, modifier = Modifier.fillMaxWidth()) { Text("Publish Announcement") }
                            }
                        }
                    }
                    item {
                        var mTitle by remember { mutableStateOf("") }
                        var mUrl by remember { mutableStateOf("https://") }
                        var mType by remember { mutableStateOf("PHOTO") }
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Add Media Link (HTTPS)", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = mType == "PHOTO", onClick = { mType = "PHOTO" }, label = { Text("Photo") })
                                    FilterChip(selected = mType == "VIDEO", onClick = { mType = "VIDEO" }, label = { Text("Video") })
                                }
                                OutlinedTextField(value = mTitle, onValueChange = { mTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = mUrl, onValueChange = { mUrl = it }, label = { Text("HTTPS Media URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(onClick = {
                                    if (mTitle.length >= 2 && mUrl.startsWith("https://")) {
                                        onAddMedia(mTitle, "", mType, "Match Highlights", mUrl, "Official")
                                        mTitle = ""; mUrl = "https://"
                                    }
                                }, modifier = Modifier.fillMaxWidth()) { Text("Save Media Item") }
                            }
                        }
                    }
                }
                6 -> { // Audit History
                    if (auditLogs.isEmpty()) {
                        item { Text("Audit entries record automatically for every admin action.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(auditLogs, key = { it.id }) { log ->
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(log.action, style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
                                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("By ${log.actorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                7 -> { // Settings
                    item {
                        Text("Tournament Status", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            TournamentStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = tournament.status == st.name,
                                    onClick = { onUpdateStatus(st.name) },
                                    label = { Text(st.label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Require Player Approval", style = MaterialTheme.typography.titleSmall)
                                    Text("New squad registrations start as Pending until approved by tournament admins.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = tournament.requirePlayerApproval, onCheckedChange = onUpdateRequirePlayerApproval)
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        OutlinedButton(
                            onClick = { confirmDelete = true },
                            border = BorderStroke(1.dp, SgLiveRed),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SgLiveRed),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Delete Tournament")
                        }
                    }
                }
            }
        }
    }
}
