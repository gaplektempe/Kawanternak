package id.kawanternak.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import id.kawanternak.app.BuildConfig
import id.kawanternak.app.data.db.DbSnapshotManager
import id.kawanternak.app.data.db.KawanTernakDatabase
import id.kawanternak.app.domain.BackupCodec
import id.kawanternak.app.domain.KawanTernakBackup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BackupManager(
    private val context: Context,
    private val db: KawanTernakDatabase
) {
    suspend fun exportJsonBackup(): File = withContext(Dispatchers.IO) {
        val payload = KawanTernakBackup(
            backupSchemaVersion = KawanTernakDatabase.DB_VERSION,
            appVersion = BuildConfig.VERSION_NAME,
            exportedAt = System.currentTimeMillis(),
            speciesProfiles = db.speciesProfileDao().getAll(),
            locations = db.locationDao().getAll(),
            farmUnits = db.farmUnitDao().getAll(),
            productionLogs = db.productionLogDao().getAll(),
            reproductionEvents = db.reproductionEventDao().getAll(),
            feedSacks = db.feedSackDao().getAll(),
            stockMovements = db.stockMovementDao().getAll(),
            harvestLots = db.harvestLotDao().getAll(),
            healthLogs = db.healthLogDao().getAll(),
            careLogs = db.careLogDao().getAll(),
            weightLogs = db.weightLogDao().getAll(),
            contacts = db.contactDao().getAll(),
            cashLedger = db.cashLedgerDao().getAll(),
            auditLogs = db.auditLogDao().getAll(),
            attachments = db.attachmentDao().getAll(),
            pendingDrafts = db.pendingDraftDao().getAll(),
            aliases = db.aliasDao().getAll(),
            entityAttributes = db.entityAttributeDao().getAll(),
            appSettings = db.appSettingDao().getAll()
        )
        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "kawan_ternak_backup_${ts}.json")
        file.writeText(BackupCodec.encode(payload), Charsets.UTF_8)
        file
    }

    suspend fun exportCsvBundle(): List<File> = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

        val unitsFile = File(dir, "farm_units_${ts}.csv").apply {
            val rows = db.farmUnitDao().getAll()
            writeText(
                buildString {
                    appendLine("id,label_code,species_code,unit_type,qty_current,status,notes")
                    rows.forEach {
                        appendLine("${esc(it.id)},${esc(it.labelCode)},${esc(it.speciesCode)},${esc(it.unitType)},${it.qtyCurrent},${esc(it.status)},${esc(it.notes)}")
                    }
                },
                Charsets.UTF_8
            )
        }

        val cashFile = File(dir, "cash_ledger_${ts}.csv").apply {
            val rows = db.cashLedgerDao().getAll()
            writeText(
                buildString {
                    appendLine("id,event_date,direction,category,amount,species_code,is_paid,notes")
                    rows.forEach {
                        appendLine("${esc(it.id)},${it.eventDate},${esc(it.direction)},${esc(it.category)},${it.amount},${esc(it.speciesCodeOpt.orEmpty())},${it.isPaid},${esc(it.notes)}")
                    }
                },
                Charsets.UTF_8
            )
        }

        val feedFile = File(dir, "feed_sacks_${ts}.csv").apply {
            val rows = db.feedSackDao().getAll()
            writeText(
                buildString {
                    appendLine("id,label_code,feed_name,species_code,weight_kg,cost_amount,status,days_lasted")
                    rows.forEach {
                        appendLine("${esc(it.id)},${esc(it.labelCode)},${esc(it.feedName)},${esc(it.speciesCodeOpt.orEmpty())},${it.weightKg},${it.costAmount},${esc(it.status)},${it.daysLastedOpt ?: ""}")
                    }
                },
                Charsets.UTF_8
            )
        }
        listOf(unitsFile, cashFile, feedFile)
    }

    /**
     * Restore aman non-destruktif (merge by UUID REPLACE):
     * 1. Ambil snapshot fisik DB sebelum restore.
     * 2. Parse JSON dengan ignoreUnknownKeys = true.
     * 3. Jalankan dalam satu transaksi atomik Room (tidak menghapus baris yang tidak ada di backup).
     */
    suspend fun restoreFromJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            DbSnapshotManager.createSnapshot(context, KawanTernakDatabase.DB_NAME, "pre_restore")
            val backup = BackupCodec.decode(rawJson)
            var count = 0
            db.withTransaction {
                if (backup.speciesProfiles.isNotEmpty()) {
                    backup.speciesProfiles.forEach { db.speciesProfileDao().upsert(it) }
                    count += backup.speciesProfiles.size
                }
                if (backup.locations.isNotEmpty()) {
                    db.locationDao().insertAll(backup.locations)
                    count += backup.locations.size
                }
                if (backup.farmUnits.isNotEmpty()) {
                    db.farmUnitDao().insertAll(backup.farmUnits)
                    count += backup.farmUnits.size
                }
                if (backup.productionLogs.isNotEmpty()) {
                    db.productionLogDao().insertAll(backup.productionLogs)
                    count += backup.productionLogs.size
                }
                if (backup.reproductionEvents.isNotEmpty()) {
                    db.reproductionEventDao().insertAll(backup.reproductionEvents)
                    count += backup.reproductionEvents.size
                }
                if (backup.feedSacks.isNotEmpty()) {
                    db.feedSackDao().insertAll(backup.feedSacks)
                    count += backup.feedSacks.size
                }
                if (backup.stockMovements.isNotEmpty()) {
                    db.stockMovementDao().insertAll(backup.stockMovements)
                    count += backup.stockMovements.size
                }
                if (backup.harvestLots.isNotEmpty()) {
                    db.harvestLotDao().insertAll(backup.harvestLots)
                    count += backup.harvestLots.size
                }
                if (backup.healthLogs.isNotEmpty()) {
                    db.healthLogDao().insertAll(backup.healthLogs)
                    count += backup.healthLogs.size
                }
                if (backup.careLogs.isNotEmpty()) {
                    db.careLogDao().insertAll(backup.careLogs)
                    count += backup.careLogs.size
                }
                if (backup.weightLogs.isNotEmpty()) {
                    db.weightLogDao().insertAll(backup.weightLogs)
                    count += backup.weightLogs.size
                }
                if (backup.contacts.isNotEmpty()) {
                    db.contactDao().insertAll(backup.contacts)
                    count += backup.contacts.size
                }
                if (backup.cashLedger.isNotEmpty()) {
                    db.cashLedgerDao().insertAll(backup.cashLedger)
                    count += backup.cashLedger.size
                }
                if (backup.auditLogs.isNotEmpty()) {
                    db.auditLogDao().insertAll(backup.auditLogs)
                    count += backup.auditLogs.size
                }
                if (backup.attachments.isNotEmpty()) {
                    db.attachmentDao().insertAll(backup.attachments)
                    count += backup.attachments.size
                }
                if (backup.pendingDrafts.isNotEmpty()) {
                    db.pendingDraftDao().insertAll(backup.pendingDrafts)
                    count += backup.pendingDrafts.size
                }
                if (backup.aliases.isNotEmpty()) {
                    db.aliasDao().insertAll(backup.aliases)
                    count += backup.aliases.size
                }
                if (backup.entityAttributes.isNotEmpty()) {
                    db.entityAttributeDao().insertAll(backup.entityAttributes)
                    count += backup.entityAttributes.size
                }
                if (backup.appSettings.isNotEmpty()) {
                    db.appSettingDao().insertAll(backup.appSettings)
                    count += backup.appSettings.size
                }
            }
            count
        }
    }

    private fun esc(s: String): String =
        if (s.contains(',') || s.contains('"') || s.contains('\n')) {
            "\"" + s.replace("\"", "\"\"") + "\""
        } else s
}
