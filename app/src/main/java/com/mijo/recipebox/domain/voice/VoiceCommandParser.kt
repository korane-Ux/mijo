package com.mijo.recipebox.domain.voice

import com.mijo.recipebox.domain.TextNormalizer

/** What the cook can say while their hands are busy. */
sealed interface CookCommand {
    data object Next : CookCommand
    data object Previous : CookCommand
    data object Repeat : CookCommand
    data object Ingredients : CookCommand
    data object StopTalking : CookCommand
    data object Finish : CookCommand
    data object Help : CookCommand
    data object CancelTimer : CookCommand
    data class StartTimer(val minutes: Int) : CookCommand
}

/**
 * Turns what the speech recognizer heard into a [CookCommand].
 * Understands English AND French, because our team (and our users) are international.
 */
object VoiceCommandParser {

    private val timerWords = listOf("timer", "minuteur", "chrono", "countdown", "minuterie")
    private val cancelWords = listOf("cancel", "stop", "annule", "annuler", "arrete", "arreter")
    private val finishWords = listOf("finish", "finished", "exit", "quit", "close", "termine", "terminer", "fini", "quitter", "ferme")
    private val helpWords = listOf("help", "aide", "commands", "commandes", "what can i say", "que dire")
    private val ingredientWords = listOf("ingredient", "ingredients", "what do i need", "de quoi j ai besoin")
    private val previousWords = listOf("previous", "back", "go back", "last step", "before", "precedent", "precedente", "retour", "reviens", "avant")
    private val repeatWords = listOf("repeat", "again", "say again", "pardon", "what", "repete", "repeter", "encore", "redis", "quoi")
    private val stopWords = listOf("stop", "quiet", "silence", "shut up", "pause", "chut", "tais toi", "arrete", "stop talking")
    private val nextWords = listOf(
        "next", "continue", "go on", "done", "ok next", "next step",
        "suivant", "suivante", "apres", "ensuite", "continuer", "etape suivante", "c est fait"
    )

    fun parse(heard: String): CookCommand? {
        val text = TextNormalizer.normalize(heard)
        if (text.isBlank()) return null

        if (TextNormalizer.containsAny(text, timerWords)) {
            if (TextNormalizer.containsAny(text, cancelWords)) return CookCommand.CancelTimer
            val minutes = NumberWords.extractMinutes(text) ?: return null
            return CookCommand.StartTimer(minutes)
        }
        return when {
            TextNormalizer.containsAny(text, finishWords) -> CookCommand.Finish
            TextNormalizer.containsAny(text, helpWords) -> CookCommand.Help
            TextNormalizer.containsAny(text, ingredientWords) -> CookCommand.Ingredients
            TextNormalizer.containsAny(text, previousWords) -> CookCommand.Previous
            TextNormalizer.containsAny(text, nextWords) -> CookCommand.Next
            TextNormalizer.containsAny(text, repeatWords) -> CookCommand.Repeat
            TextNormalizer.containsAny(text, stopWords) -> CookCommand.StopTalking
            else -> null
        }
    }

    /** First command found among the recognizer's alternatives (best guess first). */
    fun parseBest(alternatives: List<String>): Pair<CookCommand, String>? {
        for (candidate in alternatives) {
            val command = parse(candidate)
            if (command != null) return command to candidate
        }
        return null
    }
}

/** Numbers spoken as words ("ten minutes", "dix minutes") and durations. */
object NumberWords {

    private val values = mapOf(
        "a" to 1, "an" to 1, "one" to 1, "un" to 1, "une" to 1,
        "two" to 2, "deux" to 2, "three" to 3, "trois" to 3, "four" to 4, "quatre" to 4,
        "five" to 5, "cinq" to 5, "six" to 6, "seven" to 7, "sept" to 7, "eight" to 8, "huit" to 8,
        "nine" to 9, "neuf" to 9, "ten" to 10, "dix" to 10, "eleven" to 11, "onze" to 11,
        "twelve" to 12, "douze" to 12, "fifteen" to 15, "quinze" to 15, "twenty" to 20, "vingt" to 20,
        "twenty five" to 25, "vingt cinq" to 25, "thirty" to 30, "trente" to 30,
        "forty" to 40, "quarante" to 40, "forty five" to 45, "quarante cinq" to 45,
        "sixty" to 60, "soixante" to 60
    )
    private val digits = Regex("(\\d+)")

    /** "timer 5 minutes" -> 5, "set a timer for ten minutes" -> 10, "minuteur une heure" -> 60. */
    fun extractMinutes(text: String): Int? {
        val normalized = TextNormalizer.words(text).joinToString(" ")
        val padded = " $normalized "
        val isHour = TextNormalizer.containsAny(normalized, listOf("hour", "hours", "heure", "heures"))
        val isHalfHour = TextNormalizer.containsAny(normalized, listOf("half an hour", "half hour", "demi heure"))
        if (isHalfHour) return 30

        val number = digits.find(normalized)?.groupValues?.get(1)?.toIntOrNull()
            ?: values.entries
                .filter { (word, _) -> word.length > 1 || isHour } // "a timer" must not mean 1 minute
                .sortedByDescending { it.key.length }             // "twenty five" before "five"
                .firstOrNull { (word, _) -> padded.contains(" $word ") }
                ?.value
            ?: return null
        val minutes = if (isHour) number * 60 else number
        return minutes.takeIf { it in 1..600 }
    }
}

/** Finds a duration inside a recipe step: "Bake for 10 minutes" -> 10. */
object StepTimers {
    private val pattern = Regex("(\\d+)\\s*(?:-|–|to|à)?\\s*(\\d+)?\\s*(min|mins|minute|minutes|mn|hour|hours|h)\\b", RegexOption.IGNORE_CASE)

    fun minutesIn(step: String): Int? {
        val match = pattern.find(step) ?: return null
        val first = match.groupValues[1].toIntOrNull() ?: return null
        val second = match.groupValues[2].toIntOrNull()
        val value = second ?: first
        val unit = match.groupValues[3].lowercase()
        val minutes = if (unit.startsWith("h")) value * 60 else value
        return minutes.takeIf { it in 1..600 }
    }
}
