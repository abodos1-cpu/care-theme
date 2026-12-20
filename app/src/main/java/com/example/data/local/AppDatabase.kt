package com.example.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.data.hazard.RoadHazardDao
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class AppDatabase private constructor(
    context: Context
) : SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    private val dbWriteLock = Any()
    private val daoInstance: MaintenanceDao by lazy { MaintenanceDao(this, dbWriteLock) }
    private val roadHazardDaoInstance: RoadHazardDao by lazy { RoadHazardDao(this, dbWriteLock) }

    override fun onCreate(db: SQLiteDatabase) {
        ensureTables(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        ensureTables(db)
        if (oldVersion < 2) {
            try {
                db.execSQL("ALTER TABLE `maintenance_items` ADD COLUMN `isCustom` INTEGER NOT NULL DEFAULT 0")
            } catch (_: Exception) {
                // Column already exists if previously created by Room v2
            }
        }
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        ensureTables(db)
    }

    fun maintenanceDao(): MaintenanceDao = daoInstance

    fun roadHazardDao(): RoadHazardDao = roadHazardDaoInstance

    private fun ensureTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `maintenance_items` (
                `id` TEXT NOT NULL PRIMARY KEY,
                `titleAr` TEXT NOT NULL,
                `subtitleAr` TEXT NOT NULL,
                `intervalKm` INTEGER NOT NULL,
                `lastServiceKm` REAL NOT NULL,
                `lastServiceDateMillis` INTEGER NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                `isCustom` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `service_history` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `itemId` TEXT NOT NULL,
                `itemTitleAr` TEXT NOT NULL,
                `odometerKm` REAL NOT NULL,
                `serviceDateMillis` INTEGER NOT NULL,
                `notes` TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `road_hazards` (
                `id` TEXT NOT NULL PRIMARY KEY,
                `typeId` TEXT NOT NULL,
                `titleAr` TEXT NOT NULL,
                `latitude` REAL NOT NULL,
                `longitude` REAL NOT NULL,
                `headingDeg` REAL,
                `bothDirections` INTEGER NOT NULL DEFAULT 1,
                `radarSpeedLimitKmh` INTEGER,
                `createdAtMillis` INTEGER NOT NULL,
                `hitCount` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    companion object {
        private const val DATABASE_NAME = "haval_h9_cockpit.db"
        private const val DATABASE_VERSION = 3

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}

class MaintenanceRepository(private val dao: MaintenanceDao) {
    val maintenanceItems: Flow<List<MaintenanceItemEntity>> = dao.observeMaintenanceItems()
    val serviceHistory: Flow<List<ServiceHistoryEntity>> = dao.observeServiceHistory()

    suspend fun ensureSeeded(currentOdometerKm: Double) {
        if (dao.getAllItemsOnce().isNotEmpty()) return
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60L * 60L * 1000L
        val defaults = listOf(
            MaintenanceItemEntity(
                id = "engine_oil",
                titleAr = "زيت المحرك والفلتر",
                subtitleAr = "5W-30 تخليقي بالكامل",
                intervalKm = 10_000,
                lastServiceKm = (currentOdometerKm - 6_400.0).coerceAtLeast(0.0),
                lastServiceDateMillis = now - 74L * dayMs,
                sortOrder = 1,
                isCustom = false
            ),
            MaintenanceItemEntity(
                id = "gearbox_oil",
                titleAr = "زيت القير (ناقل الحركة)",
                subtitleAr = "ناقل حركة ZF 8 سرعات",
                intervalKm = 60_000,
                lastServiceKm = (currentOdometerKm - 24_000.0).coerceAtLeast(0.0),
                lastServiceDateMillis = now - 210L * dayMs,
                sortOrder = 2,
                isCustom = false
            ),
            MaintenanceItemEntity(
                id = "fuel_filter",
                titleAr = "فلتر البنزين",
                subtitleAr = "تنظيف وحماية دورة الوقود",
                intervalKm = 40_000,
                lastServiceKm = (currentOdometerKm - 33_200.0).coerceAtLeast(0.0),
                lastServiceDateMillis = now - 310L * dayMs,
                sortOrder = 3,
                isCustom = false
            )
        )
        dao.upsertAll(defaults)
    }

    suspend fun resetMaintenanceItem(
        item: MaintenanceItemEntity,
        currentOdometerKm: Double,
        notes: String = "تمت الصيانة وإعادة التعيين"
    ) {
        val now = System.currentTimeMillis()
        val safeOdo = if (currentOdometerKm.isFinite() && currentOdometerKm >= 0.0) currentOdometerKm else 0.0
        val safeNotes = notes.trim().take(240).ifEmpty { "تمت الصيانة وإعادة التعيين" }
        dao.upsertItem(
            item.copy(
                lastServiceKm = safeOdo,
                lastServiceDateMillis = now
            )
        )
        dao.insertHistory(
            ServiceHistoryEntity(
                itemId = item.id,
                itemTitleAr = item.titleAr,
                odometerKm = safeOdo,
                serviceDateMillis = now,
                notes = safeNotes
            )
        )
    }

    suspend fun updateInterval(item: MaintenanceItemEntity, newIntervalKm: Int) {
        dao.upsertItem(item.copy(intervalKm = newIntervalKm.coerceIn(500, 200_000)))
    }

    suspend fun addCustomReminder(
        titleAr: String,
        subtitleAr: String,
        intervalKm: Int,
        currentOdometerKm: Double
    ) {
        val safeTitle = titleAr.trim().take(80)
        if (safeTitle.isEmpty()) return
        val safeOdo = if (currentOdometerKm.isFinite() && currentOdometerKm >= 0.0) currentOdometerKm else 0.0
        val existingCount = dao.getAllItemsOnce().size
        val now = System.currentTimeMillis()
        val uniqueSuffix = UUID.randomUUID().toString().take(8)
        val entity = MaintenanceItemEntity(
            id = "custom_${now}_$uniqueSuffix",
            titleAr = safeTitle,
            subtitleAr = subtitleAr.trim().take(120).ifEmpty { "تذكير صيانة مخصص" },
            intervalKm = intervalKm.coerceIn(500, 200_000),
            lastServiceKm = safeOdo,
            lastServiceDateMillis = now,
            sortOrder = 10 + existingCount,
            isCustom = true
        )
        dao.upsertItem(entity)
    }

    suspend fun updateCustomReminder(
        item: MaintenanceItemEntity,
        newTitleAr: String,
        newSubtitleAr: String,
        newIntervalKm: Int
    ) {
        dao.upsertItem(
            item.copy(
                titleAr = newTitleAr.trim().take(80).ifEmpty { item.titleAr },
                subtitleAr = newSubtitleAr.trim().take(120).ifEmpty { "تذكير صيانة مخصص" },
                intervalKm = newIntervalKm.coerceIn(500, 200_000)
            )
        )
    }

    suspend fun deleteCustomReminder(id: String) {
        dao.deleteItemById(id)
    }
}
