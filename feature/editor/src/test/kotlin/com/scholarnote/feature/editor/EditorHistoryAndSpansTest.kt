package com.scholarnote.feature.editor

import com.scholarnote.core.model.EquationBlockPayload
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.model.RichSpan
import com.scholarnote.core.model.RichSpanOps
import com.scholarnote.core.model.RichTextBlockPayload
import com.scholarnote.core.model.TableBlockPayload
import com.scholarnote.core.model.TextBlockStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorHistoryAndSpansTest {

    @Test
    fun `RichSpanOps splits overlaps merges adjacent equal styles and toggles cleanly`() {
        val text = "Central Limit Theorem"
        var spans = RichSpanOps.toggleStyleInRange(
            spans = emptyList(),
            textLength = text.length,
            rangeStart = 0,
            rangeEnd = 13
        ) { it.copy(bold = true) }

        assertTrue(RichSpanOps.hasStyleInRange(spans, 0, 7) { it.bold })
        assertFalse(RichSpanOps.hasStyleInRange(spans, 14, 21) { it.bold })

        // Overlap italic over [8, 21)
        spans = RichSpanOps.toggleStyleInRange(spans, text.length, 8, 21) { it.copy(italic = true) }
        assertTrue(RichSpanOps.hasStyleInRange(spans, 8, 13) { it.bold && it.italic })

        // Toggle bold OFF on [0, 7)
        spans = RichSpanOps.toggleStyleInRange(spans, text.length, 0, 7) { it.copy(bold = false) }
        assertFalse(RichSpanOps.hasStyleInRange(spans, 0, 7) { it.bold })
        assertTrue(RichSpanOps.hasStyleInRange(spans, 8, 13) { it.bold })
    }

    @Test
    fun `EditorHistoryStack supports undo redo depth limit and clears redo on new edit`() {
        val stack = EditorHistoryStack(maxEntries = 3)
        val s0 = snapshot("Init")
        val s1 = snapshot("Step 1")
        val s2 = snapshot("Step 2")
        val s3 = snapshot("Step 3")
        val s4 = snapshot("Step 4")

        stack.pushUndoCheckpoint(s0)
        stack.pushUndoCheckpoint(s1)
        stack.pushUndoCheckpoint(s2)
        stack.pushUndoCheckpoint(s3) // s0 evicted because maxEntries = 3

        val afterUndo1 = stack.undo(s4)
        assertEquals("Step 3", afterUndo1?.title)
        assertTrue(stack.canRedo)

        val afterRedo = stack.redo(afterUndo1!!)
        assertEquals("Step 4", afterRedo?.title)

        // New edit after undo ("Step 3" -> "Branch") clears redo branch
        val undone = stack.undo(s4)!!
        stack.pushUndoCheckpoint(undone)
        assertFalse(stack.canRedo)
        assertEquals("Step 3", stack.undo(snapshot("Branch"))?.title)
        assertEquals("Step 2", stack.undo(s3)?.title)
        assertEquals("Step 1", stack.undo(s2)?.title)
        assertNull(stack.undo(s1))
    }

    @Test
    fun `serialization roundtrips rich text table equation and finds in-page matches`() {
        val rich = EditorBlockItem.RichText(
            stableKey = "r1",
            payload = RichTextBlockPayload(
                text = "Gauss-Markov theorem",
                style = TextBlockStyle.HEADING_2,
                spans = listOf(RichSpan(start = 0, end = 5, bold = true))
            )
        )
        val table = EditorBlockItem.Table(
            stableKey = "t1",
            payload = TableBlockPayload(
                headers = listOf("Estimator", "Variance"),
                rows = listOf(listOf("OLS", "Minimal"))
            )
        )
        val eq = EditorBlockItem.Equation(
            stableKey = "e1",
            payload = EquationBlockPayload(latex = "\\hat{\\beta}", caption = "OLS coefficient")
        )

        val roundTrippedTable = EditorSerialization.fromDraft(EditorSerialization.toDraft(table)) as EditorBlockItem.Table
        assertEquals(listOf("OLS", "Minimal"), roundTrippedTable.payload.rows.first())

        val matches = EditorSerialization.countInPageMatches(listOf(rich, table, eq), "OLS")
        assertEquals(listOf("t1", "e1"), matches)
        assertNotNull(EditorSerialization.fromDraft(EditorSerialization.toDraft(rich)))
    }

    private fun snapshot(title: String) = EditorDocumentSnapshot(
        title = title,
        paperTemplate = PaperTemplate.DOTTED,
        backgroundColorArgb = 0xFFFFFFFF,
        blocks = emptyList()
    )
}
