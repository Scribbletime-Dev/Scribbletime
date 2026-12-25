package io.github.scribbletime.domain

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
}
