package com.scholarnote.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.scholarnote.core.model.GraphBlockPayload
import com.scholarnote.core.model.GraphPlotType
import com.scholarnote.core.science.math.MathExpressionEngine
import com.scholarnote.core.science.stats.StatisticsEngine
import kotlin.math.max
import kotlin.math.min

/**
 * Offline scientific chart renderer supporting Cartesian curves y = f(x),
 * OLS scatter + linear regression plots, and bar/histogram charts.
 */
@Composable
fun ScientificChartView(
    payload: GraphBlockPayload,
    inkColor: Color,
    mutedColor: Color,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.tertiary,
    modifier: Modifier = Modifier
) {
    val curveData = remember(payload.plotType, payload.expression, payload.xMin, payload.xMax) {
        if (payload.plotType == GraphPlotType.FUNCTION_CURVE) {
            runCatching {
                MathExpressionEngine.sampleCurve(
                    input = payload.expression,
                    variable = "x",
                    xMin = payload.xMin,
                    xMax = payload.xMax,
                    samples = 160
                )
            }.getOrElse { emptyList() }
        } else {
            emptyList()
        }
    }

    val regression = remember(payload.plotType, payload.seriesX, payload.seriesY) {
        if (payload.plotType == GraphPlotType.SCATTER_REGRESSION &&
            payload.seriesX.size == payload.seriesY.size &&
            payload.seriesX.size >= 3
        ) {
            runCatching { StatisticsEngine.linearRegression(payload.seriesX, payload.seriesY) }.getOrNull()
        } else {
            null
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = payload.title.ifBlank { payload.plotType.label },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = inkColor
        )
        if (regression != null) {
            Text(
                text = "y = ${MathExpressionEngine.formatNumber(regression.slope)}x + ${
                    MathExpressionEngine.formatNumber(regression.intercept)
                }  •  R² = ${MathExpressionEngine.formatNumber(regression.rSquared)}  •  p = ${
                    MathExpressionEngine.formatNumber(regression.pValue)
                }",
                style = MaterialTheme.typography.labelSmall,
                color = mutedColor
            )
        } else if (payload.plotType == GraphPlotType.FUNCTION_CURVE) {
            Text(
                text = "f(x) = ${payload.expression}   [${payload.xMin}, ${payload.xMax}]",
                style = MaterialTheme.typography.labelSmall,
                color = mutedColor
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .padding(top = 4.dp)
        ) {
            val padL = 42.dp.toPx()
            val padR = 14.dp.toPx()
            val padT = 12.dp.toPx()
            val padB = 26.dp.toPx()
            val plotW = (size.width - padL - padR).coerceAtLeast(20f)
            val plotH = (size.height - padT - padB).coerceAtLeast(20f)

            val labelPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(
                    (mutedColor.alpha * 255).toInt(),
                    (mutedColor.red * 255).toInt(),
                    (mutedColor.green * 255).toInt(),
                    (mutedColor.blue * 255).toInt()
                )
                textSize = 10.dp.toPx()
            }

            // Grid lines
            for (g in 0..4) {
                val gx = padL + plotW * g / 4f
                val gy = padT + plotH * g / 4f
                drawLine(mutedColor.copy(alpha = 0.2f), Offset(gx, padT), Offset(gx, padT + plotH), 1f)
                drawLine(mutedColor.copy(alpha = 0.2f), Offset(padL, gy), Offset(padL + plotW, gy), 1f)
            }

            when (payload.plotType) {
                GraphPlotType.FUNCTION_CURVE -> {
                    val validY = curveData.mapNotNull { it.second }
                    val minX = payload.xMin
                    val maxX = max(payload.xMax, payload.xMin + 1e-4)
                    val minY = (validY.minOrNull() ?: -1.0)
                    val maxY = (validY.maxOrNull() ?: 1.0).let { if (it - minY < 1e-6) minY + 2.0 else it }
                    val ySpan = (maxY - minY) * 1.1
                    val yLo = minY - ySpan * 0.05
                    val yHi = yLo + ySpan

                    fun mapX(x: Double): Float = padL + ((x - minX) / (maxX - minX)).toFloat() * plotW
                    fun mapY(y: Double): Float = padT + plotH - ((y - yLo) / (yHi - yLo)).toFloat() * plotH

                    if (0.0 in yLo..yHi) {
                        val y0 = mapY(0.0)
                        drawLine(mutedColor.copy(alpha = 0.65f), Offset(padL, y0), Offset(padL + plotW, y0), 1.5f)
                    }
                    if (0.0 in minX..maxX) {
                        val x0 = mapX(0.0)
                        drawLine(mutedColor.copy(alpha = 0.65f), Offset(x0, padT), Offset(x0, padT + plotH), 1.5f)
                    }

                    val path = Path()
                    var started = false
                    curveData.forEach { (x, y) ->
                        if (y == null) {
                            started = false
                        } else {
                            val px = mapX(x)
                            val py = mapY(y).coerceIn(padT - 8f, padT + plotH + 8f)
                            if (!started) {
                                path.moveTo(px, py)
                                started = true
                            } else {
                                path.lineTo(px, py)
                            }
                        }
                    }
                    drawPath(path, color = accentColor, style = Stroke(width = 2.4.dp.toPx()))
                    drawContext.canvas.nativeCanvas.apply {
                        drawText(MathExpressionEngine.formatNumber(yHi), 4f, padT + 10f, labelPaint)
                        drawText(MathExpressionEngine.formatNumber(yLo), 4f, padT + plotH, labelPaint)
                        drawText(MathExpressionEngine.formatNumber(minX), padL, size.height - 6f, labelPaint)
                        drawText(MathExpressionEngine.formatNumber(maxX), padL + plotW - 24f, size.height - 6f, labelPaint)
                    }
                }

                GraphPlotType.SCATTER_REGRESSION -> {
                    val count = min(payload.seriesX.size, payload.seriesY.size)
                    if (count > 0) {
                        val xs = payload.seriesX.take(count)
                        val ys = payload.seriesY.take(count)
                        val minX = xs.min()
                        val maxX = xs.max().let { if (it - minX < 1e-6) minX + 1.0 else it }
                        val minY = ys.min()
                        val maxY = ys.max().let { if (it - minY < 1e-6) minY + 1.0 else it }

                        fun mapX(x: Double): Float = padL + ((x - minX) / (maxX - minX)).toFloat() * plotW
                        fun mapY(y: Double): Float = padT + plotH - ((y - minY) / (maxY - minY)).toFloat() * plotH

                        regression?.let { reg ->
                            val yStart = reg.intercept + reg.slope * minX
                            val yEnd = reg.intercept + reg.slope * maxX
                            drawLine(
                                color = secondaryColor,
                                start = Offset(mapX(minX), mapY(yStart)),
                                end = Offset(mapX(maxX), mapY(yEnd)),
                                strokeWidth = 2.2.dp.toPx()
                            )
                        }
                        for (i in 0 until count) {
                            drawCircle(
                                color = accentColor,
                                radius = 4.5.dp.toPx(),
                                center = Offset(mapX(xs[i]), mapY(ys[i]))
                            )
                        }
                        drawContext.canvas.nativeCanvas.apply {
                            drawText(MathExpressionEngine.formatNumber(maxY), 4f, padT + 10f, labelPaint)
                            drawText(MathExpressionEngine.formatNumber(minY), 4f, padT + plotH, labelPaint)
                            drawText(MathExpressionEngine.formatNumber(minX), padL, size.height - 6f, labelPaint)
                            drawText(MathExpressionEngine.formatNumber(maxX), padL + plotW - 24f, size.height - 6f, labelPaint)
                        }
                    }
                }

                GraphPlotType.BAR_CHART -> {
                    val values = payload.seriesY
                    if (values.isNotEmpty()) {
                        val maxV = max(values.max(), 1e-4)
                        val barSlot = plotW / values.size
                        val barW = barSlot * 0.62f
                        values.forEachIndexed { idx, v ->
                            val frac = (v / maxV).toFloat().coerceIn(0f, 1f)
                            val h = plotH * frac
                            val left = padL + idx * barSlot + (barSlot - barW) * 0.5f
                            drawRect(
                                color = accentColor.copy(alpha = 0.85f),
                                topLeft = Offset(left, padT + plotH - h),
                                size = Size(barW, h)
                            )
                            val label = payload.categoryLabels.getOrElse(idx) { "${idx + 1}" }
                            drawContext.canvas.nativeCanvas.drawText(
                                label.take(6),
                                left,
                                size.height - 6f,
                                labelPaint
                            )
                        }
                        drawContext.canvas.nativeCanvas.drawText(
                            MathExpressionEngine.formatNumber(maxV),
                            4f,
                            padT + 10f,
                            labelPaint
                        )
                    }
                }
            }
        }
    }
}
