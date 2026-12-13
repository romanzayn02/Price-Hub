package com.rzlabs.pricehub.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.math.BigDecimal
import java.math.RoundingMode
import org.json.JSONArray
import org.json.JSONObject

enum class ProductType(
    val key: String,
    val displayName: String,
    val defaultMarginPercent: Int,
    val idPrefix: String
) {
  PHONE("PHONE", "Phone", 10, "phone"),
  ACCESSORY("ACCESSORY", "Accessory", 20, "acc");

  companion object {
    fun fromKey(key: String): ProductType =
        entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PHONE
  }
}

enum class RoundingRule(val key: String, val label: String, val step: Int) {
  CEIL_10("CEIL_10", "Round UP to next 10", 10),
  CEIL_5("CEIL_5", "Round UP to next 5", 5),
  NEAREST_10("NEAREST_10", "Round to nearest 10", 10),
  EXACT("EXACT", "Exact (No rounding)", 1);

  companion object {
    fun fromKey(key: String): RoundingRule =
        entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: CEIL_10
  }
}

enum class AppThemeStyle(val key: String, val label: String) {
  LIGHT_FROST("LIGHT_FROST", "Light"),
  WARM_DAYLIGHT("WARM_DAYLIGHT", "Warm"),
  PURE_LIGHT("PURE_LIGHT", "Minimal"),
  DARK_FROST("DARK_FROST", "Dark");

  companion object {
    fun fromKey(key: String): AppThemeStyle =
        entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: LIGHT_FROST
  }
}

enum class UiDesignStyle(val key: String, val label: String, val tagline: String) {
  M3_EXPRESSIVE(
      "M3_EXPRESSIVE",
      "M3 Expressive",
      "Crisp tonal cards & bold pills"
  ),
  LIQUID_GLASS(
      "LIQUID_GLASS",
      "Liquid Glass",
      "Translucent glass & vivid depth"
  );

  companion object {
    fun fromKey(key: String): UiDesignStyle =
        entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: M3_EXPRESSIVE
  }
}

enum class AccentPreset(
    val key: String,
    val label: String,
    val hex: Long,
    val darkHex: Long
) {
  OCEAN_BLUE("OCEAN_BLUE", "Ocean Blue", 0xFF0284C7, 0xFF38BDF8),
  ROYAL_INDIGO("ROYAL_INDIGO", "Royal Indigo", 0xFF4F46E5, 0xFF818CF8),
  EMERALD_MINT("EMERALD_MINT", "Emerald Mint", 0xFF059669, 0xFF34D399),
  VIOLET_ORCHID("VIOLET_ORCHID", "Violet Orchid", 0xFF7C3AED, 0xFFA78BFA),
  SUNSET_CORAL("SUNSET_CORAL", "Sunset Coral", 0xFFE11D48, 0xFFFB7185);

  companion object {
    fun fromKey(key: String): AccentPreset =
        entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OCEAN_BLUE
  }
}

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val type: String, // "PHONE" or "ACCESSORY"
    val groupName: String, // Brand for Phone, Category for Accessory
    val title: String, // Model for Phone, Name for Accessory
    val buyingPrice: Int,
    val sellingPrice: Int,
    val updatedAt: Long = System.currentTimeMillis()
) {
  val productType: ProductType
    get() = ProductType.fromKey(type)

  val profit: Int
    get() = sellingPrice - buyingPrice

  val profitPercentage: Double
    get() = PricingCalculator.calculateProfitPercentage(buyingPrice, sellingPrice)
}

enum class SortOption(val key: String, val label: String) {
  PRICE_ASC("PRICE_ASC", "Price: Low → High"),
  PRICE_DESC("PRICE_DESC", "Price: High → Low"),
  NAME_ASC("NAME_ASC", "Name: A → Z"),
  PROFIT_DESC("PROFIT_DESC", "Highest Profit"),
  RECENT("RECENT", "Recently Updated");

  companion object {
    fun fromKey(key: String): SortOption =
        entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PRICE_ASC
  }
}

