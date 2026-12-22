package com.example.domain

import com.example.data.model.MatchDetailItem
import com.example.data.model.MatchPhase
import com.example.data.model.MatchStatus
import com.example.data.model.TournamentMatchDoc
import java.util.Locale
import kotlin.math.max

/** Immutable snapshot of a server-synchronized football match clock at a specific instant. */
data class MatchClockSnapshot(
    val elapsedSeconds: Long,
    val displayClock: String,      // e.g. "00:04", "45+02:15", "67:24", "HT", "FT"
    val livePillText: String,      // e.g. "LIVE 00:04", "PAUSED 23:18", "HT", "FT"
    val shortMinuteLabel: String,  // e.g. "67'", "45+3'", "90+5'", "HT", "FT"
    val periodLabel: String,       // e.g. "1st Half", "Half-Time", "2nd Half", "Paused"
    val stoppageLabel: String,     // e.g. "+3'", "+5'", ""
    val minuteForEvent: Int,       // base minute for prefilling goal/card forms
    val extraMinuteForEvent: Int,  // stoppage minute (1..30) when beyond period regulation
    val isLive: Boolean,
    val isRunning: Boolean,
    val isPaused: Boolean,
    val isInStoppage: Boolean,
    val regulationMinutes: Int,
    val halfMinutes: Int,
    val progressFraction: Float = 0f,
    val secondProgress: Float = 0f,
    val minuteTick: Int = 0,
    val effectivePhase: MatchPhase = MatchPhase.NOT_STARTED,
    val isExtraTime: Boolean = false
)

/**
 * Pure Kotlin server-synchronized football match clock engine.
 * All displayed times are derived from server timestamps (kickoffAt, periodStartedAt,
 * accumulatedElapsedSeconds) rather than a client-side counter.
 */
object MatchClockEngine {

    private const val EXTRA_TIME_HALF_MINUTES = 15

    fun effectiveRegulationMinutes(raw: Long): Int =
        if (raw in 20L..180L) raw.toInt() else 90

    fun halfMinutes(regulationMinutes: Int): Int =
        (regulationMinutes / 2).coerceAtLeast(10)

    /** Ensures a LIVE match with unset/NOT_STARTED phase still ticks smoothly as First Half. */
    fun effectivePhase(statusRaw: String, phaseRaw: String): MatchPhase {
        val status = MatchStatus.fromRaw(statusRaw)
        val phase = MatchPhase.fromRaw(phaseRaw)
        return if (status == MatchStatus.LIVE && phase == MatchPhase.NOT_STARTED) {
            MatchPhase.FIRST_HALF
        } else {
            phase
        }
    }

    fun isActivePlayingPhase(phase: MatchPhase): Boolean = when (phase) {
        MatchPhase.FIRST_HALF,
        MatchPhase.SECOND_HALF,
        MatchPhase.EXTRA_TIME_1,
        MatchPhase.EXTRA_TIME_2 -> true
        else -> false
    }

    /** Exact starting second of a period for a given regulation duration. */
    fun periodStartSeconds(phase: MatchPhase, regulationMinutes: Int): Long {
        val reg = regulationMinutes.coerceIn(20, 180)
        val half = halfMinutes(reg)
        return when (phase) {
            MatchPhase.FIRST_HALF, MatchPhase.NOT_STARTED -> 0L
            MatchPhase.HALF_TIME, MatchPhase.SECOND_HALF -> half * 60L
            MatchPhase.EXTRA_TIME_1 -> reg * 60L
            MatchPhase.EXTRA_TIME_HT, MatchPhase.EXTRA_TIME_2 -> (reg + EXTRA_TIME_HALF_MINUTES) * 60L
            MatchPhase.PENALTY_SHOOTOUT -> (reg + EXTRA_TIME_HALF_MINUTES * 2) * 60L
            MatchPhase.FULL_TIME -> reg * 60L
            else -> 0L
        }
    }

    /** Exact regulation end minute for a playing period (e.g. 45, 90, 105, 120). */
    fun periodEndMinute(phase: MatchPhase, regulationMinutes: Int): Int {
        val reg = regulationMinutes.coerceIn(20, 180)
        val half = halfMinutes(reg)
        return when (phase) {
            MatchPhase.FIRST_HALF -> half
            MatchPhase.SECOND_HALF -> reg
            MatchPhase.EXTRA_TIME_1 -> reg + EXTRA_TIME_HALF_MINUTES
            MatchPhase.EXTRA_TIME_2 -> reg + EXTRA_TIME_HALF_MINUTES * 2
            else -> reg
        }
    }

