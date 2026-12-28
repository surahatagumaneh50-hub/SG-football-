package com.example.ui.screens.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BroadcastOnHome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MatchStatus
import com.example.data.model.TournamentDoc
import com.example.data.model.TournamentMatchDoc
import com.example.data.model.TournamentTeamDoc
import com.example.domain.TournamentEngine
import com.example.ui.components.LiveClockBadge
import com.example.ui.components.StandingsTableCard
import com.example.ui.components.rememberMatchClockSnapshot
import com.example.ui.screens.DeterministicQrGraphic
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow

fun copyLivePreviewUrl(context: Context, url: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("SG Live Preview URL", url))
    Toast.makeText(context, "Live preview link copied!", Toast.LENGTH_SHORT).show()
}

fun shareLivePreviewUrl(context: Context, tournament: TournamentDoc, url: String) {
    val text = buildString {
        append("Watch ${tournament.name} LIVE on SG Football!\n")
        if (tournament.livePreviewMessage.isNotBlank()) {
            append("${tournament.livePreviewMessage}\n")
        }
        append("Open Live Preview: $url")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "${tournament.name} — Live Preview")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share Live Watch URL"))
}

fun openLivePreviewInBrowser(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "No browser app found to open link.", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Full Super Admin Live Broadcast & Preview URL Hub.
 * Allows selecting any tournament, toggling its public live watch URL ON/OFF,
 * setting an optional HTTPS stream URL + ticker headline, copying/sharing/opening
 * the real public URL, and previewing the exact live viewer scoreboard in-app.
 */
@Composable
fun AdminLivePreviewSection(
    tournaments: List<TournamentDoc>,
    selectedTournament: TournamentDoc?,
    teams: List<TournamentTeamDoc>,
    matches: List<TournamentMatchDoc>,
    isBusy: Boolean,
    onSelectTournament: (String) -> Unit,
    onSaveLivePreview: (
        tournament: TournamentDoc,
        enabled: Boolean,
        streamUrl: String,
        message: String,
        slug: String
    ) -> Unit,
    onOpenLiveConsole: () -> Unit
) {
    val context = LocalContext.current
    var showInAppPreview by remember { mutableStateOf(false) }
    var showQr by remember { mutableStateOf(false) }

    val active = selectedTournament ?: tournaments.firstOrNull()

    if (showInAppPreview && active != null) {
        TournamentViewerPreviewDialog(
            tournament = active,
            teams = teams,
            matches = matches,
            onDismiss = { showInAppPreview = false },
            onShare = { shareLivePreviewUrl(context, active, active.buildLivePreviewUrl()) },
            onOpenBrowser = { openLivePreviewInBrowser(context, active.buildLivePreviewUrl()) }
        )
    }

    if (showQr && active != null) {
        val liveUrl = active.buildLivePreviewUrl()
        AlertDialog(
            onDismissRequest = { showQr = false },
            title = { Text("Scan to Watch Live") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    DeterministicQrGraphic(seed = liveUrl)
                    Spacer(Modifier.height(10.dp))
                    Text(active.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                    Spacer(Modifier.height(4.dp))
                    Text(liveUrl, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = SgSecondaryBlue, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            },
            confirmButton = {
                Button(onClick = { copyLivePreviewUrl(context, liveUrl); showQr = false }) { Text("Copy URL") }
            },
            dismissButton = {
                TextButton(onClick = { showQr = false }) { Text("Close") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Live Preview & Broadcast URLs",
                subtitle = "Publish a live watch URL anyone can open in a browser without signing in",
                trailing = {
                    Button(
                        onClick = onOpenLiveConsole,
                        colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed, contentColor = Color.White),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.LiveTv, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Live Console")
                    }
                }
            )
        }

        if (tournaments.isEmpty()) {
            item {
                AdminCard {
                    Text("No tournaments yet", style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                    Spacer(Modifier.height(4.dp))
                    Text("Create a tournament first to generate a shareable public live preview URL.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                }
            }
        } else {
            item {
                Text("Select Tournament", style = MaterialTheme.typography.labelLarge, color = SgSecondaryBlue)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(tournaments, key = { it.id }) { t ->
                        FilterChip(
                            selected = t.id == active?.id,
                            onClick = { onSelectTournament(t.id) },
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(Modifier.size(7.dp).clip(CircleShape).background(if (t.livePreviewEnabled) SgSuccessGreen else SgTextSecondary))
                                    Text(t.shortCode.ifBlank { t.name.take(14) }, maxLines = 1)
                                }
                            }
                        )
                    }
                }
            }

            if (active != null) {
                item {
                    TournamentLivePreviewControlCard(
                        tournament = active,
                        liveMatchCount = matches.count { it.status == MatchStatus.LIVE.name },
                        isBusy = isBusy,
                        onSave = { enabled, streamUrl, message, slug ->
                            onSaveLivePreview(active, enabled, streamUrl, message, slug)
                        },
                        onPreviewInApp = { showInAppPreview = true },
                        onShowQr = { showQr = true }
                    )
                }

                item {
                    val liveCount = matches.count { it.status == MatchStatus.LIVE.name }
                    AdminCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Broadcast Status Summary", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                            AdminStatusPill(
                                if (active.livePreviewEnabled && active.visibility == "PUBLIC") "PUBLIC LIVE" else if (active.visibility != "PUBLIC") "PRIVATE CUP" else "PAUSED",
                                if (active.livePreviewEnabled && active.visibility == "PUBLIC") SgSuccessGreen else SgWarningYellow
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("• Live matches streaming scores now: $liveCount", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                        Text("• Total scheduled / completed matches: ${matches.size}", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                        Text("• Registered teams visible to viewers: ${teams.size}", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                        Text("• External video stream: ${if (active.liveStreamUrl.isNotBlank()) "Connected ✓" else "Scoreboard-only (add HTTPS stream URL above)"}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    }
                }
            }

            item {
                Text("All Tournament Watch Links", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
            }
            items(tournaments, key = { "link_${it.id}" }) { t ->
                val url = t.buildLivePreviewUrl()
                val isLiveLink = t.visibility == "PUBLIC" && t.livePreviewEnabled
                AdminCard(borderColor = if (isLiveLink) SgSuccessGreen.copy(alpha = 0.35f) else SgBorder) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(t.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(url, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = SgSecondaryBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        AdminStatusPill(if (isLiveLink) "LIVE URL" else "OFF", if (isLiveLink) SgSuccessGreen else SgWarningYellow)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { copyLivePreviewUrl(context, url) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy URL", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { shareLivePreviewUrl(context, t, url) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share URL", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share", maxLines = 1)
                        }
                        Button(
                            onClick = { openLivePreviewInBrowser(context, url) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = "Watch", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Open", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable control card for managing a single tournament's public Live Preview URL,
 * live stream link, and ticker headline. Used in Super Admin & Tournament Admin.
 */
@Composable
fun TournamentLivePreviewControlCard(
    tournament: TournamentDoc,
    liveMatchCount: Int,
    isBusy: Boolean,
    onSave: (enabled: Boolean, streamUrl: String, message: String, slug: String) -> Unit,
    onPreviewInApp: () -> Unit,
    onShowQr: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var enabled by remember(tournament.id, tournament.livePreviewEnabled) { mutableStateOf(tournament.livePreviewEnabled) }
    var streamUrl by remember(tournament.id, tournament.liveStreamUrl) { mutableStateOf(tournament.liveStreamUrl) }
    var message by remember(tournament.id, tournament.livePreviewMessage) { mutableStateOf(tournament.livePreviewMessage) }
    var slug by remember(tournament.id, tournament.shareSlug) { mutableStateOf(tournament.shareSlug) }
    var streamError by remember { mutableStateOf<String?>(null) }

    val previewUrl = remember(tournament.id, slug) {
        tournament.copy(shareSlug = slug.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "-").trim('-')).buildLivePreviewUrl()
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SgCard,
        border = BorderStroke(1.dp, if (enabled) SgPrimaryBlue.copy(alpha = 0.6f) else SgBorder)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(SgPrimaryBlue.copy(alpha = 0.25f), SgLiveRed.copy(alpha = 0.2f)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.BroadcastOnHome, contentDescription = null, tint = if (enabled) SgPrimaryBlue else SgTextSecondary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(tournament.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SgTextMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (enabled) "Public viewers can watch live ($liveMatchCount live)" else "Public watch link paused",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (enabled) SgSuccessGreen else SgWarningYellow
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    modifier = Modifier.testTag("live_preview_toggle")
                )
            }

            if (tournament.visibility != "PUBLIC") {
                Surface(shape = RoundedCornerShape(10.dp), color = SgWarningYellow.copy(alpha = 0.14f), border = BorderStroke(1.dp, SgWarningYellow.copy(alpha = 0.4f))) {
                    Text(
                        "Heads up: This tournament visibility is set to ${tournament.visibility}. Set visibility to PUBLIC so signed-out viewers can watch the link.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SgWarningYellow,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Shareable Live Preview URL bar
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF0A1424),
                border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Link, contentDescription = null, tint = SgSecondaryBlue, modifier = Modifier.size(16.dp))
                        Text("PUBLIC LIVE WATCH URL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue)
                    }
                    Text(
                        previewUrl,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { copyLivePreviewUrl(context, previewUrl) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("copy_live_preview_url"),
                            colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423))
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy Link", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { shareLivePreviewUrl(context, tournament, previewUrl) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("share_live_preview_url")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onPreviewInApp,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("preview_in_app_button")
                        ) {
                            Icon(if (enabled) Icons.Default.Visibility else Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Preview", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { openLivePreviewInBrowser(context, previewUrl) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Open Web", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                        if (onShowQr != null) {
                            OutlinedButton(
                                onClick = onShowQr,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Default.QrCode2, contentDescription = "QR Code", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = streamUrl,
                onValueChange = {
                    streamUrl = it
                    streamError = if (it.isNotBlank() && !it.trim().startsWith("https://")) "Stream URL must start with https://" else null
                },
                label = { Text("Live Video Stream URL (Optional HTTPS)") },
                placeholder = { Text("https://youtube.com/live/… or HLS link") },
                isError = streamError != null,
                supportingText = streamError?.let { err -> { Text(err) } },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = message,
                onValueChange = { message = it.take(300) },
                label = { Text("Live Broadcast Headline / Ticker Message") },
                placeholder = { Text("e.g. Finals Day Live — Gates open at 16:00") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Public, contentDescription = null) },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = slug,
                onValueChange = { slug = it.take(40) },
                label = { Text("Custom Short Link Tag (Optional)") },
                placeholder = { Text("e.g. summer-cup-2026") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val trimmed = streamUrl.trim()
                    if (trimmed.isNotEmpty() && !trimmed.startsWith("https://")) {
                        streamError = "Stream URL must start with https://"
                        return@Button
                    }
                    onSave(enabled, trimmed, message.trim(), slug.trim())
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001A0C)),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_live_preview_settings")
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isBusy) "Saving…" else "Save Broadcast Settings")
            }
        }
    }
}

/**
 * In-app viewer preview showing admins the exact public broadcast layout
 * viewers see when they open the Live Preview URL.
 */
@Composable
fun TournamentViewerPreviewDialog(
    tournament: TournamentDoc,
    teams: List<TournamentTeamDoc>,
    matches: List<TournamentMatchDoc>,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onOpenBrowser: () -> Unit
) {
    val liveMatches = remember(matches) { matches.filter { it.status == MatchStatus.LIVE.name } }
    val standings = remember(teams, matches, tournament) {
        TournamentEngine.calculateStandings(
            teams = teams,
            matches = matches,
            winPoints = tournament.winPoints.toInt(),
            drawPoints = tournament.drawPoints.toInt(),
            lossPoints = tournament.lossPoints.toInt()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(if (liveMatches.isNotEmpty()) SgLiveRed else SgSuccessGreen))
                Text("Public Viewer Preview", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(360.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0A1D3B),
                        border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(tournament.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = Color.White, modifier = Modifier.weight(1f))
                                AdminStatusPill(if (liveMatches.isNotEmpty()) "${liveMatches.size} LIVE" else "READY", if (liveMatches.isNotEmpty()) SgLiveRed else SgSuccessGreen)
                            }
                            if (tournament.livePreviewMessage.isNotBlank()) {
                                Text(tournament.livePreviewMessage, style = MaterialTheme.typography.labelSmall, color = SgWarningYellow)
                            }
                            if (tournament.liveStreamUrl.isNotBlank()) {
                                Text("▶ Video stream ready: ${tournament.liveStreamUrl.take(48)}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                if (liveMatches.isNotEmpty()) {
                    item {
                        Text("Live Now", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgLiveRed)
                    }
                    items(liveMatches, key = { "pv_live_${it.id}" }) { m ->
                        val snap = rememberMatchClockSnapshot(m)
                        Surface(shape = RoundedCornerShape(10.dp), color = SgCard, border = BorderStroke(1.dp, SgLiveRed.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text("${m.homeTeamName} vs ${m.awayTeamName}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                    LiveClockBadge(snapshot = snap, compact = true)
                                }
                                Text("${m.homeScore} - ${m.awayScore}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = SgLiveRed)
                            }
                        }
                    }
                } else {
                    item {
                        val upcoming = matches.firstOrNull { it.status == MatchStatus.SCHEDULED.name }
                        Surface(shape = RoundedCornerShape(10.dp), color = SgCard, border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp)) {
                                Text(
                                    if (upcoming != null) "Next Match: ${upcoming.homeTeamName} vs ${upcoming.awayTeamName}" else "No live matches right now",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = SgTextMain
                                )
                                Text(
                                    if (upcoming != null) "${upcoming.kickoffDate} ${upcoming.kickoffTime} · ${upcoming.venue.ifBlank { "Venue TBD" }}" else "Scores update here automatically the instant an operator starts a match.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SgTextSecondary
                                )
                            }
                        }
                    }
                }

                if (standings.isNotEmpty()) {
                    item {
                        Text("Live Standings", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue)
                        Spacer(Modifier.height(4.dp))
                        StandingsTableCard(rows = standings.take(6))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onShare) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Share URL")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onOpenBrowser) { Text("Open Web") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}
