package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyQuizPack
import com.example.data.model.DefaultXpSystem
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSuccessGreen

@Composable
fun FootballQuizDialog(
    onDismiss: () -> Unit,
    onQuizCompleted: (quizId: String, quizTitle: String, correct: Int, total: Int) -> Unit
) {
    var activePack by remember { mutableStateOf<DailyQuizPack?>(null) }
    var qIndex by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(activePack?.title ?: "Daily Football Quizzes") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val pack = activePack
                if (pack == null) {
                    Text("Pass a quick quiz (2/3+) to earn XP & unlock Quiz Master!", style = MaterialTheme.typography.bodySmall)
                    DefaultXpSystem.quizPacks.forEach { p ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().clickable {
                                activePack = p
                                qIndex = 0
                                correct = 0
                            }
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(p.title, style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                                Text(p.description, style = MaterialTheme.typography.bodySmall)
                                Text("+${p.xpReward} XP · ${p.questions.size} questions", style = MaterialTheme.typography.labelSmall, color = SgSuccessGreen)
                            }
                        }
                    }
                } else {
                    val q = pack.questions[qIndex]
                    Text("Question ${qIndex + 1}/${pack.questions.size}", style = MaterialTheme.typography.labelMedium, color = SgPrimaryBlue)
                    Text(q.question, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    q.options.forEachIndexed { idx, opt ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                                val nextCorrect = if (idx == q.correctIndex) correct + 1 else correct
                                if (qIndex + 1 < pack.questions.size) {
                                    correct = nextCorrect
                                    qIndex += 1
                                } else {
                                    onQuizCompleted(pack.id, pack.title, nextCorrect, pack.questions.size)
                                    activePack = null
                                }
                            }
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(opt, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (activePack != null) {
                TextButton(onClick = { activePack = null }) { Text("Back to Quizzes") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
