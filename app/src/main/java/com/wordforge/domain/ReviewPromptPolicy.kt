package com.wordforge.domain

import com.wordforge.data.Word
import kotlin.time.Duration.Companion.days

/** Persisted state for the non-intrusive app-review prompt. */
data class ReviewPromptState(
    val hasOpenedStoreReview: Boolean = false,
    val hasDeclinedPrompt: Boolean = false,
    val firstSeenAt: Long = 0L,
    val lastPromptedAt: Long = 0L,
    val dismissCount: Int = 0,
)

/**
 * Decides when to show the app-review prompt to users who haven't opened the store
 * listing yet. Uses only local WordForge database progress and local preferences.
 */
object ReviewPromptPolicy {
    const val MIN_SAVED_ITEMS = 3
    const val MIN_TOTAL_REVIEWS = 5
    const val MIN_CORRECT_REVIEWS = 3
    const val MAX_SNOOZES = 3
    val MIN_APP_AGE_MS: Long = 3.days.inWholeMilliseconds
    val SNOOZE_COOLDOWN_MS: Long = 14.days.inWholeMilliseconds

    fun shouldShowPrompt(
        words: List<Word>,
        state: ReviewPromptState,
        onboardingComplete: Boolean,
        nowMs: Long,
    ): Boolean {
        if (!onboardingComplete) return false
        if (state.hasOpenedStoreReview || state.hasDeclinedPrompt) return false
        if (state.dismissCount >= MAX_SNOOZES) return false

        if (state.lastPromptedAt > 0L && nowMs - state.lastPromptedAt < SNOOZE_COOLDOWN_MS) {
            return false
        }

        if (words.size < MIN_SAVED_ITEMS) return false

        var totalCorrect = 0L
        var totalReviews = 0L
        var earliestWordCreatedAt = Long.MAX_VALUE
        for (word in words) {
            val correct = word.totalCorrect.coerceAtLeast(0).toLong()
            val incorrect = word.totalIncorrect.coerceAtLeast(0).toLong()
            totalCorrect += correct
            totalReviews += correct + incorrect
            if (word.createdAt > 0L && word.createdAt < earliestWordCreatedAt) {
                earliestWordCreatedAt = word.createdAt
            }
        }

        if (totalReviews < MIN_TOTAL_REVIEWS || totalCorrect < MIN_CORRECT_REVIEWS) {
            return false
        }

        val startedAt = listOfNotNull(
            state.firstSeenAt.takeIf { it > 0L },
            earliestWordCreatedAt.takeIf { it < Long.MAX_VALUE },
        ).minOrNull() ?: return false

        return nowMs - startedAt >= MIN_APP_AGE_MS
    }
}
