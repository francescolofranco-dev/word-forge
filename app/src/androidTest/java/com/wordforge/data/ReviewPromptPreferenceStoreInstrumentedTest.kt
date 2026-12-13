package com.wordforge.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReviewPromptPreferenceStoreInstrumentedTest {
    @Test
    fun persistsFirstSeenSnoozeDeclineAndStoreReviewState() {
        val context = InstrumentationRegistry.getInstrumentation().context
        val preferences = context.getSharedPreferences(
            ReviewPromptPreferenceStore.PREFERENCES_NAME,
            Context.MODE_PRIVATE,
        )
        preferences.edit().clear().commit()
        try {
            val store = ReviewPromptPreferenceStore(context)
            val initial = store.readState(nowMs = 1_000L)
            assertEquals(1_000L, initial.firstSeenAt)
            assertFalse(initial.hasOpenedStoreReview)
            assertFalse(initial.hasDeclinedPrompt)
            assertEquals(0L, initial.lastPromptedAt)
            assertEquals(0, initial.dismissCount)

            val subsequent = store.readState(nowMs = 5_000L)
            assertEquals(1_000L, subsequent.firstSeenAt)

            val snoozed = store.recordSnoozedPrompt(nowMs = 2_000L)
            assertEquals(2_000L, snoozed.lastPromptedAt)
            assertEquals(1, snoozed.dismissCount)

            val declined = store.recordDeclinedPrompt(nowMs = 3_000L)
            assertTrue(declined.hasDeclinedPrompt)

            val opened = store.recordOpenedStoreReview(nowMs = 4_000L)
            assertTrue(opened.hasOpenedStoreReview)

            val reloaded = ReviewPromptPreferenceStore(context).readState(nowMs = 9_000L)
            assertEquals(1_000L, reloaded.firstSeenAt)
            assertEquals(2_000L, reloaded.lastPromptedAt)
            assertEquals(1, reloaded.dismissCount)
            assertTrue(reloaded.hasDeclinedPrompt)
            assertTrue(reloaded.hasOpenedStoreReview)
        } finally {
            preferences.edit().clear().commit()
        }
    }
}
