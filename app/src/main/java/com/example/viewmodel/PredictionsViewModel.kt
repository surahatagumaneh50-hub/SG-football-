package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.MatchDetailItem
import com.example.data.model.MatchStatus
import com.example.data.model.PredictionAchievement
import com.example.data.model.PredictionCalculationLogDoc
import com.example.data.model.PredictionCalculationStatus
import com.example.data.model.PredictionDoc
import com.example.data.model.PredictionLeaderboardEntry
import com.example.data.model.PredictionOutcome
import com.example.data.model.PredictionSettingsDoc
import com.example.data.model.WeeklyChallengeItem
import com.example.data.remote.PredictionRepository
import com.example.domain.PredictionEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PredictionsViewModel(
    private val repo: PredictionRepository?,
    private val currentUserId: String,
    private val currentUsername: String,
    private val currentUserPhotoUrl: String
) : ViewModel() {

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _snackbar = MutableStateFlow<String?>(null)
    val snackbar: StateFlow<String?> = _snackbar.asStateFlow()

    val settings: StateFlow<PredictionSettingsDoc> = (repo?.observeSettings() ?: flowOf(PredictionSettingsDoc()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PredictionSettingsDoc())

    val allPredictions: StateFlow<List<PredictionDoc>> = (repo?.observeAllPredictions() ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userPredictions: StateFlow<List<PredictionDoc>> = (
        if (repo != null && currentUserId.isNotBlank()) repo.observeUserPredictions(currentUserId)
        else flowOf(emptyList())
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calculationLogs: StateFlow<List<PredictionCalculationLogDoc>> = (repo?.observeCalculationLogs() ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userHistory: StateFlow<List<PredictionDoc>> = userPredictions
        .map { list -> list.filter { it.statusEnum == PredictionCalculationStatus.SCORED || it.statusEnum == PredictionCalculationStatus.VOID } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val globalLeaderboard: StateFlow<List<PredictionLeaderboardEntry>> = allPredictions
        .map { PredictionEngine.buildLeaderboard(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weeklyLeaderboard: StateFlow<List<PredictionLeaderboardEntry>> = allPredictions
        .map {
            val since = System.currentTimeMillis() - (7L * 24L * 3600L * 1000L)
            PredictionEngine.buildLeaderboard(it, sinceEpochMillis = since)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monthlyLeaderboard: StateFlow<List<PredictionLeaderboardEntry>> = allPredictions
        .map {
            val since = System.currentTimeMillis() - (30L * 24L * 3600L * 1000L)
            PredictionEngine.buildLeaderboard(it, sinceEpochMillis = since)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val friendsLeaderboard: StateFlow<List<PredictionLeaderboardEntry>> = combine(allPredictions, userPredictions) { all, mine ->
        val myTags = mine.map { it.friendGroupTag.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
        val friendIds = all
            .filter { it.userId == currentUserId || (myTags.isNotEmpty() && it.friendGroupTag.trim().lowercase() in myTags) }
            .map { it.userId }
            .toSet()
        PredictionEngine.buildLeaderboard(all, onlyUserIds = if (friendIds.isNotEmpty()) friendIds else setOf(currentUserId))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val achievements: StateFlow<List<PredictionAchievement>> = combine(userPredictions, globalLeaderboard) { mine, board ->
        val rank = board.firstOrNull { it.userId == currentUserId }?.position
        PredictionEngine.evaluateAchievements(mine, rank)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weeklyChallenges: StateFlow<List<WeeklyChallengeItem>> = userPredictions
        .map { PredictionEngine.evaluateWeeklyChallenges(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun tournamentLeaderboard(tournamentId: String): List<PredictionLeaderboardEntry> =
        PredictionEngine.buildLeaderboard(allPredictions.value, tournamentFilterId = tournamentId)

    fun observePlayerRatingOverrides(matchId: String): Flow<Map<String, Double>> =
        repo?.observePlayerRatingOverrides(matchId) ?: flowOf(emptyMap())

    fun findUserPrediction(matchId: String): PredictionDoc? =
        userPredictions.value.firstOrNull { it.matchId == matchId }

    fun submitOrUpdatePrediction(
        match: MatchDetailItem,
        homeScore: Int,
        awayScore: Int,
        firstScorer: String,
        btts: Boolean?,
        totalGoalsCategory: String,
        friendGroupTag: String,
        onDone: () -> Unit = {}
    ) {
        val r = repo ?: run {
            _snackbar.value = "Sign in to submit predictions."
            return
        }
        if (currentUserId.isBlank()) {
            _snackbar.value = "Sign in to submit predictions."
            return
        }
        if (!settings.value.predictionsEnabled) {
            _snackbar.value = "Match predictions are currently paused by the administrator."
            return
        }
        val tId = match.id.substringBefore(":", "")
        val doc = PredictionDoc(
            userId = currentUserId,
            username = currentUsername.ifBlank { "SG Fan" },
            userPhotoUrl = currentUserPhotoUrl,
            matchId = match.id,
            tournamentId = tId,
            competitionName = match.competitionName,
            homeTeamName = match.homeTeam.name,
            awayTeamName = match.awayTeam.name,
            kickoffLabel = match.dateLabel,
            kickoffEpochMillis = match.kickoffAtMillis ?: 0L,
            outcome = PredictionOutcome.fromScore(homeScore, awayScore).name,
            predictedHomeScore = homeScore.toLong(),
            predictedAwayScore = awayScore.toLong(),
            firstScorerPrediction = firstScorer,
            bttsPrediction = btts,
            totalGoalsCategory = totalGoalsCategory,
            friendGroupTag = friendGroupTag
        )
        viewModelScope.launch {
            _busy.value = true
            val res = r.submitPrediction(
                doc = doc,
                matchStatus = match.status,
                kickoffEpochMillis = match.kickoffAtMillis ?: 0L,
                lockMinutesBeforeKickoff = settings.value.lockMinutesBeforeKickoff
            )
            _busy.value = false
            res.onSuccess {
                _snackbar.value = "Prediction saved: ${match.homeTeam.shortName} $homeScore - $awayScore ${match.awayTeam.shortName}"
                onDone()
            }.onFailure {
                _snackbar.value = it.message ?: "Could not save prediction."
            }
        }
    }

    fun scoreOfficialMatch(
        matchId: String,
        tournamentId: String,
        matchLabel: String,
        officialHomeScore: Int,
        officialAwayScore: Int,
        officialFirstScorer: String,
        matchStatus: MatchStatus,
        isRecalculation: Boolean
    ) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.scoreMatchPredictions(
                matchId = matchId,
                tournamentId = tournamentId,
                matchLabel = matchLabel,
                officialHomeScore = officialHomeScore,
                officialAwayScore = officialAwayScore,
                officialFirstScorer = officialFirstScorer,
                matchStatus = matchStatus,
                settings = settings.value,
                actorUid = currentUserId,
                actorName = currentUsername.ifBlank { "Admin" },
                isRecalculation = isRecalculation
            )
            _busy.value = false
            res.onSuccess { count ->
                val verb = if (isRecalculation) "Recalculated" else "Scored"
                _snackbar.value = "$verb $count prediction(s) for $matchLabel"
            }.onFailure {
                _snackbar.value = it.message ?: "Prediction scoring failed."
            }
        }
    }

    fun saveSettings(updated: PredictionSettingsDoc) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.saveSettings(updated)
            _busy.value = false
            _snackbar.value = if (res.isSuccess) "Prediction scoring rules saved!" else res.exceptionOrNull()?.message ?: "Save failed"
        }
    }

    fun savePlayerRatingOverride(matchId: String, playerId: String, playerName: String, rating: Double) {
        val r = repo ?: return
        viewModelScope.launch {
            val res = r.savePlayerRatingOverride(matchId, playerId, rating, currentUserId)
            _snackbar.value = if (res.isSuccess) "Updated rating for $playerName to ${String.format("%.1f", rating)}" else res.exceptionOrNull()?.message ?: "Override failed"
        }
    }

    fun clearSnackbar() {
        _snackbar.value = null
    }
}