enum class GroupSortOption(val key: String, val label: String) {
  QUANTITY_DESC("QUANTITY_DESC", "Quantity: High → Low"),
  QUANTITY_ASC("QUANTITY_ASC", "Quantity: Low → High"),
  NAME_ASC("NAME_ASC", "Name: A → Z"),
  NAME_DESC("NAME_DESC", "Name: Z → A");

  companion object {
    fun fromKey(key: String): GroupSortOption =
        entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: QUANTITY_DESC
  }
}

object PricingCalculator {
  /**
   * Calculates selling price from buying price using the specified profit margin percentage
   * (default: 10% for Phones, 20% for Accessories) and rounding rule (default: Round UP to next 10).
   */
  fun calculateSellingPrice(
      buyingPrice: Int,
      type: ProductType,
      customMarginPercent: Int? = null,
      roundingRule: RoundingRule = RoundingRule.CEIL_10
  ): Int {
    if (buyingPrice <= 0) return 0
    val marginPercent = customMarginPercent ?: type.defaultMarginPercent
    val multiplier = BigDecimal.ONE.add(
        BigDecimal.valueOf(marginPercent.toLong()).divide(BigDecimal.valueOf(100))
    )
    val rawWithProfit = BigDecimal.valueOf(buyingPrice.toLong()).multiply(multiplier)

    return when (roundingRule) {
      RoundingRule.CEIL_10 -> {
        val divided = rawWithProfit.divide(BigDecimal.TEN, 0, RoundingMode.CEILING)
        divided.multiply(BigDecimal.TEN).toInt()
      }
      RoundingRule.CEIL_5 -> {
        val five = BigDecimal.valueOf(5)
        val divided = rawWithProfit.divide(five, 0, RoundingMode.CEILING)
        divided.multiply(five).toInt()
      }
      RoundingRule.NEAREST_10 -> {
        val divided = rawWithProfit.divide(BigDecimal.TEN, 0, RoundingMode.HALF_UP)
        divided.multiply(BigDecimal.TEN).toInt()
      }
      RoundingRule.EXACT -> {
        rawWithProfit.setScale(0, RoundingMode.HALF_UP).toInt()
      }
    }
  }

  fun calculatePhoneSellingPrice(buyingPrice: Int): Int =
      calculateSellingPrice(buyingPrice, ProductType.PHONE, 10, RoundingRule.CEIL_10)

  fun calculateAccessorySellingPrice(buyingPrice: Int): Int =
      calculateSellingPrice(buyingPrice, ProductType.ACCESSORY, 20, RoundingRule.CEIL_10)

  fun calculateRawWithMargin(
      buyingPrice: Int,
      type: ProductType,
      customMarginPercent: Int? = null
  ): Double {
    if (buyingPrice <= 0) return 0.0
    val marginPercent = customMarginPercent ?: type.defaultMarginPercent
    val multiplier = BigDecimal.ONE.add(
        BigDecimal.valueOf(marginPercent.toLong()).divide(BigDecimal.valueOf(100))
    )
    return BigDecimal.valueOf(buyingPrice.toLong())
        .multiply(multiplier)
        .setScale(2, RoundingMode.HALF_UP)
        .toDouble()
  }

  fun calculateProfitPercentage(buyingPrice: Int, sellingPrice: Int): Double {
    if (buyingPrice <= 0) return 0.0
    return ((sellingPrice - buyingPrice).toDouble() / buyingPrice.toDouble()) * 100.0
  }
}

