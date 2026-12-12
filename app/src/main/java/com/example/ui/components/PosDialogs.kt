package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsBluetooth
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Expense
import com.example.data.model.PosCategories
import com.example.data.model.PosFormatters
import com.example.data.model.Product
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ReceiptPaperBg
import com.example.ui.theme.ReceiptPaperBorder
import com.example.ui.theme.ReceiptPaperText
import com.example.ui.util.BluetoothPrinterDevice
import com.example.ui.viewmodel.PinPromptState
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun WeightPickerDialog(
    product: Product,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    val isWeightUnit = product.unit == "kg" || product.unit == "ons"
    var primaryText by remember(product.id) {
        mutableStateOf(
            when (product.unit) {
                "kg" -> "0.5"
                "ons" -> "1"
                else -> "1"
            }
        )
    }
    var gramText by remember(product.id) {
        mutableStateOf(
            when (product.unit) {
                "kg" -> "500"
                "ons" -> "100"
                else -> ""
            }
        )
    }

    val qtyValue = primaryText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val gramValue = when (product.unit) {
        "kg" -> (qtyValue * 1000.0).roundToInt()
        "ons" -> (qtyValue * 100.0).roundToInt()
        else -> 0
    }
    val subtotal = (qtyValue * product.sellPrice).roundToLong()

    fun setFromGrams(grams: Int) {
        gramText = grams.toString()
        val q = when (product.unit) {
            "kg" -> grams / 1000.0
            "ons" -> grams / 100.0
            else -> grams.toDouble()
        }
        primaryText = PosFormatters.formatQtyNumber(q)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Atur Berat / Jumlah",
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_weight_dialog")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${PosFormatters.formatIdr(product.sellPrice)} / ${product.unit} · Stok: ${
                                PosFormatters.formatQty(product.stock, product.unit)
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = product.unit,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (isWeightUnit) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Pilihan Cepat Timbangan",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            100 to "1 Ons\n100g",
                            250 to "1/4 kg\n250g",
                            500 to "1/2 kg\n500g",
                            1000 to "1 kg\n1000g"
                        ).forEach { (grams, label) ->
                            OutlinedButton(
                                onClick = { setFromGrams(grams) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("preset_${grams}g"),
                                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = primaryText,
                        onValueChange = { input ->
                            val clean = input.replace(',', '.')
                            primaryText = clean
                            if (isWeightUnit) {
                                val parsed = clean.toDoubleOrNull()
                                gramText = if (parsed != null && parsed > 0) {
                                    val g = if (product.unit == "kg") parsed * 1000.0 else parsed * 100.0
                                    g.roundToInt().toString()
                                } else {
                                    ""
                                }
                            }
                        },
                        label = {
                            Text(
                                when (product.unit) {
                                    "kg" -> "Berat (kg)"
                                    "ons" -> "Jumlah (ons)"
                                    else -> "Jumlah (${product.unit})"
                                }
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("weight_primary_input")
                    )

                    if (isWeightUnit) {
                        OutlinedTextField(
                            value = gramText,
                            onValueChange = { input ->
                                val digits = input.filter { it.isDigit() }
                                gramText = digits
                                val g = digits.toIntOrNull()
                                primaryText = if (g != null && g > 0) {
                                    val q = if (product.unit == "kg") g / 1000.0 else g / 100.0
                                    PosFormatters.formatQtyNumber(q)
                                } else {
                                    ""
                                }
                            },
                            label = { Text("Gram (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("weight_gram_input")
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Detail Pemakaian",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (isWeightUnit) {
                                    "${PosFormatters.formatQty(qtyValue, product.unit)} (${gramValue}g)"
                                } else {
                                    PosFormatters.formatQty(qtyValue, product.unit)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Subtotal",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = PosFormatters.formatIdr(subtotal),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = { onConfirm(qtyValue) },
                        enabled = qtyValue > 0.0,
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("confirm_add_cart_button")
                    ) {
                        Text("+ Keranjang")
                    }
                }
            }
        }
    }
}

@Composable
fun ReceiptDialog(
    receiptText: String,
    selectedPrinter: BluetoothPrinterDevice?,
    isBluetoothPrinting: Boolean,
    onPrintBluetooth: () -> Unit,
    onSelectPrinter: () -> Unit,
    onPrint: () -> Unit,
    onCopy: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Struk Pembayaran", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup struk")
                    }
                }
                Spacer(Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ReceiptPaperBg)
                        .border(1.dp, ReceiptPaperBorder, RoundedCornerShape(10.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = receiptText,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = ReceiptPaperText
                    )
                }

                Spacer(Modifier.height(12.dp))

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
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
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = selectedPrinter?.name ?: "Belum ada printer Bluetooth dipilih",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        TextButton(
                            onClick = onSelectPrinter,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("select_printer_from_receipt_button")
                        ) {
                            Text(if (selectedPrinter == null) "Pilih Printer" else "Ganti")
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onPrintBluetooth,
                    enabled = !isBluetoothPrinting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("print_bluetooth_button")
                ) {
                    if (isBluetoothPrinting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Mengirim ke Printer...")
                    } else {
                        Icon(Icons.Default.Bluetooth, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Cetak Struk Bluetooth")
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPrint,
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("print_receipt_button"),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Simpan PDF", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onCopy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_receipt_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Salin", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onShareWhatsApp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_receipt_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Kirim", maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BluetoothPrinterDialog(
    devices: List<BluetoothPrinterDevice>,
    selectedAddress: String?,
    paperWidthChars: Int,
    autoPrintEnabled: Boolean,
    errorMessage: String?,
    onSelectPaperWidth: (Int) -> Unit,
    onToggleAutoPrint: (Boolean) -> Unit,
    onSelectDevice: (BluetoothPrinterDevice) -> Unit,
    onRefresh: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Bluetooth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Pilih Printer Bluetooth", style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Ukuran Kertas Thermal",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = paperWidthChars == 32,
                        onClick = { onSelectPaperWidth(32) },
                        label = { Text("58 mm (32 karakter)") },
                        leadingIcon = if (paperWidthChars == 32) {
                            { Icon(Icons.Default.Check, contentDescription = null) }
                        } else null
                    )
                    FilterChip(
                        selected = paperWidthChars == 48,
                        onClick = { onSelectPaperWidth(48) },
                        label = { Text("80 mm (48 karakter)") },
                        leadingIcon = if (paperWidthChars == 48) {
                            { Icon(Icons.Default.Check, contentDescription = null) }
                        } else null
                    )
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cetak otomatis setelah Bayar",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = autoPrintEnabled,
                        onCheckedChange = onToggleAutoPrint,
                        modifier = Modifier.testTag("dialog_auto_print_switch")
                    )
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Perangkat Bluetooth Terpasang (Paired)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(Modifier.height(6.dp))
                            TextButton(
                                onClick = onOpenAppSettings,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text("Buka Izin Aplikasi")
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                } else if (devices.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Belum ada printer Bluetooth yang dipasangkan. Ketuk \"Pasangkan Baru\" untuk menghubungkan printer di pengaturan Bluetooth HP, lalu tekan \"Muat Ulang\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        devices.forEachIndexed { idx, device ->
                            val isSelected = device.address == selectedAddress
                            Surface(
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onSelectDevice(device) }
                                    .testTag("bt_device_$idx")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = device.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = device.address,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Terpilih",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Muat Ulang")
                    }
                    OutlinedButton(
                        onClick = onOpenBluetoothSettings,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.SettingsBluetooth, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Pasangkan")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductFormDialog(
    editingProduct: Product?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, Long, Long, Double) -> Unit
) {
    var name by remember(editingProduct) { mutableStateOf(editingProduct?.name ?: "") }
    var category by remember(editingProduct) { mutableStateOf(editingProduct?.category ?: "Sayur") }
    var unit by remember(editingProduct) { mutableStateOf(editingProduct?.unit ?: "kg") }
    var costText by remember(editingProduct) { mutableStateOf(editingProduct?.costPrice?.toString() ?: "") }
    var sellText by remember(editingProduct) { mutableStateOf(editingProduct?.sellPrice?.toString() ?: "") }
    var stockText by remember(editingProduct) {
        mutableStateOf(editingProduct?.let { PosFormatters.formatQtyNumber(it.stock) } ?: "")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingProduct == null) "Tambah Barang Baru" else "Edit Barang",
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Barang") },
                    placeholder = { Text("Misal: Cabe Rawit Merah") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_name_input")
                )

                Spacer(Modifier.height(12.dp))
                Text("Kategori", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PosCategories.PRODUCT_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) },
                            leadingIcon = if (category == cat) {
                                { Icon(Icons.Default.Check, contentDescription = null) }
                            } else null
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Satuan Jual", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PosCategories.PRODUCT_UNITS.forEach { u ->
                        FilterChip(
                            selected = unit == u,
                            onClick = { unit = u },
                            label = { Text(u) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = it.filter(Char::isDigit) },
                        label = { Text("Harga Modal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_cost_input")
                    )
                    OutlinedTextField(
                        value = sellText,
                        onValueChange = { sellText = it.filter(Char::isDigit) },
                        label = { Text("Harga Jual (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_sell_input")
                    )
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it.replace(',', '.') },
                    label = { Text("Stok Saat Ini ($unit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_stock_input")
                )

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            onSave(
                                editingProduct?.id,
                                name,
                                category,
                                unit,
                                costText.toLongOrNull() ?: 0L,
                                sellText.toLongOrNull() ?: 0L,
                                stockText.toDoubleOrNull() ?: 0.0
                            )
                        },
                        enabled = name.isNotBlank() && (sellText.toLongOrNull() ?: 0L) >= 100L,
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("save_product_button")
                    ) {
                        Text("Simpan Barang")
                    }
                }
            }
        }
    }
}

