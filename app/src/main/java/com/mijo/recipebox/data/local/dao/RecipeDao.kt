package com.mijo.recipebox.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.mijo.recipebox.data.local.entity.IngredientLine
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.data.local.entity.RecipeIngredientCrossRef
import com.mijo.recipebox.data.local.entity.RecipeWithIngredientList
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {

    @Query("SELECT * FROM recipes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE isFavorite = 1 ORDER BY title COLLATE NOCASE")
    fun observeFavorites(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE id = :id")
    fun observeById(id: Long): Flow<RecipeEntity?>

    @Query("SELECT * FROM recipes WHERE id = :id")
    suspend fun getById(id: Long): RecipeEntity?

    @Query("SELECT COUNT(*) FROM recipes")
    suspend fun count(): Int

    /** Many-to-many loaded by Room through the junction table. */
    @Transaction
    @Query("SELECT * FROM recipes ORDER BY title COLLATE NOCASE")
    fun observeWithIngredients(): Flow<List<RecipeWithIngredientList>>

    @Transaction
    @Query("SELECT * FROM recipes ORDER BY title COLLATE NOCASE")
    suspend fun getAllWithIngredients(): List<RecipeWithIngredientList>

    /** Ingredients of one recipe WITH quantity and unit (JOIN on the junction table). */
    @Query(
        """
        SELECT i.id, i.name, i.aisle, i.emoji, i.inPantry, ri.quantity, ri.unit
        FROM ingredients i
        INNER JOIN recipe_ingredients ri ON ri.ingredientId = i.id
        WHERE ri.recipeId = :recipeId
        ORDER BY ri.position
        """
    )
    fun observeLines(recipeId: Long): Flow<List<IngredientLine>>

    @Query(
        """
        SELECT i.id, i.name, i.aisle, i.emoji, i.inPantry, ri.quantity, ri.unit
        FROM ingredients i
        INNER JOIN recipe_ingredients ri ON ri.ingredientId = i.id
        WHERE ri.recipeId = :recipeId
        ORDER BY ri.position
        """
    )
    suspend fun getLines(recipeId: Long): List<IngredientLine>

    /**
     * Search by text (title, description or ingredient name), by category,
     * and by ingredients (the recipe must contain ALL selected ingredients).
     */
    @Query(
        """
        SELECT * FROM recipes
        WHERE (:query = ''
               OR title LIKE '%' || :query || '%'
               OR description LIKE '%' || :query || '%'
               OR id IN (SELECT ri.recipeId FROM recipe_ingredients ri
                         INNER JOIN ingredients i ON i.id = ri.ingredientId
                         WHERE i.name LIKE '%' || :query || '%'))
          AND (:category IS NULL OR category = :category)
          AND (:ingredientCount = 0 OR id IN (SELECT recipeId FROM recipe_ingredients
                                              WHERE ingredientId IN (:ingredientIds)
                                              GROUP BY recipeId
                                              HAVING COUNT(DISTINCT ingredientId) = :ingredientCount))
        ORDER BY title COLLATE NOCASE
        """
    )
    fun search(
        query: String,
        category: String?,
        ingredientIds: List<Long>,
        ingredientCount: Int
    ): Flow<List<RecipeEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(recipe: RecipeEntity): Long

    @Update
    suspend fun update(recipe: RecipeEntity)

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE recipes SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRefs(refs: List<RecipeIngredientCrossRef>)

    @Query("DELETE FROM recipe_ingredients WHERE recipeId = :recipeId")
    suspend fun clearCrossRefs(recipeId: Long)
}
