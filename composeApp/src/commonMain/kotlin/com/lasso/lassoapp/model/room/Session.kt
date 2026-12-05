package com.lasso.lassoapp.model.room

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val partnerId: Int,
    val employeeId: Int,
    val partnerName: String,
    val employeeName: String,
    val employeeRole: String,
    @ColumnInfo(defaultValue = "''") val token: String,
    @ColumnInfo(defaultValue = "0") val canSeeSales: Boolean = false,
    @ColumnInfo(defaultValue = "0") val canViewFullCalendar: Boolean = false,
    @ColumnInfo(defaultValue = "0") val allowOverlappingAppointments: Boolean = false,
) {
    val accessKey: List<Any>
        get() = listOf(partnerId, employeeId, employeeRole, canSeeSales, canViewFullCalendar, allowOverlappingAppointments)

    val canViewSales: Boolean
        get() = isAdmin || canSeeSales

    val canManageFullCalendar: Boolean
        get() = isAdmin || canViewFullCalendar

    val isAdmin: Boolean
        get() = employeeRole.lowercase() == "administrador"
}
