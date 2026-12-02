package com.scholarnote.feature.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.scholarnote.core.designsystem.components.PaperTemplatePreview
import com.scholarnote.core.designsystem.theme.LocalScholarColors
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.ui.ScholarSectionHeader

private data class PlannedToolModule(
    val title: String,
    val phaseLabel: String,
    val description: String,
    val icon: ImageVector
)

private val upcomingModules = listOf(
    PlannedToolModule(
        title = "Mathematics & LaTeX Module",
        phaseLabel = "Scheduled • Phase 6",
        description = "Visual & LaTeX equation editor (fractions, integrals, matrices, summations), dedicated math symbol keyboard, and clear vector equation rendering.",
        icon = Icons.Outlined.Functions
    ),
    PlannedToolModule(
        title = "Advanced Statistics Toolkit",
        phaseLabel = "Scheduled • Phase 6",
        description = "Descriptive statistics, probability distributions (Normal, t, Chi-Square, F, Binomial, Poisson), ANOVA & linear/multiple regression with tested numerical algorithms.",
        icon = Icons.Outlined.Calculate
    ),
    PlannedToolModule(
        title = "Scientific Graphing & Plots",
        phaseLabel = "Scheduled • Phase 6 & 8",
        description = "Cartesian function plotting, scatter/regression curves, histograms, box plots, and direct embedding into notebook pages.",
        icon = Icons.Outlined.Insights
    ),
    PlannedToolModule(
        title = "Physics, Chemistry & Biology Workspace",
        phaseLabel = "Scheduled • Phase 7",
        description = "SI unit converter, dimensional helpers, reaction notation, periodic table reference, and labeled scientific diagrams.",
        icon = Icons.Outlined.Science
    ),
    PlannedToolModule(
        title = "PDF Reader & Ink Annotation",
        phaseLabel = "Scheduled • Phase 8",
        description = "Import academic PDFs via Storage Access Framework, highlight text, annotate with stylus strokes, and export clean PDF bundles.",
        icon = Icons.Outlined.PictureAsPdf
    ),
    PlannedToolModule(
        title = "Optional Opt-In Study Assistant",
        phaseLabel = "Scheduled • Phase 10 (Opt-In)",
        description = "Explicitly user-enabled concept explanation and revision helpers with zero disruption to offline workflows.",
        icon = Icons.Outlined.AutoAwesome
    )
)

@Composable
fun ToolsRoute(
    modifier: Modifier = Modifier
) {
    val scholarColors = LocalScholarColors.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(scholarColors.deskBackground),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Academic Tools",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = scholarColors.inkPrimary
                )
                Text(
                    text = "Available paper templates now active; scientific engines arrive in Phases 4–10.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scholarColors.mutedInk
                )
            }
        }

        item {
            ScholarSectionHeader(
                title = "Paper Template Catalog (Active)",
                subtitle = "Available when creating notebooks or configuring default Settings"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(PaperTemplate.entries) { template ->
                    Surface(
                        modifier = Modifier.width(136.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = scholarColors.paperElevated,
                        border = BorderStroke(1.dp, scholarColors.paperBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            PaperTemplatePreview(
                                template = template,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = template.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = scholarColors.inkPrimary
                            )
                            Text(
                                text = template.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = scholarColors.mutedInk
                            )
                        }
                    }
                }
            }
        }

        item {
            ScholarSectionHeader(
                title = "Scheduled Scientific Engines",
                subtitle = "Honest build status — listed for transparency until implemented & tested"
            )
        }

        items(upcomingModules) { module ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = scholarColors.paperElevated,
                border = BorderStroke(1.dp, scholarColors.paperBorder)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Icon(
                            imageVector = module.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = module.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = scholarColors.inkPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = module.phaseLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = module.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = scholarColors.mutedInk
                        )
                    }
                }
            }
        }
    }
}
