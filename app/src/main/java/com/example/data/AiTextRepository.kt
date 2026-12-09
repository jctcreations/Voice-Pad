package com.example.data

enum class AiTextAction(val label: String) {
    PUNCTUATE("Clean & Punctuate"),
    PROFESSIONAL("Professional Tone"),
    CASUAL("Friendly Tone"),
    CONCISE("Make Concise"),
    TRANSLATE_ES("Spanish"),
    TRANSLATE_FR("French"),
    TRANSLATE_DE("German"),
    TRANSLATE_JA("Japanese")
}

data class AiTransformResult(
    val outputText: String,
    val isSamplePlaceholder: Boolean,
    val notice: String
)

interface AiTextRepository {
    suspend fun transformText(input: String, action: AiTextAction): AiTransformResult
}

/**
 * Placeholder implementation used when Firebase AI Logic is not enabled.
 * Always surfaces a clear notice and sample preview output.
 */
class PlaceholderAiTextRepository : AiTextRepository {

    override suspend fun transformText(input: String, action: AiTextAction): AiTransformResult {
        val trimmed = input.trim()
        val notice = "Sample preview mode: Live Gemini cleanup, tone rewriting, and translation require Firebase AI Logic."

        val preview = when (action) {
            AiTextAction.PUNCTUATE -> {
                val capitalized = trimmed.replaceFirstChar { it.uppercase() }
                val punctuated = if (capitalized.lastOrNull() in listOf('.', '!', '?')) {
                    capitalized
                } else {
                    "$capitalized."
                }
                "[Sample Preview] $punctuated"
            }
            AiTextAction.PROFESSIONAL ->
                "[Sample Preview — Professional] Please find the refined message: \"$trimmed\""
            AiTextAction.CASUAL ->
                "[Sample Preview — Friendly] Hey! Quick note: $trimmed"
            AiTextAction.CONCISE -> {
                val shortened = trimmed.split(Regex("\\s+")).take(16).joinToString(" ")
                "[Sample Preview — Concise] $shortened"
            }
            AiTextAction.TRANSLATE_ES ->
                "[Sample Spanish Preview — Enable Firebase AI Logic for live translation] $trimmed"
            AiTextAction.TRANSLATE_FR ->
                "[Sample French Preview — Enable Firebase AI Logic for live translation] $trimmed"
            AiTextAction.TRANSLATE_DE ->
                "[Sample German Preview — Enable Firebase AI Logic for live translation] $trimmed"
            AiTextAction.TRANSLATE_JA ->
                "[Sample Japanese Preview — Enable Firebase AI Logic for live translation] $trimmed"
        }

        return AiTransformResult(
            outputText = preview,
            isSamplePlaceholder = true,
            notice = notice
        )
    }
}
