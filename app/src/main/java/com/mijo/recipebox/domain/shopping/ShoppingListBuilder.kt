package com.mijo.recipebox.domain.shopping

import com.mijo.recipebox.data.local.entity.Aisle
import com.mijo.recipebox.data.local.entity.IngredientLine
import com.mijo.recipebox.data.local.entity.MeasureUnit

/** A recipe the user plans to cook, for a given number of people. */
data class PlannedRecipe(
    val title: String,
    val baseServings: Int,
    val targetServings: Int,
    val lines: List<IngredientLine>
)

/** One line the shopping list should contain. */
data class ShoppingDraft(
    val ingredientId: Long,
    val name: String,
    val emoji: String,
    val aisle: Aisle,
    val quantity: Double,
    val unit: MeasureUnit,
    val note: String
)

private data class DraftKey(val ingredientId: Long, val unit: MeasureUnit)

/**
 * Turns planned recipes into a shopping list:
 *  1. scales every quantity to the number of people,
 *  2. skips what is already in the pantry,
 *  3. adds up the same ingredient across recipes (2 x 100 g flour = 200 g),
 *  4. sorts by supermarket aisle.
 * Pure Kotlin, no Android: fully unit-tested.
 */
object ShoppingListBuilder {

    fun build(recipes: List<PlannedRecipe>, skipPantry: Boolean = true): List<ShoppingDraft> {
        val drafts = LinkedHashMap<DraftKey, ShoppingDraft>()
        for (recipe in recipes) {
            val factor = Quantities.scaleFactor(recipe.baseServings, recipe.targetServings)
            for (line in recipe.lines) {
                if (skipPantry && line.ingredient.inPantry) continue
                val (quantity, unit) = Quantities.normalize(line.quantity * factor, line.unit)
                val key = DraftKey(line.ingredient.id, unit)
                val previous = drafts[key]
                drafts[key] = if (previous == null) {
                    ShoppingDraft(
                        ingredientId = line.ingredient.id,
                        name = line.ingredient.name,
                        emoji = line.ingredient.emoji,
                        aisle = line.ingredient.aisle,
                        quantity = quantity,
                        unit = unit,
                        note = recipe.title
                    )
                } else {
                    previous.copy(
                        quantity = previous.quantity + quantity,
                        note = mergeNotes(previous.note, recipe.title)
                    )
                }
            }
        }
        return drafts.values.sortedWith(compareBy({ it.aisle.ordinal }, { it.name.lowercase() }))
    }

    fun mergeNotes(existing: String, addition: String): String {
        if (existing.isBlank()) return addition
        if (addition.isBlank()) return existing
        val parts = existing.split(", ")
        return if (addition in parts) existing else "$existing, $addition"
    }
}
