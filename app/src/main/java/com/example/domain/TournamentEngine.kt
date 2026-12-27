package com.example.domain

import com.example.data.model.MatchStatus
import com.example.data.model.StandingRow
import com.example.data.model.TournamentDoc
import com.example.data.model.TournamentFormat
import com.example.data.model.TournamentMatchDoc
import com.example.data.model.TournamentTeamDoc
import kotlin.math.ceil
import kotlin.math.log2
import kotlin.math.pow

/**
 * Pure Kotlin tournament engine handling fixture generation for all 7 SG Football formats,
 * automatic standings calculation with tie-breakers, qualification zones, and CSV export.
 */
object TournamentEngine {

    data class GeneratedFixture(
        val homeTeamId: String,
        val homeTeamName: String,
        val homeShort: String,
        val homeColorHex: String,
        val awayTeamId: String,
        val awayTeamName: String,
        val awayShort: String,
        val awayColorHex: String,
        val roundName: String,
        val roundOrder: Long,
        val matchday: Long,
        val groupName: String,
        val bracketSlot: Long,
        val kickoffDate: String,
        val kickoffTime: String,
        val venue: String,
        val homeGlobalTeamId: String = "",
        val awayGlobalTeamId: String = ""
    )

    fun generateFixtures(
        tournament: TournamentDoc,
        teams: List<TournamentTeamDoc>
    ): List<GeneratedFixture> {
        if (teams.size < 2) return emptyList()
        val format = TournamentFormat.fromRaw(tournament.format)
        val sortedTeams = teams.sortedWith(compareBy({ it.seed }, { it.name }))
        return when (format) {
            TournamentFormat.LEAGUE -> generateRoundRobin(
                teams = sortedTeams,
                doubleLeg = tournament.doubleRoundRobin,
                roundPrefix = "Matchday",
                groupName = "",
                baseDate = tournament.startDate.ifBlank { "2027-01-10" }
            )
            TournamentFormat.WORLD_CUP, TournamentFormat.CUSTOM -> generateGroupAndKnockout(
                teams = sortedTeams,
                groupCount = tournament.groupCount.toInt().coerceIn(1, sortedTeams.size / 2).coerceAtLeast(1),
                doubleLeg = tournament.doubleRoundRobin,
                baseDate = tournament.startDate.ifBlank { "2027-01-10" }
            )
            TournamentFormat.CHAMPIONS_LEAGUE -> generateChampionsLeaguePhase(
                teams = sortedTeams,
                baseDate = tournament.startDate.ifBlank { "2027-01-10" }
            )
            TournamentFormat.KNOCKOUT -> generateKnockoutBracket(
                teams = sortedTeams,
                baseDate = tournament.startDate.ifBlank { "2027-01-10" },
                includeLosers = false
            )
            TournamentFormat.DOUBLE_ELIMINATION -> generateKnockoutBracket(
                teams = sortedTeams,
                baseDate = tournament.startDate.ifBlank { "2027-01-10" },
                includeLosers = true
            )
            TournamentFormat.SWISS -> generateSwissRoundOne(
                teams = sortedTeams,
                baseDate = tournament.startDate.ifBlank { "2027-01-10" }
            )
        }
    }

