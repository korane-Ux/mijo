package com.mijo.recipebox.ui.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.domain.voice.StepTimers
import com.mijo.recipebox.ui.AppViewModelProvider
import com.mijo.recipebox.ui.components.DishStyle
import com.mijo.recipebox.ui.components.EmptyState
import com.mijo.recipebox.ui.components.dishStyle
import com.mijo.recipebox.ui.components.FavoriteButton
import com.mijo.recipebox.ui.components.MijoMood
import com.mijo.recipebox.ui.components.RecipeVisual
import com.mijo.recipebox.ui.components.ServingsStepper
import com.mijo.recipebox.ui.theme.Cream
import com.mijo.recipebox.ui.theme.Herb
import com.mijo.recipebox.ui.theme.HerbSoft
import com.mijo.recipebox.ui.theme.Ink
import com.mijo.recipebox.ui.theme.InkSoft
import com.mijo.recipebox.ui.theme.Tomato
import com.mijo.recipebox.ui.theme.TomatoDeep
import com.mijo.recipebox.ui.theme.TomatoSoft
import com.mijo.recipebox.ui.theme.recipeTint

@Composable
fun RecipeDetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onCook: (Long, Int) -> Unit,
    onDeleted: () -> Unit,
    viewModel: RecipeDetailViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }

    val recipe = state.recipe
    if (state.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Tomato) }
        return
    }
    if (recipe == null) {
        Box(Modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.Center) {
            EmptyState(MijoMood.THINKING, "Recipe not found", "It may have been deleted.", actionLabel = "Go back", onAction = onBack)
        }
        return
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Hero(
                recipe = recipe,
                onBack = onBack,
                onToggleFavorite = viewModel::toggleFavorite,
                onEdit = { onEdit(recipe.id) },
                onDelete = { confirmDelete = true }
            )
            Column(
                Modifier
                    .offset(y = (-36).dp)
                    .clip(RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        recipe.title,
                        style = MaterialTheme.typography.headlineLarge,
                        modifier = Modifier.weight(1f).testTag("detail_title")
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Ink, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${recipe.durationMinutes} min", style = MaterialTheme.typography.titleSmall)
                }
                if (recipe.description.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(recipe.description, style = MaterialTheme.typography.bodyMedium, color = InkSoft)
                }
                Spacer(Modifier.height(18.dp))
                TabSwitch(state.tab, viewModel::selectTab)
                Spacer(Modifier.height(16.dp))
                StatsCard(recipe, state.lines.size)
                Spacer(Modifier.height(20.dp))

                AnimatedContent(
                    targetState = state.tab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "tab"
                ) { tab ->
                    when (tab) {
                        DetailTab.INGREDIENTS -> IngredientsSection(state, viewModel)
                        DetailTab.STEPS -> StepsSection(recipe.steps)
                    }
                }
                Spacer(Modifier.height(110.dp))
            }
        }

        BottomActions(
            missing = state.missingCount,
            onAddToList = viewModel::addToShoppingList,
            onCook = { onCook(recipe.id, state.servings) },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp).navigationBarsPadding())
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this recipe?") },
            text = { Text("“${recipe.title}” will be removed from your recipe box. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; viewModel.delete(onDeleted) }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun Hero(
    recipe: RecipeEntity,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val photo = dishStyle(recipe) == DishStyle.PHOTO
    Box(Modifier.fillMaxWidth().height(340.dp).background(recipeTint(recipe.tint))) {
        if (photo) {
            RecipeVisual(recipe, Modifier.matchParentSize(), emojiSize = 150.sp)
            // soft shade so the round buttons stay readable on any photo
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.30f), Color.Transparent)))
            )
        } else {
            RecipeVisual(recipe, Modifier.align(Alignment.Center).offset(y = 6.dp).size(250.dp), emojiSize = 150.sp)
        }
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleAction(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
            Spacer(Modifier.weight(1f))
            FavoriteButton(recipe.isFavorite, onToggleFavorite, size = 44.dp)
            Spacer(Modifier.width(10.dp))
            Box {
                CircleAction(Icons.Rounded.MoreVert, "More options") { menu = true }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = { menu = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { menu = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun CircleAction(icon: ImageVector, description: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = Color.White, shadowElevation = 2.dp, modifier = Modifier.size(44.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = description, tint = Ink) }
    }
}

@Composable
private fun TabSwitch(selected: DetailTab, onSelect: (DetailTab) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(DetailTab.INGREDIENTS to "Ingredients", DetailTab.STEPS to "Recipe").forEach { (tab, label) ->
            val isSelected = tab == selected
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (isSelected) Color.White else Ink,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) Tomato else Color.White)
                    .border(1.dp, if (isSelected) Tomato else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(50))
                    .clickable { onSelect(tab) }
                    .padding(horizontal = 22.dp, vertical = 10.dp)
                    .testTag("tab_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun StatsCard(recipe: RecipeEntity, ingredientCount: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Stat(if (recipe.caloriesPerServing > 0) "${recipe.caloriesPerServing}" else "—", "kcal / serving")
        Stat("$ingredientCount", "ingredients")
        Stat("${recipe.steps.size}", "steps")
        Stat(recipe.category.emoji, recipe.category.label)
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = InkSoft)
    }
}

