package com.scholarnote.feature.editor

import android.graphics.Bitmap
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.scholarnote.core.model.CanvasToolMode
import com.scholarnote.core.model.InkBounds
import com.scholarnote.core.model.InkGeometryOps
import com.scholarnote.core.model.InkPoint
import com.scholarnote.core.model.InkStroke
import com.scholarnote.core.model.PenToolType
import com.scholarnote.core.model.RecognizedShapeType
import com.scholarnote.core.model.ShapeRecognizer
import com.scholarnote.core.model.StylusButtonAction
import com.scholarnote.core.model.StylusPreferences
import com.scholarnote.core.model.SystemStylusProfile
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Renders an [InkStroke] cleanly onto a native Android Canvas in pixel coordinates.
 * Shared across the offscreen bitmap stroke cache, active live stroke overlay, and PDF export.
 */
object InkStrokeRenderer {

    private val pencilDashEffect = DashPathEffect(floatArrayOf(3f, 2f), 0f)

    fun renderStroke(
        canvas: android.graphics.Canvas,
        stroke: InkStroke,
        scaleX: Float,
        scaleY: Float,
        density: Float,
        isDarkPaper: Boolean,
        isSelected: Boolean
    ) {
        val pts = InkGeometryOps.strokePoints(stroke)
        if (pts.isEmpty()) return

        val avgScale = ((scaleX + scaleY) * 0.5f).coerceAtLeast(0.2f)
        val baseWidthPx = (stroke.baseWidthDp * density * avgScale).coerceAtLeast(1.5f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stroke.colorArgb.toInt()
            style = Paint.Style.STROKE
            strokeCap = if (stroke.toolType == PenToolType.HIGHLIGHTER) Paint.Cap.SQUARE else Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            alpha = (stroke.opacity.coerceIn(0.1f, 1f) * 255).roundToInt()
            if (stroke.toolType == PenToolType.PENCIL) {
                pathEffect = pencilDashEffect
            }
        }

        if (isSelected) {
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x552563EB
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = baseWidthPx + 7f * density
            }
            drawSmoothPath(canvas, pts, scaleX, scaleY, haloPaint)
        }

        if (stroke.recognizedShape != null || pts.size == 1) {
            if (pts.size == 1) {
                paint.style = Paint.Style.FILL
                canvas.drawCircle(pts[0].x * scaleX, pts[0].y * scaleY, baseWidthPx * 0.5f, paint)
            } else {
                paint.strokeWidth = baseWidthPx
                if (stroke.recognizedShape?.type == RecognizedShapeType.ARROW && pts.size >= 5) {
                    val path = Path().apply {
                        moveTo(pts[0].x * scaleX, pts[0].y * scaleY)
                        lineTo(pts[1].x * scaleX, pts[1].y * scaleY)
                        moveTo(pts[2].x * scaleX, pts[2].y * scaleY)
                        lineTo(pts[1].x * scaleX, pts[1].y * scaleY)
                        lineTo(pts[4].x * scaleX, pts[4].y * scaleY)
                    }
                    canvas.drawPath(path, paint)
                } else {
                    drawSmoothPath(canvas, pts, scaleX, scaleY, paint)
                }
            }
            return
        }

