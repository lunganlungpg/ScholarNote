package com.scholarnote.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class PenToolType(
    val displayName: String,
    val defaultWidthDp: Float,
    val minWidthDp: Float,
    val maxWidthDp: Float,
    val defaultAlpha: Float
) {
    BALLPOINT("Ballpoint", 2.4f, 1.0f, 8.0f, 1.0f),
    FOUNTAIN("Fountain", 3.4f, 1.2f, 12.0f, 1.0f),
    PENCIL("Pencil", 2.8f, 1.0f, 10.0f, 0.85f),
    HIGHLIGHTER("Highlighter", 18.0f, 8.0f, 36.0f, 0.36f),
    SHAPE_PEN("Shape Pen", 2.6f, 1.0f, 8.0f, 1.0f);

    companion object {
        fun fromNameOrDefault(raw: String?): PenToolType =
            entries.firstOrNull { it.name == raw } ?: FOUNTAIN
    }
}

enum class CanvasToolMode(val label: String) {
    PEN("Pen"),
    STROKE_ERASER("Stroke Eraser"),
    AREA_ERASER("Area Eraser"),
    LASSO_SELECT("Lasso"),
    PAN_ZOOM("Pan / Zoom")
}

@Serializable
enum class StylusButtonAction(val label: String) {
    SWITCH_TO_ERASER("Hold to Erase"),
    LASSO_SELECT("Lasso Select"),
    UNDO_LAST("Undo Last Stroke"),
    NONE("No Action");

    companion object {
        fun fromNameOrDefault(raw: String?): StylusButtonAction =
            entries.firstOrNull { it.name == raw } ?: SWITCH_TO_ERASER
    }
}

@Serializable
data class StylusPreferences(
    val stylusOnlyMode: Boolean = false,
    val palmRejectionEnabled: Boolean = true,
    val respectSystemStylusSettings: Boolean = true,
    val pressureSensitivityEnabled: Boolean = true,
    val tiltShadingEnabled: Boolean = true,
    val stylusButtonAction: StylusButtonAction = StylusButtonAction.SWITCH_TO_ERASER,
    val defaultPenTool: PenToolType = PenToolType.FOUNTAIN,
    val defaultStrokeWidthDp: Float = 2.8f,
    val defaultInkColorArgb: Long = 0xFF151922
)

data class SystemStylusProfile(
    val systemHandwritingEnabled: Boolean? = null,
    val systemPointerIconEnabled: Boolean? = null,
    val systemNoteRoleHeld: Boolean = false,
    val connectedStylusNames: List<String> = emptyList(),
    val supportsHardwarePressure: Boolean = false,
    val supportsHardwareTilt: Boolean = false,
    val pressureMin: Float = 0f,
    val pressureMax: Float = 1f,
    val touchSlopPx: Int = 24
) {
    val hasActiveStylusHardware: Boolean
        get() = connectedStylusNames.isNotEmpty() || supportsHardwarePressure || supportsHardwareTilt

    fun normalizePressure(rawPressure: Float): Float {
        val span = (pressureMax - pressureMin).takeIf { it > 0.001f } ?: 1f
        return ((rawPressure - pressureMin) / span).coerceIn(0.05f, 1.0f)
    }
}

@Serializable
data class InkPoint(
    val x: Float,
    val y: Float,
    val pressure: Float = 0.5f,
    val tilt: Float = 0f,
    val timestampMs: Long = 0L
)

@Serializable
enum class RecognizedShapeType {
    LINE,
    ARROW,
    RECTANGLE,
    CIRCLE,
    TRIANGLE
}

@Serializable
data class RecognizedShape(
    val type: RecognizedShapeType,
    val points: List<InkPoint>
)

@Serializable
data class InkStroke(
    val id: String,
    val toolType: PenToolType = PenToolType.BALLPOINT,
    val colorArgb: Long = 0xFF151922,
    val baseWidthDp: Float = 2.8f,
    val opacity: Float = 1f,
    val points: List<InkPoint> = emptyList(),
    val recognizedShape: RecognizedShape? = null
)

@Serializable
data class HandwritingBlockPayload(
    val canvasWidthDp: Float = 595f,
    val canvasHeightDp: Float = 420f,
    val isPageOverlay: Boolean = false,
    val strokes: List<InkStroke> = emptyList()
)

object InkColorPalette {
    val penColors: List<Pair<String, Long>> = listOf(
        "Ink Black" to 0xFF151922,
        "Oxford Navy" to 0xFF1D3557,
        "Cobalt Blue" to 0xFF2563EB,
        "Crimson" to 0xFFB91C1C,
        "Botanical" to 0xFF15803D,
        "Royal Plum" to 0xFF6D28D9,
        "Ochre" to 0xFFD97706,
        "Chalk White" to 0xFFFFFFFF
    )

    val highlighterColors: List<Pair<String, Long>> = listOf(
        "Sun Yellow" to 0xFFFACC15,
        "Mint" to 0xFF4ADE80,
        "Rose" to 0xFFFB7185,
        "Sky" to 0xFF60A5FA,
        "Lavender" to 0xFFC084FC
    )
}
