package com.example.data.remote

import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.TournamentDoc
import com.example.data.model.TournamentPermission
import com.example.data.model.TournamentPlayerDoc
import com.example.data.model.TournamentTeamDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Manages the connected SG Football ecosystem:
 * - Global reusable `/teams/{globalTeamId}` and `/players/{globalPlayerId}` registries
 * - Independent per-tournament team registrations (`/tournaments/{tId}/teams/{regId}`)
 * - Independent per-tournament player squads (`/tournaments/{tId}/players/{squadId}`)
 * - Granular tournament admin permissions without leaking access across tournaments
 */
class ConnectedRegistryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing cloud data.")

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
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

    fun observeGlobalTeams(): Flow<List<GlobalTeamDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teams")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GlobalTeamDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "teams")
        )
    }

    fun observeGlobalPlayers(): Flow<List<GlobalPlayerDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("players")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GlobalPlayerDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName.lowercase() }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "players")
        )
    }

    /**
     * Atomically creates a new global team in `/teams/{globalTeamId}` AND links it
     * to the current tournament in `/tournaments/{tId}/teams/{regId}` with no duplicate IDs.
     */
    suspend fun createGlobalTeamAndRegister(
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
        groupName: String,
        seed: Int
    ): Result<Pair<String, String>> {
        val path = "teams"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 2..80) { "Team name must be 2–80 characters." }
            val cleanShort = shortName.trim().uppercase().ifBlank {
                cleanName.filter { it.isLetterOrDigit() }.take(3).uppercase().ifBlank { "TFC" }
            }.take(8)
            require(cleanShort.length in 2..8) { "Short code must be 2–8 characters." }

            val safePrimary = primaryColorHex.trim().ifBlank { "#00A8FF" }.take(12)
            val safeSecondary = secondaryColorHex.trim().ifBlank { "#FFFFFF" }.take(12)
            val globalRef = db.collection("teams").document()
            val regRef = db.collection("tournaments").document(tournament.id).collection("teams").document()

            val batch = db.batch()
            batch.set(
                globalRef,
                mapOf(
                    "ownerId" to uid,
                    "managerUid" to uid,
                    "managerUids" to listOf(uid),
                    "managerName" to managerName.trim().ifBlank { auth.currentUser?.displayName ?: "Manager" }.take(80),
                    "name" to cleanName,
                    "shortName" to cleanShort,
                    "logoUrl" to logoUrl.trim().take(500),
                    "country" to country.trim().take(60),
                    "city" to city.trim().take(80),
                    "teamType" to "CLUB",
                    "category" to "SENIOR",
                    "status" to "ACTIVE",
                    "verified" to false,
                    "description" to description.trim().take(600),
                    "email" to email.trim().take(160),
                    "contact" to contact.trim().take(80),
                    "stadium" to stadium.trim().take(100),
                    "primaryColorHex" to safePrimary,
                    "secondaryColorHex" to safeSecondary,
                    "followerUids" to emptyList<String>(),
                    "followerCount" to 0,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                regRef,
                mapOf(
                    "ownerId" to tournament.ownerId,
                    "memberUids" to tournament.memberUids,
                    "visibility" to tournament.visibility,
                    "tournamentId" to tournament.id,
                    "globalTeamId" to globalRef.id,
                    "name" to cleanName,
                    "shortName" to cleanShort,
                    "logoUrl" to logoUrl.trim().take(500),
                    "country" to country.trim().take(60),
                    "city" to city.trim().take(80),
                    "description" to description.trim().take(600),
                    "email" to email.trim().take(160),
                    "contact" to contact.trim().take(80),
                    "groupName" to groupName.trim().take(16),
                    "coachName" to managerName.trim().take(80),
                    "stadium" to stadium.trim().take(100),
                    "primaryColorHex" to safePrimary,
                    "secondaryColorHex" to safeSecondary,
                    "seed" to seed.coerceIn(0, 128),
                    "verified" to true,
                    "registrationStatus" to "APPROVED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            logTournamentAudit(
                tournament,
                "TEAM_CREATED_AND_LINKED",
                "Created global team $cleanName (${globalRef.id.take(8)}) and registered in tournament"
            )
            Result.success(globalRef.id to regRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Connects an existing global team into a tournament WITHOUT duplicating `/teams` or `/players`.
     * Optionally copies references of that team's global players into this tournament's independent squad.
     */
    suspend fun addExistingTeamToTournament(
        tournament: TournamentDoc,
        globalTeam: GlobalTeamDoc,
        existingTournamentTeams: List<TournamentTeamDoc>,
        globalPlayersForTeam: List<GlobalPlayerDoc>,
        groupName: String,
        linkSquadPlayers: Boolean
    ): Result<String> {
        val path = "tournaments/${tournament.id}/teams"
        return try {
            requireUserId()
            val alreadyIn = existingTournamentTeams.any {
                (it.globalTeamId.isNotBlank() && it.globalTeamId == globalTeam.id && it.registrationStatus != "REMOVED")
            }
            if (alreadyIn) {
                return Result.failure(IllegalStateException("${globalTeam.name} is already registered in this tournament."))
            }

            val regRef = db.collection("tournaments").document(tournament.id).collection("teams").document()
            val batch = db.batch()
            batch.set(
                regRef,
                mapOf(
                    "ownerId" to tournament.ownerId,
                    "memberUids" to tournament.memberUids,
                    "visibility" to tournament.visibility,
                    "tournamentId" to tournament.id,
                    "globalTeamId" to globalTeam.id,
                    "name" to globalTeam.name.take(80),
                    "shortName" to globalTeam.shortName.ifBlank { globalTeam.name.take(3).uppercase() }.take(8),
                    "logoUrl" to globalTeam.logoUrl.take(500),
                    "country" to globalTeam.country.take(60),
                    "city" to globalTeam.city.take(80),
                    "description" to globalTeam.description.take(600),
                    "email" to globalTeam.email.take(160),
                    "contact" to globalTeam.contact.take(80),
                    "groupName" to groupName.trim().take(16),
                    "coachName" to globalTeam.managerName.take(80),
                    "stadium" to globalTeam.stadium.take(100),
                    "primaryColorHex" to globalTeam.primaryColorHex.ifBlank { "#00A8FF" }.take(12),
                    "secondaryColorHex" to globalTeam.secondaryColorHex.ifBlank { "#FFFFFF" }.take(12),
                    "seed" to (existingTournamentTeams.size + 1).coerceIn(0, 128),
                    "verified" to true,
                    "registrationStatus" to "APPROVED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            var linkedCount = 0
            if (linkSquadPlayers) {
                val playerCol = db.collection("tournaments").document(tournament.id).collection("players")
                val approvalStatus = if (tournament.requirePlayerApproval) "PENDING" else "APPROVED"
                val eligibility = if (tournament.requirePlayerApproval) "PENDING" else "ELIGIBLE"
                globalPlayersForTeam.take(30).forEachIndexed { idx, gp ->
                    val pRef = playerCol.document()
                    batch.set(
                        pRef,
                        mapOf(
                            "ownerId" to tournament.ownerId,
                            "memberUids" to tournament.memberUids,
                            "visibility" to tournament.visibility,
                            "tournamentId" to tournament.id,
                            "globalPlayerId" to gp.id,
                            "globalTeamId" to globalTeam.id,
                            "teamId" to regRef.id,
                            "teamName" to globalTeam.name.take(80),
                            "fullName" to gp.fullName.take(80),
                            "photoUrl" to gp.photoUrl.take(500),
                            "nationality" to gp.nationality.take(60),
                            "position" to if (gp.position in listOf("GK", "DEF", "MID", "FWD")) gp.position else "MID",
                            "shirtNumber" to gp.shirtNumber.toInt().coerceIn(1, 99),
                            "dateOfBirth" to gp.dateOfBirth.take(24),
                            "age" to gp.age.toInt().coerceIn(10, 65),
                            "bio" to gp.bio.take(600),
                            "squadRole" to if (idx < 11) "STARTING_XI" else "SUBSTITUTE",
                            "eligibilityStatus" to eligibility,
                            "registrationStatus" to approvalStatus,
                            "appearances" to 0,
                            "goals" to 0,
                            "assists" to 0,
                            "penalties" to 0,
                            "yellowCards" to 0,
                            "redCards" to 0,
                            "cleanSheets" to 0,
                            "saves" to 0,
                            "minutesPlayed" to 0,
                            "rating" to 7.0,
                            "verified" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    linkedCount++
                }
            }
            batch.commit().await()
            logTournamentAudit(
                tournament,
                "EXISTING_TEAM_LINKED",
                "Linked global team ${globalTeam.name} (${globalTeam.id.take(8)}) with $linkedCount squad players"
            )
            Result.success(regRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Bulk imports team names from pasted lines/CSV, registering them in the global registry
     * (reusing an existing global team when exact name matches) and linking to the tournament.
     */
    suspend fun importTeamsBulk(
        tournament: TournamentDoc,
        rawLines: String,
        existingGlobalTeams: List<GlobalTeamDoc>,
        existingTournamentTeams: List<TournamentTeamDoc>
    ): Result<Int> {
        val path = "tournaments/${tournament.id}/teams"
        return try {
            val uid = requireUserId()
            val palette = listOf("#00A8FF", "#FF304F", "#00D26A", "#FFC928", "#7B2FF7", "#38BDF8")
            val entries = rawLines.lines()
                .map { it.trim() }
                .filter { it.length >= 2 }
                .take(24)
            if (entries.isEmpty()) {
                return Result.failure(IllegalArgumentException("Enter at least one team name (one per line)."))
            }

            val existingNamesInTournament = existingTournamentTeams
                .filter { it.registrationStatus != "REMOVED" }
                .map { it.name.lowercase() }
                .toMutableSet()

            val batch = db.batch()
            var count = 0
            entries.forEachIndexed { idx, line ->
                val parts = line.split(",").map { it.trim() }
                val teamName = parts.getOrNull(0)?.take(80) ?: return@forEachIndexed
                if (teamName.length < 2 || teamName.lowercase() in existingNamesInTournament) return@forEachIndexed
                val code = parts.getOrNull(1)?.take(8)?.uppercase()?.ifBlank { null }
                    ?: teamName.filter { it.isLetterOrDigit() }.take(3).uppercase().ifBlank { "TFC" }
                val country = parts.getOrNull(2)?.take(60) ?: tournament.country
                val group = parts.getOrNull(3)?.take(16) ?: "A"
                val color = palette[idx % palette.size]

                val matchingGlobal = existingGlobalTeams.firstOrNull { it.name.equals(teamName, ignoreCase = true) }
                val globalId = if (matchingGlobal != null) {
                    matchingGlobal.id
                } else {
                    val gRef = db.collection("teams").document()
                    batch.set(
                        gRef,
                        mapOf(
                            "ownerId" to uid,
                            "managerUid" to uid,
                            "managerUids" to listOf(uid),
                            "managerName" to (auth.currentUser?.displayName ?: "Manager").take(80),
                            "name" to teamName,
                            "shortName" to code,
                            "country" to country,
                            "teamType" to "CLUB",
                            "category" to "SENIOR",
                            "status" to "ACTIVE",
                            "verified" to false,
                            "primaryColorHex" to color,
                            "secondaryColorHex" to "#FFFFFF",
                            "followerUids" to emptyList<String>(),
                            "followerCount" to 0,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    gRef.id
                }

                val regRef = db.collection("tournaments").document(tournament.id).collection("teams").document()
                batch.set(
                    regRef,
                    mapOf(
                        "ownerId" to tournament.ownerId,
                        "memberUids" to tournament.memberUids,
                        "visibility" to tournament.visibility,
                        "tournamentId" to tournament.id,
                        "globalTeamId" to globalId,
                        "name" to teamName,
                        "shortName" to code,
                        "country" to country,
                        "groupName" to group,
                        "primaryColorHex" to (matchingGlobal?.primaryColorHex ?: color),
                        "secondaryColorHex" to "#FFFFFF",
                        "seed" to (existingTournamentTeams.size + count + 1).coerceIn(0, 128),
                        "verified" to true,
                        "registrationStatus" to "APPROVED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                existingNamesInTournament.add(teamName.lowercase())
                count++
            }
            if (count > 0) {
                batch.commit().await()
                logTournamentAudit(tournament, "TEAMS_BULK_IMPORTED", "Imported $count teams into tournament")
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Removes a team ONLY from this tournament. NEVER deletes `/teams/{globalTeamId}` or `/players/{globalPlayerId}`.
     * If matches were already played, marks registrationStatus as REMOVED to preserve historical standings integrity.
     */
    suspend fun removeTeamFromTournament(
        tournament: TournamentDoc,
        teamReg: TournamentTeamDoc,
        playedMatchCount: Int
    ): Result<Boolean> {
        val path = "tournaments/${tournament.id}/teams/${teamReg.id}"
        return try {
            requireUserId()
            val ref = db.collection("tournaments").document(tournament.id).collection("teams").document(teamReg.id)
            val archivedInsteadOfDeleted = playedMatchCount > 0
            if (archivedInsteadOfDeleted) {
                ref.update(
                    mapOf(
                        "registrationStatus" to "REMOVED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.delete().await()
            }
            logTournamentAudit(
                tournament,
                if (archivedInsteadOfDeleted) "TEAM_WITHDRAWN_HISTORY_KEPT" else "TEAM_REMOVED_FROM_TOURNAMENT",
                "Removed ${teamReg.name} from tournament (global team profile preserved; $playedMatchCount played matches)"
            )
            Result.success(archivedInsteadOfDeleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Creates a new global player profile in `/players/{globalPlayerId}` AND registers them
     * into this tournament's independent squad.
     */
    suspend fun createGlobalPlayerAndRegister(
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
    ): Result<Pair<String, String>> {
        val path = "players"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim()
            require(cleanName.length in 2..80) { "Player name must be 2–80 characters." }
            val safePos = if (position in listOf("GK", "DEF", "MID", "FWD")) position else "MID"
            val safeRole = if (squadRole in listOf("STARTING_XI", "SUBSTITUTE", "RESERVE")) squadRole else "RESERVE"
            val safeNumber = shirtNumber.coerceIn(1, 99)
            val safeAge = age.coerceIn(10, 65)
            val globalTeamId = teamReg.globalTeamId.ifBlank { teamReg.id }
            val approval = if (tournament.requirePlayerApproval) "PENDING" else "APPROVED"
            val eligibility = if (tournament.requirePlayerApproval) "PENDING" else "ELIGIBLE"

            val globalRef = db.collection("players").document()
            val squadRef = db.collection("tournaments").document(tournament.id).collection("players").document()

            val batch = db.batch()
            batch.set(
                globalRef,
                mapOf(
                    "ownerId" to uid,
                    "teamId" to globalTeamId,
                    "teamName" to teamReg.name.take(80),
                    "fullName" to cleanName,
                    "photoUrl" to photoUrl.trim().take(500),
                    "nationality" to nationality.trim().take(60),
                    "position" to safePos,
                    "shirtNumber" to safeNumber,
                    "dateOfBirth" to dateOfBirth.trim().take(24),
                    "age" to safeAge,
                    "bio" to bio.trim().take(600),
                    "careerAppearances" to 0,
                    "careerGoals" to 0,
                    "careerAssists" to 0,
                    "careerYellowCards" to 0,
                    "careerRedCards" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                squadRef,
                mapOf(
                    "ownerId" to tournament.ownerId,
                    "memberUids" to tournament.memberUids,
                    "visibility" to tournament.visibility,
                    "tournamentId" to tournament.id,
                    "globalPlayerId" to globalRef.id,
                    "globalTeamId" to globalTeamId,
                    "teamId" to teamReg.id,
                    "teamName" to teamReg.name.take(80),
                    "fullName" to cleanName,
                    "photoUrl" to photoUrl.trim().take(500),
                    "nationality" to nationality.trim().take(60),
                    "position" to safePos,
                    "shirtNumber" to safeNumber,
                    "dateOfBirth" to dateOfBirth.trim().take(24),
                    "age" to safeAge,
                    "bio" to bio.trim().take(600),
                    "squadRole" to safeRole,
                    "eligibilityStatus" to eligibility,
                    "registrationStatus" to approval,
                    "appearances" to 0,
                    "goals" to 0,
                    "assists" to 0,
                    "penalties" to 0,
                    "yellowCards" to 0,
                    "redCards" to 0,
                    "cleanSheets" to 0,
                    "saves" to 0,
                    "minutesPlayed" to 0,
                    "rating" to 7.0,
                    "verified" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            logTournamentAudit(
                tournament,
                "PLAYER_CREATED_AND_REGISTERED",
                "Created global player $cleanName and registered to ${teamReg.name} ($safeRole)"
            )
            Result.success(globalRef.id to squadRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Registers an existing global player into this tournament's squad WITHOUT creating a duplicate global record.
     */
    suspend fun addExistingPlayerToTournament(
        tournament: TournamentDoc,
        teamReg: TournamentTeamDoc,
        globalPlayer: GlobalPlayerDoc,
        existingTournamentPlayers: List<TournamentPlayerDoc>,
        shirtNumber: Int,
        squadRole: String
    ): Result<String> {
        val path = "tournaments/${tournament.id}/players"
        return try {
            requireUserId()
            val duplicate = existingTournamentPlayers.any {
                it.globalPlayerId.isNotBlank() && it.globalPlayerId == globalPlayer.id && it.teamId == teamReg.id
            }
            if (duplicate) {
                return Result.failure(IllegalStateException("${globalPlayer.fullName} is already registered for ${teamReg.name} in this tournament."))
            }

            val approval = if (tournament.requirePlayerApproval) "PENDING" else "APPROVED"
            val eligibility = if (tournament.requirePlayerApproval) "PENDING" else "ELIGIBLE"
            val safeRole = if (squadRole in listOf("STARTING_XI", "SUBSTITUTE", "RESERVE")) squadRole else "RESERVE"
            val ref = db.collection("tournaments").document(tournament.id).collection("players").document()
            ref.set(
                mapOf(
                    "ownerId" to tournament.ownerId,
                    "memberUids" to tournament.memberUids,
                    "visibility" to tournament.visibility,
                    "tournamentId" to tournament.id,
                    "globalPlayerId" to globalPlayer.id,
                    "globalTeamId" to teamReg.globalTeamId,
                    "teamId" to teamReg.id,
                    "teamName" to teamReg.name.take(80),
                    "fullName" to globalPlayer.fullName.take(80),
                    "photoUrl" to globalPlayer.photoUrl.take(500),
                    "nationality" to globalPlayer.nationality.take(60),
                    "position" to if (globalPlayer.position in listOf("GK", "DEF", "MID", "FWD")) globalPlayer.position else "MID",
                    "shirtNumber" to shirtNumber.coerceIn(1, 99),
                    "dateOfBirth" to globalPlayer.dateOfBirth.take(24),
                    "age" to globalPlayer.age.toInt().coerceIn(10, 65),
                    "bio" to globalPlayer.bio.take(600),
                    "squadRole" to safeRole,
                    "eligibilityStatus" to eligibility,
                    "registrationStatus" to approval,
                    "appearances" to 0,
                    "goals" to 0,
                    "assists" to 0,
                    "penalties" to 0,
                    "yellowCards" to 0,
                    "redCards" to 0,
                    "cleanSheets" to 0,
                    "saves" to 0,
                    "minutesPlayed" to 0,
                    "rating" to 7.0,
                    "verified" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logTournamentAudit(
                tournament,
                "EXISTING_PLAYER_LINKED",
                "Registered existing player ${globalPlayer.fullName} (#$shirtNumber) to ${teamReg.name}"
            )
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTournamentPlayerSquad(
        tournament: TournamentDoc,
        player: TournamentPlayerDoc,
        shirtNumber: Int,
        position: String,
        squadRole: String,
        eligibilityStatus: String,
        registrationStatus: String
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}/players/${player.id}"
        return try {
            requireUserId()
            db.collection("tournaments").document(tournament.id).collection("players").document(player.id)
                .update(
                    mapOf(
                        "shirtNumber" to shirtNumber.coerceIn(1, 99),
                        "position" to if (position in listOf("GK", "DEF", "MID", "FWD")) position else player.position,
                        "squadRole" to if (squadRole in listOf("STARTING_XI", "SUBSTITUTE", "RESERVE")) squadRole else "RESERVE",
                        "eligibilityStatus" to if (eligibilityStatus in listOf("ELIGIBLE", "PENDING", "SUSPENDED", "INJURED")) eligibilityStatus else "ELIGIBLE",
                        "registrationStatus" to if (registrationStatus in listOf("APPROVED", "PENDING", "REJECTED")) registrationStatus else "APPROVED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            logTournamentAudit(
                tournament,
                "SQUAD_PLAYER_UPDATED",
                "Updated ${player.fullName}: $squadRole · $eligibilityStatus · $registrationStatus"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Removes a player ONLY from this tournament squad. Global `/players/{globalPlayerId}` stays intact.
     */
    suspend fun removePlayerFromTournamentSquad(
        tournament: TournamentDoc,
        player: TournamentPlayerDoc
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}/players/${player.id}"
        return try {
            requireUserId()
            db.collection("tournaments").document(tournament.id).collection("players").document(player.id).delete().await()
            logTournamentAudit(
                tournament,
                "PLAYER_REMOVED_FROM_SQUAD",
                "Removed ${player.fullName} from ${player.teamName} tournament squad (global profile preserved)"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAdminPermissions(
        tournament: TournamentDoc,
        targetUid: String,
        roleName: String,
        permissions: List<String>
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}"
        return try {
            requireUserId()
            val cleanUid = targetUid.trim()
            require(cleanUid.length >= 4) { "Enter a valid collaborator UID." }
            val validPerms = permissions.filter { it in TournamentPermission.ALL_NAMES }
            val newMembers = (tournament.memberUids + cleanUid).distinct().take(20)
            val newRoles = tournament.adminRoles.toMutableMap().apply { put(cleanUid, roleName) }
            val newPerms = tournament.adminPermissions.toMutableMap().apply { put(cleanUid, validPerms) }
            db.collection("tournaments").document(tournament.id)
                .update(
                    mapOf(
                        "memberUids" to newMembers,
                        "adminRoles" to newRoles,
                        "adminPermissions" to newPerms,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            logTournamentAudit(
                tournament,
                "ADMIN_PERMISSIONS_UPDATED",
                "Updated $cleanUid ($roleName) with ${validPerms.size} granular permissions"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeTournamentAdmin(
        tournament: TournamentDoc,
        targetUid: String
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}"
        return try {
            requireUserId()
            if (targetUid == tournament.ownerId) {
                return Result.failure(IllegalArgumentException("The tournament owner cannot be removed."))
            }
            val newMembers = tournament.memberUids.filterNot { it == targetUid }
            val newRoles = tournament.adminRoles.toMutableMap().apply { remove(targetUid) }
            val newPerms = tournament.adminPermissions.toMutableMap().apply { remove(targetUid) }
            db.collection("tournaments").document(tournament.id)
                .update(
                    mapOf(
                        "memberUids" to newMembers,
                        "adminRoles" to newRoles,
                        "adminPermissions" to newPerms,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            logTournamentAudit(tournament, "ADMIN_REVOKED", "Revoked access for ${targetUid.take(12)}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun logTournamentAudit(tournament: TournamentDoc, action: String, details: String) {
        try {
            val user = auth.currentUser ?: return
            db.collection("tournaments").document(tournament.id).collection("auditLogs").document()
                .set(
                    mapOf(
                        "ownerId" to tournament.ownerId,
                        "memberUids" to tournament.memberUids,
                        "actorUid" to user.uid,
                        "actorName" to (user.displayName?.take(80)?.ifBlank { "Manager" } ?: "Manager"),
                        "action" to action.take(80),
                        "details" to details.take(500),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        } catch (_: Exception) {
            // Best-effort audit trail
        }
    }
}
