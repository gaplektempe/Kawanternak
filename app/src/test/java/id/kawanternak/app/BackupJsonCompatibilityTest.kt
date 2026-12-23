package id.kawanternak.app

import id.kawanternak.app.domain.BackupCodec
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupJsonCompatibilityTest {
    @Test
    fun ignoresUnknownFutureFieldsSafely() {
        val jsonFromFuture = """
            {
              "backup_schema_version": 99,
              "future_global_field": "aman",
              "farm_units": [
                {
                  "id": "u-001",
                  "label_code": "KL-J01",
                  "species_code": "RABBIT",
                  "brand_new_column": 12345
                }
              ]
            }
        """.trimIndent()

        val parsed = BackupCodec.decode(jsonFromFuture)
        assertEquals(99, parsed.backupSchemaVersion)
        assertEquals(1, parsed.farmUnits.size)
        assertEquals("KL-J01", parsed.farmUnits.first().labelCode)
    }
}
