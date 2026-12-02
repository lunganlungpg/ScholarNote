package com.scholarnote.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.scholarnote.core.designsystem.theme.LocalScholarColors
import com.scholarnote.core.model.CoverStyle
import com.scholarnote.core.model.PaperTemplate

/**
 * Renders miniature paper-template grid/lines/staves used both on setup previews and note badges.
 */
@Composable
fun PaperTemplatePreview(
    template: PaperTemplate,
    modifier: Modifier = Modifier
) {
    val ext = LocalScholarColors.current
    val bg = if (ext.isDarkSurface) Color(0xFF232833) else Color(0xFFFFFDF8)
    val strokeColor = if (ext.isDarkSurface) Color(0xFF434C5E) else Color(0xFFD5DCE6)
    val marginAccent = Color(0xFFD97757).copy(alpha = 0.65f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, ext.paperBorder, RoundedCornerShape(10.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (template) {
                PaperTemplate.BLANK -> Unit
                PaperTemplate.RULED -> {
                    val step = h / 7f
                    drawLine(marginAccent, Offset(w * 0.18f, 0f), Offset(w * 0.18f, h), strokeWidth = 1.4f)
                    for (i in 1..6) {
                        val y = i * step
                        drawLine(strokeColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.1f)
                    }
                }
                PaperTemplate.DOTTED -> {
                    val cols = 6
                    val rows = 7
                    for (r in 1 until rows) {
                        for (c in 1 until cols) {
                            drawCircle(
                                color = strokeColor,
                                radius = 1.6f,
                                center = Offset(w * c / cols, h * r / rows)
                            )
                        }
                    }
                }
                PaperTemplate.GRID -> {
                    val steps = 6
                    for (i in 1 until steps) {
                        drawLine(strokeColor, Offset(w * i / steps, 0f), Offset(w * i / steps, h), 1f)
                        drawLine(strokeColor, Offset(0f, h * i / steps), Offset(w, h * i / steps), 1f)
                    }
                }
                PaperTemplate.CORNELL -> {
                    drawLine(marginAccent, Offset(w * 0.28f, h * 0.14f), Offset(w * 0.28f, h * 0.8f), 1.4f)
                    drawLine(marginAccent, Offset(0f, h * 0.14f), Offset(w, h * 0.14f), 1.4f)
                    drawLine(marginAccent, Offset(0f, h * 0.8f), Offset(w, h * 0.8f), 1.4f)
                    for (i in 2..6) {
                        drawLine(strokeColor, Offset(w * 0.28f, h * i / 8f), Offset(w, h * i / 8f), 0.9f)
                    }
                }
                PaperTemplate.MUSIC -> {
                    for (staff in listOf(0.24f, 0.62f)) {
                        for (line in 0..4) {
                            val y = h * staff + line * 4.5f
                            drawLine(strokeColor, Offset(w * 0.08f, y), Offset(w * 0.92f, y), 1f)
                        }
                    }
                }
                PaperTemplate.GRAPH_MATH -> {
                    val steps = 8
                    for (i in 1 until steps) {
                        val alpha = if (i == steps / 2) 0.9f else 0.45f
                        drawLine(strokeColor.copy(alpha = alpha), Offset(w * i / steps, 0f), Offset(w * i / steps, h), 1f)
                        drawLine(strokeColor.copy(alpha = alpha), Offset(0f, h * i / steps), Offset(w, h * i / steps), 1f)
                    }
                }
                PaperTemplate.CUSTOM -> {
                    drawRect(
                        color = marginAccent.copy(alpha = 0.25f),
                        topLeft = Offset(w * 0.08f, h * 0.1f),
                        size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.8f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4f)
                    )
                    for (i in 1..4) {
                        val y = h * (0.24f + i * 0.14f)
                        drawLine(strokeColor.copy(alpha = 0.65f), Offset(w * 0.14f, y), Offset(w * 0.86f, y), 1f)
                    }
                }
            }
        }
    }
}

/**
 * Tactile Goodnotes-inspired notebook cover artwork with book spine, cover pattern, and label.
 */
@Composable
fun NotebookCoverArtwork(
    title: String,
    subjectLabel: String,
    colorArgb: Long,
    coverStyle: CoverStyle,
    paperTemplate: PaperTemplate,
    pageCount: Int,
    modifier: Modifier = Modifier
) {
    val baseColor = Color(colorArgb)
    val darkSpine = Color(
        red = (baseColor.red * 0.72f),
        green = (baseColor.green * 0.72f),
        blue = (baseColor.blue * 0.72f),
        alpha = 1f
    )
    val lightTint = Color(
        red = (baseColor.red + 0.16f).coerceAtMost(1f),
        green = (baseColor.green + 0.16f).coerceAtMost(1f),
        blue = (baseColor.blue + 0.16f).coerceAtMost(1f),
        alpha = 1f
    )

    val coverShape = RoundedCornerShape(
        topStart = 6.dp,
        bottomStart = 6.dp,
        topEnd = 16.dp,
        bottomEnd = 16.dp
    )

    Box(
        modifier = modifier
            .shadow(4.dp, coverShape)
            .clip(coverShape)
            .background(
                if (coverStyle == CoverStyle.SOFT_GRADIENT) {
                    Brush.linearGradient(listOf(baseColor, lightTint))
                } else {
                    Brush.verticalGradient(listOf(baseColor, darkSpine.copy(alpha = 0.92f)))
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val overlay = Color.White.copy(alpha = 0.12f)
            when (coverStyle) {
                CoverStyle.CLASSIC_SPINE -> {
                    drawLine(Color.White.copy(alpha = 0.18f), Offset(w * 0.16f, 0f), Offset(w * 0.16f, h), 1.5f)
                }
                CoverStyle.OXFORD_LINEN -> {
                    for (i in 1..10) {
                        drawLine(overlay.copy(alpha = 0.07f), Offset(0f, h * i / 11f), Offset(w, h * i / 11f), 1f)
                    }
                }
                CoverStyle.MINIMAL_GRID -> {
                    for (i in 1..5) {
                        drawLine(overlay, Offset(w * i / 6f, 0f), Offset(w * i / 6f, h), 1f)
                        drawLine(overlay, Offset(0f, h * i / 6f), Offset(w, h * i / 6f), 1f)
                    }
                }
                CoverStyle.MODERN_GEOMETRIC -> {
                    drawCircle(overlay, radius = w * 0.42f, center = Offset(w * 0.85f, h * 0.22f))
                    drawCircle(overlay.copy(alpha = 0.08f), radius = w * 0.55f, center = Offset(w * 0.72f, h * 0.95f))
                }
                CoverStyle.SOFT_GRADIENT -> {
                    drawCircle(Color.White.copy(alpha = 0.10f), radius = w * 0.5f, center = Offset(w * 0.9f, h * 0.15f))
                }
                CoverStyle.SCIENTIFIC_MONO -> {
                    drawRect(
                        color = overlay,
                        topLeft = Offset(w * 0.14f, h * 0.10f),
                        size = androidx.compose.ui.geometry.Size(w * 0.78f, h * 0.80f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f)
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxSize()) {
            // Bound book spine on left edge
            Box(
                modifier = Modifier
                    .width(12.dp)
                    .fillMaxHeight()
                    .background(darkSpine)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = subjectLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Editorial title plate mimicking classic academic notebook label
                Surface(
                    color = Color(0xFFFFFCF7).copy(alpha = 0.94f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = Color(0xFF1A1F29),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${paperTemplate.displayName} • $pageCount p",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF5D6675),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
