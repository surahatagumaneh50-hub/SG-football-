package com.example.ui.screens.fantasy

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AchievementDefinitionDoc
import com.example.data.model.FantasyAchievementIds
import com.example.data.model.FantasyCompetitionDoc
import com.example.data.model.FantasyCompetitionTypes
import com.example.data.model.FantasyFormations
import com.example.data.model.FantasyGameweekDoc
import com.example.data.model.FantasyLeagueMemberDoc
import com.example.data.model.FantasyPlayerAnalytics
import com.example.data.model.FantasyPlayerPointDoc
import com.example.data.model.FantasyPlayerPriceDoc
import com.example.data.model.FantasyPrivateLeagueDoc
import com.example.data.model.FantasyScoringRulesDoc
import com.example.data.model.FantasyTeamDoc
import com.example.data.model.FantasyTransferDoc
import com.example.data.model.FantasyUserStats
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.UserAchievementDoc
import com.example.domain.FantasyRulesEngine
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow
import java.util.concurrent.TimeUnit

@Composable
fun FantasyHomeContent(
    activeComp: FantasyCompetitionDoc,
    competitions: List<FantasyCompetitionDoc>,
    myTeam: FantasyTeamDoc?,
    currentGw: FantasyGameweekDoc?,
    overallRank: Long,
    topPlayers: List<FantasyPlayerPointDoc>,
    recentTransfers: List<FantasyTransferDoc>,
    onSelectComp: (String) -> Unit,
    onGoTab: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Hero banner
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, SgSuccessGreen.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(Brush.linearGradient(listOf(Color(0xFF08221B), Color(0xFF0A3248))))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        activeComp.name.ifBlank { "SG Global Fantasy 2026/27" },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(shape = RoundedCornerShape(8.dp), color = SgSuccessGreen.copy(alpha = 0.2f)) {
                        Text(
                            FantasyCompetitionTypes.label(activeComp.competitionType),
                            style = MaterialTheme.typography.labelSmall,
                            color = SgSuccessGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    "Entertainment only · Earn XP & digital badges (no gambling, betting, deposits, or cash prizes).",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniTile("Total Pts", "${myTeam?.totalPoints ?: 0}", SgSuccessGreen, Modifier.weight(1f))
                    StatMiniTile("Last GW", "${myTeam?.weeklyPoints ?: 0}", SgSecondaryBlue, Modifier.weight(1f))
                    StatMiniTile("Rank", if (overallRank > 0L) "#$overallRank" else "—", SgWarningYellow, Modifier.weight(1f))
                }
                if (currentGw != null) {
                    Text(
                        "Current: GW ${currentGw.gameweekNumber} (${currentGw.status}) · ${formatDeadlineCountdown(currentGw)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (currentGw.isLocked) SgWarningYellow else Color.White.copy(alpha = 0.88f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onGoTab(1) },
                        colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001423)),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("fantasy_home_manage_team")
                    ) { Text(if (myTeam == null) "Build My XI" else "My Team") }
                    OutlinedButton(
                        onClick = { onGoTab(3) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Transfers", color = Color.White) }
                }
            }
        }

        // Active competitions picker
        if (competitions.isNotEmpty()) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Active Fantasy Competitions (${competitions.size})", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                    competitions.forEach { c ->
                        val selected = c.id == activeComp.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) SgPrimaryBlue.copy(alpha = 0.14f) else Color(0xFF111722),
                            border = BorderStroke(1.dp, if (selected) SgPrimaryBlue else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth().clickable { onSelectComp(c.id) }
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(c.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text("${FantasyCompetitionTypes.label(c.competitionType)} · ${c.season} · Budget ${c.effectiveBudget()} cr", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                                }
                                Text(c.status, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (c.status == "ACTIVE" || c.status == "REGISTRATION_OPEN") SgSuccessGreen else SgWarningYellow)
                            }
                        }
                    }
                }
            }
        }

        // Top performer highlights (real confirmed points only)
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Player Performance Highlights", style = MaterialTheme.typography.titleSmall, color = SgWarningYellow)
                if (topPlayers.isEmpty()) {
                    Text("No confirmed Gameweek scoring records yet. Highlights appear automatically after matches are scored.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    topPlayers.take(5).forEach { pp ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("${pp.playerName} (${pp.position})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(pp.explanation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text("${pp.pointsTotal} pts", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgSuccessGreen)
                        }
                    }
                }
            }
        }

        // Recent Activity
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Recent Fantasy Activity", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                if (!myTeam?.lastScoreExplanation.isNullOrBlank()) {
                    Text("Last Score: ${myTeam?.lastScoreExplanation}", style = MaterialTheme.typography.bodySmall, color = SgSuccessGreen)
                }
                if (recentTransfers.isEmpty() && myTeam?.lastScoreExplanation.isNullOrBlank()) {
                    Text("No recent transfers or scoring events yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    recentTransfers.take(4).forEach { tr ->
                        Text(
                            "GW ${tr.gameweekNumber}: ${tr.playerOutName} → ${tr.playerInName} (${if (tr.wasFreeTransfer) "Free" else "${tr.pointPenalty} pts"})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FantasyGameweeksContent(
    gameweeks: List<FantasyGameweekDoc>
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (gameweeks.isEmpty()) {
            EmptyFantasyCard(
                "No Gameweeks Scheduled Yet",
                "Super Admins and Fantasy competition creators can schedule Gameweeks, set deadlines, and publish confirmed results from the Admin Dashboard."
            )
        } else {
            gameweeks.forEach { gw ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (gw.isLocked) SgWarningYellow.copy(alpha = 0.4f) else SgSuccessGreen.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("GW ${gw.gameweekNumber} · ${gw.label}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                gw.status,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (gw.isLocked) SgWarningYellow else SgSuccessGreen
                            )
                        }
                        Text(formatDeadlineCountdown(gw), style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                        Text(
                            "Fixtures: ${gw.fixtureMatchIds.size} linked · Scoring: ${gw.scoringStatus} · ${if (gw.snapshotTaken) "Squads Locked" else "Open for Edits"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FantasyTransfersContent(
    myTeam: FantasyTeamDoc?,
    currentGw: FantasyGameweekDoc?,
    competition: FantasyCompetitionDoc,
    globalPlayers: List<GlobalPlayerDoc>,
    priceOverrides: Map<String, FantasyPlayerPriceDoc>,
    myTransfers: List<FantasyTransferDoc>,
    onExecuteTransfer: (
        outId: String, outName: String, outPrice: Double,
        inId: String, inName: String, inPrice: Double, inPos: String, inTeamId: String,
        isFree: Boolean, penalty: Long, newUsed: Double, newRem: Double
    ) -> Unit,
    onCancelTransfer: (String) -> Unit
) {
    if (myTeam == null) {
        EmptyFantasyCard("Build Your Squad First", "Create and save your Fantasy squad in the My Team tab before making player transfers.")
        return
    }
    val playersById = remember(globalPlayers) { globalPlayers.associateBy { it.id } }
    var outPlayerId by remember { mutableStateOf(myTeam.playerIds.firstOrNull().orEmpty()) }
    var inPlayerId by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }

    val outPlayer = playersById[outPlayerId]
    val outPos = FantasyFormations.normalizePosition(outPlayer?.position ?: myTeam.playerPositions[outPlayerId])
    val inPlayer = playersById[inPlayerId]

    val validation = remember(outPlayerId, inPlayerId, myTeam, currentGw, playersById, priceOverrides) {
        if (outPlayerId.isNotBlank() && inPlayerId.isNotBlank()) {
            FantasyRulesEngine.validateTransfer(myTeam, outPlayerId, inPlayerId, playersById, priceOverrides, competition, currentGw)
        } else null
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (currentGw?.isLocked == true) {
            Surface(shape = RoundedCornerShape(12.dp), color = SgWarningYellow.copy(alpha = 0.16f), border = BorderStroke(1.dp, SgWarningYellow), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Lock, contentDescription = "Locked", tint = SgWarningYellow)
                    Text("Gameweek ${currentGw.gameweekNumber} deadline has passed. Transfers are locked until next GW.", style = MaterialTheme.typography.bodySmall, color = SgWarningYellow)
                }
            }
        }

        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Transfer Market", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniTile("Free Left", "${myTeam.freeTransfersRemaining}", SgSuccessGreen, Modifier.weight(1f))
                    StatMiniTile("Budget Left", "${myTeam.budgetRemaining} cr", SgWarningYellow, Modifier.weight(1f))
                    StatMiniTile("Hit Cost", "${competition.transferHitPoints} pts", SgLiveRed, Modifier.weight(1f))
                }
                Text("1. Tap player to transfer OUT", style = MaterialTheme.typography.labelLarge, color = SgSecondaryBlue)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    myTeam.playerIds.forEach { pid ->
                        val p = playersById[pid]
                        val pos = FantasyFormations.normalizePosition(p?.position ?: myTeam.playerPositions[pid])
                        FilterChip(
                            selected = outPlayerId == pid,
                            onClick = { outPlayerId = pid; inPlayerId = "" },
                            label = { Text("${p?.fullName?.substringAfterLast(" ") ?: pid} ($pos)") }
                        )
                    }
                }
                Text("2. Select replacement ($outPos)", style = MaterialTheme.typography.labelLarge, color = SgSuccessGreen)
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search $outPos replacements") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val candidates = globalPlayers.filter { p ->
                    p.id !in myTeam.playerIds &&
                        FantasyFormations.normalizePosition(p.position) == outPos &&
                        (search.isBlank() || p.fullName.contains(search, ignoreCase = true) || p.teamName.contains(search, ignoreCase = true))
                }.take(15)
                candidates.forEach { cand ->
                    val price = FantasyRulesEngine.resolvePlayerPrice(cand, priceOverrides)
                    val picked = inPlayerId == cand.id
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (picked) SgSuccessGreen.copy(alpha = 0.16f) else Color(0xFF111722),
                        border = BorderStroke(1.dp, if (picked) SgSuccessGreen else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { inPlayerId = cand.id }
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(cand.fullName, style = MaterialTheme.typography.bodyMedium)
                                Text("${cand.teamName.ifBlank { cand.nationality }} · $outPos", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                            }
                            Text("$price cr", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgWarningYellow)
                        }
                    }
                }
                validation?.errors?.forEach { err ->
                    Text("• $err", style = MaterialTheme.typography.labelSmall, color = SgLiveRed)
                }
                Button(
                    onClick = {
                        val v = validation ?: return@Button
                        val inP = inPlayer ?: return@Button
                        onExecuteTransfer(
                            outPlayerId,
                            outPlayer?.fullName ?: myTeam.playerNames[outPlayerId] ?: outPlayerId,
                            FantasyRulesEngine.resolvePlayerPrice(outPlayer, priceOverrides),
                            inP.id,
                            inP.fullName,
                            FantasyRulesEngine.resolvePlayerPrice(inP, priceOverrides),
                            FantasyFormations.normalizePosition(inP.position),
                            inP.effectiveTeamId(),
                            v.isFreeTransfer,
                            v.pointPenalty,
                            v.newBudgetUsed,
                            v.newBudgetRemaining
                        )
                        inPlayerId = ""
                    },
                    enabled = validation?.isValid == true && inPlayer != null,
                    colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001423)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fantasy_confirm_transfer_button")
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (validation?.isFreeTransfer != false) "Confirm Free Transfer" else "Confirm Transfer (${validation.pointPenalty} pts)")
                }
            }
        }

        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Transfer History (${myTransfers.size})", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                if (myTransfers.isEmpty()) {
                    Text("No transfers recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    myTransfers.forEach { tr ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("GW ${tr.gameweekNumber}: ${tr.playerOutName} → ${tr.playerInName}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                Text("${tr.status} · ${if (tr.wasFreeTransfer) "Free" else "${tr.pointPenalty} pts"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (tr.status == "PENDING") {
                                OutlinedButton(onClick = { onCancelTransfer(tr.id) }) { Text("Cancel") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FantasyLeaguesContent(
    currentUserId: String,
    activeComp: FantasyCompetitionDoc,
    privateLeagues: List<FantasyPrivateLeagueDoc>,
    leagueMembers: List<FantasyLeagueMemberDoc>,
    allTeams: List<FantasyTeamDoc>,
    lastIssuedCode: String?,
    onClearIssuedCode: () -> Unit,
    onCreateLeague: (name: String, desc: String, requiresApproval: Boolean) -> Unit,
    onJoinByCode: (String) -> Unit,
    onRotateCode: (leagueId: String, revokeOnly: Boolean) -> Unit,
    onUpdateMember: (leagueId: String, targetUid: String, status: String) -> Unit
) {
    val ctx = LocalContext.current
    var newName by remember { mutableStateOf("") }
    var newDesc by remember { mutableStateOf("") }
    var reqApproval by remember { mutableStateOf(false) }
    var joinCode by remember { mutableStateOf("") }
    var selectedLeagueId by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!lastIssuedCode.isNullOrBlank()) {
            Surface(shape = RoundedCornerShape(14.dp), color = SgSuccessGreen.copy(alpha = 0.16f), border = BorderStroke(1.dp, SgSuccessGreen), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Private League Invite Code (shown once)", style = MaterialTheme.typography.labelLarge, color = SgSuccessGreen)
                    Text(lastIssuedCode, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("SG Fantasy Code", lastIssuedCode))
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy")
                            Spacer(Modifier.width(4.dp))
                            Text("Copy")
                        }
                        OutlinedButton(onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Join my SG Football Fantasy Private League! Code: $lastIssuedCode")
                            }
                            ctx.startActivity(Intent.createChooser(send, "Share Invite Code"))
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Share")
                            Spacer(Modifier.width(4.dp))
                            Text("Share")
                        }
                        TextButton(onClick = onClearIssuedCode) { Text("Done") }
                    }
                }
            }
        }

        // Join by code
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Join Private League", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                OutlinedTextField(
                    value = joinCode,
                    onValueChange = { joinCode = it.uppercase() },
                    label = { Text("Enter Invite Code (FL-XXXX-XXXX-XXXX)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onJoinByCode(joinCode); joinCode = "" },
                    enabled = joinCode.trim().length >= 6,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Join League") }
            }
        }

        // Create league
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Create Private League", style = MaterialTheme.typography.titleSmall, color = SgSuccessGreen)
                OutlinedTextField(value = newName, onValueChange = { newName = it.take(60) }, label = { Text("League Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = newDesc, onValueChange = { newDesc = it.take(240) }, label = { Text("Description (optional)") }, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Require owner approval", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = reqApproval, onCheckedChange = { reqApproval = it })
                }
                Button(
                    onClick = { onCreateLeague(newName, newDesc, reqApproval); newName = ""; newDesc = "" },
                    enabled = newName.trim().length >= 2,
                    colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001423)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fantasy_create_league_button")
                ) { Text("Create Private League (${activeComp.name.ifBlank { "Global" }})") }
            }
        }

        val myLeagues = privateLeagues.filter { it.ownerId == currentUserId || currentUserId in it.memberUids }
        Text("My Private Leagues (${myLeagues.size})", style = MaterialTheme.typography.titleSmall, color = SgWarningYellow)
        if (myLeagues.isEmpty()) {
            Text("You haven't joined any private leagues yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            myLeagues.forEach { lg ->
                val isOwner = lg.ownerId == currentUserId
                val expanded = selectedLeagueId == lg.id
                val memberTeams = allTeams.filter { it.userId in lg.memberUids && (lg.competitionId == "global" || it.competitionId == lg.competitionId) }
                val rows = FantasyRulesEngine.buildLeaderboardRows(memberTeams)
                val pending = leagueMembers.filter { it.leagueId == lg.id && it.status == "PENDING" }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (expanded) SgPrimaryBlue else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().clickable { selectedLeagueId = if (expanded) "" else lg.id }
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(lg.name, style = MaterialTheme.typography.titleSmall)
                                Text("${lg.memberUids.size}/${lg.maxMembers} members · Hint: ••••${lg.inviteCodeHint} · ${if (lg.inviteRevoked) "REVOKED" else "ACTIVE"}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                            }
                            Text(if (expanded) "Hide" else "View", style = MaterialTheme.typography.labelMedium, color = SgPrimaryBlue)
                        }
                        if (expanded) {
                            rows.forEach { r ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("#${r.rank} ${r.teamName} (${r.displayName})", style = MaterialTheme.typography.bodySmall)
                                    Text("${r.points} pts", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgSuccessGreen)
                                }
                            }
                            if (isOwner) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onRotateCode(lg.id, false) }) { Text("New Code") }
                                    OutlinedButton(onClick = { onRotateCode(lg.id, true) }) { Text("Revoke", color = SgLiveRed) }
                                }
                                pending.forEach { pm ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Pending: ${pm.displayName}", style = MaterialTheme.typography.bodySmall)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            TextButton(onClick = { onUpdateMember(lg.id, pm.userId, "APPROVED") }) { Text("Approve", color = SgSuccessGreen) }
                                            TextButton(onClick = { onUpdateMember(lg.id, pm.userId, "REMOVED") }) { Text("Decline", color = SgLiveRed) }
                                        }
                                    }
                                }
                            } else {
                                OutlinedButton(onClick = { onUpdateMember(lg.id, currentUserId, "REMOVED") }) { Text("Leave League", color = SgLiveRed) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FantasyLeaderboardsContent(
    currentUserId: String,
    myTeam: FantasyTeamDoc?,
    allTeams: List<FantasyTeamDoc>,
    privateLeagues: List<FantasyPrivateLeagueDoc>,
    globalPlayers: List<GlobalPlayerDoc>
) {
    val scopes = listOf("Overall", "Gameweek", "Friends", "Private", "Country", "Monthly", "Season")
    var scope by remember { mutableStateOf("Overall") }
    var inspectedTeam by remember { mutableStateOf<FantasyTeamDoc?>(null) }

    val filtered = remember(scope, allTeams, myTeam, privateLeagues) {
        when (scope) {
            "Country" -> allTeams.filter { myTeam?.ownerCountryCode.isNullOrBlank() || it.ownerCountryCode.equals(myTeam?.ownerCountryCode, ignoreCase = true) }
            "Private" -> {
                val myUids = privateLeagues.filter { currentUserId in it.memberUids }.flatMap { it.memberUids }.toSet()
                allTeams.filter { it.userId in myUids }
            }
            else -> allTeams
        }
    }
    val rows = remember(filtered, scope) {
        FantasyRulesEngine.buildLeaderboardRows(filtered, useWeeklyPoints = scope == "Gameweek")
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            scopes.forEach { sc ->
                FilterChip(selected = scope == sc, onClick = { scope = sc }, label = { Text(sc) })
            }
        }
        if (rows.isEmpty()) {
            EmptyFantasyCard("No Ranked Squads Yet", "Once managers submit squads in this scope, real rankings with tie-breaking and rank movement appear here.")
        } else {
            rows.take(60).forEach { r ->
                val teamObj = allTeams.firstOrNull { it.id == r.teamId }
                val delta = r.rankDelta
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (r.userId == currentUserId) SgSuccessGreen else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().clickable { inspectedTeam = teamObj }
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "#${r.rank}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (r.rank <= 3L) SgWarningYellow else SgSecondaryBlue,
                            modifier = Modifier.width(38.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(r.teamName, style = MaterialTheme.typography.titleSmall)
                            Text("${r.displayName} · ${teamObj?.formation ?: "4-3-3"}${if (r.countryCode.isNotBlank()) " · ${r.countryCode}" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${r.points} pts", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgSuccessGreen)
                            if (delta != 0L) {
                                Text(
                                    if (delta > 0L) "▲ $delta" else "▼ ${-delta}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (delta > 0L) SgSuccessGreen else SgLiveRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedTeam?.let { t ->
        AlertDialog(
            onDismissRequest = { inspectedTeam = null },
            title = { Text("${t.teamName} (${t.formation})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Manager: ${t.ownerDisplayName} · ${t.totalPoints} pts total", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                    t.playerIds.forEach { pid ->
                        val p = globalPlayers.firstOrNull { it.id == pid }
                        val tag = when (pid) {
                            t.captainPlayerId -> " (C)"
                            t.viceCaptainPlayerId -> " (VC)"
                            else -> ""
                        }
                        Text("• ${p?.fullName ?: t.playerNames[pid] ?: pid} [${t.playerPositions[pid] ?: "MID"}]$tag", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { inspectedTeam = null }) { Text("Close") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FantasyStatsContent(
    userStats: FantasyUserStats,
    playerAnalytics: List<FantasyPlayerAnalytics>
) {
    var sortBy by remember { mutableStateOf("Points") }
    val sorted = remember(playerAnalytics, sortBy) {
        when (sortBy) {
            "Ownership" -> playerAnalytics.sortedByDescending { it.selectedByPct }
            "Value" -> playerAnalytics.sortedByDescending { it.valuePerCredit }
            else -> playerAnalytics.sortedByDescending { it.totalPoints }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("My Season Analytics", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniTile("Avg / GW", "${userStats.averageGwPoints}", SgSuccessGreen, Modifier.weight(1f))
                    StatMiniTile("Best GW", "${userStats.bestGameweekPoints}", SgWarningYellow, Modifier.weight(1f))
                    StatMiniTile("Transfers", "${userStats.totalTransfers}", SgSecondaryBlue, Modifier.weight(1f))
                }
                Text(
                    "Squad Value: ${userStats.squadValueUsed} cr · Remaining: ${userStats.budgetRemaining} cr" +
                        if (userStats.captainName.isNotBlank()) " · Best C: ${userStats.captainName} (${userStats.captainPoints} pts)" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Points", "Ownership", "Value").forEach { mode ->
                FilterChip(selected = sortBy == mode, onClick = { sortBy = mode }, label = { Text("Sort: $mode") })
            }
        }

        sorted.take(25).forEach { pa ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("${pa.playerName} (${pa.position})", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text(
                            if (pa.hasConfirmedStats) "${pa.goals}G · ${pa.assists}A · ${pa.cleanSheets}CS · Sel ${pa.selectedByPct}%"
                            else "No confirmed match stats yet · Sel ${pa.selectedByPct}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${pa.totalPoints} pts", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgSuccessGreen)
                        Text("${pa.price} cr", style = MaterialTheme.typography.labelSmall, color = SgWarningYellow)
                    }
                }
            }
        }
    }
}

@Composable
fun FantasyAchievementsContent(
    badgeDefs: List<AchievementDefinitionDoc>,
    userAchievements: List<UserAchievementDoc>,
    myTeam: FantasyTeamDoc?
) {
    val fantasyIds = remember {
        setOf(
            FantasyAchievementIds.FIRST_FANTASY_TEAM,
            FantasyAchievementIds.FIRST_GW_COMPLETED,
            FantasyAchievementIds.CAPTAIN_SUCCESS,
            FantasyAchievementIds.TOP_10_GW,
            FantasyAchievementIds.FIVE_CONSECUTIVE_GWS,
            FantasyAchievementIds.TOP_100_OVERALL,
            FantasyAchievementIds.FANTASY_CHAMPION,
            FantasyAchievementIds.PRIVATE_LEAGUE_WINNER,
            "fantasy_manager"
        )
    }
    val earnedIds = remember(userAchievements, myTeam) {
        val base = userAchievements.map { it.badgeId }.toMutableSet()
        if (myTeam != null) base += FantasyAchievementIds.FIRST_FANTASY_TEAM
        if ((myTeam?.lastGameweekScored ?: 0L) >= 1L) base += FantasyAchievementIds.FIRST_GW_COMPLETED
        if ((myTeam?.lastGameweekScored ?: 0L) >= 5L) base += FantasyAchievementIds.FIVE_CONSECUTIVE_GWS
        if (myTeam?.currentRank in 1L..100L) base += FantasyAchievementIds.TOP_100_OVERALL
        base
    }
    val list = badgeDefs.filter { it.badgeId in fantasyIds }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val unlockedCount = list.count { it.badgeId in earnedIds }
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Fantasy Badges ($unlockedCount / ${list.size})", style = MaterialTheme.typography.titleSmall, color = SgWarningYellow)
                LinearProgressIndicator(
                    progress = { if (list.isEmpty()) 0f else unlockedCount.toFloat() / list.size.toFloat() },
                    color = SgSuccessGreen,
                    trackColor = Color.White.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                )
            }
        }
        list.forEach { badge ->
            val unlocked = badge.badgeId in earnedIds
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (unlocked) SgSuccessGreen else MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(
                        if (unlocked) Icons.Default.Verified else Icons.Default.EmojiEvents,
                        contentDescription = badge.name,
                        tint = if (unlocked) SgSuccessGreen else Color.Gray,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(badge.name, style = MaterialTheme.typography.titleSmall)
                        Text(badge.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Unlock: ${badge.unlockCondition} · +${badge.xpReward} XP", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                    }
                    Text(if (unlocked) "EARNED" else "LOCKED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (unlocked) SgSuccessGreen else Color.Gray)
                }
            }
        }
    }
}

@Composable
fun FantasyRulesContent(
    competition: FantasyCompetitionDoc,
    rules: FantasyScoringRulesDoc
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(14.dp), color = SgSuccessGreen.copy(alpha = 0.12f), border = BorderStroke(1.dp, SgSuccessGreen), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Entertainment-Only Fair Play Policy", style = MaterialTheme.typography.titleSmall, color = SgSuccessGreen)
                Text("SG Fantasy Football is a free, skill-based entertainment game using virtual credits only. There is no gambling, betting, wagering, deposit requirement, or cash prize.", style = MaterialTheme.typography.bodySmall)
            }
        }
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Squad & Transfer Rules", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                Text("• Virtual Budget: ${competition.effectiveBudget()} credits", style = MaterialTheme.typography.bodySmall)
                Text("• Squad Size: up to ${competition.effectiveSquadSize()} players (${competition.maxGk} GK, ${competition.maxDef} DEF, ${competition.maxMid} MID, ${competition.maxFwd} FWD)", style = MaterialTheme.typography.bodySmall)
                Text("• Max players from one real club: ${competition.maxPlayersPerTeam}", style = MaterialTheme.typography.bodySmall)
                Text("• Formations supported: ${FantasyFormations.allCodes.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                Text("• Free transfers / Gameweek: ${competition.freeTransfersPerGw} (extra transfer: ${competition.transferHitPoints} pts)", style = MaterialTheme.typography.bodySmall)
                Text("• Automatic substitutions: ${if (competition.autoSubsEnabled) "Enabled (respects legal formations)" else "Disabled"}", style = MaterialTheme.typography.bodySmall)
            }
        }
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Scoring Breakdown (v${rules.version})", style = MaterialTheme.typography.titleSmall, color = SgWarningYellow)
                Text("• Appearance (<60 min): +${rules.appearanceUnder60Points} · (60+ min): +${rules.appearance60PlusPoints}", style = MaterialTheme.typography.bodySmall)
                Text("• Goals: GK +${rules.goalGkPoints} · DEF +${rules.goalDefPoints} · MID +${rules.goalMidPoints} · FWD +${rules.goalFwdPoints}", style = MaterialTheme.typography.bodySmall)
                Text("• Assist: +${rules.assistPoints}", style = MaterialTheme.typography.bodySmall)
                Text("• Clean Sheet: GK/DEF +${rules.cleanSheetDefGkPoints} · MID +${rules.cleanSheetMidPoints}", style = MaterialTheme.typography.bodySmall)
                Text("• Goalkeeper Saves: +1 per ${rules.savesPerPoint} saves · Penalty Save: +${rules.penaltySavePoints}", style = MaterialTheme.typography.bodySmall)
                Text("• Goals Conceded (GK/DEF): ${rules.goalsConcededPenaltyPoints} per ${rules.goalsConcededPerPenalty} conceded", style = MaterialTheme.typography.bodySmall)
                Text("• Cards & Mistakes: YC ${rules.yellowCardPoints} · RC ${rules.redCardPoints} · OG ${rules.ownGoalPoints} · Pen Miss ${rules.penaltyMissedPoints}", style = MaterialTheme.typography.bodySmall)
                Text("• Bonus / POTM: ${if (rules.bonusPointsEnabled) "Enabled (POTM +${rules.potmBonusPoints})" else "Disabled"}", style = MaterialTheme.typography.bodySmall)
                Text("• Captain: x${rules.captainMultiplier} (Vice-Captain x${rules.viceCaptainFallbackMultiplier} if Captain does not play)", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun StatMiniTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF0E1520), modifier = modifier) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun EmptyFantasyCard(title: String, body: String) {
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun formatDeadlineCountdown(gw: FantasyGameweekDoc): String {
    val targetMs = gw.deadlineAt?.toDate()?.time ?: return gw.deadlineLabel.ifBlank { "Deadline managed by admin" }
    val diff = targetMs - System.currentTimeMillis()
    if (diff <= 0L) return "Deadline passed"
    val days = TimeUnit.MILLISECONDS.toDays(diff)
    val hrs = TimeUnit.MILLISECONDS.toHours(diff) % 24
    val mins = TimeUnit.MILLISECONDS.toMinutes(diff) % 60
    return if (days > 0) "Closes in ${days}d ${hrs}h" else "Closes in ${hrs}h ${mins}m"
}
