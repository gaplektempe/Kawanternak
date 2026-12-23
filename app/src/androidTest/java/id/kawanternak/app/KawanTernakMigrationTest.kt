package id.kawanternak.app

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import id.kawanternak.app.data.db.KawanTernakDatabase
import id.kawanternak.app.data.db.Migrations
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Kerangka pengujian migrasi Room otomatis.
 * Saat nanti naik ke v2, tambahkan test migrate1To2() untuk memastikan seluruh baris v1 utuh.
 */
@RunWith(AndroidJUnit4::class)
class KawanTernakMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        KawanTernakDatabase::class.java
    )

    @Test
    fun createV1AndVerifySchema() {
        helper.createDatabase("migration-test-db", 1).apply {
            execSQL(
                "INSERT INTO farm_units (id, label_code, species_code, unit_type, sex, qty_current, status, notes, extra_json, created_at, updated_at) " +
                    "VALUES ('u1', 'KL-J01', 'RABBIT', 'INDIVIDUAL', 'MALE', 1, 'ACTIVE', 'uji', '{}', 1, 1)"
            )
            close()
        }
        helper.runMigrationsAndValidate("migration-test-db", KawanTernakDatabase.DB_VERSION, true, *Migrations.ALL_MIGRATIONS).close()
    }
}
