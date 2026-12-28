package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PollDoc
import com.example.data.model.PollOption
import com.example.data.model.PollStatus
import com.example.data.model.PollType
import com.example.data.model.PollVoteDoc
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@Composable
fun PollsScreen(
    polls: List<PollDoc>,
    myVotes: Map<String, PollVoteDoc>,
    favoriteTeamIds: Set<String>,
    favoritePlayerIds: Set<String>,
    onBack: () -> Unit,
    onVote: (PollDoc, PollOption) -> Unit,
    onReportPoll: (String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val filters = listOf("All", "Daily", "Trending", "My Teams", "My Players", "Completed")
    var selectedFilter by remember { mutableStateOf("All") }
    var reportPoll by remember { mutableStateOf<PollDoc?>(null) }
    var reportReason by remember { mutableStateOf("") }

    val filtered = remember(polls, selectedFilter, favoriteTeamIds, favoritePlayerIds) {
        when (selectedFilter) {
            "Daily" -> polls.filter { it.isDaily && it.status == PollStatus.PUBLISHED.name }
            "Trending" -> polls.filter { it.status == PollStatus.PUBLISHED.name }.sortedByDescending { it.totalVotes }
            "My Teams" -> polls.filter { it.relatedTeamId.isNotBlank() && it.relatedTeamId in favoriteTeamIds }
            "My Players" -> polls.filter { it.relatedPlayerId.isNotBlank() && it.relatedPlayerId in favoritePlayerIds }
            "Completed" -> polls.filter { it.status == PollStatus.CLOSED.name || !it.isOpenForVoting }
            else -> polls
        }
    }

    val featured = remember(polls) { polls.firstOrNull { it.isFeatured && it.isOpenForVoting } ?: polls.firstOrNull { it.isOpenForVoting } }

    if (reportPoll != null) {
        AlertDialog(
            onDismissRequest = { reportPoll = null },
            title = { Text("Report Poll") },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it },
                    label = { Text("Why are you reporting this poll?") },
                    minLines = 2
                )
            },
            confirmButton = {
                Button(onClick = {
                    reportPoll?.let { onReportPoll(it.id, reportReason) }
                    reportPoll = null
                    reportReason = ""
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { reportPoll = null }) { Text("Cancel") } }
        )
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("polls_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Icon(Icons.Default.HowToVote, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Daily Football Polls", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                Text("Vote once per poll · Earn XP & shape fan debate", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filters) { f ->
                FilterChip(
                    selected = selectedFilter == f,
                    onClick = { selectedFilter = f },
                    label = { Text(f) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423)),
                    modifier = Modifier.testTag("poll_filter_$f")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectedFilter == "All" && featured != null) {
                item(key = "featured_${featured.id}") {
                    PollCard(
                        poll = featured,
                        userVote = myVotes[featured.id],
                        isFeaturedBanner = true,
                        onVote = { opt -> onVote(featured, opt) },
                        onShare = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Vote on SG Football: ${featured.question}")
                            }
                            context.startActivity(Intent.createChooser(send, "Share Poll"))
                        },
                        onReport = { reportPoll = featured }
                    )
                }
            }

            val listItems = if (selectedFilter == "All" && featured != null) filtered.filterNot { it.id == featured.id } else filtered
            if (listItems.isEmpty() && featured == null) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.HowToVote,
                        title = "No Polls Yet",
                        subtitle = "Check back soon for daily polls, player comparisons, and match-day votes."
                    )
                }
            } else {
                items(listItems, key = { it.id }) { poll ->
                    PollCard(
                        poll = poll,
                        userVote = myVotes[poll.id],
                        isFeaturedBanner = false,
                        onVote = { opt -> onVote(poll, opt) },
                        onShare = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Vote on SG Football: ${poll.question}")
                            }
                            context.startActivity(Intent.createChooser(send, "Share Poll"))
                        },
                        onReport = { reportPoll = poll }
                    )
                }
            }
        }
    }
}

@Composable
private fun PollCard(
    poll: PollDoc,
    userVote: PollVoteDoc?,
    isFeaturedBanner: Boolean,
    onVote: (PollOption) -> Unit,
    onShare: () -> Unit,
    onReport: () -> Unit
) {
    val hasVoted = userVote != null
    val showResults = hasVoted || !poll.isOpenForVoting
    val total = poll.totalVotes.coerceAtLeast(0L)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, if (isFeaturedBanner) SgPrimaryBlue.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    if (isFeaturedBanner) Brush.linearGradient(listOf(Color(0xFF0A1F3C), Color(0xFF0A335C)))
                    else Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant))
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isFeaturedBanner || poll.isFeatured) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = SgWarningYellow, modifier = Modifier.size(16.dp))
                    Text("FEATURED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgWarningYellow)
                }
                Text(
                    PollType.fromRaw(poll.pollType).label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = SgSecondaryBlue
                )
                Spacer(Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (poll.isOpenForVoting) SgSuccessGreen.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        if (poll.isOpenForVoting) "OPEN" else "CLOSED",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (poll.isOpenForVoting) SgSuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text(poll.question, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
            if (poll.description.isNotBlank()) {
                Text(poll.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            poll.options.forEach { option ->
                val votes = poll.optionVotes[option.optionId] ?: 0L
                val pct = if (total > 0L) ((votes * 100f) / total.toFloat()) else 0f
                val isSelected = userVote?.optionId == option.optionId

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        if (isSelected) 1.5.dp else 1.dp,
                        if (isSelected) SgSuccessGreen else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(enabled = !hasVoted && poll.isOpenForVoting) { onVote(option) }
                        .testTag("poll_option_${poll.id}_${option.optionId}")
                ) {
                    Box(Modifier.fillMaxWidth()) {
                        if (showResults) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background((if (isSelected) SgSuccessGreen else SgAccentBlue).copy(alpha = 0.22f))
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                if (isSelected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Voted", tint = SgSuccessGreen, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(option.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
                            }
                            if (showResults) {
                                Text(
                                    "${pct.toInt()}% ($votes)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) SgSuccessGreen else SgSecondaryBlue
                                )
                            }
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("$total votes", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onShare) {
                    Icon(Icons.Default.Share, contentDescription = "Share poll", tint = SgSecondaryBlue, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onReport) {
                    Icon(Icons.Default.Flag, contentDescription = "Report poll", tint = SgWarningYellow, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
