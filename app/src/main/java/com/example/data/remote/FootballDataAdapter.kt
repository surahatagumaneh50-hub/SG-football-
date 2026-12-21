package com.example.data.remote

import com.example.data.model.CompetitionInfo
import com.example.data.model.FeaturedBannerItem
import com.example.data.model.LiveBroadcastChannel
import com.example.data.model.MatchDetailItem
import com.example.data.model.NewsArticle
import com.example.data.model.PlayerLeaderboardEntry
import com.example.data.model.StandingRow
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Provider adapter contract so any licensed football data API (API-Football, Sportmonks, Football-Data.org)
 * can be plugged in via a server proxy without changing UI or ViewModels.
 */
interface FootballDataProvider {
    val providerName: String
    val isLiveConnected: Boolean
    val statusDescription: String

    fun getFeaturedBanners(): List<FeaturedBannerItem>
    fun getCompetitions(): List<CompetitionInfo>
    fun getMatches(): List<MatchDetailItem>
    fun getStandings(competitionId: String): List<StandingRow>
    fun getPlayerLeaderboard(): List<PlayerLeaderboardEntry>
    fun getNews(): List<NewsArticle>
    fun getLiveChannels(): List<LiveBroadcastChannel>
}

/**
 * Retrofit contract ready for a server-side football proxy endpoint.
 * API keys must remain on the backend proxy — never hardcoded inside the APK.
 */
interface FootballProxyApi {
    @GET("v1/matches")
    suspend fun fetchMatches(@Query("competition") competitionId: String?): List<Map<String, Any>>

    @GET("v1/standings")
    suspend fun fetchStandings(@Query("competition") competitionId: String): List<Map<String, Any>>
}

class OriginalOnlyFootballDataAdapter : FootballDataProvider {
    override val providerName: String = "SG Football Cloud"
    override val isLiveConnected: Boolean = false
    override val statusDescription: String =
        "Showing only original SG Football competitions, tournaments, matches, teams, players, news, and approved broadcasts stored in Cloud Firestore."

    override fun getFeaturedBanners(): List<FeaturedBannerItem> = emptyList()
    override fun getCompetitions(): List<CompetitionInfo> = emptyList()
    override fun getMatches(): List<MatchDetailItem> = emptyList()
    override fun getStandings(competitionId: String): List<StandingRow> = emptyList()
    override fun getPlayerLeaderboard(): List<PlayerLeaderboardEntry> = emptyList()
    override fun getNews(): List<NewsArticle> = emptyList()
    override fun getLiveChannels(): List<LiveBroadcastChannel> = emptyList()
}
