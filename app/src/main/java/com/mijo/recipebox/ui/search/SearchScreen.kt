package com.mijo.recipebox.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mijo.recipebox.data.local.entity.RecipeCategory
import com.mijo.recipebox.ui.AppViewModelProvider
import com.mijo.recipebox.ui.components.EmptyState
import com.mijo.recipebox.ui.components.MijoMood
import com.mijo.recipebox.ui.components.Pill
import com.mijo.recipebox.ui.components.RecipeRow
import com.mijo.recipebox.ui.theme.InkSoft
import com.mijo.recipebox.ui.theme.Tomato

@Composable
fun SearchScreen(
    onOpenRecipe: (Long) -> Unit,
    viewModel: SearchViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        item(key = "title") {
            Text(
                "Search",
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp)
            )
        }
        item(key = "field") {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text("Pizza, eggs, curry...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Tomato,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).testTag("search_field")
            )
        }
        item(key = "catLabel") { FilterLabel("Category") }
        item(key = "categories") {
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RecipeCategory.entries) { category ->
                    Pill(
                        category.label,
                        leading = category.emoji,
                        selected = state.category == category,
                        onClick = { viewModel.onCategoryClick(category) }
                    )
                }
            }
        }
        item(key = "ingLabel") { FilterLabel("Must contain") }
        item(key = "ingredients") {
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.ingredients, key = { it.id }) { ingredient ->
                    Pill(
                        ingredient.name,
                        leading = ingredient.emoji,
                        selected = ingredient.id in state.selectedIngredientIds,
                        onClick = { viewModel.onIngredientClick(ingredient.id) }
                    )
                }
            }
        }
        item(key = "count") {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    when (state.results.size) {
                        0 -> "No recipe"
                        1 -> "1 recipe"
                        else -> "${state.results.size} recipes"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).testTag("search_count")
                )
                if (state.hasFilters) {
                    TextButton(onClick = viewModel::clearFilters) { Text("Clear filters", color = Tomato) }
                }
            }
        }
        if (state.results.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    mood = MijoMood.THINKING,
                    title = "Hmm, nothing matches",
                    message = "Try fewer ingredients or another category."
                )
            }
        } else {
            items(state.results, key = { "res_${it.id}" }) { recipe ->
                RecipeRow(
                    recipe = recipe,
                    onClick = { onOpenRecipe(recipe.id) },
                    onToggleFavorite = { viewModel.toggleFavorite(recipe) },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun FilterLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = InkSoft,
        modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 8.dp)
    )
}
