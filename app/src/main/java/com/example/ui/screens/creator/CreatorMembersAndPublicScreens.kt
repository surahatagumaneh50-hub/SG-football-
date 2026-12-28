package com.example.ui.screens.creator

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.OrganizationCustomRoleDoc
import com.example.data.model.OrganizationDoc
import com.example.data.model.OrganizationInvitationDoc
import com.example.data.model.OrganizationMemberDoc
import com.example.data.model.OrganizationMemberRole
import com.example.data.model.OrganizationType
import com.example.data.model.TournamentDoc
import com.example.data.model.TournamentFormat
import com.example.data.model.TournamentPermission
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

@Composable
fun OrganizationMembersScreen(
    org: OrganizationDoc,
    currentUserId: String?,
    orgTournaments: List<TournamentDoc>,
    members: List<OrganizationMemberDoc>,
    invitations: List<OrganizationInvitationDoc>,
    customRoles: List<OrganizationCustomRoleDoc>,
    onBack: () -> Unit,
    onInvite: (email: String, role: String, permissions: List<String>, tournamentIds: List<String>) -> Unit,
    onCreateCustomRole: (name: String, desc: String, permissions: List<String>) -> Unit,
    onRemoveMember: (OrganizationMemberDoc) -> Unit,
    onTransferOwnership: (newOwnerUid: String) -> Unit,
    onSaveScopedCustomRole: ((name: String, desc: String, iconName: String, colorHex: String, scopeType: String, scopedTeamIds: List<String>, scopedTournamentIds: List<String>, scopedDept: String, permissions: List<String>) -> Unit)? = null,
    onDeleteCustomRole: ((OrganizationCustomRoleDoc) -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    val isOwner = currentUserId != null && org.ownerId == currentUserId
    var inviteEmail by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(OrganizationMemberRole.TOURNAMENT_MANAGER.name) }
    val selectedTourns = remember { mutableStateListOf<String>() }
    var roleName by remember { mutableStateOf("") }
    var roleDesc by remember { mutableStateOf("") }
    var roleScope by remember { mutableStateOf("ENTIRE_ORG") }
    var roleColor by remember { mutableStateOf("#00A8FF") }
    var roleDept by remember { mutableStateOf("") }
    val roleScopedTourns = remember { mutableStateListOf<String>() }
    val rolePerms = remember { mutableStateListOf("MANAGE_TEAMS", "MANAGE_PLAYERS") }
    var confirmTransferTo by remember { mutableStateOf<OrganizationMemberDoc?>(null) }

    if (confirmTransferTo != null) {
        val target = confirmTransferTo!!
        AlertDialog(
            onDismissRequest = { confirmTransferTo = null },
            title = { Text("Transfer Ownership?") },
            text = { Text("Transfer ownership of ${org.name} to ${target.displayName} (${target.email})? You will become an Organization Administrator.") },
            confirmButton = {
                Button(colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed), onClick = {
                    onTransferOwnership(target.userId)
                    confirmTransferTo = null
                }) { Text("Confirm Transfer") }
            },
            dismissButton = { TextButton(onClick = { confirmTransferTo = null }) { Text("Cancel") } }
        )
    }

    Column(Modifier.fillMaxSize().background(SgBgMain)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = SgTextMain)
            }
            Column {
                Text("Organization Team", style = MaterialTheme.typography.titleLarge, color = SgTextMain)
                Text("${org.name} · ${members.size} member(s)", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AdminCard {
                    Text("Invite Member by Email", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = inviteEmail, onValueChange = { inviteEmail = it }, label = { Text("SG Football User Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Text("Assign Role (Owner cannot be invited directly)", style = MaterialTheme.typography.labelMedium, color = SgTextSecondary)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OrganizationMemberRole.entries.filter { it != OrganizationMemberRole.ORG_OWNER }.forEach { r ->
                            FilterChip(
                                selected = selectedRole == r.name,
                                onClick = { selectedRole = r.name },
                                label = { Text(r.displayName) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423))
                            )
                        }
                    }
                    if (orgTournaments.isNotEmpty()) {
                        Text("Scope to Specific Tournaments (optional)", style = MaterialTheme.typography.labelMedium, color = SgTextSecondary)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            orgTournaments.forEach { t ->
                                val picked = t.id in selectedTourns
                                FilterChip(selected = picked, onClick = { if (picked) selectedTourns.remove(t.id) else selectedTourns.add(t.id) }, label = { Text(t.shortCode.ifBlank { t.name.take(10) }) })
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (inviteEmail.contains("@")) {
                                val perms = OrganizationMemberRole.fromRaw(selectedRole).defaultPermissions
                                onInvite(inviteEmail, selectedRole, perms, selectedTourns.toList())
                                inviteEmail = ""; selectedTourns.clear()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Send Expiring Invitation (7d)")
                    }
                }
            }

            item { Text("Active Members (${members.size})", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue) }
            items(members, key = { it.id }) { m ->
                AdminCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(m.displayName.ifBlank { m.email }, style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                            Text("${m.role} · ${m.email}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                        }
                        if (isOwner && m.userId != org.ownerId) {
                            IconButton(onClick = { confirmTransferTo = m }) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = "Transfer ownership", tint = SgWarningYellow)
                            }
                            IconButton(onClick = { onRemoveMember(m) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove member", tint = SgLiveRed)
                            }
                        }
                    }
                }
            }

            if (invitations.isNotEmpty()) {
                item { Text("Sent Invitations (${invitations.size})", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue) }
                items(invitations, key = { it.id }) { inv ->
                    AdminCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(inv.inviteeEmail, style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                                Text("Role: ${inv.role} · Token: ${inv.inviteToken.take(8)}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                            }
                            AdminStatusPill(inv.status, when (inv.status) { "ACCEPTED" -> SgSuccessGreen; "PENDING" -> SgWarningYellow; else -> SgLiveRed })
                        }
                    }
                }
            }

            if (isOwner) {
                item {
                    AdminCard {
                        Text("Create Scoped Custom Role", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = roleName, onValueChange = { roleName = it }, label = { Text("Role Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = roleDesc, onValueChange = { roleDesc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        Text("Access Scope", style = MaterialTheme.typography.labelMedium, color = SgTextSecondary)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            com.example.data.model.OrgRoleScopeType.entries.forEach { sc ->
                                FilterChip(
                                    selected = roleScope == sc.name,
                                    onClick = { roleScope = sc.name },
                                    label = { Text(sc.label) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423))
                                )
                            }
                        }
                        if (roleScope == "SELECTED_TOURNAMENTS" && orgTournaments.isNotEmpty()) {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                orgTournaments.forEach { t ->
                                    val picked = t.id in roleScopedTourns
                                    FilterChip(
                                        selected = picked,
                                        onClick = { if (picked) roleScopedTourns.remove(t.id) else roleScopedTourns.add(t.id) },
                                        label = { Text(t.shortCode.ifBlank { t.name.take(12) }) }
                                    )
                                }
                            }
                        }
                        if (roleScope == "SELECTED_DEPARTMENTS") {
                            OutlinedTextField(value = roleDept, onValueChange = { roleDept = it }, label = { Text("Department Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Role Accent Colour", style = MaterialTheme.typography.labelMedium, color = SgTextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("#00A8FF" to "Blue", "#00D26A" to "Green", "#FFC928" to "Amber", "#FF1493" to "Pink").forEach { (hex, lbl) ->
                                FilterChip(
                                    selected = roleColor == hex,
                                    onClick = { roleColor = hex },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        com.example.data.model.OrgPermissionCategories.ALL_BY_CATEGORY.forEach { (cat, permsList) ->
                            Text(cat, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue, modifier = Modifier.padding(top = 6.dp))
                            permsList.chunked(2).forEach { pair ->
                                Row(Modifier.fillMaxWidth()) {
                                    pair.forEach { p ->
                                        val c = p in rolePerms
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Checkbox(checked = c, onCheckedChange = { if (it) rolePerms.add(p) else rolePerms.remove(p) })
                                            Text(com.example.data.model.OrgPermissionCategories.prettyLabel(p), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = {
                            if (roleName.trim().length >= 2) {
                                if (onSaveScopedCustomRole != null) {
                                    onSaveScopedCustomRole(
                                        roleName.trim(),
                                        roleDesc.trim(),
                                        "Shield",
                                        roleColor,
                                        roleScope,
                                        emptyList(),
                                        roleScopedTourns.toList(),
                                        roleDept.trim(),
                                        rolePerms.toList()
                                    )
                                } else {
                                    onCreateCustomRole(roleName.trim(), roleDesc.trim(), rolePerms.toList())
                                }
                                roleName = ""; roleDesc = ""; roleDept = ""; roleScopedTourns.clear()
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Save Custom Role") }
                        if (customRoles.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            customRoles.forEach { cr ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${cr.name} (${com.example.data.model.OrgRoleScopeType.fromRaw(cr.scopeType).label})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue)
                                        Text("${cr.permissions.size} permissions", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                    }
                                    if (onDeleteCustomRole != null) {
                                        IconButton(onClick = { onDeleteCustomRole(cr) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete custom role", tint = SgLiveRed)
                                        }
                                    }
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
fun OrganizationPublicPageScreen(
    org: OrganizationDoc,
    currentUserId: String?,
    orgTournaments: List<TournamentDoc>,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenTournament: (TournamentDoc) -> Unit
) {
    BackHandler(onBack = onBack)
    val tabs = listOf("Overview", "Tournaments", "Teams", "Players", "Matches", "News", "Photos", "Videos", "About")
    var selectedTab by remember { mutableIntStateOf(0) }
    val isFollowing = currentUserId != null && currentUserId in org.followerUids
    val publicTournaments = remember(orgTournaments) { orgTournaments.filter { it.visibility == "PUBLIC" } }

    Column(Modifier.fillMaxSize().background(SgBgMain)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFF0A1D3B), SgAccentBlue.copy(alpha = 0.55f), SgBgSecondary)))
                .padding(bottom = 12.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text("/organization/${org.username}", style = MaterialTheme.typography.labelLarge, color = SgSecondaryBlue)
                }
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(56.dp).clip(CircleShape).background(SgPrimaryBlue.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(org.name.take(2).uppercase(), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(org.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                            if (org.verificationStatus == "VERIFIED") {
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Default.Verified, contentDescription = "Verified", tint = SgPrimaryBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text("${OrganizationType.fromRaw(org.orgType).label} · ${org.city.ifBlank { "" }} ${org.country}".trim(), style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                        Text("${org.followerCount} followers · ${publicTournaments.size} public competitions", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                    }
                    OutlinedButton(onClick = onToggleFollow) {
                        Icon(if (isFollowing) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = null, tint = if (isFollowing) SgLiveRed else Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isFollowing) "Following" else "Follow", color = Color.White)
                    }
                }
            }
        }

        ScrollableTabRow(selectedTabIndex = selectedTab, containerColor = SgBgSecondary, contentColor = SgPrimaryBlue, edgePadding = 8.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title, maxLines = 1) })
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0, 1 -> { // Overview / Tournaments
                    if (selectedTab == 0 && org.description.isNotBlank()) {
                        item {
                            AdminCard {
                                Text("About ${org.name}", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                                Spacer(Modifier.height(4.dp))
                                Text(org.description, style = MaterialTheme.typography.bodyMedium, color = SgTextMain)
                            }
                        }
                    }
                    item { Text("Public Competitions (${publicTournaments.size})", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue) }
                    if (publicTournaments.isEmpty()) {
                        item { Text("No public tournaments published yet.", color = SgTextSecondary) }
                    } else {
                        items(publicTournaments, key = { it.id }) { t ->
                            AdminCard {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(t.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                        Text("${TournamentFormat.fromRaw(t.format).title} · ${t.season} · ${t.status}", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                                    }
                                    TextButton(onClick = { onOpenTournament(t) }) { Text("View") }
                                }
                            }
                        }
                    }
                }
                8 -> { // About
                    item {
                        AdminCard {
                            Text("Organization Information", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                            Spacer(Modifier.height(6.dp))
                            Text("Type: ${OrganizationType.fromRaw(org.orgType).label}", color = SgTextMain)
                            Text("Location: ${org.city.ifBlank { "—" }}, ${org.country.ifBlank { "International" }}", color = SgTextMain)
                            if (org.federation.isNotBlank()) Text("Federation: ${org.federation}", color = SgTextMain)
                            if (org.website.isNotBlank()) Text("Website: ${org.website}", color = SgSecondaryBlue)
                            if (org.showContactPublicly) {
                                if (org.orgEmail.isNotBlank()) Text("Email: ${org.orgEmail}", color = SgTextMain)
                                if (org.contactPhone.isNotBlank()) Text("Phone: ${org.contactPhone}", color = SgTextMain)
                            } else {
                                Text("Contact details are private for this organization.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                            }
                        }
                    }
                }
                else -> {
                    item {
                        AdminCard {
                            Text("${tabs[selectedTab]} for ${org.name}", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Connected directly from this organization's public tournaments. Open any competition in the Tournaments tab to explore full ${tabs[selectedTab].lowercase()}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SgTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
