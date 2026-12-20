package io.github.scribbletime.system

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.scribbletime.ScribbletimeApp
import io.github.scribbletime.MainActivity
import io.github.scribbletime.R
import io.github.scribbletime.data.Entry
import io.github.scribbletime.data.Settings
import io.github.scribbletime.data.toMinutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Daily "how was your day?" reminder.
 *
 * - Uses an inexact alarm (no special permission) that re-schedules itself, plus a boot receiver.
 * - Skipped when today already has a note.
 * - Expanded, it shows five mood buttons (each saves a note with that mood for right now),
 *   "Write note" (opens a new note) and "Remind me in 1 hour" (snooze).
 */
object Reminders {
    private const val CHANNEL = "daily_reminder"
    private const val NOTIFICATION_ID = 1
    private const val REQ_DAILY = 0
    private const val REQ_SNOOZE = 1
    private const val REQ_WRITE = 2
    private const val SNOOZE_MS = 60 * 60 * 1000L

    const val EXTRA_SNOOZED = "snoozed"
    const val ACTION_MOOD = "io.github.scribbletime.action.MOOD"
    const val ACTION_SNOOZE = "io.github.scribbletime.action.SNOOZE"
    const val EXTRA_MOOD = "mood"

    private val MOOD_VIEWS = intArrayOf(R.id.mood1, R.id.mood2, R.id.mood3, R.id.mood4, R.id.mood5)

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL,
                context.getString(R.string.reminder_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    /** Schedules (or cancels) the next daily reminder from the settings. */
    fun apply(context: Context, settings: Settings) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val pending = alarmIntent(context, REQ_DAILY, snoozed = false)
        alarms.cancel(pending)
        if (!settings.reminder) return
        val time = LocalTime.of(settings.reminderMinutes / 60, settings.reminderMinutes % 60)
        var next = LocalDateTime.of(LocalDate.now(), time)
        if (!next.isAfter(LocalDateTime.now())) next = next.plusDays(1)
        val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pending)
    }

    /** One extra reminder an hour from now; the daily schedule is left alone. */
    fun snooze(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        alarms.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + SNOOZE_MS,
            alarmIntent(context, REQ_SNOOZE, snoozed = true),
        )
    }

    fun cancel(context: Context) = NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)

    private fun alarmIntent(context: Context, request: Int, snoozed: Boolean): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            request,
            Intent(context, ReminderReceiver::class.java).putExtra(EXTRA_SNOOZED, snoozed),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun actionIntent(context: Context, action: String, request: Int, mood: Int = 0): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            request,
            Intent(context, NotificationActionReceiver::class.java).setAction(action).putExtra(EXTRA_MOOD, mood),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    internal fun show(context: Context) {
        if (!canNotify(context)) return
        val title = context.getString(R.string.reminder_title)

        val open = PendingIntent.getActivity(
            context,
            0,
            MainActivity.openDayIntent(context, LocalDate.now()),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val write = PendingIntent.getActivity(
            context,
            REQ_WRITE,
            MainActivity.newNoteIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        // Expanded view: the five mood buttons. Android allows only three normal action
        // buttons, so the moods live in a small custom layout instead.
        val expanded = RemoteViews(context.packageName, R.layout.notification_moods).apply {
            setTextViewText(R.id.title, title)
            setTextViewText(R.id.text, context.getString(R.string.reminder_quick_text))
            MOOD_VIEWS.forEachIndexed { i, view ->
                setOnClickPendingIntent(view, actionIntent(context, ACTION_MOOD, request = 10 + i, mood = i + 1))
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.wax))
            .setContentTitle(title)
            .setContentText(context.getString(R.string.reminder_text))
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomBigContentView(expanded)
            .setContentIntent(open)
            .addAction(0, context.getString(R.string.write_note), write)
            .addAction(0, context.getString(R.string.snooze_hour), actionIntent(context, ACTION_SNOOZE, request = 20))
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked between the check and the call.
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as ScribbletimeApp
        val snoozed = intent.getBooleanExtra(Reminders.EXTRA_SNOOZED, false)
        val done = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (app.repository.forDate(LocalDate.now()).isEmpty()) Reminders.show(context)
                // A snoozed reminder is a one-off; only the daily alarm schedules the next day.
                if (!snoozed) Reminders.apply(context, app.settings.current)
            } finally {
                done.finish()
            }
        }
    }
}

/** Handles the mood buttons and snooze in the notification, without opening the app. */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as ScribbletimeApp
        val done = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    Reminders.ACTION_MOOD -> {
                        val mood = intent.getIntExtra(Reminders.EXTRA_MOOD, 0)
                        if (mood in 1..5) {
                            val now = LocalDateTime.now()
                            app.repository.save(
                                Entry(
                                    date = now.toLocalDate().toString(),
                                    time = now.toLocalTime().toMinutes(),
                                    mood = mood,
                                    createdAt = System.currentTimeMillis(),
                                ),
                            )
                            TodayWidget.refresh(context)
                        }
                        Reminders.cancel(context)
                    }
                    Reminders.ACTION_SNOOZE -> {
                        Reminders.snooze(context)
                        Reminders.cancel(context)
                    }
                }
            } finally {
                done.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val app = context.applicationContext as ScribbletimeApp
            Reminders.apply(context, app.settings.current)
        }
    }
}
