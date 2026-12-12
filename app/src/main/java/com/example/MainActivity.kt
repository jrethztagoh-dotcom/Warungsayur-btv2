package com.example

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.PosDatabase
import com.example.data.model.MainTab
import com.example.data.repository.PosRepository
import com.example.ui.components.BluetoothPrinterDialog
import com.example.ui.components.EditExpenseDialog
import com.example.ui.components.PinVerifyDialog
import com.example.ui.components.ProductFormDialog
import com.example.ui.components.ReceiptDialog
import com.example.ui.components.RestockDialog
import com.example.ui.components.WeightPickerDialog
import com.example.ui.screens.KasirScreen
import com.example.ui.screens.KeuanganScreen
import com.example.ui.screens.PengaturanScreen
import com.example.ui.screens.ProdukScreen
import com.example.ui.theme.MarketGreen
import com.example.ui.theme.MarketGreenDark
import com.example.ui.theme.WarungSayurTheme
import com.example.ui.util.BluetoothPrinterDevice
import com.example.ui.util.BluetoothThermalPrinter
import com.example.ui.util.ThermalPrintHelper
import com.example.ui.viewmodel.PosUiEvent
import com.example.ui.viewmodel.PosViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = PosDatabase.getInstance(applicationContext)
        val repository = PosRepository(db.posDao())

        setContent {
            WarungSayurTheme {
                val vm: PosViewModel = viewModel(factory = PosViewModel.Factory(repository))
                WarungSayurApp(viewModel = vm)
            }
        }
    }
}

