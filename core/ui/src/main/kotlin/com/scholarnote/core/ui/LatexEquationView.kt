package com.scholarnote.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scholarnote.core.science.math.LatexAstParser
import com.scholarnote.core.science.math.LatexNode

/**
 * Offline native Jetpack Compose vector/typographic renderer for [LatexAstParser] AST trees.
 */
@Composable
fun LatexEquationView(
    latex: String,
    inkColor: Color,
    fontSizeSp: Float = 18f,
    modifier: Modifier = Modifier
) {
    val ast = remember(latex) { LatexAstParser.parse(latex) }
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (latex.isBlank()) {
            Text(
                text = "Enter LaTeX formula...",
                color = inkColor.copy(alpha = 0.45f),
                fontSize = (fontSizeSp * 0.85f).sp
            )
        } else {
            RenderLatexNode(
                node = ast,
                inkColor = inkColor,
                fontSize = fontSizeSp.sp
            )
        }
    }
}

@Composable
private fun RenderLatexNode(
    node: LatexNode,
    inkColor: Color,
    fontSize: TextUnit
) {
    val smallerSize = (fontSize.value * 0.76f).coerceAtLeast(10f).sp
    val tinySize = (fontSize.value * 0.65f).coerceAtLeast(9f).sp

    when (node) {
        is LatexNode.Text -> {
            Text(
                text = node.text,
                color = inkColor,
                fontSize = fontSize,
                fontFamily = FontFamily.Serif,
                fontStyle = if (node.italic) FontStyle.Italic else FontStyle.Normal
            )
        }

        is LatexNode.Row -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                node.children.forEach { child ->
                    RenderLatexNode(child, inkColor, fontSize)
                }
            }
        }

        is LatexNode.Fraction -> {
            Column(
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .padding(horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.padding(bottom = 2.dp)) {
                    RenderLatexNode(node.numerator, inkColor, smallerSize)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.4.dp)
                        .background(inkColor)
                )
                Box(modifier = Modifier.padding(top = 2.dp)) {
                    RenderLatexNode(node.denominator, inkColor, smallerSize)
                }
            }
        }

        is LatexNode.Radical -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                node.degree?.let { degreeNode ->
                    Box(modifier = Modifier.padding(bottom = 8.dp)) {
                        RenderLatexNode(degreeNode, inkColor, tinySize)
                    }
                }
                Canvas(
                    modifier = Modifier
                        .width(12.dp)
                        .height((fontSize.value * 1.35f).dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val p = Path().apply {
                        moveTo(0f, h * 0.62f)
                        lineTo(w * 0.35f, h * 0.92f)
                        lineTo(w, h * 0.08f)
                    }
                    drawPath(p, color = inkColor, style = Stroke(width = 1.5.dp.toPx()))
                }
                Column(modifier = Modifier.width(IntrinsicSize.Max)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.4.dp)
                            .background(inkColor)
                    )
                    Box(modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)) {
                        RenderLatexNode(node.body, inkColor, fontSize)
                    }
                }
            }
        }

        is LatexNode.Script -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RenderLatexNode(node.base, inkColor, fontSize)
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    node.superscript?.let { supNode ->
                        Box(modifier = Modifier.padding(bottom = if (node.subscript == null) 8.dp else 0.dp)) {
                            RenderLatexNode(supNode, inkColor, tinySize)
                        }
                    }
                    node.subscript?.let { subNode ->
                        Box(modifier = Modifier.padding(top = if (node.superscript == null) 8.dp else 0.dp)) {
                            RenderLatexNode(subNode, inkColor, tinySize)
                        }
                    }
                }
            }
        }

        is LatexNode.BigOperator -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 3.dp)
            ) {
                node.upper?.let { upper ->
                    RenderLatexNode(upper, inkColor, tinySize)
                }
                Text(
                    text = node.symbol,
                    color = inkColor,
                    fontSize = (fontSize.value * 1.25f).sp,
                    fontFamily = FontFamily.Serif
                )
                node.lower?.let { lower ->
                    RenderLatexNode(lower, inkColor, tinySize)
                }
            }
        }

        is LatexNode.Accent -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = node.accentMark,
                    color = inkColor,
                    fontSize = tinySize,
                    lineHeight = tinySize,
                    fontWeight = FontWeight.Bold
                )
                RenderLatexNode(node.body, inkColor, fontSize)
            }
        }

        is LatexNode.Matrix -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = 3.dp)
            ) {
                MatrixBracket(left = true, delim = node.leftDelim, color = inkColor)
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    node.cells.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { cell ->
                                RenderLatexNode(cell, inkColor, smallerSize)
                            }
                        }
                    }
                }
                MatrixBracket(left = false, delim = node.rightDelim, color = inkColor)
            }
        }
    }
}

@Composable
private fun MatrixBracket(
    left: Boolean,
    delim: String,
    color: Color
) {
    Canvas(
        modifier = Modifier
            .width(6.dp)
            .fillMaxHeight()
    ) {
        val w = size.width
        val h = size.height
        val stroke = 1.5.dp.toPx()
        if (delim == "|") {
            val x = w * 0.5f
            drawLine(color, Offset(x, 0f), Offset(x, h), stroke)
        } else {
            val path = Path().apply {
                if (left) {
                    moveTo(w, 0f)
                    lineTo(w * 0.25f, 0f)
                    lineTo(w * 0.25f, h)
                    lineTo(w, h)
                } else {
                    moveTo(0f, 0f)
                    lineTo(w * 0.75f, 0f)
                    lineTo(w * 0.75f, h)
                    lineTo(0f, h)
                }
            }
            drawPath(path, color = color, style = Stroke(width = stroke))
        }
    }
}
