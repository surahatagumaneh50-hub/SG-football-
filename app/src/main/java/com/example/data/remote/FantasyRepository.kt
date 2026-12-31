package com.example.data.remote

import com.example.data.model.FantasyCompetitionDoc
import com.example.data.model.FantasyGameweekDoc
import com.example.data.model.FantasyScoringRulesDoc
import com.example.data.model.FantasyTeamDoc
import com.example.domain.FantasyMatchLineScore
import com.example.domain.FantasyScoringEngine
import com.google.firebase.Timestamp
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

    fun observeCompetitions(): Flow<List<FantasyCompetitionDoc>> = callbackFlow {
        val reg = competitions.orderBy("updatedAt", Query.Direction.DESCENDING).limit(50)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(FantasyCompetitionDoc::class.java)?.copy(id = it.id) })
            }
        awaitClose { reg.remove() }
    }

    fun observeGameweeks(competitionId: String): Flow<List<FantasyGameweekDoc>> = callbackFlow {
        val query = if (competitionId.isBlank()) {
            gameweeks.limit(50)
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
        val reg = teams.orderBy("totalPoints", Query.Direction.DESCENDING).limit(100)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents.orEmpty().mapNotNull { it.toObject(FantasyTeamDoc::class.java)?.copy(id = it.id) })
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
        val payload = hashMapOf<String, Any>(
            "userId" to team.userId,
            "ownerDisplayName" to team.ownerDisplayName.take(80),
            "ownerCountryCode" to team.ownerCountryCode.take(8),
            "competitionId" to team.competitionId.ifBlank { "global" },
            "competitionName" to team.competitionName.ifBlank { "SG Global Fantasy" },
            "teamName" to team.teamName.trim().take(40),
            "formation" to team.formation,
            "playerIds" to team.playerIds.distinct().take(15),
            "playerNames" to team.playerNames,
            "playerPositions" to team.playerPositions,
            "captainPlayerId" to team.captainPlayerId,
            "viceCaptainPlayerId" to team.viceCaptainPlayerId,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!existing.exists()) {
            payload["totalPoints"] = 0L
            payload["weeklyPoints"] = 0L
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

    suspend fun saveCompetition(comp: FantasyCompetitionDoc): Result<String> = runCatching {
        val ref = if (comp.id.isBlank()) competitions.document() else competitions.document(comp.id)
        val payload = hashMapOf(
            "name" to comp.name.trim().take(100),
            "shortCode" to comp.shortCode.trim().take(16),
            "season" to comp.season.trim().take(24),
            "linkedCompetitionId" to comp.linkedCompetitionId.trim().take(128),
            "status" to comp.status.ifBlank { "ACTIVE" },
            "maxSquadSize" to comp.maxSquadSize.coerceIn(5L, 15L),
            "maxPlayersPerTeam" to comp.maxPlayersPerTeam.coerceIn(1L, 11L),
            "currentGameweek" to comp.currentGameweek.coerceAtLeast(1L),
            "description" to comp.description.trim().take(500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (comp.id.isBlank()) payload["createdAt"] = FieldValue.serverTimestamp()
        ref.set(payload, SetOptions.merge()).await()
        ref.id
    }

    suspend fun saveGameweek(gw: FantasyGameweekDoc): Result<String> = runCatching {
        val ref = if (gw.id.isBlank()) gameweeks.document() else gameweeks.document(gw.id)
        val payload = hashMapOf<String, Any?>(
            "competitionId" to gw.competitionId,
            "gameweekNumber" to gw.gameweekNumber.coerceIn(1L, 100L),
            "label" to gw.label.ifBlank { "Gameweek ${gw.gameweekNumber}" }.take(60),
            "status" to gw.status.ifBlank { "OPEN" },
            "deadlineLabel" to gw.deadlineLabel.take(60),
            "deadlineAt" to gw.deadlineAt,
            "fixtureMatchIds" to gw.fixtureMatchIds.take(30),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (gw.id.isBlank()) payload["createdAt"] = FieldValue.serverTimestamp()
        ref.set(payload, SetOptions.merge()).await()
        ref.id
    }

    suspend fun saveScoringRules(rules: FantasyScoringRulesDoc): Result<Unit> = runCatching {
        scoringRules.document("default").set(
            hashMapOf(
                "appearancePoints" to rules.appearancePoints,
                "goalFwdPoints" to rules.goalFwdPoints,
                "goalMidPoints" to rules.goalMidPoints,
                "goalDefGkPoints" to rules.goalDefGkPoints,
                "assistPoints" to rules.assistPoints,
                "cleanSheetDefGkPoints" to rules.cleanSheetDefGkPoints,
                "cleanSheetMidPoints" to rules.cleanSheetMidPoints,
                "savesPerPoint" to rules.savesPerPoint.coerceAtLeast(1L),
                "penaltySavePoints" to rules.penaltySavePoints,
                "yellowCardPoints" to rules.yellowCardPoints,
                "redCardPoints" to rules.redCardPoints,
                "ownGoalPoints" to rules.ownGoalPoints,
                "penaltyMissedPoints" to rules.penaltyMissedPoints,
                "captainMultiplier" to rules.captainMultiplier.coerceIn(1L, 3L),
                "viceCaptainFallbackMultiplier" to rules.viceCaptainFallbackMultiplier.coerceIn(1L, 3L),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
    }

    /**
     * Admin idempotent gameweek scoring run: computes every player's points and updates
     * participating Fantasy squads without double-counting the same gameweek.
     */
    suspend fun scoreGameweek(
        competitionId: String,
        gameweekNumber: Long,
        lines: List<FantasyMatchLineScore>,
        rules: FantasyScoringRulesDoc
    ): Result<Int> = runCatching {
        val pointsMap = lines.associate { line ->
            line.playerId to FantasyScoringEngine.calculatePlayerPoints(line, rules)
        }
        val batch = firestore.batch()
        val gwKey = "${competitionId.ifBlank { "global" }}_gw$gameweekNumber"
        pointsMap.values.forEach { pp ->
            val docId = "${gwKey}_${pp.playerId}".replace(Regex("[^a-zA-Z0-9_-]"), "_").take(128)
            batch.set(
                firestore.collection("fantasyPlayerPoints").document(docId),
                hashMapOf(
                    "competitionId" to competitionId,
                    "gameweekId" to gwKey,
                    "gameweekNumber" to gameweekNumber,
                    "playerId" to pp.playerId,
                    "playerName" to pp.playerName,
                    "position" to pp.position,
                    "played" to pp.played,
                    "goals" to pp.goals,
                    "assists" to pp.assists,
                    "cleanSheet" to pp.cleanSheet,
                    "saves" to pp.saves,
                    "penaltySaves" to pp.penaltySaves,
                    "yellowCards" to pp.yellowCards,
                    "redCards" to pp.redCards,
                    "ownGoals" to pp.ownGoals,
                    "penaltiesMissed" to pp.penaltiesMissed,
                    "pointsTotal" to pp.pointsTotal,
                    "explanation" to pp.explanation,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        val squadSnaps = if (competitionId.isBlank()) {
            teams.get().await().documents
        } else {
            teams.whereEqualTo("competitionId", competitionId).get().await().documents
        }

        var scored = 0
        squadSnaps.forEach { snap ->
            val team = snap.toObject(FantasyTeamDoc::class.java)?.copy(id = snap.id) ?: return@forEach
            val res = FantasyScoringEngine.calculateTeamGameweekPoints(team, pointsMap, rules)
            // Idempotent: replace prior weeklyPoints if re-scoring same gameweek
            val newTotal = if (team.lastGameweekScored == gameweekNumber) {
                (team.totalPoints - team.weeklyPoints + res.points).coerceAtLeast(0L)
            } else {
                (team.totalPoints + res.points).coerceAtLeast(0L)
            }
            batch.update(
                snap.reference,
                mapOf(
                    "weeklyPoints" to res.points,
                    "totalPoints" to newTotal,
                    "lastGameweekScored" to gameweekNumber,
                    "lastScoreExplanation" to res.explanation.take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            scored++
        }
        batch.commit().await()
        scored
    }
}
