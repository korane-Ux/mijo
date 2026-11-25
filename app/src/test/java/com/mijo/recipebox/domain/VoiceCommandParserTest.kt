package com.mijo.recipebox.domain

import com.mijo.recipebox.domain.voice.CookCommand
import com.mijo.recipebox.domain.voice.NumberWords
import com.mijo.recipebox.domain.voice.StepTimers
import com.mijo.recipebox.domain.voice.VoiceCommandParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceCommandParserTest {

    @Test
    fun englishCommands() {
        assertEquals(CookCommand.Next, VoiceCommandParser.parse("next"))
        assertEquals(CookCommand.Next, VoiceCommandParser.parse("OK, next step please"))
        assertEquals(CookCommand.Previous, VoiceCommandParser.parse("go back"))
        assertEquals(CookCommand.Repeat, VoiceCommandParser.parse("can you repeat"))
        assertEquals(CookCommand.Ingredients, VoiceCommandParser.parse("what do I need"))
        assertEquals(CookCommand.Finish, VoiceCommandParser.parse("I'm finished"))
    }

    @Test
    fun frenchCommands() {
        assertEquals(CookCommand.Next, VoiceCommandParser.parse("Suivant"))
        assertEquals(CookCommand.Next, VoiceCommandParser.parse("étape suivante"))
        assertEquals(CookCommand.Previous, VoiceCommandParser.parse("précédent"))
        assertEquals(CookCommand.Repeat, VoiceCommandParser.parse("Répète"))
        assertEquals(CookCommand.Ingredients, VoiceCommandParser.parse("les ingrédients"))
        assertEquals(CookCommand.StopTalking, VoiceCommandParser.parse("chut"))
    }

    @Test
    fun timers_withDigitsAndWords() {
        assertEquals(CookCommand.StartTimer(5), VoiceCommandParser.parse("timer 5 minutes"))
        assertEquals(CookCommand.StartTimer(10), VoiceCommandParser.parse("set a timer for ten minutes"))
        assertEquals(CookCommand.StartTimer(20), VoiceCommandParser.parse("minuteur vingt minutes"))
        assertEquals(CookCommand.StartTimer(60), VoiceCommandParser.parse("minuteur une heure"))
        assertEquals(CookCommand.StartTimer(30), VoiceCommandParser.parse("timer half an hour"))
        assertEquals(CookCommand.CancelTimer, VoiceCommandParser.parse("cancel the timer"))
    }

    @Test
    fun unknownSentence_returnsNull() {
        assertNull(VoiceCommandParser.parse("the cat is sleeping"))
        assertNull(VoiceCommandParser.parse(""))
    }

    @Test
    fun parseBest_takesFirstUnderstoodAlternative() {
        val result = VoiceCommandParser.parseBest(listOf("necks", "next"))
        assertEquals(CookCommand.Next, result?.first)
        assertEquals("next", result?.second)
    }

    @Test
    fun numberWords_ignoreArticleA() {
        assertNull(NumberWords.extractMinutes("start a timer"))
    }

    @Test
    fun stepTimers_findDurationsInSteps() {
        assertEquals(9, StepTimers.minutesIn("Cook the spaghetti in salted boiling water for 9 minutes."))
        assertEquals(15, StepTimers.minutesIn("Preheat the oven to 250°C for 15 minutes."))
        assertEquals(4, StepTimers.minutesIn("Simmer 3-4 min"))
        assertEquals(60, StepTimers.minutesIn("Let it rest 1 hour"))
        assertNull(StepTimers.minutesIn("Serve with grated parmesan."))
    }
}
