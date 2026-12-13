package com.wordforge.domain

import kotlin.random.Random

/**
 * Immutable session state for casual random practice using a shuffle-bag deck.
 */
data class RandomPracticeState(
    val queue: List<String> = emptyList(),
    val index: Int = 0,
    val round: Int = 0,
    val practicedCount: Int = 0,
    val correctCount: Int = 0,
    val lastShownId: String? = null,
) {
    val currentWordId: String?
        get() = queue.getOrNull(index)

    val cardInstanceKey: String
        get() = "$round-$index-${currentWordId.orEmpty()}"
}

/**
 * Pure shuffle-bag deck operations for non-destructive random word practice.
 */
object RandomPracticeDeck {

    fun create(ids: List<String>, random: Random = Random.Default): RandomPracticeState {
        val pool = ids.distinct()
        if (pool.isEmpty()) return RandomPracticeState()
        val shuffled = pool.shuffled(random)
        return RandomPracticeState(
            queue = shuffled,
            index = 0,
            round = 1,
            lastShownId = shuffled.first(),
        )
    }

    fun next(
        state: RandomPracticeState,
        availableIds: List<String>,
        random: Random = Random.Default,
    ): RandomPracticeState {
        val pool = availableIds.distinct()
        if (pool.isEmpty()) {
            return state.copy(queue = emptyList(), index = 0, lastShownId = null)
        }

        val poolSet = pool.toSet()
        for (nextIdx in (state.index + 1) until state.queue.size) {
            val candidateId = state.queue[nextIdx]
            if (candidateId in poolSet) {
                return state.copy(index = nextIdx, lastShownId = candidateId)
            }
        }

        val avoidId = state.currentWordId ?: state.lastShownId
        val shuffled = shuffleAvoidingFirst(pool, avoidId = avoidId, random = random)
        return state.copy(
            queue = shuffled,
            index = 0,
            round = state.round + 1,
            lastShownId = shuffled.first(),
        )
    }

    fun recordResult(state: RandomPracticeState, correct: Boolean): RandomPracticeState {
        return state.copy(
            practicedCount = state.practicedCount + 1,
            correctCount = if (correct) state.correctCount + 1 else state.correctCount,
        )
    }

    fun syncPool(
        state: RandomPracticeState,
        availableIds: List<String>,
        random: Random = Random.Default,
    ): RandomPracticeState {
        val pool = availableIds.distinct()
        if (pool.isEmpty()) {
            return state.copy(queue = emptyList(), index = 0, lastShownId = null)
        }

        val currentId = state.currentWordId
        if (currentId != null && currentId in pool) {
            return state
        }

        val shuffled = shuffleAvoidingFirst(pool, avoidId = state.lastShownId, random = random)
        return state.copy(
            queue = shuffled,
            index = 0,
            round = state.round + 1,
            lastShownId = shuffled.first(),
        )
    }

    private fun shuffleAvoidingFirst(
        ids: List<String>,
        avoidId: String?,
        random: Random,
    ): List<String> {
        val shuffled = ids.shuffled(random).toMutableList()
        if (shuffled.size > 1 && avoidId != null && shuffled.first() == avoidId) {
            val swapIndex = random.nextInt(1, shuffled.size)
            val first = shuffled[0]
            shuffled[0] = shuffled[swapIndex]
            shuffled[swapIndex] = first
        }
        return shuffled
    }
}
