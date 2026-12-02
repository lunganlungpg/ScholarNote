package com.scholarnote.feature.editor

import com.scholarnote.core.model.AttachmentBlockPayload
import com.scholarnote.core.model.ChecklistEntry
import com.scholarnote.core.model.ContentBlock
import com.scholarnote.core.model.ContentBlockDraft
import com.scholarnote.core.model.ContentBlockType
import com.scholarnote.core.model.EquationBlockPayload
import com.scholarnote.core.model.GraphBlockPayload
import com.scholarnote.core.model.HandwritingBlockPayload
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.model.RichTextBlockPayload
import com.scholarnote.core.model.TableBlockPayload
import com.scholarnote.core.model.TextBlockStyle
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed interface EditorBlockItem {
    val stableKey: String
    val blockType: ContentBlockType

    data class RichText(
        override val stableKey: String,
        val payload: RichTextBlockPayload
    ) : EditorBlockItem {
        override val blockType: ContentBlockType = ContentBlockType.RICH_TEXT
    }

    data class Table(
        override val stableKey: String,
        val payload: TableBlockPayload
    ) : EditorBlockItem {
        override val blockType: ContentBlockType = ContentBlockType.TABLE
    }

    data class Equation(
        override val stableKey: String,
        val payload: EquationBlockPayload
    ) : EditorBlockItem {
        override val blockType: ContentBlockType = ContentBlockType.EQUATION
    }

    data class Attachment(
        override val stableKey: String,
        override val blockType: ContentBlockType,
        val payload: AttachmentBlockPayload
    ) : EditorBlockItem

    data class Handwriting(
        override val stableKey: String,
        override val blockType: ContentBlockType = ContentBlockType.HANDWRITING,
        val payload: HandwritingBlockPayload
    ) : EditorBlockItem

    data class Graph(
        override val stableKey: String,
        val payload: GraphBlockPayload
    ) : EditorBlockItem {
        override val blockType: ContentBlockType = ContentBlockType.GRAPH
    }
}

const val PAGE_INK_OVERLAY_KEY = "__page_ink_overlay__"

data class EditorDocumentSnapshot(
    val title: String,
    val paperTemplate: PaperTemplate,
    val backgroundColorArgb: Long,
    val blocks: List<EditorBlockItem>
)

class EditorHistoryStack(private val maxEntries: Int = 50) {
    private val undoStack = ArrayDeque<EditorDocumentSnapshot>()
    private val redoStack = ArrayDeque<EditorDocumentSnapshot>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun pushUndoCheckpoint(previousState: EditorDocumentSnapshot) {
        if (undoStack.lastOrNull() == previousState) return
        if (undoStack.size >= maxEntries) {
            undoStack.removeFirst()
        }
        undoStack.addLast(previousState)
        redoStack.clear()
    }

    fun undo(currentState: EditorDocumentSnapshot): EditorDocumentSnapshot? {
        if (undoStack.isEmpty()) return null
        val target = undoStack.removeLast()
        if (redoStack.size >= maxEntries) {
            redoStack.removeFirst()
        }
        redoStack.addLast(currentState)
        return target
    }

    fun redo(currentState: EditorDocumentSnapshot): EditorDocumentSnapshot? {
        if (redoStack.isEmpty()) return null
        val target = redoStack.removeLast()
        if (undoStack.size >= maxEntries) {
            undoStack.removeFirst()
        }
        undoStack.addLast(currentState)
        return target
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }
}

object EditorSerialization {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun fromContentBlock(block: ContentBlock): EditorBlockItem =
        fromDraft(
            ContentBlockDraft(
                stableKey = block.stableKey,
                blockType = block.blockType,
                payloadJson = block.payloadJson,
                plainText = block.plainText
            )
        )

