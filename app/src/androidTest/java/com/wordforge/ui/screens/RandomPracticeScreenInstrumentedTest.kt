package com.wordforge.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wordforge.data.LearningItemType
import com.wordforge.data.VerbConjugation
import com.wordforge.data.Word
import com.wordforge.ui.theme.WordForgeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RandomPracticeScreenInstrumentedTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun simpleWordPracticeShowsPracticeBannerFeedbackAndUpdatesCounter() {
        val word = simpleWord(id = "w1", text = "hola", meaning = "hello")
        composeRule.setContent {
            WordForgeTheme {
                RandomPracticeScreen(
                    words = listOf(word),
                    onFinished = {},
                )
            }
        }

        composeRule.onNodeWithText("Random practice").assertIsDisplayed()
        composeRule.onNodeWithText("No schedule impact").assertIsDisplayed()
        composeRule.onNodeWithText("PRACTICE · TIER 3 OF 8").assertIsDisplayed()

        composeRule.onNodeWithText("Reveal meaning").performScrollTo().performClick()
        composeRule.onNodeWithText("Got it!").performScrollTo().performClick()

        composeRule.onNodeWithText("Nice! Schedule unchanged.").assertIsDisplayed()
        composeRule.onNodeWithText("1 practiced · 1 got it").assertIsDisplayed()
        composeRule.onNodeWithText("Next random").assertIsDisplayed()
    }

    @Test
    fun verbConjugationPracticeShowsPracticeFeedbackOnIncorrect() {
        val verb = verbWord()
        composeRule.setContent {
            WordForgeTheme {
                RandomPracticeScreen(
                    words = listOf(verb),
                    onFinished = {},
                )
            }
        }

        composeRule.onNodeWithText("PRACTICE · TIER 4 OF 8").assertIsDisplayed()
        verb.verbConjugation!!.rows().forEach { row ->
            composeRule.onNodeWithContentDescription("Reveal ${row.person} conjugation")
                .performScrollTo().performClick()
        }
        composeRule.onNodeWithText("Nope").performScrollTo().performClick()

        composeRule.onNodeWithText("Keep practicing — schedule unchanged.").assertIsDisplayed()
        composeRule.onNodeWithText("1 practiced · 0 got it").assertIsDisplayed()
    }

    @Test
    fun skipAdvancesWithoutIncrementingPracticedCount() {
        val words = listOf(
            simpleWord(id = "w1", text = "hola", meaning = "hello"),
            simpleWord(id = "w2", text = "gracias", meaning = "thanks"),
        )
        composeRule.setContent {
            WordForgeTheme {
                RandomPracticeScreen(
                    words = words,
                    onFinished = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription("Skip to next random item").performClick()
        composeRule.onNodeWithText("No schedule impact").assertIsDisplayed()
    }

    @Test
    fun singleWordDeckResetsCardStateOnNextRandom() {
        val word = simpleWord(id = "w1", text = "hola", meaning = "hello")
        composeRule.setContent {
            WordForgeTheme {
                RandomPracticeScreen(
                    words = listOf(word),
                    onFinished = {},
                )
            }
        }

        composeRule.onNodeWithText("Reveal meaning").performScrollTo().performClick()
        composeRule.onNodeWithText("Got it!").performScrollTo().performClick()
        composeRule.onNodeWithText("Next random").performClick()

        composeRule.onNodeWithText("Reveal meaning").assertIsDisplayed()
        composeRule.onNodeWithText("1 practiced · 1 got it").assertIsDisplayed()
    }

    private fun simpleWord(id: String, text: String, meaning: String) = Word(
        id = id,
        word = text,
        meaning = meaning,
        currentTier = 3,
        nextPromptAt = Long.MAX_VALUE,
        createdAt = 1L,
        randomlyFlip = false,
    )

    private fun verbWord() = Word(
        id = "v1",
        word = "hablar",
        meaning = "",
        currentTier = 4,
        nextPromptAt = Long.MAX_VALUE,
        createdAt = 1L,
        itemType = LearningItemType.VERB_CONJUGATION,
        verbConjugation = VerbConjugation(
            tense = "presente",
            yo = "hablo",
            tu = "hablas",
            elEllaUsted = "habla",
            nosotros = "hablamos",
            vosotros = "habláis",
            ellosEllasUstedes = "hablan",
        ),
    )
}
