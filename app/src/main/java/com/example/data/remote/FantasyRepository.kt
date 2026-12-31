package com.example.data.remote

import com.example.data.model.FantasyAuditLogDoc
import com.example.data.model.FantasyCompetitionDoc
import com.example.data.model.FantasyGameweekDoc
import com.example.data.model.FantasyGameweekSnapshotDoc
import com.example.data.model.FantasyGameweekStatuses
import com.example.data.model.FantasyLeagueMemberDoc
import com.example.data.model.FantasyPlayerPointDoc
import com.example.data.model.FantasyPlayerPriceDoc
import com.example.data.model.FantasyPrivateLeagueDoc
import com.example.data.model.FantasyScoringRulesDoc
import com.example.data.model.FantasyTeamDoc
import com.example.data.model.FantasyTransferDoc
import com.example.domain.FantasyMatchLineScore
import com.example.domain.FantasyRulesEngine
import com.example.domain.FantasyScoringEngine
import com.example.domain.SecurityCodeUtil
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FantasyRepository(
    private val firestore: FirebaseFirestore
) {
    private val competitions = firestore.collection("fantasyCompetitions")
    private val gameweeks = firestore.collection("fantasyGameweeks")
    private val scoringRules = firestore.collection("fantasyScoringRules")
    private val teams = firestore.collection("fantasyTeams")
    private val playerPoints = firestore.collection("fantasyPlayerPoints")
    private val playerPrices = firestore.collection("fantasyPlayerPrices")
    private val transfers = firestore.collection("fantasyTransfers")
    private val scoringTxs = firestore.collection("fantasyScoringTransactions")
    private val privateLeagues = firestore.collection("fantasyPrivateLeagues")
    private val leagueMembers = firestore.collection("fantasyLeagueMembers")
    private val snapshots = firestore.collection("fantasyGameweekSnapshots")
    private val leaderboards = firestore.collection("fantasyLeaderboards")
    private val auditLogs = firestore.collection("fantasyAuditLogs")

    fun observeCompetitions(): Flow<List<FantasyCompetitionDoc>> = callbackFlow {
        val reg = competitions.orderBy("updatedAt", Query.Direction.DESCENDING).limit(50)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(FantasyCompetitionDoc::class.java)?.copy(id = it.id) })
            }
        awaitClose { reg.remove() }
    }

    fun observeGameweeks(competitionId: String): Flow<List<FantasyGameweekDoc>> = callbackFlow {
        val query = if (competitionId.isBlank()) {
            gameweeks.limit(60)
        } else {
            gameweeks.whereEqualTo("competitionId", competitionId)
        }
        val reg = query.addSnapshotListener { snap, _ ->
            val list = snap?.documents.orEmpty()
                .mapNotNull { it.toObject(FantasyGameweekDoc::class.java)?.copy(id = it.id) }
                .sortedBy { it.gameweekNumber }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    fun observeScoringRules(): Flow<FantasyScoringRulesDoc> = callbackFlow {
        val reg = scoringRules.document("default").addSnapshotListener { snap, _ ->
            trySend(snap?.toObject(FantasyScoringRulesDoc::class.java) ?: FantasyScoringRulesDoc())
        }
        awaitClose { reg.remove() }
    }

    fun observeAllFantasyTeams(): Flow<List<FantasyTeamDoc>> = callbackFlow {
        val reg = teams.orderBy("totalPoints", Query.Direction.DESCENDING).limit(150)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(FantasyTeamDoc::class.java)?.copy(id = it.id) })
            }
        awaitClose { reg.remove() }
    }

    fun observePlayerPrices(): Flow<Map<String, FantasyPlayerPriceDoc>> = callbackFlow {
        val reg = playerPrices.limit(300).addSnapshotListener { snap, _ ->
            val map = snap?.documents.orEmpty()
                .mapNotNull { it.toObject(FantasyPlayerPriceDoc::class.java)?.copy(id = it.id, playerId = it.id) }
                .associateBy { it.playerId }
            trySend(map)
        }
        awaitClose { reg.remove() }
    }

    fun observePlayerPoints(competitionId: String = ""): Flow<List<FantasyPlayerPointDoc>> = callbackFlow {
        val query = if (competitionId.isBlank()) playerPoints.limit(200)
        else playerPoints.whereEqualTo("competitionId", competitionId).limit(200)
        val reg = query.addSnapshotListener { snap, _ ->
            trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(FantasyPlayerPointDoc::class.java)?.copy(id = it.id) })
        }
        awaitClose { reg.remove() }
    }

    fun observeUserTransfers(userId: String): Flow<List<FantasyTransferDoc>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val reg = transfers.whereEqualTo("userId", userId).limit(100)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents.orEmpty()
                    .mapNotNull { it.toObject(FantasyTransferDoc::class.java)?.copy(id = it.id) }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observePrivateLeagues(): Flow<List<FantasyPrivateLeagueDoc>> = callbackFlow {
        val reg = privateLeagues.limit(80).addSnapshotListener { snap, _ ->
            val list = snap?.documents.orEmpty()
                .mapNotNull { it.toObject(FantasyPrivateLeagueDoc::class.java)?.copy(id = it.id) }
                .sortedByDescending { it.memberUids.size }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    fun observeLeagueMembers(): Flow<List<FantasyLeagueMemberDoc>> = callbackFlow {
        val reg = leagueMembers.limit(200).addSnapshotListener { snap, _ ->
            trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(FantasyLeagueMemberDoc::class.java)?.copy(id = it.id) })
        }
        awaitClose { reg.remove() }
    }

    fun observeGameweekSnapshots(): Flow<List<FantasyGameweekSnapshotDoc>> = callbackFlow {
        val reg = snapshots.limit(120).addSnapshotListener { snap, _ ->
            trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(FantasyGameweekSnapshotDoc::class.java)?.copy(id = it.id) })
        }
        awaitClose { reg.remove() }
    }

    fun observeAuditLogs(): Flow<List<FantasyAuditLogDoc>> = callbackFlow {
        val reg = auditLogs.orderBy("createdAt", Query.Direction.DESCENDING).limit(80)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(FantasyAuditLogDoc::class.java)?.copy(id = it.id) })
            }
        awaitClose { reg.remove() }
    }

    suspend fun saveFantasyTeam(team: FantasyTeamDoc): Result<String> = runCatching {
        require(team.userId.isNotBlank()) { "Please sign in to save your Fantasy team." }
        require(team.teamName.trim().length in 2..40) { "Team name must be 2–40 characters." }
        require(team.playerIds.size in 1..15) { "Select between 1 and 15 players." }
        val docId = team.id.ifBlank { "${team.userId}_${team.competitionId.ifBlank { "global" }}" }
            .replace(Regex("[^a-zA-Z0-9_-]"), "_").take(128)
        val ref = teams.document(docId)
        val existing = ref.get().await()
        val dedupIds = team.playerIds.distinct().take(15)
        val xi = team.startingXiIds.filter { it in dedupIds }.ifEmpty { dedupIds.take(11) }
        val bench = team.benchOrderIds.filter { it in dedupIds && it !in xi } + dedupIds.filter { it !in xi && it !in team.benchOrderIds }
        val payload = hashMapOf<String, Any>(
            "userId" to team.userId,
            "ownerDisplayName" to team.ownerDisplayName.take(80),
            "ownerCountryCode" to team.ownerCountryCode.take(8),
            "competitionId" to team.competitionId.ifBlank { "global" },
            "competitionName" to team.competitionName.ifBlank { "SG Global Fantasy" },
            "competitionType" to team.competitionType.ifBlank { "CUSTOM" },
            "teamName" to team.teamName.trim().take(40),
            "formation" to team.formation,
            "playerIds" to dedupIds,
            "startingXiIds" to xi,
            "benchOrderIds" to bench,
            "playerNames" to team.playerNames,
            "playerPositions" to team.playerPositions,
            "playerTeamIds" to team.playerTeamIds,
            "playerPrices" to team.playerPrices,
            "captainPlayerId" to team.captainPlayerId,
            "viceCaptainPlayerId" to team.viceCaptainPlayerId,
            "budgetUsed" to team.budgetUsed,
            "budgetRemaining" to team.budgetRemaining,
            "freeTransfersRemaining" to team.freeTransfersRemaining.coerceAtLeast(0L),
            "transfersUsedThisGw" to team.transfersUsedThisGw.coerceAtLeast(0L),
            "isDraft" to team.isDraft,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!team.isDraft) {
            payload["submittedAt"] = FieldValue.serverTimestamp()
        }
        if (!existing.exists()) {
            payload["totalPoints"] = 0L
            payload["weeklyPoints"] = 0L
            payload["lastRank"] = 0L
            payload["currentRank"] = 0L
            payload["lastGameweekScored"] = 0L
            payload["lastScoreExplanation"] = ""
            payload["createdAt"] = FieldValue.serverTimestamp()
            ref.set(payload).await()
        } else {
            payload["totalPoints"] = existing.getLong("totalPoints") ?: 0L
            payload["weeklyPoints"] = existing.getLong("weeklyPoints") ?: 0L
            ref.set(payload, SetOptions.merge()).await()
        }
        docId
    }

    suspend fun executeTransfer(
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
    ): Result<String> = runCatching {
        require(team.id.isNotBlank() && team.userId.isNotBlank()) { "Create a Fantasy squad first." }
        val teamRef = teams.document(team.id)
        val transferRef = transfers.document()
        firestore.runTransaction { tx ->
            val snap = tx.get(teamRef)
            require(snap.exists()) { "Fantasy team not found." }
            val currentIds = (snap.get("playerIds") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            require(playerOutId in currentIds) { "Outgoing player is no longer in your squad." }
            require(playerInId !in currentIds) { "Incoming player is already in your squad." }

            val updatedIds = currentIds.map { if (it == playerOutId) playerInId else it }
            val currentXi = (snap.get("startingXiIds") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            val updatedXi = currentXi.map { if (it == playerOutId) playerInId else it }
            val currentBench = (snap.get("benchOrderIds") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            val updatedBench = currentBench.map { if (it == playerOutId) playerInId else it }

            val names = ((snap.get("playerNames") as? Map<*, *>)?.entries?.associate {
                it.key.toString() to it.value.toString()
            }.orEmpty()).toMutableMap().apply {
                remove(playerOutId)
                put(playerInId, playerInName)
            }
            val positions = ((snap.get("playerPositions") as? Map<*, *>)?.entries?.associate {
                it.key.toString() to it.value.toString()
            }.orEmpty()).toMutableMap().apply {
                remove(playerOutId)
                put(playerInId, playerInPosition)
            }
            val tIds = ((snap.get("playerTeamIds") as? Map<*, *>)?.entries?.associate {
                it.key.toString() to it.value.toString()
            }.orEmpty()).toMutableMap().apply {
                remove(playerOutId)
                if (playerInTeamId.isNotBlank()) put(playerInId, playerInTeamId)
            }
            val prices = ((snap.get("playerPrices") as? Map<*, *>)?.entries?.associate {
                it.key.toString() to ((it.value as? Number)?.toDouble() ?: 0.0)
            }.orEmpty()).toMutableMap().apply {
                remove(playerOutId)
                put(playerInId, playerInPrice)
            }

            val curCap = snap.getString("captainPlayerId").orEmpty()
            val curVc = snap.getString("viceCaptainPlayerId").orEmpty()
            val curFree = snap.getLong("freeTransfersRemaining") ?: 0L
            val curUsed = snap.getLong("transfersUsedThisGw") ?: 0L

            tx.update(
                teamRef,
                mapOf(
                    "playerIds" to updatedIds,
                    "startingXiIds" to updatedXi,
                    "benchOrderIds" to updatedBench,
                    "playerNames" to names,
                    "playerPositions" to positions,
                    "playerTeamIds" to tIds,
                    "playerPrices" to prices,
                    "captainPlayerId" to if (curCap == playerOutId) playerInId else curCap,
                    "viceCaptainPlayerId" to if (curVc == playerOutId) playerInId else curVc,
                    "budgetUsed" to newBudgetUsed,
                    "budgetRemaining" to newBudgetRemaining,
                    "freeTransfersRemaining" to if (wasFreeTransfer) (curFree - 1L).coerceAtLeast(0L) else 0L,
                    "transfersUsedThisGw" to (curUsed + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                transferRef,
                hashMapOf(
                    "userId" to team.userId,
                    "teamId" to team.id,
                    "competitionId" to team.competitionId,
                    "gameweekNumber" to gameweekNumber,
                    "playerOutId" to playerOutId,
                    "playerOutName" to playerOutName,
                    "playerOutPrice" to playerOutPrice,
                    "playerInId" to playerInId,
                    "playerInName" to playerInName,
                    "playerInPrice" to playerInPrice,
                    "wasFreeTransfer" to wasFreeTransfer,
                    "pointPenalty" to pointPenalty,
                    "status" to "COMPLETED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
        transferRef.id
    }

    suspend fun cancelPendingTransfer(transferId: String): Result<Unit> = runCatching {
        transfers.document(transferId).update(
            mapOf("status" to "CANCELLED", "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    suspend fun createPrivateLeague(
        name: String,
        description: String,
        competitionId: String,
        competitionName: String,
        ownerId: String,
        ownerName: String,
        teamId: String,
        teamName: String,
        requiresApproval: Boolean,
        maxMembers: Long = 50L,
        expiresInDays: Long = 30L
    ): Result<Pair<String, String>> = runCatching {
        require(ownerId.isNotBlank()) { "Please sign in to create a private league." }
        require(name.trim().length in 2..60) { "League name must be 2–60 characters." }
        val rawCode = SecurityCodeUtil.generateTeamCode("FL")
        val salt = SecurityCodeUtil.generateSalt()
        val hash = SecurityCodeUtil.hashCodeWithSalt(rawCode, salt)
        val hint = SecurityCodeUtil.hintLast4(rawCode)
        val expiresMs = if (expiresInDays > 0L) System.currentTimeMillis() + expiresInDays * 86_400_000L else 0L

        val leagueRef = privateLeagues.document()
        val memberRef = leagueMembers.document("${leagueRef.id}_$ownerId")
        val batch = firestore.batch()
        batch.set(
            leagueRef,
            hashMapOf(
                "name" to name.trim().take(60),
                "description" to description.trim().take(300),
                "competitionId" to competitionId.ifBlank { "global" },
                "competitionName" to competitionName.ifBlank { "SG Global Fantasy" },
                "ownerId" to ownerId,
                "ownerName" to ownerName.take(80),
                "inviteCodeHash" to hash,
                "inviteCodeSalt" to salt,
                "inviteCodeHint" to hint,
                "inviteCodeExpiresAtMs" to expiresMs,
                "inviteRevoked" to false,
                "requiresApproval" to requiresApproval,
                "maxMembers" to maxMembers.coerceIn(2L, 100L),
                "memberUids" to listOf(ownerId),
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            memberRef,
            hashMapOf(
                "leagueId" to leagueRef.id,
                "userId" to ownerId,
                "displayName" to ownerName.take(80),
                "teamId" to teamId,
                "teamName" to teamName,
                "role" to "OWNER",
                "status" to "APPROVED",
                "joinedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        leagueRef.id to rawCode
    }

    suspend fun rotateLeagueInviteCode(leagueId: String, revokeOnly: Boolean = false): Result<String> = runCatching {
        if (revokeOnly) {
            privateLeagues.document(leagueId).update(
                mapOf("inviteRevoked" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            return@runCatching ""
        }
        val rawCode = SecurityCodeUtil.generateTeamCode("FL")
        val salt = SecurityCodeUtil.generateSalt()
        val hash = SecurityCodeUtil.hashCodeWithSalt(rawCode, salt)
        privateLeagues.document(leagueId).update(
            mapOf(
                "inviteCodeHash" to hash,
                "inviteCodeSalt" to salt,
                "inviteCodeHint" to SecurityCodeUtil.hintLast4(rawCode),
                "inviteCodeExpiresAtMs" to (System.currentTimeMillis() + 30L * 86_400_000L),
                "inviteRevoked" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        rawCode
    }

    suspend fun joinPrivateLeagueByCode(
        rawCode: String,
        userId: String,
        displayName: String,
        teamId: String,
        teamName: String
    ): Result<String> = runCatching {
        require(userId.isNotBlank()) { "Please sign in to join a league." }
        val hint = SecurityCodeUtil.hintLast4(rawCode)
        require(hint.length >= 4) { "Enter a valid invite code (e.g. FL-XXXX-XXXX-XXXX)." }
        val candidates = privateLeagues.whereEqualTo("inviteCodeHint", hint).limit(10).get().await().documents
        val matched = candidates.mapNotNull { doc ->
            val league = doc.toObject(FantasyPrivateLeagueDoc::class.java)?.copy(id = doc.id) ?: return@mapNotNull null
            if (league.isInviteActive() && SecurityCodeUtil.verifyCode(rawCode, league.inviteCodeSalt, league.inviteCodeHash)) {
                league
            } else null
        }.firstOrNull() ?: error("Invite code is invalid, expired, or revoked.")

        require(matched.memberUids.size < matched.maxMembers.toInt()) { "This private league is full." }
        val status = if (matched.requiresApproval) "PENDING" else "APPROVED"
        val batch = firestore.batch()
        batch.set(
            leagueMembers.document("${matched.id}_$userId"),
            hashMapOf(
                "leagueId" to matched.id,
                "userId" to userId,
                "displayName" to displayName.take(80),
                "teamId" to teamId,
                "teamName" to teamName,
                "role" to "MEMBER",
                "status" to status,
                "joinedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        )
        if (status == "APPROVED" && userId !in matched.memberUids) {
            batch.update(
                privateLeagues.document(matched.id),
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(userId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        if (status == "PENDING") "Join request sent to ${matched.name} for owner approval." else "Joined ${matched.name}!"
    }

    suspend fun updateLeagueMemberStatus(leagueId: String, targetUserId: String, newStatus: String): Result<Unit> = runCatching {
        val batch = firestore.batch()
        batch.update(
            leagueMembers.document("${leagueId}_$targetUserId"),
            mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
        )
        if (newStatus == "APPROVED") {
            batch.update(
                privateLeagues.document(leagueId),
                mapOf("memberUids" to FieldValue.arrayUnion(targetUserId), "updatedAt" to FieldValue.serverTimestamp())
            )
        } else if (newStatus == "REMOVED") {
            batch.update(
                privateLeagues.document(leagueId),
                mapOf("memberUids" to FieldValue.arrayRemove(targetUserId), "updatedAt" to FieldValue.serverTimestamp())
            )
        }
        batch.commit().await()
    }

    suspend fun saveCompetition(
        comp: FantasyCompetitionDoc,
        actorUid: String = "",
        actorName: String = ""
    ): Result<String> = runCatching {
        val ref = if (comp.id.isBlank()) competitions.document() else competitions.document(comp.id)
        val payload = hashMapOf<String, Any?>(
            "name" to comp.name.trim().take(100),
            "shortCode" to comp.shortCode.trim().take(16),
            "logoUrl" to comp.logoUrl.trim().take(500),
            "country" to comp.country.trim().take(60),
            "competitionType" to comp.competitionType.ifBlank { "CUSTOM" },
            "season" to comp.season.trim().take(24),
            "linkedCompetitionId" to comp.linkedCompetitionId.trim().take(128),
            "status" to comp.status.ifBlank { "ACTIVE" },
            "visibility" to comp.visibility.ifBlank { "PUBLIC" },
            "budget" to comp.budget.coerceIn(50.0, 200.0),
            "squadSize" to comp.squadSize.coerceIn(11L, 15L),
            "maxSquadSize" to comp.squadSize.coerceIn(11L, 15L),
            "maxGk" to comp.maxGk.coerceIn(1L, 3L),
            "maxDef" to comp.maxDef.coerceIn(3L, 6L),
            "maxMid" to comp.maxMid.coerceIn(3L, 6L),
            "maxFwd" to comp.maxFwd.coerceIn(1L, 4L),
            "maxPlayersPerTeam" to comp.maxPlayersPerTeam.coerceIn(1L, 11L),
            "freeTransfersPerGw" to comp.freeTransfersPerGw.coerceIn(0L, 15L),
            "transferHitPoints" to comp.transferHitPoints.coerceIn(-12L, 0L),
            "autoSubsEnabled" to comp.autoSubsEnabled,
            "currentGameweek" to comp.currentGameweek.coerceAtLeast(1L),
            "startDate" to comp.startDate.take(32),
            "endDate" to comp.endDate.take(32),
            "registrationDeadline" to comp.registrationDeadline.take(32),
            "description" to comp.description.trim().take(500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (comp.id.isBlank()) {
            payload["ownerId"] = comp.ownerId.ifBlank { actorUid }
            payload["adminUids"] = comp.adminUids
            payload["createdAt"] = FieldValue.serverTimestamp()
        }
        ref.set(payload, SetOptions.merge()).await()
        if (actorUid.isNotBlank()) {
            runCatching { writeAuditLog(actorUid, actorName, if (comp.id.isBlank()) "CREATE_COMPETITION" else "UPDATE_COMPETITION", "COMPETITION", ref.id, "Saved ${comp.name} (${comp.status})") }
        }
        ref.id
    }

    suspend fun saveGameweek(
        gw: FantasyGameweekDoc,
        actorUid: String = "",
        actorName: String = ""
    ): Result<String> = runCatching {
        val ref = if (gw.id.isBlank()) gameweeks.document() else gameweeks.document(gw.id)
        val payload = hashMapOf<String, Any?>(
            "competitionId" to gw.competitionId.ifBlank { "global" },
            "gameweekNumber" to gw.gameweekNumber.coerceIn(1L, 100L),
            "label" to gw.label.ifBlank { "Gameweek ${gw.gameweekNumber}" }.take(60),
            "status" to gw.status.ifBlank { "OPEN" },
            "scoringStatus" to gw.scoringStatus.ifBlank { "PENDING" },
            "startDate" to gw.startDate.take(32),
            "endDate" to gw.endDate.take(32),
            "deadlineLabel" to gw.deadlineLabel.take(60),
            "deadlineAt" to gw.deadlineAt,
            "fixtureMatchIds" to gw.fixtureMatchIds.take(30),
            "resultsPublished" to gw.resultsPublished,
            "snapshotTaken" to gw.snapshotTaken,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (gw.id.isBlank()) payload["createdAt"] = FieldValue.serverTimestamp()
        ref.set(payload, SetOptions.merge()).await()
        if (actorUid.isNotBlank()) {
            runCatching { writeAuditLog(actorUid, actorName, "SAVE_GAMEWEEK", "GAMEWEEK", ref.id, "GW ${gw.gameweekNumber} -> ${gw.status}") }
        }
        ref.id
    }

    suspend fun savePlayerPrice(
        price: FantasyPlayerPriceDoc,
        actorUid: String,
        actorName: String
    ): Result<Unit> = runCatching {
        require(price.playerId.isNotBlank()) { "Player ID required." }
        val clamped = price.price.coerceIn(3.0, 20.0)
        playerPrices.document(price.playerId).set(
            hashMapOf(
                "playerId" to price.playerId,
                "playerName" to price.playerName.take(80),
                "position" to price.position.take(8),
                "price" to clamped,
                "previousPrice" to price.previousPrice.coerceIn(3.0, 20.0),
                "availability" to price.availability.ifBlank { "AVAILABLE" },
                "availabilityNote" to price.availabilityNote.take(200),
                "updatedBy" to actorUid,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        runCatching { writeAuditLog(actorUid, actorName, "UPDATE_PRICE", "PLAYER_PRICE", price.playerId, "${price.playerName}: $clamped cr (${price.availability})") }
    }

    suspend fun saveScoringRules(
        rules: FantasyScoringRulesDoc,
        actorUid: String = "",
        actorName: String = ""
    ): Result<Unit> = runCatching {
        scoringRules.document("default").set(
            hashMapOf(
                "appearancePoints" to rules.appearancePoints,
                "appearanceUnder60Points" to rules.appearanceUnder60Points,
                "appearance60PlusPoints" to rules.appearance60PlusPoints,
                "goalFwdPoints" to rules.goalFwdPoints,
                "goalMidPoints" to rules.goalMidPoints,
                "goalDefGkPoints" to rules.goalDefGkPoints,
                "goalDefPoints" to rules.goalDefPoints,
                "goalGkPoints" to rules.goalGkPoints,
                "assistPoints" to rules.assistPoints,
                "cleanSheetDefGkPoints" to rules.cleanSheetDefGkPoints,
                "cleanSheetMidPoints" to rules.cleanSheetMidPoints,
                "savesPerPoint" to rules.savesPerPoint.coerceAtLeast(1L),
                "penaltySavePoints" to rules.penaltySavePoints,
                "yellowCardPoints" to rules.yellowCardPoints,
                "redCardPoints" to rules.redCardPoints,
                "ownGoalPoints" to rules.ownGoalPoints,
                "penaltyMissedPoints" to rules.penaltyMissedPoints,
                "goalsConcededPerPenalty" to rules.goalsConcededPerPenalty.coerceAtLeast(1L),
                "goalsConcededPenaltyPoints" to rules.goalsConcededPenaltyPoints,
                "tacklesPerPoint" to rules.tacklesPerPoint.coerceAtLeast(0L),
                "interceptionsPerPoint" to rules.interceptionsPerPoint.coerceAtLeast(0L),
                "bonusPointsEnabled" to rules.bonusPointsEnabled,
                "potmBonusPoints" to rules.potmBonusPoints,
                "captainMultiplier" to rules.captainMultiplier.coerceIn(1L, 3L),
                "viceCaptainFallbackMultiplier" to rules.viceCaptainFallbackMultiplier.coerceIn(1L, 3L),
                "version" to (rules.version + 1L),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        if (actorUid.isNotBlank()) {
            runCatching { writeAuditLog(actorUid, actorName, "UPDATE_RULES", "RULES", "default", "Updated scoring rules to v${rules.version + 1L}") }
        }
    }

    suspend fun lockGameweekWithSnapshots(
        gw: FantasyGameweekDoc,
        actorUid: String,
        actorName: String
    ): Result<Int> = runCatching {
        val squadSnaps = if (gw.competitionId.isBlank() || gw.competitionId == "global") {
            teams.get().await().documents
        } else {
            teams.whereEqualTo("competitionId", gw.competitionId).get().await().documents
        }
        val batch = firestore.batch()
        var count = 0
        squadSnaps.forEach { snap ->
            val team = snap.toObject(FantasyTeamDoc::class.java)?.copy(id = snap.id) ?: return@forEach
            val snapId = "${team.id}_gw${gw.gameweekNumber}".replace(Regex("[^a-zA-Z0-9_-]"), "_").take(128)
            batch.set(
                snapshots.document(snapId),
                hashMapOf(
                    "teamId" to team.id,
                    "userId" to team.userId,
                    "competitionId" to team.competitionId,
                    "gameweekId" to gw.id.ifBlank { "${gw.competitionId}_gw${gw.gameweekNumber}" },
                    "gameweekNumber" to gw.gameweekNumber,
                    "teamName" to team.teamName,
                    "formation" to team.formation,
                    "playerIds" to team.playerIds,
                    "startingXiIds" to team.effectiveStartingXi(),
                    "benchOrderIds" to team.effectiveBenchOrder(),
                    "captainPlayerId" to team.captainPlayerId,
                    "viceCaptainPlayerId" to team.viceCaptainPlayerId,
                    "autoSubsApplied" to emptyList<String>(),
                    "lockedPoints" to 0L,
                    "lockedAt" to FieldValue.serverTimestamp()
                )
            )
            count++
        }
        if (gw.id.isNotBlank()) {
            batch.update(
                gameweeks.document(gw.id),
                mapOf(
                    "status" to FantasyGameweekStatuses.LOCKED,
                    "snapshotTaken" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        runCatching { writeAuditLog(actorUid, actorName, "LOCK_GAMEWEEK", "GAMEWEEK", gw.id, "Locked GW ${gw.gameweekNumber} with $count squad snapshots") }
        count
    }

    /**
     * Admin idempotent gameweek scoring run: computes player points, auto-subs, scoring ledger
     * transactions, updated season totals, tie-broken leaderboard snapshot, and audit log.
     */
    suspend fun scoreGameweek(
        competitionId: String,
        gameweekNumber: Long,
        lines: List<FantasyMatchLineScore>,
        rules: FantasyScoringRulesDoc,
        autoSubsEnabled: Boolean = true,
        actorUid: String = "",
        actorName: String = "",
        scoringVersion: Long = System.currentTimeMillis() / 1000L
    ): Result<Int> = runCatching {
        val pointsMap = lines.associate { line ->
            line.playerId to FantasyScoringEngine.calculatePlayerPoints(line, rules, version = scoringVersion)
        }
        val batch = firestore.batch()
        val gwKey = "${competitionId.ifBlank { "global" }}_gw$gameweekNumber"
        pointsMap.values.forEach { pp ->
            val docId = "${gwKey}_${pp.playerId}".replace(Regex("[^a-zA-Z0-9_-]"), "_").take(128)
            batch.set(
                playerPoints.document(docId),
                hashMapOf(
                    "competitionId" to competitionId,
                    "gameweekId" to gwKey,
                    "gameweekNumber" to gameweekNumber,
                    "matchId" to pp.matchId,
                    "playerId" to pp.playerId,
                    "playerName" to pp.playerName,
                    "teamId" to pp.teamId,
                    "position" to pp.position,
                    "played" to pp.played,
                    "minutesPlayed" to pp.minutesPlayed,
                    "goals" to pp.goals,
                    "assists" to pp.assists,
                    "cleanSheet" to pp.cleanSheet,
                    "goalsConceded" to pp.goalsConceded,
                    "saves" to pp.saves,
                    "penaltySaves" to pp.penaltySaves,
                    "yellowCards" to pp.yellowCards,
                    "redCards" to pp.redCards,
                    "ownGoals" to pp.ownGoals,
                    "penaltiesMissed" to pp.penaltiesMissed,
                    "tackles" to pp.tackles,
                    "interceptions" to pp.interceptions,
                    "bonusPoints" to pp.bonusPoints,
                    "potm" to pp.potm,
                    "pointsTotal" to pp.pointsTotal,
                    "explanation" to pp.explanation,
                    "version" to scoringVersion,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        val squadSnaps = if (competitionId.isBlank()) {
            teams.get().await().documents
        } else {
            teams.whereEqualTo("competitionId", competitionId).get().await().documents
        }

        val updatedTeams = mutableListOf<FantasyTeamDoc>()
        squadSnaps.forEach { snap ->
            val team = snap.toObject(FantasyTeamDoc::class.java)?.copy(id = snap.id) ?: return@forEach
            val res = FantasyScoringEngine.calculateTeamGameweekPoints(
                team = team,
                playerPointsById = pointsMap,
                rules = rules,
                autoSubsEnabled = autoSubsEnabled,
                gameweekId = gwKey,
                gameweekNumber = gameweekNumber,
                scoringVersion = scoringVersion
            )
            val newTotal = FantasyScoringEngine.computeUpdatedSeasonTotal(
                currentTotalPoints = team.totalPoints,
                currentWeeklyPoints = team.weeklyPoints,
                lastGameweekScored = team.lastGameweekScored,
                targetGameweekNumber = gameweekNumber,
                newGameweekPoints = res.points
            )
            updatedTeams += team.copy(
                totalPoints = newTotal,
                weeklyPoints = res.points,
                lastRank = team.currentRank,
                lastGameweekScored = gameweekNumber
            )
            batch.update(
                snap.reference,
                mapOf(
                    "weeklyPoints" to res.points,
                    "totalPoints" to newTotal,
                    "lastRank" to team.currentRank,
                    "lastGameweekScored" to gameweekNumber,
                    "lastScoreExplanation" to res.explanation.take(400),
                    "freeTransfersRemaining" to 1L,
                    "transfersUsedThisGw" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            res.transactions.take(15).forEach { txDoc ->
                batch.set(
                    scoringTxs.document(txDoc.id),
                    hashMapOf(
                        "userId" to txDoc.userId,
                        "teamId" to txDoc.teamId,
                        "competitionId" to txDoc.competitionId,
                        "gameweekId" to txDoc.gameweekId,
                        "gameweekNumber" to txDoc.gameweekNumber,
                        "playerId" to txDoc.playerId,
                        "playerName" to txDoc.playerName,
                        "matchId" to txDoc.matchId,
                        "eventType" to txDoc.eventType,
                        "points" to txDoc.points,
                        "explanation" to txDoc.explanation.take(240),
                        "version" to txDoc.version,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        val rows = FantasyRulesEngine.buildLeaderboardRows(updatedTeams)
        rows.forEach { row ->
            if (row.teamId.isNotBlank()) {
                batch.update(teams.document(row.teamId), mapOf("currentRank" to row.rank))
            }
        }
        val boardId = "${competitionId.ifBlank { "global" }}_GLOBAL"
        batch.set(
            leaderboards.document(boardId),
            hashMapOf(
                "competitionId" to competitionId.ifBlank { "global" },
                "scope" to "GLOBAL",
                "scopeKey" to "overall",
                "entries" to rows.take(100).map { r ->
                    mapOf(
                        "userId" to r.userId,
                        "teamId" to r.teamId,
                        "displayName" to r.displayName,
                        "teamName" to r.teamName,
                        "countryCode" to r.countryCode,
                        "points" to r.points,
                        "weeklyPoints" to r.weeklyPoints,
                        "rank" to r.rank,
                        "previousRank" to r.previousRank
                    )
                },
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        batch.commit().await()
        if (actorUid.isNotBlank()) {
            runCatching { writeAuditLog(actorUid, actorName, "SCORE_GAMEWEEK", "SCORING", gwKey, "Scored ${updatedTeams.size} squads for GW $gameweekNumber (v$scoringVersion)") }
        }
        updatedTeams.size
    }

    suspend fun writeAuditLog(
        actorUid: String,
        actorName: String,
        action: String,
        targetType: String,
        targetId: String,
        summary: String
    ): Result<Unit> = runCatching {
        auditLogs.document().set(
            hashMapOf(
                "actorUid" to actorUid,
                "actorName" to actorName.take(80),
                "action" to action.take(60),
                "targetType" to targetType.take(40),
                "targetId" to targetId.take(128),
                "summary" to summary.take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
