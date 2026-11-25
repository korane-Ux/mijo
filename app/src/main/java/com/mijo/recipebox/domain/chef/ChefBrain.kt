package com.mijo.recipebox.domain.chef

import com.mijo.recipebox.data.local.entity.IngredientEntity
import com.mijo.recipebox.data.local.entity.RecipeWithIngredientList
import com.mijo.recipebox.domain.TextNormalizer
import kotlin.random.Random

/** Everything Mijo knows about the user's kitchen at the moment of the question. */
data class ChefKnowledge(
    val recipes: List<RecipeWithIngredientList>,
    val ingredients: List<IngredientEntity>,
    val userName: String = ""
)

sealed interface ChefAction {
    data class AddToShoppingList(val items: List<String>) : ChefAction
}

data class ChefReply(
    val text: String,
    val recipeIds: List<Long> = emptyList(),
    val action: ChefAction? = null,
    val suggestions: List<String> = emptyList(),
    /** false = the local brain did not understand: ask Gemini if available. */
    val handled: Boolean = true
)

/**
 * Mijo's offline brain: intent detection with keywords (English + French) over the Room data.
 * Pure Kotlin, deterministic (except "surprise me"), works without network. Unit-tested.
 */
object ChefBrain {

    private val addWords = listOf("add", "put", "ajoute", "ajouter", "mets", "mettre", "rajoute")
    private val listWords = listOf("list", "shopping list", "liste", "courses", "liste de courses")
    private val substituteWords = listOf(
        "substitute", "substitution", "replace", "instead of", "swap", "alternative", "out of", "no more", "don t have",
        "remplacer", "remplace", "a la place", "au lieu", "plus de", "pas de", "je n ai pas", "j ai plus"
    )
    private val cookWords = listOf(
        "cook", "make", "prepare", "eat", "dinner", "lunch", "breakfast", "recipe", "recipes", "with", "using",
        "cuisiner", "faire", "preparer", "manger", "diner", "dejeuner", "recette", "recettes", "avec"
    )
    private val pantryWords = listOf(
        "pantry", "what i have", "what can i cook", "what can i make", "right now", "tonight", "now",
        "placard", "frigo", "ce que j ai", "maintenant", "ce soir", "qu est ce que je peux"
    )
    private val surpriseWords = listOf("surprise", "random", "hungry", "idea", "inspire", "inspiration", "faim", "idee", "au hasard")
    private val favoriteWords = listOf("favorite", "favorites", "favourite", "favourites", "favori", "favoris", "prefere", "preferees")
    private val greetingWords = listOf("hi", "hello", "hey", "yo", "bonjour", "salut", "coucou", "bonsoir")
    private val thanksWords = listOf("thanks", "thank you", "thx", "merci", "cool", "super", "parfait", "perfect", "great")
    private val helpWords = listOf("help", "aide", "what can you do", "que sais tu faire", "tu sais faire quoi", "who are you", "qui es tu")
    private val frenchMarkers = setOf(
        "je", "tu", "j", "des", "les", "une", "avec", "quoi", "comment", "ajoute", "remplacer", "remplace",
        "cuisiner", "bonjour", "salut", "merci", "combien", "recette", "recettes", "qu", "peux", "mon", "mes",
        "faire", "liste", "courses", "est", "ce", "au", "du", "pour", "oeufs", "oeuf", "coucou", "bonsoir"
    )

    fun looksFrench(message: String): Boolean =
        TextNormalizer.words(message).count { it in frenchMarkers } >= 1

