package com.scholarnote.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ParagraphAlignment(val label: String) {
    START("Left"),
    CENTER("Center"),
    END("Right")
}

@Serializable
enum class TextBlockStyle(val label: String, val fontScale: Float) {
    BODY("Body", 1.0f),
    HEADING_1("H1", 1.5f),
    HEADING_2("H2", 1.28f),
    HEADING_3("H3", 1.14f),
    BULLET_LIST("Bullets", 1.0f),
    NUMBERED_LIST("Numbered", 1.0f),
    CHECKLIST("Checklist", 1.0f),
    TEXT_BOX("Callout", 1.0f)
}

@Serializable
data class RichSpan(
    val start: Int,
    val end: Int,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val highlightArgb: Long? = null,
    val textColorArgb: Long? = null,
    val hyperlink: String? = null
) {
    val isEmptyFormatting: Boolean
        get() = !bold && !italic && !underline && !strikethrough &&
            highlightArgb == null && textColorArgb == null && hyperlink.isNullOrBlank()
}

@Serializable
data class ChecklistEntry(
    val id: String,
    val text: String,
    val checked: Boolean = false
)

@Serializable
data class RichTextBlockPayload(
    val text: String = "",
    val style: TextBlockStyle = TextBlockStyle.BODY,
    val alignment: ParagraphAlignment = ParagraphAlignment.START,
    val fontSizeSp: Float = 16f,
    val spans: List<RichSpan> = emptyList(),
    val checklistItems: List<ChecklistEntry> = emptyList(),
    val hyperlinkUrl: String? = null,
    val boxTintArgb: Long? = null
)

@Serializable
data class TableBlockPayload(
    val headers: List<String> = listOf("Parameter", "Value"),
    val rows: List<List<String>> = listOf(listOf("", ""))
)

@Serializable
data class EquationBlockPayload(
    val latex: String = "",
    val caption: String = ""
)

@Serializable
enum class GraphPlotType(val label: String) {
    FUNCTION_CURVE("Function y = f(x)"),
    SCATTER_REGRESSION("Scatter + OLS"),
    BAR_CHART("Bar / Histogram")
}

@Serializable
data class GraphBlockPayload(
    val title: String = "Function Plot",
    val plotType: GraphPlotType = GraphPlotType.FUNCTION_CURVE,
    val expression: String = "sin(x) + 0.2*x^2",
    val xMin: Double = -5.0,
    val xMax: Double = 5.0,
    val seriesX: List<Double> = listOf(1.0, 2.0, 3.0, 4.0, 5.0),
    val seriesY: List<Double> = listOf(2.1, 3.9, 6.2, 7.8, 10.1),
    val categoryLabels: List<String> = listOf("T1", "T2", "T3", "T4")
)

@Serializable
data class AttachmentBlockPayload(
    val relativePath: String = "",
    val displayName: String = "",
    val mimeType: String = "",
    val caption: String = ""
)

@Serializable
data class ContentBlockDraft(
    val stableKey: String,
    val blockType: ContentBlockType,
    val payloadJson: String,
    val plainText: String
)

@Serializable
data class PageDraftSnapshot(
    val pageId: Long,
    val title: String,
    val paperTemplateName: String,
    val backgroundColorArgb: Long,
    val savedAtEpochMs: Long,
    val blocks: List<ContentBlockDraft>
)

enum class SaveStatus(val label: String) {
    SAVED("Saved"),
    UNSAVED_CHANGES("Editing"),
    SAVING("Saving..."),
    RECOVERED_DRAFT("Recovered Draft")
}

object PageTintPalette {
    val presets: List<Pair<String, Long>> = listOf(
        "Crisp White" to 0xFFFFFFFF,
        "Warm Paper" to 0xFFFAF5EA,
        "Soft Ivory" to 0xFFF7F4EC,
        "Mist Blue" to 0xFFF3F6FA,
        "Midnight Slate" to 0xFF191D24
    )
}

object RichTextHighlightPalette {
    val presets: List<Pair<String, Long>> = listOf(
        "Sun Yellow" to 0x66FDE047,
        "Mint" to 0x6686EFAC,
        "Rose" to 0x66FDA4AF,
        "Sky" to 0x6693C5FD
    )
}

