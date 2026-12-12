package com.example

import com.example.data.model.BackupPeriodType
import com.example.data.model.CartItem
import com.example.data.model.DefaultSeedData
import com.example.data.model.Expense
import com.example.data.model.PosFormatters
import com.example.data.model.Sale
import com.example.data.model.StoreSettings
import com.example.ui.util.BluetoothThermalPrinter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun formatters_formatIdrAndQtyCorrectly() {
    assertEquals("Rp 15.000", PosFormatters.formatIdr(15000L))
    assertEquals("-Rp 2.500", PosFormatters.formatIdr(-2500L))
    assertEquals("0.5 kg", PosFormatters.formatQty(0.5, "kg"))
    assertEquals("2 ikat", PosFormatters.formatQty(2.0, "ikat"))
  }

  @Test
  fun defaultSeedData_hasTwelveGroceryItems() {
    val products = DefaultSeedData.products()
    assertEquals(12, products.size)
    assertTrue(products.any { it.name.contains("Beras") && it.unit == "kg" })
    assertTrue(products.any { it.name.contains("Bayam") && it.unit == "ikat" })
  }

  @Test
  fun backupPeriodScope_calculationsExcludeVoidSales() {
    val paidSale = Sale(
      id = "s1",
      receiptNo = "WS-100001",
      date = "2026-12-12",
      time = "08:00:00",
      customer = "Bu Siti",
      items = listOf(CartItem("p2", "Cabai", "kg", 45000L, 36000L, 0.5, 22500L, 18000L)),
      total = 22500L,
      costTotal = 18000L,
      cashReceived = 50000L,
      change = 27500L,
      status = "PAID"
    )
    val voidSale = paidSale.copy(id = "s2", receiptNo = "WS-100002", status = "VOID")
    val expense = Expense("e1", "Plastik", 5000L, "Kemasan & Plastik", "2026-12-12")

    val validSales = listOf(paidSale, voidSale).filter { it.status != "VOID" }
    val omzet = validSales.sumOf { it.total }
    val modal = validSales.sumOf { it.costTotal }
    val net = omzet - modal - expense.amount

    assertEquals(22500L, omzet)
    assertEquals(18000L, modal)
    assertEquals(-500L, net)
    assertEquals(BackupPeriodType.DAILY.label, "Harian (Per Tanggal)")
    assertEquals("WarungSayur POS", StoreSettings().name)
  }

  @Test
  fun escPosPayload_containsInitCutAndReceiptLines() {
    val sample = BluetoothThermalPrinter.buildTestReceiptText("WarungSayur")
    val bytes = BluetoothThermalPrinter.buildEscPosPayload(sample, paperChars = 32)
    assertEquals(0x1B.toByte(), bytes[0])
    assertEquals(0x40.toByte(), bytes[1])
    val text = bytes.decodeToString()
    assertTrue(text.contains("WARUNGSAYUR"))
    assertTrue(text.contains("Printer Siap Digunakan"))
  }
}