    fun reply(message: String, knowledge: ChefKnowledge, random: Random = Random.Default): ChefReply {
        val text = TextNormalizer.normalize(message)
        val fr = looksFrench(message)
        fun t(en: String, frText: String) = if (fr) frText else en
        if (text.isBlank()) return help(fr)

        // 1. "add milk to my list"
        if (TextNormalizer.containsAny(text, addWords) && TextNormalizer.containsAny(text, listWords)) {
            val items = extractListItems(message)
            if (items.isNotEmpty()) {
                return ChefReply(
                    t(
                        "Done! I added ${items.joinToString(", ")} to your shopping list 🛒",
                        "C'est fait ! J'ai ajouté ${items.joinToString(", ")} à ta liste de courses 🛒"
                    ),
                    action = ChefAction.AddToShoppingList(items)
                )
            }
        }

        // 2. conversions ("350 F in C", "how many grams in a cup")
        Conversions.answer(message, fr)?.let { return ChefReply(it) }

        // 3. substitutions
        if (TextNormalizer.containsAny(text, substituteWords)) {
            val swap = Substitutions.find(text)
            if (swap != null) return ChefReply(if (fr) swap.fr else swap.en)
            if (TextNormalizer.containsAny(text, listOf("substitute", "replace", "remplacer", "remplace", "swap"))) {
                return ChefReply(
                    t(
                        "Tell me which ingredient you want to replace, for example: “substitute for butter”.",
                        "Dis-moi quel ingrédient tu veux remplacer, par exemple : « remplacer le beurre »."
                    ),
                    suggestions = if (fr) listOf("Remplacer les œufs", "Remplacer le beurre") else listOf("Substitute for eggs", "Substitute for butter")
                )
            }
        }

        // 4. "what can I cook with eggs and avocado?"
        val mentioned = IngredientMatcher.find(text, knowledge.ingredients)
        if (mentioned.isNotEmpty() && (TextNormalizer.containsAny(text, cookWords) || TextNormalizer.words(text).size <= 6)) {
            return cookWith(mentioned, knowledge, fr)
        }

        // 5. "what can I cook right now?" -> pantry
        if (TextNormalizer.containsAny(text, pantryWords)) return fromPantry(knowledge, fr)

        // 6. favorites
        if (TextNormalizer.containsAny(text, favoriteWords)) {
            val favorites = knowledge.recipes.filter { it.recipe.isFavorite }
            return if (favorites.isEmpty()) {
                ChefReply(t("You have no favorites yet. Tap the ♥ on a recipe you love!", "Tu n'as pas encore de favoris. Touche le ♥ d'une recette que tu adores !"))
            } else {
                ChefReply(t("Your favorites, chef:", "Tes recettes favorites, chef :"), recipeIds = favorites.map { it.recipe.id })
            }
        }

        // 7. surprise me
        if (TextNormalizer.containsAny(text, surpriseWords) && knowledge.recipes.isNotEmpty()) {
            val pick = knowledge.recipes[random.nextInt(knowledge.recipes.size)].recipe
            return ChefReply(
                t("How about ${pick.title}? ${pick.durationMinutes} minutes and you're eating. 😋", "Que dirais-tu de « ${pick.title} » ? ${pick.durationMinutes} minutes et on passe à table. 😋"),
                recipeIds = listOf(pick.id),
                suggestions = if (fr) listOf("Une autre idée") else listOf("Another idea")
            )
        }

        // 8. a recipe by name ("pizza", "pancakes")
        val byTitle = findByTitle(text, knowledge)
        if (byTitle.isNotEmpty()) {
            return ChefReply(t("Here's what I found:", "Voilà ce que j'ai trouvé :"), recipeIds = byTitle.map { it.recipe.id })
        }

        // 9. small talk
        if (TextNormalizer.containsAny(text, helpWords)) return help(fr)
        if (TextNormalizer.containsAny(text, greetingWords)) {
            val name = knowledge.userName.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""
            return ChefReply(
                t("Hey$name! 👋 I'm Mijo, your sous-chef. What are we cooking?", "Salut$name ! 👋 Moi c'est Mijo, ton sous-chef. On cuisine quoi ?"),
                suggestions = defaultSuggestions(fr)
            )
        }
        if (TextNormalizer.containsAny(text, thanksWords)) {
            return ChefReply(t("Anytime! Happy cooking 🍲", "Avec plaisir ! Bonne cuisine 🍲"))
        }

        return fallback(fr)
    }

    fun fallback(french: Boolean) = ChefReply(
        text = if (french) {
            "Hmm, je n'ai pas encore la réponse à celle-là 🤔 Essaie une de ces questions :"
        } else {
            "Hmm, I don't know that one yet 🤔 Try one of these:"
        },
        suggestions = defaultSuggestions(french),
        handled = false
    )

    fun defaultSuggestions(french: Boolean) = if (french) {
        listOf("Qu'est-ce que je peux cuisiner ?", "Surprends-moi", "Remplacer le beurre", "180 °C en °F")
    } else {
        listOf("What can I cook now?", "Surprise me", "Substitute for butter", "350 °F in °C")
    }

    private fun help(fr: Boolean) = ChefReply(
        text = if (fr) {
            "Je peux t'aider à :\n• trouver une recette avec tes ingrédients\n• te dire ce que tu peux cuisiner avec ton placard\n• remplacer un ingrédient\n• convertir des mesures et des températures\n• ajouter des articles à ta liste de courses"
        } else {
            "I can help you:\n• find a recipe with your ingredients\n• tell you what you can cook with your pantry\n• substitute an ingredient\n• convert measures and temperatures\n• add items to your shopping list"
        },
        suggestions = defaultSuggestions(fr)
    )

