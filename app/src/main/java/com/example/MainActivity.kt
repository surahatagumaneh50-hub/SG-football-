package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.local.LocalizedStrings
import com.example.data.local.PreferencesManager
import com.example.data.model.UiState
import com.example.data.remote.AdminRepository
import com.example.data.remote.ConnectedRegistryRepository
import com.example.data.remote.CreatorOrgRepository
import com.example.data.remote.LineupRepository
import com.example.data.remote.SgFootballRepository
import com.example.data.remote.isEmailVerificationRequired
import com.example.data.remote.resolveAuthProvider
import com.example.data.remote.signOutUser
import com.example.ui.components.SgBottomNavBar
import com.example.ui.components.SgBrandHeader
import com.example.ui.components.SgQuickNavStrip
import com.example.ui.components.SgSideNavRail
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.AuthViewMode
import com.example.ui.screens.CreateTournamentScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.MatchDetailScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.TournamentAdminScreen
import com.example.ui.screens.TournamentDetailScreen
import com.example.ui.screens.TournamentsScreen
import com.example.ui.screens.admin.SuperAdminScreen
import com.example.ui.screens.creator.BecomeCreatorIntroScreen
import com.example.ui.screens.creator.CreatorDashboardScreen
import com.example.ui.screens.creator.CreatorRegistrationWizardScreen
import com.example.ui.screens.creator.OrganizationMembersScreen
import com.example.ui.screens.creator.OrganizationPublicPageScreen
import com.example.ui.theme.SgFootballTheme
import com.example.viewmodel.CreatorViewModel
import com.example.viewmodel.SgFootballViewModel
import com.example.viewmodel.SuperAdminViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            SgFootballAppRoot()
        }
    }
}