    fun computeSnapshot(
        match: TournamentMatchDoc,
        nowMillis: Long = System.currentTimeMillis(),
        clockOffsetMillis: Long = 0L
    ): MatchClockSnapshot = computeSnapshot(
        statusRaw = match.status.ifBlank { match.matchStatus },
        phaseRaw = match.matchPhase.ifBlank { match.currentPeriod },
        pausedFlag = match.pausedFlag,
        legacyMinute = match.minute.toInt(),
        stoppageMinutes = effectiveStoppageMinutes(match.stoppageTime, match.stoppageTimeSeconds),
        accumulatedElapsedSeconds = match.accumulatedElapsedSeconds,
        regulationDurationMinutes = match.regulationDurationMinutes,
        kickoffAtMillis = match.kickoffAt?.toDate()?.time,
        periodStartedAtMillis = match.periodStartedAt?.toDate()?.time,
        nowMillis = nowMillis + clockOffsetMillis
    )

    fun computeSnapshot(
        match: MatchDetailItem,
        nowMillis: Long = System.currentTimeMillis(),
        clockOffsetMillis: Long = 0L
    ): MatchClockSnapshot = computeSnapshot(
        statusRaw = match.status.name,
        phaseRaw = match.matchPhase,
        pausedFlag = match.pausedFlag,
        legacyMinute = match.minute,
        stoppageMinutes = effectiveStoppageMinutes(match.stoppageTime.toLong(), match.stoppageTimeSeconds),
        accumulatedElapsedSeconds = match.accumulatedElapsedSeconds,
        regulationDurationMinutes = match.regulationDurationMinutes.toLong(),
        kickoffAtMillis = match.kickoffAtMillis,
        periodStartedAtMillis = match.periodStartedAtMillis,
        nowMillis = nowMillis + clockOffsetMillis
    )

    fun effectiveStoppageMinutes(stoppageTime: Long, stoppageTimeSeconds: Long): Int {
        val fromSec = if (stoppageTimeSeconds > 0L) (stoppageTimeSeconds / 60L).toInt() else 0
        return max(stoppageTime.toInt(), fromSec).coerceIn(0, 30)
    }

