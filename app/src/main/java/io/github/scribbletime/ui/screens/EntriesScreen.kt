package io.github.scribbletime.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.scribbletime.R
import io.github.scribbletime.data.Entry
import io.github.scribbletime.data.localDate
import io.github.scribbletime.domain.EntryFilter
import io.github.scribbletime.domain.Period
import io.github.scribbletime.domain.applyFilter
import io.github.scribbletime.ui.DiaryViewModel
import io.github.scribbletime.ui.Mood
import io.github.scribbletime.ui.MoodDot
import io.github.scribbletime.ui.theme.LocalVintage
import io.github.scribbletime.ui.theme.VintageTopBar
import io.github.scribbletime.ui.theme.paper
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Entries: one search bar and a Filter button. Period, mood and tags live in a bottom sheet;
 * active filters show as removable chips. Notes are grouped under one heading per day.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntriesScreen(vm: DiaryViewModel, onOpenNote: (LocalDate, Long) -> Unit) {
    val v = LocalVintage.current
    val all by vm.entries.collectAsStateWithLifecycle()
    val filtered by vm.filtered.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val allTags by vm.allTags.collectAsStateWithLifecycle()
    val usedTags = remember(all) { all.flatMap { it.tags }.toSet() }

    // The text field keeps its own state (avoids cursor jumps) and pushes changes to the ViewModel.
    var query by rememberSaveable { mutableStateOf(vm.filter.value.query) }
    LaunchedEffect(query) { vm.setQuery(query) }
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    val active = filter.activeCount()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { VintageTopBar(title = { Text(stringResource(R.string.tab_entries)) }, showLogo = true) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.search_hint), fontStyle = FontStyle.Italic) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = v.sepia) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Filled.Close, stringResource(R.string.clear))
                                }
                            }
                        },
                    )
                    IconButton(
                        onClick = { vm.toggleStarredOnly() },
                        modifier = Modifier
                            .size(52.dp)
                            .border(1.5.dp, if (filter.starredOnly) v.gold else v.sepia, RoundedCornerShape(4.dp)),
                    ) {
                        Icon(
                            if (filter.starredOnly) Icons.Filled.Star else Icons.Filled.StarBorder,
                            stringResource(R.string.starred_only),
                            tint = if (filter.starredOnly) v.gold else v.sepia,
                        )
                    }
                    BadgedBox(badge = { if (active > 0) Badge(containerColor = v.wax, contentColor = v.onWax) { Text("$active") } }) {
                        IconButton(
                            onClick = { sheetOpen = true },
                            modifier = Modifier
                                .size(52.dp)
                                .border(1.5.dp, v.sepia, RoundedCornerShape(4.dp)),
                        ) {
                            Icon(Icons.Filled.Tune, stringResource(R.string.filters), tint = v.sepia)
                        }
                    }
                }
            }
            if (active > 0) {
                item {
                    Row(
                        Modifier
                            .padding(top = 8.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (filter.starredOnly) {
                            RemovableChip(stringResource(R.string.starred)) { vm.toggleStarredOnly() }
                        }
                        if (filter.period != Period.ALL) {
                            RemovableChip(stringResource(periodLabel(filter.period))) { vm.setPeriod(Period.ALL) }
                        }
                        filter.moods.sorted().forEach { m ->
                            Mood.of(m)?.let { mood ->
                                RemovableChip(stringResource(mood.label), dot = mood) { vm.toggleMood(m) }
                            }
                        }
                        filter.tags.forEach { t -> RemovableChip(t) { vm.toggleTag(t) } }
                    }
                }
            }
            if (all.isNotEmpty()) {
                item { Summary(filtered) }
            }
            var lastDate = ""
            filtered.forEach { note ->
                if (note.date != lastDate) {
                    val date = note.date
                    lastDate = date
                    item(key = "head-$date") {
                        Text(
                            note.localDate().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)),
                            style = MaterialTheme.typography.titleSmall,
                            color = v.sepia,
                            modifier = Modifier.padding(top = 20.dp, bottom = 2.dp),
                        )
                    }
                }
                item(key = note.id) {
                    NoteCard(vm, note, showDate = false, query = query, onClick = { onOpenNote(note.localDate(), note.id) })
                }
            }
            if (filtered.isEmpty()) {
                item {
                    Text(
                        stringResource(if (all.isEmpty()) R.string.no_entries else R.string.no_matches),
                        style = MaterialTheme.typography.bodyMedium,
                        color = v.muted,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            }
        }
    }

    if (sheetOpen) {
        FilterSheet(
            filter = filter,
            tags = allTags.filter { it in usedTags || it in filter.tags },
            count = all.applyFilter(filter).size,
            vm = vm,
            onDismiss = { sheetOpen = false },
        )
    }
}

