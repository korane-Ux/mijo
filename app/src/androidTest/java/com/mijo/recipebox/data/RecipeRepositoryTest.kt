package com.mijo.recipebox.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mijo.recipebox.data.local.RecipeBoxDatabase
import com.mijo.recipebox.data.local.entity.MeasureUnit
import com.mijo.recipebox.data.local.entity.RecipeCategory
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.data.repository.IngredientDraft
import com.mijo.recipebox.data.repository.OfflineRecipeRepository
import com.mijo.recipebox.data.repository.OfflineShoppingRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Room integration tests on an in-memory database (real SQLite, real DAOs). */
@RunWith(AndroidJUnit4::class)
class RecipeRepositoryTest {

    private lateinit var db: RecipeBoxDatabase
    private lateinit var recipes: OfflineRecipeRepository
    private lateinit var shopping: OfflineShoppingRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, RecipeBoxDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        recipes = OfflineRecipeRepository(db)
        shopping = OfflineShoppingRepository(db)
    }

    @After
    fun tearDown() = db.close()

    private suspend fun savePancakes(): Long = recipes.saveRecipe(
        RecipeEntity(title = "Pancakes", servings = 4, category = RecipeCategory.BREAKFAST, steps = listOf("Mix", "Cook")),
        listOf(
            IngredientDraft("Flour", 200.0, MeasureUnit.GRAM),
            IngredientDraft("eggs", 2.0, MeasureUnit.PIECE, inPantry = true)
        )
    )

    @Test
    fun saveRecipe_storesIngredientLinesWithQuantities() = runTest {
        val id = savePancakes()

        val detail = recipes.getRecipeDetail(id)!!

        assertEquals(listOf("Mix", "Cook"), detail.recipe.steps)
        assertEquals(listOf("Flour", "Eggs"), detail.lines.map { it.ingredient.name })
        assertEquals(200.0, detail.lines.first().quantity, 0.001)
    }

    @Test
    fun ingredients_areSharedBetweenRecipes_caseInsensitive() = runTest {
        savePancakes()
        recipes.saveRecipe(
            RecipeEntity(title = "Omelette", steps = listOf("Whisk")),
            listOf(IngredientDraft("EGGS", 3.0, MeasureUnit.PIECE))
        )

        val all = recipes.getIngredients()

        assertEquals(2, all.size) // Flour + Eggs, not a second "EGGS"
    }

    @Test
    fun search_byIngredientAndCategory() = runTest {
        savePancakes()
        recipes.saveRecipe(RecipeEntity(title = "Salad", category = RecipeCategory.SALAD, steps = listOf("Cut")), listOf(IngredientDraft("Tomato", 2.0, MeasureUnit.PIECE)))
        val tomatoId = recipes.getIngredients().first { it.name == "Tomato" }.id

        val byIngredient = recipes.searchRecipes("", null, listOf(tomatoId)).first()
        val byCategory = recipes.searchRecipes("", RecipeCategory.BREAKFAST, emptyList()).first()
        val byText = recipes.searchRecipes("flou", null, emptyList()).first() // matches the ingredient name

        assertEquals(listOf("Salad"), byIngredient.map { it.title })
        assertEquals(listOf("Pancakes"), byCategory.map { it.title })
        assertEquals(listOf("Pancakes"), byText.map { it.title })
    }

    @Test
    fun deleteRecipe_cascadesToJunctionTable() = runTest {
        val id = savePancakes()

        recipes.deleteRecipe(id)

        assertNull(recipes.getRecipeDetail(id))
        assertTrue(db.recipeDao().getLines(id).isEmpty())
    }

    @Test
    fun favorites_areObserved() = runTest {
        val id = savePancakes()
        recipes.setFavorite(id, true)
        assertEquals(listOf("Pancakes"), recipes.observeFavorites().first().map { it.title })
    }

    @Test
    fun shoppingList_skipsPantry_scales_andMovesBoughtItemsToPantry() = runTest {
        val id = savePancakes() // flour 200 g, eggs already at home

        shopping.addRecipes(mapOf(id to 8)) // double the recipe
        val items = shopping.observeItems().first()

        assertEquals(listOf("Flour"), items.map { it.name })
        assertEquals(400.0, items.single().quantity!!, 0.001)

        shopping.setChecked(items.single().id, true)
        shopping.moveCheckedToPantry()

        assertTrue(shopping.observeItems().first().isEmpty())
        assertTrue(recipes.getIngredients().first { it.name == "Flour" }.inPantry)
    }
}
