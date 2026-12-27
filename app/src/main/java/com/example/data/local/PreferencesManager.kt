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
    val notificationsEnabled: Boolean = false,
    val notifyGoals: Boolean = true,
    val notifyKickoff: Boolean = true,
    val notifyCards: Boolean = true,
    val notifySubstitutions: Boolean = true,
    val notifyTournaments: Boolean = true,
    val notifyNews: Boolean = true,
    val seenBroadcastIds: Set<String> = emptySet(),
    val reminderMatchIds: Set<String> = emptySet(),
    val favoriteTeamIds: Set<String> = setOf("rm", "mci"),
    val favoriteLeagueIds: Set<String> = setOf("ucl", "pl", "laliga"),
    val rememberMe: Boolean = false,
    val rememberedEmail: String = ""
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFY_GOALS = booleanPreferencesKey("notify_goals")
        val NOTIFY_KICKOFF = booleanPreferencesKey("notify_kickoff")
        val NOTIFY_CARDS = booleanPreferencesKey("notify_cards")
        val NOTIFY_SUBSTITUTIONS = booleanPreferencesKey("notify_substitutions")
        val NOTIFY_TOURNAMENTS = booleanPreferencesKey("notify_tournaments")
        val NOTIFY_NEWS = booleanPreferencesKey("notify_news")
        val SEEN_BROADCAST_IDS = stringSetPreferencesKey("seen_broadcast_ids")
        val REMINDER_MATCHES = stringSetPreferencesKey("reminder_match_ids")
        val FAVORITE_TEAMS = stringSetPreferencesKey("favorite_team_ids")
        val FAVORITE_LEAGUES = stringSetPreferencesKey("favorite_league_ids")
        val REMEMBER_ME = booleanPreferencesKey("remember_me")
        val REMEMBERED_EMAIL = stringPreferencesKey("remembered_email")
    }

    val preferencesFlow: Flow<LocalAppPreferences> = context.sgPrefsDataStore.data.map { prefs ->
        LocalAppPreferences(
            languageCode = prefs[Keys.LANGUAGE] ?: "en",
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            notifyGoals = prefs[Keys.NOTIFY_GOALS] ?: true,
            notifyKickoff = prefs[Keys.NOTIFY_KICKOFF] ?: true,
            notifyCards = prefs[Keys.NOTIFY_CARDS] ?: true,
            notifySubstitutions = prefs[Keys.NOTIFY_SUBSTITUTIONS] ?: true,
            notifyTournaments = prefs[Keys.NOTIFY_TOURNAMENTS] ?: true,
            notifyNews = prefs[Keys.NOTIFY_NEWS] ?: true,
            seenBroadcastIds = prefs[Keys.SEEN_BROADCAST_IDS] ?: emptySet(),
            reminderMatchIds = prefs[Keys.REMINDER_MATCHES] ?: emptySet(),
            favoriteTeamIds = prefs[Keys.FAVORITE_TEAMS] ?: setOf("rm", "mci"),
            favoriteLeagueIds = prefs[Keys.FAVORITE_LEAGUES] ?: setOf("ucl", "pl", "laliga"),
            rememberMe = prefs[Keys.REMEMBER_ME] ?: false,
            rememberedEmail = prefs[Keys.REMEMBERED_EMAIL] ?: ""
        )
    }

    suspend fun setLanguage(code: String) {
        context.sgPrefsDataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.sgPrefsDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.sgPrefsDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setNotifyToggle(type: String, value: Boolean) {
        context.sgPrefsDataStore.edit {
            when (type) {
                "goals" -> it[Keys.NOTIFY_GOALS] = value
                "kickoff" -> it[Keys.NOTIFY_KICKOFF] = value
                "cards" -> it[Keys.NOTIFY_CARDS] = value
                "substitutions" -> it[Keys.NOTIFY_SUBSTITUTIONS] = value
                "tournaments" -> it[Keys.NOTIFY_TOURNAMENTS] = value
                "news" -> it[Keys.NOTIFY_NEWS] = value
            }
        }
    }

    suspend fun markBroadcastIdsSeen(ids: Collection<String>) {
        if (ids.isEmpty()) return
        context.sgPrefsDataStore.edit { prefs ->
            val current = (prefs[Keys.SEEN_BROADCAST_IDS] ?: emptySet()).toMutableList()
            ids.forEach { id ->
                if (id.isNotBlank() && id !in current) current.add(id)
            }
            prefs[Keys.SEEN_BROADCAST_IDS] = current.takeLast(120).toSet()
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

    /**
     * Persists ONLY the user's email address when "Remember me" is enabled.
     * Passwords are never stored locally or in Firestore.
     */
    suspend fun setRememberMeEmail(remember: Boolean, email: String) {
        context.sgPrefsDataStore.edit { prefs ->
            prefs[Keys.REMEMBER_ME] = remember
            prefs[Keys.REMEMBERED_EMAIL] = if (remember) email.trim().take(160) else ""
        }
    }
}
