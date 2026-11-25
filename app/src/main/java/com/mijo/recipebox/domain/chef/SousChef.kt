package com.mijo.recipebox.domain.chef

import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.data.prefs.UserPreferencesRepository
import com.mijo.recipebox.data.repository.RecipeRepository
import com.mijo.recipebox.data.repository.ShoppingRepository
import com.mijo.recipebox.domain.TextNormalizer

/**
 * Hybrid chatbot orchestrator:
 *  1. the offline brain answers everything it understands (fast, free, testable),
 *  2. otherwise Gemini answers, grounded with the user's own recipes,
 *  3. otherwise a friendly fallback with suggestions.
 */
class SousChef(
    private val recipes: RecipeRepository,
    private val shopping: ShoppingRepository,
    private val preferences: UserPreferencesRepository,
    private val gemini: GeminiClient
) {
    val usesGemini: Boolean get() = gemini.isEnabled

    suspend fun answer(message: String, history: List<ChatTurn>): ChefReply {
        val knowledge = ChefKnowledge(
            recipes = recipes.getAllRecipesWithIngredients(),
            ingredients = recipes.getIngredients(),
            userName = preferences.current().userName
        )
        val local = ChefBrain.reply(message, knowledge)
        if (local.handled) {
            (local.action as? ChefAction.AddToShoppingList)?.items?.forEach { shopping.addItem(it) }
            return local
        }
        if (gemini.isEnabled) {
            val text = gemini.reply(systemPrompt(knowledge), history + ChatTurn("user", message))
            if (!text.isNullOrBlank()) {
                return ChefReply(text = text, recipeIds = recipesMentioned(text, knowledge))
            }
        }
        return local
    }

    /** Turns the ids of a reply into recipes the chat can show as cards. */
    suspend fun recipesFor(ids: List<Long>): List<RecipeEntity> = ids.mapNotNull { recipes.getRecipeDetail(it)?.recipe }

    private fun systemPrompt(k: ChefKnowledge): String = buildString {
        appendLine("You are Mijo, a cheerful little cooking-pot mascot and sous-chef inside a recipe app.")
        appendLine("Answer in the language of the user (English or French), in 2 to 5 short sentences, warm and practical.")
        appendLine("Only talk about cooking, food, recipes, ingredients and kitchen tips. Never invent the user's data.")
        if (k.userName.isNotBlank()) appendLine("The user's name is ${k.userName}.")
        appendLine("The user's saved recipes: " + k.recipes.joinToString("; ") { r ->
            "${r.recipe.title} (${r.recipe.durationMinutes} min: ${r.ingredients.joinToString(", ") { it.name }})"
        })
        appendLine("Ingredients already at home: " + k.ingredients.filter { it.inPantry }.joinToString(", ") { it.name })
        appendLine("When you recommend one of the saved recipes, write its exact title.")
    }

    private fun recipesMentioned(text: String, k: ChefKnowledge): List<Long> {
        val normalized = TextNormalizer.normalize(text)
        return k.recipes
            .filter { normalized.contains(TextNormalizer.normalize(it.recipe.title)) }
            .map { it.recipe.id }
            .take(3)
    }
}
