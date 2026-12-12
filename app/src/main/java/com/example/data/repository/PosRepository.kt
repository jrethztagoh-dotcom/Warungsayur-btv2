package com.example.data.repository

import com.example.data.local.AuditLogEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.PosDao
import com.example.data.local.ProductEntity
import com.example.data.local.SaleEntity
import com.example.data.local.SnapshotEntity
import com.example.data.local.StoreSettingsEntity
import com.example.data.model.AuditLog
import com.example.data.model.BackupPeriodType
import com.example.data.model.BackupScope
import com.example.data.model.BackupSummary
import com.example.data.model.CartItem
import com.example.data.model.DefaultSeedData
import com.example.data.model.Expense
import com.example.data.model.PosFormatters
import com.example.data.model.Product
import com.example.data.model.Sale
import com.example.data.model.SnapshotEntry
import com.example.data.model.StoreSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToLong

class PosRepository(private val dao: PosDao) {

    val settingsFlow: Flow<StoreSettings> = dao.observeSettings().map { entity ->
        entity?.toModel() ?: StoreSettings()
    }

    val productsFlow: Flow<List<Product>> = dao.observeProducts().map { list ->
        list.map { it.toModel() }
    }

    val salesFlow: Flow<List<Sale>> = dao.observeSales().map { list ->
        list.map { it.toModel() }
    }

    val expensesFlow: Flow<List<Expense>> = dao.observeExpenses().map { list ->
        list.map { it.toModel() }
    }

    val auditLogsFlow: Flow<List<AuditLog>> = dao.observeAuditLogs().map { list ->
        list.map { it.toModel() }
    }

    val snapshotsFlow: Flow<List<SnapshotEntry>> = dao.observeSnapshots().map { list ->
        list.map { it.toModel() }
    }

    suspend fun initializeApp() {
        if (dao.getSettingsOnce() == null) {
            dao.upsertSettings(StoreSettings().toEntity())
        }
        if (dao.countProducts() == 0 && dao.getSalesOnce().isEmpty()) {
            dao.insertProducts(DefaultSeedData.products().map { it.toEntity() })
        }
        val currentSettings = dao.getSettingsOnce()?.toModel() ?: StoreSettings()
        if (currentSettings.autoBackupEnabled) {
            createOrUpdateSnapshots()
        }
    }

    suspend fun saveProduct(product: Product) {
        dao.upsertProduct(product.toEntity())
    }

    suspend fun restockProduct(productId: String, addQty: Double, newCostPrice: Long?) {
        val current = dao.getProductById(productId) ?: return
        val nextStock = kotlin.math.round((current.stock + addQty) * 10000.0) / 10000.0
        dao.upsertProduct(
            current.copy(
                stock = nextStock,
                costPrice = newCostPrice ?: current.costPrice
            )
        )
    }

    suspend fun deleteProductWithAudit(product: Product) {
        dao.deleteProductById(product.id)
        logAudit("HAPUS_PRODUK", "Menghapus barang \"${product.name}\"", 0L)
    }

    suspend fun completeCheckout(
        cartItems: List<CartItem>,
        cashReceived: Long,
        customerName: String
    ): Sale {
        val total = cartItems.sumOf { it.subtotal }
        val costTotal = cartItems.sumOf { it.costTotal }
        val receiptNo = "WS-" + System.currentTimeMillis().toString().takeLast(6)
        val sale = Sale(
            id = "sale_${System.currentTimeMillis()}_${(1000..9999).random()}",
            receiptNo = receiptNo,
            date = PosFormatters.todayIso(),
            time = PosFormatters.nowTimeStr(),
            customer = customerName.trim(),
            items = cartItems,
            total = total,
            costTotal = costTotal,
            cashReceived = cashReceived,
            change = cashReceived - total,
            status = "PAID",
            createdAt = System.currentTimeMillis()
        )
        val deductions = mutableMapOf<String, Double>()
        for (item in cartItems) {
            deductions[item.productId] = (deductions[item.productId] ?: 0.0) + item.qty
        }
        dao.completeCheckoutTransaction(sale.toEntity(), deductions)
        return sale
    }

