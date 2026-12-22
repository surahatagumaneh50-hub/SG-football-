package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.DraftLineupSlot
import com.example.data.model.LineupPlayerDoc
import com.example.domain.FormationTemplate
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPitchDark
import com.example.ui.theme.SgPitchLight
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Renders a player's circular photo (via Coil) or clean initials/shirt fallback. */
@Composable
fun LineupPlayerAvatar(
    fullName: String,
    photoUrl: String,
    shirtNumber: Int,
    teamColorHex: String,
    size: Dp = 36.dp,
    borderColor: Color = Color.White,
    borderWidth: Dp = 1.5.dp,
    showNumberOnly: Boolean = false
) {
    val fill = parseHexColor(teamColorHex, SgPrimaryBlue)
    val isLight = (fill.red * 0.299f + fill.green * 0.587f + fill.blue * 0.114f) > 0.65f
    val fg = if (isLight) Color(0xFF0A1220) else Color.White

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(fill)
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (photoUrl.isNotBlank() && !showNumberOnly) {
            AsyncImage(
                model = photoUrl,
                contentDescription = fullName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val label = if (showNumberOnly || shirtNumber > 0) {
                "$shirtNumber"
            } else {
                fullName.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("").ifBlank { "?" }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (size >= 36.dp) 13.sp else 10.sp
                ),
                color = fg,
                maxLines = 1
            )
        }
    }
}

/** Crisp miniature green pitch preview card used inside the formation selector carousel. */
@Composable
fun FormationMiniPitch(
    template: FormationTemplate,
    selected: Boolean,
    teamColorHex: String = "#00A8FF",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor = parseHexColor(teamColorHex, SgPrimaryBlue)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) SgPrimaryBlue.copy(alpha = 0.18f) else Color(0xFF0F1928),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) SgPrimaryBlue else Color.White.copy(alpha = 0.15f)
        ),
        modifier = modifier
            .width(86.dp)
            .testTag("formation_chip_${template.code.replace("-", "_")}")
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Alternating grass stripes
                    val stripes = 5
                    val sh = size.height / stripes
                    for (i in 0 until stripes) {
                        drawRect(
                            color = if (i % 2 == 0) SgPitchDark else SgPitchLight,
                            topLeft = Offset(0f, i * sh),
                            size = Size(size.width, sh)
                        )
                    }
                    val lc = Color.White.copy(alpha = 0.35f)
                    drawRect(lc, topLeft = Offset(3f, 3f), size = Size(size.width - 6f, size.height - 6f), style = Stroke(1.2f))
                    drawLine(lc, Offset(3f, size.height / 2f), Offset(size.width - 3f, size.height / 2f), strokeWidth = 1f)
                    drawCircle(lc, radius = size.width * 0.14f, center = Offset(size.width / 2f, size.height / 2f), style = Stroke(1f))
                    template.slots.forEach { s ->
                        val cx = size.width * s.pitchX
                        val cy = size.height * s.pitchY
                        drawCircle(
                            color = if (s.line == "GK") SgWarningYellow else dotColor,
                            radius = 4.2.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 4.2.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(0.9.dp.toPx())
                        )
                    }
                }
            }
            Text(
                text = template.code,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = if (selected) SgPrimaryBlue else Color.White,
                maxLines = 1
            )
        }
    }
}

/** Shared high-contrast green football pitch canvas with full regulation white markings. */
@Composable
fun FootballPitchCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stripes = 10
        val stripeH = size.height / stripes
        for (i in 0 until stripes) {
            drawRect(
                color = if (i % 2 == 0) SgPitchDark else SgPitchLight,
                topLeft = Offset(0f, i * stripeH),
                size = Size(size.width, stripeH + 1f)
            )
        }
        // Subtle vignette depth
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.14f), Color.Transparent, Color.Black.copy(alpha = 0.16f))
            ),
            size = size
        )
        val pad = 12.dp.toPx()
        val pw = size.width - pad * 2f
        val ph = size.height - pad * 2f
        val lc = Color.White.copy(alpha = 0.55f)
        val stroke = 1.6.dp.toPx()
        // Touchlines
        drawRect(lc, Offset(pad, pad), Size(pw, ph), style = Stroke(stroke))
        // Halfway line
        val midY = pad + ph * 0.5f
        drawLine(lc, Offset(pad, midY), Offset(pad + pw, midY), strokeWidth = stroke)
        // Center circle & spot
        drawCircle(lc, radius = pw * 0.15f, center = Offset(size.width / 2f, midY), style = Stroke(stroke))
        drawCircle(lc, radius = 2.8.dp.toPx(), center = Offset(size.width / 2f, midY))
        // Top penalty box & 6-yard box
        val penW = pw * 0.56f
        val penH = ph * 0.16f
        drawRect(lc, Offset((size.width - penW) / 2f, pad), Size(penW, penH), style = Stroke(stroke))
        val sixW = pw * 0.28f
        val sixH = ph * 0.06f
        drawRect(lc, Offset((size.width - sixW) / 2f, pad), Size(sixW, sixH), style = Stroke(stroke))
        drawCircle(lc, radius = 2.2.dp.toPx(), center = Offset(size.width / 2f, pad + penH * 0.72f))
        // Bottom penalty box & 6-yard box
        drawRect(lc, Offset((size.width - penW) / 2f, pad + ph - penH), Size(penW, penH), style = Stroke(stroke))
        drawRect(lc, Offset((size.width - sixW) / 2f, pad + ph - sixH), Size(sixW, sixH), style = Stroke(stroke))
        drawCircle(lc, radius = 2.2.dp.toPx(), center = Offset(size.width / 2f, pad + ph - penH * 0.72f))
        // Penalty arcs
        val arcSize = Size(pw * 0.22f, pw * 0.22f)
        drawArc(lc, 25f, 130f, false, Offset(size.width / 2f - arcSize.width / 2f, pad + penH - arcSize.height / 2f), arcSize, style = Stroke(stroke))
        drawArc(lc, 205f, 130f, false, Offset(size.width / 2f - arcSize.width / 2f, pad + ph - penH - arcSize.height / 2f), arcSize, style = Stroke(stroke))
    }
}

