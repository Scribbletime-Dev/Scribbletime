package io.github.scribbletime.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.scribbletime.R

/**
 * The five moods, coloured on a red → green scale. [value] is what gets stored in the
 * database, so never renumber these.
 */
enum class Mood(val value: Int, @StringRes val label: Int, val color: Color) {
    AWFUL(1, R.string.mood_awful, Color(0xFFA8322F)),
    BAD(2, R.string.mood_bad, Color(0xFFC46A32)),
    OKAY(3, R.string.mood_okay, Color(0xFFC39A2E)),
    GOOD(4, R.string.mood_good, Color(0xFF748F45)),
    GREAT(5, R.string.mood_great, Color(0xFF2F6E45));

    companion object {
        fun of(value: Int): Mood? = values().firstOrNull { it.value == value }
    }
}

/** Text colour on top of a mood colour (all five are mid-dark ink tones). */
val OnMood = Color(0xFFFBF3DE)

@Composable
fun MoodDot(color: Color, modifier: Modifier = Modifier, size: Dp = 10.dp) {
    Box(
        modifier.size(size).clip(CircleShape).background(color),
    )
}
