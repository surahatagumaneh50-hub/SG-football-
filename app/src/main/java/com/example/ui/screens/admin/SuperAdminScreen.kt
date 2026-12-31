package com.example.ui.screens.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AdminNavSection
import com.example.data.model.AiFeaturePermissions
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.PLATFORM_OWNER_EMAIL
import com.example.data.model.PlatformAdminRole
import com.example.data.model.PlatformPermissions
import com.example.data.model.SystemPlatformRoles
import com.example.ui.screens.admin.aistudio.AiActivityLogsSection
import com.example.ui.screens.admin.aistudio.AiCreationsSection
import com.example.ui.screens.admin.aistudio.AiPreviewTestingSection
import com.example.ui.screens.admin.aistudio.AiPublishedFeaturesSection
import com.example.ui.screens.admin.aistudio.AiSettingsSection
import com.example.ui.screens.admin.aistudio.AiStudioWorkspaceSection
import com.example.ui.screens.admin.aistudio.AiTemplatesSection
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
import com.example.viewmodel.AdminAccessState
import com.example.viewmodel.AiStudioViewModel
import com.example.viewmodel.OnboardingViewModel
import com.example.viewmodel.PredictionsViewModel
import com.example.viewmodel.SuperAdminViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

/**
 * Protected `/admin` route for SG Football Super Admin & Control Center.
 * Strictly gated behind verified Firebase Auth owner email or active adminProfiles role.
 */
