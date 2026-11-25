package com.mijo.recipebox.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.mijo.recipebox.data.local.entity.IngredientEntity
import com.mijo.recipebox.data.local.entity.IngredientWithUsage
import kotlinx.coroutines.flow.Flow

@Dao
interface IngredientDao {

    @Query("SELECT * FROM ingredients ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<IngredientEntity>>

    @Query("SELECT * FROM ingredients ORDER BY name COLLATE NOCASE")
    suspend fun getAll(): List<IngredientEntity>

    @Query(
        """
        SELECT i.*, (SELECT COUNT(*) FROM recipe_ingredients ri WHERE ri.ingredientId = i.id) AS usageCount
        FROM ingredients i
        ORDER BY i.name COLLATE NOCASE
        """
    )
    fun observeWithUsage(): Flow<List<IngredientWithUsage>>

    @Query("SELECT * FROM ingredients WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): IngredientEntity?

    /** Returns -1 if an ingredient with the same name already exists. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(ingredient: IngredientEntity): Long

    @Update
    suspend fun update(ingredient: IngredientEntity)

    @Query("UPDATE ingredients SET inPantry = :inPantry WHERE id = :id")
    suspend fun setInPantry(id: Long, inPantry: Boolean)

    @Query("UPDATE ingredients SET inPantry = 1 WHERE id IN (:ids)")
    suspend fun addToPantry(ids: List<Long>)

    @Query("DELETE FROM ingredients WHERE id = :id")
    suspend fun delete(id: Long)
}
