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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MatchStatus
import com.example.data.model.TournamentMatchDoc
import com.example.domain.TournamentEngine
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@Composable
fun KnockoutBracketViewer(
    matches: List<TournamentMatchDoc>,
    onOpenMatch: (TournamentMatchDoc) -> Unit,
    modifier: Modifier = Modifier
) {
    val byRound = matches
        .sortedWith(compareBy<TournamentMatchDoc> { it.roundOrder }.thenBy { it.bracketSlot })
        .groupBy { it.roundName.ifBlank { "Round ${it.roundOrder}" } }

    if (byRound.isEmpty()) {
        EmptyStateView(Icons.Default.EmojiEvents, "No Bracket Fixtures Yet", "Generate fixtures to visualize the tournament bracket.")
        return
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        byRound.forEach { (roundName, roundMatches) ->
            Column(
                modifier = Modifier.width(230.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SgPrimaryBlue.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        roundName.uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = SgPrimaryBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
                roundMatches.forEach { m ->
                    val status = MatchStatus.fromRaw(m.status)
                    val finished = status == MatchStatus.FINISHED
                    val homeWon = finished && m.homeScore > m.awayScore
                    val awayWon = finished && m.awayScore > m.homeScore
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SgCard,
                        border = BorderStroke(
                            1.dp,
                            if (status == MatchStatus.LIVE) SgLiveRed else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMatch(m) }
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    if (status == MatchStatus.LIVE) "● LIVE" else m.kickoffTime.ifBlank { m.status },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (status == MatchStatus.LIVE) SgLiveRed else SgSecondaryBlue
                                )
                                Text(
                                    m.venue.ifBlank { "Venue TBD" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            BracketTeamLine(m.homeShort.ifBlank { "H" }, m.homeTeamName, m.homeColorHex, if (status == MatchStatus.SCHEDULED) "–" else "${m.homeScore}", homeWon)
                            BracketTeamLine(m.awayShort.ifBlank { "A" }, m.awayTeamName, m.awayColorHex, if (status == MatchStatus.SCHEDULED) "–" else "${m.awayScore}", awayWon)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BracketTeamLine(short: String, name: String, colorHex: String, score: String, winner: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        TeamCrestBadge(short, colorHex, 22.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            name.ifBlank { "TBD" },
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (winner) FontWeight.ExtraBold else FontWeight.Normal),
            color = if (winner) SgSuccessGreen else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            score,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (winner) SgSuccessGreen else SgPrimaryBlue
        )
    }
}

@Composable
fun FixtureConflictWarningsPanel(
    conflicts: List<TournamentEngine.FixtureConflict>,
    modifier: Modifier = Modifier
) {
    if (conflicts.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SgSuccessGreen.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, SgSuccessGreen.copy(alpha = 0.4f)),
            modifier = modifier.fillMaxWidth()
        ) {
            Text(
                "✓ No fixture conflicts, duplicate pairings, or overlapping slots detected.",
                style = MaterialTheme.typography.bodySmall,
                color = SgSuccessGreen,
                modifier = Modifier.padding(12.dp)
            )
        }
        return
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        conflicts.forEach { c ->
            val isErr = c.severity == "ERROR"
            val col = if (isErr) SgLiveRed else SgWarningYellow
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = col.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, col.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (isErr) Icons.Default.ErrorOutline else Icons.Default.Warning,
                        contentDescription = c.severity,
                        tint = col,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.title, style = MaterialTheme.typography.labelLarge, color = col)
                        Text(c.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun FixtureCalendarView(
    matches: List<TournamentMatchDoc>,
    onOpenMatch: (TournamentMatchDoc) -> Unit,
    modifier: Modifier = Modifier
) {
    val grouped = matches
        .sortedWith(compareBy<TournamentMatchDoc> { it.kickoffDate }.thenBy { it.kickoffTime })
        .groupBy { it.kickoffDate.ifBlank { "Matchday ${it.matchday}" } }

    if (grouped.isEmpty()) {
        EmptyStateView(Icons.Default.CalendarMonth, "Calendar Empty", "Generate fixtures to populate matchday dates.")
        return
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        grouped.forEach { (dateLabel, dayMatches) ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(dateLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                        Spacer(Modifier.weight(1f))
                        Text("${dayMatches.size} match(es)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    dayMatches.forEach { m ->
                        val status = MatchStatus.fromRaw(m.status)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenMatch(m) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(m.kickoffTime.ifBlank { "TBD" }, style = MaterialTheme.typography.labelLarge, color = SgWarningYellow, modifier = Modifier.width(50.dp))
                            Text("${m.homeShort} vs ${m.awayShort}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = Color.White, modifier = Modifier.weight(1f))
                            Text(
                                if (status == MatchStatus.SCHEDULED) m.venue.ifBlank { "No venue" } else "${m.homeScore}-${m.awayScore}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (m.venue.isBlank() && status == MatchStatus.SCHEDULED) SgWarningYellow else SgSecondaryBlue
                            )
                        }
                    }
                }
            }
        }
    }
}
