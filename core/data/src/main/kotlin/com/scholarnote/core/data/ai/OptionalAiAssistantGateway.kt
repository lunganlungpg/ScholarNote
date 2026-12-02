package com.scholarnote.core.data.ai

import javax.inject.Inject
import javax.inject.Singleton

data class StudyAssistantSuggestion(
    val title: String,
    val bulletPoints: List<String>,
    val isOfflineFallback: Boolean = true
)

/**
 * Explicit opt-in academic assistant contract (Milestone 10).
 * External cloud inference is optional and disabled by default; local offline outline
 * synthesis activates only when explicitly permitted by UserPreferences.aiAssistantOptIn.
 */
interface OptionalAiAssistantGateway {
    fun summarizeStudyNotes(
        optInEnabled: Boolean,
        pageTitle: String,
        plainTextBlocks: List<String>
    ): StudyAssistantSuggestion?
}

@Singleton
class OfflineOnlyAiAssistantGateway @Inject constructor() : OptionalAiAssistantGateway {

    override fun summarizeStudyNotes(
        optInEnabled: Boolean,
        pageTitle: String,
        plainTextBlocks: List<String>
    ): StudyAssistantSuggestion? {
        if (!optInEnabled) return null
        val sentences = plainTextBlocks
            .flatMap { it.split(Regex("[.\\n]+")) }
            .map { it.trim() }
            .filter { it.length >= 8 }
            .distinct()
            .take(5)

        val points = if (sentences.isEmpty()) {
            listOf("Add headings, equations, or key definitions on this page to generate local revision cues.")
        } else {
            sentences.map { line ->
                if (line.length > 96) "${line.take(93)}..." else line
            }
        }
        return StudyAssistantSuggestion(
            title = "Offline Revision Outline: ${pageTitle.ifBlank { "Current Page" }}",
            bulletPoints = points,
            isOfflineFallback = true
        )
    }
}
