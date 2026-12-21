package com.example.ui.screens.creator

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.OrganizationType
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgBgMain
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary

@Composable
fun BecomeCreatorIntroScreen(
    isAuthenticated: Boolean,
    onBack: () -> Unit,
    onGetStarted: () -> Unit,
    onRequestSignIn: () -> Unit
) {
    BackHandler(onBack = onBack)
    val benefits = listOf(
        "Create unlimited tournaments according to platform limits",
        "Manage participating teams & reusable global club profiles",
        "Register players and manage independent tournament squads",
        "Generate fixtures automatically across 7 competition formats",
        "Organize groups, league tables, and knockout stages",
        "Manage live matches, scores, goals, assists & penalties",
        "Manage tournament statistics and player leaderboards",
        "Upload photos, videos & tournament news announcements",
        "Invite administrators, managers, operators & collaborators",
        "Publish public tournament & organization pages",
        "Build your own recognized football organization"
    )

    Column(Modifier.fillMaxSize().background(SgBgMain)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = SgTextMain)
            }
            Text("Tournament Creator", style = MaterialTheme.typography.titleLarge, color = SgTextMain)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(Brush.linearGradient(listOf(Color(0xFF0A1D3B), SgAccentBlue.copy(alpha = 0.55f))))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(40.dp))
                        Text("Become a Tournament Creator", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                        Text(
                            "Create and manage your own football competitions with SG Football. Organize teams, players, fixtures, matches, standings, statistics and media.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SgSecondaryBlue
                        )
                    }
                }
            }
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = SgCard, border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("What You Unlock", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
                        benefits.forEach { line ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SgSuccessGreen, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(line, style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                            }
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(shape = RoundedCornerShape(12.dp), color = SgBgSecondary, border = BorderStroke(1.dp, SgBorder), modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = SgPrimaryBlue)
                            Text("7 Formats", style = MaterialTheme.typography.labelLarge, color = SgTextMain)
                        }
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = SgBgSecondary, border = BorderStroke(1.dp, SgBorder), modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Groups, contentDescription = null, tint = SgSuccessGreen)
                            Text("8 Roles", style = MaterialTheme.typography.labelLarge, color = SgTextMain)
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = { if (isAuthenticated) onGetStarted() else onRequestSignIn() },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("creator_get_started_button")
                ) {
                    Text(
                        if (isAuthenticated) "GET STARTED" else "SIGN IN TO GET STARTED",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun CreatorRegistrationWizardScreen(
    defaultFullName: String,
    defaultEmail: String,
    defaultPhotoUrl: String,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmit: (
        fullName: String, creatorUsername: String, phone: String, country: String, city: String,
        orgName: String, orgUsername: String, orgType: String, logoUrl: String, coverUrl: String,
        orgEmail: String, contactPhone: String, website: String, description: String, federation: String,
        socialLinks: String, publicProfile: Boolean, showContact: Boolean, defaultVisibility: String,
        defaultLang: String, notifyGoals: Boolean, notifyMatches: Boolean, notifyInvites: Boolean, acceptedTerms: Boolean
    ) -> Unit
) {
    BackHandler(onBack = onBack)
    var step by remember { mutableIntStateOf(0) }
    var errorText by remember { mutableStateOf<String?>(null) }

    // Step 1: Personal
    var fullName by remember(defaultFullName) { mutableStateOf(defaultFullName.ifBlank { "" }) }
    var username by remember(defaultFullName) { mutableStateOf(defaultFullName.lowercase().replace(Regex("[^a-z0-9]"), "").take(18)) }
    val email = defaultEmail
    var phone by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("International") }
    var city by remember { mutableStateOf("") }

    // Step 2: Organization
    var orgName by remember { mutableStateOf("") }
    var orgType by remember { mutableStateOf(OrganizationType.INDEPENDENT_ORGANIZER) }
    var logoUrl by remember { mutableStateOf("") }
    var coverUrl by remember { mutableStateOf("") }
    var orgEmail by remember(defaultEmail) { mutableStateOf(defaultEmail) }
    var orgPhone by remember { mutableStateOf("") }
    var website by remember { mutableStateOf("") }
    var orgDesc by remember { mutableStateOf("") }
    var federation by remember { mutableStateOf("") }
    var socialLinks by remember { mutableStateOf("") }

    // Step 3: Settings
    var orgSlug by remember { mutableStateOf("") }
    var publicProfile by remember { mutableStateOf(true) }
    var showContact by remember { mutableStateOf(true) }
    var defaultVisibility by remember { mutableStateOf("PUBLIC") }
    var defaultLang by remember { mutableStateOf("en") }
    var notifyGoals by remember { mutableStateOf(true) }
    var notifyMatches by remember { mutableStateOf(true) }
    var notifyInvites by remember { mutableStateOf(true) }

    // Step 4: Terms
    var acceptedTerms by remember { mutableStateOf(false) }

    val stepTitles = listOf("Personal Info", "Organization", "Creator Settings", "Confirm & Terms")

    Column(Modifier.fillMaxSize().background(SgBgMain)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
            IconButton(onClick = { if (step > 0) step-- else onBack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = SgTextMain)
            }
            Column(Modifier.weight(1f)) {
                Text("Creator Registration", style = MaterialTheme.typography.titleLarge, color = SgTextMain)
                Text("Step ${step + 1} of 4 · ${stepTitles[step]}", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
            }
        }
        LinearProgressIndicator(
            progress = { (step + 1) / 4f },
            color = SgPrimaryBlue,
            trackColor = SgBorder,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (errorText != null) {
                item {
                    Surface(shape = RoundedCornerShape(10.dp), color = SgLiveRed.copy(alpha = 0.16f), border = BorderStroke(1.dp, SgLiveRed), modifier = Modifier.fillMaxWidth()) {
                        Text(errorText ?: "", color = Color.White, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }
            }
            when (step) {
                0 -> {
                    item {
                        Text("Upgrade your existing SG Football account — no second account is created.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("creator_fullname_input"))
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Creator Username*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = email, onValueChange = {}, enabled = false, label = { Text("Verified Email Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country*") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                }
                1 -> {
                    item {
                        Text("Individual organizers without a registered company can use their organizer name.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = orgName, onValueChange = {
                            orgName = it
                            if (orgSlug.isBlank()) orgSlug = it.lowercase().replace(Regex("[^a-z0-9-]"), "-").trim('-').take(28)
                        }, label = { Text("Organization Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("creator_org_name_input"))
                        Spacer(Modifier.height(8.dp))
                        Text("Organization Type", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
                        Spacer(Modifier.height(4.dp))
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OrganizationType.entries.forEach { t ->
                                FilterChip(
                                    selected = orgType == t,
                                    onClick = { orgType = t },
                                    label = { Text(t.label) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423))
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = orgEmail, onValueChange = { orgEmail = it }, label = { Text("Org Email") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = orgPhone, onValueChange = { orgPhone = it }, label = { Text("Contact Phone") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = orgDesc, onValueChange = { orgDesc = it }, label = { Text("Organization Description") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = federation, onValueChange = { federation = it }, label = { Text("Football Association / Federation (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Website") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = socialLinks, onValueChange = { socialLinks = it }, label = { Text("Social Links") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = logoUrl, onValueChange = { logoUrl = it }, label = { Text("Logo URL (optional)") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = coverUrl, onValueChange = { coverUrl = it }, label = { Text("Cover URL (optional)") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                }
                2 -> {
                    item {
                        OutlinedTextField(value = orgSlug, onValueChange = { orgSlug = it.lowercase().replace(Regex("[^a-z0-9._-]"), "") }, label = { Text("Organization Username / URL Slug") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Text("Public URL: sgfootball.app/organization/${orgSlug.ifBlank { "your-org" }}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Enable Public Organization Profile", color = SgTextMain)
                            Switch(checked = publicProfile, onCheckedChange = { publicProfile = it })
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Display Contact Info Publicly", color = SgTextMain)
                            Switch(checked = showContact, onCheckedChange = { showContact = it })
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Default Tournament Visibility", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("PUBLIC", "PRIVATE").forEach { v ->
                                FilterChip(selected = defaultVisibility == v, onClick = { defaultVisibility = v }, label = { Text(v) })
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Default Language", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("en", "es", "fr", "ar", "pt").forEach { lang ->
                                FilterChip(selected = defaultLang == lang, onClick = { defaultLang = lang }, label = { Text(lang.uppercase()) })
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Notify on Goals & Match Events", color = SgTextMain)
                            Switch(checked = notifyGoals, onCheckedChange = { notifyGoals = it })
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Notify on Member Invitations", color = SgTextMain)
                            Switch(checked = notifyInvites, onCheckedChange = { notifyInvites = it })
                        }
                    }
                }
                3 -> {
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = SgCard, border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Account & Organization Summary", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                                Text("Creator: $fullName (@$username)", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                                Text("Email: $email", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                                Text("Organization: $orgName (${orgType.label})", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                                Text("Public URL: /organization/${orgSlug.ifBlank { "org" }}", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                                Text("Visibility: $defaultVisibility · Language: ${defaultLang.uppercase()}", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Surface(shape = RoundedCornerShape(14.dp), color = SgBgSecondary, border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = acceptedTerms, onCheckedChange = { acceptedTerms = it }, modifier = Modifier.testTag("creator_terms_checkbox"))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "I accept the SG Football tournament & organization management rules, fair-play guidelines, and privacy policy.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SgTextMain
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(color = SgBgSecondary, border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step > 0) {
                    OutlinedButton(onClick = { errorText = null; step-- }, modifier = Modifier.weight(1f).height(50.dp)) {
                        Text("Back")
                    }
                }
                Button(
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                    onClick = {
                        when (step) {
                            0 -> {
                                if (fullName.trim().length < 2) errorText = "Enter your full name."
                                else { errorText = null; step = 1 }
                            }
                            1 -> {
                                if (orgName.trim().length < 2) errorText = "Enter your organization name."
                                else { errorText = null; step = 2 }
                            }
                            2 -> { errorText = null; step = 3 }
                            3 -> {
                                if (!acceptedTerms) {
                                    errorText = "Please accept the platform rules to continue."
                                } else {
                                    errorText = null
                                    onSubmit(
                                        fullName, username, phone, country, city,
                                        orgName, orgSlug.ifBlank { orgName.lowercase().replace(Regex("[^a-z0-9-]"), "-") },
                                        orgType.name, logoUrl, coverUrl, orgEmail, orgPhone, website,
                                        orgDesc, federation, socialLinks, publicProfile, showContact,
                                        defaultVisibility, defaultLang, notifyGoals, notifyMatches, notifyInvites, true
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1.5f).height(50.dp).testTag("creator_wizard_next_button")
                ) {
                    if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), color = Color(0xFF001423), strokeWidth = 2.dp)
                    else Text(if (step < 3) "Continue" else "CREATE CREATOR ACCOUNT", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
