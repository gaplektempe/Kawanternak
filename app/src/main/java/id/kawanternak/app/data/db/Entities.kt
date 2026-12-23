package id.kawanternak.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.UUID

fun newUuid(): String = UUID.randomUUID().toString()

/**
 * 1. Konfigurasi spesies (6 bawaan + kustom user).
 * Menambah spesies baru cukup INSERT baris di tabel ini — nol perubahan skema DB.
 */
@Serializable
@Entity(tableName = "species_profiles")
data class SpeciesProfileEntity(
    @PrimaryKey
    @ColumnInfo(name = "code") val code: String,
    @ColumnInfo(name = "display_name_id") val displayNameId: String,
    @ColumnInfo(name = "display_name_en") val displayNameEn: String,
    @ColumnInfo(name = "unit_mode_default") val unitModeDefault: String, // INDIVIDUAL | BATCH | POOL
    @ColumnInfo(name = "gestation_days") val gestationDays: Int? = null,
    @ColumnInfo(name = "incubation_days") val incubationDays: Int? = null,
    @ColumnInfo(name = "weaning_days") val weaningDays: Int? = null,
    @ColumnInfo(name = "enabled_purposes_csv") val enabledPurposesCsv: String = "GROWOUT", // GROWOUT,YIELD,BREEDING
    @ColumnInfo(name = "default_terms_json") val defaultTermsJson: String = "{}",
    @ColumnInfo(name = "is_active") val isActive: Boolean = false,
    @ColumnInfo(name = "is_custom") val isCustom: Boolean = false,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
    @ColumnInfo(name = "extra_json") val extraJson: String = "{}",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

/** 2. Lokasi fisik: Kandang, Blok, Sekat, Kolam, atau Terpal. */
@Serializable
@Entity(
    tableName = "locations",
    indices = [Index("species_code_opt")]
)
data class LocationEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String = newUuid(),
    @ColumnInfo(name = "label_code") val labelCode: String,
    @ColumnInfo(name = "location_type") val locationType: String = "CAGE", // CAGE | BLOCK | PEN | POND | OTHER
    @ColumnInfo(name = "species_code_opt") val speciesCodeOpt: String? = null,
    @ColumnInfo(name = "capacity") val capacity: Int? = null,
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "extra_json") val extraJson: String = "{}",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

/**
 * 3. Unit ternak/ikan universal (menggantikan `animals`).
 * Mendukung individu (sapi/induk kelinci), kelompok/flock (ayam/bebek/bakalan), dan kolam (ikan).
 */
@Serializable
@Entity(
    tableName = "farm_units",
    indices = [Index("species_code"), Index("location_id"), Index("status")]
)
data class FarmUnitEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String = newUuid(),
    @ColumnInfo(name = "label_code") val labelCode: String,
    @ColumnInfo(name = "species_code") val speciesCode: String,
    @ColumnInfo(name = "unit_type") val unitType: String = "BATCH", // INDIVIDUAL | BATCH | POOL
    @ColumnInfo(name = "location_id") val locationId: String? = null,
    @ColumnInfo(name = "sex") val sex: String = "UNKNOWN", // MALE | FEMALE | MIXED | UNKNOWN
    @ColumnInfo(name = "qty_current") val qtyCurrent: Int = 1,
    @ColumnInfo(name = "birth_or_stock_date") val birthOrStockDate: Long? = null,
    @ColumnInfo(name = "father_id") val fatherId: String? = null,
    @ColumnInfo(name = "mother_id") val motherId: String? = null,
    @ColumnInfo(name = "source_vendor_id") val sourceVendorId: String? = null,
    @ColumnInfo(name = "status") val status: String = "ACTIVE", // ACTIVE | SOLD | HARVESTED | DEAD | ARCHIVED
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "extra_json") val extraJson: String = "{}",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

/** 4. Catatan produksi rutin (telur butir, susu liter, madu kg, dll.). */
@Serializable
@Entity(
    tableName = "production_logs",
    indices = [Index("unit_id"), Index("species_code"), Index("event_date")]
)
data class ProductionLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String = newUuid(),
    @ColumnInfo(name = "unit_id") val unitId: String? = null,
    @ColumnInfo(name = "location_id") val locationId: String? = null,
    @ColumnInfo(name = "species_code") val speciesCode: String,
    @ColumnInfo(name = "event_date") val eventDate: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "metric_code") val metricCode: String = "EGG_PCS", // EGG_PCS | MILK_L | HONEY_KG | OTHER
    @ColumnInfo(name = "qty_good") val qtyGood: Double = 0.0,
    @ColumnInfo(name = "qty_reject") val qtyReject: Double = 0.0,
    @ColumnInfo(name = "weight_kg_opt") val weightKgOpt: Double? = null,
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "extra_json") val extraJson: String = "{}",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

