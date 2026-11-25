package com.mijo.recipebox.domain

import com.mijo.recipebox.data.local.entity.IngredientEntity
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.data.local.entity.RecipeWithIngredientList
import com.mijo.recipebox.domain.chef.ChefAction
import com.mijo.recipebox.domain.chef.ChefBrain
import com.mijo.recipebox.domain.chef.ChefKnowledge
import com.mijo.recipebox.domain.chef.Conversions
import com.mijo.recipebox.domain.chef.IngredientMatcher
import com.mijo.recipebox.domain.chef.PantryMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChefBrainTest {

    private val eggs = IngredientEntity(1, "Eggs", inPantry = true)
    private val avocado = IngredientEntity(2, "Avocado", inPantry = false)
    private val bread = IngredientEntity(3, "Bread", inPantry = true)
    private val flour = IngredientEntity(4, "Flour", inPantry = true)
    private val milk = IngredientEntity(5, "Milk", inPantry = true)
    private val parmesan = IngredientEntity(6, "Parmesan", inPantry = false)
    private val spaghetti = IngredientEntity(7, "Spaghetti", inPantry = true)

    private val toast = RecipeWithIngredientList(RecipeEntity(10, "Avocado Toast"), listOf(bread, avocado, eggs))
    private val pancakes = RecipeWithIngredientList(RecipeEntity(11, "Fluffy Pancakes", isFavorite = true), listOf(flour, milk, eggs))
    private val pasta = RecipeWithIngredientList(RecipeEntity(12, "Spaghetti Aglio e Olio"), listOf(spaghetti, parmesan))

    private val knowledge = ChefKnowledge(
        recipes = listOf(toast, pancakes, pasta),
        ingredients = listOf(eggs, avocado, bread, flour, milk, parmesan, spaghetti),
        userName = "Randy"
    )

    @Test
    fun cookWithIngredients_ranksRecipesUsingThem() {
        val reply = ChefBrain.reply("What can I cook with eggs and avocado?", knowledge)
        assertEquals(10L, reply.recipeIds.first())
        assertTrue(reply.handled)
    }

    @Test
    fun frenchQuestion_getsFrenchAnswer() {
        val reply = ChefBrain.reply("Qu'est-ce que je peux faire avec des œufs ?", knowledge)
        assertTrue(reply.text.startsWith("Avec"))
        assertTrue(reply.recipeIds.isNotEmpty())
    }

    @Test
    fun pantryQuestion_suggestsFullyAvailableRecipeFirst() {
        val reply = ChefBrain.reply("What can I cook now?", knowledge)
        assertEquals(11L, reply.recipeIds.first()) // pancakes: everything at home
    }

    @Test
    fun substitution_isAnswered() {
        val reply = ChefBrain.reply("I need a substitute for butter", knowledge)
        assertTrue(reply.text.contains("oil"))
    }

    @Test
    fun addToList_extractsItemsAndCreatesAction() {
        val reply = ChefBrain.reply("Add milk and eggs to my shopping list", knowledge)
        val action = reply.action as ChefAction.AddToShoppingList
        assertEquals(listOf("Milk", "Eggs"), action.items)
    }

    @Test
    fun addToList_inFrench() {
        assertEquals(listOf("Lait"), ChefBrain.extractListItems("Ajoute du lait à ma liste"))
    }

    @Test
    fun favorites_areListed() {
        val reply = ChefBrain.reply("show my favorites", knowledge)
        assertEquals(listOf(11L), reply.recipeIds)
    }

    @Test
    fun surprise_returnsOneRecipe() {
        val reply = ChefBrain.reply("surprise me", knowledge, Random(42))
        assertEquals(1, reply.recipeIds.size)
    }

    @Test
    fun greeting_usesTheUserName() {
        assertTrue(ChefBrain.reply("hello", knowledge).text.contains("Randy"))
    }

    @Test
    fun unknownQuestion_isNotHandled_soGeminiCanTakeOver() {
        assertFalse(ChefBrain.reply("Who won the football world cup?", knowledge).handled)
    }

    @Test
    fun conversions_temperatureAndVolume() {
        assertEquals("350 °F ≈ 177 °C. Oven ready?", Conversions.answer("350 °F in °C", french = false))
        assertTrue(Conversions.answer("180°C en fahrenheit", french = true)!!.contains("356 °F"))
        assertEquals("2 cup ≈ 480 ml", Conversions.answer("convert 2 cups to ml", french = false))
        assertEquals("1 tbsp ≈ 15 ml", Conversions.answer("how many ml in a tablespoon", french = false))
        assertTrue(Conversions.answer("how many grams in a cup", french = false)!!.startsWith("It depends"))
        assertNull(Conversions.answer("I like pancakes", french = false))
    }

    @Test
    fun ingredientMatcher_understandsFrenchAliasesAndPlurals() {
        val found = IngredientMatcher.find("j'ai des oeufs, du pain et un avocat", knowledge.ingredients)
        assertEquals(setOf("Eggs", "Bread", "Avocado"), found.map { it.name }.toSet())
    }

    @Test
    fun pantryMatcher_computesMissingIngredients() {
        val best = PantryMatcher.rank(listOf(toast)).single()
        assertEquals(2, best.have)
        assertEquals(listOf("Avocado"), best.missing.map { it.name })
        assertNotNull(best.ratio)
    }
}
