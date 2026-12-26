package io.github.scribbletime.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.scribbletime.R
import io.github.scribbletime.domain.dayMoods
import io.github.scribbletime.ui.DiaryViewModel
import io.github.scribbletime.ui.Mood
import io.github.scribbletime.ui.OnMood
import io.github.scribbletime.ui.theme.BrandFont
import io.github.scribbletime.ui.theme.LocalVintage
import io.github.scribbletime.ui.theme.VintageTopBar
import io.github.scribbletime.ui.theme.dashedBottom
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

/**
 * Calendar page: the month grid first (days filled with their average mood, today ringed
 * in wax red), then one "Today" line and a full-width "+ Note" button.
 */
@Composable
fun CalendarScreen(vm: DiaryViewModel, onOpenDay: (LocalDate) -> Unit, onNewNote: () -> Unit) {
    val entries by vm.entries.collectAsStateWithLifecycle()
    val dayMoods = remember(entries) { entries.dayMoods() }
    val today = LocalDate.now()
    var month by rememberSaveable { mutableStateOf(YearMonth.from(today)) }
    val v = LocalVintage.current

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            VintageTopBar(
                title = {
                    Text(
                        stringResource(R.string.app_name),
                        fontFamily = BrandFont,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                },
                showLogo = true,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            // Month header
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { month = month.minusMonths(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.previous_month), tint = v.sepia)
                }
                Text(
                    month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault()))
                        .replaceFirstChar { it.titlecase(Locale.getDefault()) },
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { month = month.plusMonths(1) }, enabled = month < YearMonth.from(today)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.next_month), tint = v.sepia)
                }
            }

            MonthGrid(month, today, dayMoods, onOpenDay)

            // Today line + new note
            val todayNotes = entries.count { it.date == today.toString() }
            val todayMood = Mood.of(dayMoods[today.toString()] ?: 0)
            Row(
                Modifier
                    .padding(top = 18.dp)
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .dashedBottom()
                    .clickable { onOpenDay(today) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(todayMood?.color ?: Color.Transparent),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.today) + ", " +
                            today.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (todayNotes > 0) stringResource(R.string.notes_count, todayNotes)
                        else stringResource(R.string.today_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = v.muted,
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = v.muted)
            }
            Button(
                onClick = onNewNote,
                colors = ButtonDefaults.buttonColors(containerColor = v.wax, contentColor = v.onWax),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(" " + stringResource(R.string.add_note), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    today: LocalDate,
    dayMoods: Map<String, Int>,
    onOpenDay: (LocalDate) -> Unit,
) {
    val v = LocalVintage.current
    val lead = month.atDay(1).dayOfWeek.value - 1 // Monday-first week
    val length = month.lengthOfMonth()
    val rows = (lead + length + 6) / 7

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.dashedBottom().padding(bottom = 4.dp)) {
            DayOfWeek.values().forEach { d ->
                Text(
                    d.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge,
                    color = v.muted,
                )
            }
        }
        for (r in 0 until rows) {
            Row {
                for (c in 0 until 7) {
                    val day = r * 7 + c - lead + 1
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (day in 1..length) {
                            val date = month.atDay(day)
                            DayCell(date, today, dayMoods[date.toString()], onOpenDay)
                        }
                    }
                }
            }
        }
    }
}

/** [dayMood]: null = no notes, 0 = notes without mood, 1..5 = average mood. */
@Composable
private fun DayCell(date: LocalDate, today: LocalDate, dayMood: Int?, onOpenDay: (LocalDate) -> Unit) {
    val v = LocalVintage.current
    val mood = Mood.of(dayMood ?: 0)
    val isToday = date == today
    val future = date.isAfter(today)
    val label = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))

    // Circles are ~76 % of the cell so neighbours (and today's ring) never touch.
    Box(
        Modifier
            .fillMaxSize(0.76f)
            .clip(CircleShape)
            .background(mood?.color ?: Color.Transparent)
            .clickable(enabled = !future) { onOpenDay(date) }
            .alpha(if (future) 0.35f else 1f)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            date.dayOfMonth.toString(),
            color = when {
                mood != null -> OnMood
                isToday -> v.wax
                else -> v.ink
            },
            fontWeight = if (isToday || dayMood != null) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    if (isToday) {
        // Thick, slightly tilted oval: like a date circled with a pen.
        Canvas(Modifier.fillMaxSize(0.92f).rotate(-8f)) {
            val w = 5.dp.toPx()
            drawOval(
                color = v.wax,
                topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2 + size.height * 0.02f),
                size = androidx.compose.ui.geometry.Size(size.width - w, size.height * 0.96f - w),
                style = Stroke(width = w),
            )
        }
    }
    // Days with notes but no mood get a light underline dot.
    if (dayMood == 0) {
        Box(
            Modifier
                .padding(top = 30.dp)
                .size(4.dp)
                .clip(CircleShape)
                .background(v.sepia),
        )
    }
}
