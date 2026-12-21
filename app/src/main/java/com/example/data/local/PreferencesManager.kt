package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sgPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "sg_football_prefs")

data class LocalAppPreferences(
    val languageCode: String = "en",
    val darkTheme: Boolean = true,
    val notifyGoals: Boolean = true,
    val notifyKickoff: Boolean = true,
    val notifyCards: Boolean = true,
    val notifyNews: Boolean = false,
    val reminderMatchIds: Set<String> = emptySet(),
    val favoriteTeamIds: Set<String> = setOf("rm", "mci"),
    val favoriteLeagueIds: Set<String> = setOf("ucl", "pl", "laliga")
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val NOTIFY_GOALS = booleanPreferencesKey("notify_goals")
        val NOTIFY_KICKOFF = booleanPreferencesKey("notify_kickoff")
        val NOTIFY_CARDS = booleanPreferencesKey("notify_cards")
        val NOTIFY_NEWS = booleanPreferencesKey("notify_news")
        val REMINDER_MATCHES = stringSetPreferencesKey("reminder_match_ids")
        val FAVORITE_TEAMS = stringSetPreferencesKey("favorite_team_ids")
        val FAVORITE_LEAGUES = stringSetPreferencesKey("favorite_league_ids")
    }

    val preferencesFlow: Flow<LocalAppPreferences> = context.sgPrefsDataStore.data.map { prefs ->
        LocalAppPreferences(
            languageCode = prefs[Keys.LANGUAGE] ?: "en",
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            notifyGoals = prefs[Keys.NOTIFY_GOALS] ?: true,
            notifyKickoff = prefs[Keys.NOTIFY_KICKOFF] ?: true,
            notifyCards = prefs[Keys.NOTIFY_CARDS] ?: true,
            notifyNews = prefs[Keys.NOTIFY_NEWS] ?: false,
            reminderMatchIds = prefs[Keys.REMINDER_MATCHES] ?: emptySet(),
            favoriteTeamIds = prefs[Keys.FAVORITE_TEAMS] ?: setOf("rm", "mci"),
            favoriteLeagueIds = prefs[Keys.FAVORITE_LEAGUES] ?: setOf("ucl", "pl", "laliga")
        )
    }

    suspend fun setLanguage(code: String) {
        context.sgPrefsDataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.sgPrefsDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setNotifyToggle(type: String, value: Boolean) {
        context.sgPrefsDataStore.edit {
            when (type) {
                "goals" -> it[Keys.NOTIFY_GOALS] = value
                "kickoff" -> it[Keys.NOTIFY_KICKOFF] = value
                "cards" -> it[Keys.NOTIFY_CARDS] = value
                "news" -> it[Keys.NOTIFY_NEWS] = value
            }
        }
    }

    suspend fun toggleReminder(matchId: String): Set<String> {
        var result = emptySet<String>()
        context.sgPrefsDataStore.edit { prefs ->
            val current = (prefs[Keys.REMINDER_MATCHES] ?: emptySet()).toMutableSet()
            if (!current.add(matchId)) current.remove(matchId)
            prefs[Keys.REMINDER_MATCHES] = current
            result = current
        }
        return result
    }

    suspend fun toggleFavoriteTeam(teamId: String): Set<String> {
        var result = emptySet<String>()
        context.sgPrefsDataStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITE_TEAMS] ?: setOf("rm", "mci")).toMutableSet()
            if (!current.add(teamId)) current.remove(teamId)
            prefs[Keys.FAVORITE_TEAMS] = current
            result = current
        }
        return result
    }

    suspend fun toggleFavoriteLeague(leagueId: String): Set<String> {
        var result = emptySet<String>()
        context.sgPrefsDataStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITE_LEAGUES] ?: setOf("ucl", "pl", "laliga")).toMutableSet()
            if (!current.add(leagueId)) current.remove(leagueId)
            prefs[Keys.FAVORITE_LEAGUES] = current
            result = current
        }
        return result
    }
}
