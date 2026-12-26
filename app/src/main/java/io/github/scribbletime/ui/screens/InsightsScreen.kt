package io.github.scribbletime.ui.screens

import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.scribbletime.ui.theme.LocalVintage
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.scribbletime.R
import io.github.scribbletime.ui.theme.VintageTopBar
import io.github.scribbletime.data.Entry
import io.github.scribbletime.data.localDate
import io.github.scribbletime.domain.InsightsCalculator
import io.github.scribbletime.domain.WordStat
import io.github.scribbletime.ui.DiaryViewModel
import io.github.scribbletime.ui.Mood
import io.github.scribbletime.ui.MoodDot
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(vm: DiaryViewModel) {
    val all by vm.entries.collectAsStateWithLifecycle()
    val filtered by vm.filtered.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val today = LocalDate.now()

    val stopWords by vm.stopWords.collectAsStateWithLifecycle()
    val insights = remember(filtered, today, stopWords) { InsightsCalculator.compute(filtered, today, stopWords = stopWords) }
    var hiding by remember { mutableStateOf<String?>(null) }
    // Streaks are about the writing habit, so they always use every entry.
    val dates = remember(all) { all.map { it.localDate() }.toSet() }
    val streak = remember(dates, today) { InsightsCalculator.currentStreak(dates, today) }
    val longest = remember(dates) { InsightsCalculator.longestStreak(dates) }

    Scaffold(containerColor = Color.Transparent, topBar = { VintageTopBar(title = { Text(stringResource(R.string.tab_insights)) }, showLogo = true) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (filter.isActive) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Row(Modifier.padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.filter_active), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = vm::clearFilter) { Text(stringResource(R.string.clear_filter)) }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat(insights.entryCount.toString(), stringResource(R.string.stat_entries), Modifier.weight(1f))
                Stat(streak.toString(), stringResource(R.string.stat_streak), Modifier.weight(1f))
                Stat(longest.toString(), stringResource(R.string.stat_longest), Modifier.weight(1f))
                Stat(insights.averageMood?.let(::formatMood) ?: "–", stringResource(R.string.stat_avg), Modifier.weight(1f))
            }

            Section(stringResource(R.string.section_distribution)) {
                val max = (insights.distribution.maxOrNull() ?: 0).coerceAtLeast(1)
                Mood.values().reversed().forEach { m ->
                    val n = insights.distribution[m.value - 1]
                    BarRow(label = stringResource(m.label), fraction = n.toFloat() / max, color = m.color, value = n.toString())
                }
            }

            Section(stringResource(R.string.section_weekday)) {
                insights.weekdayAverage.forEach { (day, avg) ->
                    val mood = avg?.let { Mood.of(Math.round(it).toInt()) }
                    BarRow(
                        label = day.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        fraction = ((avg ?: 0.0) / 5.0).toFloat(),
                        color = mood?.color ?: MaterialTheme.colorScheme.outline,
                        value = avg?.let(::formatMood) ?: "–",
                    )
                }
            }

            if (insights.tagStats.isNotEmpty()) {
                Section(stringResource(R.string.section_tags)) {
                    insights.tagStats.take(15).forEach { t ->
                        val mood = t.averageMood?.let { Mood.of(Math.round(it).toInt()) }
                        BarRow(
                            label = t.tag,
                            fraction = ((t.averageMood ?: 0.0) / 5.0).toFloat(),
                            color = mood?.color ?: MaterialTheme.colorScheme.outline,
                            value = t.averageMood?.let(::formatMood) ?: "–",
                            labelWidth = 96,
                            detail = stringResource(R.string.word_in_n, t.count),
                        )
                    }
                }
            }

            Section(stringResource(R.string.section_year)) {
                YearInPixels(filtered, today)
            }

            Section(stringResource(R.string.section_last_days)) {
                MoodChart(insights.lastDays)
                Row {
                    val fmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
                    Text(insights.lastDays.first().first.format(fmt), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                    Text(insights.lastDays.last().first.format(fmt), style = MaterialTheme.typography.labelSmall)
                }
            }

            if (insights.betterDayWords.isEmpty() && insights.toughDayWords.isEmpty()) {
                Text(
                    stringResource(R.string.words_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Section(stringResource(R.string.section_better_words)) { WordList(insights.betterDayWords, onTap = { hiding = it }) }
                Section(stringResource(R.string.section_tough_words)) { WordList(insights.toughDayWords, onTap = { hiding = it }) }
            }
        }
    }

    hiding?.let { word ->
        AlertDialog(
            onDismissRequest = { hiding = null },
            title = { Text(stringResource(R.string.hide_word_title, word)) },
            text = { Text(stringResource(R.string.hide_word_text)) },
            confirmButton = {
                TextButton(onClick = { vm.hideWord(word); hiding = null }) { Text(stringResource(R.string.hide)) }
            },
            dismissButton = { TextButton(onClick = { hiding = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(10.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun BarRow(
    label: String,
    fraction: Float,
    color: Color,
    value: String,
    labelWidth: Int = 56,
    detail: String? = null,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.width(labelWidth.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Box(
            Modifier
                .weight(1f)
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (fraction > 0f) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(color),
                )
            }
        }
        Text(value, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(32.dp))
    }
}

/** Mood per day as dots joined by lines; gaps where no mood was set. */
@Composable
private fun MoodChart(days: List<Pair<LocalDate, Int>>) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val lineColor = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
        val pad = 8.dp.toPx()
        val h = size.height - pad * 2
        val stepX = if (days.size > 1) (size.width - pad * 2) / (days.size - 1) else 0f
        fun y(mood: Int) = pad + h - (mood - 1) / 4f * h

        for (m in 1..5) {
            drawLine(gridColor, Offset(0f, y(m)), Offset(size.width, y(m)), strokeWidth = 1f)
        }
        val path = Path()
        var drawing = false
        days.forEachIndexed { i, (_, mood) ->
            val x = pad + i * stepX
            if (mood in 1..5) {
                if (drawing) path.lineTo(x, y(mood)) else path.moveTo(x, y(mood))
                drawing = true
            } else {
                drawing = false
            }
        }
        drawPath(path, lineColor, style = Stroke(width = 2.dp.toPx()))
        days.forEachIndexed { i, (_, mood) ->
            val m = Mood.of(mood) ?: return@forEachIndexed
            drawCircle(m.color, radius = 5.dp.toPx(), center = Offset(pad + i * stepX, y(mood)))
        }
    }
}

/** One dot per day of the year: rows are months, coloured by mood; days without notes are thin rings. */
@Composable
private fun YearInPixels(entries: List<Entry>, today: LocalDate) {
    var year by rememberSaveable { mutableIntStateOf(today.year) }
    val moods = remember(entries, year) { InsightsCalculator.yearMoods(entries, year) }
    val ring = LocalVintage.current.line
    val noMood = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { year-- }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.previous_year))
            }
            Text(year.toString(), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            IconButton(onClick = { year++ }, enabled = year < today.year) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.next_year))
            }
        }
        for (month in 1..12) {
            val ym = YearMonth.of(year, month)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    ym.month.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.width(14.dp),
                )
                for (day in 1..31) {
                    val cell = Modifier.weight(1f).aspectRatio(1f)
                    if (day > ym.lengthOfMonth()) {
                        Box(cell)
                    } else {
                        val mood = moods[ym.atDay(day)]
                        if (mood == null) {
                            Box(cell.border(1.dp, ring, CircleShape))
                        } else {
                            val color = if (mood == 0) noMood else Mood.of(mood)?.color ?: noMood
                            Box(cell.clip(CircleShape).background(color.copy(alpha = 0.88f)))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordList(words: List<WordStat>, onTap: (String) -> Unit) {
    if (words.isEmpty()) {
        Text("–", color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    words.forEach { w ->
        val mood = Mood.of(Math.round(w.averageMood).toInt())
        Row(
            Modifier.fillMaxWidth().clickable { onTap(w.word) }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MoodDot(mood?.color ?: MaterialTheme.colorScheme.outline)
            Text(w.word, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                stringResource(R.string.word_in_n, w.count),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                (if (w.delta >= 0) "+" else "") + formatMood(w.delta),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(min = 40.dp),
            )
        }
    }
}
