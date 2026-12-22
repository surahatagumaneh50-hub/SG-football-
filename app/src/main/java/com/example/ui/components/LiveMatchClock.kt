package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MatchDetailItem
import com.example.data.model.TournamentMatchDoc
import com.example.domain.MatchClockEngine
import com.example.domain.MatchClockSnapshot
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow
import kotlinx.coroutines.delay

/**
 * Second-boundary-aligned UI ticker used exclusively to re-render server-timestamp-derived clocks.
 * Aligning to each whole second prevents skipped or uneven ticks (00:00 -> 00:01 -> 00:02).
 */
@Composable
fun rememberLiveClockNowMillis(active: Boolean): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(active) {
        now = System.currentTimeMillis()
        while (active) {
            val current = System.currentTimeMillis()
            val delayMs = (1000L - (current % 1000L)).coerceIn(50L, 1000L)
            delay(delayMs)
            now = System.currentTimeMillis()
        }
    }
    return now
}

/**
 * Compensates for minor device-vs-server clock skew when a period freshly starts.
 * If the server anchor timestamp is slightly ahead of the device clock, shifts the local
 * view so the live clock immediately begins ticking from 00:00 instead of stalling.
 */
@Composable
fun rememberClockSkewOffsetMillis(
    matchId: String,
    anchorMillis: Long?,
    isRunning: Boolean
): Long = remember(matchId, anchorMillis, isRunning) {
    if (!isRunning || anchorMillis == null) {
        0L
    } else {
        val rawDelta = System.currentTimeMillis() - anchorMillis
        if (rawDelta < 0L && rawDelta > -600_000L) {
            -rawDelta
        } else {
            0L
        }
    }
}

@Composable
fun rememberMatchClockSnapshot(
    match: TournamentMatchDoc,
    externalNowMillis: Long? = null
): MatchClockSnapshot {
    val active = MatchClockEngine.needsTick(match)
    val anchor = match.periodStartedAt?.toDate()?.time ?: match.kickoffAt?.toDate()?.time
    val offset = rememberClockSkewOffsetMillis(match.id, anchor, active)
    val localNow = if (externalNowMillis == null) rememberLiveClockNowMillis(active) else externalNowMillis
    val now = externalNowMillis ?: localNow
    return remember(match, now, offset) { MatchClockEngine.computeSnapshot(match, now, offset) }
}

@Composable
fun rememberMatchClockSnapshot(
    match: MatchDetailItem,
    externalNowMillis: Long? = null
): MatchClockSnapshot {
    val active = MatchClockEngine.needsTick(match)
    val anchor = match.periodStartedAtMillis ?: match.kickoffAtMillis
    val offset = rememberClockSkewOffsetMillis(match.id, anchor, active)
    val localNow = if (externalNowMillis == null) rememberLiveClockNowMillis(active) else externalNowMillis
    val now = externalNowMillis ?: localNow
    return remember(match, now, offset) { MatchClockEngine.computeSnapshot(match, now, offset) }
}

