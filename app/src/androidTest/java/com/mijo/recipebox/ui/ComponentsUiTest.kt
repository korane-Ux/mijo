package com.mijo.recipebox.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mijo.recipebox.data.prefs.VoiceLanguage
import com.mijo.recipebox.ui.components.ServingsStepper
import com.mijo.recipebox.ui.onboarding.OnboardingContent
import com.mijo.recipebox.ui.onboarding.OnboardingUiState
import com.mijo.recipebox.ui.theme.MijoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Compose UI tests: we test stateless composables, which is why screens are split in two. */
@RunWith(AndroidJUnit4::class)
class ComponentsUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun servingsStepper_incrementsAndStopsAtMinimum() {
        composeRule.setContent {
            MijoTheme {
                var servings by remember { mutableIntStateOf(2) }
                ServingsStepper(servings, { servings = it }, min = 1)
            }
        }

        composeRule.onNodeWithTag("servings_plus").performClick()
        composeRule.onNodeWithTag("servings_value").assertTextEquals("3 people")

        composeRule.onNodeWithTag("servings_minus").performClick()
        composeRule.onNodeWithTag("servings_minus").performClick()
        composeRule.onNodeWithTag("servings_value").assertTextEquals("1 person")
        composeRule.onNodeWithTag("servings_minus").assertIsNotEnabled()
    }

    @Test
    fun onboarding_continueGoesThroughPages_andNameIsTyped() {
        var typedName = ""
        composeRule.setContent {
            MijoTheme {
                var state by remember { mutableStateOf(OnboardingUiState()) }
                OnboardingContent(
                    state = state,
                    onNameChange = { typedName = it; state = state.copy(name = it) },
                    onServingsChange = { state = state.copy(servings = it) },
                    onVoiceChange = { state = state.copy(voice = it) },
                    onFinish = {}
                )
            }
        }

        composeRule.onNodeWithText("Let's cook!").performClick()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_name").performTextInput("Randy")
        composeRule.onNodeWithText("Français").performClick()

        assertEquals("Randy", typedName)
    }

    @Test
    fun onboarding_lastPage_offersMaybeLater() {
        var finished = false
        composeRule.setContent {
            MijoTheme {
                OnboardingContent(
                    state = OnboardingUiState(voice = VoiceLanguage.ENGLISH),
                    onNameChange = {},
                    onServingsChange = {},
                    onVoiceChange = {},
                    onFinish = { finished = true }
                )
            }
        }

        composeRule.onNodeWithText("Skip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_later").performClick()

        assertEquals(true, finished)
    }
}
