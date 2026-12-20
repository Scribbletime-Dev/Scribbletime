package io.github.scribbletime.system

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.scribbletime.ScribbletimeApp
import io.github.scribbletime.data.Settings
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Writes a ZIP backup once a day into a folder the user picked (local storage, SD card,
 * or any cloud app that offers a folder in the system file picker). Scribbletime itself never
 * touches the network: a cloud app would do the upload.
 */
object AutoBackup {
    private const val WORK = "auto-backup"
    private const val KEEP = 14

    fun apply(context: Context, settings: Settings) {
        val wm = WorkManager.getInstance(context)
        if (settings.autoBackup && settings.backupFolder != null) {
            val request = PeriodicWorkRequestBuilder<BackupWorker>(1, TimeUnit.DAYS).build()
            wm.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
        } else {
            wm.cancelUniqueWork(WORK)
        }
    }

    /** Writes one backup now. Returns the file name. */
    suspend fun runNow(context: Context): String {
        val app = context.applicationContext as ScribbletimeApp
        val folder = Uri.parse(app.settings.current.backupFolder ?: error("no backup folder chosen"))
        val resolver = context.contentResolver
        val parent = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
        val name = "scribbletime-backup-${LocalDate.now()}.zip"

        // Replace today's file if it exists, then prune old backups.
        val existing = listBackups(context, folder)
        existing.filter { it.first == name }.forEach { DocumentsContract.deleteDocument(resolver, it.second) }

        val doc = DocumentsContract.createDocument(resolver, parent, "application/zip", name)
            ?: error("could not create backup file")
        resolver.openOutputStream(doc)?.use { app.repository.exportZip(it) } ?: error("could not open backup file")

        listBackups(context, folder)
            .sortedByDescending { it.first }
            .drop(KEEP)
            .forEach { runCatching { DocumentsContract.deleteDocument(resolver, it.second) } }
        return name
    }

    private fun listBackups(context: Context, tree: Uri): List<Pair<String, Uri>> {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val result = mutableListOf<Pair<String, Uri>>()
        context.contentResolver.query(
            children,
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(1) ?: continue
                if (name.startsWith("scribbletime-backup-") && name.endsWith(".zip")) {
                    result += name to DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0))
                }
            }
        }
        return result
    }
}

class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        runCatching { AutoBackup.runNow(applicationContext) }
            .fold(onSuccess = { Result.success() }, onFailure = { Result.retry() })
}
