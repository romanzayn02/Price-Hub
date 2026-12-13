package com.rzlabs.pricehub

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.rzlabs.pricehub.model.CatalogJsonSerializer
import com.rzlabs.pricehub.model.ProductEntity
import com.rzlabs.pricehub.model.ProductType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    assertEquals("Price Hub", appName)
  }

  @Test
  fun `catalogJsonSerializer roundTrips phones and accessories with stable acc_ ids`() {
    val sampleJson = """
      {
        "phones": {
          "GDL": [
            { "id": "p16", "model": "cool", "buyingPrice": 840, "sellingPrice": 930 }
          ]
        },
        "accessories": {
          "Chargers": [
            { "id": "a13", "name": "Adapter (N/B)", "buyingPrice": 45, "sellingPrice": 60 }
          ]
        }
      }
    """.trimIndent()

    val parsed = CatalogJsonSerializer.parseCatalogJson(sampleJson)
    assertEquals(2, parsed.size)
    val acc = parsed.first { it.productType == ProductType.ACCESSORY }
    assertEquals("acc_chargers_a13", acc.id)

    val reserialized = CatalogJsonSerializer.serializeCatalogToJson(parsed)
    val reparsed = CatalogJsonSerializer.parseCatalogJson(reserialized)
    assertEquals(2, reparsed.size)
    assertEquals(acc.id, reparsed.first { it.productType == ProductType.ACCESSORY }.id)
    assertFalse(reserialized.contains("accessory_"))
  }

  @Test
  fun `catalogJsonSerializer handles whitespace keys smart quotes trailing commas and messy prices`() {
    val messyJson = """
      Catalog Header
      {
        “phones”: {
          " Samsung ": [
            { "model": "A15", "buyingPrice": "৳12,500", "sellingPrice": "Rs. 14,000.50" },
            { "model": "InvalidNeg", "buyingPrice": -500, "sellingPrice": "-200" },
          ],
        },
        "accessories": {
          " Cables ": [
            { "id": "accessory_cables_c1", "name": "Type-C", "cost": "Tk 100", "price": "150" }
          ]
        }
      }
    """.trimIndent()

    val parsed = CatalogJsonSerializer.parseCatalogJson(messyJson)
    assertEquals(3, parsed.size)

    val a15 = parsed.first { it.title == "A15" }
    assertEquals("Samsung", a15.groupName)
    assertEquals(12500, a15.buyingPrice)
    assertEquals(14000, a15.sellingPrice)

    val neg = parsed.first { it.title == "InvalidNeg" }
    assertEquals(0, neg.buyingPrice)
    assertEquals(0, neg.sellingPrice)

    val cable = parsed.first { it.title == "Type-C" }
    assertEquals("Cables", cable.groupName)
    assertEquals("acc_cables_c1", cable.id)
    assertEquals(100, cable.buyingPrice)
    assertEquals(150, cable.sellingPrice)
  }

  @Test
  fun `catalogJsonSerializer merges case-insensitive groups and computes stable fingerprints`() {
    val listA = listOf(
        ProductEntity("phone_samsung_a1", "PHONE", "Samsung", "A1", 100, 120, updatedAt = 1L),
        ProductEntity("phone_samsung_a2", "PHONE", "samsung", "A2", 200, 230, updatedAt = 2L)
    )
    val listB = listOf(
        ProductEntity("phone_samsung_a2", "PHONE", "samsung", "A2", 200, 230, updatedAt = 999L),
        ProductEntity("phone_samsung_a1", "PHONE", "Samsung", "A1", 100, 120, updatedAt = 888L)
    )

    assertEquals(
        CatalogJsonSerializer.computeCatalogFingerprint(listA),
        CatalogJsonSerializer.computeCatalogFingerprint(listB)
    )

    val json = CatalogJsonSerializer.serializeCatalogToJson(listA)
    val reparsed = CatalogJsonSerializer.parseCatalogJson(json)
    assertEquals(2, reparsed.size)
    assertTrue(reparsed.all { it.groupName == "Samsung" })
  }
}
