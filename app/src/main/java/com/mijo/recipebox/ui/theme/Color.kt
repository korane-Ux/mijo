package com.mijo.recipebox.ui.theme

import androidx.compose.ui.graphics.Color

// Mijo brand palette (see the Mijo design system)
/** Mijo's own enamel red: mascot, logo, big decorative shapes. Not for text (3.5:1 on white). */
val MijoRed = Color(0xFFE85D3F)
/** Action colour: buttons, links, selected states. 4.9:1 with white text, 4.7:1 on cream. */
val Tomato = Color(0xFFC4452A)
val TomatoDeep = Color(0xFFA33A22)
val TomatoSoft = Color(0xFFFFDCD2)
val Herb = Color(0xFF436B31)
val HerbSoft = Color(0xFFDDEDC8)
val Saffron = Color(0xFFF2B33D)
val SaffronSoft = Color(0xFFFFE9B8)
val Cream = Color(0xFFFFF6EC)
val Ink = Color(0xFF2B1D14)
val InkSoft = Color(0xFF6E5A4B)
val Crust = Color(0xFFEAD9C7)
val WarmWhite = Color(0xFFFFFCF8)

/** Pastel backgrounds a user can pick for a recipe card. */
val RecipeTints = listOf(
    Color(0xFFFFD8CC), // peach
    Color(0xFFDDEDC8), // herb
    Color(0xFFFFE9B8), // saffron
    Color(0xFFE8DDF5), // lavender
    Color(0xFFD4E9F2), // sky
    Color(0xFFF6D6E4)  // rose
)

fun recipeTint(index: Int): Color = RecipeTints[Math.floorMod(index, RecipeTints.size)]
