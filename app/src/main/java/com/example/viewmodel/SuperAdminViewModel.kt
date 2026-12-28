package com.example.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminNavSection
import com.example.data.model.AdminProfileDoc
import com.example.data.model.ApiConfigDoc
import com.example.data.model.BroadcastNotificationDoc
import com.example.data.model.CompetitionDoc
import com.example.data.model.ContentReportDoc
import com.example.data.model.LiveEventType
import com.example.data.model.MatchEventDoc
import com.example.data.model.PLATFORM_OWNER_EMAIL
import com.example.data.model.PenaltyAttemptDoc
import com.example.data.model.PlatformAdminRole
import com.example.data.model.PlatformAuditLogDoc
import com.example.data.model.PlatformMediaDoc
import com.example.data.model.PlatformNewsDoc
import com.example.data.model.PlatformSettingsDoc
import com.example.data.model.RefereeDoc
import com.example.data.model.TournamentDoc
import com.example.data.model.TournamentMatchDoc
import com.example.data.model.TournamentPlayerDoc
import com.example.data.model.TournamentTeamDoc
import com.example.data.model.UserProfileDoc
import com.example.data.model.CreatorProfileDoc
import com.example.data.model.OrganizationDoc
import com.example.data.model.PlatformAdDoc
import com.example.data.model.PlatformRoleAssignmentDoc
import com.example.data.model.PlatformRoleDoc
import com.example.data.model.SgAdMediaType
import com.example.data.model.SgAdPlacement
import com.example.data.model.SgAdStatus
import com.example.data.model.SgAdType
import com.example.data.model.SgBannerSize
import com.example.data.model.SystemPlatformRoles
import com.example.data.remote.AdminRepository
import com.example.data.remote.AdsRepository
import com.example.data.remote.CreatorOrgRepository
import com.example.data.remote.PlatformRoleRepository
import com.example.data.remote.SgFootballRepository
import com.example.domain.MatchControlAction
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AdminAccessState {
    data object Checking : AdminAccessState
    data class Authorized(
        val role: PlatformAdminRole,
        val isPrimaryOwner: Boolean,
        val email: String,
        val displayName: String,
        val assignedRoles: List<String> = emptyList(),
        val effectivePermissions: Set<String> = emptySet()
    ) : AdminAccessState
    data class Denied(val message: String) : AdminAccessState
}

