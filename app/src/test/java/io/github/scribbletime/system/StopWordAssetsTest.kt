package io.github.scribbletime.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StopWordAssetsTest {

    @Test
    fun parse_skipsBlankLinesAndLowercases() {
        assertEquals(mapOf("es" to setOf("de", "la")), StopWordAssets.parse(mapOf("es.txt" to "De\n\nla\n")))
    }

    @Test
    fun parse_emptyInput() {
        assertTrue(StopWordAssets.parse(emptyMap()).isEmpty())
    }
}
