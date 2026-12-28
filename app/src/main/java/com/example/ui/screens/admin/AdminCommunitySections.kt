package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.data.model.ArticleStatus
import com.example.data.model.FantasyCompetitionDoc
import com.example.data.model.FantasyGameweekDoc
import com.example.data.model.FantasyScoringRulesDoc
import com.example.data.model.NewsArticleDoc
import com.example.data.model.PollDoc
import com.example.data.model.PollOption
import com.example.data.model.PollStatus
import com.example.data.model.PollType
import com.example.data.model.UserXpDoc
import com.example.data.model.XpConfigDoc
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPollsSection(
    polls: List<PollDoc>,
    onSavePoll: (PollDoc) -> Unit,
    onSetPollStatus: (String, PollStatus) -> Unit
) {
    var question by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(PollType.TWO_OPTION) }
    var featured by remember { mutableStateOf(true) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Create Daily Football Poll", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                OutlinedTextField(value = question, onValueChange = { question = it }, label = { Text("Poll Question *") }, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PollType.entries.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                    }
                }
                OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option 1 *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option 2 *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option 3 (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(selected = featured, onClick = { featured = !featured }, label = { Text("Featured") })
                    Button(
                        onClick = {
                            val opts = listOf(optA, optB, optC).filter { it.isNotBlank() }.mapIndexed { i, label ->
                                PollOption(optionId = "opt_${i + 1}", label = label.trim())
                            }
                            if (question.trim().length >= 5 && opts.size >= 2) {
                                onSavePoll(
                                    PollDoc(
                                        question = question.trim(),
                                        pollType = type.name,
                                        status = PollStatus.PUBLISHED.name,
                                        options = opts,
                                        isFeatured = featured,
                                        isDaily = true
                                    )
                                )
                                question = ""; optA = ""; optB = ""; optC = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Publish Poll") }
                }
            }
        }

        polls.forEach { p ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(p.question, style = MaterialTheme.typography.titleSmall)
                    Text("${p.status} · ${p.totalVotes} votes · ${PollType.fromRaw(p.pollType).label}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (p.status != PollStatus.PUBLISHED.name) {
                            OutlinedButton(onClick = { onSetPollStatus(p.id, PollStatus.PUBLISHED) }) { Text("Publish") }
                        }
                        if (p.status == PollStatus.PUBLISHED.name) {
                            OutlinedButton(onClick = { onSetPollStatus(p.id, PollStatus.CLOSED) }) { Text("Close") }
                        }
                        OutlinedButton(onClick = { onSetPollStatus(p.id, PollStatus.ARCHIVED) }) { Text("Archive") }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminFantasySection(
    competitions: List<FantasyCompetitionDoc>,
    gameweeks: List<FantasyGameweekDoc>,
    scoringRules: FantasyScoringRulesDoc,
    onSaveCompetition: (FantasyCompetitionDoc) -> Unit,
    onSaveGameweek: (FantasyGameweekDoc) -> Unit,
    onSaveScoringRules: (FantasyScoringRulesDoc) -> Unit
) {
    var compName by remember { mutableStateOf("") }
    var gwLabel by remember { mutableStateOf("Gameweek ${gameweeks.size + 1}") }
    var goalFwd by remember(scoringRules.goalFwdPoints) { mutableStateOf(scoringRules.goalFwdPoints.toString()) }
    var assistPts by remember(scoringRules.assistPoints) { mutableStateOf(scoringRules.assistPoints.toString()) }
    var capMult by remember(scoringRules.captainMultiplier) { mutableStateOf(scoringRules.captainMultiplier.toString()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Create Fantasy Competition", style = MaterialTheme.typography.titleMedium, color = SgSuccessGreen)
                OutlinedTextField(value = compName, onValueChange = { compName = it }, label = { Text("Competition Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    if (compName.isNotBlank()) {
                        onSaveCompetition(FantasyCompetitionDoc(name = compName.trim(), status = "ACTIVE"))
                        compName = ""
                    }
                }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Create Competition") }
                competitions.forEach { c ->
                    Text("• ${c.name} (${c.status})", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Schedule Gameweek", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                OutlinedTextField(value = gwLabel, onValueChange = { gwLabel = it }, label = { Text("Gameweek Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    val activeId = competitions.firstOrNull()?.id ?: "global"
                    onSaveGameweek(FantasyGameweekDoc(competitionId = activeId, gameweekNumber = (gameweeks.size + 1).toLong(), label = gwLabel, status = "OPEN"))
                }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Add Open Gameweek") }
                gameweeks.forEach { gw ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("GW ${gw.gameweekNumber}: ${gw.label} (${gw.status})", style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { onSaveGameweek(gw.copy(status = if (gw.status == "OPEN") "LOCKED" else "OPEN")) }) {
                            Text(if (gw.status == "OPEN") "Lock" else "Reopen")
                        }
                    }
                }
            }
        }

        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Scoring Rules (No Gambling)", style = MaterialTheme.typography.titleMedium, color = SgWarningYellow)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = goalFwd, onValueChange = { goalFwd = it }, label = { Text("FWD Goal") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = assistPts, onValueChange = { assistPts = it }, label = { Text("Assist") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = capMult, onValueChange = { capMult = it }, label = { Text("Cap x") }, modifier = Modifier.weight(1f))
                }
                Button(onClick = {
                    onSaveScoringRules(
                        scoringRules.copy(
                            goalFwdPoints = goalFwd.toLongOrNull() ?: 4L,
                            assistPoints = assistPts.toLongOrNull() ?: 3L,
                            captainMultiplier = (capMult.toLongOrNull() ?: 2L).coerceIn(1L, 3L)
                        )
                    )
                }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Save Scoring Rules") }
            }
        }
    }
}