    suspend fun voidSaleWithAudit(sale: Sale) {
        if (sale.status == "VOID") return
        val restores = mutableMapOf<String, Double>()
        for (item in sale.items) {
            restores[item.productId] = (restores[item.productId] ?: 0.0) + item.qty
        }
        val audit = AuditLog(
            id = "aud_${System.currentTimeMillis()}_${(100..999).random()}",
            date = PosFormatters.todayIso(),
            time = PosFormatters.nowTimeStr(),
            action = "BATAL_STRUK",
            detail = "Membatalkan struk ${sale.receiptNo} & mengembalikan stok",
            amount = sale.total
        )
        dao.voidSaleTransaction(sale.toEntity(), restores, audit.toEntity())
    }

    suspend fun addExpense(title: String, amount: Long, category: String, date: String) {
        val expense = Expense(
            id = "exp_${System.currentTimeMillis()}_${(100..999).random()}",
            title = title.trim(),
            amount = amount,
            category = category,
            date = date,
            createdAt = System.currentTimeMillis()
        )
        dao.upsertExpense(expense.toEntity())
    }

    suspend fun updateExpenseWithAudit(oldExpense: Expense, newTitle: String, newAmount: Long) {
        val updated = oldExpense.copy(title = newTitle.trim(), amount = newAmount)
        dao.upsertExpense(updated.toEntity())
        logAudit(
            "EDIT_PENGELUARAN",
            "Mengubah \"${oldExpense.title}\" (${PosFormatters.formatIdr(oldExpense.amount)}) menjadi \"${updated.title}\" (${PosFormatters.formatIdr(updated.amount)})",
            updated.amount
        )
    }

    suspend fun deleteExpenseWithAudit(expense: Expense) {
        dao.deleteExpenseById(expense.id)
        logAudit(
            "HAPUS_PENGELUARAN",
            "Menghapus pengeluaran \"${expense.title}\" (${expense.date})",
            expense.amount
        )
    }

    suspend fun clearAuditLogs() {
        dao.clearAuditLogs()
    }

    suspend fun logAudit(action: String, detail: String, amount: Long) {
        val log = AuditLog(
            id = "aud_${System.currentTimeMillis()}_${(100..999).random()}",
            date = PosFormatters.todayIso(),
            time = PosFormatters.nowTimeStr(),
            action = action,
            detail = detail,
            amount = amount,
            createdAt = System.currentTimeMillis()
        )
        dao.insertAuditLog(log.toEntity())
    }

    suspend fun updateStoreSettings(newSettings: StoreSettings, pinChanged: Boolean) {
        dao.upsertSettings(newSettings.toEntity())
        if (pinChanged) {
            logAudit("UBAH_PIN", "PIN Admin diperbarui oleh pemilik toko", 0L)
        }
    }

    suspend fun createOrUpdateSnapshots() {
        val settings = dao.getSettingsOnce()?.toModel() ?: StoreSettings()
        val products = dao.getProductsOnce().map { it.toModel() }
        val sales = dao.getSalesOnce().map { it.toModel() }
        val expenses = dao.getExpensesOnce().map { it.toModel() }

        val tDate = PosFormatters.todayIso()
        val tMonth = PosFormatters.monthIso()
        val savedAt = "$tDate ${PosFormatters.nowTimeStr()}"

        val payload = JSONObject().apply {
            put("store", settingsToJson(settings))
            put("products", productsToJson(products))
            put("sales", salesToJson(sales))
            put("expenses", expensesToJson(expenses))
        }.toString()

        val now = System.currentTimeMillis()
        dao.upsertSnapshot(
            SnapshotEntity(
                id = "daily:$tDate",
                kind = "daily",
                periodKey = tDate,
                savedAt = savedAt,
                payloadJson = payload,
                createdAt = now
            )
        )
        dao.upsertSnapshot(
            SnapshotEntity(
                id = "monthly:$tMonth",
                kind = "monthly",
                periodKey = tMonth,
                savedAt = savedAt,
                payloadJson = payload,
                createdAt = now
            )
        )

        val dailyList = dao.getSnapshotsByKind("daily")
        if (dailyList.size > 14) {
            dailyList.drop(14).forEach { dao.deleteSnapshotById(it.id) }
        }
        val monthlyList = dao.getSnapshotsByKind("monthly")
        if (monthlyList.size > 12) {
            monthlyList.drop(12).forEach { dao.deleteSnapshotById(it.id) }
        }
    }

