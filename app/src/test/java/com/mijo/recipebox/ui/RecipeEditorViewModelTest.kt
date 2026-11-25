package com.mijo.recipebox.ui

import androidx.lifecycle.SavedStateHandle
import com.mijo.recipebox.data.local.entity.MeasureUnit
import com.mijo.recipebox.fakes.FakeRecipeRepository
import com.mijo.recipebox.fakes.MainDispatcherRule
import com.mijo.recipebox.ui.editor.RecipeEditorViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RecipeEditorViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeRecipeRepository()
    private fun newViewModel() = RecipeEditorViewModel(SavedStateHandle(mapOf("recipeId" to -1L)), repository)

    @Test
    fun saveWithoutTitle_showsErrors_andDoesNotSave() {
        val vm = newViewModel()

        vm.save { _, _ -> }

        assertTrue(vm.state.value.titleError)
        assertTrue(vm.state.value.ingredientsError)
        assertEquals(0, repository.saveCount)
    }

    @Test
    fun saveValidRecipe_parsesQuantities_andReportsNewRecipe() {
        val vm = newViewModel()
        vm.onTitleChange("Crêpes")
        val row = vm.state.value.ingredients.first()
        vm.updateIngredient(row.copy(name = "Flour", quantity = "1/2", unit = MeasureUnit.CUP))
        vm.updateStep(vm.state.value.steps.first().key, "Mix everything")

        var savedId = -1L
        var wasNew = false
        vm.save { id, isNew -> savedId = id; wasNew = isNew }

        assertEquals(1, repository.saveCount)
        assertEquals(0.5, repository.lastSavedDrafts.single().quantity, 0.001)
        assertEquals(MeasureUnit.CUP, repository.lastSavedDrafts.single().unit)
        assertTrue(savedId > 0)
        assertTrue(wasNew)
        assertEquals("Crêpes", repository.recipes.value.single().title)
    }

    @Test
    fun emptyIngredientRows_areIgnoredAtSave() {
        val vm = newViewModel()
        vm.onTitleChange("Toast")
        vm.updateIngredient(vm.state.value.ingredients.first().copy(name = "Bread", quantity = "2"))
        vm.addIngredient() // stays empty
        vm.updateStep(vm.state.value.steps.first().key, "Toast it")

        vm.save { _, _ -> }

        assertEquals(1, repository.lastSavedDrafts.size)
    }

    @Test
    fun removingTheLastStep_keepsOneEmptyStep() {
        val vm = newViewModel()
        vm.removeStep(vm.state.value.steps.first().key)
        assertEquals(1, vm.state.value.steps.size)
        assertFalse(vm.state.value.isValid)
    }
}
