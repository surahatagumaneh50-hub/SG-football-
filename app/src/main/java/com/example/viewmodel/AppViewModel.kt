package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalAppPreferences
import com.example.data.local.PreferencesManager
import com.example.data.model.AuditLogDoc
import com.example.data.model.BroadcastNotificationDoc
import com.example.data.model.CompetitionInfo
import com.example.data.model.FeaturedBannerItem
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.LiveBroadcastChannel
import com.example.data.model.MatchDetailItem
import com.example.data.model.MatchStatus
import com.example.data.model.NewsArticle
import com.example.data.model.PlayerLeaderboardEntry
import com.example.data.model.PlayerPosition
import com.example.data.model.TeamInfo
import com.example.data.model.TournamentDoc
import com.example.data.model.TournamentMatchDoc
import com.example.data.model.TournamentMediaDoc
import com.example.data.model.TournamentNewsDoc
import com.example.data.model.TournamentPlayerDoc
import com.example.data.model.TournamentTeamDoc
import com.example.data.model.UiState
import com.example.data.model.UserNotificationDoc
import com.example.data.model.UserProfileDoc
import com.example.data.remote.ConnectedRegistryRepository
import com.example.data.remote.FootballDataProvider
import com.example.data.remote.OriginalOnlyFootballDataAdapter
import com.example.data.remote.SgFootballRepository
import com.example.notifications.SgNotificationManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Shared ViewModel for SG Football.
 * When signed in with Google, scoped Firestore streams attach cleanly and unwrap errors safely.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SgFootballViewModel(
    private val repository: SgFootballRepository?,
    private val preferencesManager: PreferencesManager,
    val currentUserId: String?,
    private val userDisplayName: String = "",
    private val userPhotoUrl: String = "",
    private val authProvider: String = "GOOGLE",
    private val emailVerified: Boolean = false,
    val dataProvider: FootballDataProvider = OriginalOnlyFootballDataAdapter(),
    private val connectedRepository: ConnectedRegistryRepository? = null,
    private val adminRepository: com.example.data.remote.AdminRepository? = null,
    private val lineupRepository: com.example.data.remote.LineupRepository? = null
) : ViewModel() {

    val isAuthenticated: Boolean = !currentUserId.isNullOrBlank() && repository != null

    val localPrefs: StateFlow<LocalAppPreferences> = preferencesManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), LocalAppPreferences())

    private val _selectedTournamentId = MutableStateFlow<String?>(null)
    val selectedTournamentId: StateFlow<String?> = _selectedTournamentId.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _actionBusy = MutableStateFlow(false)
    val actionBusy: StateFlow<Boolean> = _actionBusy.asStateFlow()

    val userProfile: StateFlow<UserProfileDoc?> = if (isAuthenticated) {
        repository!!.observeUserProfile(currentUserId!!)
            .catch { error ->
                val fs = error.unwrapFirestoreError()
                if (fs == null && error is CancellationException) throw error
                Log.w(TAG, "Profile stream error", fs ?: error)
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)
    } else {
        MutableStateFlow(null)
    }

    val notifications: StateFlow<List<UserNotificationDoc>> = if (isAuthenticated) {
        repository!!.observeNotifications(currentUserId!!)
            .catch { error ->
                val fs = error.unwrapFirestoreError()
                if (fs == null && error is CancellationException) throw error
                Log.w(TAG, "Notifications stream error", fs ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    val broadcastNotifications: StateFlow<List<BroadcastNotificationDoc>> = if (isAuthenticated) {
        repository!!.observeBroadcastNotifications()
            .catch { error ->
                val fs = error.unwrapFirestoreError()
                if (fs == null && error is CancellationException) throw error
                Log.w(TAG, "Broadcast notifications stream error", fs ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    val myTournamentsState: StateFlow<UiState<List<TournamentDoc>>> = if (isAuthenticated) {
        repository!!.observeMyTournaments(currentUserId!!)
            .map<List<TournamentDoc>, UiState<List<TournamentDoc>>> { UiState.Success(it) }
            .catch { error ->
                val fs = error.unwrapFirestoreError()
                if (fs == null && error is CancellationException) throw error
                val root = fs ?: error
                Log.w(TAG, "My tournaments error", root)
                emit(UiState.Error(root.message ?: "Failed to load your tournaments"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
    } else {
        MutableStateFlow(UiState.Success(emptyList()))
    }

    val publicTournamentsState: StateFlow<UiState<List<TournamentDoc>>> = if (isAuthenticated) {
        repository!!.observePublicTournaments()
            .map<List<TournamentDoc>, UiState<List<TournamentDoc>>> { UiState.Success(it) }
            .catch { error ->
                val fs = error.unwrapFirestoreError()
                if (fs == null && error is CancellationException) throw error
                val root = fs ?: error
                Log.w(TAG, "Public tournaments error", root)
                emit(UiState.Error(root.message ?: "Failed to load public tournaments"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
    } else {
        MutableStateFlow(UiState.Success(emptyList()))
    }

    val activeTournament: StateFlow<TournamentDoc?> = _selectedTournamentId
        .flatMapLatest { tId ->
            if (isAuthenticated && !tId.isNullOrBlank()) {
                repository!!.observeTournament(tId)
                    .catch { error ->
                        val fs = error.unwrapFirestoreError()
                        if (fs == null && error is CancellationException) throw error
                        Log.w(TAG, "Active tournament stream error", fs ?: error)
                        emit(null)
                    }
            } else {
                flowOf(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val activeTeams: StateFlow<List<TournamentTeamDoc>> = activeTournament
        .flatMapLatest { t ->
            if (isAuthenticated && t != null && t.id.isNotBlank()) {
                repository!!.observeTeams(t).safeListCatch("teams")
            } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val activePlayers: StateFlow<List<TournamentPlayerDoc>> = activeTournament
        .flatMapLatest { t ->
            if (isAuthenticated && t != null && t.id.isNotBlank()) {
                repository!!.observePlayers(t).safeListCatch("players")
            } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val activeMatches: StateFlow<List<TournamentMatchDoc>> = activeTournament
        .flatMapLatest { t ->
            if (isAuthenticated && t != null && t.id.isNotBlank()) {
                repository!!.observeMatches(t).safeListCatch("matches")
            } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val activeNews: StateFlow<List<TournamentNewsDoc>> = activeTournament
        .flatMapLatest { t ->
            if (isAuthenticated && t != null && t.id.isNotBlank()) {
                repository!!.observeTournamentNews(t).safeListCatch("news")
            } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val activeMedia: StateFlow<List<TournamentMediaDoc>> = activeTournament
        .flatMapLatest { t ->
            if (isAuthenticated && t != null && t.id.isNotBlank()) {
                repository!!.observeTournamentMedia(t).safeListCatch("media")
            } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val activeAuditLogs: StateFlow<List<AuditLogDoc>> = activeTournament
        .flatMapLatest { t ->
            if (isAuthenticated && t != null && t.id.isNotBlank()) {
                repository!!.observeAuditLogs(t).safeListCatch("auditLogs")
            } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val globalTeams: StateFlow<List<GlobalTeamDoc>> = if (isAuthenticated && connectedRepository != null) {
        connectedRepository.observeGlobalTeams().safeListCatch("globalTeams")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    val globalPlayers: StateFlow<List<GlobalPlayerDoc>> = if (isAuthenticated && connectedRepository != null) {
        connectedRepository.observeGlobalPlayers().safeListCatch("globalPlayers")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    val originalCompetitions: StateFlow<List<CompetitionInfo>> = if (isAuthenticated) {
        repository!!.observePublishedCompetitions().safeListCatch("competitions")
            .map { list ->
                list.map { c ->
                    CompetitionInfo(
                        id = c.id,
                        name = c.name,
                        shortName = c.shortName,
                        country = c.country.ifBlank { "International" },
                        season = c.season,
                        primaryColorHex = c.primaryColorHex.ifBlank { "#00A8FF" },
                        accentColorHex = "#38BDF8",
                        formatLabel = c.formatLabel
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
    } else MutableStateFlow(emptyList())

    val originalNews: StateFlow<List<NewsArticle>> = if (isAuthenticated) {
        repository!!.observePublishedNews().safeListCatch("platformNews")
            .map { list ->
                list.map { n ->
                    NewsArticle(
                        id = n.id,
                        title = n.title,
                        summary = n.summary,
                        content = n.content,
                        category = n.category,
                        author = n.authorName,
                        dateLabel = n.createdAt?.toDate()?.toString()?.take(10) ?: "Published",
                        accentHex = if (n.featuredFlag) "#00A8FF" else "#38BDF8",
                        isDemo = false
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
    } else MutableStateFlow(emptyList())

    val originalLiveChannels: StateFlow<List<LiveBroadcastChannel>> = if (isAuthenticated) {
        repository!!.observeApprovedMedia().safeListCatch("platformMedia")
            .map { list ->
                list.filter { it.mediaType == "VIDEO" && it.mediaUrl.startsWith("https://") }
                    .map { m ->
                        LiveBroadcastChannel(
                            id = m.id,
                            title = m.title,
                            broadcaster = m.uploaderName.ifBlank { "SG Football" },
                            competitionName = m.category,
                            matchup = m.description.ifBlank { m.title },
                            scheduleLabel = m.category,
                            liveFlag = m.featuredFlag,
                            officialUrl = m.mediaUrl,
                            accentHex = "#00A8FF",
                            isDemo = false
                        )
                    }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
    } else MutableStateFlow(emptyList())

    val originalMatches: StateFlow<List<MatchDetailItem>> = combine(myTournamentsState, publicTournamentsState) { mine, pub ->
        val mineList = (mine as? UiState.Success)?.data ?: emptyList()
        val pubList = (pub as? UiState.Success)?.data ?: emptyList()
        (mineList + pubList).distinctBy { it.id }.take(5)
    }.flatMapLatest { visible ->
        if (!isAuthenticated || visible.isEmpty()) {
            flowOf(emptyList())
        } else {
            combine(
                visible.map { t ->
                    repository!!.observeMatches(t).safeListCatch("matches_${t.id}").map { ms ->
                        ms.map { m ->
                            MatchDetailItem(
                                id = "${t.id}:${m.id}",
                                competitionId = t.id,
                                competitionName = t.name,
                                country = t.country.ifBlank { "International" },
                                homeTeam = TeamInfo(m.homeTeamId, m.homeTeamName, m.homeShort.ifBlank { m.homeTeamName.take(3).uppercase() }, t.country, m.homeColorHex, "#FFFFFF"),
                                awayTeam = TeamInfo(m.awayTeamId, m.awayTeamName, m.awayShort.ifBlank { m.awayTeamName.take(3).uppercase() }, t.country, m.awayColorHex, "#FFFFFF"),
                                homeScore = m.homeScore.toInt(),
                                awayScore = m.awayScore.toInt(),
                                halfTimeScore = m.halfTimeScore,
                                status = MatchStatus.fromRaw(m.status),
                                minute = m.minute.toInt(),
                                matchPhase = m.matchPhase.ifBlank { m.currentPeriod },
                                stoppageTime = m.stoppageTime.toInt(),
                                stoppageTimeSeconds = m.stoppageTimeSeconds,
                                pausedFlag = m.pausedFlag,
                                officialConfirmed = m.officialConfirmed,
                                kickoffAtMillis = m.kickoffAt?.toDate()?.time,
                                periodStartedAtMillis = m.periodStartedAt?.toDate()?.time,
                                pausedAtMillis = m.pausedAt?.toDate()?.time,
                                accumulatedElapsedSeconds = m.accumulatedElapsedSeconds,
                                regulationDurationMinutes = (m.regulationDurationMinutes.takeIf { it in 20L..180L } ?: t.matchDurationMinutes.takeIf { it in 20L..180L } ?: 90L).toInt(),
                                lastClockUpdateAtMillis = m.lastClockUpdateAt?.toDate()?.time,
                                dateLabel = m.kickoffDate.ifBlank { m.roundName },
                                timeLabel = m.kickoffTime,
                                stadium = m.venue.ifBlank { t.location.ifBlank { "TBD" } },
                                referee = m.referee.ifBlank { "TBD" },
                                isDemo = false
                            )
                        }
                    }
                }
            ) { lists -> lists.flatMap { it } }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val originalPlayerLeaderboard: StateFlow<List<PlayerLeaderboardEntry>> = globalPlayers
        .map { list ->
            list.map { p ->
                PlayerLeaderboardEntry(
                    id = p.id,
                    name = p.fullName,
                    teamName = p.teamName.ifBlank { "Free Agent" },
                    teamColorHex = "#00A8FF",
                    nationality = p.nationality,
                    position = PlayerPosition.fromRaw(p.position),
                    appearances = p.careerAppearances.toInt(),
                    goals = p.careerGoals.toInt(),
                    assists = p.careerAssists.toInt(),
                    yellowCards = p.careerYellowCards.toInt(),
                    redCards = p.careerRedCards.toInt(),
                    cleanSheets = 0,
                    saves = 0,
                    savePct = 0,
                    rating = 0.0,
                    age = p.age.toInt(),
                    motm = 0
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val originalTeams: StateFlow<List<TeamInfo>> = globalTeams
        .map { list ->
            list.map { gt ->
                TeamInfo(
                    id = gt.id,
                    name = gt.name,
                    shortName = gt.shortName.ifBlank { gt.name.take(3).uppercase() },
                    country = gt.country,
                    primaryColorHex = gt.primaryColorHex.ifBlank { "#00A8FF" },
                    secondaryColorHex = gt.secondaryColorHex.ifBlank { "#FFFFFF" },
                    coachName = gt.managerName,
                    stadium = gt.stadium
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val originalBanners: StateFlow<List<FeaturedBannerItem>> = combine(
        publicTournamentsState,
        originalNews
    ) { pubState, newsList ->
        val pubList = (pubState as? UiState.Success)?.data ?: emptyList()
        val banners = mutableListOf<FeaturedBannerItem>()
        pubList.take(2).forEach { t ->
            banners += FeaturedBannerItem(
                id = "tourn_${t.id}",
                eyebrow = t.format.replace('_', ' '),
                headline = t.name,
                subheadline = "${t.season} · ${t.country.ifBlank { "International" }} · ${t.maxTeams} Teams",
                ctaLabel = "Open",
                targetRoute = "tournaments",
                accentHex = "#00A8FF",
                secondaryHex = "#075BCE"
            )
        }
        newsList.take(1).forEach { n ->
            banners += FeaturedBannerItem(
                id = "news_${n.id}",
                eyebrow = n.category.uppercase(),
                headline = n.title.take(32),
                subheadline = n.summary,
                ctaLabel = "Read",
                targetRoute = "news",
                accentHex = "#38BDF8",
                secondaryHex = "#075BCE"
            )
        }
        banners
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val unreadNotificationCount: StateFlow<Int> = notifications.map { list ->
        list.count { !it.readFlag }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    init {
        if (isAuthenticated) {
            viewModelScope.launch {
                repository!!.ensureUserProfile(
                    displayName = userDisplayName,
                    photoUrl = userPhotoUrl,
                    authProvider = authProvider,
                    emailVerified = emailVerified
                )
            }
        }
    }

    fun selectTournament(tournamentId: String?) {
        _selectedTournamentId.value = tournamentId
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setLanguage(code: String) {
        viewModelScope.launch {
            preferencesManager.setLanguage(code)
            if (isAuthenticated) {
                repository!!.updateUserProfileFields(mapOf("language" to code))
            }
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setDarkTheme(enabled)
            if (isAuthenticated) {
                repository!!.updateUserProfileFields(mapOf("themeMode" to if (enabled) "DARK" else "LIGHT"))
            }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setNotificationsEnabled(enabled)
        }
    }

    fun setNotifyToggle(type: String, value: Boolean) {
        viewModelScope.launch {
            preferencesManager.setNotifyToggle(type, value)
            if (isAuthenticated) {
                val field = when (type) {
                    "goals" -> "notifyGoals"
                    "kickoff" -> "notifyKickoff"
                    "cards" -> "notifyCards"
                    "news" -> "notifyNews"
                    else -> null
                }
                if (field != null) {
                    repository!!.updateUserProfileFields(mapOf(field to value))
                }
            }
        }
    }

    fun toggleMatchReminder(matchId: String, matchLabel: String) {
        viewModelScope.launch {
            val updated = preferencesManager.toggleReminder(matchId)
            val added = matchId in updated
            if (isAuthenticated) {
                repository!!.updateUserProfileFields(mapOf("reminderMatchIds" to updated.take(50)))
                if (added) {
                    repository.addNotification("Match Reminder Set", "Kickoff alert enabled for $matchLabel.", "KICKOFF")
                }
            }
            postMessage(if (added) "Reminder set for $matchLabel" else "Reminder removed")
        }
    }

    fun toggleFavoriteTeam(teamId: String) {
        viewModelScope.launch {
            val updated = preferencesManager.toggleFavoriteTeam(teamId)
            if (isAuthenticated) {
                repository!!.updateUserProfileFields(mapOf("favoriteTeams" to updated.take(30)))
            }
        }
    }

    fun toggleFavoriteLeague(leagueId: String) {
        viewModelScope.launch {
            val updated = preferencesManager.toggleFavoriteLeague(leagueId)
            if (isAuthenticated) {
                repository!!.updateUserProfileFields(mapOf("favoriteLeagues" to updated.take(20)))
            }
        }
    }

    fun markNotificationRead(notifId: String) {
        if (!isAuthenticated) return
        viewModelScope.launch { repository!!.markNotificationRead(notifId) }
    }

    fun markAllNotificationsRead() {
        if (!isAuthenticated) return
        val unread = notifications.value.filter { !it.readFlag }
        if (unread.isEmpty()) return
        viewModelScope.launch {
            unread.forEach { n -> repository!!.markNotificationRead(n.id) }
            postMessage("All notifications marked as read")
        }
    }

    fun markBroadcastIdsSeen(ids: Collection<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            preferencesManager.markBroadcastIdsSeen(ids)
        }
    }

    fun recordBroadcastInInbox(doc: BroadcastNotificationDoc) {
        if (!isAuthenticated) return
        viewModelScope.launch {
            repository!!.addNotification(
                title = doc.title,
                body = doc.body,
                category = SgNotificationManager.toInboxCategory(doc.category)
            )
        }
    }

    fun sendTestPushNotification(context: Context) {
        val title = "SG Football Alert Test"
        val body = "Push notifications are active for your favourite clubs, goals, red cards, substitutions, tournaments & news."
        val shown = SgNotificationManager.showPushNotification(
            context = context,
            title = title,
            body = body,
            category = "GOAL",
            notificationKey = "test_${System.currentTimeMillis()}"
        )
        if (isAuthenticated) {
            viewModelScope.launch {
                repository!!.addNotification(title, body, "TOURNAMENT")
            }
        }
        postMessage(
            if (shown) "Test push notification sent!"
            else "Allow notification permission in Settings to display push alerts."
        )
    }

    fun updateDisplayName(name: String) {
        if (!isAuthenticated) {
            postMessage("Sign in with Google to edit your cloud profile.")
            return
        }
        val clean = name.trim()
        if (clean.isEmpty()) {
            postMessage("Display name cannot be empty.")
            return
        }
        viewModelScope.launch {
            val res = repository!!.updateUserProfileFields(
                mapOf(
                    "displayName" to clean.take(80),
                    "fullName" to clean.take(80)
                )
            )
            postMessage(if (res.isSuccess) "Profile updated" else res.exceptionOrNull()?.message ?: "Update failed")
        }
    }

    fun createTournament(
        name: String,
        shortCode: String,
        description: String,
        country: String,
        location: String,
        season: String,
        startDate: String,
        endDate: String,
        registrationDeadline: String,
        format: String,
        status: String,
        visibility: String,
        registrationMode: String,
        maxTeams: Int,
        groupCount: Int,
        winPoints: Int,
        drawPoints: Int,
        lossPoints: Int,
        matchDurationMinutes: Int,
        doubleRoundRobin: Boolean,
        rulesText: String,
        sponsorName: String,
        organizationId: String = "",
        onCreated: (String) -> Unit
    ) {
        if (!isAuthenticated) {
            postMessage("Sign in with Google to create and save tournaments.")
            return
        }
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository!!.createTournament(
                name, shortCode, description, country, location, season, startDate, endDate,
                registrationDeadline, format, status, visibility, registrationMode,
                maxTeams, groupCount, winPoints, drawPoints, lossPoints,
                matchDurationMinutes, doubleRoundRobin, rulesText, sponsorName, organizationId
            )
            _actionBusy.value = false
            res.onSuccess { newId ->
                _selectedTournamentId.value = newId
                postMessage("Tournament created!")
                onCreated(newId)
            }.onFailure { err ->
                postMessage(err.message ?: "Failed to create tournament")
            }
        }
    }

    fun duplicateTournamentConfig(source: TournamentDoc, targetOrgId: String = source.organizationId) {
        if (!isAuthenticated) return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository!!.createTournament(
                name = "${source.name} (Copy)",
                shortCode = source.shortCode,
                description = source.description,
                country = source.country,
                location = source.location,
                season = source.season,
                startDate = source.startDate,
                endDate = source.endDate,
                registrationDeadline = source.registrationDeadline,
                format = source.format,
                status = "DRAFT",
                visibility = source.visibility,
                registrationMode = source.registrationMode,
                maxTeams = source.maxTeams.toInt(),
                groupCount = source.groupCount.toInt(),
                winPoints = source.winPoints.toInt(),
                drawPoints = source.drawPoints.toInt(),
                lossPoints = source.lossPoints.toInt(),
                matchDurationMinutes = source.matchDurationMinutes.toInt(),
                doubleRoundRobin = source.doubleRoundRobin,
                rulesText = source.rulesText,
                sponsorName = source.sponsorName,
                organizationId = targetOrgId
            )
            _actionBusy.value = false
            postMessage(if (res.isSuccess) "Duplicated configuration as Draft!" else res.exceptionOrNull()?.message ?: "Duplicate failed")
        }
    }

    fun addTeam(
        tournament: TournamentDoc,
        name: String,
        shortName: String,
        country: String,
        groupName: String,
        coachName: String,
        stadium: String,
        colorHex: String
    ) {
        if (!isAuthenticated) return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository!!.addTeam(
                tournament, name, shortName, country, groupName, coachName, stadium, colorHex,
                seed = activeTeams.value.size + 1
            )
            _actionBusy.value = false
            postMessage(if (res.isSuccess) "Team added!" else res.exceptionOrNull()?.message ?: "Failed to add team")
        }
    }

    fun deleteTeam(tournament: TournamentDoc, team: TournamentTeamDoc) {
        if (!isAuthenticated) return
        viewModelScope.launch {
            val res = repository!!.deleteTeam(tournament, team.id, team.name)
            postMessage(if (res.isSuccess) "Team removed" else res.exceptionOrNull()?.message ?: "Delete failed")
        }
    }

    fun addPlayer(
        tournament: TournamentDoc,
        team: TournamentTeamDoc,
        fullName: String,
        nationality: String,
        position: String,
        shirtNumber: Int,
        age: Int,
        bio: String
    ) {
        if (!isAuthenticated) return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository!!.addPlayer(tournament, team, fullName, nationality, position, shirtNumber, age, bio)
            _actionBusy.value = false
            postMessage(if (res.isSuccess) "Player registered!" else res.exceptionOrNull()?.message ?: "Failed to register player")
        }
    }

    fun updatePlayerStats(
        tournament: TournamentDoc,
        player: TournamentPlayerDoc,
        goals: Int,
        assists: Int,
        appearances: Int,
        yellowCards: Int,
        redCards: Int,
        cleanSheets: Int,
        saves: Int,
        rating: Double
    ) {
        if (!isAuthenticated) return
        viewModelScope.launch {
            val res = repository!!.updatePlayerStats(tournament, player.id, player.fullName, goals, assists, appearances, yellowCards, redCards, cleanSheets, saves, rating)
            postMessage(if (res.isSuccess) "Stats updated for ${player.fullName}" else res.exceptionOrNull()?.message ?: "Stats update failed")
        }
    }

    fun generateFixtures(tournament: TournamentDoc) {
        if (!isAuthenticated) return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository!!.generateAndSaveFixtures(tournament, activeTeams.value, activeMatches.value)
            _actionBusy.value = false
            res.onSuccess { count ->
                postMessage(if (count > 0) "Generated $count fixtures!" else "All fixtures already exist. Results preserved.")
            }.onFailure { err ->
                postMessage(err.message ?: "Could not generate fixtures")
            }
        }
    }

    fun createManualMatch(
        tournament: TournamentDoc,
        home: TournamentTeamDoc,
        away: TournamentTeamDoc,
        roundName: String,
        matchday: Int,
        date: String,
        time: String,
        venue: String,
        referee: String
    ) {
        if (!isAuthenticated) return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository!!.createManualMatch(tournament, home, away, roundName, matchday, date, time, venue, referee)
            _actionBusy.value = false
            postMessage(if (res.isSuccess) "Match scheduled!" else res.exceptionOrNull()?.message ?: "Failed to schedule match")
        }
    }

    fun updateMatchResult(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        homeScore: Int,
        awayScore: Int,
        status: String,
        minute: Int,
        notes: String
    ) {
        if (!isAuthenticated) return
        viewModelScope.launch {
            val res = repository!!.updateMatchResult(tournament, match, homeScore, awayScore, status, minute, notes)
            postMessage(if (res.isSuccess) "Match result saved & standings updated!" else res.exceptionOrNull()?.message ?: "Update failed")
        }
    }

    fun updateMatchDetails(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        update: SgFootballRepository.MatchDetailsUpdate,
        onSuccess: () -> Unit = {}
    ) {
        if (!isAuthenticated) return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository!!.updateMatchDetails(tournament, match, update)
            _actionBusy.value = false
            res.onSuccess {
                postMessage("Match details updated!")
                onSuccess()
            }.onFailure {
                postMessage(it.message ?: "Failed to update match details")
            }
        }
    }

    fun deleteMatch(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        onSuccess: () -> Unit = {}
    ) {
        if (!isAuthenticated) return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository!!.deleteMatch(tournament, match)
            _actionBusy.value = false
            res.onSuccess {
                postMessage("Match deleted")
                onSuccess()
            }.onFailure {
                postMessage(it.message ?: "Failed to delete match")
            }
        }
    }

    fun runTournamentMatchControl(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        action: com.example.domain.MatchControlAction,
        reason: String = ""
    ) {
        if (!isAuthenticated) return
        val repo = adminRepository ?: return
        viewModelScope.launch {
            val res = repo.executeMatchControl(tournament, match, action, reason)
            postMessage(if (res.isSuccess) "${action.label} synced!" else res.exceptionOrNull()?.message ?: "Clock action rejected")
        }
    }

    fun setTournamentMatchStoppage(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        stoppageMinutes: Int
    ) {
        if (!isAuthenticated) return
        val repo = adminRepository ?: return
        viewModelScope.launch {
            val res = repo.setMatchStoppageMinutes(tournament, match, stoppageMinutes)
            postMessage(if (res.isSuccess) "Stoppage time set to +$stoppageMinutes'" else res.exceptionOrNull()?.message ?: "Stoppage update failed")
        }
    }

    fun observeMatchEvents(tournamentId: String, matchId: String): kotlinx.coroutines.flow.Flow<List<com.example.data.model.MatchEventDoc>> {
        val repo = adminRepository ?: return flowOf(emptyList())
        if (!isAuthenticated || tournamentId.isBlank() || matchId.isBlank()) return flowOf(emptyList())
        return repo.observeMatchEvents(tournamentId, matchId).safeListCatch("events_${matchId}")
    }

    fun observeMatchLineups(tournamentId: String, matchId: String): kotlinx.coroutines.flow.Flow<List<com.example.data.model.MatchLineupDoc>> {
        val repo = lineupRepository ?: return flowOf(emptyList())
        if (!isAuthenticated || tournamentId.isBlank() || matchId.isBlank()) return flowOf(emptyList())
        return repo.observeMatchLineups(tournamentId, matchId).safeListCatch("lineups_${matchId}")
    }

    fun observeMatchLineupPlayers(tournamentId: String, matchId: String): kotlinx.coroutines.flow.Flow<List<com.example.data.model.LineupPlayerDoc>> {
        val repo = lineupRepository ?: return flowOf(emptyList())
        if (!isAuthenticated || tournamentId.isBlank() || matchId.isBlank()) return flowOf(emptyList())
        return repo.observeMatchLineupPlayers(tournamentId, matchId).safeListCatch("lineupPlayers_${matchId}")
    }

    fun observeMatchSubstitutions(tournamentId: String, matchId: String): kotlinx.coroutines.flow.Flow<List<com.example.data.model.MatchSubstitutionDoc>> {
        val repo = lineupRepository ?: return flowOf(emptyList())
        if (!isAuthenticated || tournamentId.isBlank() || matchId.isBlank()) return flowOf(emptyList())
        return repo.observeMatchSubstitutions(tournamentId, matchId).safeListCatch("subs_${matchId}")
    }

    fun saveTournamentLineup(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        sub: com.example.ui.components.LineupSaveSubmission,
        existingLineup: com.example.data.model.MatchLineupDoc?,
        existingPlayers: List<com.example.data.model.LineupPlayerDoc>
    ) {
        if (!isAuthenticated) return
        val repo = lineupRepository ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repo.saveLineup(
                tournament = tournament, match = match, teamSide = sub.teamSide, teamId = sub.teamId,
                teamName = sub.teamName, teamShort = sub.teamShort, teamColorHex = sub.teamColorHex,
                coachName = sub.coachName, formation = sub.formation, slots = sub.slots, bench = sub.bench,
                captainPlayerId = sub.captainPlayerId, viceCaptainPlayerId = sub.viceCaptainPlayerId,
                maxSubstitutions = sub.maxSubstitutions, extraTimeExtraSub = sub.extraTimeExtraSub,
                targetStatus = sub.targetStatus, existingLineup = existingLineup, existingLineupPlayers = existingPlayers
            )
            _actionBusy.value = false
            postMessage(if (res.isSuccess) "Lineup ${sub.targetStatus.label.lowercase()}!" else res.exceptionOrNull()?.message ?: "Lineup save failed")
        }
    }

    fun addPlayerForTournamentLineup(
        tournament: TournamentDoc,
        req: com.example.ui.components.NewPlayerFromLineupRequest,
        existingPlayers: List<TournamentPlayerDoc>,
        onCreated: (TournamentPlayerDoc) -> Unit
    ) {
        if (!isAuthenticated) return
        val repo = lineupRepository ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repo.addOrCreatePlayerForTeam(
                tournament = tournament, teamId = req.teamId, globalTeamId = req.globalTeamId,
                teamName = req.teamName, fullName = req.fullName, shirtNumber = req.shirtNumber,
                position = req.position, nationality = req.nationality, dateOfBirth = req.dateOfBirth,
                photoUrl = req.photoUrl, existingGlobalPlayers = globalPlayers.value,
                existingTournamentPlayers = existingPlayers
            )
            _actionBusy.value = false
            val doc = res.getOrNull()
            if (doc != null) {
                onCreated(doc)
                postMessage("Added ${doc.fullName} to global DB & lineup!")
            } else {
                postMessage(res.exceptionOrNull()?.message ?: "Player creation failed")
            }
        }
    }

    fun executeTournamentSubstitution(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        sub: com.example.ui.components.LiveSubstitutionSubmission
    ) {
        if (!isAuthenticated) return
        val repo = lineupRepository ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repo.executeLiveSubstitution(
                tournament = tournament, match = match, lineup = sub.lineup, playerOff = sub.playerOff,
                playerOn = sub.playerOn, minute = sub.minute, extraMinute = sub.extraMinute,
                reason = sub.reason, notes = sub.notes, isException = sub.isException,
                exceptionReason = sub.exceptionReason
            )
            _actionBusy.value = false
            postMessage(if (res.isSuccess) "Substitution ${sub.minute}' confirmed!" else res.exceptionOrNull()?.message ?: "Substitution failed")
        }
    }

    fun changeTournamentFormationLive(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        lineup: com.example.data.model.MatchLineupDoc,
        onPitch: List<com.example.data.model.LineupPlayerDoc>,
        newFormation: String,
        minute: Int
    ) {
        if (!isAuthenticated) return
        val repo = lineupRepository ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repo.changeFormationLive(tournament, match, lineup, onPitch, newFormation, minute)
            _actionBusy.value = false
            postMessage(if (res.isSuccess) "Formation updated to $newFormation" else res.exceptionOrNull()?.message ?: "Formation update failed")
        }
    }

    fun changeTournamentCaptainLive(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        lineup: com.example.data.model.MatchLineupDoc,
        allPlayers: List<com.example.data.model.LineupPlayerDoc>,
        newCaptain: com.example.data.model.LineupPlayerDoc,
        minute: Int
    ) {
        if (!isAuthenticated) return
        val repo = lineupRepository ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repo.changeCaptainLive(tournament, match, lineup, allPlayers, newCaptain, minute)
            _actionBusy.value = false
            postMessage(if (res.isSuccess) "Captain updated to #${newCaptain.shirtNumber} ${newCaptain.fullName}" else res.exceptionOrNull()?.message ?: "Captain update failed")
        }
    }

    fun recordTournamentQuickGoal(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        idempotencyKey: String,
        teamSide: String,
        teamId: String,
        teamName: String,
        scorerId: String,
        scorerName: String,
        assistId: String,
        assistName: String,
        goalType: com.example.data.model.LiveEventType,
        matchMinute: Int,
        extraMinute: Int,
        period: String,
        description: String,
        mediaUrl: String,
        mediaType: String
    ) {
        if (!isAuthenticated) return
        val repo = adminRepository ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repo.recordQuickGoal(
                tournament = tournament, match = match, idempotencyKey = idempotencyKey,
                teamSide = teamSide, teamId = teamId, teamName = teamName,
                scorerPlayerId = scorerId, scorerPlayerName = scorerName,
                assistPlayerId = assistId, assistPlayerName = assistName,
                goalType = goalType, matchMinute = matchMinute, extraMinute = extraMinute,
                period = period, description = description, mediaUrl = mediaUrl, mediaType = mediaType
            )
            _actionBusy.value = false
            postMessage(if (res.isSuccess) "GOAL confirmed & synced!" else res.exceptionOrNull()?.message ?: "Goal save failed")
        }
    }

    fun correctTournamentGoal(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        oldEvent: com.example.data.model.MatchEventDoc,
        newScorerId: String,
        newScorerName: String,
        newAssistId: String,
        newAssistName: String,
        newGoalType: com.example.data.model.LiveEventType,
        newMinute: Int,
        newExtraMinute: Int,
        newDescription: String,
        reason: String
    ) {
        if (!isAuthenticated) return
        val repo = adminRepository ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repo.correctGoalEvent(
                tournament = tournament, match = match, oldEvent = oldEvent,
                newScorerId = newScorerId, newScorerName = newScorerName,
                newAssistId = newAssistId, newAssistName = newAssistName,
                newGoalType = newGoalType, newMinute = newMinute, newExtraMinute = newExtraMinute,
                newDescription = newDescription, reason = reason
            )
            _actionBusy.value = false
            postMessage(if (res.isSuccess) "Goal corrected & stats updated!" else res.exceptionOrNull()?.message ?: "Correction failed")
        }
    }

    fun reverseTournamentEvent(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        event: com.example.data.model.MatchEventDoc,
        reason: String
    ) {
        if (!isAuthenticated) return
        val repo = adminRepository ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repo.reverseMatchEvent(tournament, match, event, reason)
            _actionBusy.value = false
            postMessage(if (res.isSuccess) "Goal reversed & stats adjusted!" else res.exceptionOrNull()?.message ?: "Reverse failed")
        }
    }

    fun publishTournamentNews(
        tournament: TournamentDoc,
        title: String,
        summary: String,
        content: String,
        category: String
    ) {
        if (!isAuthenticated) return
        viewModelScope.launch {
            val res = repository!!.addTournamentNews(tournament, title, summary, content, category, userDisplayName.ifBlank { "Tournament Admin" })
            postMessage(if (res.isSuccess) "News published!" else res.exceptionOrNull()?.message ?: "Publish failed")
        }
    }

    fun addTournamentMedia(
        tournament: TournamentDoc,
        title: String,
        description: String,
        mediaType: String,
        category: String,
        mediaUrl: String,
        albumName: String
    ) {
        if (!isAuthenticated) return
        viewModelScope.launch {
            val res = repository!!.addTournamentMedia(tournament, title, description, mediaType, category, mediaUrl, albumName, userDisplayName.ifBlank { "Media Manager" })
            postMessage(if (res.isSuccess) "Media item added!" else res.exceptionOrNull()?.message ?: "Add media failed")
        }
    }

    fun inviteAdminRole(tournament: TournamentDoc, uidToAdd: String, roleName: String) {
        if (!isAuthenticated) return
        val cleanUid = uidToAdd.trim()
        if (cleanUid.length < 4) {
            postMessage("Enter a valid user UID to assign a role.")
            return
        }
        viewModelScope.launch {
            val newMembers = (tournament.memberUids + cleanUid).distinct().take(20)
            val newRoles = tournament.adminRoles.toMutableMap().apply { put(cleanUid, roleName) }
            val res = repository!!.updateTournament(
                tournament.id, tournament.ownerId, newMembers,
                mapOf("memberUids" to newMembers, "adminRoles" to newRoles)
            )
            postMessage(if (res.isSuccess) "Assigned $roleName" else res.exceptionOrNull()?.message ?: "Could not assign role")
        }
    }

    fun updateTournamentStatus(tournament: TournamentDoc, status: String) {
        if (!isAuthenticated) return
        viewModelScope.launch {
            val res = repository!!.updateTournament(tournament.id, tournament.ownerId, tournament.memberUids, mapOf("status" to status))
            postMessage(if (res.isSuccess) "Status changed to $status" else res.exceptionOrNull()?.message ?: "Update failed")
        }
    }

    fun updateTournamentLivePreview(
        tournament: TournamentDoc,
        livePreviewEnabled: Boolean,
        liveStreamUrl: String,
        livePreviewMessage: String,
        shareSlug: String
    ) {
        if (!isAuthenticated) return
        val cleanUrl = liveStreamUrl.trim()
        if (cleanUrl.isNotEmpty() && !cleanUrl.startsWith("https://")) {
            postMessage("Live stream URL must start with https://")
            return
        }
        val cleanSlug = shareSlug.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "-").trim('-').take(64)
        viewModelScope.launch {
            val res = repository!!.updateTournament(
                tournament.id,
                tournament.ownerId,
                tournament.memberUids,
                mapOf(
                    "livePreviewEnabled" to livePreviewEnabled,
                    "liveStreamUrl" to cleanUrl.take(500),
                    "livePreviewMessage" to livePreviewMessage.trim().take(300),
                    "shareSlug" to cleanSlug
                )
            )
            postMessage(if (res.isSuccess) {
                if (livePreviewEnabled) "Live preview URL updated & LIVE!" else "Live preview paused"
            } else {
                res.exceptionOrNull()?.message ?: "Update failed"
            })
        }
    }

    // --- Connected Global Registry Actions ---
    fun createGlobalTeamAndRegister(
        tournament: TournamentDoc,
        name: String,
        shortName: String,
        logoUrl: String,
        country: String,
        city: String,
        description: String,
        email: String,
        contact: String,
        managerName: String,
        stadium: String,
        primaryColorHex: String,
        secondaryColorHex: String,
        groupName: String
    ) {
        val conn = connectedRepository ?: return
        if (!isAuthenticated) return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = conn.createGlobalTeamAndRegister(
                tournament = tournament,
                name = name,
                shortName = shortName,
                logoUrl = logoUrl,
                country = country,
                city = city,
                description = description,
                email = email,
                contact = contact,
                managerName = managerName,
                stadium = stadium,
                primaryColorHex = primaryColorHex,
                secondaryColorHex = secondaryColorHex,
                groupName = groupName,
                seed = activeTeams.value.size + 1
            )
            _actionBusy.value = false
            res.onSuccess {
                postMessage("Global team created & linked to ${tournament.name}!")
            }.onFailure { err ->
                postMessage(err.message ?: "Failed to create team")
            }
        }
    }

    fun addExistingTeamToTournament(
        tournament: TournamentDoc,
        globalTeam: GlobalTeamDoc,
        groupName: String,
        linkSquadPlayers: Boolean
    ) {
        val conn = connectedRepository ?: return
        if (!isAuthenticated) return
        viewModelScope.launch {
            _actionBusy.value = true
            val teamPlayers = globalPlayers.value.filter { it.teamId == globalTeam.id }
            val res = conn.addExistingTeamToTournament(
                tournament = tournament,
                globalTeam = globalTeam,
                existingTournamentTeams = activeTeams.value,
                globalPlayersForTeam = teamPlayers,
                groupName = groupName,
                linkSquadPlayers = linkSquadPlayers
            )
            _actionBusy.value = false
            res.onSuccess {
                postMessage("Connected ${globalTeam.name} (no duplicate global record created)")
            }.onFailure { err ->
                postMessage(err.message ?: "Could not connect team")
            }
        }
    }

    fun importTeamsBulk(tournament: TournamentDoc, rawLines: String) {
        val conn = connectedRepository ?: return
        if (!isAuthenticated) return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = conn.importTeamsBulk(tournament, rawLines, globalTeams.value, activeTeams.value)
            _actionBusy.value = false
            res.onSuccess { count ->
                postMessage(if (count > 0) "Imported $count teams into tournament!" else "No new teams found to import.")
            }.onFailure { err ->
                postMessage(err.message ?: "Import failed")
            }
        }
    }

    fun removeTeamFromTournament(tournament: TournamentDoc, team: TournamentTeamDoc) {
        val conn = connectedRepository ?: return
        if (!isAuthenticated) return
        viewModelScope.launch {
            val playedCount = activeMatches.value.count {
                (it.homeTeamId == team.id || it.awayTeamId == team.id) && it.status == "FINISHED"
            }
            val res = conn.removeTeamFromTournament(tournament, team, playedCount)
            res.onSuccess { archived ->
                postMessage(
                    if (archived) "${team.name} withdrawn (match history preserved; global profile kept)"
                    else "${team.name} removed from tournament (global profile kept)"
                )
            }.onFailure { err ->
                postMessage(err.message ?: "Remove failed")
            }
        }
    }

    fun createGlobalPlayerAndRegister(
        tournament: TournamentDoc,
        teamReg: TournamentTeamDoc,
        fullName: String,
        photoUrl: String,
        nationality: String,
        position: String,
        shirtNumber: Int,
        dateOfBirth: String,
        age: Int,
        bio: String,
        squadRole: String
    ) {
        val conn = connectedRepository ?: return
        if (!isAuthenticated) return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = conn.createGlobalPlayerAndRegister(
                tournament, teamReg, fullName, photoUrl, nationality,
                position, shirtNumber, dateOfBirth, age, bio, squadRole
            )
            _actionBusy.value = false
            postMessage(if (res.isSuccess) "Player created globally & added to squad!" else res.exceptionOrNull()?.message ?: "Failed")
        }
    }

    fun addExistingPlayerToTournament(
        tournament: TournamentDoc,
        teamReg: TournamentTeamDoc,
        globalPlayer: GlobalPlayerDoc,
        shirtNumber: Int,
        squadRole: String
    ) {
        val conn = connectedRepository ?: return
        if (!isAuthenticated) return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = conn.addExistingPlayerToTournament(
                tournament, teamReg, globalPlayer, activePlayers.value, shirtNumber, squadRole
            )
            _actionBusy.value = false
            postMessage(if (res.isSuccess) "Linked ${globalPlayer.fullName} to ${teamReg.name}!" else res.exceptionOrNull()?.message ?: "Link failed")
        }
    }

    fun updateTournamentPlayerSquad(
        tournament: TournamentDoc,
        player: TournamentPlayerDoc,
        shirtNumber: Int,
        position: String,
        squadRole: String,
        eligibilityStatus: String,
        registrationStatus: String
    ) {
        val conn = connectedRepository ?: return
        if (!isAuthenticated) return
        viewModelScope.launch {
            val res = conn.updateTournamentPlayerSquad(
                tournament, player, shirtNumber, position, squadRole, eligibilityStatus, registrationStatus
            )
            postMessage(if (res.isSuccess) "Updated squad status for ${player.fullName}" else res.exceptionOrNull()?.message ?: "Update failed")
        }
    }

    fun removePlayerFromTournamentSquad(tournament: TournamentDoc, player: TournamentPlayerDoc) {
        val conn = connectedRepository ?: return
        if (!isAuthenticated) return
        viewModelScope.launch {
            val res = conn.removePlayerFromTournamentSquad(tournament, player)
            postMessage(if (res.isSuccess) "Removed from squad (global profile kept)" else res.exceptionOrNull()?.message ?: "Remove failed")
        }
    }

    fun updateAdminPermissions(tournament: TournamentDoc, targetUid: String, roleName: String, permissions: List<String>) {
        val conn = connectedRepository ?: return
        if (!isAuthenticated) return
        viewModelScope.launch {
            val res = conn.updateAdminPermissions(tournament, targetUid, roleName, permissions)
            postMessage(if (res.isSuccess) "Saved permissions for $roleName" else res.exceptionOrNull()?.message ?: "Permission update failed")
        }
    }

    fun revokeTournamentAdmin(tournament: TournamentDoc, targetUid: String) {
        val conn = connectedRepository ?: return
        if (!isAuthenticated) return
        viewModelScope.launch {
            val res = conn.revokeTournamentAdmin(tournament, targetUid)
            postMessage(if (res.isSuccess) "Admin access revoked" else res.exceptionOrNull()?.message ?: "Revoke failed")
        }
    }

    fun updateRequirePlayerApproval(tournament: TournamentDoc, required: Boolean) {
        if (!isAuthenticated) return
        viewModelScope.launch {
            val res = repository!!.updateTournament(
                tournament.id, tournament.ownerId, tournament.memberUids,
                mapOf("requirePlayerApproval" to required)
            )
            postMessage(if (res.isSuccess) "Player approval mode updated" else res.exceptionOrNull()?.message ?: "Update failed")
        }
    }

    fun deleteTournament(tournamentId: String, onDeleted: () -> Unit) {
        if (!isAuthenticated) return
        viewModelScope.launch {
            val res = repository!!.deleteTournament(tournamentId)
            if (res.isSuccess) {
                _selectedTournamentId.value = null
                postMessage("Tournament deleted")
                onDeleted()
            } else {
                postMessage(res.exceptionOrNull()?.message ?: "Only the owner can delete this tournament")
            }
        }
    }

    private fun <T> kotlinx.coroutines.flow.Flow<List<T>>.safeListCatch(label: String): kotlinx.coroutines.flow.Flow<List<T>> =
        this.catch { error ->
            val fs = error.unwrapFirestoreError()
            if (fs == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing $label", fs ?: error)
            emit(emptyList())
        }

    private fun Throwable.unwrapFirestoreError(): FirebaseFirestoreException? =
        generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "SgFootballVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
