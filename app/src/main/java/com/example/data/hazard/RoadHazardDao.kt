package com.example.data.hazard

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.example.data.local.AppDatabase
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class RoadHazardDao(
    private val dbHelper: AppDatabase,
    private val writeLock: Any
) {
    private val hazardsFlow = MutableStateFlow<List<RoadHazardEntity>>(emptyList())

    @Volatile
    private var initialized = false

    fun observeAll(): Flow<List<RoadHazardEntity>> = hazardsFlow.asStateFlow()

    suspend fun loadInitial() {
        val items = withContext(Dispatchers.IO) { readAllSync() }
        hazardsFlow.value = items
        initialized = true
    }

    suspend fun getAllOnce(): List<RoadHazardEntity> = withContext(Dispatchers.IO) {
        val items = readAllSync()
        if (!initialized) {
            hazardsFlow.value = items
            initialized = true
        }
        items
    }

    suspend fun upsert(entity: RoadHazardEntity) = withContext(Dispatchers.IO) {
        synchronized(writeLock) {
            val db = dbHelper.writableDatabase
            val values = ContentValues().apply {
                put("id", entity.id)
                put("typeId", entity.typeId)
                put("titleAr", entity.titleAr)
                put("latitude", entity.latitude)
                put("longitude", entity.longitude)
                if (entity.headingDeg != null && entity.headingDeg.isFinite()) {
                    put("headingDeg", entity.headingDeg.toDouble())
                } else {
                    putNull("headingDeg")
                }
                put("bothDirections", if (entity.bothDirections) 1 else 0)
                if (entity.radarSpeedLimitKmh != null) {
                    put("radarSpeedLimitKmh", entity.radarSpeedLimitKmh)
                } else {
                    putNull("radarSpeedLimitKmh")
                }
                put("createdAtMillis", entity.createdAtMillis)
                put("hitCount", entity.hitCount)
            }
            db.insertWithOnConflict("road_hazards", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            hazardsFlow.value = readAllSync()
        }
    }

    suspend fun upsertAll(entities: List<RoadHazardEntity>) = withContext(Dispatchers.IO) {
        if (entities.isEmpty()) return@withContext
        synchronized(writeLock) {
            val db = dbHelper.writableDatabase
            db.beginTransaction()
            try {
                entities.forEach { entity ->
                    val values = ContentValues().apply {
                        put("id", entity.id)
                        put("typeId", entity.typeId)
                        put("titleAr", entity.titleAr)
                        put("latitude", entity.latitude)
                        put("longitude", entity.longitude)
                        if (entity.headingDeg != null && entity.headingDeg.isFinite()) {
                            put("headingDeg", entity.headingDeg.toDouble())
                        } else {
                            putNull("headingDeg")
                        }
                        put("bothDirections", if (entity.bothDirections) 1 else 0)
                        if (entity.radarSpeedLimitKmh != null) {
                            put("radarSpeedLimitKmh", entity.radarSpeedLimitKmh)
                        } else {
                            putNull("radarSpeedLimitKmh")
                        }
                        put("createdAtMillis", entity.createdAtMillis)
                        put("hitCount", entity.hitCount)
                    }
                    db.insertWithOnConflict("road_hazards", null, values, SQLiteDatabase.CONFLICT_REPLACE)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            hazardsFlow.value = readAllSync()
        }
    }

    suspend fun incrementHitCount(id: String) = withContext(Dispatchers.IO) {
        synchronized(writeLock) {
            val db = dbHelper.writableDatabase
            db.execSQL(
                "UPDATE road_hazards SET hitCount = hitCount + 1 WHERE id = ?",
                arrayOf(id)
            )
            hazardsFlow.value = readAllSync()
        }
    }

    suspend fun deleteById(id: String) = withContext(Dispatchers.IO) {
        synchronized(writeLock) {
            val db = dbHelper.writableDatabase
            db.delete("road_hazards", "id = ?", arrayOf(id))
            hazardsFlow.value = readAllSync()
        }
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        synchronized(writeLock) {
            val db = dbHelper.writableDatabase
            db.delete("road_hazards", null, null)
            hazardsFlow.value = emptyList()
        }
    }

    private fun readAllSync(): List<RoadHazardEntity> {
        val db = dbHelper.readableDatabase
        val result = mutableListOf<RoadHazardEntity>()
        db.rawQuery(
            """
            SELECT id, typeId, titleAr, latitude, longitude, headingDeg, bothDirections,
                   radarSpeedLimitKmh, createdAtMillis, hitCount
            FROM road_hazards
            ORDER BY createdAtMillis DESC
            LIMIT 1000
            """.trimIndent(),
            null
        ).use { c ->
            while (c.moveToNext()) {
                val heading = if (c.isNull(5)) null else c.getDouble(5).toFloat()
                val radarLimit = if (c.isNull(7)) null else c.getInt(7)
                result += RoadHazardEntity(
                    id = c.getString(0),
                    typeId = c.getString(1),
                    titleAr = c.getString(2),
                    latitude = c.getDouble(3),
                    longitude = c.getDouble(4),
                    headingDeg = heading,
                    bothDirections = c.getInt(6) != 0,
                    radarSpeedLimitKmh = radarLimit,
                    createdAtMillis = c.getLong(8),
                    hitCount = c.getInt(9)
                )
            }
        }
        return result
    }
}

class RoadHazardRepository(private val dao: RoadHazardDao) {
    val hazards: Flow<List<RoadHazardEntity>> = dao.observeAll()

    suspend fun initialize() = dao.loadInitial()

    suspend fun addHazard(
        type: RoadHazardType,
        latitude: Double,
        longitude: Double,
        headingDeg: Float?,
        bothDirections: Boolean,
        titleAr: String = "",
        radarSpeedLimitKmh: Int? = null
    ): RoadHazardEntity? {
        if (!isValidCoordinate(latitude, longitude)) return null
        val safeHeading = headingDeg?.takeIf { it.isFinite() }?.let { ((it % 360f) + 360f) % 360f }
        val safeRadarLimit = if (type == RoadHazardType.RADAR) {
            radarSpeedLimitKmh?.coerceIn(30, 180)
        } else {
            null
        }
        val entity = RoadHazardEntity(
            id = "hz_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}",
            typeId = type.id,
            titleAr = titleAr.trim().take(80).ifEmpty { type.labelAr },
            latitude = latitude,
            longitude = longitude,
            headingDeg = safeHeading,
            bothDirections = bothDirections,
            radarSpeedLimitKmh = safeRadarLimit,
            createdAtMillis = System.currentTimeMillis(),
            hitCount = 0
        )
        dao.upsert(entity)
        return entity
    }

    suspend fun updateHazard(
        existing: RoadHazardEntity,
        newType: RoadHazardType,
        newTitleAr: String,
        bothDirections: Boolean,
        radarSpeedLimitKmh: Int?
    ) {
        val safeRadarLimit = if (newType == RoadHazardType.RADAR) {
            radarSpeedLimitKmh?.coerceIn(30, 180)
        } else {
            null
        }
        dao.upsert(
            existing.copy(
                typeId = newType.id,
                titleAr = newTitleAr.trim().take(80).ifEmpty { newType.labelAr },
                bothDirections = bothDirections,
                radarSpeedLimitKmh = safeRadarLimit
            )
        )
    }

    suspend fun recordPass(id: String) = dao.incrementHitCount(id)

    suspend fun deleteHazard(id: String) = dao.deleteById(id)

    suspend fun mergeImportedHazards(imported: List<RoadHazardEntity>): Int {
        if (imported.isEmpty()) return 0
        val existing = dao.getAllOnce()
        val toInsert = mutableListOf<RoadHazardEntity>()
        for (candidate in imported) {
            if (!isValidCoordinate(candidate.latitude, candidate.longitude)) continue
            val isDuplicate = existing.any { old ->
                old.typeId == candidate.typeId &&
                    RoadHazardEngine.distanceMeters(
                        old.latitude,
                        old.longitude,
                        candidate.latitude,
                        candidate.longitude
                    ) < 20.0
            } || toInsert.any { added ->
                added.typeId == candidate.typeId &&
                    RoadHazardEngine.distanceMeters(
                        added.latitude,
                        added.longitude,
                        candidate.latitude,
                        candidate.longitude
                    ) < 20.0
            }
            if (!isDuplicate) {
                toInsert += candidate
            }
        }
        if (toInsert.isNotEmpty()) {
            dao.upsertAll(toInsert)
        }
        return toInsert.size
    }

    companion object {
        fun isValidCoordinate(lat: Double, lon: Double): Boolean =
            lat.isFinite() && lon.isFinite() && lat in -90.0..90.0 && lon in -180.0..180.0 &&
                !(lat == 0.0 && lon == 0.0)
    }
}
