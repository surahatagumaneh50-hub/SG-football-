package com.example.ui.screens.team

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityLogDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.RegistrationRequestStatus
import com.example.data.model.TeamInvitationDoc
import com.example.data.model.TeamManagementRole
import com.example.data.model.TeamMemberDoc
import com.example.data.model.TeamNewsDoc
import com.example.data.model.TeamNewsStatus
import com.example.data.model.TeamRegistrationRequestDoc
import com.example.data.model.TeamSecurityCodeDoc
import com.example.data.remote.GeneratedSecurityCodeResult
import com.example.data.remote.UserSearchResult
import com.example.ui.screens.admin.AdminCard
import com.example.ui.screens.admin.AdminStatusPill
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GeneratedCodeOnceDialog(
    result: GeneratedSecurityCodeResult,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val expStr = remember(result.expiresAtSeconds) {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(result.expiresAtSeconds * 1000L))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Copy Team Security Code Now") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "For security, SG Football stores ONLY a salted SHA-256 hash. This plaintext code will NOT be shown again.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SgWarningYellow
                )
                Surface(
                    color = Color(0xFF0A1220),
                    border = BorderStroke(1.dp, SgPrimaryBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            result.plaintextCodeOnce,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = SgPrimaryBlue
                        )
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(result.plaintextCodeOnce))
                                copied = true
                            },
                            modifier = Modifier.testTag("copy_security_code_btn")
                        ) {
                            Icon(if (copied) Icons.Default.Check else Icons.Default.ContentCopy, contentDescription = "Copy code", tint = if (copied) SgSuccessGreen else Color.White)
                        }
                    }
                }
                Text("Expires: $expStr · Ending ****${result.hintLast4}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                Text("Note: A valid code never grants manager permissions or bypasses owner approval.", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("I Saved It") }
        }
    )
}