@Composable
fun SgFootballAppRoot() {
    val context = LocalContext.current
    val prefsManager = remember { PreferencesManager(context.applicationContext) }
    val localPrefs by prefsManager.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = com.example.data.local.LocalAppPreferences()
    )
    val strings = remember(localPrefs.languageCode) { LocalizedStrings.forCode(localPrefs.languageCode) }
    val layoutDir = remember(localPrefs.languageCode) { LocalizedStrings.layoutDirection(localPrefs.languageCode) }

    val firebaseReady = remember(context) {
        try {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        } catch (_: Exception) {
            false
        }
    }

    var currentUser by remember(firebaseReady) {
        mutableStateOf(if (firebaseReady) Firebase.auth.currentUser else null)
    }
    var guestMode by remember { mutableStateOf(false) }
    val rootScope = rememberCoroutineScope()

    if (firebaseReady) {
        DisposableEffect(Unit) {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
                if (auth.currentUser != null) guestMode = false
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }
    }

    val needsEmailVerification = if (firebaseReady) isEmailVerificationRequired(currentUser) else false

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        SgFootballTheme(darkTheme = localPrefs.darkTheme) {
            if (!firebaseReady && !guestMode) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "SG Football",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "This APK was built without Firebase configuration (app/google-services.json). Add GOOGLE_SERVICES_JSON as a GitHub Actions secret and rebuild the APK to enable login and live data.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(onClick = { guestMode = true }) {
                            Text("Open in Preview Mode")
                        }
                    }
                }
            } else if ((currentUser == null && !guestMode) || needsEmailVerification) {
                AuthScreen(
                    strings = strings,
                    localPrefs = localPrefs,
                    initialMode = if (needsEmailVerification) AuthViewMode.VERIFY_EMAIL else AuthViewMode.LOGIN,
                    pendingVerificationEmail = currentUser?.email.orEmpty(),
                    onSaveRememberMe = { rem, em ->
                        rootScope.launch { prefsManager.setRememberMeEmail(rem, em) }
                    },
                    onAuthSuccess = { currentUser = if (firebaseReady) Firebase.auth.currentUser else null },
                    onContinueGuest = { guestMode = true }
                )
            } else {
                val uid = currentUser?.uid
                val provider = resolveAuthProvider(currentUser)
                val isVerified = currentUser?.isEmailVerified ?: false
                val sessionKey = uid ?: "guest_demo_session"
                key(sessionKey) {
                    val vm: SgFootballViewModel = viewModel(
                        key = sessionKey,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = if (uid != null) {
                                    val dbId = app.getString(R.string.firestore_database_id)
                                    FirebaseFirestore.getInstance(dbId)
                                } else null
                                val repo = db?.let { SgFootballRepository(it) }
                                val connRepo = db?.let { ConnectedRegistryRepository(it) }
                                val admRepo = db?.let { AdminRepository(it) }
                                val lRepo = db?.let { LineupRepository(it) }
                                SgFootballViewModel(
                                    repository = repo,
                                    preferencesManager = PreferencesManager(app.applicationContext),
                                    currentUserId = uid,
                                    userDisplayName = currentUser?.displayName ?: "",
                                    userPhotoUrl = currentUser?.photoUrl?.toString() ?: "",
                                    authProvider = provider,
                                    emailVerified = isVerified,
                                    connectedRepository = connRepo,
                                    adminRepository = admRepo,
                                    lineupRepository = lRepo
                                )
                            }
                        }
                    )
                    val creatorVm: CreatorViewModel = viewModel(
                        key = "creator_$sessionKey",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = if (uid != null) {
                                    val dbId = app.getString(R.string.firestore_database_id)
                                    FirebaseFirestore.getInstance(dbId)
                                } else null
                                CreatorViewModel(
                                    repo = db?.let { CreatorOrgRepository(it) },
                                    currentUserId = uid,
                                    currentUserEmail = currentUser?.email ?: ""
                                )
                            }
                        }
                    )
                    SgFootballMainShell(
                        viewModel = vm,
                        creatorViewModel = creatorVm,
                        strings = strings,
                        userEmail = currentUser?.email,
                        userDisplayName = currentUser?.displayName,
                        userPhotoUrl = currentUser?.photoUrl?.toString() ?: "",
                        onRequestSignIn = { guestMode = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun SgFootballMainShell(
    viewModel: SgFootballViewModel,
    creatorViewModel: CreatorViewModel,
    strings: com.example.data.local.AppStrings,
    userEmail: String?,
    userDisplayName: String?,
    userPhotoUrl: String,
    onRequestSignIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val localPrefs by viewModel.localPrefs.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val myTournamentsState by viewModel.myTournamentsState.collectAsStateWithLifecycle()
    val publicTournamentsState by viewModel.publicTournamentsState.collectAsStateWithLifecycle()
    val activeTournament by viewModel.activeTournament.collectAsStateWithLifecycle()
    val activeTeams by viewModel.activeTeams.collectAsStateWithLifecycle()
    val activePlayers by viewModel.activePlayers.collectAsStateWithLifecycle()
    val activeMatches by viewModel.activeMatches.collectAsStateWithLifecycle()
    val activeNews by viewModel.activeNews.collectAsStateWithLifecycle()
    val activeMedia by viewModel.activeMedia.collectAsStateWithLifecycle()
    val activeAuditLogs by viewModel.activeAuditLogs.collectAsStateWithLifecycle()
    val globalTeams by viewModel.globalTeams.collectAsStateWithLifecycle()
    val globalPlayers by viewModel.globalPlayers.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val actionBusy by viewModel.actionBusy.collectAsStateWithLifecycle()

    val creatorProfile by creatorViewModel.creatorProfile.collectAsStateWithLifecycle()
    val myOrganizations by creatorViewModel.myOrganizations.collectAsStateWithLifecycle()
    val publicOrganizations by creatorViewModel.publicOrganizations.collectAsStateWithLifecycle()
    val activeOrganization by creatorViewModel.activeOrganization.collectAsStateWithLifecycle()
    val activePublicOrg by creatorViewModel.activePublicOrg.collectAsStateWithLifecycle()
    val activeOrgMembers by creatorViewModel.activeOrgMembers.collectAsStateWithLifecycle()
    val activeOrgInvitations by creatorViewModel.activeOrgInvitations.collectAsStateWithLifecycle()
    val myIncomingInvitations by creatorViewModel.myIncomingInvitations.collectAsStateWithLifecycle()
    val activeCustomRoles by creatorViewModel.activeCustomRoles.collectAsStateWithLifecycle()
    val creatorBusy by creatorViewModel.busy.collectAsStateWithLifecycle()
    val creatorMessage by creatorViewModel.message.collectAsStateWithLifecycle()

    var currentRoute by remember { mutableStateOf("home") }
    var selectedMatchId by remember { mutableStateOf<String?>(null) }
    var selectedCompFilter by remember { mutableStateOf<String?>(null) }
    var createTournamentOrgId by remember { mutableStateOf("") }
    var showNotificationsDialog by remember { mutableStateOf(false) }

    val banners by viewModel.originalBanners.collectAsStateWithLifecycle()
    val competitions by viewModel.originalCompetitions.collectAsStateWithLifecycle()
    val originalMatches by viewModel.originalMatches.collectAsStateWithLifecycle()
    val originalPlayers by viewModel.originalPlayerLeaderboard.collectAsStateWithLifecycle()
    val originalNews by viewModel.originalNews.collectAsStateWithLifecycle()
    val liveChannels by viewModel.originalLiveChannels.collectAsStateWithLifecycle()
    val originalTeams by viewModel.originalTeams.collectAsStateWithLifecycle()

    LaunchedEffect(snackbarMsg) {
        if (snackbarMsg != null) {
            snackbarHostState.showSnackbar(snackbarMsg!!)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(creatorMessage) {
        if (creatorMessage != null) {
            snackbarHostState.showSnackbar(creatorMessage!!)
            creatorViewModel.clearMessage()
        }
    }

    fun openUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            viewModel.postMessage("Unable to open official broadcast link.")
        }
    }

    fun navigate(route: String) {
        when {
            route.startsWith("match/") -> {
                selectedMatchId = route.removePrefix("match/")
                currentRoute = "match_detail"
            }
            else -> currentRoute = route
        }
    }

    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = { Text("Notifications") },
            text = {
                Column {
                    if (viewModel.isAuthenticated) {
                        if (notifications.isEmpty()) {
                            Text("You're all caught up. Reminders and tournament updates will appear here.")
                        } else {
                            notifications.take(6).forEach { n ->
                                TextButton(onClick = { viewModel.markNotificationRead(n.id) }) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                                        Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    } else {
                        Text("Sign in with Google to receive live tournament updates and match reminders.")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showNotificationsDialog = false }) { Text("Close") } }
        )
    }

    val isSubScreen = currentRoute in listOf(
        "match_detail", "create_tournament", "tournament_detail", "tournament_admin",
        "search", "admin", "become_creator", "creator_wizard", "creator_dashboard",
        "org_members", "org_public"
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Text("SG Football", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(16.dp))
                Text(strings.tagline, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp))
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                listOf(
                    "home" to strings.navHome,
                    "matches" to strings.navMatches,
                    "tournaments" to strings.navTournaments,
                    "creator_dashboard" to "Creator Dashboard",
                    "live_tv" to strings.navLiveTv,
                    "news" to strings.navNews,
                    "search" to "Global Search",
                    "profile" to strings.navProfile,
                    "admin" to "Super Admin (/admin)"
                ).forEach { (r, label) ->
                    NavigationDrawerItem(
                        label = { Text(label) },
                        selected = currentRoute == r,
                        onClick = {
                            navigate(r)
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 840.dp
            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded) {
                    SgSideNavRail(strings = strings, currentRoute = currentRoute, onNavigate = ::navigate)
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (!isExpanded && !isSubScreen) {
                            SgBottomNavBar(strings = strings, currentRoute = currentRoute, onNavigate = ::navigate)
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        if (!isSubScreen) {
                            SgBrandHeader(
                                strings = strings,
                                unreadCount = unreadCount,
                                userInitial = userDisplayName?.takeIf { it.isNotBlank() } ?: userProfile?.displayName,
                                onMenuClick = { scope.launch { drawerState.open() } },
                                onSearchClick = { currentRoute = "search" },
                                onNotificationsClick = { showNotificationsDialog = true },
                                onProfileClick = { currentRoute = "profile" }
                            )
                            SgQuickNavStrip(
                                strings = strings,
                                currentRoute = currentRoute,
                                onSelect = ::navigate
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 980.dp)
                                .align(Alignment.CenterHorizontally)
                        ) {
                            when (currentRoute) {
                                "home" -> HomeScreen(
                                    strings = strings,
                                    banners = banners,
                                    competitions = competitions,
                                    matches = originalMatches,
                                    players = originalPlayers,
                                    news = originalNews,
                                    reminderIds = localPrefs.reminderMatchIds,
                                    onNavigate = ::navigate,
                                    onOpenMatch = { id -> selectedMatchId = id; currentRoute = "match_detail" },
                                    onOpenLeague = { compId -> selectedCompFilter = compId; currentRoute = "matches" },
                                    onToggleReminder = { m -> viewModel.toggleMatchReminder(m.id, "${m.homeTeam.shortName} vs ${m.awayTeam.shortName}") },
                                    onWatchLive = { m -> if (m.streamUrl.isNotBlank()) openUrl(m.streamUrl) else currentRoute = "live_tv" }
                                )
                                "matches" -> MatchesScreen(
                                    competitions = competitions,
                                    matches = originalMatches,
                                    initialCompetitionId = selectedCompFilter,
                                    reminderIds = localPrefs.reminderMatchIds,
                                    watchLiveLabel = strings.watchLive,
                                    onOpenMatch = { id -> selectedMatchId = id; currentRoute = "match_detail" },
                                    onToggleReminder = { m -> viewModel.toggleMatchReminder(m.id, "${m.homeTeam.shortName} vs ${m.awayTeam.shortName}") },
                                    onWatchLive = { m -> if (m.streamUrl.isNotBlank()) openUrl(m.streamUrl) else currentRoute = "live_tv" }
                                )
                                "match_detail" -> {
                                    val baseMatch = originalMatches.firstOrNull { it.id == selectedMatchId } ?: originalMatches.firstOrNull()
                                    if (baseMatch != null) {
                                        val parts = baseMatch.id.split(":")
                                        val tId = parts.getOrNull(0).orEmpty()
                                        val mId = parts.getOrNull(1).orEmpty()
                                        val liveEvDocs by remember(tId, mId) {
                                            viewModel.observeMatchEvents(tId, mId)
                                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                                        val publishedLineups by remember(tId, mId) {
                                            viewModel.observeMatchLineups(tId, mId)
                                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                                        val publishedLineupPlayers by remember(tId, mId) {
                                            viewModel.observeMatchLineupPlayers(tId, mId)
                                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                                        val matchSubstitutions by remember(tId, mId) {
                                            viewModel.observeMatchSubstitutions(tId, mId)
                                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                                        val activeEvDocs = remember(liveEvDocs) {
                                            liveEvDocs.filter { it.verificationStatus != "REVERSED" }
                                        }
                                        val mappedEvents = remember(activeEvDocs) {
                                            activeEvDocs.mapNotNull { ev ->
                                                val raw = com.example.data.model.LiveEventType.fromRaw(ev.eventType)
                                                val uiType = when {
                                                    raw == com.example.data.model.LiveEventType.PENALTY_GOAL -> com.example.data.model.MatchEventType.PENALTY
                                                    raw.isGoal -> com.example.data.model.MatchEventType.GOAL
                                                    raw == com.example.data.model.LiveEventType.YELLOW_CARD || raw == com.example.data.model.LiveEventType.SECOND_YELLOW -> com.example.data.model.MatchEventType.YELLOW_CARD
                                                    raw == com.example.data.model.LiveEventType.RED_CARD -> com.example.data.model.MatchEventType.RED_CARD
                                                    raw == com.example.data.model.LiveEventType.SUBSTITUTION -> com.example.data.model.MatchEventType.SUBSTITUTION
                                                    raw == com.example.data.model.LiveEventType.VAR_DECISION -> com.example.data.model.MatchEventType.VAR
                                                    raw == com.example.data.model.LiveEventType.HALF_TIME -> com.example.data.model.MatchEventType.HALF_TIME
                                                    raw == com.example.data.model.LiveEventType.FULL_TIME -> com.example.data.model.MatchEventType.FULL_TIME
                                                    else -> return@mapNotNull null
                                                }
                                                com.example.data.model.MatchEvent(
                                                    id = ev.id,
                                                    minute = ev.minute.toInt(),
                                                    extraMinute = ev.extraMinute.toInt(),
                                                    type = uiType,
                                                    isHome = ev.teamSide == "HOME",
                                                    playerName = ev.playerName.ifBlank { raw.label },
                                                    secondaryText = buildString {
                                                        append(raw.label)
                                                        if (ev.assistPlayerName.isNotBlank()) append(" · Ast: ${ev.assistPlayerName}")
                                                        if (ev.mediaType.isNotBlank()) append(" · ${ev.mediaType}")
                                                    }
                                                )
                                            }
                                        }
                                        val mappedCommentary = remember(activeEvDocs) {
                                            activeEvDocs.reversed().map { ev ->
                                                val raw = com.example.data.model.LiveEventType.fromRaw(ev.eventType)
                                                com.example.data.model.MatchCommentaryItem(
                                                    minute = com.example.domain.MatchClockEngine.formatEventMinute(ev.minute.toInt(), ev.extraMinute.toInt()),
                                                    text = ev.description.ifBlank { "${raw.label}: ${ev.playerName}" },
                                                    isHighlight = raw.isGoal || raw == com.example.data.model.LiveEventType.RED_CARD
                                                )
                                            }
                                        }
                                        val enrichedMatch = baseMatch.copy(
                                            events = if (mappedEvents.isNotEmpty()) mappedEvents else baseMatch.events,
                                            commentary = if (mappedCommentary.isNotEmpty()) mappedCommentary else baseMatch.commentary
                                        )
                                        MatchDetailScreen(
                                            match = enrichedMatch,
                                            standings = viewModel.dataProvider.getStandings(enrichedMatch.competitionId),
                                            publishedLineups = publishedLineups,
                                            publishedLineupPlayers = publishedLineupPlayers,
                                            matchSubstitutions = matchSubstitutions,
                                            onBack = { currentRoute = "matches" },
                                            onWatchLive = { m -> if (m.streamUrl.isNotBlank()) openUrl(m.streamUrl) }
                                        )
                                    } else {
                                        currentRoute = "matches"
                                    }
                                }
                                "tournaments" -> TournamentsScreen(
                                    strings = strings,
                                    isAuthenticated = viewModel.isAuthenticated,
                                    myTournamentsState = myTournamentsState,
                                    publicTournamentsState = publicTournamentsState,
                                    competitions = competitions,
                                    playerLeaderboard = originalPlayers,
                                    onCreateTournament = {
                                        createTournamentOrgId = activeOrganization?.id ?: ""
                                        currentRoute = "create_tournament"
                                    },
                                    onOpenTournament = { t -> viewModel.selectTournament(t.id); currentRoute = "tournament_detail" },
                                    onOpenLeague = { compId -> selectedCompFilter = compId; currentRoute = "matches" },
                                    onSignInPrompt = onRequestSignIn
                                )
                                "create_tournament" -> CreateTournamentScreen(
                                    isBusy = actionBusy,
                                    onBack = { currentRoute = if (createTournamentOrgId.isNotBlank()) "creator_dashboard" else "tournaments" },
                                    onSubmit = { name, shortCode, desc, country, loc, season, start, end, regDl, fmt, status, vis, regMode, maxT, grpC, wP, dP, lP, dur, dbl, rules, sponsor ->
                                        viewModel.createTournament(
                                            name, shortCode, desc, country, loc, season, start, end, regDl,
                                            fmt, status, vis, regMode, maxT, grpC, wP, dP, lP, dur, dbl, rules, sponsor,
                                            organizationId = createTournamentOrgId
                                        ) { currentRoute = "tournament_detail" }
                                    }
                                )
                                "tournament_detail" -> {
                                    val t = activeTournament
                                    if (t != null) {
                                        TournamentDetailScreen(
                                            tournament = t,
                                            currentUserId = viewModel.currentUserId,
                                            teams = activeTeams,
                                            players = activePlayers,
                                            matches = activeMatches,
                                            news = activeNews,
                                            media = activeMedia,
                                            onBack = { currentRoute = "tournaments" },
                                            onOpenAdmin = { currentRoute = "tournament_admin" },
                                            onPostMessage = viewModel::postMessage
                                        )
                                    } else {
                                        TournamentsScreen(
                                            strings = strings,
                                            isAuthenticated = viewModel.isAuthenticated,
                                            myTournamentsState = myTournamentsState,
                                            publicTournamentsState = publicTournamentsState,
                                            competitions = competitions,
                                            playerLeaderboard = originalPlayers,
                                            onCreateTournament = { currentRoute = "create_tournament" },
                                            onOpenTournament = { td -> viewModel.selectTournament(td.id); currentRoute = "tournament_detail" },
                                            onOpenLeague = { compId -> selectedCompFilter = compId; currentRoute = "matches" },
                                            onSignInPrompt = onRequestSignIn
                                        )
                                    }
                                }
                                "tournament_admin" -> {
                                    val t = activeTournament
                                    if (t != null) {
                                        TournamentAdminScreen(
                                            tournament = t,
                                            teams = activeTeams,
                                            players = activePlayers,
                                            matches = activeMatches,
                                            auditLogs = activeAuditLogs,
                                            globalTeams = globalTeams,
                                            globalPlayers = globalPlayers,
                                            isBusy = actionBusy,
                                            onBack = { currentRoute = "tournament_detail" },
                                            onCreateGlobalTeamAndRegister = { n, s, logo, c, city, desc, email, contact, mgr, stad, pHex, sHex, grp ->
                                                viewModel.createGlobalTeamAndRegister(t, n, s, logo, c, city, desc, email, contact, mgr, stad, pHex, sHex, grp)
                                            },
                                            onLinkExistingTeam = { gt, grp, linkSquad ->
                                                viewModel.addExistingTeamToTournament(t, gt, grp, linkSquad)
                                            },
                                            onBulkImportTeams = { raw -> viewModel.importTeamsBulk(t, raw) },
                                            onRemoveTeamFromTournament = { team -> viewModel.removeTeamFromTournament(t, team) },
                                            onCreateGlobalPlayerAndRegister = { team, n, photo, nat, pos, num, dob, age, bio, role ->
                                                viewModel.createGlobalPlayerAndRegister(t, team, n, photo, nat, pos, num, dob, age, bio, role)
                                            },
                                            onLinkExistingPlayer = { team, gp, num, role ->
                                                viewModel.addExistingPlayerToTournament(t, team, gp, num, role)
                                            },
                                            onUpdateTournamentPlayerSquad = { p, num, pos, role, elig, reg ->
                                                viewModel.updateTournamentPlayerSquad(t, p, num, pos, role, elig, reg)
                                            },
                                            onRemovePlayerFromSquad = { p -> viewModel.removePlayerFromTournamentSquad(t, p) },
                                            onUpdatePlayerStats = { p, g, a, apps, yc, rc, cs, sv, rt -> viewModel.updatePlayerStats(t, p, g, a, apps, yc, rc, cs, sv, rt) },
                                            onGenerateFixtures = { viewModel.generateFixtures(t) },
                                            onUpdateMatchResult = { m, hs, ascore, st, min, notes -> viewModel.updateMatchResult(t, m, hs, ascore, st, min, notes) },
                                            onMatchControl = { m, act -> viewModel.runTournamentMatchControl(t, m, act) },
                                            onSetStoppage = { m, mins -> viewModel.setTournamentMatchStoppage(t, m, mins) },
                                            onQuickGoal = { m, sub ->
                                                viewModel.recordTournamentQuickGoal(
                                                    t, m, sub.idempotencyKey, sub.teamSide, sub.teamId, sub.teamName,
                                                    sub.scorerId, sub.scorerName, sub.assistId, sub.assistName,
                                                    sub.goalType, sub.matchMinute, sub.extraMinute, sub.period,
                                                    sub.description, sub.mediaUrl, sub.mediaType
                                                )
                                            },
                                            observeMatchLineups = { mId -> viewModel.observeMatchLineups(t.id, mId) },
                                            observeMatchLineupPlayers = { mId -> viewModel.observeMatchLineupPlayers(t.id, mId) },
                                            observeMatchSubstitutions = { mId -> viewModel.observeMatchSubstitutions(t.id, mId) },
                                            onSaveLineup = { m, sub, existing, existingPs ->
                                                viewModel.saveTournamentLineup(t, m, sub, existing, existingPs)
                                            },
                                            onAddNewPlayerFromLineup = { req, onCreated ->
                                                viewModel.addPlayerForTournamentLineup(t, req, activePlayers, onCreated)
                                            },
                                            onExecuteSubstitution = { m, sub ->
                                                viewModel.executeTournamentSubstitution(t, m, sub)
                                            },
                                            onLiveFormationChange = { m, lineup, onPitch, newFmt, min ->
                                                viewModel.changeTournamentFormationLive(t, m, lineup, onPitch, newFmt, min)
                                            },
                                            onLiveCaptainChange = { m, lineup, allPs, newCapt, min ->
                                                viewModel.changeTournamentCaptainLive(t, m, lineup, allPs, newCapt, min)
                                            },
                                            onPublishNews = { title, sum, content, cat -> viewModel.publishTournamentNews(t, title, sum, content, cat) },
                                            onAddMedia = { title, desc, type, cat, url, album -> viewModel.addTournamentMedia(t, title, desc, type, cat, url, album) },
                                            onUpdateAdminPermissions = { uid, role, perms -> viewModel.updateAdminPermissions(t, uid, role, perms) },
                                            onRevokeAdmin = { uid -> viewModel.revokeTournamentAdmin(t, uid) },
                                            onUpdateRequirePlayerApproval = { req -> viewModel.updateRequirePlayerApproval(t, req) },
                                            onUpdateStatus = { st -> viewModel.updateTournamentStatus(t, st) },
                                            onDeleteTournament = { viewModel.deleteTournament(t.id) { currentRoute = "tournaments" } }
                                        )
                                    }
                                }
                                "live_tv" -> LiveTvScreen(channels = liveChannels, onOpenOfficialUrl = ::openUrl)
                                "news" -> NewsScreen(articles = originalNews)
                                "search" -> {
                                    val pubList = (publicTournamentsState as? UiState.Success)?.data ?: emptyList()
                                    val myList = (myTournamentsState as? UiState.Success)?.data ?: emptyList()
                                    SearchScreen(
                                        strings = strings,
                                        competitions = competitions,
                                        matches = originalMatches,
                                        players = originalPlayers,
                                        tournaments = (myList + pubList).distinctBy { it.id },
                                        news = originalNews,
                                        onBack = { currentRoute = "home" },
                                        onOpenMatch = { id -> selectedMatchId = id; currentRoute = "match_detail" },
                                        onOpenLeague = { compId -> selectedCompFilter = compId; currentRoute = "matches" },
                                        onOpenTournament = { t -> viewModel.selectTournament(t.id); currentRoute = "tournament_detail" },
                                        onOpenNews = { currentRoute = "news" }
                                    )
                                }
                                "profile" -> {
                                    val myCount = (myTournamentsState as? UiState.Success)?.data?.size ?: 0
                                    val pubCount = (publicTournamentsState as? UiState.Success)?.data?.size ?: 0
                                    ProfileScreen(
                                        strings = strings,
                                        isAuthenticated = viewModel.isAuthenticated,
                                        userEmail = userEmail,
                                        userDisplayName = userDisplayName,
                                        userProfile = userProfile,
                                        localPrefs = localPrefs,
                                        teams = originalTeams,
                                        competitions = competitions,
                                        myTournamentCount = myCount,
                                        publicTournamentCount = pubCount,
                                        apiStatusText = viewModel.dataProvider.statusDescription,
                                        onSignInClick = onRequestSignIn,
                                        onSignOutClick = {
                                            signOutUser(CredentialManager.create(context), scope) {
                                                viewModel.postMessage("Signed out")
                                            }
                                        },
                                        onUpdateDisplayName = viewModel::updateDisplayName,
                                        onSetLanguage = viewModel::setLanguage,
                                        onSetDarkTheme = viewModel::setDarkTheme,
                                        onNotifyToggle = viewModel::setNotifyToggle,
                                        onToggleFavoriteTeam = viewModel::toggleFavoriteTeam,
                                        onToggleFavoriteLeague = viewModel::toggleFavoriteLeague,
                                        onOpenAdminCenter = { currentRoute = "admin" },
                                        creatorProfile = creatorProfile,
                                        myOrganizations = myOrganizations,
                                        incomingInvitations = myIncomingInvitations,
                                        onOpenBecomeCreator = { currentRoute = "become_creator" },
                                        onOpenCreatorDashboard = { currentRoute = "creator_dashboard" },
                                        onRespondInvitation = creatorViewModel::respondInvitation
                                    )
                                }
                                "become_creator" -> BecomeCreatorIntroScreen(
                                    isAuthenticated = creatorViewModel.isAuthenticated,
                                    onBack = { currentRoute = "profile" },
                                    onGetStarted = { currentRoute = "creator_wizard" },
                                    onRequestSignIn = onRequestSignIn
                                )
                                "creator_wizard" -> CreatorRegistrationWizardScreen(
                                    defaultFullName = userProfile?.displayName?.ifBlank { userDisplayName ?: "" } ?: userDisplayName ?: "",
                                    defaultEmail = userEmail ?: "",
                                    defaultPhotoUrl = userProfile?.photoUrl?.ifBlank { userPhotoUrl } ?: userPhotoUrl,
                                    isBusy = creatorBusy,
                                    onBack = { currentRoute = "become_creator" },
                                    onSubmit = { fullName, creatorUser, phone, country, city, orgName, orgUser, orgType, logoUrl, coverUrl, orgEmail, orgPhone, website, desc, fed, socials, pubProf, showContact, defVis, defLang, nGoals, nMatches, nInvites, terms ->
                                        creatorViewModel.registerCreatorAccount(
                                            fullName, creatorUser, phone, country, city,
                                            orgName, orgUser, orgType, logoUrl, coverUrl,
                                            orgEmail, orgPhone, website, desc, fed, socials,
                                            pubProf, showContact, defVis, defLang,
                                            nGoals, nMatches, nInvites, terms
                                        ) { currentRoute = "creator_dashboard" }
                                    }
                                )
                                "creator_dashboard" -> {
                                    val myList = (myTournamentsState as? UiState.Success)?.data ?: emptyList()
                                    CreatorDashboardScreen(
                                        creatorProfile = creatorProfile,
                                        myOrganizations = myOrganizations,
                                        activeOrg = activeOrganization,
                                        allMyTournaments = myList,
                                        onBack = { currentRoute = "profile" },
                                        onSwitchOrg = creatorViewModel::switchOrganization,
                                        onCreateNewOrg = creatorViewModel::createNewOrganization,
                                        onCreateTournament = { orgId ->
                                            createTournamentOrgId = orgId
                                            currentRoute = "create_tournament"
                                        },
                                        onOpenTournament = { t -> viewModel.selectTournament(t.id); currentRoute = "tournament_detail" },
                                        onManageTournament = { t -> viewModel.selectTournament(t.id); currentRoute = "tournament_admin" },
                                        onPublishTournament = { t -> viewModel.updateTournamentStatus(t, "PUBLISHED") },
                                        onArchiveTournament = { t -> viewModel.updateTournamentStatus(t, "ARCHIVED") },
                                        onDuplicateTournament = { t -> viewModel.duplicateTournamentConfig(t, activeOrganization?.id ?: t.organizationId) },
                                        onOpenMembers = { currentRoute = "org_members" },
                                        onOpenPublicOrgPage = { org ->
                                            creatorViewModel.openPublicOrganization(org.id)
                                            currentRoute = "org_public"
                                        },
                                        onUpdateOrg = creatorViewModel::updateOrganization,
                                        onRequestVerification = creatorViewModel::requestVerification
                                    )
                                }
                                "org_members" -> {
                                    val org = activeOrganization
                                    if (org != null) {
                                        val myList = (myTournamentsState as? UiState.Success)?.data ?: emptyList()
                                        OrganizationMembersScreen(
                                            org = org,
                                            currentUserId = creatorViewModel.currentUserId,
                                            orgTournaments = myList.filter { it.organizationId == org.id || it.organizationId.isBlank() },
                                            members = activeOrgMembers,
                                            invitations = activeOrgInvitations,
                                            customRoles = activeCustomRoles,
                                            onBack = { currentRoute = "creator_dashboard" },
                                            onInvite = { email, role, perms, tIds ->
                                                creatorViewModel.inviteMember(org, email, role, perms, tIds)
                                            },
                                            onCreateCustomRole = { name, desc, perms ->
                                                creatorViewModel.createCustomRole(org, name, desc, perms)
                                            },
                                            onRemoveMember = { m -> creatorViewModel.removeMember(org.id, m) },
                                            onTransferOwnership = { newOwner -> creatorViewModel.transferOwnership(org, newOwner) }
                                        )
                                    } else {
                                        currentRoute = "creator_dashboard"
                                    }
                                }
                                "org_public" -> {
                                    val pubOrg = activePublicOrg ?: publicOrganizations.firstOrNull() ?: activeOrganization
                                    if (pubOrg != null) {
                                        val pubList = (publicTournamentsState as? UiState.Success)?.data ?: emptyList()
                                        val myList = (myTournamentsState as? UiState.Success)?.data ?: emptyList()
                                        val orgTourns = (myList + pubList).distinctBy { it.id }.filter { it.organizationId == pubOrg.id }
                                        OrganizationPublicPageScreen(
                                            org = pubOrg,
                                            currentUserId = creatorViewModel.currentUserId,
                                            orgTournaments = orgTourns,
                                            onBack = { currentRoute = if (activeOrganization != null) "creator_dashboard" else "home" },
                                            onToggleFollow = { creatorViewModel.toggleFollow(pubOrg) },
                                            onOpenTournament = { t -> viewModel.selectTournament(t.id); currentRoute = "tournament_detail" }
                                        )
                                    } else {
                                        currentRoute = "home"
                                    }
                                }
                                "admin" -> {
                                    val uid = Firebase.auth.currentUser?.uid
                                    val adminVm: SuperAdminViewModel = viewModel(
                                        key = "admin_${uid ?: "guest"}",
                                        factory = viewModelFactory {
                                            initializer {
                                                val app = checkNotNull(this[APPLICATION_KEY])
                                                val db = if (uid != null) {
                                                    FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                                } else null
                                                SuperAdminViewModel(
                                                    adminRepo = db?.let { AdminRepository(it) },
                                                    sgRepo = db?.let { SgFootballRepository(it) },
                                                    creatorOrgRepo = db?.let { CreatorOrgRepository(it) },
                                                    lineupRepo = db?.let { LineupRepository(it) }
                                                )
                                            }
                                        }
                                    )
                                    SuperAdminScreen(
                                        viewModel = adminVm,
                                        onExitAdmin = { currentRoute = "home" },
                                        onRequestSignIn = onRequestSignIn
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
