package id.kawanternak.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SpeciesProfileDao {
    @Query("SELECT * FROM species_profiles ORDER BY sort_order ASC, display_name_id ASC")
    fun observeAll(): Flow<List<SpeciesProfileEntity>>

    @Query("SELECT * FROM species_profiles WHERE is_active = 1 ORDER BY sort_order ASC")
    fun observeActive(): Flow<List<SpeciesProfileEntity>>

    @Query("SELECT * FROM species_profiles WHERE is_active = 1 ORDER BY sort_order ASC")
    suspend fun getActive(): List<SpeciesProfileEntity>

    @Query("SELECT * FROM species_profiles ORDER BY sort_order ASC")
    suspend fun getAll(): List<SpeciesProfileEntity>

    @Query("SELECT * FROM species_profiles WHERE code = :code LIMIT 1")
    suspend fun getByCode(code: String): SpeciesProfileEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<SpeciesProfileEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SpeciesProfileEntity)

    @Query("UPDATE species_profiles SET is_active = :active, enabled_purposes_csv = :purposesCsv, updated_at = :now WHERE code = :code")
    suspend fun updateSelection(code: String, active: Boolean, purposesCsv: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE species_profiles SET gestation_days = :gestation, incubation_days = :incubation, weaning_days = :weaning, updated_at = :now WHERE code = :code")
    suspend fun updateCycleDays(code: String, gestation: Int?, incubation: Int?, weaning: Int?, now: Long = System.currentTimeMillis())
}

@Dao
interface LocationDao {
    @Query("SELECT * FROM locations ORDER BY label_code ASC")
    fun observeAll(): Flow<List<LocationEntity>>

    @Query("SELECT * FROM locations ORDER BY label_code ASC")
    suspend fun getAll(): List<LocationEntity>

    @Query("SELECT * FROM locations WHERE LOWER(label_code) = LOWER(:label) LIMIT 1")
    suspend fun findByLabel(label: String): LocationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: LocationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<LocationEntity>)
}

@Dao
interface FarmUnitDao {
    @Query("SELECT * FROM farm_units WHERE status = 'ACTIVE' ORDER BY label_code ASC")
    fun observeActive(): Flow<List<FarmUnitEntity>>

    @Query("SELECT * FROM farm_units ORDER BY created_at DESC")
    suspend fun getAll(): List<FarmUnitEntity>

    @Query("SELECT * FROM farm_units WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FarmUnitEntity?

    @Query("SELECT * FROM farm_units WHERE LOWER(label_code) = LOWER(:label) AND status = 'ACTIVE' LIMIT 1")
    suspend fun findActiveByLabel(label: String): FarmUnitEntity?

    @Query("SELECT COALESCE(SUM(qty_current), 0) FROM farm_units WHERE status = 'ACTIVE'")
    fun observeTotalHeadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FarmUnitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<FarmUnitEntity>)

    @Update
    suspend fun update(item: FarmUnitEntity)

    @Query("DELETE FROM farm_units WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ProductionLogDao {
    @Query("SELECT * FROM production_logs ORDER BY event_date DESC LIMIT 100")
    fun observeRecent(): Flow<List<ProductionLogEntity>>

    @Query("SELECT * FROM production_logs ORDER BY event_date DESC")
    suspend fun getAll(): List<ProductionLogEntity>

    @Query("SELECT COALESCE(SUM(qty_good), 0.0) FROM production_logs WHERE metric_code = :metric AND event_date >= :sinceMillis")
    fun observeSumGoodSince(metric: String, sinceMillis: Long): Flow<Double>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ProductionLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ProductionLogEntity>)

    @Query("DELETE FROM production_logs WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ReproductionEventDao {
    @Query("SELECT * FROM reproduction_events ORDER BY event_date DESC LIMIT 100")
    fun observeRecent(): Flow<List<ReproductionEventEntity>>

    @Query("SELECT * FROM reproduction_events ORDER BY event_date DESC")
    suspend fun getAll(): List<ReproductionEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ReproductionEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ReproductionEventEntity>)

