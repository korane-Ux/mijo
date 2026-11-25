package com.mijo.recipebox.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mijo.recipebox.data.local.entity.IngredientEntity
import com.mijo.recipebox.data.local.entity.RecipeCategory
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.data.repository.RecipeRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val category: RecipeCategory? = null,
    val selectedIngredientIds: Set<Long> = emptySet(),
    val ingredients: List<IngredientEntity> = emptyList(),
    val results: List<RecipeEntity> = emptyList()
) {
    val hasFilters: Boolean get() = query.isNotBlank() || category != null || selectedIngredientIds.isNotEmpty()
}

private data class SearchParams(val query: String, val category: RecipeCategory?, val ingredientIds: Set<Long>)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class SearchViewModel(private val repository: RecipeRepository) : ViewModel() {

    private val query = MutableStateFlow("")
    private val category = MutableStateFlow<RecipeCategory?>(null)
    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())

    private val results = combine(query.debounce(200), category, selectedIds) { q, c, ids -> SearchParams(q, c, ids) }
        .flatMapLatest { params -> repository.searchRecipes(params.query, params.category, params.ingredientIds.toList()) }

    val state: StateFlow<SearchUiState> = combine(
        query, category, selectedIds, repository.observeIngredients(), results
    ) { q, c, ids, ingredients, found ->
        SearchUiState(
            query = q,
            category = c,
            selectedIngredientIds = ids,
            // selected ingredients first so the user sees their filters
            ingredients = ingredients.sortedByDescending { it.id in ids },
            results = found
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    fun onQueryChange(value: String) { query.value = value }

    fun onCategoryClick(value: RecipeCategory?) {
        category.value = if (category.value == value) null else value
    }

    fun onIngredientClick(id: Long) {
        selectedIds.value = selectedIds.value.let { if (id in it) it - id else it + id }
    }

    fun clearFilters() {
        query.value = ""
        category.value = null
        selectedIds.value = emptySet()
    }

    fun toggleFavorite(recipe: RecipeEntity) {
        viewModelScope.launch { repository.setFavorite(recipe.id, !recipe.isFavorite) }
    }
}
