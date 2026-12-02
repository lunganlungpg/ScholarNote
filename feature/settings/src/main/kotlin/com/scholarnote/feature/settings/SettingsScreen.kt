package com.scholarnote.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scholarnote.core.designsystem.theme.LocalScholarColors
import com.scholarnote.core.model.AccentPreset
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.model.ThemeMode
import com.scholarnote.core.ui.StorageOverviewCard

@Composable
fun SettingsRoute(
    onReopenOnboarding: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreen(
        uiState = uiState,
        onThemeModeSelected = viewModel::setThemeMode,
        onAccentSelected = viewModel::setAccentPreset,
        onSaveResearcherName = viewModel::setResearcherName,
        onDefaultTemplateSelected = viewModel::setDefaultPaperTemplate,
        onCloudSyncOptInChanged = viewModel::setCloudSyncOptIn,
        onAiOptInChanged = viewModel::setAiOptIn,
        onReopenWelcomeSetup = {
            viewModel.reopenWelcomeSetup()
            onReopenOnboarding()
        },
        modifier = modifier
    )
}

@Composable
internal fun SettingsScreen(
    uiState: SettingsUiState,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onAccentSelected: (AccentPreset) -> Unit,
    onSaveResearcherName: (String) -> Unit,
    onDefaultTemplateSelected: (PaperTemplate) -> Unit,
    onCloudSyncOptInChanged: (Boolean) -> Unit,
    onAiOptInChanged: (Boolean) -> Unit,
    onReopenWelcomeSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scholarColors = LocalScholarColors.current
    val prefs = uiState.preferences
    var nameDraft by remember(prefs.researcherName) { mutableStateOf(prefs.researcherName) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(scholarColors.deskBackground),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = scholarColors.inkPrimary
                )
                Text(
                    text = "Customize themes, accent ink, paper defaults, and offline workspace preferences",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scholarColors.mutedInk
                )
            }
        }

        item {
            SettingsCard(title = "Researcher Identity") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { Text("Display name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        enabled = nameDraft.trim().isNotEmpty() && nameDraft.trim() != prefs.researcherName,
                        onClick = { onSaveResearcherName(nameDraft.trim()) }
                    ) {
                        Text("Save")
                    }
                }
            }
        }

        item {
            SettingsCard(title = "Appearance & Paper Theme") {
                Text(
                    text = "Theme Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = scholarColors.inkPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ThemeMode.entries) { mode ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { onThemeModeSelected(mode) },
                            label = { Text(mode.displayName) }
                        )
                    }
                }
                Text(
                    text = prefs.themeMode.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = scholarColors.mutedInk
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Accent Color (${prefs.accentPreset.displayName})",
                    style = MaterialTheme.typography.labelLarge,
                    color = scholarColors.inkPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(AccentPreset.entries) { preset ->
                        val selected = prefs.accentPreset == preset
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(preset.primaryArgb))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) scholarColors.inkPrimary else scholarColors.paperBorder,
                                    shape = CircleShape
                                )
                                .clickable { onAccentSelected(preset) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = preset.displayName,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingsCard(title = "Notebook Defaults") {
                Text(
                    text = "Default paper template for new notebooks",
                    style = MaterialTheme.typography.bodySmall,
                    color = scholarColors.mutedInk
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PaperTemplate.entries) { template ->
                        FilterChip(
                            selected = prefs.defaultPaperTemplate == template,
                            onClick = { onDefaultTemplateSelected(template) },
                            label = { Text(template.displayName) }
                        )
                    }
                }
            }
        }

        item {
            StorageOverviewCard(summary = uiState.storageSummary)
        }

        item {
            SettingsCard(title = "Offline Privacy & Optional Modules") {
                ToggleSettingRow(
                    title = "Optional Cloud Backup Opt-In",
                    subtitle = uiState.syncStatus.message,
                    checked = prefs.cloudSyncOptIn,
                    onCheckedChange = onCloudSyncOptInChanged
                )
                ToggleSettingRow(
                    title = "Optional AI Study Assistant Opt-In",
                    subtitle = "Disabled by default. Reserved for explicit opt-in assistance in Phase 10.",
                    checked = prefs.aiAssistantOptIn,
                    onCheckedChange = onAiOptInChanged
                )
            }
        }

        item {
            SettingsCard(title = "Workspace Build Info") {
                Text(
                    text = "ScholarNote v0.2.0-phase2 (Offline-First Architecture)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scholarColors.inkPrimary
                )
                Text(
                    text = "Completed: Phase 1 (Architecture, Room, DataStore, Design System) & Phase 2 (Dashboard, Notebook Library, Search, Themes).",
                    style = MaterialTheme.typography.bodySmall,
                    color = scholarColors.mutedInk
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(onClick = onReopenWelcomeSetup) {
                    Text("Reopen Welcome Setup Screen")
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    val scholarColors = LocalScholarColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = scholarColors.paperElevated,
        border = BorderStroke(1.dp, scholarColors.paperBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = scholarColors.inkPrimary
            )
            content()
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val scholarColors = LocalScholarColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = scholarColors.inkPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = scholarColors.mutedInk
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
