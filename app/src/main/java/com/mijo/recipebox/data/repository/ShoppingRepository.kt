package com.mijo.recipebox.data.repository

import android.util.Log
import androidx.room.withTransaction
import com.mijo.recipebox.data.local.RecipeBoxDatabase
import com.mijo.recipebox.data.local.entity.ShoppingItemEntity
import com.mijo.recipebox.domain.IngredientGuesser
import com.mijo.recipebox.domain.shopping.PlannedRecipe
import com.mijo.recipebox.domain.shopping.ShoppingListBuilder
import kotlinx.coroutines.flow.Flow

interface ShoppingRepository {
    fun observeItems(): Flow<List<ShoppingItemEntity>>

    /** recipeId -> number of people. Returns how many lines were added or updated. */
    suspend fun addRecipes(selections: Map<Long, Int>): Int
    suspend fun addItem(name: String)
    suspend fun setChecked(id: Long, checked: Boolean)
    suspend fun delete(id: Long)
    suspend fun clearChecked()

    /** "I bought it": checked ingredients go to the pantry and leave the list. */
    suspend fun moveCheckedToPantry(): Int
    suspend fun clearAll()
}

class OfflineShoppingRepository(private val db: RecipeBoxDatabase) : ShoppingRepository {

    private val recipeDao = db.recipeDao()
    private val ingredientDao = db.ingredientDao()
    private val shoppingDao = db.shoppingDao()

    override fun observeItems() = shoppingDao.observeAll()

    override suspend fun addRecipes(selections: Map<Long, Int>): Int = db.withTransaction {
        val planned = selections.mapNotNull { (recipeId, servings) ->
            val recipe = recipeDao.getById(recipeId) ?: return@mapNotNull null
            PlannedRecipe(recipe.title, recipe.servings, servings, recipeDao.getLines(recipeId))
        }
        val drafts = ShoppingListBuilder.build(planned, skipPantry = true)
        val existing = shoppingDao.getUnchecked()

        drafts.forEach { draft ->
            val match = existing.firstOrNull { it.ingredientId == draft.ingredientId && it.unit == draft.unit }
            if (match != null) {
                shoppingDao.update(
                    match.copy(
                        quantity = (match.quantity ?: 0.0) + draft.quantity,
                        note = ShoppingListBuilder.mergeNotes(match.note, draft.note)
                    )
                )
            } else {
                shoppingDao.insert(
                    ShoppingItemEntity(
                        ingredientId = draft.ingredientId,
                        name = draft.name,
                        emoji = draft.emoji,
                        aisle = draft.aisle,
                        quantity = draft.quantity,
                        unit = draft.unit,
                        note = draft.note
                    )
                )
            }
        }
        Log.d(TAG, "Generated ${drafts.size} lines from ${planned.size} recipes")
        drafts.size
    }

    override suspend fun addItem(name: String) {
        val clean = name.trim().replaceFirstChar { it.uppercase() }
        if (clean.isEmpty()) return
        val known = ingredientDao.findByName(clean)
        val guess = IngredientGuesser.guess(clean)
        shoppingDao.insert(
            ShoppingItemEntity(
                ingredientId = known?.id,
                name = known?.name ?: clean,
                emoji = known?.emoji ?: guess.emoji,
                aisle = known?.aisle ?: guess.aisle
            )
        )
    }

    override suspend fun setChecked(id: Long, checked: Boolean) = shoppingDao.setChecked(id, checked)
    override suspend fun delete(id: Long) = shoppingDao.delete(id)
    override suspend fun clearChecked() = shoppingDao.deleteChecked()

    override suspend fun moveCheckedToPantry(): Int = db.withTransaction {
        val ids = shoppingDao.checkedIngredientIds().distinct()
        if (ids.isNotEmpty()) ingredientDao.addToPantry(ids)
        shoppingDao.deleteChecked()
        ids.size
    }

    override suspend fun clearAll() = shoppingDao.clear()

    private companion object {
        const val TAG = "ShoppingRepository"
    }
}
