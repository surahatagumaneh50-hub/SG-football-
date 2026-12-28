package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import coil.compose.AsyncImage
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.AppStrings
import com.example.data.local.LocalAppPreferences
import com.example.data.local.LocalizedStrings
import com.example.data.model.CompetitionInfo
import com.example.data.model.CountryDoc
import com.example.data.model.CreatorProfileDoc
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.OrganizationDoc
import com.example.data.model.OrganizationInvitationDoc
import com.example.data.model.PlatformAdminRole
import com.example.data.model.TeamInfo
import com.example.data.model.TournamentDoc
import com.example.data.model.UserPreferencesDoc
import com.example.data.model.UserProfileDoc
import com.example.ui.components.MyFootballPreferencesCard
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    strings: AppStrings,
    isAuthenticated: Boolean,
    userEmail: String?,
    userDisplayName: String?,
    userProfile: UserProfileDoc?,
    localPrefs: LocalAppPreferences,
    teams: List<TeamInfo>,
    competitions: List<CompetitionInfo>,
    myTournamentCount: Int,
    publicTournamentCount: Int,
    apiStatusText: String,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onNotifyToggle: (String, Boolean) -> Unit,
    onToggleFavoriteTeam: (String) -> Unit,
    onToggleFavoriteLeague: (String) -> Unit,
    onOpenAdminCenter: () -> Unit = {},
    creatorProfile: CreatorProfileDoc? = null,
    myOrganizations: List<OrganizationDoc> = emptyList(),
    incomingInvitations: List<OrganizationInvitationDoc> = emptyList(),
    onOpenBecomeCreator: () -> Unit = {},
    onOpenCreatorDashboard: () -> Unit = {},
    onRespondInvitation: (OrganizationInvitationDoc, Boolean) -> Unit = { _, _ -> },
    tournaments: List<TournamentDoc> = emptyList(),
    hasOsNotificationPermission: Boolean = false,
    fcmSynced: Boolean = false,
    onRequestEnablePush: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onSetNotificationsEnabled: (Boolean) -> Unit = {},
    onSendTestNotification: () -> Unit = {},
    adminRole: PlatformAdminRole? = null,
    isPrimaryOwner: Boolean = false,
    assignedPlatformRoles: List<String> = emptyList(),
    userPreferences: UserPreferencesDoc? = null,
    countries: List<CountryDoc> = emptyList(),
    globalTeams: List<GlobalTeamDoc> = emptyList(),
    globalPlayers: List<GlobalPlayerDoc> = emptyList(),
    onEditPreferencesStep: (Int) -> Unit = {},
    onResetPreferences: () -> Unit = {},
    identityCardSlot: (@Composable () -> Unit)? = null,
    myFootballHubSlot: (@Composable () -> Unit)? = null,
    canOpenPublisherStudio: Boolean = false,
    onOpenPublisherStudio: () -> Unit = {}
) {
    var editingName by remember { mutableStateOf(false) }
    var nameDraft by remember(userProfile?.displayName, userDisplayName) {
        mutableStateOf(userProfile?.displayName?.ifBlank { userDisplayName ?: "" } ?: userDisplayName ?: "")
    }

    if (editingName) {
        AlertDialog(
            onDismissRequest = { editingName = false },
            title = { Text("Edit Display Name") },
            text = {
                OutlinedTextField(value = nameDraft, onValueChange = { nameDraft = it }, label = { Text("Display Name") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = { onUpdateDisplayName(nameDraft); editingName = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingName = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Account Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(Brush.horizontalGradient(listOf(Color(0xFF0E1B30), Color(0xFF09254A))))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val avatarUrl = userProfile?.profilePhoto?.ifBlank { userProfile.photoUrl }.orEmpty()
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(SgPrimaryBlue, SgAccentBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isAuthenticated && avatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = avatarUrl,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            } else {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            val displayLabel = userProfile?.fullName
                                ?.ifBlank { userProfile.displayName }
                                ?.ifBlank { userDisplayName ?: "SG Manager" }
                                ?: userDisplayName?.ifBlank { "SG Manager" }
                                ?: "SG Manager"
                            Text(
                                text = if (isAuthenticated) displayLabel else "Guest",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = if (isAuthenticated) (userEmail ?: userProfile?.email.orEmpty().ifBlank { "Signed in" }) else "Sign in to sync tournaments to Firestore",
                                style = MaterialTheme.typography.bodySmall,
                                color = SgSecondaryBlue
                            )
                            if (isAuthenticated) {
                                val acctType = if (creatorProfile != null || myOrganizations.isNotEmpty()) "CREATOR" else (userProfile?.accountType?.ifBlank { "NORMAL USER" } ?: "NORMAL USER")
                                val providerLabel = if (userProfile?.authenticationProvider == "EMAIL_PASSWORD") "Email" else "Google"
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (acctType == "CREATOR") SgSuccessGreen.copy(alpha = 0.2f) else SgPrimaryBlue.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = acctType,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (acctType == "CREATOR") SgSuccessGreen else SgSecondaryBlue,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = providerLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (userProfile?.emailVerified == true) {
                                        Icon(
                                            Icons.Rounded.Verified,
                                            contentDescription = "Email verified",
                                            tint = SgSuccessGreen,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (isAuthenticated) {
                            IconButton(onClick = { editingName = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit name", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }

        if (isAuthenticated && identityCardSlot != null) {
            item {
                identityCardSlot()
            }
        }

        if (isAuthenticated && canOpenPublisherStudio) {
            item {
                Button(
                    onClick = onOpenPublisherStudio,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF1493), contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("profile_open_publisher_button")
                ) {
                    Text("OPEN PUBLISHER STUDIO")
                }
            }
        }

        item {
            if (!isAuthenticated) {
                Button(
                    onClick = onSignInClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("profile_google_sign_in_button")
                ) {
                    Text(strings.signInWithGoogle, style = MaterialTheme.typography.titleSmall)
                }
            } else {
                OutlinedButton(
                    onClick = onSignOutClick,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SgLiveRed.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SgLiveRed),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }

        // Tournament Creator Account CTA
        item {
            val isCreator = creatorProfile != null || myOrganizations.isNotEmpty()
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, if (isCreator) SgSuccessGreen.copy(alpha = 0.55f) else SgPrimaryBlue.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(Brush.horizontalGradient(listOf(Color(0xFF0A223E), Color(0xFF073A5C))))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        if (isCreator) "Creator Workspace Active" else "Organize Football Competitions",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        if (isCreator) "${myOrganizations.size} organization(s) connected. Manage tournaments, teams, squads, roles & analytics."
                        else "Upgrade your existing account into a Tournament Creator to launch competitions and build your organization.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SgSecondaryBlue
                    )
                    Button(
                        onClick = { if (isCreator) onOpenCreatorDashboard() else onOpenBecomeCreator() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCreator) SgSuccessGreen else SgPrimaryBlue,
                            contentColor = Color(0xFF001423)
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_creator_cta_button")
                    ) {
                        Text(if (isCreator) "OPEN CREATOR DASHBOARD" else "CREATE YOUR TOURNAMENT")
                    }
                }
            }
        }

        // Incoming Organization Invitations
        if (incomingInvitations.isNotEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, SgWarningYellow.copy(alpha = 0.6f)), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Pending Organization Invitations (${incomingInvitations.size})", style = MaterialTheme.typography.titleSmall, color = SgWarningYellow)
                        incomingInvitations.forEach { inv ->
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${inv.organizationName} · Role: ${inv.role}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Invited by ${inv.inviterName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { onRespondInvitation(inv, true) }, modifier = Modifier.weight(1f)) { Text("Accept") }
                                        OutlinedButton(onClick = { onRespondInvitation(inv, false) }, modifier = Modifier.weight(1f)) { Text("Reject") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // MY FOOTBALL PREFERENCES (Onboarding Favourites Editor & Reset)
        if (isAuthenticated) {
            item {
                MyFootballPreferencesCard(
                    userPreferences = userPreferences,
                    countries = countries,
                    globalTeams = globalTeams,
                    globalPlayers = globalPlayers,
                    onEditStep = onEditPreferencesStep,
                    onResetPreferences = onResetPreferences
                )
            }
        }

        // QUICK ACCESS, MY COUNTRIES, MY TEAMS & MY PLAYERS (moved from Home)
        if (myFootballHubSlot != null) {
            item {
                myFootballHubSlot()
            }
        }

        // Language Picker (EN, ES, FR, AR RTL, PT)
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Language (supports Arabic RTL)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LocalizedStrings.all) { lang ->
                            FilterChip(
                                selected = localPrefs.languageCode == lang.code,
                                onClick = { onSetLanguage(lang.code) },
                                label = { Text(lang.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423)),
                                modifier = Modifier.testTag("lang_chip_${lang.code}")
                            )
                        }
                    }
                }
            }
        }

        // Theme & Notification Settings
        item {
            val pushActive = localPrefs.notificationsEnabled && hasOsNotificationPermission
            val statusLabel = when {
                pushActive && fcmSynced -> "Active · Push Connected"
                pushActive -> "Active · Device Alerts On"
                !hasOsNotificationPermission -> "Permission Needed"
                else -> "Disabled"
            }
            val statusColor = when {
                pushActive -> SgSuccessGreen
                !hasOsNotificationPermission -> SgWarningYellow
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(18.dp))
                            Text("Appearance & Alerts", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = statusColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    ToggleSettingRow("Dark Mode (Official SG Theme)", localPrefs.darkTheme, onSetDarkTheme)
                    ToggleSettingRow(
                        label = "Push Notifications",
                        checked = pushActive
                    ) { enable ->
                        if (enable && !hasOsNotificationPermission) {
                            onRequestEnablePush()
                        } else {
                            onSetNotificationsEnabled(enable)
                        }
                    }
                    if (!pushActive) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = (if (!hasOsNotificationPermission) SgWarningYellow else SgPrimaryBlue).copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, (if (!hasOsNotificationPermission) SgWarningYellow else SgPrimaryBlue).copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (!hasOsNotificationPermission) {
                                        "Allow Android notification permission to receive goals, match updates, and breaking news even when the app is closed."
                                    } else {
                                        "Turn on push notifications to receive live match events and newly published articles."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (!hasOsNotificationPermission) SgWarningYellow else MaterialTheme.colorScheme.onSurface
                                )
                                Button(
                                    onClick = onRequestEnablePush,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("profile_enable_push_button")
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Enable Push Notifications")
                                }
                                if (!hasOsNotificationPermission) {
                                    OutlinedButton(
                                        onClick = onOpenNotificationSettings,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, SgWarningYellow.copy(alpha = 0.6f)),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("profile_open_notif_settings_button")
                                    ) {
                                        Text("Open Android Notification Settings", color = SgWarningYellow)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    ToggleSettingRow("Goal & Penalty Alerts", localPrefs.notifyGoals) { onNotifyToggle("goals", it) }
                    ToggleSettingRow("Red & Yellow Card Alerts", localPrefs.notifyCards) { onNotifyToggle("cards", it) }
                    ToggleSettingRow("Substitution Alerts", localPrefs.notifySubstitutions) { onNotifyToggle("substitutions", it) }
                    ToggleSettingRow("Kickoff, HT & Full-Time Alerts", localPrefs.notifyKickoff) { onNotifyToggle("kickoff", it) }
                    ToggleSettingRow("Tournament Info Alerts", localPrefs.notifyTournaments) { onNotifyToggle("tournaments", it) }
                    ToggleSettingRow("News & Announcements", localPrefs.notifyNews) { onNotifyToggle("news", it) }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onSendTestNotification,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("profile_send_test_alert_button")
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Send Test Alert")
                    }
                }
            }
        }

        // Favourite Teams, Competitions & Cloud Tournaments
        if (teams.isNotEmpty() || competitions.isNotEmpty() || tournaments.isNotEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        if (teams.isNotEmpty()) {
                            Text("Favourite Teams", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(teams.take(12)) { team ->
                                    val fav = team.id in localPrefs.favoriteTeamIds
                                    FilterChip(
                                        selected = fav,
                                        onClick = { onToggleFavoriteTeam(team.id) },
                                        label = { Text(team.shortName) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgSuccessGreen, selectedLabelColor = Color(0xFF001423))
                                    )
                                }
                            }
                            if (competitions.isNotEmpty() || tournaments.isNotEmpty()) Spacer(Modifier.height(10.dp))
                        }
                        if (competitions.isNotEmpty()) {
                            Text("Favourite Competitions", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(competitions.take(12)) { comp ->
                                    val fav = comp.id in localPrefs.favoriteLeagueIds
                                    FilterChip(
                                        selected = fav,
                                        onClick = { onToggleFavoriteLeague(comp.id) },
                                        label = { Text(comp.shortName) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423))
                                    )
                                }
                            }
                            if (tournaments.isNotEmpty()) Spacer(Modifier.height(10.dp))
                        }
                        if (tournaments.isNotEmpty()) {
                            Text("Followed Tournaments", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(tournaments.take(16), key = { it.id }) { t ->
                                    val fav = t.id in localPrefs.favoriteLeagueIds
                                    FilterChip(
                                        selected = fav,
                                        onClick = { onToggleFavoriteLeague(t.id) },
                                        label = { Text(t.shortCode.ifBlank { t.name.take(14) }) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423)),
                                        modifier = Modifier.testTag("follow_tournament_chip_${t.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Platform Summary & Football Data Adapter Status
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = SgWarningYellow, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Platform Overview", style = MaterialTheme.typography.titleSmall, color = SgWarningYellow)
                    }
                    Text("My Cloud Tournaments: $myTournamentCount · Public Cups: $publicTournamentCount", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("Saved Reminders: ${localPrefs.reminderMatchIds.size}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    AnimatedVisibility(
                        visible = adminRole != null,
                        enter = fadeIn(animationSpec = tween(220)) + expandVertically(animationSpec = tween(220)),
                        exit = fadeOut(animationSpec = tween(180)) + shrinkVertically(animationSpec = tween(180))
                    ) {
                        val resolvedRole = adminRole
                        val buttonLabel = when {
                            resolvedRole == PlatformAdminRole.SUPER_ADMIN || isPrimaryOwner -> "Open Super Admin Panel"
                            resolvedRole == PlatformAdminRole.PLATFORM_ADMIN -> "Open Platform Admin Panel"
                            resolvedRole != null -> "Open ${resolvedRole.title} Panel"
                            else -> "Open Admin Panel"
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (assignedPlatformRoles.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    assignedPlatformRoles.distinct().forEach { roleLabel ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = SgPrimaryBlue.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                text = roleLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = SgSecondaryBlue,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CloudOff, contentDescription = null, tint = SgSecondaryBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Data Source: Original Cloud Data", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(apiStatusText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = onOpenAdminCenter,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_super_admin_button")
                            ) {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(buttonLabel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
