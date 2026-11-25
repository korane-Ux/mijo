package com.mijo.recipebox.domain

import java.text.Normalizer
import java.util.Locale

/** Lowercase, no accents, simple spaces: "Œufs à la Crème !" -> "oeufs a la creme". */
object TextNormalizer {
    private val marks = Regex("\\p{Mn}+")
    private val unwanted = Regex("[^a-z0-9°.,'\\s-]")
    private val spaces = Regex("\\s+")

    fun normalize(input: String): String {
        val lower = input.lowercase(Locale.ROOT)
            .replace("œ", "oe")
            .replace("æ", "ae")
            .replace('’', '\'')
        return Normalizer.normalize(lower, Normalizer.Form.NFD)
            .replace(marks, "")
            .replace(unwanted, " ")
            .replace(spaces, " ")
            .trim()
    }

    /** Words only (apostrophes and punctuation split words): "j'ai 3 oeufs" -> [j, ai, 3, oeufs]. */
    fun words(input: String): List<String> =
        normalize(input).split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }

    /** True if [phrase] appears as whole word(s) in the normalized [text]. */
    fun containsPhrase(text: String, phrase: String): Boolean {
        val padded = " " + words(text).joinToString(" ") + " "
        val needle = " " + words(phrase).joinToString(" ") + " "
        return needle.isNotBlank() && padded.contains(needle)
    }

    fun containsAny(text: String, phrases: Collection<String>): Boolean =
        phrases.any { containsPhrase(text, it) }
}
