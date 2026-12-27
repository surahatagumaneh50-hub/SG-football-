package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.data.model.CountryDoc
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.UserPreferencesDoc
import com.example.ui.theme.SgBgMain
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyFootballPreferencesCard(
    userPreferences: UserPreferencesDoc?,
    countries: List<CountryDoc>,
    globalTeams: List<GlobalTeamDoc>,
    globalPlayers: List<GlobalPlayerDoc>,
    onEditStep: (Int) -> Unit,
    onResetPreferences: () -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmReset by remember { mutableStateOf(false) }

    val favCountries = remember(countries, userPreferences?.favoriteCountryIds) {
        val ids = userPreferences?.favoriteCountryIds.orEmpty()
        ids.mapNotNull { id -> countries.firstOrNull { it.effectiveId == id } }
    }
    val favTeams = remember(globalTeams, userPreferences?.favoriteTeamIds) {
        val ids = userPreferences?.favoriteTeamIds.orEmpty()
        ids.mapNotNull { id -> globalTeams.firstOrNull { it.id == id } }
    }
    val favPlayers = remember(globalPlayers, userPreferences?.favoritePlayerIds) {
        val ids = userPreferences?.favoritePlayerIds.orEmpty()
        ids.mapNotNull { id -> globalPlayers.firstOrNull { it.id == id } }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset Football Preferences?") },
            text = { Text("This clears your favourite countries, teams and players and lets you re-run the onboarding setup.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmReset = false
                        onResetPreferences()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed, contentColor = Color.White)
                ) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } }
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth().testTag("my_football_preferences_card")
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("MY FOOTBALL PREFERENCES", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = SgPrimaryBlue)
                }
            }

            // Countries row
            PrefSubsectionRow(
                icon = Icons.Default.Flag,
                label = "Countries (${favCountries.size}/${UserPreferencesDoc.MAX_FAVORITE_COUNTRIES})",
                onEdit = { onEditStep(0) }
            ) {
                if (favCountries.isEmpty()) {
                    Text("None selected", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        favCountries.forEach { c ->
                            Surface(shape = RoundedCornerShape(8.dp), color = SgBgSecondary, border = BorderStroke(1.dp, SgBorder)) {
                                Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    CountryFlagBadge(c.name, c.countryCode, c.flagUrl, size = 16.dp)
                                    Text(c.name, style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            // Teams row
            PrefSubsectionRow(
                icon = Icons.Default.Groups,
                label = "Teams (${favTeams.size})",
                onEdit = { onEditStep(1) }
            ) {
                if (favTeams.isEmpty()) {
                    Text("None selected", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        favTeams.take(8).forEach { t ->
                            Surface(shape = RoundedCornerShape(8.dp), color = SgBgSecondary, border = BorderStroke(1.dp, SgBorder)) {
                                Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    AssociationOrTeamLogo(t.name, t.shortName, t.logoUrl, t.primaryColorHex, size = 16.dp)
                                    Text(t.shortName.ifBlank { t.name }, style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            // Players row
            PrefSubsectionRow(
                icon = Icons.Default.Person,
                label = "Players (${favPlayers.size})",
                onEdit = { onEditStep(2) }
            ) {
                if (favPlayers.isEmpty()) {
                    Text("None selected", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        favPlayers.take(8).forEach { p ->
                            Surface(shape = RoundedCornerShape(8.dp), color = SgBgSecondary, border = BorderStroke(1.dp, SgBorder)) {
                                Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    PlayerAvatarOrDefault(p.fullName, p.photoUrl, size = 16.dp)
                                    Text(p.fullName, style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onEditStep(0) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = SgBgMain),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("edit_football_preferences_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Update Preferences", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { confirmReset = true },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SgLiveRed.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SgLiveRed),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("reset_onboarding_button")
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset")
                }
            }
        }
    }
}

@Composable
private fun PrefSubsectionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onEdit: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = SgSecondaryBlue, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
            }
            TextButton(onClick = onEdit) {
                Text("Edit", color = SgSecondaryBlue, style = MaterialTheme.typography.labelMedium)
            }
        }
        content()
    }
}
