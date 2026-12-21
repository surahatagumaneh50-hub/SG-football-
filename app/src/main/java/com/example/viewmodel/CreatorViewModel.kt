package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CreatorProfileDoc
import com.example.data.model.OrganizationCustomRoleDoc
import com.example.data.model.OrganizationDoc
import com.example.data.model.OrganizationInvitationDoc
import com.example.data.model.OrganizationMemberDoc
import com.example.data.remote.CreatorOrgRepository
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

@OptIn(ExperimentalCoroutinesApi::class)
class CreatorViewModel(
    private val repo: CreatorOrgRepository?,
    val currentUserId: String?,
    private val currentUserEmail: String = ""
) : ViewModel() {

    val isAuthenticated: Boolean = !currentUserId.isNullOrBlank() && repo != null

    private val _selectedOrgId = MutableStateFlow<String?>(null)
    val selectedOrgId: StateFlow<String?> = _selectedOrgId.asStateFlow()

    private val _publicOrgId = MutableStateFlow<String?>(null)
    val publicOrgId: StateFlow<String?> = _publicOrgId.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val creatorProfile: StateFlow<CreatorProfileDoc?> = if (isAuthenticated) {
        repo!!.observeMyCreatorProfile(currentUserId!!)
            .catch { e ->
                val fs = e.unwrapFs()
                if (fs == null && e is CancellationException) throw e
                Log.w(TAG, "creatorProfile error", fs ?: e)
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    } else MutableStateFlow(null)

    val myOrganizations: StateFlow<List<OrganizationDoc>> = if (isAuthenticated) {
        repo!!.observeMyOrganizations(currentUserId!!).safeList("myOrganizations")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else MutableStateFlow(emptyList())

    val publicOrganizations: StateFlow<List<OrganizationDoc>> = if (isAuthenticated) {
        repo!!.observePublicOrganizations().safeList("publicOrganizations")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else MutableStateFlow(emptyList())

    val activeOrganization: StateFlow<OrganizationDoc?> = combine(myOrganizations, _selectedOrgId, creatorProfile) { orgs, selectedId, cp ->
        orgs.firstOrNull { it.id == selectedId }
            ?: orgs.firstOrNull { it.id == cp?.defaultOrganizationId }
            ?: orgs.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activePublicOrg: StateFlow<OrganizationDoc?> = combine(publicOrganizations, myOrganizations, _publicOrgId) { pub, mine, id ->
        (mine + pub).firstOrNull { it.id == id } ?: pub.firstOrNull() ?: mine.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeOrgMembers: StateFlow<List<OrganizationMemberDoc>> = activeOrganization
        .flatMapLatest { org ->
            if (isAuthenticated && org != null && org.id.isNotBlank()) repo!!.observeOrgMembers(org.id).safeList("orgMembers")
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeOrgInvitations: StateFlow<List<OrganizationInvitationDoc>> = activeOrganization
        .flatMapLatest { org ->
            if (isAuthenticated && org != null && org.id.isNotBlank()) repo!!.observeOrgInvitations(org.id).safeList("orgInvitations")
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myIncomingInvitations: StateFlow<List<OrganizationInvitationDoc>> = if (isAuthenticated && currentUserEmail.isNotBlank()) {
        repo!!.observeMyIncomingInvitations(currentUserEmail).safeList("incomingInvites")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else MutableStateFlow(emptyList())

    val activeCustomRoles: StateFlow<List<OrganizationCustomRoleDoc>> = activeOrganization
        .flatMapLatest { org ->
            if (isAuthenticated && org != null && org.id.isNotBlank()) repo!!.observeCustomRoles(org.id).safeList("customRoles")
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun switchOrganization(orgId: String) {
        _selectedOrgId.value = orgId
    }

    fun openPublicOrganization(orgId: String) {
        _publicOrgId.value = orgId
    }

    fun clearMessage() {
        _message.value = null
    }

    fun registerCreatorAccount(
        fullName: String,
        creatorUsername: String,
        phone: String,
        country: String,
        city: String,
        orgName: String,
        orgUsername: String,
        orgType: String,
        logoUrl: String,
        coverImageUrl: String,
        orgEmail: String,
        contactPhone: String,
        website: String,
        description: String,
        federation: String,
        socialLinks: String,
        publicProfileEnabled: Boolean,
        showContactPublicly: Boolean,
        defaultVisibility: String,
        defaultLanguage: String,
        notifyGoals: Boolean,
        notifyMatches: Boolean,
        notifyInvites: Boolean,
        acceptedTerms: Boolean,
        onSuccess: (String) -> Unit
    ) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.registerCreatorAndOrganization(
                fullName, creatorUsername, phone, country, city,
                orgName, orgUsername, orgType, logoUrl, coverImageUrl,
                orgEmail, contactPhone, website, description, federation,
                socialLinks, publicProfileEnabled, showContactPublicly,
                defaultVisibility, defaultLanguage, notifyGoals, notifyMatches,
                notifyInvites, acceptedTerms
            )
            _busy.value = false
            res.onSuccess { newOrgId ->
                _selectedOrgId.value = newOrgId
                _message.value = "Creator Account created! Welcome to $orgName."
                onSuccess(newOrgId)
            }.onFailure {
                _message.value = it.message ?: "Could not create Creator Account"
            }
        }
    }

    fun createNewOrganization(name: String, slug: String, type: String, country: String, city: String, desc: String) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.createAdditionalOrganization(name, slug, type, country, city, desc)
            _busy.value = false
            res.onSuccess { id ->
                _selectedOrgId.value = id
                _message.value = "Organization $name created!"
            }.onFailure { _message.value = it.message ?: "Failed to create organization" }
        }
    }

    fun updateOrganization(orgId: String, updates: Map<String, Any>) {
        val r = repo ?: return
        viewModelScope.launch {
            val res = r.updateOrganizationDetails(orgId, updates)
            _message.value = if (res.isSuccess) "Organization updated!" else res.exceptionOrNull()?.message ?: "Update failed"
        }
    }

    fun requestVerification(orgId: String) {
        val r = repo ?: return
        viewModelScope.launch {
            val res = r.requestOrgVerification(orgId)
            _message.value = if (res.isSuccess) "Verification request sent to Super Admin!" else res.exceptionOrNull()?.message ?: "Request failed"
        }
    }

    fun toggleFollow(org: OrganizationDoc) {
        val r = repo ?: return
        viewModelScope.launch {
            val res = r.toggleFollowOrganization(org)
            res.onSuccess { followed ->
                _message.value = if (followed) "Following ${org.name}" else "Unfollowed ${org.name}"
            }.onFailure {
                _message.value = it.message ?: "Could not update follow status"
            }
        }
    }

    fun inviteMember(org: OrganizationDoc, email: String, role: String, permissions: List<String>, assignedTournamentIds: List<String>) {
        val r = repo ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = r.sendInvitation(org, email, role, permissions, assignedTournamentIds)
            _busy.value = false
            res.onSuccess { token ->
                _message.value = "Invitation sent (Token: ${token.take(8)}, expires in 7d)"
            }.onFailure { _message.value = it.message ?: "Invitation failed" }
        }
    }

    fun respondInvitation(invite: OrganizationInvitationDoc, accept: Boolean) {
        val r = repo ?: return
        viewModelScope.launch {
            val res = r.respondToInvitation(invite, accept)
            _message.value = if (res.isSuccess) {
                if (accept) "Joined ${invite.organizationName} as ${invite.role}!" else "Invitation declined."
            } else res.exceptionOrNull()?.message ?: "Action failed"
        }
    }

    fun createCustomRole(org: OrganizationDoc, name: String, desc: String, permissions: List<String>) {
        val r = repo ?: return
        viewModelScope.launch {
            val res = r.createCustomRole(org, name, desc, permissions)
            _message.value = if (res.isSuccess) "Custom role \"$name\" created!" else res.exceptionOrNull()?.message ?: "Failed"
        }
    }

    fun removeMember(orgId: String, member: OrganizationMemberDoc) {
        val r = repo ?: return
        viewModelScope.launch {
            val res = r.removeMember(orgId, member)
            _message.value = if (res.isSuccess) "Removed ${member.displayName}" else res.exceptionOrNull()?.message ?: "Remove failed"
        }
    }

    fun transferOwnership(org: OrganizationDoc, newOwnerUid: String) {
        val r = repo ?: return
        viewModelScope.launch {
            val res = r.transferOwnership(org, newOwnerUid)
            _message.value = if (res.isSuccess) "Ownership transferred securely!" else res.exceptionOrNull()?.message ?: "Transfer failed"
        }
    }

    private fun <T> Flow<List<T>>.safeList(label: String): Flow<List<T>> = this.catch { e ->
        val fs = e.unwrapFs()
        if (fs == null && e is CancellationException) throw e
        Log.w(TAG, "Error observing $label", fs ?: e)
        emit(emptyList())
    }

    private fun Throwable.unwrapFs(): FirebaseFirestoreException? =
        generateSequence(this) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()

    private companion object {
        const val TAG = "CreatorVM"
    }
}
