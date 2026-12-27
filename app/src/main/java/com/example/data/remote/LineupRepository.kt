package com.example.data.remote

import com.example.data.model.DraftBenchEntry
import com.example.data.model.DraftLineupSlot
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.LineupPlayerDoc
import com.example.data.model.LineupStatus
import com.example.data.model.LiveEventType
import com.example.data.model.MatchLineupDoc
import com.example.data.model.MatchSubstitutionDoc
import com.example.data.model.SubstitutionReason
import com.example.data.model.TeamPlayerLinkDoc
import com.example.data.model.TournamentDoc
import com.example.data.model.TournamentMatchDoc
import com.example.data.model.TournamentPlayerDoc
import com.example.domain.FormationCatalog
import com.example.domain.MatchClockEngine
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Manages SG Football's Lineup Builder & Live Substitution System across:
 * - /teams (existing global registry)
 * - /players (existing global registry — zero duplicates)
 * - /teamPlayers (global team-player membership links)
 * - /matchLineups (per-match, per-team formation & publish state)
 * - /lineupPlayers (match-specific starting XI & bench records — isolated from other tournaments)
 * - /matchSubstitutions (append-only substitution audit history)
 * - /tournaments/{tId}/matches/{mId}/events (synced live timeline)
 */
class LineupRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in before managing lineups.")

    private fun actorLabel(): String =
        auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email?.substringBefore("@")
            ?: "Operator"

    private fun nowTimeLabel(): String =
        SimpleDateFormat("HH:mm", Locale.US).format(Date())

    private fun <T> Flow<T>.logErrors(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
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

    fun lineupDocId(tournamentId: String, matchId: String, teamSide: String): String =
        "${tournamentId}_${matchId}_${teamSide.uppercase()}"
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .take(120)

    private fun lineupPlayerDocId(lineupId: String, playerId: String): String =
        "${lineupId}_${playerId}"
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .take(120)

    fun observeMatchLineups(tournamentId: String, matchId: String): Flow<List<MatchLineupDoc>> = flow {
        val uid = requireUid()
        if (tournamentId.isBlank() || matchId.isBlank()) {
            emit(emptyList()); return@flow
        }
        emitAll(
            db.collection("matchLineups")
                .whereEqualTo("tournamentId", tournamentId)
                .whereEqualTo("matchId", matchId)
                .snapshots()
                .map { s -> s.toObjects(MatchLineupDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logErrors(uid, OperationType.LIST, "matchLineups")
        )
    }

    private fun resolveIsOnPitch(doc: DocumentSnapshot): Boolean {
        val role = doc.getString("role") ?: "STARTING_XI"
        val subbedOffMin = doc.getLong("subbedOffMinute") ?: -1L
        val subbedOnMin = doc.getLong("subbedOnMinute") ?: -1L
        val rawOnPitch = doc.getBoolean("isOnPitch")
        return when {
            rawOnPitch == null -> role == "STARTING_XI"
            role == "SUBSTITUTE" && subbedOnMin < 0L && subbedOffMin < 0L -> false
            role == "STARTING_XI" && subbedOnMin < 0L && subbedOffMin < 0L -> true
            else -> rawOnPitch
        }
    }

    fun observeMatchLineupPlayers(tournamentId: String, matchId: String): Flow<List<LineupPlayerDoc>> = flow {
        val uid = requireUid()
        if (tournamentId.isBlank() || matchId.isBlank()) {
            emit(emptyList()); return@flow
        }
        emitAll(
            db.collection("lineupPlayers")
                .whereEqualTo("tournamentId", tournamentId)
                .whereEqualTo("matchId", matchId)
                .snapshots()
                .map { s ->
                    s.documents.mapNotNull { doc ->
                        val base = doc.toObject(LineupPlayerDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: return@mapNotNull null
                        base.copy(
                            isCaptain = doc.getBoolean("isCaptain") ?: base.isCaptain,
                            isViceCaptain = doc.getBoolean("isViceCaptain") ?: base.isViceCaptain,
                            isOnPitch = resolveIsOnPitch(doc)
                        )
                    }.sortedWith(compareBy({ it.slotIndex < 0 }, { it.slotIndex }, { it.shirtNumber }))
                }
                .logErrors(uid, OperationType.LIST, "lineupPlayers")
        )
    }

    fun observeMatchSubstitutions(tournamentId: String, matchId: String): Flow<List<MatchSubstitutionDoc>> = flow {
        val uid = requireUid()
        if (tournamentId.isBlank() || matchId.isBlank()) {
            emit(emptyList()); return@flow
        }
        emitAll(
            db.collection("matchSubstitutions")
                .whereEqualTo("tournamentId", tournamentId)
                .whereEqualTo("matchId", matchId)
                .snapshots()
                .map { s ->
                    s.documents.mapNotNull { doc ->
                        val base = doc.toObject(MatchSubstitutionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: return@mapNotNull null
                        base.copy(isException = doc.getBoolean("isException") ?: base.isException)
                    }.sortedWith(compareByDescending<MatchSubstitutionDoc> { it.minute }.thenByDescending { it.extraMinute })
                }
                .logErrors(uid, OperationType.LIST, "matchSubstitutions")
        )
    }

    /**
     * Validates lineup rules:
     * - Drafts allow incomplete rosters
     * - CONFIRMED & PUBLISHED require exactly 11 starting players and at least 1 GK
     */
    fun validateLineupForTargetStatus(
        slots: List<DraftLineupSlot>,
        targetStatus: LineupStatus
    ): String? {
        if (targetStatus == LineupStatus.DRAFT) return null
        val filled = slots.filter { it.player != null }
        if (filled.size != 11) {
            return "Starting XI requires 11 players (${filled.size}/11 assigned). Save as Draft if incomplete."
        }
        val duplicateIds = filled.mapNotNull { it.player?.id }.groupBy { it }.filterValues { it.size > 1 }.keys
        if (duplicateIds.isNotEmpty()) {
            return "A player cannot occupy more than one starting position."
        }
        val gkCount = filled.count { FormationCatalog.isGoalkeeper(it.effectivePosition) }
        if (gkCount != 1) {
            return "Starting XI must include exactly 1 Goalkeeper (GK) — currently $gkCount."
        }
        return null
    }

    /**
     * Saves or publishes a match lineup (matchLineups + lineupPlayers) atomically.
     * Removes any previously assigned lineupPlayers that are no longer in Starting XI or Bench
     * WITHOUT modifying global player records or any other tournament's squad.
     */
    suspend fun saveLineup(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        teamSide: String,
        teamId: String,
        teamName: String,
        teamShort: String,
        teamColorHex: String,
        coachName: String,
        formation: String,
        slots: List<DraftLineupSlot>,
        bench: List<DraftBenchEntry>,
        captainPlayerId: String,
        viceCaptainPlayerId: String,
        maxSubstitutions: Int,
        extraTimeExtraSub: Boolean,
        targetStatus: LineupStatus,
        existingLineup: MatchLineupDoc?,
        existingLineupPlayers: List<LineupPlayerDoc>
    ): Result<String> {
        val side = if (teamSide.equals("AWAY", ignoreCase = true)) "AWAY" else "HOME"
        val lineupId = lineupDocId(tournament.id, match.id, side)
        return try {
            val uid = requireUid()
            val err = validateLineupForTargetStatus(slots, targetStatus)
            if (err != null) return Result.failure(IllegalStateException(err))

            val starterIds = slots.mapNotNull { it.player?.id }.toSet()
            val cleanBench = bench.filter { it.player.id !in starterIds }.distinctBy { it.player.id }

            val lineupRef = db.collection("matchLineups").document(lineupId)
            val existingHist = existingLineup?.historySummary.orEmpty()
            val historyEntry = buildString {
                append("${nowTimeLabel()} · ${actorLabel()} ")
                when (targetStatus) {
                    LineupStatus.DRAFT -> append("saved draft ($formation, ${starterIds.size} XI / ${cleanBench.size} Subs)")
                    LineupStatus.CONFIRMED -> append("confirmed XI ($formation)")
                    LineupStatus.PUBLISHED -> append("published lineup ($formation)")
                }
                if (existingLineup != null && existingLineup.formation != formation) {
                    append(" [Formation: ${existingLineup.formation} → $formation]")
                }
            }.take(160)
            val nextHistory = (listOf(historyEntry) + existingHist).take(25)

            val batch = db.batch()
            val lineupData = mutableMapOf<String, Any>(
                "ownerId" to tournament.ownerId,
                "memberUids" to tournament.memberUids,
                "visibility" to tournament.visibility,
                "tournamentId" to tournament.id,
                "matchId" to match.id,
                "teamId" to teamId.take(128),
                "teamSide" to side,
                "teamName" to teamName.take(80),
                "teamShort" to teamShort.take(12),
                "teamColorHex" to teamColorHex.take(12),
                "coachName" to coachName.take(80),
                "formation" to formation.take(24),
                "status" to targetStatus.name,
                "captainPlayerId" to captainPlayerId.take(128),
                "viceCaptainPlayerId" to viceCaptainPlayerId.take(128),
                "maxSubstitutions" to maxSubstitutions.coerceIn(1, 15).toLong(),
                "extraTimeExtraSub" to extraTimeExtraSub,
                "substitutionsUsed" to (existingLineup?.substitutionsUsed ?: 0L),
                "substitutionWindowsUsed" to (existingLineup?.substitutionWindowsUsed ?: 0L),
                "historySummary" to nextHistory,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingLineup == null) {
                lineupData["createdAt"] = FieldValue.serverTimestamp()
            }
            if (targetStatus == LineupStatus.PUBLISHED) {
                lineupData["publishedAt"] = FieldValue.serverTimestamp()
            } else if (existingLineup?.publishedAt != null) {
                lineupData["publishedAt"] = existingLineup.publishedAt
            }
            batch.set(lineupRef, lineupData)

            val keptDocIds = mutableSetOf<String>()
            val existingByPlayerId = existingLineupPlayers.associateBy { it.playerId }

            slots.forEach { slot ->
                val p = slot.player ?: return@forEach
                val docId = lineupPlayerDocId(lineupId, p.id)
                keptDocIds.add(docId)
                val prev = existingByPlayerId[p.id]
                val pData = mutableMapOf<String, Any>(
                    "ownerId" to tournament.ownerId,
                    "memberUids" to tournament.memberUids,
                    "visibility" to tournament.visibility,
                    "lineupId" to lineupId,
                    "tournamentId" to tournament.id,
                    "matchId" to match.id,
                    "teamId" to teamId.take(128),
                    "teamSide" to side,
                    "playerId" to p.id,
                    "globalPlayerId" to p.globalPlayerId.take(128),
                    "fullName" to p.fullName.take(80),
                    "photoUrl" to p.photoUrl.take(500),
                    "nationality" to p.nationality.take(60),
                    "shirtNumber" to slot.effectiveShirtNumber.coerceIn(0, 99).toLong(),
                    "primaryPosition" to p.position.take(12),
                    "assignedPosition" to slot.effectivePosition.take(12),
                    "role" to "STARTING_XI",
                    "slotIndex" to slot.slotIndex.toLong(),
                    "pitchX" to slot.pitchX.coerceIn(0.05f, 0.95f).toDouble(),
                    "pitchY" to slot.pitchY.coerceIn(0.05f, 0.95f).toDouble(),
                    "isCaptain" to (p.id == captainPlayerId),
                    "isViceCaptain" to (p.id == viceCaptainPlayerId),
                    "isOnPitch" to (if (prev != null && (prev.subbedOffMinute >= 0L || prev.subbedOnMinute >= 0L)) prev.isOnPitch else true),
                    "subbedOffMinute" to (prev?.subbedOffMinute ?: -1L),
                    "subbedOnMinute" to (prev?.subbedOnMinute ?: -1L),
                    "minutesPlayed" to (prev?.minutesPlayed ?: 0L),
                    "yellowCards" to (prev?.yellowCards ?: 0L),
                    "redCards" to (prev?.redCards ?: 0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (prev == null) pData["createdAt"] = FieldValue.serverTimestamp()
                batch.set(db.collection("lineupPlayers").document(docId), pData)
            }

            cleanBench.forEach { b ->
                val p = b.player
                val docId = lineupPlayerDocId(lineupId, p.id)
                keptDocIds.add(docId)
                val prev = existingByPlayerId[p.id]
                val pData = mutableMapOf<String, Any>(
                    "ownerId" to tournament.ownerId,
                    "memberUids" to tournament.memberUids,
                    "visibility" to tournament.visibility,
                    "lineupId" to lineupId,
                    "tournamentId" to tournament.id,
                    "matchId" to match.id,
                    "teamId" to teamId.take(128),
                    "teamSide" to side,
                    "playerId" to p.id,
                    "globalPlayerId" to p.globalPlayerId.take(128),
                    "fullName" to p.fullName.take(80),
                    "photoUrl" to p.photoUrl.take(500),
                    "nationality" to p.nationality.take(60),
                    "shirtNumber" to b.effectiveShirtNumber.coerceIn(0, 99).toLong(),
                    "primaryPosition" to p.position.take(12),
                    "assignedPosition" to b.effectivePosition.take(12),
                    "role" to "SUBSTITUTE",
                    "slotIndex" to -1L,
                    "pitchX" to 0.5,
                    "pitchY" to 0.95,
                    "isCaptain" to (p.id == captainPlayerId),
                    "isViceCaptain" to (p.id == viceCaptainPlayerId),
                    "isOnPitch" to (if (prev != null && (prev.subbedOffMinute >= 0L || prev.subbedOnMinute >= 0L)) prev.isOnPitch else false),
                    "subbedOffMinute" to (prev?.subbedOffMinute ?: -1L),
                    "subbedOnMinute" to (prev?.subbedOnMinute ?: -1L),
                    "minutesPlayed" to (prev?.minutesPlayed ?: 0L),
                    "yellowCards" to (prev?.yellowCards ?: 0L),
                    "redCards" to (prev?.redCards ?: 0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (prev == null) pData["createdAt"] = FieldValue.serverTimestamp()
                batch.set(db.collection("lineupPlayers").document(docId), pData)
            }

            // Delete removed players from this match's lineup only
            existingLineupPlayers.filter { it.id !in keptDocIds }.forEach { obsolete ->
                batch.delete(db.collection("lineupPlayers").document(obsolete.id))
            }

            batch.commit().await()
            Result.success(lineupId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "matchLineups/$lineupId")
            Result.failure(e)
        }
    }

    /**
     * Adds a new player from the Lineup Builder directly into:
     * 1. Global /players (checking duplicates first so no duplicate profile is created)
     * 2. /teamPlayers link collection
     * 3. Tournament squad /tournaments/{tId}/players (isolated per tournament)
     */
    suspend fun addOrCreatePlayerForTeam(
        tournament: TournamentDoc,
        teamId: String,
        globalTeamId: String,
        teamName: String,
        fullName: String,
        shirtNumber: Int,
        position: String,
        nationality: String,
        dateOfBirth: String,
        photoUrl: String,
        existingGlobalPlayers: List<GlobalPlayerDoc>,
        existingTournamentPlayers: List<TournamentPlayerDoc>
    ): Result<TournamentPlayerDoc> {
        return try {
            val uid = requireUid()
            val cleanName = fullName.trim()
            require(cleanName.length in 2..80) { "Full name must be 2–80 characters." }
            val safePos = FormationCatalog.broadPositionFromSlot(position)
            val safeNum = shirtNumber.coerceIn(1, 99)
            val cleanDob = dateOfBirth.trim().take(24)
            val cleanNat = nationality.trim().take(60)
            val cleanPhoto = photoUrl.trim().take(500)
            val resolvedGlobalTeamId = globalTeamId.ifBlank { teamId }

            // Duplicate check in global player DB
            val existingGlobal = existingGlobalPlayers.firstOrNull { gp ->
                gp.fullName.trim().equals(cleanName, ignoreCase = true) &&
                    (cleanDob.isBlank() || gp.dateOfBirth.isBlank() || gp.dateOfBirth.equals(cleanDob, ignoreCase = true))
            }

            // Prevent duplicating same player inside this tournament team
            if (existingGlobal != null) {
                val alreadyInSquad = existingTournamentPlayers.firstOrNull {
                    it.teamId == teamId && (it.globalPlayerId == existingGlobal.id || it.fullName.equals(cleanName, ignoreCase = true))
                }
                if (alreadyInSquad != null) {
                    return Result.failure(IllegalStateException("$cleanName already exists in $teamName's squad."))
                }
            }

            val batch = db.batch()
            val globalId: String
            if (existingGlobal != null) {
                globalId = existingGlobal.id
            } else {
                val gRef = db.collection("players").document()
                globalId = gRef.id
                batch.set(
                    gRef,
                    mapOf(
                        "ownerId" to uid,
                        "teamId" to resolvedGlobalTeamId.take(128),
                        "teamName" to teamName.take(80),
                        "fullName" to cleanName,
                        "photoUrl" to cleanPhoto,
                        "nationality" to cleanNat,
                        "position" to safePos,
                        "shirtNumber" to safeNum,
                        "dateOfBirth" to cleanDob,
                        "age" to 22,
                        "bio" to "",
                        "careerAppearances" to 0,
                        "careerGoals" to 0,
                        "careerAssists" to 0,
                        "careerYellowCards" to 0,
                        "careerRedCards" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val linkId = "${resolvedGlobalTeamId}_${globalId}".replace(Regex("[^A-Za-z0-9_-]"), "_").take(120)
            batch.set(
                db.collection("teamPlayers").document(linkId),
                mapOf(
                    "ownerId" to uid,
                    "teamId" to resolvedGlobalTeamId.take(128),
                    "playerId" to globalId.take(128),
                    "playerName" to cleanName,
                    "shirtNumber" to safeNum,
                    "position" to safePos,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val squadRef = db.collection("tournaments").document(tournament.id).collection("players").document()
            batch.set(
                squadRef,
                mapOf(
                    "ownerId" to tournament.ownerId,
                    "memberUids" to tournament.memberUids,
                    "visibility" to tournament.visibility,
                    "tournamentId" to tournament.id,
                    "globalPlayerId" to globalId.take(128),
                    "globalTeamId" to resolvedGlobalTeamId.take(128),
                    "teamId" to teamId.take(128),
                    "teamName" to teamName.take(80),
                    "fullName" to cleanName,
                    "photoUrl" to cleanPhoto,
                    "nationality" to cleanNat,
                    "position" to safePos,
                    "shirtNumber" to safeNum,
                    "dateOfBirth" to cleanDob,
                    "age" to 22,
                    "bio" to "",
                    "squadRole" to "RESERVE",
                    "eligibilityStatus" to "ELIGIBLE",
                    "registrationStatus" to "APPROVED",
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

            Result.success(
                TournamentPlayerDoc(
                    id = squadRef.id,
                    ownerId = tournament.ownerId,
                    memberUids = tournament.memberUids,
                    visibility = tournament.visibility,
                    tournamentId = tournament.id,
                    globalPlayerId = globalId,
                    globalTeamId = resolvedGlobalTeamId,
                    teamId = teamId,
                    teamName = teamName,
                    fullName = cleanName,
                    photoUrl = cleanPhoto,
                    nationality = cleanNat,
                    position = safePos,
                    shirtNumber = safeNum.toLong(),
                    dateOfBirth = cleanDob
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "players")
            Result.failure(e)
        }
    }

    /**
     * Atomic Live Substitution transaction:
     * - Enforces competition max substitutions (+1 in Extra Time) unless admin records exception
     * - Writes immutable /matchSubstitutions doc
     * - Swaps isOnPitch, slotIndex, pitchX/Y, subbedOffMinute/subbedOnMinute, minutesPlayed
     * - Increments substitutionsUsed & logs history
     * - Updates tournament player stats (appearances & minutesPlayed) without affecting other tournaments
     * - Adds SUBSTITUTION event to live match timeline
     */
    suspend fun executeLiveSubstitution(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        lineup: MatchLineupDoc,
        playerOff: LineupPlayerDoc,
        playerOn: LineupPlayerDoc,
        minute: Int,
        extraMinute: Int,
        reason: SubstitutionReason,
        notes: String,
        isException: Boolean,
        exceptionReason: String
    ): Result<String> {
        val path = "matchSubstitutions"
        return try {
            val uid = requireUid()
            val actor = actorLabel()
            if (!playerOff.isOnPitch) {
                return Result.failure(IllegalStateException("${playerOff.fullName} is not currently on the pitch."))
            }
            if (playerOn.isOnPitch || playerOn.subbedOffMinute >= 0L) {
                return Result.failure(IllegalStateException("${playerOn.fullName} is not eligible to come on."))
            }

            val isExtraTime = match.matchPhase in listOf("EXTRA_TIME_1", "EXTRA_TIME_HT", "EXTRA_TIME_2")
            val allowedMax = lineup.maxSubstitutions.toInt() + if (isExtraTime && lineup.extraTimeExtraSub) 1 else 0
            if (lineup.substitutionsUsed.toInt() >= allowedMax) {
                if (!isException || exceptionReason.isBlank()) {
                    return Result.failure(
                        IllegalStateException(
                            "Substitution limit reached ($allowedMax/$allowedMax). Enable Exception override with a reason if authorized."
                        )
                    )
                }
            }

            val safeMin = minute.coerceIn(0, 150)
            val safeExtra = extraMinute.coerceIn(0, 30)
            val minLabel = MatchClockEngine.formatEventMinute(safeMin, safeExtra)
            val lineupRef = db.collection("matchLineups").document(lineup.id)
            val offRef = db.collection("lineupPlayers").document(playerOff.id)
            val onRef = db.collection("lineupPlayers").document(playerOn.id)
            val subRef = db.collection("matchSubstitutions").document()
            val evRef = db.collection("tournaments").document(tournament.id)
                .collection("matches").document(match.id)
                .collection("events").document()
            val pOffStatRef = db.collection("tournaments").document(tournament.id).collection("players").document(playerOff.playerId)
            val pOnStatRef = db.collection("tournaments").document(tournament.id).collection("players").document(playerOn.playerId)

            val periodRaw = match.matchPhase.ifBlank { "SECOND_HALF" }

            db.runTransaction { tx ->
                // 1. ALL READS FIRST
                val lSnap = tx.get(lineupRef)
                val offSnap = tx.get(offRef)
                val onSnap = tx.get(onRef)
                val pOffSnap = tx.get(pOffStatRef)
                val pOnSnap = tx.get(pOnStatRef)

                val used = (lSnap.getLong("substitutionsUsed") ?: 0L)
                if (used.toInt() >= allowedMax && (!isException || exceptionReason.isBlank())) {
                    throw IllegalStateException("Substitution limit reached ($allowedMax).")
                }
                if (!resolveIsOnPitch(offSnap)) {
                    throw IllegalStateException("${playerOff.fullName} was already substituted off.")
                }
                if (resolveIsOnPitch(onSnap) || (onSnap.getLong("subbedOffMinute") ?: -1L) >= 0L) {
                    throw IllegalStateException("${playerOn.fullName} is not eligible to come on.")
                }

                val enteredMin = (offSnap.getLong("subbedOnMinute") ?: 0L).let { if (it < 0L) 0L else it }
                val offMinutesPlayed = (safeMin.toLong() - enteredMin).coerceAtLeast(1L)

                val histNote = "$minLabel SUB: #${playerOff.shirtNumber} ${playerOff.fullName} OFF → #${playerOn.shirtNumber} ${playerOn.fullName} ON (${reason.label})${if (isException) " [EXCEPTION]" else ""} · $actor".take(160)
                val nextHist = (listOf(histNote) + lineup.historySummary).take(25)

                // 2. ALL WRITES
                tx.set(
                    subRef,
                    mapOf(
                        "ownerId" to tournament.ownerId,
                        "memberUids" to tournament.memberUids,
                        "visibility" to tournament.visibility,
                        "tournamentId" to tournament.id,
                        "matchId" to match.id,
                        "lineupId" to lineup.id,
                        "teamId" to lineup.teamId,
                        "teamSide" to lineup.teamSide,
                        "teamName" to lineup.teamName,
                        "playerOffId" to playerOff.playerId,
                        "playerOffName" to playerOff.fullName,
                        "playerOffNumber" to playerOff.shirtNumber,
                        "playerOnId" to playerOn.playerId,
                        "playerOnName" to playerOn.fullName,
                        "playerOnNumber" to playerOn.shirtNumber,
                        "minute" to safeMin.toLong(),
                        "extraMinute" to safeExtra.toLong(),
                        "period" to periodRaw,
                        "reason" to reason.name,
                        "notes" to notes.trim().take(240),
                        "isException" to isException,
                        "exceptionReason" to exceptionReason.trim().take(240),
                        "operatorUid" to uid,
                        "operatorName" to actor.take(80),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    offRef,
                    mapOf(
                        "isOnPitch" to false,
                        "subbedOffMinute" to safeMin.toLong(),
                        "minutesPlayed" to offMinutesPlayed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    onRef,
                    mapOf(
                        "isOnPitch" to true,
                        "slotIndex" to playerOff.slotIndex,
                        "assignedPosition" to playerOff.assignedPosition,
                        "pitchX" to playerOff.pitchX,
                        "pitchY" to playerOff.pitchY,
                        "subbedOnMinute" to safeMin.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    lineupRef,
                    mapOf(
                        "substitutionsUsed" to (used + 1L),
                        "historySummary" to nextHist,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (pOffSnap.exists()) {
                    val curMins = pOffSnap.getLong("minutesPlayed") ?: 0L
                    val curApps = pOffSnap.getLong("appearances") ?: 0L
                    tx.update(
                        pOffStatRef,
                        mapOf(
                            "minutesPlayed" to (curMins + offMinutesPlayed),
                            "appearances" to curApps.coerceAtLeast(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (pOnSnap.exists()) {
                    val curApps = pOnSnap.getLong("appearances") ?: 0L
                    tx.update(
                        pOnStatRef,
                        mapOf(
                            "appearances" to (curApps + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val evDesc = buildString {
                    append("SUBSTITUTION – $minLabel: #${playerOff.shirtNumber} ${playerOff.fullName} OFF → #${playerOn.shirtNumber} ${playerOn.fullName} ON (${reason.label})")
                    if (notes.isNotBlank()) append(" · ${notes.trim()}")
                    if (isException) append(" [Exception: ${exceptionReason.trim()}]")
                }.take(400)

                tx.set(
                    evRef,
                    mapOf(
                        "ownerId" to tournament.ownerId,
                        "memberUids" to tournament.memberUids,
                        "visibility" to tournament.visibility,
                        "matchId" to match.id,
                        "tournamentId" to tournament.id,
                        "teamId" to lineup.teamId,
                        "teamName" to lineup.teamName,
                        "teamSide" to lineup.teamSide,
                        "playerId" to playerOn.playerId,
                        "playerName" to "#${playerOff.shirtNumber} ${playerOff.fullName} → #${playerOn.shirtNumber} ${playerOn.fullName}".take(80),
                        "assistPlayerId" to playerOff.playerId,
                        "assistPlayerName" to playerOff.fullName.take(80),
                        "eventType" to LiveEventType.SUBSTITUTION.name,
                        "minute" to safeMin,
                        "extraMinute" to safeExtra,
                        "period" to periodRaw,
                        "description" to evDesc,
                        "verificationStatus" to "CONFIRMED",
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            // Best-effort follower broadcast notification (never blocks substitution for non-platform tournament owners)
            runCatching {
                val subBody = "${match.homeShort} vs ${match.awayShort} ($minLabel): #${playerOff.shirtNumber} ${playerOff.fullName} OFF → #${playerOn.shirtNumber} ${playerOn.fullName} ON (${reason.label})."
                db.collection("broadcastNotifications").document().set(
                    mapOf(
                        "title" to "SUB ${match.homeShort} vs ${match.awayShort} ($minLabel)".take(120),
                        "body" to subBody.take(500),
                        "category" to "SUBSTITUTION",
                        "audience" to "TOURNAMENT_FOLLOWERS",
                        "targetId" to tournament.id,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(subRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /** Records an in-match formation change, relocating active on-pitch players cleanly. */
    suspend fun changeFormationLive(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        lineup: MatchLineupDoc,
        onPitchPlayers: List<LineupPlayerDoc>,
        newFormation: String,
        minute: Int
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val actor = actorLabel()
            val template = FormationCatalog.parseCustomOrTemplate(newFormation)
            val batch = db.batch()
            val hist = "$minute' Formation changed: ${lineup.formation} → ${template.code} · $actor".take(160)
            batch.update(
                db.collection("matchLineups").document(lineup.id),
                mapOf(
                    "formation" to template.code,
                    "historySummary" to (listOf(hist) + lineup.historySummary).take(25),
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val ordered = onPitchPlayers.sortedBy { it.slotIndex }
            ordered.forEachIndexed { idx, p ->
                val slot = template.slots.getOrNull(idx) ?: return@forEachIndexed
                batch.update(
                    db.collection("lineupPlayers").document(p.id),
                    mapOf(
                        "slotIndex" to slot.slotIndex.toLong(),
                        "assignedPosition" to slot.positionCode,
                        "pitchX" to slot.pitchX.toDouble(),
                        "pitchY" to slot.pitchY.toDouble(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val evRef = db.collection("tournaments").document(tournament.id)
                .collection("matches").document(match.id)
                .collection("events").document()
            batch.set(
                evRef,
                mapOf(
                    "ownerId" to tournament.ownerId,
                    "memberUids" to tournament.memberUids,
                    "visibility" to tournament.visibility,
                    "matchId" to match.id,
                    "tournamentId" to tournament.id,
                    "teamId" to lineup.teamId,
                    "teamName" to lineup.teamName,
                    "teamSide" to lineup.teamSide,
                    "playerId" to "",
                    "playerName" to "${lineup.teamShort} Formation".take(80),
                    "eventType" to LiveEventType.FORMATION_CHANGE.name,
                    "minute" to minute.coerceIn(0, 150),
                    "extraMinute" to 0,
                    "period" to match.matchPhase.ifBlank { "SECOND_HALF" },
                    "description" to "${lineup.teamName} switched formation from ${lineup.formation} to ${template.code}.".take(400),
                    "verificationStatus" to "CONFIRMED",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "matchLineups/${lineup.id}")
            Result.failure(e)
        }
    }

    /** Records an in-match captain change and logs it to the match timeline & audit history. */
    suspend fun changeCaptainLive(
        tournament: TournamentDoc,
        match: TournamentMatchDoc,
        lineup: MatchLineupDoc,
        allLineupPlayers: List<LineupPlayerDoc>,
        newCaptain: LineupPlayerDoc,
        minute: Int
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val actor = actorLabel()
            val batch = db.batch()
            val hist = "$minute' Captain changed to #${newCaptain.shirtNumber} ${newCaptain.fullName} · $actor".take(160)
            batch.update(
                db.collection("matchLineups").document(lineup.id),
                mapOf(
                    "captainPlayerId" to newCaptain.playerId,
                    "historySummary" to (listOf(hist) + lineup.historySummary).take(25),
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            allLineupPlayers.forEach { p ->
                val shouldBeCap = p.playerId == newCaptain.playerId
                if (p.isCaptain != shouldBeCap) {
                    batch.update(
                        db.collection("lineupPlayers").document(p.id),
                        mapOf("isCaptain" to shouldBeCap, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
            }
            val evRef = db.collection("tournaments").document(tournament.id)
                .collection("matches").document(match.id)
                .collection("events").document()
            batch.set(
                evRef,
                mapOf(
                    "ownerId" to tournament.ownerId,
                    "memberUids" to tournament.memberUids,
                    "visibility" to tournament.visibility,
                    "matchId" to match.id,
                    "tournamentId" to tournament.id,
                    "teamId" to lineup.teamId,
                    "teamName" to lineup.teamName,
                    "teamSide" to lineup.teamSide,
                    "playerId" to newCaptain.playerId,
                    "playerName" to newCaptain.fullName.take(80),
                    "eventType" to LiveEventType.CAPTAIN_CHANGE.name,
                    "minute" to minute.coerceIn(0, 150),
                    "extraMinute" to 0,
                    "period" to match.matchPhase.ifBlank { "SECOND_HALF" },
                    "description" to "Armband passed to #${newCaptain.shirtNumber} ${newCaptain.fullName} (${lineup.teamName}).".take(400),
                    "verificationStatus" to "CONFIRMED",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "matchLineups/${lineup.id}")
            Result.failure(e)
        }
    }
}
