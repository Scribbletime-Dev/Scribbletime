package io.github.scribbletime.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.scribbletime.R
import io.github.scribbletime.ui.theme.VintageTopBar
import io.github.scribbletime.ui.DiaryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagsScreen(vm: DiaryViewModel, onBack: () -> Unit) {
    val tags by vm.allTags.collectAsStateWithLifecycle()
    val entries by vm.entries.collectAsStateWithLifecycle()
    val counts = remember(entries) { entries.flatMap { it.tags }.groupingBy { it }.eachCount() }

    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            VintageTopBar(
                title = { Text(stringResource(R.string.manage_tags)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }) { Icon(Icons.Filled.Add, stringResource(R.string.new_tag)) }
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
            itemsIndexed(tags, key = { _, t -> t }) { i, tag ->
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text(tag) },
                    supportingContent = { Text(stringResource(R.string.word_in_n, counts[tag] ?: 0)) },
                    trailingContent = {
                        Row {
                            IconButton(onClick = { vm.moveTag(tag, -1) }, enabled = i > 0) {
                                Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.move_up))
                            }
                            IconButton(onClick = { vm.moveTag(tag, 1) }, enabled = i < tags.lastIndex) {
                                Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.move_down))
                            }
                            IconButton(onClick = { renaming = tag }) {
                                Icon(Icons.Filled.Edit, stringResource(R.string.rename))
                            }
                            IconButton(onClick = { deleting = tag }) {
                                Icon(Icons.Filled.Delete, stringResource(R.string.delete))
                            }
                        }
                    },
                )
            }
            item { ListItem(colors = ListItemDefaults.colors(containerColor = Color.Transparent), headlineContent = {}, supportingContent = { Text(stringResource(R.string.tags_help)) }) }
            item { Spacer(Modifier.height(88.dp)) } // room for the add button
        }
    }

    if (adding) {
        TextInputDialog(
            title = stringResource(R.string.new_tag),
            initial = "",
            onDismiss = { adding = false },
            onConfirm = {
                vm.addTag(it)
                adding = false
            },
        )
    }
    renaming?.let { tag ->
        TextInputDialog(
            title = stringResource(R.string.rename),
            initial = tag,
            onDismiss = { renaming = null },
            onConfirm = {
                vm.renameTag(tag, it)
                renaming = null
            },
        )
    }
    deleting?.let { tag ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_tag_title, tag)) },
            text = { Text(stringResource(R.string.delete_tag_text, counts[tag] ?: 0)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteTag(tag)
                    deleting = null
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
