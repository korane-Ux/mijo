package com.mijo.recipebox.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.mijoDataStore: DataStore<Preferences> by preferencesDataStore(name = "mijo_prefs")

/** Language Mijo speaks and listens in during cook mode. */
enum class VoiceLanguage(val tag: String, val label: String, val flag: String) {
    ENGLISH("en-US", "English", "🇬🇧"),
    FRENCH("fr-FR", "Français", "🇫🇷")
}

data class UserPreferences(
    val onboardingDone: Boolean = false,
    val userName: String = "",
    val defaultServings: Int = 2,
    val voiceLanguage: VoiceLanguage = VoiceLanguage.ENGLISH,
    val readStepsAloud: Boolean = true,
    /** Version of the sample recipes already inserted (0 = never). */
    val seedVersion: Int = 0
)

/** Small key-value settings (onboarding answers) stored with Jetpack DataStore. */
class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {

    val preferences: Flow<UserPreferences> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs ->
            UserPreferences(
                onboardingDone = prefs[ONBOARDING_DONE] ?: false,
                userName = prefs[USER_NAME] ?: "",
                defaultServings = prefs[DEFAULT_SERVINGS] ?: 2,
                voiceLanguage = VoiceLanguage.entries.firstOrNull { it.name == prefs[VOICE_LANGUAGE] }
                    ?: VoiceLanguage.ENGLISH,
                readStepsAloud = prefs[READ_ALOUD] ?: true,
                seedVersion = prefs[SEED_VERSION] ?: 0
            )
        }

    suspend fun current(): UserPreferences = preferences.first()

    suspend fun completeOnboarding(name: String, servings: Int, voice: VoiceLanguage) {
        dataStore.edit {
            it[USER_NAME] = name.trim()
            it[DEFAULT_SERVINGS] = servings
            it[VOICE_LANGUAGE] = voice.name
            it[ONBOARDING_DONE] = true
        }
    }

    suspend fun setVoiceLanguage(voice: VoiceLanguage) {
        dataStore.edit { it[VOICE_LANGUAGE] = voice.name }
    }

    suspend fun setReadStepsAloud(enabled: Boolean) {
        dataStore.edit { it[READ_ALOUD] = enabled }
    }

    suspend fun markSeeded(version: Int) {
        dataStore.edit { it[SEED_VERSION] = version }
    }

    private companion object {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val USER_NAME = stringPreferencesKey("user_name")
        val DEFAULT_SERVINGS = intPreferencesKey("default_servings")
        val VOICE_LANGUAGE = stringPreferencesKey("voice_language")
        val READ_ALOUD = booleanPreferencesKey("read_steps_aloud")
        val SEED_VERSION = intPreferencesKey("seed_version")
    }
}
