package com.mijo.recipebox.domain

import com.mijo.recipebox.data.local.entity.Aisle
import com.mijo.recipebox.data.local.entity.IngredientEntity
import com.mijo.recipebox.data.local.entity.IngredientLine
import com.mijo.recipebox.data.local.entity.MeasureUnit
import com.mijo.recipebox.domain.shopping.PlannedRecipe
import com.mijo.recipebox.domain.shopping.ShoppingListBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingListBuilderTest {

    private val flour = IngredientEntity(id = 1, name = "Flour", aisle = Aisle.PANTRY, inPantry = false)
    private val eggs = IngredientEntity(id = 2, name = "Eggs", aisle = Aisle.DAIRY, inPantry = false)
    private val salt = IngredientEntity(id = 3, name = "Salt", aisle = Aisle.SPICES, inPantry = true)
    private val tomato = IngredientEntity(id = 4, name = "Tomato", aisle = Aisle.PRODUCE, inPantry = false)

    private fun line(i: IngredientEntity, q: Double, u: MeasureUnit) = IngredientLine(i, q, u)

    @Test
    fun sameIngredientInTwoRecipes_isAddedUp() {
        val pancakes = PlannedRecipe("Pancakes", 4, 4, listOf(line(flour, 200.0, MeasureUnit.GRAM)))
        val pizza = PlannedRecipe("Pizza", 2, 2, listOf(line(flour, 100.0, MeasureUnit.GRAM)))

        val result = ShoppingListBuilder.build(listOf(pancakes, pizza))

        assertEquals(1, result.size)
        assertEquals(300.0, result.first().quantity, 0.001)
        assertEquals("Pancakes, Pizza", result.first().note)
    }

    @Test
    fun quantitiesAreScaledToTheNumberOfPeople() {
        val pancakes = PlannedRecipe("Pancakes", baseServings = 4, targetServings = 2, lines = listOf(line(eggs, 2.0, MeasureUnit.PIECE)))

        val result = ShoppingListBuilder.build(listOf(pancakes))

        assertEquals(1.0, result.single().quantity, 0.001)
    }

    @Test
    fun ingredientsAlreadyInThePantry_areSkipped() {
        val recipe = PlannedRecipe("Salad", 2, 2, listOf(line(salt, 1.0, MeasureUnit.PINCH), line(tomato, 2.0, MeasureUnit.PIECE)))

        val result = ShoppingListBuilder.build(listOf(recipe), skipPantry = true)

        assertEquals(listOf("Tomato"), result.map { it.name })
    }

    @Test
    fun kilogramsAndGrams_areMergedInGrams() {
        val a = PlannedRecipe("Bread", 1, 1, listOf(line(flour, 1.0, MeasureUnit.KILOGRAM)))
        val b = PlannedRecipe("Cake", 1, 1, listOf(line(flour, 250.0, MeasureUnit.GRAM)))

        val result = ShoppingListBuilder.build(listOf(a, b))

        assertEquals(1, result.size)
        assertEquals(MeasureUnit.GRAM, result.single().unit)
        assertEquals(1250.0, result.single().quantity, 0.001)
    }

    @Test
    fun resultIsSortedBySupermarketAisle() {
        val recipe = PlannedRecipe(
            "Mix", 1, 1,
            listOf(line(flour, 100.0, MeasureUnit.GRAM), line(eggs, 2.0, MeasureUnit.PIECE), line(tomato, 1.0, MeasureUnit.PIECE))
        )

        val aisles = ShoppingListBuilder.build(listOf(recipe)).map { it.aisle }

        assertEquals(listOf(Aisle.PRODUCE, Aisle.DAIRY, Aisle.PANTRY), aisles)
    }

    @Test
    fun mergeNotes_doesNotDuplicateRecipes() {
        assertEquals("Pizza", ShoppingListBuilder.mergeNotes("Pizza", "Pizza"))
        assertTrue(ShoppingListBuilder.mergeNotes("Pizza", "Pasta").endsWith("Pasta"))
    }
}
