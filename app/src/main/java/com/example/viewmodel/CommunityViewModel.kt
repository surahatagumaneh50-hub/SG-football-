package com.example.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AchievementDefinitionDoc
import com.example.data.model.DefaultXpSystem
import com.example.data.model.FantasyCompetitionDoc
import com.example.data.model.FantasyGameweekDoc
import com.example.data.model.FantasyScoringRulesDoc
import com.example.data.model.FantasyTeamDoc
import com.example.data.model.PollDoc
import com.example.data.model.PollOption
import com.example.data.model.PollStatus
import com.example.data.model.PollVoteDoc
import com.example.data.model.PublicProfileDoc
import com.example.data.model.UserAchievementDoc
import com.example.data.model.UserBlockDoc
import com.example.data.model.UserFollowDoc
import com.example.data.model.UserXpDoc
import com.example.data.model.XpConfigDoc
import com.example.data.model.XpTransactionDoc
import com.example.data.remote.CommunityProfileRepository
import com.example.data.remote.FantasyRepository
import com.example.data.remote.PollsRepository
import com.example.data.remote.XpRepository
import com.example.domain.FantasyMatchLineScore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CommunityViewModel(
    private val profileRepo: CommunityProfileRepository,
    private val pollsRepo: PollsRepository,
    private val fantasyRepo: FantasyRepository,
    private val xpRepo: XpRepository,
    private val currentUserId: String,
    private val currentUserName: String,
    private val currentUserPhoto: String
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // --- Module 1: Football Identity Profile ---
    val myPublicProfile: StateFlow<PublicProfileDoc?> =
        profileRepo.observePublicProfile(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val publicDirectory: StateFlow<List<PublicProfileDoc>> =
        profileRepo.observePublicProfilesDirectory()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val following: StateFlow<List<UserFollowDoc>> =
        profileRepo.observeFollowing(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val followers: StateFlow<List<UserFollowDoc>> =
        profileRepo.observeFollowers(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val blockedUsers: StateFlow<List<UserBlockDoc>> =
        profileRepo.observeBlocked(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // --- Module 2: Daily Football Polls ---
    val publicPolls: StateFlow<List<PollDoc>> =
        pollsRepo.observePublicPolls()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val adminPolls: StateFlow<List<PollDoc>> =
        pollsRepo.observeAllPollsForAdmin()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val myPollVotes: StateFlow<Map<String, PollVoteDoc>> =
        pollsRepo.observeUserVotes(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    // --- Module 3: SG Fantasy Football ---
    val fantasyCompetitions: StateFlow<List<FantasyCompetitionDoc>> =
        fantasyRepo.observeCompetitions()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val fantasyGameweeks: StateFlow<List<FantasyGameweekDoc>> =
        fantasyRepo.observeGameweeks("")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val fantasyScoringRules: StateFlow<FantasyScoringRulesDoc> =
        fantasyRepo.observeScoringRules()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FantasyScoringRulesDoc())

    val allFantasyTeams: StateFlow<List<FantasyTeamDoc>> =
        fantasyRepo.observeAllFantasyTeams()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val fantasyPlayerPrices: StateFlow<Map<String, com.example.data.model.FantasyPlayerPriceDoc>> =
        fantasyRepo.observePlayerPrices()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val fantasyPlayerPoints: StateFlow<List<com.example.data.model.FantasyPlayerPointDoc>> =
        fantasyRepo.observePlayerPoints()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val myFantasyTransfers: StateFlow<List<com.example.data.model.FantasyTransferDoc>> =
        fantasyRepo.observeUserTransfers(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val fantasyPrivateLeagues: StateFlow<List<com.example.data.model.FantasyPrivateLeagueDoc>> =
        fantasyRepo.observePrivateLeagues()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val fantasyLeagueMembers: StateFlow<List<com.example.data.model.FantasyLeagueMemberDoc>> =
        fantasyRepo.observeLeagueMembers()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val fantasySnapshots: StateFlow<List<com.example.data.model.FantasyGameweekSnapshotDoc>> =
        fantasyRepo.observeGameweekSnapshots()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val fantasyAuditLogs: StateFlow<List<com.example.data.model.FantasyAuditLogDoc>> =
        fantasyRepo.observeAuditLogs()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _lastIssuedLeagueCode = MutableStateFlow<String?>(null)
    val lastIssuedLeagueCode: StateFlow<String?> = _lastIssuedLeagueCode.asStateFlow()

    fun clearIssuedLeagueCode() {
        _lastIssuedLeagueCode.value = null
    }

    // --- Module 4: XP & Achievements ---
    val xpConfig: StateFlow<XpConfigDoc> =
        xpRepo.observeXpConfig()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), XpConfigDoc())

    val myXp: StateFlow<UserXpDoc?> =
        xpRepo.observeUserXp(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val xpLeaderboard: StateFlow<List<UserXpDoc>> =
        xpRepo.observeXpLeaderboard()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val myXpTransactions: StateFlow<List<XpTransactionDoc>> =
        xpRepo.observeTransactions(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val badgeDefinitions: StateFlow<List<AchievementDefinitionDoc>> =
        xpRepo.observeBadgeDefinitions()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DefaultXpSystem.defaultBadges)

    val myAchievements: StateFlow<List<UserAchievementDoc>> =
        xpRepo.observeUserAchievements(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun clearStatus() {
        _statusMessage.value = null
    }

    // --- Profile Actions ---
    fun saveIdentityProfile(profile: PublicProfileDoc, newPhotoUri: Uri? = null) {
        if (currentUserId.isBlank()) {
            _statusMessage.value = "Sign in to customize your Football Identity."
            return
        }
        viewModelScope.launch {
            var photoUrl = profile.photoUrl
            if (newPhotoUri != null) {
                profileRepo.uploadProfilePhoto(currentUserId, newPhotoUri)
                    .onSuccess { photoUrl = it }
                    .onFailure { _statusMessage.value = "Photo upload failed: ${it.message}" }
            }
            val currentXp = myXp.value
            val merged = profile.copy(
                id = currentUserId,
                userId = currentUserId,
                photoUrl = photoUrl.ifBlank { currentUserPhoto },
                level = currentXp?.level ?: profile.level,
                xp = currentXp?.totalXp ?: profile.xp
            )
            profileRepo.saveIdentityProfile(merged)
                .onSuccess {
                    _statusMessage.value = "Football Identity saved!"
                    if (merged.bio.isNotBlank() && merged.mainTeamId.isNotBlank()) {
                        xpRepo.awardXpOnce(
                            userId = currentUserId,
                            displayName = merged.displayName.ifBlank { currentUserName },
                            countryCode = merged.countryCode,
                            photoUrl = merged.photoUrl,
                            eventType = "PROFILE_COMPLETE",
                            entityId = "identity_v1",
                            xpAmount = xpConfig.value.profileCompleteXp,
                            description = "Completed Football Identity profile",
                            config = xpConfig.value
                        )
                    }
                }
                .onFailure { _statusMessage.value = "Save failed: ${it.message}" }
        }
    }

    fun toggleFollow(target: PublicProfileDoc) {
        if (currentUserId.isBlank()) {
            _statusMessage.value = "Sign in to follow profiles."
            return
        }
        val targetUid = target.effectiveUserId
        if (targetUid == currentUserId) return
        val isFollowing = following.value.any { it.targetUserId == targetUid }
        viewModelScope.launch {
            val res = if (isFollowing) {
                profileRepo.unfollowUser(currentUserId, targetUid)
            } else {
                profileRepo.followUser(
                    followerUid = currentUserId,
                    followerName = myPublicProfile.value?.displayName?.ifBlank { currentUserName } ?: currentUserName,
                    followerPhoto = myPublicProfile.value?.photoUrl?.ifBlank { currentUserPhoto } ?: currentUserPhoto,
                    targetUid = targetUid,
                    targetName = target.displayName.ifBlank { target.username },
                    targetPhoto = target.photoUrl
                )
            }
            res.onSuccess {
                _statusMessage.value = if (isFollowing) "Unfollowed ${target.displayName}" else "Following ${target.displayName}"
            }.onFailure { _statusMessage.value = it.message }
        }
    }

    fun blockUser(targetUid: String, targetName: String) {
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            profileRepo.blockUser(currentUserId, targetUid, targetName)
                .onSuccess { _statusMessage.value = "Blocked $targetName" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun unblockUser(targetUid: String) {
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            profileRepo.unblockUser(currentUserId, targetUid)
                .onSuccess { _statusMessage.value = "User unblocked" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun reportContent(targetType: String, targetId: String, reason: String) {
        if (currentUserId.isBlank()) {
            _statusMessage.value = "Please sign in to submit a report."
            return
        }
        viewModelScope.launch {
            profileRepo.reportTarget(currentUserId, targetType, targetId, reason)
                .onSuccess { _statusMessage.value = "Report submitted for moderation review." }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    // --- Poll Actions ---
    fun votePoll(poll: PollDoc, option: PollOption) {
        if (currentUserId.isBlank()) {
            _statusMessage.value = "Sign in to cast your vote."
            return
        }
        viewModelScope.launch {
            pollsRepo.castVote(poll, currentUserId, option)
                .onSuccess {
                    val awarded = xpRepo.awardXpOnce(
                        userId = currentUserId,
                        displayName = myPublicProfile.value?.displayName?.ifBlank { currentUserName } ?: currentUserName,
                        countryCode = myPublicProfile.value?.countryCode.orEmpty(),
                        photoUrl = myPublicProfile.value?.photoUrl?.ifBlank { currentUserPhoto } ?: currentUserPhoto,
                        eventType = "POLL_VOTE",
                        entityId = poll.id,
                        xpAmount = xpConfig.value.pollVoteXp,
                        description = "Voted on poll: ${poll.question.take(60)}",
                        config = xpConfig.value
                    ).getOrDefault(false)
                    _statusMessage.value = if (awarded) "Vote recorded! +${xpConfig.value.pollVoteXp} XP" else "Vote recorded!"
                }
                .onFailure { _statusMessage.value = it.message ?: "Could not vote." }
        }
    }

    fun savePoll(poll: PollDoc) {
        viewModelScope.launch {
            pollsRepo.createOrUpdatePoll(poll, currentUserId, currentUserName)
                .onSuccess { _statusMessage.value = "Poll saved!" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun setPollStatus(pollId: String, status: PollStatus) {
        viewModelScope.launch {
            pollsRepo.updatePollStatus(pollId, status)
                .onSuccess { _statusMessage.value = "Poll updated to ${status.label}" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    // --- Fantasy Actions ---
    fun saveFantasyTeam(team: FantasyTeamDoc) {
        if (currentUserId.isBlank()) {
            _statusMessage.value = "Sign in to save your Fantasy squad."
            return
        }
        viewModelScope.launch {
            val enriched = team.copy(
                userId = currentUserId,
                ownerDisplayName = myPublicProfile.value?.displayName?.ifBlank { currentUserName } ?: currentUserName,
                ownerCountryCode = myPublicProfile.value?.countryCode.orEmpty()
            )
            fantasyRepo.saveFantasyTeam(enriched)
                .onSuccess {
                    val awarded = xpRepo.awardXpOnce(
                        userId = currentUserId,
                        displayName = enriched.ownerDisplayName,
                        countryCode = enriched.ownerCountryCode,
                        photoUrl = currentUserPhoto,
                        eventType = "FANTASY_TEAM_SAVE",
                        entityId = enriched.competitionId.ifBlank { "global" },
                        xpAmount = xpConfig.value.fantasyTeamSaveXp,
                        description = "Saved Fantasy squad: ${enriched.teamName}",
                        config = xpConfig.value
                    ).getOrDefault(false)
                    _statusMessage.value = if (awarded) "Squad saved! +${xpConfig.value.fantasyTeamSaveXp} XP" else "Fantasy squad updated!"
                }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun saveFantasyCompetition(comp: FantasyCompetitionDoc) {
        viewModelScope.launch {
            fantasyRepo.saveCompetition(comp, actorUid = currentUserId, actorName = currentUserName)
                .onSuccess { _statusMessage.value = "Fantasy competition saved!" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun saveFantasyGameweek(gw: FantasyGameweekDoc) {
        viewModelScope.launch {
            fantasyRepo.saveGameweek(gw, actorUid = currentUserId, actorName = currentUserName)
                .onSuccess { _statusMessage.value = "Gameweek saved!" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun saveFantasyScoringRules(rules: FantasyScoringRulesDoc) {
        viewModelScope.launch {
            fantasyRepo.saveScoringRules(rules, actorUid = currentUserId, actorName = currentUserName)
                .onSuccess { _statusMessage.value = "Scoring rules updated!" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun saveFantasyPlayerPrice(price: com.example.data.model.FantasyPlayerPriceDoc) {
        viewModelScope.launch {
            fantasyRepo.savePlayerPrice(price, actorUid = currentUserId, actorName = currentUserName)
                .onSuccess { _statusMessage.value = "Updated ${price.playerName} to ${price.price} cr" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun lockFantasyGameweek(gw: FantasyGameweekDoc) {
        viewModelScope.launch {
            fantasyRepo.lockGameweekWithSnapshots(gw, actorUid = currentUserId, actorName = currentUserName)
                .onSuccess { n -> _statusMessage.value = "GW ${gw.gameweekNumber} locked with $n squad snapshots!" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun executeFantasyTransfer(
        team: FantasyTeamDoc,
        playerOutId: String,
        playerOutName: String,
        playerOutPrice: Double,
        playerInId: String,
        playerInName: String,
        playerInPrice: Double,
        playerInPosition: String,
        playerInTeamId: String,
        gameweekNumber: Long,
        wasFreeTransfer: Boolean,
        pointPenalty: Long,
        newBudgetUsed: Double,
        newBudgetRemaining: Double
    ) {
        if (currentUserId.isBlank()) {
            _statusMessage.value = "Sign in to make transfers."
            return
        }
        viewModelScope.launch {
            fantasyRepo.executeTransfer(
                team = team,
                playerOutId = playerOutId,
                playerOutName = playerOutName,
                playerOutPrice = playerOutPrice,
                playerInId = playerInId,
                playerInName = playerInName,
                playerInPrice = playerInPrice,
                playerInPosition = playerInPosition,
                playerInTeamId = playerInTeamId,
                gameweekNumber = gameweekNumber,
                wasFreeTransfer = wasFreeTransfer,
                pointPenalty = pointPenalty,
                newBudgetUsed = newBudgetUsed,
                newBudgetRemaining = newBudgetRemaining
            )
                .onSuccess {
                    val tag = if (wasFreeTransfer) "Free transfer" else "Transfer ($pointPenalty pts hit)"
                    _statusMessage.value = "$tag completed: $playerOutName → $playerInName"
                }
                .onFailure { _statusMessage.value = it.message ?: "Transfer failed." }
        }
    }

    fun cancelFantasyTransfer(transferId: String) {
        viewModelScope.launch {
            fantasyRepo.cancelPendingTransfer(transferId)
                .onSuccess { _statusMessage.value = "Pending transfer cancelled." }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun createPrivateFantasyLeague(
        name: String,
        description: String,
        competitionId: String,
        competitionName: String,
        requiresApproval: Boolean
    ) {
        if (currentUserId.isBlank()) {
            _statusMessage.value = "Sign in to create a private league."
            return
        }
        val myTeam = allFantasyTeams.value.firstOrNull { it.userId == currentUserId && (competitionId.isBlank() || it.competitionId == competitionId) }
            ?: allFantasyTeams.value.firstOrNull { it.userId == currentUserId }
        viewModelScope.launch {
            fantasyRepo.createPrivateLeague(
                name = name,
                description = description,
                competitionId = competitionId,
                competitionName = competitionName,
                ownerId = currentUserId,
                ownerName = myPublicProfile.value?.displayName?.ifBlank { currentUserName } ?: currentUserName,
                teamId = myTeam?.id.orEmpty(),
                teamName = myTeam?.teamName.orEmpty(),
                requiresApproval = requiresApproval
            )
                .onSuccess { (_, code) ->
                    _lastIssuedLeagueCode.value = code
                    _statusMessage.value = "Private league created! Share your invite code now."
                }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun rotatePrivateLeagueCode(leagueId: String, revokeOnly: Boolean = false) {
        viewModelScope.launch {
            fantasyRepo.rotateLeagueInviteCode(leagueId, revokeOnly)
                .onSuccess { newCode ->
                    if (revokeOnly) {
                        _statusMessage.value = "Invite code revoked."
                    } else {
                        _lastIssuedLeagueCode.value = newCode
                        _statusMessage.value = "New invite code generated!"
                    }
                }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun joinPrivateFantasyLeague(rawCode: String, competitionId: String = "") {
        if (currentUserId.isBlank()) {
            _statusMessage.value = "Sign in to join a private league."
            return
        }
        val myTeam = allFantasyTeams.value.firstOrNull { it.userId == currentUserId && (competitionId.isBlank() || it.competitionId == competitionId) }
            ?: allFantasyTeams.value.firstOrNull { it.userId == currentUserId }
        viewModelScope.launch {
            fantasyRepo.joinPrivateLeagueByCode(
                rawCode = rawCode,
                userId = currentUserId,
                displayName = myPublicProfile.value?.displayName?.ifBlank { currentUserName } ?: currentUserName,
                teamId = myTeam?.id.orEmpty(),
                teamName = myTeam?.teamName.orEmpty()
            )
                .onSuccess { msg -> _statusMessage.value = msg }
                .onFailure { _statusMessage.value = it.message ?: "Invalid invite code." }
        }
    }

    fun updatePrivateLeagueMember(leagueId: String, targetUserId: String, newStatus: String) {
        viewModelScope.launch {
            fantasyRepo.updateLeagueMemberStatus(leagueId, targetUserId, newStatus)
                .onSuccess { _statusMessage.value = "Member updated ($newStatus)." }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun runFantasyGameweekScoring(compId: String, gwNum: Long, sampleLines: List<FantasyMatchLineScore>) {
        viewModelScope.launch {
            val comp = fantasyCompetitions.value.firstOrNull { it.id == compId }
            fantasyRepo.scoreGameweek(
                competitionId = compId,
                gameweekNumber = gwNum,
                lines = sampleLines,
                rules = fantasyScoringRules.value,
                autoSubsEnabled = comp?.autoSubsEnabled ?: true,
                actorUid = currentUserId,
                actorName = currentUserName
            )
                .onSuccess { count -> _statusMessage.value = "Scored $count Fantasy squads for GW $gwNum!" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    // --- Quiz & XP Actions ---
    fun completeQuiz(quizId: String, quizTitle: String, correctCount: Int, totalQuestions: Int) {
        if (currentUserId.isBlank()) {
            _statusMessage.value = "Score: $correctCount/$totalQuestions. Sign in to earn XP!"
            return
        }
        viewModelScope.launch {
            if (correctCount >= 2) {
                val awarded = xpRepo.awardXpOnce(
                    userId = currentUserId,
                    displayName = myPublicProfile.value?.displayName?.ifBlank { currentUserName } ?: currentUserName,
                    countryCode = myPublicProfile.value?.countryCode.orEmpty(),
                    photoUrl = currentUserPhoto,
                    eventType = "QUIZ_COMPLETE",
                    entityId = quizId,
                    xpAmount = xpConfig.value.quizCompleteXp,
                    description = "Quiz passed: $quizTitle ($correctCount/$totalQuestions)",
                    config = xpConfig.value
                ).getOrDefault(false)
                _statusMessage.value = if (awarded) {
                    "Passed $correctCount/$totalQuestions! +${xpConfig.value.quizCompleteXp} XP earned!"
                } else {
                    "Passed $correctCount/$totalQuestions (XP already claimed for this quiz)."
                }
            } else {
                _statusMessage.value = "You scored $correctCount/$totalQuestions. Try again to earn XP!"
            }
        }
    }

    fun saveXpConfig(config: XpConfigDoc) {
        viewModelScope.launch {
            xpRepo.saveXpConfig(config)
                .onSuccess { _statusMessage.value = "XP rewards saved!" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun seedBadges() {
        viewModelScope.launch {
            xpRepo.seedDefaultBadges()
                .onSuccess { _statusMessage.value = "Default achievement badges seeded!" }
                .onFailure { _statusMessage.value = it.message }
        }
    }
}
