package com.example.calculator

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.abs

enum class UnitCategory(val title: String) {
  LENGTH("Length"),
  WEIGHT("Weight"),
  TEMPERATURE("Temperature"),
  CURRENCY("Currency"),
}

data class UnitItem(
  val id: String,
  val label: String,
  val symbol: String,
)

object UnitDefinitions {
  val lengthUnits =
    listOf(
      UnitItem("m", "Meter", "m"),
      UnitItem("km", "Kilometer", "km"),
      UnitItem("cm", "Centimeter", "cm"),
      UnitItem("mm", "Millimeter", "mm"),
      UnitItem("mi", "Mile", "mi"),
      UnitItem("yd", "Yard", "yd"),
      UnitItem("ft", "Foot", "ft"),
      UnitItem("in", "Inch", "in"),
    )

  val weightUnits =
    listOf(
      UnitItem("kg", "Kilogram", "kg"),
      UnitItem("g", "Gram", "g"),
      UnitItem("mg", "Milligram", "mg"),
      UnitItem("lb", "Pound", "lb"),
      UnitItem("oz", "Ounce", "oz"),
      UnitItem("t", "Metric Ton", "t"),
    )

  val temperatureUnits =
    listOf(
      UnitItem("c", "Celsius", "°C"),
      UnitItem("f", "Fahrenheit", "°F"),
      UnitItem("k", "Kelvin", "K"),
    )

  val currencyUnits =
    listOf(
      UnitItem("usd", "US Dollar", "$"),
      UnitItem("eur", "Euro", "€"),
      UnitItem("gbp", "British Pound", "£"),
      UnitItem("jpy", "Japanese Yen", "¥"),
      UnitItem("cad", "Canadian Dollar", "C$"),
      UnitItem("aud", "Australian Dollar", "A$"),
      UnitItem("chf", "Swiss Franc", "CHF"),
      UnitItem("inr", "Indian Rupee", "₹"),
      UnitItem("cny", "Chinese Yuan", "¥"),
    )

  fun getUnits(category: UnitCategory): List<UnitItem> =
    when (category) {
      UnitCategory.LENGTH -> lengthUnits
      UnitCategory.WEIGHT -> weightUnits
      UnitCategory.TEMPERATURE -> temperatureUnits
      UnitCategory.CURRENCY -> currencyUnits
    }
}

object UnitConverterEngine {

  private val defaultRates =
    mapOf(
      "usd" to 1.0,
      "eur" to 0.92,
      "gbp" to 0.78,
      "jpy" to 155.0,
      "cad" to 1.38,
      "aud" to 1.52,
      "chf" to 0.89,
      "inr" to 83.5,
      "cny" to 7.25,
    )

  suspend fun fetchLiveRates(): Map<String, Double> {
    return withContext(Dispatchers.IO) {
      try {
        val url = URL("https://open.er-api.com/v6/latest/USD")
        val connection = (url.openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = 5000
          readTimeout = 5000
        }
        if (connection.responseCode == 200) {
          val reader = BufferedReader(InputStreamReader(connection.inputStream))
          val responseStr = reader.use { it.readText() }
          val json = JSONObject(responseStr)
          val ratesObj = json.optJSONObject("rates") ?: return@withContext defaultRates
          val map = mutableMapOf<String, Double>()
          val keys = ratesObj.keys()
          while (keys.hasNext()) {
            val key = keys.next()
            map[key.lowercase(Locale.US)] = ratesObj.optDouble(key, 1.0)
          }
          if (map.isNotEmpty()) map else defaultRates
        } else {
          defaultRates
        }
      } catch (_: Exception) {
        defaultRates
      }
    }
  }

  fun convert(
    valueStr: String,
    category: UnitCategory,
    fromUnitId: String,
    toUnitId: String,
    liveRates: Map<String, Double>? = null,
  ): String {
    val trimmed = valueStr.trim()
    if (trimmed.isEmpty()) return "0"
    val bd = trimmed.toBigDecimalOrNull() ?: return "0"

    return try {
      when (category) {
        UnitCategory.LENGTH -> convertLength(bd, fromUnitId, toUnitId)
        UnitCategory.WEIGHT -> convertWeight(bd, fromUnitId, toUnitId)
        UnitCategory.TEMPERATURE -> convertTemperature(bd, fromUnitId, toUnitId)
        UnitCategory.CURRENCY -> convertCurrency(bd, fromUnitId, toUnitId, liveRates ?: defaultRates)
      }
    } catch (_: Exception) {
      "0"
    }
  }

