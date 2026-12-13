package com.wordforge.ui.components

import android.content.ActivityNotFoundException
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wordforge.ui.StoreReviewLauncher
import com.wordforge.ui.screens.AboutDialog
import com.wordforge.ui.screens.AllDone
import com.wordforge.ui.theme.WordForgeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReviewPromptCardInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun reviewPromptCardDisplaysCopyAndInvokesAllActions() {
        var rateClicks = 0
        var laterClicks = 0
        var declineClicks = 0

        composeRule.setContent {
            WordForgeTheme {
                ReviewPromptCard(
                    onRateClick = { rateClicks++ },
                    onDismissLater = { laterClicks++ },
                    onDeclinePermanently = { declineClicks++ },
                )
            }
        }

        composeRule.onNodeWithText("Enjoying WordForge?").assertIsDisplayed()
        composeRule.onNodeWithText("A quick rating on Google Play helps other learners discover the app.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Rate on Google Play").performClick()
        composeRule.onNodeWithText("Maybe later").performClick()
        composeRule.onNodeWithText("Don't ask again").performClick()

        composeRule.runOnIdle {
            assertEquals(1, rateClicks)
            assertEquals(1, laterClicks)
            assertEquals(1, declineClicks)
        }
    }

    @Test
    fun reviewPromptCardKeepsActionsVisibleAtNarrowWidthAndLargeFont() {
        var rateClicks = 0
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.5f)) {
                WordForgeTheme {
                    Box(modifier = Modifier.width(320.dp)) {
                        ReviewPromptCard(
                            onRateClick = { rateClicks++ },
                            onDismissLater = {},
                            onDeclinePermanently = {},
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("Rate on Google Play").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Maybe later").assertIsDisplayed()
        composeRule.onNodeWithText("Don't ask again").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(1, rateClicks) }
    }

    @Test
    fun allDoneShowsReviewPromptOnlyWhenEnabled() {
        composeRule.setContent {
            WordForgeTheme {
                AllDone(
                    reviewed = 3,
                    onFinished = {},
                    showReviewPrompt = true,
                )
            }
        }
        composeRule.onNodeWithText("Enjoying WordForge?").assertIsDisplayed()
    }

    @Test
    fun allDoneHidesReviewPromptWhenDisabled() {
        composeRule.setContent {
            WordForgeTheme {
                AllDone(
                    reviewed = 3,
                    onFinished = {},
                    showReviewPrompt = false,
                )
            }
        }
        composeRule.onNodeWithText("Enjoying WordForge?").assertDoesNotExist()
    }

    @Test
    fun aboutDialogShowsRateButtonAndInvokesCallback() {
        var rateClicks = 0
        composeRule.setContent {
            WordForgeTheme {
                AboutDialog(
                    onRateApp = { rateClicks++ },
                    onDismiss = {},
                )
            }
        }
        composeRule.onNodeWithText("Rate on Google Play").assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertEquals(1, rateClicks) }
    }

    @Test
    fun storeReviewLauncherFallsBackToWebAndReportsUnavailable() {
        var fallbackCalls = 0
        var unavailableCalls = 0

        assertTrue(
            StoreReviewLauncher.launchWithFallback(
                launchPrimary = {},
                launchFallback = { fallbackCalls++ },
                onUnavailable = { unavailableCalls++ },
            )
        )
        assertEquals(0, fallbackCalls)
        assertEquals(0, unavailableCalls)

        assertTrue(
            StoreReviewLauncher.launchWithFallback(
                launchPrimary = { throw ActivityNotFoundException("no play store") },
                launchFallback = { fallbackCalls++ },
                onUnavailable = { unavailableCalls++ },
            )
        )
        assertEquals(1, fallbackCalls)
        assertEquals(0, unavailableCalls)

        assertFalse(
            StoreReviewLauncher.launchWithFallback(
                launchPrimary = { throw ActivityNotFoundException("no play store") },
                launchFallback = { throw ActivityNotFoundException("no browser") },
                onUnavailable = { unavailableCalls++ },
            )
        )
        assertEquals(1, unavailableCalls)
    }
}
