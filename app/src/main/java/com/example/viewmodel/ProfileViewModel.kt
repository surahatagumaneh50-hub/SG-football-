package com.example.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.PlayerStatisticsDoc
import com.example.data.model.PlayerTransferDoc
import com.example.data.model.ProfileMediaDoc
import com.example.data.model.TeamPlayerLinkDoc
import com.example.data.model.TeamStatisticsDoc
import com.example.data.remote.ProfileRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Focused ViewModel managing the currently viewed Team Details / Player Details profile,
 * editing forms, Firebase Storage image uploads, squad links, and transfers.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val repo: ProfileRepository?,
    private val auth: FirebaseAuth?,
    val currentUserId: String?
) : ViewModel() {

    val isAdmin: Boolean = auth?.let { ProfileRepository.isPlatformAdminUser(it) } ?: false

    private val _selectedTeamId = MutableStateFlow<String?>(null)
    val selectedTeamId: StateFlow<String?> = _selectedTeamId.asStateFlow()

    private val _selectedPlayerId = MutableStateFlow<String?>(null)
    val selectedPlayerId: StateFlow<String?> = _selectedPlayerId.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _uploadingImage = MutableStateFlow(false)
    val uploadingImage: StateFlow<Boolean> = _uploadingImage.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private fun <T> Flow<T>.safe(tag: String, fallback: T): Flow<T> =
        catch { e ->
            if (e is CancellationException) throw e
            Log.w("ProfileVM", "Stream error ($tag)", e)
            emit(fallback)
        }

    val activeTeam: StateFlow<GlobalTeamDoc?> = _selectedTeamId
        .flatMapLatest { id ->
            if (repo != null && !currentUserId.isNullOrBlank() && !id.isNullOrBlank()) {
                repo.observeTeam(id).safe("team", null)
            } else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeTeamSquad: StateFlow<List<TeamPlayerLinkDoc>> = _selectedTeamId
        .flatMapLatest { id ->
            if (repo != null && !currentUserId.isNullOrBlank() && !id.isNullOrBlank()) {
                repo.observeTeamSquadLinks(id).safe("teamSquad", emptyList())
            } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeTeamStats: StateFlow<List<TeamStatisticsDoc>> = _selectedTeamId
        .flatMapLatest { id ->
            if (repo != null && !currentUserId.isNullOrBlank() && !id.isNullOrBlank()) {
                repo.observeTeamStatistics(id).safe("teamStats", emptyList())
            } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeTeamMedia: StateFlow<List<ProfileMediaDoc>> = _selectedTeamId
        .flatMapLatest { id ->
            if (repo != null && !currentUserId.isNullOrBlank() && !id.isNullOrBlank()) {
                repo.observeTeamMedia(id).safe("teamMedia", emptyList())
            } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activePlayer: StateFlow<GlobalPlayerDoc?> = _selectedPlayerId
        .flatMapLatest { id ->
            if (repo != null && !currentUserId.isNullOrBlank() && !id.isNullOrBlank()) {
                repo.observePlayer(id).safe("player", null)
            } else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activePlayerTeam: StateFlow<GlobalTeamDoc?> = activePlayer
        .flatMapLatest { p ->
            val tId = p?.teamId.orEmpty()
            if (repo != null && !currentUserId.isNullOrBlank() && tId.isNotBlank()) {
                repo.observeTeam(tId).safe("playerTeam", null)
            } else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activePlayerHistory: StateFlow<List<TeamPlayerLinkDoc>> = _selectedPlayerId
        .flatMapLatest { id ->
            if (repo != null && !currentUserId.isNullOrBlank() && !id.isNullOrBlank()) {
                repo.observePlayerTeamHistory(id).safe("playerHistory", emptyList())
            } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activePlayerTransfers: StateFlow<List<PlayerTransferDoc>> = _selectedPlayerId
        .flatMapLatest { id ->
            if (repo != null && !currentUserId.isNullOrBlank() && !id.isNullOrBlank()) {
                repo.observePlayerTransfers(id).safe("playerTransfers", emptyList())
            } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activePlayerStats: StateFlow<List<PlayerStatisticsDoc>> = _selectedPlayerId
        .flatMapLatest { id ->
            if (repo != null && !currentUserId.isNullOrBlank() && !id.isNullOrBlank()) {
                repo.observePlayerStatistics(id).safe("playerStats", emptyList())
            } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activePlayerMedia: StateFlow<List<ProfileMediaDoc>> = _selectedPlayerId
        .flatMapLatest { id ->
            if (repo != null && !currentUserId.isNullOrBlank() && !id.isNullOrBlank()) {
                repo.observePlayerMedia(id).safe("playerMedia", emptyList())
            } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectTeam(teamId: String) {
        _selectedTeamId.value = teamId
    }

    fun selectPlayer(playerId: String) {
        _selectedPlayerId.value = playerId
    }

    fun clearMessage() {
        _message.value = null
    }

    fun canEditActiveTeam(): Boolean =
        ProfileRepository.canEditTeam(activeTeam.value, currentUserId, isAdmin)

    fun canEditActivePlayer(): Boolean =
        ProfileRepository.canEditPlayer(activePlayer.value, activePlayerTeam.value, currentUserId, isAdmin)

    fun uploadImage(folder: String, entityId: String, uri: Uri, onUrl: (String) -> Unit) {
        val r = repo ?: run { _message.value = "Sign in to upload images."; return }
        viewModelScope.launch {
            _uploadingImage.value = true
            val res = r.uploadImage(folder, entityId, uri)
            _uploadingImage.value = false
            res.onSuccess { url ->
                onUrl(url)
                _message.value = "Image uploaded to Firebase Storage!"
            }.onFailure { err ->
                _message.value = "Storage upload failed (${err.localizedMessage ?: "check Storage rules"}). You can also paste an HTTPS image URL."
            }
        }
    }

    fun saveTeamChanges(teamId: String, updates: Map<String, Any>, onSuccess: () -> Unit) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.updateGlobalTeam(teamId, updates)
            _busy.value = false
            res.onSuccess {
                _message.value = "Team profile updated!"
                onSuccess()
            }.onFailure { _message.value = it.message ?: "Failed to save team changes" }
        }
    }

    fun toggleFollowTeam(team: GlobalTeamDoc) {
        val r = repo ?: run { _message.value = "Sign in to follow teams."; return }
        viewModelScope.launch {
            val res = r.toggleFollowTeam(team)
            res.onSuccess { following ->
                _message.value = if (following) "Following ${team.name}!" else "Unfollowed ${team.name}"
            }.onFailure { _message.value = it.message ?: "Could not update follow status" }
        }
    }

    fun savePlayerChanges(playerId: String, updates: Map<String, Any>, onSuccess: () -> Unit) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.updateGlobalPlayer(playerId, updates)
            _busy.value = false
            res.onSuccess {
                _message.value = "Player profile updated!"
                onSuccess()
            }.onFailure { _message.value = it.message ?: "Failed to save player changes" }
        }
    }

    fun createPlayerForTeam(
        team: GlobalTeamDoc,
        fullName: String,
        nationality: String,
        primaryPosition: String,
        secondaryPositions: List<String>,
        shirtNumber: Int,
        dob: String,
        heightCm: Int,
        preferredFoot: String,
        photoUrl: String,
        bio: String
    ) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.createGlobalPlayerForTeam(team, fullName, nationality, primaryPosition, secondaryPositions, shirtNumber, dob, heightCm, preferredFoot, photoUrl, bio)
            _busy.value = false
            _message.value = if (res.isSuccess) "Player registered to ${team.name}!" else res.exceptionOrNull()?.message ?: "Failed to register player"
        }
    }

    fun addExistingPlayerToTeam(team: GlobalTeamDoc, player: GlobalPlayerDoc, shirtNumber: Int, position: String) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.addExistingPlayerToTeam(team, player, shirtNumber, position)
            _busy.value = false
            _message.value = if (res.isSuccess) "Added ${player.fullName} to ${team.name}!" else res.exceptionOrNull()?.message ?: "Failed to add player"
        }
    }

    fun updateSquadMember(
        teamId: String,
        link: TeamPlayerLinkDoc,
        shirtNumber: Int,
        position: String,
        isCaptain: Boolean,
        isViceCaptain: Boolean
    ) {
        val r = repo ?: return
        viewModelScope.launch {
            val res = r.updateSquadMember(teamId, link, shirtNumber, position, isCaptain, isViceCaptain, activeTeamSquad.value)
            _message.value = if (res.isSuccess) "Squad member updated!" else res.exceptionOrNull()?.message ?: "Update failed"
        }
    }

    fun removePlayerFromTeam(link: TeamPlayerLinkDoc) {
        val r = repo ?: return
        viewModelScope.launch {
            val res = r.removePlayerFromTeam(link)
            _message.value = if (res.isSuccess) "Removed ${link.playerName} from squad (history preserved)" else res.exceptionOrNull()?.message ?: "Remove failed"
        }
    }

    fun transferPlayer(
        player: GlobalPlayerDoc,
        fromTeamId: String,
        fromTeamName: String,
        toTeam: GlobalTeamDoc,
        newShirtNumber: Int,
        season: String,
        transferType: String,
        feeLabel: String,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.transferPlayer(player, fromTeamId, fromTeamName, toTeam, newShirtNumber, season, transferType, feeLabel, notes)
            _busy.value = false
            res.onSuccess {
                _message.value = "Transferred ${player.fullName} to ${toTeam.name}!"
                onDone()
            }.onFailure { _message.value = it.message ?: "Transfer failed" }
        }
    }

    fun addTeamMedia(team: GlobalTeamDoc, title: String, desc: String, mediaType: String, category: String, url: String) {
        val r = repo ?: return
        viewModelScope.launch {
            val res = r.addMedia("teamMedia", team.id, title, desc, mediaType, category, url, team.managerUids)
            _message.value = if (res.isSuccess) "Media added to team gallery!" else res.exceptionOrNull()?.message ?: "Media upload failed"
        }
    }

    fun addPlayerMedia(player: GlobalPlayerDoc, title: String, desc: String, mediaType: String, category: String, url: String) {
        val r = repo ?: return
        viewModelScope.launch {
            val res = r.addMedia("playerMedia", player.id, title, desc, mediaType, category, url, listOfNotNull(player.ownerId.takeIf { it.isNotBlank() }))
            _message.value = if (res.isSuccess) "Media added to player gallery!" else res.exceptionOrNull()?.message ?: "Media upload failed"
        }
    }

    fun deleteMedia(collectionName: String, mediaId: String) {
        val r = repo ?: return
        viewModelScope.launch {
            val res = r.deleteMedia(collectionName, mediaId)
            _message.value = if (res.isSuccess) "Media removed" else res.exceptionOrNull()?.message ?: "Delete failed"
        }
    }
}