/** Glowing animated live beacon with soft expanding halo ring. */
@Composable
fun LiveBeaconDot(
    color: Color,
    active: Boolean,
    dotSizeDp: Float = 7f,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "live_beacon")
    val haloScale = if (active) {
        transition.animateFloat(
            initialValue = 0.7f,
            targetValue = 1.9f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "halo_scale"
        ).value
    } else 1f
    val haloAlpha = if (active) {
        transition.animateFloat(
            initialValue = 0.65f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "halo_alpha"
        ).value
    } else 0f

    Box(
        modifier = modifier.size((dotSizeDp * 2f).dp),
        contentAlignment = Alignment.Center
    ) {
        if (active) {
            Box(
                modifier = Modifier
                    .size((dotSizeDp * haloScale).dp)
                    .alpha(haloAlpha)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Box(
            modifier = Modifier
                .size(dotSizeDp.dp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/** Pulsing broadcast status pill displaying LIVE 00:04, PAUSED 23:18, HT, ET HT, PEN, FT, etc. */
@Composable
fun LiveClockBadge(
    snapshot: MatchClockSnapshot,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showStoppageChip: Boolean = true
) {
    val bgColor: Color
    val accentColor: Color
    val labelText: String

    when {
        snapshot.isRunning -> {
            bgColor = SgLiveRed.copy(alpha = 0.18f)
            accentColor = SgLiveRed
            labelText = snapshot.livePillText
        }
        snapshot.isPaused && snapshot.isLive -> {
            bgColor = SgWarningYellow.copy(alpha = 0.16f)
            accentColor = SgWarningYellow
            labelText = snapshot.livePillText
        }
        snapshot.isLive -> {
            bgColor = SgPrimaryBlue.copy(alpha = 0.16f)
            accentColor = SgPrimaryBlue
            labelText = snapshot.livePillText
        }
        snapshot.displayClock == "FT" -> {
            bgColor = SgSuccessGreen.copy(alpha = 0.14f)
            accentColor = SgSuccessGreen
            labelText = "FT"
        }
        else -> {
            bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            accentColor = MaterialTheme.colorScheme.onSurfaceVariant
            labelText = snapshot.livePillText
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = bgColor,
            border = BorderStroke(1.dp, accentColor.copy(alpha = if (snapshot.isRunning) 0.6f else 0.4f)),
            modifier = Modifier.testTag("live_clock_badge")
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (compact) 7.dp else 10.dp,
                    vertical = if (compact) 3.dp else 4.dp
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (snapshot.isRunning) {
                    LiveBeaconDot(
                        color = accentColor,
                        active = true,
                        dotSizeDp = if (compact) 5.5f else 6.5f
                    )
                    Spacer(Modifier.width(4.dp))
                } else if (snapshot.isPaused && snapshot.isLive) {
                    Icon(
                        imageVector = Icons.Rounded.PauseCircle,
                        contentDescription = "Clock paused",
                        tint = accentColor,
                        modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                } else if (snapshot.displayClock == "FT") {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Full time",
                        tint = accentColor,
                        modifier = Modifier.size(if (compact) 11.dp else 12.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = labelText,
                    style = (if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium).merge(
                        TextStyle(fontFeatureSettings = "tnum", letterSpacing = if (snapshot.isRunning) 0.4.sp else 0.sp)
                    ),
                    fontFamily = if (snapshot.isRunning || snapshot.isPaused) FontFamily.Monospace else FontFamily.Default,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor,
                    maxLines = 1
                )
            }
        }
        if (showStoppageChip && snapshot.stoppageLabel.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = SgPrimaryBlue.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.5f))
            ) {
                Text(
                    text = snapshot.stoppageLabel,
                    color = SgPrimaryBlue,
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    maxLines = 1
                )
            }
        }
    }
}

/** Sync status warning shown whenever a live clock snapshot is pending server write or offline. */
@Composable
fun ClockSyncWarningChip(
    isPending: Boolean,
    isOffline: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (!isPending && !isOffline) return
    val text = if (isOffline) "Offline · Cached clock" else "Syncing clock…"
    val icon = if (isOffline) Icons.Rounded.CloudOff else Icons.Rounded.Sync
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = SgWarningYellow.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, SgWarningYellow.copy(alpha = 0.45f)),
        modifier = modifier.testTag("clock_sync_warning")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = SgWarningYellow,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = text,
                color = SgWarningYellow,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Broadcast-grade live scoreboard clock panel with circular 60-second chronometer sweep,
 * animated tabular clock digits, glowing live beacon, and horizontal match progress timeline.
 */
@Composable
fun LiveScoreboardClockPanel(
    snapshot: MatchClockSnapshot,
    isSyncPending: Boolean = false,
    isOffline: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accentColor = when {
        snapshot.isRunning -> SgLiveRed
        snapshot.isPaused && snapshot.isLive -> SgWarningYellow
        snapshot.displayClock == "FT" -> SgSuccessGreen
        snapshot.isLive -> SgPrimaryBlue
        else -> SgPrimaryBlue
    }

    val pulseTransition = rememberInfiniteTransition(label = "panel_glow")
    val borderGlowAlpha = if (snapshot.isRunning) {
        pulseTransition.animateFloat(
            initialValue = 0.40f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "border_alpha"
        ).value
    } else 0.42f

    val sweepProgress by animateFloatAsState(
        targetValue = snapshot.secondProgress,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "second_sweep"
    )
    val trackProgress by animateFloatAsState(
        targetValue = snapshot.progressFraction,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "match_progress"
    )

    val gradientBg = when {
        snapshot.isRunning -> Brush.horizontalGradient(
            listOf(Color(0xFF28111A), Color(0xFF131D33), Color(0xFF0B1424))
        )
        snapshot.isPaused && snapshot.isLive -> Brush.horizontalGradient(
            listOf(Color(0xFF241E0E), Color(0xFF121C30), Color(0xFF0B1424))
        )
        snapshot.displayClock == "FT" -> Brush.horizontalGradient(
            listOf(Color(0xFF0E241C), Color(0xFF101C2E), Color(0xFF0B1424))
        )
        else -> Brush.horizontalGradient(
            listOf(Color(0xFF0F2038), Color(0xFF0C1728))
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (snapshot.isRunning) 1.25.dp else 1.dp,
            color = accentColor.copy(alpha = borderGlowAlpha)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_scoreboard_clock_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradientBg)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Circular chronometer ring around live beacon
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(44.dp)) {
                            val strokeW = 3.dp.toPx()
                            drawArc(
                                color = Color.White.copy(alpha = 0.12f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            val arcSweep = when {
                                snapshot.isRunning -> (sweepProgress * 360f).coerceAtLeast(18f)
                                snapshot.displayClock == "FT" -> 360f
                                snapshot.isLive -> (trackProgress * 360f).coerceAtLeast(12f)
                                else -> 0f
                            }
                            if (arcSweep > 0f) {
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        listOf(accentColor.copy(alpha = 0.45f), accentColor)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = arcSweep,
                                    useCenter = false,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                            }
                        }
                        when {
                            snapshot.isRunning -> LiveBeaconDot(color = accentColor, active = true, dotSizeDp = 8f)
                            snapshot.isPaused && snapshot.isLive -> Icon(
                                imageVector = Icons.Rounded.PauseCircle,
                                contentDescription = "Paused",
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            snapshot.displayClock == "FT" -> Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Full-Time",
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = "Match timer",
                                tint = SgPrimaryBlue,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = snapshot.periodLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                                color = if (snapshot.isRunning) Color.White.copy(alpha = 0.85f) else SgTextSecondary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            if (snapshot.isRunning) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = SgLiveRed.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = "ON AIR",
                                        fontSize = 9.sp,
                                        letterSpacing = 0.8.sp,
                                        fontWeight = FontWeight.Black,
                                        color = SgLiveRed,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnimatedContent(
                                targetState = snapshot.displayClock,
                                transitionSpec = {
                                    (slideInVertically(tween(180)) { h -> h / 2 } + fadeIn(tween(160))) togetherWith
                                        (slideOutVertically(tween(150)) { h -> -h / 2 } + fadeOut(tween(120))) using
                                        SizeTransform(clip = false)
                                },
                                label = "clock_digits"
                            ) { clockText ->
                                Text(
                                    text = clockText,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 29.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.5.sp,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    color = when {
                                        snapshot.isRunning -> Color.White
                                        snapshot.isPaused && snapshot.isLive -> SgWarningYellow
                                        snapshot.displayClock == "FT" -> SgSuccessGreen
                                        else -> SgTextMain
                                    }
                                )
                            }
                            if (snapshot.stoppageLabel.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = SgPrimaryBlue.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = snapshot.stoppageLabel,
                                        color = SgPrimaryBlue,
                                        style = MaterialTheme.typography.labelSmall.merge(TextStyle(fontFeatureSettings = "tnum")),
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LiveClockBadge(
                        snapshot = snapshot,
                        compact = true,
                        showStoppageChip = false
                    )
                    if (isSyncPending || isOffline) {
                        ClockSyncWarningChip(isPending = isSyncPending, isOffline = isOffline)
                    } else {
                        Text(
                            text = if (snapshot.isRunning) "${snapshot.shortMinuteLabel} · Live sync" else "${snapshot.regulationMinutes}' match",
                            style = MaterialTheme.typography.labelSmall.merge(TextStyle(fontFeatureSettings = "tnum")),
                            color = SgTextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            // Broadcast Match Timeline Progress Track
            val endLabel = if (snapshot.isExtraTime) "${snapshot.regulationMinutes + 30}'" else "${snapshot.regulationMinutes}'"
            val midLabel = if (snapshot.isExtraTime) "${snapshot.regulationMinutes}'" else "HT"
            val midFraction = if (snapshot.isExtraTime) {
                snapshot.regulationMinutes.toFloat() / (snapshot.regulationMinutes + 30).toFloat()
            } else 0.5f

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                    ) {
                        val trackH = 4.dp.toPx()
                        val cy = size.height / 2f
                        val topY = cy - trackH / 2f
                        // Base track
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.12f),
                            topLeft = Offset(0f, topY),
                            size = Size(size.width, trackH),
                            cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                        )
                        // Active progress fill
                        val fillW = (size.width * trackProgress).coerceIn(0f, size.width)
                        if (fillW > 2f) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    listOf(accentColor.copy(alpha = 0.65f), accentColor)
                                ),
                                topLeft = Offset(0f, topY),
                                size = Size(fillW, trackH),
                                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                            )
                        }
                        // Midpoint HT marker tick
                        val midX = size.width * midFraction
                        drawLine(
                            color = Color.White.copy(alpha = 0.45f),
                            start = Offset(midX, topY - 2.dp.toPx()),
                            end = Offset(midX, topY + trackH + 2.dp.toPx()),
                            strokeWidth = 1.5.dp.toPx()
                        )
                        // Glowing playhead dot
                        if (snapshot.isLive || snapshot.displayClock == "FT") {
                            val dotX = fillW.coerceIn(4.dp.toPx(), size.width - 4.dp.toPx())
                            drawCircle(
                                color = accentColor.copy(alpha = if (snapshot.isRunning) 0.35f else 0.2f),
                                radius = 6.dp.toPx(),
                                center = Offset(dotX, cy)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 3.2.dp.toPx(),
                                center = Offset(dotX, cy)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("0'", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = SgTextSecondary)
                    Text(
                        text = if (snapshot.isInStoppage) "${snapshot.shortMinuteLabel} STOPPAGE" else midLabel,
                        style = MaterialTheme.typography.labelSmall.merge(TextStyle(fontFeatureSettings = "tnum")),
                        fontSize = 10.sp,
                        fontWeight = if (snapshot.isInStoppage) FontWeight.Bold else FontWeight.Normal,
                        color = if (snapshot.isInStoppage) SgPrimaryBlue else SgTextSecondary
                    )
                    Text(endLabel, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = SgTextSecondary)
                }
            }
        }
    }
}
