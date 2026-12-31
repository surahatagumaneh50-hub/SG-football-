package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class XpLevelDef(
    val level: Long = 1L,
    val title: String = "Beginner",
    val minXp: Long = 0L,
    val badgeColorHex: String = "#A7B0BE"
)

@Keep
@IgnoreExtraProperties
data class XpConfigDoc(
    @DocumentId val id: String = "global",
    val onboardingCompleteXp: Long = 50L,
    val profileCompleteXp: Long = 30L,
    val predictionSubmitXp: Long = 10L,
    val predictionOutcomeXp: Long = 25L,
    val predictionExactXp: Long = 50L,
    val pollVoteXp: Long = 10L,
    val quizCompleteXp: Long = 40L,
    val fantasyTeamSaveXp: Long = 25L,
    val fantasyGameweekXp: Long = 35L,
    val newsPublishedXp: Long = 40L,
    val levels: List<XpLevelDef> = DefaultXpSystem.defaultLevels,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserXpDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val countryCode: String = "",
    val photoUrl: String = "",
    val totalXp: Long = 0L,
    val weeklyXp: Long = 0L,
    val monthlyXp: Long = 0L,
    val quizXp: Long = 0L,
    val fantasyXp: Long = 0L,
    val level: Long = 1L,
    val levelTitle: String = "Beginner",
    val pollsVotedCount: Long = 0L,
    val quizzesCompletedCount: Long = 0L,
    val predictionsCount: Long = 0L,
    val exactPredictionsCount: Long = 0L,
    val approvedPostsCount: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class XpTransactionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventType: String = "",
    val entityId: String = "",
    val xpAmount: Long = 0L,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AchievementDefinitionDoc(
    @DocumentId val id: String = "",
    val badgeId: String = "",
    val name: String = "",
    val iconKey: String = "star",
    val description: String = "",
    val unlockCondition: String = "",
    val xpReward: Long = 25L,
    val colorHex: String = "#00A8FF",
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserAchievementDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val badgeId: String = "",
    val badgeName: String = "",
    val iconKey: String = "star",
    val colorHex: String = "#00A8FF",
    val xpReward: Long = 0L,
    @ServerTimestamp val earnedAt: Timestamp? = null
)

data class QuizQuestion(
    val id: String,
    val quizId: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val category: String
)

data class DailyQuizPack(
    val id: String,
    val title: String,
    val description: String,
    val xpReward: Long,
    val questions: List<QuizQuestion>
)

object DefaultXpSystem {
    val defaultLevels: List<XpLevelDef> = listOf(
        XpLevelDef(1L, "Beginner", 0L, "#A7B0BE"),
        XpLevelDef(2L, "Football Fan", 100L, "#38BDF8"),
        XpLevelDef(3L, "Rising Supporter", 300L, "#00A8FF"),
        XpLevelDef(4L, "Pro Supporter", 650L, "#00D26A"),
        XpLevelDef(5L, "Football Expert", 1200L, "#9B87F5"),
        XpLevelDef(6L, "Elite Fan", 2000L, "#FF6B4A"),
        XpLevelDef(7L, "Legend", 3500L, "#FFC928")
    )

    val defaultBadges: List<AchievementDefinitionDoc> = listOf(
        AchievementDefinitionDoc(
            id = "first_prediction", badgeId = "first_prediction",
            name = "First Prediction", iconKey = "prediction",
            description = "Submitted your first match prediction.",
            unlockCondition = "Submit 1 prediction", xpReward = 25L, colorHex = "#00A8FF"
        ),
        AchievementDefinitionDoc(
            id = "perfect_prediction", badgeId = "perfect_prediction",
            name = "Perfect Prediction", iconKey = "target",
            description = "Predicted an exact full-time match score.",
            unlockCondition = "1 exact score hit", xpReward = 75L, colorHex = "#00D26A"
        ),
        AchievementDefinitionDoc(
            id = "poll_participant", badgeId = "poll_participant",
            name = "Poll Participant", iconKey = "poll",
            description = "Cast your voice in SG Football daily polls.",
            unlockCondition = "Vote in 1 poll", xpReward = 20L, colorHex = "#38BDF8"
        ),
        AchievementDefinitionDoc(
            id = "quiz_master", badgeId = "quiz_master",
            name = "Quiz Master", iconKey = "quiz",
            description = "Completed a football knowledge quiz with high accuracy.",
            unlockCondition = "Complete 1 quiz (2/3+)", xpReward = 50L, colorHex = "#9B87F5"
        ),
        AchievementDefinitionDoc(
            id = "fantasy_manager", badgeId = "fantasy_manager",
            name = "Fantasy Manager", iconKey = "fantasy",
            description = "Built and saved your SG Fantasy Football squad.",
            unlockCondition = "Save a fantasy team", xpReward = 40L, colorHex = "#00D26A"
        ),
        AchievementDefinitionDoc(
            id = "football_historian", badgeId = "football_historian",
            name = "Football Historian", iconKey = "history",
            description = "Reached 500+ XP across football trivia & community.",
            unlockCondition = "Reach 500 total XP", xpReward = 60L, colorHex = "#FFC928"
        ),
        AchievementDefinitionDoc(
            id = "tournament_champion", badgeId = "tournament_champion",
            name = "Tournament Champion", iconKey = "trophy",
            description = "Led or reached top standing in a fantasy or prediction round.",
            unlockCondition = "Reach Level 5", xpReward = 100L, colorHex = "#FFC928"
        ),
        AchievementDefinitionDoc(
            id = "community_contributor", badgeId = "community_contributor",
            name = "Community Contributor", iconKey = "news",
            description = "Contributed approved football news or insights.",
            unlockCondition = "Publish 1 approved article", xpReward = 60L, colorHex = "#F472B6"
        ),
        AchievementDefinitionDoc(
            id = "weekly_champion", badgeId = "weekly_champion",
            name = "Weekly Champion", iconKey = "flame",
            description = "Topped weekly fan activity with 150+ weekly XP.",
            unlockCondition = "Earn 150+ XP in a week", xpReward = 80L, colorHex = "#FF6B4A"
        ),
        AchievementDefinitionDoc(
            id = FantasyAchievementIds.FIRST_FANTASY_TEAM, badgeId = FantasyAchievementIds.FIRST_FANTASY_TEAM,
            name = "First Fantasy Team", iconKey = "fantasy",
            description = "Submitted your first valid SG Fantasy Football squad.",
            unlockCondition = "Create a Fantasy squad", xpReward = 25L, colorHex = "#00D26A"
        ),
        AchievementDefinitionDoc(
            id = FantasyAchievementIds.FIRST_GW_COMPLETED, badgeId = FantasyAchievementIds.FIRST_GW_COMPLETED,
            name = "First Gameweek", iconKey = "calendar",
            description = "Completed your first scored Fantasy Gameweek.",
            unlockCondition = "Finish 1 scored GW", xpReward = 30L, colorHex = "#38BDF8"
        ),
        AchievementDefinitionDoc(
            id = FantasyAchievementIds.CAPTAIN_SUCCESS, badgeId = FantasyAchievementIds.CAPTAIN_SUCCESS,
            name = "Captain Genius", iconKey = "star",
            description = "Your Fantasy Captain scored 10+ base points in a Gameweek.",
            unlockCondition = "Captain earns 20+ doubled pts", xpReward = 40L, colorHex = "#FFC928"
        ),
        AchievementDefinitionDoc(
            id = FantasyAchievementIds.TOP_10_GW, badgeId = FantasyAchievementIds.TOP_10_GW,
            name = "Top 10 Gameweek", iconKey = "trophy",
            description = "Finished inside the Top 10 of a Fantasy Gameweek.",
            unlockCondition = "Rank #1–#10 in a GW", xpReward = 60L, colorHex = "#00A8FF"
        ),
        AchievementDefinitionDoc(
            id = FantasyAchievementIds.FIVE_CONSECUTIVE_GWS, badgeId = FantasyAchievementIds.FIVE_CONSECUTIVE_GWS,
            name = "5-Week Streak", iconKey = "flame",
            description = "Participated in 5 scored Fantasy Gameweeks.",
            unlockCondition = "Complete 5 GWs", xpReward = 50L, colorHex = "#FF6B4A"
        ),
        AchievementDefinitionDoc(
            id = FantasyAchievementIds.TOP_100_OVERALL, badgeId = FantasyAchievementIds.TOP_100_OVERALL,
            name = "Top 100 Overall", iconKey = "leaderboard",
            description = "Ranked inside the Top 100 globally in Fantasy Football.",
            unlockCondition = "Rank #1–#100 overall", xpReward = 75L, colorHex = "#9B87F5"
        ),
        AchievementDefinitionDoc(
            id = FantasyAchievementIds.FANTASY_CHAMPION, badgeId = FantasyAchievementIds.FANTASY_CHAMPION,
            name = "Fantasy Champion", iconKey = "trophy",
            description = "Finished #1 in an official SG Fantasy competition.",
            unlockCondition = "Win a competition", xpReward = 150L, colorHex = "#FFC928"
        ),
        AchievementDefinitionDoc(
            id = FantasyAchievementIds.PRIVATE_LEAGUE_WINNER, badgeId = FantasyAchievementIds.PRIVATE_LEAGUE_WINNER,
            name = "League Winner", iconKey = "trophy",
            description = "Topped a private Fantasy league with friends.",
            unlockCondition = "Rank #1 in a private league", xpReward = 80L, colorHex = "#00D26A"
        )
    )

    fun resolveLevel(totalXp: Long, levels: List<XpLevelDef> = defaultLevels): XpLevelDef {
        val sorted = levels.ifEmpty { defaultLevels }.sortedBy { it.minXp }
        return sorted.lastOrNull { totalXp >= it.minXp } ?: sorted.first()
    }

    fun nextLevel(currentLevel: Long, levels: List<XpLevelDef> = defaultLevels): XpLevelDef? {
        val sorted = levels.ifEmpty { defaultLevels }.sortedBy { it.level }
        return sorted.firstOrNull { it.level > currentLevel }
    }

    val quizPacks: List<DailyQuizPack> = listOf(
        DailyQuizPack(
            id = "quiz_laws_of_game",
            title = "Laws of the Game",
            description = "Test your referee & match rules knowledge.",
            xpReward = 40L,
            questions = listOf(
                QuizQuestion("q1", "quiz_laws_of_game", "How many substitutions are allowed in most standard international matches?", listOf("3", "5", "6", "7"), 1, "Rules"),
                QuizQuestion("q2", "quiz_laws_of_game", "What is the minimum number of players a team must have to continue a match?", listOf("6", "7", "8", "9"), 1, "Rules"),
                QuizQuestion("q3", "quiz_laws_of_game", "How far is the penalty spot from the goal line?", listOf("10 yards", "11 yards", "12 yards", "14 yards"), 2, "Rules")
            )
        ),
        DailyQuizPack(
            id = "quiz_world_football",
            title = "World Football Icons",
            description = "Classic World Cup and global football trivia.",
            xpReward = 40L,
            questions = listOf(
                QuizQuestion("w1", "quiz_world_football", "Which country won the first FIFA World Cup in 1930?", listOf("Brazil", "Uruguay", "Argentina", "Italy"), 1, "History"),
                QuizQuestion("w2", "quiz_world_football", "Which club has won the most UEFA Champions League titles?", listOf("AC Milan", "Liverpool", "Real Madrid", "Bayern Munich"), 2, "Clubs"),
                QuizQuestion("w3", "quiz_world_football", "How long is a standard extra-time period (both halves combined)?", listOf("20 mins", "25 mins", "30 mins", "40 mins"), 2, "Rules")
            )
        )
    )
}
