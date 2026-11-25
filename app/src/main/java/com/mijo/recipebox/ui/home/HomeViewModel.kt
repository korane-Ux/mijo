package com.mijo.recipebox.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mijo.recipebox.data.local.entity.RecipeCategory
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.data.prefs.UserPreferencesRepository
import com.mijo.recipebox.data.repository.RecipeRepository
import com.mijo.recipebox.domain.chef.PantryMatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CookNowItem(val recipe: RecipeEntity, val have: Int, val total: Int)

data class HomeUiState(
    val userName: String = "",
    val recipes: List<RecipeEntity> = emptyList(),
    val favorites: List<RecipeEntity> = emptyList(),
    val cookNow: List<CookNowItem> = emptyList(),
    val selectedCategory: RecipeCategory? = null,
    val isLoading: Boolean = true
)

class HomeViewModel(
    private val repository: RecipeRepository,
    preferences: UserPreferencesRepository
) : ViewModel() {

    private val selectedCategory = MutableStateFlow<RecipeCategory?>(null)

    val state: StateFlow<HomeUiState> = combine(
        repository.observeRecipes(),
        repository.observeRecipesWithIngredients(),
        preferences.preferences,
        selectedCategory
    ) { recipes, withIngredients, prefs, category ->
        HomeUiState(
            userName = prefs.userName,
            recipes = if (category == null) recipes else recipes.filter { it.category == category },
            favorites = recipes.filter { it.isFavorite },
            cookNow = PantryMatcher.rank(withIngredients)
                .filter { it.ratio >= 0.5f }
                .take(6)
                .map { CookNowItem(it.recipe.recipe, it.have, it.total) },
            selectedCategory = category,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun selectCategory(category: RecipeCategory?) {
        selectedCategory.value = if (selectedCategory.value == category) null else category
    }

    fun toggleFavorite(recipe: RecipeEntity) {
        viewModelScope.launch { repository.setFavorite(recipe.id, !recipe.isFavorite) }
    }
}
