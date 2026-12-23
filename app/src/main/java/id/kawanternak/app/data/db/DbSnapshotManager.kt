package id.kawanternak.app.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Sabuk pengaman fisik sebelum migrasi naik versi maupun sebelum Restore JSON.
 * Melakukan checkpoint WAL penuh lalu menyalin .db (+ -wal/-shm bila ada) ke folder `db_backups/`.
 */
object DbSnapshotManager {
    private const val BACKUP_DIR = "db_backups"

    fun snapshotIfUpgradeNeeded(context: Context, dbName: String, targetVersion: Int): File? {
        val dbFile = context.getDatabasePath(dbName)
        if (!dbFile.exists()) return null

        val storedVersion = readSqliteUserVersion(dbFile)
        if (storedVersion <= 0 || storedVersion >= targetVersion) return null

        return createSnapshot(
            context = context,
            dbName = dbName,
            tag = "pre_migrate_v${storedVersion}_to_v${targetVersion}"
        )
    }

    fun createSnapshot(context: Context, dbName: String, tag: String): File? {
        val dbFile = context.getDatabasePath(dbName)
        if (!dbFile.exists()) return null

        // Pastikan seluruh halaman di file WAL tertulis ke file .db utama.
        runCatching {
            val raw = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READWRITE
            )
            raw.rawQuery("PRAGMA wal_checkpoint(FULL)", null).use { }
            raw.close()
        }

        val dir = File(context.filesDir, BACKUP_DIR).apply { mkdirs() }
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val target = File(dir, "${tag}_${ts}.db")
        dbFile.copyTo(target, overwrite = true)

        listOf("-wal", "-shm").forEach { suffix ->
            val sidecar = File(dbFile.absolutePath + suffix)
            if (sidecar.exists()) {
                sidecar.copyTo(File(target.absolutePath + suffix), overwrite = true)
            }
        }
        return target
    }

    fun listSnapshots(context: Context): List<File> {
        val dir = File(context.filesDir, BACKUP_DIR)
        if (!dir.exists()) return emptyList()
        return dir.listFiles { f -> f.isFile && f.name.endsWith(".db") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    private fun readSqliteUserVersion(dbFile: File): Int {
        return runCatching {
            val db = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )
            val version = db.version
            db.close()
            version
        }.getOrDefault(0)
    }
}
