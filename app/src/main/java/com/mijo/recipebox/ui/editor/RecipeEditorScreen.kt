package com.mijo.recipebox.ui.editor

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mijo.recipebox.data.local.entity.IngredientEntity
import com.mijo.recipebox.data.local.entity.MeasureUnit
import com.mijo.recipebox.data.local.entity.RecipeCategory
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.domain.TextNormalizer
import com.mijo.recipebox.ui.AppViewModelProvider
import com.mijo.recipebox.ui.components.Pill
import com.mijo.recipebox.ui.components.RecipeThumb
import com.mijo.recipebox.ui.components.ServingsStepper
import com.mijo.recipebox.ui.theme.Ink
import com.mijo.recipebox.ui.theme.InkSoft
import com.mijo.recipebox.ui.theme.RecipeTints
import com.mijo.recipebox.ui.theme.Tomato
import com.mijo.recipebox.ui.theme.recipeTint

private val foodEmojis = listOf(
    "🍲", "🍝", "🍕", "🍛", "🥗", "🥑", "🍳", "🥞", "🍜", "🍣", "🌮", "🍔",
    "🥘", "🍗", "🥩", "🐟", "🍤", "🥟", "🍰", "🍫", "🍪", "🍓", "🍌", "🥤"
)

@Composable
fun RecipeEditorScreen(
    onBack: () -> Unit,
    onSaved: (Long, Boolean) -> Unit,
    viewModel: RecipeEditorViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
            Text(
                if (state.isNew) "New recipe" else "Edit recipe",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { viewModel.save(onSaved) }, enabled = !state.isSaving) {
                Text("Save", color = Tomato, style = MaterialTheme.typography.titleMedium)
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
        ) {
            // --- Look of the card -------------------------------------------------
            RecipeThumb(
                recipe = RecipeEntity(
                    title = state.title,
                    emoji = state.emoji,
                    tint = state.tint,
                    imageUrl = state.imageUrl.takeIf { it.startsWith("http") }
                ),
                size = 128.dp,
                emojiSize = 64.sp,
                shape = CircleShape,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                items(foodEmojis) { emoji ->
                    val selected = emoji == state.emoji
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) Color.White else Color.Transparent)
                            .border(if (selected) 2.dp else 0.dp, if (selected) Tomato else Color.Transparent, RoundedCornerShape(14.dp))
                            .clickable { viewModel.onEmojiChange(emoji) },
                        contentAlignment = Alignment.Center
                    ) { Text(emoji, fontSize = 24.sp) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RecipeTints.forEachIndexed { index, color ->
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(if (index == state.tint) 3.dp else 1.dp, if (index == state.tint) Ink else Color(0x22000000), CircleShape)
                            .clickable { viewModel.onTintChange(index) }
                    )
                }
            }

            // --- Basics ------------------------------------------------------------
            SectionTitle("The basics")
            MijoField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                label = "Recipe name",
                isError = state.titleError,
                supporting = if (state.titleError) "Give your recipe a name" else null,
                modifier = Modifier.testTag("editor_title")
            )
            Spacer(Modifier.height(10.dp))
            MijoField(
                value = state.description,
                onValueChange = viewModel::onDescriptionChange,
                label = "Short description (optional)",
                singleLine = false
            )
            Spacer(Modifier.height(10.dp))
            MijoField(
                value = state.imageUrl,
                onValueChange = viewModel::onImageUrlChange,
                label = "Photo link (optional, https://…)",
                keyboardType = KeyboardType.Uri
            )
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RecipeCategory.entries) { category ->
                    Pill(category.label, selected = state.category == category, onClick = { viewModel.onCategoryChange(category) }, leading = category.emoji)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MijoField(
                    value = state.minutes,
                    onValueChange = viewModel::onMinutesChange,
                    label = "Minutes",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
                MijoField(
                    value = state.calories,
                    onValueChange = viewModel::onCaloriesChange,
                    label = "kcal / serving",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("This recipe serves", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                ServingsStepper(state.servings, viewModel::onServingsChange)
            }

            // --- Ingredients -------------------------------------------------------
            SectionTitle("Ingredients")
            if (state.ingredientsError) ErrorText("Add at least one ingredient with a quantity")
            state.ingredients.forEach { row ->
                IngredientRowEditor(
                    row = row,
                    known = state.knownIngredients,
                    onChange = viewModel::updateIngredient,
                    onRemove = { viewModel.removeIngredient(row.key) }
                )
            }
            AddButton("Add an ingredient", viewModel::addIngredient, Modifier.testTag("editor_add_ingredient"))

            // --- Steps -------------------------------------------------------------
            SectionTitle("Steps")
            if (state.stepsError) ErrorText("Write at least one step")
            state.steps.forEachIndexed { index, step ->
                Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier.padding(top = 14.dp).size(28.dp).clip(CircleShape).background(Ink),
                        contentAlignment = Alignment.Center
                    ) { Text("${index + 1}", color = Color.White, style = MaterialTheme.typography.labelLarge) }
                    Spacer(Modifier.width(10.dp))
                    MijoField(
                        value = step.text,
                        onValueChange = { viewModel.updateStep(step.key, it) },
                        label = "Step ${index + 1} (e.g. Bake for 10 minutes)",
                        singleLine = false,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.removeStep(step.key) }, modifier = Modifier.padding(top = 6.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove step", tint = InkSoft)
                    }
                }
            }
            AddButton("Add a step", viewModel::addStep)
            Spacer(Modifier.height(24.dp))
        }

        Button(
            onClick = { viewModel.save(onSaved) },
            enabled = !state.isSaving,
            colors = ButtonDefaults.buttonColors(containerColor = Tomato),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .height(54.dp)
                .testTag("editor_save")
        ) {
            if (state.isSaving) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            else Text(if (state.isNew) "Save my recipe" else "Save changes", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun IngredientRowEditor(
    row: EditorIngredientRow,
    known: List<IngredientEntity>,
    onChange: (EditorIngredientRow) -> Unit,
    onRemove: () -> Unit
) {
    var unitMenu by remember { mutableStateOf(false) }
    val suggestions = remember(row.name, known) {
        val q = TextNormalizer.normalize(row.name)
        if (q.length < 2) emptyList()
        else known.filter {
            val n = TextNormalizer.normalize(it.name)
            n.contains(q) && n != q
        }.take(5)
    }
    Column(Modifier.padding(vertical = 5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MijoField(
                value = row.name,
                onValueChange = { onChange(row.copy(name = it)) },
                label = "Ingredient",
                modifier = Modifier.weight(1.5f)
            )
            MijoField(
                value = row.quantity,
                onValueChange = { onChange(row.copy(quantity = it.take(8))) },
                label = "Qty",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(0.8f)
            )
            Box {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .clickable { unitMenu = true }
                        .padding(start = 10.dp, end = 4.dp, top = 14.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(row.unit.short, style = MaterialTheme.typography.labelLarge)
                    Icon(Icons.Rounded.ExpandMore, contentDescription = "Choose unit", modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = unitMenu, onDismissRequest = { unitMenu = false }) {
                    MeasureUnit.entries.forEach { unit ->
                        DropdownMenuItem(
                            text = { Text("${unit.short}  ·  ${unit.name.lowercase()}") },
                            onClick = { unitMenu = false; onChange(row.copy(unit = unit)) }
                        )
                    }
                }
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Remove ingredient", tint = InkSoft)
            }
        }
        if (suggestions.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(top = 6.dp)
            ) {
                itemsIndexed(suggestions) { _, ingredient ->
                    Pill(ingredient.name, selected = false, leading = ingredient.emoji, onClick = { onChange(row.copy(name = ingredient.name)) })
                }
            }
        }
    }
}

@Composable
private fun MijoField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    isError: Boolean = false,
    supporting: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        singleLine = singleLine,
        isError = isError,
        supportingText = if (supporting != null) {
            { Text(supporting) }
        } else {
            null
        },
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(
            capitalization = if (keyboardType == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
            keyboardType = keyboardType
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Tomato,
            focusedLabelColor = Tomato,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 26.dp, bottom = 10.dp))
}

@Composable
private fun ErrorText(text: String) {
    Text(text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun AddButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier) {
        Icon(Icons.Rounded.Add, contentDescription = null, tint = Tomato)
        Spacer(Modifier.width(6.dp))
        Text(text, color = Tomato, style = MaterialTheme.typography.labelLarge)
    }
}
