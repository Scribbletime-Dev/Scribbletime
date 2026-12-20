package io.github.scribbletime.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import org.json.JSONArray

class Converters {
    @TypeConverter
    fun fromList(list: List<String>): String = JSONArray(list).toString()

    @TypeConverter
    fun toList(json: String): List<String> {
        val array = JSONArray(json)
        return List(array.length()) { array.getString(it) }
    }
}

// Still version 1: nothing has been released yet. After the first public release,
// every schema change needs a version bump and a Migration (see exported schemas/).
@Database(entities = [Entry::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class DiaryDatabase : RoomDatabase() {
    abstract fun entries(): EntryDao

    companion object {
        fun build(context: Context): DiaryDatabase =
            Room.databaseBuilder(context, DiaryDatabase::class.java, "scribbletime.db").build()
    }
}
