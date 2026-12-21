package com.example.domain

import com.example.data.model.LiveEventType
import com.example.data.model.MatchPhase
import com.example.data.model.MatchStatus
import com.example.data.model.PenaltyAttemptDoc
import com.example.data.model.TournamentMatchDoc

enum class MatchControlAction(val label: String) {
    START_MATCH("Start Match"),
    PAUSE_MATCH("Pause"),
    RESUME_MATCH("Resume"),
    HALF_TIME("Half-Time"),
    START_SECOND_HALF("Start 2nd Half"),
    ADD_STOPPAGE("Add Stoppage +1'"),
    END_REGULAR_TIME("End Regular Time"),
    START_EXTRA_TIME("Start Extra Time"),
    EXTRA_TIME_HT("ET Half-Time"),
    START_ET_SECOND_HALF("Start ET 2nd Half"),
    END_EXTRA_TIME("End Extra Time"),
    START_SHOOTOUT("Start Shootout"),
    END_SHOOTOUT("End Shootout"),
    CONFIRM_FULL_TIME("Confirm Full-Time"),
    POSTPONE("Postpone"),
    ABANDON("Abandon"),
    CANCEL("Cancel"),
    REOPEN("Reopen Match")
}

data class MatchTransitionResult(
    val valid: Boolean,
    val error: String = "",
    val updates: Map<String, Any> = emptyMap(),
    val eventType: LiveEventType? = null,
    val eventDescription: String = ""
)

data class ShootoutSummary(
    val homeScored: Int,
    val awayScored: Int,
    val homeTaken: Int,
    val awayTaken: Int,
    val status: String, // IN_PROGRESS, DECIDED, NONE
    val winnerSide: String, // HOME, AWAY, ""
    val winnerName: String
)

object LiveMatchEngine {