    suspend fun restoreFromSnapshot(snapshot: SnapshotEntry): Boolean {
        return try {
            val root = JSONObject(snapshot.payloadJson)
            val currentSettings = dao.getSettingsOnce()?.toModel() ?: StoreSettings()
            val settings = parseSettingsJson(root.optJSONObject("store"), currentSettings)
            val products = parseProductsJson(root.optJSONArray("products"))
            val sales = parseSalesJson(root.optJSONArray("sales"))
            val expenses = parseExpensesJson(root.optJSONArray("expenses"))

            dao.replaceCoreData(
                settings = settings.toEntity(),
                products = products.map { it.toEntity() },
                sales = sales.map { it.toEntity() },
                expenses = expenses.map { it.toEntity() }
            )
            logAudit(
                "PULIHKAN_SNAPSHOT",
                "Memulihkan data dari snapshot ${snapshot.kind} ${snapshot.periodKey}",
                0L
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun factoryReset(keepPin: String) {
        val currentSettings = dao.getSettingsOnce()?.toModel() ?: StoreSettings()
        val resetSettings = StoreSettings(pin = keepPin.ifBlank { currentSettings.pin })
        dao.replaceCoreData(
            settings = resetSettings.toEntity(),
            products = DefaultSeedData.products().map { it.toEntity() },
            sales = emptyList(),
            expenses = emptyList(),
            auditLogs = emptyList(),
            snapshots = emptyList()
        )
        createOrUpdateSnapshots()
    }

    fun buildBackupScope(
        type: BackupPeriodType,
        anchorDate: String,
        anchorMonth: String,
        sales: List<Sale>,
        expenses: List<Expense>
    ): BackupScope {
        val (label, start, end) = when (type) {
            BackupPeriodType.DAILY -> {
                val d = anchorDate.ifBlank { PosFormatters.todayIso() }
                Triple("Harian ($d)", d, d)
            }
            BackupPeriodType.WEEKLY -> {
                val endD = anchorDate.ifBlank { PosFormatters.todayIso() }
                val startD = PosFormatters.shiftDateIso(endD, -6)
                Triple("Mingguan ($startD s.d. $endD)", startD, endD)
            }
            BackupPeriodType.MONTHLY -> {
                val m = anchorMonth.ifBlank { PosFormatters.monthIso() }
                Triple("Bulanan ($m)", "$m-01", "$m-31")
            }
        }

        val scopedSales = sales.filter { it.date in start..end }
        val validSales = scopedSales.filter { it.status != "VOID" }
        val scopedExpenses = expenses.filter { it.date in start..end }

        val omzet = validSales.sumOf { it.total }
        val modal = validSales.sumOf { it.costTotal }
        val expenseSum = scopedExpenses.sumOf { it.amount }
        val netProfit = omzet - modal - expenseSum

        return BackupScope(
            type = type,
            label = label,
            start = start,
            end = end,
            summary = BackupSummary(
                omzet = omzet,
                modal = modal,
                expense = expenseSum,
                netProfit = netProfit,
                totalTransactions = validSales.size
            ),
            sales = scopedSales,
            expenses = scopedExpenses
        )
    }

    suspend fun buildFullJsonBackup(scope: BackupScope): String {
        val settings = dao.getSettingsOnce()?.toModel() ?: StoreSettings()
        val products = dao.getProductsOnce().map { it.toModel() }
        val sales = dao.getSalesOnce().map { it.toModel() }
        val expenses = dao.getExpensesOnce().map { it.toModel() }
        val auditLogs = dao.getAuditLogsOnce().map { it.toModel() }
        val snapshots = dao.getSnapshotsByKind("daily") + dao.getSnapshotsByKind("monthly")

        val scopeJson = JSONObject().apply {
            put("type", scope.type.name.lowercase())
            put("label", scope.label)
            put("start", scope.start)
            put("end", scope.end)
            put("summary", JSONObject().apply {
                put("omzet", scope.summary.omzet)
                put("modal", scope.summary.modal)
                put("expense", scope.summary.expense)
                put("netProfit", scope.summary.netProfit)
                put("totalTransactions", scope.summary.totalTransactions)
            })
            put("sales", salesToJson(scope.sales))
            put("expenses", expensesToJson(scope.expenses))
        }

        val fullStateJson = JSONObject().apply {
            put("store", settingsToJson(settings))
            put("products", productsToJson(products))
            put("sales", salesToJson(sales))
            put("expenses", expensesToJson(expenses))
            put("auditLogs", auditLogsToJson(auditLogs))
            put("snapshots", JSONObject().apply {
                put("daily", JSONArray().apply {
                    snapshots.filter { it.kind == "daily" }.forEach {
                        put(JSONObject().apply {
                            put("key", it.periodKey)
                            put("savedAt", it.savedAt)
                            put("data", JSONObject(it.payloadJson))
                        })
                    }
                })
                put("monthly", JSONArray().apply {
                    snapshots.filter { it.kind == "monthly" }.forEach {
                        put(JSONObject().apply {
                            put("key", it.periodKey)
                            put("savedAt", it.savedAt)
                            put("data", JSONObject(it.payloadJson))
                        })
                    }
                })
            })
        }

        return JSONObject().apply {
            put("app", "WarungSayur POS")
            put("exportedAt", "${PosFormatters.todayIso()}T${PosFormatters.nowTimeStr()}")
            put("scope", scopeJson)
            put("fullState", fullStateJson)
        }.toString(2)
    }

    suspend fun restoreFromJsonString(jsonString: String): Result<Unit> {
        return try {
            val root = JSONObject(jsonString)
            val incoming = root.optJSONObject("fullState")
                ?: root.optJSONObject("data")
                ?: root
            val productsArr = incoming.optJSONArray("products")
                ?: return Result.failure(IllegalArgumentException("Format file JSON tidak dikenali"))

            val currentSettings = dao.getSettingsOnce()?.toModel() ?: StoreSettings()
            val settings = parseSettingsJson(incoming.optJSONObject("store"), currentSettings)
            val products = parseProductsJson(productsArr)
            val sales = parseSalesJson(incoming.optJSONArray("sales"))
            val expenses = parseExpensesJson(incoming.optJSONArray("expenses"))
            val auditLogs = parseAuditLogsJson(incoming.optJSONArray("auditLogs"))

            val snapshotsObj = incoming.optJSONObject("snapshots")
            val snapshots = if (snapshotsObj != null) {
                parseSnapshotsJson(snapshotsObj.optJSONArray("daily"), "daily") +
                    parseSnapshotsJson(snapshotsObj.optJSONArray("monthly"), "monthly")
            } else {
                null
            }

            dao.replaceCoreData(
                settings = settings.toEntity(),
                products = products.map { it.toEntity() },
                sales = sales.map { it.toEntity() },
                expenses = expenses.map { it.toEntity() },
                auditLogs = auditLogs?.map { it.toEntity() },
                snapshots = snapshots
            )
            logAudit("PULIHKAN_BACKUP", "Memulihkan data dari file backup JSON", 0L)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun buildCsvReport(scope: BackupScope): String {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine("Jenis,Tanggal,Waktu,Referensi,Keterangan,Status,Nominal_Rp")
        for (s in scope.sales) {
            val itemNames = s.items.joinToString("; ") {
                "${it.name} (${PosFormatters.formatQty(it.qty, it.unit)})"
            }
            sb.appendLine(
                listOf("Penjualan", s.date, s.time, s.receiptNo, itemNames, s.status, s.total.toString())
                    .joinToString(",") { csvEscape(it) }
            )
        }
        for (e in scope.expenses) {
            sb.appendLine(
                listOf("Pengeluaran", e.date, "-", e.id, "${e.title} [${e.category}]", "TERCATAT", (-abs(e.amount)).toString())
                    .joinToString(",") { csvEscape(it) }
            )
        }
        return sb.toString()
    }

    fun buildReadableBackupText(store: StoreSettings, scope: BackupScope): String {
        val lines = mutableListOf<String>()
        lines += "REKAP PEMBUKUAN ${scope.label.uppercase()}"
        lines += "Toko: ${store.name}"
        lines += "Tanggal Cetak: ${PosFormatters.todayIso()} ${PosFormatters.nowTimeStr()}"
        lines += "===================================="
        lines += "Omzet Penjualan : ${PosFormatters.formatIdr(scope.summary.omzet)}"
        lines += "Modal Barang    : ${PosFormatters.formatIdr(scope.summary.modal)}"
        lines += "Pengeluaran     : ${PosFormatters.formatIdr(scope.summary.expense)}"
        lines += "Laba Bersih     : ${PosFormatters.formatIdr(scope.summary.netProfit)}"
        lines += "Jumlah Struk    : ${scope.summary.totalTransactions}"
        lines += ""
        lines += "--- Rincian Pengeluaran (${scope.expenses.size}) ---"
        if (scope.expenses.isEmpty()) {
            lines += "Tidak ada pengeluaran."
        } else {
            scope.expenses.forEach {
                lines += "* [${it.date}] ${it.title} (${it.category}): ${PosFormatters.formatIdr(it.amount)}"
            }
        }
        lines += ""
        lines += "--- Rincian Penjualan (${scope.sales.size}) ---"
        if (scope.sales.isEmpty()) {
            lines += "Tidak ada transaksi."
        } else {
            scope.sales.forEach {
                lines += "* [${it.date} ${it.time}] ${it.receiptNo} (${it.status}): ${PosFormatters.formatIdr(it.total)}"
            }
        }
        return lines.joinToString("\n")
    }

    fun buildReceiptText(store: StoreSettings, sale: Sale): String {
        val lines = mutableListOf<String>()
        lines += store.name.ifBlank { "WarungSayur POS" }.uppercase()
        if (store.phone.isNotBlank()) lines += "HP/WA: ${store.phone}"
        if (store.address.isNotBlank()) lines += store.address
        lines += "--------------------------------"
        lines += "No     : ${sale.receiptNo}"
        lines += "Tanggal: ${sale.date} ${sale.time}"
        if (sale.customer.isNotBlank()) lines += "Pembeli: ${sale.customer}"
        if (sale.status == "VOID") lines += "STATUS : DIBATALKAN"
        lines += "--------------------------------"
        for (it in sale.items) {
            lines += it.name
            lines += "  ${PosFormatters.formatQty(it.qty, it.unit)} x ${PosFormatters.formatIdr(it.unitPrice)} = ${PosFormatters.formatIdr(it.subtotal)}"
        }
        lines += "--------------------------------"
        lines += "TOTAL   : ${PosFormatters.formatIdr(sale.total)}"
        lines += "BAYAR   : ${PosFormatters.formatIdr(sale.cashReceived)}"
        lines += "KEMBALI : ${PosFormatters.formatIdr(sale.change)}"
        lines += "--------------------------------"
        lines += "Terima kasih sudah berbelanja!"
        return lines.joinToString("\n")
    }

    private fun csvEscape(value: String): String = "\"${value.replace("\"", "\"\"")}\""

    // Mappers & JSON helpers
    private fun StoreSettingsEntity.toModel() = StoreSettings(
        name = name,
        phone = phone,
        address = address,
        pin = pin,
        backupEmail = backupEmail,
        autoBackupEnabled = autoBackupEnabled
    )

    private fun StoreSettings.toEntity() = StoreSettingsEntity(
        id = 1,
        name = name,
        phone = phone,
        address = address,
        pin = pin,
        backupEmail = backupEmail,
        autoBackupEnabled = autoBackupEnabled
    )

    private fun ProductEntity.toModel() = Product(
        id = id,
        name = name,
        category = category,
        unit = unit,
        costPrice = costPrice,
        sellPrice = sellPrice,
        stock = stock,
        createdAt = createdAt
    )

    private fun Product.toEntity() = ProductEntity(
        id = id,
        name = name,
        category = category,
        unit = unit,
        costPrice = costPrice,
        sellPrice = sellPrice,
        stock = stock,
        createdAt = createdAt
    )

    private fun SaleEntity.toModel(): Sale {
        val items = mutableListOf<CartItem>()
        try {
            val arr = JSONArray(itemsJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                items += CartItem(
                    productId = obj.optString("productId"),
                    name = obj.optString("name"),
                    unit = obj.optString("unit"),
                    unitPrice = obj.optLong("unitPrice"),
                    costPrice = obj.optLong("costPrice"),
                    qty = obj.optDouble("qty"),
                    subtotal = obj.optLong("subtotal"),
                    costTotal = obj.optLong("costTotal")
                )
            }
        } catch (_: Exception) {
        }
        return Sale(
            id = id,
            receiptNo = receiptNo,
            date = date,
            time = time,
            customer = customer,
            items = items,
            total = total,
            costTotal = costTotal,
            cashReceived = cashReceived,
            change = change,
            status = status,
            createdAt = createdAt
        )
    }

    private fun Sale.toEntity(): SaleEntity {
        val arr = JSONArray()
        items.forEach { itObj ->
            arr.put(JSONObject().apply {
                put("productId", itObj.productId)
                put("name", itObj.name)
                put("unit", itObj.unit)
                put("unitPrice", itObj.unitPrice)
                put("costPrice", itObj.costPrice)
                put("qty", itObj.qty)
                put("subtotal", itObj.subtotal)
                put("costTotal", itObj.costTotal)
            })
        }
        return SaleEntity(
            id = id,
            receiptNo = receiptNo,
            date = date,
            time = time,
            customer = customer,
            itemsJson = arr.toString(),
            total = total,
            costTotal = costTotal,
            cashReceived = cashReceived,
            change = change,
            status = status,
            createdAt = createdAt
        )
    }

    private fun ExpenseEntity.toModel() = Expense(
        id = id,
        title = title,
        amount = amount,
        category = category,
        date = date,
        createdAt = createdAt
    )

    private fun Expense.toEntity() = ExpenseEntity(
        id = id,
        title = title,
        amount = amount,
        category = category,
        date = date,
        createdAt = createdAt
    )

    private fun AuditLogEntity.toModel() = AuditLog(
        id = id,
        date = date,
        time = time,
        action = action,
        detail = detail,
        amount = amount,
        createdAt = createdAt
    )

    private fun AuditLog.toEntity() = AuditLogEntity(
        id = id,
        date = date,
        time = time,
        action = action,
        detail = detail,
        amount = amount,
        createdAt = createdAt
    )

    private fun SnapshotEntity.toModel() = SnapshotEntry(
        id = id,
        kind = kind,
        periodKey = periodKey,
        savedAt = savedAt,
        payloadJson = payloadJson,
        createdAt = createdAt
    )

    private fun settingsToJson(s: StoreSettings) = JSONObject().apply {
        put("name", s.name)
        put("phone", s.phone)
        put("address", s.address)
        put("pin", s.pin)
        put("backupEmail", s.backupEmail)
        put("autoBackupEnabled", s.autoBackupEnabled)
    }

    private fun productsToJson(list: List<Product>) = JSONArray().apply {
        list.forEach { p ->
            put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("category", p.category)
                put("unit", p.unit)
                put("costPrice", p.costPrice)
                put("sellPrice", p.sellPrice)
                put("stock", p.stock)
            })
        }
    }

    private fun salesToJson(list: List<Sale>) = JSONArray().apply {
        list.forEach { s ->
            put(JSONObject().apply {
                put("id", s.id)
                put("receiptNo", s.receiptNo)
                put("date", s.date)
                put("time", s.time)
                put("customer", s.customer)
                put("total", s.total)
                put("costTotal", s.costTotal)
                put("cashReceived", s.cashReceived)
                put("change", s.change)
                put("status", s.status)
                put("items", JSONArray().apply {
                    s.items.forEach { itObj ->
                        put(JSONObject().apply {
                            put("productId", itObj.productId)
                            put("name", itObj.name)
                            put("unit", itObj.unit)
                            put("unitPrice", itObj.unitPrice)
                            put("costPrice", itObj.costPrice)
                            put("qty", itObj.qty)
                            put("subtotal", itObj.subtotal)
                            put("costTotal", itObj.costTotal)
                        })
                    }
                })
            })
        }
    }

    private fun expensesToJson(list: List<Expense>) = JSONArray().apply {
        list.forEach { e ->
            put(JSONObject().apply {
                put("id", e.id)
                put("title", e.title)
                put("amount", e.amount)
                put("category", e.category)
                put("date", e.date)
            })
        }
    }

    private fun auditLogsToJson(list: List<AuditLog>) = JSONArray().apply {
        list.forEach { l ->
            put(JSONObject().apply {
                put("id", l.id)
                put("date", l.date)
                put("time", l.time)
                put("action", l.action)
                put("detail", l.detail)
                put("amount", l.amount)
            })
        }
    }

    private fun parseSettingsJson(obj: JSONObject?, fallback: StoreSettings): StoreSettings {
        if (obj == null) return fallback
        return StoreSettings(
            name = obj.optString("name", fallback.name).ifBlank { fallback.name },
            phone = obj.optString("phone", fallback.phone),
            address = obj.optString("address", fallback.address),
            pin = obj.optString("pin", fallback.pin).ifBlank { fallback.pin },
            backupEmail = obj.optString("backupEmail", fallback.backupEmail),
            autoBackupEnabled = obj.optBoolean("autoBackupEnabled", fallback.autoBackupEnabled)
        )
    }

    private fun parseProductsJson(arr: JSONArray?): List<Product> {
        if (arr == null) return emptyList()
        val now = System.currentTimeMillis()
        val out = mutableListOf<Product>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name").trim()
            if (name.isEmpty()) continue
            out += Product(
                id = o.optString("id").ifBlank { "p_${now}_$i" },
                name = name,
                category = o.optString("category", "Sayur"),
                unit = o.optString("unit", "kg"),
                costPrice = o.optDouble("costPrice", 0.0).roundToLong(),
                sellPrice = o.optDouble("sellPrice", 1000.0).roundToLong(),
                stock = o.optDouble("stock", 0.0),
                createdAt = now - i
            )
        }
        return out
    }