/** 5. Peristiwa reproduksi universal (mamalia, unggas, ikan). */
@Serializable
@Entity(
    tableName = "reproduction_events",
    indices = [Index("species_code"), Index("mother_id"), Index("father_id"), Index("event_date")]
)
data class ReproductionEventEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String = newUuid(),
    @ColumnInfo(name = "species_code") val speciesCode: String,
    @ColumnInfo(name = "event_type") val eventType: String, // MATE | AI | INCUBATE | SPAWN | PALPATE | CANDLING | BIRTH | HATCH | WEAN | FOSTER
    @ColumnInfo(name = "father_id") val fatherId: String? = null,
    @ColumnInfo(name = "mother_id") val motherId: String? = null,
    @ColumnInfo(name = "unit_id") val unitId: String? = null,
    @ColumnInfo(name = "event_date") val eventDate: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "due_date_opt") val dueDateOpt: Long? = null,
    @ColumnInfo(name = "qty_live") val qtyLive: Int? = null,
    @ColumnInfo(name = "qty_dead") val qtyDead: Int? = null,
    @ColumnInfo(name = "straw_code_opt") val strawCodeOpt: String? = null,
    @ColumnInfo(name = "result_text") val resultText: String = "",
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "extra_json") val extraJson: String = "{}",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

/** 6. Pakan metode Buka–Habis Karung (tanpa wajib takar harian). */
@Serializable
@Entity(
    tableName = "feed_sacks",
    indices = [Index("status"), Index("species_code_opt")]
)
data class FeedSackEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String = newUuid(),
    @ColumnInfo(name = "label_code") val labelCode: String,
    @ColumnInfo(name = "feed_name") val feedName: String,
    @ColumnInfo(name = "species_code_opt") val speciesCodeOpt: String? = null,
    @ColumnInfo(name = "weight_kg") val weightKg: Double = 0.0,
    @ColumnInfo(name = "cost_amount") val costAmount: Double = 0.0,
    @ColumnInfo(name = "vendor_id") val vendorId: String? = null,
    @ColumnInfo(name = "opened_at") val openedAt: Long? = null,
    @ColumnInfo(name = "finished_at_opt") val finishedAtOpt: Long? = null,
    @ColumnInfo(name = "days_lasted_opt") val daysLastedOpt: Int? = null,
    @ColumnInfo(name = "status") val status: String = "OPEN", // STOCK | OPEN | FINISHED
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "extra_json") val extraJson: String = "{}",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

/** 7. Mutasi populasi (jual, beli, sortir kolam, pindah blok, lauk rumah, mati). */
@Serializable
@Entity(
    tableName = "stock_movements",
    indices = [Index("unit_id"), Index("species_code"), Index("event_date")]
)
data class StockMovementEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String = newUuid(),
    @ColumnInfo(name = "unit_id") val unitId: String? = null,
    @ColumnInfo(name = "species_code") val speciesCode: String,
    @ColumnInfo(name = "movement_type") val movementType: String, // BUY_IN | BIRTH_IN | SELL_LIVE | HARVEST_OUT | HOME_CONSUME | DEATH | SORT_OUT | SORT_IN | MOVE_LOCATION | ADJUST
    @ColumnInfo(name = "qty_delta") val qtyDelta: Int,
    @ColumnInfo(name = "weight_kg_opt") val weightKgOpt: Double? = null,
    @ColumnInfo(name = "from_location_id") val fromLocationId: String? = null,
    @ColumnInfo(name = "to_location_id") val toLocationId: String? = null,
    @ColumnInfo(name = "contact_id") val contactId: String? = null,
    @ColumnInfo(name = "unit_price_opt") val unitPriceOpt: Double? = null,
    @ColumnInfo(name = "total_amount_opt") val totalAmountOpt: Double? = null,
    @ColumnInfo(name = "linked_cash_id") val linkedCashId: String? = null,
    @ColumnInfo(name = "event_date") val eventDate: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "extra_json") val extraJson: String = "{}",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