    private fun generateRoundRobin(
        teams: List<TournamentTeamDoc>,
        doubleLeg: Boolean,
        roundPrefix: String,
        groupName: String,
        baseDate: String
    ): List<GeneratedFixture> {
        val list = teams.toMutableList<TournamentTeamDoc?>()
        if (list.size % 2 != 0) list.add(null) // BYE slot
        val n = list.size
        val rounds = n - 1
        val half = n / 2
        val fixtures = mutableListOf<GeneratedFixture>()

        val rotation = list.toMutableList()
        for (r in 0 until rounds) {
            val md = r + 1
            for (i in 0 until half) {
                val home = if (r % 2 == 0) rotation[i] else rotation[n - 1 - i]
                val away = if (r % 2 == 0) rotation[n - 1 - i] else rotation[i]
                if (home != null && away != null) {
                    fixtures.add(
                        GeneratedFixture(
                            homeTeamId = home.id.ifBlank { home.shortName },
                            homeTeamName = home.name,
                            homeShort = home.shortName,
                            homeColorHex = home.primaryColorHex,
                            awayTeamId = away.id.ifBlank { away.shortName },
                            awayTeamName = away.name,
                            awayShort = away.shortName,
                            awayColorHex = away.primaryColorHex,
                            roundName = if (groupName.isNotBlank()) "Group $groupName · MD $md" else "$roundPrefix $md",
                            roundOrder = md.toLong(),
                            matchday = md.toLong(),
                            groupName = groupName,
                            bracketSlot = 0L,
                            kickoffDate = "$baseDate (MD $md)",
                            kickoffTime = if (i % 2 == 0) "18:00" else "20:30",
                            venue = home.stadium.ifBlank { "Main Stadium" },
                            homeGlobalTeamId = home.globalTeamId,
                            awayGlobalTeamId = away.globalTeamId
                        )
                    )
                }
            }
            // Circle rotation keeping index 0 fixed
            val last = rotation.removeAt(n - 1)
            rotation.add(1, last)
        }

        if (doubleLeg) {
            val returnLeg = fixtures.map { f ->
                val md = f.matchday + rounds
                f.copy(
                    homeTeamId = f.awayTeamId,
                    homeTeamName = f.awayTeamName,
                    homeShort = f.awayShort,
                    homeColorHex = f.awayColorHex,
                    awayTeamId = f.homeTeamId,
                    awayTeamName = f.homeTeamName,
                    awayShort = f.homeShort,
                    awayColorHex = f.homeColorHex,
                    roundName = if (groupName.isNotBlank()) "Group $groupName · MD $md" else "$roundPrefix $md",
                    roundOrder = md,
                    matchday = md,
                    kickoffDate = "$baseDate (MD $md)",
                    homeGlobalTeamId = f.awayGlobalTeamId,
                    awayGlobalTeamId = f.homeGlobalTeamId
                )
            }
            fixtures.addAll(returnLeg)
        }
        return fixtures
    }

    private fun generateGroupAndKnockout(
        teams: List<TournamentTeamDoc>,
        groupCount: Int,
        doubleLeg: Boolean,
        baseDate: String
    ): List<GeneratedFixture> {
        val fixtures = mutableListOf<GeneratedFixture>()
        val letters = "ABCDEFGHIJKLMNOP"
        val groups = MutableList(groupCount) { mutableListOf<TournamentTeamDoc>() }
        teams.forEachIndexed { index, team ->
            groups[index % groupCount].add(team)
        }
        groups.forEachIndexed { gIdx, gTeams ->
            if (gTeams.size >= 2) {
                val gName = letters.getOrElse(gIdx) { 'Z' }.toString()
                fixtures.addAll(
                    generateRoundRobin(
                        teams = gTeams,
                        doubleLeg = doubleLeg,
                        roundPrefix = "Group $gName",
                        groupName = gName,
                        baseDate = baseDate
                    )
                )
            }
        }
        return fixtures
    }

    private fun generateChampionsLeaguePhase(
        teams: List<TournamentTeamDoc>,
        baseDate: String
    ): List<GeneratedFixture> {
        // League phase up to 4 matchdays per team (capped nicely for small/medium tournaments)
        val all = generateRoundRobin(teams, doubleLeg = false, roundPrefix = "League Phase MD", groupName = "League", baseDate = baseDate)
        val maxMd = if (teams.size >= 8) 4L else all.maxOfOrNull { it.matchday } ?: 1L
        return all.filter { it.matchday <= maxMd }
    }

