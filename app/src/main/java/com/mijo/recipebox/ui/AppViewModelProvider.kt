package com.mijo.recipebox.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mijo.recipebox.RecipeBoxApp
import com.mijo.recipebox.ui.chef.ChefViewModel
import com.mijo.recipebox.ui.cook.CookModeViewModel
import com.mijo.recipebox.ui.detail.RecipeDetailViewModel
import com.mijo.recipebox.ui.editor.RecipeEditorViewModel
import com.mijo.recipebox.ui.home.HomeViewModel
import com.mijo.recipebox.ui.onboarding.OnboardingViewModel
import com.mijo.recipebox.ui.pantry.PantryViewModel
import com.mijo.recipebox.ui.search.SearchViewModel
import com.mijo.recipebox.ui.shopping.ShoppingViewModel

/** Creates every ViewModel with its dependencies taken from the AppContainer. */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { OnboardingViewModel(app().container.preferences) }
        initializer { HomeViewModel(app().container.recipeRepository, app().container.preferences) }
        initializer { SearchViewModel(app().container.recipeRepository) }
        initializer {
            RecipeDetailViewModel(
                createSavedStateHandle(),
                app().container.recipeRepository,
                app().container.shoppingRepository,
                app().container.preferences
            )
        }
        initializer { RecipeEditorViewModel(createSavedStateHandle(), app().container.recipeRepository) }
        initializer {
            CookModeViewModel(createSavedStateHandle(), app().container.recipeRepository, app().container.preferences)
        }
        initializer { ShoppingViewModel(app().container.shoppingRepository, app().container.recipeRepository) }
        initializer { PantryViewModel(app().container.recipeRepository) }
        initializer { ChefViewModel(app().container.sousChef, app().container.preferences) }
    }
}

fun CreationExtras.app(): RecipeBoxApp =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as RecipeBoxApp
