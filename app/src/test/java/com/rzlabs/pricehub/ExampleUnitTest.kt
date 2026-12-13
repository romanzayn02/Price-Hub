package com.rzlabs.pricehub

import com.rzlabs.pricehub.data.SyncPreferences
import com.rzlabs.pricehub.model.PricingCalculator
import com.rzlabs.pricehub.model.ProductType
import com.rzlabs.pricehub.model.RoundingRule
import com.rzlabs.pricehub.model.UiDesignStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun phonePricing_adds10PercentAndRoundsUpToNext10() {
    // 840 * 1.10 = 924 -> next 10 is 930
    assertEquals(930, PricingCalculator.calculatePhoneSellingPrice(840))
    // 900 * 1.10 = 990 -> exact multiple of 10 stays 990
    assertEquals(990, PricingCalculator.calculatePhoneSellingPrice(900))
    // 910 * 1.10 = 1001 -> next 10 is 1010
    assertEquals(1010, PricingCalculator.calculatePhoneSellingPrice(910))
    // 925 * 1.10 = 1017.5 -> next 10 is 1020
    assertEquals(1020, PricingCalculator.calculatePhoneSellingPrice(925))
    // 1100 * 1.10 = 1210 -> exact multiple of 10 stays 1210
    assertEquals(1210, PricingCalculator.calculatePhoneSellingPrice(1100))
  }

  @Test
  fun accessoryPricing_adds20PercentAndRoundsUpToNext10() {
    // 45 * 1.20 = 54 -> next 10 is 60
    assertEquals(60, PricingCalculator.calculateAccessorySellingPrice(45))
    // 75 * 1.20 = 90 -> exact multiple of 10 stays 90
    assertEquals(90, PricingCalculator.calculateAccessorySellingPrice(75))
    // 95 * 1.20 = 114 -> next 10 is 120
    assertEquals(120, PricingCalculator.calculateAccessorySellingPrice(95))
    // 98 * 1.20 = 117.6 -> next 10 is 120
    assertEquals(120, PricingCalculator.calculateAccessorySellingPrice(98))
  }

  @Test
  fun pricingCalculator_supportsAllRoundingRulesCustomMarginsAndNonPositiveInputs() {
    assertEquals(0, PricingCalculator.calculateSellingPrice(0, ProductType.PHONE))
    assertEquals(0, PricingCalculator.calculateSellingPrice(-100, ProductType.ACCESSORY))

    // 100 + 12% = 112
    assertEquals(120, PricingCalculator.calculateSellingPrice(100, ProductType.PHONE, 12, RoundingRule.CEIL_10))
    assertEquals(115, PricingCalculator.calculateSellingPrice(100, ProductType.PHONE, 12, RoundingRule.CEIL_5))
    assertEquals(110, PricingCalculator.calculateSellingPrice(100, ProductType.PHONE, 12, RoundingRule.NEAREST_10))
    assertEquals(112, PricingCalculator.calculateSellingPrice(100, ProductType.PHONE, 12, RoundingRule.EXACT))

    // Half-up check: 105 + 10% = 115.5 -> NEAREST_10 rounds to 120, EXACT rounds to 116
    assertEquals(120, PricingCalculator.calculateSellingPrice(105, ProductType.PHONE, 10, RoundingRule.NEAREST_10))
    assertEquals(116, PricingCalculator.calculateSellingPrice(105, ProductType.PHONE, 10, RoundingRule.EXACT))
  }

  @Test
  fun calculateProfitPercentage_handlesZeroAndPositiveCosts() {
    assertEquals(0.0, PricingCalculator.calculateProfitPercentage(0, 500), 0.001)
    assertEquals(0.0, PricingCalculator.calculateProfitPercentage(-10, 500), 0.001)
    assertEquals(20.0, PricingCalculator.calculateProfitPercentage(100, 120), 0.001)
  }

  @Test
  fun extractDocumentId_handlesFullGoogleDocsUrlsAndRawIds() {
    val fullUrl = "https://docs.google.com/document/d/1AbCdEfGhIjKlMnOpQrStUvWxYz_123/edit?usp=sharing"
    assertEquals("1AbCdEfGhIjKlMnOpQrStUvWxYz_123", SyncPreferences.extractDocumentId(fullUrl))
    assertEquals("1AbCdEfGhIjKlMnOpQrStUvWxYz_123", SyncPreferences.extractDocumentId("1AbCdEfGhIjKlMnOpQrStUvWxYz_123"))
  }

  @Test
  fun uiDesignStyle_fromKeyHandlesBothStylesAndFallback() {
    assertEquals(UiDesignStyle.M3_EXPRESSIVE, UiDesignStyle.fromKey("M3_EXPRESSIVE"))
    assertEquals(UiDesignStyle.LIQUID_GLASS, UiDesignStyle.fromKey("liquid_glass"))
    assertEquals(UiDesignStyle.M3_EXPRESSIVE, UiDesignStyle.fromKey("unknown_style"))
  }
}
