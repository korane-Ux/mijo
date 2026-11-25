package com.mijo.recipebox.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.mijo.recipebox.R

/** Mijo's moods. Each mood is a picture of the mascot (res/drawable-nodpi). */
enum class MijoMood(@DrawableRes val res: Int) {
    HELLO(R.drawable.mijo_hello),
    LISTENING(R.drawable.mijo_listening),
    THINKING(R.drawable.mijo_thinking),
    HAPPY(R.drawable.mijo_happy),
    HERO(R.drawable.mijo_hero)
}

/** The mascot, gently "simmering" up and down so it always feels alive. */
@Composable
fun Mijo(
    mood: MijoMood,
    modifier: Modifier = Modifier,
    bob: Boolean = true,
    contentDescription: String? = "Mijo"
) {
    val transition = rememberInfiniteTransition(label = "mijo")
    val offset by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (bob) -6f else 0f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob"
    )
    val tilt by transition.animateFloat(
        initialValue = if (bob) -1.5f else 0f,
        targetValue = if (bob) 1.5f else 0f,
        animationSpec = infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "tilt"
    )
    Image(
        painter = painterResource(mood.res),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.graphicsLayer {
            translationY = offset * density
            rotationZ = tilt
        }
    )
}
