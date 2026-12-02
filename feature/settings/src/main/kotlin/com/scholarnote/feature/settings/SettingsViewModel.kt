package com.scholarnote.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scholarnote.core.data.repository.PreferencesRepository
import com.scholarnote.core.data.repository.ScholarRepository
import com.scholarnote.core.data.stylus.StylusSettingsGateway
import com.scholarnote.core.data.sync.OptionalSyncGateway
import com.scholarnote.core.data.sync.SyncStatus
import com.scholarnote.core.model.AccentPreset
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.model.PenToolType
import com.scholarnote.core.model.StorageSummary
import com.scholarnote.core.model.StylusButtonAction
import com.scholarnote.core.model.StylusPreferences
import com.scholarnote.core.model.SystemStylusProfile
import com.scholarnote.core.model.ThemeMode
import com.scholarnote.core.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val storageSummary: StorageSummary = StorageSummary(
        totalUsedBytes = 0L,
        databaseBytes = 0L,
        filesBytes = 0L,
        notebookCount = 0,
        noteCount = 0,
        folderCount = 0
    ),
    val syncStatus: SyncStatus = SyncStatus(),
    val systemStylusProfile: SystemStylusProfile = SystemStylusProfile()
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    scholarRepository: ScholarRepository,
    private val syncGateway: OptionalSyncGateway,
    stylusSettingsGateway: StylusSettingsGateway
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferences,
        scholarRepository.observeStorageSummary(),
        stylusSettingsGateway.observeProfile()
    ) { prefs, storage, stylusProfile ->
        SettingsUiState(
            preferences = prefs,
            storageSummary = storage,
            syncStatus = syncGateway.currentStatus(prefs.cloudSyncOptIn),
            systemStylusProfile = stylusProfile
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState(
            syncStatus = syncGateway.currentStatus(false)
        )
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setAccentPreset(preset: AccentPreset) {
        viewModelScope.launch {
            preferencesRepository.setAccentPreset(preset)
        }
    }

    fun setResearcherName(name: String) {
        viewModelScope.launch {
            preferencesRepository.setResearcherName(name)
        }
    }

    fun setDefaultPaperTemplate(template: PaperTemplate) {
        viewModelScope.launch {
            preferencesRepository.setDefaultPaperTemplate(template)
        }
    }

    fun setCloudSyncOptIn(optIn: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setCloudSyncOptIn(optIn)
        }
    }

    fun setAiOptIn(optIn: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAiOptIn(optIn)
        }
    }

    fun reopenWelcomeSetup() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(false)
        }
    }

    fun updateStylusPreferences(transform: (StylusPreferences) -> StylusPreferences) {
        viewModelScope.launch {
            preferencesRepository.updateStylusPreferences(transform)
        }
    }

    fun setDefaultPenTool(tool: PenToolType) {
        updateStylusPreferences { it.copy(defaultPenTool = tool, defaultStrokeWidthDp = tool.defaultWidthDp) }
    }

    fun setStylusButtonAction(action: StylusButtonAction) {
        updateStylusPreferences { it.copy(stylusButtonAction = action) }
    }
}
