package com.scholarnote.core.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class InkBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(1f)
    val height: Float get() = (bottom - top).coerceAtLeast(1f)
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f

    fun expand(padding: Float): InkBounds = InkBounds(
        left = left - padding,
        top = top - padding,
        right = right + padding,
        bottom = bottom + padding
    )
}

object InkGeometryOps {

    fun strokePoints(stroke: InkStroke): List<InkPoint> =
        stroke.recognizedShape?.points?.takeIf { it.size >= 2 } ?: stroke.points

    fun boundsOfStroke(stroke: InkStroke): InkBounds? = boundsOfPoints(strokePoints(stroke))

    fun boundsOfStrokes(strokes: List<InkStroke>): InkBounds? {
        if (strokes.isEmpty()) return null
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var any = false
        strokes.forEach { stroke ->
            strokePoints(stroke).forEach { pt ->
                any = true
                if (pt.x < minX) minX = pt.x
                if (pt.y < minY) minY = pt.y
                if (pt.x > maxX) maxX = pt.x
                if (pt.y > maxY) maxY = pt.y
            }
        }
        return if (any) InkBounds(minX, minY, maxX, maxY) else null
    }

    fun boundsOfPoints(points: List<InkPoint>): InkBounds? {
        if (points.isEmpty()) return null
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        points.forEach { pt ->
            if (pt.x < minX) minX = pt.x
            if (pt.y < minY) minY = pt.y
            if (pt.x > maxX) maxX = pt.x
            if (pt.y > maxY) maxY = pt.y
        }
        return InkBounds(minX, minY, maxX, maxY)
    }

    fun eraseWholeStrokes(
        strokes: List<InkStroke>,
        eraserPath: List<InkPoint>,
        eraserRadius: Float
    ): List<InkStroke> {
        if (strokes.isEmpty() || eraserPath.isEmpty()) return strokes
        return strokes.filterNot { stroke ->
            strokeIntersectsPath(strokePoints(stroke), eraserPath, eraserRadius + stroke.baseWidthDp * 0.45f)
        }
    }

    fun eraseStrokeSegments(
        strokes: List<InkStroke>,
        eraserPath: List<InkPoint>,
        eraserRadius: Float
    ): List<InkStroke> {
        if (strokes.isEmpty() || eraserPath.isEmpty()) return strokes
        val output = mutableListOf<InkStroke>()
        strokes.forEach { stroke ->
            val pts = strokePoints(stroke)
            if (pts.isEmpty()) return@forEach
            val hitRadius = eraserRadius + stroke.baseWidthDp * 0.4f
            if (!strokeIntersectsPath(pts, eraserPath, hitRadius)) {
                output.add(stroke)
                return@forEach
            }
            if (pts.size == 1) return@forEach

            // Split continuous spans outside the eraser path into fresh sub-strokes
            val sampledPts = densifyLongSegments(pts, maxStep = 6f)
            val subChunks = mutableListOf<MutableList<InkPoint>>()
            var currentChunk = mutableListOf<InkPoint>()
            sampledPts.forEachIndexed { idx, pt ->
                val pointHit = pointNearPath(pt, eraserPath, hitRadius)
                if (pointHit) {
                    if (currentChunk.size >= 2) {
                        subChunks.add(currentChunk)
                    }
                    currentChunk = mutableListOf()
                } else {
                    val gapCrossed = idx > 0 &&
                        currentChunk.isNotEmpty() &&
                        segmentIntersectsPath(sampledPts[idx - 1], pt, eraserPath, hitRadius)
                    if (gapCrossed) {
                        if (currentChunk.size >= 2) {
                            subChunks.add(currentChunk)
                        }
                        currentChunk = mutableListOf(pt)
                    } else {
                        currentChunk.add(pt)
                    }
                }
            }
            if (currentChunk.size >= 2) {
                subChunks.add(currentChunk)
            }
            subChunks.forEachIndexed { chunkIdx, chunk ->
                val newId = if (chunkIdx == 0) stroke.id else "${stroke.id}_seg_$chunkIdx"
                output.add(
                    stroke.copy(
                        id = newId,
                        points = chunk,
                        recognizedShape = null
                    )
                )
            }
        }
        return output
    }

