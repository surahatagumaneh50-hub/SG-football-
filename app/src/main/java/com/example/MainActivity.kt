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
                val sessionKey = uid ?: "guest_session"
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
                    val communityVm: com.example.viewmodel.CommunityViewModel? = if (uid != null && firebaseReady) {
                        viewModel(
                            key = "community_$sessionKey",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                    com.example.viewmodel.CommunityViewModel(
                                        profileRepo = com.example.data.remote.CommunityProfileRepository(db),
                                        pollsRepo = com.example.data.remote.PollsRepository(db),
                                        fantasyRepo = com.example.data.remote.FantasyRepository(db),
                                        xpRepo = com.example.data.remote.XpRepository(db),
                                        currentUserId = uid,
                                        currentUserName = currentUser?.displayName.orEmpty(),
                                        currentUserPhoto = currentUser?.photoUrl?.toString().orEmpty()
                                    )
                                }
                            }
                        )
                    } else null
                    val publisherVm: com.example.viewmodel.PublisherViewModel? = if (firebaseReady) {
                        viewModel(
                            key = "publisher_$sessionKey",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                    com.example.viewmodel.PublisherViewModel(
                                        publisherRepo = com.example.data.remote.PublisherRepository(db),
                                        xpRepo = com.example.data.remote.XpRepository(db),
                                        currentUserId = uid.orEmpty(),
                                        currentUserName = currentUser?.displayName.orEmpty(),
                                        currentUserPhoto = currentUser?.photoUrl?.toString().orEmpty()
                                    )
                                }
                            }
                        )
                    } else null
                    val teamMgmtVm: com.example.viewmodel.TeamManagementViewModel? = if (uid != null && firebaseReady) {
                        viewModel(key = "team_mgmt_$sessionKey")
                    } else null
                    SgFootballMainShell(
                        viewModel = vm,
                        creatorViewModel = creatorVm,
                        profileViewModel = profileVm,
                        adminViewModel = adminVm,
                        aiStudioViewModel = aiStudioVm,
                        predictionsViewModel = predictionsVm,
                        onboardingViewModel = onboardingVm,
                        communityViewModel = communityVm,
                        publisherViewModel = publisherVm,
                        teamMgmtViewModel = teamMgmtVm,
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
    communityViewModel: com.example.viewmodel.CommunityViewModel?,
    publisherViewModel: com.example.viewmodel.PublisherViewModel?,
    teamMgmtViewModel: com.example.viewmodel.TeamManagementViewModel?,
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
    var showQuizDialog by remember { mutableStateOf(false) }

    val communityStatus = communityViewModel?.statusMessage?.collectAsStateWithLifecycle()?.value
    val publisherStatus = publisherViewModel?.statusMessage?.collectAsStateWithLifecycle()?.value
    LaunchedEffect(communityStatus) {
        if (communityStatus != null) {
            snackbarHostState.showSnackbar(communityStatus)
            communityViewModel?.clearStatus()
        }
    }
    LaunchedEffect(publisherStatus) {
        if (publisherStatus != null) {
            snackbarHostState.showSnackbar(publisherStatus)
            publisherViewModel?.clearStatus()
        }
    }

    val tmStatusMsg by (teamMgmtViewModel?.statusMessage ?: kotlinx.coroutines.flow.MutableStateFlow<String?>(null)).collectAsStateWithLifecycle()
    val tmMembers by (teamMgmtViewModel?.teamMembers ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val tmInvitations by (teamMgmtViewModel?.teamInvitations ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val tmSecurityCodes by (teamMgmtViewModel?.teamSecurityCodes ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val tmRequests by (teamMgmtViewModel?.teamRequests ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val tmNews by (teamMgmtViewModel?.teamNews ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val tmActivityLogs by (teamMgmtViewModel?.teamActivityLogs ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val tmUserResults by (teamMgmtViewModel?.userSearchResults ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
    val tmGeneratedCode by (teamMgmtViewModel?.lastGeneratedCode ?: kotlinx.coroutines.flow.MutableStateFlow(null)).collectAsStateWithLifecycle()
    val tmMyMemberships by (teamMgmtViewModel?.myTeamMemberships ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle()

    LaunchedEffect(tmStatusMsg) {
        if (tmStatusMsg != null) {
            snackbarHostState.showSnackbar(tmStatusMsg!!)
            teamMgmtViewModel?.clearStatusMessage()
        }
    }
    LaunchedEffect(userEmail, teamMgmtViewModel) {
        teamMgmtViewModel?.bindCurrentUser()
    }
    LaunchedEffect(currentRoute, adminAccessState, teamMgmtViewModel) {
        if (currentRoute == "admin" && adminAccessState is AdminAccessState.Authorized) {
            teamMgmtViewModel?.bindAdminStreams()
        }
    }

    val canOpenPublisherStudio = authorizedAdmin != null && (
        authorizedAdmin.isPrimaryOwner ||
            authorizedAdmin.role == com.example.data.model.PlatformAdminRole.SUPER_ADMIN ||
            authorizedAdmin.role == com.example.data.model.PlatformAdminRole.PUBLISHER ||
            authorizedAdmin.role == com.example.data.model.PlatformAdminRole.MEDIA_MANAGER ||
            com.example.data.model.PublisherPermissions.VIEW_DASHBOARD in authorizedAdmin.effectivePermissions ||
            com.example.data.model.PublisherPermissions.CREATE_NEWS in authorizedAdmin.effectivePermissions
        )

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
    val publicPlatformNews = publisherViewModel?.publicPlatformNews?.collectAsStateWithLifecycle()?.value.orEmpty()
    val mergedPlatformNews = remember(originalNews, publicPlatformNews) {
        (originalNews + publicPlatformNews).distinctBy { it.id }
    }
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
    var fcmSynced by remember {
        mutableStateOf(com.example.notifications.FcmRegistrationHelper.isTokenSynced(context))
    }
    var seededInitialBroadcasts by remember { mutableStateOf(false) }
    val sessionProcessedBroadcastIds = remember { mutableSetOf<String>() }

    LaunchedEffect(Unit) {
        SgNotificationManager.ensureChannels(context)
    }

    LaunchedEffect(
        hasOsNotifPermission,
        localPrefs.notificationsEnabled,
        localPrefs.notifyGoals,
        localPrefs.notifyCards,
        localPrefs.notifySubstitutions,
        localPrefs.notifyKickoff,
        localPrefs.notifyTournaments,
        localPrefs.notifyNews,
        localPrefs.favoriteTeamIds,
        localPrefs.favoriteLeagueIds,
        viewModel.currentUserId
    ) {
        com.example.notifications.FcmRegistrationHelper.syncFcmTokenAndTopics(
            context = context,
            prefs = localPrefs
        ) { ok ->
            fcmSynced = ok && localPrefs.notificationsEnabled && hasOsNotifPermission
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOsNotifPermission = SgNotificationManager.hasNotificationPermission(context)
                fcmSynced = com.example.notifications.FcmRegistrationHelper.isTokenSynced(context)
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
            com.example.notifications.FcmRegistrationHelper.syncFcmTokenAndTopics(
                context = context,
                prefs = localPrefs.copy(notificationsEnabled = true)
            ) { ok -> fcmSynced = ok }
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
            com.example.notifications.FcmRegistrationHelper.syncFcmTokenAndTopics(
                context = context,
                prefs = localPrefs.copy(notificationsEnabled = true)
            ) { ok -> fcmSynced = ok }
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
        "org_members", "org_public", "team_detail", "team_management", "edit_team", "player_detail", "edit_player",
        "polls", "fantasy", "publisher"
    )

    if (showQuizDialog) {
        com.example.ui.screens.FootballQuizDialog(
            onDismiss = { showQuizDialog = false },
            onQuizCompleted = { qId, qTitle, correct, total ->
                communityViewModel?.completeQuiz(qId, qTitle, correct, total)
            }
        )
    }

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
                    add("polls" to "Daily Polls")
                    add("fantasy" to "SG Fantasy Football")
                    add("tournaments" to strings.navTournaments)
                    add("predictions" to "Predictions")
                    add("creator_dashboard" to "Creator Dashboard")
                    if (canOpenPublisherStudio) {
                        add("publisher" to "Publisher Studio")
                    }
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
                                    news = mergedPlatformNews,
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
                                            onUpdateLivePreview = { enabled, streamUrl, msg, slug ->
                                                viewModel.updateTournamentLivePreview(t, enabled, streamUrl, msg, slug)
                                            },
                                            onDeleteTournament = { viewModel.deleteTournament(t.id) { currentRoute = "tournaments" } },
                                            onOpenTeam = ::openTeamProfile,
                                            onOpenPlayer = ::openPlayerProfile,
                                            onRequestGlobalTeamRegistration = if (teamMgmtViewModel != null) {
                                                { globalTeam, msg, code ->
                                                    val orgName = myOrganizations.firstOrNull { it.id == t.organizationId }?.name.orEmpty()
                                                    teamMgmtViewModel.submitRegistrationRequest(t, globalTeam, orgName, msg, code)
                                                }
                                            } else null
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
                                "polls" -> {
                                    val pollsList = communityViewModel?.publicPolls?.collectAsStateWithLifecycle()?.value.orEmpty()
                                    val votesMap = communityViewModel?.myPollVotes?.collectAsStateWithLifecycle()?.value.orEmpty()
                                    com.example.ui.screens.PollsScreen(
                                        polls = pollsList,
                                        myVotes = votesMap,
                                        favoriteTeamIds = onboardingPrefs?.favoriteTeamIds?.toSet().orEmpty(),
                                        favoritePlayerIds = onboardingPrefs?.favoritePlayerIds?.toSet().orEmpty(),
                                        onBack = { currentRoute = "home" },
                                        onVote = { poll, opt -> communityViewModel?.votePoll(poll, opt) },
                                        onReportPoll = { pollId, reason -> communityViewModel?.reportContent("POLL", pollId, reason) }
                                    )
                                }
                                "fantasy" -> {
                                    val fComps = communityViewModel?.fantasyCompetitions?.collectAsStateWithLifecycle()?.value.orEmpty()
                                    val fGws = communityViewModel?.fantasyGameweeks?.collectAsStateWithLifecycle()?.value.orEmpty()
                                    val fRules = communityViewModel?.fantasyScoringRules?.collectAsStateWithLifecycle()?.value
                                        ?: com.example.data.model.FantasyScoringRulesDoc()
                                    val fTeams = communityViewModel?.allFantasyTeams?.collectAsStateWithLifecycle()?.value.orEmpty()
                                    val fPrices = communityViewModel?.fantasyPlayerPrices?.collectAsStateWithLifecycle()?.value.orEmpty()
                                    val fPoints = communityViewModel?.fantasyPlayerPoints?.collectAsStateWithLifecycle()?.value.orEmpty()
                                    val fTransfers = communityViewModel?.myFantasyTransfers?.collectAsStateWithLifecycle()?.value.orEmpty()
                                    val fLeagues = communityViewModel?.fantasyPrivateLeagues?.collectAsStateWithLifecycle()?.value.orEmpty()
                                    val fMembers = communityViewModel?.fantasyLeagueMembers?.collectAsStateWithLifecycle()?.value.orEmpty()
                                    val fBadges = communityViewModel?.badgeDefinitions?.collectAsStateWithLifecycle()?.value
                                        ?: com.example.data.model.DefaultXpSystem.defaultBadges
                                    val fUserBadges = communityViewModel?.myAchievements?.collectAsStateWithLifecycle()?.value.orEmpty()
                                    val fIssuedCode = communityViewModel?.lastIssuedLeagueCode?.collectAsStateWithLifecycle()?.value
                                    com.example.ui.screens.FantasyScreen(
                                        currentUserId = userProfile?.userId.orEmpty(),
                                        competitions = fComps,
                                        gameweeks = fGws,
                                        scoringRules = fRules,
                                        allTeams = fTeams,
                                        globalPlayers = globalPlayers,
                                        onBack = { currentRoute = "home" },
                                        onSaveTeam = { team -> communityViewModel?.saveFantasyTeam(team) },
                                        playerPrices = fPrices,
                                        playerPoints = fPoints,
                                        myTransfers = fTransfers,
                                        privateLeagues = fLeagues,
                                        leagueMembers = fMembers,
                                        badgeDefinitions = fBadges,
                                        userAchievements = fUserBadges,
                                        lastIssuedLeagueCode = fIssuedCode,
                                        onClearIssuedLeagueCode = { communityViewModel?.clearIssuedLeagueCode() },
                                        onExecuteTransfer = { team, outId, outName, outPrice, inId, inName, inPrice, inPos, inTeamId, gwNum, isFree, penalty, newUsed, newRem ->
                                            communityViewModel?.executeFantasyTransfer(team, outId, outName, outPrice, inId, inName, inPrice, inPos, inTeamId, gwNum, isFree, penalty, newUsed, newRem)
                                        },
                                        onCancelTransfer = { txId -> communityViewModel?.cancelFantasyTransfer(txId) },
                                        onCreatePrivateLeague = { name, desc, compId, compName, reqApp ->
                                            communityViewModel?.createPrivateFantasyLeague(name, desc, compId, compName, reqApp)
                                        },
                                        onJoinPrivateLeague = { code, compId -> communityViewModel?.joinPrivateFantasyLeague(code, compId) },
                                        onRotateLeagueCode = { leagueId, revokeOnly -> communityViewModel?.rotatePrivateLeagueCode(leagueId, revokeOnly) },
                                        onUpdateLeagueMember = { leagueId, uid, st -> communityViewModel?.updatePrivateLeagueMember(leagueId, uid, st) }
                                    )
                                }
                                "publisher" -> {
                                    val myArt = publisherViewModel?.myArticles?.collectAsStateWithLifecycle()?.value.orEmpty()
                                    val myVid = publisherViewModel?.myVideos?.collectAsStateWithLifecycle()?.value.orEmpty()
                                    val myImg = publisherViewModel?.myImages?.collectAsStateWithLifecycle()?.value.orEmpty()
                                    val upProg = publisherViewModel?.uploadProgress?.collectAsStateWithLifecycle()?.value ?: 0f
                                    val canDirect = authorizedAdmin?.isPrimaryOwner == true ||
                                        authorizedAdmin?.role == com.example.data.model.PlatformAdminRole.SUPER_ADMIN ||
                                        (authorizedAdmin?.effectivePermissions?.contains(com.example.data.model.PublisherPermissions.PUBLISH_DIRECT) == true)
                                    com.example.ui.screens.publisher.PublisherDashboardScreen(
                                        myArticles = myArt,
                                        myVideos = myVid,
                                        myImages = myImg,
                                        canPublishDirect = canDirect,
                                        uploadProgress = upProg,
                                        onBack = { currentRoute = "profile" },
                                        onSaveArticle = { art, st, uri -> publisherViewModel?.saveArticle(art, st, uri) },
                                        onUploadImage = { t, c, cat, uri -> publisherViewModel?.uploadEditorialImage(t, c, cat, uri) },
                                        onAddVideo = { t, d, cat, v, th -> publisherViewModel?.addVideo(t, d, cat, v, th) }
                                    )
                                }
                                "news" -> {
                                    val pubArticles = publisherViewModel?.publishedArticles?.collectAsStateWithLifecycle()?.value.orEmpty()
                                    val bookmarks = publisherViewModel?.bookmarkedArticleIds?.collectAsStateWithLifecycle()?.value.orEmpty()
                                    NewsScreen(
                                        articles = mergedPlatformNews,
                                        activeAds = activeAds,
                                        onAdImpression = handleAdImpression,
                                        onAdClick = handleAdClick,
                                        publisherArticles = pubArticles,
                                        bookmarkedIds = bookmarks,
                                        favoriteTeamIds = onboardingPrefs?.favoriteTeamIds?.toSet().orEmpty(),
                                        favoritePlayerIds = onboardingPrefs?.favoritePlayerIds?.toSet().orEmpty(),
                                        onToggleBookmark = { art -> publisherViewModel?.toggleBookmark(art) },
                                        onOpenArticle = { art -> publisherViewModel?.recordArticleView(art.id) },
                                        canOpenPublisherStudio = canOpenPublisherStudio,
                                        onOpenPublisherStudio = { currentRoute = "publisher" }
                                    )
                                }
                                "search" -> {
                                    val pubList = (publicTournamentsState as? UiState.Success)?.data ?: emptyList()
                                    val myList = (myTournamentsState as? UiState.Success)?.data ?: emptyList()
                                    SearchScreen(
                                        strings = strings,
                                        competitions = competitions,
                                        matches = originalMatches,
                                        players = originalPlayers,
                                        tournaments = (myList + pubList).distinctBy { it.id },
                                        news = mergedPlatformNews,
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
                                            com.example.notifications.FcmRegistrationHelper.removeCurrentTokenOnSignOut(context)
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
                                        fcmSynced = fcmSynced,
                                        onRequestEnablePush = ::requestEnablePush,
                                        onOpenNotificationSettings = { SgNotificationManager.openAppNotificationSettings(context) },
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
                                        },
                                        canOpenPublisherStudio = canOpenPublisherStudio,
                                        onOpenPublisherStudio = { currentRoute = "publisher" },
                                        myFootballHubSlot = {
                                            val favCountries = remember(activeCountries, onboardingPrefs?.favoriteCountryIds) {
                                                val ids = onboardingPrefs?.favoriteCountryIds.orEmpty()
                                                activeCountries.filter { it.effectiveId in ids || it.id in ids }
                                            }
                                            val favTeams = remember(globalTeams, onboardingPrefs?.favoriteTeamIds) {
                                                val ids = onboardingPrefs?.favoriteTeamIds.orEmpty()
                                                globalTeams.filter { it.id in ids }
                                            }
                                            val favPlayers = remember(globalPlayers, onboardingPrefs?.favoritePlayerIds) {
                                                val ids = onboardingPrefs?.favoritePlayerIds.orEmpty()
                                                globalPlayers.filter { it.id in ids }
                                            }
                                            if (favCountries.isNotEmpty() || favTeams.isNotEmpty() || favPlayers.isNotEmpty()) {
                                                androidx.compose.material3.Surface(
                                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                                        com.example.ui.components.PersonalizedQuickAccessSection(
                                                            favTeams = favTeams,
                                                            favPlayers = favPlayers,
                                                            onOpenTeam = ::openTeamProfile,
                                                            onOpenPlayer = ::openPlayerProfile,
                                                            onEditPreferences = { editPreferencesStep = 0 }
                                                        )
                                                        if (favCountries.isNotEmpty()) {
                                                            com.example.ui.components.PersonalizedMyCountriesSection(
                                                                countries = favCountries,
                                                                competitions = competitions,
                                                                matches = originalMatches,
                                                                onOpenLeague = { compId -> selectedCompFilter = compId; currentRoute = "matches" },
                                                                onOpenMatch = { id -> selectedMatchId = id; currentRoute = "match_detail" },
                                                                onEditCountries = { editPreferencesStep = 0 }
                                                            )
                                                        }
                                                        com.example.ui.components.PersonalizedMyTeamsSection(
                                                            favTeams = favTeams,
                                                            matches = originalMatches,
                                                            news = mergedPlatformNews,
                                                            onOpenTeam = ::openTeamProfile,
                                                            onOpenMatch = { id -> selectedMatchId = id; currentRoute = "match_detail" },
                                                            onOpenNews = { currentRoute = "news" },
                                                            onEditTeams = { editPreferencesStep = 1 }
                                                        )
                                                        com.example.ui.components.PersonalizedMyPlayersSection(
                                                            favPlayers = favPlayers,
                                                            onOpenPlayer = ::openPlayerProfile,
                                                            onEditPlayers = { editPreferencesStep = 2 }
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        identityCardSlot = communityViewModel?.let { cvm ->
                                            {
                                                val idProf by cvm.myPublicProfile.collectAsStateWithLifecycle()
                                                val idDir by cvm.publicDirectory.collectAsStateWithLifecycle()
                                                val idFollowing by cvm.following.collectAsStateWithLifecycle()
                                                val idFollowers by cvm.followers.collectAsStateWithLifecycle()
                                                val idBlocked by cvm.blockedUsers.collectAsStateWithLifecycle()
                                                val idXp by cvm.myXp.collectAsStateWithLifecycle()
                                                val idXpCfg by cvm.xpConfig.collectAsStateWithLifecycle()
                                                val idBadges by cvm.myAchievements.collectAsStateWithLifecycle()
                                                val idBadgeDefs by cvm.badgeDefinitions.collectAsStateWithLifecycle()
                                                val idTx by cvm.myXpTransactions.collectAsStateWithLifecycle()
                                                val allFantasy by cvm.allFantasyTeams.collectAsStateWithLifecycle()
                                                val myUid = userProfile?.userId.orEmpty()
                                                com.example.ui.screens.community.FootballIdentityCard(
                                                    profile = idProf,
                                                    fallbackName = userProfile?.displayName?.ifBlank { userDisplayName.orEmpty() } ?: userDisplayName.orEmpty(),
                                                    fallbackPhoto = userProfile?.photoUrl?.ifBlank { userPhotoUrl } ?: userPhotoUrl,
                                                    xp = idXp,
                                                    xpConfig = idXpCfg,
                                                    followersCount = idFollowers.size,
                                                    followingCount = idFollowing.size,
                                                    badges = idBadges,
                                                    badgeDefs = idBadgeDefs,
                                                    transactions = idTx,
                                                    globalTeams = globalTeams,
                                                    globalPlayers = globalPlayers,
                                                    favoriteTeamIds = onboardingPrefs?.favoriteTeamIds.orEmpty(),
                                                    favoritePlayerIds = onboardingPrefs?.favoritePlayerIds.orEmpty(),
                                                    myFantasyTeams = allFantasy.filter { it.userId == myUid },
                                                    publicDirectory = idDir,
                                                    followingList = idFollowing,
                                                    blockedList = idBlocked,
                                                    onSaveIdentity = cvm::saveIdentityProfile,
                                                    onToggleFollow = cvm::toggleFollow,
                                                    onBlockUser = cvm::blockUser,
                                                    onUnblockUser = cvm::unblockUser,
                                                    onReportUser = { uidTarget, reason -> cvm.reportContent("USER", uidTarget, reason) },
                                                    onOpenQuiz = { showQuizDialog = true },
                                                    onOpenPolls = { currentRoute = "polls" },
                                                    onOpenFantasy = { currentRoute = "fantasy" }
                                                )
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
                                            onTransferOwnership = { newOwner -> creatorViewModel.transferOwnership(org, newOwner) },
                                            onSaveScopedCustomRole = if (teamMgmtViewModel != null) {
                                                { name, desc, iconName, colorHex, scopeType, scopedTeams, scopedTourns, dept, perms ->
                                                    teamMgmtViewModel.saveScopedCustomRole(org, name, desc, iconName, colorHex, scopeType, scopedTeams, scopedTourns, dept, perms)
                                                }
                                            } else null,
                                            onDeleteCustomRole = teamMgmtViewModel?.let { tmvm -> tmvm::deleteCustomRole }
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
                                        communityViewModel = communityViewModel,
                                        publisherViewModel = publisherViewModel,
                                        teamMgmtViewModel = teamMgmtViewModel,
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
                                        onManageTeam = { teamId, teamName ->
                                            val resolved = globalTeams.firstOrNull { teamId.isNotBlank() && it.id == teamId }
                                                ?: globalTeams.firstOrNull { teamName.isNotBlank() && it.name.equals(teamName, ignoreCase = true) }
                                            if (resolved != null && teamMgmtViewModel != null) {
                                                profileViewModel.selectTeam(resolved.id)
                                                teamMgmtViewModel.openTeamDashboard(resolved, authorizedAdmin != null)
                                                pushProfileRoute("team_management")
                                            } else {
                                                openTeamProfile(teamId, teamName)
                                            }
                                        },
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
                                            },
                                            teamNews = tmNews.filter { it.teamId == team.id },
                                            onManageTeam = if (teamMgmtViewModel != null) {
                                                {
                                                    val isPlatAdmin = authorizedAdmin != null
                                                    teamMgmtViewModel.openTeamDashboard(team, isPlatAdmin)
                                                    pushProfileRoute("team_management")
                                                }
                                            } else null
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
                                "team_management" -> {
                                    val team = profileActiveTeam
                                    val tmvm = teamMgmtViewModel
                                    if (team != null && tmvm != null) {
                                        val isPlatAdmin = authorizedAdmin != null
                                        val pubList = (publicTournamentsState as? UiState.Success)?.data ?: emptyList()
                                        val myList = (myTournamentsState as? UiState.Success)?.data ?: emptyList()
                                        val allTourns = (myList + pubList).distinctBy { it.id }
                                        val manageableTeams = globalTeams.filter { gt ->
                                            isPlatAdmin || gt.ownerId == viewModel.currentUserId ||
                                                gt.managerUid == viewModel.currentUserId ||
                                                viewModel.currentUserId in gt.managerUids ||
                                                tmMyMemberships.any { it.teamId == gt.id }
                                        }
                                        val teamPlayers = globalPlayers.filter {
                                            it.currentTeamId == team.id || it.teamId == team.id
                                        }
                                        val teamMatches = originalMatches.filter {
                                            it.homeTeam.id == team.id || it.awayTeam.id == team.id ||
                                                it.homeTeam.name.equals(team.name, ignoreCase = true) ||
                                                it.awayTeam.name.equals(team.name, ignoreCase = true)
                                        }
                                        com.example.ui.screens.team.TeamManagementDashboardScreen(
                                            team = team,
                                            manageableTeams = manageableTeams.ifEmpty { listOf(team) },
                                            myOrganizations = myOrganizations,
                                            currentUserId = viewModel.currentUserId,
                                            effectivePermissions = tmvm.effectiveTeamPermissions(team, isPlatAdmin),
                                            members = tmMembers,
                                            invitations = tmInvitations,
                                            securityCodes = tmSecurityCodes,
                                            registrationRequests = tmRequests,
                                            teamNews = tmNews,
                                            teamPlayers = teamPlayers,
                                            teamMatches = teamMatches,
                                            teamTournaments = allTourns,
                                            mediaItems = profileTeamMedia,
                                            activityLogs = tmActivityLogs,
                                            userSearchResults = tmUserResults,
                                            lastGeneratedCode = tmGeneratedCode,
                                            onBack = { popProfileRoute("team_detail") },
                                            onSwitchTeam = { next ->
                                                profileViewModel.selectTeam(next.id)
                                                tmvm.openTeamDashboard(next, isPlatAdmin)
                                            },
                                            onEditTeamInfo = { pushProfileRoute("edit_team") },
                                            onOpenTeamPublicPage = { popProfileRoute("team_detail") },
                                            onOpenPlayer = { pid -> openPlayerProfile(pid, "") },
                                            onOpenMatch = { mid -> selectedMatchId = mid; pushProfileRoute("match_detail") },
                                            onOpenTournament = { tid -> viewModel.selectTournament(tid); pushProfileRoute("tournament_detail") },
                                            onSearchUsers = tmvm::searchUsers,
                                            onSendInvite = { email, uidTarget, uname, type, role, perms, days ->
                                                tmvm.sendTeamInvite(team, email, uidTarget, uname, type, role, perms, days)
                                            },
                                            onRevokeInvite = tmvm::revokeInvite,
                                            onUpdateMemberRole = tmvm::updateMemberRole,
                                            onRevokeMember = tmvm::revokeMember,
                                            onGenerateCode = { label, maxUses, days ->
                                                tmvm.generateSecurityCode(team, label, maxUses, days)
                                            },
                                            onRevokeCode = tmvm::revokeSecurityCode,
                                            onDismissGeneratedCode = tmvm::dismissGeneratedCode,
                                            onDecideRegistration = tmvm::decideRegistration,
                                            onSaveNews = { title, sum, body, cat, cover, status ->
                                                tmvm.saveTeamNews(team, title, sum, body, cat, cover, status)
                                            },
                                            onSetNewsStatus = tmvm::setTeamNewsStatus,
                                            onDeleteNews = tmvm::deleteTeamNews,
                                            onSaveGovernanceSettings = { policy, reqNews, orgId ->
                                                tmvm.updateGovernanceSettings(team, policy, reqNews, orgId)
                                            },
                                            onTransferOwnership = { newUid, name, email, reason ->
                                                tmvm.transferOwnership(team, newUid, name, email, reason)
                                            }
                                        )
                                    } else {
                                        popProfileRoute("home")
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