    fun fromDraft(draft: ContentBlockDraft): EditorBlockItem {
        return when (draft.blockType) {
            ContentBlockType.TABLE -> {
                val decoded = runCatching {
                    json.decodeFromString<TableBlockPayload>(draft.payloadJson)
                }.getOrNull() ?: TableBlockPayload()
                EditorBlockItem.Table(stableKey = draft.stableKey, payload = decoded)
            }
            ContentBlockType.EQUATION -> {
                val decoded = runCatching {
                    json.decodeFromString<EquationBlockPayload>(draft.payloadJson)
                }.getOrNull() ?: EquationBlockPayload(latex = draft.plainText)
                EditorBlockItem.Equation(stableKey = draft.stableKey, payload = decoded)
            }
            ContentBlockType.IMAGE, ContentBlockType.ATTACHMENT -> {
                val decoded = runCatching {
                    json.decodeFromString<AttachmentBlockPayload>(draft.payloadJson)
                }.getOrNull() ?: AttachmentBlockPayload(displayName = draft.plainText)
                EditorBlockItem.Attachment(
                    stableKey = draft.stableKey,
                    blockType = draft.blockType,
                    payload = decoded
                )
            }
            ContentBlockType.HANDWRITING, ContentBlockType.DRAWING -> {
                val decoded = runCatching {
                    json.decodeFromString<HandwritingBlockPayload>(draft.payloadJson)
                }.getOrNull() ?: HandwritingBlockPayload(
                    isPageOverlay = draft.stableKey == PAGE_INK_OVERLAY_KEY
                )
                EditorBlockItem.Handwriting(
                    stableKey = draft.stableKey,
                    blockType = draft.blockType,
                    payload = decoded
                )
            }
            ContentBlockType.GRAPH -> {
                val decoded = runCatching {
                    json.decodeFromString<GraphBlockPayload>(draft.payloadJson)
                }.getOrNull() ?: GraphBlockPayload(title = draft.plainText)
                EditorBlockItem.Graph(stableKey = draft.stableKey, payload = decoded)
            }
            else -> {
                val decoded = runCatching {
                    json.decodeFromString<RichTextBlockPayload>(draft.payloadJson)
                }.getOrNull() ?: RichTextBlockPayload(text = draft.plainText)
                EditorBlockItem.RichText(stableKey = draft.stableKey, payload = decoded)
            }
        }
    }

    fun toDraft(item: EditorBlockItem): ContentBlockDraft {
        return when (item) {
            is EditorBlockItem.RichText -> {
                val plain = extractPlainText(item.payload)
                ContentBlockDraft(
                    stableKey = item.stableKey,
                    blockType = ContentBlockType.RICH_TEXT,
                    payloadJson = json.encodeToString(item.payload),
                    plainText = plain
                )
            }
            is EditorBlockItem.Table -> {
                val plain = buildString {
                    append(item.payload.headers.joinToString(" | "))
                    item.payload.rows.forEach { row ->
                        append('\n')
                        append(row.joinToString(" | "))
                    }
                }
                ContentBlockDraft(
                    stableKey = item.stableKey,
                    blockType = ContentBlockType.TABLE,
                    payloadJson = json.encodeToString(item.payload),
                    plainText = plain.trim()
                )
            }
            is EditorBlockItem.Equation -> {
                val plain = listOf(item.payload.latex, item.payload.caption)
                    .filter { it.isNotBlank() }
                    .joinToString(" — ")
                ContentBlockDraft(
                    stableKey = item.stableKey,
                    blockType = ContentBlockType.EQUATION,
                    payloadJson = json.encodeToString(item.payload),
                    plainText = plain.trim()
                )
            }
            is EditorBlockItem.Attachment -> {
                val plain = listOf(item.payload.displayName, item.payload.caption)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                ContentBlockDraft(
                    stableKey = item.stableKey,
                    blockType = item.blockType,
                    payloadJson = json.encodeToString(item.payload),
                    plainText = plain.trim()
                )
            }
            is EditorBlockItem.Handwriting -> {
                val strokeCount = item.payload.strokes.size
                val label = if (item.payload.isPageOverlay) {
                    if (strokeCount == 0) "" else "Page ink ($strokeCount strokes)"
                } else {
                    "Handwriting sketch ($strokeCount strokes)"
                }
                ContentBlockDraft(
                    stableKey = item.stableKey,
                    blockType = item.blockType,
                    payloadJson = json.encodeToString(item.payload),
                    plainText = label
                )
            }
            is EditorBlockItem.Graph -> {
                ContentBlockDraft(
                    stableKey = item.stableKey,
                    blockType = ContentBlockType.GRAPH,
                    payloadJson = json.encodeToString(item.payload),
                    plainText = "${item.payload.title} ${item.payload.expression}".trim()
                )
            }
        }
    }

