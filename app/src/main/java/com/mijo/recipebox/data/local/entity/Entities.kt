package com.mijo.recipebox.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Recipe: what you cook. Steps are stored as an ordered list (see Converters). */
@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: RecipeCategory = RecipeCategory.MAIN,
    val durationMinutes: Int = 20,
    val servings: Int = 2,
    val caloriesPerServing: Int = 0,
    val steps: List<String> = emptyList(),
    val emoji: String = "🍽️",
    val tint: Int = 0,
    /** Optional drawable name (e.g. "dish_avocado_toast") shown instead of the emoji when present. */
    val imageName: String? = null,
    /** Optional photo on the web (loaded with Coil; the emoji is shown offline or while loading). */
    val imageUrl: String? = null,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/** Ingredient: shared between recipes. inPantry = "I already have it at home". */
@Entity(tableName = "ingredients", indices = [Index(value = ["name"], unique = true)])
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val aisle: Aisle = Aisle.OTHER,
    val emoji: String = "🥄",
    val inPantry: Boolean = false
)

/**
 * RecipeIngredient: the junction table of the many-to-many relation Recipe <-> Ingredient,
 * carrying the quantity and the unit for that recipe.
 */
@Entity(
    tableName = "recipe_ingredients",
    primaryKeys = ["recipeId", "ingredientId"],
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = IngredientEntity::class,
            parentColumns = ["id"],
            childColumns = ["ingredientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("recipeId"), Index("ingredientId")]
)
data class RecipeIngredientCrossRef(
    val recipeId: Long,
    val ingredientId: Long,
    val quantity: Double,
    val unit: MeasureUnit,
    val position: Int = 0
)

/** A line of the shopping list. Linked to an ingredient when it comes from a recipe. */
@Entity(
    tableName = "shopping_items",
    foreignKeys = [
        ForeignKey(
            entity = IngredientEntity::class,
            parentColumns = ["id"],
            childColumns = ["ingredientId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("ingredientId")]
)
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ingredientId: Long? = null,
    val name: String,
    val emoji: String = "🛒",
    val aisle: Aisle = Aisle.OTHER,
    val quantity: Double? = null,
    val unit: MeasureUnit = MeasureUnit.PIECE,
    /** Which recipes need it, e.g. "Pancakes, Margherita Pizza". */
    val note: String = "",
    val checked: Boolean = false
)
