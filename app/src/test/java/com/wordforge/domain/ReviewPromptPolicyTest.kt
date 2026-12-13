package com.wordforge.domain

import com.wordforge.data.Word
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.days

class ReviewPromptPolicyTest {
    private val nowMs = 100.days.inWholeMilliseconds
    private val fourDaysAgoMs = nowMs - 4.days.inWholeMilliseconds

    private fun sampleWords(
        count: Int = ReviewPromptPolicy.MIN_SAVED_ITEMS,
        totalCorrect: Int = ReviewPromptPolicy.MIN_CORRECT_REVIEWS,
        totalIncorrect: Int = ReviewPromptPolicy.MIN_TOTAL_REVIEWS - ReviewPromptPolicy.MIN_CORRECT_REVIEWS,
        createdAt: Long = fourDaysAgoMs,
    ): List<Word> {
        return List(count) { index ->
            Word(
                id = "word-$index",
                word = "term-$index",
                meaning = "meaning-$index",
                nextPromptAt = nowMs + 10_000L,
                createdAt = createdAt,
                totalCorrect = if (index == 0) totalCorrect else 0,
                totalIncorrect = if (index == 0) totalIncorrect else 0,
            )
        }
    }

    @Test
    fun returnsTrueWhenAllEligibilityCriteriaAreMet() {
        val result = ReviewPromptPolicy.shouldShowPrompt(
            words = sampleWords(),
            state = ReviewPromptState(firstSeenAt = fourDaysAgoMs),
            onboardingComplete = true,
            nowMs = nowMs,
        )
        assertTrue(result)
    }

    @Test
    fun returnsFalseWhenOnboardingIsIncomplete() {
        val result = ReviewPromptPolicy.shouldShowPrompt(
            words = sampleWords(),
            state = ReviewPromptState(firstSeenAt = fourDaysAgoMs),
            onboardingComplete = false,
            nowMs = nowMs,
        )
        assertFalse(result)
    }

    @Test
    fun returnsFalseWhenUserAlreadyOpenedStoreReview() {
        val result = ReviewPromptPolicy.shouldShowPrompt(
            words = sampleWords(),
            state = ReviewPromptState(
                hasOpenedStoreReview = true,
                firstSeenAt = fourDaysAgoMs,
            ),
            onboardingComplete = true,
            nowMs = nowMs,
        )
        assertFalse(result)
    }

    @Test
    fun returnsFalseWhenUserDeclinedPermanently() {
        val result = ReviewPromptPolicy.shouldShowPrompt(
            words = sampleWords(),
            state = ReviewPromptState(
                hasDeclinedPrompt = true,
                firstSeenAt = fourDaysAgoMs,
            ),
            onboardingComplete = true,
            nowMs = nowMs,
        )
        assertFalse(result)
    }

    @Test
    fun returnsFalseWhenMaxSnoozesReached() {
        val result = ReviewPromptPolicy.shouldShowPrompt(
            words = sampleWords(),
            state = ReviewPromptState(
                firstSeenAt = fourDaysAgoMs,
                lastPromptedAt = nowMs - 30.days.inWholeMilliseconds,
                dismissCount = ReviewPromptPolicy.MAX_SNOOZES,
            ),
            onboardingComplete = true,
            nowMs = nowMs,
        )
        assertFalse(result)
    }

    @Test
    fun respectsSnoozeCooldownAndReShowsAfterCooldown() {
        val snoozedRecently = ReviewPromptPolicy.shouldShowPrompt(
            words = sampleWords(),
            state = ReviewPromptState(
                firstSeenAt = fourDaysAgoMs,
                lastPromptedAt = nowMs - (ReviewPromptPolicy.SNOOZE_COOLDOWN_MS - 1L),
                dismissCount = 1,
            ),
            onboardingComplete = true,
            nowMs = nowMs,
        )
        assertFalse(snoozedRecently)

        val cooldownElapsed = ReviewPromptPolicy.shouldShowPrompt(
            words = sampleWords(),
            state = ReviewPromptState(
                firstSeenAt = fourDaysAgoMs,
                lastPromptedAt = nowMs - ReviewPromptPolicy.SNOOZE_COOLDOWN_MS,
                dismissCount = ReviewPromptPolicy.MAX_SNOOZES - 1,
            ),
            onboardingComplete = true,
            nowMs = nowMs,
        )
        assertTrue(cooldownElapsed)
    }