@Composable
private fun IngredientsSection(state: DetailUiState, viewModel: RecipeDetailViewModel) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${state.lines.size} ingredients",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            ServingsStepper(state.servings, viewModel::setServings)
        }
        Spacer(Modifier.height(12.dp))
        state.lines.forEach { display ->
            val ingredient = display.line.ingredient
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                    .clickable { viewModel.togglePantry(display.line) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Cream),
                    contentAlignment = Alignment.Center
                ) { Text(ingredient.emoji, fontSize = 24.sp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(ingredient.name, style = MaterialTheme.typography.titleMedium)
                    Text(display.quantityText, style = MaterialTheme.typography.bodySmall, color = InkSoft)
                }
                if (ingredient.inPantry) {
                    Text("At home", style = MaterialTheme.typography.labelMedium, color = Herb)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Rounded.CheckCircle, contentDescription = "In your pantry", tint = Herb)
                } else {
                    Icon(Icons.Rounded.RadioButtonUnchecked, contentDescription = "Not in your pantry", tint = MaterialTheme.colorScheme.outline)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Tip: tap an ingredient to mark it as already at home.",
            style = MaterialTheme.typography.bodySmall,
            color = InkSoft
        )
    }
}

@Composable
private fun StepsSection(steps: List<String>) {
    Column {
        Text("${steps.size} steps", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        steps.forEachIndexed { index, step ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(TomatoSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${index + 1}", style = MaterialTheme.typography.titleSmall, color = TomatoDeep)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(step, style = MaterialTheme.typography.bodyLarge)
                    StepTimers.minutesIn(step)?.let { minutes ->
                        Spacer(Modifier.height(6.dp))
                        Row(
                            Modifier.clip(RoundedCornerShape(50)).background(HerbSoft).padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = Herb, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("$minutes min timer in cook mode", style = MaterialTheme.typography.labelSmall, color = Herb)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomActions(missing: Int, onAddToList: () -> Unit, onCook: () -> Unit, modifier: Modifier = Modifier) {
    Surface(color = Color.White, shadowElevation = 12.dp, modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onAddToList,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.height(54.dp).testTag("add_to_list")
            ) {
                Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, tint = Ink)
                Spacer(Modifier.width(6.dp))
                Text(if (missing > 0) "$missing missing" else "List", color = Ink)
            }
            Button(
                onClick = onCook,
                colors = ButtonDefaults.buttonColors(containerColor = Tomato),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.weight(1f).height(54.dp).testTag("start_cooking")
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Start cooking", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
