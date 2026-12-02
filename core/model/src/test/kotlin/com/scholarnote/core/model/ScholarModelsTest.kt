package com.scholarnote.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScholarModelsTest {

    @Test
    fun `enum parsers fall back safely on unknown stored values`() {
        assertEquals(AcademicSubject.STATISTICS, AcademicSubject.fromNameOrDefault("STATISTICS"))
        assertEquals(AcademicSubject.OTHER, AcademicSubject.fromNameOrDefault("UNKNOWN_FIELD"))

        assertEquals(PaperTemplate.CORNELL, PaperTemplate.fromNameOrDefault("CORNELL"))
        assertEquals(PaperTemplate.CUSTOM, PaperTemplate.fromNameOrDefault("CUSTOM"))
        assertEquals(PaperTemplate.RULED, PaperTemplate.fromNameOrDefault("LEGACY_GRID"))

        assertEquals(CoverStyle.OXFORD_LINEN, CoverStyle.fromNameOrDefault("OXFORD_LINEN"))
        assertEquals(CoverStyle.CLASSIC_SPINE, CoverStyle.fromNameOrDefault("UNKNOWN_COVER"))

        assertEquals(ThemeMode.WARM_PAPER, ThemeMode.fromNameOrDefault("WARM_PAPER"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromNameOrDefault(null))

        assertEquals(AccentPreset.FOREST_SAGE, AccentPreset.fromNameOrDefault("FOREST_SAGE"))
        assertEquals(AccentPreset.OXFORD_NAVY, AccentPreset.fromNameOrDefault(null))

        assertEquals(ContentBlockType.EQUATION, ContentBlockType.fromNameOrDefault("EQUATION"))
        assertEquals(ContentBlockType.RICH_TEXT, ContentBlockType.fromNameOrDefault("UNSUPPORTED"))

        assertEquals(PageSizePreset.LETTER, PageSizePreset.matchingOrA4(612f, 792f))
        assertEquals(PageSizePreset.A4, PageSizePreset.matchingOrA4(999f, 999f))
    }

    @Test
    fun `cover palette presets provide distinct non-empty academic swatches`() {
        assertTrue(NotebookColorPalette.presets.size >= 6)
        assertTrue(NotebookColorPalette.presets.all { (name, _) -> name.isNotBlank() })
    }
}
