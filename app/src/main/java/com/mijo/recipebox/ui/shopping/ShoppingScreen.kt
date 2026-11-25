package com.mijo.recipebox.ui.shopping

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.data.local.entity.ShoppingItemEntity
import com.mijo.recipebox.domain.shopping.Quantities
import com.mijo.recipebox.ui.AppViewModelProvider
import com.mijo.recipebox.ui.components.EmptyState
import com.mijo.recipebox.ui.components.MijoMood
import com.mijo.recipebox.ui.components.ServingsStepper
import com.mijo.recipebox.ui.theme.Cream
import com.mijo.recipebox.ui.theme.Herb
import com.mijo.recipebox.ui.theme.Ink
import com.mijo.recipebox.ui.theme.InkSoft
import com.mijo.recipebox.ui.theme.Tomato
import com.mijo.recipebox.ui.theme.recipeTint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingScreen(
    onOpenRecipe: (Long) -> Unit,
    viewModel: ShoppingViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var newItem by remember { mutableStateOf("") }
    var showPlanner by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

    Box(Modifier.fillMaxSize()) {
        if (state.isLoading) {
            CircularProgressIndicator(color = Tomato, modifier = Modifier.align(Alignment.Center))
        } else {
            LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 170.dp)) {
                item(key = "header") {
                    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Groceries", style = MaterialTheme.typography.displaySmall)
                            Text(
                                "${state.toBuyCount} to buy · ${state.inCart.size} in the cart",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSoft,
                                modifier = Modifier.testTag("shopping_count")
                            )
                        }
                        if (!state.isEmpty) {
                            IconButton(onClick = viewModel::clearAll) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear the whole list", tint = InkSoft)
                            }
                        }
                    }
                }
                item(key = "add") {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newItem,
                            onValueChange = { newItem = it },
                            placeholder = { Text("Add an item, e.g. Milk") },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { viewModel.addItem(newItem); newItem = "" }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Tomato,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            modifier = Modifier.weight(1f).testTag("shopping_input")
                        )
                        Spacer(Modifier.width(10.dp))
                        Surface(
                            onClick = { viewModel.addItem(newItem); newItem = "" },
                            shape = CircleShape,
                            color = Ink,
                            modifier = Modifier.size(52.dp).testTag("shopping_add")
                        ) {
                            Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, contentDescription = "Add", tint = Color.White) }
                        }
                    }
                }
                item(key = "plan") {
                    Surface(
                        onClick = { showPlanner = true },
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).testTag("plan_from_recipes")
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Herb)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Plan from recipes", style = MaterialTheme.typography.titleMedium, color = Ink)
                                Text(
                                    "Mijo adds up quantities and skips what you already have",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSoft
                                )
                            }
                        }
                    }
                }

                if (state.isEmpty) {
                    item(key = "empty") {
                        EmptyState(
                            mood = MijoMood.HAPPY,
                            title = "Nothing to buy!",
                            message = "Plan your meals from your recipes, or add items one by one."
                        )
                    }
                }

                state.sections.forEach { section ->
                    item(key = "aisle_${section.aisle.name}") {
                        Text(
                            "${section.aisle.emoji}  ${section.aisle.label}",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkSoft,
                            modifier = Modifier.padding(start = 24.dp, top = 20.dp, bottom = 6.dp)
                        )
                    }
                    items(section.items, key = { "item_${it.id}" }) { item ->
                        ShoppingRow(item, onToggle = { viewModel.toggle(item) }, onDelete = { viewModel.delete(item) })
                    }
                }

                if (state.inCart.isNotEmpty()) {
                    item(key = "cartTitle") {
                        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("✅  In the cart", style = MaterialTheme.typography.titleSmall, color = InkSoft, modifier = Modifier.weight(1f))
                            TextButton(onClick = viewModel::clearChecked) { Text("Remove", color = InkSoft) }
                        }
                    }
                    items(state.inCart, key = { "cart_${it.id}" }) { item ->
                        ShoppingRow(item, onToggle = { viewModel.toggle(item) }, onDelete = { viewModel.delete(item) })
                    }
                }
            }

            if (state.inCart.isNotEmpty()) {
                Button(
                    onClick = viewModel::doneShopping,
                    colors = ButtonDefaults.buttonColors(containerColor = Herb),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 20.dp, end = 96.dp, bottom = 20.dp)
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("done_shopping")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Done · put ${state.inCart.size} in pantry", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp))
    }

    if (showPlanner) {
        ModalBottomSheet(onDismissRequest = { showPlanner = false }, containerColor = MaterialTheme.colorScheme.surface) {
            RecipePlanner(
                recipes = state.recipes,
                onOpenRecipe = { showPlanner = false; onOpenRecipe(it) },
                onConfirm = { selection ->
                    viewModel.planRecipes(selection)
                    showPlanner = false
                }
            )
        }
    }
}

@Composable
private fun ShoppingRow(item: ShoppingItemEntity, onToggle: () -> Unit, onDelete: () -> Unit) {
    val background by animateColorAsState(if (item.checked) Cream else Color.White, label = "rowBg")
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .clickable(onClick = onToggle)
            .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = item.checked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = Herb, uncheckedColor = MaterialTheme.colorScheme.outline)
        )
        Text(item.emoji, fontSize = 22.sp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (item.checked) InkSoft else Ink,
                textDecoration = if (item.checked) TextDecoration.LineThrough else null
            )
            if (item.note.isNotBlank()) {
                Text("for ${item.note}", style = MaterialTheme.typography.bodySmall, color = InkSoft, maxLines = 1)
            }
        }
        item.quantity?.let { quantity ->
            Text(Quantities.format(quantity, item.unit), style = MaterialTheme.typography.titleSmall, color = InkSoft)
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Remove ${item.name}", tint = InkSoft, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun RecipePlanner(
    recipes: List<RecipeEntity>,
    onOpenRecipe: (Long) -> Unit,
    onConfirm: (Map<Long, Int>) -> Unit
) {
    val selection = remember { mutableStateMapOf<Long, Int>() }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
        Text("What are you cooking this week?", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text("Pick recipes and the number of people.", style = MaterialTheme.typography.bodyMedium, color = InkSoft)
        Spacer(Modifier.height(12.dp))
        LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(recipes, key = { it.id }) { recipe ->
                val selected = recipe.id in selection
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .border(if (selected) 2.dp else 1.dp, if (selected) Tomato else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        .clickable {
                            if (selected) selection.remove(recipe.id) else selection.put(recipe.id, recipe.servings)
                        }
                        .padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(recipeTint(recipe.tint)),
                            contentAlignment = Alignment.Center
                        ) { Text(recipe.emoji, fontSize = 24.sp) }
                        Spacer(Modifier.width(12.dp))
                        Text(recipe.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Checkbox(
                            checked = selected,
                            onCheckedChange = { checked -> if (checked) selection.put(recipe.id, recipe.servings) else selection.remove(recipe.id) },
                            colors = CheckboxDefaults.colors(checkedColor = Tomato)
                        )
                    }
                    if (selected) {
                        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onOpenRecipe(recipe.id) }) { Text("See recipe", color = InkSoft) }
                            Spacer(Modifier.weight(1f))
                            ServingsStepper(selection[recipe.id] ?: recipe.servings, { selection[recipe.id] = it })
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { onConfirm(selection.toMap()) },
            enabled = selection.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = Tomato),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("planner_confirm")
        ) {
            Text(
                if (selection.isEmpty()) "Select recipes" else "Add ${selection.size} recipe${if (selection.size > 1) "s" else ""} to my list",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
