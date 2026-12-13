package com.wordforge.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RandomPracticeDeckTest {

    @Test
    fun emptyPoolProducesEmptyState() {
        val state = RandomPracticeDeck.create(emptyList(), Random(1))
        assertNull(state.currentWordId)
        assertEquals(0, state.round)

        val advanced = RandomPracticeDeck.next(state, emptyList(), Random(1))
        assertNull(advanced.currentWordId)

        val synced = RandomPracticeDeck.syncPool(state, emptyList(), Random(1))
        assertNull(synced.currentWordId)
    }

    @Test
    fun singleItemWrapsAroundWithNewRoundAndDistinctKey() {
        val initial = RandomPracticeDeck.create(listOf("a"), Random(1))
        assertEquals("a", initial.currentWordId)
        assertEquals(1, initial.round)

        val next = RandomPracticeDeck.next(initial, listOf("a"), Random(1))
        assertEquals("a", next.currentWordId)
        assertEquals(2, next.round)
        assertNotEquals(initial.cardInstanceKey, next.cardInstanceKey)
    }

    @Test
    fun shuffleBagVisitsEveryItemOncePerRoundBeforeRepeating() {
        val ids = listOf("w1", "w2", "w3", "w4", "w5")
        var state = RandomPracticeDeck.create(ids, Random(42))

        val seenRound1 = mutableListOf(state.currentWordId!!)
        repeat(ids.size - 1) {
            state = RandomPracticeDeck.next(state, ids, Random(42))
            seenRound1.add(state.currentWordId!!)
        }

        assertEquals(1, state.round)
        assertEquals(ids.toSet(), seenRound1.toSet())
        assertEquals(ids.size, seenRound1.size)

        state = RandomPracticeDeck.next(state, ids, Random(42))
        assertEquals(2, state.round)
    }

    @Test
    fun roundBoundaryNeverRepeatsLastCardImmediatelyWhenPoolHasMultipleItems() {
        val ids = listOf("a", "b")
        for (seed in 0..50) {
            val random = Random(seed)
            var state = RandomPracticeDeck.create(ids, random)
            repeat(20) {
                val previous = state.currentWordId
                state = RandomPracticeDeck.next(state, ids, random)
                assertNotEquals(
                    "Immediate repeat on seed $seed at step $it",
                    previous,
                    state.currentWordId,
                )
            }
        }
    }

    @Test
    fun recordResultIncrementsCounters() {
        var state = RandomPracticeDeck.create(listOf("a", "b"), Random(7))
        state = RandomPracticeDeck.recordResult(state, correct = true)
        state = RandomPracticeDeck.recordResult(state, correct = false)
        state = RandomPracticeDeck.recordResult(state, correct = true)

        assertEquals(3, state.practicedCount)
        assertEquals(2, state.correctCount)
    }

    @Test
    fun syncPoolPreservesCurrentCardWhenStillEligible() {
        val initial = RandomPracticeDeck.create(listOf("a", "b", "c"), Random(3))
        val current = initial.currentWordId!!

        val synced = RandomPracticeDeck.syncPool(initial, listOf(current, "d"), Random(3))
        assertEquals(initial, synced)
    }

    @Test
    fun syncPoolReshufflesWhenCurrentCardRemovedOrFilteredOut() {
        val initial = RandomPracticeDeck.create(listOf("a", "b"), Random(5))
        val current = initial.currentWordId!!
        val remaining = listOf("a", "b").filter { it != current }

        val synced = RandomPracticeDeck.syncPool(initial, remaining, Random(5))
        assertEquals(remaining.single(), synced.currentWordId)
        assertTrue(synced.round > initial.round)
    }

    @Test
    fun nextSkipsRemovedItemsInCurrentQueue() {
        val state = RandomPracticeState(
            queue = listOf("a", "b", "c"),
            index = 0,
            round = 1,
            lastShownId = "a",
        )
        val next = RandomPracticeDeck.next(state, availableIds = listOf("a", "c"), random = Random(1))
        assertEquals("c", next.currentWordId)
        assertEquals(1, next.round)
    }
}
