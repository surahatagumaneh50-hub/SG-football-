package com.example.ui.screens.admin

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PlatformRoleAssignmentDoc
import com.example.data.model.PlatformRoleDoc
import com.example.data.model.SystemPlatformRoles
import com.example.data.model.UserProfileDoc
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow

/**
 * 5-Step ASSIGN ROLE panel:
 * 1. Search registered SG Football user
 * 2. Select user
 * 3. Review profile info (uses existing userId — never creates a new account)
 * 4. Multi-select one or multiple platform roles (prevents duplicates)
 * 5. Confirm assignment & audit reason
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssignRoleWizardDialog(
    users: List<UserProfileDoc>,
    roles: List<PlatformRoleDoc>,
    assignments: List<PlatformRoleAssignmentDoc>,
    currentAdminUid: String,
    actorIsSuperAdmin: Boolean,
    initialUser: UserProfileDoc? = null,
    onAssign: (targetUser: UserProfileDoc, selectedRoles: List<PlatformRoleDoc>, reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    var step by remember { mutableIntStateOf(if (initialUser != null) 3 else 1) }
    var search by remember { mutableStateOf("") }
    var selectedUser by remember { mutableStateOf(initialUser) }
    val selectedRoleIds = remember { mutableStateListOf<String>() }
    var reason by remember { mutableStateOf("") }

    val activeRoleIdsForUser = remember(selectedUser, assignments) {
        val uid = selectedUser?.effectiveUid().orEmpty()
        assignments
            .filter { it.isActive && it.userId == uid }
            .map { it.roleId }
            .toSet()
    }

    val filteredUsers = remember(users, search, currentAdminUid) {
        val q = search.trim().lowercase()
        users.filter { u ->
            u.effectiveUid().isNotBlank() &&
                u.effectiveUid() != currentAdminUid &&
                (q.isEmpty() ||
                    u.effectiveDisplayName().lowercase().contains(q) ||
                    u.email.lowercase().contains(q) ||
                    u.effectiveUid().lowercase().contains(q))
        }.take(25)
    }

    val stepTitle = when (step) {
        1 -> "Step 1 · Search Registered User"
        2 -> "Step 2 · Select User"
        3 -> "Step 3 · Review User Profile"
        4 -> "Step 4 · Select Platform Role(s)"
        else -> "Step 5 · Confirm Role Assignment"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SgCard,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (step <= 2) Icons.Default.PersonSearch else Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = SgPrimaryBlue
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stepTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SgTextMain
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 1..5) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    when {
                                        i < step -> SgSuccessGreen
                                        i == step -> SgPrimaryBlue
                                        else -> SgBorder
                                    }
                                )
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (step) {
                    1, 2 -> {
                        OutlinedTextField(
                            value = search,
                            onValueChange = {
                                search = it
                                if (step == 1 && it.isNotBlank()) step = 2
                            },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            label = { Text("Search name, email, or UID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("assign_role_search_input")
                        )
                        Text(
                            "No new account is created. Always select an existing SG Football user.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SgTextSecondary
                        )
                        if (filteredUsers.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SgBgSecondary,
                                border = BorderStroke(1.dp, SgBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "No matching users found.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SgTextSecondary,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        } else {
                            filteredUsers.forEach { u ->
                                val isChosen = selectedUser?.effectiveUid() == u.effectiveUid()
                                val existingRoles = assignments.filter { it.isActive && it.userId == u.effectiveUid() }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isChosen) SgPrimaryBlue.copy(alpha = 0.14f) else SgBgSecondary,
                                    border = BorderStroke(1.dp, if (isChosen) SgPrimaryBlue else SgBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedUser = u
                                            selectedRoleIds.clear()
                                            step = 2
                                        }
                                ) {
                                    Row(
                                        Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        UserAvatarCircle(u.effectivePhoto(), u.effectiveDisplayName(), sizeDp = 38.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                u.effectiveDisplayName(),
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = SgTextMain,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                u.email.ifBlank { u.effectiveUid() },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SgTextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (existingRoles.isNotEmpty()) {
                                                Text(
                                                    "${existingRoles.size} active role(s)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SgSecondaryBlue
                                                )
                                            }
                                        }
                                        if (isChosen) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = SgPrimaryBlue)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        val u = selectedUser
                        if (u != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SgBgSecondary,
                                border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        UserAvatarCircle(u.effectivePhoto(), u.effectiveDisplayName(), sizeDp = 50.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(u.effectiveDisplayName(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                            Text(u.email.ifBlank { "No email" }, style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                                        }
                                    }
                                    HorizontalDivider(color = SgBorder)
                                    Text("User ID: ${u.effectiveUid()}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                    Text("Account Type: ${u.accountType.ifBlank { "NORMAL USER" }}", style = MaterialTheme.typography.labelSmall, color = SgTextMain)
                                    Text("Status: ${u.effectiveAccountStatus()}", style = MaterialTheme.typography.labelSmall, color = if (u.effectiveAccountStatus() == "ACTIVE") SgSuccessGreen else SgWarningYellow)
                                    Text("Registered: ${formatAdminDate(u.createdAt)} · Last login: ${formatAdminDate(u.lastLoginAt)}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                    Text("Current Platform Roles:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                    if (activeRoleIdsForUser.isEmpty()) {
                                        Text("None assigned", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                    } else {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            activeRoleIdsForUser.forEach { rid ->
                                                val rd = roles.firstOrNull { it.effectiveId == rid }
                                                RoleBadgePill(rd?.roleName ?: rid, rd?.badgeColorHex ?: "#00A8FF", readOnly = rd?.readOnly == true)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    4 -> {
                        Text(
                            "Select one or more roles to add to ${selectedUser?.effectiveDisplayName()}. Already-assigned roles are locked to prevent duplicates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SgTextSecondary
                        )
                        roles.forEach { role ->
                            val alreadyAssigned = role.effectiveId in activeRoleIdsForUser
                            val superLocked = role.effectiveId == SystemPlatformRoles.SUPER_ADMIN && !actorIsSuperAdmin
                            val disabled = alreadyAssigned || superLocked
                            val checked = alreadyAssigned || role.effectiveId in selectedRoleIds
                            val accent = parseHexColor(role.badgeColorHex, SgPrimaryBlue)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (checked && !alreadyAssigned) accent.copy(alpha = 0.14f) else SgBgSecondary,
                                border = BorderStroke(1.dp, if (checked && !alreadyAssigned) accent else SgBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !disabled) {
                                        if (role.effectiveId in selectedRoleIds) selectedRoleIds.remove(role.effectiveId)
                                        else selectedRoleIds.add(role.effectiveId)
                                    }
                            ) {
                                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = checked,
                                        enabled = !disabled,
                                        onCheckedChange = { on ->
                                            if (on) {
                                                if (role.effectiveId !in selectedRoleIds) selectedRoleIds.add(role.effectiveId)
                                            } else {
                                                selectedRoleIds.remove(role.effectiveId)
                                            }
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = accent, checkmarkColor = Color(0xFF001423))
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(role.roleName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = if (disabled) SgTextSecondary else SgTextMain)
                                            if (alreadyAssigned) AdminStatusPill("ASSIGNED", SgSuccessGreen)
                                            if (superLocked) Icon(Icons.Default.Lock, contentDescription = "Super Admin only", tint = SgWarningYellow, modifier = Modifier.size(14.dp))
                                            if (role.readOnly) AdminStatusPill("RO", SgTextSecondary)
                                        }
                                        Text(role.description, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        val u = selectedUser
                        val chosenRoles = roles.filter { it.effectiveId in selectedRoleIds }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SgBgSecondary,
                            border = BorderStroke(1.dp, SgSuccessGreen.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Confirm Assignment", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgSuccessGreen)
                                Text("User: ${u?.effectiveDisplayName()} (${u?.email.orEmpty()})", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                                Text("UID: ${u?.effectiveUid()}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    chosenRoles.forEach { r ->
                                        RoleBadgePill(r.roleName, r.badgeColorHex, readOnly = r.readOnly)
                                    }
                                }
                                Text(
                                    "Platform roles are strictly separate from organization and tournament ownership. This change is logged in platformAuditLogs.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SgTextSecondary
                                )
                            }
                        }
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text("Audit Reason / Note (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            val u = selectedUser
            when (step) {
                1, 2 -> Button(
                    onClick = { step = 3 },
                    enabled = u != null,
                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Next: Profile") }

                3 -> Button(
                    onClick = { step = 4 },
                    enabled = u != null,
                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Next: Select Roles") }

                4 -> Button(
                    onClick = { step = 5 },
                    enabled = selectedRoleIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Review (${selectedRoleIds.size})") }

                else -> Button(
                    onClick = {
                        if (u != null) {
                            val chosen = roles.filter { it.effectiveId in selectedRoleIds }
                            onAssign(u, chosen, reason.trim().ifBlank { "Assigned via Platform Role Management" })
                        }
                    },
                    enabled = u != null && selectedRoleIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001423)),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("assign_role_confirm_button")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Confirm Assignment")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (step > 1 && !(initialUser != null && step == 3)) {
                    OutlinedButton(onClick = { step -= 1 }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Back", color = SgTextMain)
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel", color = SgTextSecondary)
                }
            }
        }
    )
}

@Composable
fun ChangeUserRolesDialog(
    user: UserProfileDoc,
    roles: List<PlatformRoleDoc>,
    activeAssignments: List<PlatformRoleAssignmentDoc>,
    actorIsSuperAdmin: Boolean,
    onSave: (desiredRoles: List<PlatformRoleDoc>, reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    val selectedIds = remember(user, activeAssignments) {
        mutableStateListOf<String>().apply {
            addAll(activeAssignments.filter { it.isActive }.map { it.roleId }.distinct())
        }
    }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SgCard,
        title = {
            Column {
                Text("Edit Platform Roles", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                Text("${user.effectiveDisplayName()} · ${user.email.ifBlank { user.effectiveUid() }}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Check all roles this user should hold. Unchecking removes a role and logs the change.", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                roles.forEach { role ->
                    val superLocked = role.effectiveId == SystemPlatformRoles.SUPER_ADMIN && !actorIsSuperAdmin
                    val checked = role.effectiveId in selectedIds
                    val accent = parseHexColor(role.badgeColorHex, SgPrimaryBlue)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (checked) accent.copy(alpha = 0.14f) else SgBgSecondary,
                        border = BorderStroke(1.dp, if (checked) accent else SgBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !superLocked) {
                                if (checked) selectedIds.remove(role.effectiveId) else selectedIds.add(role.effectiveId)
                            }
                    ) {
                        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = checked,
                                enabled = !superLocked,
                                onCheckedChange = { on ->
                                    if (on) {
                                        if (role.effectiveId !in selectedIds) selectedIds.add(role.effectiveId)
                                    } else {
                                        selectedIds.remove(role.effectiveId)
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = accent, checkmarkColor = Color(0xFF001423))
                            )
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(role.roleName, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                    if (superLocked) Icon(Icons.Default.Lock, contentDescription = "Super Admin only", tint = SgWarningYellow, modifier = Modifier.size(14.dp))
                                }
                                Text("${role.permissions.size} permissions", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Audit Reason (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val desired = roles.filter { it.effectiveId in selectedIds }
                    onSave(desired, reason.trim().ifBlank { "Roles updated via Control Center" })
                },
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                modifier = Modifier.heightIn(min = 48.dp).testTag("change_roles_save_button")
            ) {
                Text("Save Roles (${selectedIds.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel", color = SgTextSecondary)
            }
        }
    )
}