        when (stroke.toolType) {
            PenToolType.FOUNTAIN -> {
                drawVariableWidthStroke(
                    canvas = canvas,
                    pts = pts,
                    scaleX = scaleX,
                    scaleY = scaleY,
                    paint = paint,
                    baseWidthPx = baseWidthPx,
                    minFactor = 0.45f,
                    maxFactor = 1.65f,
                    velocitySensitivity = 0.45f
                )
            }
            PenToolType.BALLPOINT -> {
                drawVariableWidthStroke(
                    canvas = canvas,
                    pts = pts,
                    scaleX = scaleX,
                    scaleY = scaleY,
                    paint = paint,
                    baseWidthPx = baseWidthPx,
                    minFactor = 0.82f,
                    maxFactor = 1.18f,
                    velocitySensitivity = 0.12f
                )
            }
            PenToolType.PENCIL -> {
                drawVariableWidthStroke(
                    canvas = canvas,
                    pts = pts,
                    scaleX = scaleX,
                    scaleY = scaleY,
                    paint = paint,
                    baseWidthPx = baseWidthPx,
                    minFactor = 0.72f,
                    maxFactor = 1.38f,
                    velocitySensitivity = 0.1f,
                    modulateAlphaWithPressure = true
                )
            }
            PenToolType.HIGHLIGHTER, PenToolType.SHAPE_PEN -> {
                paint.strokeWidth = baseWidthPx
                drawSmoothPath(canvas, pts, scaleX, scaleY, paint)
            }
        }
    }

    private fun drawSmoothPath(
        canvas: android.graphics.Canvas,
        pts: List<InkPoint>,
        scaleX: Float,
        scaleY: Float,
        paint: Paint
    ) {
        if (pts.isEmpty()) return
        val path = Path().apply {
            moveTo(pts[0].x * scaleX, pts[0].y * scaleY)
            for (i in 1 until pts.lastIndex) {
                val p1 = pts[i]
                val p2 = pts[i + 1]
                val midX = ((p1.x + p2.x) * 0.5f) * scaleX
                val midY = ((p1.y + p2.y) * 0.5f) * scaleY
                quadTo(p1.x * scaleX, p1.y * scaleY, midX, midY)
            }
            val last = pts.last()
            lineTo(last.x * scaleX, last.y * scaleY)
        }
        canvas.drawPath(path, paint)
    }

    private fun drawVariableWidthStroke(
        canvas: android.graphics.Canvas,
        pts: List<InkPoint>,
        scaleX: Float,
        scaleY: Float,
        paint: Paint,
        baseWidthPx: Float,
        minFactor: Float,
        maxFactor: Float,
        velocitySensitivity: Float,
        modulateAlphaWithPressure: Boolean = false
    ) {
        val baseAlpha = paint.alpha
        for (i in 0 until pts.lastIndex) {
            val a = pts[i]
            val b = pts[i + 1]
            val dx = (b.x - a.x) * scaleX
            val dy = (b.y - a.y) * scaleY
            val dist = hypot(dx, dy)
            val dt = (b.timestampMs - a.timestampMs).coerceAtLeast(1L).toFloat()
            val velocityFactor = ((dist / dt) * 0.18f).coerceIn(0f, 1f)
            val avgPressure = ((a.pressure + b.pressure) * 0.5f).coerceIn(0.1f, 1f)
            val pressureComponent = minFactor + (maxFactor - minFactor) * avgPressure
            val width = (baseWidthPx * (pressureComponent - velocitySensitivity * velocityFactor))
                .coerceIn(baseWidthPx * minFactor, baseWidthPx * maxFactor)
            paint.strokeWidth = width
            if (modulateAlphaWithPressure) {
                paint.alpha = (baseAlpha * (0.55f + 0.45f * avgPressure)).roundToInt().coerceIn(40, 255)
            }
            val midX = (a.x + b.x) * 0.5f * scaleX
            val midY = (a.y + b.y) * 0.5f * scaleY
            if (i == 0 || i == pts.lastIndex - 1) {
                canvas.drawLine(a.x * scaleX, a.y * scaleY, b.x * scaleX, b.y * scaleY, paint)
            } else {
                val prevMidX = (pts[i - 1].x + a.x) * 0.5f * scaleX
                val prevMidY = (pts[i - 1].y + a.y) * 0.5f * scaleY
                val segPath = Path().apply {
                    moveTo(prevMidX, prevMidY)
                    quadTo(a.x * scaleX, a.y * scaleY, midX, midY)
                }
                canvas.drawPath(segPath, paint)
            }
        }
        paint.alpha = baseAlpha
    }
}

/**
 * Offscreen bitmap cache so committed ink layers render smoothly without per-frame stroke re-tessellation.
 */
internal class InkBitmapCache {
    private var bitmap: Bitmap? = null
    private var lastKey: CacheKey? = null

