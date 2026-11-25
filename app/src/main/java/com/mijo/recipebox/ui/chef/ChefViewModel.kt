package com.mijo.recipebox.ui.chef

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.data.prefs.UserPreferencesRepository
import com.mijo.recipebox.data.prefs.VoiceLanguage
import com.mijo.recipebox.domain.chef.ChatTurn
import com.mijo.recipebox.domain.chef.ChefBrain
import com.mijo.recipebox.domain.chef.SousChef
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatMessage(
    val id: Long,
    val fromUser: Boolean,
    val text: String,
    val recipes: List<RecipeEntity> = emptyList(),
    val suggestions: List<String> = emptyList()
)

data class ChefUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isThinking: Boolean = false,
    val usesGemini: Boolean = false,
    val speakReplies: Boolean = false,
    val voiceLanguage: VoiceLanguage = VoiceLanguage.ENGLISH
)

class ChefViewModel(
    private val sousChef: SousChef,
    private val preferences: UserPreferencesRepository
) : ViewModel() {

    private var nextId = 0L
    private val _state = MutableStateFlow(ChefUiState(usesGemini = sousChef.usesGemini))
    val state: StateFlow<ChefUiState> = _state.asStateFlow()

    private val _speech = Channel<String>(Channel.BUFFERED)
    /** Replies Mijo should read aloud (when the speaker is on). */
    val speech: Flow<String> = _speech.receiveAsFlow()

    init {
        viewModelScope.launch {
            val prefs = preferences.current()
            val french = prefs.voiceLanguage == VoiceLanguage.FRENCH
            val name = prefs.userName.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""
            val welcome = if (french) {
                "Salut$name ! 👋 Je suis Mijo, ton sous-chef. Demande-moi une idée de recette, un remplacement d'ingrédient ou une conversion."
            } else {
                "Hi$name! 👋 I'm Mijo, your sous-chef. Ask me for a recipe idea, an ingredient swap or a conversion."
            }
            _state.update {
                it.copy(
                    voiceLanguage = prefs.voiceLanguage,
                    messages = listOf(ChatMessage(nextId++, false, welcome, suggestions = ChefBrain.defaultSuggestions(french)))
                )
            }
        }
    }

    fun toggleSpeaker() = _state.update { it.copy(speakReplies = !it.speakReplies) }

    fun send(text: String) {
        val message = text.trim()
        if (message.isEmpty() || _state.value.isThinking) return
        val history = _state.value.messages.drop(1).map { ChatTurn(if (it.fromUser) "user" else "model", it.text) }
        _state.update {
            it.copy(
                messages = it.messages.map { m -> m.copy(suggestions = emptyList()) } + ChatMessage(nextId++, true, message),
                isThinking = true
            )
        }
        viewModelScope.launch {
            val started = System.currentTimeMillis()
            val reply = runCatching { sousChef.answer(message, history) }
                .onFailure { Log.e(TAG, "Sous-chef failed", it) }
                .getOrNull()
            val recipes = reply?.let { sousChef.recipesFor(it.recipeIds) }.orEmpty()
            // A tiny pause feels more natural than an instant answer.
            val elapsed = System.currentTimeMillis() - started
            if (elapsed < 650) delay(650 - elapsed)
            val text = reply?.text ?: "Oops, my lid got stuck 😅 Can you try again?"
            _state.update {
                it.copy(
                    isThinking = false,
                    messages = it.messages + ChatMessage(nextId++, false, text, recipes, reply?.suggestions.orEmpty())
                )
            }
            if (_state.value.speakReplies) _speech.send(text)
        }
    }

    private companion object {
        const val TAG = "ChefViewModel"
    }
}
