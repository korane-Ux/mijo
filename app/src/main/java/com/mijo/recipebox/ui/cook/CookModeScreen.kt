package com.mijo.recipebox.ui.cook

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VoiceOverOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mijo.recipebox.ui.AppViewModelProvider
import com.mijo.recipebox.ui.components.AnimatedMijo
import com.mijo.recipebox.ui.components.MijoMood
import com.mijo.recipebox.ui.theme.Crust
import com.mijo.recipebox.ui.theme.Herb
import com.mijo.recipebox.ui.theme.HerbSoft
import com.mijo.recipebox.ui.theme.Ink
import com.mijo.recipebox.ui.theme.InkSoft
import com.mijo.recipebox.ui.theme.Tomato
import com.mijo.recipebox.ui.theme.TomatoSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CookModeScreen(
    onClose: () -> Unit,
    viewModel: CookModeViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    var showIngredients by remember { mutableStateOf(false) }

    // Hands are busy: the screen must never go to sleep while cooking.
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // Wait for the recipe and the user's voice language before creating the voice:
    // events (like the intro speech) stay queued in the ViewModel's Channel meanwhile.
    if (state.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Tomato) }
        return
    }

    // Mijo's voice + ears, tied to this screen's lifetime.
    val voice = remember(state.voiceLanguage) {
        CookVoiceController(context, state.voiceLanguage.tag) { command, _ -> viewModel.onVoiceCommand(command) }
    }
    val voiceState by voice.state.collectAsStateWithLifecycle()
    DisposableEffect(voice) { onDispose { voice.release() } }

    LaunchedEffect(viewModel, voice) {
        viewModel.events.collect { event ->
            when (event) {
                is CookEvent.Speak -> voice.speak(event.text)
                CookEvent.StopSpeaking -> voice.stopSpeaking()
                CookEvent.Beep -> voice.beep()
                CookEvent.Close -> onClose()
            }
        }
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) voice.startListening()
    }
    val toggleMic = {
        if (voiceState.listening) {
            voice.stopListening()
        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            voice.startListening()
        } else {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // ---- Top bar ------------------------------------------------------------------------
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIcon(Icons.Rounded.Close, "Close cook mode", onClose)
            Text(
                state.recipe?.title.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
            )
            RoundIcon(Icons.Rounded.RestaurantMenu, "Show ingredients") { showIngredients = true }
        }

        if (state.finished) {
            FinishedContent(state.userName, state.recipe?.title.orEmpty(), onBackToSteps = viewModel::previous, onClose = onClose, modifier = Modifier.weight(1f))
        } else {
            // ---- Progress -----------------------------------------------------------------------
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                state.steps.indices.forEach { i ->
                    val color by animateColorAsState(if (i <= state.stepIndex) Tomato else Crust, label = "seg")
                    Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(color))
                }
            }
            Text(
                "STEP ${state.stepIndex + 1} OF ${state.steps.size}",
                style = MaterialTheme.typography.labelLarge,
                color = Tomato,
                modifier = Modifier.padding(start = 20.dp, top = 18.dp).testTag("cook_step_label")
            )

            // ---- Current step ------------------------------------------------------------------
            AnimatedContent(
                targetState = state.stepIndex,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally { w -> if (forward) w / 3 else -w / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { w -> if (forward) -w / 3 else w / 3 } + fadeOut())
                },
                label = "step",
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { index ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp)) {
                    Text(
                        state.steps.getOrElse(index) { "" },
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp, lineHeight = 38.sp),
                        color = Ink,
                        modifier = Modifier.testTag("cook_step_text")
                    )
                    val minutes = com.mijo.recipebox.domain.voice.StepTimers.minutesIn(state.steps.getOrElse(index) { "" })
                    if (minutes != null && state.timer == null) {
                        Spacer(Modifier.height(18.dp))
                        Surface(
                            onClick = { viewModel.startTimer(minutes) },
                            shape = RoundedCornerShape(50),
                            color = HerbSoft
                        ) {
                            Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = Herb)
                                Spacer(Modifier.width(8.dp))
                                Text("Start a $minutes min timer", style = MaterialTheme.typography.labelLarge, color = Herb)
                            }
                        }
                    }
                }
            }

            // ---- Timer --------------------------------------------------------------------------
            AnimatedVisibility(visible = state.timer != null) {
                state.timer?.let { timer ->
                    TimerCard(timer, onCancel = viewModel::cancelTimer, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
                }
            }

            // ---- Mijo voice panel ---------------------------------------------------------------
            VoicePanel(
                listening = voiceState.listening,
                speaking = voiceState.speaking,
                available = voiceState.available,
                lastHeard = voiceState.lastHeard,
                error = voiceState.error,
                french = state.voiceLanguage == com.mijo.recipebox.data.prefs.VoiceLanguage.FRENCH,
                onToggleMic = toggleMic,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )

            // ---- Controls -----------------------------------------------------------------------
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = viewModel::previous,
                    enabled = state.stepIndex > 0,
                    shape = CircleShape,
                    modifier = Modifier.size(56.dp).testTag("cook_previous"),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous step", tint = Ink) }
                OutlinedButton(
                    onClick = viewModel::toggleReadAloud,
                    shape = CircleShape,
                    modifier = Modifier.size(56.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    Icon(
                        if (state.readAloud) Icons.Rounded.RecordVoiceOver else Icons.Rounded.VoiceOverOff,
                        contentDescription = if (state.readAloud) "Stop reading aloud" else "Read steps aloud",
                        tint = Ink
                    )
                }
                Button(
                    onClick = viewModel::next,
                    colors = ButtonDefaults.buttonColors(containerColor = Tomato),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f).height(56.dp).testTag("cook_next")
                ) {
                    Text(if (state.isLastStep) "Finish 🎉" else "Next step", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }

    if (showIngredients) {
        ModalBottomSheet(onDismissRequest = { showIngredients = false }, containerColor = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Ingredients", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    Text("for ${state.servings}", style = MaterialTheme.typography.labelLarge, color = InkSoft)
                }
                Spacer(Modifier.height(12.dp))
                state.ingredients.forEach { item ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(item.emoji, fontSize = 22.sp)
                        Spacer(Modifier.width(12.dp))
                        Text(item.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(item.quantity, style = MaterialTheme.typography.titleSmall, color = InkSoft)
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = viewModel::readIngredients) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = Tomato)
                    Spacer(Modifier.width(6.dp))
                    Text("Read them to me", color = Tomato)
                }
            }
        }
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = Color.White, shadowElevation = 1.dp, modifier = Modifier.size(44.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = description, tint = Ink) }
    }
}

