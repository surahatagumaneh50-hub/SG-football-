package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LineupPlayerDoc
import com.example.data.model.LiveEventType
import com.example.data.model.MatchEventDoc
import com.example.data.model.MatchLineupDoc
import com.example.data.model.MatchPhase
import com.example.data.model.MatchSubstitutionDoc
import com.example.data.model.PenaltyAttemptDoc
import com.example.data.model.TournamentMatchDoc
import com.example.data.model.TournamentPlayerDoc
import com.example.data.model.TournamentTeamDoc
import com.example.domain.LiveMatchEngine
import com.example.domain.MatchControlAction
import com.example.ui.components.LineupBuilderDialog
import com.example.ui.components.LineupSaveSubmission
import com.example.ui.components.LiveSubstitutionDialog
import com.example.ui.components.LiveSubstitutionSubmission
import com.example.ui.components.NewPlayerFromLineupRequest
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminLiveControlSection(
    matches: List<TournamentMatchDoc>,
    selectedMatch: TournamentMatchDoc?,
    teams: List<TournamentTeamDoc> = emptyList(),
    players: List<TournamentPlayerDoc> = emptyList(),
    events: List<MatchEventDoc>,
    lineups: List<MatchLineupDoc> = emptyList(),
    lineupPlayers: List<LineupPlayerDoc> = emptyList(),
    substitutions: List<MatchSubstitutionDoc> = emptyList(),
    isBusy: Boolean,
    onSelectMatch: (String) -> Unit,
    onAction: (MatchControlAction, String) -> Unit,
    onQuickGoal: (com.example.ui.components.QuickGoalSubmission) -> Unit = {},
    onCorrectGoal: (MatchEventDoc, String, String, String, String, LiveEventType, Int, Int, String, String) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onReverseEvent: (MatchEventDoc, String) -> Unit = { _, _ -> },
    onSetStoppage: (Int) -> Unit = {},
    onCorrectKickoff: (Int, String) -> Unit = { _, _ -> },
    onSaveOfficials: (String, String, String, String, String, String, Int, String) -> Unit,
    onSaveLineup: (LineupSaveSubmission) -> Unit = {},
    onAddNewPlayer: (NewPlayerFromLineupRequest, (TournamentPlayerDoc) -> Unit) -> Unit = { _, _ -> },
    onExecuteSubstitution: (LiveSubstitutionSubmission) -> Unit = {},
    onLiveFormationChange: (MatchLineupDoc, List<LineupPlayerDoc>, String, Int) -> Unit = { _, _, _, _ -> },
    onLiveCaptainChange: (MatchLineupDoc, List<LineupPlayerDoc>, LineupPlayerDoc, Int) -> Unit = { _, _, _, _ -> }
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var editingOfficials by remember { mutableStateOf(false) }
    var pendingConfirmAction by remember { mutableStateOf<MatchControlAction?>(null) }
    var confirmReason by remember { mutableStateOf("") }
    var showStoppageDialog by remember { mutableStateOf(false) }
    var showKickoffDialog by remember { mutableStateOf(false) }
    var quickGoalSide by remember { mutableStateOf<String?>(null) }
    var correctingGoal by remember { mutableStateOf<MatchEventDoc?>(null) }
    var reversingGoal by remember { mutableStateOf<MatchEventDoc?>(null) }
    var reverseGoalReason by remember { mutableStateOf("VAR / Operator undo") }
    var showLineupBuilder by remember { mutableStateOf(false) }
    var showSubstitutionDialog by remember { mutableStateOf(false) }

    val filtered = remember(matches, statusFilter) {
        when (statusFilter) {
            "ALL" -> matches
            "HALF_TIME" -> matches.filter { it.matchPhase == MatchPhase.HALF_TIME.name }
            else -> matches.filter { it.status == statusFilter }
        }
    }

    if (editingOfficials && selectedMatch != null) {
        OfficialsEditDialog(selectedMatch, onDismiss = { editingOfficials = false }) { v, r, a1, a2, f4, comm, min, notes ->
            onSaveOfficials(v, r, a1, a2, f4, comm, min, notes)
            editingOfficials = false
        }
    }

    if (quickGoalSide != null && selectedMatch != null) {
        com.example.ui.components.QuickGoalEntryDialog(
            match = selectedMatch,
            teamSide = quickGoalSide!!,
            players = players,
            onDismiss = { quickGoalSide = null },
            onConfirm = { sub ->
                onQuickGoal(sub)
                quickGoalSide = null
            }
        )
    }

    if (showLineupBuilder && selectedMatch != null) {
        LineupBuilderDialog(
            match = selectedMatch,
            teams = teams,
            tournamentPlayers = players,
            matchLineups = lineups,
            matchLineupPlayers = lineupPlayers,
            matchSubstitutions = substitutions,
            isBusy = isBusy,
            onDismiss = { showLineupBuilder = false },
            onSaveLineup = onSaveLineup,
            onAddNewPlayer = onAddNewPlayer,
            onLiveFormationChange = onLiveFormationChange,
            onLiveCaptainChange = onLiveCaptainChange,
            onExecuteSubstitution = onExecuteSubstitution
        )
    }

    if (showSubstitutionDialog && selectedMatch != null) {
        LiveSubstitutionDialog(
            match = selectedMatch,
            lineups = lineups,
            lineupPlayers = lineupPlayers,
            onDismiss = { showSubstitutionDialog = false },
            onConfirm = { sub ->
                onExecuteSubstitution(sub)
                showSubstitutionDialog = false
            }
        )
    }

    if (correctingGoal != null && selectedMatch != null) {
        com.example.ui.components.GoalCorrectionDialog(
            event = correctingGoal!!,
            match = selectedMatch,
            players = players,
            onDismiss = { correctingGoal = null },
            onSave = { sId, sName, aId, aName, gType, min, ext, desc, reason ->
                onCorrectGoal(correctingGoal!!, sId, sName, aId, aName, gType, min, ext, desc, reason)
                correctingGoal = null
            }
        )
    }

    if (reversingGoal != null) {
        AlertDialog(
            onDismissRequest = { reversingGoal = null },
            title = { Text("Undo / Reverse Goal?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This removes the goal from the official score and player stats while preserving the audit history.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = reverseGoalReason, onValueChange = { reverseGoalReason = it }, label = { Text("Reason (required)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = reverseGoalReason.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed, contentColor = Color.White),
                    onClick = {
                        onReverseEvent(reversingGoal!!, reverseGoalReason.trim())
                        reversingGoal = null
                    }
                ) { Text("Reverse Goal") }
            },
            dismissButton = { TextButton(onClick = { reversingGoal = null }) { Text("Cancel") } }
        )
    }

    if (pendingConfirmAction != null && selectedMatch != null) {
        val act = pendingConfirmAction!!
        AlertDialog(
            onDismissRequest = { pendingConfirmAction = null },
            title = { Text("Confirm: ${act.label}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Apply '${act.label}' to ${selectedMatch.homeTeamName} vs ${selectedMatch.awayTeamName}? This action updates the server-synchronized clock for all viewers and is recorded in the audit log.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = confirmReason,
                        onValueChange = { confirmReason = it },
                        label = { Text("Reason / Note (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (act in listOf(MatchControlAction.ABANDON, MatchControlAction.CANCEL, MatchControlAction.POSTPONE)) SgLiveRed else SgPrimaryBlue,
                        contentColor = if (act in listOf(MatchControlAction.ABANDON, MatchControlAction.CANCEL, MatchControlAction.POSTPONE)) Color.White else Color(0xFF001423)
                    ),
                    onClick = {
                        onAction(act, confirmReason)
                        confirmReason = ""
                        pendingConfirmAction = null
                    }
                ) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { pendingConfirmAction = null }) { Text("Cancel") } }
        )
    }

    if (showStoppageDialog && selectedMatch != null) {
        var minsText by remember(selectedMatch.id, selectedMatch.stoppageTime) {
            mutableStateOf(selectedMatch.stoppageTime.coerceAtLeast(1L).toString())
        }
        AlertDialog(
            onDismissRequest = { showStoppageDialog = false },
            title = { Text("Configure Stoppage Time") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Clock keeps running through stoppage time until you end the period.", style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 2, 3, 4, 5, 7, 10).forEach { preset ->
                            FilterChip(
                                selected = minsText == preset.toString(),
                                onClick = { minsText = preset.toString() },
                                label = { Text("+$preset'") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = minsText,
                        onValueChange = { minsText = it.filter(Char::isDigit) },
                        label = { Text("Added minutes (0–30)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSetStoppage((minsText.toIntOrNull() ?: 0).coerceIn(0, 30))
                    showStoppageDialog = false
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showStoppageDialog = false }) { Text("Cancel") } }
        )
    }

    if (showKickoffDialog && selectedMatch != null) {
        var deltaText by remember { mutableStateOf("-1") }
        var reasonText by remember { mutableStateOf("Delayed whistle sync") }
        AlertDialog(
            onDismissRequest = { showKickoffDialog = false },
            title = { Text("Correct Kickoff Timestamp") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Shift official kickoff time by minutes (negative moves kickoff earlier, adding elapsed time; positive moves kickoff later).", style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(-5, -2, -1, 1, 2, 5).forEach { d ->
                            FilterChip(
                                selected = deltaText == d.toString(),
                                onClick = { deltaText = d.toString() },
                                label = { Text("${if (d > 0) "+" else ""}${d}m") }
                            )
                        }
                    }
                    OutlinedTextField(value = reasonText, onValueChange = { reasonText = it }, label = { Text("Audit reason") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCorrectKickoff(deltaText.toIntOrNull() ?: 0, reasonText)
                    showKickoffDialog = false
                }) { Text("Apply Correction") }
            },
            dismissButton = { TextButton(onClick = { showKickoffDialog = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Live Match Control Center",
                subtitle = "Monitor matches & execute validated real-time phase transitions"
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("ALL", "LIVE", "SCHEDULED", "HALF_TIME", "FINISHED", "POSTPONED", "CANCELLED")) { f ->
                    FilterChip(
                        selected = statusFilter == f,
                        onClick = { statusFilter = f },
                        label = { Text(f.replace("_", " ")) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423))
                    )
                }
            }
        }

        // Match Picker Strip
        if (filtered.isEmpty()) {
            item {
                AdminCard {
                    Text("No matches found for filter '$statusFilter'. Create or generate fixtures under Tournaments/Matches.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { m ->
                        val isSelected = m.id == selectedMatch?.id
                        val mClock = com.example.ui.components.rememberMatchClockSnapshot(m)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) SgAccentBlue.copy(alpha = 0.25f) else SgBgSecondary,
                            border = BorderStroke(1.dp, if (isSelected) SgPrimaryBlue else SgBorder),
                            modifier = Modifier.clickable { onSelectMatch(m.id) }
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                com.example.ui.components.LiveClockBadge(snapshot = mClock, compact = true)
                                Text("${m.homeShort.ifBlank { "HOM" }} ${m.homeScore}-${m.awayScore} ${m.awayShort.ifBlank { "AWY" }}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                Text("${mClock.periodLabel} · ${m.roundName}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Active Match Console Scoreboard
        if (selectedMatch != null) {
            item {
                val activeClock = com.example.ui.components.rememberMatchClockSnapshot(selectedMatch)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, if (selectedMatch.status == "LIVE") SgLiveRed.copy(alpha = 0.7f) else SgPrimaryBlue.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(Brush.verticalGradient(listOf(Color(0xFF10203A), Color(0xFF0A1019))))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        com.example.ui.components.LiveScoreboardClockPanel(snapshot = activeClock)
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Box(Modifier.size(38.dp).clip(CircleShape).background(parseHexColor(selectedMatch.homeColorHex)))
                                Spacer(Modifier.height(4.dp))
                                Text(selectedMatch.homeTeamName, style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${selectedMatch.homeScore} - ${selectedMatch.awayScore}", style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 36.sp), color = Color.White)
                                if (selectedMatch.halfTimeScore.isNotBlank()) {
                                    Text("HT ${selectedMatch.halfTimeScore}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                }
                                if (selectedMatch.shootoutStatus != "NONE") {
                                    Text("PEN ${selectedMatch.shootoutHomeScore}-${selectedMatch.shootoutAwayScore}", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue)
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Box(Modifier.size(38.dp).clip(CircleShape).background(parseHexColor(selectedMatch.awayColorHex)))
                                Spacer(Modifier.height(4.dp))
                                Text(selectedMatch.awayTeamName, style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        val kickoffText = selectedMatch.kickoffAt?.toDate()?.let {
                            java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(it)
                        } ?: "Not started"
                        Text("Kickoff: $kickoffText · Stadium: ${selectedMatch.venue.ifBlank { "TBD" }} · Ref: ${selectedMatch.referee.ifBlank { "TBD" }}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                        if (selectedMatch.status == "SCHEDULED" || selectedMatch.status == "POSTPONED") {
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { onAction(MatchControlAction.START_MATCH, "Kickoff started") },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SgSuccessGreen,
                                    contentColor = Color(0xFF001A0C)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("hero_start_match_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "START MATCH · LIVE CLOCK",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black, letterSpacing = 0.6.sp)
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { editingOfficials = true }) { Text("Venue / Officials") }
                            TextButton(onClick = { showStoppageDialog = true }, enabled = selectedMatch.status == "LIVE") { Text("Stoppage Time") }
                            TextButton(onClick = { showKickoffDialog = true }, enabled = selectedMatch.kickoffAt != null) { Text("Fix Kickoff") }
                        }
                    }
                }
            }

            // Lineup Builder & Live Substitution controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val hasLineups = lineups.isNotEmpty()
                    OutlinedButton(
                        onClick = { showLineupBuilder = true },
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SgPrimaryBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_create_lineup_button")
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (hasLineups) "MANAGE LINEUP" else "CREATE LINEUP",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                    if (selectedMatch.status == "LIVE") {
                        Button(
                            onClick = { showSubstitutionDialog = true },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SgAccentBlue,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_substitution_button")
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "SUBSTITUTION",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Large Quick Goal Buttons when match is LIVE
            if (selectedMatch.status == "LIVE") {
                item {
                    com.example.ui.components.QuickGoalButtonsRow(
                        match = selectedMatch,
                        enabled = !isBusy,
                        onGoalHome = { quickGoalSide = "HOME" },
                        onGoalAway = { quickGoalSide = "AWAY" }
                    )
                }
            }

            // State-Validated Control Buttons (with confirmations for major/destructive transitions)
            item {
                val confirmRequired = setOf(
                    MatchControlAction.HALF_TIME,
                    MatchControlAction.END_REGULAR_TIME,
                    MatchControlAction.END_EXTRA_TIME,
                    MatchControlAction.START_SHOOTOUT,
                    MatchControlAction.CONFIRM_FULL_TIME,
                    MatchControlAction.POSTPONE,
                    MatchControlAction.ABANDON,
                    MatchControlAction.CANCEL,
                    MatchControlAction.REOPEN
                )
                AdminCard {
                    Text("Automatic Live Clock & Period Controls", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                    Spacer(Modifier.height(4.dp))
                    Text("Synced via atomic server transactions across all devices.", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MatchControlAction.entries.forEach { act ->
                            val isDanger = act in listOf(MatchControlAction.ABANDON, MatchControlAction.CANCEL, MatchControlAction.POSTPONE)
                            val isHighlight = act in listOf(MatchControlAction.START_MATCH, MatchControlAction.CONFIRM_FULL_TIME, MatchControlAction.RESUME_MATCH, MatchControlAction.START_SECOND_HALF)
                            val isAllowed = LiveMatchEngine.isActionAllowed(selectedMatch, act)
                            val clickAction = {
                                if (act in confirmRequired) {
                                    pendingConfirmAction = act
                                } else {
                                    onAction(act, "")
                                }
                            }
                            if (isHighlight) {
                                Button(
                                    onClick = clickAction,
                                    enabled = !isBusy && isAllowed,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = when (act) {
                                            MatchControlAction.START_MATCH, MatchControlAction.RESUME_MATCH, MatchControlAction.START_SECOND_HALF -> SgSuccessGreen
                                            else -> SgPrimaryBlue
                                        },
                                        contentColor = Color(0xFF001423)
                                    ),
                                    modifier = Modifier.testTag("ctrl_${act.name.lowercase()}")
                                ) { Text(act.label, style = MaterialTheme.typography.labelMedium) }
                            } else {
                                OutlinedButton(
                                    onClick = clickAction,
                                    enabled = !isBusy && isAllowed,
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            !isAllowed -> SgBorder.copy(alpha = 0.35f)
                                            isDanger -> SgLiveRed.copy(alpha = 0.6f)
                                            else -> SgBorder
                                        }
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = if (isDanger) SgLiveRed else SgTextMain,
                                        disabledContentColor = SgTextSecondary.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier.testTag("ctrl_${act.name.lowercase()}")
                                ) { Text(act.label, style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }
            }

            // Recent Match Timeline Preview with inline Edit / Undo for goals
            item {
                AdminCard {
                    Text("Recent Match Events (${events.count { it.verificationStatus != "REVERSED" }} active)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                    Spacer(Modifier.height(6.dp))
                    if (events.isEmpty()) {
                        Text("No events logged for this match yet. Tap + GOAL above to score immediately.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    } else {
                        events.takeLast(10).reversed().forEach { ev ->
                            val type = LiveEventType.fromRaw(ev.eventType)
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "${ev.minute}'${if (ev.extraMinute > 0) "+${ev.extraMinute}" else ""} ${type.label} · ${ev.playerName.ifBlank { ev.description }}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (type.isGoal) FontWeight.SemiBold else FontWeight.Normal),
                                        color = if (ev.verificationStatus == "REVERSED") SgTextSecondary else SgTextMain
                                    )
                                    if (ev.correctionReason.isNotBlank()) {
                                        Text("Edited: ${ev.correctionReason}", style = MaterialTheme.typography.labelSmall, color = SgWarningYellow)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (ev.verificationStatus != "REVERSED" && type.isGoal) {
                                        TextButton(onClick = { correctingGoal = ev }) { Text("Edit") }
                                        TextButton(onClick = { reversingGoal = ev }) { Text("Undo", color = SgLiveRed) }
                                    } else {
                                        AdminStatusPill(ev.verificationStatus, if (ev.verificationStatus == "REVERSED") SgLiveRed else SgSuccessGreen)
                                    }
                                }
                            }
                            HorizontalDivider(color = SgBorder)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfficialsEditDialog(
    match: TournamentMatchDoc,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, Int, String) -> Unit
) {
    var venue by remember { mutableStateOf(match.venue) }
    var ref by remember { mutableStateOf(match.referee) }
    var ar1 by remember { mutableStateOf(match.assistantReferee1) }
    var ar2 by remember { mutableStateOf(match.assistantReferee2) }
    var fourth by remember { mutableStateOf(match.fourthOfficial) }
    var comm by remember { mutableStateOf(match.matchCommissioner) }
    var min by remember { mutableStateOf(match.minute.toString()) }
    var notes by remember { mutableStateOf(match.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Match Officials & Clock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = min, onValueChange = { min = it.filter(Char::isDigit) }, label = { Text("Match Minute") }, singleLine = true)
                OutlinedTextField(value = venue, onValueChange = { venue = it }, label = { Text("Stadium / Venue") }, singleLine = true)
                OutlinedTextField(value = ref, onValueChange = { ref = it }, label = { Text("Referee") }, singleLine = true)
                OutlinedTextField(value = ar1, onValueChange = { ar1 = it }, label = { Text("Assistant Ref 1") }, singleLine = true)
                OutlinedTextField(value = ar2, onValueChange = { ar2 = it }, label = { Text("Assistant Ref 2") }, singleLine = true)
                OutlinedTextField(value = fourth, onValueChange = { fourth = it }, label = { Text("Fourth Official") }, singleLine = true)
                OutlinedTextField(value = comm, onValueChange = { comm = it }, label = { Text("Match Commissioner") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
            }
        },
        confirmButton = { Button(onClick = { onSave(venue, ref, ar1, ar2, fourth, comm, min.toIntOrNull() ?: 0, notes) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminGoalsEventsSection(
    match: TournamentMatchDoc?,
    players: List<TournamentPlayerDoc>,
    events: List<MatchEventDoc>,
    onRecordEvent: (String, String, String, String, String, String, String, LiveEventType, Int, Int, String) -> Unit,
    onReverseEvent: (MatchEventDoc, String) -> Unit,
    onEditEventTime: (MatchEventDoc, Int, Int, String) -> Unit = { _, _, _, _ -> },
    onCorrectGoal: (MatchEventDoc, String, String, String, String, LiveEventType, Int, Int, String, String) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> }
) {
    val liveClock = match?.let { com.example.ui.components.rememberMatchClockSnapshot(it) }
    var teamSide by remember { mutableStateOf("HOME") }
    var selectedType by remember { mutableStateOf(LiveEventType.GOAL) }
    var playerName by remember { mutableStateOf("") }
    var assistName by remember { mutableStateOf("") }
    var minuteText by remember(match?.id) { mutableStateOf((liveClock?.minuteForEvent ?: 1).toString()) }
    var extraText by remember(match?.id) { mutableStateOf((liveClock?.extraMinuteForEvent ?: 0).toString()) }
    var desc by remember { mutableStateOf("") }
    var reversingEvent by remember { mutableStateOf<MatchEventDoc?>(null) }
    var reverseReason by remember { mutableStateOf("VAR / Admin correction") }
    var editingTimeEvent by remember { mutableStateOf<MatchEventDoc?>(null) }
    var correctingGoalEvent by remember { mutableStateOf<MatchEventDoc?>(null) }

    if (correctingGoalEvent != null && match != null) {
        com.example.ui.components.GoalCorrectionDialog(
            event = correctingGoalEvent!!,
            match = match,
            players = players,
            onDismiss = { correctingGoalEvent = null },
            onSave = { sId, sName, aId, aName, gType, min, ext, d, reason ->
                onCorrectGoal(correctingGoalEvent!!, sId, sName, aId, aName, gType, min, ext, d, reason)
                correctingGoalEvent = null
            }
        )
    }

    if (editingTimeEvent != null) {
        val ev = editingTimeEvent!!
        var editMin by remember(ev.id) { mutableStateOf(ev.minute.toString()) }
        var editExtra by remember(ev.id) { mutableStateOf(ev.extraMinute.toString()) }
        var editReason by remember(ev.id) { mutableStateOf("Official timestamp correction") }
        AlertDialog(
            onDismissRequest = { editingTimeEvent = null },
            title = { Text("Edit Event Timestamp") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = editMin, onValueChange = { editMin = it.filter(Char::isDigit) }, label = { Text("Min") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = editExtra, onValueChange = { editExtra = it.filter(Char::isDigit) }, label = { Text("+Extra") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = editReason, onValueChange = { editReason = it }, label = { Text("Audit Reason") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onEditEventTime(ev, editMin.toIntOrNull() ?: ev.minute.toInt(), editExtra.toIntOrNull() ?: 0, editReason)
                    editingTimeEvent = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingTimeEvent = null }) { Text("Cancel") } }
        )
    }

    if (reversingEvent != null) {
        AlertDialog(
            onDismissRequest = { reversingEvent = null },
            title = { Text("Reverse Event?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Reversed goals are automatically excluded from the scoreboard, player totals, and official stats.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = reverseReason, onValueChange = { reverseReason = it }, label = { Text("Reason for reversal") })
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed, contentColor = Color.White),
                    onClick = {
                        onReverseEvent(reversingEvent!!, reverseReason)
                        reversingEvent = null
                    }
                ) { Text("Confirm Reverse") }
            },
            dismissButton = { TextButton(onClick = { reversingEvent = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            AdminSectionHeader("Goals & Match Events", "Register goals (7 types), cards, subs, VAR & reverse erroneous calls")
        }
        if (match == null) {
            item { AdminCard { Text("Select a match in Live Control Center or Matches first.", color = SgTextSecondary) } }
            return@LazyColumn
        }
        item {
            AdminCard {
                Text("${match.homeTeamName} ${match.homeScore} - ${match.awayScore} ${match.awayTeamName}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("HOME" to match.homeTeamName, "AWAY" to match.awayTeamName).forEach { (side, name) ->
                        FilterChip(selected = teamSide == side, onClick = { teamSide = side }, label = { Text(name) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Event Type:", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue)
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        LiveEventType.GOAL, LiveEventType.PENALTY_GOAL, LiveEventType.OWN_GOAL,
                        LiveEventType.FREE_KICK_GOAL, LiveEventType.HEADER_GOAL, LiveEventType.EXTRA_TIME_GOAL,
                        LiveEventType.YELLOW_CARD, LiveEventType.SECOND_YELLOW, LiveEventType.RED_CARD,
                        LiveEventType.SUBSTITUTION, LiveEventType.INJURY, LiveEventType.VAR_DECISION,
                        LiveEventType.OFFSIDE, LiveEventType.CORNER, LiveEventType.FREE_KICK
                    ).forEach { t ->
                        FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t.label, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                val matchingSquad = players.filter { it.teamId == (if (teamSide == "HOME") match.homeTeamId else match.awayTeamId) }
                if (matchingSquad.isNotEmpty()) {
                    Text("Quick-pick Squad Player:", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(matchingSquad, key = { it.id }) { p ->
                            FilterChip(selected = playerName == p.fullName, onClick = { playerName = p.fullName }, label = { Text("#${p.shirtNumber} ${p.fullName}") })
                        }
                    }
                }
                if (liveClock != null) {
                    Spacer(Modifier.height(6.dp))
                    com.example.ui.components.LiveScoreboardClockPanel(snapshot = liveClock)
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = minuteText, onValueChange = { minuteText = it.filter(Char::isDigit) }, label = { Text("Min") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = extraText, onValueChange = { extraText = it.filter(Char::isDigit) }, label = { Text("+Extra") }, singleLine = true, modifier = Modifier.weight(1f))
                    if (liveClock != null) {
                        OutlinedButton(
                            onClick = {
                                minuteText = liveClock.minuteForEvent.toString()
                                extraText = liveClock.extraMinuteForEvent.toString()
                            }
                        ) { Text("Live (${liveClock.shortMinuteLabel})", maxLines = 1) }
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = playerName, onValueChange = { playerName = it }, label = { Text("Player / Scorer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                if (selectedType.isGoal) {
                    OutlinedTextField(value = assistName, onValueChange = { assistName = it }, label = { Text("Assist Provider (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                }
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description / Notes") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val tId = if (teamSide == "HOME") match.homeTeamId else match.awayTeamId
                        val tName = if (teamSide == "HOME") match.homeTeamName else match.awayTeamName
                        val pId = players.firstOrNull { it.fullName.equals(playerName.trim(), true) }?.id ?: ""
                        val aId = players.firstOrNull { it.fullName.equals(assistName.trim(), true) }?.id ?: ""
                        onRecordEvent(teamSide, tId, tName, pId, playerName, aId, assistName, selectedType, minuteText.toIntOrNull() ?: 0, extraText.toIntOrNull() ?: 0, desc)
                        playerName = ""; assistName = ""; desc = ""
                    },
                    modifier = Modifier.fillMaxWidth().testTag("record_event_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423))
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Register ${selectedType.label}")
                }
            }
        }
        item { Text("Event Timeline (${events.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain) }
        items(events.reversed(), key = { it.id }) { ev ->
            val type = LiveEventType.fromRaw(ev.eventType)
            AdminCard(borderColor = if (ev.verificationStatus == "REVERSED") SgLiveRed.copy(alpha = 0.4f) else SgBorder) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${ev.minute}'${if (ev.extraMinute > 0) "+${ev.extraMinute}" else ""} · ${type.label}", style = MaterialTheme.typography.titleSmall, color = parseHexColor(type.badgeColorHex))
                        Text("${ev.teamName.ifBlank { ev.teamSide }} · ${ev.playerName.ifBlank { "Official" }}${if (ev.assistPlayerName.isNotBlank()) " (Ast: ${ev.assistPlayerName})" else ""}", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                        if (ev.description.isNotBlank()) Text(ev.description, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        AdminStatusPill(ev.verificationStatus, if (ev.verificationStatus == "REVERSED") SgLiveRed else SgSuccessGreen)
                        Row {
                            if (ev.verificationStatus != "REVERSED" && type.isGoal) {
                                TextButton(onClick = { correctingGoalEvent = ev }) { Text("Edit Goal") }
                            } else {
                                TextButton(onClick = { editingTimeEvent = ev }) { Text("Edit Time") }
                            }
                            if (ev.verificationStatus != "REVERSED" && (type.isGoal || type.isCard)) {
                                TextButton(onClick = { reversingEvent = ev }) {
                                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reverse")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPenaltiesSection(
    match: TournamentMatchDoc?,
    players: List<TournamentPlayerDoc>,
    attempts: List<PenaltyAttemptDoc>,
    onRecordPenalty: (String, String, String, String, String, Int, String, String) -> Unit
) {
    var mode by remember { mutableStateOf("SHOOTOUT") }
    var teamSide by remember { mutableStateOf("HOME") }
    var outcome by remember { mutableStateOf("SCORED") }
    var shooter by remember { mutableStateOf("") }
    var keeper by remember { mutableStateOf("") }
    val penClock = match?.let { com.example.ui.components.rememberMatchClockSnapshot(it) }
    var minuteText by remember(match?.id) { mutableStateOf((penClock?.minuteForEvent ?: 120).toString()) }
    var notes by remember { mutableStateOf("") }

    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { AdminSectionHeader("Penalty Manager & Shootout", "Regular-time penalties are kept strictly separate from shootout records") }
        if (match == null) {
            item { AdminCard { Text("Select a match first.", color = SgTextSecondary) } }
            return@LazyColumn
        }
        val summary = LiveMatchEngine.evaluateShootout(attempts, match.homeTeamName, match.awayTeamName)
        item {
            AdminCard(borderColor = SgSecondaryBlue.copy(alpha = 0.5f)) {
                Text("Visual Penalty Shootout Scoreboard", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${match.homeTeamName}: ${summary.homeScored}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = SgTextMain)
                    AdminStatusPill(if (summary.status == "DECIDED") "Winner: ${summary.winnerName}" else summary.status, if (summary.status == "DECIDED") SgSuccessGreen else SgWarningYellow)
                    Text("${match.awayTeamName}: ${summary.awayScored}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = SgTextMain)
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Home Kicks", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            attempts.filter { it.mode == "SHOOTOUT" && it.teamSide == "HOME" }.forEach { a ->
                                val col = when (a.outcome) { "SCORED" -> SgSuccessGreen; "SAVED" -> SgSecondaryBlue; else -> SgLiveRed }
                                Box(Modifier.size(20.dp).clip(CircleShape).background(col), contentAlignment = Alignment.Center) {
                                    Text(if (a.outcome == "SCORED") "✓" else "✕", fontSize = 11.sp, color = Color(0xFF001423), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("Away Kicks", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            attempts.filter { it.mode == "SHOOTOUT" && it.teamSide == "AWAY" }.forEach { a ->
                                val col = when (a.outcome) { "SCORED" -> SgSuccessGreen; "SAVED" -> SgSecondaryBlue; else -> SgLiveRed }
                                Box(Modifier.size(20.dp).clip(CircleShape).background(col), contentAlignment = Alignment.Center) {
                                    Text(if (a.outcome == "SCORED") "✓" else "✕", fontSize = 11.sp, color = Color(0xFF001423), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            AdminCard {
                Text("Register Penalty Attempt", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("SHOOTOUT", "REGULAR").forEach { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
                    }
                    listOf("HOME", "AWAY").forEach { s ->
                        FilterChip(selected = teamSide == s, onClick = { teamSide = s }, label = { Text(s) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                val outcomes = if (mode == "SHOOTOUT") listOf("SCORED", "SAVED", "MISSED") else listOf("AWARDED", "SCORED", "MISSED", "SAVED", "RETAKEN", "CANCELLED")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(outcomes) { o -> FilterChip(selected = outcome == o, onClick = { outcome = o }, label = { Text(o) }) }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = shooter, onValueChange = { shooter = it }, label = { Text("Shooter Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = keeper, onValueChange = { keeper = it }, label = { Text("Goalkeeper") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = minuteText, onValueChange = { minuteText = it.filter(Char::isDigit) }, label = { Text("Min") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, singleLine = true, modifier = Modifier.weight(2f))
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val sId = players.firstOrNull { it.fullName.equals(shooter.trim(), true) }?.id ?: ""
                        onRecordPenalty(mode, teamSide, sId, shooter, keeper, minuteText.toIntOrNull() ?: 120, outcome, notes)
                        shooter = ""; notes = ""
                    },
                    enabled = shooter.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Record $mode Penalty ($outcome)") }
            }
        }
        items(attempts, key = { it.id }) { a ->
            AdminCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("${a.mode} #${a.attemptNumber} · ${a.teamName}", style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                        Text("Shooter: ${a.shooterName} · GK: ${a.goalkeeperName.ifBlank { "TBD" }}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    }
                    AdminStatusPill(a.outcome, when (a.outcome) { "SCORED" -> SgSuccessGreen; "SAVED" -> SgSecondaryBlue; "MISSED", "CANCELLED" -> SgLiveRed; else -> SgWarningYellow })
                }
            }
        }
    }
}
