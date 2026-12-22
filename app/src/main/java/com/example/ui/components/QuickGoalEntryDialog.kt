package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsSoccer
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LiveEventType
import com.example.data.model.MatchEventDoc
import com.example.data.model.TournamentMatchDoc
import com.example.data.model.TournamentPlayerDoc
import com.example.domain.LiveMatchEngine
import com.example.domain.MatchClockEngine
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCardElevated
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow
import java.util.UUID

/**
 * Two large, high-contrast live operator buttons:
 *   + GOAL – HOME TEAM (score)
 *   + GOAL – AWAY TEAM (score)
 */
@Composable
fun QuickGoalButtonsRow(
    match: TournamentMatchDoc,
    enabled: Boolean = true,
    onGoalHome: () -> Unit,
    onGoalAway: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickGoalTeamButton(
            label = "+ GOAL – ${match.homeTeamName.ifBlank { match.homeShort.ifBlank { "HOME" } }}",
            score = match.homeScore.toInt(),
            accentHex = match.homeColorHex,
            enabled = enabled,
            tag = "quick_goal_home_button",
            onClick = onGoalHome,
            modifier = Modifier.weight(1f)
        )
        QuickGoalTeamButton(
            label = "+ GOAL – ${match.awayTeamName.ifBlank { match.awayShort.ifBlank { "AWAY" } }}",
            score = match.awayScore.toInt(),
            accentHex = match.awayColorHex,
            enabled = enabled,
            tag = "quick_goal_away_button",
            onClick = onGoalAway,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickGoalTeamButton(
    label: String,
    score: Int,
    accentHex: String,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = remember(accentHex) { parseHexColor(accentHex, SgSuccessGreen) }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) SgSuccessGreen.copy(alpha = 0.16f) else SgBgSecondary,
        border = BorderStroke(1.5.dp, if (enabled) accent.copy(alpha = 0.85f) else SgBorder),
        modifier = modifier
            .heightIn(min = 68.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SportsSoccer,
                        contentDescription = null,
                        tint = if (enabled) SgSuccessGreen else SgTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (enabled) SgTextMain else SgTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Tap to log goal",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (enabled) SgSuccessGreen else SgTextSecondary
                )
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = score.toString(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }
        }
    }
}

/** Payload passed on final goal confirmation. */
data class QuickGoalSubmission(
    val idempotencyKey: String,
    val teamSide: String,
    val teamId: String,
    val teamName: String,
    val scorerId: String,
    val scorerName: String,
    val assistId: String,
    val assistName: String,
    val goalType: LiveEventType,
    val matchMinute: Int,
    val extraMinute: Int,
    val period: String,
    val description: String,
    val mediaUrl: String,
    val mediaType: String
)

