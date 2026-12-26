package io.github.scribbletime.domain

import io.github.scribbletime.data.Entry
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.ceil

enum class Period(val days: Long?) { ALL(null), WEEK(7), MONTH(30), QUARTER(91), YEAR(365) }

/** What the user is filtering on in the Entries tab. Insights use the same filter. */
data class EntryFilter(
    val query: String = "",
    val moods: Set<Int> = emptySet(),
    /** An entry must have every selected tag. */
    val tags: Set<String> = emptySet(),
    val period: Period = Period.ALL,
    /** Only notes marked with a star. */
    val starredOnly: Boolean = false,
) {
    val isActive: Boolean
        get() = query.isNotBlank() || moods.isNotEmpty() || tags.isNotEmpty() || period != Period.ALL || starredOnly
}

fun List<Entry>.applyFilter(f: EntryFilter, today: LocalDate = LocalDate.now()): List<Entry> {
    val q = f.query.trim()
    val from = f.period.days?.let { today.minusDays(it - 1).toString() }
    return filter { e ->
        (!f.starredOnly || e.starred) &&
            (f.moods.isEmpty() || e.mood in f.moods) &&
            (q.isEmpty() || e.text.contains(q, ignoreCase = true)) &&
            (from == null || e.date >= from) &&
            e.tags.containsAll(f.tags)
    }
}

/** Notes written on the same day and month in earlier years, newest year first, in time order. */
fun List<Entry>.onThisDay(date: LocalDate): List<Entry> = filter { e ->
    val d = LocalDate.parse(e.date)
    d.monthValue == date.monthValue && d.dayOfMonth == date.dayOfMonth && d.year < date.year
}.sortedWith(compareByDescending<Entry> { it.date }.thenBy { it.time })

/**
 * Mood per day: the rounded average of that day's notes that have a mood (1..5),
 * or 0 when the day has notes but none with a mood. Days without notes are absent.
 */
fun List<Entry>.dayMoods(): Map<String, Int> =
    groupBy { it.date }.mapValues { (_, notes) ->
        val moods = notes.map { it.mood }.filter { it in 1..5 }
        if (moods.isEmpty()) 0 else Math.round(moods.average()).toInt()
    }

data class TagStat(
    val tag: String,
    val count: Int,
    /** Average mood of the tagged entries that have a mood; null if none do. */
    val averageMood: Double?,
    /** Difference from the overall average mood; null if not computable. */
    val delta: Double?,
)

data class WordStat(
    val word: String,
    val count: Int,
    val averageMood: Double,
    /** Difference from the overall average mood of the analysed entries. */
    val delta: Double,
)

data class Insights(
    val entryCount: Int,
    val moodCount: Int,
    val averageMood: Double?,
    /** Counts for mood 1..5 (index 0 = mood 1). */
    val distribution: List<Int>,
    val weekdayAverage: List<Pair<DayOfWeek, Double?>>,
    /** Average mood per day for the last N days, oldest first; 0 = no mood that day. */
    val lastDays: List<Pair<LocalDate, Int>>,
    val betterDayWords: List<WordStat>,
    val toughDayWords: List<WordStat>,
    val tagStats: List<TagStat>,
)

object InsightsCalculator {

    private val splitter = Regex("[^\\p{L}\\p{N}']+")

    // Word patterns: see docs/superpowers/specs/2026-12-25-insight-words-design.md.
    /** Fewer notes with a mood than this: no word patterns (they would be chance). */
    const val MIN_MOOD_NOTES = 10
    /** A word needs at least this many notes, and at least [MIN_WORD_SHARE] of the mood notes. */
    const val MIN_WORD_NOTES = 3
    const val MIN_WORD_SHARE = 0.05
    /** A word in this share of the mood notes or more cannot tell days apart. */
    const val MAX_WORD_SHARE = 0.40
    /** Smallest mood difference (in mood points) that counts as a pattern. */
    const val MIN_DELTA = 0.3

