package io.github.scribbletime.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalTime

/**
 * One note. A day can have any number of notes, each with its own time, mood, tags and photos.
 *
 * @property date ISO date (yyyy-MM-dd) the note belongs to.
 * @property time minutes after midnight, used for ordering and display.
 * @property mood 0 = no mood set, 1..5 = awful..great.
 * @property tags tag names (activities), e.g. "Work", "Sport".
 * @property photos file names inside the app's private `photos/` folder.
 * @property starred marked with a star by the user, to find it back quickly.
 * @property createdAt creation time in ms; stable identity across backups and devices.
 */
@Entity(tableName = "entries", indices = [Index("date"), Index("createdAt")])
data class Entry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val time: Int = 12 * 60,
    val text: String = "",
    val mood: Int = 0,
    val tags: List<String> = emptyList(),
    val photos: List<String> = emptyList(),
    @ColumnInfo(defaultValue = "0") val starred: Boolean = false,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

fun Entry.localDate(): LocalDate = LocalDate.parse(date)

fun Entry.localTime(): LocalTime = LocalTime.of(time / 60, time % 60)

fun Entry.isEmpty(): Boolean = text.isBlank() && mood == 0 && tags.isEmpty() && photos.isEmpty()

fun LocalTime.toMinutes(): Int = hour * 60 + minute
