package io.github.scribbletime.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class DiaryRepository(private val context: Context, private val dao: EntryDao) {

    /** Serialises writes so a new note's first autosaves can't create duplicates. */
    private val writeLock = Mutex()

    val entries: Flow<List<Entry>> = dao.observeAll()

    val photoDir: File = File(context.filesDir, "photos").apply { mkdirs() }

    fun photoFile(name: String): File = File(photoDir, name)

    suspend fun get(id: Long): Entry? = dao.get(id)

    suspend fun forDate(date: LocalDate): List<Entry> = dao.forDate(date.toString())

    suspend fun all(): List<Entry> = dao.all()

    /**
     * Saves a note and returns its id. A new note (id 0) is matched on [Entry.createdAt],
     * so repeated autosaves of the same new note update one row. An empty note is deleted
     * and 0 is returned.
     */
    suspend fun save(note: Entry): Long = writeLock.withLock {
        val id = if (note.id != 0L) note.id else dao.idByCreatedAt(note.createdAt) ?: 0L
        val stamped = note.copy(id = id, updatedAt = System.currentTimeMillis())
        when {
            stamped.isEmpty() -> {
                if (id != 0L) dao.delete(id)
                0L
            }
            id == 0L -> dao.insert(stamped)
            else -> {
                dao.upsert(stamped)
                id
            }
        }
    }

    /** Deletes a note and its photo files. */
    suspend fun delete(note: Entry) = writeLock.withLock {
        val id = if (note.id != 0L) note.id else dao.idByCreatedAt(note.createdAt) ?: 0L
        if (id != 0L) dao.delete(id)
        withContext(Dispatchers.IO) { note.photos.forEach { photoFile(it).delete() } }
    }

    // ---- Photos -------------------------------------------------------------------------

    /**
     * Copies a picked image into private storage, scaled down to at most 2048 px and
     * re-encoded as JPEG. Re-encoding also strips EXIF data such as GPS location.
     */
    suspend fun importPhoto(uri: Uri): String = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2048) sample *= 2
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: error("could not read image")
        val name = "${UUID.randomUUID()}.jpg"
        photoFile(name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        bitmap.recycle()
        name
    }

    suspend fun deletePhoto(name: String) = withContext(Dispatchers.IO) {
        photoFile(name).delete()
        Unit
    }

    // ---- Tags ---------------------------------------------------------------------------

    suspend fun renameTag(from: String, to: String) = writeLock.withLock {
        val changed = dao.all().filter { from in it.tags }.map { e ->
            e.copy(tags = e.tags.map { if (it == from) to else it }.distinct())
        }
        dao.upsertAll(changed)
    }

    suspend fun removeTag(tag: String) = writeLock.withLock {
        dao.all().filter { tag in it.tags }.forEach { e ->
            val next = e.copy(tags = e.tags - tag)
            if (next.isEmpty()) dao.delete(e.id) else dao.upsert(next)
        }
    }

    // ---- Backup: ZIP with entries.json + photos/ ----------------------------------------

    suspend fun exportZip(out: OutputStream) = withContext(Dispatchers.IO) {
        val entries = dao.all()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("entries.json"))
            zip.write(BackupJson.encode(entries).toByteArray())
            zip.closeEntry()
            entries.flatMap { it.photos }.distinct().forEach { name ->
                val file = photoFile(name)
                if (file.exists()) {
                    zip.putNextEntry(ZipEntry("photos/$name"))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
    }

    /**
     * Imports a Scribbletime ZIP or JSON backup. Notes are matched on date + createdAt;
     * for a note that exists on both sides, the most recently edited version wins.
     * Returns the number of notes written.
     */
    suspend fun importBackup(input: InputStream): Int = withContext(Dispatchers.IO) {
        val bytes = input.readBytes()
        val isZip = bytes.size > 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()
        val json = if (isZip) readZip(bytes) else bytes.decodeToString()
        merge(BackupJson.decode(json))
    }

    private fun readZip(bytes: ByteArray): String {
        var json: String? = null
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val item = zip.nextEntry ?: break
                val name = item.name
                when {
                    name == "entries.json" -> json = zip.readBytes().decodeToString()
                    name.startsWith("photos/") && !item.isDirectory -> {
                        val fileName = name.substringAfterLast('/')
                        // Only plain file names; never write outside the photo folder.
                        if (fileName.isNotEmpty() && !fileName.contains("..")) {
                            val target = photoFile(fileName)
                            if (!target.exists()) target.outputStream().use { zip.copyTo(it) }
                        }
                    }
                }
                zip.closeEntry()
            }
        }
        return json ?: error("backup has no entries.json")
    }

    private suspend fun merge(incoming: List<Entry>): Int = writeLock.withLock {
        val existing = dao.all().associateBy { it.date to it.createdAt }
        val toWrite = incoming.filterNot { it.isEmpty() }.mapNotNull { e ->
            val current = existing[e.date to e.createdAt]
            when {
                current == null -> e.copy(id = 0)
                e.updatedAt > current.updatedAt -> e.copy(id = current.id)
                else -> null
            }
        }
        toWrite.forEach { if (it.id == 0L) dao.insert(it) else dao.upsert(it) }
        toWrite.size
    }

    /**
     * Imports a Daylio CSV. A row is skipped when a note with the same date, time and
     * text already exists (so importing the same file twice is harmless).
     * Returns (imported, skipped).
     */
    suspend fun importDaylio(input: InputStream): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val parsed = DaylioImport.parse(input.readBytes().decodeToString()).filterNot { it.isEmpty() }
        writeLock.withLock {
            val existing = dao.all().map { Triple(it.date, it.time, it.text) }.toHashSet()
            val now = System.currentTimeMillis()
            var imported = 0
            parsed.forEachIndexed { i, e ->
                if (existing.add(Triple(e.date, e.time, e.text))) {
                    // Unique createdAt per row keeps backup identities distinct.
                    dao.insert(e.copy(createdAt = now + i, updatedAt = now))
                    imported++
                }
            }
            imported to (parsed.size - imported)
        }
    }

    suspend fun deleteAll() = writeLock.withLock {
        dao.deleteAll()
        withContext(Dispatchers.IO) { photoDir.listFiles()?.forEach { it.delete() } }
        Unit
    }
}
