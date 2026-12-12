package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PosDatabase
import com.example.data.model.CartItem
import com.example.data.repository.PosRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("WarungSayur", appName)
  }

  @Test
  fun `checkout deducts stock and void restores stock with audit log`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, PosDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = PosRepository(db.posDao())
      repo.initializeApp()

      val productsBefore = repo.productsFlow.first()
      val cabai = productsBefore.first { it.id == "p2" }
      val initialStock = cabai.stock

      val item = CartItem(
        productId = cabai.id,
        name = cabai.name,
        unit = cabai.unit,
        unitPrice = cabai.sellPrice,
        costPrice = cabai.costPrice,
        qty = 0.5,
        subtotal = cabai.sellPrice / 2,
        costTotal = cabai.costPrice / 2
      )

      val sale = repo.completeCheckout(listOf(item), cashReceived = 50000L, customerName = "Bu Sari")
      val afterSaleProducts = repo.productsFlow.first()
      val cabaiAfterSale = afterSaleProducts.first { it.id == "p2" }
      assertEquals(initialStock - 0.5, cabaiAfterSale.stock, 0.001)

      repo.voidSaleWithAudit(sale)
      val afterVoidProducts = repo.productsFlow.first()
      val cabaiAfterVoid = afterVoidProducts.first { it.id == "p2" }
      assertEquals(initialStock, cabaiAfterVoid.stock, 0.001)

      val auditLogs = repo.auditLogsFlow.first()
      assertTrue(auditLogs.any { it.action == "BATAL_STRUK" })
    } finally {
      db.close()
    }
  }
}
