package io.github.scribbletime.system

import android.content.Context

/**
 * Stop-word lists for languages without a curated list, bundled in assets/stopwords/<iso>.txt
 * (one word per line; from stopwords-iso, MIT, see THIRD_PARTY_NOTICES.md).
 */
object StopWordAssets {
    private const val DIR = "stopwords"

    /** File name → content, into language code → lower-case words. */
    fun parse(files: Map<String, String>): Map<String, Set<String>> =
        files.mapNotNull { (name, content) ->
            val code = name.substringBefore('.').lowercase().takeIf { it.isNotBlank() } ?: return@mapNotNull null
            code to content.lineSequence().map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        }.toMap()

    /** Reads every bundled list; an empty map if the assets cannot be read. */
    fun load(context: Context): Map<String, Set<String>> = runCatching {
        val assets = context.assets
        val files = assets.list(DIR).orEmpty().filter { it.endsWith(".txt") }.associateWith { name ->
            assets.open("$DIR/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        parse(files)
    }.getOrDefault(emptyMap())
}