    private fun generateSwissRoundOne(
        teams: List<TournamentTeamDoc>,
        baseDate: String
    ): List<GeneratedFixture> {
        val fixtures = mutableListOf<GeneratedFixture>()
        val half = teams.size / 2
        for (i in 0 until half) {
            val home = teams[i]
            val away = teams[i + half]
            fixtures.add(
                GeneratedFixture(
                    homeTeamId = home.id.ifBlank { home.shortName },
                    homeTeamName = home.name,
                    homeShort = home.shortName,
                    homeColorHex = home.primaryColorHex,
                    awayTeamId = away.id.ifBlank { away.shortName },
                    awayTeamName = away.name,
                    awayShort = away.shortName,
                    awayColorHex = away.primaryColorHex,
                    roundName = "Swiss Round 1",
                    roundOrder = 1L,
                    matchday = 1L,
                    groupName = "Swiss",
                    bracketSlot = (i + 1).toLong(),
                    kickoffDate = "$baseDate (R1)",
                    kickoffTime = if (i % 2 == 0) "17:30" else "20:00",
                    venue = home.stadium.ifBlank { "Central Arena" },
                    homeGlobalTeamId = home.globalTeamId,
                    awayGlobalTeamId = away.globalTeamId
                )
            )
        }
        return fixtures
    }

    private fun generateKnockoutBracket(
        teams: List<TournamentTeamDoc>,
        baseDate: String,
        includeLosers: Boolean
    ): List<GeneratedFixture> {
        val bracketSize = 2.0.pow(ceil(log2(teams.size.coerceAtLeast(2).toDouble()))).toInt()
        val roundLabel = when (bracketSize) {
            2 -> "Final"
            4 -> "Semi-finals"
            8 -> "Quarter-finals"
            16 -> "Round of 16"
            else -> "Round of 32"
        }
        val fixtures = mutableListOf<GeneratedFixture>()
        val half = bracketSize / 2
        for (i in 0 until half) {
            val home = teams.getOrNull(i) ?: continue
            val away = teams.getOrNull(bracketSize - 1 - i) ?: continue
            fixtures.add(
                GeneratedFixture(
                    homeTeamId = home.id.ifBlank { home.shortName },
                    homeTeamName = home.name,
                    homeShort = home.shortName,
                    homeColorHex = home.primaryColorHex,
                    awayTeamId = away.id.ifBlank { away.shortName },
                    awayTeamName = away.name,
                    awayShort = away.shortName,
                    awayColorHex = away.primaryColorHex,
                    roundName = if (includeLosers) "Winners · $roundLabel" else roundLabel,
                    roundOrder = 1L,
                    matchday = 1L,
                    groupName = if (includeLosers) "WB" else "KO",
                    bracketSlot = (i + 1).toLong(),
                    kickoffDate = "$baseDate ($roundLabel)",
                    kickoffTime = "20:00",
                    venue = home.stadium.ifBlank { "Championship Stadium" },
                    homeGlobalTeamId = home.globalTeamId,
                    awayGlobalTeamId = away.globalTeamId
                )
            )
        }
        return fixtures
    }

