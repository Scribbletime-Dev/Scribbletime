package io.github.scribbletime.domain

import io.github.scribbletime.data.Entry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class InsightsCalculatorTest {

    private val today = LocalDate.of(2026, 12, 19)
    private fun entry(daysAgo: Long, text: String = "note", mood: Int = 0, tags: List<String> = emptyList()) =
        Entry(date = today.minusDays(daysAgo).toString(), text = text, mood = mood, tags = tags)

    @Test
    fun currentStreak_countsBackFromToday() {
        val dates = listOf(0L, 1, 2, 4).map { today.minusDays(it) }.toSet()
        assertEquals(3, InsightsCalculator.currentStreak(dates, today))
    }

    @Test
    fun currentStreak_allowsEmptyToday() {
        val dates = listOf(1L, 2).map { today.minusDays(it) }.toSet()
        assertEquals(2, InsightsCalculator.currentStreak(dates, today))
    }

    @Test
    fun longestStreak_findsLongestRun() {
        val dates = listOf(0L, 1, 5, 6, 7, 8, 20).map { today.minusDays(it) }.toSet()
        assertEquals(4, InsightsCalculator.longestStreak(dates))
    }

    @Test
    fun filter_matchesTextCaseInsensitiveAndMood() {
        val list = listOf(
            entry(0, "Went to the Gym", 4),
            entry(1, "gym again", 2),
            entry(2, "lazy day", 4),
        )
        assertEquals(2, list.applyFilter(EntryFilter(query = "GYM"), today).size)
        assertEquals(1, list.applyFilter(EntryFilter(query = "gym", moods = setOf(4)), today).size)
        assertEquals(2, list.applyFilter(EntryFilter(moods = setOf(4)), today).size)
    }

    @Test
    fun filter_starredOnly() {
        val list = listOf(entry(0).copy(starred = true), entry(1), entry(2).copy(starred = true, mood = 4))
        assertEquals(3, list.applyFilter(EntryFilter(), today).size)
        assertEquals(2, list.applyFilter(EntryFilter(starredOnly = true), today).size)
        assertEquals(1, list.applyFilter(EntryFilter(starredOnly = true, moods = setOf(4)), today).size)
        assertTrue(EntryFilter(starredOnly = true).isActive)
    }

    @Test
    fun filter_periodAndTags() {
        val list = listOf(
            entry(0, tags = listOf("Sport", "Work")),
            entry(6, tags = listOf("Sport")),
            entry(7, tags = listOf("Work")),
            entry(40),
        )
        assertEquals(2, list.applyFilter(EntryFilter(period = Period.WEEK), today).size)
        assertEquals(3, list.applyFilter(EntryFilter(period = Period.MONTH), today).size)
        assertEquals(2, list.applyFilter(EntryFilter(tags = setOf("Sport")), today).size)
        assertEquals(1, list.applyFilter(EntryFilter(tags = setOf("Sport", "Work")), today).size)
    }

    @Test
    fun tagStats_averageMoodPerTag() {
        val list = listOf(
            entry(0, mood = 5, tags = listOf("Sport")),
            entry(1, mood = 4, tags = listOf("Sport", "Work")),
            entry(2, mood = 1, tags = listOf("Work")),
            entry(3, tags = listOf("Work")),
        )
        val stats = InsightsCalculator.tagStats(list, overall = 10.0 / 3)
        val work = stats.first { it.tag == "Work" }
        val sport = stats.first { it.tag == "Sport" }
        assertEquals("Work", stats.first().tag) // most used first
        assertEquals(3, work.count)
        assertEquals(2.5, work.averageMood!!, 0.001)
        assertEquals(4.5, sport.averageMood!!, 0.001)
        assertTrue(sport.delta!! > 0)
    }

    @Test
    fun onThisDay_returnsEarlierYearsOnly() {
        val list = listOf(
            Entry(date = "2025-12-19", time = 20 * 60, text = "last year, evening"),
            Entry(date = "2025-12-19", time = 8 * 60, text = "last year, morning"),
            Entry(date = "2023-12-19", text = "older"),
            Entry(date = "2026-12-19", text = "today"),
            Entry(date = "2025-12-18", text = "other day"),
        )
        val past = list.onThisDay(today)
        assertEquals(listOf("last year, morning", "last year, evening", "older"), past.map { it.text })
    }

    @Test
    fun dayMoods_averagesNotesPerDay() {
        val list = listOf(
            entry(0, mood = 5),
            entry(0, mood = 2), // same day: (5 + 2) / 2 = 3.5 -> 4
            entry(0), // no mood: ignored in the average
            entry(1), // only notes without mood -> 0
            entry(2, mood = 1),
        )
        val moods = list.dayMoods()
        assertEquals(4, moods[today.toString()])
        assertEquals(0, moods[today.minusDays(1).toString()])
        assertEquals(1, moods[today.minusDays(2).toString()])
        assertEquals(3, moods.size)
    }

    @Test
    fun lastDays_useDailyAverage() {
        val list = listOf(entry(0, mood = 5), entry(0, mood = 3))
        val insights = InsightsCalculator.compute(list, today, days = 3)
        assertEquals(4, insights.lastDays.last().second)
        assertEquals(2, insights.distribution.sum()) // distribution still counts notes
    }

    @Test
    fun streak_countsDaysNotNotes() {
        val dates = listOf(entry(0), entry(0), entry(1)).map { LocalDate.parse(it.date) }.toSet()
        assertEquals(2, InsightsCalculator.currentStreak(dates, today))
    }

    /** 4 studio notes (mood 5), 4 office notes (mood 1–2), 4 neutral notes (mood 3). */
    private fun studioOffice(): List<Entry> = listOf(
        entry(0, "studio session", 5),
        entry(1, "studio mixing", 5),
        entry(2, "studio guitar", 5),
        entry(3, "studio vocals", 5),
        entry(4, "office deadline", 1),
        entry(5, "office meetings", 2),
        entry(6, "office printer", 2),
        entry(7, "office email", 1),
        entry(8, "quiet walk", 3),
        entry(9, "park bench", 3),
        entry(10, "cooking pasta", 3),
        entry(11, "reading novel", 3),
    )

    @Test
    fun wordStats_findsWordsOnBetterAndTougherDays() {
        val insights = InsightsCalculator.compute(studioOffice(), today)
        assertEquals("studio", insights.betterDayWords.first().word)
        assertEquals("office", insights.toughDayWords.first().word)
        assertTrue(insights.betterDayWords.first().delta > 0)
    }

    @Test
    fun wordStats_skipsWordsInMostNotes() {
        // "koffie" is in 5 of 12 notes (≥ 40 %), mostly better ones.
        val list = studioOffice().mapIndexed { i, e -> if (i < 4 || i == 8) e.copy(text = e.text + " koffie") else e }
        val insights = InsightsCalculator.compute(list, today)
        assertFalse(insights.betterDayWords.any { it.word == "koffie" })
        assertFalse(insights.toughDayWords.any { it.word == "koffie" })
    }

    @Test
    fun wordStats_needsTenMoodNotes() {
        val list = studioOffice().filterIndexed { i, _ -> i != 3 && i != 7 && i != 11 } // 9 mood notes
        val insights = InsightsCalculator.compute(list, today)
        assertTrue(insights.betterDayWords.isEmpty())
        assertTrue(insights.toughDayWords.isEmpty())
    }

    @Test
    fun wordStats_ignoresSmallDifferences() {
        // Overall average 3.0; "wandeling" averages 3.2 (delta 0.2 < 0.3).
        val moods = listOf(4, 4, 4, 2, 2, 4, 4, 4, 2, 2, 2, 2)
        val list = moods.mapIndexed { i, m -> entry(i.toLong(), if (i < 5) "wandeling" else "note$i", m) }
        val insights = InsightsCalculator.compute(list, today)
        assertFalse(insights.betterDayWords.any { it.word == "wandeling" })
    }

    @Test
    fun wordStats_blocksDutchCommonWords() {
        val list = (0..3).map { entry(it.toLong(), "lekker van haar hebben", 5) } +
            (4..7).map { entry(it.toLong(), "ruzie gehad", 1) } +
            listOf("regen", "trein", "boek", "fiets").mapIndexed { i, w -> entry(8L + i, w, 3) }
        val insights = InsightsCalculator.compute(list, today)
        val better = insights.betterDayWords.map { it.word }
        assertTrue("lekker" in better)
        assertFalse("van" in better || "haar" in better || "hebben" in better)
        assertEquals("ruzie", insights.toughDayWords.first().word)
    }

    @Test
    fun wordStats_hiddenWordNotListed() {
        val insights = InsightsCalculator.compute(studioOffice(), today, stopWords = StopWords.blocked(hidden = setOf("studio")))
        assertFalse(insights.betterDayWords.any { it.word == "studio" })
    }

    @Test
    fun words_curlyApostropheKeepsWordWhole() {
        assertEquals(emptySet<String>(), InsightsCalculator.words("don\u2019t couldn\u2019t", StopWords.blocked()))
    }

    @Test
    fun words_normalisesCaseAndPunctuation() {
        assertEquals(setOf("goed"), InsightsCalculator.words("Goed! m'n don't", StopWords.blocked()))
    }

    @Test
    fun compute_distributionAndLastDays() {
        val list = listOf(entry(0, mood = 5), entry(1, mood = 5), entry(3, mood = 1), entry(4))
        val insights = InsightsCalculator.compute(list, today, days = 7)
        assertEquals(listOf(1, 0, 0, 0, 2), insights.distribution)
        assertEquals(7, insights.lastDays.size)
        assertEquals(today, insights.lastDays.last().first)
        assertEquals(5, insights.lastDays.last().second)
    }
}