    @Query("DELETE FROM reproduction_events WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface FeedSackDao {
    @Query("SELECT * FROM feed_sacks ORDER BY created_at DESC")
    fun observeAll(): Flow<List<FeedSackEntity>>

    @Query("SELECT * FROM feed_sacks WHERE status = 'OPEN' ORDER BY opened_at DESC")
    suspend fun getOpenSacks(): List<FeedSackEntity>

    @Query("SELECT * FROM feed_sacks ORDER BY created_at DESC")
    suspend fun getAll(): List<FeedSackEntity>

    @Query("SELECT * FROM feed_sacks WHERE LOWER(label_code) = LOWER(:label) LIMIT 1")
    suspend fun findByLabel(label: String): FeedSackEntity?

    @Query("SELECT * FROM feed_sacks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FeedSackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FeedSackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<FeedSackEntity>)

    @Query("DELETE FROM feed_sacks WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface StockMovementDao {
    @Query("SELECT * FROM stock_movements ORDER BY event_date DESC LIMIT 100")
    fun observeRecent(): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements ORDER BY event_date DESC")
    suspend fun getAll(): List<StockMovementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: StockMovementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<StockMovementEntity>)

    @Query("DELETE FROM stock_movements WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface HarvestLotDao {
    @Query("SELECT * FROM harvest_lots ORDER BY harvest_date DESC")
    suspend fun getAll(): List<HarvestLotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: HarvestLotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<HarvestLotEntity>)

    @Query("DELETE FROM harvest_lots WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface HealthLogDao {
    @Query("SELECT * FROM health_logs ORDER BY event_date DESC LIMIT 100")
    fun observeRecent(): Flow<List<HealthLogEntity>>

    @Query("SELECT * FROM health_logs WHERE withdrawal_until_opt IS NOT NULL AND withdrawal_until_opt > :now ORDER BY withdrawal_until_opt ASC")
    fun observeActiveWithdrawals(now: Long): Flow<List<HealthLogEntity>>

    @Query("SELECT * FROM health_logs WHERE unit_id = :unitId AND withdrawal_until_opt IS NOT NULL AND withdrawal_until_opt > :now LIMIT 1")
    suspend fun findActiveWithdrawalForUnit(unitId: String, now: Long): HealthLogEntity?

    @Query("SELECT * FROM health_logs ORDER BY event_date DESC")
    suspend fun getAll(): List<HealthLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: HealthLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<HealthLogEntity>)

    @Query("DELETE FROM health_logs WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CareLogDao {
    @Query("SELECT * FROM care_logs ORDER BY event_date DESC LIMIT 100")
    fun observeRecent(): Flow<List<CareLogEntity>>

    @Query("SELECT * FROM care_logs ORDER BY event_date DESC")
    suspend fun getAll(): List<CareLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CareLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CareLogEntity>)

    @Query("DELETE FROM care_logs WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface WeightLogDao {
    @Query("SELECT * FROM weight_logs ORDER BY event_date DESC")
    suspend fun getAll(): List<WeightLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: WeightLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<WeightLogEntity>)

    @Query("DELETE FROM weight_logs WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY name ASC")
    fun observeAll(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts ORDER BY name ASC")
    suspend fun getAll(): List<ContactEntity>

    @Query("SELECT * FROM contacts WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByName(name: String): ContactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ContactEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ContactEntity>)
}

@Dao
interface CashLedgerDao {
    @Query("SELECT * FROM cash_ledger ORDER BY event_date DESC LIMIT 100")
    fun observeRecent(): Flow<List<CashLedgerEntity>>

    @Query("SELECT COALESCE(SUM(CASE WHEN direction = 'IN' THEN amount ELSE 0 END), 0.0) FROM cash_ledger WHERE event_date >= :sinceMillis")
    fun observeTotalInSince(sinceMillis: Long): Flow<Double>

    @Query("SELECT COALESCE(SUM(CASE WHEN direction = 'OUT' THEN amount ELSE 0 END), 0.0) FROM cash_ledger WHERE event_date >= :sinceMillis")
    fun observeTotalOutSince(sinceMillis: Long): Flow<Double>

    @Query("SELECT * FROM cash_ledger ORDER BY event_date DESC")
    suspend fun getAll(): List<CashLedgerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CashLedgerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CashLedgerEntity>)

    @Query("DELETE FROM cash_ledger WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY created_at DESC LIMIT 80")
    fun observeRecent(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs WHERE is_undone = 0 ORDER BY created_at DESC LIMIT 1")
    suspend fun getLatestUndoable(): AuditLogEntity?

    @Query("SELECT * FROM audit_logs WHERE batch_id = :batchId AND is_undone = 0")
    suspend fun getByBatch(batchId: String): List<AuditLogEntity>

    @Query("UPDATE audit_logs SET is_undone = 1 WHERE batch_id = :batchId")
    suspend fun markBatchUndone(batchId: String)

    @Query("SELECT * FROM audit_logs ORDER BY created_at DESC")
    suspend fun getAll(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AuditLogEntity>)
}

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments ORDER BY created_at DESC")
    suspend fun getAll(): List<AttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AttachmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AttachmentEntity>)
}

@Dao
interface PendingDraftDao {
    @Query("SELECT * FROM pending_drafts WHERE status IN ('PENDING_AI', 'READY_TO_VALIDATE') ORDER BY created_at DESC")
    fun observeOpen(): Flow<List<PendingDraftEntity>>

    @Query("SELECT COUNT(*) FROM pending_drafts WHERE status = 'PENDING_AI'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM pending_drafts ORDER BY created_at DESC")
    suspend fun getAll(): List<PendingDraftEntity>

    @Query("SELECT * FROM pending_drafts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PendingDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PendingDraftEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PendingDraftEntity>)

    @Query("UPDATE pending_drafts SET status = :status, updated_at = :now WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, now: Long = System.currentTimeMillis())
}

@Dao
interface AliasDao {
    @Query("SELECT * FROM aliases ORDER BY alias_text ASC")
    suspend fun getAll(): List<AliasEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AliasEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AliasEntity>)
}

@Dao
interface EntityAttributeDao {
    @Query("SELECT * FROM entity_attributes")
    suspend fun getAll(): List<EntityAttributeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: EntityAttributeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<EntityAttributeEntity>)
}

@Dao
interface AppSettingDao {
    @Query("SELECT * FROM app_settings")
    suspend fun getAll(): List<AppSettingEntity>

    @Query("SELECT value FROM app_settings WHERE `key` = :key LIMIT 1")
    suspend fun getValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AppSettingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AppSettingEntity>)
}
