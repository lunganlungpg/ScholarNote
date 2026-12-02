package com.scholarnote.core.model

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InkGeometryAndShapeTest {

    @Test
    fun `stroke eraser removes hit strokes while area eraser splits intersected segments`() {
        val longLine = InkStroke(
            id = "s1",
            toolType = PenToolType.BALLPOINT,
            baseWidthDp = 3f,
            points = listOf(
                InkPoint(0f, 50f),
                InkPoint(40f, 50f),
                InkPoint(80f, 50f),
                InkPoint(120f, 50f),
                InkPoint(160f, 50f)
            )
        )
        val untouched = InkStroke(
            id = "s2",
            toolType = PenToolType.FOUNTAIN,
            baseWidthDp = 3f,
            points = listOf(InkPoint(0f, 150f), InkPoint(100f, 150f))
        )

        val eraserCut = listOf(InkPoint(80f, 40f), InkPoint(80f, 60f))

        // Area erase splits s1 around x=80 into two surviving pieces + untouched s2
        val afterArea = InkGeometryOps.eraseStrokeSegments(
            strokes = listOf(longLine, untouched),
            eraserPath = eraserCut,
            eraserRadius = 10f
        )
        assertEquals(3, afterArea.size)
        assertTrue(afterArea.any { it.id == "s2" })

        // Whole-stroke erase removes s1 completely while keeping s2
        val afterWhole = InkGeometryOps.eraseWholeStrokes(
            strokes = listOf(longLine, untouched),
            eraserPath = eraserCut,
            eraserRadius = 10f
        )
        assertEquals(listOf("s2"), afterWhole.map { it.id })
    }

    @Test
    fun `lasso selection translates scales and rotates selected strokes cleanly`() {
        val target = InkStroke(
            id = "inside",
            points = listOf(InkPoint(40f, 40f), InkPoint(80f, 80f))
        )
        val outside = InkStroke(
            id = "outside",
            points = listOf(InkPoint(300f, 300f), InkPoint(340f, 340f))
        )
        val polygon = listOf(
            InkPoint(10f, 10f),
            InkPoint(120f, 10f),
            InkPoint(120f, 120f),
            InkPoint(10f, 120f)
        )

        val selected = InkGeometryOps.selectStrokeIdsByLasso(listOf(target, outside), polygon)
        assertEquals(setOf("inside"), selected)

        val moved = InkGeometryOps.translateStrokes(listOf(target, outside), selected, dx = 25f, dy = -10f)
        assertEquals(65f, moved.first().points.first().x, 0.01f)
        assertEquals(300f, moved.last().points.first().x, 0.01f)

        val scaled = InkGeometryOps.scaleStrokes(listOf(target), selected, pivotX = 60f, pivotY = 60f, scaleFactor = 2f)
        assertEquals(20f, scaled.first().points.first().x, 0.01f)
        assertEquals(100f, scaled.first().points.last().x, 0.01f)

        val rotated = InkGeometryOps.rotateStrokes(
            listOf(InkStroke(id = "inside", points = listOf(InkPoint(100f, 50f)))),
            selected,
            pivotX = 50f,
            pivotY = 50f,
            angleRadians = (PI / 2.0).toFloat()
        )
        assertEquals(50f, rotated.first().points.first().x, 0.1f)
        assertEquals(100f, rotated.first().points.first().y, 0.1f)
    }

    @Test
    fun `ShapeRecognizer snaps hand-drawn line circle and rectangle accurately`() {
        val lineRaw = List(10) { idx ->
            InkPoint(x = 20f + idx * 15f, y = 40f + idx * 5f + (if (idx % 2 == 0) 1f else -1f))
        }
        val lineShape = ShapeRecognizer.recognize(lineRaw)
        assertNotNull(lineShape)
        assertEquals(RecognizedShapeType.LINE, lineShape?.type)

        val circleRaw = List(28) { idx ->
            val a = (2.0 * PI * idx / 27.0).toFloat()
            InkPoint(x = 120f + 50f * cos(a), y = 120f + 50f * sin(a))
        }
        val circleShape = ShapeRecognizer.recognize(circleRaw)
        assertNotNull(circleShape)
        assertEquals(RecognizedShapeType.CIRCLE, circleShape?.type)

        val rectRaw = listOf(
            InkPoint(20f, 20f), InkPoint(60f, 20f), InkPoint(120f, 21f), InkPoint(160f, 20f),
            InkPoint(161f, 60f), InkPoint(160f, 100f), InkPoint(159f, 140f),
            InkPoint(120f, 141f), InkPoint(60f, 140f), InkPoint(21f, 140f),
            InkPoint(20f, 100f), InkPoint(20f, 60f), InkPoint(21f, 22f)
        )
        val rectShape = ShapeRecognizer.recognize(rectRaw)
        assertNotNull(rectShape)
        assertEquals(RecognizedShapeType.RECTANGLE, rectShape?.type)
    }

    @Test
    fun `SystemStylusProfile normalizes hardware pressure range into 0_05 to 1_0`() {
        val profile = SystemStylusProfile(
            connectedStylusNames = listOf("Samsung S Pen"),
            supportsHardwarePressure = true,
            pressureMin = 0.1f,
            pressureMax = 0.9f
        )
        assertTrue(profile.hasActiveStylusHardware)
        assertEquals(0.05f, profile.normalizePressure(0.1f), 0.001f)
        assertEquals(0.5f, profile.normalizePressure(0.5f), 0.001f)
        assertEquals(1.0f, profile.normalizePressure(0.95f), 0.001f)
    }
}
