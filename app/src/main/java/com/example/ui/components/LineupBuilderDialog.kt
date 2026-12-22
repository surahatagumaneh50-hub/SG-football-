package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PublishedWithChanges
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DraftBenchEntry
import com.example.data.model.DraftLineupSlot
import com.example.data.model.LineupPlayerDoc
import com.example.data.model.LineupStatus
import com.example.data.model.MatchLineupDoc
import com.example.data.model.MatchSubstitutionDoc
import com.example.data.model.TournamentMatchDoc
import com.example.data.model.TournamentPlayerDoc
import com.example.data.model.TournamentTeamDoc
import com.example.domain.FormationCatalog
import com.example.domain.MatchClockEngine
import com.example.ui.theme.SgBgMain
import com.example.ui.theme.SgCardElevated
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow

data class LineupSaveSubmission(
    val teamSide: String,
    val teamId: String,
    val teamName: String,
    val teamShort: String,
    val teamColorHex: String,
    val coachName: String,
    val formation: String,
    val slots: List<DraftLineupSlot>,
    val bench: List<DraftBenchEntry>,
    val captainPlayerId: String,
    val viceCaptainPlayerId: String,
    val maxSubstitutions: Int,
    val extraTimeExtraSub: Boolean,
    val targetStatus: LineupStatus
)

