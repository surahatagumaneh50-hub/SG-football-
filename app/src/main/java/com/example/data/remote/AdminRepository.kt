package com.example.data.remote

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
import com.example.domain.LiveMatchEngine
import com.example.domain.MatchControlAction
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

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Administrator sign-in required.")

    private fun actorName(): String =
        auth.currentUser?.displayName?.trim()?.ifBlank { "Super Admin" }?.take(80) ?: "Super Admin"

    private fun actorEmail(): String =
        auth.currentUser?.email?.trim()?.take(160) ?: ""

    private fun <T> Flow<T>.wrapErrors(operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val fs = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fs == null && error is CancellationException) throw error
            handleFirestoreError(fs ?: error as Exception, operation, path)
            throw error
        }

    // --- Access Verification ---
    fun isOwnerEmailSession(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(PLATFORM_OWNER_EMAIL, ignoreCase = true)
    }

    suspend fun fetchOwnAdminProfile(): AdminProfileDoc? {
        val uid = auth.currentUser?.uid ?: return null
        return try {
            val snap = db.collection("adminProfiles").document(uid).get().await()
            snap.toObject(AdminProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    /** Ensures the verified owner account has an adminProfile entry without ever hardcoding passwords. */
    suspend fun ensureOwnerBootstrapProfile(): Result<Unit> {
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
            if (!isOwnerEmailSession()) return Result.success(Unit)
            val ref = db.collection("adminProfiles").document(user.uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "uid" to user.uid,
                        "email" to (user.email ?: PLATFORM_OWNER_EMAIL),
                        "displayName" to actorName(),
                        "role" to PlatformAdminRole.SUPER_ADMIN.name,
                        "status" to "ACTIVE",
                        "assignedTournamentIds" to emptyList<String>(),
                        "permissions" to PlatformAdminRole.SUPER_ADMIN.defaultPermissions,
                        "notes" to "Primary platform owner bootstrap",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                writeGlobalAudit("OWNER_BOOTSTRAP", "ADMIN", user.uid, "none", "SUPER_ADMIN", "Verified owner account initialized")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "adminProfiles")
            Result.failure(e)
        }
    }

    // --- Real-Time Collection Streams ---
    fun observeAllTournaments(): Flow<List<TournamentDoc>> = flow {
        requireUid()
        emitAll(
            db.collection("tournaments").snapshots()
                .map { s ->
                    s.toObjects(TournamentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }.wrapErrors(OperationType.LIST, "tournaments")
        )
    }

    fun observeUsers(): Flow<List<UserProfileDoc>> = flow {
        requireUid()
        emitAll(
            db.collection("users").snapshots()
                .map { s ->
                    s.toObjects(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }.wrapErrors(OperationType.LIST, "users")
        )
    }

    fun observeAdminProfiles(): Flow<List<AdminProfileDoc>> = flow {
        requireUid()
        emitAll(
            db.collection("adminProfiles").snapshots()
                .map { s -> s.toObjects(AdminProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapErrors(OperationType.LIST, "adminProfiles")
        )
    }

    fun observeReferees(): Flow<List<RefereeDoc>> = flow {
        requireUid()
        emitAll(
            db.collection("referees").snapshots()
                .map { s -> s.toObjects(RefereeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedBy { it.fullName } }
                .wrapErrors(OperationType.LIST, "referees")
        )
    }

    fun observeCompetitions(): Flow<List<CompetitionDoc>> = flow {
        requireUid()
        emitAll(
            db.collection("competitions").snapshots()
                .map { s -> s.toObjects(CompetitionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedBy { it.name } }
                .wrapErrors(OperationType.LIST, "competitions")
        )
    }

    fun observePlatformNews(): Flow<List<PlatformNewsDoc>> = flow {
        requireUid()
        emitAll(
            db.collection("platformNews").snapshots()
                .map { s ->
                    s.toObjects(PlatformNewsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }.wrapErrors(OperationType.LIST, "platformNews")
        )
    }

    fun observePlatformMedia(): Flow<List<PlatformMediaDoc>> = flow {
        requireUid()
        emitAll(
            db.collection("platformMedia").snapshots()
                .map { s ->
                    s.toObjects(PlatformMediaDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }.wrapErrors(OperationType.LIST, "platformMedia")
        )
    }

    fun observeContentReports(): Flow<List<ContentReportDoc>> = flow {
        requireUid()
        emitAll(
            db.collection("contentReports").snapshots()
                .map { s ->
                    s.toObjects(ContentReportDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }.wrapErrors(OperationType.LIST, "contentReports")
        )
    }

    fun observeBroadcastNotifications(): Flow<List<BroadcastNotificationDoc>> = flow {
        requireUid()
        emitAll(
            db.collection("broadcastNotifications").snapshots()
                .map { s ->
                    s.toObjects(BroadcastNotificationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }.wrapErrors(OperationType.LIST, "broadcastNotifications")
        )
    }

    fun observeApiConfigs(): Flow<List<ApiConfigDoc>> = flow {
        requireUid()
        emitAll(
            db.collection("apiConfigurations").snapshots()
                .map { s -> s.toObjects(ApiConfigDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapErrors(OperationType.LIST, "apiConfigurations")
        )
    }

    fun observePlatformSettings(): Flow<PlatformSettingsDoc?> = flow {
        requireUid()
        emitAll(
            db.collection("platformSettings").document("global").snapshots()
                .map { s -> s.toObject(PlatformSettingsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapErrors(OperationType.GET, "platformSettings/global")
        )
    }

    fun observeGlobalAuditLogs(): Flow<List<PlatformAuditLogDoc>> = flow {
        requireUid()
        emitAll(
            db.collection("platformAuditLogs").snapshots()
                .map { s ->
                    s.toObjects(PlatformAuditLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }.wrapErrors(OperationType.LIST, "platformAuditLogs")
        )
    }

    fun observeMatchEvents(tournamentId: String, matchId: String): Flow<List<MatchEventDoc>> = flow {
        requireUid()
        val path = "tournaments/$tournamentId/matches/$matchId/events"
        emitAll(
            db.collection("tournaments").document(tournamentId)
                .collection("matches").document(matchId)
                .collection("events").snapshots()
                .map { s ->
                    s.toObjects(MatchEventDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.minute }, { it.extraMinute }))
                }.wrapErrors(OperationType.LIST, path)
        )
    }

    fun observePenaltyAttempts(tournamentId: String, matchId: String): Flow<List<PenaltyAttemptDoc>> = flow {
        requireUid()
        val path = "tournaments/$tournamentId/matches/$matchId/penaltyAttempts"
        emitAll(
            db.collection("tournaments").document(tournamentId)
                .collection("matches").document(matchId)
                .collection("penaltyAttempts").snapshots()
                .map { s ->
                    s.toObjects(PenaltyAttemptDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.mode }, { it.attemptNumber }))
                }.wrapErrors(OperationType.LIST, path)
        )
    }

    fun observeTournamentMatches(tournamentId: String): Flow<List<TournamentMatchDoc>> = flow {
        requireUid()
        val path = "tournaments/$tournamentId/matches"
        emitAll(
            db.collection("tournaments").document(tournamentId).collection("matches").snapshots()
                .map { s ->
                    s.toObjects(TournamentMatchDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.roundOrder }, { it.matchday }, { it.kickoffTime }))
                }.wrapErrors(OperationType.LIST, path)
        )
    }

    fun observeTournamentTeams(tournamentId: String): Flow<List<TournamentTeamDoc>> = flow {
        requireUid()
        val path = "tournaments/$tournamentId/teams"
        emitAll(
            db.collection("tournaments").document(tournamentId).collection("teams").snapshots()
                .map { s -> s.toObjects(TournamentTeamDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedBy { it.name } }
                .wrapErrors(OperationType.LIST, path)
        )
    }

    fun observeTournamentPlayers(tournamentId: String): Flow<List<TournamentPlayerDoc>> = flow {
        requireUid()
        val path = "tournaments/$tournamentId/players"
        emitAll(
            db.collection("tournaments").document(tournamentId).collection("players").snapshots()
                .map { s -> s.toObjects(TournamentPlayerDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.goals } }
                .wrapErrors(OperationType.LIST, path)
        )
    }

    // --- Live Match Control Center Mutations ---
    suspend fun executeMatchControl(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        action: MatchControlAction,
        reason: String = ""
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}/matches/${match.id}"
        return try {
            val uid = requireUid()
            val transition = LiveMatchEngine.computeTransition(match, action)
            if (!transition.valid) {
                return Result.failure(IllegalStateException(transition.error))
            }
            val matchRef = db.collection("tournaments").document(tournament.id).collection("matches").document(match.id)
            val batch = db.batch()
            val updates = transition.updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.update(matchRef, updates)
            if (transition.eventType != null) {
                val evRef = matchRef.collection("events").document()
                batch.set(
                    evRef,
                    mapOf(
                        "ownerId" to tournament.ownerId,
                        "memberUids" to tournament.memberUids,
                        "visibility" to tournament.visibility,
                        "matchId" to match.id,
                        "teamId" to "",
                        "teamName" to "",
                        "teamSide" to "OFFICIAL",
                        "playerId" to "",
                        "playerName" to "",
                        "assistPlayerId" to "",
                        "assistPlayerName" to "",
                        "eventType" to transition.eventType.name,
                        "minute" to ((updates["minute"] as? Number)?.toInt() ?: match.minute.toInt()),
                        "extraMinute" to match.stoppageTime.toInt(),
                        "description" to transition.eventDescription.take(400),
                        "verificationStatus" to "CONFIRMED",
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            writeGlobalAudit(
                action = "MATCH_${action.name}",
                entityType = "MATCH",
                entityId = match.id,
                previousValue = "${match.status}/${match.matchPhase} ${match.homeScore}-${match.awayScore}",
                newValue = "${updates["status"] ?: match.status}/${updates["matchPhase"] ?: match.matchPhase}",
                reason = reason.ifBlank { action.label }
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMatchOfficialsAndMeta(
        tournamentId: String,
        matchId: String,
        venue: String,
        referee: String,
        ar1: String,
        ar2: String,
        fourth: String,
        commissioner: String,
        minute: Int,
        notes: String
    ): Result<Unit> {
        val path = "tournaments/$tournamentId/matches/$matchId"
        return try {
            requireUid()
            db.collection("tournaments").document(tournamentId).collection("matches").document(matchId)
                .update(
                    mapOf(
                        "venue" to venue.trim().take(100),
                        "referee" to referee.trim().take(80),
                        "assistantReferee1" to ar1.trim().take(80),
                        "assistantReferee2" to ar2.trim().take(80),
                        "fourthOfficial" to fourth.trim().take(80),
                        "matchCommissioner" to commissioner.trim().take(80),
                        "minute" to minute.coerceIn(0, 150),
                        "notes" to notes.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            writeGlobalAudit("MATCH_META_UPDATED", "MATCH", matchId, "", "Ref=$referee Min=$minute", "Updated match officials/metadata")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Atomic event registration — updates scoreboard and player stats when event is a confirmed regular/ET goal or card. */
    suspend fun recordMatchEvent(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        teamSide: String,
        teamId: String,
        teamName: String,
        playerId: String,
        playerName: String,
        assistPlayerId: String,
        assistPlayerName: String,
        eventType: LiveEventType,
        minute: Int,
        extraMinute: Int,
        description: String
    ): Result<String> {
        val path = "tournaments/${tournament.id}/matches/${match.id}/events"
        return try {
            val uid = requireUid()
            val matchRef = db.collection("tournaments").document(tournament.id).collection("matches").document(match.id)
            val evRef = matchRef.collection("events").document()
            val batch = db.batch()

            batch.set(
                evRef,
                mapOf(
                    "ownerId" to tournament.ownerId,
                    "memberUids" to tournament.memberUids,
                    "visibility" to tournament.visibility,
                    "matchId" to match.id,
                    "teamId" to teamId.take(128),
                    "teamName" to teamName.take(80),
                    "teamSide" to teamSide,
                    "playerId" to playerId.take(128),
                    "playerName" to playerName.trim().take(80),
                    "assistPlayerId" to assistPlayerId.take(128),
                    "assistPlayerName" to assistPlayerName.trim().take(80),
                    "eventType" to eventType.name,
                    "minute" to minute.coerceIn(0, 150),
                    "extraMinute" to extraMinute.coerceIn(0, 30),
                    "description" to description.trim().take(400),
                    "verificationStatus" to "CONFIRMED",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Update match scoreboard for official goals (NOT shootout goals!)
            if (eventType.isGoal) {
                val side = LiveMatchEngine.scoreSideForGoal(teamSide, eventType)
                val scoreField = if (side == "HOME") "homeScore" else "awayScore"
                batch.update(
                    matchRef,
                    mapOf(
                        scoreField to FieldValue.increment(1L),
                        "minute" to minute.coerceIn(0, 150),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (playerId.isNotBlank() && eventType != LiveEventType.OWN_GOAL) {
                    val pRef = db.collection("tournaments").document(tournament.id).collection("players").document(playerId)
                    val pUpdates = mutableMapOf<String, Any>(
                        "goals" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (eventType == LiveEventType.PENALTY_GOAL) {
                        pUpdates["penalties"] = FieldValue.increment(1L)
                    }
                    batch.update(pRef, pUpdates)
                }
                if (assistPlayerId.isNotBlank()) {
                    val aRef = db.collection("tournaments").document(tournament.id).collection("players").document(assistPlayerId)
                    batch.update(aRef, mapOf("assists" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp()))
                }
            } else if (eventType == LiveEventType.YELLOW_CARD || eventType == LiveEventType.SECOND_YELLOW) {
                if (playerId.isNotBlank()) {
                    val pRef = db.collection("tournaments").document(tournament.id).collection("players").document(playerId)
                    batch.update(pRef, mapOf("yellowCards" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp()))
                }
            } else if (eventType == LiveEventType.RED_CARD) {
                if (playerId.isNotBlank()) {
                    val pRef = db.collection("tournaments").document(tournament.id).collection("players").document(playerId)
                    batch.update(pRef, mapOf("redCards" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp()))
                }
            }

            batch.commit().await()
            writeGlobalAudit(
                action = "EVENT_${eventType.name}",
                entityType = "MATCH_EVENT",
                entityId = evRef.id,
                previousValue = "${match.homeScore}-${match.awayScore}",
                newValue = "${eventType.label} $minute' ${playerName.ifBlank { teamName }}",
                reason = description.ifBlank { "Recorded via Live Control Center" }
            )
            Result.success(evRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /** Reverses an erroneous goal/card event without destroying audit history — decrements scoreboard & stats cleanly. */
    suspend fun reverseMatchEvent(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        event: MatchEventDoc,
        reason: String
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}/matches/${match.id}/events/${event.id}"
        return try {
            requireUid()
            if (event.verificationStatus == "REVERSED") {
                return Result.failure(IllegalStateException("Event is already reversed."))
            }
            val type = LiveEventType.fromRaw(event.eventType)
            val matchRef = db.collection("tournaments").document(tournament.id).collection("matches").document(match.id)
            val evRef = matchRef.collection("events").document(event.id)

            db.runTransaction { tx ->
                val mSnap = tx.get(matchRef)
                val curHome = mSnap.getLong("homeScore") ?: 0L
                val curAway = mSnap.getLong("awayScore") ?: 0L

                tx.update(evRef, mapOf("verificationStatus" to "REVERSED", "updatedAt" to FieldValue.serverTimestamp()))

                if (type.isGoal) {
                    val side = LiveMatchEngine.scoreSideForGoal(event.teamSide, type)
                    if (side == "HOME") {
                        tx.update(matchRef, mapOf("homeScore" to (curHome - 1L).coerceAtLeast(0L), "updatedAt" to FieldValue.serverTimestamp()))
                    } else {
                        tx.update(matchRef, mapOf("awayScore" to (curAway - 1L).coerceAtLeast(0L), "updatedAt" to FieldValue.serverTimestamp()))
                    }
                    if (event.playerId.isNotBlank() && type != LiveEventType.OWN_GOAL) {
                        val pRef = db.collection("tournaments").document(tournament.id).collection("players").document(event.playerId)
                        val pSnap = tx.get(pRef)
                        if (pSnap.exists()) {
                            val g = ((pSnap.getLong("goals") ?: 0L) - 1L).coerceAtLeast(0L)
                            val updates = mutableMapOf<String, Any>("goals" to g, "updatedAt" to FieldValue.serverTimestamp())
                            if (type == LiveEventType.PENALTY_GOAL) {
                                updates["penalties"] = ((pSnap.getLong("penalties") ?: 0L) - 1L).coerceAtLeast(0L)
                            }
                            tx.update(pRef, updates)
                        }
                    }
                    if (event.assistPlayerId.isNotBlank()) {
                        val aRef = db.collection("tournaments").document(tournament.id).collection("players").document(event.assistPlayerId)
                        val aSnap = tx.get(aRef)
                        if (aSnap.exists()) {
                            val a = ((aSnap.getLong("assists") ?: 0L) - 1L).coerceAtLeast(0L)
                            tx.update(aRef, mapOf("assists" to a, "updatedAt" to FieldValue.serverTimestamp()))
                        }
                    }
                }
                null
            }.await()

            writeGlobalAudit(
                action = "EVENT_REVERSED",
                entityType = "MATCH_EVENT",
                entityId = event.id,
                previousValue = "CONFIRMED ${type.label} ${event.minute}'",
                newValue = "REVERSED",
                reason = reason.ifBlank { "VAR / Admin correction" }
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Records regular-time or shootout penalty attempt (keeps shootout strictly separate from match score!). */
    suspend fun recordPenaltyAttempt(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        existingAttempts: List<PenaltyAttemptDoc>,
        mode: String,
        teamSide: String,
        teamId: String,
        teamName: String,
        shooterId: String,
        shooterName: String,
        goalkeeperName: String,
        minute: Int,
        outcome: String,
        notes: String
    ): Result<String> {
        val path = "tournaments/${tournament.id}/matches/${match.id}/penaltyAttempts"
        return try {
            val uid = requireUid()
            val matchRef = db.collection("tournaments").document(tournament.id).collection("matches").document(match.id)
            val attRef = matchRef.collection("penaltyAttempts").document()
            val sameModeTeamCount = existingAttempts.count { it.mode == mode && it.teamSide == teamSide }
            val attemptNumber = (sameModeTeamCount + 1).coerceIn(1, 50)

            val newAttempt = PenaltyAttemptDoc(
                id = attRef.id,
                mode = mode,
                teamSide = teamSide,
                shooterName = shooterName,
                outcome = outcome,
                attemptNumber = attemptNumber.toLong()
            )
            val batch = db.batch()
            batch.set(
                attRef,
                mapOf(
                    "ownerId" to tournament.ownerId,
                    "memberUids" to tournament.memberUids,
                    "visibility" to tournament.visibility,
                    "matchId" to match.id,
                    "mode" to mode,
                    "teamSide" to teamSide,
                    "teamId" to teamId.take(128),
                    "teamName" to teamName.take(80),
                    "shooterId" to shooterId.take(128),
                    "shooterName" to shooterName.trim().ifBlank { "Unknown" }.take(80),
                    "goalkeeperName" to goalkeeperName.trim().take(80),
                    "attemptNumber" to attemptNumber,
                    "minute" to minute.coerceIn(0, 150),
                    "outcome" to outcome,
                    "notes" to notes.trim().take(300),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            if (mode == "SHOOTOUT") {
                val summary = LiveMatchEngine.evaluateShootout(
                    existingAttempts + newAttempt, match.homeTeamName, match.awayTeamName
                )
                batch.update(
                    matchRef,
                    mapOf(
                        "shootoutHomeScore" to summary.homeScored,
                        "shootoutAwayScore" to summary.awayScored,
                        "shootoutStatus" to summary.status,
                        "shootoutWinner" to summary.winnerName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (outcome == "SCORED") {
                // Regular-time penalty scored updates match scoreboard & player stats
                val scoreField = if (teamSide == "HOME") "homeScore" else "awayScore"
                batch.update(matchRef, mapOf(scoreField to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp()))
                if (shooterId.isNotBlank()) {
                    val pRef = db.collection("tournaments").document(tournament.id).collection("players").document(shooterId)
                    batch.update(
                        pRef,
                        mapOf(
                            "goals" to FieldValue.increment(1L),
                            "penalties" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            writeGlobalAudit(
                action = "PENALTY_${mode}_$outcome",
                entityType = "PENALTY",
                entityId = attRef.id,
                previousValue = "SO ${match.shootoutHomeScore}-${match.shootoutAwayScore}",
                newValue = "$teamName #$attemptNumber $shooterName ($outcome)",
                reason = notes.ifBlank { "Recorded via Penalty Manager" }
            )
            Result.success(attRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Tournament / User / Role / Registry Admin Operations ---
    suspend fun updateTournamentStatus(tournament: TournamentDoc, newStatus: String, reason: String): Result<Unit> {
        val path = "tournaments/${tournament.id}"
        return try {
            requireUid()
            db.collection("tournaments").document(tournament.id)
                .update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())).await()
            writeGlobalAudit("TOURNAMENT_STATUS", "TOURNAMENT", tournament.id, tournament.status, newStatus, reason.ifBlank { "Status updated" })
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTournamentAdmin(tournament: TournamentDoc, reason: String): Result<Unit> {
        return try {
            requireUid()
            db.collection("tournaments").document(tournament.id).delete().await()
            writeGlobalAudit("TOURNAMENT_DELETED", "TOURNAMENT", tournament.id, tournament.name, "DELETED", reason.ifBlank { "Deleted by Super Admin" })
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "tournaments/${tournament.id}")
            Result.failure(e)
        }
    }

    suspend fun setUserAccountStatus(targetUser: UserProfileDoc, newStatus: String, reason: String): Result<Unit> {
        val path = "users/${targetUser.userId}"
        return try {
            requireUid()
            db.collection("users").document(targetUser.userId)
                .update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())).await()
            writeGlobalAudit("USER_STATUS_CHANGED", "USER", targetUser.userId, targetUser.status, newStatus, reason.ifBlank { "Account moderation" })
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertAdminProfile(
        uid: String,
        email: String,
        displayName: String,
        role: PlatformAdminRole,
        status: String,
        assignedTournamentIds: List<String>,
        notes: String
    ): Result<Unit> {
        val cleanUid = uid.trim()
        if (cleanUid.length < 4) return Result.failure(IllegalArgumentException("Enter a valid Firebase Auth UID."))
        if (role == PlatformAdminRole.SUPER_ADMIN && !isOwnerEmailSession()) {
            return Result.failure(SecurityException("Only the primary platform owner can grant Super Admin privileges."))
        }
        val path = "adminProfiles/$cleanUid"
        return try {
            requireUid()
            val ref = db.collection("adminProfiles").document(cleanUid)
            val snap = ref.get().await()
            val payload = mutableMapOf<String, Any>(
                "uid" to cleanUid,
                "email" to email.trim().take(160),
                "displayName" to displayName.trim().ifBlank { "SG Admin" }.take(80),
                "role" to role.name,
                "status" to status,
                "assignedTournamentIds" to assignedTournamentIds.take(50),
                "permissions" to role.defaultPermissions,
                "notes" to notes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                payload.remove("uid")
                ref.update(payload).await()
            }
            writeGlobalAudit("ADMIN_ROLE_UPDATED", "ADMIN", cleanUid, snap.getString("role") ?: "NONE", "${role.name}/$status", notes.ifBlank { "Role assignment" })
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveReferee(
        id: String?,
        fullName: String,
        nationality: String,
        licenseLevel: String,
        status: String,
        photoUrl: String,
        notes: String
    ): Result<String> {
        return try {
            requireUid()
            val ref = if (id.isNullOrBlank()) db.collection("referees").document() else db.collection("referees").document(id)
            val data = mutableMapOf<String, Any>(
                "fullName" to fullName.trim().take(80),
                "nationality" to nationality.trim().take(60),
                "licenseLevel" to licenseLevel.trim().ifBlank { "National" }.take(60),
                "status" to status,
                "photoUrl" to photoUrl.trim().take(500),
                "notes" to notes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (id.isNullOrBlank()) {
                data["matchCount"] = 0
                data["createdAt"] = FieldValue.serverTimestamp()
                ref.set(data).await()
            } else {
                ref.update(data).await()
            }
            writeGlobalAudit("REFEREE_SAVED", "REFEREE", ref.id, "", "$fullName ($status)", "Referee registry update")
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "referees")
            Result.failure(e)
        }
    }

    suspend fun saveCompetition(
        name: String,
        shortName: String,
        country: String,
        season: String,
        formatLabel: String,
        status: String,
        colorHex: String,
        featured: Boolean
    ): Result<String> {
        return try {
            requireUid()
            val ref = db.collection("competitions").document()
            ref.set(
                mapOf(
                    "name" to name.trim().take(100),
                    "shortName" to shortName.trim().uppercase().take(16),
                    "country" to country.trim().take(60),
                    "season" to season.trim().ifBlank { "2026/27" }.take(24),
                    "formatLabel" to formatLabel.trim().ifBlank { "League" }.take(40),
                    "status" to status,
                    "primaryColorHex" to colorHex.take(12).ifBlank { "#00A8FF" },
                    "featuredFlag" to featured,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeGlobalAudit("COMPETITION_SAVED", "COMPETITION", ref.id, "", "$name ($status)", "Competition created")
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "competitions")
            Result.failure(e)
        }
    }

    suspend fun savePlatformNews(
        title: String,
        summary: String,
        content: String,
        category: String,
        status: String,
        featured: Boolean
    ): Result<String> {
        return try {
            requireUid()
            val ref = db.collection("platformNews").document()
            ref.set(
                mapOf(
                    "title" to title.trim().take(140),
                    "summary" to summary.trim().take(300),
                    "content" to content.trim().take(4000),
                    "category" to category.trim().ifBlank { "Breaking News" }.take(40),
                    "authorName" to actorName(),
                    "status" to status,
                    "featuredFlag" to featured,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeGlobalAudit("NEWS_SAVED", "NEWS", ref.id, "", "$title [$status]", "Homepage/news control")
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "platformNews")
            Result.failure(e)
        }
    }

    suspend fun savePlatformMedia(
        title: String,
        description: String,
        mediaType: String,
        category: String,
        mediaUrl: String,
        tournamentId: String,
        featured: Boolean
    ): Result<String> {
        return try {
            requireUid()
            val cleanUrl = mediaUrl.trim()
            require(cleanUrl.startsWith("https://")) { "Media URL must begin with https://" }
            val ref = db.collection("platformMedia").document()
            ref.set(
                mapOf(
                    "title" to title.trim().take(120),
                    "description" to description.trim().take(500),
                    "mediaType" to if (mediaType == "VIDEO") "VIDEO" else "PHOTO",
                    "category" to category.trim().ifBlank { "Match Highlights" }.take(40),
                    "mediaUrl" to cleanUrl.take(600),
                    "status" to "APPROVED",
                    "featuredFlag" to featured,
                    "tournamentId" to tournamentId.take(128),
                    "uploaderName" to actorName(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeGlobalAudit("MEDIA_UPLOADED", "MEDIA", ref.id, "", "$title ($mediaType)", "Global media center")
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "platformMedia")
            Result.failure(e)
        }
    }

    suspend fun moderateMedia(media: PlatformMediaDoc, newStatus: String, featured: Boolean): Result<Unit> {
        return try {
            requireUid()
            db.collection("platformMedia").document(media.id)
                .update(mapOf("status" to newStatus, "featuredFlag" to featured)).await()
            writeGlobalAudit("MEDIA_MODERATED", "MEDIA", media.id, media.status, "$newStatus featured=$featured", "Moderation decision")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "platformMedia/${media.id}")
            Result.failure(e)
        }
    }

    suspend fun resolveReport(report: ContentReportDoc, newStatus: String, note: String): Result<Unit> {
        return try {
            requireUid()
            db.collection("contentReports").document(report.id)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "resolutionNote" to note.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            writeGlobalAudit("REPORT_RESOLVED", "REPORT", report.id, report.status, newStatus, note.ifBlank { "Moderation action" })
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "contentReports/${report.id}")
            Result.failure(e)
        }
    }

    suspend fun sendBroadcastNotification(
        title: String,
        body: String,
        category: String,
        audience: String,
        targetId: String
    ): Result<String> {
        return try {
            val uid = requireUid()
            val ref = db.collection("broadcastNotifications").document()
            ref.set(
                mapOf(
                    "title" to title.trim().take(120),
                    "body" to body.trim().take(500),
                    "category" to category.trim().ifBlank { "SYSTEM" }.take(40),
                    "audience" to audience,
                    "targetId" to targetId.trim().take(128),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeGlobalAudit("BROADCAST_SENT", "NOTIFICATION", ref.id, "", "$audience: $title", "Global broadcast dispatched")
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "broadcastNotifications")
            Result.failure(e)
        }
    }

    suspend fun saveApiConfig(
        providerName: String,
        connectionStatus: String,
        syncEnabled: Boolean,
        lastSyncLabel: String,
        dailyQuota: Int,
        usedQuota: Int,
        lastError: String
    ): Result<Unit> {
        return try {
            requireUid()
            db.collection("apiConfigurations").document("primary").set(
                mapOf(
                    "providerName" to providerName.trim().ifBlank { "Live API Proxy" }.take(80),
                    "connectionStatus" to connectionStatus,
                    "syncEnabled" to syncEnabled,
                    "lastSyncLabel" to lastSyncLabel.trim().take(80),
                    "dailyQuota" to dailyQuota.coerceIn(0, 10000000),
                    "usedQuota" to usedQuota.coerceIn(0, 10000000),
                    "lastError" to lastError.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeGlobalAudit("API_CONFIG_UPDATED", "API_CONFIG", "primary", "", "$providerName [$connectionStatus]", "API metadata update (no keys stored)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "apiConfigurations/primary")
            Result.failure(e)
        }
    }

    suspend fun savePlatformSettings(
        platformName: String,
        tagline: String,
        maintenanceMode: Boolean,
        allowRegistrations: Boolean,
        allowTournaments: Boolean,
        sessionTimeoutMinutes: Int,
        requireTwoFactor: Boolean
    ): Result<Unit> {
        return try {
            requireUid()
            db.collection("platformSettings").document("global").set(
                mapOf(
                    "platformName" to platformName.trim().ifBlank { "SG Football" }.take(60),
                    "tagline" to tagline.trim().ifBlank { "Live. Score. Enjoy." }.take(100),
                    "maintenanceMode" to maintenanceMode,
                    "allowNewRegistrations" to allowRegistrations,
                    "allowTournamentCreation" to allowTournaments,
                    "sessionTimeoutMinutes" to sessionTimeoutMinutes.coerceIn(5, 1440),
                    "requireTwoFactorForAdmins" to requireTwoFactor,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeGlobalAudit("SETTINGS_UPDATED", "SETTINGS", "global", "", "maint=$maintenanceMode timeout=${sessionTimeoutMinutes}m", "Platform configuration saved")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "platformSettings/global")
            Result.failure(e)
        }
    }

    suspend fun writeGlobalAudit(
        action: String,
        entityType: String,
        entityId: String,
        previousValue: String,
        newValue: String,
        reason: String
    ) {
        try {
            val user = auth.currentUser ?: return
            db.collection("platformAuditLogs").document().set(
                mapOf(
                    "actorUid" to user.uid,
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
        } catch (_: Exception) {
            // Audit log write failure should never crash main transaction
        }
    }
}
