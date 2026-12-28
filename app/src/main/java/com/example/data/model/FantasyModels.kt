package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FantasyCompetitionDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val shortCode: String = "",
    val season: String = "2026/27",
    val linkedCompetitionId: String = "",
    val status: String = "ACTIVE", // DRAFT, ACTIVE, LOCKED, COMPLETED, ARCHIVED
    val maxSquadSize: Long = 11L,
    val maxPlayersPerTeam: Long = 3L,
    val currentGameweek: Long = 1L,
    val participantCount: Long = 0L,
    val description: String = "Skill-based fantasy football. Earn XP & digital badges only — no gambling or cash prizes.",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FantasyGameweekDoc(
    @DocumentId val id: String = "",
    val competitionId: String = "",
    val gameweekNumber: Long = 1L,
    val label: String = "Gameweek 1",
    val status: String = "OPEN", // UPCOMING, OPEN, LOCKED, SCORING, COMPLETED
    val deadlineLabel: String = "",
    val deadlineAt: Timestamp? = null,
    val fixtureMatchIds: List<String> = emptyList(),
    val lastCalculatedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isLocked: Boolean
        get() {
            if (status in listOf("LOCKED", "SCORING", "COMPLETED")) return true
            val dMs = deadlineAt?.toDate()?.time
            return dMs != null && System.currentTimeMillis() > dMs
        }
}

@Keep
@IgnoreExtraProperties
data class FantasyScoringRulesDoc(
    @DocumentId val id: String = "default",
    val appearancePoints: Long = 2L,
    val goalFwdPoints: Long = 4L,
    val goalMidPoints: Long = 5L,
    val goalDefGkPoints: Long = 6L,
    val assistPoints: Long = 3L,
    val cleanSheetDefGkPoints: Long = 4L,
    val cleanSheetMidPoints: Long = 1L,
    val savesPerPoint: Long = 3L,
    val penaltySavePoints: Long = 5L,
    val yellowCardPoints: Long = -1L,
    val redCardPoints: Long = -3L,
    val ownGoalPoints: Long = -2L,
    val penaltyMissedPoints: Long = -2L,
    val captainMultiplier: Long = 2L,
    val viceCaptainFallbackMultiplier: Long = 2L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FantasyTeamDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerDisplayName: String = "",
    val ownerCountryCode: String = "",
    val competitionId: String = "",
    val competitionName: String = "",
    val teamName: String = "",
    val formation: String = "4-3-3",
    val playerIds: List<String> = emptyList(),
    val playerNames: Map<String, String> = emptyMap(),
    val playerPositions: Map<String, String> = emptyMap(),
    val captainPlayerId: String = "",
    val viceCaptainPlayerId: String = "",
    val totalPoints: Long = 0L,
    val weeklyPoints: Long = 0L,
    val lastGameweekScored: Long = 0L,
    val lastScoreExplanation: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FantasyPlayerPointDoc(
    @DocumentId val id: String = "",
    val competitionId: String = "",
    val gameweekId: String = "",
    val gameweekNumber: Long = 1L,
    val playerId: String = "",
    val playerName: String = "",
    val position: String = "MID",
    val played: Boolean = true,
    val goals: Long = 0L,
    val assists: Long = 0L,
    val cleanSheet: Boolean = false,
    val saves: Long = 0L,
    val penaltySaves: Long = 0L,
    val yellowCards: Long = 0L,
    val redCards: Long = 0L,
    val ownGoals: Long = 0L,
    val penaltiesMissed: Long = 0L,
    val pointsTotal: Long = 0L,
    val explanation: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FantasyLeaderboardDoc(
    @DocumentId val id: String = "",
    val competitionId: String = "",
    val scope: String = "GLOBAL", // GLOBAL, WEEKLY, COUNTRY, COMPETITION
    val scopeKey: String = "",
    val entries: List<FantasyLeaderboardRow> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FantasyLeaderboardRow(
    val userId: String = "",
    val displayName: String = "",
    val teamName: String = "",
    val countryCode: String = "",
    val points: Long = 0L,
    val rank: Long = 0L
)

data class FormationSpec(
    val code: String,
    val gk: Int = 1,
    val def: Int,
    val mid: Int,
    val fwd: Int
) {
    val total: Int get() = gk + def + mid + fwd
}

object FantasyFormations {
    val all: List<FormationSpec> = listOf(
        FormationSpec("4-3-3", gk = 1, def = 4, mid = 3, fwd = 3),
        FormationSpec("4-4-2", gk = 1, def = 4, mid = 4, fwd = 2),
        FormationSpec("3-5-2", gk = 1, def = 3, mid = 5, fwd = 2),
        FormationSpec("3-4-3", gk = 1, def = 3, mid = 4, fwd = 3),
        FormationSpec("4-2-3-1", gk = 1, def = 4, mid = 5, fwd = 1),
        FormationSpec("5-3-2", gk = 1, def = 5, mid = 3, fwd = 2)
    )

    fun byCode(code: String?): FormationSpec =
        all.firstOrNull { it.code == code } ?: all.first()

    fun normalizePosition(raw: String?): String = when (raw?.uppercase()) {
        "GK" -> "GK"
        "DEF", "RB", "LB", "CB", "RWB", "LWB" -> "DEF"
        "MID", "CDM", "CM", "CAM", "RM", "LM" -> "MID"
        "FWD", "RW", "LW", "ST", "CF", "SS" -> "FWD"
        else -> "MID"
    }
}
