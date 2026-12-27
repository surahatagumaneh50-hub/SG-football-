package com.example.ui.screens.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OrganizationDoc
import com.example.data.model.PlatformAuditLogDoc
import com.example.data.model.PlatformPermissions
import com.example.data.model.PlatformRoleAssignmentDoc
import com.example.data.model.PlatformRoleDoc
import com.example.data.model.SystemPlatformRoles
import com.example.data.model.TournamentDoc
import com.example.data.model.UserProfileDoc
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow

private enum class UserSortMode(val label: String) {
    NEWEST("Newest"),
    NAME("Name"),
    LAST_LOGIN("Last Login"),
    MOST_ROLES("Most Roles")
}

@Composable
fun AdminUsersRolesSection(
    users: List<UserProfileDoc>,
    platformRoles: List<PlatformRoleDoc>,
    roleAssignments: List<PlatformRoleAssignmentDoc>,
    organizations: List<OrganizationDoc>,
    tournaments: List<TournamentDoc>,
    auditLogs: List<PlatformAuditLogDoc>,
    globalSearch: String,
    currentAdminUid: String,
    isSuperAdmin: Boolean,
    effectivePermissions: Set<String>,
    onAssignRoles: (UserProfileDoc, List<PlatformRoleDoc>, String) -> Unit,
    onReplaceRoles: (UserProfileDoc, List<PlatformRoleDoc>, String) -> Unit,
    onRemoveRole: (UserProfileDoc, PlatformRoleAssignmentDoc, String) -> Unit,
    onSetUserStatus: (UserProfileDoc, String, String) -> Unit,
    onCreateRole: (name: String, description: String, permissions: List<String>, colorHex: String, readOnly: Boolean) -> Unit,
    onUpdateRole: (PlatformRoleDoc, name: String, description: String, permissions: List<String>, colorHex: String, readOnly: Boolean) -> Unit,
    onDeleteRole: (PlatformRoleDoc) -> Unit
) {
    val canManageRoles = isSuperAdmin || PlatformPermissions.MANAGE_ROLES in effectivePermissions
    val canSuspendUsers = isSuperAdmin || PlatformPermissions.SUSPEND_USERS in effectivePermissions

    var selectedTab by remember { mutableIntStateOf(0) }
    var detailUserId by remember { mutableStateOf<String?>(null) }

    var showAssignWizard by remember { mutableStateOf(false) }
    var wizardTargetUser by remember { mutableStateOf<UserProfileDoc?>(null) }
    var changeRolesUser by remember { mutableStateOf<UserProfileDoc?>(null) }
    var pendingRemoval by remember { mutableStateOf<Pair<UserProfileDoc, PlatformRoleAssignmentDoc>?>(null) }
    var pendingStatusChange by remember { mutableStateOf<Pair<UserProfileDoc, Boolean>?>(null) }
    var viewingRole by remember { mutableStateOf<PlatformRoleDoc?>(null) }
    var editingRole by remember { mutableStateOf<PlatformRoleDoc?>(null) }
    var showCreateRoleDialog by remember { mutableStateOf(false) }
    var pendingDeleteRole by remember { mutableStateOf<PlatformRoleDoc?>(null) }

    val mergedRoles = remember(platformRoles) {
        SystemPlatformRoles.mergeRolesWithDefaults(platformRoles)
    }
    val roleById = remember(mergedRoles) { mergedRoles.associateBy { it.effectiveId } }
    val activeAssignments = remember(roleAssignments) { roleAssignments.filter { it.isActive } }
    val assignmentsByUser = remember(activeAssignments) { activeAssignments.groupBy { it.userId } }
    val assignedCountByRole = remember(activeAssignments) {
        activeAssignments.groupBy { it.roleId }.mapValues { (_, list) -> list.map { it.userId }.distinct().size }
    }

    // Dialogs
    if (showAssignWizard) {
        AssignRoleWizardDialog(
            users = users,
            roles = mergedRoles,
            assignments = activeAssignments,
            currentAdminUid = currentAdminUid,
            actorIsSuperAdmin = isSuperAdmin,
            initialUser = wizardTargetUser,
            onAssign = { u, chosen, reason ->
                onAssignRoles(u, chosen, reason)
                showAssignWizard = false
                wizardTargetUser = null
            },
            onDismiss = {
                showAssignWizard = false
                wizardTargetUser = null
            }
        )
    }
    changeRolesUser?.let { u ->
        ChangeUserRolesDialog(
            user = u,
            roles = mergedRoles,
            activeAssignments = assignmentsByUser[u.effectiveUid()].orEmpty(),
            actorIsSuperAdmin = isSuperAdmin,
            onSave = { desired, reason ->
                onReplaceRoles(u, desired, reason)
                changeRolesUser = null
            },
            onDismiss = { changeRolesUser = null }
        )
    }
    pendingRemoval?.let { (u, assignment) ->
        ConfirmRoleRemovalDialog(
            userName = u.effectiveDisplayName(),
            roleName = assignment.roleName,
            onConfirm = { reason ->
                onRemoveRole(u, assignment, reason)
                pendingRemoval = null
            },
            onDismiss = { pendingRemoval = null }
        )
    }
    pendingStatusChange?.let { (u, suspend) ->
        ConfirmAccountStatusDialog(
            userName = u.effectiveDisplayName(),
            suspend = suspend,
            onConfirm = { reason ->
                onSetUserStatus(u, if (suspend) "SUSPENDED" else "ACTIVE", reason)
                pendingStatusChange = null
            },
            onDismiss = { pendingStatusChange = null }
        )
    }
    viewingRole?.let { role ->
        RoleDetailsDialog(
            role = role,
            assignedCount = assignedCountByRole[role.effectiveId] ?: 0,
            isSuperAdmin = isSuperAdmin,
            onEdit = {
                viewingRole = null
                editingRole = role
            },
            onDelete = {
                viewingRole = null
                pendingDeleteRole = role
            },
            onDismiss = { viewingRole = null }
        )
    }
    if (showCreateRoleDialog || editingRole != null) {
        CreateEditRoleDialog(
            existing = editingRole,
            onSave = { name, desc, perms, color, ro ->
                val ex = editingRole
                if (ex == null) onCreateRole(name, desc, perms, color, ro)
                else onUpdateRole(ex, name, desc, perms, color, ro)
                showCreateRoleDialog = false
                editingRole = null
            },
            onDismiss = {
                showCreateRoleDialog = false
                editingRole = null
            }
        )
    }
    pendingDeleteRole?.let { r ->
        ConfirmDeleteCustomRoleDialog(
            roleName = r.roleName,
            onConfirm = {
                onDeleteRole(r)
                pendingDeleteRole = null
            },
            onDismiss = { pendingDeleteRole = null }
        )
    }

    val detailUser = detailUserId?.let { id -> users.firstOrNull { it.effectiveUid() == id } }
    if (detailUser != null) {
        BackHandler { detailUserId = null }
        UserDetailAdminView(
            user = detailUser,
            userAssignments = assignmentsByUser[detailUser.effectiveUid()].orEmpty(),
            roleById = roleById,
            organizations = organizations.filter {
                it.ownerId == detailUser.effectiveUid() || detailUser.effectiveUid() in it.memberUids
            },
            tournaments = tournaments.filter {
                it.ownerId == detailUser.effectiveUid() || detailUser.effectiveUid() in it.memberUids
            },
            userLogs = auditLogs.filter {
                it.entityId == detailUser.effectiveUid() ||
                    it.entityId.startsWith("${detailUser.effectiveUid()}__") ||
                    it.actorUid == detailUser.effectiveUid()
            },
            isSelf = detailUser.effectiveUid() == currentAdminUid,
            canManageRoles = canManageRoles,
            canSuspendUsers = canSuspendUsers,
            onBack = { detailUserId = null },
            onAssignRole = {
                wizardTargetUser = detailUser
                showAssignWizard = true
            },
            onChangeRoles = { changeRolesUser = detailUser },
            onRemoveRole = { assignment -> pendingRemoval = detailUser to assignment },
            onToggleSuspend = { suspend -> pendingStatusChange = detailUser to suspend },
            onViewActivity = {
                detailUserId = null
                selectedTab = 2
            }
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        AdminSectionHeader(
            title = "Users & Platform Roles",
            subtitle = "Multi-role RBAC across SG Football · separate from org & tournament ownership",
            trailing = {
                if (canManageRoles) {
                    Button(
                        onClick = {
                            wizardTargetUser = null
                            showAssignWizard = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("open_assign_role_wizard_button")
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Assign Role")
                    }
                }
            }
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = SgBgSecondary,
            contentColor = SgPrimaryBlue
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Users (${users.size})", maxLines = 1) },
                icon = { Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Roles (${mergedRoles.size})", maxLines = 1) },
                icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Activity", maxLines = 1) },
                icon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
        }

        Spacer(Modifier.height(10.dp))

        when (selectedTab) {
            0 -> UsersManagementTab(
                users = users,
                roles = mergedRoles,
                roleById = roleById,
                assignmentsByUser = assignmentsByUser,
                globalSearch = globalSearch,
                currentAdminUid = currentAdminUid,
                canManageRoles = canManageRoles,
                canSuspendUsers = canSuspendUsers,
                onOpenDetails = { detailUserId = it.effectiveUid() },
                onAssignRole = { u ->
                    wizardTargetUser = u
                    showAssignWizard = true
                },
                onEditRoles = { changeRolesUser = it },
                onToggleSuspend = { u, suspend -> pendingStatusChange = u to suspend }
            )
            1 -> PlatformRolesTab(
                roles = mergedRoles,
                assignedCountByRole = assignedCountByRole,
                isSuperAdmin = isSuperAdmin,
                onOpenRole = { viewingRole = it },
                onCreateCustomRole = {
                    editingRole = null
                    showCreateRoleDialog = true
                }
            )
            else -> RoleActivityLogTab(auditLogs = auditLogs)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UsersManagementTab(
    users: List<UserProfileDoc>,
    roles: List<PlatformRoleDoc>,
    roleById: Map<String, PlatformRoleDoc>,
    assignmentsByUser: Map<String, List<PlatformRoleAssignmentDoc>>,
    globalSearch: String,
    currentAdminUid: String,
    canManageRoles: Boolean,
    canSuspendUsers: Boolean,
    onOpenDetails: (UserProfileDoc) -> Unit,
    onAssignRole: (UserProfileDoc) -> Unit,
    onEditRoles: (UserProfileDoc) -> Unit,
    onToggleSuspend: (UserProfileDoc, Boolean) -> Unit
) {
    var localSearch by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("ALL") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var sortMode by remember { mutableStateOf(UserSortMode.NEWEST) }

    val effectiveQuery = localSearch.ifBlank { globalSearch }.trim().lowercase()
    val filtered = remember(users, assignmentsByUser, effectiveQuery, roleFilter, statusFilter, sortMode) {
        users.filter { u ->
            val uRoles = assignmentsByUser[u.effectiveUid()].orEmpty().map { it.roleId }
            val matchQ = effectiveQuery.isEmpty() ||
                u.effectiveDisplayName().lowercase().contains(effectiveQuery) ||
                u.email.lowercase().contains(effectiveQuery) ||
                u.effectiveUid().lowercase().contains(effectiveQuery)
            val matchRole = when (roleFilter) {
                "ALL" -> true
                "UNASSIGNED" -> uRoles.isEmpty()
                else -> roleFilter in uRoles
            }
            val st = u.effectiveAccountStatus()
            val matchStatus = statusFilter == "ALL" || st == statusFilter
            matchQ && matchRole && matchStatus
        }.let { list ->
            when (sortMode) {
                UserSortMode.NEWEST -> list.sortedByDescending { it.createdAt?.seconds ?: 0L }
                UserSortMode.NAME -> list.sortedBy { it.effectiveDisplayName().lowercase() }
                UserSortMode.LAST_LOGIN -> list.sortedByDescending { it.lastLoginAt?.seconds ?: 0L }
                UserSortMode.MOST_ROLES -> list.sortedByDescending { assignmentsByUser[it.effectiveUid()]?.size ?: 0 }
            }
        }
    }

    val totalAdmins = users.count { (assignmentsByUser[it.effectiveUid()]?.isNotEmpty()) == true }
    val suspendedCount = users.count { it.effectiveAccountStatus() == "SUSPENDED" }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isWideTable = maxWidth >= 840.dp
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Users", "${users.size}", SgPrimaryBlue, Icons.Default.People, Modifier.weight(1f))
                    AdminKpiCard("Role Holders", "$totalAdmins", SgSuccessGreen, Icons.Default.AdminPanelSettings, Modifier.weight(1f))
                    AdminKpiCard("Suspended", "$suspendedCount", SgLiveRed, Icons.Default.Block, Modifier.weight(1f))
                }
            }
            item {
                OutlinedTextField(
                    value = localSearch,
                    onValueChange = { localSearch = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Search users by name, email, or UID…", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("users_roles_search_input")
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = roleFilter == "ALL",
                                onClick = { roleFilter = "ALL" },
                                label = { Text("All Roles", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423))
                            )
                        }
                        item {
                            FilterChip(
                                selected = roleFilter == "UNASSIGNED",
                                onClick = { roleFilter = "UNASSIGNED" },
                                label = { Text("Unassigned", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        items(roles, key = { it.effectiveId }) { role ->
                            FilterChip(
                                selected = roleFilter == role.effectiveId,
                                onClick = { roleFilter = role.effectiveId },
                                label = { Text(role.roleName, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("ALL" to "All Status", "ACTIVE" to "Active", "SUSPENDED" to "Suspended").forEach { (key, lbl) ->
                            FilterChip(
                                selected = statusFilter == key,
                                onClick = { statusFilter = key },
                                label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        UserSortMode.entries.forEach { m ->
                            FilterChip(
                                selected = sortMode == m,
                                onClick = { sortMode = m },
                                label = { Text("Sort: ${m.label}", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
            if (isWideTable) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SgBgSecondary,
                        border = BorderStroke(1.dp, SgBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("USER", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue, modifier = Modifier.weight(1.5f))
                            Text("EMAIL / UID", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue, modifier = Modifier.weight(1.6f))
                            Text("PLATFORM ROLES", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue, modifier = Modifier.weight(1.6f))
                            Text("STATUS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue, modifier = Modifier.weight(0.8f))
                            Text("DATES", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue, modifier = Modifier.weight(1.1f))
                            Text("ACTIONS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue, modifier = Modifier.width(150.dp))
                        }
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    AdminCard {
                        Text("No users match the selected filters.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    }
                }
            } else {
                items(filtered, key = { it.effectiveUid() }) { u ->
                    val uAssignments = assignmentsByUser[u.effectiveUid()].orEmpty()
                    val isSelf = u.effectiveUid() == currentAdminUid
                    val isSuspended = u.effectiveAccountStatus() == "SUSPENDED"
                    AdminCard(
                        borderColor = if (isSuspended) SgLiveRed.copy(alpha = 0.45f) else SgBorder,
                        modifier = Modifier.clickable { onOpenDetails(u) }
                    ) {
                        if (isWideTable) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Row(Modifier.weight(1.5f), verticalAlignment = Alignment.CenterVertically) {
                                    UserAvatarCircle(u.effectivePhoto(), u.effectiveDisplayName(), sizeDp = 38.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(u.effectiveDisplayName(), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Column(Modifier.weight(1.6f).padding(end = 8.dp)) {
                                    Text(u.email.ifBlank { "—" }, style = MaterialTheme.typography.labelSmall, color = SgTextMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(u.effectiveUid().take(16), style = MaterialTheme.typography.labelSmall, color = SgTextSecondary, maxLines = 1)
                                }
                                FlowRow(Modifier.weight(1.6f).padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (uAssignments.isEmpty()) {
                                        Text("Member", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                    } else {
                                        uAssignments.forEach { a ->
                                            val rd = roleById[a.roleId]
                                            RoleBadgePill(a.roleName, rd?.badgeColorHex ?: "#00A8FF", readOnly = rd?.readOnly == true)
                                        }
                                    }
                                }
                                AdminStatusPill(u.effectiveAccountStatus(), if (isSuspended) SgLiveRed else SgSuccessGreen)
                                Column(Modifier.weight(1.1f).padding(horizontal = 6.dp)) {
                                    Text("Reg: ${formatAdminDate(u.createdAt)}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                    Text("Log: ${formatAdminDate(u.lastLoginAt)}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                }
                                Row(Modifier.width(150.dp), horizontalArrangement = Arrangement.End) {
                                    if (canManageRoles && !isSelf) {
                                        IconButton(onClick = { onAssignRole(u) }) {
                                            Icon(Icons.Default.PersonAdd, contentDescription = "Assign role", tint = SgPrimaryBlue)
                                        }
                                        IconButton(onClick = { onEditRoles(u) }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit roles", tint = SgSecondaryBlue)
                                        }
                                    }
                                    if (canSuspendUsers && !isSelf) {
                                        IconButton(onClick = { onToggleSuspend(u, !isSuspended) }) {
                                            Icon(
                                                if (isSuspended) Icons.Default.CheckCircle else Icons.Default.Block,
                                                contentDescription = if (isSuspended) "Reactivate user" else "Suspend user",
                                                tint = if (isSuspended) SgSuccessGreen else SgLiveRed
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    UserAvatarCircle(u.effectivePhoto(), u.effectiveDisplayName(), sizeDp = 42.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(u.effectiveDisplayName(), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(u.email.ifBlank { "No email" }, style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("UID: ${u.effectiveUid().take(18)}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                    }
                                    AdminStatusPill(u.effectiveAccountStatus(), if (isSuspended) SgLiveRed else SgSuccessGreen)
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (uAssignments.isEmpty()) {
                                        AdminStatusPill("NO PLATFORM ROLE", SgTextSecondary)
                                    } else {
                                        uAssignments.forEach { a ->
                                            val rd = roleById[a.roleId]
                                            RoleBadgePill(a.roleName, rd?.badgeColorHex ?: "#00A8FF", readOnly = rd?.readOnly == true)
                                        }
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Joined: ${formatAdminDate(u.createdAt)}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                    Text("Last login: ${formatAdminDate(u.lastLoginAt)}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onOpenDetails(u) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                        Text("Details", maxLines = 1)
                                    }
                                    if (canManageRoles && !isSelf) {
                                        Button(
                                            onClick = { onAssignRole(u) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Text("Assign", maxLines = 1)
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
private fun PlatformRolesTab(
    roles: List<PlatformRoleDoc>,
    assignedCountByRole: Map<String, Int>,
    isSuperAdmin: Boolean,
    onOpenRole: (PlatformRoleDoc) -> Unit,
    onCreateCustomRole: () -> Unit
) {
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (isSuperAdmin) {
            item {
                OutlinedButton(
                    onClick = onCreateCustomRole,
                    border = BorderStroke(1.dp, SgPrimaryBlue),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("create_custom_role_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = SgPrimaryBlue)
                    Spacer(Modifier.width(8.dp))
                    Text("Create Custom Platform Role", color = SgPrimaryBlue)
                }
            }
        }
        items(roles, key = { it.effectiveId }) { role ->
            val accent = parseHexColor(role.badgeColorHex, SgPrimaryBlue)
            val count = assignedCountByRole[role.effectiveId] ?: 0
            AdminCard(
                borderColor = accent.copy(alpha = 0.45f),
                modifier = Modifier.clickable { onOpenRole(role) }
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    RoleBadgePill(role.roleName, role.badgeColorHex, readOnly = role.readOnly)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        AdminStatusPill(if (role.isSystemRole) "SYSTEM" else "CUSTOM", if (role.isSystemRole) SgSecondaryBlue else SgSuccessGreen)
                        AdminStatusPill("$count USERS", accent)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(role.description, style = MaterialTheme.typography.bodySmall, color = SgTextMain, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Text(
                    "${role.permissions.size} permissions · Updated ${formatAdminDate(role.updatedAt)} · Tap for details",
                    style = MaterialTheme.typography.labelSmall,
                    color = SgTextSecondary
                )
            }
        }
    }
}

@Composable
private fun RoleActivityLogTab(auditLogs: List<PlatformAuditLogDoc>) {
    val relevant = remember(auditLogs) {
        auditLogs.filter {
            it.entityType.contains("ROLE", true) ||
                it.entityType.contains("USER", true) ||
                it.action.contains("ROLE", true) ||
                it.action.contains("USER", true)
        }
    }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (relevant.isEmpty()) {
            item {
                AdminCard {
                    Text("No role or user activity logs recorded yet.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                }
            }
        } else {
            items(relevant, key = { it.id }) { log ->
                AdminCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(log.action, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                        AdminStatusPill(log.entityType, SgSecondaryBlue)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${log.actorName.ifBlank { log.actorEmail }} → ${log.newValue.ifBlank { log.entityId }}", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                    if (log.previousValue.isNotBlank()) {
                        Text("Previous: ${log.previousValue}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                    }
                    if (log.reason.isNotBlank()) {
                        Text("Reason: ${log.reason}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                    }
                    Text(formatAdminDateTime(log.createdAt), style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserDetailAdminView(
    user: UserProfileDoc,
    userAssignments: List<PlatformRoleAssignmentDoc>,
    roleById: Map<String, PlatformRoleDoc>,
    organizations: List<OrganizationDoc>,
    tournaments: List<TournamentDoc>,
    userLogs: List<PlatformAuditLogDoc>,
    isSelf: Boolean,
    canManageRoles: Boolean,
    canSuspendUsers: Boolean,
    onBack: () -> Unit,
    onAssignRole: () -> Unit,
    onChangeRoles: () -> Unit,
    onRemoveRole: (PlatformRoleAssignmentDoc) -> Unit,
    onToggleSuspend: (Boolean) -> Unit,
    onViewActivity: () -> Unit
) {
    val isSuspended = user.effectiveAccountStatus() == "SUSPENDED"
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to users", tint = SgSecondaryBlue)
                }
                Text("User Management Profile", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
            }
        }
        item {
            AdminCard(borderColor = if (isSuspended) SgLiveRed.copy(alpha = 0.55f) else SgPrimaryBlue.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatarCircle(user.effectivePhoto(), user.effectiveDisplayName(), sizeDp = 64.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(user.effectiveDisplayName(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                        Text(user.email.ifBlank { "No email" }, style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                        Text("UID: ${user.effectiveUid()}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AdminStatusPill(user.effectiveAccountStatus(), if (isSuspended) SgLiveRed else SgSuccessGreen)
                            AdminStatusPill(user.accountType.ifBlank { "NORMAL USER" }, SgPrimaryBlue)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = SgBorder)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Registered: ${formatAdminDate(user.createdAt)}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                    Text("Last login: ${formatAdminDate(user.lastLoginAt)}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                }
            }
        }
        item {
            AdminCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(18.dp))
                        Text("Assigned Platform Roles (${userAssignments.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (userAssignments.isEmpty()) {
                    Text("No platform roles assigned to this user.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        userAssignments.forEach { a ->
                            val rd = roleById[a.roleId]
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SgBgSecondary,
                                border = BorderStroke(1.dp, SgBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        RoleBadgePill(a.roleName, rd?.badgeColorHex ?: "#00A8FF", readOnly = rd?.readOnly == true)
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            "Assigned ${formatAdminDate(a.assignedAt)} by ${a.assignedByName.ifBlank { a.assignedBy }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SgTextSecondary
                                        )
                                    }
                                    if (canManageRoles && !isSelf) {
                                        IconButton(onClick = { onRemoveRole(a) }) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove ${a.roleName}", tint = SgLiveRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canManageRoles && !isSelf) {
                        Button(
                            onClick = onAssignRole,
                            colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("ASSIGN ROLE") }
                        OutlinedButton(onClick = onChangeRoles, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("CHANGE ROLE")
                        }
                    }
                    if (canSuspendUsers && !isSelf) {
                        OutlinedButton(
                            onClick = { onToggleSuspend(!isSuspended) },
                            border = BorderStroke(1.dp, if (isSuspended) SgSuccessGreen else SgLiveRed),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                if (isSuspended) "REACTIVATE ACCOUNT" else "SUSPEND ACCOUNT",
                                color = if (isSuspended) SgSuccessGreen else SgLiveRed
                            )
                        }
                    }
                    TextButton(onClick = onViewActivity, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("VIEW ACTIVITY", color = SgSecondaryBlue)
                    }
                }
                if (isSelf) {
                    Spacer(Modifier.height(6.dp))
                    Text("Self-modification of your own roles or account status is blocked for security.", style = MaterialTheme.typography.labelSmall, color = SgWarningYellow)
                }
            }
        }
        item {
            AdminCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Public, contentDescription = null, tint = SgSecondaryBlue, modifier = Modifier.size(18.dp))
                    Text("Organizations (${organizations.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                }
                Spacer(Modifier.height(6.dp))
                if (organizations.isEmpty()) {
                    Text("No organizations linked.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                } else {
                    organizations.forEach { org ->
                        Text(
                            "• ${org.name} (${if (org.ownerId == user.effectiveUid()) "Owner" else "Member"})",
                            style = MaterialTheme.typography.bodySmall,
                            color = SgTextMain
                        )
                    }
                }
            }
        }
        item {
            AdminCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = SgWarningYellow, modifier = Modifier.size(18.dp))
                    Text("Tournaments (${tournaments.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                }
                Spacer(Modifier.height(6.dp))
                if (tournaments.isEmpty()) {
                    Text("No tournaments linked.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                } else {
                    tournaments.forEach { t ->
                        Text(
                            "• ${t.name} (${if (t.ownerId == user.effectiveUid()) "Owner" else "Member"})",
                            style = MaterialTheme.typography.bodySmall,
                            color = SgTextMain
                        )
                    }
                }
            }
        }
        item {
            Text("Recent User Activity (${userLogs.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
        }
        if (userLogs.isEmpty()) {
            item {
                AdminCard {
                    Text("No audit events for this user yet.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                }
            }
        } else {
            items(userLogs.take(10), key = { it.id }) { log ->
                AdminCard {
                    Text(log.action, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                    Text(log.newValue.ifBlank { log.reason }, style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                    Text(formatAdminDateTime(log.createdAt), style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                }
            }
        }
    }
}
