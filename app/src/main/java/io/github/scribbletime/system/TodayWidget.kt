package io.github.scribbletime.system

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.github.scribbletime.ScribbletimeApp
import io.github.scribbletime.MainActivity
import io.github.scribbletime.R
import io.github.scribbletime.domain.dayMoods
import io.github.scribbletime.ui.Markdown
import java.time.LocalDate

private val MOOD_COLORS = mapOf(
    1 to Color(0xFFA8322F), 2 to Color(0xFFC46A32), 3 to Color(0xFFC39A2E),
    4 to Color(0xFF748F45), 5 to Color(0xFF2F6E45),
)

/** Home-screen widget: today's mood and the start of today's entry. Tap to write. */
class TodayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.now()
        val notes = (context.applicationContext as ScribbletimeApp).repository.forDate(today)
        val title = if (notes.isEmpty()) context.getString(R.string.today)
        else context.getString(R.string.today) + " · " + context.getString(R.string.notes_count, notes.size)
        val latest = notes.lastOrNull { it.text.isNotBlank() }
        val body = latest?.let { Markdown.plain(it.text) } ?: context.getString(R.string.widget_empty)
        val mood = MOOD_COLORS[notes.dayMoods()[today.toString()] ?: 0]
        val open = MainActivity.openDayIntent(context, today)

        provideContent {
            GlanceTheme {
                Column(
                    GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.widgetBackground)
                        .cornerRadius(20.dp)
                        .padding(14.dp)
                        .clickable(actionStartActivity(open)),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (mood != null) {
                            Box(GlanceModifier.size(10.dp).cornerRadius(5.dp).background(ColorProvider(mood))) {}
                            Spacer(GlanceModifier.width(6.dp))
                        }
                        Text(
                            title,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                            ),
                        )
                    }
                    Spacer(GlanceModifier.height(6.dp))
                    Text(
                        body,
                        maxLines = 5,
                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp),
                    )
                }
            }
        }
    }

    companion object {
        suspend fun refresh(context: Context) {
            runCatching { TodayWidget().updateAll(context) }
        }
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}
