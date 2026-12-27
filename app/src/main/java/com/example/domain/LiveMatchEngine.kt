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

    /** Pure UI helper returning whether a control action is valid for the match's current status/phase. */
    fun isActionAllowed(match: TournamentMatchDoc, action: MatchControlAction): Boolean {
        val phase = MatchPhase.fromRaw(match.matchPhase)
        val status = MatchStatus.fromRaw(match.status)
        return when (action) {
            MatchControlAction.START_MATCH -> status == MatchStatus.SCHEDULED || status == MatchStatus.POSTPONED
            MatchControlAction.PAUSE_MATCH -> status == MatchStatus.LIVE && !match.pausedFlag && MatchClockEngine.isActivePlayingPhase(phase)
            MatchControlAction.RESUME_MATCH -> status == MatchStatus.LIVE && match.pausedFlag && MatchClockEngine.isActivePlayingPhase(phase)
            MatchControlAction.HALF_TIME -> status == MatchStatus.LIVE && phase == MatchPhase.FIRST_HALF
            MatchControlAction.START_SECOND_HALF -> phase == MatchPhase.HALF_TIME
            MatchControlAction.ADD_STOPPAGE -> status == MatchStatus.LIVE
            MatchControlAction.END_REGULAR_TIME -> phase == MatchPhase.SECOND_HALF || phase == MatchPhase.FIRST_HALF
            MatchControlAction.START_EXTRA_TIME -> phase == MatchPhase.FULL_TIME || phase == MatchPhase.SECOND_HALF
            MatchControlAction.EXTRA_TIME_HT -> phase == MatchPhase.EXTRA_TIME_1
            MatchControlAction.START_ET_SECOND_HALF -> phase == MatchPhase.EXTRA_TIME_HT
            MatchControlAction.END_EXTRA_TIME -> phase == MatchPhase.EXTRA_TIME_2 || phase == MatchPhase.EXTRA_TIME_1
            MatchControlAction.START_SHOOTOUT -> phase == MatchPhase.FULL_TIME || phase == MatchPhase.EXTRA_TIME_2
            MatchControlAction.END_SHOOTOUT -> phase == MatchPhase.PENALTY_SHOOTOUT
            MatchControlAction.CONFIRM_FULL_TIME,
            MatchControlAction.POSTPONE,
            MatchControlAction.ABANDON,
            MatchControlAction.CANCEL,
            MatchControlAction.REOPEN -> true
        }
    }

    /** Validates and builds Firestore update payload for every live match state transition. */
    fun computeTransition(
        match: TournamentMatchDoc,
        action: MatchControlAction,
        nowMillis: Long = System.currentTimeMillis(),
        regulationMinutesOverride: Int? = null
    ): MatchTransitionResult {
        val phase = MatchPhase.fromRaw(match.matchPhase)
        val status = MatchStatus.fromRaw(match.status)
        val regMin = MatchClockEngine.effectiveRegulationMinutes(
            (regulationMinutesOverride?.toLong() ?: match.regulationDurationMinutes)
        )
        val halfMin = MatchClockEngine.halfMinutes(regMin)
        val currentSnap = MatchClockEngine.computeSnapshot(match, nowMillis)
        val serverNow = com.google.firebase.firestore.FieldValue.serverTimestamp()

        val maxElapsedSeconds = 86_400L
        fun runningElapsedAtNow(): Long = currentSnap.elapsedSeconds.coerceIn(0L, maxElapsedSeconds)

        return when (action) {
            MatchControlAction.START_MATCH -> {
                if (status == MatchStatus.LIVE) {
                    MatchTransitionResult(false, "Match is already LIVE — duplicate kickoff blocked.")
                } else if (status != MatchStatus.SCHEDULED && status != MatchStatus.POSTPONED) {
                    MatchTransitionResult(false, "Match can only start from Scheduled or Postponed state.")
                } else {
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "status" to MatchStatus.LIVE.name,
                            "matchStatus" to MatchStatus.LIVE.name,
                            "matchPhase" to MatchPhase.FIRST_HALF.name,
                            "currentPeriod" to MatchPhase.FIRST_HALF.name,
                            "minute" to 0L,
                            "stoppageTime" to 0L,
                            "stoppageTimeSeconds" to 0L,
                            "accumulatedElapsedSeconds" to 0L,
                            "regulationDurationMinutes" to regMin.toLong(),
                            "kickoffAt" to serverNow,
                            "periodStartedAt" to serverNow,
                            "lastClockUpdateAt" to serverNow,
                            "pausedFlag" to false,
                            "officialConfirmed" to false
                        ),
                        eventType = LiveEventType.KICKOFF,
                        eventDescription = "Kickoff! First half underway (00:00)."
                    )
                }
            }
            MatchControlAction.PAUSE_MATCH -> {
                if (status != MatchStatus.LIVE || match.pausedFlag || !MatchClockEngine.isActivePlayingPhase(phase)) {
                    MatchTransitionResult(false, "Match must be live and running to pause.")
                } else {
                    val savedSec = runningElapsedAtNow()
                    val savedMin = (savedSec / 60L).toInt().coerceIn(0, 150)
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "pausedFlag" to true,
                            "pausedAt" to serverNow,
                            "accumulatedElapsedSeconds" to savedSec,
                            "minute" to savedMin.toLong(),
                            "lastClockUpdateAt" to serverNow
                        ),
                        eventType = LiveEventType.CLOCK_PAUSED,
                        eventDescription = "Clock paused at ${MatchClockEngine.formatMmSs(savedSec)}."
                    )
                }
            }
            MatchControlAction.RESUME_MATCH -> {
                if (status != MatchStatus.LIVE || !match.pausedFlag || !MatchClockEngine.isActivePlayingPhase(phase)) {
                    MatchTransitionResult(false, "Match must be paused in an active half to resume.")
                } else {
                    val savedSec = currentSnap.elapsedSeconds.coerceIn(0L, maxElapsedSeconds)
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "pausedFlag" to false,
                            "periodStartedAt" to serverNow,
                            "accumulatedElapsedSeconds" to savedSec,
                            "lastClockUpdateAt" to serverNow
                        ),
                        eventType = LiveEventType.CLOCK_RESUMED,
                        eventDescription = "Clock resumed from ${MatchClockEngine.formatMmSs(savedSec)}."
                    )
                }
            }
            MatchControlAction.HALF_TIME -> {
                if (status != MatchStatus.LIVE || phase != MatchPhase.FIRST_HALF) {
                    MatchTransitionResult(false, "Half-time can only be called during the 1st Half.")
                } else {
                    val ht = "${match.homeScore}-${match.awayScore}"
                    val savedSec = runningElapsedAtNow().coerceIn((halfMin * 60L).coerceAtMost(maxElapsedSeconds), maxElapsedSeconds)
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "matchStatus" to MatchStatus.LIVE.name,
                            "matchPhase" to MatchPhase.HALF_TIME.name,
                            "currentPeriod" to MatchPhase.HALF_TIME.name,
                            "halfTimeScore" to ht,
                            "minute" to halfMin.toLong(),
                            "accumulatedElapsedSeconds" to savedSec,
                            "pausedAt" to serverNow,
                            "lastClockUpdateAt" to serverNow,
                            "pausedFlag" to true
                        ),
                        eventType = LiveEventType.HALF_TIME,
                        eventDescription = "Half-time whistle ($ht) at ${currentSnap.shortMinuteLabel}."
                    )
                }
            }
            MatchControlAction.START_SECOND_HALF -> {
                if (phase != MatchPhase.HALF_TIME) {
                    MatchTransitionResult(false, "Second half starts from Half-Time.")
                } else {
                    val startSec = halfMin * 60L
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "status" to MatchStatus.LIVE.name,
                            "matchStatus" to MatchStatus.LIVE.name,
                            "matchPhase" to MatchPhase.SECOND_HALF.name,
                            "currentPeriod" to MatchPhase.SECOND_HALF.name,
                            "minute" to halfMin.toLong(),
                            "stoppageTime" to 0L,
                            "stoppageTimeSeconds" to 0L,
                            "accumulatedElapsedSeconds" to startSec,
                            "periodStartedAt" to serverNow,
                            "lastClockUpdateAt" to serverNow,
                            "pausedFlag" to false
                        ),
                        eventType = LiveEventType.KICKOFF,
                        eventDescription = "Second half underway (${MatchClockEngine.formatMmSs(startSec)})."
                    )
                }
            }
            MatchControlAction.ADD_STOPPAGE -> {
                if (status != MatchStatus.LIVE) {
                    MatchTransitionResult(false, "Stoppage time can only be added during a live match.")
                } else {
                    val next = (match.stoppageTime.toInt() + 1).coerceAtMost(30)
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "stoppageTime" to next.toLong(),
                            "stoppageTimeSeconds" to (next * 60L),
                            "lastClockUpdateAt" to serverNow
                        ),
                        eventType = LiveEventType.STOPPAGE_ADDED,
                        eventDescription = "Added stoppage time: +$next min."
                    )
                }
            }
            MatchControlAction.END_REGULAR_TIME -> {
                if (phase != MatchPhase.SECOND_HALF && phase != MatchPhase.FIRST_HALF) {
                    MatchTransitionResult(false, "Regular time ends from an active half.")
                } else {
                    val savedSec = runningElapsedAtNow().coerceIn((regMin * 60L).coerceAtMost(maxElapsedSeconds), maxElapsedSeconds)
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "matchPhase" to MatchPhase.FULL_TIME.name,
                            "currentPeriod" to MatchPhase.FULL_TIME.name,
                            "minute" to regMin.toLong(),
                            "accumulatedElapsedSeconds" to savedSec,
                            "pausedAt" to serverNow,
                            "lastClockUpdateAt" to serverNow,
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
                    val startSec = regMin * 60L
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "status" to MatchStatus.LIVE.name,
                            "matchStatus" to MatchStatus.LIVE.name,
                            "matchPhase" to MatchPhase.EXTRA_TIME_1.name,
                            "currentPeriod" to MatchPhase.EXTRA_TIME_1.name,
                            "minute" to regMin.toLong(),
                            "stoppageTime" to 0L,
                            "stoppageTimeSeconds" to 0L,
                            "accumulatedElapsedSeconds" to startSec,
                            "periodStartedAt" to serverNow,
                            "lastClockUpdateAt" to serverNow,
                            "pausedFlag" to false
                        ),
                        eventType = LiveEventType.KICKOFF,
                        eventDescription = "Extra time 1st half underway (${MatchClockEngine.formatMmSs(startSec)})."
                    )
                }
            }
            MatchControlAction.EXTRA_TIME_HT -> {
                if (phase != MatchPhase.EXTRA_TIME_1) {
                    MatchTransitionResult(false, "ET Half-time follows ET 1st Half.")
                } else {
                    val endEt1Sec = ((regMin + 15) * 60L).coerceAtMost(maxElapsedSeconds)
                    val savedSec = runningElapsedAtNow().coerceIn(endEt1Sec, maxElapsedSeconds)
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "matchPhase" to MatchPhase.EXTRA_TIME_HT.name,
                            "currentPeriod" to MatchPhase.EXTRA_TIME_HT.name,
                            "minute" to (regMin + 15).coerceIn(0, 150).toLong(),
                            "accumulatedElapsedSeconds" to savedSec,
                            "pausedAt" to serverNow,
                            "lastClockUpdateAt" to serverNow,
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
                    val startSec = ((regMin + 15) * 60L).coerceAtMost(maxElapsedSeconds)
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "matchPhase" to MatchPhase.EXTRA_TIME_2.name,
                            "currentPeriod" to MatchPhase.EXTRA_TIME_2.name,
                            "minute" to (regMin + 15).coerceIn(0, 150).toLong(),
                            "stoppageTime" to 0L,
                            "stoppageTimeSeconds" to 0L,
                            "accumulatedElapsedSeconds" to startSec,
                            "periodStartedAt" to serverNow,
                            "lastClockUpdateAt" to serverNow,
                            "pausedFlag" to false
                        ),
                        eventType = LiveEventType.KICKOFF,
                        eventDescription = "Extra time 2nd half underway (${MatchClockEngine.formatMmSs(startSec)})."
                    )
                }
            }
            MatchControlAction.END_EXTRA_TIME -> {
                if (phase != MatchPhase.EXTRA_TIME_2 && phase != MatchPhase.EXTRA_TIME_1) {
                    MatchTransitionResult(false, "End Extra Time requires an active ET half.")
                } else {
                    val endEt2Sec = ((regMin + 30) * 60L).coerceAtMost(maxElapsedSeconds)
                    val savedSec = runningElapsedAtNow().coerceIn(endEt2Sec, maxElapsedSeconds)
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "matchPhase" to MatchPhase.FULL_TIME.name,
                            "currentPeriod" to MatchPhase.FULL_TIME.name,
                            "minute" to (regMin + 30).coerceIn(0, 150).toLong(),
                            "accumulatedElapsedSeconds" to savedSec,
                            "pausedAt" to serverNow,
                            "lastClockUpdateAt" to serverNow,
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
                    val savedSec = runningElapsedAtNow()
                    MatchTransitionResult(
                        valid = true,
                        updates = mapOf(
                            "status" to MatchStatus.LIVE.name,
                            "matchStatus" to MatchStatus.LIVE.name,
                            "matchPhase" to MatchPhase.PENALTY_SHOOTOUT.name,
                            "currentPeriod" to MatchPhase.PENALTY_SHOOTOUT.name,
                            "shootoutStatus" to "IN_PROGRESS",
                            "accumulatedElapsedSeconds" to savedSec,
                            "pausedAt" to serverNow,
                            "lastClockUpdateAt" to serverNow,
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
                            "currentPeriod" to MatchPhase.FULL_TIME.name,
                            "shootoutStatus" to "DECIDED",
                            "lastClockUpdateAt" to serverNow,
                            "pausedFlag" to true
                        ),
                        eventType = LiveEventType.FULL_TIME,
                        eventDescription = "Penalty shootout ended (${match.shootoutHomeScore}-${match.shootoutAwayScore})."
                    )
                }
            }
            MatchControlAction.CONFIRM_FULL_TIME -> {
                val savedSec = runningElapsedAtNow()
                MatchTransitionResult(
                    valid = true,
                    updates = mapOf(
                        "status" to MatchStatus.FINISHED.name,
                        "matchStatus" to MatchStatus.FINISHED.name,
                        "matchPhase" to MatchPhase.FULL_TIME.name,
                        "currentPeriod" to MatchPhase.FULL_TIME.name,
                        "officialConfirmed" to true,
                        "accumulatedElapsedSeconds" to savedSec,
                        "pausedAt" to serverNow,
                        "lastClockUpdateAt" to serverNow,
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
                        "matchStatus" to MatchStatus.POSTPONED.name,
                        "matchPhase" to MatchPhase.POSTPONED.name,
                        "currentPeriod" to MatchPhase.POSTPONED.name,
                        "accumulatedElapsedSeconds" to runningElapsedAtNow(),
                        "pausedAt" to serverNow,
                        "lastClockUpdateAt" to serverNow,
                        "pausedFlag" to true
                    )
                )
            }
            MatchControlAction.ABANDON -> {
                MatchTransitionResult(
                    true,
                    updates = mapOf(
                        "status" to MatchStatus.ABANDONED.name,
                        "matchStatus" to MatchStatus.ABANDONED.name,
                        "matchPhase" to MatchPhase.ABANDONED.name,
                        "currentPeriod" to MatchPhase.ABANDONED.name,
                        "accumulatedElapsedSeconds" to runningElapsedAtNow(),
                        "pausedAt" to serverNow,
                        "lastClockUpdateAt" to serverNow,
                        "pausedFlag" to true
                    )
                )
            }
            MatchControlAction.CANCEL -> {
                MatchTransitionResult(
                    true,
                    updates = mapOf(
                        "status" to MatchStatus.CANCELLED.name,
                        "matchStatus" to MatchStatus.CANCELLED.name,
                        "matchPhase" to MatchPhase.CANCELLED.name,
                        "currentPeriod" to MatchPhase.CANCELLED.name,
                        "accumulatedElapsedSeconds" to runningElapsedAtNow(),
                        "pausedAt" to serverNow,
                        "lastClockUpdateAt" to serverNow,
                        "pausedFlag" to true
                    )
                )
            }
            MatchControlAction.REOPEN -> {
                MatchTransitionResult(
                    true,
                    updates = mapOf(
                        "status" to MatchStatus.LIVE.name,
                        "matchStatus" to MatchStatus.LIVE.name,
                        "matchPhase" to MatchPhase.SECOND_HALF.name,
                        "currentPeriod" to MatchPhase.SECOND_HALF.name,
                        "officialConfirmed" to false,
                        "accumulatedElapsedSeconds" to runningElapsedAtNow().coerceIn((halfMin * 60L).coerceAtMost(maxElapsedSeconds), maxElapsedSeconds),
                        "lastClockUpdateAt" to serverNow,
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

    /** Computes the projected (homeScore, awayScore) after confirming a goal event. */
    fun projectedScoreAfterGoal(
        match: TournamentMatchDoc,
        teamSide: String,
        eventType: LiveEventType
    ): Pair<Int, Int> {
        val h = match.homeScore.toInt()
        val a = match.awayScore.toInt()
        if (!eventType.isGoal) return h to a
        val creditSide = scoreSideForGoal(teamSide, eventType)
        return if (creditSide == "HOME") (h + 1) to a else h to (a + 1)
    }

    /** Generates clear broadcast commentary text for a confirmed goal event. */
    fun formatGoalCommentary(
        scorerName: String,
        teamName: String,
        eventType: LiveEventType,
        minuteLabel: String,
        assistName: String,
        homeShort: String,
        newHomeScore: Int,
        newAwayScore: Int,
        awayShort: String,
        description: String = ""
    ): String {
        val who = scorerName.ifBlank { "Unlisted scorer" }
        val kind = when (eventType) {
            LiveEventType.PENALTY_GOAL -> "Penalty goal (normal play)"
            LiveEventType.OWN_GOAL -> "Own goal"
            LiveEventType.FREE_KICK_GOAL -> "Free-kick goal"
            LiveEventType.HEADER_GOAL -> "Header goal"
            LiveEventType.COUNTER_ATTACK_GOAL -> "Counter-attack goal"
            LiveEventType.OTHER_GOAL -> "Goal"
            else -> "Goal"
        }
        val ast = if (assistName.isNotBlank() && eventType != LiveEventType.OWN_GOAL && eventType != LiveEventType.PENALTY_GOAL) {
            " Assisted by $assistName."
        } else ""
        val extra = if (description.isNotBlank()) " ${description.trim()}" else ""
        return "GOAL! $minuteLabel $kind by $who ($teamName).$ast Score: $homeShort $newHomeScore-$newAwayScore $awayShort.$extra".take(400)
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