    fun computeSnapshot(
        statusRaw: String,
        phaseRaw: String,
        pausedFlag: Boolean,
        legacyMinute: Int,
        stoppageMinutes: Int,
        accumulatedElapsedSeconds: Long,
        regulationDurationMinutes: Long,
        kickoffAtMillis: Long?,
        periodStartedAtMillis: Long?,
        nowMillis: Long = System.currentTimeMillis()
    ): MatchClockSnapshot {
        val status = MatchStatus.fromRaw(statusRaw)
        val phase = effectivePhase(statusRaw, phaseRaw)
        val reg = effectiveRegulationMinutes(regulationDurationMinutes)
        val half = halfMinutes(reg)
        val isLive = status == MatchStatus.LIVE
        val activePhase = isActivePlayingPhase(phase)
        val isRunning = isLive && !pausedFlag && activePhase
        val isPaused = isLive && pausedFlag && activePhase
        val isExtraTime = phase == MatchPhase.EXTRA_TIME_1 ||
            phase == MatchPhase.EXTRA_TIME_HT ||
            phase == MatchPhase.EXTRA_TIME_2 ||
            phase == MatchPhase.PENALTY_SHOOTOUT
        val totalTrackSec = (if (isExtraTime) (reg + EXTRA_TIME_HALF_MINUTES * 2) else reg) * 60L

        val elapsedSeconds: Long = when {
            isRunning -> {
                val anchor = periodStartedAtMillis ?: if (phase == MatchPhase.FIRST_HALF) kickoffAtMillis else null
                if (anchor != null) {
                    val deltaSec = max(0L, (nowMillis - anchor) / 1000L)
                    max(0L, accumulatedElapsedSeconds) + deltaSec
                } else {
                    max(accumulatedElapsedSeconds, legacyMinute.coerceAtLeast(0) * 60L)
                }
            }
            accumulatedElapsedSeconds > 0L -> accumulatedElapsedSeconds
            legacyMinute > 0 && status != MatchStatus.SCHEDULED -> legacyMinute * 60L
            else -> 0L
        }

        val progress = if (totalTrackSec > 0L) {
            (elapsedSeconds.toFloat() / totalTrackSec.toFloat()).coerceIn(0f, 1f)
        } else 0f
        val secInMin = (elapsedSeconds % 60L).toInt().coerceIn(0, 59)
        val secProgress = secInMin / 60f

        val stoppageLabel = if (stoppageMinutes > 0 && (isLive || phase == MatchPhase.HALF_TIME || phase == MatchPhase.EXTRA_TIME_HT)) {
            "+$stoppageMinutes'"
        } else {
            ""
        }

        // Terminal & non-playing statuses
        if (status == MatchStatus.SCHEDULED) {
            return MatchClockSnapshot(
                elapsedSeconds = 0L,
                displayClock = "00:00",
                livePillText = "UPCOMING",
                shortMinuteLabel = "PRE",
                periodLabel = "Not Started",
                stoppageLabel = "",
                minuteForEvent = 0,
                extraMinuteForEvent = 0,
                isLive = false,
                isRunning = false,
                isPaused = false,
                isInStoppage = false,
                regulationMinutes = reg,
                halfMinutes = half,
                progressFraction = 0f,
                secondProgress = 0f,
                minuteTick = 0,
                effectivePhase = phase,
                isExtraTime = false
            )
        }
        if (status == MatchStatus.POSTPONED) {
            return nonPlayingSnapshot(elapsedSeconds, "PPD", "POSTPONED", "PPD", "Postponed", reg, half, progress, phase)
        }
        if (status == MatchStatus.ABANDONED) {
            return nonPlayingSnapshot(elapsedSeconds, "ABD", "ABANDONED", "ABD", "Abandoned", reg, half, progress, phase)
        }
        if (status == MatchStatus.CANCELLED) {
            return nonPlayingSnapshot(elapsedSeconds, "CANC", "CANCELLED", "CANC", "Cancelled", reg, half, progress, phase)
        }
        if (status == MatchStatus.FINISHED) {
            return nonPlayingSnapshot(elapsedSeconds, "FT", "FT", "FT", "Full-Time", reg, half, 1f, MatchPhase.FULL_TIME)
        }

        // Live non-running phases
        when (phase) {
            MatchPhase.HALF_TIME -> {
                return MatchClockSnapshot(
                    elapsedSeconds = elapsedSeconds,
                    displayClock = "HT",
                    livePillText = "HT",
                    shortMinuteLabel = "HT",
                    periodLabel = "Half-Time",
                    stoppageLabel = stoppageLabel,
                    minuteForEvent = half,
                    extraMinuteForEvent = 0,
                    isLive = true,
                    isRunning = false,
                    isPaused = true,
                    isInStoppage = false,
                    regulationMinutes = reg,
                    halfMinutes = half,
                    progressFraction = 0.5f,
                    secondProgress = 0f,
                    minuteTick = 0,
                    effectivePhase = phase,
                    isExtraTime = false
                )
            }
            MatchPhase.EXTRA_TIME_HT -> {
                return MatchClockSnapshot(
                    elapsedSeconds = elapsedSeconds,
                    displayClock = "ET HT",
                    livePillText = "ET HT",
                    shortMinuteLabel = "ET HT",
                    periodLabel = "ET Half-Time",
                    stoppageLabel = stoppageLabel,
                    minuteForEvent = reg + EXTRA_TIME_HALF_MINUTES,
                    extraMinuteForEvent = 0,
                    isLive = true,
                    isRunning = false,
                    isPaused = true,
                    isInStoppage = false,
                    regulationMinutes = reg,
                    halfMinutes = half,
                    progressFraction = ((reg + EXTRA_TIME_HALF_MINUTES).toFloat() / (reg + EXTRA_TIME_HALF_MINUTES * 2).toFloat()).coerceIn(0f, 1f),
                    secondProgress = 0f,
                    minuteTick = 0,
                    effectivePhase = phase,
                    isExtraTime = true
                )
            }
            MatchPhase.PENALTY_SHOOTOUT -> {
                return MatchClockSnapshot(
                    elapsedSeconds = elapsedSeconds,
                    displayClock = "PEN",
                    livePillText = "PEN",
                    shortMinuteLabel = "PEN",
                    periodLabel = "Penalty Shootout",
                    stoppageLabel = "",
                    minuteForEvent = reg + EXTRA_TIME_HALF_MINUTES * 2,
                    extraMinuteForEvent = 0,
                    isLive = true,
                    isRunning = false,
                    isPaused = false,
                    isInStoppage = false,
                    regulationMinutes = reg,
                    halfMinutes = half,
                    progressFraction = 1f,
                    secondProgress = 0f,
                    minuteTick = 0,
                    effectivePhase = phase,
                    isExtraTime = true
                )
            }
            MatchPhase.FULL_TIME -> {
                return MatchClockSnapshot(
                    elapsedSeconds = elapsedSeconds,
                    displayClock = "FT",
                    livePillText = "FT (Awaiting Confirm)",
                    shortMinuteLabel = "FT",
                    periodLabel = "Full-Time",
                    stoppageLabel = "",
                    minuteForEvent = reg,
                    extraMinuteForEvent = 0,
                    isLive = true,
                    isRunning = false,
                    isPaused = true,
                    isInStoppage = false,
                    regulationMinutes = reg,
                    halfMinutes = half,
                    progressFraction = 1f,
                    secondProgress = 0f,
                    minuteTick = 0,
                    effectivePhase = phase,
                    isExtraTime = false
                )
            }
            else -> Unit
        }

        val periodEndMin = periodEndMinute(phase, reg)
        val periodEndSec = periodEndMin * 60L
        val isInStoppage = elapsedSeconds > periodEndSec

        val displayClock: String
        val shortMinuteLabel: String
        val minuteForEvent: Int
        val extraMinuteForEvent: Int

        if (isInStoppage) {
            val overSec = elapsedSeconds - periodEndSec
            val overMin = overSec / 60L
            val overS = overSec % 60L
            displayClock = String.format(Locale.US, "%d+%02d:%02d", periodEndMin, overMin, overS)
            val roundedExtra = (overMin + 1L).toInt().coerceIn(1, 30)
            shortMinuteLabel = "$periodEndMin+$roundedExtra'"
            minuteForEvent = periodEndMin.coerceIn(0, 150)
            extraMinuteForEvent = roundedExtra
        } else {
            displayClock = formatMmSs(elapsedSeconds)
            val currentMin = ((elapsedSeconds / 60L) + if (elapsedSeconds > 0L && elapsedSeconds % 60L > 0L) 1L else 0L)
                .toInt()
                .coerceAtLeast(if (isLive) 1 else 0)
                .coerceAtMost(periodEndMin)
            shortMinuteLabel = "$currentMin'"
            minuteForEvent = currentMin.coerceIn(0, 150)
            extraMinuteForEvent = 0
        }

        val prefix = when {
            isPaused -> "PAUSED"
            isLive -> "LIVE"
            else -> ""
        }
        val livePillText = if (prefix.isNotEmpty()) "$prefix $displayClock" else displayClock
        val periodLabel = if (isPaused) "${phase.label} (Paused)" else phase.label

        return MatchClockSnapshot(
            elapsedSeconds = elapsedSeconds,
            displayClock = displayClock,
            livePillText = livePillText,
            shortMinuteLabel = shortMinuteLabel,
            periodLabel = periodLabel,
            stoppageLabel = stoppageLabel,
            minuteForEvent = minuteForEvent,
            extraMinuteForEvent = extraMinuteForEvent,
            isLive = isLive,
            isRunning = isRunning,
            isPaused = isPaused,
            isInStoppage = isInStoppage,
            regulationMinutes = reg,
            halfMinutes = half,
            progressFraction = if (isInStoppage) (periodEndSec.toFloat() / totalTrackSec.toFloat()).coerceIn(0f, 1f) else progress,
            secondProgress = secProgress,
            minuteTick = secInMin,
            effectivePhase = phase,
            isExtraTime = isExtraTime
        )
    }

