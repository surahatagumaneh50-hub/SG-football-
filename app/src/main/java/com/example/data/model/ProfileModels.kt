package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.Locale

enum class DetailedPosition(
    val code: String,
    val fullName: String,
    val group: String,
    val macro: String
) {
    // Goalkeepers
    GK("GK", "Goalkeeper", "Goalkeepers", "GK"),

    // Defenders
    RB("RB", "Right Back", "Defenders", "DEF"),
    LB("LB", "Left Back", "Defenders", "DEF"),
    CB("CB", "Center Back", "Defenders", "DEF"),
    RWB("RWB", "Right Wing Back", "Defenders", "DEF"),
    LWB("LWB", "Left Wing Back", "Defenders", "DEF"),

    // Midfielders
    CDM("CDM", "Defensive Midfielder", "Midfielders", "MID"),
    CM("CM", "Central Midfielder", "Midfielders", "MID"),
    CAM("CAM", "Attacking Midfielder", "Midfielders", "MID"),
    RM("RM", "Right Midfielder", "Midfielders", "MID"),
    LM("LM", "Left Midfielder", "Midfielders", "MID"),

    // Forwards
    RW("RW", "Right Winger", "Forwards", "FWD"),
    LW("LW", "Left Winger", "Forwards", "FWD"),
    ST("ST", "Striker", "Forwards", "FWD"),
    CF("CF", "Center Forward", "Forwards", "FWD"),
    SS("SS", "Second Striker", "Forwards", "FWD");

    companion object {
        val ALL_CODES: List<String> = entries.map { it.code }
        val GROUPS: List<Pair<String, List<DetailedPosition>>> =
            listOf("Goalkeepers", "Defenders", "Midfielders", "Forwards")
                .map { grp -> grp to entries.filter { it.group == grp } }

        fun fromRaw(raw: String?): DetailedPosition {
            val key = raw?.trim()?.uppercase().orEmpty()
            entries.firstOrNull { it.code == key }?.let { return it }
            return when (key) {
                "DEF" -> CB
                "MID" -> CM
                "FWD" -> ST
                else -> CM
            }
        }

        fun toMacroPosition(raw: String?): String = when (raw?.trim()?.uppercase()) {
            "GK" -> "GK"
            "DEF", "RB", "LB", "CB", "RWB", "LWB" -> "DEF"
            "FWD", "RW", "LW", "ST", "CF", "SS" -> "FWD"
            else -> "MID"
        }

        fun isGoalkeeper(raw: String?): Boolean =
            raw?.trim()?.equals("GK", ignoreCase = true) == true
    }
}

enum class TeamCategory(val label: String) {
    SENIOR("Senior"),
    YOUTH("Youth"),
    WOMENS("Women's"),
    ACADEMY("Academy"),
    FUTSAL("Futsal"),
    VETERANS("Veterans"),
    AMATEUR("Amateur");

    companion object {
        fun fromRaw(raw: String?): TeamCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: SENIOR
    }
}

enum class TeamStatus(val label: String) {
    ACTIVE("Active"),
    INACTIVE("Inactive"),
    SUSPENDED("Suspended");