    fun calculateStandings(
        teams: List<TournamentTeamDoc>,
        matches: List<TournamentMatchDoc>,
        winPoints: Int = 3,
        drawPoints: Int = 1,
        lossPoints: Int = 0
    ): List<StandingRow> {
        data class MutableStats(
            val team: TournamentTeamDoc,
            var played: Int = 0,
            var wins: Int = 0,
            var draws: Int = 0,
            var losses: Int = 0,
            var gf: Int = 0,
            var ga: Int = 0,
            val form: MutableList<String> = mutableListOf()
        )

        val map = teams.associate { it.id to MutableStats(it) }
        val finishedMatches = matches
            .filter { MatchStatus.fromRaw(it.status) == MatchStatus.FINISHED }
            .sortedBy { it.matchday }

        for (m in finishedMatches) {
            val home = map[m.homeTeamId] ?: continue
            val away = map[m.awayTeamId] ?: continue
            val hs = m.homeScore.toInt()
            val ascore = m.awayScore.toInt()

            home.played += 1
            away.played += 1
            home.gf += hs
            home.ga += ascore
            away.gf += ascore
            away.ga += hs

            when {
                hs > ascore -> {
                    home.wins += 1
                    away.losses += 1
                    home.form.add("W")
                    away.form.add("L")
                }
                hs < ascore -> {
                    away.wins += 1
                    home.losses += 1
                    away.form.add("W")
                    home.form.add("L")
                }
                else -> {
                    home.draws += 1
                    away.draws += 1
                    home.form.add("D")
                    away.form.add("D")
                }
            }
        }

        val sorted = map.values.sortedWith(
            compareByDescending<MutableStats> { it.wins * winPoints + it.draws * drawPoints + it.losses * lossPoints }
                .thenByDescending { it.gf - it.ga }
                .thenByDescending { it.gf }
                .thenBy { it.team.name }
        )

        val total = sorted.size
        return sorted.mapIndexed { index, s ->
            val pos = index + 1
            val zone = when {
                pos <= 2 && total >= 4 -> "CHAMPIONS"
                pos == 3 && total >= 6 -> "EUROPA"
                pos == 4 && total >= 8 -> "CONFERENCE"
                pos > total - 2 && total >= 8 -> "RELEGATION"
                else -> ""
            }
            StandingRow(
                position = pos,
                teamId = s.team.id,
                teamName = s.team.name,
                shortName = s.team.shortName,
                colorHex = s.team.primaryColorHex,
                groupName = s.team.groupName,
                played = s.played,
                wins = s.wins,
                draws = s.draws,
                losses = s.losses,
                goalsFor = s.gf,
                goalsAgainst = s.ga,
                goalDifference = s.gf - s.ga,
                points = s.wins * winPoints + s.draws * drawPoints + s.losses * lossPoints,
                form = s.form.takeLast(5),
                zone = zone
            )
        }
    }

    fun exportStandingsCsv(tournamentName: String, rows: List<StandingRow>): String {
        val sb = StringBuilder()
        sb.appendLine("# $tournamentName - Standings (SG Football)")
        sb.appendLine("Pos,Team,P,W,D,L,GF,GA,GD,Pts")
        rows.forEach { r ->
            sb.appendLine("${r.position},\"${r.teamName}\",${r.played},${r.wins},${r.draws},${r.losses},${r.goalsFor},${r.goalsAgainst},${r.goalDifference},${r.points}")
        }
        return sb.toString()
    }

    data class FixtureConflict(
        val severity: String, // ERROR, WARNING
        val title: String,
        val detail: String
    )

    /** Validates whether the selected format can mathematically produce a valid schedule. */
    fun validateScheduleRequest(format: TournamentFormat, teamCount: Int, groupCount: Int): String? {
        if (teamCount < 2) return "At least 2 registered teams are required to generate fixtures."
        return when (format) {
            TournamentFormat.WORLD_CUP, TournamentFormat.CUSTOM -> {
                val safeGroups = groupCount.coerceAtLeast(1)
                if (teamCount < safeGroups * 2) "Need at least ${safeGroups * 2} teams for $safeGroups groups (minimum 2 per group)." else null
            }
            TournamentFormat.SWISS -> {
                if (teamCount < 4) "Swiss System requires at least 4 teams for meaningful performance-based pairings." else null
            }
            else -> null
        }
    }