@Composable
private fun TimerCard(timer: CookTimer, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (timer.done) TomatoSoft else Color.White,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = if (timer.done) Tomato else Herb)
                Spacer(Modifier.width(10.dp))
                Text(
                    if (timer.done) "Time's up!" else timer.label,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).testTag("cook_timer")
                )
                TextButton(onClick = onCancel) { Text(if (timer.done) "OK" else "Cancel", color = Tomato) }
            }
            if (!timer.done) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { timer.progress },
                    color = Herb,
                    trackColor = HerbSoft,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                )
            }
        }
    }
}

@Composable
private fun VoicePanel(
    listening: Boolean,
    speaking: Boolean,
    available: Boolean,
    lastHeard: String?,
    error: String?,
    french: Boolean,
    onToggleMic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val ring by pulse.animateFloat(
        1f, 1.35f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "ring"
    )
    Surface(shape = RoundedCornerShape(28.dp), color = Color.White, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AnimatedMijo(
                mood = when {
                    listening && !speaking -> MijoMood.LISTENING
                    speaking -> MijoMood.HELLO
                    else -> MijoMood.THINKING
                },
                modifier = Modifier.size(74.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        !available -> "Voice isn't available here"
                        speaking -> "Mijo is talking…"
                        listening -> "I'm listening!"
                        else -> "Tap the mic to talk to me"
                    },
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    error ?: lastHeard?.let { "Heard: “$it”" }
                        ?: if (french) "Dis « suivant », « répète » ou « minuteur 5 minutes »"
                        else "Say “next”, “repeat” or “timer 5 minutes”",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (error != null) MaterialTheme.colorScheme.error else InkSoft,
                    maxLines = 2
                )
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                if (listening) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .graphicsLayer { scaleX = ring; scaleY = ring; alpha = 1.6f - ring }
                            .clip(CircleShape)
                            .background(TomatoSoft)
                    )
                }
                Surface(
                    onClick = onToggleMic,
                    enabled = available,
                    shape = CircleShape,
                    color = if (listening) Tomato else Ink,
                    modifier = Modifier.size(52.dp).testTag("cook_mic")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (listening) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = if (listening) "Stop listening" else "Start listening",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FinishedContent(
    userName: String,
    title: String,
    onBackToSteps: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedMijo(MijoMood.HAPPY, Modifier.size(260.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            if (userName.isBlank()) "Bon appétit!" else "Bon appétit, $userName!",
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text("You just cooked $title. Mijo is proud of you.", style = MaterialTheme.typography.bodyLarge, color = InkSoft, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onClose,
            colors = ButtonDefaults.buttonColors(containerColor = Tomato),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) { Text("Back to the recipe", style = MaterialTheme.typography.titleMedium) }
        TextButton(onClick = onBackToSteps) { Text("See the last step again", color = InkSoft) }
    }
}