@Composable
fun TeamManagersSection(
    team: GlobalTeamDoc,
    members: List<TeamMemberDoc>,
    canManage: Boolean,
    isOwner: Boolean,
    userSearchResults: List<UserSearchResult>,
    onSearchUsers: (String) -> Unit,
    onSendInvite: (email: String, uid: String, username: String, type: String, role: TeamManagementRole, perms: List<String>, days: Int) -> Unit,
    onUpdateMemberRole: (TeamMemberDoc, TeamManagementRole, List<String>, Boolean) -> Unit,
    onRevokeMember: (TeamMemberDoc) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var inviteEmail by remember { mutableStateOf("") }
    var selectedUid by remember { mutableStateOf("") }
    var selectedUsername by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(TeamManagementRole.SQUAD_MANAGER) }
    var expiryDays by remember { mutableIntStateOf(7) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (canManage) {
            AdminCard {
                Text("Invite Team Manager", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        onSearchUsers(it)
                    },
                    label = { Text("Search existing SG Football user (username/email)") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("team_manager_search_input")
                )
                if (userSearchResults.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 6.dp)) {
                        userSearchResults.take(4).forEach { u ->
                            Surface(
                                onClick = {
                                    inviteEmail = u.email
                                    selectedUid = u.uid
                                    selectedUsername = u.username
                                    searchQuery = u.displayName
                                },
                                color = Color(0xFF141C2B),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(u.displayName, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                        Text("${u.email} ${if (u.username.isNotBlank()) "@${u.username}" else ""}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                                    }
                                    Text("Select", style = MaterialTheme.typography.labelSmall, color = SgPrimaryBlue)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = inviteEmail,
                    onValueChange = { inviteEmail = it; selectedUid = "" },
                    label = { Text("Invitee Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("team_invite_email_input")
                )
                Spacer(Modifier.height(6.dp))
                Text("Role (8 predefined roles; Team Owner cannot be invited)", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TeamManagementRole.assignableRoles.forEach { r ->
                        FilterChip(
                            selected = selectedRole == r,
                            onClick = { selectedRole = r },
                            label = { Text(r.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Text(selectedRole.description, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (inviteEmail.contains("@")) {
                            val type = if (selectedUid.isNotBlank()) "USERNAME" else "EMAIL"
                            onSendInvite(inviteEmail, selectedUid, selectedUsername, type, selectedRole, selectedRole.defaultPermissions, expiryDays)
                            inviteEmail = ""; selectedUid = ""; selectedUsername = ""; searchQuery = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("team_send_invite_btn")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Send Invitation (${expiryDays}d expiry)")
                }
            }
        }

        AdminCard {
            Text("Assigned Managers (${members.size})", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
            Spacer(Modifier.height(6.dp))
            if (members.isEmpty()) {
                Text("Only the Team Owner (${team.ownerId.take(8)}…) currently manages this team.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
            } else {
                members.forEach { m ->
                    val roleEnum = TeamManagementRole.fromRaw(m.role)
                    Surface(
                        color = Color(0xFF141C2B),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(m.displayName.ifBlank { m.email.ifBlank { m.userId.take(8) } }, style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                                Text("${roleEnum.label} · ${m.permissions.size} permissions", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                            }
                            AdminStatusPill(m.status, if (m.status == "ACTIVE") SgSuccessGreen else SgLiveRed)
                            if ((isOwner || canManage) && m.role != TeamManagementRole.TEAM_OWNER.name && m.userId != team.ownerId) {
                                IconButton(onClick = { onRevokeMember(m) }, modifier = Modifier.testTag("revoke_member_${m.userId.take(6)}")) {
                                    Icon(Icons.Default.Delete, contentDescription = "Revoke manager access", tint = SgLiveRed)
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
fun TeamInvitationsAndCodesSection(
    invitations: List<TeamInvitationDoc>,
    securityCodes: List<TeamSecurityCodeDoc>,
    canManageCodes: Boolean,
    canManageInvites: Boolean,
    onRevokeInvite: (TeamInvitationDoc) -> Unit,
    onGenerateCode: (label: String, maxUses: Int, expiryDays: Int) -> Unit,
    onRevokeCode: (TeamSecurityCodeDoc, String) -> Unit
) {
    var codeLabel by remember { mutableStateOf("Season 2026 Registration") }
    var maxUses by remember { mutableIntStateOf(1) }
    var expiryDays by remember { mutableIntStateOf(14) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (canManageCodes) {
            AdminCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Key, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(18.dp))
                    Text("Team Registration Security Codes", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                }
                Text(
                    "Codes are cryptographically generated and stored ONLY as salted SHA-256 hashes. Never exposed publicly.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SgTextSecondary
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = codeLabel, onValueChange = { codeLabel = it }, label = { Text("Code Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 3, 10, 25).forEach { uses ->
                        FilterChip(selected = maxUses == uses, onClick = { maxUses = uses }, label = { Text(if (uses == 1) "One-time" else "$uses uses") }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 7, 14, 30).forEach { d ->
                        FilterChip(selected = expiryDays == d, onClick = { expiryDays = d }, label = { Text("${d}d") }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onGenerateCode(codeLabel, maxUses, expiryDays) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("generate_security_code_btn")
                ) { Text("Generate New Hashed Security Code") }
            }
        }

        AdminCard {
            Text("Active & Past Security Codes (${securityCodes.size})", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
            Spacer(Modifier.height(6.dp))
            if (securityCodes.isEmpty()) {
                Text("No security codes generated yet.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
            } else {
                securityCodes.forEach { c ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${c.label} (****${c.codeHintLast4})", style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                            Text("Uses: ${c.usesCount}/${c.maxUses} · Failed attempts: ${c.failedAttempts}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                        }
                        AdminStatusPill(c.status, if (c.status == "ACTIVE") SgSuccessGreen else SgLiveRed)
                        if (canManageCodes && c.status == "ACTIVE") {
                            TextButton(onClick = { onRevokeCode(c, "Manual revoke") }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Revoke", color = SgLiveRed)
                            }
                        }
                    }
                }
            }
        }

        AdminCard {
            Text("Team Invitations (${invitations.size})", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
            Spacer(Modifier.height(6.dp))
            if (invitations.isEmpty()) {
                Text("No invitations sent yet.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
            } else {
                invitations.forEach { inv ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(inv.inviteeEmail.ifBlank { "@${inv.inviteeUsername}" }, style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                            Text("${TeamManagementRole.fromRaw(inv.role).label} · ${inv.inviteType}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                        }
                        AdminStatusPill(inv.status, when (inv.status) { "ACCEPTED" -> SgSuccessGreen; "PENDING" -> SgWarningYellow; else -> SgLiveRed })
                        if (canManageInvites && inv.status == "PENDING") {
                            IconButton(onClick = { onRevokeInvite(inv) }) {
                                Icon(Icons.Default.Close, contentDescription = "Revoke invite", tint = SgLiveRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TeamRegistrationRequestsSection(
    requests: List<TeamRegistrationRequestDoc>,
    canApprove: Boolean,
    onDecide: (TeamRegistrationRequestDoc, RegistrationRequestStatus, String) -> Unit
) {
    AdminCard {
        Text("Tournament Registration Requests (${requests.size})", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
        Text("Organizers cannot register this team without explicit owner approval.", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
        Spacer(Modifier.height(8.dp))
        if (requests.isEmpty()) {
            Text("No pending registration requests.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
        } else {
            requests.forEach { req ->
                Surface(color = Color(0xFF141C2B), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(req.tournamentName.ifBlank { req.tournamentId }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain, modifier = Modifier.weight(1f))
                            AdminStatusPill(
                                req.status,
                                when (req.status) {
                                    "APPROVED" -> SgSuccessGreen
                                    "PENDING_APPROVAL", "AUTHORIZATION_REQUIRED" -> SgWarningYellow
                                    else -> SgLiveRed
                                }
                            )
                        }
                        Text("By: ${req.requestedByName} (${req.organizationName.ifBlank { "Organizer" }})", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                        if (req.codeVerified) Text("✓ Security code verified", style = MaterialTheme.typography.labelSmall, color = SgSuccessGreen)
                        if (req.message.isNotBlank()) Text("\"${req.message}\"", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                        if (canApprove && req.status in listOf("PENDING_APPROVAL", "AUTHORIZATION_REQUIRED")) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                                Button(
                                    onClick = { onDecide(req, RegistrationRequestStatus.APPROVED, "Approved by team owner") },
                                    colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001A0C)),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("approve_reg_${req.id.take(6)}")
                                ) { Text("Approve") }
                                OutlinedButton(
                                    onClick = { onDecide(req, RegistrationRequestStatus.REJECTED, "Declined by team owner") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Reject", color = SgLiveRed) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TeamNewsManagementSection(
    team: GlobalTeamDoc,
    newsList: List<TeamNewsDoc>,
    canCreate: Boolean,
    canApprove: Boolean,
    onSave: (title: String, summary: String, body: String, category: String, coverUrl: String, status: TeamNewsStatus) -> Unit,
    onSetStatus: (TeamNewsDoc, TeamNewsStatus) -> Unit,
    onDelete: (TeamNewsDoc) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("ANNOUNCEMENT") }
    var coverUrl by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (canCreate) {
            AdminCard {
                Text("Publish Team News", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                if (team.requireNewsApproval && !canApprove) {
                    Text("Owner approval is enabled — submitted posts enter Pending Approval.", style = MaterialTheme.typography.labelSmall, color = SgWarningYellow)
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Headline*") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("team_news_title_input"))
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Short Summary") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Article Body*") }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = coverUrl, onValueChange = { coverUrl = it }, label = { Text("Cover Image HTTPS URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ANNOUNCEMENT", "MATCH_PREVIEW", "TRANSFER", "INJURY", "YOUTH").forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.replace('_', ' ')) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            if (title.trim().length >= 3 && body.trim().length >= 5) {
                                onSave(title, summary, body, category, coverUrl, TeamNewsStatus.DRAFT)
                                title = ""; summary = ""; body = ""; coverUrl = ""
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Save Draft") }
                    Button(
                        onClick = {
                            if (title.trim().length >= 3 && body.trim().length >= 5) {
                                val next = if (canApprove) TeamNewsStatus.PUBLISHED else TeamNewsStatus.PENDING_APPROVAL
                                onSave(title, summary, body, category, coverUrl, next)
                                title = ""; summary = ""; body = ""; coverUrl = ""
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("team_news_publish_btn")
                    ) { Text(if (canApprove) "Publish" else "Submit") }
                }
            }
        }

        AdminCard {
            Text("Team News Feed (${newsList.size})", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
            Spacer(Modifier.height(6.dp))
            if (newsList.isEmpty()) {
                Text("No announcements yet.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
            } else {
                newsList.forEach { n ->
                    Surface(color = Color(0xFF141C2B), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain, modifier = Modifier.weight(1f))
                                AdminStatusPill(n.status, when (n.status) { "PUBLISHED" -> SgSuccessGreen; "PENDING_APPROVAL" -> SgWarningYellow; else -> SgSecondaryBlue })
                            }
                            Text("${n.category.replace('_', ' ')} · By ${n.authorName}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                            if (n.summary.isNotBlank()) Text(n.summary, style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                            if (canApprove) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (n.status != "PUBLISHED") {
                                        TextButton(onClick = { onSetStatus(n, TeamNewsStatus.PUBLISHED) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Publish", color = SgSuccessGreen) }
                                    }
                                    if (n.status != "ARCHIVED") {
                                        TextButton(onClick = { onSetStatus(n, TeamNewsStatus.ARCHIVED) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Archive") }
                                    }
                                    TextButton(onClick = { onDelete(n) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Delete", color = SgLiveRed) }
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
fun TeamActivityLogsSection(logs: List<ActivityLogDoc>) {
    AdminCard {
        Text("Immutable Activity & Security Logs (${logs.size})", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
        Text("Append-only audit trail. Entries cannot be modified or deleted.", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
        Spacer(Modifier.height(8.dp))
        if (logs.isEmpty()) {
            Text("No activity logged yet.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
        } else {
            logs.forEach { log ->
                Surface(color = Color(0xFF141C2B), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Column(Modifier.padding(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.action, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue)
                            AdminStatusPill(log.outcome, when (log.outcome) { "SUCCESS" -> SgSuccessGreen; "WARNING" -> SgWarningYellow; else -> SgLiveRed })
                        }
                        Text(log.summary, style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                        Text("Actor: ${log.actorName.ifBlank { log.actorUid.take(8) }}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                    }
                }
            }
        }
    }
}
