package com.mijo.recipebox.fakes

import com.mijo.recipebox.data.local.entity.IngredientEntity
import com.mijo.recipebox.data.local.entity.IngredientLine
import com.mijo.recipebox.data.local.entity.IngredientWithUsage
import com.mijo.recipebox.data.local.entity.RecipeCategory
import com.mijo.recipebox.data.local.entity.RecipeDetail
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.data.local.entity.RecipeWithIngredientList
import com.mijo.recipebox.data.repository.IngredientDraft
import com.mijo.recipebox.data.repository.RecipeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory repository used to test ViewModels without Room. */
class FakeRecipeRepository : RecipeRepository {

    val recipes = MutableStateFlow<List<RecipeEntity>>(emptyList())
    val ingredients = MutableStateFlow<List<IngredientEntity>>(emptyList())
    val lines = mutableMapOf<Long, List<IngredientLine>>()
    var lastSavedDrafts: List<IngredientDraft> = emptyList()
    var saveCount = 0
    private var nextId = 1L

    override fun observeRecipes(): Flow<List<RecipeEntity>> = recipes
    override fun observeFavorites() = recipes.map { list -> list.filter { it.isFavorite } }
    override fun observeRecipesWithIngredients() = recipes.map { list ->
        list.map { r -> RecipeWithIngredientList(r, lines[r.id].orEmpty().map { it.ingredient }) }
    }

    override fun searchRecipes(query: String, category: RecipeCategory?, ingredientIds: List<Long>) = recipes.map { list ->
        list.filter { r ->
            (query.isBlank() || r.title.contains(query, ignoreCase = true)) &&
                (category == null || r.category == category) &&
                ingredientIds.all { id -> lines[r.id].orEmpty().any { it.ingredient.id == id } }
        }
    }

    override fun observeRecipe(id: Long) = recipes.map { list -> list.firstOrNull { it.id == id } }
    override fun observeIngredientLines(recipeId: Long) = recipes.map { lines[recipeId].orEmpty() }

    override suspend fun getRecipeDetail(id: Long): RecipeDetail? =
        recipes.value.firstOrNull { it.id == id }?.let { RecipeDetail(it, lines[id].orEmpty()) }

    override suspend fun getAllRecipesWithIngredients() =
        recipes.value.map { r -> RecipeWithIngredientList(r, lines[r.id].orEmpty().map { it.ingredient }) }

    override suspend fun countRecipes() = recipes.value.size

    override suspend fun saveRecipe(recipe: RecipeEntity, ingredients: List<IngredientDraft>): Long {
        saveCount++
        lastSavedDrafts = ingredients
        val id = if (recipe.id == 0L) nextId++ else recipe.id
        recipes.value = recipes.value.filterNot { it.id == id } + recipe.copy(id = id)
        return id
    }

    override suspend fun deleteRecipe(id: Long) {
        recipes.value = recipes.value.filterNot { it.id == id }
    }

    override suspend fun setFavorite(id: Long, favorite: Boolean) {
        recipes.value = recipes.value.map { if (it.id == id) it.copy(isFavorite = favorite) else it }
    }

    override fun observeIngredients(): Flow<List<IngredientEntity>> = ingredients
    override fun observeIngredientsWithUsage() = ingredients.map { list -> list.map { IngredientWithUsage(it, 0) } }
    override suspend fun getIngredients() = ingredients.value
    override suspend fun saveIngredient(ingredient: IngredientEntity): Long {
        ingredients.value = ingredients.value + ingredient
        return ingredient.id
    }

    override suspend fun setInPantry(ingredientId: Long, inPantry: Boolean) {
        ingredients.value = ingredients.value.map { if (it.id == ingredientId) it.copy(inPantry = inPantry) else it }
    }

    override suspend fun deleteIngredient(id: Long) {
        ingredients.value = ingredients.value.filterNot { it.id == id }
    }
}
