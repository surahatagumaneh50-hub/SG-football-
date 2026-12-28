package com.example.ui.screens.team

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityLogDoc
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.MatchDetailItem
import com.example.data.model.MatchStatus
import com.example.data.model.OrganizationDoc
import com.example.data.model.ProfileMediaDoc
import com.example.data.model.RegistrationRequestStatus
import com.example.data.model.TeamInvitationDoc
import com.example.data.model.TeamManagementRole
import com.example.data.model.TeamMemberDoc
import com.example.data.model.TeamNewsDoc
import com.example.data.model.TeamNewsStatus
import com.example.data.model.TeamPermissions
import com.example.data.model.TeamRegistrationPolicy
import com.example.data.model.TeamRegistrationRequestDoc
import com.example.data.model.TeamSecurityCodeDoc
import com.example.data.model.TournamentDoc
import com.example.data.remote.GeneratedSecurityCodeResult
import com.example.data.remote.UserSearchResult
import com.example.ui.screens.admin.AdminCard
import com.example.ui.screens.admin.AdminStatusPill
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgBgMain
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow

private val TEAM_DASHBOARD_SECTIONS = listOf(
    "Overview", "Team Info", "Squad", "Lineups", "Matches",
    "Tournaments", "Team News", "Media", "Managers",
    "Invitations", "Statistics", "Settings", "Activity Logs"
)

