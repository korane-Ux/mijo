package com.mijo.recipebox.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mijo.recipebox.data.prefs.UserPreferencesRepository
import com.mijo.recipebox.data.prefs.VoiceLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val name: String = "",
    val servings: Int = 2,
    val voice: VoiceLanguage = VoiceLanguage.ENGLISH
)

class OnboardingViewModel(private val preferences: UserPreferencesRepository) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    fun onNameChange(value: String) = _state.update { it.copy(name = value.take(24)) }
    fun onServingsChange(value: Int) = _state.update { it.copy(servings = value) }
    fun onVoiceChange(value: VoiceLanguage) = _state.update { it.copy(voice = value) }

    fun finish(onDone: () -> Unit) {
        viewModelScope.launch {
            val s = _state.value
            preferences.completeOnboarding(s.name, s.servings, s.voice)
            onDone()
        }
    }
}
