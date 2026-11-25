package com.mijo.recipebox.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MijoColors = lightColorScheme(
    primary = Tomato,
    onPrimary = Color.White,
    primaryContainer = TomatoSoft,
    onPrimaryContainer = Color(0xFF5A1A0C),
    secondary = Herb,
    onSecondary = Color.White,
    secondaryContainer = HerbSoft,
    onSecondaryContainer = Color(0xFF183010),
    tertiary = Saffron,
    onTertiary = Ink,
    tertiaryContainer = SaffronSoft,
    onTertiaryContainer = Color(0xFF3D2A00),
    background = Cream,
    onBackground = Ink,
    surface = WarmWhite,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF4E6D6),
    onSurfaceVariant = InkSoft,
    outline = Color(0xFF9C8471),
    outlineVariant = Crust,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFF9F2),
    surfaceContainer = Color(0xFFFBF0E4),
    surfaceContainerHigh = Color(0xFFF6E8DA),
    surfaceContainerHighest = Color(0xFFF1E1D1),
    error = Color(0xFFC62828),
    onError = Color.White
)

val MijoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

/** Mijo is a light, warm brand: the app always uses its cream theme. */
@Composable
fun MijoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MijoColors,
        typography = MijoTypography,
        shapes = MijoShapes,
        content = content
    )
}
