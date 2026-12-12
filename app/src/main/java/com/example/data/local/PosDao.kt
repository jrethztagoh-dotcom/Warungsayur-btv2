package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PosDao {

    // Store Settings
    @Query("SELECT * FROM store_settings WHERE id = 1")
    fun observeSettings(): Flow<StoreSettingsEntity?>

    @Query("SELECT * FROM store_settings WHERE id = 1")
    suspend fun getSettingsOnce(): StoreSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: StoreSettingsEntity)

    // Products
    @Query("SELECT * FROM products ORDER BY createdAt DESC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY createdAt DESC")
    suspend fun getProductsOnce(): List<ProductEntity>

    @Query("SELECT COUNT(*) FROM products")
    suspend fun countProducts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: String)

    @Query("DELETE FROM products")
    suspend fun deleteAllProducts()

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: String): ProductEntity?

    // Sales
    @Query("SELECT * FROM sales ORDER BY createdAt DESC")
    fun observeSales(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales ORDER BY createdAt DESC")
    suspend fun getSalesOnce(): List<SaleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: SaleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSales(sales: List<SaleEntity>)

    @Update
    suspend fun updateSale(sale: SaleEntity)

    @Query("DELETE FROM sales")
    suspend fun deleteAllSales()

    // Expenses
    @Query("SELECT * FROM expenses ORDER BY date DESC, createdAt DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY date DESC, createdAt DESC")
    suspend fun getExpensesOnce(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ExpenseEntity>)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: String)

    @Query("DELETE FROM expenses")
    suspend fun deleteAllExpenses()

    // Audit Logs
    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT 200")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT 200")
    suspend fun getAuditLogsOnce(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(logs: List<AuditLogEntity>)

    @Query("DELETE FROM audit_logs")
    suspend fun clearAuditLogs()

    // Snapshots
    @Query("SELECT * FROM snapshots ORDER BY periodKey DESC")
    fun observeSnapshots(): Flow<List<SnapshotEntity>>

    @Query("SELECT * FROM snapshots WHERE kind = :kind ORDER BY periodKey DESC")
    suspend fun getSnapshotsByKind(kind: String): List<SnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: SnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshots(snapshots: List<SnapshotEntity>)

    @Query("DELETE FROM snapshots WHERE id = :id")
    suspend fun deleteSnapshotById(id: String)

    @Query("DELETE FROM snapshots")
    suspend fun deleteAllSnapshots()

    @Transaction
    suspend fun completeCheckoutTransaction(
        sale: SaleEntity,
        stockDeductions: Map<String, Double>
    ) {
        for ((productId, qty) in stockDeductions) {
            val product = getProductById(productId) ?: continue
            val nextStock = kotlin.math.max(0.0, kotlin.math.round((product.stock - qty) * 10000.0) / 10000.0)
            upsertProduct(product.copy(stock = nextStock))
        }
        insertSale(sale)
    }

    @Transaction
    suspend fun voidSaleTransaction(
        sale: SaleEntity,
        stockRestores: Map<String, Double>,
        auditLog: AuditLogEntity
    ) {
        updateSale(sale.copy(status = "VOID"))
        for ((productId, qty) in stockRestores) {
            val product = getProductById(productId) ?: continue
            val nextStock = kotlin.math.round((product.stock + qty) * 10000.0) / 10000.0
            upsertProduct(product.copy(stock = nextStock))
        }
        insertAuditLog(auditLog)
    }

    @Transaction
    suspend fun replaceCoreData(
        settings: StoreSettingsEntity,
        products: List<ProductEntity>,
        sales: List<SaleEntity>,
        expenses: List<ExpenseEntity>,
        auditLogs: List<AuditLogEntity>? = null,
        snapshots: List<SnapshotEntity>? = null
    ) {
        upsertSettings(settings)
        deleteAllProducts()
        insertProducts(products)
        deleteAllSales()
        insertSales(sales)
        deleteAllExpenses()
        insertExpenses(expenses)
        if (auditLogs != null) {
            clearAuditLogs()
            insertAuditLogs(auditLogs)
        }
        if (snapshots != null) {
            deleteAllSnapshots()
            insertSnapshots(snapshots)
        }
    }
}