    fun selectStrokeIdsByLasso(
        strokes: List<InkStroke>,
        lassoPolygon: List<InkPoint>
    ): Set<String> {
        if (lassoPolygon.size < 3 || strokes.isEmpty()) return emptySet()
        val lassoBounds = boundsOfPoints(lassoPolygon) ?: return emptySet()
        val selected = linkedSetOf<String>()
        strokes.forEach { stroke ->
            val pts = strokePoints(stroke)
            if (pts.isEmpty()) return@forEach
            val b = boundsOfPoints(pts) ?: return@forEach
            if (b.right < lassoBounds.left || b.left > lassoBounds.right ||
                b.bottom < lassoBounds.top || b.top > lassoBounds.bottom
            ) {
                return@forEach
            }
            val hitPoints = pts.count { isPointInPolygon(it, lassoPolygon) }
            if (hitPoints > 0 && (hitPoints * 2 >= pts.size || isPointInPolygon(
                    InkPoint(b.centerX, b.centerY),
                    lassoPolygon
                ))
            ) {
                selected.add(stroke.id)
            }
        }
        return selected
    }

    fun translateStrokes(
        strokes: List<InkStroke>,
        selectedIds: Set<String>,
        dx: Float,
        dy: Float
    ): List<InkStroke> {
        if (selectedIds.isEmpty() || (abs(dx) < 0.001f && abs(dy) < 0.001f)) return strokes
        return transformSelectedStrokes(strokes, selectedIds) { pt ->
            pt.copy(x = pt.x + dx, y = pt.y + dy)
        }
    }

    fun scaleStrokes(
        strokes: List<InkStroke>,
        selectedIds: Set<String>,
        pivotX: Float,
        pivotY: Float,
        scaleFactor: Float
    ): List<InkStroke> {
        if (selectedIds.isEmpty() || abs(scaleFactor - 1f) < 0.001f) return strokes
        val safeScale = scaleFactor.coerceIn(0.25f, 4.0f)
        return transformSelectedStrokes(strokes, selectedIds) { pt ->
            pt.copy(
                x = pivotX + (pt.x - pivotX) * safeScale,
                y = pivotY + (pt.y - pivotY) * safeScale
            )
        }
    }

    fun rotateStrokes(
        strokes: List<InkStroke>,
        selectedIds: Set<String>,
        pivotX: Float,
        pivotY: Float,
        angleRadians: Float
    ): List<InkStroke> {
        if (selectedIds.isEmpty() || abs(angleRadians) < 0.0005f) return strokes
        val cosA = cos(angleRadians)
        val sinA = sin(angleRadians)
        return transformSelectedStrokes(strokes, selectedIds) { pt ->
            val rx = pt.x - pivotX
            val ry = pt.y - pivotY
            pt.copy(
                x = pivotX + rx * cosA - ry * sinA,
                y = pivotY + rx * sinA + ry * cosA
            )
        }
    }

    private inline fun transformSelectedStrokes(
        strokes: List<InkStroke>,
        selectedIds: Set<String>,
        crossinline pointTransform: (InkPoint) -> InkPoint
    ): List<InkStroke> = strokes.map { stroke ->
        if (stroke.id !in selectedIds) {
            stroke
        } else {
            stroke.copy(
                points = stroke.points.map { pointTransform(it) },
                recognizedShape = stroke.recognizedShape?.let { shape ->
                    shape.copy(points = shape.points.map { pointTransform(it) })
                }
            )
        }
    }

