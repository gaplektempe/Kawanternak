package id.kawanternak.app.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Aturan WAJIB Frozen Core + Additive-Only Migration:
 * 1. DILARANG menggunakan mode migrasi destruktif Room.
 * 2. DILARANG DROP COLUMN, RENAME COLUMN, atau mengganti tipe kolom lama.
 * 3. Kolom baru wajib nullable atau punya DEFAULT konstan.
 * 4. Tabel baru wajib memakai CREATE TABLE IF NOT EXISTS dan ID berbasis UUID.
 * 5. Migrasi lama TIDAK BOLEH dihapus agar loncatan versi (mis. v1 -> v4) tetap aman.
 */
object Migrations {
    val ALL_MIGRATIONS: Array<Migration> = arrayOf(
        // Tambahkan MIGRATION_1_2, MIGRATION_2_3, dst. di sini saat versi DB naik.
    )

    /**
     * CONTOH (belum aktif pada DB_VERSION = 1) — gunakan pola ini saat nanti naik ke v2:
     */
    @Suppress("unused")
    val EXAMPLE_MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Tambah kolom permanen baru (nullable/default konstan -> baris lama 100% utuh)
            db.execSQL("ALTER TABLE farm_units ADD COLUMN origin_region TEXT DEFAULT NULL")

            // Tambah tabel opsional baru tanpa menyentuh tabel lama
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS manure_urine_logs (
                    id TEXT PRIMARY KEY NOT NULL,
                    location_id TEXT,
                    event_date INTEGER NOT NULL,
                    solid_kg REAL NOT NULL DEFAULT 0.0,
                    urine_liters REAL NOT NULL DEFAULT 0.0,
                    notes TEXT NOT NULL DEFAULT '',
                    extra_json TEXT NOT NULL DEFAULT '{}'
                )
                """.trimIndent()
            )
        }
    }
}
