package com.wordforge.ui.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wordforge.billing.TipJarCatalog
import com.wordforge.billing.TipJarUiState
import com.wordforge.billing.TipOption
import com.wordforge.ui.theme.WordForgeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TipJarDialogInstrumentedTest {
    @get:Rule
    val compose = createComposeRule()

    private val sampleOptions = listOf(
        TipOption(TipJarCatalog.PRODUCT_SMALL, "Espresso", "A quick pick-me-up", "$1.99"),
        TipOption(TipJarCatalog.PRODUCT_MEDIUM, "Coffee", "Fuel a coding session", "$4.99"),
        TipOption(TipJarCatalog.PRODUCT_LARGE, "Coffee & pastry", "Extra generous support", "$9.99"),
    )

    @Test
    fun loadingStateDisplaysLoadingCopyAndCloseButton() {
        var dismissed = 0
        compose.setContent {
            WordForgeTheme {
                TipJarDialog(
                    uiState = TipJarUiState.Loading,
                    onSelectTier = {},
                    onRetry = {},
                    onDismiss = { dismissed++ },
                )
            }
        }
        compose.onNode(isDialog()).assertIsDisplayed()
        compose.onNodeWithText("Buy me a coffee").assertIsDisplayed()
        compose.onNodeWithText("Loading options…").assertIsDisplayed()
        compose.onNodeWithText("Close").performClick()
        compose.runOnIdle { assertEquals(1, dismissed) }
    }

    @Test
    fun unavailableStateDisplaysMessageAndInvokesRetry() {
        var retries = 0
        compose.setContent {
            WordForgeTheme {
                TipJarDialog(
                    uiState = TipJarUiState.Unavailable("Google Play Billing is unavailable."),
                    onSelectTier = {},
                    onRetry = { retries++ },
                    onDismiss = {},
                )
            }
        }
        compose.onNodeWithText("Google Play Billing is unavailable.").assertIsDisplayed()
        compose.onNodeWithText("Try again").performClick()
        compose.runOnIdle { assertEquals(1, retries) }
    }

    @Test
    fun readyStateDisplaysTiersAndInvokesSelectTier() {
        val selected = mutableListOf<String>()
        compose.setContent {
            WordForgeTheme {
                TipJarDialog(
                    uiState = TipJarUiState.Ready(options = sampleOptions),
                    onSelectTier = { selected.add(it) },
                    onRetry = {},
                    onDismiss = {},
                )
            }
        }
        compose.onNodeWithText("Espresso").assertIsDisplayed().assertIsEnabled()
        compose.onNodeWithText("$1.99").assertIsDisplayed()
        compose.onNodeWithText("Coffee").performClick()
        compose.runOnIdle {
            assertEquals(listOf(TipJarCatalog.PRODUCT_MEDIUM), selected)
        }
    }

    @Test
    fun purchasingStateDisablesTierButtons() {
        compose.setContent {
            WordForgeTheme {
                TipJarDialog(
                    uiState = TipJarUiState.Ready(
                        options = sampleOptions,
                        purchasingProductId = TipJarCatalog.PRODUCT_MEDIUM,
                    ),
                    onSelectTier = {},
                    onRetry = {},
                    onDismiss = {},
                )
            }
        }
        compose.onNodeWithText("Espresso").assertIsNotEnabled()
        compose.onNodeWithText("Coffee & pastry").assertIsNotEnabled()
    }

    @Test
    fun largeFontScaleKeepsTiersScrollableAndCloseVisible() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.5f)) {
                WordForgeTheme {
                    TipJarDialog(
                        uiState = TipJarUiState.Ready(options = sampleOptions),
                        onSelectTier = {},
                        onRetry = {},
                        onDismiss = {},
                    )
                }
            }
        }
        compose.onNodeWithText("Coffee & pastry").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Close").assertIsDisplayed()
    }
}