@Composable
fun SuperAdminScreen(
    viewModel: SuperAdminViewModel,
    aiStudioViewModel: AiStudioViewModel? = null,
    predictionsViewModel: PredictionsViewModel? = null,
    onboardingViewModel: OnboardingViewModel? = null,
    communityViewModel: com.example.viewmodel.CommunityViewModel? = null,
    publisherViewModel: com.example.viewmodel.PublisherViewModel? = null,
    teamMgmtViewModel: com.example.viewmodel.TeamManagementViewModel? = null,
    globalTeams: List<GlobalTeamDoc> = emptyList(),
    globalPlayers: List<GlobalPlayerDoc> = emptyList(),
    onExitAdmin: () -> Unit,
    onRequestSignIn: () -> Unit,
    onDeniedRedirect: () -> Unit = onExitAdmin,
    onOpenTeam: (teamId: String, teamName: String) -> Unit = { _, _ -> },
    onManageTeam: (teamId: String, teamName: String) -> Unit = { _, _ -> },
    onOpenPlayer: (playerId: String, playerName: String) -> Unit = { _, _ -> }
) {
    BackHandler { onExitAdmin() }

    val access by viewModel.accessState.collectAsStateWithLifecycle()
    val section by viewModel.section.collectAsStateWithLifecycle()
    val searchQuery by viewModel.globalSearch.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbar.collectAsStateWithLifecycle()
    val isBusy by viewModel.busy.collectAsStateWithLifecycle()

    val tournaments by viewModel.tournaments.collectAsStateWithLifecycle()
    val selectedTournament by viewModel.selectedTournament.collectAsStateWithLifecycle()
    val teams by viewModel.selectedTeams.collectAsStateWithLifecycle()
    val players by viewModel.selectedPlayers.collectAsStateWithLifecycle()
    val matches by viewModel.selectedMatches.collectAsStateWithLifecycle()
    val selectedMatch by viewModel.selectedMatch.collectAsStateWithLifecycle()
    val matchEvents by viewModel.selectedMatchEvents.collectAsStateWithLifecycle()
    val penalties by viewModel.selectedPenaltyAttempts.collectAsStateWithLifecycle()
    val matchLineups by viewModel.selectedMatchLineups.collectAsStateWithLifecycle()
    val matchLineupPlayers by viewModel.selectedMatchLineupPlayers.collectAsStateWithLifecycle()
    val matchSubstitutions by viewModel.selectedMatchSubstitutions.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val allOrganizations by viewModel.allOrganizations.collectAsStateWithLifecycle()
    val allCreators by viewModel.allCreators.collectAsStateWithLifecycle()
    val adminProfiles by viewModel.adminProfiles.collectAsStateWithLifecycle()
    val platformRoles by viewModel.platformRoles.collectAsStateWithLifecycle()
    val roleAssignments by viewModel.roleAssignments.collectAsStateWithLifecycle()
    val referees by viewModel.referees.collectAsStateWithLifecycle()
    val competitions by viewModel.competitions.collectAsStateWithLifecycle()
    val news by viewModel.platformNews.collectAsStateWithLifecycle()
    val media by viewModel.platformMedia.collectAsStateWithLifecycle()
    val platformAds by viewModel.platformAds.collectAsStateWithLifecycle()
    val uploadingAdMedia by viewModel.uploadingAdMedia.collectAsStateWithLifecycle()
    val reports by viewModel.contentReports.collectAsStateWithLifecycle()
    val broadcasts by viewModel.broadcasts.collectAsStateWithLifecycle()
    val apiConfigs by viewModel.apiConfigs.collectAsStateWithLifecycle()
    val settings by viewModel.platformSettings.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(snackbarMsg) {
        if (snackbarMsg != null) {
            snackbarHostState.showSnackbar(snackbarMsg!!)
            viewModel.clearSnackbar()
        }
    }

    val aiSnack = aiStudioViewModel?.snackbar?.collectAsStateWithLifecycle()?.value
    LaunchedEffect(aiSnack) {
        if (aiSnack != null) {
            snackbarHostState.showSnackbar(aiSnack)
            aiStudioViewModel?.clearSnackbar()
        }
    }

    val predSnack = predictionsViewModel?.snackbar?.collectAsStateWithLifecycle()?.value
    LaunchedEffect(predSnack) {
        if (predSnack != null) {
            snackbarHostState.showSnackbar(predSnack)
            predictionsViewModel?.clearSnackbar()
        }
    }

    val dbCountries = onboardingViewModel?.adminCountries?.collectAsStateWithLifecycle()?.value.orEmpty()
    val dbBusy = onboardingViewModel?.busy?.collectAsStateWithLifecycle()?.value ?: false
    val dbUploading = onboardingViewModel?.uploadingAsset?.collectAsStateWithLifecycle()?.value ?: false
    val dbSnack = onboardingViewModel?.snackbar?.collectAsStateWithLifecycle()?.value
    LaunchedEffect(dbSnack) {
        if (dbSnack != null) {
            snackbarHostState.showSnackbar(dbSnack)
            onboardingViewModel?.clearSnackbar()
        }
    }

    LaunchedEffect(access) {
        val authorized = access is AdminAccessState.Authorized
        aiStudioViewModel?.setAdminAccess(authorized)
        onboardingViewModel?.setAdminAccess(authorized)
    }

    when (val st = access) {
        is AdminAccessState.Checking -> {
            Box(Modifier.fillMaxSize().background(SgBgMain), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = SgPrimaryBlue)
                    Spacer(Modifier.height(12.dp))
                    Text("Verifying /admin credentials…", color = SgTextSecondary)
                }
            }
        }
        is AdminAccessState.Denied -> {
            LaunchedEffect(st) {
                onDeniedRedirect()
            }
            Box(Modifier.fillMaxSize().background(SgBgMain), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SgPrimaryBlue)
            }
        }
        is AdminAccessState.Authorized -> {
            val isSuperAdmin = st.role == PlatformAdminRole.SUPER_ADMIN || st.isPrimaryOwner
            val currentAdminUid = remember(st.email) { Firebase.auth.currentUser?.uid.orEmpty() }
            val isAnalyticsOnly = !isSuperAdmin &&
                PlatformPermissions.VIEW_ANALYTICS in st.effectivePermissions &&
                PlatformPermissions.MANAGE_USERS !in st.effectivePermissions &&
                PlatformPermissions.MANAGE_ROLES !in st.effectivePermissions &&
                PlatformPermissions.MANAGE_TOURNAMENTS !in st.effectivePermissions &&
                PlatformPermissions.MANAGE_MATCHES !in st.effectivePermissions &&
                PlatformPermissions.LIVE_CONTROL !in st.effectivePermissions &&
                PlatformPermissions.MANAGE_CONTENT !in st.effectivePermissions &&
                PlatformPermissions.MANAGE_DATA !in st.effectivePermissions

            BoxWithConstraints(Modifier.fillMaxSize().background(SgBgMain)) {
                val isDesktop = maxWidth >= 840.dp

                val contentBody: @Composable () -> Unit = {
                    Scaffold(
                        containerColor = SgBgMain,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            Surface(color = SgBgSecondary, border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        if (!isDesktop) {
                                            IconButton(onClick = { scope.launch { drawerState.open() } }, modifier = Modifier.testTag("admin_menu_button")) {
                                                Icon(Icons.Default.Menu, contentDescription = "Admin menu", tint = SgTextMain)
                                            }
                                        }
                                        IconButton(onClick = onExitAdmin) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit admin", tint = SgSecondaryBlue)
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("SG Control Center", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                            }
                                            Text(
                                                "${if (st.assignedRoles.isNotEmpty()) st.assignedRoles.joinToString(" · ") else st.role.title} · ${st.email.ifBlank { PLATFORM_OWNER_EMAIL }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SgSuccessGreen,
                                                maxLines = 1
                                            )
                                        }
                                        AdminStatusPill(
                                            when {
                                                isSuperAdmin -> "SUPER"
                                                isAnalyticsOnly -> "READ-ONLY"
                                                else -> "ADMIN"
                                            },
                                            if (isAnalyticsOnly) SgWarningYellow else SgPrimaryBlue
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = viewModel::setGlobalSearch,
                                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                        placeholder = { Text("Search users, tournaments, matches…", style = MaterialTheme.typography.bodySmall) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (tournaments.isNotEmpty()) {
                                        LazyRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(tournaments, key = { it.id }) { t ->
                                                FilterChip(
                                                    selected = t.id == selectedTournament?.id,
                                                    onClick = { viewModel.selectTournament(t.id) },
                                                    label = { Text(t.shortCode.ifBlank { t.name.take(12) }, style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(Modifier.fillMaxSize().padding(innerPadding).padding(12.dp)) {
                            when (section) {
                                AdminNavSection.DASHBOARD -> AdminDashboardSection(
                                    users = users, tournaments = tournaments, selectedTournament = selectedTournament,
                                    teams = teams, players = players,
                                    matches = matches, media = media, reports = reports, auditLogs = auditLogs,
                                    onNavigate = viewModel::setSection,
                                    onOpenMatch = { viewModel.selectMatch(it) }
                                )
                                AdminNavSection.LIVE_PREVIEW -> AdminLivePreviewSection(
                                    tournaments = tournaments,
                                    selectedTournament = selectedTournament,
                                    teams = teams,
                                    matches = matches,
                                    isBusy = isBusy,
                                    onSelectTournament = viewModel::selectTournament,
                                    onSaveLivePreview = viewModel::updateTournamentLivePreview,
                                    onOpenLiveConsole = { viewModel.setSection(AdminNavSection.LIVE_CONTROL) }
                                )
                                AdminNavSection.LIVE_CONTROL -> AdminLiveControlSection(
                                    matches = matches, selectedMatch = selectedMatch,
                                    teams = teams, players = players, events = matchEvents,
                                    lineups = matchLineups, lineupPlayers = matchLineupPlayers,
                                    substitutions = matchSubstitutions,
                                    isBusy = isBusy, onSelectMatch = viewModel::selectMatch,
                                    onAction = viewModel::runMatchControl,
                                    onQuickGoal = { sub ->
                                        viewModel.recordQuickGoal(
                                            sub.idempotencyKey, sub.teamSide, sub.teamId, sub.teamName,
                                            sub.scorerId, sub.scorerName, sub.assistId, sub.assistName,
                                            sub.goalType, sub.matchMinute, sub.extraMinute, sub.period,
                                            sub.description, sub.mediaUrl, sub.mediaType
                                        )
                                    },
                                    onCorrectGoal = viewModel::correctGoalEvent,
                                    onReverseEvent = viewModel::reverseEvent,
                                    onSetStoppage = viewModel::setMatchStoppage,
                                    onCorrectKickoff = viewModel::correctKickoffOffset,
                                    onSaveOfficials = viewModel::updateMatchOfficials,
                                    onSaveLineup = viewModel::saveLineup,
                                    onAddNewPlayer = { req, onCreated -> viewModel.addPlayerForLineup(req, onCreated = onCreated) },
                                    onExecuteSubstitution = viewModel::executeSubstitution,
                                    onLiveFormationChange = viewModel::changeFormationLive,
                                    onLiveCaptainChange = viewModel::changeCaptainLive
                                )
                                AdminNavSection.MATCHES -> AdminMatchesSection(
                                    teams = teams, matches = matches,
                                    isBusy = isBusy,
                                    onGenerateFixtures = viewModel::generateFixtures,
                                    onScheduleMatch = viewModel::scheduleMatch,
                                    onUpdateMatchDetails = viewModel::updateMatchDetails,
                                    onDeleteMatch = viewModel::deleteMatch,
                                    onOpenLive = { viewModel.selectMatch(it); viewModel.setSection(AdminNavSection.LIVE_CONTROL) }
                                )
                                AdminNavSection.GOALS_EVENTS -> AdminGoalsEventsSection(
                                    match = selectedMatch, players = players, events = matchEvents,
                                    onRecordEvent = viewModel::recordEvent,
                                    onReverseEvent = viewModel::reverseEvent,
                                    onEditEventTime = viewModel::updateEventTime,
                                    onCorrectGoal = viewModel::correctGoalEvent
                                )
                                AdminNavSection.PENALTIES -> AdminPenaltiesSection(
                                    match = selectedMatch, players = players, attempts = penalties,
                                    onRecordPenalty = viewModel::recordPenalty
                                )
                                AdminNavSection.TOURNAMENTS -> AdminTournamentsSection(
                                    tournaments = tournaments, selectedTournamentId = selectedTournament?.id,
                                    searchQuery = searchQuery, onSelect = viewModel::selectTournament,
                                    onCreateQuick = viewModel::createQuickTournament,
                                    onUpdateStatus = viewModel::updateTournamentStatus,
                                    onDelete = viewModel::deleteTournament
                                )
                                AdminNavSection.COMPETITIONS -> AdminCompetitionsSection(competitions, viewModel::saveCompetition)
                                AdminNavSection.TEAMS -> AdminTeamsSection(
                                    teams = teams,
                                    globalTeams = globalTeams,
                                    onAddTeam = viewModel::addTeam,
                                    onOpenTeam = onOpenTeam,
                                    onManageTeam = onManageTeam
                                )
                                AdminNavSection.PLAYERS -> AdminPlayersSection(teams, players, viewModel::addPlayer, viewModel::correctPlayerStats, onOpenPlayer)
                                AdminNavSection.DB_OVERVIEW -> AdminDbOverviewSection(
                                    countries = dbCountries,
                                    globalTeams = globalTeams,
                                    globalPlayers = globalPlayers,
                                    auditLogs = auditLogs,
                                    onNavigate = viewModel::setSection
                                )
                                AdminNavSection.DB_COUNTRIES -> onboardingViewModel?.let { ovm ->
                                    AdminCountriesSection(
                                        countries = dbCountries,
                                        globalTeams = globalTeams,
                                        globalPlayers = globalPlayers,
                                        isBusy = dbBusy,
                                        isUploading = dbUploading,
                                        onUploadAsset = ovm::uploadAsset,
                                        onSaveCountry = { draft, onSaved -> ovm.saveCountry(draft, onSaved) },
                                        onSetStatus = ovm::setCountryStatus,
                                        onDeleteCountry = { c -> ovm.deleteCountry(c, globalTeams, globalPlayers) }
                                    )
                                } ?: Text("Database service unavailable.", color = SgTextSecondary)
                                AdminNavSection.DB_TEAMS -> onboardingViewModel?.let { ovm ->
                                    AdminTeamsRegistrySection(
                                        countries = dbCountries,
                                        teams = globalTeams,
                                        players = globalPlayers,
                                        isBusy = dbBusy,
                                        isUploading = dbUploading,
                                        onUploadAsset = ovm::uploadAsset,
                                        onSaveTeam = { draft, onSaved -> ovm.saveTeam(draft, globalTeams, onSaved) },
                                        onSetTeamStatus = ovm::setTeamStatus,
                                        onOpenTeam = onOpenTeam,
                                        onManageTeam = { tm -> onManageTeam(tm.id, tm.name) }
                                    )
                                } ?: Text("Database service unavailable.", color = SgTextSecondary)
                                AdminNavSection.DB_PLAYERS -> onboardingViewModel?.let { ovm ->
                                    AdminPlayersRegistrySection(
                                        countries = dbCountries,
                                        teams = globalTeams,
                                        players = globalPlayers,
                                        isBusy = dbBusy,
                                        isUploading = dbUploading,
                                        onUploadAsset = ovm::uploadAsset,
                                        onSavePlayer = { draft, existing, onSaved -> ovm.savePlayer(draft, existing, onSaved) },
                                        onSetPlayerStatus = ovm::setPlayerStatus,
                                        onOpenPlayer = onOpenPlayer
                                    )
                                } ?: Text("Database service unavailable.", color = SgTextSecondary)
                                AdminNavSection.REFEREES -> AdminRefereesSection(referees, viewModel::saveReferee)
                                AdminNavSection.STANDINGS -> AdminStandingsSection(selectedTournament, teams, matches)
                                AdminNavSection.STATISTICS -> AdminStatisticsSection(players)
                                AdminNavSection.FIXTURE_GENERATOR -> AdminFixtureGeneratorSection(
                                    tournament = selectedTournament,
                                    teams = teams,
                                    matches = matches,
                                    isBusy = isBusy,
                                    onGenerateFixtures = viewModel::generateFixtures,
                                    onGenerateNextSwissRound = viewModel::generateNextSwissRound,
                                    onOpenMatchInLiveControl = { m ->
                                        viewModel.selectMatch(m.id)
                                        viewModel.setSection(AdminNavSection.LIVE_CONTROL)
                                    }
                                )
                                AdminNavSection.PREDICTION_MANAGEMENT -> predictionsViewModel?.let { pvm ->
                                    AdminPredictionsSection(
                                        predictionsVm = pvm,
                                        matches = matches,
                                        tournamentId = selectedTournament?.id.orEmpty()
                                    )
                                } ?: Text("Prediction service unavailable.", color = SgTextSecondary)
                                AdminNavSection.USERS_ROLES,
                                AdminNavSection.USERS -> AdminUsersRolesSection(
                                    users = users,
                                    platformRoles = platformRoles,
                                    roleAssignments = roleAssignments,
                                    organizations = allOrganizations,
                                    tournaments = tournaments,
                                    auditLogs = auditLogs,
                                    globalSearch = searchQuery,
                                    currentAdminUid = currentAdminUid,
                                    isSuperAdmin = isSuperAdmin,
                                    effectivePermissions = st.effectivePermissions,
                                    onAssignRoles = viewModel::assignPlatformRoles,
                                    onReplaceRoles = viewModel::replaceUserPlatformRoles,
                                    onRemoveRole = viewModel::removePlatformRole,
                                    onSetUserStatus = viewModel::setUserStatusWithReason,
                                    onCreateRole = viewModel::createCustomPlatformRole,
                                    onUpdateRole = viewModel::updatePlatformRole,
                                    onDeleteRole = viewModel::deleteCustomPlatformRole
                                )
                                AdminNavSection.ORGANIZATIONS -> AdminOrganizationsSection(allOrganizations, allCreators, tournaments, searchQuery, viewModel::setOrganizationStatus)
                                AdminNavSection.TEAM_OWNERSHIP -> teamMgmtViewModel?.let { tmvm ->
                                    val ownerships by tmvm.adminOwnerships.collectAsStateWithLifecycle()
                                    AdminTeamOwnershipSection(
                                        globalTeams = globalTeams,
                                        ownerships = ownerships,
                                        searchQuery = searchQuery,
                                        onSetDisputeStatus = tmvm::setOwnershipDispute,
                                        onOpenTeam = onOpenTeam,
                                        onManageTeam = { tm -> onManageTeam(tm.id, tm.name) }
                                    )
                                } ?: Text("Team management service unavailable.", color = SgTextSecondary)
                                AdminNavSection.REGISTRATION_REQUESTS -> teamMgmtViewModel?.let { tmvm ->
                                    val reqs by tmvm.adminRegistrationRequests.collectAsStateWithLifecycle()
                                    AdminRegistrationRequestsSection(
                                        requests = reqs,
                                        searchQuery = searchQuery,
                                        onDecide = tmvm::decideRegistration
                                    )
                                } ?: Text("Registration service unavailable.", color = SgTextSecondary)
                                AdminNavSection.SECURITY_CODES -> teamMgmtViewModel?.let { tmvm ->
                                    val codes by tmvm.adminSecurityCodes.collectAsStateWithLifecycle()
                                    val logs by tmvm.adminActivityLogs.collectAsStateWithLifecycle()
                                    AdminSecurityCodesSection(
                                        codes = codes,
                                        recentLogs = logs,
                                        searchQuery = searchQuery,
                                        onRevoke = tmvm::revokeSecurityCode
                                    )
                                } ?: Text("Security codes service unavailable.", color = SgTextSecondary)
                                AdminNavSection.TOURNAMENT_ADMINS -> AdminRolesSection(adminProfiles, isSuperAdmin, viewModel::saveAdminRole)
                                AdminNavSection.MEDIA_CENTER -> AdminMediaCenterSection(media, viewModel::saveMedia, viewModel::moderateMedia)
                                AdminNavSection.NEWS_ARTICLES -> AdminNewsSection(news, viewModel::publishNews)
                                AdminNavSection.PUBLISHER_DASHBOARD -> publisherViewModel?.let { pvm ->
                                    val myArt by pvm.myArticles.collectAsStateWithLifecycle()
                                    val myVid by pvm.myVideos.collectAsStateWithLifecycle()
                                    val myImg by pvm.myImages.collectAsStateWithLifecycle()
                                    val upProg by pvm.uploadProgress.collectAsStateWithLifecycle()
                                    com.example.ui.screens.publisher.PublisherDashboardScreen(
                                        myArticles = myArt,
                                        myVideos = myVid,
                                        myImages = myImg,
                                        canPublishDirect = isSuperAdmin || com.example.data.model.PublisherPermissions.PUBLISH_DIRECT in st.effectivePermissions,
                                        uploadProgress = upProg,
                                        onBack = { viewModel.setSection(AdminNavSection.DASHBOARD) },
                                        onSaveArticle = pvm::saveArticle,
                                        onUploadImage = pvm::uploadEditorialImage,
                                        onAddVideo = pvm::addVideo
                                    )
                                }
                                AdminNavSection.CONTENT_REVIEWS -> publisherViewModel?.let { pvm ->
                                    val allArt by pvm.allAdminArticles.collectAsStateWithLifecycle()
                                    AdminContentApprovalSection(
                                        articles = allArt,
                                        onReview = pvm::reviewArticle,
                                        onSetStatus = pvm::setArticleStatus
                                    )
                                }
                                AdminNavSection.POLLS_ADMIN -> communityViewModel?.let { cvm ->
                                    val allPolls by cvm.adminPolls.collectAsStateWithLifecycle()
                                    AdminPollsSection(
                                        polls = allPolls,
                                        onSavePoll = cvm::savePoll,
                                        onSetPollStatus = cvm::setPollStatus
                                    )
                                }
                                AdminNavSection.FANTASY_ADMIN -> communityViewModel?.let { cvm ->
                                    val fComps by cvm.fantasyCompetitions.collectAsStateWithLifecycle()
                                    val fGws by cvm.fantasyGameweeks.collectAsStateWithLifecycle()
                                    val fRules by cvm.fantasyScoringRules.collectAsStateWithLifecycle()
                                    val fTeams by cvm.allFantasyTeams.collectAsStateWithLifecycle()
                                    val fPrices by cvm.fantasyPlayerPrices.collectAsStateWithLifecycle()
                                    val fLeagues by cvm.fantasyPrivateLeagues.collectAsStateWithLifecycle()
                                    val fSnaps by cvm.fantasySnapshots.collectAsStateWithLifecycle()
                                    val fLogs by cvm.fantasyAuditLogs.collectAsStateWithLifecycle()
                                    AdminFantasyDashboard(
                                        competitions = fComps,
                                        gameweeks = fGws,
                                        scoringRules = fRules,
                                        allTeams = fTeams,
                                        globalPlayers = globalPlayers,
                                        playerPrices = fPrices,
                                        privateLeagues = fLeagues,
                                        snapshots = fSnaps,
                                        auditLogs = fLogs,
                                        onSaveCompetition = cvm::saveFantasyCompetition,
                                        onSaveGameweek = cvm::saveFantasyGameweek,
                                        onLockGameweek = cvm::lockFantasyGameweek,
                                        onSaveScoringRules = cvm::saveFantasyScoringRules,
                                        onSavePlayerPrice = cvm::saveFantasyPlayerPrice,
                                        onRevokeLeagueInvite = { leagueId -> cvm.rotatePrivateLeagueCode(leagueId, revokeOnly = true) }
                                    )
                                }
                                AdminNavSection.XP_ADMIN -> communityViewModel?.let { cvm ->
                                    val xCfg by cvm.xpConfig.collectAsStateWithLifecycle()
                                    val xBoard by cvm.xpLeaderboard.collectAsStateWithLifecycle()
                                    AdminXpSection(
                                        xpConfig = xCfg,
                                        leaderboard = xBoard,
                                        onSaveConfig = cvm::saveXpConfig,
                                        onSeedBadges = cvm::seedBadges
                                    )
                                }
                                AdminNavSection.ADS_MANAGER -> AdminAdsSection(
                                    ads = platformAds,
                                    isBusy = isBusy,
                                    isUploadingMedia = uploadingAdMedia,
                                    onUploadMedia = viewModel::uploadAdMedia,
                                    onSaveAd = viewModel::savePlatformAd,
                                    onSetStatus = viewModel::setPlatformAdStatus,
                                    onDeleteAd = viewModel::deletePlatformAd
                                )
                                AdminNavSection.NOTIFICATIONS -> AdminNotificationsSection(broadcasts, viewModel::sendBroadcast)
                                AdminNavSection.REPORTS -> AdminReportsSection(reports, viewModel::resolveReport)
                                AdminNavSection.AI_BUILDER -> aiStudioViewModel?.let { aiVm ->
                                    AiStudioWorkspaceSection(
                                        aiVm = aiVm,
                                        matches = matches,
                                        canPublish = AiFeaturePermissions.has(isSuperAdmin, st.effectivePermissions, AiFeaturePermissions.PUBLISH),
                                        canEdit = AiFeaturePermissions.has(isSuperAdmin, st.effectivePermissions, AiFeaturePermissions.EDIT) ||
                                            AiFeaturePermissions.has(isSuperAdmin, st.effectivePermissions, AiFeaturePermissions.CREATE)
                                    )
                                }
                                AdminNavSection.AI_CREATIONS -> aiStudioViewModel?.let { aiVm ->
                                    AiCreationsSection(
                                        aiVm = aiVm,
                                        canEdit = AiFeaturePermissions.has(isSuperAdmin, st.effectivePermissions, AiFeaturePermissions.EDIT),
                                        canPublish = AiFeaturePermissions.has(isSuperAdmin, st.effectivePermissions, AiFeaturePermissions.PUBLISH),
                                        canDisable = AiFeaturePermissions.has(isSuperAdmin, st.effectivePermissions, AiFeaturePermissions.DISABLE),
                                        canDelete = AiFeaturePermissions.has(isSuperAdmin, st.effectivePermissions, AiFeaturePermissions.DELETE),
                                        onOpenInBuilder = { f ->
                                            aiVm.openExistingFeature(f)
                                            viewModel.setSection(AdminNavSection.AI_BUILDER)
                                        },
                                        onOpenPreviewTest = { f ->
                                            aiVm.openExistingFeature(f)
                                            viewModel.setSection(AdminNavSection.AI_PREVIEW_TEST)
                                        }
                                    )
                                }
                                AdminNavSection.AI_TEMPLATES -> aiStudioViewModel?.let { aiVm ->
                                    AiTemplatesSection(
                                        onUseTemplate = { tpl ->
                                            aiVm.applyTemplate(tpl)
                                            viewModel.setSection(AdminNavSection.AI_BUILDER)
                                        }
                                    )
                                }
                                AdminNavSection.AI_PREVIEW_TEST -> aiStudioViewModel?.let { aiVm ->
                                    AiPreviewTestingSection(
                                        aiVm = aiVm,
                                        canPublish = AiFeaturePermissions.has(isSuperAdmin, st.effectivePermissions, AiFeaturePermissions.PUBLISH)
                                    )
                                }
                                AdminNavSection.AI_PUBLISHED -> aiStudioViewModel?.let { aiVm ->
                                    AiPublishedFeaturesSection(
                                        aiVm = aiVm,
                                        canDisable = AiFeaturePermissions.has(isSuperAdmin, st.effectivePermissions, AiFeaturePermissions.DISABLE),
                                        onOpenInBuilder = { f ->
                                            aiVm.openExistingFeature(f)
                                            viewModel.setSection(AdminNavSection.AI_BUILDER)
                                        }
                                    )
                                }
                                AdminNavSection.AI_SETTINGS -> aiStudioViewModel?.let { aiVm ->
                                    AiSettingsSection(
                                        aiVm = aiVm,
                                        canManage = AiFeaturePermissions.has(isSuperAdmin, st.effectivePermissions, AiFeaturePermissions.MANAGE_SETTINGS)
                                    )
                                }
                                AdminNavSection.AI_ACTIVITY_LOGS -> aiStudioViewModel?.let { aiVm ->
                                    AiActivityLogsSection(aiVm = aiVm)
                                }
                                AdminNavSection.FOOTBALL_API -> AdminApiControlSection(apiConfigs, viewModel::saveApiConfig)
                                AdminNavSection.AUDIT_LOGS -> AdminAuditLogsSection(auditLogs)
                                AdminNavSection.PLATFORM_SETTINGS -> AdminSettingsSection(settings, viewModel::savePlatformSettings)
                            }
                        }
                    }
                }

                if (isDesktop) {
                    Row(Modifier.fillMaxSize()) {
                        AdminSidebarContent(
                            role = st.role,
                            isSuperAdmin = isSuperAdmin,
                            effectivePermissions = st.effectivePermissions,
                            section = section,
                            onSelect = viewModel::setSection,
                            modifier = Modifier.width(240.dp).fillMaxHeight()
                        )
                        Box(Modifier.weight(1f).fillMaxHeight()) { contentBody() }
                    }
                } else {
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            ModalDrawerSheet(drawerContainerColor = SgBgSecondary) {
                                AdminSidebarContent(
                                    role = st.role,
                                    isSuperAdmin = isSuperAdmin,
                                    effectivePermissions = st.effectivePermissions,
                                    section = section,
                                    onSelect = {
                                        viewModel.setSection(it)
                                        scope.launch { drawerState.close() }
                                    },
                                    modifier = Modifier.width(260.dp).fillMaxHeight()
                                )
                            }
                        }
                    ) {
                        contentBody()
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSidebarContent(
    role: PlatformAdminRole,
    isSuperAdmin: Boolean,
    effectivePermissions: Set<String>,
    section: AdminNavSection,
    onSelect: (AdminNavSection) -> Unit,
    modifier: Modifier = Modifier
) {
    var navSearch by remember { mutableStateOf("") }
    val expandedGroups = remember {
        mutableStateMapOf(
            "Command & Live" to true,
            "Tournaments & Matches" to true,
            "Football Database" to false,
            "Community & Content" to false,
            "Growth & Moderation" to false,
            "System & AI Studio" to false
        )
    }

    // Auto-expand the group holding the currently selected section
    LaunchedEffect(section) {
        expandedGroups[section.group] = true
    }

    val grouped = remember(isSuperAdmin, effectivePermissions, navSearch) {
        val q = navSearch.trim()
        AdminNavSection.entries
            .filter { SystemPlatformRoles.canAccessNavSection(it, isSuperAdmin, effectivePermissions) }
            .filter { q.isEmpty() || it.title.contains(q, true) || it.group.contains(q, true) }
            .groupBy { it.group }
    }
    val controlLabel = when {
        isSuperAdmin -> "SUPER ADMIN · V1.0 FINAL"
        role == PlatformAdminRole.PLATFORM_ADMIN -> "PLATFORM ADMIN · V1.0"
        else -> "${role.title.uppercase()} · V1.0"
    }
    Surface(modifier = modifier, color = SgBgSecondary, border = BorderStroke(1.dp, SgBorder)) {
        LazyColumn(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("SG FOOTBALL", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = SgPrimaryBlue)
                        Text(controlLabel, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                    }
                    AdminStatusPill("LIVE", SgSuccessGreen)
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = navSearch,
                    onValueChange = { navSearch = it },
                    placeholder = { Text("Jump to tool…", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = SgBorder)
            }
            grouped.forEach { (groupName, itemsList) ->
                val isOpen = navSearch.isNotBlank() || (expandedGroups[groupName] ?: true)
                item(key = "hdr_$groupName") {
                    Surface(
                        color = Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedGroups[groupName] = !isOpen }
                            .padding(vertical = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                groupName.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = SgSecondaryBlue
                            )
                            Text(
                                "${itemsList.size}  ${if (isOpen) "▾" else "▸"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SgTextSecondary
                            )
                        }
                    }
                }
                if (isOpen) {
                    items(itemsList, key = { it.name }) { nav ->
                        val active = nav == section
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) SgAccentBlue.copy(alpha = 0.28f) else Color.Transparent,
                            border = if (active) BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.6f)) else null,
                            modifier = Modifier.fillMaxWidth().clickable { onSelect(nav) }
                        ) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(nav.icon(), contentDescription = null, tint = if (active) SgPrimaryBlue else SgTextSecondary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    nav.title,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Normal),
                                    color = if (active) Color.White else SgTextMain
                                )
                            }
                        }
                    }
                }
            }
            if (grouped.isEmpty()) {
                item {
                    Text(
                        "No admin tools match \"$navSearch\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = SgTextSecondary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
