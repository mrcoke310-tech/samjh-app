package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AiLanguage
import com.example.model.UiLanguage
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.samajhDataStore by preferencesDataStore(name = "samajhai_prefs")

data class LocalPrefsState(
    val uiLanguage: UiLanguage = UiLanguage.ENGLISH,
    val aiLanguage: AiLanguage = AiLanguage.AUTO,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val onboardingSeen: Boolean = false,
    val dismissedDecisionKey: String = ""
)

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val UI_LANGUAGE = stringPreferencesKey("ui_language")
        val AI_LANGUAGE = stringPreferencesKey("ai_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
        val DISMISSED_DECISION_KEY = stringPreferencesKey("dismissed_decision_key")
    }

    val preferences: Flow<LocalPrefsState> = context.samajhDataStore.data.map { prefs ->
        LocalPrefsState(
            uiLanguage = UiLanguage.fromRaw(prefs[Keys.UI_LANGUAGE]),
            aiLanguage = AiLanguage.fromRaw(prefs[Keys.AI_LANGUAGE]),
            themePreference = ThemePreference.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
                ?: ThemePreference.SYSTEM,
            onboardingSeen = prefs[Keys.ONBOARDING_SEEN] ?: false,
            dismissedDecisionKey = prefs[Keys.DISMISSED_DECISION_KEY] ?: ""
        )
    }

    suspend fun setUiLanguage(language: UiLanguage) {
        context.samajhDataStore.edit { it[Keys.UI_LANGUAGE] = language.name }
    }

    suspend fun setAiLanguage(language: AiLanguage) {
        context.samajhDataStore.edit { it[Keys.AI_LANGUAGE] = language.name }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.samajhDataStore.edit { it[Keys.THEME_MODE] = theme.name }
    }

    suspend fun setOnboardingSeen(seen: Boolean) {
        context.samajhDataStore.edit { it[Keys.ONBOARDING_SEEN] = seen }
    }

    suspend fun setDismissedDecisionKey(key: String) {
        context.samajhDataStore.edit { it[Keys.DISMISSED_DECISION_KEY] = key }
    }
}
