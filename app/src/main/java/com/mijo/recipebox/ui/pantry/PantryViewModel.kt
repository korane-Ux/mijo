package com.mijo.recipebox.ui.pantry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mijo.recipebox.data.local.entity.Aisle
import com.mijo.recipebox.data.local.entity.IngredientEntity
import com.mijo.recipebox.data.local.entity.IngredientWithUsage
import com.mijo.recipebox.data.repository.RecipeRepository
import com.mijo.recipebox.domain.TextNormalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PantryFilter(val label: String) { ALL("All"), AT_HOME("At home"), TO_BUY("Missing") }

data class PantrySection(val aisle: Aisle, val items: List<IngredientWithUsage>)

data class PantryUiState(
    val query: String = "",
    val filter: PantryFilter = PantryFilter.ALL,
    val sections: List<PantrySection> = emptyList(),
    val atHome: Int = 0,
    val total: Int = 0,
    val isLoading: Boolean = true
)

class PantryViewModel(private val repository: RecipeRepository) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(PantryFilter.ALL)

    val state: StateFlow<PantryUiState> = combine(repository.observeIngredientsWithUsage(), query, filter) { all, q, f ->
        val needle = TextNormalizer.normalize(q)
        val visible = all.filter { item ->
            val matchesQuery = needle.isBlank() || TextNormalizer.normalize(item.ingredient.name).contains(needle)
            val matchesFilter = when (f) {
                PantryFilter.ALL -> true
                PantryFilter.AT_HOME -> item.ingredient.inPantry
                PantryFilter.TO_BUY -> !item.ingredient.inPantry
            }
            matchesQuery && matchesFilter
        }
        PantryUiState(
            query = q,
            filter = f,
            sections = visible.groupBy { it.ingredient.aisle }
                .toSortedMap(compareBy<Aisle> { it.ordinal })
                .map { (aisle, items) -> PantrySection(aisle, items) },
            atHome = all.count { it.ingredient.inPantry },
            total = all.size,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PantryUiState())

    fun onQueryChange(value: String) { query.value = value }
    fun onFilterChange(value: PantryFilter) { filter.value = value }

    fun togglePantry(ingredient: IngredientEntity) {
        viewModelScope.launch { repository.setInPantry(ingredient.id, !ingredient.inPantry) }
    }

    fun save(ingredient: IngredientEntity) {
        if (ingredient.name.isBlank()) return
        viewModelScope.launch { repository.saveIngredient(ingredient) }
    }

    fun delete(ingredient: IngredientEntity) {
        viewModelScope.launch { repository.deleteIngredient(ingredient.id) }
    }
}
