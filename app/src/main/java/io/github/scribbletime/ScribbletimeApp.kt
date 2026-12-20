package io.github.scribbletime

import android.app.Application
import android.content.res.Configuration
import android.content.res.Resources
import io.github.scribbletime.ui.Languages
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale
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

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** The default tags in [language] (null = phone language), from res/values-xx/arrays.xml. */
    private fun defaultTags(language: String?): List<String> {
        val locale = language?.let(Locale::forLanguageTag) ?: Resources.getSystem().configuration.locales[0]
        val config = Configuration(resources.configuration).apply { setLocale(locale) }
        return createConfigurationContext(config).resources.getStringArray(R.array.default_tags).toList()
    }

    /**
     * Translates default tags that are still unchanged into [language] (null = phone language),
     * in the tag list and in every note. Tags the person made or renamed are left alone.
     */
    fun translateDefaultTags(language: String?) {
        val target = defaultTags(language)
        val known = Languages.all.map { defaultTags(it.tag) }
        val renames = settings.current.tags.mapNotNull { tag ->
            val i = known.map { it.indexOf(tag) }.firstOrNull { it >= 0 } ?: return@mapNotNull null
            val to = target.getOrNull(i) ?: return@mapNotNull null
            if (to == tag) null else tag to to
        }.toMap()
        if (renames.isEmpty()) return
        settings.update { s -> s.copy(tags = s.tags.map { renames[it] ?: it }.distinct()) }
        appScope.launch { renames.forEach { (from, to) -> repository.renameTag(from, to) } }
    }
}
