package com.mijo.recipebox.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mijo.recipebox.data.local.entity.RecipeCategory
import com.mijo.recipebox.ui.AppViewModelProvider
import com.mijo.recipebox.ui.components.EmptyState
import com.mijo.recipebox.ui.components.Mijo
import com.mijo.recipebox.ui.components.MijoMood
import com.mijo.recipebox.ui.components.Pill
import com.mijo.recipebox.ui.components.RecipeCard
import com.mijo.recipebox.ui.components.SectionHeader
import com.mijo.recipebox.ui.theme.Ink
import com.mijo.recipebox.ui.theme.InkSoft
import com.mijo.recipebox.ui.theme.SaffronSoft
import com.mijo.recipebox.ui.theme.Tomato
import java.util.Calendar

@Composable
fun HomeScreen(
    onOpenRecipe: (Long) -> Unit,
    onAddRecipe: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenChef: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    if (state.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Tomato) }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding().testTag("home_list"),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        item(key = "header") {
            HomeHeader(state.userName, onAddRecipe)
        }
        item(key = "search") {
            FakeSearchBar(onOpenSearch, Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        }
        item(key = "mijo") {
            AskMijoCard(onOpenChef, Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
        }

        if (state.cookNow.isNotEmpty()) {
            item(key = "cookNowTitle") {
                SectionHeader("Cook with what you have", Modifier.padding(start = 20.dp, end = 12.dp, top = 16.dp))
            }
            item(key = "cookNowRow") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(state.cookNow, key = { "now_${it.recipe.id}" }) { item ->
                        RecipeCard(
                            recipe = item.recipe,
                            onClick = { onOpenRecipe(item.recipe.id) },
                            onToggleFavorite = { viewModel.toggleFavorite(item.recipe) },
                            badge = if (item.have == item.total) "✓ All at home" else "${item.have}/${item.total} at home",
                            modifier = Modifier.width(176.dp)
                        )
                    }
                }
            }
        }

        if (state.favorites.isNotEmpty()) {
            item(key = "favTitle") {
                SectionHeader("Your favorites ♥", Modifier.padding(start = 20.dp, end = 12.dp, top = 12.dp))
            }
            item(key = "favRow") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(state.favorites, key = { "fav_${it.id}" }) { recipe ->
                        RecipeCard(
                            recipe = recipe,
                            onClick = { onOpenRecipe(recipe.id) },
                            onToggleFavorite = { viewModel.toggleFavorite(recipe) },
                            modifier = Modifier.width(176.dp)
                        )
                    }
                }
            }
        }

        item(key = "allTitle") {
            SectionHeader("All recipes", Modifier.padding(start = 20.dp, end = 12.dp, top = 12.dp))
        }
        item(key = "categories") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Pill("All", selected = state.selectedCategory == null, onClick = { viewModel.selectCategory(null) })
                }
                items(RecipeCategory.entries) { category ->
                    Pill(
                        category.label,
                        leading = category.emoji,
                        selected = state.selectedCategory == category,
                        onClick = { viewModel.selectCategory(category) }
                    )
                }
            }
        }

        if (state.recipes.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    mood = MijoMood.THINKING,
                    title = "Nothing here yet",
                    message = "Add your first recipe and Mijo will take care of the rest.",
                    actionLabel = "Add a recipe",
                    onAction = onAddRecipe
                )
            }
        } else {
            val rows = state.recipes.chunked(2)
            items(rows, key = { row -> "row_" + row.joinToString("_") { it.id.toString() } }) { row ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    row.forEach { recipe ->
                        RecipeCard(
                            recipe = recipe,
                            onClick = { onOpenRecipe(recipe.id) },
                            onToggleFavorite = { viewModel.toggleFavorite(recipe) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(userName: String, onAddRecipe: () -> Unit) {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when (hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(
                if (userName.isBlank()) "$greeting 👋" else "$greeting, $userName 👋",
                style = MaterialTheme.typography.bodyLarge,
                color = InkSoft
            )
            Spacer(Modifier.height(4.dp))
            Text("What are we\ncooking today?", style = MaterialTheme.typography.displaySmall, color = Ink)
        }
        Surface(
            onClick = onAddRecipe,
            shape = CircleShape,
            color = Ink,
            modifier = Modifier.size(48.dp).testTag("add_recipe")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Add, contentDescription = "Add a recipe", tint = Color.White)
            }
        }
    }
}

@Composable
private fun FakeSearchBar(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = Color.White, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = InkSoft)
            Spacer(Modifier.width(10.dp))
            Text("Search a recipe or an ingredient", style = MaterialTheme.typography.bodyLarge, color = InkSoft)
        }
    }
}

@Composable
private fun AskMijoCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(onClick = onClick, shape = RoundedCornerShape(28.dp), color = SaffronSoft, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 20.dp, top = 8.dp, bottom = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("No idea for tonight?", style = MaterialTheme.typography.headlineSmall, color = Ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Ask Mijo: “What can I cook with eggs?”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSoft
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Chat with Mijo →",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Tomato)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
            Mijo(MijoMood.HELLO, Modifier.size(118.dp))
        }
    }
}
