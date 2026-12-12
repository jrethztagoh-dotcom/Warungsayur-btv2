package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AuditLog
import com.example.data.model.BackupPeriodType
import com.example.data.model.BackupScope
import com.example.data.model.CartItem
import com.example.data.model.Expense
import com.example.data.model.FinancePeriod
import com.example.data.model.FinanceSubTab
import com.example.data.model.MainTab
import com.example.data.model.PosFormatters
import com.example.data.model.Product
import com.example.data.model.Sale
import com.example.data.model.SnapshotEntry
import com.example.data.model.StoreSettings
import com.example.data.repository.PosRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class PinActionType {
    DELETE_PRODUCT,
    DELETE_EXPENSE,
    EDIT_EXPENSE,
    VOID_SALE,
    CLEAR_AUDIT,
    RESTORE_SNAPSHOT,
    FACTORY_RESET
}

data class PinPromptState(
    val description: String,
    val contextLabel: String,
    val logAmount: Long,
    val actionType: PinActionType,
    val targetProduct: Product? = null,
    val targetExpense: Expense? = null,
    val targetSale: Sale? = null,
    val targetSnapshot: SnapshotEntry? = null,
    val errorAttemptCount: Int = 0,
    val errorMessage: String? = null
)

data class ProductDialogState(
    val editingProduct: Product? = null
)

data class PosUiState(
    val settings: StoreSettings = StoreSettings(),
    val products: List<Product> = emptyList(),
    val sales: List<Sale> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val auditLogs: List<AuditLog> = emptyList(),
    val snapshots: List<SnapshotEntry> = emptyList(),
    val activeTab: MainTab = MainTab.KASIR,
    val searchQuery: String = "",
    val selectedCategory: String = "Semua",
    val cart: List<CartItem> = emptyList(),
    val cashReceivedText: String = "",
    val customerName: String = "",
    val manageSearchQuery: String = "",
    val financePeriod: FinancePeriod = FinancePeriod.TODAY,
    val financeSubTab: FinanceSubTab = FinanceSubTab.EXPENSES,
    val backupPeriodType: BackupPeriodType = BackupPeriodType.DAILY,
    val backupAnchorDate: String = PosFormatters.todayIso(),
    val backupAnchorMonth: String = PosFormatters.monthIso(),
    val weightPickerProduct: Product? = null,
    val receiptModalText: String? = null,
    val productDialog: ProductDialogState? = null,
    val restockProduct: Product? = null,
    val pinPrompt: PinPromptState? = null,
    val expenseToEdit: Expense? = null,
    val isMobileCartSheetOpen: Boolean = false
) {
    val cartTotal: Long
        get() = cart.sumOf { it.subtotal }

    val cashReceivedAmount: Long
        get() = cashReceivedText.toLongOrNull() ?: 0L

    val changeAmount: Long
        get() = if (cashReceivedAmount >= cartTotal && cashReceivedAmount > 0L) cashReceivedAmount - cartTotal else 0L

    val latestDailySnapshotKey: String?
        get() = snapshots.firstOrNull { it.kind == "daily" }?.periodKey
}

sealed interface PosUiEvent {
    data class ShowMessage(val message: String) : PosUiEvent
}

