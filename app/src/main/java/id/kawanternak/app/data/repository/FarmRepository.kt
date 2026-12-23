package id.kawanternak.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import id.kawanternak.app.data.db.*
import id.kawanternak.app.data.prefs.AppPreferences
import id.kawanternak.app.domain.DraftCard
import id.kawanternak.app.domain.InbreedingCalculator
import id.kawanternak.app.domain.PedigreeNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.TimeUnit

data class CommitWarning(
    val level: String, // "DANGER" | "WARN"
    val message: String
)

class FarmRepository(
    private val context: Context,
    private val db: KawanTernakDatabase,
    private val prefs: AppPreferences
) {
    private val backupManager = BackupManager(context, db)
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    val speciesAll: Flow<List<SpeciesProfileEntity>> = db.speciesProfileDao().observeAll()
    val speciesActive: Flow<List<SpeciesProfileEntity>> = db.speciesProfileDao().observeActive()
    val locations: Flow<List<LocationEntity>> = db.locationDao().observeAll()
    val activeUnits: Flow<List<FarmUnitEntity>> = db.farmUnitDao().observeActive()
    val totalHeadCount: Flow<Int> = db.farmUnitDao().observeTotalHeadCount()
    val recentProduction: Flow<List<ProductionLogEntity>> = db.productionLogDao().observeRecent()
    val recentReproduction: Flow<List<ReproductionEventEntity>> = db.reproductionEventDao().observeRecent()
    val feedSacks: Flow<List<FeedSackEntity>> = db.feedSackDao().observeAll()
    val recentMovements: Flow<List<StockMovementEntity>> = db.stockMovementDao().observeRecent()
    val recentHealth: Flow<List<HealthLogEntity>> = db.healthLogDao().observeRecent()
    val recentCare: Flow<List<CareLogEntity>> = db.careLogDao().observeRecent()
    val recentCash: Flow<List<CashLedgerEntity>> = db.cashLedgerDao().observeRecent()
    val recentAudits: Flow<List<AuditLogEntity>> = db.auditLogDao().observeRecent()
    val openDrafts: Flow<List<PendingDraftEntity>> = db.pendingDraftDao().observeOpen()
    val pendingAiCount: Flow<Int> = db.pendingDraftDao().observePendingCount()
    val contacts: Flow<List<ContactEntity>> = db.contactDao().observeAll()

    fun observeActiveWithdrawals(): Flow<List<HealthLogEntity>> =
        db.healthLogDao().observeActiveWithdrawals(System.currentTimeMillis())

    fun observeCashInLast30Days(): Flow<Double> =
        db.cashLedgerDao().observeTotalInSince(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30))

    fun observeCashOutLast30Days(): Flow<Double> =
        db.cashLedgerDao().observeTotalOutSince(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30))

    fun observeEggsLast30Days(): Flow<Double> =
        db.productionLogDao().observeSumGoodSince("EGG_PCS", System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30))

    fun observeMilkLast30Days(): Flow<Double> =
        db.productionLogDao().observeSumGoodSince("MILK_L", System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30))

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        db.speciesProfileDao().insertAllIgnore(SpeciesSeeds.defaults())
    }

    suspend fun saveSpeciesSelection(
        selections: Map<String, Pair<Boolean, Set<String>>>
    ) = withContext(Dispatchers.IO) {
        db.withTransaction {
            selections.forEach { (code, pair) ->
                val csv = pair.second.ifEmpty { setOf("GROWOUT") }.joinToString(",")
                db.speciesProfileDao().updateSelection(code, pair.first, csv)
            }
        }
    }

    suspend fun updateSpeciesCycleDays(code: String, gestation: Int?, incubation: Int?, weaning: Int?) =
        withContext(Dispatchers.IO) {
            db.speciesProfileDao().updateCycleDays(code, gestation, incubation, weaning)
        }

    suspend fun addCustomSpecies(nameId: String, nameEn: String, unitMode: String, purposesCsv: String) =
        withContext(Dispatchers.IO) {
            val slug = "CUSTOM_" + nameId.uppercase().replace(Regex("[^A-Z0-9]+"), "_").trim('_').take(16)
            db.speciesProfileDao().upsert(
                SpeciesProfileEntity(
                    code = if (slug == "CUSTOM_") "CUSTOM_${System.currentTimeMillis() % 10000}" else slug,
                    displayNameId = nameId.trim(),
                    displayNameEn = nameEn.trim().ifBlank { nameId.trim() },
                    unitModeDefault = unitMode,
                    enabledPurposesCsv = purposesCsv.ifBlank { "GROWOUT" },
                    isActive = true,
                    isCustom = true,
                    sortOrder = 99
                )
            )
        }

    suspend fun savePendingDraft(rawText: String, sourceChannel: String, photoPath: String? = null, parsedJson: String? = null, status: String = "PENDING_AI"): PendingDraftEntity =
        withContext(Dispatchers.IO) {
            val draft = PendingDraftEntity(
                rawText = rawText.trim(),
                photoPathOpt = photoPath,
                sourceChannel = sourceChannel,
                status = status,
                parsedCardsJsonOpt = parsedJson
            )
            db.pendingDraftDao().upsert(draft)
            draft
        }

    suspend fun markDraftStatus(id: String, status: String, errorMsg: String? = null, parsedJson: String? = null) =
        withContext(Dispatchers.IO) {
            val existing = db.pendingDraftDao().getById(id) ?: return@withContext
            db.pendingDraftDao().upsert(
                existing.copy(
                    status = status,
                    errorMessageOpt = errorMsg,
                    parsedCardsJsonOpt = parsedJson ?: existing.parsedCardsJsonOpt,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }

    suspend fun getPromptContext() = withContext(Dispatchers.IO) {
        Triple(
            db.speciesProfileDao().getActive(),
            db.locationDao().getAll(),
            Pair(db.feedSackDao().getOpenSacks(), db.aliasDao().getAll())
        )
    }

    /** Memeriksa blokir masa tahan obat (withdrawal_until) & risiko COI sebelum commit. */
    suspend fun evaluateWarnings(cards: List<DraftCard>, coiThreshold: Double): List<CommitWarning> =
        withContext(Dispatchers.IO) {
            val warnings = mutableListOf<CommitWarning>()
            val now = System.currentTimeMillis()
            val allUnits = db.farmUnitDao().getAll()
            val pedigree = allUnits.associate { it.id to PedigreeNode(it.id, it.fatherId, it.motherId) }

            cards.forEach { card ->
                val targetUnit = findUnitByLabelOrId(allUnits, card.targetLabel)
                if (card.cardType == "STOCK_MOVE" && card.movementType in listOf("SELL_LIVE", "HARVEST_OUT", "HOME_CONSUME")) {
                    if (targetUnit != null) {
                        val activeW = db.healthLogDao().findActiveWithdrawalForUnit(targetUnit.id, now)
                        if (activeW != null) {
                            warnings.add(
                                CommitWarning(
                                    level = "DANGER",
                                    message = "MASA TAHAN OBAT: ${targetUnit.labelCode} masih tahan panen/jual (${activeW.medicineName})."
                                )
                            )
                        }
                    }
                }
                if (card.cardType == "REPRODUCTION" && card.eventType in listOf("MATE", "AI")) {
                    val uA = findUnitByLabelOrId(allUnits, card.targetLabel)
                    val uB = findUnitByLabelOrId(allUnits, card.partnerLabel.orEmpty())
                    if (uA != null && uB != null) {
                        val coi = InbreedingCalculator.calculatePairCoi(uA.id, uB.id, pedigree)
                        if (coi >= coiThreshold) {
                            warnings.add(
                                CommitWarning(
                                    level = "WARN",
                                    message = "RISIKO INBREEDING: ${uA.labelCode} x ${uB.labelCode} → COI ${(coi * 100).format1()}%."
                                )
                            )
                        }
                    }
                }
            }
            warnings
        }

    /** Commit satu batch kartu DraftCard secara atomik dengan jejak AuditLog untuk Undo 1-Tap. */
    suspend fun commitDraftCards(cards: List<DraftCard>, draftIdToClose: String? = null): String =
        withContext(Dispatchers.IO) {
            val batchId = newUuid()
            val now = System.currentTimeMillis()
            db.withTransaction {
                cards.forEach { card ->
                    when (card.cardType.uppercase()) {
                        "FEED_SACK_OPEN" -> {
                            val label = card.targetLabel.ifBlank { "PK-${now % 10000}" }
                            val sack = FeedSackEntity(
                                labelCode = label,
                                feedName = card.feedName?.ifBlank { "Pakan" } ?: "Pakan",
                                speciesCodeOpt = card.speciesCode.takeIf { it.isNotBlank() && it != "CUSTOM" },
                                weightKg = card.weightKg ?: 0.0,
                                costAmount = card.amount ?: 0.0,
                                openedAt = now,
                                status = "OPEN",
                                notes = card.notes
                            )
                            db.feedSackDao().upsert(sack)
                            logInsert(batchId, "feed_sacks", sack.id, "Buka karung ${sack.labelCode}", json.encodeToString(FeedSackEntity.serializer(), sack))
                        }

                        "FEED_SACK_FINISH" -> {
                            val existing = (if (card.targetLabel.isNotBlank()) db.feedSackDao().findByLabel(card.targetLabel) else null)
                                ?: db.feedSackDao().getOpenSacks().firstOrNull()
                            if (existing != null) {
                                val before = json.encodeToString(FeedSackEntity.serializer(), existing)
                                val days = existing.openedAt?.let {
                                    TimeUnit.MILLISECONDS.toDays((now - it).coerceAtLeast(0L)).toInt().coerceAtLeast(1)
                                }
                                val updated = existing.copy(
                                    status = "FINISHED",
                                    finishedAtOpt = now,
                                    daysLastedOpt = days,
                                    notes = (existing.notes + " " + card.notes).trim()
                                )
                                db.feedSackDao().upsert(updated)
                                logUpdate(batchId, "feed_sacks", updated.id, "Habis karung ${updated.labelCode} (${days ?: "-"} hari)", before, json.encodeToString(FeedSackEntity.serializer(), updated))
                            } else {
                                val fallback = FeedSackEntity(
                                    labelCode = card.targetLabel.ifBlank { "PK-${now % 10000}" },
                                    feedName = card.feedName ?: "Pakan",
                                    weightKg = card.weightKg ?: 0.0,
                                    costAmount = card.amount ?: 0.0,
                                    openedAt = now,
                                    finishedAtOpt = now,
                                    status = "FINISHED",
                                    notes = card.notes
                                )
                                db.feedSackDao().upsert(fallback)
                                logInsert(batchId, "feed_sacks", fallback.id, "Catat habis ${fallback.labelCode}", json.encodeToString(FeedSackEntity.serializer(), fallback))
                            }
                        }

                        "STOCK_MOVE" -> {
                            val moveType = card.movementType?.uppercase() ?: "ADJUST"
                            val qtyAbs = (card.qty ?: 1).coerceAtLeast(1)
                            val delta = when (moveType) {
                                "BUY_IN", "BIRTH_IN", "SORT_IN" -> qtyAbs
                                "SELL_LIVE", "HARVEST_OUT", "HOME_CONSUME", "DEATH", "SORT_OUT" -> -qtyAbs
                                else -> 0
                            }
                            var unit = if (card.targetLabel.isNotBlank()) db.farmUnitDao().findActiveByLabel(card.targetLabel) else null
                            if (unit == null && card.targetLabel.isNotBlank()) {
                                val loc = if (card.targetLocation.isNotBlank()) ensureLocation(card.targetLocation, card.speciesCode) else null
                                val newUnit = FarmUnitEntity(
                                    labelCode = card.targetLabel,
                                    speciesCode = card.speciesCode.ifBlank { "CUSTOM" },
                                    unitType = if (card.speciesCode == SpeciesSeeds.FISH) "POOL" else "BATCH",
                                    locationId = loc?.id,
                                    qtyCurrent = delta.coerceAtLeast(0),
                                    birthOrStockDate = now,
                                    notes = card.notes
                                )
                                db.farmUnitDao().upsert(newUnit)
                                logInsert(batchId, "farm_units", newUnit.id, "Unit baru ${newUnit.labelCode}", json.encodeToString(FarmUnitEntity.serializer(), newUnit))
                                unit = newUnit
                            } else if (unit != null && delta != 0) {
                                val before = json.encodeToString(FarmUnitEntity.serializer(), unit)
                                val nextQty = (unit.qtyCurrent + delta).coerceAtLeast(0)
                                val updated = unit.copy(qtyCurrent = nextQty, updatedAt = now)
                                db.farmUnitDao().upsert(updated)
                                logUpdate(batchId, "farm_units", updated.id, "Update stok ${updated.labelCode}: $nextQty", before, json.encodeToString(FarmUnitEntity.serializer(), updated))
                            }

                            val move = StockMovementEntity(
                                unitId = unit?.id,
                                speciesCode = card.speciesCode.ifBlank { unit?.speciesCode ?: "CUSTOM" },
                                movementType = moveType,
                                qtyDelta = delta,
                                weightKgOpt = card.weightKg,
                                totalAmountOpt = card.amount,
                                eventDate = now,
                                notes = card.summary.ifBlank { card.notes }
                            )
                            db.stockMovementDao().upsert(move)
                            logInsert(batchId, "stock_movements", move.id, "Mutasi $moveType ($delta)", json.encodeToString(StockMovementEntity.serializer(), move))

                            if (moveType == "HARVEST_OUT" || moveType == "HOME_CONSUME") {
                                val lot = HarvestLotEntity(
                                    unitId = unit?.id,
                                    speciesCode = move.speciesCode,
                                    harvestDate = now,
                                    liveWeightKg = card.weightKg,
                                    qtyCount = qtyAbs,
                                    purpose = if (moveType == "HOME_CONSUME") "HOME_CONSUME" else "SELL",
                                    notes = card.notes
                                )
                                db.harvestLotDao().upsert(lot)
                                logInsert(batchId, "harvest_lots", lot.id, "Panen ${lot.qtyCount}", json.encodeToString(HarvestLotEntity.serializer(), lot))
                            }
                        }

                        "PRODUCTION" -> {
                            val unit = if (card.targetLabel.isNotBlank()) db.farmUnitDao().findActiveByLabel(card.targetLabel) else null
                            val loc = if (card.targetLocation.isNotBlank()) ensureLocation(card.targetLocation, card.speciesCode) else null
                            val log = ProductionLogEntity(
                                unitId = unit?.id,
                                locationId = loc?.id ?: unit?.locationId,
                                speciesCode = card.speciesCode.ifBlank { "CUSTOM" },
                                eventDate = now,
                                metricCode = card.metricCode?.uppercase() ?: "EGG_PCS",
                                qtyGood = (card.qty ?: 0).toDouble(),
                                qtyReject = (card.qtyReject ?: 0).toDouble(),
                                weightKgOpt = card.weightKg,
                                notes = card.summary.ifBlank { card.notes }
                            )
                            db.productionLogDao().upsert(log)
                            logInsert(batchId, "production_logs", log.id, "Produksi ${log.metricCode}: ${log.qtyGood.toInt()}", json.encodeToString(ProductionLogEntity.serializer(), log))
                        }

                        "REPRODUCTION" -> {
                            val profile = db.speciesProfileDao().getByCode(card.speciesCode)
                            val dueDays = profile?.gestationDays ?: profile?.incubationDays
                            val dueAt = if (card.eventType in listOf("MATE", "AI", "INCUBATE") && dueDays != null) {
                                now + TimeUnit.DAYS.toMillis(dueDays.toLong())
                            } else null
                            val mainUnit = if (card.targetLabel.isNotBlank()) db.farmUnitDao().findActiveByLabel(card.targetLabel) else null
                            val partner = if (!card.partnerLabel.isNullOrBlank()) db.farmUnitDao().findActiveByLabel(card.partnerLabel) else null
                            val ev = ReproductionEventEntity(
                                speciesCode = card.speciesCode.ifBlank { "CUSTOM" },
                                eventType = card.eventType?.uppercase() ?: "MATE",
                                motherId = mainUnit?.id,
                                fatherId = partner?.id,
                                unitId = mainUnit?.id,
                                eventDate = now,
                                dueDateOpt = dueAt,
                                qtyLive = card.qty,
                                resultText = card.summary,
                                notes = card.notes
                            )
                            db.reproductionEventDao().upsert(ev)
                            logInsert(batchId, "reproduction_events", ev.id, "Reproduksi ${ev.eventType}", json.encodeToString(ReproductionEventEntity.serializer(), ev))
                        }

                        "HEALTH" -> {
                            val unit = if (card.targetLabel.isNotBlank()) db.farmUnitDao().findActiveByLabel(card.targetLabel) else null
                            val wDays = (card.withdrawalDays ?: 0).coerceAtLeast(0)
                            val wUntil = if (wDays > 0) now + TimeUnit.DAYS.toMillis(wDays.toLong()) else null
                            val log = HealthLogEntity(
                                unitId = unit?.id,
                                speciesCode = card.speciesCode.ifBlank { unit?.speciesCode ?: "CUSTOM" },
                                eventDate = now,
                                logType = if (wDays > 0 || !card.medicineName.isNullOrBlank()) "TREATMENT" else "OBSERVATION",
                                medicineName = card.medicineName.orEmpty(),
                                withdrawalDays = wDays,
                                withdrawalUntilOpt = wUntil,
                                notes = card.summary.ifBlank { card.notes }
                            )
                            db.healthLogDao().upsert(log)
                            logInsert(batchId, "health_logs", log.id, "Kesehatan ${log.medicineName.ifBlank { log.logType }}", json.encodeToString(HealthLogEntity.serializer(), log))
                        }

                        "CARE" -> {
                            val loc = if (card.targetLocation.isNotBlank() || card.targetLabel.isNotBlank()) {
                                ensureLocation(card.targetLocation.ifBlank { card.targetLabel }, card.speciesCode)
                            } else null
                            val care = CareLogEntity(
                                locationId = loc?.id,
                                speciesCodeOpt = card.speciesCode.takeIf { it != "CUSTOM" },
                                eventDate = now,
                                careType = card.careType?.uppercase() ?: "CLEANING",
                                materialText = card.feedName.orEmpty(),
                                notes = card.summary.ifBlank { card.notes }
                            )
                            db.careLogDao().upsert(care)
                            logInsert(batchId, "care_logs", care.id, "Perawatan ${care.careType}", json.encodeToString(CareLogEntity.serializer(), care))
                        }

                        "WEIGHT" -> {
                            val unit = if (card.targetLabel.isNotBlank()) db.farmUnitDao().findActiveByLabel(card.targetLabel) else null
                            if (unit != null && card.weightKg != null) {
                                val w = WeightLogEntity(
                                    unitId = unit.id,
                                    eventDate = now,
                                    weightKg = card.weightKg,
                                    qtySample = (card.qty ?: 1).coerceAtLeast(1),
                                    notes = card.notes
                                )
                                db.weightLogDao().upsert(w)
                                logInsert(batchId, "weight_logs", w.id, "Timbang ${unit.labelCode}: ${w.weightKg}kg", json.encodeToString(WeightLogEntity.serializer(), w))
                            }
                        }

                        "CASH" -> {
                            val cash = CashLedgerEntity(
                                eventDate = now,
                                direction = card.direction?.uppercase() ?: "OUT",
                                category = card.category?.uppercase() ?: "OTHER",
                                amount = card.amount ?: 0.0,
                                speciesCodeOpt = card.speciesCode.takeIf { it != "CUSTOM" },
                                notes = card.summary.ifBlank { card.notes }
                            )
                            db.cashLedgerDao().upsert(cash)
                            logInsert(batchId, "cash_ledger", cash.id, "Kas ${cash.direction} ${cash.amount.toLong()}", json.encodeToString(CashLedgerEntity.serializer(), cash))
                        }
                    }
                }
                if (draftIdToClose != null) {
                    db.pendingDraftDao().updateStatus(draftIdToClose, "COMMITTED", now)
                }
            }
            batchId
        }

    /** Undo batch terakhir menggunakan snapshot audit_logs. */
    suspend fun undoLastBatch(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val latest = db.auditLogDao().getLatestUndoable() ?: error("Tidak ada transaksi untuk dibatalkan.")
            val entries = db.auditLogDao().getByBatch(latest.batchId).reversed()
            db.withTransaction {
                entries.forEach { entry ->
                    when (entry.targetTable) {
                        "feed_sacks" -> if (entry.actionType == "INSERT") db.feedSackDao().deleteById(entry.targetId)
                        else entry.beforeJson?.let { db.feedSackDao().upsert(json.decodeFromString(FeedSackEntity.serializer(), it)) }

                        "farm_units" -> if (entry.actionType == "INSERT") db.farmUnitDao().deleteById(entry.targetId)
                        else entry.beforeJson?.let { db.farmUnitDao().upsert(json.decodeFromString(FarmUnitEntity.serializer(), it)) }

                        "production_logs" -> if (entry.actionType == "INSERT") db.productionLogDao().deleteById(entry.targetId)
                        "reproduction_events" -> if (entry.actionType == "INSERT") db.reproductionEventDao().deleteById(entry.targetId)
                        "stock_movements" -> if (entry.actionType == "INSERT") db.stockMovementDao().deleteById(entry.targetId)
                        "harvest_lots" -> if (entry.actionType == "INSERT") db.harvestLotDao().deleteById(entry.targetId)
                        "health_logs" -> if (entry.actionType == "INSERT") db.healthLogDao().deleteById(entry.targetId)
                        "care_logs" -> if (entry.actionType == "INSERT") db.careLogDao().deleteById(entry.targetId)
                        "weight_logs" -> if (entry.actionType == "INSERT") db.weightLogDao().deleteById(entry.targetId)
                        "cash_ledger" -> if (entry.actionType == "INSERT") db.cashLedgerDao().deleteById(entry.targetId)
                    }
                }
                db.auditLogDao().markBatchUndone(latest.batchId)
            }
            latest.summaryText.ifBlank { "Transaksi terakhir" }
        }
    }

    suspend fun exportJsonBackup(): File = backupManager.exportJsonBackup()
    suspend fun exportCsvBundle(): List<File> = backupManager.exportCsvBundle()
    suspend fun restoreJsonBackup(raw: String): Result<Int> = backupManager.restoreFromJson(raw)
    fun listDbSnapshots(): List<File> = DbSnapshotManager.listSnapshots(context)

    private suspend fun ensureLocation(label: String, speciesCode: String?): LocationEntity {
        val clean = label.trim()
        db.locationDao().findByLabel(clean)?.let { return it }
        val loc = LocationEntity(
            labelCode = clean,
            locationType = if (clean.contains("kolam", true) || clean.contains("pond", true)) "POND" else "CAGE",
            speciesCodeOpt = speciesCode?.takeIf { it != "CUSTOM" }
        )
        db.locationDao().upsert(loc)
        return loc
    }

    private fun findUnitByLabelOrId(all: List<FarmUnitEntity>, key: String): FarmUnitEntity? {
        if (key.isBlank()) return null
        return all.firstOrNull { it.id == key } ?: all.firstOrNull { it.labelCode.equals(key.trim(), ignoreCase = true) }
    }

    private suspend fun logInsert(batchId: String, table: String, targetId: String, summary: String, afterJson: String) {
        db.auditLogDao().insert(
            AuditLogEntity(
                actionType = "INSERT",
                targetTable = table,
                targetId = targetId,
                summaryText = summary,
                afterJson = afterJson,
                batchId = batchId
            )
        )
    }

    private suspend fun logUpdate(batchId: String, table: String, targetId: String, summary: String, beforeJson: String, afterJson: String) {
        db.auditLogDao().insert(
            AuditLogEntity(
                actionType = "UPDATE",
                targetTable = table,
                targetId = targetId,
                summaryText = summary,
                beforeJson = beforeJson,
                afterJson = afterJson,
                batchId = batchId
            )
        )
    }

    private fun Double.format1(): String = String.format(java.util.Locale.US, "%.1f", this)
}
