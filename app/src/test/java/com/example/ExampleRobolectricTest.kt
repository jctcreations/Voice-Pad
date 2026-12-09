package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.speech.TtsEngine
import com.example.ui.theme.VoicePadTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `read app name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("VoicePad", appName)
    }

    @Test
    fun `splitIntoChunks preserves sentence boundaries and offsets`() {
        val input = "First sentence. Second sentence! Third one?"
        val chunks = TtsEngine.splitIntoChunks(input)
        assertEquals(3, chunks.size)
        assertEquals("First sentence.", chunks[0].text)
        assertEquals("Second sentence!", chunks[1].text)
        assertEquals("Third one?", chunks[2].text)
        assertEquals(
            "Second sentence!",
            input.substring(chunks[1].startOffset, chunks[1].endOffset)
        )
    }

    @Test
    fun `navigate across speak transcribe converse and library tabs`() {
        composeRule.setContent {
            VoicePadTheme(dynamicColor = false) {
                VoicePadApp()
            }
        }

        composeRule.onNodeWithTag("speak_text_input").assertIsDisplayed()
        composeRule.onNodeWithTag("speak_text_input").performTextInput("Hello VoicePad")

        composeRule.onNodeWithTag("nav_transcribe").performClick()
        composeRule.onNodeWithTag("mic_toggle_button").assertIsDisplayed()
        composeRule.onNodeWithTag("transcript_text_output")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("nav_converse").performClick()
        composeRule.onNodeWithTag("converse_flip_button").assertIsDisplayed()
        composeRule.onNodeWithTag("converse_reply_input")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("nav_phrases").performClick()
        composeRule.onNodeWithTag("library_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("add_phrase_button").assertIsDisplayed()
    }
}
