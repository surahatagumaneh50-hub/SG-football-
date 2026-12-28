package com.example.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityLogDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.RegistrationRequestStatus
import com.example.data.model.TeamOwnershipDoc
import com.example.data.model.TeamRegistrationRequestDoc
import com.example.data.model.TeamSecurityCodeDoc
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow

@Composable
fun AdminTeamOwnershipSection(
    globalTeams: List<GlobalTeamDoc>,
    ownerships: List<TeamOwnershipDoc>,
    searchQuery: String,
    onSetDisputeStatus: (teamId: String, teamName: String, status: String, notes: String) -> Unit,
    onOpenTeam: (teamId: String, teamName: String) -> Unit
) {
    val q = searchQuery.trim().lowercase()
    val filtered = ownerships.filter {
        q.isBlank() || it.teamName.lowercase().contains(q) || it.ownerName.lowercase().contains(q) || it.ownerEmail.lowercase().contains(q)
    }

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AdminSectionHeader(
                title = "Team Ownership & Disputes",
                subtitle = "${globalTeams.size} global teams · ${ownerships.size} tracked ownership records"
            )
        }
        if (filtered.isEmpty()) {
            item {
                AdminCard {
                    Text("No explicit ownership disputes or transfer records yet. Showing ${globalTeams.size} global teams from central registry.", color = SgTextSecondary)
                }
            }
            items(globalTeams.take(25), key = { it.id }) { t ->
                AdminCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(t.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                            Text("Owner: ${t.ownerId.take(10)}… · ${t.managerUids.size} managers · ${t.registrationPolicy}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                        }
                        TextButton(onClick = { onOpenTeam(t.id, t.name) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Open") }
                    }
                }
            }
        } else {
            items(filtered, key = { it.teamId }) { o ->
                AdminCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(o.teamName.ifBlank { o.teamId }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                            Text("Owner: ${o.ownerName.ifBlank { o.ownerUid.take(10) }} · ${o.ownerEmail}", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                            if (o.disputeNotes.isNotBlank()) Text(o.disputeNotes, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                        }
                        AdminStatusPill(
                            o.disputeStatus,
                            when (o.disputeStatus) { "RESOLVED", "NONE" -> SgSuccessGreen; else -> SgWarningYellow }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (o.disputeStatus == "UNDER_REVIEW") {
                            Button(onClick = { onSetDisputeStatus(o.teamId, o.teamName, "RESOLVED", "Resolved by Super Admin") }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Mark Resolved") }
                        } else {
                            OutlinedButton(onClick = { onSetDisputeStatus(o.teamId, o.teamName, "UNDER_REVIEW", "Flagged for ownership review") }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Flag Dispute") }
                        }
                        TextButton(onClick = { onOpenTeam(o.teamId, o.teamName) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Open Team") }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminRegistrationRequestsSection(
    requests: List<TeamRegistrationRequestDoc>,
    searchQuery: String,
    onDecide: (TeamRegistrationRequestDoc, RegistrationRequestStatus, String) -> Unit
) {
    val q = searchQuery.trim().lowercase()
    val filtered = requests.filter {
        q.isBlank() || it.teamName.lowercase().contains(q) || it.tournamentName.lowercase().contains(q) || it.requestedByName.lowercase().contains(q)
    }

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AdminSectionHeader(
                title = "Tournament Registration Requests",
                subtitle = "${requests.count { it.status == "PENDING_APPROVAL" || it.status == "AUTHORIZATION_REQUIRED" }} awaiting review · ${requests.size} total"
            )
        }
        if (filtered.isEmpty()) {
            item { AdminCard { Text("No registration requests found.", color = SgTextSecondary) } }
        } else {
            items(filtered, key = { it.id }) { req ->
                AdminCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${req.teamName} → ${req.tournamentName}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                            Text("Requested by ${req.requestedByName} (${req.organizationName.ifBlank { "Org" }})", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                            if (req.codeVerified) Text("✓ Security code verified", style = MaterialTheme.typography.labelSmall, color = SgSuccessGreen)
                        }
                        AdminStatusPill(
                            req.status,
                            when (req.status) { "APPROVED" -> SgSuccessGreen; "PENDING_APPROVAL", "AUTHORIZATION_REQUIRED" -> SgWarningYellow; else -> SgLiveRed }
                        )
                    }
                    if (req.status in listOf("PENDING_APPROVAL", "AUTHORIZATION_REQUIRED")) {
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onDecide(req, RegistrationRequestStatus.APPROVED, "Approved by Super Admin") },
                                colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001A0C)),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Approve") }
                            OutlinedButton(
                                onClick = { onDecide(req, RegistrationRequestStatus.REJECTED, "Rejected by Super Admin") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Reject", color = SgLiveRed) }
                        }
                    } else if (req.status == "APPROVED") {
                        TextButton(onClick = { onDecide(req, RegistrationRequestStatus.SUSPENDED, "Suspended by Super Admin") }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Suspend Registration", color = SgLiveRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSecurityCodesSection(
    codes: List<TeamSecurityCodeDoc>,
    recentLogs: List<ActivityLogDoc>,
    searchQuery: String,
    onRevoke: (TeamSecurityCodeDoc, String) -> Unit
) {
    val q = searchQuery.trim().lowercase()
    val filtered = codes.filter {
        q.isBlank() || it.teamName.lowercase().contains(q) || it.label.lowercase().contains(q) || it.codeHintLast4.lowercase().contains(q)
    }

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AdminSectionHeader(
                title = "Hashed Team Security Codes",
                subtitle = "Plaintext codes are never stored. Super Admin can revoke compromised codes immediately."
            )
        }
        if (filtered.isEmpty()) {
            item { AdminCard { Text("No team security codes generated yet.", color = SgTextSecondary) } }
        } else {
            items(filtered, key = { it.id }) { c ->
                AdminCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${c.teamName} · ****${c.codeHintLast4}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                            Text("${c.label} · Uses ${c.usesCount}/${c.maxUses} · Failed ${c.failedAttempts}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                            if (c.revokedReason.isNotBlank()) Text("Revoked: ${c.revokedReason}", style = MaterialTheme.typography.labelSmall, color = SgLiveRed)
                        }
                        AdminStatusPill(c.status, if (c.status == "ACTIVE") SgSuccessGreen else SgLiveRed)
                        if (c.status == "ACTIVE") {
                            TextButton(onClick = { onRevoke(c, "Revoked by Super Admin (security action)") }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Revoke", color = SgLiveRed)
                            }
                        }
                    }
                }
            }
        }
        if (recentLogs.isNotEmpty()) {
            item {
                Text("Recent Governance & Code Logs (${recentLogs.size})", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
            }
            items(recentLogs.take(25), key = { it.id }) { log ->
                AdminCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.action, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue)
                        AdminStatusPill(log.outcome, when (log.outcome) { "SUCCESS" -> SgSuccessGreen; "WARNING" -> SgWarningYellow; else -> SgLiveRed })
                    }
                    Text(log.summary, style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                    Text("${log.actorName} · Scope: ${log.scopeType}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                }
            }
        }
    }
}
