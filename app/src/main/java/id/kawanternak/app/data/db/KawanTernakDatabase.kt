package id.kawanternak.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        SpeciesProfileEntity::class,
        LocationEntity::class,
        FarmUnitEntity::class,
        ProductionLogEntity::class,
        ReproductionEventEntity::class,
        FeedSackEntity::class,
        StockMovementEntity::class,
        HarvestLotEntity::class,
        HealthLogEntity::class,
        CareLogEntity::class,
        WeightLogEntity::class,
        ContactEntity::class,
        CashLedgerEntity::class,
        AuditLogEntity::class,
        AttachmentEntity::class,
        PendingDraftEntity::class,
        AliasEntity::class,
        EntityAttributeEntity::class,
        AppSettingEntity::class
    ],
    version = KawanTernakDatabase.DB_VERSION,
    exportSchema = true
)
abstract class KawanTernakDatabase : RoomDatabase() {
    abstract fun speciesProfileDao(): SpeciesProfileDao
    abstract fun locationDao(): LocationDao
    abstract fun farmUnitDao(): FarmUnitDao
    abstract fun productionLogDao(): ProductionLogDao
    abstract fun reproductionEventDao(): ReproductionEventDao
    abstract fun feedSackDao(): FeedSackDao
    abstract fun stockMovementDao(): StockMovementDao
    abstract fun harvestLotDao(): HarvestLotDao
    abstract fun healthLogDao(): HealthLogDao
    abstract fun careLogDao(): CareLogDao
    abstract fun weightLogDao(): WeightLogDao
    abstract fun contactDao(): ContactDao
    abstract fun cashLedgerDao(): CashLedgerDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun pendingDraftDao(): PendingDraftDao
    abstract fun aliasDao(): AliasDao
    abstract fun entityAttributeDao(): EntityAttributeDao
    abstract fun appSettingDao(): AppSettingDao

    companion object {
        const val DB_NAME = "kawan_ternak.db"
        const val DB_VERSION = 1

        @Volatile
        private var INSTANCE: KawanTernakDatabase? = null

        fun getInstance(context: Context): KawanTernakDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): KawanTernakDatabase {
            // Sabuk pengaman fisik: salin .db lama sebelum Room menaikkan versi skema.
            DbSnapshotManager.snapshotIfUpgradeNeeded(context, DB_NAME, DB_VERSION)

            lateinit var dbRef: KawanTernakDatabase
            val builder = Room.databaseBuilder(
                context,
                KawanTernakDatabase::class.java,
                DB_NAME
            )
                .addMigrations(*Migrations.ALL_MIGRATIONS)
                // SENGAJA TANPA mode migrasi destruktif — data lama dilarang terhapus!
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            dbRef.speciesProfileDao().insertAllIgnore(SpeciesSeeds.defaults())
                        }
                    }
                })

            dbRef = builder.build()
            return dbRef
        }
    }
}