object CatalogJsonSerializer {
  fun parseCatalogJson(rawText: String): List<ProductEntity> {
    val cleaned = extractJsonObjectString(rawText)
    if (cleaned.isBlank()) return emptyList()
    val root = JSONObject(cleaned)
    val results = mutableListOf<ProductEntity>()
    val usedIds = mutableSetOf<String>()
    val now = System.currentTimeMillis()

    val phonesObj = findCaseInsensitiveObject(root, "phones")
    if (phonesObj != null) {
      val brandKeys = phonesObj.keys()
      while (brandKeys.hasNext()) {
        val rawBrandKey = brandKeys.next()
        val brand = rawBrandKey.trim()
        if (brand.isEmpty()) continue
        val arr = phonesObj.optJSONArray(rawBrandKey) ?: continue
        for (i in 0 until arr.length()) {
          val item = arr.optJSONObject(i) ?: continue
          val model = item.optString("model", item.optString("name", "")).trim()
          if (model.isEmpty()) continue
          val buying = parseFlexiblePrice(item, "buyingPrice", "cost", "buy")
          val defaultSelling = PricingCalculator.calculatePhoneSellingPrice(buying)
          val rawSelling = parseFlexiblePrice(item, "sellingPrice", "price", "sell")
          val selling = if (rawSelling > 0) rawSelling else defaultSelling
          val rawId = item.optString("id", "").trim()
          val baseId = if (rawId.isNotEmpty()) {
            if (rawId.startsWith("phone_", ignoreCase = true)) rawId else "phone_${brand.lowercase()}_$rawId"
          } else {
            "phone_${brand.lowercase()}_${model.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
          }
          val uniqueId = ensureUniqueId(baseId, usedIds)
          results.add(
              ProductEntity(
                  id = uniqueId,
                  type = ProductType.PHONE.key,
                  groupName = brand,
                  title = model,
                  buyingPrice = buying,
                  sellingPrice = selling,
                  updatedAt = now
              )
          )
        }
      }
    }

    val accessoriesObj = findCaseInsensitiveObject(root, "accessories")
    if (accessoriesObj != null) {
      val categoryKeys = accessoriesObj.keys()
      while (categoryKeys.hasNext()) {
        val rawCategoryKey = categoryKeys.next()
        val category = rawCategoryKey.trim()
        if (category.isEmpty()) continue
        val arr = accessoriesObj.optJSONArray(rawCategoryKey) ?: continue
        for (i in 0 until arr.length()) {
          val item = arr.optJSONObject(i) ?: continue
          val name = item.optString("name", item.optString("model", "")).trim()
          if (name.isEmpty()) continue
          val buying = parseFlexiblePrice(item, "buyingPrice", "cost", "buy")
          val defaultSelling = PricingCalculator.calculateAccessorySellingPrice(buying)
          val rawSelling = parseFlexiblePrice(item, "sellingPrice", "price", "sell")
          val selling = if (rawSelling > 0) rawSelling else defaultSelling
          val rawId = item.optString("id", "").trim()
          val legacyPrefix = "accessory_${category.lowercase()}_"
          val normalizedRawId = if (rawId.startsWith(legacyPrefix, ignoreCase = true)) {
            rawId.substring(legacyPrefix.length)
          } else {
            rawId
          }
          val baseId = if (normalizedRawId.isNotEmpty()) {
            if (normalizedRawId.startsWith("acc_", ignoreCase = true)) {
              normalizedRawId
            } else {
              "acc_${category.lowercase()}_$normalizedRawId"
            }
          } else {
            "acc_${category.lowercase()}_${name.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
          }
          val uniqueId = ensureUniqueId(baseId, usedIds)
          results.add(
              ProductEntity(
                  id = uniqueId,
                  type = ProductType.ACCESSORY.key,
                  groupName = category,
                  title = name,
                  buyingPrice = buying,
                  sellingPrice = selling,
                  updatedAt = now
              )
          )
        }
      }
    }

    return results
  }

