package com.mijo.recipebox.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mijo.recipebox.ui.chef.ChefScreen
import com.mijo.recipebox.ui.components.Mijo
import com.mijo.recipebox.ui.components.MijoMood
import com.mijo.recipebox.ui.cook.CookModeScreen
import com.mijo.recipebox.ui.detail.RecipeDetailScreen
import com.mijo.recipebox.ui.editor.RecipeEditorScreen
import com.mijo.recipebox.ui.home.HomeScreen
import com.mijo.recipebox.ui.onboarding.OnboardingScreen
import com.mijo.recipebox.ui.pantry.PantryScreen
import com.mijo.recipebox.ui.search.SearchScreen
import com.mijo.recipebox.ui.shopping.ShoppingScreen
import com.mijo.recipebox.ui.theme.Ink
import com.mijo.recipebox.ui.theme.InkSoft
import com.mijo.recipebox.ui.theme.TomatoSoft

object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val SEARCH = "search"
    const val SHOPPING = "shopping"
    const val PANTRY = "pantry"
    const val CHEF = "chef"
    const val DETAIL = "recipe/{recipeId}"
    const val EDITOR = "editor?recipeId={recipeId}"
    const val COOK = "cook/{recipeId}?servings={servings}"

    fun detail(recipeId: Long) = "recipe/$recipeId"
    fun editor(recipeId: Long? = null) = if (recipeId == null) "editor" else "editor?recipeId=$recipeId"
    fun cook(recipeId: Long, servings: Int) = "cook/$recipeId?servings=$servings"
}

private data class TopLevel(val route: String, val label: String, val icon: ImageVector)

private val topLevels = listOf(
    TopLevel(Routes.HOME, "Home", Icons.Rounded.Home),
    TopLevel(Routes.SEARCH, "Search", Icons.Rounded.Search),
    TopLevel(Routes.SHOPPING, "Groceries", Icons.Rounded.ShoppingBasket),
    TopLevel(Routes.PANTRY, "Pantry", Icons.Rounded.Kitchen)
)
private val topLevelRoutes = topLevels.map { it.route }.toSet()

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun MijoNavHost(startDestination: String, navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBars = currentRoute != null && currentRoute in topLevelRoutes

    fun openTab(route: String) {
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBars) {
                NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                    topLevels.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = { openTab(item.route) },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label, style = MaterialTheme.typography.labelMedium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Ink,
                                selectedTextColor = Ink,
                                indicatorColor = TomatoSoft,
                                unselectedIconColor = InkSoft,
                                unselectedTextColor = InkSoft
                            ),
                            modifier = Modifier.testTag("tab_${item.route}")
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (showBars) AskMijoButton(onClick = { navController.navigate(Routes.CHEF) })
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            enterTransition = { fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.98f) },
            exitTransition = { fadeOut(tween(180)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.98f) }
        ) {
            composable(Routes.ONBOARDING) {
                OnboardingScreen(
                    onFinished = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenRecipe = { navController.navigate(Routes.detail(it)) },
                    onAddRecipe = { navController.navigate(Routes.editor()) },
                    onOpenSearch = { openTab(Routes.SEARCH) },
                    onOpenChef = { navController.navigate(Routes.CHEF) }
                )
            }
            composable(Routes.SEARCH) {
                SearchScreen(onOpenRecipe = { navController.navigate(Routes.detail(it)) })
            }
            composable(Routes.SHOPPING) {
                ShoppingScreen(onOpenRecipe = { navController.navigate(Routes.detail(it)) })
            }
            composable(Routes.PANTRY) {
                PantryScreen()
            }
            composable(
                Routes.DETAIL,
                arguments = listOf(navArgument("recipeId") { type = NavType.LongType })
            ) {
                RecipeDetailScreen(
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate(Routes.editor(id)) },
                    onCook = { id, servings -> navController.navigate(Routes.cook(id, servings)) },
                    onDeleted = { navController.popBackStack() }
                )
            }
            composable(
                Routes.EDITOR,
                arguments = listOf(navArgument("recipeId") { type = NavType.LongType; defaultValue = -1L })
            ) {
                RecipeEditorScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { id, isNew ->
                        navController.popBackStack()
                        if (isNew) navController.navigate(Routes.detail(id))
                    }
                )
            }
            composable(
                Routes.COOK,
                arguments = listOf(
                    navArgument("recipeId") { type = NavType.LongType },
                    navArgument("servings") { type = NavType.IntType; defaultValue = 0 }
                )
            ) {
                CookModeScreen(onClose = { navController.popBackStack() })
            }
            composable(Routes.CHEF) {
                ChefScreen(
                    onBack = { navController.popBackStack() },
                    onOpenRecipe = { navController.navigate(Routes.detail(it)) }
                )
            }
        }
    }
}

/** Floating Mijo: tap to talk to your sous-chef from any tab. */
@Composable
private fun AskMijoButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White,
        shadowElevation = 6.dp,
        modifier = Modifier.size(64.dp).testTag("ask_mijo")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Mijo(MijoMood.HELLO, Modifier.size(50.dp), contentDescription = "Ask Mijo")
        }
    }
}
