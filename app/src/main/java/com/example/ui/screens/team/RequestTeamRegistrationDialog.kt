package com.example.ui.screens.team

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.TeamRegistrationPolicy
import com.example.data.model.TournamentDoc
import com.example.ui.screens.admin.AdminStatusPill
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow

/**
 * Reusable global team registration dialog for Tournament Organisers (Module 8).
 * Prevents duplicate team profiles by searching the central `/teams` database first
 * and sending an owner-approval request (with optional security code).
 */
@Composable
fun RequestTeamRegistrationDialog(
    tournament: TournamentDoc,
    globalTeams: List<GlobalTeamDoc>,
    alreadyRegisteredTeamIds: Set<String>,
    onDismiss: () -> Unit,
    onSubmitRequest: (team: GlobalTeamDoc, message: String, code: String) -> Unit,
    onRequestNewTeamFallback: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var pickedTeam by remember { mutableStateOf<GlobalTeamDoc?>(null) }
    var message by remember { mutableStateOf("") }
    var securityCode by remember { mutableStateOf("") }

    val filtered = remember(globalTeams, query, alreadyRegisteredTeamIds) {
        val q = query.trim().lowercase()
        globalTeams.filter { t ->
            t.id !in alreadyRegisteredTeamIds &&
                (q.isBlank() || t.name.lowercase().contains(q) || t.country.lowercase().contains(q) || t.shortName.lowercase().contains(q))
        }.take(20)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (pickedTeam == null) "Select Existing Team" else "Request Authorization") },
        text = {
            if (pickedTeam == null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Always reuse existing global teams so career stats and identities stay connected across tournaments.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SgTextSecondary
                    )
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Search global team name or country") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("req_reg_search_input")
                    )
                    LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filtered, key = { it.id }) { t ->
                            val policy = TeamRegistrationPolicy.fromRaw(t.registrationPolicy)
                            Surface(
                                onClick = { pickedTeam = t },
                                color = Color(0xFF141C2B),
                                border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.25f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(t.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                        Text("${t.country} · ${t.category}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                                    }
                                    AdminStatusPill(
                                        when (policy) {
                                            TeamRegistrationPolicy.CODE_REQUIRED -> "CODE"
                                            TeamRegistrationPolicy.OPEN -> "OPEN"
                                            else -> "APPROVAL"
                                        },
                                        if (policy == TeamRegistrationPolicy.OPEN) SgSuccessGreen else SgWarningYellow
                                    )
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onRequestNewTeamFallback()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Team Not Listed? Request New Global Team") }
                }
            } else {
                val t = pickedTeam!!
                val policy = TeamRegistrationPolicy.fromRaw(t.registrationPolicy)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${t.name} -> ${tournament.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                    Text("Policy: ${policy.label}. ${policy.description}", style = MaterialTheme.typography.bodySmall, color = SgWarningYellow)
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Invitation Message to Team Owner") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (policy == TeamRegistrationPolicy.CODE_REQUIRED) {
                        OutlinedTextField(
                            value = securityCode,
                            onValueChange = { securityCode = it },
                            label = { Text("Team Security Code (SG-XXXX-XXXX-XXXX)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("req_reg_code_input")
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (pickedTeam != null) {
                Button(
                    onClick = {
                        onSubmitRequest(pickedTeam!!, message, securityCode)
                        onDismiss()
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("req_reg_submit_btn")
                ) { Text("Send Request") }
            }
        },
        dismissButton = {
            TextButton(
                onClick = { if (pickedTeam != null) pickedTeam = null else onDismiss() },
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(if (pickedTeam != null) "Back" else "Cancel") }
        }
    )
}