    fun isPointInPolygon(pt: InkPoint, polygon: List<InkPoint>): Boolean {
        if (polygon.size < 3) return false
        var inside = false
        var j = polygon.lastIndex
        for (i in polygon.indices) {
            val xi = polygon[i].x
            val yi = polygon[i].y
            val xj = polygon[j].x
            val yj = polygon[j].y
            val intersect = ((yi > pt.y) != (yj > pt.y)) &&
                (pt.x < (xj - xi) * (pt.y - yi) / ((yj - yi).takeIf { abs(it) > 1e-6f } ?: 1e-6f) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }

    private fun densifyLongSegments(points: List<InkPoint>, maxStep: Float): List<InkPoint> {
        if (points.size < 2) return points
        val out = mutableListOf<InkPoint>()
        for (i in 0 until points.lastIndex) {
            val a = points[i]
            val b = points[i + 1]
            out.add(a)
            val dist = hypot(b.x - a.x, b.y - a.y)
            if (dist > maxStep) {
                val steps = (dist / maxStep).toInt().coerceIn(2, 64)
                for (s in 1 until steps) {
                    val t = s.toFloat() / steps
                    out.add(
                        InkPoint(
                            x = a.x + (b.x - a.x) * t,
                            y = a.y + (b.y - a.y) * t,
                            pressure = a.pressure + (b.pressure - a.pressure) * t,
                            tilt = a.tilt,
                            timestampMs = a.timestampMs
                        )
                    )
                }
            }
        }
        out.add(points.last())
        return out
    }

    private fun strokeIntersectsPath(
        points: List<InkPoint>,
        path: List<InkPoint>,
        radius: Float
    ): Boolean {
        if (points.size == 1) return pointNearPath(points.first(), path, radius)
        for (i in 0 until points.lastIndex) {
            if (segmentIntersectsPath(points[i], points[i + 1], path, radius)) return true
        }
        return false
    }

    private fun pointNearPath(pt: InkPoint, path: List<InkPoint>, radius: Float): Boolean {
        if (path.size == 1) {
            return hypot(pt.x - path.first().x, pt.y - path.first().y) <= radius
        }
        for (i in 0 until path.lastIndex) {
            if (pointToSegmentDistance(pt, path[i], path[i + 1]) <= radius) return true
        }
        return false
    }

    private fun segmentIntersectsPath(
        a: InkPoint,
        b: InkPoint,
        path: List<InkPoint>,
        radius: Float
    ): Boolean {
        if (path.size == 1) return pointToSegmentDistance(path.first(), a, b) <= radius
        for (i in 0 until path.lastIndex) {
            val c = path[i]
            val d = path[i + 1]
            if (segmentsIntersect(a, b, c, d)) return true
            if (pointToSegmentDistance(a, c, d) <= radius ||
                pointToSegmentDistance(b, c, d) <= radius ||
                pointToSegmentDistance(c, a, b) <= radius ||
                pointToSegmentDistance(d, a, b) <= radius
            ) {
                return true
            }
        }
        return false
    }

    fun pointToSegmentDistance(p: InkPoint, a: InkPoint, b: InkPoint): Float {
        val abX = b.x - a.x
        val abY = b.y - a.y
        val lenSq = abX * abX + abY * abY
        if (lenSq < 1e-6f) return hypot(p.x - a.x, p.y - a.y)
        val t = (((p.x - a.x) * abX + (p.y - a.y) * abY) / lenSq).coerceIn(0f, 1f)
        val projX = a.x + t * abX
        val projY = a.y + t * abY
        return hypot(p.x - projX, p.y - projY)
    }

    private fun segmentsIntersect(a: InkPoint, b: InkPoint, c: InkPoint, d: InkPoint): Boolean {
        fun ccw(p1: InkPoint, p2: InkPoint, p3: InkPoint): Float =
            (p3.y - p1.y) * (p2.x - p1.x) - (p2.y - p1.y) * (p3.x - p1.x)
        val d1 = ccw(c, d, a)
        val d2 = ccw(c, d, b)
        val d3 = ccw(a, b, c)
        val d4 = ccw(a, b, d)
        return ((d1 > 0 && d2 < 0) || (d1 < 0 && d2 > 0)) &&
            ((d3 > 0 && d4 < 0) || (d3 < 0 && d4 > 0))
    }
}

/**
 * Pure geometric stroke classifier that snaps rough hand-drawn shapes into crisp academic diagrams:
 * straight lines, arrows, rectangles, circles/ellipses, or triangles.
 */
object ShapeRecognizer {

    fun recognize(rawPoints: List<InkPoint>): RecognizedShape? {
        if (rawPoints.size < 4) return null
        val bounds = InkGeometryOps.boundsOfPoints(rawPoints) ?: return null
        val diag = hypot(bounds.width, bounds.height)
        if (diag < 18f) return null

        val first = rawPoints.first()
        val last = rawPoints.last()
        val closureDist = hypot(last.x - first.x, last.y - first.y)
        val totalLen = pathLength(rawPoints)
        if (totalLen < 16f) return null

        // Check straight line first: open path with small perpendicular deviation
        val startEndDist = hypot(last.x - first.x, last.y - first.y)
        if (startEndDist > diag * 0.55f) {
            val maxDeviation = rawPoints.maxOf { pt ->
                InkGeometryOps.pointToSegmentDistance(pt, first, last)
            }
            if (maxDeviation <= max(10f, startEndDist * 0.12f) && totalLen <= startEndDist * 1.28f) {
                return RecognizedShape(
                    type = RecognizedShapeType.LINE,
                    points = listOf(first, last)
                )
            }
        }

        // Check closed contours (Circle vs Triangle vs Rectangle)
        val isClosed = closureDist <= max(28f, diag * 0.28f)
        if (isClosed && rawPoints.size >= 8) {
            val cx = bounds.centerX
            val cy = bounds.centerY
            val rx = bounds.width / 2f
            val ry = bounds.height / 2f

            // Circularity / Ellipticity fit error: normalized distance to ellipse boundary
            val radialErrors = rawPoints.map { pt ->
                val nx = (pt.x - cx) / rx.coerceAtLeast(1f)
                val ny = (pt.y - cy) / ry.coerceAtLeast(1f)
                abs(sqrt(nx * nx + ny * ny) - 1f)
            }
            val meanRadialError = radialErrors.average().toFloat()

            // Corner fit against rectangle perimeter
            val rectErrors = rawPoints.map { pt ->
                val dLeft = abs(pt.x - bounds.left)
                val dRight = abs(pt.x - bounds.right)
                val dTop = abs(pt.y - bounds.top)
                val dBottom = abs(pt.y - bounds.bottom)
                min(min(dLeft, dRight), min(dTop, dBottom)) / diag
            }
            val meanRectError = rectErrors.average().toFloat()

            val cornerCount = countSignificantCorners(rawPoints, diag)

            if (meanRadialError < 0.17f && meanRadialError <= meanRectError * 1.35f) {
                val circlePts = List(37) { idx ->
                    val theta = (2.0 * PI * idx / 36.0).toFloat()
                    InkPoint(
                        x = cx + rx * cos(theta),
                        y = cy + ry * sin(theta),
                        pressure = 0.55f
                    )
                }
                return RecognizedShape(
                    type = RecognizedShapeType.CIRCLE,
                    points = circlePts
                )
            }

            if (cornerCount == 3 && meanRectError > 0.055f) {
                val topPt = rawPoints.minBy { it.y }
                val bottomLeft = rawPoints.minBy { it.x - it.y }
                val bottomRight = rawPoints.maxBy { it.x + it.y }
                return RecognizedShape(
                    type = RecognizedShapeType.TRIANGLE,
                    points = listOf(topPt, bottomRight, bottomLeft, topPt)
                )
            }

            if (meanRectError < 0.14f || cornerCount >= 4) {
                val tl = InkPoint(bounds.left, bounds.top, 0.55f)
                val tr = InkPoint(bounds.right, bounds.top, 0.55f)
                val br = InkPoint(bounds.right, bounds.bottom, 0.55f)
                val bl = InkPoint(bounds.left, bounds.bottom, 0.55f)
                return RecognizedShape(
                    type = RecognizedShapeType.RECTANGLE,
                    points = listOf(tl, tr, br, bl, tl)
                )
            }
        }

        // Open stroke fallback: detect arrow if bend occurs near tip
        if (startEndDist > 24f && totalLen > startEndDist * 1.15f && totalLen < startEndDist * 1.75f) {
            val shaftIdx = (rawPoints.size * 0.72f).toInt().coerceIn(1, rawPoints.lastIndex - 1)
            val tip = rawPoints[shaftIdx]
            val angle = atan2(tip.y - first.y, tip.x - first.x)
            val headLen = (startEndDist * 0.22f).coerceIn(10f, 26f)
            val leftBarb = InkPoint(
                x = tip.x - headLen * cos(angle - 0.55f),
                y = tip.y - headLen * sin(angle - 0.55f)
            )
            val rightBarb = InkPoint(
                x = tip.x - headLen * cos(angle + 0.55f),
                y = tip.y - headLen * sin(angle + 0.55f)
            )
            return RecognizedShape(
                type = RecognizedShapeType.ARROW,
                points = listOf(first, tip, leftBarb, tip, rightBarb)
            )
        }

        return null
    }

    private fun pathLength(points: List<InkPoint>): Float {
        var total = 0f
        for (i in 0 until points.lastIndex) {
            total += hypot(points[i + 1].x - points[i].x, points[i + 1].y - points[i].y)
        }
        return total
    }

    private fun countSignificantCorners(points: List<InkPoint>, diag: Float): Int {
        val step = max(2, points.size / 16)
        val sampled = points.filterIndexed { index, _ -> index % step == 0 }
        if (sampled.size < 4) return 0
        var corners = 0
        var lastCornerIdx = -2
        for (i in 1 until sampled.lastIndex) {
            val a = sampled[i - 1]
            val b = sampled[i]
            val c = sampled[i + 1]
            val ab = hypot(b.x - a.x, b.y - a.y)
            val bc = hypot(c.x - b.x, c.y - b.y)
            if (ab < diag * 0.04f || bc < diag * 0.04f) continue
            val dot = ((b.x - a.x) * (c.x - b.x) + (b.y - a.y) * (c.y - b.y)) / (ab * bc)
            if (dot < 0.62f && i - lastCornerIdx > 1) {
                corners += 1
                lastCornerIdx = i
            }
        }
        return corners
    }
}
