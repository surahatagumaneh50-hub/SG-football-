package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LineupPlayerDoc
import com.example.data.model.MatchLineupDoc
import com.example.data.model.SubstitutionReason
import com.example.data.model.TournamentMatchDoc
import com.example.domain.MatchClockEngine
import com.example.ui.theme.SgCardElevated
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow

data class LiveSubstitutionSubmission(
    val lineup: MatchLineupDoc,
    val playerOff: LineupPlayerDoc,
    val playerOn: LineupPlayerDoc,
    val minute: Int,
    val extraMinute: Int,
    val reason: SubstitutionReason,
    val notes: String,
    val isException: Boolean,
    val exceptionReason: String
)

/**
 * 6-Step Live Substitution Modal:
 * 1. Team + Remaining Subs rule indicator
 * 2. Player Coming OFF (red downward arrow)
 * 3. Substitute Coming ON (green upward arrow)
 * 4. Match Minute (auto-captured from live clock) + Reason + Optional Notes
 * 5. Rule Limit Guard / Admin Exception Override
 * 6. Preview -> Confirm Substitution
 */
@Composable
fun LiveSubstitutionDialog(
    match: TournamentMatchDoc,
    lineups: List<MatchLineupDoc>,
    lineupPlayers: List<LineupPlayerDoc>,
    initialTeamSide: String? = null,
    initialPlayerOn: LineupPlayerDoc? = null,
    initialPlayerOff: LineupPlayerDoc? = null,
    onDismiss: () -> Unit,
    onConfirm: (LiveSubstitutionSubmission) -> Unit
) {
    val clockSnap = rememberMatchClockSnapshot(match)
    val defaultSide = remember(initialTeamSide, lineups) {
        initialTeamSide?.uppercase()?.takeIf { it == "HOME" || it == "AWAY" }
            ?: lineups.firstOrNull { it.teamSide.equals("HOME", true) }?.teamSide?.uppercase()
            ?: lineups.firstOrNull()?.teamSide?.uppercase()
            ?: "HOME"
    }
    var teamSide by remember { mutableStateOf(defaultSide) }
    val preOnMatches = initialPlayerOn != null && teamSide.equals(defaultSide, true)
    val preOffMatches = initialPlayerOff != null && teamSide.equals(defaultSide, true)
    var step by remember {
        mutableIntStateOf(
            when {
                preOnMatches && preOffMatches -> 2
                preOffMatches -> 1
                else -> 0
            }
        )
    } // 0=Pick OFF, 1=Pick ON, 2=Details, 3=Preview

    val activeLineup = lineups.firstOrNull { it.teamSide.equals(teamSide, true) }
    val onPitch = remember(lineupPlayers, teamSide) {
        lineupPlayers.filter { it.teamSide.equals(teamSide, true) && it.isOnPitch }
    }
    val allBenchEntries = remember(lineupPlayers, teamSide) {
        lineupPlayers.filter { it.teamSide.equals(teamSide, true) && !it.isOnPitch }
    }
    val eligibleSubs = remember(allBenchEntries) {
        allBenchEntries.filter { it.subbedOffMinute < 0L }
    }

    var selectedOff by remember(teamSide) {
        mutableStateOf(if (teamSide.equals(defaultSide, true)) initialPlayerOff else null)
    }
    var selectedOn by remember(teamSide) {
        mutableStateOf(if (teamSide.equals(defaultSide, true)) initialPlayerOn else null)
    }
    var minuteText by remember { mutableStateOf(clockSnap.minuteForEvent.toString()) }
    var extraText by remember { mutableStateOf(clockSnap.extraMinuteForEvent.toString()) }
    var reason by remember {
        mutableStateOf(
            when (match.matchPhase) {
                "HALF_TIME" -> SubstitutionReason.HALF_TIME
                "EXTRA_TIME_1", "EXTRA_TIME_HT", "EXTRA_TIME_2" -> SubstitutionReason.EXTRA_TIME
                else -> SubstitutionReason.TACTICAL
            }
        )
    }
    var notes by remember { mutableStateOf("") }
    var isException by remember { mutableStateOf(false) }
    var exceptionReason by remember { mutableStateOf("") }

    val isExtraTime = match.matchPhase in listOf("EXTRA_TIME_1", "EXTRA_TIME_HT", "EXTRA_TIME_2")
    val allowedMax = activeLineup?.let { it.maxSubstitutions.toInt() + if (isExtraTime && it.extraTimeExtraSub) 1 else 0 } ?: 5
    val used = activeLineup?.substitutionsUsed?.toInt() ?: 0
    val limitReached = used >= allowedMax

    val parsedMin = minuteText.toIntOrNull()?.coerceIn(0, 150) ?: clockSnap.minuteForEvent
    val parsedExtra = extraText.toIntOrNull()?.coerceIn(0, 30) ?: 0
    val minLabel = MatchClockEngine.formatEventMinute(parsedMin, parsedExtra)
    val teamColor = if (teamSide == "HOME") match.homeColorHex.ifBlank { "#00A8FF" } else match.awayColorHex.ifBlank { "#00D26A" }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = SgPrimaryBlue)
                Column {
                    Text("SUBSTITUTION", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black))
                    Text(
                        "Subs used: $used / $allowedMax ${if (isExtraTime && activeLineup?.extraTimeExtraSub == true) "(incl. +1 ET)" else ""} · ${clockSnap.shortMinuteLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (limitReached) SgWarningYellow else SgTextSecondary
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Team selector
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("HOME" to match.homeShort, "AWAY" to match.awayShort).forEach { (side, short) ->
                        FilterChip(
                            selected = teamSide == side,
                            onClick = {
                                if (teamSide != side) {
                                    teamSide = side
                                    step = 0
                                }
                            },
                            label = { Text(short.ifBlank { side }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (activeLineup == null) {
                    Text("No lineup has been created for this team yet. Open CREATE LINEUP first.", style = MaterialTheme.typography.bodySmall, color = SgWarningYellow)
                } else {
                    if (limitReached) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SgWarningYellow.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SgWarningYellow.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = SgWarningYellow, modifier = Modifier.size(16.dp))
                                Text("Competition sub limit reached ($used/$allowedMax). Admin exception required.", style = MaterialTheme.typography.labelSmall, color = SgWarningYellow)
                            }
                        }
                    }

                    // Show pre-selected player pill when launched directly from Bench or Pitch
                    if (step == 0 && selectedOn != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SgSuccessGreen.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SgSuccessGreen.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = SgSuccessGreen, modifier = Modifier.size(16.dp))
                                Text(
                                    "Coming ON: #${selectedOn!!.shirtNumber} ${selectedOn!!.fullName}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SgSuccessGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else if (step == 1 && selectedOff != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SgLiveRed.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SgLiveRed.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = SgLiveRed, modifier = Modifier.size(16.dp))
                                Text(
                                    "Coming OFF: #${selectedOff!!.shirtNumber} ${selectedOff!!.fullName}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SgLiveRed,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    when (step) {
                        0 -> {
                            Text("1. Select player coming OFF", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgLiveRed)
                            LazyColumn(modifier = Modifier.height(230.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                if (onPitch.isEmpty()) {
                                    item { Text("No players currently on the pitch. Save your lineup with Starting XI players first.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary) }
                                }
                                items(onPitch, key = { it.id }) { p ->
                                    val selected = selectedOff?.id == p.id
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) SgLiveRed.copy(alpha = 0.2f) else SgCardElevated,
                                        border = BorderStroke(1.dp, if (selected) SgLiveRed else Color.Transparent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedOff = p
                                                step = if (selectedOn != null) 2 else 1
                                            }
                                            .testTag("sub_off_row_${p.playerId}")
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            LineupPlayerAvatar(p.fullName, p.photoUrl, p.shirtNumber.toInt(), teamColor, 34.dp)
                                            Column(Modifier.weight(1f)) {
                                                Text("#${p.shirtNumber} ${p.fullName}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(p.assignedPosition.ifBlank { p.primaryPosition }, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                            }
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Sub off", tint = SgLiveRed, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                        1 -> {
                            Text("2. Select substitute coming ON", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgSuccessGreen)
                            LazyColumn(modifier = Modifier.height(230.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                if (eligibleSubs.isEmpty()) {
                                    item {
                                        val msg = if (allBenchEntries.isNotEmpty()) {
                                            "All substitutes for this team have already been substituted off."
                                        } else {
                                            "No eligible substitutes saved on the bench. Add players in Lineup Builder → Bench and tap Save Draft or Publish."
                                        }
                                        Text(msg, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                                    }
                                }
                                items(eligibleSubs, key = { it.id }) { p ->
                                    val selected = selectedOn?.id == p.id
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) SgSuccessGreen.copy(alpha = 0.2f) else SgCardElevated,
                                        border = BorderStroke(1.dp, if (selected) SgSuccessGreen else Color.Transparent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedOn = p
                                                step = 2
                                            }
                                            .testTag("sub_on_row_${p.playerId}")
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            LineupPlayerAvatar(p.fullName, p.photoUrl, p.shirtNumber.toInt(), teamColor, 34.dp)
                                            Column(Modifier.weight(1f)) {
                                                Text("#${p.shirtNumber} ${p.fullName}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(p.assignedPosition.ifBlank { p.primaryPosition }, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                            }
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Sub on", tint = SgSuccessGreen, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                        2 -> {
                            Text("3. Minute, Reason & Notes", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                            if (selectedOff != null && selectedOn != null) {
                                Text(
                                    "#${selectedOff!!.shirtNumber} ${selectedOff!!.fullName} OFF → #${selectedOn!!.shirtNumber} ${selectedOn!!.fullName} ON",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = SgTextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = minuteText, onValueChange = { minuteText = it.filter(Char::isDigit).take(3) }, label = { Text("Minute") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = extraText, onValueChange = { extraText = it.filter(Char::isDigit).take(2) }, label = { Text("+Stoppage") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    minuteText = clockSnap.minuteForEvent.toString()
                                    extraText = clockSnap.extraMinuteForEvent.toString()
                                }) { Text("Live") }
                            }
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SubstitutionReason.entries.forEach { r ->
                                    FilterChip(
                                        selected = reason == r,
                                        onClick = { reason = r },
                                        label = { Text(r.label) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423))
                                    )
                                }
                            }
                            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Optional notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            if (limitReached) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = isException, onCheckedChange = { isException = it })
                                    Text("Record authorized rule exception", style = MaterialTheme.typography.labelSmall)
                                }
                                if (isException) {
                                    OutlinedTextField(value = exceptionReason, onValueChange = { exceptionReason = it }, label = { Text("Exception reason *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                        3 -> {
                            Text("PREVIEW SUBSTITUTION", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                            if (selectedOff != null && selectedOn != null) {
                                SubstitutionRowBadge(
                                    playerOffNumber = selectedOff!!.shirtNumber.toInt(),
                                    playerOffName = selectedOff!!.fullName,
                                    playerOnNumber = selectedOn!!.shirtNumber.toInt(),
                                    playerOnName = selectedOn!!.fullName,
                                    minuteLabel = minLabel,
                                    reason = reason.label
                                )
                                if (notes.isNotBlank()) Text("Note: $notes", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                                if (isException) Text("Exception: $exceptionReason", style = MaterialTheme.typography.labelSmall, color = SgWarningYellow)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (activeLineup == null) {
                TextButton(onClick = onDismiss) { Text("Close") }
            } else {
                when (step) {
                    0 -> TextButton(enabled = selectedOff != null, onClick = { step = if (selectedOn != null) 2 else 1 }) { Text("Next") }
                    1 -> TextButton(enabled = selectedOn != null, onClick = { step = 2 }) { Text("Next") }
                    2 -> Button(
                        enabled = selectedOff != null && selectedOn != null && (!limitReached || (isException && exceptionReason.isNotBlank())),
                        onClick = { step = 3 }
                    ) { Text("Preview") }
                    3 -> Button(
                        enabled = selectedOff != null && selectedOn != null && (!limitReached || (isException && exceptionReason.isNotBlank())),
                        onClick = {
                            onConfirm(
                                LiveSubstitutionSubmission(
                                    lineup = activeLineup,
                                    playerOff = selectedOff!!,
                                    playerOn = selectedOn!!,
                                    minute = parsedMin,
                                    extraMinute = parsedExtra,
                                    reason = reason,
                                    notes = notes,
                                    isException = isException,
                                    exceptionReason = exceptionReason
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001A0C)),
                        modifier = Modifier.testTag("confirm_substitution_btn")
                    ) { Text("CONFIRM SUBSTITUTION") }
                }
            }
        },
        dismissButton = {
            Row {
                if (step > 0) {
                    TextButton(onClick = {
                        step = when {
                            step == 2 && preOnMatches && !preOffMatches -> 0
                            else -> step - 1
                        }
                    }) { Text("Back") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
