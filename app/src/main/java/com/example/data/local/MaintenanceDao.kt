package com.example.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext

class MaintenanceDao(
    private val dbHelper: SQLiteOpenHelper,
    private val writeLock: Any
) {
    private val itemsFlow = MutableStateFlow<List<MaintenanceItemEntity>?>(null)
    private val historyFlow = MutableStateFlow<List<ServiceHistoryEntity>?>(null)

    fun observeMaintenanceItems(): Flow<List<MaintenanceItemEntity>> =
        itemsFlow
            .onStart {
                if (itemsFlow.value == null) {
                    refreshItems()
                }
            }
            .filterNotNull()

    suspend fun getAllItemsOnce(): List<MaintenanceItemEntity> = withContext(Dispatchers.IO) {
        queryAllItems()
    }

    suspend fun upsertItem(item: MaintenanceItemEntity) {
        withContext(Dispatchers.IO) {
            synchronized(writeLock) {
                val db = dbHelper.writableDatabase
                db.insertWithOnConflict(
                    "maintenance_items",
                    null,
                    item.toContentValues(),
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
        }
        refreshItems()
    }

    suspend fun upsertAll(items: List<MaintenanceItemEntity>) {
        withContext(Dispatchers.IO) {
            synchronized(writeLock) {
                val db = dbHelper.writableDatabase
                db.beginTransaction()
                try {
                    for (item in items) {
                        db.insertWithOnConflict(
                            "maintenance_items",
                            null,
                            item.toContentValues(),
                            SQLiteDatabase.CONFLICT_REPLACE
                        )
                    }
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
        }
        refreshItems()
    }

    suspend fun deleteItemById(id: String) {
        withContext(Dispatchers.IO) {
            synchronized(writeLock) {
                val db = dbHelper.writableDatabase
                db.delete("maintenance_items", "id = ?", arrayOf(id))
            }
        }
        refreshItems()
    }

    fun observeServiceHistory(): Flow<List<ServiceHistoryEntity>> =
        historyFlow
            .onStart {
                if (historyFlow.value == null) {
                    refreshHistory()
                }
            }
            .filterNotNull()

    suspend fun insertHistory(entry: ServiceHistoryEntity) {
        withContext(Dispatchers.IO) {
            synchronized(writeLock) {
                val db = dbHelper.writableDatabase
                val values = ContentValues().apply {
                    put("itemId", entry.itemId)
                    put("itemTitleAr", entry.itemTitleAr)
                    put("odometerKm", entry.odometerKm)
                    put("serviceDateMillis", entry.serviceDateMillis)
                    put("notes", entry.notes)
                }
                db.insert("service_history", null, values)
            }
        }
        refreshHistory()
    }

    private suspend fun refreshItems() {
        val loaded = withContext(Dispatchers.IO) { queryAllItems() }
        itemsFlow.value = loaded
    }

    private suspend fun refreshHistory() {
        val loaded = withContext(Dispatchers.IO) { queryRecentHistory() }
        historyFlow.value = loaded
    }

    private fun queryAllItems(): List<MaintenanceItemEntity> = synchronized(writeLock) {
        val db = dbHelper.readableDatabase
        val result = ArrayList<MaintenanceItemEntity>()
        db.rawQuery(
            "SELECT id, titleAr, subtitleAr, intervalKm, lastServiceKm, lastServiceDateMillis, sortOrder, isCustom " +
                "FROM maintenance_items ORDER BY sortOrder ASC, lastServiceDateMillis DESC",
            null
        ).use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow("id")
            val titleIdx = cursor.getColumnIndexOrThrow("titleAr")
            val subIdx = cursor.getColumnIndexOrThrow("subtitleAr")
            val intervalIdx = cursor.getColumnIndexOrThrow("intervalKm")
            val lastKmIdx = cursor.getColumnIndexOrThrow("lastServiceKm")
            val lastDateIdx = cursor.getColumnIndexOrThrow("lastServiceDateMillis")
            val sortIdx = cursor.getColumnIndexOrThrow("sortOrder")
            val customIdx = cursor.getColumnIndexOrThrow("isCustom")
            while (cursor.moveToNext()) {
                result.add(
                    MaintenanceItemEntity(
                        id = cursor.getString(idIdx),
                        titleAr = cursor.getString(titleIdx),
                        subtitleAr = cursor.getString(subIdx),
                        intervalKm = cursor.getInt(intervalIdx),
                        lastServiceKm = cursor.getDouble(lastKmIdx),
                        lastServiceDateMillis = cursor.getLong(lastDateIdx),
                        sortOrder = cursor.getInt(sortIdx),
                        isCustom = cursor.getInt(customIdx) != 0
                    )
                )
            }
        }
        result
    }

    private fun queryRecentHistory(): List<ServiceHistoryEntity> = synchronized(writeLock) {
        val db = dbHelper.readableDatabase
        val result = ArrayList<ServiceHistoryEntity>()
        db.rawQuery(
            "SELECT id, itemId, itemTitleAr, odometerKm, serviceDateMillis, notes " +
                "FROM service_history ORDER BY serviceDateMillis DESC LIMIT 30",
            null
        ).use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow("id")
            val itemIdIdx = cursor.getColumnIndexOrThrow("itemId")
            val itemTitleIdx = cursor.getColumnIndexOrThrow("itemTitleAr")
            val odoIdx = cursor.getColumnIndexOrThrow("odometerKm")
            val dateIdx = cursor.getColumnIndexOrThrow("serviceDateMillis")
            val notesIdx = cursor.getColumnIndexOrThrow("notes")
            while (cursor.moveToNext()) {
                result.add(
                    ServiceHistoryEntity(
                        id = cursor.getLong(idIdx),
                        itemId = cursor.getString(itemIdIdx),
                        itemTitleAr = cursor.getString(itemTitleIdx),
                        odometerKm = cursor.getDouble(odoIdx),
                        serviceDateMillis = cursor.getLong(dateIdx),
                        notes = cursor.getString(notesIdx)
                    )
                )
            }
        }
        result
    }

    private fun MaintenanceItemEntity.toContentValues(): ContentValues = ContentValues().apply {
        put("id", id)
        put("titleAr", titleAr)
        put("subtitleAr", subtitleAr)
        put("intervalKm", intervalKm)
        put("lastServiceKm", lastServiceKm)
        put("lastServiceDateMillis", lastServiceDateMillis)
        put("sortOrder", sortOrder)
        put("isCustom", if (isCustom) 1 else 0)
    }
}
