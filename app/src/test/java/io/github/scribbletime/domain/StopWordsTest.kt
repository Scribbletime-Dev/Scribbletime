package io.github.scribbletime.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StopWordsTest {

    @Test
    fun dutchCommonWordsBlocked() {
        val blocked = StopWords.blocked()
        listOf("van", "naar", "haar", "hebben", "heb", "over", "vandaag", "gaan", "gedaan", "dingen", "m'n")
            .forEach { assertTrue("$it should be blocked", it in blocked) }
    }

    @Test
    fun englishCommonWordsBlocked() {
        val blocked = StopWords.blocked()
        listOf("the", "have", "had", "went", "gone", "thing", "today", "don't")
            .forEach { assertTrue("$it should be blocked", it in blocked) }
    }

    @Test
    fun moodWordsKept() {
        val blocked = StopWords.blocked(extra = setOf("goed", "good", "gut", "źle"))
        listOf("goed", "leuk", "good", "nice", "fun", "gut", "źle")
            .forEach { assertFalse("$it should not be blocked", it in blocked) }
    }

    @Test
    fun hiddenWinsOverAllowList() {
        assertTrue("goed" in StopWords.blocked(hidden = setOf("goed")))
    }

    private val lists = mapOf(
        "es" to setOf("de", "la", "que", "el", "en", "y"),
        "de" to setOf("der", "die", "und"),
    )
    private val spanish = listOf("Hoy fue un día de playa con la familia y que bien", "el mercado en la ciudad")

    @Test
    fun detect_picksSpanishForSpanishNotes() {
        assertEquals(setOf("es"), StopWords.detect(spanish, lists, always = emptySet()))
    }

    @Test
    fun detect_includesAlwaysLanguages() {
        val result = StopWords.detect(spanish, lists, always = setOf("de", "xx"))
        assertTrue("de" in result)
        assertFalse("xx" in result)
    }

    @Test
    fun detect_emptyNotes() {
        assertEquals(setOf("es"), StopWords.detect(emptyList(), lists, always = setOf("es")))
    }
}
