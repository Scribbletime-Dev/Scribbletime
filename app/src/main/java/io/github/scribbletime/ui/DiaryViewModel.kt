package io.github.scribbletime.ui

import android.content.res.Resources
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.scribbletime.ScribbletimeApp
import io.github.scribbletime.data.Entry
import io.github.scribbletime.data.FontChoice
import io.github.scribbletime.data.TextSize
import io.github.scribbletime.data.MarkdownExport
import io.github.scribbletime.data.PdfExport
import io.github.scribbletime.data.Settings
import io.github.scribbletime.data.ThemeMode
import io.github.scribbletime.domain.EntryFilter
import io.github.scribbletime.domain.Period
import io.github.scribbletime.domain.StopWords
import io.github.scribbletime.domain.applyFilter
import io.github.scribbletime.system.AutoBackup
import io.github.scribbletime.system.Reminders
import io.github.scribbletime.system.StopWordAssets
import io.github.scribbletime.system.TodayWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate

class DiaryViewModel(private val app: ScribbletimeApp) : ViewModel() {
    private val repo = app.repository
    private val store = app.settings

    /** All entries, newest first. */
    val entries: StateFlow<List<Entry>> = repo.entries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<Settings> = store.state

    /** Tags from settings first (user's order), then any extra tags found in entries. */
    val allTags: StateFlow<List<String>> = combine(store.state, repo.entries) { s, list ->
        (s.tags + list.flatMap { it.tags }).distinct()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), store.current.tags)

    // ---- Word patterns (Insights) -----------------------------------------------------------

    /** Bundled stop lists for other languages (assets/stopwords), read once. */
    private val bundledStopWords = MutableStateFlow<Map<String, Set<String>>>(emptyMap())

    init {
        viewModelScope.launch(Dispatchers.IO) { bundledStopWords.value = StopWordAssets.load(app) }
    }

    /** Stop words of the bundled languages the notes are written in, plus phone and app languages. */
    private val detectedStopWords = combine(repo.entries, bundledStopWords) { list, lists ->
        if (lists.isEmpty()) return@combine emptySet()
        val always = phoneAndAppLanguages()
        StopWords.detect(list.map { it.text }, lists, always).flatMap { lists[it].orEmpty() }.toSet()
    }.flowOn(Dispatchers.Default)

    /** Everything Insights skips: curated nl + en, detected languages, and the hidden words. */
    val stopWords: StateFlow<Set<String>> = combine(
        detectedStopWords,
        store.state.map { it.hiddenWords }.distinctUntilChanged(),
    ) { extra, hidden -> StopWords.blocked(extra, hidden) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StopWords.blocked(hidden = store.current.hiddenWords))

    fun hideWord(word: String) = store.update { it.copy(hiddenWords = it.hiddenWords + word.lowercase()) }

    fun unhideWord(word: String) = store.update { it.copy(hiddenWords = it.hiddenWords - word) }

    private fun phoneAndAppLanguages(): Set<String> {
        val phone = Resources.getSystem().configuration.locales
        val codes = (0 until phone.size()).map { phone[it].language } + listOfNotNull(Languages.current())
        // Old Java codes and Norwegian variants, as stopwords-iso names them.
        return codes.map {
            when (it) { "iw" -> "he"; "in" -> "id"; "nb", "nn" -> "no"; else -> it }
        }.toSet()
    }

    private val _filter = MutableStateFlow(EntryFilter())
    val filter: StateFlow<EntryFilter> = _filter.asStateFlow()

    /** Entries matching the current filter, newest first. Shared by the Entries and Insights tabs. */
    val filtered: StateFlow<List<Entry>> = combine(repo.entries, _filter) { list, f -> list.applyFilter(f) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ---- Filter -------------------------------------------------------------------------

    fun setQuery(query: String) = _filter.update { it.copy(query = query) }

    fun toggleMood(mood: Int) = _filter.update {
        it.copy(moods = if (mood in it.moods) it.moods - mood else it.moods + mood)
    }

    fun toggleTag(tag: String) = _filter.update {
        it.copy(tags = if (tag in it.tags) it.tags - tag else it.tags + tag)
    }

    fun setPeriod(period: Period) = _filter.update { it.copy(period = period) }

    fun toggleStarredOnly() = _filter.update { it.copy(starredOnly = !it.starredOnly) }

    /** Clears period, mood, tag and star filters but keeps the search text. */
    fun clearFilters() = _filter.update {
        it.copy(moods = emptySet(), tags = emptySet(), period = Period.ALL, starredOnly = false)
    }

    fun clearFilter() {
        _filter.value = EntryFilter()
    }

    // ---- Entries ------------------------------------------------------------------------

    suspend fun note(id: Long): Entry? = repo.get(id)

    /**
     * Saves a note in viewModelScope, so the save still finishes when the editor closes.
     * [onSaved] gets the note's id (0 if the note was empty and therefore removed).
     */
    fun save(note: Entry, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repo.save(note)
            onSaved(id)
            if (note.date == LocalDate.now().toString()) TodayWidget.refresh(app)
        }
    }

    fun deleteNote(note: Entry) {
        viewModelScope.launch {
            repo.delete(note)
            if (note.date == LocalDate.now().toString()) TodayWidget.refresh(app)
        }
    }

    suspend fun importPhoto(uri: Uri): String = repo.importPhoto(uri)

    fun deletePhoto(name: String) {
        viewModelScope.launch { repo.deletePhoto(name) }
    }

    fun photoFile(name: String): File = repo.photoFile(name)

    // ---- Tags ---------------------------------------------------------------------------

    fun addTag(name: String) {
        val tag = name.trim()
        if (tag.isNotEmpty()) store.update { s -> if (tag in s.tags) s else s.copy(tags = s.tags + tag) }
    }

    fun renameTag(from: String, to: String) {
        val target = to.trim()
        if (target.isEmpty() || target == from) return
        store.update { s ->
            val renamed = if (from in s.tags) s.tags.map { if (it == from) target else it } else s.tags + target
            s.copy(tags = renamed.distinct())
        }
        _filter.update { f -> if (from in f.tags) f.copy(tags = f.tags - from + target) else f }
        viewModelScope.launch { repo.renameTag(from, target) }
    }

    /** Removes the tag from the tag list and from every entry. */
    fun deleteTag(tag: String) {
        store.update { s -> s.copy(tags = s.tags - tag) }
        _filter.update { f -> f.copy(tags = f.tags - tag) }
        viewModelScope.launch { repo.removeTag(tag) }
    }

    fun moveTag(tag: String, by: Int) = store.update { s ->
        val list = s.tags.toMutableList()
        val i = list.indexOf(tag)
        val j = (i + by).coerceIn(0, list.lastIndex)
        if (i < 0 || i == j) return@update s
        list.removeAt(i)
        list.add(j, tag)
        s.copy(tags = list)
    }

    // ---- Settings -----------------------------------------------------------------------

    fun setTheme(mode: ThemeMode) = store.update { it.copy(theme = mode) }

    fun setDynamicColor(on: Boolean) = store.update { it.copy(dynamicColor = on) }

    fun setFont(font: FontChoice) = store.update { it.copy(font = font) }

    fun setTextSize(size: TextSize) = store.update { it.copy(textSize = size) }

    fun setLock(on: Boolean) = store.update { it.copy(lock = on) }

    fun setReminder(on: Boolean, minutes: Int = store.current.reminderMinutes) {
        store.update { it.copy(reminder = on, reminderMinutes = minutes) }
        Reminders.apply(app, store.current)
    }

    fun setBackupFolder(uri: String?) {
        store.update { it.copy(backupFolder = uri, autoBackup = uri != null) }
        AutoBackup.apply(app, store.current)
    }

    fun setAutoBackup(on: Boolean) {
        store.update { it.copy(autoBackup = on && it.backupFolder != null) }
        AutoBackup.apply(app, store.current)
    }

    suspend fun backupNow(): String = withContext(Dispatchers.IO) { AutoBackup.runNow(app) }

    // ---- Import / export ----------------------------------------------------------------

    suspend fun exportZip(out: OutputStream) = repo.exportZip(out)

    /** Exports the entries in the current filter (all entries when no filter is active). */
    suspend fun exportPdf(out: OutputStream) = withContext(Dispatchers.IO) { PdfExport.write(repo.all().applyFilter(_filter.value), out) }

    suspend fun exportMarkdown(out: OutputStream) = withContext(Dispatchers.IO) { MarkdownExport.write(repo.all().applyFilter(_filter.value), out) }

    suspend fun importBackup(input: InputStream): Int = repo.importBackup(input)

    /** Returns (imported, skipped). New Daylio activities are added to the tag list. */
    suspend fun importDaylio(input: InputStream): Pair<Int, Int> {
        val result = repo.importDaylio(input)
        val tags = repo.all().flatMap { it.tags }.distinct()
        store.update { s -> s.copy(tags = (s.tags + tags).distinct()) }
        return result
    }

    suspend fun deleteAll() {
        repo.deleteAll()
        TodayWidget.refresh(app)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { DiaryViewModel(this[APPLICATION_KEY] as ScribbletimeApp) }
        }
    }
}