    /** Detects duplicate pairings, overlapping dates/times, missing stadiums, and odd-team bye notices. */
    fun detectFixtureConflicts(
        matches: List<TournamentMatchDoc>,
        teams: List<TournamentTeamDoc>,
        doubleRoundRobin: Boolean = false
    ): List<FixtureConflict> {
        val out = mutableListOf<FixtureConflict>()
        if (teams.size % 2 != 0 && teams.size >= 3) {
            out.add(FixtureConflict("WARNING", "Odd number of teams (${teams.size})", "Round-robin schedule automatically includes a BYE slot per matchday."))
        }

        // Duplicate fixtures check
        val pairCounts = mutableMapOf<String, Int>()
        matches.forEach { m ->
            val key = if (doubleRoundRobin) "${m.homeTeamId}__${m.awayTeamId}"
            else listOf(m.homeTeamId, m.awayTeamId).sorted().joinToString("__")
            pairCounts[key] = (pairCounts[key] ?: 0) + 1
        }
        val dupCount = pairCounts.count { it.value > 1 }
        if (dupCount > 0) {
            out.add(FixtureConflict("ERROR", "$dupCount duplicate fixture(s) detected", "Review match schedule before confirming fixtures."))
        }

        // Overlapping same-team kickoff slots
        val bySlot = matches.filter { it.kickoffDate.isNotBlank() && it.kickoffTime.isNotBlank() }
            .groupBy { "${it.kickoffDate}|${it.kickoffTime}" }
        bySlot.forEach { (slot, slotMatches) ->
            if (slotMatches.size > 1) {
                val seen = mutableSetOf<String>()
                var overlapTeam: String? = null
                slotMatches.forEach { m ->
                    if (!seen.add(m.homeTeamId)) overlapTeam = m.homeTeamName
                    if (!seen.add(m.awayTeamId)) overlapTeam = m.awayTeamName
                }
                if (overlapTeam != null) {
                    out.add(FixtureConflict("ERROR", "Overlapping match for $overlapTeam", "Multiple matches scheduled at ${slot.replace('|', ' ')}."))
                }
            }
        }

        // Missing stadiums
        val missingStadium = matches.count { it.venue.isBlank() }
        if (missingStadium > 0) {
            out.add(FixtureConflict("WARNING", "$missingStadium match(es) missing stadium", "Assign venues in Fixture Calendar."))
        }
        return out
    }

    /** Generates the next Swiss round by pairing teams with similar standings while avoiding repeat matchups. */
    fun generateSwissNextRound(
        teams: List<TournamentTeamDoc>,
        existingMatches: List<TournamentMatchDoc>,
        roundNumber: Int,
        baseDate: String
    ): List<GeneratedFixture> {
        if (teams.size < 2) return emptyList()
        val standings = calculateStandings(teams, existingMatches)
        val ordered = standings.mapNotNull { row -> teams.firstOrNull { it.id == row.teamId } }.toMutableList()
        teams.forEach { t -> if (ordered.none { it.id == t.id }) ordered.add(t) }

        val playedPairs = existingMatches.map { setOf(it.homeTeamId, it.awayTeamId) }.toSet()
        val used = mutableSetOf<String>()
        val result = mutableListOf<GeneratedFixture>()
        var slot = 1L

        for (i in ordered.indices) {
            val a = ordered[i]
            if (a.id in used) continue
            // Prefer highest-ranked unused opponent not yet played
            val candidate = ordered.drop(i + 1).firstOrNull { b -> b.id !in used && setOf(a.id, b.id) !in playedPairs }
                ?: ordered.drop(i + 1).firstOrNull { b -> b.id !in used }
                ?: continue
            used.add(a.id)
            used.add(candidate.id)
            result.add(
                GeneratedFixture(
                    homeTeamId = a.id,
                    homeTeamName = a.name,
                    homeShort = a.shortName,
                    homeColorHex = a.primaryColorHex,
                    awayTeamId = candidate.id,
                    awayTeamName = candidate.name,
                    awayShort = candidate.shortName,
                    awayColorHex = candidate.primaryColorHex,
                    roundName = "Swiss Round $roundNumber",
                    roundOrder = roundNumber.toLong(),
                    matchday = roundNumber.toLong(),
                    groupName = "Swiss",
                    bracketSlot = slot++,
                    kickoffDate = "$baseDate (R$roundNumber)",
                    kickoffTime = if (slot % 2L == 0L) "18:00" else "20:30",
                    venue = a.stadium.ifBlank { "Central Arena" },
                    homeGlobalTeamId = a.globalTeamId,
                    awayGlobalTeamId = candidate.globalTeamId
                )
            )
        }
        return result
    }
}
