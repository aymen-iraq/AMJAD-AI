package com.amjad.ai.core.voice

import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandParserTest {
    @Test
    fun parsesArabicAndEnglishCommands() {
        assertTrue(VoiceCommandParser.parse("Open Alight Motion") is VoiceIntent.OpenApp)
        assertTrue(VoiceCommandParser.parse("افتح ألايت موشن") is VoiceIntent.OpenApp)
        assertTrue(VoiceCommandParser.parse("Analyze this screen") is VoiceIntent.AnalyzeScreen)
        assertTrue(VoiceCommandParser.parse("توقف") is VoiceIntent.StopTask)
        assertTrue(VoiceCommandParser.parse("Create a purple cinematic intro") is VoiceIntent.CreativeBrief)
    }
}
