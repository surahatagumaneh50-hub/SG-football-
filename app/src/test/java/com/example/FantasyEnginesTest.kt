package com.example

import com.example.data.model.FantasyCompetitionDoc
import com.example.data.model.FantasyFormations
import com.example.data.model.FantasyGameweekDoc
import com.example.data.model.FantasyPlayerPriceDoc
import com.example.data.model.FantasyScoringRulesDoc
import com.example.data.model.FantasyTeamDoc
import com.example.data.model.GlobalPlayerDoc
import com.example.domain.FantasyMatchLineScore
import com.example.domain.FantasyRulesEngine
import com.example.domain.FantasyScoringEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FantasyEnginesTest {

    private val defaultRules = FantasyScoringRulesDoc()
    private val defaultComp = FantasyCompetitionDoc(
        id = "c1",
        name = "Test League",
        budget = 100.0,
        squadSize = 15L,
        maxGk = 2L,
        maxDef = 5L,
        maxMid = 5L,
        maxFwd = 3L,
        maxPlayersPerTeam = 3L,
        transferHitPoints = -4L
    )

    private fun samplePlayers(): Map<String, GlobalPlayerDoc> {
        val list = listOf(
            GlobalPlayerDoc(id = "gk1", fullName = "GK One", position = "GK", teamId = "t1"),
            GlobalPlayerDoc(id = "gk2", fullName = "GK Two", position = "GK", teamId = "t2"),
            GlobalPlayerDoc(id = "d1", fullName = "DEF 1", position = "DEF", teamId = "t1"),
            GlobalPlayerDoc(id = "d2", fullName = "DEF 2", position = "DEF", teamId = "t2"),
            GlobalPlayerDoc(id = "d3", fullName = "DEF 3", position = "DEF", teamId = "t3"),
            GlobalPlayerDoc(id = "d4", fullName = "DEF 4", position = "DEF", teamId = "t4"),
            GlobalPlayerDoc(id = "d5", fullName = "DEF 5", position = "DEF", teamId = "t5"),
            GlobalPlayerDoc(id = "m1", fullName = "MID 1", position = "MID", teamId = "t1"),
            GlobalPlayerDoc(id = "m2", fullName = "MID 2", position = "MID", teamId = "t2"),
            GlobalPlayerDoc(id = "m3", fullName = "MID 3", position = "MID", teamId = "t3"),
            GlobalPlayerDoc(id = "m4", fullName = "MID 4", position = "MID", teamId = "t4"),
            GlobalPlayerDoc(id = "f1", fullName = "FWD 1", position = "FWD", teamId = "t3"),
            GlobalPlayerDoc(id = "f2", fullName = "FWD 2", position = "FWD", teamId = "t4"),
            GlobalPlayerDoc(id = "f3", fullName = "FWD 3", position = "FWD", teamId = "t5"),
            GlobalPlayerDoc(id = "f4", fullName = "FWD 4", position = "FWD", teamId = "t6"),
            GlobalPlayerDoc(id = "t1_extra", fullName = "T1 Extra", position = "FWD", teamId = "t1")
        )
        return list.associateBy { it.id }
    }

    @Test
    fun allEightFormationsAreSupportedAndValid() {
        val expected = setOf("4-3-3", "4-4-2", "4-2-3-1", "3-4-3", "3-5-2", "4-1-4-1", "5-3-2", "5-4-1")
        assertEquals(expected, FantasyFormations.allCodes)
        FantasyFormations.all.forEach { spec ->
            assertEquals(11, spec.total)
            assertTrue(FantasyFormations.isValidStartingXiCounts(spec.gk, spec.def, spec.mid, spec.fwd))
        }
        assertFalse(FantasyFormations.isValidStartingXiCounts(2, 4, 3, 2))
        assertFalse(FantasyFormations.isValidStartingXiCounts(1, 2, 5, 3))
    }

    @Test
    fun scoringEngineCalculatesMinutesGoalsPositionsAndBonuses() {
        val gkScore = FantasyScoringEngine.calculatePlayerPoints(
            FantasyMatchLineScore(
                playerId = "gk1", playerName = "Keeper", rawPosition = "GK",
                played = true, minutesPlayed = 90L, goals = 1L, cleanSheet = true,
                saves = 6L, penaltySaves = 1L
            ),
            defaultRules
        )
        // App 60+ (+2) + GK Goal (+10) + CS (+4) + 6 saves (+2) + PenSave (+5) = 23
        assertEquals(23L, gkScore.pointsTotal)

        val defShortSub = FantasyScoringEngine.calculatePlayerPoints(
            FantasyMatchLineScore(
                playerId = "d1", playerName = "Def Sub", rawPosition = "CB",
                played = true, minutesPlayed = 35L, goals = 1L, yellowCards = 1L, cleanSheet = true
            ),
            defaultRules
        )
        // App <60 (+1) + DEF Goal (+6) + YC (-1), NO clean sheet (<60m) = 6
        assertEquals(6L, defShortSub.pointsTotal)

        val fwdPotm = FantasyScoringEngine.calculatePlayerPoints(
            FantasyMatchLineScore(
                playerId = "f1", playerName = "Striker", rawPosition = "ST",
                played = true, minutesPlayed = 85L, goals = 2L, assists = 1L, bonusPoints = 2L, potm = true
            ),
            defaultRules
        )
        // App 60+ (+2) + 2*4 (+8) + A (+3) + Bonus (+2) + POTM (+3) = 18
        assertEquals(18L, fwdPotm.pointsTotal)
    }

    @Test
    fun captainFallbackAndAutoSubPreserveLegalFormation() {
        val team = FantasyTeamDoc(
            id = "team1",
            userId = "u1",
            competitionId = "c1",
            teamName = "SG XI",
            formation = "4-3-3",
            playerIds = listOf("gk1", "d1", "d2", "d3", "d4", "m1", "m2", "m3", "f1", "f2", "f3", "gk2", "d5", "m4"),
            startingXiIds = listOf("gk1", "d1", "d2", "d3", "d4", "m1", "m2", "m3", "f1", "f2", "f3"),
            benchOrderIds = listOf("gk2", "d5", "m4"),
            playerPositions = mapOf(
                "gk1" to "GK", "gk2" to "GK",
                "d1" to "DEF", "d2" to "DEF", "d3" to "DEF", "d4" to "DEF", "d5" to "DEF",
                "m1" to "MID", "m2" to "MID", "m3" to "MID", "m4" to "MID",
                "f1" to "FWD", "f2" to "FWD", "f3" to "FWD"
            ),
            captainPlayerId = "f1", // DNP
            viceCaptainPlayerId = "m1" // Played!
        )
        val pp = mapOf(
            "gk1" to FantasyScoringEngine.calculatePlayerPoints(FantasyMatchLineScore("gk1", "GK1", "GK", played = false), defaultRules),
            "gk2" to FantasyScoringEngine.calculatePlayerPoints(FantasyMatchLineScore("gk2", "GK2", "GK", played = true, minutesPlayed = 90L), defaultRules),
            "d1" to FantasyScoringEngine.calculatePlayerPoints(FantasyMatchLineScore("d1", "D1", "DEF", played = true, minutesPlayed = 90L), defaultRules),
            "d2" to FantasyScoringEngine.calculatePlayerPoints(FantasyMatchLineScore("d2", "D2", "DEF", played = true, minutesPlayed = 90L), defaultRules),
            "d3" to FantasyScoringEngine.calculatePlayerPoints(FantasyMatchLineScore("d3", "D3", "DEF", played = true, minutesPlayed = 90L), defaultRules),
            "d4" to FantasyScoringEngine.calculatePlayerPoints(FantasyMatchLineScore("d4", "D4", "DEF", played = true, minutesPlayed = 90L), defaultRules),
            "m2" to FantasyScoringEngine.calculatePlayerPoints(FantasyMatchLineScore("m2", "M2", "MID", played = true, minutesPlayed = 90L), defaultRules),
            "m3" to FantasyScoringEngine.calculatePlayerPoints(FantasyMatchLineScore("m3", "M3", "MID", played = true, minutesPlayed = 90L), defaultRules),
            "f2" to FantasyScoringEngine.calculatePlayerPoints(FantasyMatchLineScore("f2", "F2", "FWD", played = true, minutesPlayed = 90L), defaultRules),
            "f3" to FantasyScoringEngine.calculatePlayerPoints(FantasyMatchLineScore("f3", "F3", "FWD", played = true, minutesPlayed = 90L), defaultRules),
            "f1" to FantasyScoringEngine.calculatePlayerPoints(FantasyMatchLineScore("f1", "F1", "FWD", played = false), defaultRules),
            "m1" to FantasyScoringEngine.calculatePlayerPoints(FantasyMatchLineScore("m1", "M1", "MID", played = true, minutesPlayed = 90L, goals = 1L), defaultRules),
            "m4" to FantasyScoringEngine.calculatePlayerPoints(FantasyMatchLineScore("m4", "M4", "MID", played = true, minutesPlayed = 90L, assists = 1L), defaultRules),
            "d5" to FantasyScoringEngine.calculatePlayerPoints(FantasyMatchLineScore("d5", "D5", "DEF", played = true, minutesPlayed = 90L), defaultRules)
        )
        val res = FantasyScoringEngine.calculateTeamGameweekPoints(team, pp, defaultRules, autoSubsEnabled = true)
        assertTrue(res.activeXiIds.contains("gk2"))
        assertFalse(res.activeXiIds.contains("gk1"))
        assertTrue(res.activeXiIds.contains("d5")) // First outfield bench player replaces DNP f1 (4-3-3 -> 5-3-2 legal!)
        assertFalse(res.activeXiIds.contains("m4")) // Second bench player stays on bench
        assertEquals("m1", res.effectiveCaptainId) // VC takes over
        assertEquals(14L, res.captainPointsAwarded) // (2 + 5) * 2
        assertEquals(2L + (8L * 2L) + 2L + 14L, res.points) // gk2(2) + 8 starters(16) + d5(2) + m1_VC(14) = 34
    }

    @Test
    fun idempotentRecalculationDoesNotDoubleCountSameGameweek() {
        val afterFirst = FantasyScoringEngine.computeUpdatedSeasonTotal(
            currentTotalPoints = 50L,
            currentWeeklyPoints = 20L,
            lastGameweekScored = 1L,
            targetGameweekNumber = 2L,
            newGameweekPoints = 35L
        )
        assertEquals(85L, afterFirst)

        // Correction on GW 2 changes GW 2 score from 35 -> 40
        val afterCorrection = FantasyScoringEngine.computeUpdatedSeasonTotal(
            currentTotalPoints = 85L,
            currentWeeklyPoints = 35L,
            lastGameweekScored = 2L,
            targetGameweekNumber = 2L,
            newGameweekPoints = 40L
        )
        assertEquals(90L, afterCorrection)
    }

    @Test
    fun squadValidatorEnforcesDuplicatesBudgetAndClubLimit() {
        val players = samplePlayers()
        val xi = listOf("gk1", "d1", "d2", "d3", "d4", "m1", "m2", "m3", "f1", "f2", "f3")
        val ok = FantasyRulesEngine.validateSquad("Test XI", "4-3-3", xi, xi, "f1", "m1", players, emptyMap(), defaultComp)
        assertTrue(ok.isValid)

        val dup = FantasyRulesEngine.validateSquad("Test XI", "4-3-3", xi + "f1", xi, "f1", "m1", players, emptyMap(), defaultComp)
        assertFalse(dup.isValid)
        assertTrue(dup.errors.any { it.contains("Duplicate") })

        val expensive = mapOf(
            "f1" to FantasyPlayerPriceDoc(id = "f1", playerId = "f1", price = 20.0),
            "f2" to FantasyPlayerPriceDoc(id = "f2", playerId = "f2", price = 20.0),
            "f3" to FantasyPlayerPriceDoc(id = "f3", playerId = "f3", price = 20.0)
        )
        val overBudget = FantasyRulesEngine.validateSquad("Test XI", "4-3-3", xi, xi, "f1", "m1", players, expensive, defaultComp)
        assertFalse(overBudget.isValid)
        assertTrue(overBudget.errors.any { it.contains("budget", ignoreCase = true) })

        val fourFromT1 = listOf("gk1", "d1", "m1", "t1_extra", "d2", "d3", "d4", "m2", "m3", "f1", "f2")
        val clubCap = FantasyRulesEngine.validateSquad("Test XI", "4-3-3", fourFromT1, fourFromT1, "f1", "m1", players, emptyMap(), defaultComp)
        assertFalse(clubCap.isValid)
        assertTrue(clubCap.errors.any { it.contains("Max 3") })
    }

    @Test
    fun transferValidatorBlocksLockedDeadlineAndTracksHits() {
        val players = samplePlayers()
        val team = FantasyTeamDoc(
            id = "team1", userId = "u1", competitionId = "c1", teamName = "SG XI",
            playerIds = listOf("gk1", "d1", "d2", "d3", "d4", "m1", "m2", "m3", "f1", "f2", "f3"),
            freeTransfersRemaining = 0L
        )
        val lockedGw = FantasyGameweekDoc(id = "gw1", gameweekNumber = 1L, status = "LOCKED")
        val blocked = FantasyRulesEngine.validateTransfer(team, "f1", "f4", players, emptyMap(), defaultComp, lockedGw)
        assertFalse(blocked.isValid)

        val openGw = FantasyGameweekDoc(id = "gw2", gameweekNumber = 2L, status = "OPEN")
        val hitTransfer = FantasyRulesEngine.validateTransfer(team, "f1", "f4", players, emptyMap(), defaultComp, openGw)
        assertTrue(hitTransfer.isValid)
        assertFalse(hitTransfer.isFreeTransfer)
        assertEquals(-4L, hitTransfer.pointPenalty)

        val wrongPos = FantasyRulesEngine.validateTransfer(team, "f1", "d5", players, emptyMap(), defaultComp, openGw)
        assertFalse(wrongPos.isValid)
    }

    @Test
    fun leaderboardTieBreakingAndRankDelta() {
        val teams = listOf(
            FantasyTeamDoc(id = "tA", teamName = "Alpha", totalPoints = 100L, weeklyPoints = 30L, lastRank = 3L),
            FantasyTeamDoc(id = "tB", teamName = "Beta", totalPoints = 100L, weeklyPoints = 30L, lastRank = 1L),
            FantasyTeamDoc(id = "tC", teamName = "Gamma", totalPoints = 80L, weeklyPoints = 15L, lastRank = 2L)
        )
        val rows = FantasyRulesEngine.buildLeaderboardRows(teams)
        assertEquals(1L, rows[0].rank)
        assertEquals(1L, rows[1].rank) // Tie gets same rank
        assertEquals(3L, rows[2].rank) // Next rank skips to 3
        assertEquals(2L, rows[0].rankDelta) // Moved up from #3 to #1
    }
}