    @Test
    fun returnsFalseWhenSavedItemsOrReviewsAreBelowMinimums() {
        assertFalse(
            ReviewPromptPolicy.shouldShowPrompt(
                words = sampleWords(count = ReviewPromptPolicy.MIN_SAVED_ITEMS - 1),
                state = ReviewPromptState(firstSeenAt = fourDaysAgoMs),
                onboardingComplete = true,
                nowMs = nowMs,
            )
        )
        assertFalse(
            ReviewPromptPolicy.shouldShowPrompt(
                words = sampleWords(
                    totalCorrect = ReviewPromptPolicy.MIN_CORRECT_REVIEWS,
                    totalIncorrect = 0,
                ),
                state = ReviewPromptState(firstSeenAt = fourDaysAgoMs),
                onboardingComplete = true,
                nowMs = nowMs,
            )
        )
        assertFalse(
            ReviewPromptPolicy.shouldShowPrompt(
                words = sampleWords(
                    totalCorrect = ReviewPromptPolicy.MIN_CORRECT_REVIEWS - 1,
                    totalIncorrect = ReviewPromptPolicy.MIN_TOTAL_REVIEWS,
                ),
                state = ReviewPromptState(firstSeenAt = fourDaysAgoMs),
                onboardingComplete = true,
                nowMs = nowMs,
            )
        )
    }

    @Test
    fun requiresMinimumAppAge() {
        val tooNewMs = nowMs - (ReviewPromptPolicy.MIN_APP_AGE_MS - 1L)
        assertFalse(
            ReviewPromptPolicy.shouldShowPrompt(
                words = sampleWords(createdAt = tooNewMs),
                state = ReviewPromptState(firstSeenAt = tooNewMs),
                onboardingComplete = true,
                nowMs = nowMs,
            )
        )

        val exactAgeMs = nowMs - ReviewPromptPolicy.MIN_APP_AGE_MS
        assertTrue(
            ReviewPromptPolicy.shouldShowPrompt(
                words = sampleWords(createdAt = exactAgeMs),
                state = ReviewPromptState(firstSeenAt = exactAgeMs),
                onboardingComplete = true,
                nowMs = nowMs,
            )
        )
    }

    @Test
    fun existingUsersWithOlderWordsMeetAgeRequirementImmediatelyOnUpgrade() {
        val result = ReviewPromptPolicy.shouldShowPrompt(
            words = sampleWords(createdAt = fourDaysAgoMs),
            state = ReviewPromptState(firstSeenAt = nowMs),
            onboardingComplete = true,
            nowMs = nowMs,
        )
        assertTrue(result)
    }

    @Test
    fun handlesClockSkewSafely() {
        assertFalse(
            ReviewPromptPolicy.shouldShowPrompt(
                words = sampleWords(createdAt = nowMs + 1.days.inWholeMilliseconds),
                state = ReviewPromptState(firstSeenAt = nowMs + 1.days.inWholeMilliseconds),
                onboardingComplete = true,
                nowMs = nowMs,
            )
        )
        assertFalse(
            ReviewPromptPolicy.shouldShowPrompt(
                words = sampleWords(),
                state = ReviewPromptState(
                    firstSeenAt = fourDaysAgoMs,
                    lastPromptedAt = nowMs + 1_000L,
                    dismissCount = 1,
                ),
                onboardingComplete = true,
                nowMs = nowMs,
            )
        )
    }
}
