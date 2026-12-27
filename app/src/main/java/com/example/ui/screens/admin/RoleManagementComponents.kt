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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.PlatformPermissions
import com.example.data.model.PlatformRoleDoc
import com.example.data.model.UserProfileDoc
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

fun UserProfileDoc.effectiveUid(): String = userId.ifBlank { id }

fun UserProfileDoc.effectiveDisplayName(): String =
    fullName.ifBlank { displayName }.ifBlank { email.substringBefore('@') }.ifBlank { "SG User" }

fun UserProfileDoc.effectivePhoto(): String =
    profilePhoto.ifBlank { photoUrl }

fun UserProfileDoc.effectiveAccountStatus(): String =
    status.ifBlank { accountStatus }.ifBlank { "ACTIVE" }.uppercase()

fun formatAdminDate(timestamp: Timestamp?): String {
    if (timestamp == null) return "—"
    return try {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(timestamp.toDate())
    } catch (_: Exception) {
        "—"
    }
}

fun formatAdminDateTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "—"
    return try {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(timestamp.toDate())
    } catch (_: Exception) {
        "—"
    }
}

@Composable
fun RoleBadgePill(
    roleName: String,
    colorHex: String,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false
) {
    val accent = parseHexColor(colorHex, SgPrimaryBlue)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = if (readOnly) "$roleName · RO" else roleName,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun UserAvatarCircle(
    photoUrl: String,
    name: String,
    sizeDp: Dp = 42.dp,
    accent: Color = SgPrimaryBlue
) {
    val initials = remember(name) {
        name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.take(1).uppercase() }
            .ifBlank { "SG" }
    }
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center
    ) {
        if (photoUrl.isNotBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "$name profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(sizeDp)
                    .clip(CircleShape)
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}

@Composable
fun ConfirmRoleRemovalDialog(
    userName: String,
    roleName: String,
    onConfirm: (reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SgCard,
        icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = SgWarningYellow) },
        title = { Text("Remove Platform Role?", color = SgTextMain) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Remove the \"$roleName\" platform role from $userName? This action is recorded in platformAuditLogs and does not remove organization or tournament ownership.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SgTextSecondary
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason.trim().ifBlank { "Removed by Super Admin" }) },
                colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed, contentColor = Color.White),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_remove_role_button")
            ) { Text("Remove Role") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel", color = SgTextSecondary)
            }
        }
    )
}

@Composable
fun ConfirmAccountStatusDialog(
    userName: String,
    suspend: Boolean,
    onConfirm: (reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    var reason by remember { mutableStateOf("") }
    val title = if (suspend) "Suspend Account?" else "Reactivate Account?"
    val accent = if (suspend) SgLiveRed else SgSuccessGreen
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SgCard,
        icon = {
            Icon(
                if (suspend) Icons.Default.Warning else Icons.Default.Check,
                contentDescription = null,
                tint = accent
            )
        },
        title = { Text(title, color = SgTextMain) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (suspend) {
                        "Suspend $userName? They will lose access to privileged actions until reactivated. Every status change is logged."
                    } else {
                        "Reactivate $userName's account? Their permitted platform access will be restored."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SgTextSecondary
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        reason.trim().ifBlank {
                            if (suspend) "Account suspended by admin" else "Account reactivated by admin"
                        }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_account_status_button")
            ) {
                Text(if (suspend) "Suspend Account" else "Reactivate Account")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel", color = SgTextSecondary)
            }
        }
    )
}

