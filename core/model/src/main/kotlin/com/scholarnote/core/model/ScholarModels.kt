package com.scholarnote.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class AcademicSubject(
    val displayName: String,
    val shortCode: String,
    val defaultColorArgb: Long
) {
    MATHEMATICS("Mathematics", "MATH", 0xFF1E3A5F),
    STATISTICS("Statistics", "STAT", 0xFF2B6CB0),
    PHYSICS("Physics", "PHYS", 0xFF2C5282),
    CHEMISTRY("Chemistry", "CHEM", 0xFF2F855A),
    BIOLOGY("Biology", "BIO", 0xFF38A169),
    COMPUTER_SCIENCE("Computer Science", "CS", 0xFF4C51BF),
    ENGINEERING("Engineering", "ENG", 0xFFB7791F),
    AGRICULTURE("Agriculture", "AGRI", 0xFF687A35),
    ECONOMICS("Economics", "ECON", 0xFF9B2C2C),
    OTHER("General Research", "GEN", 0xFF4A5568);

    companion object {
        fun fromNameOrDefault(raw: String): AcademicSubject =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

@Serializable
enum class PaperTemplate(val displayName: String, val subtitle: String) {
    BLANK("Blank", "Clean distraction-free page"),
    RULED("Ruled", "Academic wide-ruled lines with margin"),
    DOTTED("Dotted", "5 mm precision dot grid"),
    GRID("Grid", "Square millimeter layout grid"),
    CORNELL("Cornell Notes", "Cue column, note canvas & summary"),
    MUSIC("Music Staff", "5-line manuscript staves"),
    GRAPH_MATH("Math Graph", "Quadrant axes with major/minor grid");

    companion object {
        fun fromNameOrDefault(raw: String): PaperTemplate =
            entries.firstOrNull { it.name == raw } ?: RULED
    }
}

@Serializable
enum class CoverStyle(val displayName: String) {
    CLASSIC_SPINE("Classic Spine"),
    OXFORD_LINEN("Oxford Linen"),
    MINIMAL_GRID("Minimal Grid"),
    MODERN_GEOMETRIC("Modern Geometric"),
    SOFT_GRADIENT("Scholar Gradient"),
    SCIENTIFIC_MONO("Lab Monograph");

    companion object {
        fun fromNameOrDefault(raw: String): CoverStyle =
            entries.firstOrNull { it.name == raw } ?: CLASSIC_SPINE
    }
}

enum class ThemeMode(val displayName: String, val description: String) {
    SYSTEM("System Default", "Match Android system appearance"),
    LIGHT("Clean White", "Crisp daylight academic paper"),
    WARM_PAPER("Warm Paper", "Easy-on-the-eyes cream parchment"),
    DARK("Midnight Ink", "Low-glare dark workspace");

    companion object {
        fun fromNameOrDefault(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class AccentPreset(
    val displayName: String,
    val primaryArgb: Long,
    val secondaryArgb: Long
) {
    OXFORD_NAVY("Oxford Navy", 0xFF1D3557, 0xFF457B9D),
    FOREST_SAGE("Botanical Sage", 0xFF2D6A4F, 0xFF52B788),
    CRIMSON_SEAL("Journal Burgundy", 0xFF8C2F39, 0xFFB23A48),
    COBALT_LAB("Cobalt Science", 0xFF2B59C3, 0xFF4E8098),
    AMBER_DRAFT("Archive Ochre", 0xFF9C6644, 0xFFB08968),
    SLATE_TEAL("Graphite Teal", 0xFF1F4E5F, 0xFF3E7C8A);

    companion object {
        fun fromNameOrDefault(raw: String?): AccentPreset =
            entries.firstOrNull { it.name == raw } ?: OXFORD_NAVY
    }
}

enum class MainTab(val label: String) {
    HOME("Home"),
    NOTEBOOKS("Notebooks"),
    SEARCH("Search"),
    TOOLS("Tools"),
    SETTINGS("Settings")
}

enum class NotebookSortOption(val label: String) {
    CUSTOM_ORDER("Custom Order"),
    RECENTLY_OPENED("Recently Opened"),
    LAST_MODIFIED("Last Modified"),
    NEWEST_CREATED("Newest Created"),
    TITLE_ASC("Title A–Z")
}

enum class LibraryViewMode(val label: String) {
    GRID("Grid"),
    LIST("List")
}

object NotebookColorPalette {
    val presets: List<Pair<String, Long>> = listOf(
        "Oxford Navy" to 0xFF1D3557,
        "Forest Sage" to 0xFF2D6A4F,
        "Burgundy" to 0xFF8C2F39,
        "Cobalt" to 0xFF2B59C3,
        "Deep Teal" to 0xFF1F4E5F,
        "Plum Ink" to 0xFF5A3E7A,
        "Ochre" to 0xFF9C6644,
        "Warm Kraft" to 0xFF7F5539,
        "Slate" to 0xFF334155
    )
}

data class Folder(
    val id: Long,
    val name: String,
    val parentFolderId: Long?,
    val subject: AcademicSubject,
    val colorArgb: Long,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long
)

data class Notebook(
    val id: Long,
    val title: String,
    val subject: AcademicSubject,
    val folderId: Long?,
    val coverStyle: CoverStyle,
    val colorArgb: Long,
    val paperTemplate: PaperTemplate,
    val sortOrder: Int,
    val pageCount: Int,
    val isFavorite: Boolean,
    val isArchived: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val lastOpenedAt: Long
)

data class NoteItem(
    val id: Long,
    val notebookId: Long,
    val notebookTitle: String = "",
    val title: String,
    val previewText: String,
    val subject: AcademicSubject,
    val paperTemplate: PaperTemplate,
    val isFavorite: Boolean,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val lastOpenedAt: Long
)

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val accentPreset: AccentPreset = AccentPreset.OXFORD_NAVY,
    val onboardingCompleted: Boolean = false,
    val researcherName: String = "Scholar",
    val defaultPaperTemplate: PaperTemplate = PaperTemplate.RULED,
    val recentSearches: List<String> = emptyList(),
    val appLockEnabled: Boolean = false,
    val cloudSyncOptIn: Boolean = false,
    val aiAssistantOptIn: Boolean = false
)

data class StorageSummary(
    val totalUsedBytes: Long,
    val databaseBytes: Long,
    val filesBytes: Long,
    val notebookCount: Int,
    val noteCount: Int,
    val folderCount: Int
)

data class GlobalSearchResults(
    val query: String,
    val notebooks: List<Notebook>,
    val notes: List<NoteItem>,
    val folders: List<Folder>
)
