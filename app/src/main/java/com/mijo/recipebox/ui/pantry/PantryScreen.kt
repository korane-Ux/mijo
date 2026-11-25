package com.mijo.recipebox.ui.pantry

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mijo.recipebox.data.local.entity.Aisle
import com.mijo.recipebox.data.local.entity.IngredientEntity
import com.mijo.recipebox.data.local.entity.IngredientWithUsage
import com.mijo.recipebox.domain.IngredientGuesser
import com.mijo.recipebox.ui.AppViewModelProvider
import com.mijo.recipebox.ui.components.EmptyState
import com.mijo.recipebox.ui.components.MijoMood
import com.mijo.recipebox.ui.components.Pill
import com.mijo.recipebox.ui.theme.Cream
import com.mijo.recipebox.ui.theme.Herb
import com.mijo.recipebox.ui.theme.HerbSoft
import com.mijo.recipebox.ui.theme.Ink
import com.mijo.recipebox.ui.theme.InkSoft
import com.mijo.recipebox.ui.theme.Tomato

@Composable
fun PantryScreen(viewModel: PantryViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<IngredientWithUsage?>(null) }
    var creating by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 110.dp)) {
        item(key = "header") {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Pantry", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "${state.atHome} of ${state.total} ingredients at home",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSoft
                    )
                }
                Surface(onClick = { creating = true }, shape = CircleShape, color = Ink, modifier = Modifier.size(48.dp).testTag("add_ingredient")) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, contentDescription = "Add an ingredient", tint = Color.White) }
                }
            }
        }
        item(key = "progress") {
            LinearProgressIndicator(
                progress = { if (state.total == 0) 0f else state.atHome.toFloat() / state.total },
                color = Herb,
                trackColor = HerbSoft,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).height(8.dp).clip(RoundedCornerShape(4.dp))
            )
        }
        item(key = "search") {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text("Find an ingredient") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Tomato,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            )
        }
        item(key = "filters") {
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PantryFilter.entries) { filter ->
                    Pill(filter.label, selected = state.filter == filter, onClick = { viewModel.onFilterChange(filter) })
                }
            }
        }
        if (!state.isLoading && state.sections.isEmpty()) {
            item(key = "empty") {
                EmptyState(MijoMood.THINKING, "No ingredient here", "Try another filter or add an ingredient with +.")
            }
        }
        state.sections.forEach { section ->
            item(key = "aisle_${section.aisle.name}") {
                Text(
                    "${section.aisle.emoji}  ${section.aisle.label}",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkSoft,
                    modifier = Modifier.padding(start = 24.dp, top = 14.dp, bottom = 6.dp)
                )
            }
            items(section.items, key = { "ing_${it.ingredient.id}" }) { item ->
                PantryRow(item, onToggle = { viewModel.togglePantry(item.ingredient) }, onClick = { editing = item })
            }
        }
    }

    editing?.let { item ->
        IngredientDialog(
            initial = item.ingredient,
            usageCount = item.usageCount,
            onDismiss = { editing = null },
            onSave = { viewModel.save(it); editing = null },
            onDelete = { viewModel.delete(item.ingredient); editing = null }
        )
    }
    if (creating) {
        IngredientDialog(
            initial = null,
            usageCount = 0,
            onDismiss = { creating = false },
            onSave = { viewModel.save(it); creating = false },
            onDelete = null
        )
    }
}

@Composable
private fun PantryRow(item: IngredientWithUsage, onToggle: () -> Unit, onClick: () -> Unit) {
    val ingredient = item.ingredient
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Cream), contentAlignment = Alignment.Center) {
            Text(ingredient.emoji, fontSize = 22.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(ingredient.name, style = MaterialTheme.typography.titleMedium)
            Text(
                when (item.usageCount) {
                    0 -> "Not used in a recipe yet"
                    1 -> "Used in 1 recipe"
                    else -> "Used in ${item.usageCount} recipes"
                },
                style = MaterialTheme.typography.bodySmall,
                color = InkSoft
            )
        }
        Switch(
            checked = ingredient.inPantry,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(checkedTrackColor = Herb, checkedThumbColor = Color.White),
            modifier = Modifier.testTag("pantry_switch_${ingredient.id}")
        )
    }
}

@Composable
private fun IngredientDialog(
    initial: IngredientEntity?,
    usageCount: Int,
    onDismiss: () -> Unit,
    onSave: (IngredientEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var aisle by remember { mutableStateOf(initial?.aisle) }
    var confirmDelete by remember { mutableStateOf(false) }
    val guess = IngredientGuesser.guess(name)
    val chosenAisle = aisle ?: guess.aisle

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${initial?.name}?") },
            text = {
                Text(
                    if (usageCount > 0) "It will also be removed from $usageCount recipe${if (usageCount > 1) "s" else ""}."
                    else "This ingredient is not used in any recipe."
                )
            },
            confirmButton = { TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New ingredient" else "Edit ingredient") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    leadingIcon = { Text(initial?.emoji ?: guess.emoji, fontSize = 20.sp) },
                    modifier = Modifier.fillMaxWidth().testTag("ingredient_name")
                )
                Spacer(Modifier.height(12.dp))
                Text("Aisle", style = MaterialTheme.typography.labelLarge, color = InkSoft)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Aisle.entries) { option ->
                        Pill(option.label, selected = chosenAisle == option, leading = option.emoji, onClick = { aisle = option })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    val base = initial ?: IngredientEntity(name = name, emoji = guess.emoji)
                    onSave(base.copy(name = name, aisle = chosenAisle))
                }
            ) { Text("Save", color = Tomato) }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = { confirmDelete = true }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
