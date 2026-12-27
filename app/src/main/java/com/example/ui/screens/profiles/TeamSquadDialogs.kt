package com.example.ui.screens.profiles

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.DetailedPosition
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.PreferredFoot
import com.example.data.model.TeamPlayerLinkDoc
import com.example.ui.components.MultiPositionPickerGrid
import com.example.ui.components.PlayerPortraitAvatar
import com.example.ui.components.ProfileImagePickerField
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary

@Composable
fun RegisterNewPlayerDialog(
    team: GlobalTeamDoc,
    isUploading: Boolean,
    onPickUpload: (Uri, (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onCreate: (
        fullName: String,
        nationality: String,
        primaryPosition: String,
        secondaryPositions: List<String>,
        shirtNumber: Int,
        dob: String,
        heightCm: Int,
        preferredFoot: String,
        photoUrl: String,
        bio: String
    ) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var nationality by remember { mutableStateOf(team.country) }
    var shirtText by remember { mutableStateOf("10") }
    var dob by remember { mutableStateOf("2002-01-15") }
    var heightText by remember { mutableStateOf("") }
    var preferredFoot by remember { mutableStateOf(PreferredFoot.RIGHT.name) }
    var primaryPosition by remember { mutableStateOf(DetailedPosition.CM.code) }
    var secondaryPositions by remember { mutableStateOf<List<String>>(emptyList()) }
    var photoUrl by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SgBgSecondary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = SgPrimaryBlue)
                Spacer(Modifier.width(8.dp))
                Text("Register New Player", color = SgTextMain, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.heightIn(max = 460.dp)
            ) {
                item {
                    ProfileImagePickerField(
                        label = "Player Photo",
                        currentUrl = photoUrl,
                        isUploading = isUploading,
                        onPickUri = { uri -> onPickUpload(uri) { uploaded -> photoUrl = uploaded } },
                        onUrlChange = { photoUrl = it },
                        isBanner = false,
                        testTagPrefix = "new_player_photo"
                    )
                }
                item {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_player_name_input")
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = nationality,
                            onValueChange = { nationality = it },
                            label = { Text("Nationality") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = shirtText,
                            onValueChange = { shirtText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Shirt #") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(86.dp)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dob,
                            onValueChange = { dob = it },
                            label = { Text("DOB (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Height cm") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(96.dp)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PreferredFoot.entries.forEach { f ->
                            FilterChip(selected = preferredFoot == f.name, onClick = { preferredFoot = f.name }, label = { Text(f.label) })
                        }
                    }
                }
                item {
                    MultiPositionPickerGrid(
                        primaryPosition = primaryPosition,
                        secondaryPositions = secondaryPositions,
                        onSelectPrimary = { code ->
                            primaryPosition = code
                            secondaryPositions = secondaryPositions.filterNot { it.equals(code, true) }
                        },
                        onToggleSecondary = { code ->
                            secondaryPositions = if (secondaryPositions.any { it.equals(code, true) }) {
                                secondaryPositions.filterNot { it.equals(code, true) }
                            } else secondaryPositions + code
                        }
                    )
                }
                item {
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Short Biography") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        fullName.trim(),
                        nationality.trim(),
                        primaryPosition,
                        secondaryPositions,
                        shirtText.toIntOrNull()?.coerceIn(1, 99) ?: 10,
                        dob.trim(),
                        heightText.toIntOrNull() ?: 0,
                        preferredFoot,
                        photoUrl.trim(),
                        bio.trim()
                    )
                },
                enabled = fullName.trim().length >= 2 && !isUploading,
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                modifier = Modifier.testTag("confirm_register_player_button")
            ) {
                Text("Register")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = SgTextSecondary) } }
    )
}

@Composable
fun AddExistingPlayerDialog(
    allGlobalPlayers: List<GlobalPlayerDoc>,
    currentSquadPlayerIds: Set<String>,
    onDismiss: () -> Unit,
    onAdd: (player: GlobalPlayerDoc, shirtNumber: Int, position: String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val candidates = remember(allGlobalPlayers, currentSquadPlayerIds, query) {
        allGlobalPlayers.filter { p ->
            p.id !in currentSquadPlayerIds &&
                (query.isBlank() || p.fullName.contains(query, ignoreCase = true) || p.nationality.contains(query, ignoreCase = true))
        }
    }
    var selected by remember { mutableStateOf<GlobalPlayerDoc?>(null) }
    var shirtText by remember { mutableStateOf("10") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SgBgSecondary,
        title = { Text("Add Existing Player", color = SgTextMain, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search global players") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (candidates.isEmpty()) {
                    Text("No matching unlinked players found.", color = SgTextSecondary, style = MaterialTheme.typography.bodySmall)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f, fill = false)) {
                        items(candidates.take(25), key = { it.id }) { p ->
                            val isSel = selected?.id == p.id
                            Surface(
                                onClick = {
                                    selected = p
                                    shirtText = p.shirtNumber.coerceIn(1, 99).toString()
                                },
                                color = if (isSel) SgPrimaryBlue.copy(alpha = 0.2f) else SgCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (isSel) SgPrimaryBlue else SgBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    PlayerPortraitAvatar(p.fullName, p.photoUrl, p.shirtNumber, size = 36.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(p.fullName, color = SgTextMain, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text("${p.effectivePrimaryPosition()} · ${p.teamName.ifBlank { "Free Agent" }}", color = SgTextSecondary, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
                if (selected != null) {
                    OutlinedTextField(
                        value = shirtText,
                        onValueChange = { shirtText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Assign Shirt #") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            val pick = selected
            Button(
                onClick = {
                    if (pick != null) {
                        onAdd(pick, shirtText.toIntOrNull()?.coerceIn(1, 99) ?: 10, pick.effectivePrimaryPosition())
                    }
                },
                enabled = pick != null,
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423))
            ) {
                Text("Add to Squad")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = SgTextSecondary) } }
    )
}

@Composable
fun EditSquadMemberDialog(
    link: TeamPlayerLinkDoc,
    onDismiss: () -> Unit,
    onSave: (shirtNumber: Int, position: String, isCaptain: Boolean, isViceCaptain: Boolean) -> Unit,
    onRemove: () -> Unit,
    onTransfer: () -> Unit
) {
    var shirtText by remember { mutableStateOf(link.shirtNumber.toString()) }
    var position by remember { mutableStateOf(link.position.ifBlank { "CM" }) }
    var isCaptain by remember { mutableStateOf(link.isCaptain) }
    var isViceCaptain by remember { mutableStateOf(link.isViceCaptain) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SgBgSecondary,
        title = { Text("Manage ${link.playerName}", color = SgTextMain, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                item {
                    OutlinedTextField(
                        value = shirtText,
                        onValueChange = { shirtText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Shirt Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    MultiPositionPickerGrid(
                        primaryPosition = position,
                        secondaryPositions = emptyList(),
                        onSelectPrimary = { position = it },
                        onToggleSecondary = {}
                    )
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isCaptain, onCheckedChange = { isCaptain = it; if (it) isViceCaptain = false })
                        Text("Team Captain (C)", color = SgTextMain)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isViceCaptain, onCheckedChange = { isViceCaptain = it; if (it) isCaptain = false })
                        Text("Vice-Captain (VC)", color = SgTextMain)
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onTransfer) { Text("Transfer", color = SgPrimaryBlue) }
                        TextButton(onClick = onRemove) { Text("Remove from Squad", color = Color(0xFFFF304F)) }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(shirtText.toIntOrNull()?.coerceIn(1, 99) ?: 10, position, isCaptain, isViceCaptain) },
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423))
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = SgTextSecondary) } }
    )
}
