package com.wordforge.data

import android.content.Context
import androidx.core.content.edit
import com.wordforge.domain.ReviewPromptState

/** Stores app-review prompt history, snooze cooldowns, and opt-out state. */
class ReviewPromptPreferenceStore(context: Context) {
    private val preferences = context.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun readState(nowMs: Long = System.currentTimeMillis()): ReviewPromptState {
        var firstSeenAt = preferences.getLong(KEY_FIRST_SEEN_AT, 0L)
        if (firstSeenAt <= 0L) {
            firstSeenAt = nowMs
            preferences.edit { putLong(KEY_FIRST_SEEN_AT, firstSeenAt) }
        }
        return ReviewPromptState(
            hasOpenedStoreReview = preferences.getBoolean(KEY_HAS_OPENED_STORE_REVIEW, false),
            hasDeclinedPrompt = preferences.getBoolean(KEY_HAS_DECLINED_PROMPT, false),
            firstSeenAt = firstSeenAt,
            lastPromptedAt = preferences.getLong(KEY_LAST_PROMPTED_AT, 0L),
            dismissCount = preferences.getInt(KEY_DISMISS_COUNT, 0),
        )
    }

    fun recordOpenedStoreReview(nowMs: Long = System.currentTimeMillis()): ReviewPromptState {
        preferences.edit { putBoolean(KEY_HAS_OPENED_STORE_REVIEW, true) }
        return readState(nowMs)
    }

    fun recordDeclinedPrompt(nowMs: Long = System.currentTimeMillis()): ReviewPromptState {
        preferences.edit { putBoolean(KEY_HAS_DECLINED_PROMPT, true) }
        return readState(nowMs)
    }

    fun recordSnoozedPrompt(nowMs: Long = System.currentTimeMillis()): ReviewPromptState {
        val nextCount = preferences.getInt(KEY_DISMISS_COUNT, 0) + 1
        preferences.edit {
            putLong(KEY_LAST_PROMPTED_AT, nowMs)
            putInt(KEY_DISMISS_COUNT, nextCount)
        }
        return readState(nowMs)
    }

    companion object {
        const val PREFERENCES_NAME = "wordforge_review_prompt_preferences"
        private const val KEY_HAS_OPENED_STORE_REVIEW = "has_opened_store_review"
        private const val KEY_HAS_DECLINED_PROMPT = "has_declined_prompt"
        private const val KEY_FIRST_SEEN_AT = "first_seen_at"
        private const val KEY_LAST_PROMPTED_AT = "last_prompted_at"
        private const val KEY_DISMISS_COUNT = "dismiss_count"
    }
}
