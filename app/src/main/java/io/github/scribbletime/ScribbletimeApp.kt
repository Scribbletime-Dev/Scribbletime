package io.github.scribbletime

import android.app.Application
import io.github.scribbletime.data.DiaryDatabase
import io.github.scribbletime.data.DiaryRepository
import io.github.scribbletime.data.SettingsStore
import io.github.scribbletime.system.AutoBackup
import io.github.scribbletime.system.Reminders

/** Holds app-wide singletons. Small enough that no DI framework is needed. */
class ScribbletimeApp : Application() {
    val repository: DiaryRepository by lazy {
        DiaryRepository(this, DiaryDatabase.build(this).entries())
    }
    val settings: SettingsStore by lazy { SettingsStore(this) }

    override fun onCreate() {
        super.onCreate()
        Reminders.createChannel(this)
        // Re-apply schedules (e.g. after an app update cleared alarms).
        Reminders.apply(this, settings.current)
        AutoBackup.apply(this, settings.current)
    }
}
