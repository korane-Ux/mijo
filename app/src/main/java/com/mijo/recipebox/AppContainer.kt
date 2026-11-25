package com.mijo.recipebox

import android.content.Context
import android.util.Log
import com.mijo.recipebox.data.local.RecipeBoxDatabase
import com.mijo.recipebox.data.local.SeedData
import com.mijo.recipebox.data.prefs.UserPreferencesRepository
import com.mijo.recipebox.data.prefs.mijoDataStore
import com.mijo.recipebox.data.repository.OfflineRecipeRepository
import com.mijo.recipebox.data.repository.OfflineShoppingRepository
import com.mijo.recipebox.data.repository.RecipeRepository
import com.mijo.recipebox.data.repository.ShoppingRepository
import com.mijo.recipebox.domain.chef.GeminiClient
import com.mijo.recipebox.domain.chef.SousChef
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Manual dependency injection: one place that builds the object graph.
 * ViewModels receive their dependencies from here (see AppViewModelProvider).
 */
class AppContainer(context: Context) {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: RecipeBoxDatabase = RecipeBoxDatabase.build(context)
    val preferences = UserPreferencesRepository(context.mijoDataStore)
    val recipeRepository: RecipeRepository = OfflineRecipeRepository(database)
    val shoppingRepository: ShoppingRepository = OfflineShoppingRepository(database)
    val gemini = GeminiClient(BuildConfig.GEMINI_API_KEY, BuildConfig.GEMINI_MODEL)
    val sousChef = SousChef(recipeRepository, shoppingRepository, preferences, gemini)

    /** Inserts the sample recipes the very first time the app runs. */
    fun seedIfNeeded() {
        appScope.launch {
            runCatching {
                // Insert the sample recipes on first launch, and again after a database upgrade
                // (version 2 added photos), but never on top of the user's own recipes.
                if (preferences.current().seedVersion < SeedData.VERSION && recipeRepository.countRecipes() == 0) {
                    SeedData.insertInto(recipeRepository)
                    Log.i(TAG, "Seed data v${SeedData.VERSION} inserted")
                }
                preferences.markSeeded(SeedData.VERSION)
            }.onFailure { Log.e(TAG, "Seeding failed", it) }
        }
    }

    private companion object {
        const val TAG = "AppContainer"
    }
}
