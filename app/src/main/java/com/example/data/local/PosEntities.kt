package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "store_settings")
data class StoreSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val phone: String,
    val address: String,
    val pin: String,
    val backupEmail: String,
    val autoBackupEnabled: Boolean
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val unit: String,
    val costPrice: Long,
    val sellPrice: Long,
    val stock: Double,
    val createdAt: Long
)

@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey val id: String,
    val receiptNo: String,
    val date: String,
    val time: String,
    val customer: String,
    val itemsJson: String,
    val total: Long,
    val costTotal: Long,
    val cashReceived: Long,
    val change: Long,
    val status: String,
    val createdAt: Long
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Long,
    val category: String,
    val date: String,
    val createdAt: Long
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val date: String,
    val time: String,
    val action: String,
    val detail: String,
    val amount: Long,
    val createdAt: Long
)

@Entity(tableName = "snapshots")
data class SnapshotEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val periodKey: String,
    val savedAt: String,
    val payloadJson: String,
    val createdAt: Long
)
