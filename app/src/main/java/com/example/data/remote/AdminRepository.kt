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
import com.example.domain.MatchClockEngine
import com.example.domain.MatchControlAction
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import java.util.Date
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
            if (auth.currentUser != null) {
                handleFirestoreError(fs ?: error as Exception, operation, path)
            }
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

    // --- Live Match Control Center Mutations (Atomic Transactions) ---
    suspend fun executeMatchControl(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        action: MatchControlAction,
        reason: String = ""
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}/matches/${match.id}"
        return try {
            val uid = requireUid()
            val matchRef = db.collection("tournaments").document(tournament.id).collection("matches").document(match.id)
            val regMinOverride = tournament.matchDurationMinutes.toInt().takeIf { it in 20..180 }

            var prevSummary = "${match.status}/${match.matchPhase} ${match.homeScore}-${match.awayScore}"
            var newSummary = ""

            db.runTransaction { tx ->
                val snap = tx.get(matchRef)
                val fresh = snap.toObject(TournamentMatchDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Match record no longer exists.")
                val nowMillis = System.currentTimeMillis()
                prevSummary = "${fresh.status}/${fresh.matchPhase} ${fresh.homeScore}-${fresh.awayScore}"
                val transition = LiveMatchEngine.computeTransition(fresh, action, nowMillis, regMinOverride)
                if (!transition.valid) {
                    throw InvalidMatchTransitionException(transition.error)
                }
                val updates = transition.updates.toMutableMap().apply {
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                tx.update(matchRef, updates)
                newSummary = "${updates["status"] ?: fresh.status}/${updates["matchPhase"] ?: fresh.matchPhase}"

                if (transition.eventType != null) {
                    val clockSnap = MatchClockEngine.computeSnapshot(fresh, nowMillis)
                    val evRef = matchRef.collection("events").document()
                    tx.set(
                        evRef,
                        mapOf(
                            "ownerId" to fresh.ownerId.ifBlank { tournament.ownerId },
                            "memberUids" to fresh.memberUids.ifEmpty { tournament.memberUids }.ifEmpty { listOf(uid) },
                            "visibility" to fresh.visibility.ifBlank { tournament.visibility.ifBlank { "PUBLIC" } },
                            "matchId" to fresh.id,
                            "teamId" to "",
                            "teamName" to "",
                            "teamSide" to "OFFICIAL",
                            "playerId" to "",
                            "playerName" to "",
                            "assistPlayerId" to "",
                            "assistPlayerName" to "",
                            "eventType" to transition.eventType.name,
                            "minute" to ((updates["minute"] as? Number)?.toInt() ?: clockSnap.minuteForEvent).coerceIn(0, 150),
                            "extraMinute" to clockSnap.extraMinuteForEvent.coerceIn(0, 30),
                            "description" to transition.eventDescription.take(400),
                            "verificationStatus" to "CONFIRMED",
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            writeGlobalAudit(
                action = "MATCH_${action.name}",
                entityType = "MATCH",
                entityId = match.id,
                previousValue = prevSummary,
                newValue = newSummary,
                reason = reason.ifBlank { action.label }
            )
            val transitionTitle = when (action) {
                MatchControlAction.START_MATCH -> "KICKOFF: ${match.homeShort} vs ${match.awayShort}"
                MatchControlAction.HALF_TIME -> "HALF-TIME: ${match.homeShort} ${match.homeScore}-${match.awayScore} ${match.awayShort}"
                MatchControlAction.START_SECOND_HALF -> "2ND HALF: ${match.homeShort} ${match.homeScore}-${match.awayScore} ${match.awayShort}"
                MatchControlAction.END_REGULAR_TIME -> "END OF 90': ${match.homeShort} ${match.homeScore}-${match.awayScore} ${match.awayShort}"
                MatchControlAction.START_EXTRA_TIME -> "EXTRA TIME: ${match.homeShort} ${match.homeScore}-${match.awayScore} ${match.awayShort}"
                MatchControlAction.START_SHOOTOUT -> "PENALTIES: ${match.homeShort} vs ${match.awayShort}"
                MatchControlAction.CONFIRM_FULL_TIME -> "FULL-TIME: ${match.homeShort} ${match.homeScore}-${match.awayScore} ${match.awayShort}"
                else -> ""
            }
            if (transitionTitle.isNotBlank()) {
                val category = when (action) {
                    MatchControlAction.START_MATCH -> "KICKOFF"
                    MatchControlAction.HALF_TIME -> "HALF_TIME"
                    MatchControlAction.CONFIRM_FULL_TIME -> "FULL_TIME"
                    else -> "MATCH_START"
                }
                emitBroadcast(
                    title = transitionTitle,
                    body = "${tournament.name} · ${match.homeTeamName} vs ${match.awayTeamName} (${action.label})",
                    category = category,
                    audience = "TOURNAMENT_FOLLOWERS",
                    targetId = tournament.id,
                    uid = uid
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: InvalidMatchTransitionException) {
            Result.failure(e)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTournamentLivePreview(
        tournament: TournamentDoc,
        livePreviewEnabled: Boolean,
        liveStreamUrl: String,
        livePreviewMessage: String,
        shareSlug: String
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}"
        return try {
            requireUid()
            val cleanUrl = liveStreamUrl.trim()
            if (cleanUrl.isNotEmpty() && !cleanUrl.startsWith("https://")) {
                return Result.failure(IllegalArgumentException("Live stream URL must start with https://"))
            }
            val cleanSlug = shareSlug.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "-").trim('-').take(64)
            val payload = mapOf(
                "livePreviewEnabled" to livePreviewEnabled,
                "liveStreamUrl" to cleanUrl.take(500),
                "livePreviewMessage" to livePreviewMessage.trim().take(300),
                "shareSlug" to cleanSlug,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("tournaments").document(tournament.id).update(payload).await()
            writeGlobalAudit(
                "TOURNAMENT_LIVE_PREVIEW",
                "TOURNAMENT",
                tournament.id,
                if (tournament.livePreviewEnabled) "ENABLED" else "DISABLED",
                if (livePreviewEnabled) "ENABLED ($cleanSlug)" else "DISABLED",
                "Updated public live preview broadcast settings"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private class InvalidMatchTransitionException(message: String) : IllegalStateException(message)

    /** Configures stoppage / added time (in minutes) while keeping the running match clock active. */
    suspend fun setMatchStoppageMinutes(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        stoppageMinutes: Int
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}/matches/${match.id}"
        return try {
            val uid = requireUid()
            val clamped = stoppageMinutes.coerceIn(0, 30)
            val matchRef = db.collection("tournaments").document(tournament.id).collection("matches").document(match.id)
            val clockSnap = MatchClockEngine.computeSnapshot(match)
            val batch = db.batch()
            batch.update(
                matchRef,
                mapOf(
                    "stoppageTime" to clamped.toLong(),
                    "stoppageTimeSeconds" to (clamped * 60L),
                    "lastClockUpdateAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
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
                    "eventType" to LiveEventType.STOPPAGE_ADDED.name,
                    "minute" to clockSnap.minuteForEvent.coerceIn(0, 150),
                    "extraMinute" to 0,
                    "description" to "Stoppage time set to +$clamped min (${clockSnap.periodLabel}).",
                    "verificationStatus" to "CONFIRMED",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            writeGlobalAudit(
                action = "MATCH_STOPPAGE_SET",
                entityType = "MATCH",
                entityId = match.id,
                previousValue = "+${match.stoppageTime}'",
                newValue = "+$clamped'",
                reason = "Operator updated stoppage time"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Authorized correction of the official kickoff timestamp (adjusts running clock cleanly). */
    suspend fun correctKickoffTimestamp(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        offsetMinutesDelta: Int,
        reason: String
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}/matches/${match.id}"
        return try {
            requireUid()
            val matchRef = db.collection("tournaments").document(tournament.id).collection("matches").document(match.id)
            val deltaMillis = offsetMinutesDelta * 60_000L
            var updatedDesc = ""
            db.runTransaction { tx ->
                val snap = tx.get(matchRef)
                val fresh = snap.toObject(TournamentMatchDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Match record not found.")
                val nowMs = System.currentTimeMillis()
                val baseKickoff = fresh.kickoffAt?.toDate()?.time ?: nowMs
                val newKickoff = (baseKickoff + deltaMillis).coerceAtMost(nowMs)
                val updates = mutableMapOf<String, Any>(
                    "kickoffAt" to Timestamp(Date(newKickoff)),
                    "lastClockUpdateAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (fresh.periodStartedAt != null && fresh.matchPhase == "FIRST_HALF") {
                    val baseStart = fresh.periodStartedAt.toDate().time
                    val newStart = (baseStart + deltaMillis).coerceAtMost(nowMs)
                    updates["periodStartedAt"] = Timestamp(Date(newStart))
                    val newElapsed = ((nowMs - newStart) / 1000L).coerceAtLeast(0L) + fresh.accumulatedElapsedSeconds
                    updates["minute"] = (newElapsed / 60L).coerceIn(0L, 150L)
                }
                tx.update(matchRef, updates)
                updatedDesc = "Kickoff adjusted by ${if (offsetMinutesDelta >= 0) "+" else ""}${offsetMinutesDelta}m"
            }.await()
            writeGlobalAudit(
                action = "MATCH_KICKOFF_CORRECTED",
                entityType = "MATCH",
                entityId = match.id,
                previousValue = match.kickoffAt?.toDate()?.toString() ?: "unset",
                newValue = updatedDesc,
                reason = reason.ifBlank { "Authorized kickoff timestamp correction" }
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Authorized edit of a recorded event's match minute / extra minute with audit trail. */
    suspend fun updateMatchEventTime(
        tournamentId: String,
        matchId: String,
        event: MatchEventDoc,
        newMinute: Int,
        newExtraMinute: Int,
        reason: String
    ): Result<Unit> {
        val path = "tournaments/$tournamentId/matches/$matchId/events/${event.id}"
        return try {
            requireUid()
            val m = newMinute.coerceIn(0, 150)
            val ext = newExtraMinute.coerceIn(0, 30)
            db.collection("tournaments").document(tournamentId)
                .collection("matches").document(matchId)
                .collection("events").document(event.id)
                .update(
                    mapOf(
                        "minute" to m,
                        "extraMinute" to ext,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            writeGlobalAudit(
                action = "EVENT_TIME_CORRECTED",
                entityType = "MATCH_EVENT",
                entityId = event.id,
                previousValue = MatchClockEngine.formatEventMinute(event.minute.toInt(), event.extraMinute.toInt()),
                newValue = MatchClockEngine.formatEventMinute(m, ext),
                reason = reason.ifBlank { "Authorized event timestamp correction" }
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
                val scoreUpdate = mutableMapOf<String, Any>(
                    scoreField to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (match.periodStartedAt == null && match.kickoffAt == null) {
                    scoreUpdate["minute"] = minute.coerceIn(0, 150)
                }
                batch.update(matchRef, scoreUpdate)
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
            val broadcastInfo = when {
                eventType.isGoal -> {
                    val side = LiveMatchEngine.scoreSideForGoal(teamSide, eventType)
                    val h = if (side == "HOME") match.homeScore + 1 else match.homeScore
                    val a = if (side == "AWAY") match.awayScore + 1 else match.awayScore
                    Triple(
                        "GOAL! ${match.homeShort} $h-$a ${match.awayShort}",
                        "$minute' ${eventType.label}: ${playerName.ifBlank { teamName }}${if (assistPlayerName.isNotBlank()) " (ast. $assistPlayerName)" else ""}",
                        if (eventType == LiveEventType.PENALTY_GOAL) "PENALTY" else if (eventType == LiveEventType.OWN_GOAL) "OWN_GOAL" else "GOAL"
                    )
                }
                eventType == LiveEventType.RED_CARD || eventType == LiveEventType.SECOND_YELLOW -> Triple(
                    "RED CARD: ${match.homeShort} vs ${match.awayShort} ($minute')",
                    "${eventType.label} for ${playerName.ifBlank { teamName }}. ${description.trim()}".trim(),
                    eventType.name
                )
                eventType == LiveEventType.YELLOW_CARD -> Triple(
                    "YELLOW CARD: ${match.homeShort} vs ${match.awayShort} ($minute')",
                    "Booked: ${playerName.ifBlank { teamName }}.",
                    "YELLOW_CARD"
                )
                eventType == LiveEventType.SUBSTITUTION -> Triple(
                    "SUB: ${match.homeShort} vs ${match.awayShort} ($minute')",
                    description.trim().ifBlank { "${playerName.ifBlank { teamName }} substitution." },
                    "SUBSTITUTION"
                )
                eventType == LiveEventType.PENALTY_AWARDED -> Triple(
                    "PENALTY! ${match.homeShort} vs ${match.awayShort} ($minute')",
                    "Penalty awarded to ${teamName.ifBlank { teamSide }}.",
                    "PENALTY"
                )
                else -> null
            }
            if (broadcastInfo != null) {
                emitBroadcast(
                    title = broadcastInfo.first,
                    body = broadcastInfo.second,
                    category = broadcastInfo.third,
                    audience = "TOURNAMENT_FOLLOWERS",
                    targetId = tournament.id,
                    uid = uid
                )
            }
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

    /**
     * Atomic, idempotent Quick Goal Entry transaction.
     * Uses idempotencyKey as the event document ID so double-taps or network retries
     * can NEVER create duplicate goals or double-increment scores/stats.
     */
    suspend fun recordQuickGoal(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        idempotencyKey: String,
        teamSide: String,
        teamId: String,
        teamName: String,
        scorerPlayerId: String,
        scorerPlayerName: String,
        assistPlayerId: String,
        assistPlayerName: String,
        goalType: LiveEventType,
        matchMinute: Int,
        extraMinute: Int,
        period: String,
        description: String,
        mediaUrl: String = "",
        mediaType: String = ""
    ): Result<String> {
        val safeKey = idempotencyKey.replace(Regex("[^A-Za-z0-9_-]"), "").take(80).ifBlank {
            "g_${System.currentTimeMillis()}"
        }
        val path = "tournaments/${tournament.id}/matches/${match.id}/events/$safeKey"
        return try {
            val uid = requireUid()
            require(goalType.isGoal) { "Selected event type is not an official match goal." }

            val matchRef = db.collection("tournaments").document(tournament.id).collection("matches").document(match.id)
            val evRef = matchRef.collection("events").document(safeKey)
            val playersCol = db.collection("tournaments").document(tournament.id).collection("players")
            val effectiveAssistId = if (goalType == LiveEventType.OWN_GOAL || goalType == LiveEventType.PENALTY_GOAL || assistPlayerId == scorerPlayerId) "" else assistPlayerId
            val effectiveAssistName = if (effectiveAssistId.isBlank() && (goalType == LiveEventType.OWN_GOAL || goalType == LiveEventType.PENALTY_GOAL)) "" else assistPlayerName.trim().take(80)

            var finalHome = match.homeScore.toInt()
            var finalAway = match.awayScore.toInt()
            var commentary = ""

            db.runTransaction { tx ->
                // 1. ALL READS FIRST
                val evSnap = tx.get(evRef)
                if (evSnap.exists()) {
                    throw IllegalStateException("Goal already recorded (duplicate prevented).")
                }
                val mSnap = tx.get(matchRef)
                val status = mSnap.getString("status") ?: ""
                if (status != "LIVE") {
                    throw IllegalStateException("Match must be LIVE to record a quick goal.")
                }
                val curHome = mSnap.getLong("homeScore") ?: 0L
                val curAway = mSnap.getLong("awayScore") ?: 0L
                val hShort = mSnap.getString("homeShort").orEmpty().ifBlank { match.homeShort.ifBlank { "HOM" } }
                val aShort = mSnap.getString("awayShort").orEmpty().ifBlank { match.awayShort.ifBlank { "AWY" } }

                val scorerRef = if (scorerPlayerId.isNotBlank() && goalType != LiveEventType.OWN_GOAL) playersCol.document(scorerPlayerId) else null
                val scorerSnap = scorerRef?.let { tx.get(it) }
                val assistRef = if (effectiveAssistId.isNotBlank()) playersCol.document(effectiveAssistId) else null
                val assistSnap = assistRef?.let { tx.get(it) }

                // 2. COMPUTE NEW SCORE & COMMENTARY
                val creditSide = LiveMatchEngine.scoreSideForGoal(teamSide, goalType)
                val newHome = if (creditSide == "HOME") curHome + 1L else curHome
                val newAway = if (creditSide == "AWAY") curAway + 1L else curAway
                finalHome = newHome.toInt()
                finalAway = newAway.toInt()

                val minLabel = MatchClockEngine.formatEventMinute(matchMinute.coerceIn(0, 150), extraMinute.coerceIn(0, 30))
                commentary = LiveMatchEngine.formatGoalCommentary(
                    scorerName = scorerPlayerName,
                    teamName = teamName,
                    eventType = goalType,
                    minuteLabel = minLabel,
                    assistName = effectiveAssistName,
                    homeShort = hShort,
                    newHomeScore = finalHome,
                    newAwayScore = finalAway,
                    awayShort = aShort,
                    description = description
                )

                // 3. ALL WRITES
                val evData = mutableMapOf<String, Any>(
                    "ownerId" to tournament.ownerId,
                    "memberUids" to tournament.memberUids,
                    "visibility" to tournament.visibility,
                    "matchId" to match.id,
                    "tournamentId" to tournament.id,
                    "teamId" to teamId.take(128),
                    "teamName" to teamName.take(80),
                    "teamSide" to teamSide,
                    "playerId" to scorerPlayerId.take(128),
                    "playerName" to scorerPlayerName.trim().take(80),
                    "assistPlayerId" to effectiveAssistId.take(128),
                    "assistPlayerName" to effectiveAssistName,
                    "eventType" to goalType.name,
                    "minute" to matchMinute.coerceIn(0, 150),
                    "extraMinute" to extraMinute.coerceIn(0, 30),
                    "period" to period.take(40),
                    "description" to commentary,
                    "mediaUrl" to mediaUrl.trim().take(500),
                    "mediaType" to mediaType.trim().take(20),
                    "isPenaltyInPlay" to (goalType == LiveEventType.PENALTY_GOAL),
                    "verificationStatus" to "CONFIRMED",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.set(evRef, evData)

                tx.update(
                    matchRef,
                    mapOf(
                        "homeScore" to newHome,
                        "awayScore" to newAway,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (scorerRef != null && scorerSnap != null && scorerSnap.exists()) {
                    val curGoals = scorerSnap.getLong("goals") ?: 0L
                    val curApps = scorerSnap.getLong("appearances") ?: 0L
                    val pUpdates = mutableMapOf<String, Any>(
                        "goals" to curGoals + 1L,
                        "appearances" to curApps.coerceAtLeast(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (goalType == LiveEventType.PENALTY_GOAL) {
                        val curPens = scorerSnap.getLong("penalties") ?: 0L
                        pUpdates["penalties"] = curPens + 1L
                    }
                    tx.update(scorerRef, pUpdates)
                }

                if (assistRef != null && assistSnap != null && assistSnap.exists()) {
                    val curAst = assistSnap.getLong("assists") ?: 0L
                    tx.update(
                        assistRef,
                        mapOf("assists" to curAst + 1L, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
            }.await()

            writeGlobalAudit(
                action = "QUICK_GOAL_RECORDED",
                entityType = "MATCH_EVENT",
                entityId = safeKey,
                previousValue = "${match.homeScore}-${match.awayScore}",
                newValue = "$finalHome-$finalAway · ${goalType.label} · ${scorerPlayerName.ifBlank { "Unlisted" }} ($matchMinute')",
                reason = description.ifBlank { "Quick Goal Entry" }
            )

            // Best-effort follower broadcast notification (never blocks goal recording for non-platform tournament owners)
            runCatching {
                db.collection("broadcastNotifications").document().set(
                    mapOf(
                        "title" to "GOAL! ${match.homeShort} $finalHome-$finalAway ${match.awayShort}".take(120),
                        "body" to commentary.take(500),
                        "category" to "GOAL",
                        "audience" to "TOURNAMENT_FOLLOWERS",
                        "targetId" to tournament.id,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(safeKey)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Transactional goal correction — updates scorer, assist, goal type (even OWN_GOAL flips!),
     * minute/stoppage minute, and description while keeping match score and player stats 100% consistent.
     */
    suspend fun correctGoalEvent(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        oldEvent: MatchEventDoc,
        newScorerId: String,
        newScorerName: String,
        newAssistId: String,
        newAssistName: String,
        newGoalType: LiveEventType,
        newMinute: Int,
        newExtraMinute: Int,
        newDescription: String,
        reason: String
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}/matches/${match.id}/events/${oldEvent.id}"
        return try {
            val uid = requireUid()
            require(newGoalType.isGoal) { "Correction type must be a valid goal type." }
            require(reason.isNotBlank()) { "A correction reason is required for the audit log." }
            if (oldEvent.verificationStatus == "REVERSED") {
                return Result.failure(IllegalStateException("Cannot edit a reversed goal."))
            }

            val oldType = LiveEventType.fromRaw(oldEvent.eventType)
            val matchRef = db.collection("tournaments").document(tournament.id).collection("matches").document(match.id)
            val evRef = matchRef.collection("events").document(oldEvent.id)
            val playersCol = db.collection("tournaments").document(tournament.id).collection("players")

            val effectiveNewAssistId = if (newGoalType == LiveEventType.OWN_GOAL || newGoalType == LiveEventType.PENALTY_GOAL || newAssistId == newScorerId) "" else newAssistId
            val effectiveNewAssistName = if (effectiveNewAssistId.isBlank() && (newGoalType == LiveEventType.OWN_GOAL || newGoalType == LiveEventType.PENALTY_GOAL)) "" else newAssistName.trim().take(80)

            val playerIdsToRead = listOfNotNull(
                oldEvent.playerId.takeIf { it.isNotBlank() },
                oldEvent.assistPlayerId.takeIf { it.isNotBlank() },
                newScorerId.takeIf { it.isNotBlank() },
                effectiveNewAssistId.takeIf { it.isNotBlank() }
            ).distinct()

            db.runTransaction { tx ->
                // 1. ALL READS FIRST
                val mSnap = tx.get(matchRef)
                val evSnap = tx.get(evRef)
                if (!evSnap.exists()) throw IllegalStateException("Goal event no longer exists.")
                if (evSnap.getString("verificationStatus") == "REVERSED") {
                    throw IllegalStateException("Goal was already reversed.")
                }

                val playerSnaps = playerIdsToRead.associateWith { tx.get(playersCol.document(it)) }

                // 2. SCORE DELTA (handles switching to/from OWN_GOAL)
                var curHome = mSnap.getLong("homeScore") ?: 0L
                var curAway = mSnap.getLong("awayScore") ?: 0L
                val oldCreditSide = LiveMatchEngine.scoreSideForGoal(oldEvent.teamSide, oldType)
                val newCreditSide = LiveMatchEngine.scoreSideForGoal(oldEvent.teamSide, newGoalType)
                if (oldCreditSide != newCreditSide) {
                    if (oldCreditSide == "HOME") {
                        curHome = (curHome - 1L).coerceAtLeast(0L)
                        curAway += 1L
                    } else {
                        curAway = (curAway - 1L).coerceAtLeast(0L)
                        curHome += 1L
                    }
                }

                // 3. ACCUMULATE PLAYER STAT DELTAS PER PLAYER ID
                val goalDeltas = mutableMapOf<String, Long>()
                val penDeltas = mutableMapOf<String, Long>()
                val assistDeltas = mutableMapOf<String, Long>()

                if (oldEvent.playerId.isNotBlank() && oldType != LiveEventType.OWN_GOAL) {
                    goalDeltas[oldEvent.playerId] = (goalDeltas[oldEvent.playerId] ?: 0L) - 1L
                    if (oldType == LiveEventType.PENALTY_GOAL) {
                        penDeltas[oldEvent.playerId] = (penDeltas[oldEvent.playerId] ?: 0L) - 1L
                    }
                }
                if (newScorerId.isNotBlank() && newGoalType != LiveEventType.OWN_GOAL) {
                    goalDeltas[newScorerId] = (goalDeltas[newScorerId] ?: 0L) + 1L
                    if (newGoalType == LiveEventType.PENALTY_GOAL) {
                        penDeltas[newScorerId] = (penDeltas[newScorerId] ?: 0L) + 1L
                    }
                }
                if (oldEvent.assistPlayerId.isNotBlank()) {
                    assistDeltas[oldEvent.assistPlayerId] = (assistDeltas[oldEvent.assistPlayerId] ?: 0L) - 1L
                }
                if (effectiveNewAssistId.isNotBlank()) {
                    assistDeltas[effectiveNewAssistId] = (assistDeltas[effectiveNewAssistId] ?: 0L) + 1L
                }

                // 4. ALL WRITES
                val minLabel = MatchClockEngine.formatEventMinute(newMinute.coerceIn(0, 150), newExtraMinute.coerceIn(0, 30))
                val updatedCommentary = LiveMatchEngine.formatGoalCommentary(
                    scorerName = newScorerName,
                    teamName = oldEvent.teamName,
                    eventType = newGoalType,
                    minuteLabel = minLabel,
                    assistName = effectiveNewAssistName,
                    homeShort = match.homeShort.ifBlank { "HOM" },
                    newHomeScore = curHome.toInt(),
                    newAwayScore = curAway.toInt(),
                    awayShort = match.awayShort.ifBlank { "AWY" },
                    description = newDescription
                )

                tx.update(
                    evRef,
                    mapOf(
                        "playerId" to newScorerId.take(128),
                        "playerName" to newScorerName.trim().take(80),
                        "assistPlayerId" to effectiveNewAssistId.take(128),
                        "assistPlayerName" to effectiveNewAssistName,
                        "eventType" to newGoalType.name,
                        "minute" to newMinute.coerceIn(0, 150),
                        "extraMinute" to newExtraMinute.coerceIn(0, 30),
                        "description" to updatedCommentary,
                        "isPenaltyInPlay" to (newGoalType == LiveEventType.PENALTY_GOAL),
                        "correctedBy" to uid,
                        "correctionReason" to reason.trim().take(240),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (oldCreditSide != newCreditSide) {
                    tx.update(matchRef, mapOf("homeScore" to curHome, "awayScore" to curAway, "updatedAt" to FieldValue.serverTimestamp()))
                }

                playerIdsToRead.forEach { pid ->
                    val snap = playerSnaps[pid] ?: return@forEach
                    if (!snap.exists()) return@forEach
                    val dg = goalDeltas[pid] ?: 0L
                    val dp = penDeltas[pid] ?: 0L
                    val da = assistDeltas[pid] ?: 0L
                    if (dg != 0L || dp != 0L || da != 0L) {
                        val upd = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                        if (dg != 0L) upd["goals"] = ((snap.getLong("goals") ?: 0L) + dg).coerceAtLeast(0L)
                        if (dp != 0L) upd["penalties"] = ((snap.getLong("penalties") ?: 0L) + dp).coerceAtLeast(0L)
                        if (da != 0L) upd["assists"] = ((snap.getLong("assists") ?: 0L) + da).coerceAtLeast(0L)
                        tx.update(playersCol.document(pid), upd)
                    }
                }
            }.await()

            writeGlobalAudit(
                action = "GOAL_CORRECTED",
                entityType = "MATCH_EVENT",
                entityId = oldEvent.id,
                previousValue = "${oldType.label} ${oldEvent.minute}' · ${oldEvent.playerName.ifBlank { "Unlisted" }}",
                newValue = "${newGoalType.label} $newMinute' · ${newScorerName.ifBlank { "Unlisted" }}",
                reason = reason.trim()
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
                .update(mapOf("status" to newStatus, "accountStatus" to newStatus, "updatedAt" to FieldValue.serverTimestamp())).await()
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

    private suspend fun emitBroadcast(
        title: String,
        body: String,
        category: String,
        audience: String,
        targetId: String,
        uid: String
    ) {
        // Best-effort follower broadcast (rules restrict broadcast writes to platform admins)
        runCatching {
            db.collection("broadcastNotifications").document().set(
                mapOf(
                    "title" to title.trim().ifBlank { "SG Football" }.take(120),
                    "body" to body.trim().ifBlank { title }.take(500),
                    "category" to category.take(40),
                    "audience" to audience,
                    "targetId" to targetId.take(128),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }
}
