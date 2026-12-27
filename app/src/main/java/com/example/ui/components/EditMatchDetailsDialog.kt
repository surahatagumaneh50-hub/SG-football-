package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.MatchStatus
import com.example.data.model.TournamentMatchDoc
import com.example.data.model.TournamentTeamDoc
import com.example.data.remote.SgFootballRepository
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

/**
 * Shared Edit Match Details dialog used across both Super Admin Matches and Tournament Admin Fixtures.
 * Supports rescheduling, editing teams (pre-match only), round/matchday/group, venue, referee,
 * status (Scheduled / Postponed / Cancelled), inline conflict warnings, and confirmed deletion.
 */
@Composable
fun EditMatchDetailsDialog(
    match: TournamentMatchDoc,
    teams: List<TournamentTeamDoc>,
    allMatches: List<TournamentMatchDoc>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (SgFootballRepository.MatchDetailsUpdate) -> Unit,
    onDelete: () -> Unit
) {
    val activeTeams = remember(teams) { teams.filter { it.registrationStatus != "REMOVED" } }
    val isPreMatch = match.status in setOf(
        MatchStatus.SCHEDULED.name,
        MatchStatus.POSTPONED.name,
        MatchStatus.CANCELLED.name
    )

    var selectedHomeId by remember(match.id) { mutableStateOf(match.homeTeamId) }
    var selectedAwayId by remember(match.id) { mutableStateOf(match.awayTeamId) }
    var roundName by remember(match.id) { mutableStateOf(match.roundName) }
    var matchdayText by remember(match.id) { mutableStateOf(match.matchday.coerceAtLeast(1L).toString()) }
    var groupName by remember(match.id) { mutableStateOf(match.groupName) }
    var kickoffDate by remember(match.id) { mutableStateOf(match.kickoffDate) }
    var kickoffTime by remember(match.id) { mutableStateOf(match.kickoffTime) }
    var venue by remember(match.id) { mutableStateOf(match.venue) }
    var referee by remember(match.id) { mutableStateOf(match.referee) }
    var status by remember(match.id) {
        mutableStateOf(
            if (isPreMatch) match.status else MatchStatus.SCHEDULED.name
        )
    }
    var showDeleteConfirm by remember(match.id) { mutableStateOf(false) }

    val homeTeam = activeTeams.firstOrNull { it.id == selectedHomeId }
    val awayTeam = activeTeams.firstOrNull { it.id == selectedAwayId }
    val matchdayInt = matchdayText.toIntOrNull()

    val validationError = when {
        isPreMatch && activeTeams.size >= 2 && selectedHomeId == selectedAwayId ->
            "Home and away teams must be different."
        roundName.isBlank() ->
            "Round name is required."
        matchdayInt == null || matchdayInt < 1 || matchdayInt > 100 ->
            "Matchday must be a number between 1 and 100."
        else -> null
    }

    val scheduleWarning = remember(selectedHomeId, selectedAwayId, kickoffDate, kickoffTime, allMatches, match.id) {
        if (kickoffDate.isBlank() || kickoffTime.isBlank()) return@remember null
        val overlapping = allMatches.firstOrNull { other ->
            other.id != match.id &&
                other.kickoffDate.equals(kickoffDate.trim(), true) &&
                other.kickoffTime.equals(kickoffTime.trim(), true) &&
                (other.homeTeamId == selectedHomeId || other.awayTeamId == selectedHomeId ||
                    other.homeTeamId == selectedAwayId || other.awayTeamId == selectedAwayId)
        }
        if (overlapping != null) {
            "Overlap: ${overlapping.homeShort} vs ${overlapping.awayShort} is also at $kickoffDate $kickoffTime."
        } else null
    }

    val duplicatePairingWarning = remember(selectedHomeId, selectedAwayId, allMatches, match.id) {
        val dup = allMatches.firstOrNull { other ->
            other.id != match.id &&
                other.homeTeamId == selectedHomeId &&
                other.awayTeamId == selectedAwayId
        }
        if (dup != null && isPreMatch) {
            "Note: ${dup.homeShort} vs ${dup.awayShort} already exists in ${dup.roundName}."
        } else null
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = {
                Text(
                    "Delete Match?",
                    color = SgLiveRed,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Permanently delete ${match.homeTeamName} vs ${match.awayTeamName} (${match.roundName})?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (!isPreMatch) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SgLiveRed.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SgLiveRed.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Warning: This match is ${match.status}. Deleting it may affect tournament standings and recorded history.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SgLiveRed,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        Text(
                            "This action cannot be undone and will be logged in the tournament audit trail.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_delete_match_button")
                ) {
                    Text(if (isBusy) "Deleting…" else "Delete Match")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.EditCalendar, contentDescription = null, tint = SgPrimaryBlue)
                Column {
                    Text("Edit Match Details", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${match.homeShort} vs ${match.awayShort} · ${match.status}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SgSecondaryBlue
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isPreMatch) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SgWarningYellow.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SgWarningYellow.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = SgWarningYellow, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Match is ${match.status}. Teams and status are locked here to protect live events and standings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SgWarningYellow
                            )
                        }
                    }
                }

                // Teams Section
                if (isPreMatch && activeTeams.size >= 2) {
                    Text("Teams", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                    Text("Home Team", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeTeams.forEach { t ->
                            FilterChip(
                                selected = selectedHomeId == t.id,
                                onClick = { selectedHomeId = t.id },
                                label = { Text(t.shortName, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SgPrimaryBlue,
                                    selectedLabelColor = Color(0xFF001423)
                                )
                            )
                        }
                    }
                    Text("Away Team", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeTeams.forEach { t ->
                            FilterChip(
                                selected = selectedAwayId == t.id,
                                onClick = { selectedAwayId = t.id },
                                label = { Text(t.shortName, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SgSuccessGreen,
                                    selectedLabelColor = Color(0xFF001A0C)
                                )
                            )
                        }
                    }
                }

                // Schedule & Officials
                Text("Schedule & Officials", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = kickoffDate,
                        onValueChange = { kickoffDate = it },
                        label = { Text("Date") },
                        placeholder = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = kickoffTime,
                        onValueChange = { kickoffTime = it },
                        label = { Text("Time") },
                        placeholder = { Text("19:00") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }
                OutlinedTextField(
                    value = venue,
                    onValueChange = { venue = it.take(100) },
                    label = { Text("Stadium / Venue") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = referee,
                    onValueChange = { referee = it.take(80) },
                    label = { Text("Referee") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Competition Placement
                Text("Competition Placement", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                OutlinedTextField(
                    value = roundName,
                    onValueChange = { roundName = it.take(60) },
                    label = { Text("Round Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = matchdayText,
                        onValueChange = { matchdayText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Matchday") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it.take(40) },
                        label = { Text("Group (opt)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Match Status
                if (isPreMatch) {
                    Text("Match Status", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            MatchStatus.SCHEDULED.name to "Scheduled",
                            MatchStatus.POSTPONED.name to "Postponed",
                            MatchStatus.CANCELLED.name to "Cancelled"
                        ).forEach { (code, label) ->
                            val chipColor = when (code) {
                                MatchStatus.POSTPONED.name -> SgWarningYellow
                                MatchStatus.CANCELLED.name -> SgLiveRed
                                else -> SgSuccessGreen
                            }
                            FilterChip(
                                selected = status == code,
                                onClick = { status = code },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = chipColor.copy(alpha = 0.25f),
                                    selectedLabelColor = chipColor
                                )
                            )
                        }
                    }
                }

                // Inline Validation & Warnings
                if (scheduleWarning != null) {
                    Text("⚠ $scheduleWarning", style = MaterialTheme.typography.bodySmall, color = SgWarningYellow)
                }
                if (duplicatePairingWarning != null) {
                    Text("ℹ $duplicatePairingWarning", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                }
                if (validationError != null) {
                    Text(validationError, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = SgLiveRed)
                }

                Spacer(Modifier.height(2.dp))
                OutlinedButton(
                    enabled = !isBusy,
                    onClick = { showDeleteConfirm = true },
                    border = BorderStroke(1.dp, SgLiveRed.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SgLiveRed),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_match_button")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete Match")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && validationError == null,
                onClick = {
                    onSave(
                        SgFootballRepository.MatchDetailsUpdate(
                            homeTeam = if (isPreMatch) homeTeam else null,
                            awayTeam = if (isPreMatch) awayTeam else null,
                            roundName = roundName,
                            matchday = matchdayInt ?: 1,
                            groupName = groupName,
                            kickoffDate = kickoffDate,
                            kickoffTime = kickoffTime,
                            venue = venue,
                            referee = referee,
                            status = status
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                modifier = Modifier.testTag("save_match_details_button")
            ) {
                Text(if (isBusy) "Saving…" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
