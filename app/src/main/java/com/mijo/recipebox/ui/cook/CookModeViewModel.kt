package com.mijo.recipebox.ui.cook

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.data.prefs.UserPreferencesRepository
import com.mijo.recipebox.data.prefs.VoiceLanguage
import com.mijo.recipebox.data.repository.RecipeRepository
import com.mijo.recipebox.domain.shopping.Quantities
import com.mijo.recipebox.domain.voice.CookCommand
import com.mijo.recipebox.domain.voice.StepTimers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CookIngredient(val emoji: String, val name: String, val quantity: String)

data class CookTimer(val totalSeconds: Int, val remainingSeconds: Int, val done: Boolean = false) {
    val label: String get() = "%d:%02d".format(remainingSeconds / 60, remainingSeconds % 60)
    val progress: Float get() = if (totalSeconds == 0) 0f else 1f - remainingSeconds.toFloat() / totalSeconds
}

data class CookUiState(
    val recipe: RecipeEntity? = null,
    val ingredients: List<CookIngredient> = emptyList(),
    val stepIndex: Int = 0,
    val servings: Int = 2,
    val finished: Boolean = false,
    val timer: CookTimer? = null,
    val readAloud: Boolean = true,
    val voiceLanguage: VoiceLanguage = VoiceLanguage.ENGLISH,
    val userName: String = "",
    val isLoading: Boolean = true
) {
    val steps: List<String> get() = recipe?.steps.orEmpty()
    val currentStep: String get() = steps.getOrElse(stepIndex) { "" }
    val isLastStep: Boolean get() = stepIndex >= steps.lastIndex
    val suggestedTimer: Int? get() = StepTimers.minutesIn(currentStep)
}

sealed interface CookEvent {
    data class Speak(val text: String) : CookEvent
    data object StopSpeaking : CookEvent
    data object Beep : CookEvent
    data object Close : CookEvent
}

/** Cook mode logic: steps, timers and voice commands. The voice itself lives in the UI layer. */
class CookModeViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: RecipeRepository,
    private val preferences: UserPreferencesRepository
) : ViewModel() {

    private val recipeId: Long = checkNotNull(savedStateHandle.get<Long>("recipeId"))
    private val requestedServings: Int = savedStateHandle.get<Int>("servings") ?: 0

    private val _state = MutableStateFlow(CookUiState())
    val state: StateFlow<CookUiState> = _state.asStateFlow()

    // A Channel keeps events until the screen collects them (nothing is lost during start-up).
    private val _events = Channel<CookEvent>(Channel.BUFFERED)
    val events: Flow<CookEvent> = _events.receiveAsFlow()

    private var timerJob: Job? = null

    private val fr: Boolean get() = _state.value.voiceLanguage == VoiceLanguage.FRENCH

    init {
        viewModelScope.launch {
            val prefs = preferences.current()
            val detail = repository.getRecipeDetail(recipeId)
            val recipe = detail?.recipe
            val servings = if (requestedServings > 0) requestedServings else prefs.defaultServings
            _state.update {
                it.copy(
                    recipe = recipe,
                    servings = servings,
                    ingredients = detail?.lines.orEmpty().map { line ->
                        val q = Quantities.scale(line.quantity, recipe?.servings ?: servings, servings)
                        CookIngredient(line.ingredient.emoji, line.ingredient.name, Quantities.format(q, line.unit))
                    },
                    readAloud = prefs.readStepsAloud,
                    voiceLanguage = prefs.voiceLanguage,
                    userName = prefs.userName,
                    isLoading = false
                )
            }
            if (recipe != null) {
                val intro = if (fr) {
                    "C'est parti pour ${recipe.title} ! Dis « suivant » quand tu es prêt."
                } else {
                    "Let's cook ${recipe.title}! Say “next” when you're ready."
                }
                say("$intro ${stepSpeech(0)}")
            }
        }
    }

    private fun stepSpeech(index: Int): String {
        val step = _state.value.steps.getOrNull(index) ?: return ""
        return if (fr) "Étape ${index + 1}. $step" else "Step ${index + 1}. $step"
    }

    private fun say(text: String, force: Boolean = false) {
        if (force || _state.value.readAloud) _events.trySend(CookEvent.Speak(text))
    }

    fun next() {
        val s = _state.value
        if (s.isLastStep) {
            finish()
            return
        }
        goTo(s.stepIndex + 1)
    }

    fun previous() {
        val s = _state.value
        if (s.finished) {
            _state.update { it.copy(finished = false) }
            return
        }
        if (s.stepIndex > 0) goTo(s.stepIndex - 1)
    }

    fun goTo(index: Int) {
        val s = _state.value
        if (index !in s.steps.indices) return
        _state.update { it.copy(stepIndex = index, finished = false) }
        say(stepSpeech(index))
    }

    fun repeat() = say(stepSpeech(_state.value.stepIndex), force = true)

    fun readIngredients() {
        val list = _state.value.ingredients.joinToString(", ") { "${it.quantity} ${it.name}" }
        say(if (fr) "Il te faut : $list." else "You need: $list.", force = true)
    }

    fun toggleReadAloud() {
        val enabled = !_state.value.readAloud
        _state.update { it.copy(readAloud = enabled) }
        viewModelScope.launch { preferences.setReadStepsAloud(enabled) }
        if (!enabled) _events.trySend(CookEvent.StopSpeaking) else repeat()
    }

    fun startTimer(minutes: Int) {
        timerJob?.cancel()
        val total = minutes * 60
        _state.update { it.copy(timer = CookTimer(total, total)) }
        say(if (fr) "Minuteur de $minutes minutes lancé." else "$minutes minute timer started.", force = true)
        timerJob = viewModelScope.launch {
            var remaining = total
            while (remaining > 0) {
                delay(1_000)
                remaining--
                _state.update { it.copy(timer = it.timer?.copy(remainingSeconds = remaining)) }
            }
            _state.update { it.copy(timer = it.timer?.copy(done = true)) }
            _events.trySend(CookEvent.Beep)
            say(if (fr) "Ding ! Ton minuteur de $minutes minutes est terminé." else "Ding! Your $minutes minute timer is done.", force = true)
        }
    }

    fun cancelTimer() {
        timerJob?.cancel()
        _state.update { it.copy(timer = null) }
    }

    fun finish() {
        _state.update { it.copy(finished = true) }
        val name = _state.value.userName.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""
        say(if (fr) "Et voilà ! Bon appétit$name !" else "And done! Bon appétit$name!", force = true)
    }

    /** Called by the voice controller when a command was recognized. */
    fun onVoiceCommand(command: CookCommand) {
        when (command) {
            CookCommand.Next -> next()
            CookCommand.Previous -> previous()
            CookCommand.Repeat -> repeat()
            CookCommand.Ingredients -> readIngredients()
            CookCommand.StopTalking -> _events.trySend(CookEvent.StopSpeaking)
            CookCommand.Finish -> if (_state.value.isLastStep || _state.value.finished) _events.trySend(CookEvent.Close) else finish()
            CookCommand.Help -> say(
                if (fr) "Tu peux dire : suivant, retour, répète, ingrédients, ou minuteur 5 minutes."
                else "You can say: next, back, repeat, ingredients, or timer 5 minutes.",
                force = true
            )
            CookCommand.CancelTimer -> {
                cancelTimer()
                say(if (fr) "Minuteur annulé." else "Timer cancelled.", force = true)
            }
            is CookCommand.StartTimer -> startTimer(command.minutes)
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
