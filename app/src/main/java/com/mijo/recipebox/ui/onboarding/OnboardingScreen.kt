package com.mijo.recipebox.ui.onboarding

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mijo.recipebox.R
import com.mijo.recipebox.data.prefs.VoiceLanguage
import com.mijo.recipebox.ui.AppViewModelProvider
import com.mijo.recipebox.ui.components.AnimatedMijo
import com.mijo.recipebox.ui.components.MijoMood
import com.mijo.recipebox.ui.components.Pill
import com.mijo.recipebox.ui.components.ServingsStepper
import com.mijo.recipebox.ui.theme.Cream
import com.mijo.recipebox.ui.theme.Herb
import com.mijo.recipebox.ui.theme.HerbSoft
import com.mijo.recipebox.ui.theme.Ink
import com.mijo.recipebox.ui.theme.InkSoft
import com.mijo.recipebox.ui.theme.SaffronSoft
import com.mijo.recipebox.ui.theme.Tomato
import com.mijo.recipebox.ui.theme.TomatoSoft
import kotlinx.coroutines.launch

private const val PAGE_COUNT = 4

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    OnboardingContent(
        state = state,
        onNameChange = viewModel::onNameChange,
        onServingsChange = viewModel::onServingsChange,
        onVoiceChange = viewModel::onVoiceChange,
        onFinish = { viewModel.finish(onFinished) }
    )
}

