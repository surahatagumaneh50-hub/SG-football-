package com.example.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CountryDoc
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.UserPreferencesDoc
import com.example.data.remote.AdminPlayerDraft
import com.example.data.remote.AdminTeamDraft
import com.example.data.remote.CountryDraft
import com.example.data.remote.OnboardingRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Shared ViewModel managing:
 * - First-time onboarding state & saved `/userPreferences/{uid}`
 * - Active `/countries` for user onboarding & personalization
 * - Admin `/countries`, `/teams`, and `/players` database management
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModel(
    private val repo: OnboardingRepository?,
    private val currentUserId: String?
) : ViewModel() {

    private val isSignedIn: Boolean = !currentUserId.isNullOrBlank() && repo != null

    private val _prefsLoaded = MutableStateFlow(!isSignedIn)
    val prefsLoaded: StateFlow<Boolean> = _prefsLoaded.asStateFlow()

    private val _adminEnabled = MutableStateFlow(false)

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _uploadingAsset = MutableStateFlow(false)
    val uploadingAsset: StateFlow<Boolean> = _uploadingAsset.asStateFlow()

    private val _snackbar = MutableStateFlow<String?>(null)
    val snackbar: StateFlow<String?> = _snackbar.asStateFlow()

    val userPreferences: StateFlow<UserPreferencesDoc?> = if (isSignedIn) {
        repo!!.observeUserPreferences(currentUserId!!)
            .onEach { _prefsLoaded.value = true }
            .catch { error ->
                val fs = error.unwrapFsError()
                if (fs == null && error is CancellationException) throw error
                Log.w(TAG, "userPreferences stream error", fs ?: error)
                _prefsLoaded.value = true
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    } else {
        MutableStateFlow(null)
    }

    val activeCountries: StateFlow<List<CountryDoc>> = if (isSignedIn) {
        repo!!.observeActiveCountries()
            .catch { error ->
                val fs = error.unwrapFsError()
                if (fs == null && error is CancellationException) throw error
                Log.w(TAG, "activeCountries stream error", fs ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    val adminCountries: StateFlow<List<CountryDoc>> = _adminEnabled
        .flatMapLatest { enabled ->
            if (isSignedIn && enabled) {
                repo!!.observeAllCountriesAdmin()
                    .catch { error ->
                        val fs = error.unwrapFsError()
                        if (fs == null && error is CancellationException) throw error
                        Log.w(TAG, "adminCountries stream error", fs ?: error)
                        emit(emptyList())
                    }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setAdminAccess(authorized: Boolean) {
        _adminEnabled.value = authorized
    }

    fun clearSnackbar() {
        _snackbar.value = null
    }

    fun postMessage(msg: String) {
        _snackbar.value = msg
    }

    // --- User Onboarding & Preferences Actions ---
    fun completeOnboarding(
        countryIds: List<String>,
        teamIds: List<String>,
        playerIds: List<String>,
        onSuccess: () -> Unit = {}
    ) {
        val uid = currentUserId ?: run {
            _snackbar.value = "Sign in to save your favourites."
            onSuccess()
            return
        }
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.saveUserPreferences(
                userId = uid,
                favoriteCountryIds = countryIds.distinct().take(UserPreferencesDoc.MAX_FAVORITE_COUNTRIES),
                favoriteTeamIds = teamIds.distinct(),
                favoritePlayerIds = playerIds.distinct(),
                onboardingCompleted = true,
                onboardingSkipped = false,
                onboardingStep = 4
            )
            _busy.value = false
            res.onSuccess {
                _snackbar.value = "SG Football personalised for you!"
                onSuccess()
            }.onFailure { err ->
                _snackbar.value = err.message ?: "Failed to save preferences."
            }
        }
    }

    fun skipOnboarding(
        currentCountryIds: List<String>,
        currentTeamIds: List<String>,
        currentPlayerIds: List<String>,
        step: Int,
        onDone: () -> Unit = {}
    ) {
        val uid = currentUserId ?: run {
            onDone()
            return
        }
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.saveUserPreferences(
                userId = uid,
                favoriteCountryIds = currentCountryIds.distinct().take(UserPreferencesDoc.MAX_FAVORITE_COUNTRIES),
                favoriteTeamIds = currentTeamIds.distinct(),
                favoritePlayerIds = currentPlayerIds.distinct(),
                onboardingCompleted = false,
                onboardingSkipped = true,
                onboardingStep = step.coerceIn(0, 3)
            )
            _busy.value = false
            res.onFailure { err ->
                _snackbar.value = err.message ?: "Could not save skip state."
            }
            onDone()
        }
    }

    fun resetOnboarding(onDone: () -> Unit = {}) {
        val uid = currentUserId ?: return
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.resetUserPreferences(uid)
            _busy.value = false
            res.onSuccess {
                _snackbar.value = "Football preferences reset."
                onDone()
            }.onFailure { err ->
                _snackbar.value = err.message ?: "Could not reset preferences."
            }
        }
    }

    // --- Admin Football Database Actions ---
    fun uploadAsset(folder: String, entityId: String, uri: Uri, onUrl: (String) -> Unit) {
        val r = repo ?: return
        viewModelScope.launch {
            _uploadingAsset.value = true
            val res = r.uploadAsset(folder, entityId, uri)
            _uploadingAsset.value = false
            res.onSuccess { url ->
                _snackbar.value = "Image uploaded!"
                onUrl(url)
            }.onFailure { err ->
                _snackbar.value = "Upload failed: ${err.message ?: "Check Firebase Storage setup."}"
            }
        }
    }

    fun saveCountry(draft: CountryDraft, onSaved: () -> Unit = {}) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.saveCountry(draft, adminCountries.value)
            _busy.value = false
            res.onSuccess {
                _snackbar.value = if (draft.id.isBlank()) "Country added: ${draft.name}" else "Country updated: ${draft.name}"
                onSaved()
            }.onFailure { err ->
                _snackbar.value = err.message ?: "Failed to save country."
            }
        }
    }

    fun setCountryStatus(country: CountryDoc, status: String) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.setCountryStatus(country, status)
            _busy.value = false
            res.onSuccess {
                _snackbar.value = "${country.name} marked $status."
            }.onFailure { err ->
                _snackbar.value = err.message ?: "Failed to update country status."
            }
        }
    }

    fun deleteCountry(
        country: CountryDoc,
        globalTeams: List<GlobalTeamDoc>,
        globalPlayers: List<GlobalPlayerDoc>
    ) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.deleteCountrySafe(country, globalTeams, globalPlayers)
            _busy.value = false
            res.onSuccess {
                _snackbar.value = "Deleted ${country.name}."
            }.onFailure { err ->
                _snackbar.value = err.message ?: "Cannot delete country."
            }
        }
    }

    fun saveTeam(draft: AdminTeamDraft, existingTeams: List<GlobalTeamDoc>, onSaved: () -> Unit = {}) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.saveGlobalTeamAdmin(draft, existingTeams)
            _busy.value = false
            res.onSuccess {
                _snackbar.value = if (draft.id.isBlank()) "Team created: ${draft.name}" else "Team updated: ${draft.name}"
                onSaved()
            }.onFailure { err ->
                _snackbar.value = err.message ?: "Failed to save team."
            }
        }
    }

    fun setTeamStatus(team: GlobalTeamDoc, status: String) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.setTeamStatus(team, status)
            _busy.value = false
            res.onSuccess {
                _snackbar.value = "${team.name} marked $status."
            }.onFailure { err ->
                _snackbar.value = err.message ?: "Failed to update team status."
            }
        }
    }

    fun savePlayer(draft: AdminPlayerDraft, existingPlayer: GlobalPlayerDoc?, onSaved: () -> Unit = {}) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.saveGlobalPlayerAdmin(draft, existingPlayer)
            _busy.value = false
            res.onSuccess {
                _snackbar.value = if (existingPlayer == null) "Player registered: ${draft.fullName}" else "Player updated: ${draft.fullName}"
                onSaved()
            }.onFailure { err ->
                _snackbar.value = err.message ?: "Failed to save player."
            }
        }
    }

    fun setPlayerStatus(player: GlobalPlayerDoc, status: String) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.setPlayerStatus(player, status)
            _busy.value = false
            res.onSuccess {
                _snackbar.value = "${player.fullName} marked $status."
            }.onFailure { err ->
                _snackbar.value = err.message ?: "Failed to update player status."
            }
        }
    }

    private fun Throwable.unwrapFsError(): FirebaseFirestoreException? =
        generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "OnboardingViewModel"
    }
}