    private fun nonPlayingSnapshot(
        elapsedSeconds: Long,
        displayClock: String,
        pill: String,
        shortLabel: String,
        periodLabel: String,
        reg: Int,
        half: Int,
        progress: Float,
        phase: MatchPhase
    ) = MatchClockSnapshot(
        elapsedSeconds = elapsedSeconds,
        displayClock = displayClock,
        livePillText = pill,
        shortMinuteLabel = shortLabel,
        periodLabel = periodLabel,
        stoppageLabel = "",
        minuteForEvent = (elapsedSeconds / 60L).toInt().coerceIn(0, 150),
        extraMinuteForEvent = 0,
        isLive = false,
        isRunning = false,
        isPaused = false,
        isInStoppage = false,
        regulationMinutes = reg,
        halfMinutes = half,
        progressFraction = progress,
        secondProgress = 0f,
        minuteTick = 0,
        effectivePhase = phase,
        isExtraTime = false
    )

    fun formatMmSs(totalSeconds: Long): String {
        val safe = max(0L, totalSeconds)
        val mins = safe / 60L
        val secs = safe % 60L
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    /** Formats a match event timestamp like 45+2' or 67'. */
    fun formatEventMinute(minute: Int, extraMinute: Int = 0): String =
        if (extraMinute > 0) "$minute+$extraMinute'" else "$minute'"

    /** Whether a live match clock requires a 1-second UI tick to re-render. */
    fun needsTick(match: TournamentMatchDoc): Boolean =
        MatchStatus.fromRaw(match.status) == MatchStatus.LIVE &&
            !match.pausedFlag &&
            isActivePlayingPhase(effectivePhase(match.status, match.matchPhase.ifBlank { match.currentPeriod }))

    fun needsTick(match: MatchDetailItem): Boolean =
        match.status == MatchStatus.LIVE &&
            !match.pausedFlag &&
            isActivePlayingPhase(effectivePhase(match.status.name, match.matchPhase))
}