class PosViewModel(
    private val repository: PosRepository
) : ViewModel() {

    private val _localState = MutableStateFlow(PosUiState())
    val uiState: StateFlow<PosUiState> = _localState.asStateFlow()

    private val _events = MutableSharedFlow<PosUiEvent>()
    val events: SharedFlow<PosUiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.initializeApp()
        }

        // Observe local Room state for offline-first reactivity
        viewModelScope.launch {
            combine(
                repository.settingsFlow,
                repository.productsFlow,
                repository.salesFlow,
                repository.expensesFlow,
                repository.auditLogsFlow,
                repository.snapshotsFlow
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                val settings = values[0] as StoreSettings
                @Suppress("UNCHECKED_CAST")
                val products = values[1] as List<Product>
                @Suppress("UNCHECKED_CAST")
                val sales = values[2] as List<Sale>
                @Suppress("UNCHECKED_CAST")
                val expenses = values[3] as List<Expense>
                @Suppress("UNCHECKED_CAST")
                val auditLogs = values[4] as List<AuditLog>
                @Suppress("UNCHECKED_CAST")
                val snapshots = values[5] as List<SnapshotEntry>
                DataBundle(settings, products, sales, expenses, auditLogs, snapshots)
            }.collect { data ->
                _localState.update { current ->
                    current.copy(
                        settings = data.settings,
                        products = data.products,
                        sales = data.sales,
                        expenses = data.expenses,
                        auditLogs = data.auditLogs,
                        snapshots = data.snapshots
                    )
                }
            }
        }
    }

    private data class DataBundle(
        val settings: StoreSettings,
        val products: List<Product>,
        val sales: List<Sale>,
        val expenses: List<Expense>,
        val auditLogs: List<AuditLog>,
        val snapshots: List<SnapshotEntry>
    )

    private fun emitMessage(msg: String) {
        viewModelScope.launch { _events.emit(PosUiEvent.ShowMessage(msg)) }
    }

    fun selectTab(tab: MainTab) {
        _localState.update { it.copy(activeTab = tab) }
    }

    fun updateSearchQuery(q: String) {
        _localState.update { it.copy(searchQuery = q) }
    }

    fun selectCategory(cat: String) {
        _localState.update { it.copy(selectedCategory = cat) }
    }

    fun openWeightPicker(product: Product) {
        if (product.stock <= 0.0) {
            emitMessage("Stok ${product.name} habis! Tambah stok di tab Produk.")
            return
        }
        _localState.update { it.copy(weightPickerProduct = product) }
    }

    fun dismissWeightPicker() {
        _localState.update { it.copy(weightPickerProduct = null) }
    }

    fun addProductToCart(product: Product, qty: Double) {
        if (qty <= 0.0) {
            emitMessage("Masukkan jumlah atau berat yang valid")
            return
        }
        val currentCart = _localState.value.cart.toMutableList()
        val existingIdx = currentCart.indexOfFirst { it.productId == product.id }
        val currentQtyInCart = if (existingIdx >= 0) currentCart[existingIdx].qty else 0.0
        val totalDesired = currentQtyInCart + qty

        if (totalDesired > product.stock + 1e-6) {
            emitMessage("Stok tidak cukup! Tersedia ${PosFormatters.formatQty(product.stock, product.unit)}")
            return
        }

        val cleanQty = (totalDesired * 10000.0).roundToInt() / 10000.0
        val newItem = CartItem(
            productId = product.id,
            name = product.name,
            unit = product.unit,
            unitPrice = product.sellPrice,
            costPrice = product.costPrice,
            qty = cleanQty,
            subtotal = (cleanQty * product.sellPrice).roundToLong(),
            costTotal = (cleanQty * product.costPrice).roundToLong()
        )

        if (existingIdx >= 0) {
            currentCart[existingIdx] = newItem
        } else {
            currentCart.add(newItem)
        }

        _localState.update {
            it.copy(
                cart = currentCart,
                weightPickerProduct = null
            )
        }
    }

    fun stepCartItem(index: Int, delta: Int) {
        val currentCart = _localState.value.cart.toMutableList()
        val item = currentCart.getOrNull(index) ?: return
        val prod = _localState.value.products.find { it.id == item.productId }
        val maxStock = prod?.stock ?: item.qty
        val stepSize = if (item.unit == "kg" || item.unit == "ons") 0.5 else 1.0
        val nextQty = ((item.qty + delta * stepSize) * 10000.0).roundToInt() / 10000.0

        when {
            nextQty <= 0.0 -> currentCart.removeAt(index)
            nextQty > maxStock + 1e-6 -> {
                emitMessage("Melebihi stok barang yang tersedia")
                return
            }
            else -> {
                currentCart[index] = item.copy(
                    qty = nextQty,
                    subtotal = (nextQty * item.unitPrice).roundToLong(),
                    costTotal = (nextQty * item.costPrice).roundToLong()
                )
            }
        }
        _localState.update { it.copy(cart = currentCart) }
    }

    fun removeCartItem(index: Int) {
        val currentCart = _localState.value.cart.toMutableList()
        if (index in currentCart.indices) {
            currentCart.removeAt(index)
            _localState.update { it.copy(cart = currentCart) }
        }
    }

    fun clearCart() {
        if (_localState.value.cart.isEmpty()) return
        _localState.update {
            it.copy(
                cart = emptyList(),
                cashReceivedText = "",
                isMobileCartSheetOpen = false
            )
        }
        emitMessage("Keranjang dikosongkan")
    }

    fun setMobileCartSheetOpen(open: Boolean) {
        _localState.update { it.copy(isMobileCartSheetOpen = open) }
    }

    fun updateCashReceivedText(text: String) {
        val digitsOnly = text.filter { it.isDigit() }
        _localState.update { it.copy(cashReceivedText = digitsOnly) }
    }

    fun applyQuickCash(mode: String) {
        val total = _localState.value.cartTotal
        val nextText = when (mode) {
            "exact" -> if (total > 0L) total.toString() else ""
            "clear" -> ""
            else -> {
                val add = mode.toLongOrNull() ?: 0L
                val cur = _localState.value.cashReceivedAmount
                (cur + add).toString()
            }
        }
        _localState.update { it.copy(cashReceivedText = nextText) }
    }

    fun updateCustomerName(name: String) {
        _localState.update { it.copy(customerName = name) }
    }

    fun processCheckout() {
        val state = _localState.value
        if (state.cart.isEmpty()) {
            emitMessage("Keranjang masih kosong")
            return
        }
        val total = state.cartTotal
        val cash = if (state.cashReceivedText.isBlank()) total else state.cashReceivedAmount
        if (cash < total) {
            emitMessage("Uang diterima kurang dari total belanja")
            return
        }

        val cartSnapshot = state.cart
        viewModelScope.launch {
            val sale = repository.completeCheckout(
                cartItems = cartSnapshot,
                cashReceived = cash,
                customerName = state.customerName
            )
            val receiptText = repository.buildReceiptText(state.settings, sale)
            _localState.update {
                it.copy(
                    cart = emptyList(),
                    cashReceivedText = "",
                    customerName = "",
                    isMobileCartSheetOpen = false,
                    receiptModalText = receiptText
                )
            }
            emitMessage("Transaksi ${sale.receiptNo} berhasil disimpan")
        }
    }

    fun showReceiptForSale(sale: Sale) {
        val text = repository.buildReceiptText(_localState.value.settings, sale)
        _localState.update { it.copy(receiptModalText = text) }
    }

    fun dismissReceiptModal() {
        _localState.update { it.copy(receiptModalText = null) }
    }

    // Produk interactions
    fun updateManageSearchQuery(q: String) {
        _localState.update { it.copy(manageSearchQuery = q) }
    }

    fun openAddProductDialog() {
        _localState.update { it.copy(productDialog = ProductDialogState(editingProduct = null)) }
    }

    fun openEditProductDialog(product: Product) {
        _localState.update { it.copy(productDialog = ProductDialogState(editingProduct = product)) }
    }

    fun dismissProductDialog() {
        _localState.update { it.copy(productDialog = null) }
    }

    fun saveProduct(
        editingId: String?,
        name: String,
        category: String,
        unit: String,
        costPrice: Long,
        sellPrice: Long,
        stock: Double
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val existing = editingId?.let { id -> _localState.value.products.find { it.id == id } }
            val prod = existing?.copy(
                name = trimmed,
                category = category,
                unit = unit,
                costPrice = costPrice.coerceAtLeast(0L),
                sellPrice = sellPrice.coerceAtLeast(100L),
                stock = stock.coerceAtLeast(0.0)
            ) ?: Product(
                id = "p_${System.currentTimeMillis()}_${(100..999).random()}",
                name = trimmed,
                category = category,
                unit = unit,
                costPrice = costPrice.coerceAtLeast(0L),
                sellPrice = sellPrice.coerceAtLeast(100L),
                stock = stock.coerceAtLeast(0.0)
            )
            repository.saveProduct(prod)
            _localState.update { it.copy(productDialog = null) }
            emitMessage(if (existing != null) "Barang diperbarui" else "Barang baru ditambahkan")
        }
    }

    fun openRestockDialog(product: Product) {
        _localState.update { it.copy(restockProduct = product) }
    }

    fun dismissRestockDialog() {
        _localState.update { it.copy(restockProduct = null) }
    }

    fun submitRestock(product: Product, addQty: Double, newCostPrice: Long?) {
        if (addQty <= 0.0) return
        viewModelScope.launch {
            repository.restockProduct(product.id, addQty, newCostPrice)
            _localState.update { it.copy(restockProduct = null) }
            emitMessage("Stok ${product.name} bertambah ${PosFormatters.formatQty(addQty, product.unit)}")
        }
    }

    // Keuangan & Audit
    fun selectFinancePeriod(period: FinancePeriod) {
        _localState.update { it.copy(financePeriod = period) }
    }

    fun selectFinanceSubTab(subTab: FinanceSubTab) {
        _localState.update { it.copy(financeSubTab = subTab) }
    }

    fun addExpense(title: String, amount: Long, category: String, date: String) {
        if (title.isBlank() || amount <= 0L) {
            emitMessage("Lengkapi keterangan dan nominal pengeluaran")
            return
        }
        viewModelScope.launch {
            val d = date.ifBlank { PosFormatters.todayIso() }
            repository.addExpense(title, amount, category, d)
            emitMessage("Pengeluaran tercatat")
        }
    }

    fun dismissEditExpenseDialog() {
        _localState.update { it.copy(expenseToEdit = null) }
    }

    fun saveEditedExpense(expense: Expense, newTitle: String, newAmount: Long) {
        if (newTitle.isBlank() || newAmount <= 0L) {
            emitMessage("Input pengeluaran tidak valid")
            return
        }
        viewModelScope.launch {
            repository.updateExpenseWithAudit(expense, newTitle, newAmount)
            _localState.update { it.copy(expenseToEdit = null) }
            emitMessage("Pengeluaran diperbarui & dicatat di Log Audit")
        }
    }

    // PIN Verification flows
    fun requestDeleteProduct(product: Product) {
        _localState.update {
            it.copy(
                pinPrompt = PinPromptState(
                    description = "Hapus barang \"${product.name}\" dari katalog?",
                    contextLabel = "Hapus Produk",
                    logAmount = 0L,
                    actionType = PinActionType.DELETE_PRODUCT,
                    targetProduct = product
                )
            )
        }
    }

    fun requestDeleteExpense(expense: Expense) {
        _localState.update {
            it.copy(
                pinPrompt = PinPromptState(
                    description = "Hapus pengeluaran \"${expense.title}\" (${PosFormatters.formatIdr(expense.amount)})? Aksi ini tercatat di Log Audit PIN.",
                    contextLabel = "Hapus Pengeluaran",
                    logAmount = expense.amount,
                    actionType = PinActionType.DELETE_EXPENSE,
                    targetExpense = expense
                )
            )
        }
    }

    fun requestEditExpense(expense: Expense) {
        _localState.update {
            it.copy(
                pinPrompt = PinPromptState(
                    description = "Ubah nominal/keterangan pengeluaran \"${expense.title}\"? Masukkan PIN Admin.",
                    contextLabel = "Edit Pengeluaran",
                    logAmount = expense.amount,
                    actionType = PinActionType.EDIT_EXPENSE,
                    targetExpense = expense
                )
            )
        }
    }

    fun requestVoidSale(sale: Sale) {
        if (sale.status == "VOID") return
        _localState.update {
            it.copy(
                pinPrompt = PinPromptState(
                    description = "Batalkan struk ${sale.receiptNo} (${PosFormatters.formatIdr(sale.total)}) dan kembalikan stok barang?",
                    contextLabel = "Batalkan Struk",
                    logAmount = sale.total,
                    actionType = PinActionType.VOID_SALE,
                    targetSale = sale
                )
            )
        }
    }

    fun requestClearAuditLogs() {
        if (_localState.value.auditLogs.isEmpty()) return
        _localState.update {
            it.copy(
                pinPrompt = PinPromptState(
                    description = "Bersihkan seluruh riwayat Log Audit Keamanan PIN?",
                    contextLabel = "Bersihkan Log Audit",
                    logAmount = 0L,
                    actionType = PinActionType.CLEAR_AUDIT
                )
            )
        }
    }

    fun requestRestoreSnapshot(snapshot: SnapshotEntry) {
        _localState.update {
            it.copy(
                pinPrompt = PinPromptState(
                    description = "Pulihkan data ke snapshot ${snapshot.kind} (${snapshot.periodKey})? Data saat ini akan diganti oleh snapshot tersebut.",
                    contextLabel = "Pulihkan Snapshot",
                    logAmount = 0L,
                    actionType = PinActionType.RESTORE_SNAPSHOT,
                    targetSnapshot = snapshot
                )
            )
        }
    }

    fun requestFactoryReset() {
        _localState.update {
            it.copy(
                pinPrompt = PinPromptState(
                    description = "PERINGATAN: Reset seluruh data transaksi, pengeluaran, dan produk ke pengaturan awal?",
                    contextLabel = "Reset Pabrik",
                    logAmount = 0L,
                    actionType = PinActionType.FACTORY_RESET
                )
            )
        }
    }

    fun dismissPinPrompt() {
        _localState.update { it.copy(pinPrompt = null) }
    }

    fun verifyPinAndExecute(enteredPin: String) {
        val prompt = _localState.value.pinPrompt ?: return
        val expected = _localState.value.settings.pin.ifBlank { "1234" }

        if (enteredPin.trim() != expected) {
            _localState.update {
                it.copy(
                    pinPrompt = prompt.copy(
                        errorAttemptCount = prompt.errorAttemptCount + 1,
                        errorMessage = "PIN Admin salah! Percobaan dicatat di Log Audit."
                    )
                )
            }
            viewModelScope.launch {
                repository.logAudit(
                    action = "PIN_SALAH",
                    detail = "Percobaan PIN gagal saat aksi: ${prompt.contextLabel}",
                    amount = prompt.logAmount
                )
            }
            return
        }

        _localState.update { it.copy(pinPrompt = null) }

        viewModelScope.launch {
            when (prompt.actionType) {
                PinActionType.DELETE_PRODUCT -> prompt.targetProduct?.let { prod ->
                    repository.deleteProductWithAudit(prod)
                    emitMessage("Barang dihapus")
                }
                PinActionType.DELETE_EXPENSE -> prompt.targetExpense?.let { exp ->
                    repository.deleteExpenseWithAudit(exp)
                    emitMessage("Pengeluaran dihapus & dicatat di Log Audit")
                }
                PinActionType.EDIT_EXPENSE -> prompt.targetExpense?.let { exp ->
                    _localState.update { it.copy(expenseToEdit = exp) }
                }
                PinActionType.VOID_SALE -> prompt.targetSale?.let { sale ->
                    repository.voidSaleWithAudit(sale)
                    emitMessage("Struk ${sale.receiptNo} dibatalkan & stok kembali")
                }
                PinActionType.CLEAR_AUDIT -> {
                    repository.clearAuditLogs()
                    emitMessage("Log audit dibersihkan")
                }
                PinActionType.RESTORE_SNAPSHOT -> prompt.targetSnapshot?.let { snap ->
                    val ok = repository.restoreFromSnapshot(snap)
                    emitMessage(if (ok) "Data dipulihkan dari snapshot ${snap.periodKey}" else "Gagal memulihkan snapshot")
                }
                PinActionType.FACTORY_RESET -> {
                    repository.factoryReset(expected)
                    _localState.update { it.copy(cart = emptyList(), cashReceivedText = "", customerName = "") }
                    emitMessage("Semua data telah direset ke awal")
                }
            }
        }
    }

    // Settings & Backup
    fun saveProfileAndPin(
        name: String,
        phone: String,
        address: String,
        backupEmail: String,
        newPin: String
    ) {
        val trimmedPin = newPin.trim()
        if (trimmedPin.isNotEmpty() && !Regex("^\\d{4,6}$").matches(trimmedPin)) {
            emitMessage("PIN harus berupa 4 sampai 6 digit angka")
            return
        }
        val current = _localState.value.settings
        val updated = current.copy(
            name = name.trim().ifBlank { "WarungSayur POS" },
            phone = phone.trim(),
            address = address.trim(),
            backupEmail = backupEmail.trim(),
            pin = trimmedPin.ifEmpty { current.pin }
        )
        viewModelScope.launch {
            repository.updateStoreSettings(updated, pinChanged = trimmedPin.isNotEmpty())
            emitMessage("Profil & pengaturan disimpan")
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        val updated = _localState.value.settings.copy(autoBackupEnabled = enabled)
        viewModelScope.launch {
            repository.updateStoreSettings(updated, pinChanged = false)
            if (enabled) {
                repository.createOrUpdateSnapshots()
            }
            emitMessage(if (enabled) "Backup otomatis diaktifkan" else "Backup otomatis dijeda")
        }
    }

    fun runManualSnapshot() {
        viewModelScope.launch {
            repository.createOrUpdateSnapshots()
            emitMessage("Snapshot harian & bulanan diperbarui")
        }
    }

    fun updateBackupPeriodType(type: BackupPeriodType) {
        _localState.update { it.copy(backupPeriodType = type) }
    }

    fun updateBackupAnchorDate(dateIso: String) {
        _localState.update { it.copy(backupAnchorDate = dateIso) }
    }

    fun updateBackupAnchorMonth(monthIso: String) {
        _localState.update { it.copy(backupAnchorMonth = monthIso) }
    }

    fun currentBackupScope(): BackupScope {
        val s = _localState.value
        return repository.buildBackupScope(
            type = s.backupPeriodType,
            anchorDate = s.backupAnchorDate,
            anchorMonth = s.backupAnchorMonth,
            sales = s.sales,
            expenses = s.expenses
        )
    }

    suspend fun generateJsonBackup(): Pair<String, String> {
        val scope = currentBackupScope()
        val json = repository.buildFullJsonBackup(scope)
        val safeSlug = scope.label.replace(Regex("[^a-zA-Z0-9_-]+"), "_")
        return "WarungSayur_Backup_$safeSlug.json" to json
    }

    fun generateCsvBackup(): Pair<String, String> {
        val scope = currentBackupScope()
        val csv = repository.buildCsvReport(scope)
        val safeSlug = scope.label.replace(Regex("[^a-zA-Z0-9_-]+"), "_")
        return "WarungSayur_Laporan_$safeSlug.csv" to csv
    }

    fun generateReadableBackupText(emailToSave: String? = null): Pair<String, String> {
        val state = _localState.value
        if (emailToSave != null && emailToSave.trim() != state.settings.backupEmail) {
            viewModelScope.launch {
                repository.updateStoreSettings(state.settings.copy(backupEmail = emailToSave.trim()), false)
            }
        }
        val scope = currentBackupScope()
        val subject = "Backup ${state.settings.name} - ${scope.label}"
        val body = repository.buildReadableBackupText(state.settings, scope)
        return subject to body
    }

    fun restoreFromJsonBackup(jsonText: String) {
        viewModelScope.launch {
            val result = repository.restoreFromJsonString(jsonText)
            if (result.isSuccess) {
                emitMessage("Data backup berhasil dipulihkan")
            } else {
                emitMessage(result.exceptionOrNull()?.message ?: "File JSON rusak atau tidak valid")
            }
        }
    }

    fun notifyMessage(msg: String) {
        emitMessage(msg)
    }

    class Factory(
        private val repository: PosRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PosViewModel(repository = repository) as T
        }
    }
}
