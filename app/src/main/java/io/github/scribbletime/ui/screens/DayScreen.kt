package io.github.scribbletime.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.scribbletime.R
import io.github.scribbletime.ui.theme.VintageTopBar
import io.github.scribbletime.data.Entry
import io.github.scribbletime.data.localDate
import io.github.scribbletime.data.localTime
import io.github.scribbletime.domain.onThisDay
import io.github.scribbletime.ui.DiaryViewModel
import io.github.scribbletime.ui.Markdown
import io.github.scribbletime.ui.Mood
import io.github.scribbletime.ui.MoodDot
import io.github.scribbletime.ui.theme.LocalVintage
import io.github.scribbletime.ui.theme.dashedBottom
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Timeline of one day: all its notes in time order, plus "on this day" from earlier years. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayScreen(
    vm: DiaryViewModel,
    initialDate: LocalDate,
    onOpenNote: (LocalDate, Long) -> Unit,
    onBack: () -> Unit,
) {
    var date by rememberSaveable { mutableStateOf(initialDate) }
    val today = LocalDate.now()
    val all by vm.entries.collectAsStateWithLifecycle()
    val notes = remember(all, date) {
        all.filter { it.date == date.toString() }.sortedWith(compareBy({ it.time }, { it.createdAt }))
    }
    val past = remember(all, date) { all.onThisDay(date) }
    val moods = notes.map { it.mood }.filter { it in 1..5 }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            VintageTopBar(
                title = {
                    Text(
                        if (date == today) stringResource(R.string.today)
                        else date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
                },
                actions = {
                    IconButton(onClick = { date = date.minusDays(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.previous_day))
                    }
                    IconButton(onClick = { date = date.plusDays(1) }, enabled = date.isBefore(today)) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.next_day))
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onOpenNote(date, 0L) },
                containerColor = LocalVintage.current.wax,
                contentColor = LocalVintage.current.onWax,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.add_note)) },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            if (notes.isNotEmpty()) {
                item {
                    Text(
                        listOfNotNull(
                            stringResource(R.string.notes_count, notes.size),
                            moods.takeIf { it.isNotEmpty() }?.let {
                                stringResource(R.string.average_mood, formatMood(it.average()))
                            },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                item {
                    Text(
                        stringResource(R.string.day_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            }
            items(notes, key = { it.id }) { note ->
                NoteCard(vm, note, showDate = false, query = "", onClick = { onOpenNote(date, note.id) })
            }
            if (past.isNotEmpty()) {
                item {
                    Text(
                        stringResource(R.string.on_this_day),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
                items(past, key = { "past-${it.id}" }) { note ->
                    NoteCard(vm, note, showDate = true, query = "", onClick = { onOpenNote(note.localDate(), note.id) })
                }
            }
        }
    }
}

/**
 * A note in a list, styled as a dated passage: time (and optionally date), mood, tags in
 * wax red, the text, and photos as small tilted prints. Passages are separated by a
 * dashed line instead of sitting in cards.
 */
@Composable
fun NoteCard(vm: DiaryViewModel, note: Entry, showDate: Boolean, query: String, onClick: () -> Unit) {
    val v = LocalVintage.current
    val mood = Mood.of(note.mood)
    val time = note.localTime().format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
    Column(
        Modifier
            .fillMaxWidth()
            .dashedBottom()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (showDate) note.localDate().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)) + " · " + time else time,
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = v.sepia,
                modifier = Modifier.weight(1f),
            )
            if (note.starred) {
                Icon(Icons.Filled.Star, stringResource(R.string.starred), tint = v.gold, modifier = Modifier.size(18.dp))
            }
            if (mood != null) {
                MoodDot(mood.color)
                Text(stringResource(mood.label), style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = v.sepia)
            }
        }
        if (note.tags.isNotEmpty()) {
            Text(
                note.tags.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = v.wax,
            )
        }
        if (note.text.isNotBlank()) {
            Text(
                highlightedSnippet(Markdown.plain(note.text), query, MaterialTheme.colorScheme.primaryContainer),
                style = MaterialTheme.typography.bodyLarge,
                color = v.ink,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (note.photos.isNotEmpty()) {
            Row(
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 6.dp, bottom = 4.dp, start = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                note.photos.forEachIndexed { i, name ->
                    // A small print: white border, soft shadow, a little tilted.
                    Box(
                        Modifier
                            .rotate(if (i % 2 == 0) -3f else 4f)
                            .shadow(3.dp)
                            .background(Color.White)
                            .padding(4.dp),
                    ) {
                        PhotoImage(vm.photoFile(name), maxPx = 200, modifier = Modifier.size(56.dp))
                    }
                }
            }
        }
    }
}
