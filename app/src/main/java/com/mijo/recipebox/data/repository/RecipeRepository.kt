package com.mijo.recipebox.data.repository

import android.util.Log
import androidx.room.withTransaction
import com.mijo.recipebox.data.local.RecipeBoxDatabase
import com.mijo.recipebox.data.local.entity.Aisle
import com.mijo.recipebox.data.local.entity.IngredientEntity
import com.mijo.recipebox.data.local.entity.IngredientLine
import com.mijo.recipebox.data.local.entity.IngredientWithUsage
import com.mijo.recipebox.data.local.entity.MeasureUnit
import com.mijo.recipebox.data.local.entity.RecipeCategory
import com.mijo.recipebox.data.local.entity.RecipeDetail
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.data.local.entity.RecipeIngredientCrossRef
import com.mijo.recipebox.data.local.entity.RecipeWithIngredientList
import com.mijo.recipebox.domain.IngredientGuesser
import kotlinx.coroutines.flow.Flow

/** What the user typed for one ingredient of a recipe (editor / seed data). */
data class IngredientDraft(
    val name: String,
    val quantity: Double,
    val unit: MeasureUnit,
    val aisle: Aisle? = null,
    val emoji: String? = null,
    val inPantry: Boolean = false
)

/** Single source of truth for recipes and ingredients. ViewModels only talk to this interface. */
interface RecipeRepository {
    fun observeRecipes(): Flow<List<RecipeEntity>>
    fun observeFavorites(): Flow<List<RecipeEntity>>
    fun observeRecipesWithIngredients(): Flow<List<RecipeWithIngredientList>>
    fun searchRecipes(query: String, category: RecipeCategory?, ingredientIds: List<Long>): Flow<List<RecipeEntity>>
    fun observeRecipe(id: Long): Flow<RecipeEntity?>
    fun observeIngredientLines(recipeId: Long): Flow<List<IngredientLine>>
    suspend fun getRecipeDetail(id: Long): RecipeDetail?
    suspend fun getAllRecipesWithIngredients(): List<RecipeWithIngredientList>
    suspend fun countRecipes(): Int
    suspend fun saveRecipe(recipe: RecipeEntity, ingredients: List<IngredientDraft>): Long
    suspend fun deleteRecipe(id: Long)
    suspend fun setFavorite(id: Long, favorite: Boolean)

    fun observeIngredients(): Flow<List<IngredientEntity>>
    fun observeIngredientsWithUsage(): Flow<List<IngredientWithUsage>>
    suspend fun getIngredients(): List<IngredientEntity>
    suspend fun saveIngredient(ingredient: IngredientEntity): Long
    suspend fun setInPantry(ingredientId: Long, inPantry: Boolean)
    suspend fun deleteIngredient(id: Long)
}

class OfflineRecipeRepository(private val db: RecipeBoxDatabase) : RecipeRepository {

    private val recipeDao = db.recipeDao()
    private val ingredientDao = db.ingredientDao()

    override fun observeRecipes() = recipeDao.observeAll()
    override fun observeFavorites() = recipeDao.observeFavorites()
    override fun observeRecipesWithIngredients() = recipeDao.observeWithIngredients()

    override fun searchRecipes(query: String, category: RecipeCategory?, ingredientIds: List<Long>) =
        recipeDao.search(
            query = query.trim(),
            category = category?.name,
            ingredientIds = ingredientIds,
            ingredientCount = ingredientIds.distinct().size
        )

    override fun observeRecipe(id: Long) = recipeDao.observeById(id)
    override fun observeIngredientLines(recipeId: Long) = recipeDao.observeLines(recipeId)

    override suspend fun getRecipeDetail(id: Long): RecipeDetail? {
        val recipe = recipeDao.getById(id) ?: return null
        return RecipeDetail(recipe, recipeDao.getLines(id))
    }

    override suspend fun getAllRecipesWithIngredients() = recipeDao.getAllWithIngredients()
    override suspend fun countRecipes() = recipeDao.count()

    /**
     * Saves a recipe and its ingredient lines in ONE transaction:
     * unknown ingredients are created on the fly, known ones are reused (case-insensitive).
     */
    override suspend fun saveRecipe(recipe: RecipeEntity, ingredients: List<IngredientDraft>): Long =
        db.withTransaction {
            val recipeId = if (recipe.id == 0L) {
                recipeDao.insert(recipe)
            } else {
                recipeDao.update(recipe)
                recipe.id
            }
            recipeDao.clearCrossRefs(recipeId)

            val refs = LinkedHashMap<Long, RecipeIngredientCrossRef>()
            ingredients.filter { it.name.isNotBlank() && it.quantity > 0 }.forEachIndexed { index, draft ->
                val ingredientId = findOrCreateIngredient(draft)
                val previous = refs[ingredientId]
                refs[ingredientId] = when {
                    previous == null -> RecipeIngredientCrossRef(recipeId, ingredientId, draft.quantity, draft.unit, index)
                    previous.unit == draft.unit -> previous.copy(quantity = previous.quantity + draft.quantity)
                    else -> previous // same ingredient twice with another unit: keep the first one
                }
            }
            recipeDao.insertCrossRefs(refs.values.toList())
            Log.d(TAG, "Saved recipe #$recipeId '${recipe.title}' with ${refs.size} ingredients")
            recipeId
        }

    private suspend fun findOrCreateIngredient(draft: IngredientDraft): Long {
        val name = draft.name.trim().replaceFirstChar { it.uppercase() }
        ingredientDao.findByName(name)?.let { return it.id }
        val guess = IngredientGuesser.guess(name)
        val newId = ingredientDao.insert(
            IngredientEntity(
                name = name,
                aisle = draft.aisle ?: guess.aisle,
                emoji = draft.emoji ?: guess.emoji,
                inPantry = draft.inPantry
            )
        )
        return if (newId != -1L) newId else requireNotNull(ingredientDao.findByName(name)).id
    }

    override suspend fun deleteRecipe(id: Long) {
        recipeDao.delete(id) // recipe_ingredients rows are removed by ON DELETE CASCADE
        Log.d(TAG, "Deleted recipe #$id")
    }

    override suspend fun setFavorite(id: Long, favorite: Boolean) = recipeDao.setFavorite(id, favorite)

    override fun observeIngredients() = ingredientDao.observeAll()
    override fun observeIngredientsWithUsage() = ingredientDao.observeWithUsage()
    override suspend fun getIngredients() = ingredientDao.getAll()

    override suspend fun saveIngredient(ingredient: IngredientEntity): Long {
        val clean = ingredient.copy(name = ingredient.name.trim().replaceFirstChar { it.uppercase() })
        return if (clean.id == 0L) {
            val id = ingredientDao.insert(clean)
            if (id == -1L) requireNotNull(ingredientDao.findByName(clean.name)).id else id
        } else {
            ingredientDao.update(clean)
            clean.id
        }
    }

    override suspend fun setInPantry(ingredientId: Long, inPantry: Boolean) =
        ingredientDao.setInPantry(ingredientId, inPantry)

    override suspend fun deleteIngredient(id: Long) = ingredientDao.delete(id)

    private companion object {
        const val TAG = "RecipeRepository"
    }
}
