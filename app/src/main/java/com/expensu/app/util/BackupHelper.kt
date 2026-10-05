package com.expensu.app.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Backup/restore helpers for the Room database file via Storage Access
 * Framework URIs (no storage permissions needed).
 *
 * Backup: user picks a destination via CreateDocument, we copy the live
 * db file (plus -wal/-shm when present) — here we checkpoint by copying
 * just the main file; the DB must be idle (it is, single-process app).
 * Restore: user picks a file via OpenDocument, we overwrite the db file.
 * The app process should be restarted after restore so Room reopens it.
 */
object BackupHelper {

    const val DB_NAME = "expensu.db"

    fun dbFile(context: Context): File = context.getDatabasePath(DB_NAME)

    suspend fun backupTo(context: Context, dest: Uri) = withContext(Dispatchers.IO) {
        val src = dbFile(context)
        require(src.exists()) { "Database file not found" }
        context.contentResolver.openOutputStream(dest, "w")?.use { out ->
            src.inputStream().use { it.copyTo(out) }
        } ?: error("Could not open destination")
    }

    suspend fun restoreFrom(context: Context, src: Uri) = withContext(Dispatchers.IO) {
        val dest = dbFile(context)
        dest.parentFile?.mkdirs()
        context.contentResolver.openInputStream(src)?.use { input ->
            dest.outputStream().use { input.copyTo(it) }
        } ?: error("Could not open backup file")
        // Remove WAL/SHM sidecars so the restored main file is authoritative.
        File(dest.path + "-wal").delete()
        File(dest.path + "-shm").delete()
    }

    suspend fun writeText(context: Context, dest: Uri, text: String) =
        withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(dest, "w")?.use { out ->
                out.write(text.toByteArray())
            } ?: error("Could not open destination")
        }
}
