package com.example.data.local

data class MaintenanceItemEntity(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val intervalKm: Int,
    val lastServiceKm: Double,
    val lastServiceDateMillis: Long,
    val sortOrder: Int,
    val isCustom: Boolean = false
)

data class ServiceHistoryEntity(
    val id: Long = 0,
    val itemId: String,
    val itemTitleAr: String,
    val odometerKm: Double,
    val serviceDateMillis: Long,
    val notes: String
)