    data class CacheKey(
        val strokes: List<InkStroke>,
        val selectedIds: Set<String>,
        val widthPx: Int,
        val heightPx: Int,
        val isDarkPaper: Boolean
    )

    fun obtainBitmap(
        strokes: List<InkStroke>,
        selectedIds: Set<String>,
        widthPx: Int,
        heightPx: Int,
        logicalWidthDp: Float,
        logicalHeightDp: Float,
        density: Float,
        isDarkPaper: Boolean
    ): Bitmap? {
        if (widthPx <= 0 || heightPx <= 0 || strokes.isEmpty()) {
            clear()
            return null
        }
        val safeW = widthPx.coerceAtMost(2800)
        val safeH = heightPx.coerceAtMost(3600)
        val key = CacheKey(strokes, selectedIds, safeW, safeH, isDarkPaper)
        if (key == lastKey && bitmap != null && bitmap?.isRecycled == false) {
            return bitmap
        }

        val currentBmp = bitmap
        val targetBmp = if (currentBmp != null && !currentBmp.isRecycled &&
            currentBmp.width == safeW && currentBmp.height == safeH
        ) {
            currentBmp.eraseColor(android.graphics.Color.TRANSPARENT)
            currentBmp
        } else {
            currentBmp?.recycle()
            Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        }

        val androidCanvas = android.graphics.Canvas(targetBmp)
        val scaleX = safeW / logicalWidthDp.coerceAtLeast(1f)
        val scaleY = safeH / logicalHeightDp.coerceAtLeast(1f)
        strokes.forEach { stroke ->
            InkStrokeRenderer.renderStroke(
                canvas = androidCanvas,
                stroke = stroke,
                scaleX = scaleX,
                scaleY = scaleY,
                density = density,
                isDarkPaper = isDarkPaper,
                isSelected = stroke.id in selectedIds
            )
        }

        bitmap = targetBmp
        lastKey = key
        return targetBmp
    }

    fun clear() {
        bitmap?.recycle()
        bitmap = null
        lastKey = null
    }
}

