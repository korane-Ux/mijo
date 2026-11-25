package com.mijo.recipebox.ui.components

import android.annotation.SuppressLint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.ui.theme.Ink
import com.mijo.recipebox.ui.theme.InkSoft
import com.mijo.recipebox.ui.theme.Tomato
import com.mijo.recipebox.ui.theme.recipeTint

/** How a recipe is pictured: a cut-out dish (floats over its plate), a photo (fills it) or an emoji. */
enum class DishStyle { CUTOUT, PHOTO, EMOJI }

/** Id of the local cut-out drawable named recipe.imageName, or 0 when the team has not added it. */
@SuppressLint("DiscouragedApi")
@Composable
fun rememberDishDrawable(recipe: RecipeEntity): Int {
    val context = LocalContext.current
    return remember(recipe.imageName) {
        recipe.imageName?.let { context.resources.getIdentifier(it, "drawable", context.packageName) } ?: 0
    }
}

@Composable
fun dishStyle(recipe: RecipeEntity): DishStyle = when {
    rememberDishDrawable(recipe) != 0 -> DishStyle.CUTOUT
    !recipe.imageUrl.isNullOrBlank() -> DishStyle.PHOTO
    else -> DishStyle.EMOJI
}

/**
 * The dish picture. Priority: local cut-out drawable, then the web photo (Coil),
 * then the emoji, which is also shown while the photo loads or when there is no network.
 */
@Composable
fun RecipeVisual(recipe: RecipeEntity, modifier: Modifier = Modifier, emojiSize: TextUnit = 72.sp) {
    val resId = rememberDishDrawable(recipe)
    val url = recipe.imageUrl
    when {
        resId != 0 -> Image(painterResource(resId), contentDescription = recipe.title, contentScale = ContentScale.Fit, modifier = modifier)
        !url.isNullOrBlank() -> SubcomposeAsyncImage(
            model = url,
            contentDescription = recipe.title,
            contentScale = ContentScale.Crop,
            modifier = modifier,
            loading = { EmojiDish(recipe.emoji, emojiSize, Modifier.fillMaxSize()) },
            error = { EmojiDish(recipe.emoji, emojiSize, Modifier.fillMaxSize()) }
        )
        else -> EmojiDish(recipe.emoji, emojiSize, modifier)
    }
}

@Composable
private fun EmojiDish(emoji: String, size: TextUnit, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(emoji, fontSize = size, lineHeight = size)
    }
}

/** Small square (or round) picture of a recipe, for chat cards, planners and the editor preview. */
@Composable
fun RecipeThumb(
    recipe: RecipeEntity,
    size: Dp,
    modifier: Modifier = Modifier,
    emojiSize: TextUnit = 24.sp,
    shape: Shape = RoundedCornerShape(12.dp)
) {
    Box(modifier.size(size).clip(shape).background(recipeTint(recipe.tint)), contentAlignment = Alignment.Center) {
        RecipeVisual(recipe, Modifier.fillMaxSize(), emojiSize)
    }
}

/** Round heart button with a little "pop" when it becomes a favorite. */
@Composable
fun FavoriteButton(isFavorite: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier, size: Dp = 36.dp) {
    val scale by animateFloatAsState(if (isFavorite) 1.12f else 1f, spring(dampingRatio = 0.35f), label = "heart")
    val tint by animateColorAsState(if (isFavorite) Tomato else InkSoft, label = "heartTint")
    Surface(
        onClick = onToggle,
        shape = CircleShape,
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                tint = tint,
                modifier = Modifier.size(size * 0.55f).scale(scale)
            )
        }
    }
}

@Composable
fun MetaLabel(icon: ImageVector, text: String, modifier: Modifier = Modifier, color: Color = InkSoft) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