object RichTextColorPalette {
    val presets: List<Pair<String, Long>> = listOf(
        "Ink Black" to 0xFF151922,
        "Oxford Navy" to 0xFF1D3557,
        "Crimson" to 0xFF9B2C2C,
        "Botanical" to 0xFF2D6A4F,
        "Muted Slate" to 0xFF5D6675
    )
}

/**
 * Pure domain helpers for range-based rich-text spans (toggle bold/italic/underline/strike/color/highlight).
 */
object RichSpanOps {

    fun toggleStyleInRange(
        spans: List<RichSpan>,
        textLength: Int,
        rangeStart: Int,
        rangeEnd: Int,
        transform: (RichSpan) -> RichSpan
    ): List<RichSpan> {
        if (textLength <= 0) return emptyList()
        val s = rangeStart.coerceIn(0, textLength)
        val e = rangeEnd.coerceIn(0, textLength)
        if (s >= e) return normalize(spans, textLength)

        val boundaries = sortedSetOf(0, textLength, s, e)
        spans.forEach { span ->
            val cs = span.start.coerceIn(0, textLength)
            val ce = span.end.coerceIn(0, textLength)
            if (cs < ce) {
                boundaries.add(cs)
                boundaries.add(ce)
            }
        }

        val points = boundaries.toList()
        val result = mutableListOf<RichSpan>()
        for (i in 0 until points.lastIndex) {
            val segStart = points[i]
            val segEnd = points[i + 1]
            if (segStart >= segEnd) continue

            val mergedBase = mergeAtSegment(spans, segStart, segEnd)
            val updated = if (segStart >= s && segEnd <= e) {
                transform(mergedBase)
            } else {
                mergedBase
            }
            if (!updated.isEmptyFormatting) {
                result.add(updated.copy(start = segStart, end = segEnd))
            }
        }
        return normalize(result, textLength)
    }

    fun normalize(spans: List<RichSpan>, textLength: Int): List<RichSpan> {
        if (textLength <= 0 || spans.isEmpty()) return emptyList()
        val points = sortedSetOf<Int>()
        spans.forEach { span ->
            val s = span.start.coerceIn(0, textLength)
            val e = span.end.coerceIn(0, textLength)
            if (s < e && !span.isEmptyFormatting) {
                points.add(s)
                points.add(e)
            }
        }
        if (points.size < 2) return emptyList()
        val pts = points.toList()
        val merged = mutableListOf<RichSpan>()
        for (i in 0 until pts.lastIndex) {
            val a = pts[i]
            val b = pts[i + 1]
            val seg = mergeAtSegment(spans, a, b)
            if (!seg.isEmptyFormatting) {
                val prev = merged.lastOrNull()
                if (prev != null && prev.end == a && sameStyle(prev, seg)) {
                    merged[merged.lastIndex] = prev.copy(end = b)
                } else {
                    merged.add(seg.copy(start = a, end = b))
                }
            }
        }
        return merged
    }

    fun hasStyleInRange(
        spans: List<RichSpan>,
        rangeStart: Int,
        rangeEnd: Int,
        predicate: (RichSpan) -> Boolean
    ): Boolean {
        val s = minOf(rangeStart, rangeEnd)
        val e = maxOf(rangeStart, rangeEnd)
        if (s >= e) return false
        return spans.any { span ->
            span.end > s && span.start < e && predicate(span)
        }
    }

    private fun mergeAtSegment(spans: List<RichSpan>, start: Int, end: Int): RichSpan {
        var acc = RichSpan(start = start, end = end)
        spans.forEach { span ->
            if (span.start <= start && span.end >= end) {
                acc = acc.copy(
                    bold = acc.bold || span.bold,
                    italic = acc.italic || span.italic,
                    underline = acc.underline || span.underline,
                    strikethrough = acc.strikethrough || span.strikethrough,
                    highlightArgb = span.highlightArgb ?: acc.highlightArgb,
                    textColorArgb = span.textColorArgb ?: acc.textColorArgb,
                    hyperlink = span.hyperlink ?: acc.hyperlink
                )
            }
        }
        return acc
    }

    private fun sameStyle(a: RichSpan, b: RichSpan): Boolean =
        a.bold == b.bold &&
            a.italic == b.italic &&
            a.underline == b.underline &&
            a.strikethrough == b.strikethrough &&
            a.highlightArgb == b.highlightArgb &&
            a.textColorArgb == b.textColorArgb &&
            a.hyperlink == b.hyperlink
}
