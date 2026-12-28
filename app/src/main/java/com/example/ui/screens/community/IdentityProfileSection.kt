package com.example.ui.screens.community

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AchievementDefinitionDoc
import com.example.data.model.ApprovedProfileBackgrounds
import com.example.data.model.DefaultXpSystem
import com.example.data.model.FantasyTeamDoc
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.PublicProfileDoc
import com.example.data.model.UserAchievementDoc
import com.example.data.model.UserBlockDoc
import com.example.data.model.UserFollowDoc
import com.example.data.model.UserXpDoc
import com.example.data.model.XpConfigDoc
import com.example.data.model.XpTransactionDoc
import com.example.ui.components.parseHexColor
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FootballIdentityCard(
    profile: PublicProfileDoc?,
    fallbackName: String,
    fallbackPhoto: String,
    xp: UserXpDoc?,
    xpConfig: XpConfigDoc,
    followersCount: Int,
    followingCount: Int,
    badges: List<UserAchievementDoc>,
    badgeDefs: List<AchievementDefinitionDoc>,
    transactions: List<XpTransactionDoc>,
    globalTeams: List<GlobalTeamDoc>,
    globalPlayers: List<GlobalPlayerDoc>,
    favoriteTeamIds: List<String>,
    favoritePlayerIds: List<String>,
    myFantasyTeams: List<FantasyTeamDoc>,
    publicDirectory: List<PublicProfileDoc>,
    followingList: List<UserFollowDoc>,
    blockedList: List<UserBlockDoc>,
    onSaveIdentity: (PublicProfileDoc, Uri?) -> Unit,
    onToggleFollow: (PublicProfileDoc) -> Unit,
    onBlockUser: (String, String) -> Unit,
    onUnblockUser: (String) -> Unit,
    onReportUser: (String, String) -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenPolls: () -> Unit,
    onOpenFantasy: () -> Unit
) {
    val tabs = listOf("Overview", "Activity", "Fav Teams", "Fav Players", "Badges", "Predictions", "Fantasy")
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCustomize by remember { mutableStateOf(false) }
    var showCommunity by remember { mutableStateOf(false) }

    val bg = ApprovedProfileBackgrounds.byId(profile?.profileBgId)
    val totalXp = xp?.totalXp ?: profile?.xp ?: 0L
    val currentLevel = DefaultXpSystem.resolveLevel(totalXp, xpConfig.levels)
    val nextLevel = DefaultXpSystem.nextLevel(currentLevel.level, xpConfig.levels)
    val levelProgress = if (nextLevel != null) {
        val span = (nextLevel.minXp - currentLevel.minXp).coerceAtLeast(1L)
        ((totalXp - currentLevel.minXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    } else 1f

    if (showCustomize) {
        IdentityCustomizeDialog(
            initial = profile ?: PublicProfileDoc(displayName = fallbackName, photoUrl = fallbackPhoto),
            globalTeams = globalTeams,
            globalPlayers = globalPlayers,
            onDismiss = { showCustomize = false },
            onSave = { updated, uri ->
                onSaveIdentity(updated, uri)
                showCustomize = false
            }
        )
    }

    if (showCommunity) {
        CommunityDirectoryDialog(
            profiles = publicDirectory,
            followingIds = followingList.map { it.targetUserId }.toSet(),
            blockedIds = blockedList.map { it.blockedUserId }.toSet(),
            myUid = profile?.effectiveUserId.orEmpty(),
            onDismiss = { showCommunity = false },
            onToggleFollow = onToggleFollow,
            onBlock = onBlockUser,
            onUnblock = onUnblockUser,
            onReport = onReportUser
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Football Identity Banner
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, parseHexColor(bg.accentHex).copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(Brush.linearGradient(listOf(parseHexColor(bg.startColorHex), parseHexColor(bg.endColorHex))))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .border(2.dp, parseHexColor(bg.accentHex), CircleShape)
                            .background(Color(0xFF0B1220)),
                        contentAlignment = Alignment.Center
                    ) {
                        val photo = profile?.photoUrl?.ifBlank { fallbackPhoto }.orEmpty()
                        if (photo.isNotBlank()) {
                            AsyncImage(model = photo, contentDescription = "Identity avatar", contentScale = ContentScale.Crop, modifier = Modifier.clip(CircleShape))
                        } else {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = parseHexColor(bg.accentHex), modifier = Modifier.size(28.dp))
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            profile?.displayName?.ifBlank { fallbackName } ?: fallbackName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val handle = profile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "SG Supporter"
                        Text(
                            "$handle · Lv ${currentLevel.level} ${currentLevel.title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = parseHexColor(currentLevel.badgeColorHex)
                        )
                        if (!profile?.mainTeamName.isNullOrBlank() || !profile?.mainPlayerName.isNullOrBlank()) {
                            Text(
                                listOfNotNull(
                                    profile?.mainTeamName?.takeIf { it.isNotBlank() },
                                    profile?.mainPlayerName?.takeIf { it.isNotBlank() }
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                if (!profile?.bio.isNullOrBlank()) {
                    Text(profile?.bio.orEmpty(), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f))
                }

                // XP Progress Bar
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$totalXp XP", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        Text(
                            if (nextLevel != null) "${nextLevel.minXp - totalXp} XP to ${nextLevel.title}" else "Max Level Reached",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { levelProgress },
                        color = parseHexColor(bg.accentHex),
                        trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(6.dp))
                    )
                }

                // Community Stats Row
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StatMiniPill("Followers", followersCount.toString())
                    StatMiniPill("Following", followingCount.toString())
                    StatMiniPill("Badges", badges.size.toString())
                    StatMiniPill("Polls", (xp?.pollsVotedCount ?: 0L).toString())
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showCustomize = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = parseHexColor(bg.accentHex), contentColor = Color(0xFF001423)),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("identity_customize_button")
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Customize", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showCommunity = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("identity_community_button")
                    ) {
                        Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Fans", maxLines = 1)
                    }
                }
            }
        }

        // 7 Identity Profile Tabs
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
            items(tabs.indices.toList()) { idx ->
                val active = selectedTab == idx
                FilterChip(
                    selected = active,
                    onClick = { selectedTab = idx },
                    label = { Text(tabs[idx]) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SgPrimaryBlue,
                        selectedLabelColor = Color(0xFF001423)
                    ),
                    modifier = Modifier.testTag("identity_tab_$idx")
                )
            }
        }

        // Active Tab Panel
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (selectedTab) {
                    0 -> { // Overview
                        Text("Football Identity Overview", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                        Text(
                            "Public visibility: ${if (profile?.isPublicProfile != false) "Public" else "Private"} · " +
                                "Country: ${profile?.countryName?.ifBlank { "Global" } ?: "Global"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onOpenQuiz, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Quiz XP", maxLines = 1)
                            }
                            OutlinedButton(onClick = onOpenPolls, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Polls", maxLines = 1)
                            }
                            OutlinedButton(onClick = onOpenFantasy, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Icon(Icons.Default.SportsSoccer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Fantasy", maxLines = 1)
                            }
                        }
                    }
                    1 -> { // Activity
                        Text("Recent XP & Activity Ledger", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                        if (transactions.isEmpty()) {
                            Text("No XP transactions yet. Vote in a poll, save a fantasy squad, or take a quiz!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            transactions.take(10).forEach { tx ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(tx.description.ifBlank { tx.eventType }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                                    Text("+${tx.xpAmount} XP", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgSuccessGreen)
                                }
                            }
                        }
                    }
                    2 -> { // Favourite Teams
                        Text("Favourite Clubs & National Teams", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                        val favTeams = globalTeams.filter { it.id in favoriteTeamIds }
                        if (favTeams.isEmpty()) {
                            Text("Follow teams during setup or edit your football preferences below.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                favTeams.forEach { t ->
                                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface) {
                                        Text(t.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                    }
                                }
                            }
                        }
                    }
                    3 -> { // Favourite Players
                        Text("Favourite Players", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                        val favPlayers = globalPlayers.filter { it.id in favoritePlayerIds }
                        if (favPlayers.isEmpty()) {
                            Text("No favourite players saved yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                favPlayers.forEach { p ->
                                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface) {
                                        Text("${p.fullName} (${p.position})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                    }
                                }
                            }
                        }
                    }
                    4 -> { // Achievements
                        Text("Badges (${badges.size}/${badgeDefs.size})", style = MaterialTheme.typography.titleSmall, color = SgWarningYellow)
                        val earnedSet = badges.map { it.badgeId }.toSet()
                        badgeDefs.forEach { def ->
                            val earned = def.badgeId in earnedSet
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(
                                    if (earned) Icons.Default.CheckCircle else Icons.Default.MilitaryTech,
                                    contentDescription = null,
                                    tint = if (earned) parseHexColor(def.colorHex) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(def.name, style = MaterialTheme.typography.labelLarge, color = if (earned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(def.unlockCondition, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("+${def.xpReward} XP", style = MaterialTheme.typography.labelSmall, color = if (earned) SgSuccessGreen else SgSecondaryBlue)
                            }
                        }
                    }
                    5 -> { // Predictions
                        Text("Predictions Summary", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                        Text(
                            "Predictions submitted: ${xp?.predictionsCount ?: 0} · Exact scores: ${xp?.exactPredictionsCount ?: 0}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    6 -> { // Fantasy Football
                        Text("My Fantasy Football", style = MaterialTheme.typography.titleSmall, color = SgSuccessGreen)
                        if (myFantasyTeams.isEmpty()) {
                            Text("Build your Fantasy XI to earn XP & digital badges.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            myFantasyTeams.forEach { ft ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${ft.teamName} (${ft.formation})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${ft.totalPoints} pts", style = MaterialTheme.typography.labelLarge, color = SgSuccessGreen)
                                }
                            }
                        }
                        Button(onClick = onOpenFantasy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open SG Fantasy")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IdentityCustomizeDialog(
    initial: PublicProfileDoc,
    globalTeams: List<GlobalTeamDoc>,
    globalPlayers: List<GlobalPlayerDoc>,
    onDismiss: () -> Unit,
    onSave: (PublicProfileDoc, Uri?) -> Unit
) {
    var username by remember { mutableStateOf(initial.username) }
    var displayName by remember { mutableStateOf(initial.displayName) }
    var bio by remember { mutableStateOf(initial.bio) }
    var selectedBg by remember { mutableStateOf(initial.profileBgId.ifBlank { "stadium_night" }) }
    var mainTeamId by remember { mutableStateOf(initial.mainTeamId) }
    var mainTeamName by remember { mutableStateOf(initial.mainTeamName) }
    var mainPlayerId by remember { mutableStateOf(initial.mainPlayerId) }
    var mainPlayerName by remember { mutableStateOf(initial.mainPlayerName) }
    var isPublic by remember { mutableStateOf(initial.isPublicProfile) }
    var showBio by remember { mutableStateOf(initial.showBio) }
    var showFavorites by remember { mutableStateOf(initial.showFavorites) }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedPhotoUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize Football Identity") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (pickedPhotoUri != null) "Photo Selected" else "Choose Profile Photo")
                }
                OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Display Name") }, singleLine = true)
                OutlinedTextField(value = username, onValueChange = { username = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' } }, label = { Text("Username") }, singleLine = true)
                OutlinedTextField(value = bio, onValueChange = { bio = it.take(300) }, label = { Text("Football Biography") }, minLines = 2, maxLines = 3)

                Text("Profile Background", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ApprovedProfileBackgrounds.all.forEach { bg ->
                        val active = selectedBg == bg.id
                        FilterChip(
                            selected = active,
                            onClick = { selectedBg = bg.id },
                            label = { Text(bg.name) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = parseHexColor(bg.accentHex), selectedLabelColor = Color(0xFF001423))
                        )
                    }
                }

                if (globalTeams.isNotEmpty()) {
                    Text("Main Team", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(globalTeams.take(20)) { t ->
                            FilterChip(
                                selected = mainTeamId == t.id,
                                onClick = { mainTeamId = t.id; mainTeamName = t.name },
                                label = { Text(t.shortName.ifBlank { t.name.take(10) }) }
                            )
                        }
                    }
                }

                if (globalPlayers.isNotEmpty()) {
                    Text("Favourite Player", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(globalPlayers.take(20)) { p ->
                            FilterChip(
                                selected = mainPlayerId == p.id,
                                onClick = { mainPlayerId = p.id; mainPlayerName = p.fullName },
                                label = { Text(p.fullName.take(14)) }
                            )
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Public Profile", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show Bio Publicly", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = showBio, onCheckedChange = { showBio = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show Favourites Publicly", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = showFavorites, onCheckedChange = { showFavorites = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            username = username.trim(),
                            displayName = displayName.trim().ifBlank { initial.displayName },
                            bio = bio.trim(),
                            profileBgId = selectedBg,
                            mainTeamId = mainTeamId,
                            mainTeamName = mainTeamName,
                            mainPlayerId = mainPlayerId,
                            mainPlayerName = mainPlayerName,
                            isPublicProfile = isPublic,
                            showBio = showBio,
                            showFavorites = showFavorites
                        ),
                        pickedPhotoUri
                    )
                }
            ) { Text("Save Identity") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CommunityDirectoryDialog(
    profiles: List<PublicProfileDoc>,
    followingIds: Set<String>,
    blockedIds: Set<String>,
    myUid: String,
    onDismiss: () -> Unit,
    onToggleFollow: (PublicProfileDoc) -> Unit,
    onBlock: (String, String) -> Unit,
    onUnblock: (String) -> Unit,
    onReport: (String, String) -> Unit
) {
    var reportTarget by remember { mutableStateOf<PublicProfileDoc?>(null) }
    var reportReason by remember { mutableStateOf("") }

    if (reportTarget != null) {
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            title = { Text("Report ${reportTarget?.displayName}") },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it },
                    label = { Text("Reason for report") },
                    minLines = 2
                )
            },
            confirmButton = {
                Button(onClick = {
                    reportTarget?.let { onReport(it.effectiveUserId, reportReason) }
                    reportTarget = null
                    reportReason = ""
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { reportTarget = null }) { Text("Cancel") } }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("SG Football Fans") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val others = profiles.filter { it.effectiveUserId != myUid }
                if (others.isEmpty()) {
                    Text("No other public fan profiles found yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    others.forEach { user ->
                        val isFollowing = user.effectiveUserId in followingIds
                        val isBlocked = user.effectiveUserId in blockedIds
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Column(Modifier.weight(1f)) {
                                        Text(user.displayName.ifBlank { user.username.ifBlank { "Fan" } }, style = MaterialTheme.typography.titleSmall)
                                        Text("Lv ${user.level} · ${user.xp} XP · ${user.mainTeamName.ifBlank { "Global Fan" }}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                                    }
                                    if (!isBlocked) {
                                        Button(
                                            onClick = { onToggleFollow(user) },
                                            modifier = Modifier.heightIn(min = 40.dp)
                                        ) {
                                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isFollowing) "Following" else "Follow", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = {
                                        if (isBlocked) onUnblock(user.effectiveUserId) else onBlock(user.effectiveUserId, user.displayName)
                                    }) {
                                        Icon(Icons.Default.Block, contentDescription = null, tint = SgLiveRed, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isBlocked) "Unblock" else "Block", color = SgLiveRed, style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(onClick = { reportTarget = user }) {
                                        Icon(Icons.Default.Flag, contentDescription = null, tint = SgWarningYellow, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Report", color = SgWarningYellow, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