@OptIn(ExperimentalCoroutinesApi::class)
class SuperAdminViewModel(
    private val adminRepo: AdminRepository?,
    private val sgRepo: SgFootballRepository?,
    private val creatorOrgRepo: CreatorOrgRepository? = null,
    private val lineupRepo: com.example.data.remote.LineupRepository? = null,
    private val platformRoleRepo: PlatformRoleRepository? = null,
    private val adsRepo: AdsRepository? = null
) : ViewModel() {

    private val _accessState = MutableStateFlow<AdminAccessState>(AdminAccessState.Checking)
    val accessState: StateFlow<AdminAccessState> = _accessState.asStateFlow()

    private val _section = MutableStateFlow(AdminNavSection.DASHBOARD)
    val section: StateFlow<AdminNavSection> = _section.asStateFlow()

    private val _globalSearch = MutableStateFlow("")
    val globalSearch: StateFlow<String> = _globalSearch.asStateFlow()

    private val _selectedTournamentId = MutableStateFlow<String?>(null)
    val selectedTournamentId: StateFlow<String?> = _selectedTournamentId.asStateFlow()

    private val _selectedMatchId = MutableStateFlow<String?>(null)
    val selectedMatchId: StateFlow<String?> = _selectedMatchId.asStateFlow()

    private val _snackbar = MutableStateFlow<String?>(null)
    val snackbar: StateFlow<String?> = _snackbar.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _uploadingAdMedia = MutableStateFlow(false)
    val uploadingAdMedia: StateFlow<Boolean> = _uploadingAdMedia.asStateFlow()

    private val isAuthorizedFlow = MutableStateFlow(false)
    private val isSuperAdminFlow = MutableStateFlow(false)

    val tournaments: StateFlow<List<TournamentDoc>> = isAuthorizedFlow
        .flatMapLatest { ok -> if (ok && adminRepo != null) adminRepo.observeAllTournaments().safeList("tournaments") else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val users: StateFlow<List<UserProfileDoc>> = isAuthorizedFlow
        .flatMapLatest { ok -> if (ok && adminRepo != null) adminRepo.observeUsers().safeList("users") else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allOrganizations: StateFlow<List<OrganizationDoc>> = isAuthorizedFlow
        .flatMapLatest { ok -> if (ok && creatorOrgRepo != null) creatorOrgRepo.observeAllOrganizationsForAdmin().safeList("organizations") else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCreators: StateFlow<List<CreatorProfileDoc>> = isAuthorizedFlow
        .flatMapLatest { ok -> if (ok && creatorOrgRepo != null) creatorOrgRepo.observeAllCreatorsForAdmin().safeList("creatorProfiles") else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminProfiles: StateFlow<List<AdminProfileDoc>> = isSuperAdminFlow
        .flatMapLatest { ok -> if (ok && adminRepo != null) adminRepo.observeAdminProfiles().safeList("adminProfiles") else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val platformRoles: StateFlow<List<PlatformRoleDoc>> = isAuthorizedFlow
        .flatMapLatest { ok ->
            if (ok && platformRoleRepo != null) platformRoleRepo.observePlatformRoles().safeList("platformRoles")
            else flowOf(SystemPlatformRoles.all)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SystemPlatformRoles.all)

    val roleAssignments: StateFlow<List<PlatformRoleAssignmentDoc>> = isAuthorizedFlow
        .flatMapLatest { ok ->
            if (ok && platformRoleRepo != null) platformRoleRepo.observeRoleAssignments().safeList("platformRoleAssignments")
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val referees: StateFlow<List<RefereeDoc>> = isAuthorizedFlow
        .flatMapLatest { ok -> if (ok && adminRepo != null) adminRepo.observeReferees().safeList("referees") else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val competitions: StateFlow<List<CompetitionDoc>> = isAuthorizedFlow
        .flatMapLatest { ok -> if (ok && adminRepo != null) adminRepo.observeCompetitions().safeList("competitions") else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val platformNews: StateFlow<List<PlatformNewsDoc>> = isAuthorizedFlow
        .flatMapLatest { ok -> if (ok && adminRepo != null) adminRepo.observePlatformNews().safeList("platformNews") else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val platformMedia: StateFlow<List<PlatformMediaDoc>> = isAuthorizedFlow
        .flatMapLatest { ok -> if (ok && adminRepo != null) adminRepo.observePlatformMedia().safeList("platformMedia") else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val platformAds: StateFlow<List<PlatformAdDoc>> = isAuthorizedFlow
        .flatMapLatest { ok -> if (ok && adsRepo != null) adsRepo.observeAllAdsForAdmin().safeList("platformAds") else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contentReports: StateFlow<List<ContentReportDoc>> = isAuthorizedFlow
        .flatMapLatest { ok -> if (ok && adminRepo != null) adminRepo.observeContentReports().safeList("contentReports") else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val broadcasts: StateFlow<List<BroadcastNotificationDoc>> = isAuthorizedFlow
        .flatMapLatest { ok -> if (ok && adminRepo != null) adminRepo.observeBroadcastNotifications().safeList("broadcasts") else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val apiConfigs: StateFlow<List<ApiConfigDoc>> = isAuthorizedFlow
        .flatMapLatest { ok -> if (ok && adminRepo != null) adminRepo.observeApiConfigs().safeList("apiConfigs") else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val platformSettings: StateFlow<PlatformSettingsDoc?> = isAuthorizedFlow
        .flatMapLatest { ok ->
            if (ok && adminRepo != null) {
                adminRepo.observePlatformSettings().catch { e ->
                    val fs = e.unwrapFirestoreError()
                    if (fs == null && e is CancellationException) throw e
                    emit(null)
                }
            } else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val auditLogs: StateFlow<List<PlatformAuditLogDoc>> = isAuthorizedFlow
        .flatMapLatest { ok -> if (ok && adminRepo != null) adminRepo.observeGlobalAuditLogs().safeList("auditLogs") else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedTournament: StateFlow<TournamentDoc?> = combine(tournaments, _selectedTournamentId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedTeams: StateFlow<List<TournamentTeamDoc>> = combine(isAuthorizedFlow, selectedTournament) { ok, t -> ok to t }
        .flatMapLatest { (ok, t) ->
            if (ok && t != null && adminRepo != null) adminRepo.observeTournamentTeams(t.id).safeList("teams") else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedPlayers: StateFlow<List<TournamentPlayerDoc>> = combine(isAuthorizedFlow, selectedTournament) { ok, t -> ok to t }
        .flatMapLatest { (ok, t) ->
            if (ok && t != null && adminRepo != null) adminRepo.observeTournamentPlayers(t.id).safeList("players") else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedMatches: StateFlow<List<TournamentMatchDoc>> = combine(isAuthorizedFlow, selectedTournament) { ok, t -> ok to t }
        .flatMapLatest { (ok, t) ->
            if (ok && t != null && adminRepo != null) adminRepo.observeTournamentMatches(t.id).safeList("matches") else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedMatch: StateFlow<TournamentMatchDoc?> = combine(selectedMatches, _selectedMatchId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedMatchEvents: StateFlow<List<MatchEventDoc>> = combine(isAuthorizedFlow, selectedTournament, selectedMatch) { ok, t, m -> Triple(ok, t, m) }
        .flatMapLatest { (ok, t, m) ->
            if (ok && t != null && m != null && adminRepo != null) adminRepo.observeMatchEvents(t.id, m.id).safeList("events") else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedPenaltyAttempts: StateFlow<List<PenaltyAttemptDoc>> = combine(isAuthorizedFlow, selectedTournament, selectedMatch) { ok, t, m -> Triple(ok, t, m) }
        .flatMapLatest { (ok, t, m) ->
            if (ok && t != null && m != null && adminRepo != null) adminRepo.observePenaltyAttempts(t.id, m.id).safeList("penalties") else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedMatchLineups: StateFlow<List<com.example.data.model.MatchLineupDoc>> = combine(isAuthorizedFlow, selectedTournament, selectedMatch) { ok, t, m -> Triple(ok, t, m) }
        .flatMapLatest { (ok, t, m) ->
            if (ok && t != null && m != null && lineupRepo != null) lineupRepo.observeMatchLineups(t.id, m.id).safeList("matchLineups") else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedMatchLineupPlayers: StateFlow<List<com.example.data.model.LineupPlayerDoc>> = combine(isAuthorizedFlow, selectedTournament, selectedMatch) { ok, t, m -> Triple(ok, t, m) }
        .flatMapLatest { (ok, t, m) ->
            if (ok && t != null && m != null && lineupRepo != null) lineupRepo.observeMatchLineupPlayers(t.id, m.id).safeList("lineupPlayers") else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedMatchSubstitutions: StateFlow<List<com.example.data.model.MatchSubstitutionDoc>> = combine(isAuthorizedFlow, selectedTournament, selectedMatch) { ok, t, m -> Triple(ok, t, m) }
        .flatMapLatest { (ok, t, m) ->
            if (ok && t != null && m != null && lineupRepo != null) lineupRepo.observeMatchSubstitutions(t.id, m.id).safeList("matchSubstitutions") else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        verifyAccess()
    }

    fun verifyAccess() {
        viewModelScope.launch {
            _accessState.value = AdminAccessState.Checking
            val user = Firebase.auth.currentUser
            if (user == null || adminRepo == null) {
                isAuthorizedFlow.value = false
                isSuperAdminFlow.value = false
                _accessState.value = AdminAccessState.Denied(
                    "Sign in with your verified Google account ($PLATFORM_OWNER_EMAIL) to access the /admin Control Center."
                )
                return@launch
            }
            val isOwner = adminRepo.isOwnerEmailSession()
            if (isOwner) {
                adminRepo.ensureOwnerBootstrapProfile()
                platformRoleRepo?.ensureSystemRolesSeeded()
                isAuthorizedFlow.value = true
                isSuperAdminFlow.value = true
                _accessState.value = AdminAccessState.Authorized(
                    role = PlatformAdminRole.SUPER_ADMIN,
                    isPrimaryOwner = true,
                    email = user.email ?: PLATFORM_OWNER_EMAIL,
                    displayName = user.displayName ?: "Platform Owner",
                    assignedRoles = listOf("Super Admin"),
                    effectivePermissions = setOf("ALL")
                )
                return@launch
            }
            val profile = adminRepo.fetchOwnAdminProfile()
            val myAssignments = platformRoleRepo?.fetchMyActiveAssignments().orEmpty()
            if ((profile != null && profile.status == "ACTIVE") || myAssignments.isNotEmpty()) {
                val topRoleId = SystemPlatformRoles.highestPriorityRoleId(myAssignments.map { it.roleId })
                val role = topRoleId?.let { SystemPlatformRoles.toLegacyAdminRole(it) }
                    ?: PlatformAdminRole.fromRaw(profile?.role)
                val isSuper = role == PlatformAdminRole.SUPER_ADMIN ||
                    myAssignments.any { it.roleId == SystemPlatformRoles.SUPER_ADMIN }
                val roleNames = if (myAssignments.isNotEmpty()) {
                    myAssignments.map { it.roleName }.distinct()
                } else {
                    listOf(role.title)
                }
                val perms = buildSet {
                    profile?.permissions?.let { addAll(it) }
                    myAssignments.forEach { a ->
                        SystemPlatformRoles.all.firstOrNull { it.roleId == a.roleId }?.permissions?.let { addAll(it) }
                    }
                    if (isEmpty()) addAll(role.defaultPermissions)
                }
                if (isSuper) platformRoleRepo?.ensureSystemRolesSeeded()
                isAuthorizedFlow.value = true
                isSuperAdminFlow.value = isSuper
                _accessState.value = AdminAccessState.Authorized(
                    role = role,
                    isPrimaryOwner = false,
                    email = user.email ?: profile?.email.orEmpty(),
                    displayName = user.displayName ?: profile?.displayName.orEmpty(),
                    assignedRoles = roleNames,
                    effectivePermissions = perms
                )
            } else {
                isAuthorizedFlow.value = false
                isSuperAdminFlow.value = false
                _accessState.value = AdminAccessState.Denied(
                    "Access denied for ${user.email ?: "this account"}. Only verified Super Admin ($PLATFORM_OWNER_EMAIL) or authorized admins may enter /admin."
                )
            }
        }
    }

    fun setSection(newSection: AdminNavSection) {
        _section.value = newSection
    }

    fun setGlobalSearch(query: String) {
        _globalSearch.value = query
    }

    fun selectTournament(tournamentId: String) {
        _selectedTournamentId.value = tournamentId
        _selectedMatchId.value = null
    }

    fun selectMatch(matchId: String) {
        _selectedMatchId.value = matchId
    }

    fun clearSnackbar() {
        _snackbar.value = null
    }

    fun postMsg(msg: String) {
        _snackbar.value = msg
    }

    fun saveLineup(sub: com.example.ui.components.LineupSaveSubmission) {
        val t = selectedTournament.value ?: return postMsg("Select a tournament first.")
        val m = selectedMatch.value ?: return postMsg("Select a match first.")
        val repo = lineupRepo ?: return
        val existingLineup = selectedMatchLineups.value.firstOrNull { it.teamSide.equals(sub.teamSide, true) }
        val existingPlayers = selectedMatchLineupPlayers.value.filter { it.teamSide.equals(sub.teamSide, true) }
        viewModelScope.launch {
            _busy.value = true
            val res = repo.saveLineup(
                tournament = t, match = m, teamSide = sub.teamSide, teamId = sub.teamId,
                teamName = sub.teamName, teamShort = sub.teamShort, teamColorHex = sub.teamColorHex,
                coachName = sub.coachName, formation = sub.formation, slots = sub.slots,
                bench = sub.bench, captainPlayerId = sub.captainPlayerId, viceCaptainPlayerId = sub.viceCaptainPlayerId,
                maxSubstitutions = sub.maxSubstitutions, extraTimeExtraSub = sub.extraTimeExtraSub,
                targetStatus = sub.targetStatus, existingLineup = existingLineup, existingLineupPlayers = existingPlayers
            )
            _busy.value = false
            postMsg(if (res.isSuccess) "Lineup ${sub.targetStatus.label.lowercase()}!" else res.exceptionOrNull()?.message ?: "Failed to save lineup")
        }
    }

    fun addPlayerForLineup(
        req: com.example.ui.components.NewPlayerFromLineupRequest,
        globalPlayersList: List<com.example.data.model.GlobalPlayerDoc> = emptyList(),
        onCreated: (TournamentPlayerDoc) -> Unit
    ) {
        val t = selectedTournament.value ?: return postMsg("Select a tournament first.")
        val repo = lineupRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.addOrCreatePlayerForTeam(
                tournament = t, teamId = req.teamId, globalTeamId = req.globalTeamId,
                teamName = req.teamName, fullName = req.fullName, shirtNumber = req.shirtNumber,
                position = req.position, nationality = req.nationality, dateOfBirth = req.dateOfBirth,
                photoUrl = req.photoUrl, existingGlobalPlayers = globalPlayersList,
                existingTournamentPlayers = selectedPlayers.value
            )
            _busy.value = false
            val doc = res.getOrNull()
            if (doc != null) {
                onCreated(doc)
                postMsg("Added ${doc.fullName} to squad & lineup!")
            } else {
                postMsg(res.exceptionOrNull()?.message ?: "Could not add player")
            }
        }
    }

    fun executeSubstitution(sub: com.example.ui.components.LiveSubstitutionSubmission) {
        val t = selectedTournament.value ?: return postMsg("Select a tournament first.")
        val m = selectedMatch.value ?: return postMsg("Select a match first.")
        val repo = lineupRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.executeLiveSubstitution(
                tournament = t, match = m, lineup = sub.lineup, playerOff = sub.playerOff,
                playerOn = sub.playerOn, minute = sub.minute, extraMinute = sub.extraMinute,
                reason = sub.reason, notes = sub.notes, isException = sub.isException,
                exceptionReason = sub.exceptionReason
            )
            _busy.value = false
            postMsg(if (res.isSuccess) "Substitution ${sub.minute}' confirmed!" else res.exceptionOrNull()?.message ?: "Substitution rejected")
        }
    }

    fun changeFormationLive(
        lineup: com.example.data.model.MatchLineupDoc,
        onPitch: List<com.example.data.model.LineupPlayerDoc>,
        newFormation: String,
        minute: Int
    ) {
        val t = selectedTournament.value ?: return
        val m = selectedMatch.value ?: return
        val repo = lineupRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.changeFormationLive(t, m, lineup, onPitch, newFormation, minute)
            _busy.value = false
            postMsg(if (res.isSuccess) "Formation updated to $newFormation" else res.exceptionOrNull()?.message ?: "Formation change failed")
        }
    }

    fun changeCaptainLive(
        lineup: com.example.data.model.MatchLineupDoc,
        allPlayers: List<com.example.data.model.LineupPlayerDoc>,
        newCaptain: com.example.data.model.LineupPlayerDoc,
        minute: Int
    ) {
        val t = selectedTournament.value ?: return
        val m = selectedMatch.value ?: return
        val repo = lineupRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.changeCaptainLive(t, m, lineup, allPlayers, newCaptain, minute)
            _busy.value = false
            postMsg(if (res.isSuccess) "Captain changed to #${newCaptain.shirtNumber} ${newCaptain.fullName}" else res.exceptionOrNull()?.message ?: "Captain change failed")
        }
    }

    // --- Actions ---
    fun runMatchControl(action: MatchControlAction, reason: String = "") {
        val t = selectedTournament.value ?: return postMsg("Select a tournament first.")
        val m = selectedMatch.value ?: return postMsg("Select a match first.")
        val repo = adminRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.executeMatchControl(t, m, action, reason)
            _busy.value = false
            postMsg(if (res.isSuccess) "${action.label} applied" else res.exceptionOrNull()?.message ?: "Transition rejected")
        }
    }

    fun setMatchStoppage(minutes: Int) {
        val t = selectedTournament.value ?: return postMsg("Select a tournament first.")
        val m = selectedMatch.value ?: return postMsg("Select a match first.")
        val repo = adminRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.setMatchStoppageMinutes(t, m, minutes)
            _busy.value = false
            postMsg(if (res.isSuccess) "Stoppage time set to +$minutes'" else res.exceptionOrNull()?.message ?: "Failed to set stoppage time")
        }
    }

    fun correctKickoffOffset(offsetMinutesDelta: Int, reason: String) {
        val t = selectedTournament.value ?: return postMsg("Select a tournament first.")
        val m = selectedMatch.value ?: return postMsg("Select a match first.")
        val repo = adminRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.correctKickoffTimestamp(t, m, offsetMinutesDelta, reason)
            _busy.value = false
            postMsg(if (res.isSuccess) "Kickoff timestamp corrected" else res.exceptionOrNull()?.message ?: "Correction failed")
        }
    }

    fun updateEventTime(event: MatchEventDoc, newMinute: Int, newExtraMinute: Int, reason: String) {
        val t = selectedTournament.value ?: return postMsg("Select a tournament first.")
        val m = selectedMatch.value ?: return postMsg("Select a match first.")
        val repo = adminRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.updateMatchEventTime(t.id, m.id, event, newMinute, newExtraMinute, reason)
            _busy.value = false
            postMsg(if (res.isSuccess) "Event timestamp updated" else res.exceptionOrNull()?.message ?: "Update failed")
        }
    }

    fun updateMatchOfficials(venue: String, ref: String, ar1: String, ar2: String, fourth: String, comm: String, minute: Int, notes: String) {
        val t = selectedTournament.value ?: return
        val m = selectedMatch.value ?: return
        val repo = adminRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.updateMatchOfficialsAndMeta(t.id, m.id, venue, ref, ar1, ar2, fourth, comm, minute, notes)
            _busy.value = false
            postMsg(if (res.isSuccess) "Match officials & timing updated" else res.exceptionOrNull()?.message ?: "Update failed")
        }
    }

    fun recordEvent(
        teamSide: String,
        teamId: String,
        teamName: String,
        playerId: String,
        playerName: String,
        assistId: String,
        assistName: String,
        type: LiveEventType,
        minute: Int,
        extraMinute: Int,
        description: String
    ) {
        val t = selectedTournament.value ?: return postMsg("Select a tournament first.")
        val m = selectedMatch.value ?: return postMsg("Select a match first.")
        val repo = adminRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.recordMatchEvent(t, m, teamSide, teamId, teamName, playerId, playerName, assistId, assistName, type, minute, extraMinute, description)
            _busy.value = false
            postMsg(if (res.isSuccess) "${type.label} recorded & synced!" else res.exceptionOrNull()?.message ?: "Failed to record event")
        }
    }

    fun reverseEvent(event: MatchEventDoc, reason: String) {
        val t = selectedTournament.value ?: return postMsg("Select a tournament first.")
        val m = selectedMatch.value ?: return postMsg("Select a match first.")
        val repo = adminRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.reverseMatchEvent(t, m, event, reason)
            _busy.value = false
            postMsg(if (res.isSuccess) "Event reversed & stats adjusted!" else res.exceptionOrNull()?.message ?: "Reverse failed")
        }
    }

    fun recordQuickGoal(
        idempotencyKey: String,
        teamSide: String,
        teamId: String,
        teamName: String,
        scorerId: String,
        scorerName: String,
        assistId: String,
        assistName: String,
        goalType: LiveEventType,
        matchMinute: Int,
        extraMinute: Int,
        period: String,
        description: String,
        mediaUrl: String,
        mediaType: String
    ) {
        val t = selectedTournament.value ?: return postMsg("Select a tournament first.")
        val m = selectedMatch.value ?: return postMsg("Select a match first.")
        val repo = adminRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.recordQuickGoal(
                tournament = t, match = m, idempotencyKey = idempotencyKey,
                teamSide = teamSide, teamId = teamId, teamName = teamName,
                scorerPlayerId = scorerId, scorerPlayerName = scorerName,
                assistPlayerId = assistId, assistPlayerName = assistName,
                goalType = goalType, matchMinute = matchMinute, extraMinute = extraMinute,
                period = period, description = description, mediaUrl = mediaUrl, mediaType = mediaType
            )
            _busy.value = false
            postMsg(if (res.isSuccess) "GOAL confirmed & synced!" else res.exceptionOrNull()?.message ?: "Goal save failed")
        }
    }

    fun correctGoalEvent(
        oldEvent: MatchEventDoc,
        newScorerId: String,
        newScorerName: String,
        newAssistId: String,
        newAssistName: String,
        newGoalType: LiveEventType,
        newMinute: Int,
        newExtraMinute: Int,
        newDescription: String,
        reason: String
    ) {
        val t = selectedTournament.value ?: return postMsg("Select a tournament first.")
        val m = selectedMatch.value ?: return postMsg("Select a match first.")
        val repo = adminRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.correctGoalEvent(
                tournament = t, match = m, oldEvent = oldEvent,
                newScorerId = newScorerId, newScorerName = newScorerName,
                newAssistId = newAssistId, newAssistName = newAssistName,
                newGoalType = newGoalType, newMinute = newMinute, newExtraMinute = newExtraMinute,
                newDescription = newDescription, reason = reason
            )
            _busy.value = false
            postMsg(if (res.isSuccess) "Goal corrected & stats updated!" else res.exceptionOrNull()?.message ?: "Correction failed")
        }
    }

    fun recordPenalty(mode: String, teamSide: String, shooterId: String, shooterName: String, goalkeeper: String, minute: Int, outcome: String, notes: String) {
        val t = selectedTournament.value ?: return
        val m = selectedMatch.value ?: return
        val repo = adminRepo ?: return
        val teamId = if (teamSide == "HOME") m.homeTeamId else m.awayTeamId
        val teamName = if (teamSide == "HOME") m.homeTeamName else m.awayTeamName
        viewModelScope.launch {
            _busy.value = true
            val res = repo.recordPenaltyAttempt(t, m, selectedPenaltyAttempts.value, mode, teamSide, teamId, teamName, shooterId, shooterName, goalkeeper, minute, outcome, notes)
            _busy.value = false
            postMsg(if (res.isSuccess) "Penalty recorded ($mode: $outcome)" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun createQuickTournament(name: String, shortCode: String, format: String, country: String) {
        val repo = sgRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.createTournament(
                name = name, shortCode = shortCode, description = "Created via Super Admin Control Center",
                country = country, location = "", season = "2026/27", startDate = "", endDate = "", registrationDeadline = "",
                format = format, status = "PUBLISHED", visibility = "PUBLIC", registrationMode = "MANUAL",
                maxTeams = 16, groupCount = 4, winPoints = 3, drawPoints = 1, lossPoints = 0,
                matchDurationMinutes = 90, doubleRoundRobin = true, rulesText = "", sponsorName = "SG Football"
            )
            _busy.value = false
            res.onSuccess { newId ->
                _selectedTournamentId.value = newId
                adminRepo?.writeGlobalAudit("TOURNAMENT_CREATED", "TOURNAMENT", newId, "", name, "Super Admin creation")
                postMsg("Tournament created!")
            }.onFailure { postMsg(it.message ?: "Failed to create tournament") }
        }
    }

    fun updateTournamentStatus(t: TournamentDoc, status: String) {
        val repo = adminRepo ?: return
        viewModelScope.launch {
            val res = repo.updateTournamentStatus(t, status, "Super Admin status transition")
            postMsg(if (res.isSuccess) "Status updated to $status" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun updateTournamentLivePreview(
        t: TournamentDoc,
        livePreviewEnabled: Boolean,
        liveStreamUrl: String,
        livePreviewMessage: String,
        shareSlug: String
    ) {
        val repo = adminRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.updateTournamentLivePreview(t, livePreviewEnabled, liveStreamUrl, livePreviewMessage, shareSlug)
            _busy.value = false
            postMsg(if (res.isSuccess) {
                if (livePreviewEnabled) "Live preview URL updated & LIVE!" else "Public live preview paused"
            } else {
                res.exceptionOrNull()?.message ?: "Failed to save live preview settings"
            })
        }
    }

    fun deleteTournament(t: TournamentDoc) {
        val repo = adminRepo ?: return
        viewModelScope.launch {
            val res = repo.deleteTournamentAdmin(t, "Deleted via Control Center")
            postMsg(if (res.isSuccess) "Tournament deleted" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun addTeam(name: String, shortName: String, country: String, groupName: String, coach: String, stadium: String, colorHex: String) {
        val t = selectedTournament.value ?: return postMsg("Select a tournament first.")
        val repo = sgRepo ?: return
        viewModelScope.launch {
            val res = repo.addTeam(t, name, shortName, country, groupName, coach, stadium, colorHex, selectedTeams.value.size + 1)
            postMsg(if (res.isSuccess) "Team added!" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun addPlayer(team: TournamentTeamDoc, name: String, nat: String, pos: String, num: Int, age: Int) {
        val t = selectedTournament.value ?: return
        val repo = sgRepo ?: return
        viewModelScope.launch {
            val res = repo.addPlayer(t, team, name, nat, pos, num, age, "Registered via Super Admin")
            postMsg(if (res.isSuccess) "Player registered!" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun generateFixtures() {
        val t = selectedTournament.value ?: return
        val repo = sgRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.generateAndSaveFixtures(t, selectedTeams.value, selectedMatches.value)
            _busy.value = false
            res.onSuccess { c -> postMsg(if (c > 0) "Generated $c fixtures!" else "No new fixtures needed.") }
                .onFailure { postMsg(it.message ?: "Failed") }
        }
    }

    fun generateNextSwissRound() {
        val t = selectedTournament.value ?: return
        val repo = sgRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.generateNextSwissRound(t, selectedTeams.value, selectedMatches.value)
            _busy.value = false
            res.onSuccess { c -> postMsg("Generated $c Swiss round pairings!") }
                .onFailure { postMsg(it.message ?: "Swiss pairing failed") }
        }
    }

    fun scheduleMatch(home: TournamentTeamDoc, away: TournamentTeamDoc, roundName: String, matchday: Int, date: String, time: String, venue: String, ref: String) {
        val t = selectedTournament.value ?: return
        val repo = sgRepo ?: return
        viewModelScope.launch {
            val res = repo.createManualMatch(t, home, away, roundName, matchday, date, time, venue, ref)
            postMsg(if (res.isSuccess) "Match scheduled!" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun updateMatchDetails(
        match: TournamentMatchDoc,
        update: SgFootballRepository.MatchDetailsUpdate,
        onSuccess: () -> Unit = {}
    ) {
        val t = selectedTournament.value ?: return
        val repo = sgRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.updateMatchDetails(t, match, update)
            _busy.value = false
            res.onSuccess {
                postMsg("Match details updated!")
                onSuccess()
            }.onFailure {
                postMsg(it.message ?: "Failed to update match details")
            }
        }
    }

    fun deleteMatch(
        match: TournamentMatchDoc,
        onSuccess: () -> Unit = {}
    ) {
        val t = selectedTournament.value ?: return
        val repo = sgRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.deleteMatch(t, match)
            _busy.value = false
            res.onSuccess {
                postMsg("Match deleted")
                onSuccess()
            }.onFailure {
                postMsg(it.message ?: "Failed to delete match")
            }
        }
    }

    fun correctPlayerStats(p: TournamentPlayerDoc, goals: Int, assists: Int, apps: Int, yc: Int, rc: Int, cs: Int, saves: Int, rating: Double) {
        val t = selectedTournament.value ?: return
        val repo = sgRepo ?: return
        viewModelScope.launch {
            val res = repo.updatePlayerStats(t, p.id, p.fullName, goals, assists, apps, yc, rc, cs, saves, rating)
            postMsg(if (res.isSuccess) "Player stats verified & saved" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun saveReferee(name: String, nat: String, license: String, status: String) {
        val repo = adminRepo ?: return
        viewModelScope.launch {
            val res = repo.saveReferee(null, name, nat, license, status, "", "")
            postMsg(if (res.isSuccess) "Referee saved!" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun saveCompetition(name: String, shortName: String, country: String, season: String, formatLabel: String, featured: Boolean) {
        val repo = adminRepo ?: return
        viewModelScope.launch {
            val res = repo.saveCompetition(name, shortName, country, season, formatLabel, "ACTIVE", "#00A8FF", featured)
            postMsg(if (res.isSuccess) "Competition added!" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun setUserStatus(u: UserProfileDoc, status: String) {
        val repo = adminRepo ?: return
        viewModelScope.launch {
            val res = repo.setUserAccountStatus(u, status, "Admin moderation action")
            postMsg(if (res.isSuccess) "User marked $status" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun setOrganizationStatus(org: OrganizationDoc, status: String, verificationStatus: String?) {
        val repo = creatorOrgRepo ?: return
        viewModelScope.launch {
            val res = repo.adminSetOrganizationStatus(org.id, status, verificationStatus)
            if (res.isSuccess) {
                adminRepo?.writeGlobalAudit("ORG_GOVERNANCE_UPDATED", "ORGANIZATION", org.id, "${org.status}/${org.verificationStatus}", "$status/${verificationStatus ?: org.verificationStatus}", "Super Admin action")
                postMsg("Updated ${org.name}")
            } else {
                postMsg(res.exceptionOrNull()?.message ?: "Organization update failed")
            }
        }
    }

    fun saveAdminRole(uid: String, email: String, name: String, role: PlatformAdminRole, status: String, notes: String) {
        val repo = adminRepo ?: return
        viewModelScope.launch {
            val res = repo.upsertAdminProfile(uid, email, name, role, status, listOfNotNull(_selectedTournamentId.value), notes)
            postMsg(if (res.isSuccess) "Admin role saved: ${role.title}" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun assignPlatformRoles(targetUser: UserProfileDoc, selectedRoles: List<PlatformRoleDoc>, reason: String) {
        val repo = platformRoleRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.assignRolesToUser(
                targetUser = targetUser,
                selectedRoles = selectedRoles,
                allAssignments = roleAssignments.value,
                allRoles = platformRoles.value,
                actorIsSuperAdmin = isSuperAdminFlow.value,
                reason = reason
            )
            _busy.value = false
            res.onSuccess { count ->
                postMsg("Assigned $count role(s) to ${targetUser.fullName.ifBlank { targetUser.displayName }}!")
            }.onFailure {
                postMsg(it.message ?: "Role assignment failed")
            }
        }
    }

    fun replaceUserPlatformRoles(targetUser: UserProfileDoc, desiredRoles: List<PlatformRoleDoc>, reason: String) {
        val repo = platformRoleRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.replaceUserRoles(
                targetUser = targetUser,
                desiredRoles = desiredRoles,
                allAssignments = roleAssignments.value,
                allRoles = platformRoles.value,
                actorIsSuperAdmin = isSuperAdminFlow.value,
                reason = reason
            )
            _busy.value = false
            postMsg(if (res.isSuccess) "Updated platform roles for ${targetUser.fullName.ifBlank { targetUser.displayName }}" else res.exceptionOrNull()?.message ?: "Update failed")
        }
    }

    fun removePlatformRole(targetUser: UserProfileDoc, assignment: PlatformRoleAssignmentDoc, reason: String) {
        val repo = platformRoleRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.removeRoleFromUser(
                targetUser = targetUser,
                assignment = assignment,
                allAssignments = roleAssignments.value,
                allRoles = platformRoles.value,
                actorIsSuperAdmin = isSuperAdminFlow.value,
                reason = reason
            )
            _busy.value = false
            postMsg(if (res.isSuccess) "Removed ${assignment.roleName} role" else res.exceptionOrNull()?.message ?: "Removal blocked")
        }
    }

    fun setUserStatusWithReason(targetUser: UserProfileDoc, status: String, reason: String) {
        val repo = platformRoleRepo
        if (repo != null) {
            viewModelScope.launch {
                _busy.value = true
                val res = repo.suspendOrReactivateUser(targetUser, status, reason)
                _busy.value = false
                postMsg(if (res.isSuccess) "Account marked $status" else res.exceptionOrNull()?.message ?: "Update failed")
            }
        } else {
            setUserStatus(targetUser, status)
        }
    }

    fun createCustomPlatformRole(name: String, description: String, permissions: List<String>, colorHex: String, readOnly: Boolean) {
        val repo = platformRoleRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.createCustomRole(name, description, permissions, colorHex, readOnly)
            _busy.value = false
            postMsg(if (res.isSuccess) "Custom role '$name' created!" else res.exceptionOrNull()?.message ?: "Failed to create role")
        }
    }

    fun updatePlatformRole(existing: PlatformRoleDoc, name: String, description: String, permissions: List<String>, colorHex: String, readOnly: Boolean) {
        val repo = platformRoleRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.updateRole(existing, name, description, permissions, colorHex, readOnly)
            _busy.value = false
            postMsg(if (res.isSuccess) "Updated role '${name.ifBlank { existing.roleName }}'" else res.exceptionOrNull()?.message ?: "Update failed")
        }
    }

    fun deleteCustomPlatformRole(role: PlatformRoleDoc) {
        val repo = platformRoleRepo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repo.deleteCustomRole(role, roleAssignments.value)
            _busy.value = false
            postMsg(if (res.isSuccess) "Deleted role '${role.roleName}'" else res.exceptionOrNull()?.message ?: "Delete blocked")
        }
    }

    fun saveMedia(title: String, desc: String, type: String, cat: String, url: String, featured: Boolean) {
        val repo = adminRepo ?: return
        viewModelScope.launch {
            val res = repo.savePlatformMedia(title, desc, type, cat, url, _selectedTournamentId.value ?: "", featured)
            postMsg(if (res.isSuccess) "Media item added!" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun moderateMedia(m: PlatformMediaDoc, status: String, featured: Boolean) {
        val repo = adminRepo ?: return
        viewModelScope.launch {
            val res = repo.moderateMedia(m, status, featured)
            postMsg(if (res.isSuccess) "Media $status" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun publishNews(title: String, summary: String, content: String, cat: String, status: String, featured: Boolean) {
        val repo = adminRepo ?: return
        viewModelScope.launch {
            val res = repo.savePlatformNews(title, summary, content, cat, status, featured)
            postMsg(if (res.isSuccess) "Article saved as $status!" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun uploadAdMedia(localUri: Uri, isVideo: Boolean, onUrl: (String) -> Unit) {
        val repo = adsRepo ?: return postMsg("Ads storage unavailable.")
        viewModelScope.launch {
            _uploadingAdMedia.value = true
            val res = repo.uploadAdMedia(localUri, isVideo)
            _uploadingAdMedia.value = false
            res.onSuccess { url ->
                onUrl(url)
                postMsg(if (isVideo) "Video uploaded!" else "Image uploaded!")
            }.onFailure {
                postMsg(it.message ?: "Upload failed")
            }
        }
    }

    fun savePlatformAd(
        existing: PlatformAdDoc?,
        title: String,
        headline: String,
        description: String,
        advertiserName: String,
        adType: SgAdType,
        bannerSize: SgBannerSize,
        customWidthDp: Int,
        customHeightDp: Int,
        mediaType: SgAdMediaType,
        mediaUrl: String,
        thumbnailUrl: String,
        ctaText: String,
        targetUrl: String,
        placement: SgAdPlacement,
        status: SgAdStatus,
        priority: Int
    ) {
        val repo = adsRepo ?: return postMsg("Ads repository unavailable.")
        viewModelScope.launch {
            _busy.value = true
            val res = repo.saveAd(
                existing, title, headline, description, advertiserName,
                adType, bannerSize, customWidthDp, customHeightDp,
                mediaType, mediaUrl, thumbnailUrl, ctaText, targetUrl,
                placement, status, priority
            )
            _busy.value = false
            postMsg(
                if (res.isSuccess) if (existing == null) "Ad created & published!" else "Ad updated!"
                else res.exceptionOrNull()?.message ?: "Failed to save ad"
            )
        }
    }

    fun setPlatformAdStatus(ad: PlatformAdDoc, status: SgAdStatus) {
        val repo = adsRepo ?: return
        viewModelScope.launch {
            val res = repo.setAdStatus(ad, status)
            postMsg(if (res.isSuccess) "Ad marked ${status.label}" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun deletePlatformAd(ad: PlatformAdDoc) {
        val repo = adsRepo ?: return
        viewModelScope.launch {
            val res = repo.deleteAd(ad)
            postMsg(if (res.isSuccess) "Ad deleted" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun sendBroadcast(title: String, body: String, category: String, audience: String, targetId: String) {
        val repo = adminRepo ?: return
        viewModelScope.launch {
            val res = repo.sendBroadcastNotification(title, body, category, audience, targetId)
            postMsg(if (res.isSuccess) "Notification broadcast logged!" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun resolveReport(r: ContentReportDoc, status: String, note: String) {
        val repo = adminRepo ?: return
        viewModelScope.launch {
            val res = repo.resolveReport(r, status, note)
            postMsg(if (res.isSuccess) "Report marked $status" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun saveApiConfig(provider: String, status: String, syncEnabled: Boolean, quota: Int) {
        val repo = adminRepo ?: return
        viewModelScope.launch {
            val res = repo.saveApiConfig(provider, status, syncEnabled, "Checked manually", quota, 0, "")
            postMsg(if (res.isSuccess) "API configuration metadata saved" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun savePlatformSettings(name: String, tagline: String, maint: Boolean, allowReg: Boolean, allowTourn: Boolean, timeoutMin: Int, require2fa: Boolean) {
        val repo = adminRepo ?: return
        viewModelScope.launch {
            val res = repo.savePlatformSettings(name, tagline, maint, allowReg, allowTourn, timeoutMin, require2fa)
            postMsg(if (res.isSuccess) "Platform settings saved!" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    private fun <T> Flow<List<T>>.safeList(label: String): Flow<List<T>> = this.catch { e ->
        val fs = e.unwrapFirestoreError()
        if (fs == null && e is CancellationException) throw e
        Log.w("SuperAdminVM", "Error observing $label", fs ?: e)
        emit(emptyList())
    }

    private fun Throwable.unwrapFirestoreError(): FirebaseFirestoreException? =
        generateSequence(this) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
}
