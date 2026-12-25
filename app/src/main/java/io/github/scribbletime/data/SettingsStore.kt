package io.github.scribbletime.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Reading font for the whole app. */
enum class FontChoice { CLEAR, CLASSIC, HANDWRITING, TYPEWRITER, MODERN }

/** Overall text size. */
enum class TextSize(val scale: Float) { SMALL(0.92f), MEDIUM(1f), LARGE(1.14f) }

data class Settings(
    val theme: ThemeMode = ThemeMode.LIGHT,
    /** Material You wallpaper colours. Off by default: they would replace the paper look. */
    val dynamicColor: Boolean = false,
    val font: FontChoice = FontChoice.CLEAR,
    val textSize: TextSize = TextSize.MEDIUM,
    val lock: Boolean = false,
    val reminder: Boolean = false,
    /** Minutes after midnight. */
    val reminderMinutes: Int = 21 * 60,
    val autoBackup: Boolean = false,
    /** Persisted SAF tree URI of the auto-backup folder. */
    val backupFolder: String? = null,
    /** False until the person has picked a language on first launch. */
    val languageChosen: Boolean = false,
    /** Tags offered in the editor, in display order. */
    val tags: List<String> = DEFAULT_TAGS,
    /** Words the person hid from Insights → word patterns (lower case). */
    val hiddenWords: Set<String> = emptySet(),
) {
    companion object {
        val DEFAULT_TAGS = listOf(
            "Work", "Sport", "Friends", "Family", "Partner", "Music", "Outdoors",
            "Relaxed", "Good sleep", "Bad sleep", "Productive",
        )
    }
}

/** Small preference store; no DataStore dependency needed for a handful of values. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<Settings> = _state.asStateFlow()
    val current: Settings get() = _state.value

    @Synchronized
    fun update(transform: (Settings) -> Settings) {
        val next = transform(_state.value)
        write(next)
        _state.value = next
    }

    private fun read(): Settings {
        val d = Settings()
        val tagsJson = prefs.getString("tags", null)
        return Settings(
            theme = runCatching { ThemeMode.valueOf(prefs.getString("theme", d.theme.name)!!) }.getOrDefault(d.theme),
            dynamicColor = prefs.getBoolean("dynamicColor", d.dynamicColor),
            font = runCatching { FontChoice.valueOf(prefs.getString("font", d.font.name)!!) }.getOrDefault(d.font),
            textSize = runCatching { TextSize.valueOf(prefs.getString("textSize", d.textSize.name)!!) }.getOrDefault(d.textSize),
            lock = prefs.getBoolean("lock", d.lock),
            reminder = prefs.getBoolean("reminder", d.reminder),
            reminderMinutes = prefs.getInt("reminderMinutes", d.reminderMinutes),
            autoBackup = prefs.getBoolean("autoBackup", d.autoBackup),
            backupFolder = prefs.getString("backupFolder", null),
            languageChosen = prefs.getBoolean("languageChosen", d.languageChosen),
            tags = tagsJson?.let { runCatching { Converters().toList(it) }.getOrNull() } ?: d.tags,
            hiddenWords = prefs.getString("hiddenWords", null)
                ?.let { runCatching { Converters().toList(it).toSet() }.getOrNull() } ?: d.hiddenWords,
        )
    }

    private fun write(s: Settings) {
        prefs.edit()
            .putString("theme", s.theme.name)
            .putBoolean("dynamicColor", s.dynamicColor)
            .putString("font", s.font.name)
            .putString("textSize", s.textSize.name)
            .putBoolean("lock", s.lock)
            .putBoolean("reminder", s.reminder)
            .putInt("reminderMinutes", s.reminderMinutes)
            .putBoolean("autoBackup", s.autoBackup)
            .putString("backupFolder", s.backupFolder)
            .putBoolean("languageChosen", s.languageChosen)
            .putString("tags", JSONArray(s.tags).toString())
            .putString("hiddenWords", JSONArray(s.hiddenWords.sorted()).toString())
            .apply()
    }
}