@Composable
fun AdminXpSection(
    xpConfig: XpConfigDoc,
    leaderboard: List<UserXpDoc>,
    onSaveConfig: (XpConfigDoc) -> Unit,
    onSeedBadges: () -> Unit
) {
    var pollXp by remember(xpConfig.pollVoteXp) { mutableStateOf(xpConfig.pollVoteXp.toString()) }
    var quizXp by remember(xpConfig.quizCompleteXp) { mutableStateOf(xpConfig.quizCompleteXp.toString()) }
    var predXp by remember(xpConfig.predictionSubmitXp) { mutableStateOf(xpConfig.predictionSubmitXp.toString()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("XP Reward Configuration", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pollXp, onValueChange = { pollXp = it }, label = { Text("Poll Vote") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = quizXp, onValueChange = { quizXp = it }, label = { Text("Quiz Pass") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = predXp, onValueChange = { predXp = it }, label = { Text("Prediction") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        onSaveConfig(
                            xpConfig.copy(
                                pollVoteXp = pollXp.toLongOrNull() ?: 10L,
                                quizCompleteXp = quizXp.toLongOrNull() ?: 40L,
                                predictionSubmitXp = predXp.toLongOrNull() ?: 10L
                            )
                        )
                    }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Save XP") }
                    OutlinedButton(onClick = onSeedBadges, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Seed Badges") }
                }
            }
        }

        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Top Fans (Global XP)", style = MaterialTheme.typography.titleMedium, color = SgWarningYellow)
                leaderboard.take(15).forEachIndexed { idx, row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("#${idx + 1} ${row.displayName.ifBlank { row.userId.take(8) }} (Lv ${row.level})", style = MaterialTheme.typography.bodySmall)
                        Text("${row.totalXp} XP", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SgSuccessGreen)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminContentApprovalSection(
    articles: List<NewsArticleDoc>,
    onReview: (NewsArticleDoc, approve: Boolean, reason: String, feature: Boolean) -> Unit,
    onSetStatus: (String, ArticleStatus) -> Unit
) {
    var rejectNote by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = rejectNote, onValueChange = { rejectNote = it }, label = { Text("Rejection note (used when rejecting)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        val pending = articles.filter { it.status == ArticleStatus.PENDING_REVIEW.name }
        val others = articles.filter { it.status != ArticleStatus.PENDING_REVIEW.name }

        Text("Pending Review (${pending.size})", style = MaterialTheme.typography.titleMedium, color = SgWarningYellow)
        if (pending.isEmpty()) {
            Text("All caught up — no pending Publisher articles.", style = MaterialTheme.typography.bodySmall)
        }
        pending.forEach { a ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, SgWarningYellow.copy(alpha = 0.5f)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(a.title, style = MaterialTheme.typography.titleSmall)
                    Text("By ${a.authorName} · ${a.category}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                    Text(a.summary.ifBlank { a.content.take(140) }, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onReview(a, true, "", false) }, colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001423)), modifier = Modifier.weight(1f)) { Text("Approve") }
                        Button(onClick = { onReview(a, true, "", true) }, colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)), modifier = Modifier.weight(1f)) { Text("Feature") }
                        OutlinedButton(onClick = { onReview(a, false, rejectNote.ifBlank { "Needs editorial edits." }, false) }, modifier = Modifier.weight(1f)) { Text("Reject", color = SgLiveRed) }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text("All Publisher Articles (${others.size})", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
        others.take(30).forEach { a ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(a.title, style = MaterialTheme.typography.titleSmall)
                        Text("${a.status} · ${a.viewsCount} views · ${a.authorName}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                    }
                    if (a.status == ArticleStatus.PUBLISHED.name) {
                        OutlinedButton(onClick = { onSetStatus(a.id, ArticleStatus.ARCHIVED) }) { Text("Archive") }
                    }
                }
            }
        }
    }
}