    companion object {
        fun fromRaw(raw: String?): TeamStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class PlayerStatus(val label: String) {
    ACTIVE("Active"),
    INJURED("Injured"),
    SUSPENDED("Suspended"),
    LOANED("On Loan"),
    FREE_AGENT("Free Agent"),
    RETIRED("Retired");

    companion object {
        fun fromRaw(raw: String?): PlayerStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class PreferredFoot(val label: String) {
    RIGHT("Right"),
    LEFT("Left"),
    BOTH("Both");

    companion object {
        fun fromRaw(raw: String?): PreferredFoot =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RIGHT
    }
}

/**
 * Append-only record of a player moving between teams (`/playerTransfers/{transferId}`).
 */
@Keep
@IgnoreExtraProperties
data class PlayerTransferDoc(
    @DocumentId val id: String = "",
    val playerId: String = "",
    val playerName: String = "",
    val fromTeamId: String = "",
    val fromTeamName: String = "",
    val toTeamId: String = "",
    val toTeamName: String = "",
    val season: String = "2026/27",
    val transferDate: String = "",
    val transferType: String = "PERMANENT",
    val feeLabel: String = "Free Transfer",
    val notes: String = "",
    val authorizedBy: String = "",
    val authorizedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * Scoped player statistics stored in `/playerStatistics/{statId}` for filtering by
 * Tournament, Season, Team, or Career without overwriting historical records.
 */
@Keep
@IgnoreExtraProperties
data class PlayerStatisticsDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val playerId: String = "",
    val scopeType: String = "SEASON",
    val tournamentId: String = "",
    val tournamentName: String = "",
    val season: String = "2026/27",
    val teamId: String = "",
    val teamName: String = "",
    val appearances: Long = 0L,
    val starts: Long = 0L,
    val minutesPlayed: Long = 0L,
    val goals: Long = 0L,
    val assists: Long = 0L,
    val yellowCards: Long = 0L,
    val redCards: Long = 0L,
    val penaltyGoals: Long = 0L,
    val freeKickGoals: Long = 0L,
    val cleanSheets: Long = 0L,
    val saves: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Scoped team statistics stored in `/teamStatistics/{statId}`.
 */
@Keep
@IgnoreExtraProperties
data class TeamStatisticsDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val teamId: String = "",
    val scopeType: String = "SEASON",
    val tournamentId: String = "",
    val tournamentName: String = "",
    val season: String = "2026/27",
    val played: Long = 0L,
    val wins: Long = 0L,
    val draws: Long = 0L,
    val losses: Long = 0L,
    val goalsFor: Long = 0L,
    val goalsAgainst: Long = 0L,
    val cleanSheets: Long = 0L,
    val trophies: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Media gallery entry for `/teamMedia/{mediaId}` and `/playerMedia/{mediaId}`.
 */
@Keep
@IgnoreExtraProperties
data class ProfileMediaDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val entityId: String = "",
    val managerUids: List<String> = emptyList(),
    val title: String = "",
    val description: String = "",
    val mediaType: String = "PHOTO",
    val category: String = "Match Photo",
    val mediaUrl: String = "",
    val uploaderName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/** Helper utilities shared by Team Details & Player Details pages. */
object ProfileHelpers {
    private val COUNTRY_TO_ISO = mapOf(
        "spain" to "ES", "england" to "GB", "uk" to "GB", "united kingdom" to "GB",
        "france" to "FR", "germany" to "DE", "italy" to "IT", "portugal" to "PT",
        "brazil" to "BR", "argentina" to "AR", "netherlands" to "NL", "belgium" to "BE",
        "usa" to "US", "united states" to "US", "mexico" to "MX", "canada" to "CA",
        "senegal" to "SN", "morocco" to "MA", "egypt" to "EG", "nigeria" to "NG",
        "ghana" to "GH", "cameroon" to "CM", "algeria" to "DZ", "tunisia" to "TN",
        "gambia" to "GM", "the gambia" to "GM", "ivory coast" to "CI", "cote d'ivoire" to "CI",
        "south africa" to "ZA", "kenya" to "KE", "japan" to "JP", "south korea" to "KR",
        "korea" to "KR", "australia" to "AU", "croatia" to "HR", "serbia" to "RS",
        "poland" to "PL", "sweden" to "SE", "norway" to "NO", "denmark" to "DK",
        "switzerland" to "CH", "austria" to "AT", "scotland" to "GB", "wales" to "GB",
        "ireland" to "IE", "turkey" to "TR", "colombia" to "CO", "uruguay" to "UY",
        "chile" to "CL", "peru" to "PE", "ecuador" to "EC", "saudi arabia" to "SA",
        "qatar" to "QA", "uae" to "AE", "india" to "IN", "china" to "CN", "russia" to "RU",
        "ukraine" to "UA", "czech republic" to "CZ", "greece" to "GR", "romania" to "RO",
        "mali" to "ML", "guinea" to "GN", "cape verde" to "CV", "angola" to "AO"
    )

    fun countryFlagEmoji(country: String): String {
        val clean = country.trim().lowercase(Locale.US)
        if (clean.isBlank() || clean == "international" || clean == "global") return "🌍"
        val iso = when {
            clean.length == 2 && clean.all { it in 'a'..'z' } -> clean.uppercase(Locale.US)
            else -> COUNTRY_TO_ISO[clean]
                ?: COUNTRY_TO_ISO.entries.firstOrNull { clean.contains(it.key) }?.value
        } ?: return "🏳️"
        val first = Character.codePointAt(iso, 0) - 0x41 + 0x1F1E6
        val second = Character.codePointAt(iso, 1) - 0x41 + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }

    /** Parses YYYY-MM-DD or YYYY dates and returns calculated age, or fallbackAge when unavailable. */
    fun calculateAgeFromDob(dateOfBirth: String, fallbackAge: Int = 0): Int {
        val trimmed = dateOfBirth.trim()
        if (trimmed.isBlank()) return fallbackAge
        val parts = trimmed.split("-", "/", ".")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: return fallbackAge
        if (year !in 1940..2022) return fallbackAge
        val month = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 12) ?: 1
        val day = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(1, 31) ?: 1
        val now = Calendar.getInstance()
        var age = now.get(Calendar.YEAR) - year
        val curMonth = now.get(Calendar.MONTH) + 1
        val curDay = now.get(Calendar.DAY_OF_MONTH)
        if (curMonth < month || (curMonth == month && curDay < day)) {
            age--
        }
        return age.coerceIn(5, 80)
    }

    fun isValidHttpsUrl(url: String): Boolean =
        url.trim().startsWith("https://", ignoreCase = true)
}