@Composable
fun TeamManagementDashboardScreen(
    team: GlobalTeamDoc,
    manageableTeams: List<GlobalTeamDoc>,
    myOrganizations: List<OrganizationDoc>,
    currentUserId: String?,
    effectivePermissions: Set<String>,
    members: List<TeamMemberDoc>,
    invitations: List<TeamInvitationDoc>,
    securityCodes: List<TeamSecurityCodeDoc>,
    registrationRequests: List<TeamRegistrationRequestDoc>,
    teamNews: List<TeamNewsDoc>,
    teamPlayers: List<GlobalPlayerDoc>,
    teamMatches: List<MatchDetailItem>,
    teamTournaments: List<TournamentDoc>,
    mediaItems: List<ProfileMediaDoc>,
    activityLogs: List<ActivityLogDoc>,
    userSearchResults: List<UserSearchResult>,
    lastGeneratedCode: GeneratedSecurityCodeResult?,
    onBack: () -> Unit,
    onSwitchTeam: (GlobalTeamDoc) -> Unit,
    onEditTeamInfo: () -> Unit,
    onOpenTeamPublicPage: () -> Unit,
    onOpenPlayer: (String) -> Unit,
    onOpenMatch: (String) -> Unit,
    onOpenTournament: (String) -> Unit,
    onSearchUsers: (String) -> Unit,
    onSendInvite: (email: String, uid: String, username: String, type: String, role: TeamManagementRole, perms: List<String>, days: Int) -> Unit,
    onRevokeInvite: (TeamInvitationDoc) -> Unit,
    onUpdateMemberRole: (TeamMemberDoc, TeamManagementRole, List<String>, Boolean) -> Unit,
    onRevokeMember: (TeamMemberDoc) -> Unit,
    onGenerateCode: (label: String, maxUses: Int, expiryDays: Int) -> Unit,
    onRevokeCode: (TeamSecurityCodeDoc, String) -> Unit,
    onDismissGeneratedCode: () -> Unit,
    onDecideRegistration: (TeamRegistrationRequestDoc, RegistrationRequestStatus, String) -> Unit,
    onSaveNews: (title: String, summary: String, body: String, category: String, coverUrl: String, status: TeamNewsStatus) -> Unit,
    onSetNewsStatus: (TeamNewsDoc, TeamNewsStatus) -> Unit,
    onDeleteNews: (TeamNewsDoc) -> Unit,
    onSaveGovernanceSettings: (policy: String, requireNewsApproval: Boolean, orgId: String) -> Unit,
    onTransferOwnership: (newOwnerUid: String, name: String, email: String, reason: String) -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember { mutableIntStateOf(0) }
    val isOwner = currentUserId != null && team.ownerId == currentUserId
    val canApproveReg = isOwner || TeamPermissions.APPROVE_REGISTRATIONS in effectivePermissions
    val canManageManagers = isOwner || TeamPermissions.MANAGE_MANAGERS in effectivePermissions
    val canManageCodes = isOwner || TeamPermissions.MANAGE_SECURITY_CODES in effectivePermissions
    val canEditInfo = isOwner || TeamPermissions.EDIT_TEAM_INFO in effectivePermissions
    val canCreateNews = isOwner || TeamPermissions.CREATE_NEWS in effectivePermissions || TeamPermissions.PUBLISH_NEWS_DIRECT in effectivePermissions
    val canApproveNews = isOwner || TeamPermissions.APPROVE_NEWS in effectivePermissions
    val pendingRegCount = remember(registrationRequests) {
        registrationRequests.count { it.status == "PENDING_APPROVAL" || it.status == "AUTHORIZATION_REQUIRED" }
    }

    if (lastGeneratedCode != null) {
        GeneratedCodeOnceDialog(result = lastGeneratedCode, onDismiss = onDismissGeneratedCode)
    }

    Column(Modifier.fillMaxSize().background(SgBgMain)) {
        // Top Header + Multi-Team Switcher
        Surface(color = SgBgSecondary, border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(bottom = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("team_mgmt_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = SgTextMain)
                    }
                    Box(
                        modifier = Modifier.size(38.dp).clip(CircleShape)
                            .background(Brush.linearGradient(listOf(SgPrimaryBlue, SgAccentBlue))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(team.shortName.ifBlank { team.name.take(2) }.take(3).uppercase(), color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(team.name.ifBlank { "Team Management" }, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SgTextMain, maxLines = 1)
                            if (team.verified) {
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Default.Verified, contentDescription = "Verified", tint = SgPrimaryBlue, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            "/team-management/${team.id.take(8)} · ${if (isOwner) "Team Owner" else "Manager"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SgSecondaryBlue
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenTeamPublicPage,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("team_mgmt_public_page_btn")
                    ) { Text("Public") }
                }

                if (manageableTeams.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        manageableTeams.forEach { t ->
                            FilterChip(
                                selected = t.id == team.id,
                                onClick = { onSwitchTeam(t) },
                                label = { Text(t.name) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423)),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = SgBgSecondary,
            contentColor = SgPrimaryBlue,
            edgePadding = 8.dp
        ) {
            TEAM_DASHBOARD_SECTIONS.forEachIndexed { idx, title ->
                val label = if (title == "Tournaments" && pendingRegCount > 0) "$title ($pendingRegCount)" else title
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, maxLines = 1) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("team_mgmt_tab_$idx")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> { // Overview
                    item {
                        TeamHeroSummaryCard(
                            team = team,
                            playersCount = teamPlayers.size,
                            managersCount = members.size.coerceAtLeast(1),
                            tournamentsCount = teamTournaments.size,
                            pendingRegCount = pendingRegCount,
                            newsCount = teamNews.size,
                            onEdit = if (canEditInfo) onEditTeamInfo else null
                        )
                    }
                    if (pendingRegCount > 0 && canApproveReg) {
                        item {
                            AdminCard {
                                Text("Pending Tournament Requests ($pendingRegCount)", style = MaterialTheme.typography.titleMedium, color = SgWarningYellow)
                                Spacer(Modifier.height(4.dp))
                                Text("Tournament organizers requested permission to register ${team.name}. Explicit owner approval is required.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                                Spacer(Modifier.height(8.dp))
                                Button(onClick = { selectedTab = 5 }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("Review Requests")
                                }
                            }
                        }
                    }
                    item {
                        AdminCard {
                            Text("Quick Governance Controls", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { selectedTab = 8 }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Managers") }
                                OutlinedButton(onClick = { selectedTab = 9 }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Security Codes") }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { selectedTab = 6 }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Team News") }
                                OutlinedButton(onClick = { selectedTab = 12 }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Activity Logs") }
                            }
                        }
                    }
                    item {
                        AdminCard {
                            Text("Recent Activity", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                            Spacer(Modifier.height(6.dp))
                            if (activityLogs.isEmpty()) {
                                Text("No logged actions yet.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                            } else {
                                activityLogs.take(5).forEach { log ->
                                    Text("• ${log.summary}", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                                    Text("  ${log.actorName} · ${log.action} (${log.outcome})", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                }
                            }
                        }
                    }
                }
                1 -> { // Team Info
                    item {
                        AdminCard {
                            Text("Team Information", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                            Spacer(Modifier.height(6.dp))
                            InfoRow("Name", team.name)
                            InfoRow("Short Name", team.shortName)
                            InfoRow("Nickname", team.nickname.ifBlank { "—" })
                            InfoRow("Country / City", "${team.country} ${team.city}".trim().ifBlank { "—" })
                            InfoRow("Stadium", team.stadium.ifBlank { "—" })
                            InfoRow("Founded", if (team.foundedYear > 0) "${team.foundedYear}" else "—")
                            InfoRow("Category", team.category)
                            InfoRow("Status", team.status)
                            InfoRow("Website", team.website.ifBlank { "—" })
                            InfoRow("Contact Email", team.email.ifBlank { "—" })
                            InfoRow("Policy", TeamRegistrationPolicy.fromRaw(team.registrationPolicy).label)
                            if (canEditInfo) {
                                Spacer(Modifier.height(10.dp))
                                Button(onClick = onEditTeamInfo, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("team_mgmt_edit_info_btn")) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Edit Team Profile")
                                }
                            }
                        }
                    }
                }
                2 -> { // Squad
                    item { Text("Active Squad (${teamPlayers.size})", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue) }
                    if (teamPlayers.isEmpty()) {
                        item { AdminCard { Text("No players registered for ${team.name} yet. Open the Public Team Page to register players.", color = SgTextSecondary) } }
                    } else {
                        items(teamPlayers, key = { it.id }) { p ->
                            AdminCard {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("#${p.shirtNumber} ${p.fullName}", style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                                        Text("${p.effectivePrimaryPosition()} · ${p.nationality} · ${p.status}", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                                    }
                                    TextButton(onClick = { onOpenPlayer(p.id) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Profile") }
                                }
                            }
                        }
                    }
                }
                3 -> { // Lineups
                    item {
                        AdminCard {
                            Text("Starting XI & Formation Builder", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Lineups for ${team.name} link directly to official match lineups using your global squad (${teamPlayers.size} players). Open any upcoming match below to confirm starting XI, substitutes, captain, and formation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SgTextSecondary
                            )
                        }
                    }
                    items(teamMatches.take(8), key = { it.id }) { m ->
                        AdminCard {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${m.homeTeam.name} vs ${m.awayTeam.name}", style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                                    Text("${m.competitionName} · ${m.status.name}", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                                }
                                TextButton(onClick = { onOpenMatch(m.id) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Open") }
                            }
                        }
                    }
                }
                4 -> { // Matches
                    item { Text("Matches (${teamMatches.size})", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue) }
                    if (teamMatches.isEmpty()) {
                        item { AdminCard { Text("No matches scheduled yet.", color = SgTextSecondary) } }
                    } else {
                        items(teamMatches, key = { it.id }) { m ->
                            AdminCard {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${m.homeTeam.name} ${m.homeScore}–${m.awayScore} ${m.awayTeam.name}", style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                                        Text("${m.stadium} · ${m.status.name}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                                    }
                                    TextButton(onClick = { onOpenMatch(m.id) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("View") }
                                }
                            }
                        }
                    }
                }
                5 -> { // Tournaments + Registration Approvals
                    item {
                        TeamRegistrationRequestsSection(
                            requests = registrationRequests,
                            canApprove = canApproveReg,
                            onDecide = onDecideRegistration
                        )
                    }
                    item { Text("Participating Tournaments (${teamTournaments.size})", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue) }
                    if (teamTournaments.isEmpty()) {
                        item { AdminCard { Text("Not registered in any active tournaments yet.", color = SgTextSecondary) } }
                    } else {
                        items(teamTournaments, key = { it.id }) { t ->
                            AdminCard {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(t.name, style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                                        Text("${t.season} · ${t.status}", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                                    }
                                    TextButton(onClick = { onOpenTournament(t.id) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("View") }
                                }
                            }
                        }
                    }
                }
                6 -> { // Team News
                    item {
                        TeamNewsManagementSection(
                            team = team,
                            newsList = teamNews,
                            canCreate = canCreateNews,
                            canApprove = canApproveNews,
                            onSave = onSaveNews,
                            onSetStatus = onSetNewsStatus,
                            onDelete = onDeleteNews
                        )
                    }
                }
                7 -> { // Media
                    item { Text("Team Media (${mediaItems.size})", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue) }
                    if (mediaItems.isEmpty()) {
                        item { AdminCard { Text("No media uploaded yet. Use the Public Team Page to upload photos and videos.", color = SgTextSecondary) } }
                    } else {
                        items(mediaItems, key = { it.id }) { mi ->
                            AdminCard {
                                Text(mi.title.ifBlank { mi.category }, style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                                Text("${mi.mediaType} · ${mi.description}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                            }
                        }
                    }
                }
                8 -> { // Managers
                    item {
                        TeamManagersSection(
                            team = team,
                            members = members,
                            canManage = canManageManagers,
                            isOwner = isOwner,
                            userSearchResults = userSearchResults,
                            onSearchUsers = onSearchUsers,
                            onSendInvite = onSendInvite,
                            onUpdateMemberRole = onUpdateMemberRole,
                            onRevokeMember = onRevokeMember
                        )
                    }
                }
                9 -> { // Invitations & Hashed Security Codes
                    item {
                        TeamInvitationsAndCodesSection(
                            invitations = invitations,
                            securityCodes = securityCodes,
                            canManageCodes = canManageCodes,
                            canManageInvites = canManageManagers,
                            onRevokeInvite = onRevokeInvite,
                            onGenerateCode = onGenerateCode,
                            onRevokeCode = onRevokeCode
                        )
                    }
                }
                10 -> { // Statistics
                    item {
                        AdminCard {
                            Text("Team Performance Summary", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                            Spacer(Modifier.height(6.dp))
                            val completed = teamMatches.filter { it.status == MatchStatus.FINISHED }
                            val goalsFor = teamPlayers.sumOf { it.careerGoals }
                            InfoRow("Squad Size", "${teamPlayers.size} players")
                            InfoRow("Matches Recorded", "${teamMatches.size} (${completed.size} finished)")
                            InfoRow("Combined Career Goals", "$goalsFor")
                            InfoRow("Followers", "${team.followerCount}")
                            InfoRow("Active Tournaments", "${teamTournaments.size}")
                        }
                    }
                }
                11 -> { // Settings & Ownership Transfer
                    item {
                        TeamGovernanceSettingsSection(
                            team = team,
                            myOrganizations = myOrganizations,
                            isOwner = isOwner,
                            members = members,
                            onSave = onSaveGovernanceSettings,
                            onTransferOwnership = onTransferOwnership
                        )
                    }
                }
                12 -> { // Activity Logs
                    item { TeamActivityLogsSection(logs = activityLogs) }
                }
            }
        }
    }
}

@Composable
private fun TeamHeroSummaryCard(
    team: GlobalTeamDoc,
    playersCount: Int,
    managersCount: Int,
    tournamentsCount: Int,
    pendingRegCount: Int,
    newsCount: Int,
    onEdit: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(Brush.horizontalGradient(listOf(Color(0xFF0E1D34), SgAccentBlue.copy(alpha = 0.45f))))
                .padding(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(team.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                    Text("${team.country} · ${team.category} · ${if (team.verified) "Verified" else "Unverified"}", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                }
                if (onEdit != null) {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("team_hero_edit_btn")) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Team", tint = Color.White)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat("Players", "$playersCount", Modifier.weight(1f))
                MiniStat("Managers", "$managersCount", Modifier.weight(1f))
                MiniStat("Tourns", "$tournamentsCount", Modifier.weight(1f))
                MiniStat("Requests", "$pendingRegCount", Modifier.weight(1f))
                MiniStat("News", "$newsCount", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = Color.Black.copy(alpha = 0.35f), shape = RoundedCornerShape(10.dp), modifier = modifier) {
        Column(Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = SgPrimaryBlue)
            Text(label, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = SgTextMain)
    }
}

@Composable
private fun TeamGovernanceSettingsSection(
    team: GlobalTeamDoc,
    myOrganizations: List<OrganizationDoc>,
    isOwner: Boolean,
    members: List<TeamMemberDoc>,
    onSave: (policy: String, requireNewsApproval: Boolean, orgId: String) -> Unit,
    onTransferOwnership: (newOwnerUid: String, name: String, email: String, reason: String) -> Unit
) {
    var policy by remember(team.id) { mutableStateOf(team.registrationPolicy.ifBlank { "APPROVAL_REQUIRED" }) }
    var requireNewsApproval by remember(team.id) { mutableStateOf(team.requireNewsApproval) }
    var selectedOrgId by remember(team.id) { mutableStateOf(team.organizationId) }
    var transferTarget by remember { mutableStateOf<TeamMemberDoc?>(null) }
    var transferReason by remember { mutableStateOf("") }

    if (transferTarget != null) {
        val target = transferTarget!!
        AlertDialog(
            onDismissRequest = { transferTarget = null },
            title = { Text("Transfer Team Ownership?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Transfer permanent ownership of ${team.name} to ${target.displayName}? You will become a Team Admin.")
                    OutlinedTextField(value = transferReason, onValueChange = { transferReason = it }, label = { Text("Audit Reason") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed),
                    onClick = {
                        onTransferOwnership(target.userId, target.displayName, target.email, transferReason.ifBlank { "Owner initiated transfer" })
                        transferTarget = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Confirm Transfer") }
            },
            dismissButton = { TextButton(onClick = { transferTarget = null }) { Text("Cancel") } }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AdminCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Security, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(18.dp))
                Text("Tournament Registration Policy", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
            }
            Spacer(Modifier.height(6.dp))
            TeamRegistrationPolicy.entries.forEach { p ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = policy == p.name,
                        onClick = { if (isOwner) policy = p.name },
                        label = { Text(p.label) },
                        enabled = isOwner,
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                Text(p.description, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary, modifier = Modifier.padding(bottom = 6.dp))
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Require Owner Approval for Team News", style = MaterialTheme.typography.bodyMedium, color = SgTextMain)
                    Text("Editors submit drafts for owner review before publishing.", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                }
                Switch(checked = requireNewsApproval, onCheckedChange = { if (isOwner) requireNewsApproval = it }, enabled = isOwner)
            }
            if (myOrganizations.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Linked Parent Organization", style = MaterialTheme.typography.labelMedium, color = SgTextSecondary)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = selectedOrgId.isBlank(), onClick = { if (isOwner) selectedOrgId = "" }, label = { Text("Independent") }, modifier = Modifier.heightIn(min = 48.dp))
                    myOrganizations.forEach { org ->
                        FilterChip(selected = selectedOrgId == org.id, onClick = { if (isOwner) selectedOrgId = org.id }, label = { Text(org.name) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
            }
            if (isOwner) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onSave(policy, requireNewsApproval, selectedOrgId) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("team_save_settings_btn")
                ) { Text("Save Governance Settings") }
            }
        }

        if (isOwner && members.any { it.userId != team.ownerId }) {
            AdminCard {
                Text("Transfer Ownership", style = MaterialTheme.typography.titleMedium, color = SgWarningYellow)
                Spacer(Modifier.height(6.dp))
                members.filter { it.userId != team.ownerId }.forEach { m ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(m.displayName.ifBlank { m.email }, style = MaterialTheme.typography.bodyMedium, color = SgTextMain)
                            Text(TeamManagementRole.fromRaw(m.role).label, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                        }
                        OutlinedButton(onClick = { transferTarget = m }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Transfer")
                        }
                    }
                }
            }
        }
    }
}