/** 8. Panen / potong karkas / hasil kolam kg. */
@Serializable
@Entity(
    tableName = "harvest_lots",
    indices = [Index("unit_id"), Index("species_code"), Index("harvest_date")]
)
data class HarvestLotEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String = newUuid(),
    @ColumnInfo(name = "unit_id") val unitId: String? = null,
    @ColumnInfo(name = "species_code") val speciesCode: String,
    @ColumnInfo(name = "harvest_date") val harvestDate: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "live_weight_kg") val liveWeightKg: Double? = null,
    @ColumnInfo(name = "carcass_or_yield_kg") val carcassOrYieldKg: Double? = null,
    @ColumnInfo(name = "yield_pct") val yieldPct: Double? = null,
    @ColumnInfo(name = "qty_count") val qtyCount: Int = 1,
    @ColumnInfo(name = "purpose") val purpose: String = "SELL", // SELL | FREEZER | HOME_CONSUME
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "extra_json") val extraJson: String = "{}",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

/** 9. Kesehatan, obat, vaksin, masa tahan panen (`withdrawal_until`), & kematian. */
@Serializable
@Entity(
    tableName = "health_logs",
    indices = [Index("unit_id"), Index("species_code"), Index("withdrawal_until_opt")]
)
data class HealthLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String = newUuid(),
    @ColumnInfo(name = "unit_id") val unitId: String? = null,
    @ColumnInfo(name = "species_code") val speciesCode: String,
    @ColumnInfo(name = "event_date") val eventDate: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "log_type") val logType: String = "TREATMENT", // TREATMENT | VACCINE | DIAGNOSIS | DEATH | OBSERVATION
    @ColumnInfo(name = "medicine_name") val medicineName: String = "",
    @ColumnInfo(name = "dose_text") val doseText: String = "",
    @ColumnInfo(name = "withdrawal_days") val withdrawalDays: Int = 0,
    @ColumnInfo(name = "withdrawal_until_opt") val withdrawalUntilOpt: Long? = null,
    @ColumnInfo(name = "cause_of_death_opt") val causeOfDeathOpt: String? = null,
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "extra_json") val extraJson: String = "{}",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

/** 10. Perawatan kandang / kolam (EM4, desinfeksi, ganti air, kapur, probiotik). */
@Serializable
@Entity(
    tableName = "care_logs",
    indices = [Index("location_id"), Index("event_date")]
)
data class CareLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String = newUuid(),
    @ColumnInfo(name = "location_id") val locationId: String? = null,
    @ColumnInfo(name = "species_code_opt") val speciesCodeOpt: String? = null,
    @ColumnInfo(name = "event_date") val eventDate: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "care_type") val careType: String = "CLEANING", // EM4 | DISINFECTION | WATER_CHANGE | PROBIOTIC | LIME | CLEANING | VACCINE_BATCH | OTHER
    @ColumnInfo(name = "material_text") val materialText: String = "",
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "extra_json") val extraJson: String = "{}",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

/** 11. Log bobot opsional (tidak wajib diisi). */
@Serializable
@Entity(
    tableName = "weight_logs",
    indices = [Index("unit_id"), Index("event_date")]
)
data class WeightLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String = newUuid(),
    @ColumnInfo(name = "unit_id") val unitId: String,
    @ColumnInfo(name = "event_date") val eventDate: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "weight_kg") val weightKg: Double,
    @ColumnInfo(name = "qty_sample") val qtySample: Int = 1,
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "extra_json") val extraJson: String = "{}",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

/** 12. Kontak pembeli, pemasok pakan, peternak bibit, dokter hewan. */
@Serializable
@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String = newUuid(),
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "role") val role: String = "BUYER", // BUYER | VENDOR | BREEDER | VET | OTHER
    @ColumnInfo(name = "phone") val phone: String = "",
    @ColumnInfo(name = "address") val address: String = "",
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "extra_json") val extraJson: String = "{}",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