  fun serializeCatalogToJson(products: List<ProductEntity>): String {
    val root = JSONObject()
    val phonesObj = JSONObject()
    val accessoriesObj = JSONObject()

    val phonesByBrand = products
        .filter { it.productType == ProductType.PHONE }
        .groupBy { it.groupName.trim().lowercase() }
        .values
        .map { items ->
          val canonicalBrand = items.firstOrNull { it.groupName.isNotBlank() }?.groupName?.trim() ?: "Other"
          canonicalBrand to items
        }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.first })

    for ((brand, items) in phonesByBrand) {
      val arr = JSONArray()
      items.sortedWith(compareBy({ it.sellingPrice }, { it.title.lowercase() })).forEach { phone ->
        val obj = JSONObject()
        val shortId = phone.id
            .removePrefix("phone_${brand.lowercase()}_")
            .ifEmpty { phone.id }
        obj.put("id", shortId)
        obj.put("model", phone.title)
        obj.put("buyingPrice", phone.buyingPrice)
        obj.put("sellingPrice", phone.sellingPrice)
        arr.put(obj)
      }
      phonesObj.put(brand, arr)
    }

    val accessoriesByCategory = products
        .filter { it.productType == ProductType.ACCESSORY }
        .groupBy { it.groupName.trim().lowercase() }
        .values
        .map { items ->
          val canonicalCategory = items.firstOrNull { it.groupName.isNotBlank() }?.groupName?.trim() ?: "Other"
          canonicalCategory to items
        }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.first })

    for ((category, items) in accessoriesByCategory) {
      val arr = JSONArray()
      items.sortedWith(compareBy({ it.sellingPrice }, { it.title.lowercase() })).forEach { acc ->
        val obj = JSONObject()
        val lowerCat = category.lowercase()
        val shortId = acc.id
            .removePrefix("acc_${lowerCat}_")
            .removePrefix("accessory_${lowerCat}_")
            .ifEmpty { acc.id }
        obj.put("id", shortId)
        obj.put("name", acc.title)
        obj.put("buyingPrice", acc.buyingPrice)
        obj.put("sellingPrice", acc.sellingPrice)
        arr.put(obj)
      }
      accessoriesObj.put(category, arr)
    }

    root.put("phones", phonesObj)
    root.put("accessories", accessoriesObj)
    return root.toString(2)
  }

  /**
   * Computes a canonical content signature for a product list (ignoring timestamps)
   * so the app can detect when a Google Doc has been edited remotely.
   */
  fun computeCatalogFingerprint(products: List<ProductEntity>): String {
    return products
        .sortedWith(compareBy({ it.type }, { it.groupName.lowercase() }, { it.title.lowercase() }, { it.id }))
        .joinToString(separator = "|") {
          "${it.type}:${it.groupName.trim()}:${it.title.trim()}:${it.buyingPrice}:${it.sellingPrice}"
        }
  }

  private fun ensureUniqueId(baseId: String, usedIds: MutableSet<String>): String {
    var candidate = baseId
    var counter = 2
    while (!usedIds.add(candidate)) {
      candidate = "${baseId}_$counter"
      counter++
    }
    return candidate
  }

  private fun findCaseInsensitiveObject(root: JSONObject, targetKey: String): JSONObject? {
    root.optJSONObject(targetKey)?.let { return it }
    val keys = root.keys()
    while (keys.hasNext()) {
      val k = keys.next()
      if (k.equals(targetKey, ignoreCase = true)) {
        return root.optJSONObject(k)
      }
    }
    return null
  }

  private fun parseFlexiblePrice(item: JSONObject, vararg keys: String): Int {
    val numberRegex = Regex("""-?\d+(?:\.\d+)?""")
    for (k in keys) {
      if (item.has(k) && !item.isNull(k)) {
        val raw = item.opt(k)
        if (raw is Number) {
          val d = raw.toDouble()
          if (d >= 0.0) return d.toInt()
          continue
        }
        val strVal = item.optString(k, "").replace(",", "")
        val match = numberRegex.find(strVal)
        val parsedDouble = match?.value?.toDoubleOrNull()
        if (parsedDouble != null && parsedDouble >= 0.0) {
          return parsedDouble.toInt()
        }
      }
    }
    return 0
  }

  private fun extractJsonObjectString(raw: String): String {
    val normalizedQuotes = raw
        .replace("\uFEFF", "")
        .replace("\u200B", "")
        .replace('\u00A0', ' ')
        .replace('“', '"')
        .replace('”', '"')
        .replace('„', '"')
        .replace('‘', '\'')
        .replace('’', '\'')
        .trim()
    val firstBrace = normalizedQuotes.indexOf('{')
    val lastBrace = normalizedQuotes.lastIndexOf('}')
    val sliced = if (firstBrace != -1 && lastBrace != -1 && lastBrace > firstBrace) {
      normalizedQuotes.substring(firstBrace, lastBrace + 1)
    } else {
      normalizedQuotes
    }
    // Tolerate trailing commas before '}' or ']' when users manually edit the Google Doc
    return sliced.replace(Regex(",\\s*([}\\]])"), "$1")
  }
}