@Composable
fun ConfirmDeleteCustomRoleDialog(
    roleName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SgCard,
        icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = SgLiveRed) },
        title = { Text("Delete Custom Role?", color = SgTextMain) },
        text = {
            Text(
                "Permanently delete custom role \"$roleName\"? Only unused custom roles can be deleted.",
                style = MaterialTheme.typography.bodySmall,
                color = SgTextSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Delete Role") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel", color = SgTextSecondary)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoleDetailsDialog(
    role: PlatformRoleDoc,
    assignedCount: Int,
    isSuperAdmin: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = parseHexColor(role.badgeColorHex, SgPrimaryBlue)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SgCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = accent)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(role.roleName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                    Text(role.effectiveId, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AdminStatusPill(if (role.isSystemRole) "SYSTEM ROLE" else "CUSTOM ROLE", if (role.isSystemRole) SgSecondaryBlue else SgSuccessGreen)
                    if (role.readOnly) AdminStatusPill("READ-ONLY", SgWarningYellow)
                    AdminStatusPill("$assignedCount ASSIGNED", accent)
                }
                Text(
                    role.description.ifBlank { "No description provided." },
                    style = MaterialTheme.typography.bodySmall,
                    color = SgTextMain
                )
                HorizontalDivider(color = SgBorder)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Created", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                        Text(formatAdminDate(role.createdAt), style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Last Modified", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                        Text(formatAdminDate(role.updatedAt), style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                    }
                }
                HorizontalDivider(color = SgBorder)
                Text(
                    "Permissions (${role.permissions.size})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = SgSecondaryBlue
                )
                role.permissions.forEach { perm ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = SgSuccessGreen, modifier = Modifier.size(16.dp))
                        Column {
                            Text(PlatformPermissions.labelFor(perm), style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                            Text(perm, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = SgTextSecondary)
                        }
                    }
                }
                if (role.isSystemRole) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SgBgSecondary,
                        border = BorderStroke(1.dp, SgBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = SgTextSecondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "System roles are protected and cannot be deleted.",
                                style = MaterialTheme.typography.labelSmall,
                                color = SgTextSecondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isSuperAdmin && !role.isSystemRole) {
                    OutlinedButton(
                        onClick = onDelete,
                        enabled = assignedCount == 0,
                        border = BorderStroke(1.dp, if (assignedCount == 0) SgLiveRed else SgBorder),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Delete", color = if (assignedCount == 0) SgLiveRed else SgTextSecondary)
                    }
                }
                if (isSuperAdmin) {
                    Button(
                        onClick = onEdit,
                        colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Close", color = SgTextSecondary)
            }
        }
    )
}

private val ROLE_BADGE_COLORS = listOf(
    "#00A8FF", "#38BDF8", "#00D26A", "#FFC928",
    "#FF6B4A", "#FF304F", "#9B87F5", "#2DD4BF", "#F472B6", "#A7B0BE"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateEditRoleDialog(
    existing: PlatformRoleDoc?,
    onSave: (name: String, description: String, permissions: List<String>, colorHex: String, readOnly: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.roleName.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var selectedColor by remember(existing) { mutableStateOf(existing?.badgeColorHex?.ifBlank { "#00A8FF" } ?: "#00A8FF") }
    var readOnly by remember(existing) { mutableStateOf(existing?.readOnly ?: false) }
    val selectedPerms = remember(existing) {
        mutableStateListOf<String>().apply {
            existing?.permissions?.let { addAll(it) }
        }
    }
    val grouped = remember {
        PlatformPermissions.catalog
            .filter { it.key != PlatformPermissions.ALL || existing?.isSystemRole == true }
            .groupBy { it.group }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SgCard,
        title = {
            Text(
                if (existing == null) "Create Custom Platform Role" else "Edit ${existing.roleName}",
                color = SgTextMain,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Role Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("role_editor_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Badge Color", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ROLE_BADGE_COLORS.forEach { hex ->
                        val c = parseHexColor(hex, SgPrimaryBlue)
                        val active = hex.equals(selectedColor, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) {
                                Icon(Icons.Default.Check, contentDescription = "Selected color", tint = Color(0xFF001423), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Read-Only Role", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                        Text("Display RO badge and restrict write expectations.", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                    }
                    Switch(checked = readOnly, onCheckedChange = { readOnly = it })
                }
                HorizontalDivider(color = SgBorder)
                Text("Permissions (${selectedPerms.size} selected)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue)
                grouped.forEach { (groupName, defs) ->
                    Text(groupName.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgTextSecondary)
                    defs.forEach { def ->
                        val checked = def.key in selectedPerms
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (checked) selectedPerms.remove(def.key) else selectedPerms.add(def.key)
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (it) {
                                        if (def.key !in selectedPerms) selectedPerms.add(def.key)
                                    } else {
                                        selectedPerms.remove(def.key)
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = SgPrimaryBlue, checkmarkColor = Color(0xFF001423))
                            )
                            Column(Modifier.weight(1f)) {
                                Text(def.label, style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                                Text(def.key, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = SgTextSecondary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), description.trim(), selectedPerms.toList(), selectedColor, readOnly) },
                enabled = name.trim().length >= 2 && selectedPerms.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("role_editor_save_button")
            ) {
                Text(if (existing == null) "Create Role" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel", color = SgTextSecondary)
            }
        }
    )
}