/** 13. Buku kas arus masuk/keluar (tanpa memaksa saldo awal). */
@Serializable
@Entity(
    tableName = "cash_ledger",
    indices = [Index("event_date"), Index("direction"), Index("category")]
)
data class CashLedgerEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String = newUuid(),
    @ColumnInfo(name = "event_date") val eventDate: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "direction") val direction: String, // IN | OUT
    @ColumnInfo(name = "category") val category: String = "OTHER", // SALES | FEED | MEDICINE | STOCK_BUY | EQUIPMENT | UTILITY | OTHER
    @ColumnInfo(name = "amount") val amount: Double,
    @ColumnInfo(name = "species_code_opt") val speciesCodeOpt: String? = null,
    @ColumnInfo(name = "contact_id") val contactId: String? = null,
    @ColumnInfo(name = "ref_entity_type") val refEntityType: String? = null,
    @ColumnInfo(name = "ref_entity_id") val refEntityId: String? = null,
    @ColumnInfo(name = "is_paid") val isPaid: Boolean = true,
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "extra_json") val extraJson: String = "{}",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

/** 14. Audit log untuk fitur Undo 1-tap & jejak perubahan data. */
@Serializable
@Entity(
    tableName = "audit_logs",
    indices = [Index("batch_id"), Index("created_at")]
)
data class AuditLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String = newUuid(),
    @ColumnInfo(name = "action_type") val actionType: String, // INSERT | UPDATE | DELETE
    @ColumnInfo(name = "target_table") val targetTable: String,
    @ColumnInfo(name = "target_id") val targetId: String,
    @ColumnInfo(name = "summary_text") val summaryText: String = "",
    @ColumnInfo(name = "before_json") val beforeJson: String? = null,
    @ColumnInfo(name = "after_json") val afterJson: String? = null,
    @ColumnInfo(name = "batch_id") val batchId: String = newUuid(),
    @ColumnInfo(name = "is_undone") val isUndone: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

/** 15. Lampiran foto selektif. */
@Serializable
@Entity(
    tableName = "attachments",
    indices = [Index("entity_type", "entity_id")]
)
data class AttachmentEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String = newUuid(),
    @ColumnInfo(name = "entity_type") val entityType: String,
    @ColumnInfo(name = "entity_id") val entityId: String,
    @ColumnInfo(name = "local_path") val localPath: String,
    @ColumnInfo(name = "mime_type") val mimeType: String = "image/jpeg",
    @ColumnInfo(name = "caption") val caption: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

/** 16. Antrean input offline sebelum diproses AI Bridge. */
@Serializable
@Entity(
    tableName = "pending_drafts",
    indices = [Index("status"), Index("created_at")]
)
data class PendingDraftEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String = newUuid(),
    @ColumnInfo(name = "raw_text") val rawText: String,
    @ColumnInfo(name = "photo_path_opt") val photoPathOpt: String? = null,
    @ColumnInfo(name = "source_channel") val sourceChannel: String = "TEXT", // TEXT | VOICE | PHOTO | QR
    @ColumnInfo(name = "status") val status: String = "PENDING_AI", // PENDING_AI | READY_TO_VALIDATE | COMMITTED | DISCARDED
    @ColumnInfo(name = "parsed_cards_json_opt") val parsedCardsJsonOpt: String? = null,
    @ColumnInfo(name = "error_message_opt") val errorMessageOpt: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

/** 17. Alias istilah lokal pengguna (mis. "si item" -> KL-J01, "kolam terpal" -> Kolam 2). */
@Serializable
@Entity(
    tableName = "aliases",
    indices = [Index("alias_text")]
)
data class AliasEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String = newUuid(),
    @ColumnInfo(name = "alias_text") val aliasText: String,
    @ColumnInfo(name = "target_type") val targetType: String, // UNIT | LOCATION | FEED | CONTACT
    @ColumnInfo(name = "target_id") val targetId: String,
    @ColumnInfo(name = "species_code_opt") val speciesCodeOpt: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

/**
 * 18. Tabel ekstensi key-value generik.
 * Atribut baru/eksperimental cukup masuk ke sini (atau extra_json) sehingga tabel inti
 * tetap beku dan tidak perlu migrasi skema untuk perubahan kecil.
 */
@Serializable
@Entity(
    tableName = "entity_attributes",
    primaryKeys = ["entity_type", "entity_id", "attr_key"]
)
data class EntityAttributeEntity(
    @ColumnInfo(name = "entity_type") val entityType: String,
    @ColumnInfo(name = "entity_id") val entityId: String,
    @ColumnInfo(name = "attr_key") val attrKey: String,
    @ColumnInfo(name = "attr_value") val attrValue: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

/** 19. Key-value pengaturan lokal non-rahasia (API key disimpan di DataStore terpisah). */
@Serializable
@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey
    @ColumnInfo(name = "key") val key: String,
    @ColumnInfo(name = "value") val value: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)
