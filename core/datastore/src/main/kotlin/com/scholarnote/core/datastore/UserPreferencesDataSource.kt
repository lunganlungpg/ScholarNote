package com.scholarnote.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.scholarnote.core.model.AccentPreset
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.model.PenToolType
import com.scholarnote.core.model.StylusButtonAction
import com.scholarnote.core.model.StylusPreferences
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
        val STYLUS_ONLY_MODE = booleanPreferencesKey("stylus_only_mode")
        val STYLUS_PALM_REJECTION = booleanPreferencesKey("stylus_palm_rejection")
        val STYLUS_RESPECT_SYSTEM = booleanPreferencesKey("stylus_respect_system")
        val STYLUS_PRESSURE_SENSITIVITY = booleanPreferencesKey("stylus_pressure_sensitivity")
        val STYLUS_TILT_SHADING = booleanPreferencesKey("stylus_tilt_shading")
        val STYLUS_BUTTON_ACTION = stringPreferencesKey("stylus_button_action")
        val STYLUS_DEFAULT_PEN = stringPreferencesKey("stylus_default_pen")
        val STYLUS_DEFAULT_WIDTH = floatPreferencesKey("stylus_default_width")
        val STYLUS_DEFAULT_COLOR = longPreferencesKey("stylus_default_color")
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
                aiAssistantOptIn = p[Keys.AI_OPT_IN] ?: false,
                stylus = StylusPreferences(
                    stylusOnlyMode = p[Keys.STYLUS_ONLY_MODE] ?: false,
                    palmRejectionEnabled = p[Keys.STYLUS_PALM_REJECTION] ?: true,
                    respectSystemStylusSettings = p[Keys.STYLUS_RESPECT_SYSTEM] ?: true,
                    pressureSensitivityEnabled = p[Keys.STYLUS_PRESSURE_SENSITIVITY] ?: true,
                    tiltShadingEnabled = p[Keys.STYLUS_TILT_SHADING] ?: true,
                    stylusButtonAction = StylusButtonAction.fromNameOrDefault(p[Keys.STYLUS_BUTTON_ACTION]),
                    defaultPenTool = PenToolType.fromNameOrDefault(p[Keys.STYLUS_DEFAULT_PEN]),
                    defaultStrokeWidthDp = p[Keys.STYLUS_DEFAULT_WIDTH] ?: 2.8f,
                    defaultInkColorArgb = p[Keys.STYLUS_DEFAULT_COLOR] ?: 0xFF151922
                )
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

    suspend fun updateStylusPreferences(transform: (StylusPreferences) -> StylusPreferences) {
        dataStore.edit { prefs ->
            val current = StylusPreferences(
                stylusOnlyMode = prefs[Keys.STYLUS_ONLY_MODE] ?: false,
                palmRejectionEnabled = prefs[Keys.STYLUS_PALM_REJECTION] ?: true,
                respectSystemStylusSettings = prefs[Keys.STYLUS_RESPECT_SYSTEM] ?: true,
                pressureSensitivityEnabled = prefs[Keys.STYLUS_PRESSURE_SENSITIVITY] ?: true,
                tiltShadingEnabled = prefs[Keys.STYLUS_TILT_SHADING] ?: true,
                stylusButtonAction = StylusButtonAction.fromNameOrDefault(prefs[Keys.STYLUS_BUTTON_ACTION]),
                defaultPenTool = PenToolType.fromNameOrDefault(prefs[Keys.STYLUS_DEFAULT_PEN]),
                defaultStrokeWidthDp = prefs[Keys.STYLUS_DEFAULT_WIDTH] ?: 2.8f,
                defaultInkColorArgb = prefs[Keys.STYLUS_DEFAULT_COLOR] ?: 0xFF151922
            )
            val updated = transform(current)
            prefs[Keys.STYLUS_ONLY_MODE] = updated.stylusOnlyMode
            prefs[Keys.STYLUS_PALM_REJECTION] = updated.palmRejectionEnabled
            prefs[Keys.STYLUS_RESPECT_SYSTEM] = updated.respectSystemStylusSettings
            prefs[Keys.STYLUS_PRESSURE_SENSITIVITY] = updated.pressureSensitivityEnabled
            prefs[Keys.STYLUS_TILT_SHADING] = updated.tiltShadingEnabled
            prefs[Keys.STYLUS_BUTTON_ACTION] = updated.stylusButtonAction.name
            prefs[Keys.STYLUS_DEFAULT_PEN] = updated.defaultPenTool.name
            prefs[Keys.STYLUS_DEFAULT_WIDTH] = updated.defaultStrokeWidthDp
            prefs[Keys.STYLUS_DEFAULT_COLOR] = updated.defaultInkColorArgb
        }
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
