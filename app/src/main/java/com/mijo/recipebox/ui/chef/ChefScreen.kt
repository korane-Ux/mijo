package com.mijo.recipebox.ui.chef

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VoiceOverOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.ui.AppViewModelProvider
import com.mijo.recipebox.ui.components.AnimatedMijo
import com.mijo.recipebox.ui.components.Mijo
import com.mijo.recipebox.ui.components.MijoMood
import com.mijo.recipebox.ui.components.RecipeThumb
import com.mijo.recipebox.ui.cook.CookVoiceController
import com.mijo.recipebox.ui.theme.Herb
import com.mijo.recipebox.ui.theme.Ink
import com.mijo.recipebox.ui.theme.InkSoft
import com.mijo.recipebox.ui.theme.Tomato
import com.mijo.recipebox.ui.theme.TomatoDeep
import com.mijo.recipebox.ui.theme.recipeTint

@Composable
fun ChefScreen(
    onBack: () -> Unit,
    onOpenRecipe: (Long) -> Unit,
    viewModel: ChefViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }

    // Same voice as in cook mode: Mijo can read his answers.
    val voice = remember(state.voiceLanguage) { CookVoiceController(context, state.voiceLanguage.tag) { _, _ -> } }
    DisposableEffect(voice) { onDispose { voice.release() } }
    LaunchedEffect(voice) { viewModel.speech.collect { voice.speak(it) } }

    // Voice typing through the system speech dialog (no permission needed).
    val dictation = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!heard.isNullOrBlank()) viewModel.send(heard)
        }
    }

    LaunchedEffect(state.messages.size, state.isThinking) {
        val count = state.messages.size + if (state.isThinking) 1 else 0
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Box(Modifier.size(46.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Mijo(MijoMood.HELLO, Modifier.size(38.dp), bob = false)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Mijo", style = MaterialTheme.typography.headlineSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Herb))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (state.usesGemini) "Sous-chef · Gemini boost on" else "Sous-chef · works offline",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSoft
                    )
                }
            }
            IconButton(onClick = viewModel::toggleSpeaker) {
                Icon(
                    if (state.speakReplies) Icons.Rounded.RecordVoiceOver else Icons.Rounded.VoiceOverOff,
                    contentDescription = if (state.speakReplies) "Mute Mijo" else "Let Mijo read his answers",
                    tint = if (state.speakReplies) Tomato else InkSoft
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().testTag("chat_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.messages, key = { it.id }) { message ->
                if (message.fromUser) UserBubble(message.text) else MijoBubble(message, onOpenRecipe, onSuggestion = viewModel::send)
            }
            if (state.isThinking) {
                item(key = "thinking") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedMijo(MijoMood.THINKING, Modifier.size(64.dp))
                        Text("Mijo is thinking…", style = MaterialTheme.typography.bodyMedium, color = InkSoft)
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, state.voiceLanguage.tag)
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Talk to Mijo")
                }
                try {
                    dictation.launch(intent)
                } catch (e: ActivityNotFoundException) {
                    input = ""
                }
            }) { Icon(Icons.Rounded.Mic, contentDescription = "Dictate a question", tint = Ink) }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask Mijo anything about cooking") },
                maxLines = 4,
                shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { viewModel.send(input); input = "" }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Tomato,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier.weight(1f).testTag("chat_input")
            )
            Spacer(Modifier.width(8.dp))
            Surface(
                onClick = { viewModel.send(input); input = "" },
                enabled = input.isNotBlank() && !state.isThinking,
                shape = CircleShape,
                color = if (input.isNotBlank()) Tomato else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(50.dp).testTag("chat_send")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = if (input.isNotBlank()) Color.White else InkSoft)
                }
            }
        }
    }
}

@Composable
private fun UserBubble(text: String) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 6.dp))
                .background(Tomato)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun MijoBubble(message: ChatMessage, onOpenRecipe: (Long) -> Unit, onSuggestion: (String) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Mijo(MijoMood.HELLO, Modifier.size(28.dp), bob = false, contentDescription = null)
            }
            Spacer(Modifier.width(8.dp))
            Column(
                Modifier
                    .widthIn(max = 300.dp)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomEnd = 22.dp, bottomStart = 6.dp))
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(message.text, style = MaterialTheme.typography.bodyLarge, color = Ink)
                message.recipes.forEach { recipe ->
                    Spacer(Modifier.height(8.dp))
                    ChatRecipeCard(recipe) { onOpenRecipe(recipe.id) }
                }
            }
        }
        if (message.suggestions.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(start = 42.dp, top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(message.suggestions) { suggestion ->
                    Text(
                        suggestion,
                        style = MaterialTheme.typography.labelLarge,
                        color = TomatoDeep,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable { onSuggestion(suggestion) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatRecipeCard(recipe: RecipeEntity, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(recipeTint(recipe.tint))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RecipeThumb(recipe, size = 44.dp, emojiSize = 24.sp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(recipe.title, style = MaterialTheme.typography.titleSmall, color = Ink)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = InkSoft, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(4.dp))
                Text("${recipe.durationMinutes} min", style = MaterialTheme.typography.labelSmall, color = InkSoft)
            }
        }
        Text("Open →", style = MaterialTheme.typography.labelMedium, color = Tomato)
    }
}
