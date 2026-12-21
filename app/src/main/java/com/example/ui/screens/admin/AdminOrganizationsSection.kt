package com.example.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CreatorProfileDoc
import com.example.data.model.OrganizationDoc
import com.example.data.model.OrganizationType
import com.example.data.model.TournamentDoc
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow

@Composable
fun AdminOrganizationsSection(
    organizations: List<OrganizationDoc>,
    creators: List<CreatorProfileDoc>,
    tournaments: List<TournamentDoc>,
    searchQuery: String,
    onSetOrgStatus: (OrganizationDoc, status: String, verificationStatus: String?) -> Unit
) {
    val q = searchQuery.trim().lowercase()
    val filtered = organizations.filter {
        q.isBlank() || it.name.lowercase().contains(q) || it.username.lowercase().contains(q) || it.country.lowercase().contains(q)
    }

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AdminSectionHeader(
                title = "Organizations & Creators",
                subtitle = "${organizations.size} organizations · ${creators.size} registered creators"
            )
        }
        if (filtered.isEmpty()) {
            item {
                AdminCard {
                    Text("No organizations registered yet.", color = SgTextSecondary)
                }
            }
        } else {
            items(filtered, key = { it.id }) { org ->
                val tCount = tournaments.count { it.organizationId == org.id }
                AdminCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(org.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                            Text("/organization/${org.username} · ${OrganizationType.fromRaw(org.orgType).label}", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                            Text("Owner: ${org.ownerId.take(10)}… · $tCount tournaments · ${org.followerCount} followers", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AdminStatusPill(org.status, if (org.status == "ACTIVE") SgSuccessGreen else SgLiveRed)
                            AdminStatusPill(org.verificationStatus, if (org.verificationStatus == "VERIFIED") SgPrimaryBlue else SgWarningYellow)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (org.verificationStatus != "VERIFIED") {
                            Button(onClick = { onSetOrgStatus(org, org.status, "VERIFIED") }) { Text("Verify") }
                        }
                        if (org.verificationStatus == "PENDING") {
                            OutlinedButton(onClick = { onSetOrgStatus(org, org.status, "REJECTED") }) { Text("Reject") }
                        }
                        if (org.status == "ACTIVE") {
                            TextButton(onClick = { onSetOrgStatus(org, "SUSPENDED", null) }) { Text("Suspend", color = SgLiveRed) }
                        } else {
                            TextButton(onClick = { onSetOrgStatus(org, "ACTIVE", null) }) { Text("Reactivate", color = SgSuccessGreen) }
                        }
                    }
                }
            }
        }
        if (creators.isNotEmpty()) {
            item {
                Text("Creator Accounts (${creators.size})", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue, modifier = Modifier.padding(top = 6.dp))
            }
            items(creators, key = { it.userId }) { c ->
                AdminCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${c.fullName} (@${c.username})", style = MaterialTheme.typography.titleSmall, color = SgTextMain)
                            Text("${c.email} · ${c.country}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                        }
                        AdminStatusPill(c.status, if (c.status == "ACTIVE") SgSuccessGreen else SgLiveRed)
                    }
                }
            }
        }
    }
}
