package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CompetitionInfo
import com.example.data.model.LineupPlayer
import com.example.data.model.MatchDetailItem
import com.example.data.model.MatchStatRow
import com.example.data.model.MatchStatus
import com.example.data.model.StandingRow
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPitchDark
import com.example.ui.theme.SgPitchLight
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@Composable
fun TeamCrestBadge(
    shortName: String,
    primaryHex: String,
    size: Dp = 38.dp,
    accentHex: String = "#FFFFFF"
) {
    val primary = parseHexColor(primaryHex, SgPrimaryBlue)
    val isLight = (primary.red * 0.299f + primary.green * 0.587f + primary.blue * 0.114f) > 0.65f
    val textColor = if (isLight) Color(0xFF0A1220) else Color.White
    val rimColor = parseHexColor(accentHex, Color.White).copy(alpha = 0.7f)

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(primary, primary.copy(alpha = 0.75f))
                )
            )
            .border(1.5.dp, rimColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = shortName.take(3).uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.27f).sp
            ),
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun LiveMatchHeroCard(
    match: MatchDetailItem,
    watchLiveLabel: String,
    onOpenMatch: () -> Unit,
    onWatchLive: () -> Unit
) {
    val clockSnap = rememberMatchClockSnapshot(match)
    Surface(
        onClick = onOpenMatch,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (clockSnap.isRunning) 1.25.dp else 1.dp,
            color = if (clockSnap.isRunning) SgLiveRed.copy(alpha = 0.65f) else SgPrimaryBlue.copy(alpha = 0.45f)
        ),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("live_match_card_${match.id}")
    ) {
        Column(
            modifier = Modifier.background(
                Brush.horizontalGradient(
                    listOf(
                        if (clockSnap.isRunning) Color(0xFF211220) else Color(0xFF0D1D38),
                        Color(0xFF0B2954),
                        Color(0xFF0A1A32)
                    )
                )
            )
        ) {
            Box(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LiveClockBadge(snapshot = clockSnap, compact = false)
                            if (clockSnap.periodLabel.isNotBlank() && clockSnap.isLive) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = clockSnap.periodLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            TeamCrestBadge(match.homeTeam.shortName, match.homeTeam.primaryColorHex, 44.dp, match.homeTeam.secondaryColorHex)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                match.homeTeam.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = "${match.homeScore} - ${match.awayScore}",
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 34.sp),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            TeamCrestBadge(match.awayTeam.shortName, match.awayTeam.primaryColorHex, 44.dp, match.awayTeam.secondaryColorHex)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                match.awayTeam.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (match.hasAuthorizedStream) {
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(68.dp)
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onWatchLive)
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                            .testTag("watch_live_button_${match.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(SgSecondaryBlue, SgAccentBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = watchLiveLabel, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = watchLiveLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = SgSecondaryBlue,
                            maxLines = 1
                        )
                    }
                    }
                }
            }
            if (clockSnap.isLive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.1f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(clockSnap.progressFraction.coerceIn(0.02f, 1f))
                            .height(3.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        (if (clockSnap.isPaused) SgWarningYellow else SgLiveRed).copy(alpha = 0.7f),
                                        if (clockSnap.isPaused) SgWarningYellow else SgLiveRed
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun UpcomingMatchRowCard(
    match: MatchDetailItem,
    reminderSet: Boolean,
    onOpenMatch: () -> Unit,
    onToggleReminder: () -> Unit
) {
    Surface(
        onClick = onOpenMatch,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("match_row_${match.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val rowClock = rememberMatchClockSnapshot(match)
            Column(modifier = Modifier.width(88.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (rowClock.isRunning) {
                        LiveBeaconDot(color = SgLiveRed, active = true, dotSizeDp = 5f)
                    }
                    Text(
                        text = when {
                            match.status == MatchStatus.LIVE && rowClock.isRunning -> rowClock.displayClock
                            match.status == MatchStatus.LIVE -> rowClock.livePillText
                            match.status == MatchStatus.FINISHED -> "FT"
                            else -> match.dateLabel
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                            fontFamily = if (rowClock.isRunning || rowClock.isPaused) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default,
                            fontWeight = if (rowClock.isRunning) FontWeight.ExtraBold else FontWeight.Medium
                        ),
                        color = when {
                            rowClock.isRunning -> SgLiveRed
                            rowClock.isPaused && rowClock.isLive -> SgWarningYellow
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
                Text(
                    text = if (match.status == MatchStatus.LIVE) {
                        if (rowClock.stoppageLabel.isNotEmpty()) "${rowClock.periodLabel} ${rowClock.stoppageLabel}" else rowClock.periodLabel
                    } else match.timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TeamCrestBadge(match.homeTeam.shortName, match.homeTeam.primaryColorHex, 28.dp, match.homeTeam.secondaryColorHex)
            Spacer(Modifier.width(6.dp))
            Text(
                text = match.homeTeam.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = when (match.status) {
                    MatchStatus.LIVE, MatchStatus.FINISHED -> "${match.homeScore}-${match.awayScore}"
                    MatchStatus.POSTPONED -> "PPD"
                    MatchStatus.CANCELLED -> "CAN"
                    else -> "VS"
                },
                style = MaterialTheme.typography.labelLarge,
                color = when (match.status) {
                    MatchStatus.LIVE -> SgLiveRed
                    MatchStatus.FINISHED -> MaterialTheme.colorScheme.onSurface
                    MatchStatus.POSTPONED, MatchStatus.CANCELLED -> SgWarningYellow
                    else -> SgPrimaryBlue
                },
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Text(
                text = match.awayTeam.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            TeamCrestBadge(match.awayTeam.shortName, match.awayTeam.primaryColorHex, 28.dp, match.awayTeam.secondaryColorHex)
            IconButton(
                onClick = onToggleReminder,
                modifier = Modifier.testTag("reminder_button_${match.id}")
            ) {
                Icon(
                    imageVector = if (reminderSet) Icons.Filled.NotificationsActive else Icons.Outlined.Notifications,
                    contentDescription = if (reminderSet) "Remove reminder" else "Set match reminder",
                    tint = if (reminderSet) SgPrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun LeagueLogoTile(
    competition: CompetitionInfo,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    val c1 = parseHexColor(competition.primaryColorHex, SgAccentBlue)
    val c2 = parseHexColor(competition.accentColorHex, SgPrimaryBlue)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) SgPrimaryBlue else MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .width(90.dp)
            .height(98.dp)
            .testTag("league_tile_${competition.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(c1, c2.copy(alpha = 0.7f)))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = competition.shortName.take(3),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = competition.name,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatComparisonBar(stat: MatchStatRow) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stat.homeValue, style = MaterialTheme.typography.labelLarge, color = SgSecondaryBlue)
            Text(stat.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stat.awayValue, style = MaterialTheme.typography.labelLarge, color = SgSuccessGreen)
        }
        Spacer(Modifier.height(5.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(SgBorder)
        ) {
            val w = stat.homeWeight.coerceIn(0.05f, 0.95f)
            Box(
                modifier = Modifier
                    .weight(w)
                    .height(6.dp)
                    .background(SgPrimaryBlue)
            )
            Box(
                modifier = Modifier
                    .weight(1f - w)
                    .height(6.dp)
                    .background(SgSuccessGreen)
            )
        }
    }
}

@Composable
fun PitchFormationView(
    players: List<LineupPlayer>,
    teamColorHex: String,
    formationLabel: String
) {
    val dotColor = parseHexColor(teamColorHex, SgPrimaryBlue)
    val isLight = (dotColor.red * 0.299f + dotColor.green * 0.587f + dotColor.blue * 0.114f) > 0.65f
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(270.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, SgSuccessGreen.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
    ) {
        val widthDp = maxWidth
        val heightDp = maxHeight
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stripeCount = 8
            val stripeH = size.height / stripeCount
            for (i in 0 until stripeCount) {
                drawRect(
                    color = if (i % 2 == 0) SgPitchDark else SgPitchLight,
                    topLeft = Offset(0f, i * stripeH),
                    size = Size(size.width, stripeH)
                )
            }
            val lineColor = Color.White.copy(alpha = 0.35f)
            // Outer pitch box
            drawRect(lineColor, topLeft = Offset(14f, 14f), size = Size(size.width - 28f, size.height - 28f), style = Stroke(2.5f))
            // Center arc at top
            drawCircle(lineColor, radius = size.width * 0.14f, center = Offset(size.width / 2f, 14f), style = Stroke(2f))
            // Penalty box at bottom
            val boxW = size.width * 0.54f
            val boxH = size.height * 0.20f
            drawRect(lineColor, topLeft = Offset((size.width - boxW) / 2f, size.height - 14f - boxH), size = Size(boxW, boxH), style = Stroke(2f))
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(formationLabel, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }

        players.forEach { p ->
            val xOffset = widthDp * p.pitchX - 28.dp
            val yOffset = heightDp * p.pitchY - 22.dp
            Column(
                modifier = Modifier
                    .offset(x = xOffset.coerceIn(2.dp, widthDp - 58.dp), y = yOffset.coerceIn(6.dp, heightDp - 44.dp))
                    .width(56.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${p.number}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isLight) Color(0xFF0A1220) else Color.White
                    )
                }
                Spacer(Modifier.height(1.dp))
                Text(
                    text = p.name.substringAfterLast(" "),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 3.dp)
                )
            }
        }
    }
}

@Composable
fun StandingsTableCard(rows: List<StandingRow>) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("#", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(24.dp))
                Text("TEAM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                listOf("P", "W", "D", "L", "GD", "PTS").forEach { col ->
                    Text(
                        col,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (col == "PTS") SgPrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(if (col == "PTS") 34.dp else 26.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(SgBorder))
            rows.forEach { r ->
                val zoneColor = when (r.zone) {
                    "CHAMPIONS" -> SgPrimaryBlue
                    "EUROPA" -> SgWarningYellow
                    "CONFERENCE" -> SgSuccessGreen
                    "RELEGATION" -> SgLiveRed
                    else -> Color.Transparent
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.width(3.dp).height(20.dp).background(zoneColor))
                    Spacer(Modifier.width(4.dp))
                    Text("${r.position}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.width(18.dp))
                    TeamCrestBadge(r.shortName, r.colorHex, 22.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(r.teamName, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text("${r.played}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(26.dp))
                    Text("${r.wins}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(26.dp))
                    Text("${r.draws}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(26.dp))
                    Text("${r.losses}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(26.dp))
                    Text(if (r.goalDifference > 0) "+${r.goalDifference}" else "${r.goalDifference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(26.dp))
                    Text("${r.points}", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue, textAlign = TextAlign.Center, modifier = Modifier.width(34.dp))
                }
            }
        }
    }
}