    private fun cookWith(mentioned: List<IngredientEntity>, k: ChefKnowledge, fr: Boolean): ChefReply {
        val ids = mentioned.map { it.id }.toSet()
        val ranked = k.recipes
            .map { r -> r to r.ingredients.count { it.id in ids } }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<RecipeWithIngredientList, Int>> { it.second }
                .thenBy { pair -> pair.first.ingredients.count { !it.inPantry && it.id !in ids } })
            .take(3)
        val names = mentioned.joinToString(", ") { it.name.lowercase() }
        if (ranked.isEmpty()) {
            return ChefReply(
                if (fr) "Aucune recette avec $names pour l'instant. Ajoute la tienne avec le bouton + !"
                else "No recipe uses $names yet. Add your own with the + button!"
            )
        }
        return ChefReply(
            if (fr) "Avec $names, je te propose :" else "With $names, I'd go for:",
            recipeIds = ranked.map { it.first.recipe.id }
        )
    }

    private fun fromPantry(k: ChefKnowledge, fr: Boolean): ChefReply {
        val ranked = PantryMatcher.rank(k.recipes).take(3)
        if (ranked.isEmpty()) {
            return ChefReply(if (fr) "Ton carnet est vide. Ajoute une recette !" else "Your recipe box is empty. Add a recipe!")
        }
        val best = ranked.first()
        val text = if (best.missing.isEmpty()) {
            if (fr) "Bonne nouvelle : tu as tout pour « ${best.recipe.recipe.title} » ! Voici mes idées :"
            else "Good news: you have everything for ${best.recipe.recipe.title}! Here are my ideas:"
        } else {
            val missing = best.missing.joinToString(", ") { it.name.lowercase() }
            if (fr) "Tu y es presque pour « ${best.recipe.recipe.title} » (il manque : $missing). Mes idées :"
            else "You're almost there for ${best.recipe.recipe.title} (missing: $missing). My ideas:"
        }
        return ChefReply(text, recipeIds = ranked.map { it.recipe.recipe.id })
    }

    private fun findByTitle(text: String, k: ChefKnowledge): List<RecipeWithIngredientList> {
        val words = TextNormalizer.words(text).filter { it.length > 3 }.toSet()
        if (words.isEmpty()) return emptyList()
        return k.recipes.filter { r ->
            TextNormalizer.words(r.recipe.title).any { it.length > 3 && (it in words || it.removeSuffix("s") in words) }
        }.take(3)
    }

    /** "Add milk and eggs to my list" -> ["Milk", "Eggs"] (keeps accents from the original message). */
    fun extractListItems(message: String): List<String> {
        val regex = Regex(
            "(?:add|put|ajoute|ajouter|rajoute|mets|mettre)\\s+(?:some\\s+|du\\s+|de la\\s+|des\\s+|de l'|d'|un\\s+|une\\s+|an?\\s+)?(.+?)\\s+(?:to|on|in|onto|à|a|dans|sur|au|aux)\\s+(?:my\\s+|the\\s+|ma\\s+|la\\s+|mes\\s+)?(?:shopping\\s+)?(?:list|liste|courses)",
            RegexOption.IGNORE_CASE
        )
        val raw = regex.find(message)?.groupValues?.get(1) ?: return emptyList()
        return raw.split(Regex(",|\\band\\b|\\bet\\b", RegexOption.IGNORE_CASE))
            .map { it.trim().removePrefix("some ").removePrefix("du ").removePrefix("des ").removePrefix("de la ").trim() }
            .filter { it.isNotBlank() }
            .map { it.replaceFirstChar { c -> c.uppercase() } }
    }
}

/** Ranks recipes by how much of them is already in the pantry. */
object PantryMatcher {
    data class Match(val recipe: RecipeWithIngredientList, val have: Int, val total: Int, val missing: List<IngredientEntity>) {
        val ratio: Float get() = if (total == 0) 0f else have.toFloat() / total
    }

    fun rank(recipes: List<RecipeWithIngredientList>): List<Match> = recipes
        .filter { it.ingredients.isNotEmpty() }
        .map { r ->
            val missing = r.ingredients.filter { !it.inPantry }
            Match(r, r.ingredients.size - missing.size, r.ingredients.size, missing)
        }
        .sortedWith(compareByDescending<Match> { it.ratio }.thenBy { it.missing.size })
}
