package com.example.ui.screens.fantasy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.FantasyFormations
import com.example.data.model.FantasyPlayerPriceDoc
import com.example.data.model.GlobalPlayerDoc
import com.example.domain.FantasyRulesEngine
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@Composable
fun FantasyPitchView(
    formationCode: String,
    startingXiIds: List<String>,
    benchOrderIds: List<String>,
    captainId: String,
    viceCaptainId: String,
    playersById: Map<String, GlobalPlayerDoc>,
    priceOverrides: Map<String, FantasyPlayerPriceDoc>,
    pointsByPlayerId: Map<String, Long>,
    onPlayerTap: (String) -> Unit,
    onMoveBench: (String, Int) -> Unit,
    onPromoteBench: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = FantasyFormations.byCode(formationCode)
    val byPos = startingXiIds.groupBy { FantasyFormations.normalizePosition(playersById[it]?.position) }
    val gks = byPos["GK"].orEmpty().take(spec.gk)
    val defs = byPos["DEF"].orEmpty().take(spec.def)
    val mids = byPos["MID"].orEmpty().take(spec.mid)
    val fwds = byPos["FWD"].orEmpty().take(spec.fwd)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Football pitch container
        Surface(
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, SgSuccessGreen.copy(alpha = 0.45f)),
            color = Color(0xFF0A2E1F),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 390.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF0C3B27),
                                Color(0xFF092C1E),
                                Color(0xFF0C3B27),
                                Color(0xFF072318)
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val lineColor = Color.White.copy(alpha = 0.22f)
                    val stroke = 2.dp.toPx()
                    // Outer boundary
                    drawRect(
                        color = lineColor,
                        topLeft = Offset(14.dp.toPx(), 14.dp.toPx()),
                        size = Size(size.width - 28.dp.toPx(), size.height - 28.dp.toPx()),
                        style = Stroke(width = stroke)
                    )
                    // Halfway line
                    val midY = size.height / 2f
                    drawLine(
                        color = lineColor,
                        start = Offset(14.dp.toPx(), midY),
                        end = Offset(size.width - 14.dp.toPx(), midY),
                        strokeWidth = stroke
                    )
                    // Center circle
                    drawCircle(
                        color = lineColor,
                        radius = size.minDimension * 0.13f,
                        center = Offset(size.width / 2f, midY),
                        style = Stroke(width = stroke)
                    )
                    drawCircle(color = lineColor, radius = 3.dp.toPx(), center = Offset(size.width / 2f, midY))
                    // Penalty boxes
                    val boxW = size.width * 0.44f
                    val boxH = size.height * 0.14f
                    drawRect(
                        color = lineColor,
                        topLeft = Offset((size.width - boxW) / 2f, 14.dp.toPx()),
                        size = Size(boxW, boxH),
                        style = Stroke(width = stroke)
                    )
                    drawRect(
                        color = lineColor,
                        topLeft = Offset((size.width - boxW) / 2f, size.height - 14.dp.toPx() - boxH),
                        size = Size(boxW, boxH),
                        style = Stroke(width = stroke)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PitchRow(
                        label = "FWD",
                        targetCount = spec.fwd,
                        playerIds = fwds,
                        captainId = captainId,
                        viceCaptainId = viceCaptainId,
                        playersById = playersById,
                        priceOverrides = priceOverrides,
                        pointsByPlayerId = pointsByPlayerId,
                        onPlayerTap = onPlayerTap
                    )
                    PitchRow(
                        label = "MID",
                        targetCount = spec.mid,
                        playerIds = mids,
                        captainId = captainId,
                        viceCaptainId = viceCaptainId,
                        playersById = playersById,
                        priceOverrides = priceOverrides,
                        pointsByPlayerId = pointsByPlayerId,
                        onPlayerTap = onPlayerTap
                    )
                    PitchRow(
                        label = "DEF",
                        targetCount = spec.def,
                        playerIds = defs,
                        captainId = captainId,
                        viceCaptainId = viceCaptainId,
                        playersById = playersById,
                        priceOverrides = priceOverrides,
                        pointsByPlayerId = pointsByPlayerId,
                        onPlayerTap = onPlayerTap
                    )
                    PitchRow(
                        label = "GK",
                        targetCount = spec.gk,
                        playerIds = gks,
                        captainId = captainId,
                        viceCaptainId = viceCaptainId,
                        playersById = playersById,
                        priceOverrides = priceOverrides,
                        pointsByPlayerId = pointsByPlayerId,
                        onPlayerTap = onPlayerTap
                    )
                }
            }
        }

        // Substitutes Bench Strip
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Substitutes Bench (${benchOrderIds.size})", style = MaterialTheme.typography.titleSmall, color = SgSecondaryBlue)
                    Text("Auto-sub order", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (benchOrderIds.isEmpty()) {
                    Text("Add up to 15 total players to fill your 4-player bench for automatic substitutions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    benchOrderIds.forEachIndexed { idx, pid ->
                        val p = playersById[pid]
                        val price = FantasyRulesEngine.resolvePlayerPrice(p, priceOverrides)
                        val avail = priceOverrides[pid]?.availability ?: "AVAILABLE"
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF111722),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = SgWarningYellow,
                                    modifier = Modifier.width(20.dp)
                                )
                                Column(Modifier.weight(1f).clickable { onPlayerTap(pid) }) {
                                    Text(
                                        p?.fullName ?: pid,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${FantasyFormations.normalizePosition(p?.position)} · ${price} cr · ${avail}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (avail == "AVAILABLE") SgSecondaryBlue else SgWarningYellow
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveBench(pid, -1) },
                                    enabled = idx > 0
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Higher priority")
                                }
                                IconButton(
                                    onClick = { onPromoteBench(pid) }
                                ) {
                                    Icon(Icons.Default.SwapVert, contentDescription = "Swap into XI", tint = SgSuccessGreen)
                                }
                                IconButton(
                                    onClick = { onMoveBench(pid, 1) },
                                    enabled = idx < benchOrderIds.lastIndex
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Lower priority")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PitchRow(
    label: String,
    targetCount: Int,
    playerIds: List<String>,
    captainId: String,
    viceCaptainId: String,
    playersById: Map<String, GlobalPlayerDoc>,
    priceOverrides: Map<String, FantasyPlayerPriceDoc>,
    pointsByPlayerId: Map<String, Long>,
    onPlayerTap: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Top
    ) {
        val slots = maxOf(targetCount, playerIds.size)
        for (i in 0 until slots) {
            val pid = playerIds.getOrNull(i)
            if (pid != null) {
                PitchPlayerChip(
                    player = playersById[pid],
                    fallbackId = pid,
                    isCaptain = pid == captainId,
                    isViceCaptain = pid == viceCaptainId,
                    price = FantasyRulesEngine.resolvePlayerPrice(playersById[pid], priceOverrides),
                    availability = priceOverrides[pid]?.availability ?: "AVAILABLE",
                    points = pointsByPlayerId[pid],
                    onClick = { onPlayerTap(pid) },
                    modifier = Modifier.weight(1f)
                )
            } else {
                Column(
                    modifier = Modifier.weight(1f).padding(horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+", color = Color.White.copy(alpha = 0.55f), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.45f))
                }
            }
        }
    }
}

@Composable
private fun PitchPlayerChip(
    player: GlobalPlayerDoc?,
    fallbackId: String,
    isCaptain: Boolean,
    isViceCaptain: Boolean,
    price: Double,
    availability: String,
    points: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val name = player?.fullName?.substringAfterLast(" ") ?: player?.fullName ?: fallbackId
    val shirt = player?.shirtNumber?.takeIf { it > 0L }?.toString() ?: ""
    val pos = FantasyFormations.normalizePosition(player?.position)
    val badgeColor = when (availability) {
        "INJURED", "SUSPENDED" -> SgLiveRed
        "DOUBTFUL" -> SgWarningYellow
        else -> SgSuccessGreen
    }

    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF102032),
                border = BorderStroke(
                    width = if (isCaptain) 2.5.dp else 1.5.dp,
                    color = if (isCaptain) SgWarningYellow else if (isViceCaptain) SgPrimaryBlue else Color.White.copy(alpha = 0.7f)
                ),
                modifier = Modifier.size(44.dp)
            ) {
                if (!player?.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = player?.photoUrl,
                        contentDescription = player?.fullName ?: fallbackId,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            shirt.ifBlank { name.take(2).uppercase() },
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
            if (isCaptain || isViceCaptain) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (isCaptain) SgWarningYellow else SgPrimaryBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (isCaptain) "C" else "V",
                        color = Color(0xFF001423),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            if (availability != "AVAILABLE") {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = Color(0xD90A1018)
        ) {
            Text(
                name,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
        Text(
            if (points != null) "$pos · $points pts" else "$pos · ${price}cr",
            color = if (points != null && points > 0) SgSuccessGreen else Color.White.copy(alpha = 0.78f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun SelectedPlayerActionCard(
    player: GlobalPlayerDoc?,
    playerId: String,
    isInStartingXi: Boolean,
    isCaptain: Boolean,
    isViceCaptain: Boolean,
    price: Double,
    availability: String,
    onSetCaptain: () -> Unit,
    onSetViceCaptain: () -> Unit,
    onToggleBench: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF141C2A),
        border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(player?.fullName ?: playerId, style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Text(
                        "${FantasyFormations.normalizePosition(player?.position)} · ${player?.teamName.orEmpty().ifBlank { "Club" }} · $price cr · $availability",
                        style = MaterialTheme.typography.labelSmall,
                        color = SgSecondaryBlue
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onSetCaptain,
                    enabled = isInStartingXi && !isCaptain,
                    colors = ButtonDefaults.buttonColors(containerColor = SgWarningYellow, contentColor = Color(0xFF001423)),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Captain") }
                Button(
                    onClick = onSetViceCaptain,
                    enabled = isInStartingXi && !isViceCaptain,
                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Vice-C") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onToggleBench,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text(if (isInStartingXi) "Send to Bench" else "Move to XI") }
                OutlinedButton(
                    onClick = onRemove,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Remove", color = SgLiveRed) }
            }
        }
    }
}
