package com.scholarnote.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.scholarnote.core.designsystem.theme.LocalScholarColors
import com.scholarnote.core.model.AccentPreset
import com.scholarnote.core.model.ThemeMode

@Composable
internal fun OnboardingScreen(
    initialName: String,
    initialTheme: ThemeMode,
    initialAccent: AccentPreset,
    onPreviewTheme: (ThemeMode) -> Unit,
    onPreviewAccent: (AccentPreset) -> Unit,
    onComplete: (
        researcherName: String,
        themeMode: ThemeMode,
        accentPreset: AccentPreset,
        createStarterWorkspace: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var researcherName by remember { mutableStateOf(initialName) }
    var selectedTheme by remember { mutableStateOf(initialTheme) }
    var selectedAccent by remember { mutableStateOf(initialAccent) }
    val scholarColors = LocalScholarColors.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(scholarColors.deskBackground)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = scholarColors.paperElevated,
            border = BorderStroke(1.dp, scholarColors.paperBorder),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoStories,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "ScholarNote",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = scholarColors.inkPrimary
                        )
                        Text(
                            text = "Smart Academic Notebook • Offline-First Workspace",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scholarColors.mutedInk
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = scholarColors.paperSurface,
                    border = BorderStroke(1.dp, scholarColors.paperBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Everything stays locally on your device in Room & DataStore. No account, login, or internet connection is required.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scholarColors.mutedInk
                        )
                    }
                }

                OutlinedTextField(
                    value = researcherName,
                    onValueChange = { researcherName = it },
                    label = { Text("Your name or academic title") },
                    placeholder = { Text("e.g., Researcher, Dr. Rivera, Sam (MSc)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Choose paper & workspace theme",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scholarColors.inkPrimary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ThemeMode.entries) { mode ->
                            FilterChip(
                                selected = selectedTheme == mode,
                                onClick = {
                                    selectedTheme = mode
                                    onPreviewTheme(mode)
                                },
                                label = { Text(mode.displayName) }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Select accent ink",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scholarColors.inkPrimary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(AccentPreset.entries) { preset ->
                            val isSelected = selectedAccent == preset
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.primaryArgb))
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) {
                                            scholarColors.inkPrimary
                                        } else {
                                            scholarColors.paperBorder
                                        },
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        selectedAccent = preset
                                        onPreviewAccent(preset)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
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

                Spacer(modifier = Modifier.height(4.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            onComplete(
                                researcherName,
                                selectedTheme,
                                selectedAccent,
                                true
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Create Starter Academic Workspace")
                    }
                    OutlinedButton(
                        onClick = {
                            onComplete(
                                researcherName,
                                selectedTheme,
                                selectedAccent,
                                false
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Start with Blank Desk")
                    }
                }
            }
        }
    }
}