    fun extractPlainText(payload: RichTextBlockPayload): String {
        if (payload.style == TextBlockStyle.CHECKLIST && payload.checklistItems.isNotEmpty()) {
            return payload.checklistItems.joinToString("\n") { item ->
                val mark = if (item.checked) "[x]" else "[ ]"
                "$mark ${item.text}"
            }.trim()
        }
        return payload.text.trim()
    }

    fun countInPageMatches(blocks: List<EditorBlockItem>, query: String): List<String> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return blocks.mapNotNull { block ->
            val searchable = when (block) {
                is EditorBlockItem.RichText -> extractPlainText(block.payload)
                is EditorBlockItem.Table -> (block.payload.headers + block.payload.rows.flatten())
                    .joinToString(" ")
                is EditorBlockItem.Equation -> "${block.payload.latex} ${block.payload.caption}"
                is EditorBlockItem.Attachment -> "${block.payload.displayName} ${block.payload.caption}"
                is EditorBlockItem.Handwriting -> if (block.payload.strokes.isNotEmpty()) "handwriting ink" else ""
                is EditorBlockItem.Graph -> "${block.payload.title} ${block.payload.expression}"
            }
            if (searchable.contains(q, ignoreCase = true)) block.stableKey else null
        }
    }

    fun newChecklistEntry(text: String = ""): ChecklistEntry = ChecklistEntry(
        id = java.util.UUID.randomUUID().toString(),
        text = text,
        checked = false
    )

    fun exportToMarkdown(title: String, blocks: List<EditorBlockItem>): String = buildString {
        appendLine("# ${title.ifBlank { "Untitled Page" }}")
        appendLine()
        blocks.forEach { block ->
            when (block) {
                is EditorBlockItem.RichText -> {
                    val p = block.payload
                    when (p.style) {
                        TextBlockStyle.HEADING_1 -> appendLine("# ${p.text}")
                        TextBlockStyle.HEADING_2 -> appendLine("## ${p.text}")
                        TextBlockStyle.HEADING_3 -> appendLine("### ${p.text}")
                        TextBlockStyle.BULLET_LIST -> p.text.lines().forEach { appendLine("- $it") }
                        TextBlockStyle.NUMBERED_LIST -> appendLine("1. ${p.text}")
                        TextBlockStyle.CHECKLIST -> p.checklistItems.forEach { item ->
                            appendLine("- [${if (item.checked) "x" else " "}] ${item.text}")
                        }
                        TextBlockStyle.TEXT_BOX -> appendLine("> ${p.text}")
                        TextBlockStyle.BODY -> appendLine(p.text)
                    }
                    p.hyperlinkUrl?.takeIf { it.isNotBlank() }?.let { appendLine("Link: <$it>") }
                    appendLine()
                }
                is EditorBlockItem.Table -> {
                    appendLine("| ${block.payload.headers.joinToString(" | ")} |")
                    appendLine("| ${block.payload.headers.joinToString(" | ") { "---" }} |")
                    block.payload.rows.forEach { r -> appendLine("| ${r.joinToString(" | ")} |") }
                    appendLine()
                }
                is EditorBlockItem.Equation -> {
                    appendLine("$$")
                    appendLine(block.payload.latex)
                    appendLine("$$")
                    if (block.payload.caption.isNotBlank()) appendLine("*${block.payload.caption}*")
                    appendLine()
                }
                is EditorBlockItem.Graph -> {
                    appendLine("**Graph: ${block.payload.title}** (`${block.payload.expression}`)")
                    appendLine()
                }
                is EditorBlockItem.Handwriting -> {
                    if (block.payload.strokes.isNotEmpty()) {
                        appendLine("_[Handwriting Ink Layer: ${block.payload.strokes.size} strokes]_")
                        appendLine()
                    }
                }
                is EditorBlockItem.Attachment -> {
                    appendLine("[Attachment: ${block.payload.displayName}](${block.payload.relativePath})")
                    appendLine()
                }
            }
        }
    }
}
