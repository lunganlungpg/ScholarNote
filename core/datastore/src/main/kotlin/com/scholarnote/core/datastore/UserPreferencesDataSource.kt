package com.scholarnote.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.scholarnote.core.model.AccentPreset
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.model.ThemeMode
import com.scholarnote.core.model.UserPreferences
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.scholarPrefsStore: DataStore<Preferences> by preferencesDataStore(
    name = "scholarnote_preferences"
)

@Singleton
class UserPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val RESEARCHER_NAME = stringPreferencesKey("researcher_name")
        val DEFAULT_PAPER = stringPreferencesKey("default_paper_template")
        val RECENT_SEARCHES = stringSetPreferencesKey("recent_searches")
        val APP_LOCK = booleanPreferencesKey("app_lock_enabled")
        val CLOUD_SYNC_OPT_IN = booleanPreferencesKey("cloud_sync_opt_in")
        val AI_OPT_IN = booleanPreferencesKey("ai_assistant_opt_in")
    }

    val preferences: Flow<UserPreferences> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { p ->
            UserPreferences(
                themeMode = ThemeMode.fromNameOrDefault(p[Keys.THEME_MODE]),
                accentPreset = AccentPreset.fromNameOrDefault(p[Keys.ACCENT_PRESET]),
                onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
                researcherName = p[Keys.RESEARCHER_NAME]?.takeIf { it.isNotBlank() } ?: "Scholar",
                defaultPaperTemplate = PaperTemplate.fromNameOrDefault(
                    p[Keys.DEFAULT_PAPER] ?: PaperTemplate.RULED.name
                ),
                recentSearches = (p[Keys.RECENT_SEARCHES] ?: emptySet())
                    .toList()
                    .sorted(),
                appLockEnabled = p[Keys.APP_LOCK] ?: false,
                cloudSyncOptIn = p[Keys.CLOUD_SYNC_OPT_IN] ?: false,
                aiAssistantOptIn = p[Keys.AI_OPT_IN] ?: false
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        dataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_DONE] = completed }
    }

    suspend fun setResearcherName(name: String) {
        dataStore.edit { it[Keys.RESEARCHER_NAME] = name.trim().ifBlank { "Scholar" } }
    }

    suspend fun setDefaultPaperTemplate(template: PaperTemplate) {
        dataStore.edit { it[Keys.DEFAULT_PAPER] = template.name }
    }

    suspend fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        dataStore.edit { prefs ->
            val current = (prefs[Keys.RECENT_SEARCHES] ?: emptySet()).toMutableSet()
            current.add(trimmed)
            prefs[Keys.RECENT_SEARCHES] = current.take(12).toSet()
        }
    }

    suspend fun clearRecentSearches() {
        dataStore.edit { it.remove(Keys.RECENT_SEARCHES) }
    }

    suspend fun setCloudSyncOptIn(enabled: Boolean) {
        dataStore.edit { it[Keys.CLOUD_SYNC_OPT_IN] = enabled }
    }

    suspend fun setAiOptIn(enabled: Boolean) {
        dataStore.edit { it[Keys.AI_OPT_IN] = enabled }
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context
    ): DataStore<Preferences> = context.scholarPrefsStore
}