    /** Validates and builds Firestore update payload for every live match state transition. */
    fun computeTransition(match: TournamentMatchDoc, action: MatchControlAction): MatchTransitionResult {
        val phase = MatchPhase.fromRaw(match.matchPhase)
        val status = MatchStatus.fromRaw(match.status)

        return when (action) {
            MatchControlAction.START_MATCH -> {
                if (status != MatchStatus.SCHEDULED && status != MatchStatus.POSTPONED) {
                    MatchTransitionResult(false, "Match can only start from Scheduled or Postponed state.")
                } else {
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "status" to MatchStatus.LIVE.name,
                            "matchPhase" to MatchPhase.FIRST_HALF.name,
                            "minute" to 1,
                            "pausedFlag" to false,
                            "officialConfirmed" to false
                        ),
                        eventType = LiveEventType.KICKOFF,
                        eventDescription = "Kickoff! First half underway."
                    )
                }
            }
            MatchControlAction.PAUSE_MATCH -> {
                if (status != MatchStatus.LIVE || match.pausedFlag) {
                    MatchTransitionResult(false, "Match must be live and running to pause.")
                } else {
                    MatchTransitionResult(true, updates = mapOf("pausedFlag" to true))
                }
            }
            MatchControlAction.RESUME_MATCH -> {
                if (status != MatchStatus.LIVE || !match.pausedFlag) {
                    MatchTransitionResult(false, "Match must be paused to resume.")
                } else {
                    MatchTransitionResult(true, updates = mapOf("pausedFlag" to false))
                }
            }
            MatchControlAction.HALF_TIME -> {
                if (status != MatchStatus.LIVE || phase != MatchPhase.FIRST_HALF) {
                    MatchTransitionResult(false, "Half-time can only be called during the 1st Half.")
                } else {
                    val ht = "${match.homeScore}-${match.awayScore}"
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "matchPhase" to MatchPhase.HALF_TIME.name,
                            "halfTimeScore" to ht,
                            "minute" to 45,
                            "pausedFlag" to true
                        ),
                        eventType = LiveEventType.HALF_TIME,
                        eventDescription = "Half-time whistle ($ht)."
                    )
                }
            }
            MatchControlAction.START_SECOND_HALF -> {
                if (phase != MatchPhase.HALF_TIME) {
                    MatchTransitionResult(false, "Second half starts from Half-Time.")
                } else {
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "status" to MatchStatus.LIVE.name,
                            "matchPhase" to MatchPhase.SECOND_HALF.name,
                            "minute" to 46,
                            "stoppageTime" to 0,
                            "pausedFlag" to false
                        ),
                        eventType = LiveEventType.KICKOFF,
                        eventDescription = "Second half underway."
                    )
                }
            }
            MatchControlAction.ADD_STOPPAGE -> {
                if (status != MatchStatus.LIVE) {
                    MatchTransitionResult(false, "Stoppage time can only be added during a live match.")
                } else {
                    val next = (match.stoppageTime.toInt() + 1).coerceAtMost(30)
                    MatchTransitionResult(true, updates = mapOf("stoppageTime" to next))
                }
            }
            MatchControlAction.END_REGULAR_TIME -> {
                if (phase != MatchPhase.SECOND_HALF && phase != MatchPhase.FIRST_HALF) {
                    MatchTransitionResult(false, "Regular time ends from an active half.")
                } else {
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "matchPhase" to MatchPhase.FULL_TIME.name,
                            "minute" to 90,
                            "pausedFlag" to true
                        ),
                        eventType = LiveEventType.FULL_TIME,
                        eventDescription = "End of regular time (${match.homeScore}-${match.awayScore})."
                    )
                }
            }
            MatchControlAction.START_EXTRA_TIME -> {
                if (phase != MatchPhase.FULL_TIME && phase != MatchPhase.SECOND_HALF) {
                    MatchTransitionResult(false, "Extra time starts after regular time.")
                } else {
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "status" to MatchStatus.LIVE.name,
                            "matchPhase" to MatchPhase.EXTRA_TIME_1.name,
                            "minute" to 91,
                            "stoppageTime" to 0,
                            "pausedFlag" to false
                        ),
                        eventType = LiveEventType.KICKOFF,
                        eventDescription = "Extra time 1st half underway."
                    )
                }
            }
            MatchControlAction.EXTRA_TIME_HT -> {
                if (phase != MatchPhase.EXTRA_TIME_1) {
                    MatchTransitionResult(false, "ET Half-time follows ET 1st Half.")
                } else {
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "matchPhase" to MatchPhase.EXTRA_TIME_HT.name,
                            "minute" to 105,
                            "pausedFlag" to true
                        ),
                        eventType = LiveEventType.HALF_TIME,
                        eventDescription = "Extra time half-time."
                    )
                }
            }
            MatchControlAction.START_ET_SECOND_HALF -> {
                if (phase != MatchPhase.EXTRA_TIME_HT) {
                    MatchTransitionResult(false, "ET 2nd half starts from ET Half-Time.")
                } else {
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "matchPhase" to MatchPhase.EXTRA_TIME_2.name,
                            "minute" to 106,
                            "stoppageTime" to 0,
                            "pausedFlag" to false
                        ),
                        eventType = LiveEventType.KICKOFF,
                        eventDescription = "Extra time 2nd half underway."
                    )
                }
            }
            MatchControlAction.END_EXTRA_TIME -> {
                if (phase != MatchPhase.EXTRA_TIME_2 && phase != MatchPhase.EXTRA_TIME_1) {
                    MatchTransitionResult(false, "End Extra Time requires an active ET half.")
                } else {
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "matchPhase" to MatchPhase.FULL_TIME.name,
                            "minute" to 120,
                            "pausedFlag" to true
                        ),
                        eventType = LiveEventType.FULL_TIME,
                        eventDescription = "End of extra time (${match.homeScore}-${match.awayScore})."
                    )
                }
            }
            MatchControlAction.START_SHOOTOUT -> {
                if (phase != MatchPhase.FULL_TIME && phase != MatchPhase.EXTRA_TIME_2) {
                    MatchTransitionResult(false, "Penalty shootout starts after regular or extra time.")
                } else {
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "status" to MatchStatus.LIVE.name,
                            "matchPhase" to MatchPhase.PENALTY_SHOOTOUT.name,
                            "shootoutStatus" to "IN_PROGRESS",
                            "pausedFlag" to true
                        ),
                        eventType = LiveEventType.PENALTY_AWARDED,
                        eventDescription = "Penalty shootout started!"
                    )
                }
            }
            MatchControlAction.END_SHOOTOUT -> {
                if (phase != MatchPhase.PENALTY_SHOOTOUT) {
                    MatchTransitionResult(false, "Match is not in a penalty shootout.")
                } else {
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "matchPhase" to MatchPhase.FULL_TIME.name,
                            "shootoutStatus" to "DECIDED",
                            "pausedFlag" to true
                        ),
                        eventType = LiveEventType.FULL_TIME,
                        eventDescription = "Penalty shootout ended (${match.shootoutHomeScore}-${match.shootoutAwayScore})."
                    )
                }
            }
            MatchControlAction.CONFIRM_FULL_TIME -> {
                MatchTransitionResult(
                    valid = true,
                    updates = mapOf(
                        "status" to MatchStatus.FINISHED.name,
                        "matchPhase" to MatchPhase.FULL_TIME.name,
                        "officialConfirmed" to true,
                        "pausedFlag" to true
                    ),
                    eventType = LiveEventType.FULL_TIME,
                    eventDescription = "Official Full-Time confirmed: ${match.homeShort} ${match.homeScore}-${match.awayScore} ${match.awayShort}"
                )
            }
            MatchControlAction.POSTPONE -> {
                MatchTransitionResult(
                    true,
                    updates = mapOf(
                        "status" to MatchStatus.POSTPONED.name,
                        "matchPhase" to MatchPhase.POSTPONED.name,
                        "pausedFlag" to true
                    )
                )
            }
            MatchControlAction.ABANDON -> {
                MatchTransitionResult(
                    true,
                    updates = mapOf(
                        "status" to MatchStatus.ABANDONED.name,
                        "matchPhase" to MatchPhase.ABANDONED.name,
                        "pausedFlag" to true
                    )
                )
            }
            MatchControlAction.CANCEL -> {
                MatchTransitionResult(
                    true,
                    updates = mapOf(
                        "status" to MatchStatus.CANCELLED.name,
                        "matchPhase" to MatchPhase.CANCELLED.name,
                        "pausedFlag" to true
                    )
                )
            }
            MatchControlAction.REOPEN -> {
                MatchTransitionResult(
                    true,
                    updates = mapOf(
                        "status" to MatchStatus.LIVE.name,
                        "matchPhase" to MatchPhase.SECOND_HALF.name,
                        "officialConfirmed" to false,
                        "pausedFlag" to true
                    )
                )
            }
        }
    }

    /** Official IFAB best-of-5 plus sudden death shootout winner calculator. */
    fun evaluateShootout(
        attempts: List<PenaltyAttemptDoc>,
        homeTeamName: String,
        awayTeamName: String
    ): ShootoutSummary {
        val shootoutOnly = attempts.filter { it.mode == "SHOOTOUT" && it.outcome in listOf("SCORED", "SAVED", "MISSED") }
        val home = shootoutOnly.filter { it.teamSide == "HOME" }
        val away = shootoutOnly.filter { it.teamSide == "AWAY" }
        val homeScored = home.count { it.outcome == "SCORED" }
        val awayScored = away.count { it.outcome == "SCORED" }
        val hTaken = home.size
        val aTaken = away.size

        if (hTaken == 0 && aTaken == 0) {
            return ShootoutSummary(0, 0, 0, 0, "NONE", "", "")
        }

        // Check early clinching in first 5 rounds
        if (hTaken <= 5 && aTaken <= 5) {
            val hRem = 5 - hTaken
            val aRem = 5 - aTaken
            if (homeScored > awayScored + aRem) {
                return ShootoutSummary(homeScored, awayScored, hTaken, aTaken, "DECIDED", "HOME", homeTeamName)
            }
            if (awayScored > homeScored + hRem) {
                return ShootoutSummary(homeScored, awayScored, hTaken, aTaken, "DECIDED", "AWAY", awayTeamName)
            }
        }

        // Sudden death (after 5 each, equal kicks taken, not tied)
        if (hTaken >= 5 && aTaken >= 5 && hTaken == aTaken && homeScored != awayScored) {
            val side = if (homeScored > awayScored) "HOME" else "AWAY"
            val winner = if (side == "HOME") homeTeamName else awayTeamName
            return ShootoutSummary(homeScored, awayScored, hTaken, aTaken, "DECIDED", side, winner)
        }

        return ShootoutSummary(homeScored, awayScored, hTaken, aTaken, "IN_PROGRESS", "", "")
    }

    /** Computes which team side receives the point when a goal is scored (handles own goals properly). */
    fun scoreSideForGoal(teamSide: String, eventType: LiveEventType): String {
        if (eventType == LiveEventType.OWN_GOAL) {
            return if (teamSide == "HOME") "AWAY" else "HOME"
        }
        return teamSide
    }

    fun hasDuplicateFixture(
        existing: List<TournamentMatchDoc>,
        homeId: String,
        awayId: String,
        matchday: Int,
        groupName: String
    ): Boolean = existing.any {
        it.homeTeamId == homeId &&
            it.awayTeamId == awayId &&
            it.matchday.toInt() == matchday &&
            it.groupName.equals(groupName, ignoreCase = true)
    }
}
