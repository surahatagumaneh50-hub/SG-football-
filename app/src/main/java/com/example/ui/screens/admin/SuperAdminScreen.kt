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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AdminNavSection
import com.example.data.model.PLATFORM_OWNER_EMAIL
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
import com.example.viewmodel.AdminAccessState
import com.example.viewmodel.SuperAdminViewModel
import kotlinx.coroutines.launch

/**
 * Protected `/admin` route for SG Football Super Admin & Control Center.
 * Strictly gated behind verified Firebase Auth owner email or active adminProfiles role.
 */
@Composable
fun SuperAdminScreen(
    viewModel: SuperAdminViewModel,
    onExitAdmin: () -> Unit,
    onRequestSignIn: () -> Unit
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
    val referees by viewModel.referees.collectAsStateWithLifecycle()
    val competitions by viewModel.competitions.collectAsStateWithLifecycle()
    val news by viewModel.platformNews.collectAsStateWithLifecycle()
    val media by viewModel.platformMedia.collectAsStateWithLifecycle()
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
            Box(Modifier.fillMaxSize().background(SgBgMain).padding(24.dp), contentAlignment = Alignment.Center) {
                AdminCard(borderColor = SgLiveRed.copy(alpha = 0.55f)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = SgLiveRed, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("Protected Area: /admin", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                        Spacer(Modifier.height(6.dp))
                        Text(st.message, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = onRequestSignIn, colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)), modifier = Modifier.fillMaxWidth()) {
                            Text("Sign in with Google")
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = onExitAdmin, modifier = Modifier.fillMaxWidth()) { Text("Back to SG Football") }
                    }
                }
            }
        }
        is AdminAccessState.Authorized -> {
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
                                            Text("${st.role.title} · ${st.email.ifBlank { PLATFORM_OWNER_EMAIL }}", style = MaterialTheme.typography.labelSmall, color = SgSuccessGreen)
                                        }
                                        AdminStatusPill("/admin", SgPrimaryBlue)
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
                                    users = users, tournaments = tournaments, teams = teams, players = players,
                                    matches = matches, media = media, reports = reports, auditLogs = auditLogs,
                                    onNavigate = viewModel::setSection,
                                    onOpenMatch = { viewModel.selectMatch(it) }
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
                                    onGenerateFixtures = viewModel::generateFixtures,
                                    onScheduleMatch = viewModel::scheduleMatch,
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
                                AdminNavSection.TEAMS -> AdminTeamsSection(teams, viewModel::addTeam)
                                AdminNavSection.PLAYERS -> AdminPlayersSection(teams, players, viewModel::addPlayer, viewModel::correctPlayerStats)
                                AdminNavSection.REFEREES -> AdminRefereesSection(referees, viewModel::saveReferee)
                                AdminNavSection.STANDINGS -> AdminStandingsSection(selectedTournament, teams, matches)
                                AdminNavSection.STATISTICS -> AdminStatisticsSection(players)
                                AdminNavSection.USERS -> AdminUsersSection(users, searchQuery, viewModel::setUserStatus)
                                AdminNavSection.ORGANIZATIONS -> AdminOrganizationsSection(allOrganizations, allCreators, tournaments, searchQuery, viewModel::setOrganizationStatus)
                                AdminNavSection.TOURNAMENT_ADMINS -> AdminRolesSection(adminProfiles, st.isPrimaryOwner, viewModel::saveAdminRole)
                                AdminNavSection.MEDIA_CENTER -> AdminMediaCenterSection(media, viewModel::saveMedia, viewModel::moderateMedia)
                                AdminNavSection.NEWS_ARTICLES -> AdminNewsSection(news, viewModel::publishNews)
                                AdminNavSection.NOTIFICATIONS -> AdminNotificationsSection(broadcasts, viewModel::sendBroadcast)
                                AdminNavSection.REPORTS -> AdminReportsSection(reports, viewModel::resolveReport)
                                AdminNavSection.FOOTBALL_API -> AdminApiControlSection(apiConfigs, viewModel::saveApiConfig)
                                AdminNavSection.AUDIT_LOGS -> AdminAuditLogsSection(auditLogs)
                                AdminNavSection.PLATFORM_SETTINGS -> AdminSettingsSection(settings, viewModel::savePlatformSettings)
                            }
                        }
                    }
                }

                if (isDesktop) {
                    Row(Modifier.fillMaxSize()) {
                        AdminSidebarContent(section = section, onSelect = viewModel::setSection, modifier = Modifier.width(240.dp).fillMaxHeight())
                        Box(Modifier.weight(1f).fillMaxHeight()) { contentBody() }
                    }
                } else {
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            ModalDrawerSheet(drawerContainerColor = SgBgSecondary) {
                                AdminSidebarContent(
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
    section: AdminNavSection,
    onSelect: (AdminNavSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val grouped = remember { AdminNavSection.entries.groupBy { it.group } }
    Surface(modifier = modifier, color = SgBgSecondary, border = BorderStroke(1.dp, SgBorder)) {
        LazyColumn(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            item {
                Text("SG FOOTBALL", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = SgPrimaryBlue, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                Text("SUPER ADMIN CONTROL", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary, modifier = Modifier.padding(horizontal = 8.dp))
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = SgBorder)
            }
            grouped.forEach { (groupName, itemsList) ->
                item {
                    Text(groupName.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue, modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 4.dp))
                }
                items(itemsList, key = { it.name }) { nav ->
                    val active = nav == section
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) SgAccentBlue.copy(alpha = 0.28f) else Color.Transparent,
                        border = if (active) BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.6f)) else null,
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(nav) }
                    ) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(nav.icon(), contentDescription = null, tint = if (active) SgPrimaryBlue else SgTextSecondary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(nav.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Normal), color = if (active) Color.White else SgTextMain)
                        }
                    }
                }
            }
        }
    }
}
