package com.wordforge.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wordforge.data.LearningItemType
import com.wordforge.data.Word
import com.wordforge.domain.RandomPracticeDeck
import com.wordforge.domain.RandomPracticeState
import com.wordforge.ui.components.QuizContent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RandomPracticeScreen(
    words: List<Word>,
    onFinished: () -> Unit,
) {
    var selectedType by rememberSaveable { mutableStateOf<LearningItemType?>(null) }
    var state by rememberSaveable(stateSaver = RandomPracticeStateSaver) {
        mutableStateOf(RandomPracticeState())
    }

    val hasSimpleWords = remember(words) {
        words.any { it.itemType == LearningItemType.SIMPLE_WORD }
    }
    val hasVerbs = remember(words) {
        words.any { it.itemType == LearningItemType.VERB_CONJUGATION }
    }
    val eligibleWords = remember(words, selectedType) {
        if (selectedType == null) words else words.filter { it.itemType == selectedType }
    }
    val eligibleIds = remember(eligibleWords) { eligibleWords.map { it.id } }

    LaunchedEffect(eligibleIds) {
        state = RandomPracticeDeck.syncPool(state, eligibleIds)
    }

    val currentWord = remember(state.currentWordId, eligibleWords) {
        state.currentWordId?.let { id -> eligibleWords.firstOrNull { it.id == id } }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Random practice",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = if (state.practicedCount == 0) {
                                "No schedule impact"
                            } else {
                                "${state.practicedCount} practiced · ${state.correctCount} got it"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onFinished) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Exit random practice",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (eligibleWords.isEmpty()) {
                NothingToPractice(onFinished = onFinished)
            } else {
                if (hasSimpleWords && hasVerbs) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedType == null,
                            onClick = {
                                if (selectedType != null) {
                                    selectedType = null
                                    state = RandomPracticeDeck.syncPool(state, words.map { it.id })
                                }
                            },
                            label = { Text("All") },
                        )
                        FilterChip(
                            selected = selectedType == LearningItemType.SIMPLE_WORD,
                            onClick = {
                                if (selectedType != LearningItemType.SIMPLE_WORD) {
                                    selectedType = LearningItemType.SIMPLE_WORD
                                    val filteredIds = words
                                        .filter { it.itemType == LearningItemType.SIMPLE_WORD }
                                        .map { it.id }
                                    state = RandomPracticeDeck.syncPool(state, filteredIds)
                                }
                            },
                            label = { Text("Words") },
                        )
                        FilterChip(
                            selected = selectedType == LearningItemType.VERB_CONJUGATION,
                            onClick = {
                                if (selectedType != LearningItemType.VERB_CONJUGATION) {
                                    selectedType = LearningItemType.VERB_CONJUGATION
                                    val filteredIds = words
                                        .filter { it.itemType == LearningItemType.VERB_CONJUGATION }
                                        .map { it.id }
                                    state = RandomPracticeDeck.syncPool(state, filteredIds)
                                }
                            },
                            label = { Text("Verbs") },
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                ) {
                    if (currentWord != null) {
                        QuizContent(
                            word = currentWord,
                            onCorrect = {
                                state = RandomPracticeDeck.recordResult(state, correct = true)
                            },
                            onIncorrect = {
                                state = RandomPracticeDeck.recordResult(state, correct = false)
                            },
                            onAdvance = {
                                state = RandomPracticeDeck.next(state, eligibleIds)
                            },
                            advanceLabel = "Next random",
                            sessionKey = state.cardInstanceKey,
                            practiceMode = true,
                        )
                    }
                }

                if (currentWord != null && eligibleIds.size > 1) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        OutlinedButton(
                            onClick = { state = RandomPracticeDeck.next(state, eligibleIds) },
                            modifier = Modifier
                                .widthIn(max = 560.dp)
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Skip",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NothingToPractice(onFinished: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Nothing to practice",
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Add some items first to practice them randomly.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(28.dp))
        Button(
            onClick = onFinished,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp),
        ) {
            Text(
                text = "Back to list",
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

private val RandomPracticeStateSaver = listSaver<RandomPracticeState, Any?>(
    save = { state ->
        listOf(
            state.queue,
            state.index,
            state.round,
            state.practicedCount,
            state.correctCount,
            state.lastShownId,
        )
    },
    restore = { saved ->
        @Suppress("UNCHECKED_CAST")
        RandomPracticeState(
            queue = saved[0] as List<String>,
            index = saved[1] as Int,
            round = saved[2] as Int,
            practicedCount = saved[3] as Int,
            correctCount = saved[4] as Int,
            lastShownId = saved[5] as String?,
        )
    },
)