/** Vertical card where the dish "floats" above its tinted plate, like in our inspiration. */
@Composable
fun RecipeCard(
    recipe: RecipeEntity,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null
) {
    val style = dishStyle(recipe)
    Column(modifier.clip(RoundedCornerShape(28.dp)).clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().height(156.dp)) {
            if (style == DishStyle.PHOTO) {
                // A photo fills its plate
                RecipeVisual(
                    recipe,
                    Modifier.matchParentSize().clip(RoundedCornerShape(28.dp)).background(recipeTint(recipe.tint)),
                    emojiSize = 76.sp
                )
            } else {
                // A cut-out dish or an emoji floats above its tinted plate
                Box(
                    Modifier
                        .matchParentSize()
                        .padding(top = 28.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(recipeTint(recipe.tint))
                )
                RecipeVisual(recipe, Modifier.align(Alignment.Center).size(128.dp), emojiSize = 76.sp)
            }
            FavoriteButton(
                recipe.isFavorite, onToggleFavorite,
                Modifier.align(Alignment.TopEnd).padding(top = if (style == DishStyle.PHOTO) 10.dp else 38.dp, end = 10.dp),
                size = 32.dp
            )
            if (badge != null) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                ) {
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = Ink,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            recipe.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(Modifier.height(4.dp))
        Row(Modifier.padding(horizontal = 4.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetaLabel(Icons.Rounded.Schedule, "${recipe.durationMinutes} min")
            if (recipe.caloriesPerServing > 0) MetaLabel(Icons.Rounded.Whatshot, "${recipe.caloriesPerServing} kcal")
        }
        Spacer(Modifier.height(6.dp))
    }
}

/** Horizontal list item used in search results and lists. */
@Composable
fun RecipeRow(
    recipe: RecipeEntity,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            val photo = dishStyle(recipe) == DishStyle.PHOTO
            Box(
                Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).background(recipeTint(recipe.tint)),
                contentAlignment = Alignment.Center
            ) {
                RecipeVisual(recipe, if (photo) Modifier.fillMaxSize() else Modifier.size(64.dp), emojiSize = 38.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(recipe.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(
                    subtitle ?: "${recipe.category.emoji} ${recipe.category.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetaLabel(Icons.Rounded.Schedule, "${recipe.durationMinutes} min")
                    if (recipe.caloriesPerServing > 0) MetaLabel(Icons.Rounded.Whatshot, "${recipe.caloriesPerServing} kcal")
                }
            }
            FavoriteButton(recipe.isFavorite, onToggleFavorite, size = 34.dp)
        }
    }
}

/** "−  2 people  +" */
@Composable
fun ServingsStepper(value: Int, onValueChange: (Int) -> Unit, modifier: Modifier = Modifier, min: Int = 1, max: Int = 12) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        StepperButton(Icons.Rounded.Remove, "Fewer people", enabled = value > min, tag = "servings_minus") {
            onValueChange((value - 1).coerceAtLeast(min))
        }
        Text(
            text = if (value == 1) "1 person" else "$value people",
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(84.dp).testTag("servings_value")
        )
        StepperButton(Icons.Rounded.Add, "More people", enabled = value < max, tag = "servings_plus") {
            onValueChange((value + 1).coerceAtMost(max))
        }
    }
}

@Composable
private fun StepperButton(icon: ImageVector, description: String, enabled: Boolean, tag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (enabled) Ink else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.size(34.dp).testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = if (enabled) Color.White else InkSoft, modifier = Modifier.size(18.dp))
        }
    }
}

/** Selectable pill used for categories, ingredients, units... */
@Composable
fun Pill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: String? = null
) {
    val background by animateColorAsState(if (selected) Ink else Color.White, label = "pillBg")
    val content by animateColorAsState(if (selected) Color.White else Ink, label = "pillFg")
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .border(1.dp, if (selected) Ink else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            Text(leading, fontSize = 15.sp)
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = content)
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text(action, style = MaterialTheme.typography.labelLarge, color = Tomato)
            }
        }
    }
}

/** Friendly empty state with Mijo instead of a blank screen. */
@Composable
fun EmptyState(
    mood: MijoMood,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Mijo(mood, Modifier.size(150.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = InkSoft, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction, colors = ButtonDefaults.buttonColors(containerColor = Tomato)) {
                Text(actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
