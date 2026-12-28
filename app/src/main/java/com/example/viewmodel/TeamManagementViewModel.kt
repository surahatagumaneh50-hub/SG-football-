package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.model.ActivityLogDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.OrgMediaDoc
import com.example.data.model.OrganizationCustomRoleDoc
import com.example.data.model.OrganizationDoc
import com.example.data.model.RegistrationRequestStatus
import com.example.data.model.TeamInvitationDoc
import com.example.data.model.TeamManagementRole
import com.example.data.model.TeamMemberDoc
import com.example.data.model.TeamNewsDoc
import com.example.data.model.TeamNewsStatus
import com.example.data.model.TeamOwnershipDoc
import com.example.data.model.TeamPermissions
import com.example.data.model.TeamRegistrationRequestDoc
import com.example.data.model.TeamSecurityCodeDoc
import com.example.data.model.TournamentDoc
import com.example.data.remote.GeneratedSecurityCodeResult
import com.example.data.remote.TeamManagementRepository
import com.example.data.remote.UserSearchResult
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class TeamManagementViewModel(application: Application) : AndroidViewModel(application) {
    private val db: FirebaseFirestore =
        FirebaseFirestore.getInstance(application.getString(R.string.firestore_database_id))
    private val repo = TeamManagementRepository(db)
    private val auth = Firebase.auth

    val currentUserId: String? get() = auth.currentUser?.uid
    val currentUserEmail: String? get() = auth.currentUser?.email

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _myTeamMemberships = MutableStateFlow<List<TeamMemberDoc>>(emptyList())
    val myTeamMemberships: StateFlow<List<TeamMemberDoc>> = _myTeamMemberships.asStateFlow()

    private val _incomingInvites = MutableStateFlow<List<TeamInvitationDoc>>(emptyList())
    val incomingInvites: StateFlow<List<TeamInvitationDoc>> = _incomingInvites.asStateFlow()

    private val _activeTeamId = MutableStateFlow("")
    val activeTeamId: StateFlow<String> = _activeTeamId.asStateFlow()

    private val _teamMembers = MutableStateFlow<List<TeamMemberDoc>>(emptyList())
    val teamMembers: StateFlow<List<TeamMemberDoc>> = _teamMembers.asStateFlow()

    private val _teamInvitations = MutableStateFlow<List<TeamInvitationDoc>>(emptyList())
    val teamInvitations: StateFlow<List<TeamInvitationDoc>> = _teamInvitations.asStateFlow()

    private val _teamSecurityCodes = MutableStateFlow<List<TeamSecurityCodeDoc>>(emptyList())
    val teamSecurityCodes: StateFlow<List<TeamSecurityCodeDoc>> = _teamSecurityCodes.asStateFlow()

    private val _teamRequests = MutableStateFlow<List<TeamRegistrationRequestDoc>>(emptyList())
    val teamRequests: StateFlow<List<TeamRegistrationRequestDoc>> = _teamRequests.asStateFlow()

    private val _teamNews = MutableStateFlow<List<TeamNewsDoc>>(emptyList())
    val teamNews: StateFlow<List<TeamNewsDoc>> = _teamNews.asStateFlow()

    private val _teamActivityLogs = MutableStateFlow<List<ActivityLogDoc>>(emptyList())
    val teamActivityLogs: StateFlow<List<ActivityLogDoc>> = _teamActivityLogs.asStateFlow()

    private val _orgRegistrationRequests = MutableStateFlow<List<TeamRegistrationRequestDoc>>(emptyList())
    val orgRegistrationRequests: StateFlow<List<TeamRegistrationRequestDoc>> = _orgRegistrationRequests.asStateFlow()

    private val _orgMedia = MutableStateFlow<List<OrgMediaDoc>>(emptyList())
    val orgMedia: StateFlow<List<OrgMediaDoc>> = _orgMedia.asStateFlow()

    private val _userSearchResults = MutableStateFlow<List<UserSearchResult>>(emptyList())
    val userSearchResults: StateFlow<List<UserSearchResult>> = _userSearchResults.asStateFlow()

    private val _lastGeneratedCode = MutableStateFlow<GeneratedSecurityCodeResult?>(null)
    val lastGeneratedCode: StateFlow<GeneratedSecurityCodeResult?> = _lastGeneratedCode.asStateFlow()

    // Admin global views
    private val _adminOwnerships = MutableStateFlow<List<TeamOwnershipDoc>>(emptyList())
    val adminOwnerships: StateFlow<List<TeamOwnershipDoc>> = _adminOwnerships.asStateFlow()

    private val _adminSecurityCodes = MutableStateFlow<List<TeamSecurityCodeDoc>>(emptyList())
    val adminSecurityCodes: StateFlow<List<TeamSecurityCodeDoc>> = _adminSecurityCodes.asStateFlow()

    private val _adminRegistrationRequests = MutableStateFlow<List<TeamRegistrationRequestDoc>>(emptyList())
    val adminRegistrationRequests: StateFlow<List<TeamRegistrationRequestDoc>> = _adminRegistrationRequests.asStateFlow()

    private val _adminActivityLogs = MutableStateFlow<List<ActivityLogDoc>>(emptyList())
    val adminActivityLogs: StateFlow<List<ActivityLogDoc>> = _adminActivityLogs.asStateFlow()

    private var userJobs = mutableListOf<Job>()
    private var teamJobs = mutableListOf<Job>()
    private var orgJobs = mutableListOf<Job>()
    private var adminJobs = mutableListOf<Job>()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun dismissGeneratedCode() {
        _lastGeneratedCode.value = null
    }

    fun bindCurrentUser() {
        userJobs.forEach { it.cancel() }
        userJobs.clear()
        val uid = currentUserId ?: return
        val email = currentUserEmail.orEmpty()
        userJobs += viewModelScope.launch {
            repo.observeMyTeamMemberships(uid).catch { }.collect { _myTeamMemberships.value = it }
        }
        if (email.isNotBlank()) {
            userJobs += viewModelScope.launch {
                repo.observeMyIncomingTeamInvitations(email).catch { }.collect { _incomingInvites.value = it }
            }
        }
    }

    fun openTeamDashboard(team: GlobalTeamDoc, isPlatformAdmin: Boolean = false) {
        _activeTeamId.value = team.id
        teamJobs.forEach { it.cancel() }
        teamJobs.clear()
        val canManage = isPlatformAdmin || canManageTeam(team)
        teamJobs += viewModelScope.launch {
            repo.observeTeamNews(team.id, includeDrafts = canManage).catch { }.collect { _teamNews.value = it }
        }
        if (!canManage) return
        teamJobs += viewModelScope.launch {
            repo.observeTeamMembers(team.id).catch { }.collect { _teamMembers.value = it }
        }
        teamJobs += viewModelScope.launch {
            repo.observeTeamInvitations(team.id).catch { }.collect { _teamInvitations.value = it }
        }
        teamJobs += viewModelScope.launch {
            repo.observeTeamSecurityCodes(team.id).catch { }.collect { _teamSecurityCodes.value = it }
        }
        teamJobs += viewModelScope.launch {
            repo.observeTeamRegistrationRequests(team.id).catch { }.collect { _teamRequests.value = it }
        }
        teamJobs += viewModelScope.launch {
            repo.observeTeamActivityLogs(team.id).catch { }.collect { _teamActivityLogs.value = it }
        }
    }

    fun bindOrganization(orgId: String) {
        orgJobs.forEach { it.cancel() }
        orgJobs.clear()
        if (orgId.isBlank()) return
        orgJobs += viewModelScope.launch {
            repo.observeOrgRegistrationRequests(orgId).catch { }.collect { _orgRegistrationRequests.value = it }
        }
        orgJobs += viewModelScope.launch {
            repo.observeOrgMedia(orgId).catch { }.collect { _orgMedia.value = it }
        }
    }

    fun bindAdminStreams() {
        adminJobs.forEach { it.cancel() }
        adminJobs.clear()
        adminJobs += viewModelScope.launch {
            repo.observeAllAdminOwnerships().catch { }.collect { _adminOwnerships.value = it }
        }
        adminJobs += viewModelScope.launch {
            repo.observeAllAdminSecurityCodes().catch { }.collect { _adminSecurityCodes.value = it }
        }
        adminJobs += viewModelScope.launch {
            repo.observeAllAdminRegistrationRequests().catch { }.collect { _adminRegistrationRequests.value = it }
        }
        adminJobs += viewModelScope.launch {
            repo.observeRecentActivityLogs().catch { }.collect { _adminActivityLogs.value = it }
        }
    }

    fun canManageTeam(team: GlobalTeamDoc, isPlatformAdmin: Boolean = false): Boolean {
        val uid = currentUserId ?: return false
        return isPlatformAdmin ||
            team.ownerId == uid ||
            team.managerUid == uid ||
            uid in team.managerUids ||
            _myTeamMemberships.value.any { it.teamId == team.id && it.status == "ACTIVE" }
    }

    fun effectiveTeamPermissions(team: GlobalTeamDoc, isPlatformAdmin: Boolean = false): Set<String> {
        val uid = currentUserId ?: return emptySet()
        if (isPlatformAdmin || team.ownerId == uid) return TeamPermissions.ALL.toSet()
        val mem = _myTeamMemberships.value.firstOrNull { it.teamId == team.id && it.status == "ACTIVE" }
            ?: return if (uid in team.managerUids || team.managerUid == uid) {
                TeamManagementRole.TEAM_ADMIN.defaultPermissions.toSet()
            } else emptySet()
        return mem.permissions.toSet()
    }

    fun searchUsers(query: String) {
        viewModelScope.launch {
            if (query.trim().length < 2) {
                _userSearchResults.value = emptyList()
                return@launch
            }
            repo.searchExistingUsers(query)
                .onSuccess { _userSearchResults.value = it }
                .onFailure { _statusMessage.value = it.message ?: "User search failed" }
        }
    }

    fun updateGovernanceSettings(team: GlobalTeamDoc, policy: String, requireNewsApproval: Boolean, orgId: String) =
        launchTask("Team settings updated") {
            repo.updateTeamGovernanceSettings(team, policy, requireNewsApproval, orgId)
        }

    fun transferOwnership(team: GlobalTeamDoc, newOwnerUid: String, name: String, email: String, reason: String) =
        launchTask("Ownership transferred to $name") {
            repo.transferTeamOwnership(team, newOwnerUid, name, email, reason)
        }

    fun setOwnershipDispute(teamId: String, teamName: String, status: String, notes: String) =
        launchTask("Dispute status updated") {
            repo.setTeamOwnershipDispute(teamId, teamName, status, notes)
        }

    fun sendTeamInvite(
        team: GlobalTeamDoc,
        email: String,
        inviteeUid: String,
        username: String,
        inviteType: String,
        role: TeamManagementRole,
        permissions: List<String>,
        expiryDays: Int = 7
    ) = viewModelScope.launch {
        _isBusy.value = true
        try {
            repo.sendTeamInvitation(team, email, inviteeUid, username, inviteType, role, permissions, expiryDays)
                .onSuccess { _statusMessage.value = "Invitation sent (expires in ${expiryDays}d)" }
                .onFailure { _statusMessage.value = it.message ?: "Failed to send invite" }
        } catch (e: CancellationException) {
            throw e
        } finally {
            _isBusy.value = false
        }
    }

    fun respondToInvite(invite: TeamInvitationDoc, accept: Boolean) =
        launchTask(if (accept) "Joined ${invite.teamName} as ${invite.role}" else "Invitation declined") {
            repo.respondToTeamInvitation(invite, accept)
        }

    fun revokeInvite(invite: TeamInvitationDoc) =
        launchTask("Invitation revoked") { repo.revokeTeamInvitation(invite) }

    fun updateMemberRole(member: TeamMemberDoc, role: TeamManagementRole, perms: List<String>, sensitive: Boolean) =
        launchTask("Updated ${member.displayName} role") {
            repo.updateTeamMemberRole(member, role, perms, sensitive)
        }

    fun revokeMember(member: TeamMemberDoc) =
        launchTask("Revoked ${member.displayName}'s team access immediately") {
            repo.revokeTeamMember(member)
        }

    fun generateSecurityCode(team: GlobalTeamDoc, label: String, maxUses: Int, expiryDays: Int) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repo.generateSecurityCode(team, label, maxUses, expiryDays)
                    .onSuccess {
                        _lastGeneratedCode.value = it
                        _statusMessage.value = "Security code created (copy now — shown once only)"
                    }
                    .onFailure { _statusMessage.value = it.message ?: "Failed to generate code" }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun revokeSecurityCode(code: TeamSecurityCodeDoc, reason: String) =
        launchTask("Security code ****${code.codeHintLast4} revoked") {
            repo.revokeSecurityCode(code, reason)
        }

    fun submitRegistrationRequest(
        tournament: TournamentDoc,
        team: GlobalTeamDoc,
        orgName: String,
        message: String,
        code: String,
        onSuccess: () -> Unit = {}
    ) = viewModelScope.launch {
        _isBusy.value = true
        try {
            repo.submitTeamRegistrationRequest(tournament, team, orgName, message, code)
                .onSuccess {
                    _statusMessage.value = "Registration request sent to ${team.name}'s owner"
                    onSuccess()
                }
                .onFailure { _statusMessage.value = it.message ?: "Request failed" }
        } catch (e: CancellationException) {
            throw e
        } finally {
            _isBusy.value = false
        }
    }

    fun decideRegistration(req: TeamRegistrationRequestDoc, decision: RegistrationRequestStatus, reason: String) =
        launchTask("Registration ${decision.label.lowercase()}") {
            repo.decideRegistrationRequest(req, decision, reason)
        }

    fun saveTeamNews(
        team: GlobalTeamDoc,
        title: String,
        summary: String,
        body: String,
        category: String,
        coverUrl: String,
        status: TeamNewsStatus
    ) = viewModelScope.launch {
        _isBusy.value = true
        try {
            repo.saveTeamNews(team, title, summary, body, category, coverUrl, status)
                .onSuccess { _statusMessage.value = "Team news saved" }
                .onFailure { _statusMessage.value = it.message ?: "Failed to save news" }
        } catch (e: CancellationException) {
            throw e
        } finally {
            _isBusy.value = false
        }
    }

    fun setTeamNewsStatus(news: TeamNewsDoc, status: TeamNewsStatus) =
        launchTask("News status updated to ${status.label}") {
            repo.setTeamNewsStatus(news, status)
        }

    fun deleteTeamNews(news: TeamNewsDoc) =
        launchTask("News deleted") { repo.deleteTeamNews(news) }

    fun saveScopedCustomRole(
        org: OrganizationDoc,
        name: String,
        desc: String,
        iconName: String,
        colorHex: String,
        scopeType: String,
        scopedTeamIds: List<String>,
        scopedTournamentIds: List<String>,
        scopedDept: String,
        perms: List<String>
    ) = launchTask("Custom role \"$name\" created") {
        repo.saveScopedCustomRole(org, name, desc, iconName, colorHex, scopeType, scopedTeamIds, scopedTournamentIds, scopedDept, perms)
    }

    fun deleteCustomRole(role: OrganizationCustomRoleDoc) =
        launchTask("Deleted custom role \"${role.name}\"") { repo.deleteCustomRole(role) }

    fun addOrgMedia(org: OrganizationDoc, title: String, desc: String, type: String, cat: String, url: String) =
        launchTask("Organisation media added") { repo.addOrgMedia(org, title, desc, type, cat, url) }

    private fun launchTask(successMsg: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                block()
                    .onSuccess { _statusMessage.value = successMsg }
                    .onFailure { _statusMessage.value = it.message ?: "Operation failed" }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }
}
