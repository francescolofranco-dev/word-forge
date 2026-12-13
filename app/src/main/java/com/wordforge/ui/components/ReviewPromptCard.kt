package com.wordforge.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wordforge.ui.theme.LocalWordForgeColors
import com.wordforge.ui.theme.WordForgeTheme

@Composable
fun ReviewPromptCard(
    onRateClick: () -> Unit,
    onDismissLater: () -> Unit,
    onDeclinePermanently: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val wordForgeColors = LocalWordForgeColors.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("review_prompt_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 1.dp,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(wordForgeColors.celebrationContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = wordForgeColors.celebration,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Enjoying WordForge?",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "A quick rating on Google Play helps other learners discover the app.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FilledTonalButton(
                onClick = onRateClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = wordForgeColors.celebrationContainer,
                    contentColor = wordForgeColors.onCelebrationContainer,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = wordForgeColors.celebration,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Rate on Google Play",
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TextButton(
                    onClick = onDismissLater,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = "Maybe later",
                        textAlign = TextAlign.Center,
                    )
                }
                TextButton(
                    onClick = onDeclinePermanently,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = "Don't ask again",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Preview(name = "Review Prompt Light", widthDp = 360, showBackground = true)
@Composable
private fun ReviewPromptCardLightPreview() {
    WordForgeTheme(darkTheme = false) {
        ReviewPromptCard(
            onRateClick = {},
            onDismissLater = {},
            onDeclinePermanently = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}

@Preview(name = "Review Prompt Dark", widthDp = 360, showBackground = true)
@Composable
private fun ReviewPromptCardDarkPreview() {
    WordForgeTheme(darkTheme = true) {
        ReviewPromptCard(
            onRateClick = {},
            onDismissLater = {},
            onDeclinePermanently = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}
