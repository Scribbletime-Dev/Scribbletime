package io.github.scribbletime.ui.screens

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.scribbletime.R
import io.github.scribbletime.ui.DiaryViewModel
import io.github.scribbletime.ui.theme.VintageTopBar

/** Settings → Hidden words: words hidden from Insights' word patterns, each with Restore. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HiddenWordsScreen(vm: DiaryViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val words = settings.hiddenWords.sorted()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            VintageTopBar(
                title = { Text(stringResource(R.string.hidden_words)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
                },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
            if (words.isEmpty()) {
                item {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = { Text(stringResource(R.string.hidden_words_empty)) },
                    )
                }
            }
            items(words, key = { it }) { word ->
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text(word) },
                    trailingContent = {
                        TextButton(onClick = { vm.unhideWord(word) }) { Text(stringResource(R.string.restore)) }
                    },
                )
            }
            item {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = {},
                    supportingContent = {
                        Text(stringResource(R.string.hidden_words_help), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                )
            }
        }
    }
}