/**
 * Interactive editable pitch for the Lineup Builder.
 * Supports tapping empty/filled slots AND drag-and-drop swapping between positions.
 */
@Composable
fun InteractiveLineupPitch(
    slots: List<DraftLineupSlot>,
    formationLabel: String,
    teamColorHex: String,
    captainPlayerId: String,
    viceCaptainPlayerId: String,
    swapSourceIndex: Int? = null,
    onSlotClick: (DraftLineupSlot) -> Unit,
    onSwapSlots: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragDeltaPx by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(0.76f)
            .clip(RoundedCornerShape(18.dp))
            .border(1.5.dp, SgSuccessGreen.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            .testTag("interactive_lineup_pitch")
    ) {
        val wDp = maxWidth
        val hDp = maxHeight
        val wPx = with(density) { wDp.toPx() }
        val hPx = with(density) { hDp.toPx() }

        FootballPitchCanvas(modifier = Modifier.fillMaxSize())

        // Formation Pill
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
        ) {
            Text(
                text = formationLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        // Helper hint
        if (swapSourceIndex != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = SgPrimaryBlue.copy(alpha = 0.92f),
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = Color(0xFF001423), modifier = Modifier.size(14.dp))
                    Text("Tap target slot to swap", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF001423))
                }
            }
        }

        slots.forEach { slot ->
            val p = slot.player
            val isCaptain = p != null && p.id == captainPlayerId
            val isVice = p != null && p.id == viceCaptainPlayerId
            val isSwapSrc = swapSourceIndex == slot.slotIndex
            val isDragging = draggingIndex == slot.slotIndex

            val baseX = wDp * slot.pitchX - 32.dp
            val baseY = hDp * slot.pitchY - 30.dp
            val dx = if (isDragging) dragDeltaPx.x else 0f
            val dy = if (isDragging) dragDeltaPx.y else 0f

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (with(density) { baseX.toPx() } + dx).roundToInt().coerceIn(0, (wPx - with(density) { 64.dp.toPx() }).roundToInt()),
                            (with(density) { baseY.toPx() } + dy).roundToInt().coerceIn(0, (hPx - with(density) { 64.dp.toPx() }).roundToInt())
                        )
                    }
                    .minimumInteractiveComponentSize()
                    .width(64.dp)
                    .pointerInput(slots, slot.slotIndex) {
                        detectDragGestures(
                            onDragStart = {
                                draggingIndex = slot.slotIndex
                                dragDeltaPx = Offset.Zero
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                dragDeltaPx += amount
                            },
                            onDragEnd = {
                                val dropX = (wPx * slot.pitchX + dragDeltaPx.x) / wPx
                                val dropY = (hPx * slot.pitchY + dragDeltaPx.y) / hPx
                                val target = slots
                                    .filter { it.slotIndex != slot.slotIndex }
                                    .minByOrNull { hypot((it.pitchX - dropX).toDouble(), (it.pitchY - dropY).toDouble()) }
                                if (target != null && hypot((target.pitchX - dropX).toDouble(), (target.pitchY - dropY).toDouble()) < 0.16) {
                                    onSwapSlots(slot.slotIndex, target.slotIndex)
                                }
                                draggingIndex = null
                                dragDeltaPx = Offset.Zero
                            },
                            onDragCancel = {
                                draggingIndex = null
                                dragDeltaPx = Offset.Zero
                            }
                        )
                    }
                    .clickable { onSlotClick(slot) }
                    .testTag("pitch_slot_${slot.slotIndex}"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        if (p == null) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .border(
                                        width = if (isSwapSrc) 2.5.dp else 1.5.dp,
                                        color = if (isSwapSrc) SgPrimaryBlue else Color.White.copy(alpha = 0.72f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Assign ${slot.effectivePosition}", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        } else {
                            LineupPlayerAvatar(
                                fullName = p.fullName,
                                photoUrl = p.photoUrl,
                                shirtNumber = slot.effectiveShirtNumber,
                                teamColorHex = if (slot.effectivePosition == "GK") "#D99B00" else teamColorHex,
                                size = 38.dp,
                                borderColor = if (isSwapSrc) SgPrimaryBlue else if (isCaptain) SgWarningYellow else Color.White,
                                borderWidth = if (isSwapSrc || isCaptain) 2.5.dp else 1.5.dp
                            )
                            // Shirt number pill bottom-left
                            if (slot.effectiveShirtNumber > 0 && p.photoUrl.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0A1220))
                                        .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text("${slot.effectiveShirtNumber}", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color.White)
                                }
                            }
                            // Captain / Vice-Captain badge top-right
                            if (isCaptain || isVice) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(if (isCaptain) SgWarningYellow else SgPrimaryBlue)
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(if (isCaptain) "C" else "VC", fontSize = 8.sp, fontWeight = FontWeight.Black, color = Color(0xFF0A1220))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (p == null) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.78f)
                    ) {
                        Text(
                            text = if (p == null) slot.effectivePosition else "#${slot.effectiveShirtNumber} ${p.fullName.substringAfterLast(" ")}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = if (p == null) SgWarningYellow else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Public read-only published lineup pitch for Match Center & Lineup Preview.
 * Shows active on-pitch players, formation, shirt #, photo/initials, C/VC armband, and sub-in/off indicators.
 */
@Composable
fun PublishedLineupPitch(
    players: List<LineupPlayerDoc>,
    formationLabel: String,
    teamColorHex: String,
    onPlayerClick: (LineupPlayerDoc) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val activeStarters = remember(players) {
        players.filter { it.isOnPitch }
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(0.80f)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, SgSuccessGreen.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .testTag("published_lineup_pitch")
    ) {
        val wDp = maxWidth
        val hDp = maxHeight
        FootballPitchCanvas(modifier = Modifier.fillMaxSize())

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.65f),
            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
        ) {
            Text(
                text = formationLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }

        activeStarters.forEach { p ->
            val xOff = (wDp * p.pitchX.toFloat() - 30.dp).coerceIn(2.dp, wDp - 62.dp)
            val yOff = (hDp * p.pitchY.toFloat() - 26.dp).coerceIn(6.dp, hDp - 56.dp)
            Column(
                modifier = Modifier
                    .offset(x = xOff, y = yOff)
                    .minimumInteractiveComponentSize()
                    .width(60.dp)
                    .clickable { onPlayerClick(p) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.Center) {
                    LineupPlayerAvatar(
                        fullName = p.fullName,
                        photoUrl = p.photoUrl,
                        shirtNumber = p.shirtNumber.toInt(),
                        teamColorHex = if (p.assignedPosition.equals("GK", true)) "#D99B00" else teamColorHex,
                        size = 34.dp,
                        borderColor = if (p.isCaptain) SgWarningYellow else Color.White,
                        borderWidth = if (p.isCaptain) 2.2.dp else 1.4.dp
                    )
                    if (p.isCaptain || p.isViceCaptain) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(if (p.isCaptain) SgWarningYellow else SgPrimaryBlue)
                                .padding(horizontal = 4.dp, vertical = 0.5.dp)
                        ) {
                            Text(if (p.isCaptain) "C" else "VC", fontSize = 8.sp, fontWeight = FontWeight.Black, color = Color(0xFF0A1220))
                        }
                    }
                    if (p.subbedOnMinute >= 0L) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(SgSuccessGreen)
                                .padding(1.dp)
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Subbed on at ${p.subbedOnMinute}'", tint = Color(0xFF001A0C), modifier = Modifier.size(9.dp))
                        }
                    }
                }
                Spacer(Modifier.height(1.dp))
                Text(
                    text = "${p.shirtNumber} ${p.fullName.substringAfterLast(" ")}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.7f))
                        .padding(horizontal = 4.dp, vertical = 0.5.dp)
                )
                Text(
                    text = if (p.subbedOnMinute >= 0L) "${p.assignedPosition} · ${p.subbedOnMinute}'" else p.assignedPosition,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = if (p.subbedOnMinute >= 0L) SgSuccessGreen else Color.White.copy(alpha = 0.75f),
                    maxLines = 1
                )
            }
        }
    }
}

/** Displays a crisp red-downward / green-upward substitution row for timelines & history lists. */
@Composable
fun SubstitutionRowBadge(
    playerOffNumber: Int,
    playerOffName: String,
    playerOnNumber: Int,
    playerOnName: String,
    minuteLabel: String,
    reason: String = "",
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF101927),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(shape = RoundedCornerShape(6.dp), color = SgPrimaryBlue.copy(alpha = 0.18f)) {
                Text(
                    text = minuteLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = SgPrimaryBlue,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Off", tint = SgLiveRed, modifier = Modifier.size(14.dp))
                    Text("#$playerOffNumber $playerOffName", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = SgLiveRed, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "On", tint = SgSuccessGreen, modifier = Modifier.size(14.dp))
                    Text("#$playerOnNumber $playerOnName", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = SgSuccessGreen, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (reason.isNotBlank()) {
                Text(reason, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f), maxLines = 1)
            }
        }
    }
}
