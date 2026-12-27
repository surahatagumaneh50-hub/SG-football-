package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MatchStatus
import com.example.data.model.PredictionSettingsDoc
import com.example.data.model.TournamentMatchDoc
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow
import com.example.viewmodel.PredictionsViewModel

@Composable
fun AdminPredictionsSection(
    predictionsVm: PredictionsViewModel,
    matches: List<TournamentMatchDoc>,
    tournamentId: String
) {
    val settings by predictionsVm.settings.collectAsStateWithLifecycle()
    val allPreds by predictionsVm.allPredictions.collectAsStateWithLifecycle()
    val logs by predictionsVm.calculationLogs.collectAsStateWithLifecycle()
    val isBusy by predictionsVm.busy.collectAsStateWithLifecycle()

    var enabled by remember(settings) { mutableStateOf(settings.predictionsEnabled) }
    var voidPostponed by remember(settings) { mutableStateOf(settings.voidOnPostponed) }
    var exactPts by remember(settings) { mutableStateOf(settings.exactScorePoints.toString()) }
    var outcomePts by remember(settings) { mutableStateOf(settings.correctOutcomePoints.toString()) }
    var scorerPts by remember(settings) { mutableStateOf(settings.firstScorerPoints.toString()) }
    var bttsPts by remember(settings) { mutableStateOf(settings.bttsPoints.toString()) }
    var goalsPts by remember(settings) { mutableStateOf(settings.totalGoalsPoints.toString()) }
    var lockMins by remember(settings) { mutableStateOf(settings.lockMinutesBeforeKickoff.toString()) }

    val scorableMatches = remember(matches) {
        matches.filter {
            val st = MatchStatus.fromRaw(it.status)
            st == MatchStatus.FINISHED || st == MatchStatus.CANCELLED || st == MatchStatus.ABANDONED || st == MatchStatus.POSTPONED
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("PREDICTION MANAGEMENT", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = SgPrimaryBlue)
            Text("Free-to-play entertainment scoring · Admins can configure rules & recalculate official results, never alter users' picks.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminMetricBox("Total Picks", "${allPreds.size}", SgPrimaryBlue, Modifier.weight(1f))
                AdminMetricBox("Scored", "${allPreds.count { it.calculationStatus == "SCORED" }}", SgSuccessGreen, Modifier.weight(1f))
                AdminMetricBox("Participants", "${allPreds.map { it.userId }.distinct().size}", SgWarningYellow, Modifier.weight(1f))
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Scoring Rules & Availability", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Enable Match Predictions", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Void Postponed Matches", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = voidPostponed, onCheckedChange = { voidPostponed = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(exactPts, { exactPts = it.filter(Char::isDigit) }, label = { Text("Exact pts") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(outcomePts, { outcomePts = it.filter(Char::isDigit) }, label = { Text("Outcome pts") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(lockMins, { lockMins = it.filter(Char::isDigit) }, label = { Text("Lock min") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(scorerPts, { scorerPts = it.filter(Char::isDigit) }, label = { Text("1st Scorer") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(bttsPts, { bttsPts = it.filter(Char::isDigit) }, label = { Text("BTTS pts") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(goalsPts, { goalsPts = it.filter(Char::isDigit) }, label = { Text("Goals cat") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Button(
                        enabled = !isBusy,
                        onClick = {
                            predictionsVm.saveSettings(
                                PredictionSettingsDoc(
                                    predictionsEnabled = enabled,
                                    exactScorePoints = exactPts.toLongOrNull() ?: 7L,
                                    correctOutcomePoints = outcomePts.toLongOrNull() ?: 3L,
                                    firstScorerPoints = scorerPts.toLongOrNull() ?: 2L,
                                    bttsPoints = bttsPts.toLongOrNull() ?: 2L,
                                    totalGoalsPoints = goalsPts.toLongOrNull() ?: 2L,
                                    voidOnPostponed = voidPostponed,
                                    lockMinutesBeforeKickoff = lockMins.toLongOrNull() ?: 0L
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Save Prediction Settings")
                    }
                }
            }
        }

        item {
            Text("OFFICIAL RESULT SCORING (${scorableMatches.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue)
        }
        if (scorableMatches.isEmpty()) {
            item {
                Text("No finished, postponed, cancelled, or abandoned matches in the selected tournament yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(scorableMatches, key = { it.id }) { m ->
                val fullMatchId = "$tournamentId:${m.id}"
                val count = allPreds.count { it.matchId == fullMatchId }
                val alreadyScored = allPreds.any { it.matchId == fullMatchId && it.calculationStatus == "SCORED" }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${m.homeShort} ${m.homeScore}–${m.awayScore} ${m.awayShort}", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text("${m.status} · $count prediction(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            enabled = !isBusy,
                            onClick = {
                                predictionsVm.scoreOfficialMatch(
                                    matchId = fullMatchId,
                                    tournamentId = tournamentId,
                                    matchLabel = "${m.homeShort} vs ${m.awayShort}",
                                    officialHomeScore = m.homeScore.toInt(),
                                    officialAwayScore = m.awayScore.toInt(),
                                    officialFirstScorer = "",
                                    matchStatus = MatchStatus.fromRaw(m.status),
                                    isRecalculation = alreadyScored
                                )
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(if (alreadyScored) "Recalculate" else "Score Match")
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("CALCULATION AUDIT LOGS (${logs.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgWarningYellow)
        }
        items(logs.take(20), key = { it.id }) { log ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp)) {
                    Text("${log.matchLabel} · ${log.officialScoreLabel} (v${log.calculationVersion})", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
                    Text("${log.predictionsProcessed} picks · ${log.totalPointsAwarded} pts awarded · ${log.note}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AdminMetricBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, color.copy(alpha = 0.4f)), modifier = modifier) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