  private fun convertLength(value: BigDecimal, from: String, to: String): String {
    val meters =
      when (from) {
        "m" -> value
        "km" -> value.multiply(BigDecimal("1000"))
        "cm" -> value.divide(BigDecimal("100"), 12, RoundingMode.HALF_UP)
        "mm" -> value.divide(BigDecimal("1000"), 12, RoundingMode.HALF_UP)
        "mi" -> value.multiply(BigDecimal("1609.344"))
        "yd" -> value.multiply(BigDecimal("0.9144"))
        "ft" -> value.multiply(BigDecimal("0.3048"))
        "in" -> value.multiply(BigDecimal("0.0254"))
        else -> value
      }

    val result =
      when (to) {
        "m" -> meters
        "km" -> meters.divide(BigDecimal("1000"), 12, RoundingMode.HALF_UP)
        "cm" -> meters.multiply(BigDecimal("100"))
        "mm" -> meters.multiply(BigDecimal("1000"))
        "mi" -> meters.divide(BigDecimal("1609.344"), 12, RoundingMode.HALF_UP)
        "yd" -> meters.divide(BigDecimal("0.9144"), 12, RoundingMode.HALF_UP)
        "ft" -> meters.divide(BigDecimal("0.3048"), 12, RoundingMode.HALF_UP)
        "in" -> meters.divide(BigDecimal("0.0254"), 12, RoundingMode.HALF_UP)
        else -> meters
      }

    return formatResult(result)
  }

  private fun convertWeight(value: BigDecimal, from: String, to: String): String {
    val grams =
      when (from) {
        "kg" -> value.multiply(BigDecimal("1000"))
        "g" -> value
        "mg" -> value.divide(BigDecimal("1000"), 12, RoundingMode.HALF_UP)
        "lb" -> value.multiply(BigDecimal("453.59237"))
        "oz" -> value.multiply(BigDecimal("28.349523125"))
        "t" -> value.multiply(BigDecimal("1000000"))
        else -> value
      }

    val result =
      when (to) {
        "kg" -> grams.divide(BigDecimal("1000"), 12, RoundingMode.HALF_UP)
        "g" -> grams
        "mg" -> grams.multiply(BigDecimal("1000"))
        "lb" -> grams.divide(BigDecimal("453.59237"), 12, RoundingMode.HALF_UP)
        "oz" -> grams.divide(BigDecimal("28.349523125"), 12, RoundingMode.HALF_UP)
        "t" -> grams.divide(BigDecimal("1000000"), 12, RoundingMode.HALF_UP)
        else -> grams
      }

    return formatResult(result)
  }

  private fun convertTemperature(value: BigDecimal, from: String, to: String): String {
    val vDbl = value.toDouble()
    val celsius =
      when (from) {
        "c" -> vDbl
        "f" -> (vDbl - 32.0) * 5.0 / 9.0
        "k" -> vDbl - 273.15
        else -> vDbl
      }

    val resDbl =
      when (to) {
        "c" -> celsius
        "f" -> celsius * 9.0 / 5.0 + 32.0
        "k" -> celsius + 273.15
        else -> celsius
      }

    return formatResult(BigDecimal(resDbl, MathContext(10, RoundingMode.HALF_UP)))
  }

  private fun convertCurrency(
    value: BigDecimal,
    from: String,
    to: String,
    rates: Map<String, Double>,
  ): String {
    val fromRate = rates[from.lowercase(Locale.US)] ?: 1.0
    val toRate = rates[to.lowercase(Locale.US)] ?: 1.0

    val inUsd = value.divide(BigDecimal(fromRate), 12, RoundingMode.HALF_UP)
    val result = inUsd.multiply(BigDecimal(toRate), MathContext(12, RoundingMode.HALF_UP))
    return formatResult(result)
  }

  private fun formatResult(value: BigDecimal): String {
    if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
    val stripped = value.stripTrailingZeros()
    val absDbl = abs(stripped.toDouble())
    if (absDbl >= 1e12 || (absDbl > 0.0 && absDbl < 1e-6)) {
      return stripped.round(MathContext(6, RoundingMode.HALF_UP)).toString()
    }
    return stripped.toPlainString()
  }
}
