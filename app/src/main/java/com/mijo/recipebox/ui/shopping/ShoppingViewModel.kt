package com.mijo.recipebox.ui.shopping

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mijo.recipebox.data.local.entity.Aisle
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.data.local.entity.ShoppingItemEntity
import com.mijo.recipebox.data.repository.RecipeRepository
import com.mijo.recipebox.data.repository.ShoppingRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ShoppingSection(val aisle: Aisle, val items: List<ShoppingItemEntity>)

data class ShoppingUiState(
    val sections: List<ShoppingSection> = emptyList(),
    val inCart: List<ShoppingItemEntity> = emptyList(),
    val recipes: List<RecipeEntity> = emptyList(),
    val isLoading: Boolean = true
) {
    val toBuyCount: Int get() = sections.sumOf { it.items.size }
    val isEmpty: Boolean get() = toBuyCount == 0 && inCart.isEmpty()
}

class ShoppingViewModel(
    private val shopping: ShoppingRepository,
    recipes: RecipeRepository
) : ViewModel() {

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    val state: StateFlow<ShoppingUiState> = combine(shopping.observeItems(), recipes.observeRecipes()) { items, allRecipes ->
        val (checked, toBuy) = items.partition { it.checked }
        ShoppingUiState(
            sections = toBuy.groupBy { it.aisle }
                .toSortedMap(compareBy<Aisle> { it.ordinal })
                .map { (aisle, list) -> ShoppingSection(aisle, list.sortedBy { it.name.lowercase() }) },
            inCart = checked,
            recipes = allRecipes.sortedBy { it.title.lowercase() },
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShoppingUiState())

    fun addItem(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { shopping.addItem(name) }
    }

    fun toggle(item: ShoppingItemEntity) {
        viewModelScope.launch { shopping.setChecked(item.id, !item.checked) }
    }

    fun delete(item: ShoppingItemEntity) {
        viewModelScope.launch { shopping.delete(item.id) }
    }

    fun clearChecked() {
        viewModelScope.launch { shopping.clearChecked() }
    }

    fun clearAll() {
        viewModelScope.launch { shopping.clearAll() }
    }

    /** Checked items are "bought": they go to the pantry, so Mijo knows you have them. */
    fun doneShopping() {
        viewModelScope.launch {
            val moved = shopping.moveCheckedToPantry()
            _messages.send(if (moved > 0) "$moved ingredient${if (moved > 1) "s" else ""} added to your pantry 🧺" else "List cleaned up ✨")
        }
    }

    fun planRecipes(selection: Map<Long, Int>) {
        if (selection.isEmpty()) return
        viewModelScope.launch {
            val added = shopping.addRecipes(selection)
            _messages.send(
                if (added == 0) "You already have everything at home 🎉"
                else "$added line${if (added > 1) "s" else ""} added, sorted by aisle 🛒"
            )
        }
    }
}