private fun EntryFilter.activeCount(): Int =
    (if (period != Period.ALL) 1 else 0) + (if (starredOnly) 1 else 0) + moods.size + tags.size

@Composable
private fun RemovableChip(label: String, dot: Mood? = null, onRemove: () -> Unit) {
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(label) },
        leadingIcon = dot?.let { d -> @Composable { MoodDot(d.color) } },
        trailingIcon = { Icon(Icons.Filled.Close, stringResource(R.string.remove_filter), modifier = Modifier.size(16.dp)) },
    )
}

/** One quiet line: note count, average mood, thin colour bar. */
@Composable
private fun Summary(list: List<Entry>) {
    val v = LocalVintage.current
    val moods = list.map { it.mood }.filter { it in 1..5 }
    val distribution = (1..5).map { m -> moods.count { it == m } }
    Row(
        Modifier.padding(top = 12.dp).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            listOfNotNull(
                stringResource(R.string.notes_count, list.size),
                moods.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.average_mood, formatMood(it.average())) },
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic,
            color = v.muted,
        )
        MoodDistributionBar(distribution, Modifier.weight(1f))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(
    filter: EntryFilter,
    tags: List<String>,
    count: Int,
    vm: DiaryViewModel,
    onDismiss: () -> Unit,
) {
    val v = LocalVintage.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .paper()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
        ) {
            Box(
                Modifier
                    .padding(top = 10.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .background(v.line, RoundedCornerShape(2.dp))
                    .align(Alignment.CenterHorizontally),
            )
            SheetHeading(stringResource(R.string.starred))
            FilterChip(
                selected = filter.starredOnly,
                onClick = { vm.toggleStarredOnly() },
                label = { Text(stringResource(R.string.starred_only)) },
                leadingIcon = { Icon(Icons.Filled.Star, null, tint = v.gold, modifier = Modifier.size(18.dp)) },
            )
            SheetHeading(stringResource(R.string.period))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Period.values().forEach { p ->
                    FilterChip(
                        selected = filter.period == p,
                        onClick = { vm.setPeriod(p) },
                        label = { Text(stringResource(periodLabel(p))) },
                    )
                }
            }
            SheetHeading(stringResource(R.string.mood_heading))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Mood.values().forEach { m ->
                    FilterChip(
                        selected = m.value in filter.moods,
                        onClick = { vm.toggleMood(m.value) },
                        label = { Text(stringResource(m.label)) },
                        leadingIcon = { MoodDot(m.color) },
                    )
                }
            }
            if (tags.isNotEmpty()) {
                SheetHeading(stringResource(R.string.tags))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tags.forEach { t ->
                        FilterChip(selected = t in filter.tags, onClick = { vm.toggleTag(t) }, label = { Text(t) })
                    }
                }
            }
            Row(
                Modifier.padding(vertical = 16.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { vm.clearFilters() }) { Text(stringResource(R.string.clear), color = v.wax) }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = v.wax, contentColor = v.onWax),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.height(48.dp),
                ) { Text(stringResource(R.string.show_n_notes, count)) }
            }
        }
    }
}

@Composable
private fun SheetHeading(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
}

fun periodLabel(p: Period): Int = when (p) {
    Period.ALL -> R.string.period_all
    Period.WEEK -> R.string.period_week
    Period.MONTH -> R.string.period_month
    Period.QUARTER -> R.string.period_quarter
    Period.YEAR -> R.string.period_year
}
