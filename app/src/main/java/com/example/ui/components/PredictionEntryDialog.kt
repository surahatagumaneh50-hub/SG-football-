package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import com.example.data.model.MatchDetailItem
import com.example.data.model.PredictionDoc
import com.example.data.model.PredictionOutcome
import com.example.data.model.PredictionSettingsDoc
import com.example.data.model.TotalGoalsCategory
import com.example.domain.PredictionEngine
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@Composable
fun PredictionEntryDialog(
    match: MatchDetailItem,
    existing: PredictionDoc?,
    settings: PredictionSettingsDoc,
    isAuthenticated: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSignInPrompt: () -> Unit,
    onConfirm: (
        homeScore: Int,
        awayScore: Int,
        firstScorer: String,
        btts: Boolean?,
        totalGoalsCategory: String,
        friendGroupTag: String
    ) -> Unit
) {
    val locked = PredictionEngine.isPredictionLocked(
        prediction = existing,
        matchStatus = match.status,
        kickoffEpochMillis = match.kickoffAtMillis ?: 0L,
        lockBeforeMinutes = settings.lockMinutesBeforeKickoff
    )

    var homeScore by remember(existing?.effectiveId) { mutableIntStateOf((existing?.predictedHomeScore ?: 1L).toInt()) }
    var awayScore by remember(existing?.effectiveId) { mutableIntStateOf((existing?.predictedAwayScore ?: 0L).toInt()) }
    var firstScorer by remember(existing?.effectiveId) { mutableStateOf(existing?.firstScorerPrediction.orEmpty()) }
    var btts by remember(existing?.effectiveId) { mutableStateOf(existing?.bttsPrediction) }
    var goalsCat by remember(existing?.effectiveId) { mutableStateOf(existing?.totalGoalsCategory.orEmpty()) }
    var groupTag by remember(existing?.effectiveId) { mutableStateOf(existing?.friendGroupTag.orEmpty()) }

    val derivedOutcome = PredictionOutcome.fromScore(homeScore, awayScore)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(if (existing != null) "Update Prediction" else "Match Prediction", style = MaterialTheme.typography.titleLarge)
                Text("Free-to-play entertainment · Points & badges only", style = MaterialTheme.typography.labelSmall, color = SgSuccessGreen)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (locked) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SgLiveRed.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SgLiveRed.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = SgLiveRed)
                            Spacer(Modifier.width(8.dp))
                            Text("Predictions are locked for this match.", style = MaterialTheme.typography.bodySmall, color = SgLiveRed)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${match.competitionName} · ${match.dateLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ScoreStepperColumn(
                                label = match.homeTeam.shortName,
                                colorHex = match.homeTeam.primaryColorHex,
                                score = homeScore,
                                enabled = !locked,
                                onChange = { homeScore = it.coerceIn(0, 15) }
                            )
                            Text("–", style = MaterialTheme.typography.displayMedium, color = SgPrimaryBlue)
                            ScoreStepperColumn(
                                label = match.awayTeam.shortName,
                                colorHex = match.awayTeam.primaryColorHex,
                                score = awayScore,
                                enabled = !locked,
                                onChange = { awayScore = it.coerceIn(0, 15) }
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PredictionOutcome.entries.forEach { o ->
                                FilterChip(
                                    selected = derivedOutcome == o,
                                    enabled = !locked,
                                    onClick = {
                                        when (o) {
                                            PredictionOutcome.HOME_WIN -> if (homeScore <= awayScore) { homeScore = awayScore + 1 }
                                            PredictionOutcome.DRAW -> { awayScore = homeScore }
                                            PredictionOutcome.AWAY_WIN -> if (awayScore <= homeScore) { awayScore = homeScore + 1 }
                                        }
                                    },
                                    label = { Text(o.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                Text(
                    "Scoring: Exact score ${settings.exactScorePoints} pts (replaces ${settings.correctOutcomePoints} pts outcome) · Bonus categories below are optional.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (settings.allowFirstScorer) {
                    OutlinedTextField(
                        value = firstScorer,
                        onValueChange = { firstScorer = it },
                        enabled = !locked,
                        label = { Text("First Goal Scorer (+${settings.firstScorerPoints} pts)") },
                        placeholder = { Text("Optional player name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (settings.allowBtts) {
                    Column {
                        Text("Both Teams to Score (+${settings.bttsPoints} pts)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = btts == true, enabled = !locked, onClick = { btts = if (btts == true) null else true }, label = { Text("Yes") })
                            FilterChip(selected = btts == false, enabled = !locked, onClick = { btts = if (btts == false) null else false }, label = { Text("No") })
                        }
                    }
                }

                if (settings.allowTotalGoals) {
                    Column {
                        Text("Total Goals Category (+${settings.totalGoalsPoints} pts)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TotalGoalsCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = goalsCat == cat.name,
                                    enabled = !locked,
                                    onClick = { goalsCat = if (goalsCat == cat.name) "" else cat.name },
                                    label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = groupTag,
                    onValueChange = { groupTag = it },
                    enabled = !locked,
                    label = { Text("Friends Group Tag (Optional)") },
                    placeholder = { Text("e.g. WeekendCrew") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            if (!isAuthenticated) {
                Button(onClick = { onDismiss(); onSignInPrompt() }) { Text("Sign In to Predict") }
            } else if (!locked) {
                Button(
                    enabled = !isBusy,
                    onClick = { onConfirm(homeScore, awayScore, firstScorer, btts, goalsCat, groupTag) },
                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                    modifier = Modifier.testTag("confirm_prediction_button")
                ) {
                    Text(if (isBusy) "Saving…" else if (existing != null) "Confirm Update" else "Save Prediction")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun ScoreStepperColumn(
    label: String,
    colorHex: String,
    score: Int,
    enabled: Boolean,
    onChange: (Int) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TeamCrestBadge(label, colorHex, 38.dp)
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange(score - 1) }, enabled = enabled) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease $label score", tint = SgWarningYellow)
            }
            Text("$score", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
            IconButton(onClick = { onChange(score + 1) }, enabled = enabled) {
                Icon(Icons.Default.Add, contentDescription = "Increase $label score", tint = SgPrimaryBlue)
            }
        }
    }
}
