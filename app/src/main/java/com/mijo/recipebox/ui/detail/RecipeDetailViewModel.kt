package com.mijo.recipebox.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mijo.recipebox.data.local.entity.IngredientLine
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.data.prefs.UserPreferencesRepository
import com.mijo.recipebox.data.repository.RecipeRepository
import com.mijo.recipebox.data.repository.ShoppingRepository
import com.mijo.recipebox.domain.shopping.Quantities
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DetailTab { INGREDIENTS, STEPS }

data class DisplayLine(val line: IngredientLine, val quantityText: String)

data class DetailUiState(
    val recipe: RecipeEntity? = null,
    val lines: List<DisplayLine> = emptyList(),
    val servings: Int = 2,
    val tab: DetailTab = DetailTab.INGREDIENTS,
    val isLoading: Boolean = true
) {
    val missingCount: Int get() = lines.count { !it.line.ingredient.inPantry }
}

class RecipeDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: RecipeRepository,
    private val shopping: ShoppingRepository,
    preferences: UserPreferencesRepository
) : ViewModel() {

    val recipeId: Long = checkNotNull(savedStateHandle.get<Long>("recipeId"))

    private val servingsOverride = MutableStateFlow<Int?>(null)
    private val tab = MutableStateFlow(DetailTab.INGREDIENTS)
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val state: StateFlow<DetailUiState> = combine(
        repository.observeRecipe(recipeId),
        repository.observeIngredientLines(recipeId),
        servingsOverride,
        tab,
        preferences.preferences
    ) { recipe, lines, override, selectedTab, prefs ->
        val servings = override ?: prefs.defaultServings
        DetailUiState(
            recipe = recipe,
            lines = lines.map { line ->
                val scaled = Quantities.scale(line.quantity, recipe?.servings ?: servings, servings)
                DisplayLine(line, Quantities.format(scaled, line.unit))
            },
            servings = servings,
            tab = selectedTab,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState())

    fun setServings(value: Int) { servingsOverride.value = value.coerceIn(1, 12) }

    fun selectTab(value: DetailTab) { tab.value = value }

    fun toggleFavorite() {
        val recipe = state.value.recipe ?: return
        viewModelScope.launch { repository.setFavorite(recipe.id, !recipe.isFavorite) }
    }

    fun togglePantry(line: IngredientLine) {
        viewModelScope.launch { repository.setInPantry(line.ingredient.id, !line.ingredient.inPantry) }
    }

    fun addToShoppingList() {
        viewModelScope.launch {
            val added = shopping.addRecipes(mapOf(recipeId to state.value.servings))
            _messages.emit(
                if (added == 0) "You already have everything at home 🎉"
                else "$added ingredient${if (added > 1) "s" else ""} added to your groceries 🛒"
            )
        }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteRecipe(recipeId)
            onDeleted()
        }
    }
}
