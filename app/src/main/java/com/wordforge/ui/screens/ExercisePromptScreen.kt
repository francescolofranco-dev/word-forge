package com.wordforge.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.wordforge.data.LearningItemType
import com.wordforge.data.Word
import com.wordforge.domain.buildExercisePrompt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExercisePromptScreen(words: List<Word>, onNavigateBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedType by rememberSaveable { mutableStateOf<LearningItemType?>(null) }
    var selectedIds by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var preferredCount by rememberSaveable { mutableIntStateOf(5) }

    val matches = remember(words, query, selectedType) { filterWords(words, query, selectedType) }
    val selectedIdSet = remember(selectedIds) { selectedIds.toSet() }
    val selectedWords = remember(words, selectedIdSet) { words.filter { it.id in selectedIdSet } }
    val randomCount = preferredCount.coerceAtMost(matches.size)

    val context = LocalContext.current
    val clipboard = remember(context) { context.getSystemService(ClipboardManager::class.java) }

    fun copyPrompt(items: List<Word>) {
        clipboard.setPrimaryClip(ClipData.newPlainText("WordForge exercise prompt", buildExercisePrompt(items)))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(context, "Prompt copied", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Practice with AI") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            Surface(tonalElevation = 2.dp) {
                Column(
                    modifier = Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp),
                ) {
                    Button(
                        onClick = { copyPrompt(matches.shuffled().take(randomCount)) },
                        enabled = randomCount > 0,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Copy random prompt")
                    }
                    if (selectedWords.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { copyPrompt(selectedWords) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Copy selected (${selectedWords.size})")
                            }
                            TextButton(onClick = { selectedIds = arrayListOf() }) { Text("Clear") }
                        }
                    }
                }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 12.dp),
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = "Copy a prompt and paste it into your AI chat.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                    WordListFilters(
                        query = query,
                        selectedType = selectedType,
                        onQueryChange = { query = it },
                        onTypeChange = { selectedType = it },
                    )
                    if (matches.isEmpty()) {
                        Text(
                            text = if (words.isEmpty()) "Add items to create a prompt." else "No matching items.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Random selection",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { preferredCount = randomCount - 1 },
                                enabled = randomCount > 1,
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Fewer random items")
                            }
                            Text(randomCount.toString(), style = MaterialTheme.typography.titleMedium)
                            IconButton(
                                onClick = { preferredCount = randomCount + 1 },
                                enabled = randomCount < matches.size,
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "More random items")
                            }
                        }
                    }
                }
            }
            items(matches, key = Word::id) { word ->
                val selected = word.id in selectedIdSet
                val description = when (word.itemType) {
                    LearningItemType.SIMPLE_WORD -> word.meaning
                    LearningItemType.VERB_CONJUGATION -> word.verbConjugation?.tense
                        ?.takeIf { it.isNotBlank() } ?: LearningItemType.VERB_CONJUGATION.displayName
                }
                ListItem(
                    headlineContent = { Text(word.word) },
                    supportingContent = { Text(description) },
                    trailingContent = { Checkbox(checked = selected, onCheckedChange = null) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
                    modifier = Modifier.toggleable(value = selected, role = Role.Checkbox) { checked ->
                        selectedIds = ArrayList(if (checked) selectedIds + word.id else selectedIds - word.id)
                    },
                )
            }
        }
    }
}
