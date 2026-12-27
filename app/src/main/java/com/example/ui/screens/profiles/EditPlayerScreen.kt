package com.example.ui.screens.profiles

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.PlayerStatus
import com.example.data.model.PreferredFoot
import com.example.data.model.ProfileHelpers
import com.example.ui.components.MultiPositionPickerGrid
import com.example.ui.components.ProfileImagePickerField
import com.example.ui.theme.SgBgMain
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditPlayerScreen(
    player: GlobalPlayerDoc,
    isSaving: Boolean,
    isUploading: Boolean,
    onPickUpload: (folder: String, uri: Uri, onUrl: (String) -> Unit) -> Unit,
    onSave: (Map<String, Any>) -> Unit,
    onCancel: () -> Unit
) {
    BackHandler { onCancel() }
    var fullName by remember(player.id) { mutableStateOf(player.fullName) }
    var photoUrl by remember(player.id) { mutableStateOf(player.photoUrl) }
    var shirtText by remember(player.id) { mutableStateOf(player.shirtNumber.toString()) }
    var nationality by remember(player.id) { mutableStateOf(player.nationality) }
    var dob by remember(player.id) { mutableStateOf(player.dateOfBirth) }
    var primaryPosition by remember(player.id) { mutableStateOf(DetailedPosition.fromRaw(player.effectivePrimaryPosition()).code) }
    var secondaryPositions by remember(player.id) { mutableStateOf(player.secondaryPositions) }
    var heightText by remember(player.id) { mutableStateOf(if (player.heightCm > 0) player.heightCm.toString() else "") }
    var preferredFoot by remember(player.id) { mutableStateOf(player.preferredFoot.ifBlank { PreferredFoot.RIGHT.name }) }
    var status by remember(player.id) { mutableStateOf(player.status.ifBlank { PlayerStatus.ACTIVE.name }) }
    var bio by remember(player.id) { mutableStateOf(player.bio) }
    var socialLinks by remember(player.id) { mutableStateOf(player.socialLinks) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SgBgMain)
    ) {
        Surface(color = SgBgSecondary, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCancel, modifier = Modifier.testTag("edit_player_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cancel edit", tint = SgTextMain)
                }
                Text("Edit Player Profile", style = MaterialTheme.typography.titleLarge, color = SgTextMain, fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ProfileImagePickerField(
                    label = "Player Photo",
                    currentUrl = photoUrl,
                    isUploading = isUploading,
                    onPickUri = { uri -> onPickUpload("players/${player.id}/photos", uri) { url -> photoUrl = url } },
                    onUrlChange = { photoUrl = it },
                    isBanner = false,
                    testTagPrefix = "edit_player_photo"
                )
            }
            item {
                Surface(color = SgCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Identity & Physical", style = MaterialTheme.typography.titleSmall, color = SgTextMain, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("edit_player_name_input"))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = shirtText,
                                onValueChange = { shirtText = it.filter(Char::isDigit).take(2) },
                                label = { Text("Shirt #") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.width(86.dp)
                            )
                            OutlinedTextField(value = nationality, onValueChange = { nationality = it }, label = { Text("Nationality") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("DOB (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(
                                value = heightText,
                                onValueChange = { heightText = it.filter(Char::isDigit).take(3) },
                                label = { Text("Height cm") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.width(104.dp)
                            )
                        }
                        Text("Preferred Foot", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PreferredFoot.entries.forEach { f ->
                                FilterChip(selected = preferredFoot.equals(f.name, true), onClick = { preferredFoot = f.name }, label = { Text(f.label) })
                            }
                        }
                        Text("Player Status", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PlayerStatus.entries.forEach { s ->
                                FilterChip(selected = status.equals(s.name, true), onClick = { status = s.name }, label = { Text(s.label) })
                            }
                        }
                    }
                }
            }
            item {
                Surface(color = SgCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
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
                }
            }
            item {
                Surface(color = SgCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Biography & Links", style = MaterialTheme.typography.titleSmall, color = SgTextMain, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Biography") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = socialLinks, onValueChange = { socialLinks = it }, label = { Text("Social Media Links") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }

        Surface(color = SgBgSecondary, border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cancel_edit_player_button")
                ) {
                    Text("CANCEL", color = SgTextSecondary, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        val age = ProfileHelpers.calculateAgeFromDob(dob, player.age.toInt())
                        onSave(
                            mapOf(
                                "fullName" to fullName.trim(),
                                "photoUrl" to photoUrl.trim(),
                                "shirtNumber" to (shirtText.toLongOrNull()?.coerceIn(1L, 99L) ?: 10L),
                                "nationality" to nationality.trim(),
                                "dateOfBirth" to dob.trim(),
                                "age" to age.toLong(),
                                "primaryPosition" to primaryPosition,
                                "position" to primaryPosition,
                                "secondaryPositions" to secondaryPositions,
                                "heightCm" to (heightText.toLongOrNull() ?: 0L),
                                "preferredFoot" to preferredFoot,
                                "status" to status,
                                "bio" to bio.trim(),
                                "socialLinks" to socialLinks.trim()
                            )
                        )
                    },
                    enabled = fullName.trim().length >= 2 && !isSaving && !isUploading,
                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("save_player_changes_button")
                ) {
                    Text(if (isSaving) "SAVING…" else "SAVE CHANGES", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
