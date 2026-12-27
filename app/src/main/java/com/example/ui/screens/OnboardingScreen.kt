package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CountryDoc
import com.example.data.model.DetailedPosition
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.TeamType
import com.example.data.model.UserPreferencesDoc
import com.example.ui.components.AssociationOrTeamLogo
import com.example.ui.components.CountryFlagBadge
import com.example.ui.components.PlayerAvatarOrDefault
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgBgMain
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow

private val ONBOARDING_STEPS = listOf("Countries", "Teams", "Players", "Finish")

@Composable
fun OnboardingScreen(
    countries: List<CountryDoc>,
    teams: List<GlobalTeamDoc>,
    players: List<GlobalPlayerDoc>,
    initialCountryIds: List<String> = emptyList(),
    initialTeamIds: List<String> = emptyList(),
    initialPlayerIds: List<String> = emptyList(),
    initialStep: Int = 0,
    isEditMode: Boolean = false,
    isSaving: Boolean = false,
    onComplete: (countryIds: List<String>, teamIds: List<String>, playerIds: List<String>) -> Unit,
    onSkip: (countryIds: List<String>, teamIds: List<String>, playerIds: List<String>, step: Int) -> Unit,
    onCancelEdit: () -> Unit = {}
) {
    var currentStep by rememberSaveable { mutableIntStateOf(initialStep.coerceIn(0, 3)) }
    var selectedCountryIds by rememberSaveable {
        mutableStateOf(initialCountryIds.distinct().take(UserPreferencesDoc.MAX_FAVORITE_COUNTRIES))
    }
    var selectedTeamIds by rememberSaveable { mutableStateOf(initialTeamIds.distinct()) }
    var selectedPlayerIds by rememberSaveable { mutableStateOf(initialPlayerIds.distinct()) }
    var limitNotice by remember { mutableStateOf<String?>(null) }

    val activeCountries = remember(countries) { countries.filter { it.isActive } }
    val activeTeams = remember(teams) { teams.filter { it.isActive } }
    val activePlayers = remember(players) { players.filter { it.isActiveForOnboarding } }

    BackHandler {
        when {
            currentStep > 0 -> currentStep--
            isEditMode -> onCancelEdit()
            else -> onSkip(selectedCountryIds, selectedTeamIds, selectedPlayerIds, currentStep)
        }
    }

    val progressTarget = (currentStep + 1) / 4f
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(320),
        label = "onboarding_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A1424), SgBgMain, SgBgMain)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top Header: Brand + Skip / Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.sg_football_logo),
                        contentDescription = "SG Football",
                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isEditMode) "MY FOOTBALL PREFERENCES" else "WELCOME TO SG FOOTBALL",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            ),
                            color = SgPrimaryBlue
                        )
                        Text(
                            text = "Make football yours. Follow your favourite countries, teams and players.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SgTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isEditMode) {
                    IconButton(
                        onClick = onCancelEdit,
                        modifier = Modifier.testTag("onboarding_close_edit_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = SgTextSecondary)
                    }
                } else {
                    TextButton(
                        onClick = { onSkip(selectedCountryIds, selectedTeamIds, selectedPlayerIds, currentStep) },
                        enabled = !isSaving,
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text("Skip", color = SgTextSecondary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 4-Step Progress Indicator
            LinearProgressIndicator(
                progress = { animatedProgress },
                color = SgPrimaryBlue,
                trackColor = SgCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ONBOARDING_STEPS.forEachIndexed { idx, label ->
                    val done = idx < currentStep
                    val active = idx == currentStep
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { currentStep = idx }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        done -> SgSuccessGreen
                                        active -> SgPrimaryBlue
                                        else -> SgCard
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = SgBgMain, modifier = Modifier.size(13.dp))
                            } else {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) SgBgMain else SgTextSecondary
                                )
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (active) Color.White else if (done) SgSuccessGreen else SgTextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            AnimatedVisibility(visible = limitNotice != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SgWarningYellow.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SgWarningYellow.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = limitNotice.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = SgWarningYellow,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { limitNotice = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = SgWarningYellow, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Step Body with Smooth Transition
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (slideInHorizontally(tween(260)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(220)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(180)))
                    },
                    label = "onboarding_step_content"
                ) { step ->
                    when (step) {
                        0 -> StepSelectCountries(
                            countries = activeCountries,
                            selectedIds = selectedCountryIds,
                            onToggle = { id ->
                                if (id in selectedCountryIds) {
                                    selectedCountryIds = selectedCountryIds - id
                                    limitNotice = null
                                } else if (selectedCountryIds.size < UserPreferencesDoc.MAX_FAVORITE_COUNTRIES) {
                                    selectedCountryIds = selectedCountryIds + id
                                    limitNotice = null
                                } else {
                                    limitNotice = "Maximum ${UserPreferencesDoc.MAX_FAVORITE_COUNTRIES} countries reached. Remove one to add another."
                                }
                            }
                        )
                        1 -> StepSelectTeams(
                            countries = activeCountries,
                            selectedCountryIds = selectedCountryIds,
                            teams = activeTeams,
                            selectedTeamIds = selectedTeamIds,
                            onToggleTeam = { id ->
                                selectedTeamIds = if (id in selectedTeamIds) selectedTeamIds - id else selectedTeamIds + id
                            }
                        )
                        2 -> StepSelectPlayers(
                            countries = activeCountries,
                            teams = activeTeams,
                            players = activePlayers,
                            selectedCountryIds = selectedCountryIds,
                            selectedPlayerIds = selectedPlayerIds,
                            onTogglePlayer = { id ->
                                selectedPlayerIds = if (id in selectedPlayerIds) selectedPlayerIds - id else selectedPlayerIds + id
                            }
                        )
                        else -> StepConfirmPreferences(
                            countries = activeCountries,
                            teams = activeTeams,
                            players = activePlayers,
                            selectedCountryIds = selectedCountryIds,
                            selectedTeamIds = selectedTeamIds,
                            selectedPlayerIds = selectedPlayerIds,
                            onEditStep = { currentStep = it }
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Footer Navigation Buttons
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SgBgSecondary,
                border = BorderStroke(1.dp, SgBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentStep > 0) {
                        OutlinedButton(
                            onClick = { currentStep--; limitNotice = null },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SgBorder),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("onboarding_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Back")
                        }
                    }
                    Button(
                        onClick = {
                            if (currentStep < 3) {
                                currentStep++
                                limitNotice = null
                            } else {
                                onComplete(selectedCountryIds, selectedTeamIds, selectedPlayerIds)
                            }
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SgPrimaryBlue,
                            contentColor = Color(0xFF001423)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag(if (currentStep == 3) "onboarding_finish_button" else "onboarding_continue_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = Color(0xFF001423),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Saving…", fontWeight = FontWeight.Bold)
                        } else if (currentStep == 3) {
                            Icon(Icons.Default.SportsSoccer, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isEditMode) "SAVE PREFERENCES" else "START EXPLORING SG FOOTBALL",
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text("Continue", fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepSelectCountries(
    countries: List<CountryDoc>,
    selectedIds: List<String>,
    onToggle: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(countries, query) {
        if (query.isBlank()) countries
        else countries.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.officialName.contains(query, ignoreCase = true) ||
                it.countryCode.contains(query, ignoreCase = true) ||
                it.fifaCode.contains(query, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text("Which countries do you follow?", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = SgTextMain)
                Text("Choose up to 3 countries to personalise your football experience.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
            }
            Spacer(Modifier.width(8.dp))
            SelectionCounterPill("${selectedIds.size}/${UserPreferencesDoc.MAX_FAVORITE_COUNTRIES}")
        }

        Spacer(Modifier.height(10.dp))

        OnboardingSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Search countries by name or FIFA code…",
            testTag = "onboarding_country_search"
        )

        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            OnboardingEmptyBox(
                icon = Icons.Default.Public,
                title = if (countries.isEmpty()) "No Countries Available Yet" else "No Matching Countries",
                subtitle = if (countries.isEmpty()) {
                    "Super Admin hasn't published active countries yet. You can continue to browse global teams and players."
                } else "Try another name or code."
            )
        } else {
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val cols = if (maxWidth >= 600.dp) 3 else 2
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.effectiveId }) { country ->
                        val selected = country.effectiveId in selectedIds
                        val disabled = !selected && selectedIds.size >= UserPreferencesDoc.MAX_FAVORITE_COUNTRIES
                        Surface(
                            onClick = { onToggle(country.effectiveId) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) SgAccentBlue.copy(alpha = 0.28f) else SgCard,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) SgPrimaryBlue else SgBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 112.dp)
                                .testTag("country_card_${country.effectiveId}")
                        ) {
                            Box(modifier = Modifier.padding(12.dp)) {
                                if (selected) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = SgPrimaryBlue,
                                        modifier = Modifier.size(22.dp).align(Alignment.TopEnd)
                                    )
                                }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.align(Alignment.CenterStart)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CountryFlagBadge(
                                            countryName = country.name,
                                            countryCode = country.countryCode,
                                            flagUrl = country.flagUrl,
                                            size = 40.dp
                                        )
                                        if (country.associationLogoUrl.startsWith("https://")) {
                                            AssociationOrTeamLogo(
                                                name = country.name,
                                                shortCode = country.fifaCode,
                                                logoUrl = country.associationLogoUrl,
                                                size = 24.dp,
                                                isCircle = true
                                            )
                                        }
                                    }
                                    Text(
                                        text = country.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (disabled) SgTextSecondary else Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = country.fifaCode.ifBlank { country.countryCode }.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) SgSecondaryBlue else SgTextSecondary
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepSelectTeams(
    countries: List<CountryDoc>,
    selectedCountryIds: List<String>,
    teams: List<GlobalTeamDoc>,
    selectedTeamIds: List<String>,
    onToggleTeam: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var countryFilter by remember { mutableStateOf<String?>(null) } // null = all selected countries (or all if none)
    var typeFilter by remember { mutableStateOf("ALL") } // ALL, CLUB, NATIONAL_TEAM
    var showAllGlobal by remember { mutableStateOf(selectedCountryIds.isEmpty()) }

    val countryById = remember(countries) { countries.associateBy { it.effectiveId } }
    val selectedCountryNames = remember(selectedCountryIds, countryById) {
        selectedCountryIds.mapNotNull { countryById[it]?.name?.lowercase() }.toSet()
    }

    val filtered = remember(teams, query, countryFilter, typeFilter, showAllGlobal, selectedCountryIds, selectedCountryNames) {
        teams.filter { t ->
            val matchesCountryScope = when {
                countryFilter != null -> {
                    val filterName = countryById[countryFilter]?.name?.lowercase().orEmpty()
                    t.countryId == countryFilter ||
                        (filterName.isNotBlank() && t.country.equals(filterName, ignoreCase = true))
                }
                !showAllGlobal && selectedCountryIds.isNotEmpty() -> {
                    t.countryId in selectedCountryIds ||
                        t.country.lowercase() in selectedCountryNames
                }
                else -> true
            }
            val matchesType = when (typeFilter) {
                "CLUB" -> !t.isNationalTeam
                "NATIONAL_TEAM" -> t.isNationalTeam
                else -> true
            }
            val matchesQuery = query.isBlank() ||
                t.name.contains(query, ignoreCase = true) ||
                t.shortName.contains(query, ignoreCase = true) ||
                t.country.contains(query, ignoreCase = true)
            matchesCountryScope && matchesType && matchesQuery
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text("Choose your favourite teams", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = SgTextMain)
                Text("Follow the clubs and national teams you support.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
            }
            Spacer(Modifier.width(8.dp))
            SelectionCounterPill("${selectedTeamIds.size} selected")
        }

        Spacer(Modifier.height(10.dp))

        OnboardingSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Search clubs or national teams…",
            testTag = "onboarding_team_search"
        )

        Spacer(Modifier.height(8.dp))

        // Country & Category Filter Strip
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (selectedCountryIds.isNotEmpty()) {
                item {
                    FilterChip(
                        selected = countryFilter == null && !showAllGlobal,
                        onClick = { countryFilter = null; showAllGlobal = false },
                        label = { Text("My Countries") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = SgBgMain)
                    )
                }
                items(selectedCountryIds) { cId ->
                    val c = countryById[cId]
                    if (c != null) {
                        FilterChip(
                            selected = countryFilter == cId,
                            onClick = { countryFilter = if (countryFilter == cId) null else cId; showAllGlobal = false },
                            label = { Text(c.name) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = SgBgMain)
                        )
                    }
                }
            }
            item {
                FilterChip(
                    selected = showAllGlobal && countryFilter == null,
                    onClick = { showAllGlobal = true; countryFilter = null },
                    label = { Text("All Countries") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = SgBgMain)
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
            listOf("ALL" to "All Types", "CLUB" to "Clubs", "NATIONAL_TEAM" to "National Teams").forEach { (key, lbl) ->
                item {
                    FilterChip(
                        selected = typeFilter == key,
                        onClick = { typeFilter = key },
                        label = { Text(lbl) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgAccentBlue, selectedLabelColor = Color.White)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            OnboardingEmptyBox(
                icon = Icons.Default.Groups,
                title = "No Teams Found",
                subtitle = if (!showAllGlobal && selectedCountryIds.isNotEmpty()) {
                    "No registered teams match your selected countries yet. Tap 'All Countries' above to explore all global teams."
                } else {
                    "No active global teams are registered yet. You can continue and add teams anytime from Profile."
                }
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                items(filtered, key = { it.id }) { team ->
                    val selected = team.id in selectedTeamIds
                    val countryDoc = countryById[team.countryId]
                    Surface(
                        onClick = { onToggleTeam(team.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) SgAccentBlue.copy(alpha = 0.25f) else SgCard,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) SgPrimaryBlue else SgBorder),
                        modifier = Modifier.fillMaxWidth().testTag("team_pick_card_${team.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AssociationOrTeamLogo(
                                name = team.name,
                                shortCode = team.shortName,
                                logoUrl = team.logoUrl,
                                accentHex = team.primaryColorHex,
                                size = 46.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = team.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CountryFlagBadge(
                                        countryName = countryDoc?.name ?: team.country,
                                        countryCode = countryDoc?.countryCode.orEmpty(),
                                        flagUrl = countryDoc?.flagUrl.orEmpty(),
                                        size = 18.dp
                                    )
                                    Text(
                                        text = countryDoc?.name ?: team.country.ifBlank { "Global" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SgTextSecondary,
                                        maxLines = 1
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (team.isNationalTeam) SgWarningYellow.copy(alpha = 0.16f) else SgPrimaryBlue.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = if (team.isNationalTeam) TeamType.NATIONAL_TEAM.label else TeamType.CLUB.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (team.isNationalTeam) SgWarningYellow else SgSecondaryBlue,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            if (selected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = SgPrimaryBlue, modifier = Modifier.size(24.dp))
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(SgBgSecondary)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepSelectPlayers(
    countries: List<CountryDoc>,
    teams: List<GlobalTeamDoc>,
    players: List<GlobalPlayerDoc>,
    selectedCountryIds: List<String>,
    selectedPlayerIds: List<String>,
    onTogglePlayer: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var posFilter by remember { mutableStateOf("ALL") } // ALL, GK, DEF, MID, FWD
    var teamFilter by remember { mutableStateOf<String?>(null) }
    var countryFilter by remember { mutableStateOf<String?>(null) }

    val countryById = remember(countries) { countries.associateBy { it.effectiveId } }
    val teamById = remember(teams) { teams.associateBy { it.id } }

    val filtered = remember(players, query, posFilter, teamFilter, countryFilter, countryById) {
        players.filter { p ->
            val matchesQuery = query.isBlank() ||
                p.fullName.contains(query, ignoreCase = true) ||
                p.teamName.contains(query, ignoreCase = true) ||
                p.nationality.contains(query, ignoreCase = true)
            val macroPos = DetailedPosition.toMacroPosition(p.effectivePrimaryPosition())
            val matchesPos = posFilter == "ALL" || macroPos == posFilter
            val matchesTeam = teamFilter == null || p.effectiveTeamId() == teamFilter
            val matchesCountry = countryFilter == null || run {
                val cName = countryById[countryFilter]?.name.orEmpty()
                p.nationalityCountryId == countryFilter ||
                    (cName.isNotBlank() && p.nationality.equals(cName, ignoreCase = true))
            }
            matchesQuery && matchesPos && matchesTeam && matchesCountry
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text("Choose your favourite players", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = SgTextMain)
                Text("Follow the players you want to keep up with.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
            }
            Spacer(Modifier.width(8.dp))
            SelectionCounterPill("${selectedPlayerIds.size} selected")
        }

        Spacer(Modifier.height(10.dp))

        OnboardingSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Search players by name, team or nationality…",
            testTag = "onboarding_player_search"
        )

        Spacer(Modifier.height(8.dp))

        // Position Filters
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ALL" to "All Pos", "GK" to "GK", "DEF" to "DEF", "MID" to "MID", "FWD" to "FWD").forEach { (key, label) ->
                item {
                    FilterChip(
                        selected = posFilter == key,
                        onClick = { posFilter = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = SgBgMain)
                    )
                }
            }
        }

        // Country & Team quick filters
        if (selectedCountryIds.isNotEmpty() || teams.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                items(selectedCountryIds) { cId ->
                    val c = countryById[cId]
                    if (c != null) {
                        FilterChip(
                            selected = countryFilter == cId,
                            onClick = { countryFilter = if (countryFilter == cId) null else cId },
                            label = { Text(c.name) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgAccentBlue, selectedLabelColor = Color.White)
                        )
                    }
                }
                items(teams.take(10), key = { "tf_${it.id}" }) { t ->
                    FilterChip(
                        selected = teamFilter == t.id,
                        onClick = { teamFilter = if (teamFilter == t.id) null else t.id },
                        label = { Text(t.shortName.ifBlank { t.name.take(10) }) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgAccentBlue, selectedLabelColor = Color.White)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            OnboardingEmptyBox(
                icon = Icons.Default.Person,
                title = "No Players Found",
                subtitle = "No active global player profiles match your current filters. Clear a filter or continue to Finish."
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                items(filtered, key = { it.id }) { player ->
                    val selected = player.id in selectedPlayerIds
                    val teamDoc = teamById[player.effectiveTeamId()]
                    val cDoc = countryById[player.nationalityCountryId]
                    Surface(
                        onClick = { onTogglePlayer(player.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) SgAccentBlue.copy(alpha = 0.25f) else SgCard,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) SgPrimaryBlue else SgBorder),
                        modifier = Modifier.fillMaxWidth().testTag("player_pick_card_${player.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayerAvatarOrDefault(
                                fullName = player.fullName,
                                photoUrl = player.photoUrl,
                                size = 48.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = player.fullName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (teamDoc != null) {
                                        AssociationOrTeamLogo(
                                            name = teamDoc.name,
                                            shortCode = teamDoc.shortName,
                                            logoUrl = teamDoc.logoUrl,
                                            accentHex = teamDoc.primaryColorHex,
                                            size = 18.dp
                                        )
                                    }
                                    Text(
                                        text = player.teamName.ifBlank { teamDoc?.name ?: "Free Agent" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SgTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CountryFlagBadge(
                                        countryName = cDoc?.name ?: player.nationality,
                                        countryCode = cDoc?.countryCode.orEmpty(),
                                        flagUrl = cDoc?.flagUrl.orEmpty(),
                                        size = 16.dp
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = SgPrimaryBlue.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = player.effectivePrimaryPosition(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = SgSecondaryBlue,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                    Text(
                                        text = "#${player.shirtNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SgTextSecondary
                                    )
                                }
                            }
                            if (selected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = SgPrimaryBlue, modifier = Modifier.size(24.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepConfirmPreferences(
    countries: List<CountryDoc>,
    teams: List<GlobalTeamDoc>,
    players: List<GlobalPlayerDoc>,
    selectedCountryIds: List<String>,
    selectedTeamIds: List<String>,
    selectedPlayerIds: List<String>,
    onEditStep: (Int) -> Unit
) {
    val selectedCountries = remember(countries, selectedCountryIds) {
        selectedCountryIds.mapNotNull { id -> countries.firstOrNull { it.effectiveId == id } }
    }
    val selectedTeams = remember(teams, selectedTeamIds) {
        selectedTeamIds.mapNotNull { id -> teams.firstOrNull { it.id == id } }
    }
    val selectedPlayers = remember(players, selectedPlayerIds) {
        selectedPlayerIds.mapNotNull { id -> players.firstOrNull { it.id == id } }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 12.dp)
    ) {
        item {
            Text(
                text = "You're almost ready!",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
            Text(
                text = "Review your favourites below. You can change them anytime from Profile → My Football Preferences.",
                style = MaterialTheme.typography.bodySmall,
                color = SgTextSecondary
            )
        }

        // Countries Summary
        item {
            SummaryCard(
                title = "Favourite Countries (${selectedCountries.size}/${UserPreferencesDoc.MAX_FAVORITE_COUNTRIES})",
                icon = Icons.Default.Flag,
                onEdit = { onEditStep(0) }
            ) {
                if (selectedCountries.isEmpty()) {
                    Text("No countries selected yet — tap Edit to choose up to 3.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        selectedCountries.forEach { c ->
                            Surface(shape = RoundedCornerShape(10.dp), color = SgBgSecondary, border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.4f))) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CountryFlagBadge(c.name, c.countryCode, c.flagUrl, size = 20.dp)
                                    Text(c.name, style = MaterialTheme.typography.labelMedium, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Teams Summary
        item {
            SummaryCard(
                title = "Favourite Teams (${selectedTeams.size})",
                icon = Icons.Default.Groups,
                onEdit = { onEditStep(1) }
            ) {
                if (selectedTeams.isEmpty()) {
                    Text("No teams selected yet — we'll still show trending matches and recommendations.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        selectedTeams.forEach { t ->
                            Surface(shape = RoundedCornerShape(10.dp), color = SgBgSecondary, border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.4f))) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AssociationOrTeamLogo(t.name, t.shortName, t.logoUrl, t.primaryColorHex, size = 22.dp)
                                    Text(t.name, style = MaterialTheme.typography.labelMedium, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Players Summary
        item {
            SummaryCard(
                title = "Favourite Players (${selectedPlayers.size})",
                icon = Icons.Default.Person,
                onEdit = { onEditStep(2) }
            ) {
                if (selectedPlayers.isEmpty()) {
                    Text("No players selected yet — you can follow players anytime.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        selectedPlayers.forEach { p ->
                            Surface(shape = RoundedCornerShape(10.dp), color = SgBgSecondary, border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.4f))) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PlayerAvatarOrDefault(p.fullName, p.photoUrl, size = 22.dp)
                                    Text(p.fullName, style = MaterialTheme.typography.labelMedium, color = Color.White)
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
private fun SummaryCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onEdit: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SgCard,
        border = BorderStroke(1.dp, SgBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                }
                TextButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = SgSecondaryBlue, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit", color = SgSecondaryBlue, fontWeight = FontWeight.Bold)
                }
            }
            content()
        }
    }
}

@Composable
private fun SelectionCounterPill(text: String) {
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = SgPrimaryBlue.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.6f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = SgSecondaryBlue,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun OnboardingSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SgSecondaryBlue) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Default.Close, contentDescription = "Clear search", tint = SgTextSecondary)
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SgPrimaryBlue,
            unfocusedBorderColor = SgBorder,
            focusedContainerColor = SgBgSecondary,
            unfocusedContainerColor = SgBgSecondary,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White
        ),
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    )
}

@Composable
private fun OnboardingEmptyBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SgBgSecondary,
        border = BorderStroke(1.dp, SgBorder),
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = SgSecondaryBlue, modifier = Modifier.size(38.dp))
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White, textAlign = TextAlign.Center)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary, textAlign = TextAlign.Center)
        }
    }
}
