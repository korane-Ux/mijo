package com.mijo.recipebox.data.local.entity

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

/** One ingredient of a recipe, with its quantity (result of a JOIN on recipe_ingredients). */
data class IngredientLine(
    @Embedded val ingredient: IngredientEntity,
    val quantity: Double,
    val unit: MeasureUnit
)

/** Recipe + all its ingredients, loaded by Room through the junction table (@Relation + Junction). */
data class RecipeWithIngredientList(
    @Embedded val recipe: RecipeEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = RecipeIngredientCrossRef::class,
            parentColumn = "recipeId",
            entityColumn = "ingredientId"
        )
    )
    val ingredients: List<IngredientEntity>
)

/** Ingredient + number of recipes using it (for the Pantry screen). */
data class IngredientWithUsage(
    @Embedded val ingredient: IngredientEntity,
    val usageCount: Int
)

/** A recipe fully loaded for the detail screen. */
data class RecipeDetail(
    val recipe: RecipeEntity,
    val lines: List<IngredientLine>
)
