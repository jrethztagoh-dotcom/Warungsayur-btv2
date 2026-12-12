package com.example.ui.util

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.UUID

data class BluetoothPrinterDevice(
    val name: String,
    val address: String
)

object BluetoothThermalPrinter {

    private const val PREFS_NAME = "warungsayur_printer_prefs"
    private const val KEY_PRINTER_NAME = "default_printer_name"
    private const val KEY_PRINTER_ADDRESS = "default_printer_address"
    private const val KEY_PAPER_CHARS = "paper_width_chars"
    private const val KEY_AUTO_PRINT = "auto_print_bluetooth"

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun hasConnectPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasScanPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun getAdapter(context: Context): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    fun isBluetoothEnabled(context: Context): Boolean {
        return getAdapter(context)?.isEnabled == true
    }

    fun getSavedPrinter(context: Context): BluetoothPrinterDevice? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val address = prefs.getString(KEY_PRINTER_ADDRESS, null)?.takeIf { it.isNotBlank() } ?: return null
        val name = prefs.getString(KEY_PRINTER_NAME, null)?.takeIf { it.isNotBlank() } ?: "Printer Thermal"
        return BluetoothPrinterDevice(name = name, address = address)
    }

    fun savePrinter(context: Context, device: BluetoothPrinterDevice) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PRINTER_NAME, device.name)
            .putString(KEY_PRINTER_ADDRESS, device.address)
            .apply()
    }

    fun clearSavedPrinter(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PRINTER_NAME)
            .remove(KEY_PRINTER_ADDRESS)
            .apply()
    }

    fun getPaperChars(context: Context): Int {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_PAPER_CHARS, 32)
            .let { if (it == 48) 48 else 32 }
    }

    fun savePaperChars(context: Context, chars: Int) {
        val normalized = if (chars == 48) 48 else 32
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_PAPER_CHARS, normalized)
            .apply()
    }

    fun isAutoPrintEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_PRINT, false)
    }

    fun setAutoPrintEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_PRINT, enabled)
            .apply()
    }

    @SuppressLint("MissingPermission")
    fun getPairedPrinters(context: Context): Result<List<BluetoothPrinterDevice>> {
        if (!hasConnectPermission(context)) {
            return Result.failure(IllegalStateException("Izin Bluetooth belum diberikan."))
        }
        val adapter = getAdapter(context)
            ?: return Result.failure(IllegalStateException("Perangkat tidak mendukung Bluetooth."))
        if (!adapter.isEnabled) {
            return Result.failure(IllegalStateException("Bluetooth HP sedang mati. Aktifkan terlebih dahulu."))
        }
        return runCatching {
            adapter.bondedDevices.orEmpty()
                .map { dev ->
                    BluetoothPrinterDevice(
                        name = dev.name?.takeIf { it.isNotBlank() } ?: "Perangkat Bluetooth",
                        address = dev.address
                    )
                }
                .sortedBy { it.name.lowercase() }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun printReceipt(
        context: Context,
        deviceAddress: String,
        receiptText: String,
        paperChars: Int = getPaperChars(context)
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!hasConnectPermission(context)) {
            return@withContext Result.failure(IllegalStateException("Izin Bluetooth belum diberikan."))
        }
        val adapter = getAdapter(context)
            ?: return@withContext Result.failure(IllegalStateException("Perangkat tidak mendukung Bluetooth."))
        if (!adapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("Bluetooth HP sedang mati. Nyalakan Bluetooth terlebih dahulu."))
        }

        val device = try {
            adapter.getRemoteDevice(deviceAddress)
        } catch (e: Exception) {
            return@withContext Result.failure(IllegalStateException("Alamat printer tidak valid.", e))
        }

        var socket: BluetoothSocket? = null
        try {
            if (hasScanPermission(context)) {
                runCatching {
                    if (adapter.isDiscovering) {
                        adapter.cancelDiscovery()
                    }
                }
            }
            socket = connectSocketWithFallback(device)
            val payload = buildEscPosPayload(receiptText, paperChars)
            val out = socket.outputStream
            val chunkSize = 512
            var offset = 0
            while (offset < payload.size) {
                val len = minOf(chunkSize, payload.size - offset)
                out.write(payload, offset, len)
                out.flush()
                offset += len
                if (offset < payload.size) delay(25)
            }
            delay(300)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(
                IOException(
                    "Gagal terhubung ke printer. Pastikan printer thermal menyala dan sudah dipasangkan.",
                    e
                )
            )
        } finally {
            runCatching { socket?.close() }
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectSocketWithFallback(device: BluetoothDevice): BluetoothSocket {
        val primary = device.createRfcommSocketToServiceRecord(SPP_UUID)
        return try {
            primary.connect()
            primary
        } catch (primaryError: IOException) {
            runCatching { primary.close() }
            // Fallback RFCOMM channel 1 for thermal printers with non-standard SDP records
            val fallbackMethod = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
            val fallback = fallbackMethod.invoke(device, 1) as BluetoothSocket
            try {
                fallback.connect()
                fallback
            } catch (fallbackError: Exception) {
                runCatching { fallback.close() }
                throw primaryError
            }
        }
    }

    fun buildEscPosPayload(receiptText: String, paperChars: Int = 32): ByteArray {
        val out = ByteArrayOutputStream()
        // ESC @ -> Initialize printer
        out.write(byteArrayOf(0x1B, 0x40))

        val lines = receiptText.lines()
        val separator = "-".repeat(paperChars)

        lines.forEachIndexed { idx, rawLine ->
            val line = rawLine.trimEnd()
            when {
                idx == 0 -> {
                    // Center + Bold store name
                    out.write(byteArrayOf(0x1B, 0x61, 0x01))
                    out.write(byteArrayOf(0x1B, 0x45, 0x01))
                    writeWrappedLines(out, line, paperChars)
                    out.write(byteArrayOf(0x1B, 0x45, 0x00))
                }
                idx <= 2 && !line.startsWith("---") -> {
                    // Center store phone/address
                    out.write(byteArrayOf(0x1B, 0x61, 0x01))
                    writeWrappedLines(out, line, paperChars)
                }
                line.startsWith("---") -> {
                    out.write(byteArrayOf(0x1B, 0x61, 0x00))
                    out.write(separator.toByteArray(Charsets.US_ASCII))
                    out.write('\n'.code)
                }
                idx == lines.lastIndex && line.isNotBlank() -> {
                    // Center footer
                    out.write(byteArrayOf(0x1B, 0x61, 0x01))
                    writeWrappedLines(out, line, paperChars)
                }
                line.startsWith("TOTAL") -> {
                    // Bold TOTAL line
                    out.write(byteArrayOf(0x1B, 0x61, 0x00))
                    out.write(byteArrayOf(0x1B, 0x45, 0x01))
                    writeWrappedLines(out, line, paperChars)
                    out.write(byteArrayOf(0x1B, 0x45, 0x00))
                }
                else -> {
                    out.write(byteArrayOf(0x1B, 0x61, 0x00))
                    writeWrappedLines(out, line, paperChars)
                }
            }
        }

        // Feed paper & partial cut (safe on 58mm printers without cutter)
        out.write("\n\n\n\n".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
        return out.toByteArray()
    }

    private fun writeWrappedLines(out: ByteArrayOutputStream, text: String, maxChars: Int) {
        val clean = sanitizeAscii(text)
        if (clean.length <= maxChars) {
            out.write(clean.toByteArray(Charsets.US_ASCII))
            out.write('\n'.code)
            return
        }
        var remaining = clean
        while (remaining.length > maxChars) {
            val splitAt = remaining.lastIndexOf(' ', maxChars).let { if (it <= 0) maxChars else it }
            out.write(remaining.substring(0, splitAt).trimEnd().toByteArray(Charsets.US_ASCII))
            out.write('\n'.code)
            remaining = remaining.substring(splitAt).trimStart()
        }
        if (remaining.isNotEmpty()) {
            out.write(remaining.toByteArray(Charsets.US_ASCII))
            out.write('\n'.code)
        }
    }

    private fun sanitizeAscii(input: String): String {
        val normalized = input
            .replace("—", "-")
            .replace("–", "-")
            .replace("·", ".")
        val sb = StringBuilder(normalized.length)
        for (ch in normalized) {
            sb.append(if (ch.code in 32..126) ch else ' ')
        }
        return sb.toString()
    }

    fun buildTestReceiptText(storeName: String): String {
        return listOf(
            storeName.ifBlank { "WarungSayur POS" }.uppercase(),
            "Tes Cetak Printer Bluetooth",
            "--------------------------------",
            "Koneksi : Bluetooth SPP (ESC/POS)",
            "Status  : Printer Siap Digunakan",
            "--------------------------------",
            "Terima kasih!"
        ).joinToString("\n")
    }
}