/** Stateless version: easy to preview and to test with Compose UI tests. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingContent(
    state: OnboardingUiState,
    onNameChange: (String) -> Unit,
    onServingsChange: (Int) -> Unit,
    onVoiceChange: (VoiceLanguage) -> Unit,
    onFinish: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()
    // Permission priming: we ask for the mic on the page that explains WHY, never at cold start.
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onFinish() }

    Column(
        Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            PageDots(current = pagerState.currentPage, count = PAGE_COUNT, modifier = Modifier.weight(1f))
            if (pagerState.currentPage < PAGE_COUNT - 1) {
                TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(PAGE_COUNT - 1) } }) {
                    Text("Skip", color = InkSoft)
                }
            } else {
                Spacer(Modifier.height(48.dp))
            }
        }

        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            when (page) {
                0 -> WelcomePage()
                1 -> HandsFreePage()
                2 -> PersonalizePage(state, onNameChange, onServingsChange, onVoiceChange)
                else -> MicPage()
            }
        }

        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val last = pagerState.currentPage == PAGE_COUNT - 1
            Button(
                onClick = {
                    if (last) micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Tomato),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp).testTag("onboarding_next")
            ) {
                if (last) {
                    Icon(Icons.Rounded.Mic, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    when (pagerState.currentPage) {
                        0 -> "Let's cook!"
                        PAGE_COUNT - 1 -> "Allow the microphone"
                        else -> "Continue"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (last) {
                TextButton(onClick = onFinish, modifier = Modifier.testTag("onboarding_later")) {
                    Text("Maybe later", color = InkSoft)
                }
            }
        }
    }
}

@Composable
private fun PageDots(current: Int, count: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { index ->
            val width by animateDpAsState(if (index == current) 26.dp else 8.dp, label = "dot")
            val color by animateColorAsState(if (index == current) Tomato else Color(0x332B1D14), label = "dotColor")
            Box(Modifier.height(8.dp).width(width).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun PageLayout(title: String, body: String, illustration: @Composable BoxScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.fillMaxWidth().height(340.dp), contentAlignment = Alignment.Center, content = illustration)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center, color = Ink)
        Spacer(Modifier.height(12.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = InkSoft)
    }
}

@Composable
private fun WelcomePage() {
    val transition = rememberInfiniteTransition(label = "float")
    val drift by transition.animateFloat(
        0f, 1f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "drift"
    )
    PageLayout(
        title = "Meet Mijo,\nyour sous-chef",
        body = "Your recipes, your groceries and a little pot who reads the steps out loud while your hands are busy."
    ) {
        Box(Modifier.size(300.dp).clip(CircleShape).background(TomatoSoft.copy(alpha = 0.55f)))
        FloatingFood("🥑", Modifier.align(Alignment.TopStart).offset(x = 24.dp, y = 30.dp), drift, 1f)
        FloatingFood("🍅", Modifier.align(Alignment.TopEnd).offset(x = (-30).dp, y = 60.dp), drift, -1f)
        FloatingFood("🧄", Modifier.align(Alignment.BottomStart).offset(x = 36.dp, y = (-50).dp), drift, -1f)
        FloatingFood("🍋", Modifier.align(Alignment.BottomEnd).offset(x = (-40).dp, y = (-30).dp), drift, 1f)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.mijo_wordmark),
                contentDescription = "Mijo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.width(150.dp)
            )
            AnimatedMijo(MijoMood.HELLO, Modifier.size(220.dp))
        }
    }
}

@Composable
private fun FloatingFood(emoji: String, modifier: Modifier, drift: Float, direction: Float) {
    Text(
        emoji,
        fontSize = 34.sp,
        modifier = modifier.graphicsLayer {
            translationY = drift * 14f * direction * density
            rotationZ = drift * 12f * direction
        }
    )
}

@Composable
private fun HandsFreePage() {
    PageLayout(
        title = "Cook without\ntouching your phone",
        body = "Floury hands? Just talk. Mijo reads each step, goes to the next one and starts your timers."
    ) {
        Box(Modifier.size(280.dp).clip(CircleShape).background(HerbSoft.copy(alpha = 0.7f)))
        AnimatedMijo(MijoMood.LISTENING, Modifier.size(230.dp))
        VoiceBubble("“Next”", Modifier.align(Alignment.TopStart).offset(x = 10.dp, y = 40.dp))
        VoiceBubble("“Repeat”", Modifier.align(Alignment.TopEnd).offset(x = (-6).dp, y = 90.dp))
        VoiceBubble("“Timer 5 minutes”", Modifier.align(Alignment.BottomCenter).offset(y = (-14).dp))
    }
}

@Composable
private fun VoiceBubble(text: String, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(18.dp), color = Color.White, shadowElevation = 3.dp, modifier = modifier) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Mic, contentDescription = null, tint = Herb, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, color = Ink)
        }
    }
}

@Composable
private fun PersonalizePage(
    state: OnboardingUiState,
    onNameChange: (String) -> Unit,
    onServingsChange: (Int) -> Unit,
    onVoiceChange: (VoiceLanguage) -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(170.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(150.dp).clip(CircleShape).background(SaffronSoft))
            AnimatedMijo(MijoMood.THINKING, Modifier.size(160.dp))
        }
        Text("Let's get to know\neach other", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))

        Label("What should Mijo call you?")
        OutlinedTextField(
            value = state.name,
            onValueChange = onNameChange,
            placeholder = { Text("Your first name") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Tomato,
                unfocusedContainerColor = Color.White,
                focusedContainerColor = Color.White
            ),
            modifier = Modifier.fillMaxWidth().testTag("onboarding_name")
        )
        Spacer(Modifier.height(20.dp))

        Label("You usually cook for")
        ServingsStepper(state.servings, onServingsChange)
        Spacer(Modifier.height(20.dp))

        Label("Mijo speaks")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            VoiceLanguage.entries.forEach { language ->
                Pill(
                    text = language.label,
                    leading = language.flag,
                    selected = state.voice == language,
                    onClick = { onVoiceChange(language) }
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = Ink,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
    )
}

@Composable
private fun MicPage() {
    PageLayout(
        title = "Mijo needs\nhis ears",
        body = "The microphone is only used in cook mode, when you turn it on. Nothing is recorded or sent anywhere: commands are understood on your phone."
    ) {
        Box(Modifier.size(280.dp).clip(CircleShape).background(TomatoSoft.copy(alpha = 0.55f)))
        AnimatedMijo(MijoMood.HAPPY, Modifier.size(260.dp))
    }
}
