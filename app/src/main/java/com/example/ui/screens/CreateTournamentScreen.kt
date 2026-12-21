package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.data.model.TournamentFormat
import com.example.data.model.TournamentStatus
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue

@Composable
fun CreateTournamentScreen(
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmit: (
        name: String,
        shortCode: String,
        description: String,
        country: String,
        location: String,
        season: String,
        startDate: String,
        endDate: String,
        registrationDeadline: String,
        format: String,
        status: String,
        visibility: String,
        registrationMode: String,
        maxTeams: Int,
        groupCount: Int,
        winPoints: Int,
        drawPoints: Int,
        lossPoints: Int,
        matchDurationMinutes: Int,
        doubleRoundRobin: Boolean,
        rulesText: String,
        sponsorName: String
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    var name by remember { mutableStateOf("") }
    var shortCode by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("International") }
    var location by remember { mutableStateOf("") }
    var season by remember { mutableStateOf("2026/27") }
    var startDate by remember { mutableStateOf("2027-01-15") }
    var endDate by remember { mutableStateOf("2027-05-20") }
    var regDeadline by remember { mutableStateOf("2027-01-10") }
    var selectedFormat by remember { mutableStateOf(TournamentFormat.LEAGUE) }
    var visibility by remember { mutableStateOf("PUBLIC") }
    var registrationMode by remember { mutableStateOf("AUTOMATIC") }
    var maxTeamsText by remember { mutableStateOf("8") }
    var groupCountText by remember { mutableStateOf("2") }
    var winPtsText by remember { mutableStateOf("3") }
    var drawPtsText by remember { mutableStateOf("1") }
    var lossPtsText by remember { mutableStateOf("0") }
    var matchDurationText by remember { mutableStateOf("90") }
    var doubleRoundRobin by remember { mutableStateOf(true) }
    var rulesText by remember { mutableStateOf("Standard FIFA Laws of the Game. Tie-breaker: Points, Goal Difference, Goals Scored.") }
    var sponsorName by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun submitWithStatus(status: TournamentStatus) {
        if (name.trim().length < 2) {
            errorText = "Please enter a tournament name (at least 2 characters)."
            return
        }
        errorText = null
        onSubmit(
            name, shortCode.ifBlank { name.take(4).uppercase() }, description, country, location, season,
            startDate, endDate, regDeadline, selectedFormat.name, status.name, visibility, registrationMode,
            (maxTeamsText.toIntOrNull() ?: 8).coerceIn(2, 64),
            (groupCountText.toIntOrNull() ?: 2).coerceIn(1, 16),
            (winPtsText.toIntOrNull() ?: 3).coerceIn(1, 5),
            (drawPtsText.toIntOrNull() ?: 1).coerceIn(0, 3),
            (lossPtsText.toIntOrNull() ?: 0).coerceIn(0, 2),
            (matchDurationText.toIntOrNull() ?: 90).coerceIn(20, 120),
            doubleRoundRobin, rulesText, sponsorName
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text("Create Tournament", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (errorText != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SgLiveRed.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SgLiveRed.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(errorText ?: "", color = Color.White, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Tournament Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tournament_name_input")
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = shortCode, onValueChange = { shortCode = it.take(12) },
                        label = { Text("Short Code") },
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = season, onValueChange = { season = it.take(24) },
                        label = { Text("Season") },
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = description, onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2, maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Competition Format Picker (All 7 Formats)
            item {
                Text("Competition Format", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TournamentFormat.entries.forEach { fmt ->
                        val selected = selectedFormat == fmt
                        Surface(
                            onClick = { selectedFormat = fmt },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) SgPrimaryBlue.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) SgPrimaryBlue else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth().testTag("format_${fmt.name.lowercase()}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(fmt.title, style = MaterialTheme.typography.titleSmall, color = if (selected) SgPrimaryBlue else MaterialTheme.colorScheme.onSurface)
                                Text(fmt.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("City / Location") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Start Date") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text("End Date") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
            item {
                OutlinedTextField(value = regDeadline, onValueChange = { regDeadline = it }, label = { Text("Registration Deadline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }

            // Structure & Points
            item {
                Text("Teams, Groups & Points System", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = maxTeamsText, onValueChange = { maxTeamsText = it }, label = { Text("Teams") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = groupCountText, onValueChange = { groupCountText = it }, label = { Text("Groups") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = matchDurationText, onValueChange = { matchDurationText = it }, label = { Text("Min") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = winPtsText, onValueChange = { winPtsText = it }, label = { Text("Win Pts") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = drawPtsText, onValueChange = { drawPtsText = it }, label = { Text("Draw Pts") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = lossPtsText, onValueChange = { lossPtsText = it }, label = { Text("Loss Pts") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Home & Away (Double Round-Robin)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("Generate return fixtures automatically", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = doubleRoundRobin, onCheckedChange = { doubleRoundRobin = it })
                }
            }

            item {
                Text("Visibility & Registration", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = visibility == "PUBLIC", onClick = { visibility = "PUBLIC" }, label = { Text("Public") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423)))
                    FilterChip(selected = visibility == "PRIVATE", onClick = { visibility = "PRIVATE" }, label = { Text("Private") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423)))
                    FilterChip(selected = registrationMode == "AUTOMATIC", onClick = { registrationMode = "AUTOMATIC" }, label = { Text("Auto Reg") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423)))
                    FilterChip(selected = registrationMode == "MANUAL", onClick = { registrationMode = "MANUAL" }, label = { Text("Manual Reg") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423)))
                }
            }

            item {
                OutlinedTextField(value = sponsorName, onValueChange = { sponsorName = it }, label = { Text("Official Sponsor (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            item {
                OutlinedTextField(value = rulesText, onValueChange = { rulesText = it }, label = { Text("Tournament Rules") }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth())
            }

            item {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { submitWithStatus(TournamentStatus.DRAFT) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(52.dp).testTag("save_draft_button")
                    ) {
                        Text("Save Draft")
                    }
                    Button(
                        onClick = { submitWithStatus(TournamentStatus.PUBLISHED) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                        modifier = Modifier.weight(1.4f).height(52.dp).testTag("publish_tournament_button")
                    ) {
                        if (isBusy) CircularProgressIndicator(Modifier.height(20.dp).width(20.dp), color = Color(0xFF001423), strokeWidth = 2.dp)
                        else Text("Publish Tournament", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