    fun compute(
        entries: List<Entry>,
        today: LocalDate,
        days: Int = 30,
        stopWords: Set<String> = StopWords.blocked(),
    ): Insights {
        val withMood = entries.filter { it.mood in 1..5 }
        val average = if (withMood.isEmpty()) null else withMood.map { it.mood }.average()
        val distribution = (1..5).map { m -> withMood.count { it.mood == m } }

        val byWeekday = withMood.groupBy { LocalDate.parse(it.date).dayOfWeek }
        val weekday = DayOfWeek.values().map { d -> d to byWeekday[d]?.map { it.mood }?.average() }

        val moodByDate = entries.dayMoods()
        val lastDays = (days - 1 downTo 0).map { i ->
            val d = today.minusDays(i.toLong())
            d to (moodByDate[d.toString()] ?: 0)
        }

        val (better, tough) = wordStats(withMood, average, stopWords)
        return Insights(
            entryCount = entries.size,
            moodCount = withMood.size,
            averageMood = average,
            distribution = distribution,
            weekdayAverage = weekday,
            lastDays = lastDays,
            betterDayWords = better,
            toughDayWords = tough,
            tagStats = tagStats(entries, average),
        )
    }

    /** Per tag: how often it was used and the average mood on those days. Most used first. */
    fun tagStats(entries: List<Entry>, overall: Double?): List<TagStat> {
        val byTag = HashMap<String, MutableList<Entry>>()
        entries.forEach { e -> e.tags.forEach { t -> byTag.getOrPut(t) { mutableListOf() }.add(e) } }
        return byTag.map { (tag, list) ->
            val moods = list.map { it.mood }.filter { it in 1..5 }
            val avg = if (moods.isEmpty()) null else moods.average()
            TagStat(tag, list.size, avg, if (avg != null && overall != null) avg - overall else null)
        }.sortedWith(compareByDescending<TagStat> { it.count }.thenBy { it.tag.lowercase() })
    }

    /** Mood per day for a whole year (see [dayMoods]), keyed by date. */
    fun yearMoods(entries: List<Entry>, year: Int): Map<LocalDate, Int> =
        entries.filter { it.date.startsWith("$year-") }.dayMoods().mapKeys { LocalDate.parse(it.key) }

    /** Consecutive days with an entry, ending today (or yesterday if today is still empty). */
    fun currentStreak(dates: Set<LocalDate>, today: LocalDate): Int {
        var d = if (today in dates) today else today.minusDays(1)
        var n = 0
        while (d in dates) {
            n++
            d = d.minusDays(1)
        }
        return n
    }

    fun longestStreak(dates: Set<LocalDate>): Int {
        var best = 0
        for (start in dates) {
            if (start.minusDays(1) in dates) continue
            var n = 0
            var d = start
            while (d in dates) {
                n++
                d = d.plusDays(1)
            }
            best = maxOf(best, n)
        }
        return best
    }

    /** Lower-case word tokens of [text], without numbers; used for word patterns and language detection. */
    fun tokens(text: String): List<String> =
        // Phone keyboards often type curly apostrophes (don’t); treat them like '.
        text.replace('\u2019', '\'').replace('\u2018', '\'').lowercase()
            .split(splitter)
            .map { it.trim('\'') }
            .filter { it.isNotEmpty() && !it.all(Char::isDigit) }

    fun words(text: String, stopWords: Set<String>): Set<String> =
        tokens(text).filter { it.length >= 3 && it !in stopWords }.toSet()

    /**
     * Finds words whose entries have a clearly higher or lower average mood than usual.
     * A word counts once per entry. Too few mood notes, too rare or too common words and small
     * differences are left out (see the constants above).
     */
    fun wordStats(
        withMood: List<Entry>,
        overall: Double?,
        stopWords: Set<String>,
        limit: Int = 8,
    ): Pair<List<WordStat>, List<WordStat>> {
        val total = withMood.size
        if (overall == null || total < MIN_MOOD_NOTES) return emptyList<WordStat>() to emptyList()
        val minCount = maxOf(MIN_WORD_NOTES, ceil(MIN_WORD_SHARE * total).toInt())

        val moodsByWord = HashMap<String, MutableList<Int>>()
        withMood.forEach { e ->
            words(e.text, stopWords).forEach { w -> moodsByWord.getOrPut(w) { mutableListOf() }.add(e.mood) }
        }
        val stats = moodsByWord
            .filter { (_, moods) -> moods.size >= minCount && moods.size.toDouble() / total < MAX_WORD_SHARE }
            .map { (word, moods) ->
                val avg = moods.average()
                WordStat(word, moods.size, avg, avg - overall)
            }

        val better = stats.filter { it.delta >= MIN_DELTA }
            .sortedWith(compareByDescending<WordStat> { it.delta }.thenByDescending { it.count })
            .take(limit)
        val tough = stats.filter { it.delta <= -MIN_DELTA }
            .sortedWith(compareBy<WordStat> { it.delta }.thenByDescending { it.count })
            .take(limit)
        return better to tough
    }
}
