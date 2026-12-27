package com.example.data.remote

import android.net.Uri
import com.example.data.model.CountryDoc
import com.example.data.model.DetailedPosition
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.ProfileHelpers
import com.example.data.model.TeamType
import com.example.data.model.UserPreferencesDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CountryDraft(
    val id: String = "",
    val name: String,
    val officialName: String = "",
    val countryCode: String,
    val fifaCode: String = "",
    val flagUrl: String = "",
    val associationLogoUrl: String = "",
    val status: String = "ACTIVE"
)

data class AdminTeamDraft(
    val id: String = "",
    val name: String,
    val shortName: String = "",
    val nickname: String = "",
    val countryId: String = "",
    val countryName: String = "",
    val teamType: String = TeamType.CLUB.name,
    val category: String = "SENIOR",
    val logoUrl: String = "",
    val coverUrl: String = "",
    val stadium: String = "",
    val city: String = "",
    val foundedYear: Int = 0,
    val primaryColorHex: String = "#00A8FF",
    val secondaryColorHex: String = "#FFFFFF",
    val status: String = "ACTIVE",
    val verified: Boolean = true
)

data class AdminPlayerDraft(
    val id: String = "",
    val fullName: String,
    val photoUrl: String = "",
    val nationalityCountryId: String = "",
    val nationalityName: String = "",
    val currentTeamId: String = "",
    val currentTeamName: String = "",
    val shirtNumber: Int = 10,
    val primaryPosition: String = "CM",
    val secondaryPosition: String = "",
    val dateOfBirth: String = "",
    val biography: String = "",
    val status: String = "ACTIVE"
)

/**
 * Single repository backing:
 * - First-time user onboarding & preferences (`/userPreferences/{uid}`)
 * - Global Countries registry (`/countries/{countryId}`)
 * - Super Admin Football Database operations on existing `/teams` and `/players` registries
 *   (no duplicate team or player databases).
 */
class OnboardingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val storage: FirebaseStorage = Firebase.storage
) {
    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in to access SG Football preferences.")

    private fun actorName(): String =
        auth.currentUser?.displayName?.trim()?.ifBlank { "Super Admin" }?.take(80) ?: "Super Admin"

    private fun actorEmail(): String =
        auth.currentUser?.email?.trim()?.take(160).orEmpty()

    private fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun sanitizeDocId(raw: String, fallback: String): String =
        raw.trim()
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(64)
            .ifBlank { fallback }

    private fun <T> Flow<T>.safeCatch(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val fs = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fs == null && error is CancellationException) throw error
            val toLog = fs ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Countries Observation ---
    /** Query explicitly filters status == ACTIVE so Firestore security rules permit normal user reads. */
    fun observeActiveCountries(): Flow<List<CountryDoc>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("countries")
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CountryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase(Locale.US) }
                }
                .safeCatch(uid, OperationType.LIST, "countries")
        )
    }

    /** Unrestricted country list for authorized Super Admin / Database Managers. */
    fun observeAllCountriesAdmin(): Flow<List<CountryDoc>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("countries")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CountryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase(Locale.US) }
                }
                .safeCatch(uid, OperationType.LIST, "countries")
        )
    }

    // --- User Preferences Observation & Save ---
    fun observeUserPreferences(userId: String): Flow<UserPreferencesDoc?> = flow {
        val uid = requireUid()
        require(uid == userId) { "Cannot read another user's preferences." }
        emitAll(
            db.collection("userPreferences").document(userId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserPreferencesDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .safeCatch(uid, OperationType.GET, "userPreferences/$userId")
        )
    }

    suspend fun saveUserPreferences(
        userId: String,
        favoriteCountryIds: List<String>,
        favoriteTeamIds: List<String>,
        favoritePlayerIds: List<String>,
        onboardingCompleted: Boolean,
        onboardingSkipped: Boolean = false,
        onboardingStep: Int = 0
    ): Result<Unit> {
        val path = "userPreferences/$userId"
        return try {
            val uid = requireUid()
            require(uid == userId) { "You can only update your own preferences." }
            val cleanCountries = favoriteCountryIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            require(cleanCountries.size <= UserPreferencesDoc.MAX_FAVORITE_COUNTRIES) {
                "You can select a maximum of ${UserPreferencesDoc.MAX_FAVORITE_COUNTRIES} countries."
            }
            val cleanTeams = favoriteTeamIds.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(100)
            val cleanPlayers = favoritePlayerIds.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(200)

            val payload = mapOf(
                "userId" to uid,
                "favoriteCountryIds" to cleanCountries,
                "favoriteTeamIds" to cleanTeams,
                "favoritePlayerIds" to cleanPlayers,
                "onboardingCompleted" to onboardingCompleted,
                "onboardingSkipped" to onboardingSkipped,
                "onboardingStep" to onboardingStep.coerceIn(0, 4),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("userPreferences").document(uid).set(payload).await()

            // Keep existing users/{uid} favorites lists softly in sync if profile doc already exists
            runCatching {
                val userDoc = db.collection("users").document(uid)
                val snap = userDoc.get().await()
                if (snap.exists()) {
                    userDoc.update(
                        mapOf(
                            "favoriteTeams" to cleanTeams.take(30),
                            "favoritePlayers" to cleanPlayers.take(30),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resetUserPreferences(userId: String): Result<Unit> =
        saveUserPreferences(
            userId = userId,
            favoriteCountryIds = emptyList(),
            favoriteTeamIds = emptyList(),
            favoritePlayerIds = emptyList(),
            onboardingCompleted = false,
            onboardingSkipped = false,
            onboardingStep = 0
        )

    // --- Firebase Storage Uploads ---
    suspend fun uploadAsset(folder: String, entityId: String, localUri: Uri): Result<String> {
        return try {
            requireUid()
            val safeFolder = folder.replace(Regex("[^a-zA-Z0-9_/-]"), "").ifBlank { "database" }
            val safeId = entityId.replace(Regex("[^a-zA-Z0-9_-]"), "").ifBlank { "asset" }
            val ref = storage.reference.child("sg_football/$safeFolder/${safeId}_${System.currentTimeMillis()}.jpg")
            ref.putFile(localUri).await()
            val url = ref.downloadUrl.await().toString()
            Result.success(url)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Admin Countries CRUD ---
    suspend fun saveCountry(draft: CountryDraft, existingCountries: List<CountryDoc>): Result<String> {
        val cleanName = draft.name.trim()
        val cleanCode = draft.countryCode.trim().uppercase(Locale.US)
        val cleanFifa = draft.fifaCode.trim().uppercase(Locale.US)
        val cleanFlag = draft.flagUrl.trim()
        val cleanAssoc = draft.associationLogoUrl.trim()
        val safeStatus = if (draft.status.equals("INACTIVE", ignoreCase = true)) "INACTIVE" else "ACTIVE"
        return try {
            val uid = requireUid()
            require(cleanName.length in 2..80) { "Country name must be 2–80 characters." }
            require(cleanCode.length in 2..4) { "Country code must be 2–4 characters (e.g. ES, GM)." }
            require(cleanFifa.length <= 4) { "FIFA code must be at most 4 characters." }
            require(cleanFlag.isBlank() || ProfileHelpers.isValidHttpsUrl(cleanFlag)) {
                "Flag URL must start with https:// or be blank."
            }
            require(cleanAssoc.isBlank() || ProfileHelpers.isValidHttpsUrl(cleanAssoc)) {
                "Association logo URL must start with https:// or be blank."
            }

            val isEdit = draft.id.isNotBlank()
            val duplicate = existingCountries.any {
                it.effectiveId != draft.id &&
                    (it.name.equals(cleanName, ignoreCase = true) ||
                        it.countryCode.equals(cleanCode, ignoreCase = true))
            }
            require(!duplicate) { "A country named $cleanName or code $cleanCode already exists." }

            val docId = if (isEdit) draft.id else sanitizeDocId(cleanCode, sanitizeDocId(cleanName, "country"))
            val ref = db.collection("countries").document(docId)
            if (isEdit) {
                ref.update(
                    mapOf(
                        "countryId" to docId,
                        "name" to cleanName,
                        "officialName" to draft.officialName.trim().take(120),
                        "countryCode" to cleanCode,
                        "fifaCode" to cleanFifa,
                        "flagUrl" to cleanFlag.take(600),
                        "associationLogoUrl" to cleanAssoc.take(600),
                        "status" to safeStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                writeAudit("COUNTRY_UPDATED", "COUNTRY", docId, "", "$cleanName ($safeStatus)", "Updated country record")
            } else {
                val existingSnap = ref.get().await()
                if (existingSnap.exists()) {
                    return Result.failure(IllegalStateException("Country code $cleanCode already exists in the database."))
                }
                ref.set(
                    mapOf(
                        "countryId" to docId,
                        "name" to cleanName,
                        "officialName" to draft.officialName.trim().take(120),
                        "countryCode" to cleanCode,
                        "fifaCode" to cleanFifa,
                        "flagUrl" to cleanFlag.take(600),
                        "associationLogoUrl" to cleanAssoc.take(600),
                        "status" to safeStatus,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                writeAudit("COUNTRY_ADDED", "COUNTRY", docId, "", "$cleanName ($cleanCode)", "Added country to Football Database")
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "countries")
            Result.failure(e)
        }
    }

    suspend fun setCountryStatus(country: CountryDoc, newStatus: String): Result<Unit> {
        val safeStatus = if (newStatus.equals("ACTIVE", ignoreCase = true)) "ACTIVE" else "INACTIVE"
        val docId = country.effectiveId
        return try {
            requireUid()
            db.collection("countries").document(docId).update(
                mapOf(
                    "status" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAudit(
                if (safeStatus == "ACTIVE") "COUNTRY_ACTIVATED" else "COUNTRY_DEACTIVATED",
                "COUNTRY",
                docId,
                country.status,
                safeStatus,
                "Updated status for ${country.name}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "countries/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteCountrySafe(
        country: CountryDoc,
        globalTeams: List<GlobalTeamDoc>,
        globalPlayers: List<GlobalPlayerDoc>
    ): Result<Unit> {
        val docId = country.effectiveId
        return try {
            requireUid()
            val teamRefs = globalTeams.count {
                it.countryId == docId || it.country.equals(country.name, ignoreCase = true)
            }
            val playerRefs = globalPlayers.count {
                it.nationalityCountryId == docId || it.nationality.equals(country.name, ignoreCase = true)
            }
            if (teamRefs > 0 || playerRefs > 0) {
                return Result.failure(
                    IllegalStateException(
                        "Cannot delete ${country.name}: linked to $teamRefs team(s) and $playerRefs player(s). Deactivate it instead."
                    )
                )
            }
            db.collection("countries").document(docId).delete().await()
            writeAudit("COUNTRY_DELETED", "COUNTRY", docId, country.name, "DELETED", "Safely removed unreferenced country")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "countries/$docId")
            Result.failure(e)
        }
    }

    // --- Admin Global Teams Registry CRUD (Reuses `/teams` — zero duplication) ---
    suspend fun saveGlobalTeamAdmin(
        draft: AdminTeamDraft,
        existingTeams: List<GlobalTeamDoc>
    ): Result<String> {
        val cleanName = draft.name.trim()
        val cleanShort = draft.shortName.trim().uppercase(Locale.US).ifBlank {
            cleanName.filter { it.isLetterOrDigit() }.take(3).uppercase(Locale.US).ifBlank { "TFC" }
        }.take(8)
        val safeType = if (draft.teamType.equals("NATIONAL_TEAM", ignoreCase = true)) "NATIONAL_TEAM" else "CLUB"
        val safeStatus = when (draft.status.uppercase(Locale.US)) {
            "INACTIVE" -> "INACTIVE"
            "SUSPENDED" -> "SUSPENDED"
            else -> "ACTIVE"
        }
        return try {
            val uid = requireUid()
            require(cleanName.length in 2..80) { "Team name must be 2–80 characters." }
            require(cleanShort.length in 2..8) { "Short name must be 2–8 characters." }

            val isEdit = draft.id.isNotBlank()
            val dup = existingTeams.firstOrNull {
                it.id != draft.id &&
                    it.name.equals(cleanName, ignoreCase = true) &&
                    (draft.countryId.isBlank() || it.countryId == draft.countryId ||
                        it.country.equals(draft.countryName, ignoreCase = true))
            }
            if (dup != null) {
                return Result.failure(
                    IllegalStateException("A team named ${dup.name} already exists in the global registry (ID: ${dup.id.take(8)}). Edit the existing team instead.")
                )
            }

            if (isEdit) {
                val ref = db.collection("teams").document(draft.id)
                ref.update(
                    mapOf(
                        "name" to cleanName,
                        "shortName" to cleanShort,
                        "nickname" to draft.nickname.trim().take(60),
                        "countryId" to draft.countryId.trim().take(128),
                        "country" to draft.countryName.trim().take(60),
                        "teamType" to safeType,
                        "category" to draft.category.ifBlank { "SENIOR" },
                        "logoUrl" to draft.logoUrl.trim().take(600),
                        "coverImageUrl" to draft.coverUrl.trim().take(600),
                        "coverUrl" to draft.coverUrl.trim().take(600),
                        "stadium" to draft.stadium.trim().take(120),
                        "city" to draft.city.trim().take(80),
                        "foundedYear" to draft.foundedYear.coerceIn(0, 2100),
                        "primaryColorHex" to draft.primaryColorHex.ifBlank { "#00A8FF" }.take(12),
                        "secondaryColorHex" to draft.secondaryColorHex.ifBlank { "#FFFFFF" }.take(12),
                        "status" to safeStatus,
                        "verified" to draft.verified,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                writeAudit("TEAM_UPDATED", "TEAM", draft.id, "", "$cleanName ($safeType, $safeStatus)", "Admin updated global team")
                Result.success(draft.id)
            } else {
                val ref = db.collection("teams").document()
                ref.set(
                    mapOf(
                        "ownerId" to uid,
                        "managerUid" to uid,
                        "managerUids" to listOf(uid),
                        "managerName" to actorName(),
                        "name" to cleanName,
                        "shortName" to cleanShort,
                        "nickname" to draft.nickname.trim().take(60),
                        "countryId" to draft.countryId.trim().take(128),
                        "country" to draft.countryName.trim().take(60),
                        "teamType" to safeType,
                        "category" to draft.category.ifBlank { "SENIOR" },
                        "logoUrl" to draft.logoUrl.trim().take(600),
                        "coverImageUrl" to draft.coverUrl.trim().take(600),
                        "coverUrl" to draft.coverUrl.trim().take(600),
                        "stadium" to draft.stadium.trim().take(120),
                        "city" to draft.city.trim().take(80),
                        "foundedYear" to draft.foundedYear.coerceIn(0, 2100),
                        "primaryColorHex" to draft.primaryColorHex.ifBlank { "#00A8FF" }.take(12),
                        "secondaryColorHex" to draft.secondaryColorHex.ifBlank { "#FFFFFF" }.take(12),
                        "status" to safeStatus,
                        "verified" to draft.verified,
                        "followerUids" to emptyList<String>(),
                        "followerCount" to 0,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                writeAudit("TEAM_CREATED", "TEAM", ref.id, "", "$cleanName ($safeType)", "Admin created global team")
                Result.success(ref.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "teams")
            Result.failure(e)
        }
    }

    suspend fun setTeamStatus(team: GlobalTeamDoc, newStatus: String): Result<Unit> {
        val safeStatus = when (newStatus.uppercase(Locale.US)) {
            "INACTIVE" -> "INACTIVE"
            "SUSPENDED" -> "SUSPENDED"
            else -> "ACTIVE"
        }
        return try {
            requireUid()
            db.collection("teams").document(team.id).update(
                mapOf("status" to safeStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            writeAudit(
                if (safeStatus == "ACTIVE") "TEAM_ACTIVATED" else "TEAM_DEACTIVATED",
                "TEAM",
                team.id,
                team.status,
                safeStatus,
                "Admin changed team status for ${team.name}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "teams/${team.id}")
            Result.failure(e)
        }
    }

    // --- Admin Global Players Registry CRUD (Reuses `/players` & `/teamPlayers`, preserves career history) ---
    suspend fun saveGlobalPlayerAdmin(
        draft: AdminPlayerDraft,
        existingPlayer: GlobalPlayerDoc? = null
    ): Result<String> {
        val cleanName = draft.fullName.trim()
        val safePos = DetailedPosition.fromRaw(draft.primaryPosition).code
        val cleanSec = draft.secondaryPosition.trim().takeIf { it.isNotBlank() && it != safePos }
            ?.let { DetailedPosition.fromRaw(it).code }.orEmpty()
        val safeShirt = draft.shirtNumber.coerceIn(1, 99)
        val age = ProfileHelpers.calculateAgeFromDob(draft.dateOfBirth, existingPlayer?.age?.toInt() ?: 22)
        val allowedStatuses = setOf("ACTIVE", "INACTIVE", "PENDING", "INJURED", "SUSPENDED", "LOANED", "FREE_AGENT", "RETIRED")
        val safeStatus = draft.status.uppercase(Locale.US).takeIf { it in allowedStatuses } ?: "ACTIVE"

        return try {
            val uid = requireUid()
            require(cleanName.length in 2..80) { "Player full name must be 2–80 characters." }

            if (existingPlayer != null) {
                val oldTeamId = existingPlayer.effectiveTeamId()
                val teamChanged = draft.currentTeamId != oldTeamId && draft.currentTeamId.isNotBlank()
                val batch = db.batch()
                val playerRef = db.collection("players").document(existingPlayer.id)

                val prevTeams = if (teamChanged && existingPlayer.teamName.isNotBlank()) {
                    (existingPlayer.previousTeams + existingPlayer.teamName).distinct().take(30)
                } else existingPlayer.previousTeams

                val updates = mutableMapOf<String, Any>(
                    "fullName" to cleanName,
                    "photoUrl" to draft.photoUrl.trim().take(600),
                    "nationalityCountryId" to draft.nationalityCountryId.trim().take(128),
                    "nationality" to draft.nationalityName.trim().take(60),
                    "teamId" to draft.currentTeamId.trim().take(128),
                    "currentTeamId" to draft.currentTeamId.trim().take(128),
                    "teamName" to draft.currentTeamName.trim().take(80),
                    "shirtNumber" to safeShirt,
                    "position" to safePos,
                    "primaryPosition" to safePos,
                    "secondaryPosition" to cleanSec,
                    "secondaryPositions" to if (cleanSec.isNotBlank()) listOf(cleanSec) else emptyList<String>(),
                    "dateOfBirth" to draft.dateOfBirth.trim().take(24),
                    "age" to age.coerceIn(5, 80),
                    "bio" to draft.biography.trim().take(2000),
                    "biography" to draft.biography.trim().take(2000),
                    "previousTeams" to prevTeams,
                    "status" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.update(playerRef, updates)

                // Preserve historical team spell instead of deleting when switching teams
                if (teamChanged && oldTeamId.isNotBlank()) {
                    val oldLinkRef = db.collection("teamPlayers").document("${oldTeamId}_${existingPlayer.id}")
                    batch.set(
                        oldLinkRef,
                        mapOf(
                            "ownerId" to uid,
                            "teamId" to oldTeamId,
                            "teamName" to existingPlayer.teamName.take(80),
                            "playerId" to existingPlayer.id,
                            "playerName" to cleanName,
                            "active" to false,
                            "leftDate" to todayIso(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    )
                }
                if (draft.currentTeamId.isNotBlank()) {
                    val newLinkRef = db.collection("teamPlayers").document("${draft.currentTeamId}_${existingPlayer.id}")
                    batch.set(
                        newLinkRef,
                        mapOf(
                            "ownerId" to uid,
                            "teamId" to draft.currentTeamId,
                            "teamName" to draft.currentTeamName.take(80),
                            "playerId" to existingPlayer.id,
                            "playerName" to cleanName,
                            "photoUrl" to draft.photoUrl.trim().take(600),
                            "nationality" to draft.nationalityName.trim().take(60),
                            "shirtNumber" to safeShirt,
                            "position" to safePos,
                            "secondaryPositions" to if (cleanSec.isNotBlank()) listOf(cleanSec) else emptyList<String>(),
                            "active" to true,
                            "joinedDate" to todayIso(),
                            "leftDate" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    )
                }
                batch.commit().await()
                writeAudit(
                    "PLAYER_UPDATED",
                    "PLAYER",
                    existingPlayer.id,
                    existingPlayer.teamName,
                    "$cleanName · ${draft.currentTeamName.ifBlank { "Free Agent" }} ($safeStatus)",
                    if (teamChanged) "Reassigned team while preserving career history" else "Updated player profile"
                )
                Result.success(existingPlayer.id)
            } else {
                val playerRef = db.collection("players").document()
                val batch = db.batch()
                batch.set(
                    playerRef,
                    mapOf(
                        "ownerId" to uid,
                        "fullName" to cleanName,
                        "photoUrl" to draft.photoUrl.trim().take(600),
                        "nationalityCountryId" to draft.nationalityCountryId.trim().take(128),
                        "nationality" to draft.nationalityName.trim().take(60),
                        "teamId" to draft.currentTeamId.trim().take(128),
                        "currentTeamId" to draft.currentTeamId.trim().take(128),
                        "teamName" to draft.currentTeamName.trim().take(80),
                        "shirtNumber" to safeShirt,
                        "position" to safePos,
                        "primaryPosition" to safePos,
                        "secondaryPosition" to cleanSec,
                        "secondaryPositions" to if (cleanSec.isNotBlank()) listOf(cleanSec) else emptyList<String>(),
                        "dateOfBirth" to draft.dateOfBirth.trim().take(24),
                        "age" to age.coerceIn(5, 80),
                        "heightCm" to 0,
                        "preferredFoot" to "RIGHT",
                        "bio" to draft.biography.trim().take(2000),
                        "biography" to draft.biography.trim().take(2000),
                        "previousTeams" to emptyList<String>(),
                        "status" to safeStatus,
                        "careerAppearances" to 0,
                        "careerStarts" to 0,
                        "careerMinutesPlayed" to 0,
                        "careerGoals" to 0,
                        "careerAssists" to 0,
                        "careerPenaltyGoals" to 0,
                        "careerFreeKickGoals" to 0,
                        "careerYellowCards" to 0,
                        "careerRedCards" to 0,
                        "careerCleanSheets" to 0,
                        "careerSaves" to 0,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (draft.currentTeamId.isNotBlank()) {
                    val linkRef = db.collection("teamPlayers").document("${draft.currentTeamId}_${playerRef.id}")
                    batch.set(
                        linkRef,
                        mapOf(
                            "ownerId" to uid,
                            "teamId" to draft.currentTeamId,
                            "teamName" to draft.currentTeamName.take(80),
                            "playerId" to playerRef.id,
                            "playerName" to cleanName,
                            "photoUrl" to draft.photoUrl.trim().take(600),
                            "nationality" to draft.nationalityName.trim().take(60),
                            "shirtNumber" to safeShirt,
                            "position" to safePos,
                            "secondaryPositions" to if (cleanSec.isNotBlank()) listOf(cleanSec) else emptyList<String>(),
                            "squadRole" to "RESERVE",
                            "isCaptain" to false,
                            "isViceCaptain" to false,
                            "active" to true,
                            "joinedDate" to todayIso(),
                            "leftDate" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
                writeAudit("PLAYER_CREATED", "PLAYER", playerRef.id, "", "$cleanName ($safePos)", "Admin registered global player")
                Result.success(playerRef.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "players")
            Result.failure(e)
        }
    }

    suspend fun setPlayerStatus(player: GlobalPlayerDoc, newStatus: String): Result<Unit> {
        val safeStatus = newStatus.uppercase(Locale.US).ifBlank { "ACTIVE" }
        return try {
            requireUid()
            db.collection("players").document(player.id).update(
                mapOf("status" to safeStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            writeAudit(
                if (safeStatus == "ACTIVE") "PLAYER_ACTIVATED" else "PLAYER_DEACTIVATED",
                "PLAYER",
                player.id,
                player.status,
                safeStatus,
                "Admin changed status for ${player.fullName}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "players/${player.id}")
            Result.failure(e)
        }
    }

    private suspend fun writeAudit(
        action: String,
        entityType: String,
        entityId: String,
        previousValue: String,
        newValue: String,
        reason: String
    ) {
        runCatching {
            val uid = auth.currentUser?.uid ?: return
            db.collection("platformAuditLogs").document().set(
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to actorEmail(),
                    "actorName" to actorName(),
                    "action" to action.take(80),
                    "entityType" to entityType.take(40),
                    "entityId" to entityId.take(128),
                    "previousValue" to previousValue.take(500),
                    "newValue" to newValue.take(500),
                    "reason" to reason.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }
}
