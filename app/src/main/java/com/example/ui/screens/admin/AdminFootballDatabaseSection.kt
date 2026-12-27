package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminNavSection
import com.example.data.model.CountryDoc
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.PlatformAuditLogDoc
import com.example.data.remote.CountryDraft
import com.example.ui.components.AssociationOrTeamLogo
import com.example.ui.components.CountryFlagBadge
import com.example.ui.theme.SgBgMain
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDbOverviewSection(
    countries: List<CountryDoc>,
    globalTeams: List<GlobalTeamDoc>,
    globalPlayers: List<GlobalPlayerDoc>,
    auditLogs: List<PlatformAuditLogDoc>,
    onNavigate: (AdminNavSection) -> Unit
) {
    val activeCountries = countries.count { it.isActive }
    val clubTeams = globalTeams.count { !it.isNationalTeam }
    val nationalTeams = globalTeams.count { it.isNationalTeam }
    val activePlayers = globalPlayers.count { it.isActiveForOnboarding }
    val inactivePlayers = globalPlayers.size - activePlayers
    val dbLogs = remember(auditLogs) {
        auditLogs.filter {
            val e = it.entityType.uppercase(Locale.US)
            e.contains("COUNTRY") || e.contains("TEAM") || e.contains("PLAYER")
        }.take(12)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Football Database Overview",
                subtitle = "Unified global registry powering onboarding, profiles, tournaments, and personalization."
            )
        }
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminKpiCard(
                    label = "Countries ($activeCountries active)",
                    value = "${countries.size}",
                    accent = SgWarningYellow,
                    icon = Icons.Default.Flag,
                    modifier = Modifier.fillMaxWidth(0.48f),
                    onClick = { onNavigate(AdminNavSection.DB_COUNTRIES) }
                )
                AdminKpiCard(
                    label = "Global Teams",
                    value = "${globalTeams.size}",
                    accent = SgPrimaryBlue,
                    icon = Icons.Default.Groups,
                    modifier = Modifier.fillMaxWidth(0.48f),
                    onClick = { onNavigate(AdminNavSection.DB_TEAMS) }
                )
                AdminKpiCard(
                    label = "Clubs / National",
                    value = "$clubTeams / $nationalTeams",
                    accent = SgSecondaryBlue,
                    icon = Icons.Default.Groups,
                    modifier = Modifier.fillMaxWidth(0.48f),
                    onClick = { onNavigate(AdminNavSection.DB_TEAMS) }
                )
                AdminKpiCard(
                    label = "Players ($activePlayers act / $inactivePlayers inact)",
                    value = "${globalPlayers.size}",
                    accent = SgSuccessGreen,
                    icon = Icons.Default.Person,
                    modifier = Modifier.fillMaxWidth(0.48f),
                    onClick = { onNavigate(AdminNavSection.DB_PLAYERS) }
                )
            }
        }
        item {
            AdminCard(borderColor = SgPrimaryBlue.copy(alpha = 0.4f)) {
                Text(
                    "Quick Actions",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = SgTextMain
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onNavigate(AdminNavSection.DB_COUNTRIES) },
                        colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = SgBgMain),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("db_quick_add_country")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ADD COUNTRY")
                    }
                    OutlinedButton(
                        onClick = { onNavigate(AdminNavSection.DB_TEAMS) },
                        border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.6f)),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("db_quick_add_team")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ADD TEAM")
                    }
                    OutlinedButton(
                        onClick = { onNavigate(AdminNavSection.DB_PLAYERS) },
                        border = BorderStroke(1.dp, SgSuccessGreen.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SgSuccessGreen),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("db_quick_add_player")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ADD PLAYER")
                    }
                }
            }
        }
        item {
            AdminCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.History, contentDescription = null, tint = SgSecondaryBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Recent Database Activity",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = SgTextMain
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (dbLogs.isEmpty()) {
                    Text(
                        "No recent country, team, or player edits recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SgTextSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        dbLogs.forEach { log ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SgBgSecondary,
                                border = BorderStroke(1.dp, SgBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            log.action.ifBlank { log.entityType },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = SgSecondaryBlue
                                        )
                                        AdminStatusPill(log.entityType.ifBlank { "DB" }, SgPrimaryBlue)
                                    }
                                    if (log.newValue.isNotBlank()) {
                                        Text(
                                            log.newValue,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SgTextMain,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        "By ${log.actorName.ifBlank { log.actorEmail.ifBlank { "Admin" } }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SgTextSecondary
                                    )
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
fun AdminCountriesSection(
    countries: List<CountryDoc>,
    globalTeams: List<GlobalTeamDoc>,
    globalPlayers: List<GlobalPlayerDoc>,
    isBusy: Boolean,
    isUploading: Boolean,
    onUploadAsset: (folder: String, entityId: String, uri: Uri, onUrl: (String) -> Unit) -> Unit,
    onSaveCountry: (CountryDraft, onSaved: () -> Unit) -> Unit,
    onSetStatus: (CountryDoc, String) -> Unit,
    onDeleteCountry: (CountryDoc) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var editingCountry by remember { mutableStateOf<CountryDoc?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CountryDoc?>(null) }

    val filtered = remember(countries, search, statusFilter) {
        countries.filter { c ->
            val matchStatus = when (statusFilter) {
                "ACTIVE" -> c.isActive
                "INACTIVE" -> !c.isActive
                else -> true
            }
            val q = search.trim()
            val matchQuery = q.isBlank() ||
                c.name.contains(q, true) ||
                c.countryCode.contains(q, true) ||
                c.fifaCode.contains(q, true)
            matchStatus && matchQuery
        }
    }

    if (showCreateDialog || editingCountry != null) {
        CountryEditorDialog(
            existing = editingCountry,
            isBusy = isBusy,
            isUploading = isUploading,
            onUploadAsset = onUploadAsset,
            onDismiss = {
                showCreateDialog = false
                editingCountry = null
            },
            onSave = { draft ->
                onSaveCountry(draft) {
                    showCreateDialog = false
                    editingCountry = null
                }
            }
        )
    }

    pendingDelete?.let { c ->
        val teamRefs = globalTeams.count {
            it.countryId == c.effectiveId || it.country.equals(c.name, ignoreCase = true)
        }
        val playerRefs = globalPlayers.count {
            it.nationalityCountryId == c.effectiveId || it.nationality.equals(c.name, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete ${c.name}?") },
            text = {
                Text(
                    if (teamRefs > 0 || playerRefs > 0) {
                        "${c.name} is referenced by $teamRefs team(s) and $playerRefs player(s). Safe delete will refuse deletion — deactivate it instead to hide from onboarding."
                    } else {
                        "This removes ${c.name} from the global Countries database."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCountry(c)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed, contentColor = Color.White)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Countries (${countries.size})",
                subtitle = "Only ACTIVE countries appear in user onboarding & favourites.",
                trailing = {
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = SgBgMain),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_add_country_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            )
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search country name, ISO or FIFA code…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "ACTIVE", "INACTIVE")) { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SgPrimaryBlue,
                            selectedLabelColor = SgBgMain
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                AdminCard {
                    Text(
                        "No countries match your filter. Tap Add to create one (e.g., Spain, Brazil, The Gambia, England).",
                        style = MaterialTheme.typography.bodySmall,
                        color = SgTextSecondary
                    )
                }
            }
        } else {
            items(filtered, key = { it.effectiveId }) { country ->
                val teamCount = globalTeams.count {
                    it.countryId == country.effectiveId || it.country.equals(country.name, ignoreCase = true)
                }
                val playerCount = globalPlayers.count {
                    it.nationalityCountryId == country.effectiveId || it.nationality.equals(country.name, ignoreCase = true)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SgBgSecondary,
                    border = BorderStroke(1.dp, if (country.isActive) SgBorder else SgWarningYellow.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CountryFlagBadge(country.name, country.countryCode, country.flagUrl, size = 36.dp)
                        if (country.associationLogoUrl.isNotBlank()) {
                            AssociationOrTeamLogo(country.name, country.fifaCode.ifBlank { country.countryCode }, country.associationLogoUrl, "#00A8FF", size = 30.dp)
                        }
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(country.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                AdminStatusPill(country.status.uppercase(Locale.US), if (country.isActive) SgSuccessGreen else SgWarningYellow)
                            }
                            Text(
                                "${country.countryCode.ifBlank { "—" }} · FIFA ${country.fifaCode.ifBlank { "—" }} · $teamCount teams · $playerCount players",
                                style = MaterialTheme.typography.labelSmall,
                                color = SgTextSecondary
                            )
                        }
                        IconButton(onClick = { editingCountry = country }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit country", tint = SgSecondaryBlue)
                        }
                        IconButton(onClick = { onSetStatus(country, if (country.isActive) "INACTIVE" else "ACTIVE") }) {
                            Icon(
                                if (country.isActive) Icons.Default.PauseCircle else Icons.Default.CheckCircle,
                                contentDescription = if (country.isActive) "Deactivate" else "Activate",
                                tint = if (country.isActive) SgWarningYellow else SgSuccessGreen
                            )
                        }
                        IconButton(onClick = { pendingDelete = country }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete country", tint = SgLiveRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CountryEditorDialog(
    existing: CountryDoc?,
    isBusy: Boolean,
    isUploading: Boolean,
    onUploadAsset: (folder: String, entityId: String, uri: Uri, onUrl: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (CountryDraft) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var officialName by remember(existing) { mutableStateOf(existing?.officialName.orEmpty()) }
    var countryCode by remember(existing) { mutableStateOf(existing?.countryCode.orEmpty()) }
    var fifaCode by remember(existing) { mutableStateOf(existing?.fifaCode.orEmpty()) }
    var flagUrl by remember(existing) { mutableStateOf(existing?.flagUrl.orEmpty()) }
    var assocUrl by remember(existing) { mutableStateOf(existing?.associationLogoUrl.orEmpty()) }
    var status by remember(existing) { mutableStateOf(existing?.status?.ifBlank { "ACTIVE" } ?: "ACTIVE") }

    val entityKey = remember(existing) { existing?.effectiveId?.ifBlank { "new_country" } ?: "new_country" }
    val flagPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUploadAsset("countries/flags", entityKey, uri) { flagUrl = it }
    }
    val assocPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUploadAsset("countries/associations", entityKey, uri) { assocUrl = it }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Country" else "Edit ${existing.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Country Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = officialName, onValueChange = { officialName = it }, label = { Text("Official Name / FA") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = countryCode, onValueChange = { countryCode = it.uppercase(Locale.US).take(4) }, label = { Text("ISO Code *") }, placeholder = { Text("ES") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fifaCode, onValueChange = { fifaCode = it.uppercase(Locale.US).take(4) }, label = { Text("FIFA Code") }, placeholder = { Text("ESP") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CountryFlagBadge(name.ifBlank { "?" }, countryCode, flagUrl, size = 34.dp)
                    OutlinedButton(
                        onClick = { flagPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !isUploading,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Upload Flag")
                    }
                }
                OutlinedTextField(value = flagUrl, onValueChange = { flagUrl = it }, label = { Text("Flag Image URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssociationOrTeamLogo(name.ifBlank { "?" }, fifaCode.ifBlank { countryCode }, assocUrl, "#00A8FF", size = 34.dp)
                    OutlinedButton(
                        onClick = { assocPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !isUploading,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Upload FA Logo")
                    }
                }
                OutlinedTextField(value = assocUrl, onValueChange = { assocUrl = it }, label = { Text("Association Logo URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ACTIVE", "INACTIVE").forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st) }
                        )
                    }
                }
                if (isUploading) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = SgPrimaryBlue)
                        Text("Uploading image…", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && !isUploading && name.isNotBlank() && countryCode.isNotBlank(),
                onClick = {
                    onSave(
                        CountryDraft(
                            id = existing?.effectiveId.orEmpty(),
                            name = name.trim(),
                            officialName = officialName.trim(),
                            countryCode = countryCode.trim().uppercase(Locale.US),
                            fifaCode = fifaCode.trim().uppercase(Locale.US),
                            flagUrl = flagUrl.trim(),
                            associationLogoUrl = assocUrl.trim(),
                            status = status
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = SgBgMain)
            ) { Text(if (existing == null) "Create" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
