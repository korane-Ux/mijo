package com.mijo.recipebox

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mijo.recipebox.data.prefs.UserPreferences
import com.mijo.recipebox.data.prefs.UserPreferencesRepository
import com.mijo.recipebox.ui.navigation.MijoNavHost
import com.mijo.recipebox.ui.navigation.Routes
import com.mijo.recipebox.ui.theme.MijoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        val preferences = (application as RecipeBoxApp).container.preferences
        setContent {
            MijoTheme {
                MijoApp(preferences)
            }
        }
    }
}

@Composable
private fun MijoApp(preferences: UserPreferencesRepository) {
    val prefs: UserPreferences? by preferences.preferences.collectAsStateWithLifecycle(initialValue = null)
    val loaded = prefs
    if (loaded == null) {
        // DataStore answers in a few ms: a plain cream screen avoids a flash of the wrong screen.
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
    } else {
        val start = remember { if (loaded.onboardingDone) Routes.HOME else Routes.ONBOARDING }
        MijoNavHost(startDestination = start)
    }
}
