package com.example.data.model

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object PosCategories {
    val ALL = listOf("Semua", "Sayur", "Bumbu", "Sembako", "Lauk/Lainnya")
    val PRODUCT_CATEGORIES = listOf("Sayur", "Bumbu", "Sembako", "Lauk/Lainnya")
    val PRODUCT_UNITS = listOf("kg", "ons", "ikat", "bungkus", "liter", "pcs")
    val EXPENSE_CATEGORIES = listOf(
        "Operasional",
        "Kemasan & Plastik",
        "Transport & Ongkir",
        "Listrik & Air",
        "Lainnya"
    )
}

enum class MainTab(val label: String) {
    KASIR("Kasir"),
    PRODUK("Produk"),
    KEUANGAN("Keuangan"),
    PENGATURAN("Pengaturan")
}

enum class FinancePeriod(val label: String) {
    TODAY("Hari Ini"),
    WEEK("7 Hari Terakhir"),
    MONTH("Bulan Ini"),
    ALL("Semua Waktu")
}

enum class FinanceSubTab(val label: String) {
    EXPENSES("Pengeluaran"),
    SALES("Riwayat Struk"),
    AUDIT("Log Audit PIN")
}

enum class BackupPeriodType(val label: String) {
    DAILY("Harian (Per Tanggal)"),
    WEEKLY("Mingguan (7 Hari)"),
    MONTHLY("Bulanan (Per Bulan)")
}

data class StoreSettings(
    val name: String = "WarungSayur POS",
    val phone: String = "081234567890",
    val address: String = "Pasar Desa / Lingkungan — Terima kasih sudah berbelanja",
    val pin: String = "1234",
    val backupEmail: String = "",
    val autoBackupEnabled: Boolean = true
)

data class Product(
    val id: String,
    val name: String,
    val category: String,
    val unit: String,
    val costPrice: Long,
    val sellPrice: Long,
    val stock: Double,
    val createdAt: Long = System.currentTimeMillis()
)

data class CartItem(
    val productId: String,
    val name: String,
    val unit: String,
    val unitPrice: Long,
    val costPrice: Long,
    val qty: Double,
    val subtotal: Long,
    val costTotal: Long
)

data class Sale(
    val id: String,
    val receiptNo: String,
    val date: String,
    val time: String,
    val customer: String,
    val items: List<CartItem>,
    val total: Long,
    val costTotal: Long,
    val cashReceived: Long,
    val change: Long,
    val status: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class Expense(
    val id: String,
    val title: String,
    val amount: Long,
    val category: String,
    val date: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class AuditLog(
    val id: String,
    val date: String,
    val time: String,
    val action: String,
    val detail: String,
    val amount: Long,
    val createdAt: Long = System.currentTimeMillis()
)

data class SnapshotEntry(
    val id: String,
    val kind: String,
    val periodKey: String,
    val savedAt: String,
    val payloadJson: String,
    val createdAt: Long
)

data class BackupSummary(
    val omzet: Long,
    val modal: Long,
    val expense: Long,
    val netProfit: Long,
    val totalTransactions: Int
)

data class BackupScope(
    val type: BackupPeriodType,
    val label: String,
    val start: String,
    val end: String,
    val summary: BackupSummary,
    val sales: List<Sale>,
    val expenses: List<Expense>
)

object PosFormatters {
    private val indonesiaLocale = Locale("id", "ID")

    fun formatIdr(amount: Long): String {
        val formatter = NumberFormat.getIntegerInstance(indonesiaLocale)
        return if (amount < 0) {
            "-Rp ${formatter.format(abs(amount))}"
        } else {
            "Rp ${formatter.format(amount)}"
        }
    }

    fun formatIdr(amount: Double): String = formatIdr(amount.roundToLong())

    fun formatQtyNumber(qty: Double): String {
        val rounded = (qty * 1000.0).roundToInt() / 1000.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toInt().toString()
        } else {
            rounded.toString().trimEnd('0').trimEnd('.')
        }
    }

    fun formatQty(qty: Double, unit: String): String = "${formatQtyNumber(qty)} $unit"

    fun todayIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun monthIso(): String = todayIso().substring(0, 7)

    fun nowTimeStr(): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.US)
        return sdf.format(Date())
    }

    fun dateDaysAgoIso(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }

    fun shiftDateIso(anchorIso: String, deltaDays: Int): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = sdf.parse(anchorIso) ?: Date()
            val cal = Calendar.getInstance()
            cal.time = parsed
            cal.add(Calendar.DAY_OF_YEAR, deltaDays)
            sdf.format(cal.time)
        } catch (_: Exception) {
            dateDaysAgoIso(-deltaDays)
        }
    }
}

object DefaultSeedData {
    fun products(): List<Product> {
        val now = System.currentTimeMillis()
        return listOf(
            Product("p1", "Beras Premium 5kg/kg", "Sembako", "kg", 12500, 14500, 50.0, now - 12000),
            Product("p2", "Cabai Rawit Merah", "Bumbu", "kg", 36000, 45000, 8.0, now - 11000),
            Product("p3", "Bawang Merah Brebes", "Bumbu", "kg", 28000, 35000, 12.0, now - 10000),
            Product("p4", "Bawang Putih Kating", "Bumbu", "kg", 30000, 38000, 10.0, now - 9000),
            Product("p5", "Bayam Hijau Segar", "Sayur", "ikat", 1800, 3000, 25.0, now - 8000),
            Product("p6", "Kangkung Air Segar", "Sayur", "ikat", 1800, 3000, 25.0, now - 7000),
            Product("p7", "Tomat Merah Segar", "Sayur", "kg", 11000, 15000, 14.0, now - 6000),
            Product("p8", "Wortel Brastagi", "Sayur", "kg", 10000, 14000, 12.0, now - 5000),
            Product("p9", "Telur Ayam Negeri", "Lauk/Lainnya", "kg", 24000, 27500, 20.0, now - 4000),
            Product("p10", "Minyak Goreng Kita", "Sembako", "liter", 15000, 17000, 30.0, now - 3000),
            Product("p11", "Gula Pasir Putih", "Sembako", "kg", 16000, 18000, 25.0, now - 2000),
            Product("p12", "Tempe Papan Segar", "Lauk/Lainnya", "pcs", 4000, 6000, 18.0, now - 1000)
        )
    }
}
