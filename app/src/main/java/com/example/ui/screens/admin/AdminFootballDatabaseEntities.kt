package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import com.example.data.model.CountryDoc
import com.example.data.model.DetailedPosition
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.TeamType
import com.example.data.remote.AdminPlayerDraft
import com.example.data.remote.AdminTeamDraft
import com.example.ui.components.AssociationOrTeamLogo
import com.example.ui.components.PlayerAvatarOrDefault
import com.example.ui.theme.SgBgMain
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow
import java.util.Locale

@Composable
fun AdminTeamsRegistrySection(
    countries: List<CountryDoc>,
    teams: List<GlobalTeamDoc>,
    players: List<GlobalPlayerDoc>,
    isBusy: Boolean,
    isUploading: Boolean,
    onUploadAsset: (folder: String, entityId: String, uri: Uri, onUrl: (String) -> Unit) -> Unit,
    onSaveTeam: (AdminTeamDraft, onSaved: () -> Unit) -> Unit,
    onSetTeamStatus: (GlobalTeamDoc, String) -> Unit,
    onOpenTeam: (String, String) -> Unit,
    onManageTeam: (GlobalTeamDoc) -> Unit = {}
) {
    var search by remember { mutableStateOf("") }
    var countryFilter by remember { mutableStateOf("ALL") }
    var typeFilter by remember { mutableStateOf("ALL") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var editingTeam by remember { mutableStateOf<GlobalTeamDoc?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    val filtered = remember(teams, search, countryFilter, typeFilter, statusFilter) {
        teams.filter { t ->
            val matchCountry = countryFilter == "ALL" ||
                t.countryId == countryFilter ||
                t.country.equals(countries.firstOrNull { it.effectiveId == countryFilter }?.name, true)
            val matchType = when (typeFilter) {
                "CLUB" -> !t.isNationalTeam
                "NATIONAL_TEAM" -> t.isNationalTeam
                else -> true
            }
            val matchStatus = when (statusFilter) {
                "ACTIVE" -> t.isActive
                "INACTIVE" -> !t.isActive
                else -> true
            }
            val q = search.trim()
            val matchQuery = q.isBlank() ||
                t.name.contains(q, true) ||
                t.shortName.contains(q, true) ||
                t.country.contains(q, true) ||
                t.city.contains(q, true)
            matchCountry && matchType && matchStatus && matchQuery
        }
    }

    if (showCreate || editingTeam != null) {
        TeamRegistryEditorDialog(
            existing = editingTeam,
            existingTeams = teams,
            countries = countries,
            isBusy = isBusy,
            isUploading = isUploading,
            onUploadAsset = onUploadAsset,
            onDismiss = {
                showCreate = false
                editingTeam = null
            },
            onSave = { draft ->
                onSaveTeam(draft) {
                    showCreate = false
                    editingTeam = null
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Teams Registry (${teams.size})",
                subtitle = "Global /teams collection reused by onboarding, tournaments, and profiles.",
                trailing = {
                    Button(
                        onClick = { showCreate = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = SgBgMain),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_add_db_team_button")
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
                placeholder = { Text("Search team name, city, or country…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("ALL" to "All Types", "CLUB" to "Clubs", "NATIONAL_TEAM" to "National Teams")) { (id, lbl) ->
                    FilterChip(
                        selected = typeFilter == id,
                        onClick = { typeFilter = id },
                        label = { Text(lbl) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = SgBgMain)
                    )
                }
                items(listOf("ALL" to "All Status", "ACTIVE" to "Active", "INACTIVE" to "Inactive")) { (id, lbl) ->
                    FilterChip(
                        selected = statusFilter == id,
                        onClick = { statusFilter = id },
                        label = { Text(lbl) }
                    )
                }
            }
            if (countries.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = countryFilter == "ALL",
                            onClick = { countryFilter = "ALL" },
                            label = { Text("All Countries") }
                        )
                    }
                    items(countries, key = { "tf_${it.effectiveId}" }) { c ->
                        FilterChip(
                            selected = countryFilter == c.effectiveId,
                            onClick = { countryFilter = c.effectiveId },
                            label = { Text(c.name) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                AdminCard {
                    Text(
                        "No global teams match your filters. Tap Add to register a club or national team.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SgTextSecondary
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { team ->
                val squadCount = players.count { it.effectiveTeamId() == team.id }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SgBgSecondary,
                    border = BorderStroke(1.dp, if (team.isActive) SgBorder else SgWarningYellow.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AssociationOrTeamLogo(team.name, team.shortName, team.logoUrl, team.primaryColorHex, size = 40.dp)
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(team.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                AdminStatusPill(if (team.isNationalTeam) "NATIONAL" else "CLUB", SgSecondaryBlue)
                            }
                            Text(
                                "${team.country.ifBlank { "Global" }} · ${team.status} · $squadCount players",
                                style = MaterialTheme.typography.labelSmall,
                                color = SgTextSecondary
                            )
                        }
                        IconButton(onClick = { onManageTeam(team) }) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = "Manage team", tint = SgSuccessGreen)
                        }
                        IconButton(onClick = { onOpenTeam(team.id, team.name) }) {
                            Icon(Icons.Default.OpenInNew, contentDescription = "View team", tint = SgPrimaryBlue)
                        }
                        IconButton(onClick = { editingTeam = team }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit team", tint = SgSecondaryBlue)
                        }
                        IconButton(onClick = { onSetTeamStatus(team, if (team.isActive) "INACTIVE" else "ACTIVE") }) {
                            Icon(
                                if (team.isActive) Icons.Default.PauseCircle else Icons.Default.CheckCircle,
                                contentDescription = if (team.isActive) "Deactivate team" else "Activate team",
                                tint = if (team.isActive) SgWarningYellow else SgSuccessGreen
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeamRegistryEditorDialog(
    existing: GlobalTeamDoc?,
    existingTeams: List<GlobalTeamDoc>,
    countries: List<CountryDoc>,
    isBusy: Boolean,
    isUploading: Boolean,
    onUploadAsset: (folder: String, entityId: String, uri: Uri, onUrl: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (AdminTeamDraft) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var shortName by remember(existing) { mutableStateOf(existing?.shortName.orEmpty()) }
    var nickname by remember(existing) { mutableStateOf(existing?.nickname.orEmpty()) }
    var selectedCountryId by remember(existing) { mutableStateOf(existing?.countryId.orEmpty()) }
    var countryName by remember(existing) { mutableStateOf(existing?.country.orEmpty()) }
    var countryExpanded by remember { mutableStateOf(false) }
    var teamType by remember(existing) { mutableStateOf(existing?.teamType?.ifBlank { TeamType.CLUB.name } ?: TeamType.CLUB.name) }
    var category by remember(existing) { mutableStateOf(existing?.category?.ifBlank { "SENIOR" } ?: "SENIOR") }
    var stadium by remember(existing) { mutableStateOf(existing?.stadium.orEmpty()) }
    var city by remember(existing) { mutableStateOf(existing?.city.orEmpty()) }
    var foundedYear by remember(existing) { mutableStateOf(if ((existing?.foundedYear ?: 0L) > 0) existing?.foundedYear.toString() else "") }
    var logoUrl by remember(existing) { mutableStateOf(existing?.logoUrl.orEmpty()) }
    var coverUrl by remember(existing) { mutableStateOf(existing?.coverImageUrl.orEmpty()) }
    var primaryColor by remember(existing) { mutableStateOf(existing?.primaryColorHex?.ifBlank { "#00A8FF" } ?: "#00A8FF") }
    var secondaryColor by remember(existing) { mutableStateOf(existing?.secondaryColorHex?.ifBlank { "#FFFFFF" } ?: "#FFFFFF") }
    var status by remember(existing) { mutableStateOf(existing?.status?.ifBlank { "ACTIVE" } ?: "ACTIVE") }

    val entityKey = remember(existing) { existing?.id?.ifBlank { "new_team" } ?: "new_team" }
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUploadAsset("teams/logos", entityKey, uri) { logoUrl = it }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUploadAsset("teams/covers", entityKey, uri) { coverUrl = it }
    }

    val duplicateMatch = remember(name, selectedCountryId, countryName, existingTeams, existing) {
        val clean = name.trim()
        if (clean.length < 3) null else existingTeams.firstOrNull {
            it.id != existing?.id &&
                it.name.equals(clean, ignoreCase = true) &&
                ((selectedCountryId.isNotBlank() && it.countryId == selectedCountryId) ||
                    (countryName.isNotBlank() && it.country.equals(countryName, true)))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create Global Team" else "Edit ${existing.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Team Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (duplicateMatch != null) {
                    Surface(shape = RoundedCornerShape(8.dp), color = SgWarningYellow.copy(alpha = 0.16f), border = BorderStroke(1.dp, SgWarningYellow.copy(alpha = 0.5f))) {
                        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = SgWarningYellow, modifier = Modifier.size(16.dp))
                            Text("Possible duplicate: ${duplicateMatch.name} (${duplicateMatch.country}) already exists.", style = MaterialTheme.typography.labelSmall, color = SgWarningYellow)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = shortName, onValueChange = { shortName = it.take(8) }, label = { Text("Short Name") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = nickname, onValueChange = { nickname = it }, label = { Text("Nickname") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                ExposedDropdownMenuBox(expanded = countryExpanded, onExpandedChange = { countryExpanded = !countryExpanded }) {
                    OutlinedTextField(
                        value = countryName.ifBlank { "Select Country…" },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Country") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = countryExpanded, onDismissRequest = { countryExpanded = false }) {
                        countries.forEach { c ->
                            DropdownMenuItem(
                                text = { Text("${c.name} (${c.countryCode})") },
                                onClick = {
                                    selectedCountryId = c.effectiveId
                                    countryName = c.name
                                    countryExpanded = false
                                }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TeamType.entries.forEach { tt ->
                        FilterChip(
                            selected = teamType == tt.name,
                            onClick = { teamType = tt.name },
                            label = { Text(tt.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = foundedYear, onValueChange = { foundedYear = it.filter(Char::isDigit).take(4) }, label = { Text("Founded") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = stadium, onValueChange = { stadium = it }, label = { Text("Stadium") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssociationOrTeamLogo(name.ifBlank { "?" }, shortName, logoUrl, primaryColor, size = 34.dp)
                    OutlinedButton(
                        onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !isUploading,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Logo")
                    }
                    OutlinedButton(
                        onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !isUploading,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cover")
                    }
                }
                OutlinedTextField(value = logoUrl, onValueChange = { logoUrl = it }, label = { Text("Logo URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = coverUrl, onValueChange = { coverUrl = it }, label = { Text("Cover URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = primaryColor, onValueChange = { primaryColor = it.take(9) }, label = { Text("Primary Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = secondaryColor, onValueChange = { secondaryColor = it.take(9) }, label = { Text("Secondary Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("SENIOR", "WOMEN", "U21", "U19", "YOUTH")) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ACTIVE", "INACTIVE").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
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
                enabled = !isBusy && !isUploading && name.isNotBlank() && duplicateMatch == null,
                onClick = {
                    onSave(
                        AdminTeamDraft(
                            id = existing?.id.orEmpty(),
                            name = name.trim(),
                            shortName = shortName.trim().ifBlank { name.trim().take(3).uppercase(Locale.US) },
                            nickname = nickname.trim(),
                            countryId = selectedCountryId,
                            countryName = countryName.trim(),
                            teamType = teamType,
                            category = category,
                            logoUrl = logoUrl.trim(),
                            coverUrl = coverUrl.trim(),
                            stadium = stadium.trim(),
                            city = city.trim(),
                            foundedYear = foundedYear.toIntOrNull() ?: 0,
                            primaryColorHex = primaryColor.trim().ifBlank { "#00A8FF" },
                            secondaryColorHex = secondaryColor.trim().ifBlank { "#FFFFFF" },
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

@Composable
fun AdminPlayersRegistrySection(
    countries: List<CountryDoc>,
    teams: List<GlobalTeamDoc>,
    players: List<GlobalPlayerDoc>,
    isBusy: Boolean,
    isUploading: Boolean,
    onUploadAsset: (folder: String, entityId: String, uri: Uri, onUrl: (String) -> Unit) -> Unit,
    onSavePlayer: (AdminPlayerDraft, GlobalPlayerDoc?, onSaved: () -> Unit) -> Unit,
    onSetPlayerStatus: (GlobalPlayerDoc, String) -> Unit,
    onOpenPlayer: (String, String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var countryFilter by remember { mutableStateOf("ALL") }
    var teamFilter by remember { mutableStateOf("ALL") }
    var posFilter by remember { mutableStateOf("ALL") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var editingPlayer by remember { mutableStateOf<GlobalPlayerDoc?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    val filtered = remember(players, search, countryFilter, teamFilter, posFilter, statusFilter) {
        players.filter { p ->
            val matchCountry = countryFilter == "ALL" ||
                p.nationalityCountryId == countryFilter ||
                p.nationality.equals(countries.firstOrNull { it.effectiveId == countryFilter }?.name, true)
            val matchTeam = teamFilter == "ALL" || p.effectiveTeamId() == teamFilter
            val matchPos = posFilter == "ALL" ||
                DetailedPosition.toMacroPosition(p.effectivePrimaryPosition()) == posFilter
            val matchStatus = when (statusFilter) {
                "ACTIVE" -> p.isActiveForOnboarding
                "INACTIVE" -> !p.isActiveForOnboarding
                else -> true
            }
            val q = search.trim()
            val matchQuery = q.isBlank() ||
                p.fullName.contains(q, true) ||
                p.teamName.contains(q, true) ||
                p.nationality.contains(q, true) ||
                p.effectivePrimaryPosition().contains(q, true)
            matchCountry && matchTeam && matchPos && matchStatus && matchQuery
        }
    }

    if (showCreate || editingPlayer != null) {
        PlayerRegistryEditorDialog(
            existing = editingPlayer,
            countries = countries,
            teams = teams,
            isBusy = isBusy,
            isUploading = isUploading,
            onUploadAsset = onUploadAsset,
            onDismiss = {
                showCreate = false
                editingPlayer = null
            },
            onSave = { draft ->
                onSavePlayer(draft, editingPlayer) {
                    showCreate = false
                    editingPlayer = null
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Players Registry (${players.size})",
                subtitle = "Global /players collection. Transfers preserve teamPlayers history.",
                trailing = {
                    Button(
                        onClick = { showCreate = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = SgBgMain),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_add_db_player_button")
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
                placeholder = { Text("Search player name, club, nationality, position…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("ALL", "GK", "DEF", "MID", "FWD")) { pos ->
                    FilterChip(
                        selected = posFilter == pos,
                        onClick = { posFilter = pos },
                        label = { Text(if (pos == "ALL") "All Pos" else pos) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = SgBgMain)
                    )
                }
                items(listOf("ALL", "ACTIVE", "INACTIVE")) { st ->
                    FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st) })
                }
            }
            if (countries.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { FilterChip(selected = countryFilter == "ALL", onClick = { countryFilter = "ALL" }, label = { Text("All Countries") }) }
                    items(countries, key = { "pf_${it.effectiveId}" }) { c ->
                        FilterChip(selected = countryFilter == c.effectiveId, onClick = { countryFilter = c.effectiveId }, label = { Text(c.name) })
                    }
                }
            }
            if (teams.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { FilterChip(selected = teamFilter == "ALL", onClick = { teamFilter = "ALL" }, label = { Text("All Teams") }) }
                    items(teams.take(20), key = { "pt_${it.id}" }) { t ->
                        FilterChip(selected = teamFilter == t.id, onClick = { teamFilter = t.id }, label = { Text(t.shortName.ifBlank { t.name }) })
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                AdminCard {
                    Text(
                        "No global players match your filters. Tap Add to register a player.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SgTextSecondary
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { player ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SgBgSecondary,
                    border = BorderStroke(1.dp, if (player.isActiveForOnboarding) SgBorder else SgWarningYellow.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlayerAvatarOrDefault(player.fullName, player.photoUrl, size = 40.dp)
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(player.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                AdminStatusPill(player.effectivePrimaryPosition(), SgPrimaryBlue)
                            }
                            Text(
                                "#${player.shirtNumber} · ${player.teamName.ifBlank { "Free Agent" }} · ${player.nationality.ifBlank { "—" }} · ${player.status}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SgTextSecondary
                            )
                        }
                        IconButton(onClick = { onOpenPlayer(player.id, player.fullName) }) {
                            Icon(Icons.Default.OpenInNew, contentDescription = "View player", tint = SgPrimaryBlue)
                        }
                        IconButton(onClick = { editingPlayer = player }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit player", tint = SgSecondaryBlue)
                        }
                        IconButton(onClick = { onSetPlayerStatus(player, if (player.isActiveForOnboarding) "INACTIVE" else "ACTIVE") }) {
                            Icon(
                                if (player.isActiveForOnboarding) Icons.Default.PauseCircle else Icons.Default.CheckCircle,
                                contentDescription = if (player.isActiveForOnboarding) "Deactivate player" else "Activate player",
                                tint = if (player.isActiveForOnboarding) SgWarningYellow else SgSuccessGreen
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerRegistryEditorDialog(
    existing: GlobalPlayerDoc?,
    countries: List<CountryDoc>,
    teams: List<GlobalTeamDoc>,
    isBusy: Boolean,
    isUploading: Boolean,
    onUploadAsset: (folder: String, entityId: String, uri: Uri, onUrl: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (AdminPlayerDraft) -> Unit
) {
    var fullName by remember(existing) { mutableStateOf(existing?.fullName.orEmpty()) }
    var photoUrl by remember(existing) { mutableStateOf(existing?.photoUrl.orEmpty()) }
    var nationalityCountryId by remember(existing) { mutableStateOf(existing?.nationalityCountryId.orEmpty()) }
    var nationalityName by remember(existing) { mutableStateOf(existing?.nationality.orEmpty()) }
    var countryExpanded by remember { mutableStateOf(false) }
    var currentTeamId by remember(existing) { mutableStateOf(existing?.effectiveTeamId().orEmpty()) }
    var currentTeamName by remember(existing) { mutableStateOf(existing?.teamName.orEmpty()) }
    var teamExpanded by remember { mutableStateOf(false) }
    var shirtNumber by remember(existing) { mutableStateOf((existing?.shirtNumber ?: 10L).toString()) }
    var primaryPos by remember(existing) { mutableStateOf(existing?.effectivePrimaryPosition() ?: "CM") }
    var secondaryPos by remember(existing) { mutableStateOf(existing?.secondaryPosition.orEmpty()) }
    var posExpanded by remember { mutableStateOf(false) }
    var dob by remember(existing) { mutableStateOf(existing?.dateOfBirth.orEmpty()) }
    var biography by remember(existing) { mutableStateOf(existing?.effectiveBiography().orEmpty()) }
    var status by remember(existing) { mutableStateOf(existing?.status?.ifBlank { "ACTIVE" } ?: "ACTIVE") }

    val entityKey = remember(existing) { existing?.id?.ifBlank { "new_player" } ?: "new_player" }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUploadAsset("players/photos", entityKey, uri) { photoUrl = it }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Register Global Player" else "Edit ${existing.fullName}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayerAvatarOrDefault(fullName.ifBlank { "?" }, photoUrl, size = 38.dp)
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !isUploading,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Upload Photo")
                    }
                }
                OutlinedTextField(value = photoUrl, onValueChange = { photoUrl = it }, label = { Text("Photo URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ExposedDropdownMenuBox(expanded = countryExpanded, onExpandedChange = { countryExpanded = !countryExpanded }) {
                    OutlinedTextField(
                        value = nationalityName.ifBlank { "Select Nationality…" },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Nationality") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = countryExpanded, onDismissRequest = { countryExpanded = false }) {
                        countries.forEach { c ->
                            DropdownMenuItem(
                                text = { Text("${c.name} (${c.countryCode})") },
                                onClick = {
                                    nationalityCountryId = c.effectiveId
                                    nationalityName = c.name
                                    countryExpanded = false
                                }
                            )
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = teamExpanded, onExpandedChange = { teamExpanded = !teamExpanded }) {
                    OutlinedTextField(
                        value = currentTeamName.ifBlank { "Free Agent (No Team)" },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Current Team") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = teamExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = teamExpanded, onDismissRequest = { teamExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Free Agent (No Team)") },
                            onClick = {
                                currentTeamId = ""
                                currentTeamName = ""
                                teamExpanded = false
                            }
                        )
                        teams.forEach { t ->
                            DropdownMenuItem(
                                text = { Text("${t.name} (${t.country.ifBlank { "Global" }})") },
                                onClick = {
                                    currentTeamId = t.id
                                    currentTeamName = t.name
                                    teamExpanded = false
                                }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = shirtNumber, onValueChange = { shirtNumber = it.filter(Char::isDigit).take(2) }, label = { Text("Shirt #") }, singleLine = true, modifier = Modifier.weight(1f))
                    ExposedDropdownMenuBox(expanded = posExpanded, onExpandedChange = { posExpanded = !posExpanded }, modifier = Modifier.weight(1.4f)) {
                        OutlinedTextField(
                            value = primaryPos,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Primary Pos") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = posExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = posExpanded, onDismissRequest = { posExpanded = false }) {
                            DetailedPosition.entries.forEach { pos ->
                                DropdownMenuItem(
                                    text = { Text("${pos.code} — ${pos.fullName}") },
                                    onClick = {
                                        primaryPos = pos.code
                                        posExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = secondaryPos, onValueChange = { secondaryPos = it.uppercase(Locale.US).take(6) }, label = { Text("2nd Pos") }, placeholder = { Text("LM") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("DOB (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1.4f))
                }
                OutlinedTextField(value = biography, onValueChange = { biography = it }, label = { Text("Biography") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("ACTIVE", "INACTIVE", "PENDING", "INJURED", "SUSPENDED")) { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
                if (isUploading) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = SgPrimaryBlue)
                        Text("Uploading photo…", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && !isUploading && fullName.isNotBlank(),
                onClick = {
                    onSave(
                        AdminPlayerDraft(
                            id = existing?.id.orEmpty(),
                            fullName = fullName.trim(),
                            photoUrl = photoUrl.trim(),
                            nationalityCountryId = nationalityCountryId,
                            nationalityName = nationalityName.trim(),
                            currentTeamId = currentTeamId,
                            currentTeamName = currentTeamName.trim(),
                            shirtNumber = (shirtNumber.toIntOrNull() ?: 10).coerceIn(1, 99),
                            primaryPosition = primaryPos,
                            secondaryPosition = secondaryPos.trim(),
                            dateOfBirth = dob.trim(),
                            biography = biography.trim(),
                            status = status
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = SgBgMain)
            ) { Text(if (existing == null) "Register" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
