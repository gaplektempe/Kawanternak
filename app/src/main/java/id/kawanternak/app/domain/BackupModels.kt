package id.kawanternak.app.domain

import id.kawanternak.app.data.db.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Format backup JSON toleran skema:
 * Parser memakai `ignoreUnknownKeys = true` dan nilai default untuk kolom baru,
 * sehingga backup dari v1 tetap aman dipulihkan di versi masa depan.
 */
@Serializable
data class KawanTernakBackup(
    @SerialName("backup_schema_version") val backupSchemaVersion: Int = 1,
    @SerialName("app_version") val appVersion: String = "1.0.0",
    @SerialName("exported_at") val exportedAt: Long = System.currentTimeMillis(),
    @SerialName("species_profiles") val speciesProfiles: List<SpeciesProfileEntity> = emptyList(),
    val locations: List<LocationEntity> = emptyList(),
    @SerialName("farm_units") val farmUnits: List<FarmUnitEntity> = emptyList(),
    @SerialName("production_logs") val productionLogs: List<ProductionLogEntity> = emptyList(),
    @SerialName("reproduction_events") val reproductionEvents: List<ReproductionEventEntity> = emptyList(),
    @SerialName("feed_sacks") val feedSacks: List<FeedSackEntity> = emptyList(),
    @SerialName("stock_movements") val stockMovements: List<StockMovementEntity> = emptyList(),
    @SerialName("harvest_lots") val harvestLots: List<HarvestLotEntity> = emptyList(),
    @SerialName("health_logs") val healthLogs: List<HealthLogEntity> = emptyList(),
    @SerialName("care_logs") val careLogs: List<CareLogEntity> = emptyList(),
    @SerialName("weight_logs") val weightLogs: List<WeightLogEntity> = emptyList(),
    val contacts: List<ContactEntity> = emptyList(),
    @SerialName("cash_ledger") val cashLedger: List<CashLedgerEntity> = emptyList(),
    @SerialName("audit_logs") val auditLogs: List<AuditLogEntity> = emptyList(),
    val attachments: List<AttachmentEntity> = emptyList(),
    @SerialName("pending_drafts") val pendingDrafts: List<PendingDraftEntity> = emptyList(),
    val aliases: List<AliasEntity> = emptyList(),
    @SerialName("entity_attributes") val entityAttributes: List<EntityAttributeEntity> = emptyList(),
    @SerialName("app_settings") val appSettings: List<AppSettingEntity> = emptyList()
)

object BackupCodec {
    val json = kotlinx.serialization.json.Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun encode(backup: KawanTernakBackup): String = json.encodeToString(KawanTernakBackup.serializer(), backup)

    fun decode(raw: String): KawanTernakBackup = json.decodeFromString(KawanTernakBackup.serializer(), raw)
}
