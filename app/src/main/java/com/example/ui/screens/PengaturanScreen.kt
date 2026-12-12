package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.BackupPeriodType
import com.example.data.model.SnapshotEntry
import com.example.ui.util.BluetoothPrinterDevice
import com.example.ui.viewmodel.PosUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PengaturanScreen(
    state: PosUiState,
    onSaveProfilePin: (String, String, String, String, String) -> Unit,
    onBackupPeriodChange: (BackupPeriodType) -> Unit,
    onBackupDateChange: (String) -> Unit,
    onBackupMonthChange: (String) -> Unit,
    onDownloadJson: () -> Unit,
    onDownloadCsv: () -> Unit,
    onSendEmail: (String) -> Unit,
    onCopyBackupText: () -> Unit,
    onImportJsonClick: () -> Unit,
    onToggleAutoBackup: (Boolean) -> Unit,
    onRunSnapshotNow: () -> Unit,
    onExportSnapshot: (SnapshotEntry) -> Unit,
    onRestoreSnapshot: (SnapshotEntry) -> Unit,
    onFactoryReset: () -> Unit,
    selectedPrinter: BluetoothPrinterDevice?,
    paperWidthChars: Int,
    autoPrintEnabled: Boolean,
    isBluetoothPrinting: Boolean,
    onOpenPrinterPicker: () -> Unit,
    onTestBluetoothPrint: () -> Unit,
    onToggleAutoPrint: (Boolean) -> Unit
) {
    var storeName by remember(state.settings.name) { mutableStateOf(state.settings.name) }
    var storePhone by remember(state.settings.phone) { mutableStateOf(state.settings.phone) }
    var storeAddress by remember(state.settings.address) { mutableStateOf(state.settings.address) }
    var backupEmail by remember(state.settings.backupEmail) { mutableStateOf(state.settings.backupEmail) }
    var newPin by remember { mutableStateOf("") }
    var showBackupDatePicker by remember { mutableStateOf(false) }

    if (showBackupDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showBackupDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            val picked = sdf.format(Date(millis))
                            if (state.backupPeriodType == BackupPeriodType.MONTHLY) {
                                onBackupMonthChange(picked.substring(0, 7))
                            } else {
                                onBackupDateChange(picked)
                            }
                        }
                        showBackupDatePicker = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showBackupDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    val dailySnapshots = state.snapshots.filter { it.kind == "daily" }
    val monthlySnapshots = state.snapshots.filter { it.kind == "monthly" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Printer Struk Bluetooth
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bluetooth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Printer Struk Bluetooth", style = MaterialTheme.typography.titleMedium)
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = if (paperWidthChars == 48) "80 mm" else "58 mm",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (selectedPrinter != null) {
                                "Printer aktif: ${selectedPrinter.name} (${selectedPrinter.address})"
                            } else {
                                "Belum ada printer dipilih. Pasangkan printer thermal di Bluetooth HP lalu pilih di sini."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenPrinterPicker,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("choose_bt_printer_button")
                            ) {
                                Icon(Icons.Default.Bluetooth, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (selectedPrinter == null) "Pilih Printer" else "Ganti Printer")
                            }
                            OutlinedButton(
                                onClick = onTestBluetoothPrint,
                                enabled = !isBluetoothPrinting,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("test_bt_print_button")
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isBluetoothPrinting) "Mencetak..." else "Tes Cetak")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Cetak Struk Otomatis Saat Bayar",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = autoPrintEnabled,
                                onCheckedChange = onToggleAutoPrint,
                                modifier = Modifier.testTag("settings_auto_print_switch")
                            )
                        }
                    }
                }
            }

            // Profil & PIN Admin
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Profil Toko & Keamanan PIN Admin", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = storeName,
                                onValueChange = { storeName = it },
                                label = { Text("Nama Toko") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("store_name_input")
                            )
                            OutlinedTextField(
                                value = storePhone,
                                onValueChange = { storePhone = it },
                                label = { Text("No. HP / WA") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = storeAddress,
                            onValueChange = { storeAddress = it },
                            label = { Text("Alamat / Catatan Struk") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(10.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("PIN Admin Saat Ini:", style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "PIN Aktif (${state.settings.pin.length} digit)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newPin,
                                onValueChange = { if (it.length <= 6) newPin = it.filter(Char::isDigit) },
                                label = { Text("PIN Baru (4–6 angka)") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("new_pin_input")
                            )
                            Button(
                                onClick = {
                                    onSaveProfilePin(storeName, storePhone, storeAddress, backupEmail, newPin)
                                    if (newPin.isEmpty() || Regex("^\\d{4,6}$").matches(newPin)) {
                                        newPin = ""
                                    }
                                },
                                modifier = Modifier.testTag("save_profile_pin_button")
                            ) {
                                Text("Simpan")
                            }
                        }
                    }
                }
            }

            // Backup Pembukuan
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Backup Pembukuan", style = MaterialTheme.typography.titleMedium)
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Harian · Mingguan · Bulanan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Simpan file ke perangkat (.JSON / .CSV) atau kirim rekap pembukuan ke Email.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BackupPeriodType.entries.forEach { period ->
                                FilterChip(
                                    selected = state.backupPeriodType == period,
                                    onClick = { onBackupPeriodChange(period) },
                                    label = { Text(period.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showBackupDatePicker = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (state.backupPeriodType == BackupPeriodType.MONTHLY) {
                                        "Bulan: ${state.backupAnchorMonth}"
                                    } else {
                                        "Acuan: ${state.backupAnchorDate}"
                                    }
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = backupEmail,
                            onValueChange = { backupEmail = it },
                            label = { Text("Email Tujuan Backup") },
                            placeholder = { Text("pemiliktoko@contoh.com") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("backup_email_input")
                        )

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onDownloadJson,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("download_json_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Simpan JSON")
                            }
                            OutlinedButton(
                                onClick = onDownloadCsv,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("download_csv_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Laporan CSV")
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onSendEmail(backupEmail) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("send_email_backup_button")
                            ) {
                                Icon(Icons.Default.Email, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Kirim Email")
                            }
                            OutlinedButton(
                                onClick = onCopyBackupText,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("copy_backup_text_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Salin Rekap")
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = onImportJsonClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("restore_json_button")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Pulihkan Data dari File Backup (.JSON)")
                        }
                    }
                }
            }

            // Snapshot Otomatis
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Backup Otomatis (Snapshot)", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(
                                onClick = onRunSnapshotNow,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("run_snapshot_now_button")
                            ) {
                                Text("Snapshot Sekarang", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Menyimpan snapshot harian (maks. 14 hari) dan bulanan (maks. 12 bulan) secara lokal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Aktifkan Backup Otomatis",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Switch(
                                checked = state.settings.autoBackupEnabled,
                                onCheckedChange = onToggleAutoBackup,
                                modifier = Modifier.testTag("auto_backup_switch")
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Text("Snapshot Harian Tersimpan", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(6.dp))
                        if (dailySnapshots.isEmpty()) {
                            Text(
                                "Belum ada snapshot harian.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            dailySnapshots.forEach { snap ->
                                SnapshotRow(
                                    label = snap.periodKey,
                                    savedAt = snap.savedAt,
                                    onExport = { onExportSnapshot(snap) },
                                    onRestore = { onRestoreSnapshot(snap) }
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text("Snapshot Bulanan Tersimpan", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(6.dp))
                        if (monthlySnapshots.isEmpty()) {
                            Text(
                                "Belum ada snapshot bulanan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            monthlySnapshots.forEach { snap ->
                                SnapshotRow(
                                    label = "Bulan ${snap.periodKey}",
                                    savedAt = snap.savedAt,
                                    onExport = { onExportSnapshot(snap) },
                                    onRestore = { onRestoreSnapshot(snap) }
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                    }
                }
            }

            // Reset Pabrik
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Reset Pabrik (Gunakan PIN Admin)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Menghapus seluruh transaksi, pengeluaran, log audit, dan mengembalikan produk bawaan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onFactoryReset,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("factory_reset_button")
                        ) {
                            Text("Reset Semua Data (PIN Admin)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapshotRow(
    label: String,
    savedAt: String,
    onExport: () -> Unit,
    onRestore: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelLarge)
                Text(
                    "Tersimpan: $savedAt",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onExport,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("JSON", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onRestore,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Pulihkan", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