@Composable
fun RestockDialog(
    product: Product,
    onDismiss: () -> Unit,
    onConfirm: (Double, Long?) -> Unit
) {
    var addQtyText by remember(product.id) {
        mutableStateOf(if (product.unit == "kg") "5" else "10")
    }
    var newCostText by remember(product.id) { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Tambah Stok Kulakan", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${product.name} (Stok sekarang: ${PosFormatters.formatQty(product.stock, product.unit)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = addQtyText,
                    onValueChange = { addQtyText = it.replace(',', '.') },
                    label = { Text("Jumlah Tambah (${product.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("restock_qty_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = newCostText,
                    onValueChange = { newCostText = it.filter(Char::isDigit) },
                    label = { Text("Update Harga Modal (Opsional)") },
                    placeholder = { Text("Kosongkan jika tetap") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            val qty = addQtyText.toDoubleOrNull() ?: 0.0
                            val newCost = newCostText.toLongOrNull()
                            onConfirm(qty, newCost)
                        },
                        enabled = (addQtyText.toDoubleOrNull() ?: 0.0) > 0.0,
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("confirm_restock_button")
                    ) {
                        Text("Tambah Stok")
                    }
                }
            }
        }
    }
}

@Composable
fun PinVerifyDialog(
    prompt: PinPromptState,
    onDismiss: () -> Unit,
    onVerify: (String) -> Unit
) {
    var pinInput by remember(prompt.contextLabel) { mutableStateOf("") }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(prompt.errorAttemptCount) {
        if (prompt.errorAttemptCount > 0) {
            listOf(-18f, 18f, -12f, 12f, -6f, 6f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 42))
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Verifikasi PIN Admin", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = prompt.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 6) pinInput = it.filter(Char::isDigit) },
                    label = { Text("PIN Admin") },
                    placeholder = { Text("Masukkan PIN (default: 1234)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = prompt.errorMessage != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_verify_input")
                )
                if (prompt.errorMessage != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = prompt.errorMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Batal")
                    }
                    Button(
                        onClick = { onVerify(pinInput) },
                        enabled = pinInput.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("confirm_pin_button")
                    ) {
                        Text("Konfirmasi PIN")
                    }
                }
            }
        }
    }
}

@Composable
fun EditExpenseDialog(
    expense: Expense,
    onDismiss: () -> Unit,
    onSave: (String, Long) -> Unit
) {
    var title by remember(expense.id) { mutableStateOf(expense.title) }
    var amountText by remember(expense.id) { mutableStateOf(expense.amount.toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Edit Pengeluaran", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Keterangan Pengeluaran") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_expense_title_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_expense_amount_input")
                )
                Spacer(Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            val amt = amountText.toLongOrNull() ?: 0L
                            onSave(title, amt)
                        },
                        enabled = title.isNotBlank() && (amountText.toLongOrNull() ?: 0L) > 0L,
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("save_edit_expense_button")
                    ) {
                        Text("Simpan")
                    }
                }
            }
        }
    }
}
