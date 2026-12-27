package com.example.ui.screens.creator

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CreatorProfileDoc
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.OrganizationDoc
import com.example.data.model.OrganizationType
import com.example.data.model.TournamentDoc
import com.example.data.model.TournamentFormat
import com.example.ui.components.PlayerPortraitAvatar
import com.example.ui.components.TeamLogoCircle
import com.example.ui.screens.admin.AdminBarChart
import com.example.ui.screens.admin.AdminCard
import com.example.ui.screens.admin.AdminKpiCard
import com.example.ui.screens.admin.AdminStatusPill
import com.example.ui.theme.SgAccentBlue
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

@Composable
fun CreatorDashboardScreen(
    creatorProfile: CreatorProfileDoc?,
    myOrganizations: List<OrganizationDoc>,
    activeOrg: OrganizationDoc?,
    allMyTournaments: List<TournamentDoc>,
    onBack: () -> Unit,
    onSwitchOrg: (String) -> Unit,
    onCreateNewOrg: (name: String, slug: String, type: String, country: String, city: String, desc: String) -> Unit,
    onCreateTournament: (orgId: String) -> Unit,
    onOpenTournament: (TournamentDoc) -> Unit,
    onManageTournament: (TournamentDoc) -> Unit,
    onPublishTournament: (TournamentDoc) -> Unit,
    onArchiveTournament: (TournamentDoc) -> Unit,
    onDuplicateTournament: (TournamentDoc) -> Unit,
    onOpenMembers: () -> Unit,
    onOpenPublicOrgPage: (OrganizationDoc) -> Unit,
    onUpdateOrg: (String, Map<String, Any>) -> Unit,
    onRequestVerification: (String) -> Unit,
    globalTeams: List<GlobalTeamDoc> = emptyList(),
    globalPlayers: List<GlobalPlayerDoc> = emptyList(),
    onOpenTeam: (teamId: String, teamName: String) -> Unit = { _, _ -> },
    onOpenPlayer: (playerId: String, playerName: String) -> Unit = { _, _ -> }
) {
    BackHandler(onBack = onBack)
    val tabs = listOf("Overview", "My Tournaments", "Analytics", "Org Settings")
    var selectedTab by remember { mutableIntStateOf(0) }
    var statusFilter by remember { mutableStateOf("ALL") }
    var showNewOrgDialog by remember { mutableStateOf(false) }

    val orgTournaments = remember(allMyTournaments, activeOrg) {
        if (activeOrg == null) allMyTournaments
        else allMyTournaments.filter { it.organizationId == activeOrg.id || it.organizationId.isBlank() }
    }
    val filteredTournaments = remember(orgTournaments, statusFilter) {
        when (statusFilter) {
            "ALL" -> orgTournaments
            "UPCOMING" -> orgTournaments.filter { it.status == "PUBLISHED" }
            else -> orgTournaments.filter { it.status.equals(statusFilter, ignoreCase = true) }
        }
    }

    if (showNewOrgDialog) {
        var oName by remember { mutableStateOf("") }
        var oSlug by remember { mutableStateOf("") }
        var oType by remember { mutableStateOf(OrganizationType.FOOTBALL_CLUB) }
        var oCountry by remember { mutableStateOf("International") }
        var oCity by remember { mutableStateOf("") }
        var oDesc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewOrgDialog = false },
            title = { Text("Create Organization") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = oName, onValueChange = { oName = it }, label = { Text("Organization Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = oSlug, onValueChange = { oSlug = it }, label = { Text("URL Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OrganizationType.entries.take(5).forEach { t ->
                            FilterChip(selected = oType == t, onClick = { oType = t }, label = { Text(t.label) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = oCountry, onValueChange = { oCountry = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = oCity, onValueChange = { oCity = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = oDesc, onValueChange = { oDesc = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (oName.trim().length >= 2) {
                        onCreateNewOrg(oName, oSlug, oType.name, oCountry, oCity, oDesc)
                        showNewOrgDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewOrgDialog = false }) { Text("Cancel") } }
        )
    }

    Column(Modifier.fillMaxSize().background(SgBgMain)) {
        // Header + Organization Switcher
        Surface(color = SgBgSecondary, border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(bottom = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = SgTextMain)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Welcome, ${creatorProfile?.fullName?.ifBlank { "Creator" } ?: "Creator"}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = SgTextMain
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                activeOrg?.name ?: "No organization yet",
                                style = MaterialTheme.typography.bodySmall,
                                color = SgSecondaryBlue
                            )
                            if (activeOrg?.verificationStatus == "VERIFIED") {
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Default.Verified, contentDescription = "Verified", tint = SgPrimaryBlue, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    if (activeOrg != null) {
                        IconButton(onClick = { onOpenPublicOrgPage(activeOrg) }) {
                            Icon(Icons.Default.Public, contentDescription = "Public Page", tint = SgPrimaryBlue)
                        }
                    }
                }
                // Multi-Organization Switcher
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    myOrganizations.forEach { org ->
                        FilterChip(
                            selected = org.id == activeOrg?.id,
                            onClick = { onSwitchOrg(org.id) },
                            label = { Text(org.name) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423))
                        )
                    }
                    OutlinedButton(onClick = { showNewOrgDialog = true }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Org", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        ScrollableTabRow(selectedTabIndex = selectedTab, containerColor = SgBgSecondary, contentColor = SgPrimaryBlue, edgePadding = 8.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title, maxLines = 1) })
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> { // Overview /creator/dashboard
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(Brush.horizontalGradient(listOf(Color(0xFF0E1D34), SgAccentBlue.copy(alpha = 0.5f))))
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("/creator/dashboard", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                                    Text(activeOrg?.name ?: "Creator Workspace", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                                    Text("${OrganizationType.fromRaw(activeOrg?.orgType).label} · ${activeOrg?.country.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                                }
                                Button(
                                    onClick = { onCreateTournament(activeOrg?.id ?: "") },
                                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                                    modifier = Modifier.testTag("creator_create_tournament_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Text("Create")
                                }
                            }
                        }
                    }
                    item {
                        val activeCount = orgTournaments.count { it.status == "ACTIVE" }
                        val upcomingCount = orgTournaments.count { it.status == "PUBLISHED" }
                        val completedCount = orgTournaments.count { it.status == "COMPLETED" }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AdminKpiCard("Tournaments", "${orgTournaments.size}", SgPrimaryBlue, Icons.Default.EmojiEvents, Modifier.weight(1f))
                                AdminKpiCard("Active", "$activeCount", SgSuccessGreen, Icons.Default.SportsSoccer, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AdminKpiCard("Upcoming", "$upcomingCount", SgWarningYellow, Icons.Default.EmojiEvents, Modifier.weight(1f))
                                AdminKpiCard("Completed", "$completedCount", SgSecondaryBlue, Icons.Default.EmojiEvents, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AdminKpiCard("Members", "${activeOrg?.memberUids?.size ?: 1}", SgPrimaryBlue, Icons.Default.Groups, Modifier.weight(1f))
                                AdminKpiCard("Followers", "${activeOrg?.followerCount ?: 0}", SgLiveRed, Icons.Default.Public, Modifier.weight(1f))
                            }
                        }
                    }
                    item {
                        Text("Quick Actions", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                        Spacer(Modifier.height(6.dp))
                        val actions = listOf(
                            Triple("CREATE TOURNAMENT", Icons.Default.Add) { onCreateTournament(activeOrg?.id ?: "") },
                            Triple("MANAGE TOURNAMENTS", Icons.Default.EmojiEvents) { selectedTab = 1 },
                            Triple("MANAGE ORGANIZATION", Icons.Default.Settings) { selectedTab = 3 },
                            Triple("MANAGE ADMINS", Icons.Default.ManageAccounts) { onOpenMembers() },
                            Triple("PUBLIC ORG PAGE", Icons.Default.Public) { if (activeOrg != null) onOpenPublicOrgPage(activeOrg) },
                            Triple("ANALYTICS", Icons.Default.Analytics) { selectedTab = 2 }
                        )
                        actions.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                                pair.forEach { (label, icon, act) ->
                                    DashboardActionTile(label, icon, Modifier.weight(1f), act)
                                }
                            }
                        }
                    }
                    if (globalTeams.isNotEmpty() || globalPlayers.isNotEmpty()) {
                        item {
                            Text("Clubs & Players", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                            Spacer(Modifier.height(6.dp))
                            if (globalTeams.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    globalTeams.take(8).forEach { tm ->
                                        Surface(
                                            onClick = { onOpenTeam(tm.id, tm.name) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = SgBgSecondary,
                                            border = BorderStroke(1.dp, SgBorder)
                                        ) {
                                            Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                TeamLogoCircle(tm.name, tm.shortName, tm.logoUrl, tm.primaryColorHex, size = 28.dp, borderWidth = 1.dp)
                                                Spacer(Modifier.width(8.dp))
                                                Text(tm.name, style = MaterialTheme.typography.labelLarge, color = SgTextMain)
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                            if (globalPlayers.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    globalPlayers.take(8).forEach { gp ->
                                        Surface(
                                            onClick = { onOpenPlayer(gp.id, gp.fullName) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = SgBgSecondary,
                                            border = BorderStroke(1.dp, SgBorder)
                                        ) {
                                            Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                PlayerPortraitAvatar(gp.fullName, gp.photoUrl, gp.shirtNumber, size = 28.dp)
                                                Spacer(Modifier.width(8.dp))
                                                Text(gp.fullName, style = MaterialTheme.typography.labelLarge, color = SgTextMain)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> { // My Tournaments
                    item {
                        Button(
                            onClick = { onCreateTournament(activeOrg?.id ?: "") },
                            colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("CREATE NEW TOURNAMENT", fontWeight = FontWeight.Bold)
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("ALL", "DRAFT", "UPCOMING", "ACTIVE", "COMPLETED", "ARCHIVED").forEach { f ->
                                FilterChip(selected = statusFilter == f, onClick = { statusFilter = f }, label = { Text(f) })
                            }
                        }
                    }
                    if (filteredTournaments.isEmpty()) {
                        item {
                            AdminCard {
                                Text("No tournaments in this filter yet. Tap Create New Tournament to launch one!", color = SgTextSecondary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    } else {
                        items(filteredTournaments, key = { it.id }) { t ->
                            AdminCard(borderColor = SgPrimaryBlue.copy(alpha = 0.35f)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(t.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                        Text("${TournamentFormat.fromRaw(t.format).title} · ${t.country.ifBlank { "Intl" }} · Max ${t.maxTeams} teams", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                                        Text("${t.startDate.ifBlank { "TBD" }} → ${t.endDate.ifBlank { "TBD" }} · Reg: ${t.registrationMode}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                                    }
                                    AdminStatusPill(
                                        t.status,
                                        when (t.status) {
                                            "ACTIVE" -> SgSuccessGreen
                                            "PUBLISHED" -> SgPrimaryBlue
                                            "COMPLETED" -> SgSecondaryBlue
                                            "ARCHIVED" -> SgTextSecondary
                                            else -> SgWarningYellow
                                        }
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(onClick = { onOpenTournament(t) }) { Text("Open") }
                                    TextButton(onClick = { onManageTournament(t) }) { Text("Manage") }
                                    if (t.status == "DRAFT") {
                                        TextButton(onClick = { onPublishTournament(t) }) { Text("Publish", color = SgSuccessGreen) }
                                    }
                                    TextButton(onClick = { onDuplicateTournament(t) }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Duplicate")
                                    }
                                    if (t.status != "ARCHIVED") {
                                        TextButton(onClick = { onArchiveTournament(t) }) { Text("Archive", color = SgWarningYellow) }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> { // Creator Analytics (Actual data only)
                    item {
                        AdminCard {
                            Text("Tournament Distribution", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                            Spacer(Modifier.height(10.dp))
                            AdminBarChart(
                                items = listOf(
                                    "Draft" to orgTournaments.count { it.status == "DRAFT" }.toFloat(),
                                    "Pub" to orgTournaments.count { it.status == "PUBLISHED" }.toFloat(),
                                    "Active" to orgTournaments.count { it.status == "ACTIVE" }.toFloat(),
                                    "Done" to orgTournaments.count { it.status == "COMPLETED" }.toFloat(),
                                    "Arch" to orgTournaments.count { it.status == "ARCHIVED" }.toFloat()
                                ),
                                barColor = SgPrimaryBlue
                            )
                        }
                    }
                    item {
                        AdminCard {
                            Text("Organization Reach (Real Data)", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                            Spacer(Modifier.height(6.dp))
                            Text("Total Tournaments Created: ${orgTournaments.size}", style = MaterialTheme.typography.bodyMedium, color = SgTextMain)
                            Text("Total Organization Members: ${activeOrg?.memberUids?.size ?: 1}", style = MaterialTheme.typography.bodyMedium, color = SgTextMain)
                            Text("Public Followers: ${activeOrg?.followerCount ?: 0}", style = MaterialTheme.typography.bodyMedium, color = SgTextMain)
                            Text("Public Page Visits Recorded: ${activeOrg?.pageVisits ?: 0}", style = MaterialTheme.typography.bodyMedium, color = SgTextMain)
                        }
                    }
                }
                3 -> { // Organization Profile & Settings
                    val org = activeOrg
                    if (org == null) {
                        item { Text("No organization selected.", color = SgTextSecondary) }
                    } else {
                        item {
                            var name by remember(org.id) { mutableStateOf(org.name) }
                            var desc by remember(org.id) { mutableStateOf(org.description) }
                            var email by remember(org.id) { mutableStateOf(org.orgEmail) }
                            var phone by remember(org.id) { mutableStateOf(org.contactPhone) }
                            var logo by remember(org.id) { mutableStateOf(org.logoUrl) }
                            var cover by remember(org.id) { mutableStateOf(org.coverImageUrl) }
                            var publicEnabled by remember(org.id) { mutableStateOf(org.publicProfileEnabled) }
                            var showContact by remember(org.id) { mutableStateOf(org.showContactPublicly) }

                            AdminCard {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Organization Settings", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                                    AdminStatusPill(org.verificationStatus, if (org.verificationStatus == "VERIFIED") SgSuccessGreen else SgWarningYellow)
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Organization Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Org Email") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Contact") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = logo, onValueChange = { logo = it }, label = { Text("Logo URL") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = cover, onValueChange = { cover = it }, label = { Text("Cover URL") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Public Organization Page", color = SgTextMain)
                                    Switch(checked = publicEnabled, onCheckedChange = { publicEnabled = it })
                                }
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Show Contact Info Publicly", color = SgTextMain)
                                    Switch(checked = showContact, onCheckedChange = { showContact = it })
                                }
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        onUpdateOrg(
                                            org.id,
                                            mapOf(
                                                "name" to name.trim(),
                                                "description" to desc.trim(),
                                                "orgEmail" to email.trim(),
                                                "contactPhone" to phone.trim(),
                                                "logoUrl" to logo.trim(),
                                                "coverImageUrl" to cover.trim(),
                                                "publicProfileEnabled" to publicEnabled,
                                                "showContactPublicly" to showContact
                                            )
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Save Organization Details") }
                                if (org.verificationStatus == "UNVERIFIED") {
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedButton(onClick = { onRequestVerification(org.id) }, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Request Official Verification")
                                    }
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
private fun DashboardActionTile(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SgBgSecondary,
        border = BorderStroke(1.dp, SgBorder),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SgTextMain, maxLines = 1)
        }
    }
}
