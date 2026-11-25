package com.mijo.recipebox.ui.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mijo.recipebox.data.local.entity.IngredientEntity
import com.mijo.recipebox.data.local.entity.MeasureUnit
import com.mijo.recipebox.data.local.entity.RecipeCategory
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.data.repository.IngredientDraft
import com.mijo.recipebox.data.repository.RecipeRepository
import com.mijo.recipebox.domain.shopping.Quantities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditorIngredientRow(
    val key: Long,
    val name: String = "",
    val quantity: String = "",
    val unit: MeasureUnit = MeasureUnit.GRAM
) {
    val isValid: Boolean get() = name.isNotBlank() && Quantities.parse(quantity) != null
}

data class EditorStep(val key: Long, val text: String = "")

data class EditorUiState(
    val id: Long = 0,
    val title: String = "",
    val description: String = "",
    val category: RecipeCategory = RecipeCategory.MAIN,
    val minutes: String = "20",
    val servings: Int = 2,
    val calories: String = "",
    val emoji: String = "🍲",
    val tint: Int = 0,
    val imageUrl: String = "",
    val ingredients: List<EditorIngredientRow> = listOf(EditorIngredientRow(1)),
    val steps: List<EditorStep> = listOf(EditorStep(2)),
    val knownIngredients: List<IngredientEntity> = emptyList(),
    val original: RecipeEntity? = null,
    val isNew: Boolean = true,
    val isSaving: Boolean = false,
    val showErrors: Boolean = false
) {
    val titleError: Boolean get() = showErrors && title.isBlank()
    val ingredientsError: Boolean get() = showErrors && ingredients.none { it.isValid }
    val stepsError: Boolean get() = showErrors && steps.none { it.text.isNotBlank() }
    val isValid: Boolean
        get() = title.isNotBlank() && ingredients.any { it.isValid } && steps.any { it.text.isNotBlank() }
}

class RecipeEditorViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: RecipeRepository
) : ViewModel() {

    private val recipeId: Long = savedStateHandle.get<Long>("recipeId") ?: -1L
    private var nextKey = 100L
    private fun key() = nextKey++

    private val _state = MutableStateFlow(EditorUiState(isNew = recipeId <= 0))
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeIngredients().collect { list -> _state.update { it.copy(knownIngredients = list) } }
        }
        if (recipeId > 0) {
            viewModelScope.launch {
                val detail = repository.getRecipeDetail(recipeId) ?: return@launch
                val r = detail.recipe
                _state.update {
                    it.copy(
                        id = r.id,
                        title = r.title,
                        description = r.description,
                        category = r.category,
                        minutes = r.durationMinutes.toString(),
                        servings = r.servings,
                        calories = if (r.caloriesPerServing > 0) r.caloriesPerServing.toString() else "",
                        emoji = r.emoji,
                        tint = r.tint,
                        imageUrl = r.imageUrl.orEmpty(),
                        ingredients = detail.lines.map { line ->
                            EditorIngredientRow(
                                key = key(),
                                name = line.ingredient.name,
                                quantity = Quantities.formatNumber(line.quantity, line.unit),
                                unit = line.unit
                            )
                        }.ifEmpty { listOf(EditorIngredientRow(key())) },
                        steps = r.steps.map { EditorStep(key(), it) }.ifEmpty { listOf(EditorStep(key())) },
                        original = r,
                        isNew = false
                    )
                }
            }
        }
    }

    fun onTitleChange(v: String) = _state.update { it.copy(title = v) }
    fun onDescriptionChange(v: String) = _state.update { it.copy(description = v) }
    fun onCategoryChange(v: RecipeCategory) = _state.update { it.copy(category = v) }
    fun onMinutesChange(v: String) = _state.update { it.copy(minutes = v.filter(Char::isDigit).take(4)) }
    fun onCaloriesChange(v: String) = _state.update { it.copy(calories = v.filter(Char::isDigit).take(5)) }
    fun onServingsChange(v: Int) = _state.update { it.copy(servings = v) }
    fun onEmojiChange(v: String) = _state.update { it.copy(emoji = v) }
    fun onTintChange(v: Int) = _state.update { it.copy(tint = v) }
    fun onImageUrlChange(v: String) = _state.update { it.copy(imageUrl = v.trim()) }

    fun addIngredient() = _state.update { it.copy(ingredients = it.ingredients + EditorIngredientRow(key())) }
    fun removeIngredient(key: Long) = _state.update { s ->
        val left = s.ingredients.filterNot { it.key == key }
        s.copy(ingredients = left.ifEmpty { listOf(EditorIngredientRow(key())) })
    }
    fun updateIngredient(row: EditorIngredientRow) = _state.update { s ->
        s.copy(ingredients = s.ingredients.map { if (it.key == row.key) row else it })
    }

    fun addStep() = _state.update { it.copy(steps = it.steps + EditorStep(key())) }
    fun removeStep(key: Long) = _state.update { s ->
        val left = s.steps.filterNot { it.key == key }
        s.copy(steps = left.ifEmpty { listOf(EditorStep(key())) })
    }
    fun updateStep(key: Long, text: String) = _state.update { s ->
        s.copy(steps = s.steps.map { if (it.key == key) it.copy(text = text) else it })
    }

    /** Validates, then saves recipe + ingredient lines in one Room transaction. */
    fun save(onSaved: (id: Long, isNew: Boolean) -> Unit) {
        val s = _state.value
        if (!s.isValid) {
            _state.update { it.copy(showErrors = true) }
            return
        }
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val base = s.original ?: RecipeEntity(title = s.title)
            val recipe = base.copy(
                id = s.id,
                title = s.title.trim(),
                description = s.description.trim(),
                category = s.category,
                durationMinutes = s.minutes.toIntOrNull()?.coerceAtLeast(1) ?: 20,
                servings = s.servings,
                caloriesPerServing = s.calories.toIntOrNull() ?: 0,
                steps = s.steps.map { it.text.trim() }.filter { it.isNotEmpty() },
                emoji = s.emoji,
                tint = s.tint,
                imageUrl = s.imageUrl.takeIf { it.startsWith("http") }
            )
            val drafts = s.ingredients.filter { it.isValid }.map {
                IngredientDraft(name = it.name, quantity = Quantities.parse(it.quantity) ?: 1.0, unit = it.unit)
            }
            val id = repository.saveRecipe(recipe, drafts)
            _state.update { it.copy(isSaving = false) }
            onSaved(id, s.isNew)
        }
    }
}