@Composable
fun HandwritingInkCanvas(
    strokes: List<InkStroke>,
    logicalWidthDp: Float,
    logicalHeightDp: Float,
    isDarkPaper: Boolean,
    activeMode: CanvasToolMode,
    activePen: PenToolType,
    activeColorArgb: Long,
    activeWidthDp: Float,
    eraserRadiusDp: Float,
    stylusPreferences: StylusPreferences,
    systemStylusProfile: SystemStylusProfile,
    selectedStrokeIds: Set<String>,
    captureTouchInput: Boolean,
    onCommitStroke: (InkStroke) -> Unit,
    onErasePath: (List<InkPoint>, Float, Boolean) -> Unit,
    onCompleteLasso: (List<InkPoint>) -> Unit,
    onTransformSelected: (dx: Float, dy: Float, scale: Float, angleRad: Float) -> Unit,
    onCommitTransform: () -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onClearSelection: () -> Unit,
    onBarrelButtonUndo: () -> Unit,
    onZoomPanChanged: (Float, Offset) -> Unit = { _, _ -> },
    zoomScale: Float = 1f,
    panOffset: Offset = Offset.Zero,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    var canvasSizePx by remember { mutableStateOf(IntSize.Zero) }
    val bitmapCache = remember { InkBitmapCache() }

    DisposableEffect(Unit) {
        onDispose { bitmapCache.clear() }
    }

    val activePoints = remember { mutableStateListOf<InkPoint>() }
    var activeDrawingTool by remember { mutableStateOf(activePen) }
    var activeToolColor by remember { mutableLongStateOf(activeColorArgb) }
    var activeStrokeWidth by remember { mutableStateOf(activeWidthDp) }
    var lassoPreviewPoints by remember { mutableStateOf<List<InkPoint>>(emptyList()) }
    var eraserCursorLogical by remember { mutableStateOf<Offset?>(null) }
    var lastStylusTimestampMs by remember { mutableLongStateOf(0L) }

    val latestStrokes by rememberUpdatedState(strokes)
    val latestMode by rememberUpdatedState(activeMode)
    val latestPen by rememberUpdatedState(activePen)
    val latestColor by rememberUpdatedState(activeColorArgb)
    val latestWidth by rememberUpdatedState(activeWidthDp)
    val latestEraserRadius by rememberUpdatedState(eraserRadiusDp)
    val latestPrefs by rememberUpdatedState(stylusPreferences)
    val latestSysProfile by rememberUpdatedState(systemStylusProfile)
    val latestSelected by rememberUpdatedState(selectedStrokeIds)
    val latestZoom by rememberUpdatedState(zoomScale)
    val latestPan by rememberUpdatedState(panOffset)

    val selectionBounds: InkBounds? = remember(strokes, selectedStrokeIds) {
        if (selectedStrokeIds.isEmpty()) null
        else InkGeometryOps.boundsOfStrokes(strokes.filter { it.id in selectedStrokeIds })
    }

    fun toLogical(pxOffset: Offset): InkPoint {
        val w = canvasSizePx.width.coerceAtLeast(1).toFloat()
        val h = canvasSizePx.height.coerceAtLeast(1).toFloat()
        return InkPoint(
            x = (pxOffset.x / w) * logicalWidthDp,
            y = (pxOffset.y / h) * logicalHeightDp,
            pressure = 0.5f,
            timestampMs = System.currentTimeMillis()
        )
    }

    fun toPx(logicalX: Float, logicalY: Float): Offset {
        val w = canvasSizePx.width.toFloat()
        val h = canvasSizePx.height.toFloat()
        return Offset(
            x = (logicalX / logicalWidthDp.coerceAtLeast(1f)) * w,
            y = (logicalY / logicalHeightDp.coerceAtLeast(1f)) * h
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSizePx = it }
            .then(
                if (captureTouchInput) {
                    Modifier.pointerInput(logicalWidthDp, logicalHeightDp) {
                        awaitEachGesture {
                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                            val pointerType = firstDown.type
                            val isStylusOrEraser =
                                pointerType == PointerType.Stylus || pointerType == PointerType.Eraser
                            if (isStylusOrEraser) {
                                lastStylusTimestampMs = System.currentTimeMillis()
                            }

                            // Palm rejection & Stylus-Only mode enforcement
                            val now = System.currentTimeMillis()
                            val recentStylusPalmWindow = latestPrefs.palmRejectionEnabled &&
                                pointerType == PointerType.Touch &&
                                (now - lastStylusTimestampMs) < 900L
                            val blockFingerForInk = latestPrefs.stylusOnlyMode && pointerType == PointerType.Touch

                            if (latestMode == CanvasToolMode.PAN_ZOOM || blockFingerForInk) {
                                // Two-finger zoom/pan OR finger navigation in Stylus-Only mode
                                do {
                                    val ev = awaitPointerEvent()
                                    val zoomDelta = ev.calculateZoom()
                                    val panDelta = ev.calculatePan()
                                    if (zoomDelta != 1f || panDelta != Offset.Zero) {
                                        val nextZoom = (latestZoom * zoomDelta).coerceIn(1f, 3.2f)
                                        onZoomPanChanged(nextZoom, latestPan + panDelta)
                                        ev.changes.forEach { it.consume() }
                                    }
                                } while (ev.changes.any { it.pressed })
                                return@awaitEachGesture
                            }

                            if (recentStylusPalmWindow) {
                                // Ignore accidental palm touch right next to stylus stroke
                                return@awaitEachGesture
                            }

                            // Handle stylus barrel button if configured
                            val initialButtons = currentEvent.buttons
                            var effectiveMode = when {
                                pointerType == PointerType.Eraser -> CanvasToolMode.STROKE_ERASER
                                isStylusOrEraser && initialButtons.isSecondaryPressed -> when (latestPrefs.stylusButtonAction) {
                                    StylusButtonAction.SWITCH_TO_ERASER -> CanvasToolMode.STROKE_ERASER
                                    StylusButtonAction.LASSO_SELECT -> CanvasToolMode.LASSO_SELECT
                                    StylusButtonAction.UNDO_LAST -> {
                                        onBarrelButtonUndo()
                                        return@awaitEachGesture
                                    }
                                    StylusButtonAction.NONE -> latestMode
                                }
                                else -> latestMode
                            }

                            val startLogical = toLogical(firstDown.position).copy(
                                pressure = resolvePointPressure(
                                    rawPressure = firstDown.pressure,
                                    isStylus = isStylusOrEraser,
                                    prefs = latestPrefs,
                                    sysProfile = latestSysProfile
                                )
                            )

                            // Check if user tapped inside an active Lasso selection box to drag/move it
                            val curBounds = selectionBounds
                            if (effectiveMode == CanvasToolMode.LASSO_SELECT && curBounds != null &&
                                latestSelected.isNotEmpty() &&
                                startLogical.x in curBounds.left..curBounds.right &&
                                startLogical.y in curBounds.top..curBounds.bottom
                            ) {
                                var prev = startLogical
                                do {
                                    val ev = awaitPointerEvent()
                                    val change = ev.changes.firstOrNull { it.id == firstDown.id } ?: break
                                    val cur = toLogical(change.position)
                                    onTransformSelected(cur.x - prev.x, cur.y - prev.y, 1f, 0f)
                                    prev = cur
                                    change.consume()
                                } while (change.pressed)
                                onCommitTransform()
                                return@awaitEachGesture
                            }

                            // Otherwise, capture stroke / eraser / lasso gesture
                            firstDown.consume()
                            activePoints.clear()
                            activePoints.add(startLogical)
                            activeDrawingTool = latestPen
                            activeToolColor = latestColor
                            activeStrokeWidth = latestWidth

                            val collected = mutableListOf(startLogical)
                            var canceledByMultiTouchPalm = false

                            if (effectiveMode == CanvasToolMode.LASSO_SELECT) {
                                lassoPreviewPoints = listOf(startLogical)
                            } else if (effectiveMode == CanvasToolMode.STROKE_ERASER || effectiveMode == CanvasToolMode.AREA_ERASER) {
                                eraserCursorLogical = Offset(startLogical.x, startLogical.y)
                                onErasePath(
                                    listOf(startLogical),
                                    latestEraserRadius,
                                    effectiveMode == CanvasToolMode.STROKE_ERASER
                                )
                            }

                            do {
                                val ev = awaitPointerEvent()
                                if (latestPrefs.palmRejectionEnabled &&
                                    ev.changes.count { it.pressed } > 1 &&
                                    pointerType == PointerType.Touch
                                ) {
                                    // Multi-finger touch switches out of single-finger ink to prevent palm smudges
                                    canceledByMultiTouchPalm = true
                                    break
                                }
                                val change = ev.changes.firstOrNull { it.id == firstDown.id } ?: break
                                val pt = toLogical(change.position).copy(
                                    pressure = resolvePointPressure(
                                        rawPressure = change.pressure,
                                        isStylus = isStylusOrEraser,
                                        prefs = latestPrefs,
                                        sysProfile = latestSysProfile
                                    )
                                )
                                val prevPt = collected.lastOrNull()
                                if (prevPt == null || hypot(pt.x - prevPt.x, pt.y - prevPt.y) >= 0.8f) {
                                    collected.add(pt)
                                    when (effectiveMode) {
                                        CanvasToolMode.PEN -> activePoints.add(pt)
                                        CanvasToolMode.LASSO_SELECT -> lassoPreviewPoints = collected.toList()
                                        CanvasToolMode.STROKE_ERASER, CanvasToolMode.AREA_ERASER -> {
                                            eraserCursorLogical = Offset(pt.x, pt.y)
                                            onErasePath(
                                                collected.takeLast(2),
                                                latestEraserRadius,
                                                effectiveMode == CanvasToolMode.STROKE_ERASER
                                            )
                                        }
                                        CanvasToolMode.PAN_ZOOM -> Unit
                                    }
                                }
                                change.consume()
                            } while (ev.changes.any { it.id == firstDown.id && it.pressed })

                            eraserCursorLogical = null

                            if (!canceledByMultiTouchPalm) {
                                when (effectiveMode) {
                                    CanvasToolMode.PEN -> {
                                        if (collected.isNotEmpty()) {
                                            val recognized = if (activeDrawingTool == PenToolType.SHAPE_PEN) {
                                                ShapeRecognizer.recognize(collected)
                                            } else {
                                                null
                                            }
                                            onCommitStroke(
                                                InkStroke(
                                                    id = UUID.randomUUID().toString(),
                                                    toolType = activeDrawingTool,
                                                    colorArgb = activeToolColor,
                                                    baseWidthDp = activeStrokeWidth,
                                                    opacity = activeDrawingTool.defaultAlpha,
                                                    points = collected.toList(),
                                                    recognizedShape = recognized
                                                )
                                            )
                                        }
                                    }
                                    CanvasToolMode.LASSO_SELECT -> {
                                        if (collected.size >= 3) {
                                            onCompleteLasso(collected.toList())
                                        } else {
                                            onClearSelection()
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                            activePoints.clear()
                            lassoPreviewPoints = emptyList()
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val widthPx = size.width.roundToInt()
            val heightPx = size.height.roundToInt()
            val scaleX = size.width / logicalWidthDp.coerceAtLeast(1f)
            val scaleY = size.height / logicalHeightDp.coerceAtLeast(1f)

            val cached = bitmapCache.obtainBitmap(
                strokes = latestStrokes,
                selectedIds = latestSelected,
                widthPx = widthPx,
                heightPx = heightPx,
                logicalWidthDp = logicalWidthDp,
                logicalHeightDp = logicalHeightDp,
                density = density,
                isDarkPaper = isDarkPaper
            )

            drawIntoCanvas { composeCanvas ->
                if (cached != null) {
                    val destRect = android.graphics.Rect(0, 0, widthPx, heightPx)
                    composeCanvas.nativeCanvas.drawBitmap(cached, null, destRect, null)
                }

                // Active stroke in progress
                if (activePoints.isNotEmpty()) {
                    val previewStroke = InkStroke(
                        id = "__active__",
                        toolType = activeDrawingTool,
                        colorArgb = activeToolColor,
                        baseWidthDp = activeStrokeWidth,
                        opacity = activeDrawingTool.defaultAlpha,
                        points = activePoints.toList()
                    )
                    InkStrokeRenderer.renderStroke(
                        canvas = composeCanvas.nativeCanvas,
                        stroke = previewStroke,
                        scaleX = scaleX,
                        scaleY = scaleY,
                        density = density,
                        isDarkPaper = isDarkPaper,
                        isSelected = false
                    )
                }
            }

            // Lasso dashed contour preview
            if (lassoPreviewPoints.size >= 2) {
                for (i in 0 until lassoPreviewPoints.lastIndex) {
                    val a = lassoPreviewPoints[i]
                    val b = lassoPreviewPoints[i + 1]
                    drawLine(
                        color = Color(0xFF2563EB),
                        start = Offset(a.x * scaleX, a.y * scaleY),
                        end = Offset(b.x * scaleX, b.y * scaleY),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }

            // Eraser cursor ring
            eraserCursorLogical?.let { pt ->
                drawCircle(
                    color = Color(0xFFEF4444).copy(alpha = 0.28f),
                    radius = eraserRadiusDp * scaleX,
                    center = Offset(pt.x * scaleX, pt.y * scaleY)
                )
                drawCircle(
                    color = Color(0xFFEF4444),
                    radius = eraserRadiusDp * scaleX,
                    center = Offset(pt.x * scaleX, pt.y * scaleY),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx())
                )
            }

            // Selection bounding box outline
            selectionBounds?.let { b ->
                val pad = 8f
                val left = (b.left - pad) * scaleX
                val top = (b.top - pad) * scaleY
                val w = (b.width + pad * 2f) * scaleX
                val h = (b.height + pad * 2f) * scaleY
                drawRect(
                    color = Color(0xFF2563EB),
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(w, h),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 1.6.dp.toPx(),
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                            floatArrayOf(12f, 8f),
                            0f
                        )
                    )
                )
            }
        }

        // Interactive Lasso selection handles & action pill when strokes are selected
        if (captureTouchInput && selectionBounds != null && selectedStrokeIds.isNotEmpty() && canvasSizePx.width > 0) {
            val tl = toPx(selectionBounds.left - 8f, selectionBounds.top - 8f)
            val br = toPx(selectionBounds.right + 8f, selectionBounds.bottom + 8f)
            val tr = toPx(selectionBounds.right + 8f, selectionBounds.top - 8f)
            val centerLogicalX = selectionBounds.centerX
            val centerLogicalY = selectionBounds.centerY

            // Action bar above selection box
            Surface(
                modifier = Modifier.offset {
                    IntOffset(
                        x = tl.x.roundToInt().coerceIn(8, (canvasSizePx.width - 210).coerceAtLeast(8)),
                        y = (tl.y - 46 * density).roundToInt().coerceAtLeast(8)
                    )
                },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedStrokeIds.size} selected",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Duplicate selection",
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onDuplicateSelected() }
                    )
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete selection",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onDeleteSelected() }
                    )
                }
            }

            // Bottom-right Scale Handle
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((br.x - 14 * density).roundToInt(), (br.y - 14 * density).roundToInt())
                    }
                    .size(28.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .border(2.dp, Color.White, CircleShape)
                    .pointerInput(selectedStrokeIds) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            var prevDist = hypot(
                                br.x - toPx(centerLogicalX, centerLogicalY).x,
                                br.y - toPx(centerLogicalX, centerLogicalY).y
                            ).coerceAtLeast(16f)
                            var curPos = br
                            do {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                curPos += ch.position - ch.previousPosition
                                val centerPx = toPx(centerLogicalX, centerLogicalY)
                                val nextDist = hypot(curPos.x - centerPx.x, curPos.y - centerPx.y)
                                    .coerceAtLeast(16f)
                                val ratio = (nextDist / prevDist).coerceIn(0.8f, 1.25f)
                                onTransformSelected(0f, 0f, ratio, 0f)
                                prevDist = nextDist
                                ch.consume()
                            } while (ch.pressed)
                            onCommitTransform()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.OpenInFull,
                    contentDescription = "Scale selection",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }

            // Top-right Rotate Handle
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((tr.x - 14 * density).roundToInt(), (tr.y - 14 * density).roundToInt())
                    }
                    .size(28.dp)
                    .background(MaterialTheme.colorScheme.tertiary, CircleShape)
                    .border(2.dp, Color.White, CircleShape)
                    .pointerInput(selectedStrokeIds) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            val centerPx = toPx(centerLogicalX, centerLogicalY)
                            var curPos = tr
                            var prevAngle = atan2(curPos.y - centerPx.y, curPos.x - centerPx.x)
                            do {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                curPos += ch.position - ch.previousPosition
                                val nextAngle = atan2(curPos.y - centerPx.y, curPos.x - centerPx.x)
                                val deltaAngle = nextAngle - prevAngle
                                onTransformSelected(0f, 0f, 1f, deltaAngle)
                                prevAngle = nextAngle
                                ch.consume()
                            } while (ch.pressed)
                            onCommitTransform()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Rotate selection",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

private fun resolvePointPressure(
    rawPressure: Float,
    isStylus: Boolean,
    prefs: StylusPreferences,
    sysProfile: SystemStylusProfile
): Float {
    if (!prefs.pressureSensitivityEnabled) return 0.55f
    return if (isStylus && sysProfile.supportsHardwarePressure) {
        if (prefs.respectSystemStylusSettings) sysProfile.normalizePressure(rawPressure)
        else rawPressure.coerceIn(0.05f, 1f)
    } else if (rawPressure > 0f && rawPressure < 1f) {
        rawPressure.coerceIn(0.15f, 1f)
    } else {
        0.55f
    }
}