    private fun parseSalesJson(arr: JSONArray?): List<Sale> {
        if (arr == null) return emptyList()
        val now = System.currentTimeMillis()
        val out = mutableListOf<Sale>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val itemsArr = o.optJSONArray("items")
            val items = mutableListOf<CartItem>()
            if (itemsArr != null) {
                for (j in 0 until itemsArr.length()) {
                    val io = itemsArr.optJSONObject(j) ?: continue
                    items += CartItem(
                        productId = io.optString("productId"),
                        name = io.optString("name"),
                        unit = io.optString("unit", "pcs"),
                        unitPrice = io.optDouble("unitPrice", 0.0).roundToLong(),
                        costPrice = io.optDouble("costPrice", 0.0).roundToLong(),
                        qty = io.optDouble("qty", 1.0),
                        subtotal = io.optDouble("subtotal", 0.0).roundToLong(),
                        costTotal = io.optDouble("costTotal", 0.0).roundToLong()
                    )
                }
            }
            out += Sale(
                id = o.optString("id").ifBlank { "sale_${now}_$i" },
                receiptNo = o.optString("receiptNo", "WS-000000"),
                date = o.optString("date", PosFormatters.todayIso()),
                time = o.optString("time", "00:00:00"),
                customer = o.optString("customer", ""),
                items = items,
                total = o.optDouble("total", 0.0).roundToLong(),
                costTotal = o.optDouble("costTotal", 0.0).roundToLong(),
                cashReceived = o.optDouble("cashReceived", 0.0).roundToLong(),
                change = o.optDouble("change", 0.0).roundToLong(),
                status = o.optString("status", "PAID"),
                createdAt = now - i
            )
        }
        return out
    }

    private fun parseExpensesJson(arr: JSONArray?): List<Expense> {
        if (arr == null) return emptyList()
        val now = System.currentTimeMillis()
        val out = mutableListOf<Expense>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val title = o.optString("title").trim()
            if (title.isEmpty()) continue
            out += Expense(
                id = o.optString("id").ifBlank { "exp_${now}_$i" },
                title = title,
                amount = o.optDouble("amount", 0.0).roundToLong(),
                category = o.optString("category", "Operasional"),
                date = o.optString("date", PosFormatters.todayIso()),
                createdAt = now - i
            )
        }
        return out
    }

    private fun parseAuditLogsJson(arr: JSONArray?): List<AuditLog>? {
        if (arr == null) return null
        val now = System.currentTimeMillis()
        val out = mutableListOf<AuditLog>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out += AuditLog(
                id = o.optString("id").ifBlank { "aud_${now}_$i" },
                date = o.optString("date", PosFormatters.todayIso()),
                time = o.optString("time", "00:00:00"),
                action = o.optString("action", "INFO"),
                detail = o.optString("detail", ""),
                amount = o.optDouble("amount", 0.0).roundToLong(),
                createdAt = now - i
            )
        }
        return out
    }

    private fun parseSnapshotsJson(arr: JSONArray?, kind: String): List<SnapshotEntity> {
        if (arr == null) return emptyList()
        val now = System.currentTimeMillis()
        val out = mutableListOf<SnapshotEntity>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val key = o.optString("key").trim()
            val dataObj = o.optJSONObject("data") ?: continue
            if (key.isEmpty()) continue
            out += SnapshotEntity(
                id = "$kind:$key",
                kind = kind,
                periodKey = key,
                savedAt = o.optString("savedAt", key),
                payloadJson = dataObj.toString(),
                createdAt = now - i
            )
        }
        return out
    }
}