/**
 * Fast 3-step + Preview Quick Goal Entry modal.
 * Uses a stable idempotencyKey per open modal so duplicate submissions are impossible.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickGoalEntryDialog(
    match: TournamentMatchDoc,
    teamSide: String,
    players: List<TournamentPlayerDoc>,
    allowUnlistedScorer: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (QuickGoalSubmission) -> Unit
) {
    val teamId = if (teamSide == "HOME") match.homeTeamId else match.awayTeamId
    val teamName = if (teamSide == "HOME") match.homeTeamName.ifBlank { "Home Team" } else match.awayTeamName.ifBlank { "Away Team" }
    val teamShort = if (teamSide == "HOME") match.homeShort.ifBlank { "HOM" } else match.awayShort.ifBlank { "AWY" }

    val idempotencyKey = remember(match.id, teamSide) { "g_${UUID.randomUUID().toString().replace("-", "").take(20)}" }
    val clockSnap = rememberMatchClockSnapshot(match)
    val squad = remember(players, teamId) {
        players.filter { it.teamId == teamId }.sortedBy { it.shirtNumber }
    }

    var step by remember { mutableIntStateOf(0) } // 0=Scorer, 1=Type, 2=Details, 3=Confirm Preview
    var searchQuery by remember { mutableStateOf("") }
    var selectedScorer by remember { mutableStateOf<TournamentPlayerDoc?>(null) }
    var useUnlisted by remember { mutableStateOf(false) }
    var unlistedName by remember { mutableStateOf("") }
    var goalType by remember { mutableStateOf(LiveEventType.GOAL) }
    var selectedAssist by remember { mutableStateOf<TournamentPlayerDoc?>(null) }
    var minuteText by remember(match.id, teamSide) { mutableStateOf(clockSnap.minuteForEvent.toString()) }
    var extraText by remember(match.id, teamSide) { mutableStateOf(clockSnap.extraMinuteForEvent.toString()) }
    var description by remember { mutableStateOf("") }
    var mediaUrl by remember { mutableStateOf("") }
    var mediaType by remember { mutableStateOf("") }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            mediaUrl = uri.toString()
            mediaType = if (uri.toString().contains("video", ignoreCase = true)) "VIDEO" else "IMAGE"
        }
    }

    val filteredSquad = remember(squad, searchQuery) {
        if (searchQuery.isBlank()) squad
        else squad.filter {
            it.fullName.contains(searchQuery.trim(), ignoreCase = true) ||
                it.shirtNumber.toString().contains(searchQuery.trim())
        }
    }

    val effectiveScorerId = if (useUnlisted) "" else (selectedScorer?.id ?: "")
    val effectiveScorerName = if (useUnlisted) unlistedName.trim().ifBlank { "Unknown Scorer" } else (selectedScorer?.fullName ?: "")
    val effectiveAssistId = if (goalType == LiveEventType.OWN_GOAL || goalType == LiveEventType.PENALTY_GOAL || selectedAssist?.id == effectiveScorerId) "" else (selectedAssist?.id ?: "")
    val effectiveAssistName = if (effectiveAssistId.isBlank()) "" else (selectedAssist?.fullName ?: "")
    val parsedMin = (minuteText.toIntOrNull() ?: clockSnap.minuteForEvent).coerceIn(0, 150)
    val parsedExtra = (extraText.toIntOrNull() ?: 0).coerceIn(0, 30)
    val minuteLabel = MatchClockEngine.formatEventMinute(parsedMin, parsedExtra)
    val (projHome, projAway) = LiveMatchEngine.projectedScoreAfterGoal(match, teamSide, goalType)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (step == 3) "Confirm Goal" else "GOAL – $teamName",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = SgSuccessGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SgCardElevated
                    ) {
                        Text(
                            text = clockSnap.livePillText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (clockSnap.isRunning) SgLiveRed else SgWarningYellow,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("1. Scorer", "2. Type", "3. Details", "Confirm").forEachIndexed { idx, label ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (step == idx) SgPrimaryBlue else SgBgSecondary,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = idx < 3 || (effectiveScorerName.isNotBlank())) { step = idx }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (step == idx) Color(0xFF001423) else SgTextSecondary,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        },
        text = {
            when (step) {
                0 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Search squad by name or #") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("quick_goal_scorer_search")
                        )
                        if (allowUnlistedScorer) {
                            Surface(
                                onClick = {
                                    useUnlisted = true
                                    selectedScorer = null
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (useUnlisted) SgWarningYellow.copy(alpha = 0.16f) else SgBgSecondary,
                                border = BorderStroke(1.dp, if (useUnlisted) SgWarningYellow else SgBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.PersonOff, contentDescription = null, tint = SgWarningYellow, modifier = Modifier.size(18.dp))
                                    Text("Unknown / Unlisted Scorer", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = SgTextMain)
                                }
                            }
                            if (useUnlisted) {
                                OutlinedTextField(
                                    value = unlistedName,
                                    onValueChange = { unlistedName = it },
                                    label = { Text("Scorer name (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        if (filteredSquad.isEmpty()) {
                            Text(
                                text = "No registered squad players found for $teamShort.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SgTextSecondary,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filteredSquad, key = { it.id }) { p ->
                                    val picked = !useUnlisted && selectedScorer?.id == p.id
                                    Surface(
                                        onClick = {
                                            selectedScorer = p
                                            useUnlisted = false
                                            step = 1 // fast flow: advance immediately on tap
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (picked) SgPrimaryBlue.copy(alpha = 0.18f) else SgBgSecondary,
                                        border = BorderStroke(1.dp, if (picked) SgPrimaryBlue else SgBorder),
                                        modifier = Modifier.fillMaxWidth().testTag("scorer_option_${p.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(SgCardElevated),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "#${p.shirtNumber}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = SgSecondaryBlue
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(p.fullName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = SgTextMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${p.position} · ${p.goals}G ${p.assists}A", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                            }
                                            if (picked) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text("Select Goal Type:", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LiveEventType.quickGoalTypes.forEach { t ->
                                FilterChip(
                                    selected = goalType == t,
                                    onClick = { goalType = t },
                                    label = { Text(t.label, fontWeight = if (goalType == t) FontWeight.Bold else FontWeight.Normal) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = parseHexColor(t.badgeColorHex, SgSuccessGreen).copy(alpha = 0.28f),
                                        selectedLabelColor = SgTextMain
                                    ),
                                    modifier = Modifier.testTag("goal_type_${t.name.lowercase()}")
                                )
                            }
                        }
                        if (goalType == LiveEventType.PENALTY_GOAL) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SgWarningYellow.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, SgWarningYellow.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "Normal match-play penalty goal. Kept strictly separate from penalty shootout attempts.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SgWarningYellow,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        if (goalType == LiveEventType.OWN_GOAL) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SgLiveRed.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, SgLiveRed.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "Own Goal: Score point will be awarded to the opposing team ($projHome - $projAway).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SgLiveRed,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
                2 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = minuteText,
                                onValueChange = { minuteText = it.filter(Char::isDigit) },
                                label = { Text("Min") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = extraText,
                                onValueChange = { extraText = it.filter(Char::isDigit) },
                                label = { Text("+Stoppage") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    minuteText = clockSnap.minuteForEvent.toString()
                                    extraText = clockSnap.extraMinuteForEvent.toString()
                                }
                            ) { Text("Live", maxLines = 1) }
                        }

                        if (goalType != LiveEventType.OWN_GOAL && goalType != LiveEventType.PENALTY_GOAL) {
                            Text("Assist Provider (optional):", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue)
                            val assistCandidates = squad.filter { it.id != effectiveScorerId }
                            if (assistCandidates.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    FilterChip(
                                        selected = selectedAssist == null,
                                        onClick = { selectedAssist = null },
                                        label = { Text("None") }
                                    )
                                    assistCandidates.take(12).forEach { p ->
                                        FilterChip(
                                            selected = selectedAssist?.id == p.id,
                                            onClick = { selectedAssist = p },
                                            label = { Text("#${p.shirtNumber} ${p.fullName.substringBefore(' ')}") }
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Description (optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Zero-permission Photo Picker for optional image/video attachment
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    mediaPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (mediaUrl.isBlank()) "Attach Photo/Video" else "$mediaType Attached", maxLines = 1)
                            }
                            if (mediaUrl.isNotBlank()) {
                                IconButton(onClick = { mediaUrl = ""; mediaType = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove attachment", tint = SgLiveRed)
                                }
                            }
                        }
                    }
                }
                else -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SgCardElevated,
                        border = BorderStroke(1.dp, SgSuccessGreen.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("NEW SCORE PREVIEW", style = MaterialTheme.typography.labelSmall, color = SgSuccessGreen, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${match.homeShort.ifBlank { "HOM" }}  $projHome - $projAway  ${match.awayShort.ifBlank { "AWY" }}",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            HorizontalDivider(color = SgBorder)
                            PreviewRow("Team", teamName)
                            PreviewRow("Scorer", effectiveScorerName.ifBlank { "Unknown Scorer" })
                            PreviewRow("Assist", effectiveAssistName.ifBlank { "None" })
                            PreviewRow("Goal Type", goalType.label + if (goalType == LiveEventType.PENALTY_GOAL) " (Normal Play)" else "")
                            PreviewRow("Minute", "$minuteLabel (${clockSnap.periodLabel})")
                            if (mediaType.isNotBlank()) PreviewRow("Attachment", mediaType)
                            if (description.isNotBlank()) PreviewRow("Note", description.trim())
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (step < 3) {
                Button(
                    enabled = step != 0 || effectiveScorerName.isNotBlank(),
                    onClick = { step = (step + 1).coerceAtMost(3) },
                    modifier = Modifier.testTag("quick_goal_next_button")
                ) { Text(if (step == 2) "Preview Goal" else "Next") }
            } else {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001A0C)),
                    onClick = {
                        onConfirm(
                            QuickGoalSubmission(
                                idempotencyKey = idempotencyKey,
                                teamSide = teamSide,
                                teamId = teamId,
                                teamName = teamName,
                                scorerId = effectiveScorerId,
                                scorerName = effectiveScorerName.ifBlank { "Unknown Scorer" },
                                assistId = effectiveAssistId,
                                assistName = effectiveAssistName,
                                goalType = goalType,
                                matchMinute = parsedMin,
                                extraMinute = parsedExtra,
                                period = match.matchPhase.ifBlank { clockSnap.periodLabel },
                                description = description,
                                mediaUrl = mediaUrl,
                                mediaType = mediaType
                            )
                        )
                    },
                    modifier = Modifier.testTag("quick_goal_confirm_button")
                ) { Text("CONFIRM GOAL", fontWeight = FontWeight.ExtraBold) }
            }
        },
        dismissButton = {
            if (step > 0) {
                TextButton(onClick = { step -= 1 }) { Text("Back") }
            } else {
                TextButton(onClick = onDismiss) { Text("CANCEL") }
            }
        }
    )
}

@Composable
private fun PreviewRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
        Spacer(Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Authorized Goal Correction dialog with mandatory audit reason. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalCorrectionDialog(
    event: MatchEventDoc,
    match: TournamentMatchDoc,
    players: List<TournamentPlayerDoc>,
    onDismiss: () -> Unit,
    onSave: (
        newScorerId: String,
        newScorerName: String,
        newAssistId: String,
        newAssistName: String,
        newGoalType: LiveEventType,
        newMinute: Int,
        newExtraMinute: Int,
        newDescription: String,
        reason: String
    ) -> Unit
) {
    val squad = remember(players, event.teamId) {
        players.filter { it.teamId == event.teamId }.sortedBy { it.shirtNumber }
    }
    var scorerId by remember(event.id) { mutableStateOf(event.playerId) }
    var scorerName by remember(event.id) { mutableStateOf(event.playerName) }
    var assistId by remember(event.id) { mutableStateOf(event.assistPlayerId) }
    var assistName by remember(event.id) { mutableStateOf(event.assistPlayerName) }
    var goalType by remember(event.id) { mutableStateOf(LiveEventType.fromRaw(event.eventType)) }
    var minuteText by remember(event.id) { mutableStateOf(event.minute.toString()) }
    var extraText by remember(event.id) { mutableStateOf(event.extraMinute.toString()) }
    var description by remember(event.id) { mutableStateOf("") }
    var reason by remember(event.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Correct Goal Event") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text("Team: ${event.teamName} · Every correction is logged with operator, timestamp, and reason.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                Text("Goal Type:", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LiveEventType.quickGoalTypes.forEach { t ->
                        FilterChip(selected = goalType == t, onClick = { goalType = t }, label = { Text(t.label, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Text("Scorer:", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                if (squad.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        squad.take(12).forEach { p ->
                            FilterChip(
                                selected = scorerId == p.id,
                                onClick = { scorerId = p.id; scorerName = p.fullName },
                                label = { Text("#${p.shirtNumber} ${p.fullName.substringBefore(' ')}") }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = scorerName,
                    onValueChange = { scorerName = it; scorerId = squad.firstOrNull { p -> p.fullName.equals(it.trim(), true) }?.id ?: "" },
                    label = { Text("Scorer Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (goalType != LiveEventType.OWN_GOAL && goalType != LiveEventType.PENALTY_GOAL) {
                    Text("Assist:", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = assistId.isBlank() && assistName.isBlank(), onClick = { assistId = ""; assistName = "" }, label = { Text("None") })
                        squad.filter { it.id != scorerId }.take(10).forEach { p ->
                            FilterChip(
                                selected = assistId == p.id,
                                onClick = { assistId = p.id; assistName = p.fullName },
                                label = { Text("#${p.shirtNumber} ${p.fullName.substringBefore(' ')}") }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = minuteText, onValueChange = { minuteText = it.filter(Char::isDigit) }, label = { Text("Min") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = extraText, onValueChange = { extraText = it.filter(Char::isDigit) }, label = { Text("+Stoppage") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Updated note (optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason for correction (required)") },
                    isError = reason.isBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("goal_correction_reason")
                )
            }
        },
        confirmButton = {
            Button(
                enabled = reason.isNotBlank() && scorerName.isNotBlank(),
                onClick = {
                    onSave(
                        scorerId, scorerName, assistId, assistName, goalType,
                        (minuteText.toIntOrNull() ?: event.minute.toInt()).coerceIn(0, 150),
                        (extraText.toIntOrNull() ?: 0).coerceIn(0, 30),
                        description, reason.trim()
                    )
                }
            ) { Text("Save Correction") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