data class NewPlayerFromLineupRequest(
    val teamId: String,
    val globalTeamId: String,
    val teamName: String,
    val fullName: String,
    val shirtNumber: Int,
    val position: String,
    val nationality: String,
    val dateOfBirth: String,
    val photoUrl: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LineupBuilderDialog(
    match: TournamentMatchDoc,
    teams: List<TournamentTeamDoc>,
    tournamentPlayers: List<TournamentPlayerDoc>,
    matchLineups: List<MatchLineupDoc>,
    matchLineupPlayers: List<LineupPlayerDoc>,
    matchSubstitutions: List<MatchSubstitutionDoc>,
    initialTeamSide: String = "HOME",
    isBusy: Boolean = false,
    onDismiss: () -> Unit,
    onSaveLineup: (LineupSaveSubmission) -> Unit,
    onAddNewPlayer: (NewPlayerFromLineupRequest, onCreated: (TournamentPlayerDoc) -> Unit) -> Unit,
    onLiveFormationChange: (MatchLineupDoc, List<LineupPlayerDoc>, String, Int) -> Unit = { _, _, _, _ -> },
    onLiveCaptainChange: (MatchLineupDoc, List<LineupPlayerDoc>, LineupPlayerDoc, Int) -> Unit = { _, _, _, _ -> },
    onExecuteSubstitution: (LiveSubstitutionSubmission) -> Unit = {}
) {
    var activeSide by remember { mutableStateOf(initialTeamSide.uppercase().let { if (it == "AWAY") "AWAY" else "HOME" }) }
    var activeTab by remember { mutableIntStateOf(0) } // 0=Pitch & XI, 1=Bench & Squad, 2=History / Live

    val teamId = if (activeSide == "HOME") match.homeTeamId else match.awayTeamId
    val teamDoc = teams.firstOrNull { it.id == teamId }
    val teamName = if (activeSide == "HOME") match.homeTeamName else match.awayTeamName
    val teamShort = if (activeSide == "HOME") match.homeShort.ifBlank { teamName.take(3).uppercase() } else match.awayShort.ifBlank { teamName.take(3).uppercase() }
    val teamColor = if (activeSide == "HOME") match.homeColorHex.ifBlank { "#00A8FF" } else match.awayColorHex.ifBlank { "#00D26A" }
    val coachName = teamDoc?.coachName.orEmpty()
    val globalTeamId = teamDoc?.globalTeamId?.ifBlank { teamId } ?: if (activeSide == "HOME") match.homeGlobalTeamId.ifBlank { teamId } else match.awayGlobalTeamId.ifBlank { teamId }

    val existingLineup = matchLineups.firstOrNull { it.teamSide.equals(activeSide, true) }
    val existingPlayers = remember(matchLineupPlayers, activeSide) {
        matchLineupPlayers.filter { it.teamSide.equals(activeSide, true) }
    }
    val teamSquad = remember(tournamentPlayers, teamId) {
        tournamentPlayers.filter { it.teamId == teamId || teamId.isBlank() }
    }

    var formationCode by remember(activeSide, existingLineup?.formation) {
        mutableStateOf(existingLineup?.formation?.ifBlank { "4-3-3" } ?: "4-3-3")
    }
    var showCustomDialog by remember { mutableStateOf(false) }
    var customDef by remember { mutableIntStateOf(4) }
    var customMid by remember { mutableIntStateOf(4) }
    var customFwd by remember { mutableIntStateOf(2) }

    var slots by remember(activeSide) { mutableStateOf<List<DraftLineupSlot>>(emptyList()) }
    var bench by remember(activeSide) { mutableStateOf<List<DraftBenchEntry>>(emptyList()) }
    var captainId by remember(activeSide, existingLineup?.captainPlayerId) { mutableStateOf(existingLineup?.captainPlayerId.orEmpty()) }
    var viceCaptainId by remember(activeSide, existingLineup?.viceCaptainPlayerId) { mutableStateOf(existingLineup?.viceCaptainPlayerId.orEmpty()) }
    var maxSubs by remember(activeSide, existingLineup?.maxSubstitutions) { mutableIntStateOf((existingLineup?.maxSubstitutions ?: 5L).toInt().coerceIn(1, 15)) }
    var extraTimeSub by remember(activeSide, existingLineup?.extraTimeExtraSub) { mutableStateOf(existingLineup?.extraTimeExtraSub ?: true) }

    val teamSubCount = remember(matchSubstitutions, activeSide) {
        matchSubstitutions.count { it.teamSide.equals(activeSide, true) }
    }
    var lastSyncedSubCount by remember(activeSide) { mutableIntStateOf(teamSubCount) }

    // Seed draft state whenever team side changes, persisted lineup loads, or a live substitution updates pitch/bench
    LaunchedEffect(activeSide, existingLineup?.id, existingPlayers.size, teamSquad.size, teamSubCount) {
        val subChanged = teamSubCount != lastSyncedSubCount
        if (slots.isNotEmpty() && !subChanged) return@LaunchedEffect
        if (subChanged) lastSyncedSubCount = teamSubCount
        val tpl = FormationCatalog.parseCustomOrTemplate(formationCode)
        val hasLiveSubActivity = existingPlayers.any { it.subbedOnMinute >= 0L || it.subbedOffMinute >= 0L }
        val bySlot = if (hasLiveSubActivity) {
            existingPlayers.filter { it.isOnPitch && it.slotIndex >= 0L }.associateBy { it.slotIndex.toInt() }
        } else {
            existingPlayers.filter { it.role == "STARTING_XI" }.associateBy { it.slotIndex.toInt() }
        }
        val squadById = teamSquad.associateBy { it.id }
        slots = tpl.slots.map { fs ->
            val saved = bySlot[fs.slotIndex]
            val p = saved?.let { sp ->
                squadById[sp.playerId] ?: TournamentPlayerDoc(
                    id = sp.playerId,
                    teamId = sp.teamId,
                    teamName = teamName,
                    fullName = sp.fullName,
                    photoUrl = sp.photoUrl,
                    nationality = sp.nationality,
                    position = sp.primaryPosition,
                    shirtNumber = sp.shirtNumber
                )
            }
            DraftLineupSlot(
                slotIndex = fs.slotIndex,
                positionCode = fs.positionCode,
                label = fs.label,
                pitchX = fs.pitchX,
                pitchY = fs.pitchY,
                line = fs.line,
                player = p,
                shirtNumberOverride = saved?.shirtNumber?.toInt()?.takeIf { it > 0 },
                assignedPositionOverride = saved?.assignedPosition?.takeIf { it.isNotBlank() }
            )
        }
        val starterIds = slots.mapNotNull { it.player?.id }.toSet()
        bench = existingPlayers
            .filter { p ->
                if (hasLiveSubActivity) {
                    p.playerId !in starterIds && !p.isOnPitch
                } else {
                    p.role == "SUBSTITUTE" && p.playerId !in starterIds
                }
            }
            .map { bp ->
                val p = squadById[bp.playerId] ?: TournamentPlayerDoc(
                    id = bp.playerId,
                    teamId = bp.teamId,
                    teamName = teamName,
                    fullName = bp.fullName,
                    photoUrl = bp.photoUrl,
                    nationality = bp.nationality,
                    position = bp.primaryPosition,
                    shirtNumber = bp.shirtNumber
                )
                DraftBenchEntry(
                    player = p,
                    shirtNumberOverride = bp.shirtNumber.toInt().takeIf { it > 0 },
                    assignedPositionOverride = bp.assignedPosition.takeIf { it.isNotBlank() }
                )
            }
    }

    fun applyFormation(newCode: String, cDef: Int = customDef, cMid: Int = customMid, cFwd: Int = customFwd) {
        val tpl = if (newCode.equals("Custom", true)) {
            FormationCatalog.buildCustom(cDef, cMid, cFwd)
        } else {
            FormationCatalog.parseCustomOrTemplate(newCode)
        }
        formationCode = tpl.code
        val oldPlayersByIdx = slots.associateBy { it.slotIndex }
        slots = tpl.slots.map { fs ->
            val prev = oldPlayersByIdx[fs.slotIndex]
            DraftLineupSlot(
                slotIndex = fs.slotIndex,
                positionCode = fs.positionCode,
                label = fs.label,
                pitchX = fs.pitchX,
                pitchY = fs.pitchY,
                line = fs.line,
                player = prev?.player,
                shirtNumberOverride = prev?.shirtNumberOverride,
                assignedPositionOverride = null
            )
        }
    }

    var swapSourceSlot by remember { mutableStateOf<Int?>(null) }
    var pickingSlot by remember { mutableStateOf<DraftLineupSlot?>(null) }
    var addingToBench by remember { mutableStateOf(false) }
    var inspectingSlot by remember { mutableStateOf<DraftLineupSlot?>(null) }
    var showPreviewModal by remember { mutableStateOf(false) }
    var showInlineSubDialog by remember { mutableStateOf(false) }
    var subTargetPlayerOn by remember { mutableStateOf<LineupPlayerDoc?>(null) }
    var subTargetPlayerOff by remember { mutableStateOf<LineupPlayerDoc?>(null) }
    val canSubstituteNow = match.status == "LIVE" || match.matchPhase == "HALF_TIME"

    val filledCount = slots.count { it.player != null }
    val gkCount = slots.count { it.player != null && FormationCatalog.isGoalkeeper(it.effectivePosition) }
    val isValidComplete = filledCount == 11 && gkCount == 1
    val starterIds = remember(slots) { slots.mapNotNull { it.player?.id }.toSet() }
    val benchIds = remember(bench) { bench.map { it.player.id }.toSet() }
    val unselectedPlayers = remember(teamSquad, starterIds, benchIds) {
        teamSquad.filter { it.id !in starterIds && it.id !in benchIds }
    }
    val clockSnap = rememberMatchClockSnapshot(match)

    fun swapSlots(aIdx: Int, bIdx: Int) {
        if (aIdx == bIdx) return
        val a = slots.firstOrNull { it.slotIndex == aIdx } ?: return
        val b = slots.firstOrNull { it.slotIndex == bIdx } ?: return
        slots = slots.map { s ->
            when (s.slotIndex) {
                aIdx -> s.copy(player = b.player, shirtNumberOverride = b.shirtNumberOverride)
                bIdx -> s.copy(player = a.player, shirtNumberOverride = a.shirtNumberOverride)
                else -> s
            }
        }
    }

    fun buildSubmission(target: LineupStatus) = LineupSaveSubmission(
        teamSide = activeSide,
        teamId = teamId,
        teamName = teamName,
        teamShort = teamShort,
        teamColorHex = teamColor,
        coachName = coachName,
        formation = formationCode,
        slots = slots,
        bench = bench,
        captainPlayerId = captainId,
        viceCaptainPlayerId = viceCaptainId,
        maxSubstitutions = maxSubs,
        extraTimeExtraSub = extraTimeSub,
        targetStatus = target
    )

    // Inline Live Substitution Dialog (launched from Bench "SUB ON", Pitch "Sub Off", or Live & Log tab)
    if (showInlineSubDialog) {
        LiveSubstitutionDialog(
            match = match,
            lineups = matchLineups,
            lineupPlayers = matchLineupPlayers,
            initialTeamSide = activeSide,
            initialPlayerOn = subTargetPlayerOn,
            initialPlayerOff = subTargetPlayerOff,
            onDismiss = {
                showInlineSubDialog = false
                subTargetPlayerOn = null
                subTargetPlayerOff = null
            },
            onConfirm = { sub ->
                onExecuteSubstitution(sub)
                showInlineSubDialog = false
                subTargetPlayerOn = null
                subTargetPlayerOff = null
            }
        )
    }

    // Custom formation picker dialog
    if (showCustomDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("Custom Formation Builder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Adjust outfield lines (total outfield = 10 + 1 GK):", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    CustomLineRow("Defenders (DEF)", customDef) { v ->
                        customDef = v.coerceIn(1, 6)
                        customMid = (10 - customDef - customFwd).coerceIn(1, 6)
                        customFwd = (10 - customDef - customMid).coerceIn(1, 5)
                    }
                    CustomLineRow("Midfielders (MID)", customMid) { v ->
                        customMid = v.coerceIn(1, 6)
                        customFwd = (10 - customDef - customMid).coerceIn(1, 5)
                    }
                    CustomLineRow("Forwards (FWD)", customFwd) { v ->
                        customFwd = v.coerceIn(1, 5)
                        customMid = (10 - customDef - customFwd).coerceIn(1, 6)
                    }
                    Text(
                        "Preview Shape: $customDef-$customMid-$customFwd (${customDef + customMid + customFwd} outfield + 1 GK)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = SgPrimaryBlue
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    applyFormation("Custom", customDef, customMid, customFwd)
                    showCustomDialog = false
                }) { Text("Apply Formation") }
            },
            dismissButton = { TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") } }
        )
    }

    // Player Selection Dialog (for pitch slot OR bench)
    if (pickingSlot != null || addingToBench) {
        val targetSlot = pickingSlot
        PlayerSelectionDialog(
            title = if (targetSlot != null) "Select ${targetSlot.label} (${targetSlot.positionCode})" else "Add Substitute Player",
            teamName = teamName,
            teamId = teamId,
            globalTeamId = globalTeamId,
            teamColorHex = teamColor,
            defaultPosition = targetSlot?.positionCode ?: "CM",
            candidates = teamSquad,
            assignedIds = if (targetSlot != null) starterIds else starterIds + benchIds,
            onDismiss = {
                pickingSlot = null
                addingToBench = false
            },
            onSelectPlayer = { chosen ->
                if (targetSlot != null) {
                    // Remove from bench if promoted to XI
                    bench = bench.filterNot { it.player.id == chosen.id }
                    slots = slots.map { s ->
                        if (s.slotIndex == targetSlot.slotIndex) {
                            s.copy(player = chosen, shirtNumberOverride = null, assignedPositionOverride = null)
                        } else if (s.player?.id == chosen.id) {
                            s.copy(player = null, shirtNumberOverride = null, assignedPositionOverride = null)
                        } else s
                    }
                } else {
                    if (bench.none { it.player.id == chosen.id }) {
                        bench = bench + DraftBenchEntry(chosen)
                    }
                }
                pickingSlot = null
                addingToBench = false
            },
            onCreatePlayer = { req, done ->
                onAddNewPlayer(req) { created ->
                    if (targetSlot != null) {
                        slots = slots.map { s ->
                            if (s.slotIndex == targetSlot.slotIndex) s.copy(player = created, shirtNumberOverride = null) else s
                        }
                    } else {
                        if (bench.none { it.player.id == created.id }) {
                            bench = bench + DraftBenchEntry(created)
                        }
                    }
                    done(created)
                    pickingSlot = null
                    addingToBench = false
                }
            }
        )
    }

    // Filled slot Player Info & Actions sheet
    if (inspectingSlot != null && inspectingSlot!!.player != null) {
        val s = slots.firstOrNull { it.slotIndex == inspectingSlot!!.slotIndex } ?: inspectingSlot!!
        val p = s.player!!
        var shirtDraft by remember(s.slotIndex, s.effectiveShirtNumber) { mutableStateOf(s.effectiveShirtNumber.toString()) }
        var posDraft by remember(s.slotIndex, s.effectivePosition) { mutableStateOf(s.effectivePosition) }
        AlertDialog(
            onDismissRequest = { inspectingSlot = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LineupPlayerAvatar(p.fullName, p.photoUrl, s.effectiveShirtNumber, teamColor, 42.dp)
                    Column {
                        Text(p.fullName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("#${s.effectiveShirtNumber} · ${s.effectivePosition}", style = MaterialTheme.typography.labelSmall, color = SgPrimaryBlue)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = captainId == p.id,
                            onClick = {
                                captainId = if (captainId == p.id) "" else p.id
                                if (captainId == p.id && viceCaptainId == p.id) viceCaptainId = ""
                            },
                            label = { Text("Captain (C)") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgWarningYellow, selectedLabelColor = Color(0xFF1A1400))
                        )
                        FilterChip(
                            selected = viceCaptainId == p.id,
                            onClick = {
                                viceCaptainId = if (viceCaptainId == p.id) "" else p.id
                                if (viceCaptainId == p.id && captainId == p.id) captainId = ""
                            },
                            label = { Text("Vice (VC)") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423))
                        )
                    }
                    OutlinedTextField(
                        value = shirtDraft,
                        onValueChange = { shirtDraft = it.filter(Char::isDigit).take(2) },
                        label = { Text("Shirt Number (1–99)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Position on pitch", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FormationCatalog.allPositionCodes.forEach { code ->
                            FilterChip(
                                selected = posDraft == code,
                                onClick = { posDraft = code },
                                label = { Text(code) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgSuccessGreen, selectedLabelColor = Color(0xFF001A0C))
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                swapSourceSlot = s.slotIndex
                                inspectingSlot = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Swap", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                pickingSlot = s
                                inspectingSlot = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Replace", maxLines = 1) }
                    }
                    val savedPitchLp = if (canSubstituteNow && existingLineup != null) {
                        existingPlayers.firstOrNull { it.playerId == p.id && it.isOnPitch }
                    } else null
                    if (savedPitchLp != null) {
                        OutlinedButton(
                            onClick = {
                                inspectingSlot = null
                                subTargetPlayerOn = null
                                subTargetPlayerOff = savedPitchLp
                                showInlineSubDialog = true
                            },
                            border = BorderStroke(1.dp, SgLiveRed.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SgLiveRed),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pitch_sub_off_btn")
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("SUB OFF (${clockSnap.shortMinuteLabel})", fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = {
                                if (bench.none { it.player.id == p.id }) {
                                    bench = bench + DraftBenchEntry(p, shirtDraft.toIntOrNull(), posDraft)
                                }
                                slots = slots.map { if (it.slotIndex == s.slotIndex) it.copy(player = null, shirtNumberOverride = null, assignedPositionOverride = null) else it }
                                inspectingSlot = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Move to Bench") }
                        TextButton(
                            onClick = {
                                slots = slots.map { if (it.slotIndex == s.slotIndex) it.copy(player = null, shirtNumberOverride = null, assignedPositionOverride = null) else it }
                                if (captainId == p.id) captainId = ""
                                if (viceCaptainId == p.id) viceCaptainId = ""
                                inspectingSlot = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Remove", color = SgLiveRed) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val newNum = shirtDraft.toIntOrNull()?.coerceIn(1, 99)
                    slots = slots.map {
                        if (it.slotIndex == s.slotIndex) {
                            it.copy(shirtNumberOverride = newNum, assignedPositionOverride = posDraft)
                        } else it
                    }
                    inspectingSlot = null
                }) { Text("Save Player") }
            },
            dismissButton = { TextButton(onClick = { inspectingSlot = null }) { Text("Close") } }
        )
    }

    // Full Pitch Preview Modal before publishing
    if (showPreviewModal) {
        val previewDocs = remember(slots, captainId, viceCaptainId) {
            slots.mapNotNull { s ->
                val p = s.player ?: return@mapNotNull null
                LineupPlayerDoc(
                    id = p.id,
                    playerId = p.id,
                    fullName = p.fullName,
                    photoUrl = p.photoUrl,
                    shirtNumber = s.effectiveShirtNumber.toLong(),
                    assignedPosition = s.effectivePosition,
                    role = "STARTING_XI",
                    slotIndex = s.slotIndex.toLong(),
                    pitchX = s.pitchX.toDouble(),
                    pitchY = s.pitchY.toDouble(),
                    isCaptain = p.id == captainId,
                    isViceCaptain = p.id == viceCaptainId,
                    isOnPitch = true
                )
            }
        }
        AlertDialog(
            onDismissRequest = { showPreviewModal = false },
            title = { Text("$teamName · $formationCode Preview") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PublishedLineupPitch(previewDocs, formationCode, teamColor)
                    Text(
                        "Substitutes (${bench.size}): " + if (bench.isEmpty()) "None" else bench.joinToString { "#${it.effectiveShirtNumber} ${it.player.fullName}" },
                        style = MaterialTheme.typography.bodySmall,
                        color = SgTextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = isValidComplete && !isBusy,
                    onClick = {
                        showPreviewModal = false
                        onSaveLineup(buildSubmission(LineupStatus.PUBLISHED))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001A0C))
                ) { Text("PUBLISH LINEUP") }
            },
            dismissButton = { TextButton(onClick = { showPreviewModal = false }) { Text("Back to Edit") } }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = SgBgMain,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Column(Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SgCardElevated)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("LINEUP BUILDER", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, letterSpacing = 0.6.sp), color = Color.White)
                        Text("${match.homeShort} vs ${match.awayShort} · ${match.roundName}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                    }
                    if (existingLineup != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (existingLineup.status == "PUBLISHED") SgSuccessGreen.copy(alpha = 0.2f) else SgWarningYellow.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = existingLineup.status,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (existingLineup.status == "PUBLISHED") SgSuccessGreen else SgWarningYellow,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close lineup builder", tint = Color.White)
                    }
                }

                // Home / Away Team Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("HOME" to match.homeTeamName, "AWAY" to match.awayTeamName).forEach { (side, name) ->
                        val selected = activeSide == side
                        Surface(
                            onClick = { activeSide = side; swapSourceSlot = null },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) SgPrimaryBlue.copy(alpha = 0.2f) else SgCardElevated,
                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) SgPrimaryBlue else Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.weight(1f).testTag("lineup_team_${side.lowercase()}")
                        ) {
                            Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(side, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (selected) SgPrimaryBlue else SgTextSecondary)
                                Text(name, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // Tabs
                TabRow(selectedTabIndex = activeTab, containerColor = SgBgMain, contentColor = SgPrimaryBlue) {
                    Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Pitch ($filledCount/11)", maxLines = 1) })
                    Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Bench (${bench.size})", maxLines = 1) })
                    Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Live & Log", maxLines = 1) })
                }

                // Body
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (activeTab) {
                        0 -> {
                            // Validation Status Banner
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isValidComplete) SgSuccessGreen.copy(alpha = 0.14f) else SgWarningYellow.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, if (isValidComplete) SgSuccessGreen.copy(alpha = 0.5f) else SgWarningYellow.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            if (isValidComplete) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                            contentDescription = null,
                                            tint = if (isValidComplete) SgSuccessGreen else SgWarningYellow,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (isValidComplete) "Starting XI valid: 11/11 players · 1 GK ready to confirm & publish"
                                            else "Draft incomplete: $filledCount/11 starters · $gkCount GK (need 11 incl. 1 GK to publish)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isValidComplete) SgSuccessGreen else SgWarningYellow
                                        )
                                    }
                                }
                            }

                            // Visual Formation Carousel with mini-pitch previews
                            item {
                                Text("SELECT FORMATION", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgTextSecondary)
                                Spacer(Modifier.height(4.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(FormationCatalog.templates, key = { it.code }) { tpl ->
                                        FormationMiniPitch(
                                            template = tpl,
                                            selected = formationCode.equals(tpl.code, ignoreCase = true),
                                            teamColorHex = teamColor,
                                            onClick = { applyFormation(tpl.code) }
                                        )
                                    }
                                    item {
                                        val isCustom = FormationCatalog.templates.none { it.code.equals(formationCode, true) }
                                        Surface(
                                            onClick = { showCustomDialog = true },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isCustom) SgPrimaryBlue.copy(alpha = 0.2f) else Color(0xFF0F1928),
                                            border = BorderStroke(if (isCustom) 2.dp else 1.dp, if (isCustom) SgPrimaryBlue else Color.White.copy(alpha = 0.16f)),
                                            modifier = Modifier.width(86.dp).height(94.dp).testTag("formation_chip_custom")
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(6.dp)
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = "Custom formation", tint = SgPrimaryBlue, modifier = Modifier.size(24.dp))
                                                Text("Custom", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                                if (isCustom) Text(formationCode, fontSize = 9.sp, color = SgPrimaryBlue)
                                            }
                                        }
                                    }
                                }
                            }

                            // Interactive Pitch (responsive max width on tablets/desktop)
                            item {
                                BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    val pitchMod = if (maxWidth > 540.dp) Modifier.width(460.dp) else Modifier.fillMaxWidth()
                                    InteractiveLineupPitch(
                                        slots = slots,
                                        formationLabel = formationCode,
                                        teamColorHex = teamColor,
                                        captainPlayerId = captainId,
                                        viceCaptainPlayerId = viceCaptainId,
                                        swapSourceIndex = swapSourceSlot,
                                        onSlotClick = { slot ->
                                            if (swapSourceSlot != null) {
                                                swapSlots(swapSourceSlot!!, slot.slotIndex)
                                                swapSourceSlot = null
                                            } else if (slot.player == null) {
                                                pickingSlot = slot
                                            } else {
                                                inspectingSlot = slot
                                            }
                                        },
                                        onSwapSlots = { from, to -> swapSlots(from, to) },
                                        modifier = pitchMod
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Tap any position to assign or edit a player. Drag players onto another slot to swap positions.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SgTextSecondary
                                )
                            }

                            // Competition substitution rules bar
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SgCardElevated,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Max Subs: $maxSubs ${if (extraTimeSub) "(+1 ET)" else ""}", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            OutlinedButton(onClick = { if (maxSubs > 1) maxSubs-- }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("-") }
                                            OutlinedButton(onClick = { if (maxSubs < 12) maxSubs++ }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("+") }
                                            FilterChip(
                                                selected = extraTimeSub,
                                                onClick = { extraTimeSub = !extraTimeSub },
                                                label = { Text("+1 ET") }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            // Substitutes Section
                            item {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("SUBSTITUTES (${bench.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgSuccessGreen)
                                    Button(onClick = { addingToBench = true }, colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423))) {
                                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Sub")
                                    }
                                }
                            }
                            val hasUnsavedBench = canSubstituteNow && existingLineup != null && bench.any { entry ->
                                existingPlayers.none { it.playerId == entry.player.id }
                            }
                            if (hasUnsavedBench) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = SgWarningYellow.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, SgWarningYellow.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = SgWarningYellow, modifier = Modifier.size(16.dp))
                                            Text(
                                                "Tap SAVE DRAFT or PUBLISH to save new bench players before substituting them on.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SgWarningYellow
                                            )
                                        }
                                    }
                                }
                            }
                            if (bench.isEmpty()) {
                                item { Text("No substitutes selected yet. Tap Add Sub or promote from Not Selected below.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary) }
                            } else {
                                items(bench, key = { "b_${it.player.id}" }) { entry ->
                                    val savedLp = existingPlayers.firstOrNull { it.playerId == entry.player.id }
                                    val isSubbedOff = (savedLp?.subbedOffMinute ?: -1L) >= 0L
                                    val isNowOnPitch = savedLp?.isOnPitch == true
                                    val canSubOn = canSubstituteNow && existingLineup != null && savedLp != null && !isNowOnPitch && !isSubbedOff
                                    Surface(shape = RoundedCornerShape(12.dp), color = SgCardElevated, modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            LineupPlayerAvatar(entry.player.fullName, entry.player.photoUrl, entry.effectiveShirtNumber, teamColor, 34.dp)
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    entry.player.fullName,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        "#${entry.effectiveShirtNumber} · ${entry.effectivePosition}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = SgTextSecondary
                                                    )
                                                    when {
                                                        isSubbedOff -> Text(
                                                            "OFF ${savedLp?.subbedOffMinute}'",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = SgLiveRed
                                                        )
                                                        isNowOnPitch -> Text(
                                                            "ON PITCH",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = SgSuccessGreen
                                                        )
                                                        canSubstituteNow && existingLineup != null && savedLp == null -> Text(
                                                            "UNSAVED",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = SgWarningYellow
                                                        )
                                                    }
                                                }
                                            }
                                            if (canSubOn) {
                                                Button(
                                                    onClick = {
                                                        subTargetPlayerOff = null
                                                        subTargetPlayerOn = savedLp
                                                        showInlineSubDialog = true
                                                    },
                                                    enabled = !isBusy,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = SgSuccessGreen,
                                                        contentColor = Color(0xFF001A0C)
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("bench_sub_on_${entry.player.id}")
                                                ) {
                                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("SUB ON", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                                                }
                                            }
                                            if (!isNowOnPitch && !isSubbedOff) {
                                                IconButton(onClick = { bench = bench.filterNot { it.player.id == entry.player.id } }) {
                                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove sub", tint = SgLiveRed)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item { HorizontalDivider(color = Color.White.copy(alpha = 0.1f)) }
                            item {
                                Text("NOT SELECTED (${unselectedPlayers.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextSecondary)
                            }
                            items(unselectedPlayers, key = { "u_${it.id}" }) { p ->
                                Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF0F1824), modifier = Modifier.fillMaxWidth()) {
                                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        LineupPlayerAvatar(p.fullName, p.photoUrl, p.shirtNumber.toInt(), teamColor, 32.dp)
                                        Column(Modifier.weight(1f)) {
                                            Text(p.fullName, style = MaterialTheme.typography.bodyMedium, color = SgTextMain)
                                            Text("#${p.shirtNumber} · ${p.position} · ${p.nationality}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                        }
                                        TextButton(onClick = { bench = bench + DraftBenchEntry(p) }) { Text("+ Bench") }
                                    }
                                }
                            }
                        }

                        2 -> {
                            // Live Formation, Substitution & Captain Change Controls
                            if (existingLineup != null && canSubstituteNow) {
                                item {
                                    Surface(shape = RoundedCornerShape(14.dp), color = SgCardElevated, modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("IN-MATCH TACTICAL CHANGES (${clockSnap.shortMinuteLabel})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                                            Button(
                                                onClick = {
                                                    subTargetPlayerOn = null
                                                    subTargetPlayerOff = null
                                                    showInlineSubDialog = true
                                                },
                                                enabled = !isBusy,
                                                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("lineup_make_substitution_btn")
                                            ) {
                                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("MAKE SUBSTITUTION", fontWeight = FontWeight.Bold)
                                            }
                                            Text("Quick Formation Change", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                FormationCatalog.templates.take(6).forEach { tpl ->
                                                    FilterChip(
                                                        selected = existingLineup.formation == tpl.code,
                                                        onClick = {
                                                            onLiveFormationChange(existingLineup, existingPlayers.filter { it.isOnPitch }, tpl.code, clockSnap.minuteForEvent)
                                                        },
                                                        label = { Text(tpl.code) }
                                                    )
                                                }
                                            }
                                            Text("Pass Captain Armband", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                existingPlayers.filter { it.isOnPitch }.forEach { lp ->
                                                    FilterChip(
                                                        selected = lp.isCaptain,
                                                        onClick = {
                                                            onLiveCaptainChange(existingLineup, existingPlayers, lp, clockSnap.minuteForEvent)
                                                        },
                                                        label = { Text("#${lp.shirtNumber} ${lp.fullName.substringAfterLast(" ")}") }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Text("SUBSTITUTION HISTORY", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                            }
                            val teamSubs = matchSubstitutions.filter { it.teamSide.equals(activeSide, true) }
                            if (teamSubs.isEmpty()) {
                                item { Text("No substitutions recorded yet.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary) }
                            } else {
                                items(teamSubs, key = { it.id }) { sub ->
                                    SubstitutionRowBadge(
                                        playerOffNumber = sub.playerOffNumber.toInt(),
                                        playerOffName = sub.playerOffName,
                                        playerOnNumber = sub.playerOnNumber.toInt(),
                                        playerOnName = sub.playerOnName,
                                        minuteLabel = MatchClockEngine.formatEventMinute(sub.minute.toInt(), sub.extraMinute.toInt()),
                                        reason = sub.reason + if (sub.isException) " *" else ""
                                    )
                                }
                            }

                            item {
                                Text("STARTING XI & CHANGE AUDIT LOG", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextSecondary)
                            }
                            val hist = existingLineup?.historySummary.orEmpty()
                            if (hist.isEmpty()) {
                                item { Text("No saved history yet.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary) }
                            } else {
                                items(hist) { line ->
                                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF0F1824), modifier = Modifier.fillMaxWidth()) {
                                        Text(line, style = MaterialTheme.typography.labelSmall, color = SgTextMain, modifier = Modifier.padding(10.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Action Bar: SAVE DRAFT / PREVIEW LINEUP / CONFIRM LINEUP / PUBLISH LINEUP
                Surface(color = SgCardElevated, tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSaveLineup(buildSubmission(LineupStatus.DRAFT)) },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("save_draft_lineup_btn")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("SAVE DRAFT", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { showPreviewModal = true },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("preview_lineup_btn")
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PREVIEW", fontSize = 11.sp)
                        }
                        Button(
                            onClick = { onSaveLineup(buildSubmission(LineupStatus.CONFIRMED)) },
                            enabled = !isBusy && isValidComplete,
                            colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                            modifier = Modifier.testTag("confirm_lineup_btn")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("CONFIRM", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onSaveLineup(buildSubmission(LineupStatus.PUBLISHED)) },
                            enabled = !isBusy && isValidComplete,
                            colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001A0C)),
                            modifier = Modifier.testTag("publish_lineup_btn")
                        ) {
                            Icon(Icons.Rounded.PublishedWithChanges, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PUBLISH", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomLineRow(label: String, count: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onChange(count - 1) }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("-") }
            Text("$count", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
            OutlinedButton(onClick = { onChange(count + 1) }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("+") }
        }
    }
}

@Composable
private fun PlayerSelectionDialog(
    title: String,
    teamName: String,
    teamId: String,
    globalTeamId: String,
    teamColorHex: String,
    defaultPosition: String,
    candidates: List<TournamentPlayerDoc>,
    assignedIds: Set<String>,
    onDismiss: () -> Unit,
    onSelectPlayer: (TournamentPlayerDoc) -> Unit,
    onCreatePlayer: (NewPlayerFromLineupRequest, onCreated: (TournamentPlayerDoc) -> Unit) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showCreateForm by remember { mutableStateOf(false) }

    var newName by remember { mutableStateOf("") }
    var newShirt by remember { mutableStateOf("") }
    var newPos by remember { mutableStateOf(defaultPosition) }
    var newNat by remember { mutableStateOf("") }
    var newDob by remember { mutableStateOf("") }
    var newPhotoUri by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) newPhotoUri = uri.toString()
    }

    val filtered = remember(candidates, query) {
        if (query.isBlank()) candidates
        else candidates.filter {
            it.fullName.contains(query, ignoreCase = true) ||
                it.shirtNumber.toString().contains(query) ||
                it.position.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (showCreateForm) "ADD NEW PLAYER" else title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
        text = {
            if (!showCreateForm) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        label = { Text("Search name, #number, or position") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { showCreateForm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001A0C)),
                        modifier = Modifier.fillMaxWidth().testTag("lineup_add_new_player_btn")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ADD NEW PLAYER")
                    }
                    LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (filtered.isEmpty()) {
                            item { Text("No matching players in $teamName. Tap ADD NEW PLAYER above.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary) }
                        } else {
                            items(filtered, key = { it.id }) { p ->
                                val alreadyAssigned = p.id in assignedIds
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (alreadyAssigned) SgPrimaryBlue.copy(alpha = 0.14f) else SgCardElevated,
                                    modifier = Modifier.fillMaxWidth().clickable { onSelectPlayer(p) }
                                ) {
                                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        LineupPlayerAvatar(p.fullName, p.photoUrl, p.shirtNumber.toInt(), teamColorHex, 34.dp)
                                        Column(Modifier.weight(1f)) {
                                            Text(p.fullName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("#${p.shirtNumber} · ${p.position}${if (alreadyAssigned) " · Assigned" else ""}", style = MaterialTheme.typography.labelSmall, color = if (alreadyAssigned) SgPrimaryBlue else SgTextSecondary)
                                        }
                                        Icon(Icons.Rounded.Add, contentDescription = "Select", tint = SgPrimaryBlue)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newShirt, onValueChange = { newShirt = it.filter(Char::isDigit).take(2) }, label = { Text("Shirt # *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = newPos, onValueChange = { newPos = it.uppercase().take(4) }, label = { Text("Position *") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newNat, onValueChange = { newNat = it }, label = { Text("Nationality") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = newDob, onValueChange = { newDob = it }, label = { Text("DOB (optional)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (newPhotoUri.isBlank()) "Attach Player Photo (optional)" else "Photo Selected")
                    }
                    Text("Saved to global player DB (duplicate check enabled) & linked to $teamName.", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                }
            }
        },
        confirmButton = {
            if (showCreateForm) {
                Button(
                    enabled = newName.trim().length >= 2 && (newShirt.toIntOrNull() ?: 0) in 1..99,
                    onClick = {
                        onCreatePlayer(
                            NewPlayerFromLineupRequest(
                                teamId = teamId,
                                globalTeamId = globalTeamId,
                                teamName = teamName,
                                fullName = newName.trim(),
                                shirtNumber = newShirt.toInt().coerceIn(1, 99),
                                position = newPos.ifBlank { defaultPosition },
                                nationality = newNat.trim(),
                                dateOfBirth = newDob.trim(),
                                photoUrl = newPhotoUri
                            )
                        ) { /* handled by caller */ }
                    }
                ) { Text("Save & Place Player") }
            } else {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        },
        dismissButton = {
            if (showCreateForm) {
                TextButton(onClick = { showCreateForm = false }) { Text("Back") }
            }
        }
    )
}