@Composable
fun WarungSayurApp(viewModel: PosViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingExportContent by remember { mutableStateOf<String?>(null) }

    var selectedPrinter by remember { mutableStateOf(BluetoothThermalPrinter.getSavedPrinter(context)) }
    var paperWidthChars by remember { mutableStateOf(BluetoothThermalPrinter.getPaperChars(context)) }
    var autoPrintEnabled by remember { mutableStateOf(BluetoothThermalPrinter.isAutoPrintEnabled(context)) }
    var showPrinterPicker by remember { mutableStateOf(false) }
    var pairedPrinters by remember { mutableStateOf<List<BluetoothPrinterDevice>>(emptyList()) }
    var printerDialogError by remember { mutableStateOf<String?>(null) }
    var isBluetoothPrinting by remember { mutableStateOf(false) }
    var pendingReceiptAfterSelect by remember { mutableStateOf<String?>(null) }
    var pendingBtAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun loadPairedPrinters() {
        val result = BluetoothThermalPrinter.getPairedPrinters(context)
        pairedPrinters = result.getOrDefault(emptyList())
        printerDialogError = result.exceptionOrNull()?.message
    }

    fun executeBluetoothPrint(device: BluetoothPrinterDevice, receiptText: String) {
        if (isBluetoothPrinting) return
        scope.launch {
            isBluetoothPrinting = true
            val res = BluetoothThermalPrinter.printReceipt(
                context = context,
                deviceAddress = device.address,
                receiptText = receiptText,
                paperChars = paperWidthChars
            )
            isBluetoothPrinting = false
            res.onSuccess {
                viewModel.notifyMessage("Struk berhasil dicetak ke ${device.name}")
            }.onFailure { err ->
                viewModel.notifyMessage(err.message ?: "Gagal mencetak struk Bluetooth")
            }
        }
    }

    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val action = pendingBtAction
        pendingBtAction = null
        if (BluetoothThermalPrinter.isBluetoothEnabled(context)) {
            action?.invoke()
        } else {
            viewModel.notifyMessage("Bluetooth belum diaktifkan")
        }
    }

    val btPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val action = pendingBtAction
        pendingBtAction = null
        val connectGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            results[Manifest.permission.BLUETOOTH_CONNECT] == true ||
                BluetoothThermalPrinter.hasConnectPermission(context)
        } else {
            true
        }
        if (connectGranted) {
            action?.invoke()
        } else {
            printerDialogError = "Izin Perangkat Terdekat (Bluetooth) ditolak. Aktifkan di Izin Aplikasi."
            viewModel.notifyMessage("Izin Bluetooth diperlukan untuk mengakses printer")
        }
    }

    fun runWithBluetoothReady(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !BluetoothThermalPrinter.hasConnectPermission(context)
        ) {
            pendingBtAction = { runWithBluetoothReady(action) }
            btPermissionsLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN
                )
            )
            return
        }
        val adapter = BluetoothThermalPrinter.getAdapter(context)
        if (adapter == null) {
            viewModel.notifyMessage("Perangkat ini tidak memiliki fitur Bluetooth")
            return
        }
        if (!adapter.isEnabled) {
            pendingBtAction = action
            runCatching {
                enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            }.onFailure {
                pendingBtAction = null
                viewModel.notifyMessage("Aktifkan Bluetooth di pengaturan HP Anda")
            }
            return
        }
        action()
    }

    fun openPrinterPicker(autoPrintReceipt: String? = null) {
        pendingReceiptAfterSelect = autoPrintReceipt
        runWithBluetoothReady {
            loadPairedPrinters()
            showPrinterPicker = true
        }
    }

    fun handlePrintBluetooth(receiptText: String) {
        val printer = selectedPrinter
        if (printer == null) {
            openPrinterPicker(autoPrintReceipt = receiptText)
            return
        }
        runWithBluetoothReady {
            executeBluetoothPrint(printer, receiptText)
        }
    }

    val latestState by rememberUpdatedState(state)
    val latestAutoPrint by rememberUpdatedState(autoPrintEnabled)
    val latestPrinter by rememberUpdatedState(selectedPrinter)

    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val content = pendingExportContent
        pendingExportContent = null
        if (uri != null && content != null) {
            writeTextToUri(context, uri, content)
            viewModel.notifyMessage("File backup JSON berhasil disimpan")
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val content = pendingExportContent
        pendingExportContent = null
        if (uri != null && content != null) {
            writeTextToUri(context, uri, content)
            viewModel.notifyMessage("Laporan CSV berhasil disimpan")
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = readTextFromUri(context, uri)
            if (content != null) {
                viewModel.restoreFromJsonBackup(content)
            } else {
                viewModel.notifyMessage("Gagal membaca file backup")
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is PosUiEvent.ShowMessage -> {
                    if (event.message.startsWith("Transaksi ") &&
                        latestAutoPrint &&
                        latestPrinter != null
                    ) {
                        val text = latestState.receiptModalText
                        val printer = latestPrinter
                        if (text != null && printer != null) {
                            runWithBluetoothReady {
                                executeBluetoothPrint(printer, text)
                            }
                        }
                    }
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    if (state.activeTab != MainTab.KASIR) {
        BackHandler {
            viewModel.selectTab(MainTab.KASIR)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(
                        bottom = if (state.activeTab == MainTab.KASIR && !useNavRail) 78.dp else 0.dp
                    )
                )
            },
            topBar = {
                WarungTopBar(
                    storeName = state.settings.name,
                    latestBackupDate = state.latestDailySnapshotKey,
                    selectedPrinterName = selectedPrinter?.name,
                    onOpenPrinterPicker = { openPrinterPicker(autoPrintReceipt = null) }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.name}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_tab_${tab.name}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (state.activeTab) {
                        MainTab.KASIR -> KasirScreen(
                            state = state,
                            onSearchChange = viewModel::updateSearchQuery,
                            onCategorySelect = viewModel::selectCategory,
                            onProductPick = viewModel::openWeightPicker,
                            onCartStep = viewModel::stepCartItem,
                            onCartRemove = viewModel::removeCartItem,
                            onClearCart = viewModel::clearCart,
                            onCashReceivedChange = viewModel::updateCashReceivedText,
                            onQuickCash = viewModel::applyQuickCash,
                            onCustomerNameChange = viewModel::updateCustomerName,
                            onCheckout = viewModel::processCheckout,
                            onToggleMobileCartSheet = viewModel::setMobileCartSheetOpen
                        )
                        MainTab.PRODUK -> ProdukScreen(
                            state = state,
                            onSearchChange = viewModel::updateManageSearchQuery,
                            onAddProduct = viewModel::openAddProductDialog,
                            onRestockProduct = viewModel::openRestockDialog,
                            onEditProduct = viewModel::openEditProductDialog,
                            onDeleteProduct = viewModel::requestDeleteProduct
                        )
                        MainTab.KEUANGAN -> KeuanganScreen(
                            state = state,
                            onPeriodChange = viewModel::selectFinancePeriod,
                            onSubTabChange = viewModel::selectFinanceSubTab,
                            onAddExpense = viewModel::addExpense,
                            onEditExpense = viewModel::requestEditExpense,
                            onDeleteExpense = viewModel::requestDeleteExpense,
                            onViewSaleReceipt = viewModel::showReceiptForSale,
                            onVoidSale = viewModel::requestVoidSale,
                            onClearAuditLogs = viewModel::requestClearAuditLogs
                        )
                        MainTab.PENGATURAN -> PengaturanScreen(
                            state = state,
                            onSaveProfilePin = viewModel::saveProfileAndPin,
                            onBackupPeriodChange = viewModel::updateBackupPeriodType,
                            onBackupDateChange = viewModel::updateBackupAnchorDate,
                            onBackupMonthChange = viewModel::updateBackupAnchorMonth,
                            onDownloadJson = {
                                scope.launch {
                                    val (fileName, json) = viewModel.generateJsonBackup()
                                    pendingExportContent = json
                                    createJsonLauncher.launch(fileName)
                                }
                            },
                            onDownloadCsv = {
                                val (fileName, csv) = viewModel.generateCsvBackup()
                                pendingExportContent = csv
                                createCsvLauncher.launch(fileName)
                            },
                            onSendEmail = { email ->
                                val (subject, body) = viewModel.generateReadableBackupText(email)
                                val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:${Uri.encode(email)}")
                                    putExtra(Intent.EXTRA_SUBJECT, subject)
                                    putExtra(Intent.EXTRA_TEXT, body)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(mailIntent, "Kirim Backup via Email"))
                                }.onFailure {
                                    viewModel.notifyMessage("Tidak ada aplikasi email terpasang")
                                }
                            },
                            onCopyBackupText = {
                                val (_, body) = viewModel.generateReadableBackupText(null)
                                copyToClipboard(context, "Rekap Pembukuan", body)
                                viewModel.notifyMessage("Rekap pembukuan disalin")
                            },
                            onImportJsonClick = {
                                openJsonLauncher.launch(arrayOf("application/json", "*/*"))
                            },
                            onToggleAutoBackup = viewModel::setAutoBackupEnabled,
                            onRunSnapshotNow = viewModel::runManualSnapshot,
                            onExportSnapshot = { snap ->
                                pendingExportContent = snap.payloadJson
                                createJsonLauncher.launch("WarungSayur_Snapshot_${snap.kind}_${snap.periodKey}.json")
                            },
                            onRestoreSnapshot = viewModel::requestRestoreSnapshot,
                            onFactoryReset = viewModel::requestFactoryReset,
                            selectedPrinter = selectedPrinter,
                            paperWidthChars = paperWidthChars,
                            autoPrintEnabled = autoPrintEnabled,
                            isBluetoothPrinting = isBluetoothPrinting,
                            onOpenPrinterPicker = { openPrinterPicker(autoPrintReceipt = null) },
                            onTestBluetoothPrint = {
                                handlePrintBluetooth(
                                    BluetoothThermalPrinter.buildTestReceiptText(state.settings.name)
                                )
                            },
                            onToggleAutoPrint = { enabled ->
                                autoPrintEnabled = enabled
                                BluetoothThermalPrinter.setAutoPrintEnabled(context, enabled)
                                viewModel.notifyMessage(
                                    if (enabled) "Cetak otomatis Bluetooth diaktifkan"
                                    else "Cetak otomatis Bluetooth dimatikan"
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    // Dialogs
    state.weightPickerProduct?.let { prod ->
        WeightPickerDialog(
            product = prod,
            onDismiss = viewModel::dismissWeightPicker,
            onConfirm = { qty -> viewModel.addProductToCart(prod, qty) }
        )
    }

    state.receiptModalText?.let { receiptText ->
        ReceiptDialog(
            receiptText = receiptText,
            selectedPrinter = selectedPrinter,
            isBluetoothPrinting = isBluetoothPrinting,
            onPrintBluetooth = { handlePrintBluetooth(receiptText) },
            onSelectPrinter = { openPrinterPicker(autoPrintReceipt = null) },
            onPrint = { ThermalPrintHelper.printReceipt(context, receiptText) },
            onCopy = {
                copyToClipboard(context, "Struk WarungSayur", receiptText)
                viewModel.notifyMessage("Teks struk disalin")
            },
            onShareWhatsApp = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, receiptText)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Kirim Struk"))
            },
            onDismiss = viewModel::dismissReceiptModal
        )
    }

    if (showPrinterPicker) {
        BluetoothPrinterDialog(
            devices = pairedPrinters,
            selectedAddress = selectedPrinter?.address,
            paperWidthChars = paperWidthChars,
            autoPrintEnabled = autoPrintEnabled,
            errorMessage = printerDialogError,
            onSelectPaperWidth = { chars ->
                paperWidthChars = chars
                BluetoothThermalPrinter.savePaperChars(context, chars)
            },
            onToggleAutoPrint = { enabled ->
                autoPrintEnabled = enabled
                BluetoothThermalPrinter.setAutoPrintEnabled(context, enabled)
            },
            onSelectDevice = { device ->
                selectedPrinter = device
                BluetoothThermalPrinter.savePrinter(context, device)
                showPrinterPicker = false
                val pendingText = pendingReceiptAfterSelect
                pendingReceiptAfterSelect = null
                if (pendingText != null) {
                    runWithBluetoothReady { executeBluetoothPrint(device, pendingText) }
                } else {
                    viewModel.notifyMessage("Printer default: ${device.name}")
                }
            },
            onRefresh = {
                runWithBluetoothReady { loadPairedPrinters() }
            },
            onOpenBluetoothSettings = {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                }.onFailure {
                    viewModel.notifyMessage("Tidak dapat membuka pengaturan Bluetooth")
                }
            },
            onOpenAppSettings = {
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
                }.onFailure {
                    viewModel.notifyMessage("Tidak dapat membuka pengaturan aplikasi")
                }
            },
            onDismiss = {
                pendingReceiptAfterSelect = null
                showPrinterPicker = false
            }
        )
    }

    state.productDialog?.let { dialogState ->
        ProductFormDialog(
            editingProduct = dialogState.editingProduct,
            onDismiss = viewModel::dismissProductDialog,
            onSave = viewModel::saveProduct
        )
    }

    state.restockProduct?.let { prod ->
        RestockDialog(
            product = prod,
            onDismiss = viewModel::dismissRestockDialog,
            onConfirm = { qty, newCost -> viewModel.submitRestock(prod, qty, newCost) }
        )
    }

    state.pinPrompt?.let { prompt ->
        PinVerifyDialog(
            prompt = prompt,
            onDismiss = viewModel::dismissPinPrompt,
            onVerify = viewModel::verifyPinAndExecute
        )
    }

    state.expenseToEdit?.let { exp ->
        EditExpenseDialog(
            expense = exp,
            onDismiss = viewModel::dismissEditExpenseDialog,
            onSave = { newTitle, newAmt -> viewModel.saveEditedExpense(exp, newTitle, newAmt) }
        )
    }
}

@Composable
private fun WarungTopBar(
    storeName: String,
    latestBackupDate: String?,
    selectedPrinterName: String?,
    onOpenPrinterPicker: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(listOf(MarketGreen, MarketGreenDark))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingBag,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = storeName.ifBlank { "WarungSayur POS" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = buildString {
                            append("Sayur & Bahan Pokok")
                            if (!latestBackupDate.isNullOrBlank()) {
                                append(" · Backup ")
                                append(latestBackupDate)
                            }
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))
                Surface(
                    color = if (selectedPrinterName != null) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenPrinterPicker)
                        .testTag("topbar_bt_printer_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bluetooth,
                            contentDescription = "Pilih Printer Bluetooth",
                            tint = if (selectedPrinterName != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = selectedPrinterName?.take(12) ?: "Printer BT",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedPrinterName != null) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean) = when (tab) {
    MainTab.KASIR -> if (selected) Icons.Filled.PointOfSale else Icons.Outlined.PointOfSale
    MainTab.PRODUK -> if (selected) Icons.Filled.Inventory2 else Icons.Outlined.Inventory2
    MainTab.KEUANGAN -> if (selected) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
    MainTab.PENGATURAN -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun writeTextToUri(context: Context, uri: Uri, text: String) {
    runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
        }
    }
}

private fun readTextFromUri(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        }
    }.getOrNull()
}
