package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.local.LocalizedStrings
import com.example.data.local.PreferencesManager
import com.example.data.model.UiState
import com.example.data.model.PlatformAdDoc
import com.example.data.model.SgAdPlacement
import com.example.data.model.SgAdType
import com.example.data.remote.AdminRepository
import com.example.data.remote.AdsRepository
import com.example.data.remote.AiFeatureRepository
import com.example.data.remote.ConnectedRegistryRepository
import com.example.data.remote.CreatorOrgRepository
import com.example.data.remote.LineupRepository
import com.example.data.remote.OnboardingRepository
import com.example.data.remote.PlatformRoleRepository
import com.example.data.remote.PredictionRepository
import com.example.data.remote.ProfileRepository
import com.example.data.remote.SgFootballRepository
import com.example.data.remote.isEmailVerificationRequired
import com.example.data.remote.resolveAuthProvider
import com.example.data.remote.signOutUser
import com.example.notifications.SgNotificationManager
import com.example.ui.components.NotificationsCenterDialog
import com.example.ui.components.PredictionEntryDialog
import com.example.ui.components.SgAdSlotBanner
import com.example.ui.components.SgAnimatedSplashScreen
import kotlinx.coroutines.flow.firstOrNull
import com.example.ui.components.SgBottomNavBar
import com.example.ui.components.SgBrandHeader
import com.example.ui.components.SgFullScreenAdModal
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
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PredictionsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.TournamentAdminScreen
import com.example.ui.screens.TournamentDetailScreen
import com.example.ui.screens.TournamentsScreen
import com.example.viewmodel.OnboardingViewModel
import com.example.viewmodel.PredictionsViewModel
import com.example.ui.screens.admin.SuperAdminScreen
import com.example.viewmodel.AdminAccessState
import com.example.ui.screens.creator.BecomeCreatorIntroScreen
import com.example.ui.screens.creator.CreatorDashboardScreen
import com.example.ui.screens.creator.CreatorRegistrationWizardScreen
import com.example.ui.screens.creator.OrganizationMembersScreen
import com.example.ui.screens.creator.OrganizationPublicPageScreen
import com.example.ui.screens.profiles.EditPlayerScreen
import com.example.ui.screens.profiles.EditTeamScreen
import com.example.ui.screens.profiles.PlayerDetailsScreen
import com.example.ui.screens.profiles.TeamDetailsScreen
import com.example.ui.theme.SgFootballTheme
import com.example.viewmodel.AiStudioViewModel
import com.example.viewmodel.CreatorViewModel
import com.example.viewmodel.ProfileViewModel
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
        // Must execute before setContent, ViewModels, or any Firebase AI Logic call
        configureAppCheck(this, intent)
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
    var splashDismissed by rememberSaveable { mutableStateOf(false) }
    var prefsLoaded by remember { mutableStateOf(false) }
    var authResolved by remember(firebaseReady) { mutableStateOf(!firebaseReady) }
    var uiSettled by remember { mutableStateOf(false) }
    val rootScope = rememberCoroutineScope()

    LaunchedEffect(prefsManager) {
        prefsManager.preferencesFlow.firstOrNull()
        prefsLoaded = true
    }

    if (firebaseReady) {
        DisposableEffect(Unit) {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
                if (auth.currentUser != null) guestMode = false
                authResolved = true
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }
    }

    LaunchedEffect(prefsLoaded, authResolved) {
        if (prefsLoaded && authResolved && !uiSettled) {
            withFrameNanos { }
            uiSettled = true
        }
    }

    val isAppReady = prefsLoaded && authResolved && uiSettled
    val startupProgress = remember(prefsLoaded, firebaseReady, authResolved, uiSettled) {
        var p = 0.16f
        if (prefsLoaded) p += 0.28f
        if (firebaseReady || authResolved) p += 0.28f
        if (authResolved) p += 0.18f
        if (uiSettled) p = 1f
        p.coerceIn(0f, 1f)
    }

    val needsEmailVerification = if (firebaseReady) isEmailVerificationRequired(currentUser) else false

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        SgFootballTheme(darkTheme = localPrefs.darkTheme) {
            Box(modifier = Modifier.fillMaxSize()) {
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
                    val profileVm: ProfileViewModel = viewModel(
                        key = "profile_$sessionKey",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = if (uid != null) {
                                    val dbId = app.getString(R.string.firestore_database_id)
                                    FirebaseFirestore.getInstance(dbId)
                                } else null
                                ProfileViewModel(
                                    repo = db?.let { ProfileRepository(it) },
                                    auth = if (firebaseReady) Firebase.auth else null,
                                    currentUserId = uid
                                )
                            }
                        }
                    )
                    val adminVm: SuperAdminViewModel = viewModel(
                        key = "admin_$sessionKey",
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
                                    lineupRepo = db?.let { LineupRepository(it) },
                                    platformRoleRepo = db?.let { PlatformRoleRepository(it) },
                                    adsRepo = db?.let { AdsRepository(it) }
                                )
                            }
                        }
                    )
                    val aiStudioVm: AiStudioViewModel = viewModel(
                        key = "ai_studio_$sessionKey",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = if (uid != null) {
                                    FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                } else null
                                AiStudioViewModel(
                                    repo = db?.let { AiFeatureRepository(it) },
                                    actorUid = uid.orEmpty(),
                                    actorName = currentUser?.displayName?.ifBlank { currentUser?.email.orEmpty() }.orEmpty().ifBlank { "Admin" }
                                )
                            }
                        }
                    )
                    val predictionsVm: PredictionsViewModel = viewModel(
                        key = "predictions_$sessionKey",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = if (uid != null) {
                                    FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                } else null
                                PredictionsViewModel(
                                    repo = db?.let { PredictionRepository(it) },
                                    currentUserId = uid.orEmpty(),
                                    currentUsername = currentUser?.displayName?.ifBlank { currentUser?.email.orEmpty() }.orEmpty().ifBlank { "SG Fan" },
                                    currentUserPhotoUrl = currentUser?.photoUrl?.toString().orEmpty()
                                )
                            }
                        }
                    )
                    val onboardingVm: OnboardingViewModel = viewModel(
                        key = "onboarding_$sessionKey",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = if (uid != null) {
                                    FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                } else null
                                OnboardingViewModel(
                                    repo = db?.let { OnboardingRepository(it) },
                                    currentUserId = uid
                                )
                            }
                        }
                    )
                    val adsRepo = remember(firebaseReady) {
                        if (firebaseReady) {
                            runCatching {
                                AdsRepository(FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id)))
                            }.getOrNull()
                        } else null
                    }
                    SgFootballMainShell(
                        viewModel = vm,
                        creatorViewModel = creatorVm,
                        profileViewModel = profileVm,
                        adminViewModel = adminVm,
                        aiStudioViewModel = aiStudioVm,
                        predictionsViewModel = predictionsVm,
                        onboardingViewModel = onboardingVm,
                        adsRepo = adsRepo,
                        strings = strings,
                        userEmail = currentUser?.email,
                        userDisplayName = currentUser?.displayName,
                        userPhotoUrl = currentUser?.photoUrl?.toString() ?: "",
                        onRequestSignIn = { guestMode = false }
                    )
                }
            }

                AnimatedVisibility(
                    visible = !splashDismissed,
                    exit = fadeOut(animationSpec = tween(420)) + scaleOut(animationSpec = tween(420), targetScale = 1.04f)
                ) {
                    SgAnimatedSplashScreen(
                        progressTarget = startupProgress,
                        isAppReady = isAppReady,
                        onFinished = { splashDismissed = true }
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
    profileViewModel: ProfileViewModel,
    adminViewModel: SuperAdminViewModel,
    aiStudioViewModel: AiStudioViewModel,
    predictionsViewModel: PredictionsViewModel,
    onboardingViewModel: OnboardingViewModel,
    adsRepo: AdsRepository?,
    strings: com.example.data.local.AppStrings,
    userEmail: String?,
    userDisplayName: String?,
    userPhotoUrl: String,
    onRequestSignIn: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val localPrefs by viewModel.localPrefs.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val broadcasts by viewModel.broadcastNotifications.collectAsStateWithLifecycle()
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

    val profileActiveTeam by profileViewModel.activeTeam.collectAsStateWithLifecycle()
    val profileTeamSquad by profileViewModel.activeTeamSquad.collectAsStateWithLifecycle()
    val profileTeamStats by profileViewModel.activeTeamStats.collectAsStateWithLifecycle()
    val profileTeamMedia by profileViewModel.activeTeamMedia.collectAsStateWithLifecycle()
    val profileActivePlayer by profileViewModel.activePlayer.collectAsStateWithLifecycle()
    val profilePlayerTeam by profileViewModel.activePlayerTeam.collectAsStateWithLifecycle()
    val profilePlayerHistory by profileViewModel.activePlayerHistory.collectAsStateWithLifecycle()
    val profilePlayerTransfers by profileViewModel.activePlayerTransfers.collectAsStateWithLifecycle()
    val profilePlayerStats by profileViewModel.activePlayerStats.collectAsStateWithLifecycle()
    val profilePlayerMedia by profileViewModel.activePlayerMedia.collectAsStateWithLifecycle()
    val profileBusy by profileViewModel.busy.collectAsStateWithLifecycle()
    val profileUploading by profileViewModel.uploadingImage.collectAsStateWithLifecycle()
    val profileMessage by profileViewModel.message.collectAsStateWithLifecycle()

    val adminAccessState by adminViewModel.accessState.collectAsStateWithLifecycle()
    val authorizedAdmin = adminAccessState as? AdminAccessState.Authorized
    val publishedAiFeatures by aiStudioViewModel.publishedFeatures.collectAsStateWithLifecycle()
    val predictionSettings by predictionsViewModel.settings.collectAsStateWithLifecycle()
    val userPredictions by predictionsViewModel.userPredictions.collectAsStateWithLifecycle()
    val predictionBusy by predictionsViewModel.busy.collectAsStateWithLifecycle()
    val predictionSnack by predictionsViewModel.snackbar.collectAsStateWithLifecycle()
    val onboardingPrefs by onboardingViewModel.userPreferences.collectAsStateWithLifecycle()
    val onboardingPrefsLoaded by onboardingViewModel.prefsLoaded.collectAsStateWithLifecycle()
    val activeCountries by onboardingViewModel.activeCountries.collectAsStateWithLifecycle()
    val onboardingBusy by onboardingViewModel.busy.collectAsStateWithLifecycle()
    val onboardingSnack by onboardingViewModel.snackbar.collectAsStateWithLifecycle()

    var currentRoute by remember { mutableStateOf("home") }
    var profileRouteBackStack by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedMatchId by remember { mutableStateOf<String?>(null) }
    var selectedCompFilter by remember { mutableStateOf<String?>(null) }
    var createTournamentOrgId by remember { mutableStateOf("") }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var predictionDialogMatch by remember { mutableStateOf<com.example.data.model.MatchDetailItem?>(null) }
    var editPreferencesStep by remember { mutableStateOf<Int?>(null) }
    var sessionOnboardingDismissed by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(predictionSnack) {
        if (predictionSnack != null) {
            snackbarHostState.showSnackbar(predictionSnack!!)
            predictionsViewModel.clearSnackbar()
        }
    }

    LaunchedEffect(onboardingSnack) {
        if (onboardingSnack != null && currentRoute != "admin") {
            snackbarHostState.showSnackbar(onboardingSnack!!)
            onboardingViewModel.clearSnackbar()
        }
    }

    LaunchedEffect(currentRoute, adminAccessState) {
        if (currentRoute == "admin" && adminAccessState is AdminAccessState.Denied) {
            currentRoute = "home"
            viewModel.postMessage("Admin access required")
        }
    }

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

    LaunchedEffect(profileMessage) {
        if (profileMessage != null) {
            snackbarHostState.showSnackbar(profileMessage!!)
            profileViewModel.clearMessage()
        }
    }

    fun pushProfileRoute(target: String) {
        profileRouteBackStack = profileRouteBackStack + currentRoute
        currentRoute = target
    }

    fun popProfileRoute(fallback: String = "home") {
        if (profileRouteBackStack.isNotEmpty()) {
            val prev = profileRouteBackStack.last()
            profileRouteBackStack = profileRouteBackStack.dropLast(1)
            currentRoute = prev
        } else {
            currentRoute = fallback
        }
    }

    fun openTeamProfile(idOrGlobalId: String, teamName: String = "") {
        val resolved = globalTeams.firstOrNull { idOrGlobalId.isNotBlank() && it.id == idOrGlobalId }
            ?: globalTeams.firstOrNull { teamName.isNotBlank() && it.name.equals(teamName, ignoreCase = true) }
        if (resolved != null) {
            profileViewModel.selectTeam(resolved.id)
            pushProfileRoute("team_detail")
        } else if (idOrGlobalId.isNotBlank() && !idOrGlobalId.contains(":")) {
            // Try loading directly from Firestore in case global list hasn't synced yet
            profileViewModel.selectTeam(idOrGlobalId)
            pushProfileRoute("team_detail")
        } else {
            viewModel.postMessage("Team profile not linked to a global club yet.")
        }
    }

    fun openPlayerProfile(idOrGlobalId: String, playerName: String = "") {
        val resolved = globalPlayers.firstOrNull { idOrGlobalId.isNotBlank() && it.id == idOrGlobalId }
            ?: globalPlayers.firstOrNull { playerName.isNotBlank() && it.fullName.equals(playerName, ignoreCase = true) }
        if (resolved != null) {
            profileViewModel.selectPlayer(resolved.id)
            pushProfileRoute("player_detail")
        } else if (idOrGlobalId.isNotBlank() && !idOrGlobalId.contains(":")) {
            profileViewModel.selectPlayer(idOrGlobalId)
            pushProfileRoute("player_detail")
        } else {
            viewModel.postMessage("Player profile not linked to a global profile yet.")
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

    val activeAds by remember(adsRepo) {
        adsRepo?.observeActiveAds() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var appOpenShown by remember { mutableStateOf(false) }
    var activeFullScreenAd by remember { mutableStateOf<PlatformAdDoc?>(null) }

    val handleAdImpression: (String) -> Unit = { adId ->
        scope.launch { adsRepo?.trackImpression(adId) }
    }
    val handleAdClick: (PlatformAdDoc) -> Unit = { ad ->
        scope.launch { adsRepo?.trackClick(ad.id) }
        if (ad.targetUrl.startsWith("https://")) {
            openUrl(ad.targetUrl)
        }
    }

    LaunchedEffect(activeAds, currentRoute) {
        if (!appOpenShown && currentRoute != "admin") {
            val appOpenAd = activeAds.firstOrNull { it.typeEnum == SgAdType.APP_OPEN }
            if (appOpenAd != null) {
                appOpenShown = true
                activeFullScreenAd = appOpenAd
            }
        }
    }

    activeFullScreenAd?.let { fsAd ->
        SgFullScreenAdModal(
            ad = fsAd,
            onImpression = { handleAdImpression(fsAd.id) },
            onClickAd = { handleAdClick(fsAd) },
            onDismiss = { activeFullScreenAd = null }
        )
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

    var hasOsNotifPermission by remember {
        mutableStateOf(SgNotificationManager.hasNotificationPermission(context))
    }
    var seededInitialBroadcasts by remember { mutableStateOf(false) }
    val sessionProcessedBroadcastIds = remember { mutableSetOf<String>() }

    LaunchedEffect(Unit) {
        SgNotificationManager.ensureChannels(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOsNotifPermission = SgNotificationManager.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val enabledNow = granted && SgNotificationManager.hasNotificationPermission(context)
        hasOsNotifPermission = enabledNow
        if (enabledNow) {
            viewModel.setNotificationsEnabled(true)
            viewModel.postMessage("Push notifications enabled!")
        } else {
            viewModel.postMessage("Enable notifications in Android Settings to receive live alerts.")
        }
    }

    fun requestEnablePush() {
        val alreadyGranted = SgNotificationManager.hasNotificationPermission(context)
        hasOsNotifPermission = alreadyGranted
        if (alreadyGranted) {
            viewModel.setNotificationsEnabled(true)
            viewModel.postMessage("Push notifications enabled!")
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            SgNotificationManager.openAppNotificationSettings(context)
        }
    }

    LaunchedEffect(broadcasts, localPrefs.notificationsEnabled, localPrefs.seenBroadcastIds) {
        if (broadcasts.isEmpty()) return@LaunchedEffect
        if (!seededInitialBroadcasts) {
            val initialIds = broadcasts.map { it.id }.filter { it.isNotBlank() }
            sessionProcessedBroadcastIds.addAll(initialIds)
            viewModel.markBroadcastIdsSeen(initialIds)
            seededInitialBroadcasts = true
            return@LaunchedEffect
        }
        val unseen = broadcasts.filter {
            it.id.isNotBlank() &&
                it.id !in localPrefs.seenBroadcastIds &&
                it.id !in sessionProcessedBroadcastIds
        }
        if (unseen.isEmpty()) return@LaunchedEffect
        val newIds = unseen.map { it.id }
        sessionProcessedBroadcastIds.addAll(newIds)
        unseen.forEach { doc ->
            val shouldPush = SgNotificationManager.shouldDeliverBroadcast(
                doc = doc,
                prefs = localPrefs,
                followedTournamentIds = localPrefs.favoriteLeagueIds,
                followedTeamIds = localPrefs.favoriteTeamIds,
                currentUserId = viewModel.currentUserId
            )
            if (shouldPush) {
                SgNotificationManager.showPushNotification(
                    context = context,
                    title = doc.title,
                    body = doc.body,
                    category = doc.category,
                    notificationKey = doc.id
                )
                viewModel.recordBroadcastInInbox(doc)
            }
        }
        viewModel.markBroadcastIdsSeen(newIds)
    }

    if (showNotificationsDialog) {
        NotificationsCenterDialog(
            isAuthenticated = viewModel.isAuthenticated,
            notificationsEnabled = localPrefs.notificationsEnabled,
            hasOsPermission = hasOsNotifPermission,
            notifications = notifications,
            onDismiss = { showNotificationsDialog = false },
            onRequestEnablePush = ::requestEnablePush,
            onSendTestNotification = { viewModel.sendTestPushNotification(context) },
            onMarkRead = viewModel::markNotificationRead,
            onMarkAllRead = viewModel::markAllNotificationsRead,
            onOpenSettings = {
                showNotificationsDialog = false
                currentRoute = "profile"
            }
        )
    }

    val isSubScreen = currentRoute in listOf(
        "match_detail", "create_tournament", "tournament_detail", "tournament_admin",
        "search", "admin", "become_creator", "creator_wizard", "creator_dashboard",
        "org_members", "org_public", "team_detail", "edit_team", "player_detail", "edit_player"
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Text("SG Football", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(16.dp))
                Text(strings.tagline, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp))
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                buildList {
                    add("home" to strings.navHome)
                    add("matches" to strings.navMatches)
                    add("tournaments" to strings.navTournaments)
                    add("predictions" to "Predictions")
                    add("creator_dashboard" to "Creator Dashboard")
                    add("live_tv" to strings.navLiveTv)
                    add("news" to strings.navNews)
                    add("search" to "Global Search")
                    add("profile" to strings.navProfile)
                    if (authorizedAdmin != null) {
                        add("admin" to "Control Center (/admin)")
                    }
                }.forEach { (r, label) ->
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
                                    onWatchLive = { m -> if (m.streamUrl.isNotBlank()) openUrl(m.streamUrl) else currentRoute = "live_tv" },
                                    onOpenPlayer = ::openPlayerProfile,
                                    activeAds = activeAds,
                                    onAdImpression = handleAdImpression,
                                    onAdClick = handleAdClick,
                                    publishedAiFeatures = publishedAiFeatures,
                                    userPreferences = onboardingPrefs,
                                    countries = activeCountries,
                                    globalTeams = globalTeams,
                                    globalPlayers = globalPlayers,
                                    isAuthenticated = viewModel.isAuthenticated,
                                    onOpenTeam = ::openTeamProfile,
                                    onEditPreferences = { step -> editPreferencesStep = step }
                                )
                                "matches" -> MatchesScreen(
                                    competitions = competitions,
                                    matches = originalMatches,
                                    initialCompetitionId = selectedCompFilter,
                                    reminderIds = localPrefs.reminderMatchIds,
                                    watchLiveLabel = strings.watchLive,
                                    onOpenMatch = { id -> selectedMatchId = id; currentRoute = "match_detail" },
                                    onToggleReminder = { m -> viewModel.toggleMatchReminder(m.id, "${m.homeTeam.shortName} vs ${m.awayTeam.shortName}") },
                                    onWatchLive = { m -> if (m.streamUrl.isNotBlank()) openUrl(m.streamUrl) else currentRoute = "live_tv" },
                                    activeAds = activeAds,
                                    onAdImpression = handleAdImpression,
                                    onAdClick = handleAdClick,
                                    publishedAiFeatures = publishedAiFeatures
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
                                        val matchedSpecialTheme = remember(publishedAiFeatures, mId, baseMatch.id) {
                                            publishedAiFeatures
                                                .firstOrNull { feat ->
                                                    feat.configuration.enabled &&
                                                        (feat.targetMatchId == mId ||
                                                            feat.targetMatchId == baseMatch.id ||
                                                            mId in feat.configuration.targetMatchIds ||
                                                            baseMatch.id in feat.configuration.targetMatchIds)
                                                }
                                                ?.parsedBlueprint()
                                                ?.specialMatchTheme
                                        }
                                        val ratingOverrides by remember(baseMatch.id) {
                                            predictionsViewModel.observePlayerRatingOverrides(baseMatch.id)
                                        }.collectAsStateWithLifecycle(initialValue = emptyMap())
                                        MatchDetailScreen(
                                            match = enrichedMatch,
                                            standings = viewModel.dataProvider.getStandings(enrichedMatch.competitionId),
                                            publishedLineups = publishedLineups,
                                            publishedLineupPlayers = publishedLineupPlayers,
                                            matchSubstitutions = matchSubstitutions,
                                            liveEventDocs = liveEvDocs,
                                            playerRatingOverrides = ratingOverrides,
                                            isAdmin = authorizedAdmin != null,
                                            onOverrideRating = { pId, pName, r ->
                                                predictionsViewModel.savePlayerRatingOverride(baseMatch.id, pId, pName, r)
                                            },
                                            predictionsEnabled = predictionSettings.predictionsEnabled,
                                            hasExistingPrediction = userPredictions.any { it.matchId == baseMatch.id },
                                            onPredict = { predictionDialogMatch = enrichedMatch },
                                            onBack = { currentRoute = "matches" },
                                            onWatchLive = { m -> if (m.streamUrl.isNotBlank()) openUrl(m.streamUrl) },
                                            onOpenTeam = ::openTeamProfile,
                                            onOpenPlayer = ::openPlayerProfile,
                                            specialMatchTheme = matchedSpecialTheme
                                        )
                                    } else {
                                        currentRoute = "matches"
                                    }
                                }
                                "predictions" -> {
                                    val pubList = (publicTournamentsState as? UiState.Success)?.data ?: emptyList()
                                    val myList = (myTournamentsState as? UiState.Success)?.data ?: emptyList()
                                    PredictionsScreen(
                                        predictionsVm = predictionsViewModel,
                                        matches = originalMatches,
                                        tournaments = (myList + pubList).distinctBy { it.id },
                                        currentUserId = viewModel.currentUserId,
                                        onOpenMatch = { id -> selectedMatchId = id; currentRoute = "match_detail" },
                                        onOpenPredictDialog = { m -> predictionDialogMatch = m },
                                        onSignInPrompt = onRequestSignIn
                                    )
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
                                    onSignInPrompt = onRequestSignIn,
                                    activeAds = activeAds,
                                    onAdImpression = handleAdImpression,
                                    onAdClick = handleAdClick,
                                    publishedAiFeatures = publishedAiFeatures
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
                                            onPostMessage = viewModel::postMessage,
                                            onOpenTeam = ::openTeamProfile,
                                            onOpenPlayer = ::openPlayerProfile,
                                            onOpenMatch = { id -> selectedMatchId = id; currentRoute = "match_detail" }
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
                                            onUpdateMatchDetails = { m, upd, onDone -> viewModel.updateMatchDetails(t, m, upd, onDone) },
                                            onDeleteMatch = { m, onDone -> viewModel.deleteMatch(t, m, onDone) },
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
                                            onDeleteTournament = { viewModel.deleteTournament(t.id) { currentRoute = "tournaments" } },
                                            onOpenTeam = ::openTeamProfile,
                                            onOpenPlayer = ::openPlayerProfile
                                        )
                                    }
                                }
                                "live_tv" -> Column(Modifier.fillMaxSize()) {
                                    if (activeAds.isNotEmpty()) {
                                        Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                            SgAdSlotBanner(
                                                ads = activeAds,
                                                placement = SgAdPlacement.LIVE_TV,
                                                onImpression = handleAdImpression,
                                                onClickAd = handleAdClick
                                            )
                                        }
                                    }
                                    LiveTvScreen(channels = liveChannels, onOpenOfficialUrl = ::openUrl)
                                }
                                "news" -> NewsScreen(
                                    articles = originalNews,
                                    activeAds = activeAds,
                                    onAdImpression = handleAdImpression,
                                    onAdClick = handleAdClick
                                )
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
                                        teams = globalTeams,
                                        onBack = { currentRoute = "home" },
                                        onOpenMatch = { id -> selectedMatchId = id; currentRoute = "match_detail" },
                                        onOpenLeague = { compId -> selectedCompFilter = compId; currentRoute = "matches" },
                                        onOpenTournament = { t -> viewModel.selectTournament(t.id); currentRoute = "tournament_detail" },
                                        onOpenNews = { currentRoute = "news" },
                                        onOpenTeam = ::openTeamProfile,
                                        onOpenPlayer = ::openPlayerProfile
                                    )
                                }
                                "profile" -> {
                                    val myList = (myTournamentsState as? UiState.Success)?.data ?: emptyList()
                                    val pubList = (publicTournamentsState as? UiState.Success)?.data ?: emptyList()
                                    ProfileScreen(
                                        strings = strings,
                                        isAuthenticated = viewModel.isAuthenticated,
                                        userEmail = userEmail,
                                        userDisplayName = userDisplayName,
                                        userProfile = userProfile,
                                        localPrefs = localPrefs,
                                        teams = originalTeams,
                                        competitions = competitions,
                                        myTournamentCount = myList.size,
                                        publicTournamentCount = pubList.size,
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
                                        onRespondInvitation = creatorViewModel::respondInvitation,
                                        tournaments = (myList + pubList).distinctBy { it.id },
                                        hasOsNotificationPermission = hasOsNotifPermission,
                                        onRequestEnablePush = ::requestEnablePush,
                                        onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                                        onSendTestNotification = { viewModel.sendTestPushNotification(context) },
                                        adminRole = authorizedAdmin?.role,
                                        isPrimaryOwner = authorizedAdmin?.isPrimaryOwner == true,
                                        assignedPlatformRoles = authorizedAdmin?.assignedRoles.orEmpty(),
                                        userPreferences = onboardingPrefs,
                                        countries = activeCountries,
                                        globalTeams = globalTeams,
                                        globalPlayers = globalPlayers,
                                        onEditPreferencesStep = { step -> editPreferencesStep = step },
                                        onResetPreferences = {
                                            onboardingViewModel.resetOnboarding {
                                                sessionOnboardingDismissed = false
                                                editPreferencesStep = null
                                            }
                                        }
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
                                        onRequestVerification = creatorViewModel::requestVerification,
                                        globalTeams = globalTeams,
                                        globalPlayers = globalPlayers,
                                        onOpenTeam = ::openTeamProfile,
                                        onOpenPlayer = ::openPlayerProfile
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
                                    SuperAdminScreen(
                                        viewModel = adminViewModel,
                                        aiStudioViewModel = aiStudioViewModel,
                                        predictionsViewModel = predictionsViewModel,
                                        onboardingViewModel = onboardingViewModel,
                                        globalTeams = globalTeams,
                                        globalPlayers = globalPlayers,
                                        onExitAdmin = { currentRoute = "home" },
                                        onRequestSignIn = onRequestSignIn,
                                        onDeniedRedirect = {
                                            if (currentRoute == "admin") {
                                                currentRoute = "home"
                                                viewModel.postMessage("Admin access required")
                                            }
                                        },
                                        onOpenTeam = ::openTeamProfile,
                                        onOpenPlayer = ::openPlayerProfile
                                    )
                                }
                                "team_detail" -> {
                                    val team = profileActiveTeam
                                    val pubList = (publicTournamentsState as? UiState.Success)?.data ?: emptyList()
                                    val myList = (myTournamentsState as? UiState.Success)?.data ?: emptyList()
                                    val allTourns = (myList + pubList).distinctBy { it.id }
                                    if (team != null) {
                                        TeamDetailsScreen(
                                            team = team,
                                            squadLinks = profileTeamSquad,
                                            allGlobalPlayers = globalPlayers,
                                            allGlobalTeams = globalTeams,
                                            allMatches = originalMatches,
                                            allTournaments = allTourns,
                                            teamStatsDocs = profileTeamStats,
                                            mediaItems = profileTeamMedia,
                                            currentUserId = viewModel.currentUserId,
                                            canEdit = profileViewModel.canEditActiveTeam(),
                                            isUploading = profileUploading,
                                            onBack = { popProfileRoute("home") },
                                            onEditTeam = { pushProfileRoute("edit_team") },
                                            onToggleFollow = { profileViewModel.toggleFollowTeam(team) },
                                            onOpenPlayer = ::openPlayerProfile,
                                            onOpenMatch = { id -> selectedMatchId = id; pushProfileRoute("match_detail") },
                                            onOpenTournament = { id -> viewModel.selectTournament(id); pushProfileRoute("tournament_detail") },
                                            onPickUploadMedia = { uri, onUrl -> profileViewModel.uploadImage("teamMedia/${team.id}", team.id, uri, onUrl) },
                                            onAddMedia = { title, desc, type, cat, url -> profileViewModel.addTeamMedia(team, title, desc, type, cat, url) },
                                            onDeleteMedia = { mediaId -> profileViewModel.deleteMedia("teamMedia", mediaId) },
                                            onRegisterNewPlayer = { fullName, nationality, primaryPos, secPos, shirt, dob, height, foot, photo, bio ->
                                                profileViewModel.createPlayerForTeam(team, fullName, nationality, primaryPos, secPos, shirt, dob, height, foot, photo, bio)
                                            },
                                            onAddExistingPlayer = { p, shirt, pos -> profileViewModel.addExistingPlayerToTeam(team, p, shirt, pos) },
                                            onUpdateSquadMember = { link, shirt, pos, isC, isVC -> profileViewModel.updateSquadMember(team.id, link, shirt, pos, isC, isVC) },
                                            onRemovePlayerFromSquad = { link -> profileViewModel.removePlayerFromTeam(link) },
                                            onTransferPlayer = { p, dest, shirt, season, type, fee, notes ->
                                                profileViewModel.transferPlayer(p, team.id, team.name, dest, shirt, season, type, fee, notes)
                                            }
                                        )
                                    } else {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("Loading team profile…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Spacer(Modifier.height(12.dp))
                                                TextButton(onClick = { popProfileRoute("home") }) { Text("Back") }
                                            }
                                        }
                                    }
                                }
                                "edit_team" -> {
                                    val team = profileActiveTeam
                                    if (team != null) {
                                        EditTeamScreen(
                                            team = team,
                                            isSaving = profileBusy,
                                            isUploading = profileUploading,
                                            onPickUpload = { folder, uri, onUrl -> profileViewModel.uploadImage(folder, team.id, uri, onUrl) },
                                            onSave = { updates -> profileViewModel.saveTeamChanges(team.id, updates) { popProfileRoute("team_detail") } },
                                            onCancel = { popProfileRoute("team_detail") }
                                        )
                                    } else {
                                        popProfileRoute("home")
                                    }
                                }
                                "player_detail" -> {
                                    val player = profileActivePlayer
                                    if (player != null) {
                                        PlayerDetailsScreen(
                                            player = player,
                                            currentTeam = profilePlayerTeam,
                                            allGlobalTeams = globalTeams,
                                            allMatches = originalMatches,
                                            playerHistory = profilePlayerHistory,
                                            playerTransfers = profilePlayerTransfers,
                                            playerStatsDocs = profilePlayerStats,
                                            mediaItems = profilePlayerMedia,
                                            canEdit = profileViewModel.canEditActivePlayer(),
                                            isUploading = profileUploading,
                                            onBack = { popProfileRoute("home") },
                                            onEditPlayer = { pushProfileRoute("edit_player") },
                                            onOpenTeam = ::openTeamProfile,
                                            onOpenMatch = { id -> selectedMatchId = id; pushProfileRoute("match_detail") },
                                            onPickUploadMedia = { uri, onUrl -> profileViewModel.uploadImage("playerMedia/${player.id}", player.id, uri, onUrl) },
                                            onAddMedia = { title, desc, type, cat, url -> profileViewModel.addPlayerMedia(player, title, desc, type, cat, url) },
                                            onDeleteMedia = { mediaId -> profileViewModel.deleteMedia("playerMedia", mediaId) },
                                            onTransferPlayer = { dest, shirt, season, type, fee, notes ->
                                                profileViewModel.transferPlayer(player, player.teamId, player.teamName, dest, shirt, season, type, fee, notes)
                                            }
                                        )
                                    } else {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("Loading player profile…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Spacer(Modifier.height(12.dp))
                                                TextButton(onClick = { popProfileRoute("home") }) { Text("Back") }
                                            }
                                        }
                                    }
                                }
                                "edit_player" -> {
                                    val player = profileActivePlayer
                                    if (player != null) {
                                        EditPlayerScreen(
                                            player = player,
                                            isSaving = profileBusy,
                                            isUploading = profileUploading,
                                            onPickUpload = { folder, uri, onUrl -> profileViewModel.uploadImage(folder, player.id, uri, onUrl) },
                                            onSave = { updates -> profileViewModel.savePlayerChanges(player.id, updates) { popProfileRoute("player_detail") } },
                                            onCancel = { popProfileRoute("player_detail") }
                                        )
                                    } else {
                                        popProfileRoute("home")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    predictionDialogMatch?.let { pMatch ->
        PredictionEntryDialog(
            match = pMatch,
            existing = userPredictions.firstOrNull { it.matchId == pMatch.id },
            settings = predictionSettings,
            isAuthenticated = viewModel.isAuthenticated,
            isBusy = predictionBusy,
            onDismiss = { predictionDialogMatch = null },
            onSignInPrompt = onRequestSignIn,
            onConfirm = { hs, ascore, scorer, btts, goalsCat, groupTag ->
                predictionsViewModel.submitOrUpdatePrediction(
                    match = pMatch,
                    homeScore = hs,
                    awayScore = ascore,
                    firstScorer = scorer,
                    btts = btts,
                    totalGoalsCategory = goalsCat,
                    friendGroupTag = groupTag,
                    onDone = { predictionDialogMatch = null }
                )
            }
        )
    }

    val isFirstTimeOnboarding = viewModel.isAuthenticated &&
        onboardingPrefsLoaded &&
        !sessionOnboardingDismissed &&
        currentRoute != "admin" &&
        onboardingPrefs?.onboardingCompleted != true &&
        onboardingPrefs?.onboardingSkipped != true

    if (editPreferencesStep != null || isFirstTimeOnboarding) {
        val isEditing = editPreferencesStep != null
        val startStep = (editPreferencesStep ?: onboardingPrefs?.onboardingStep?.toInt() ?: 0).coerceIn(0, 3)
        key(if (isEditing) "edit_$startStep" else "first_time") {
            OnboardingScreen(
                countries = activeCountries,
                teams = globalTeams,
                players = globalPlayers,
                initialCountryIds = onboardingPrefs?.favoriteCountryIds.orEmpty(),
                initialTeamIds = onboardingPrefs?.favoriteTeamIds.orEmpty(),
                initialPlayerIds = onboardingPrefs?.favoritePlayerIds.orEmpty(),
                initialStep = startStep,
                isEditMode = isEditing,
                isSaving = onboardingBusy,
                onComplete = { cIds, tIds, pIds ->
                    onboardingViewModel.completeOnboarding(cIds, tIds, pIds) {
                        sessionOnboardingDismissed = true
                        editPreferencesStep = null
                    }
                },
                onSkip = { cIds, tIds, pIds, step ->
                    onboardingViewModel.skipOnboarding(cIds, tIds, pIds, step) {
                        sessionOnboardingDismissed = true
                        editPreferencesStep = null
                    }
                },
                onCancelEdit = {
                    editPreferencesStep = null
                }
            )
        }
    }
}
