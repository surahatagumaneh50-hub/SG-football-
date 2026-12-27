package com.example.ui.screens.profiles

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.TeamCategory
import com.example.data.model.TeamStatus
import com.example.ui.components.ProfileImagePickerField
import com.example.ui.components.parseHexColor
import com.example.ui.theme.SgBgMain
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditTeamScreen(
    team: GlobalTeamDoc,
    isSaving: Boolean,
    isUploading: Boolean,
    onPickUpload: (folder: String, uri: Uri, onUrl: (String) -> Unit) -> Unit,
    onSave: (Map<String, Any>) -> Unit,
    onCancel: () -> Unit
) {
    BackHandler { onCancel() }
    var name by remember(team.id) { mutableStateOf(team.name) }
    var shortName by remember(team.id) { mutableStateOf(team.shortName) }
    var nickname by remember(team.id) { mutableStateOf(team.nickname) }
    var logoUrl by remember(team.id) { mutableStateOf(team.logoUrl) }
    var coverUrl by remember(team.id) { mutableStateOf(team.coverImageUrl) }
    var description by remember(team.id) { mutableStateOf(team.description) }
    var history by remember(team.id) { mutableStateOf(team.clubHistory) }
    var country by remember(team.id) { mutableStateOf(team.country) }
    var city by remember(team.id) { mutableStateOf(team.city) }
    var foundedText by remember(team.id) { mutableStateOf(if (team.foundedYear > 0) team.foundedYear.toString() else "") }
    var stadium by remember(team.id) { mutableStateOf(team.stadium) }
    var website by remember(team.id) { mutableStateOf(team.website) }
    var email by remember(team.id) { mutableStateOf(team.email) }
    var phone by remember(team.id) { mutableStateOf(team.contact) }
    var socialLinks by remember(team.id) { mutableStateOf(team.socialLinks) }
    var category by remember(team.id) { mutableStateOf(team.category.ifBlank { TeamCategory.SENIOR.name }) }
    var status by remember(team.id) { mutableStateOf(team.status.ifBlank { TeamStatus.ACTIVE.name }) }
    var primaryColorHex by remember(team.id) { mutableStateOf(team.primaryColorHex.ifBlank { "#00A8FF" }) }

    val colorSwatches = listOf("#00A8FF", "#075BCE", "#FF304F", "#00D26A", "#FFC928", "#7B2FF7", "#FF6B00", "#14B8A6")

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
                IconButton(onClick = onCancel, modifier = Modifier.testTag("edit_team_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cancel edit", tint = SgTextMain)
                }
                Text("Edit Team Profile", style = MaterialTheme.typography.titleLarge, color = SgTextMain, fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ProfileImagePickerField(
                    label = "Team Logo",
                    currentUrl = logoUrl,
                    isUploading = isUploading,
                    onPickUri = { uri -> onPickUpload("teams/${team.id}/logos", uri) { url -> logoUrl = url } },
                    onUrlChange = { logoUrl = it },
                    isBanner = false,
                    testTagPrefix = "team_logo"
                )
            }
            item {
                ProfileImagePickerField(
                    label = "Cover Image",
                    currentUrl = coverUrl,
                    isUploading = isUploading,
                    onPickUri = { uri -> onPickUpload("teams/${team.id}/covers", uri) { url -> coverUrl = url } },
                    onUrlChange = { coverUrl = it },
                    isBanner = true,
                    testTagPrefix = "team_cover"
                )
            }
            item {
                Surface(color = SgCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Identity", style = MaterialTheme.typography.titleSmall, color = SgTextMain, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Team Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("edit_team_name_input"))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = shortName, onValueChange = { shortName = it.take(4).uppercase() }, label = { Text("Code (3-4)") }, singleLine = true, modifier = Modifier.weight(0.4f))
                            OutlinedTextField(value = nickname, onValueChange = { nickname = it }, label = { Text("Nickname") }, singleLine = true, modifier = Modifier.weight(0.6f))
                        }
                        Text("Brand Accent Color", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            colorSwatches.forEach { hex ->
                                val selected = primaryColorHex.equals(hex, ignoreCase = true)
                                Surface(
                                    onClick = { primaryColorHex = hex },
                                    shape = CircleShape,
                                    color = parseHexColor(hex),
                                    border = if (selected) BorderStroke(2.5.dp, Color.White) else null,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    if (selected) Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(18.dp)) }
                                }
                            }
                        }
                        Text("Category", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TeamCategory.entries.forEach { c ->
                                FilterChip(
                                    selected = category.equals(c.name, true),
                                    onClick = { category = c.name },
                                    label = { Text(c.label) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue.copy(alpha = 0.22f), selectedLabelColor = SgPrimaryBlue)
                                )
                            }
                        }
                        Text("Status", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TeamStatus.entries.forEach { s ->
                                FilterChip(
                                    selected = status.equals(s.name, true),
                                    onClick = { status = s.name },
                                    label = { Text(s.label) }
                                )
                            }
                        }
                    }
                }
            }
            item {
                Surface(color = SgCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Location & Stadium", style = MaterialTheme.typography.titleSmall, color = SgTextMain, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = stadium, onValueChange = { stadium = it }, label = { Text("Home Stadium") }, singleLine = true, modifier = Modifier.weight(0.68f))
                            OutlinedTextField(
                                value = foundedText,
                                onValueChange = { foundedText = it.filter(Char::isDigit).take(4) },
                                label = { Text("Founded") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(0.32f)
                            )
                        }
                    }
                }
            }
            item {
                Surface(color = SgCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("About & Contact", style = MaterialTheme.typography.titleSmall, color = SgTextMain, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = history, onValueChange = { history = it }, label = { Text("Club History") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Website") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cancel_edit_team_button")
                ) {
                    Text("CANCEL", color = SgTextSecondary, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        onSave(
                            mapOf(
                                "name" to name.trim(),
                                "shortName" to shortName.trim().uppercase(),
                                "nickname" to nickname.trim(),
                                "logoUrl" to logoUrl.trim(),
                                "coverImageUrl" to coverUrl.trim(),
                                "description" to description.trim(),
                                "clubHistory" to history.trim(),
                                "country" to country.trim(),
                                "city" to city.trim(),
                                "foundedYear" to (foundedText.toLongOrNull() ?: 0L),
                                "stadium" to stadium.trim(),
                                "website" to website.trim(),
                                "email" to email.trim(),
                                "contact" to phone.trim(),
                                "socialLinks" to socialLinks.trim(),
                                "category" to category,
                                "status" to status,
                                "primaryColorHex" to primaryColorHex
                            )
                        )
                    },
                    enabled = name.trim().length >= 2 && !isSaving && !isUploading,
                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("save_team_changes_button")
                ) {
                    Text(if (isSaving) "SAVING…" else "SAVE CHANGES", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
