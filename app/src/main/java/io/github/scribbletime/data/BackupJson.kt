package io.github.scribbletime.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Plain, human-readable backup format so people can always get their data out. */
object BackupJson {
    private const val FORMAT = "scribbletime-backup"
    private const val VERSION = 4

    fun encode(entries: List<Entry>): String {
        val array = JSONArray()
        entries.forEach { e ->
            array.put(
                JSONObject()
                    .put("date", e.date)
                    .put("time", e.time)
                    .put("text", e.text)
                    .put("mood", e.mood)
                    .put("tags", JSONArray(e.tags))
                    .put("photos", JSONArray(e.photos))
                    .put("starred", e.starred)
                    .put("createdAt", e.createdAt)
                    .put("updatedAt", e.updatedAt),
            )
        }
        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("entries", array)
            .toString(2)
    }

    /**
     * Reads versions 1–4. Stars exist since version 4. Older files had one note per day without time or createdAt;
     * those get 12:00 and use updatedAt as their identity.
     */
    fun decode(json: String): List<Entry> {
        val root = JSONObject(json)
        require(root.optString("format") == FORMAT) { "not a Scribbletime backup file" }
        val array = root.getJSONArray("entries")
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            val updatedAt = o.optLong("updatedAt", 0L)
            Entry(
                date = LocalDate.parse(o.getString("date")).toString(),
                time = o.optInt("time", 12 * 60).coerceIn(0, 24 * 60 - 1),
                text = o.optString("text", ""),
                mood = o.optInt("mood", 0).coerceIn(0, 5),
                tags = o.optJSONArray("tags").toStrings(),
                photos = o.optJSONArray("photos").toStrings(),
                starred = o.optBoolean("starred", false),
                createdAt = o.optLong("createdAt", updatedAt),
                updatedAt = updatedAt,
            )
        }
    }

    private fun JSONArray?.toStrings(): List<String> =
        if (this == null) emptyList() else List(length()) { getString(it) }
}
