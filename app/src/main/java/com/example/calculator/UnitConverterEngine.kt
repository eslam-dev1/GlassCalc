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

  private val BD_100 = BigDecimal("100")
  private val BD_1000 = BigDecimal("1000")
  private val BD_1000000 = BigDecimal("1000000")
  private val BD_MILE_IN_METERS = BigDecimal("1609.344")
  private val BD_YARD_IN_METERS = BigDecimal("0.9144")
  private val BD_FOOT_IN_METERS = BigDecimal("0.3048")
  private val BD_INCH_IN_METERS = BigDecimal("0.0254")
  private val BD_LB_IN_GRAMS = BigDecimal("453.59237")
  private val BD_OZ_IN_GRAMS = BigDecimal("28.349523125")
  private val MC_10 = MathContext(10, RoundingMode.HALF_UP)
  private val MC_12 = MathContext(12, RoundingMode.HALF_UP)
  private val MC_6 = MathContext(6, RoundingMode.HALF_UP)

  suspend fun fetchLiveRates(): Map<String, Double> {
    return withContext(Dispatchers.IO) {
      var connection: HttpURLConnection? = null
      try {
        val url = URL("https://open.er-api.com/v6/latest/USD")
        connection =
          (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5000
            readTimeout = 5000
          }
        if (connection.responseCode == 200) {
          val responseStr =
            BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
          val json = JSONObject(responseStr)
          val ratesObj = json.optJSONObject("rates") ?: return@withContext defaultRates
          val map = HashMap<String, Double>(ratesObj.length())
          val keys = ratesObj.keys()
          while (keys.hasNext()) {
            val key = keys.next()
            val value = ratesObj.optDouble(key, Double.NaN)
            if (value.isFinite() && value > 0.0) {
              map[key.lowercase(Locale.US)] = value
            }
          }
          if (map.isNotEmpty()) map else defaultRates
        } else {
          defaultRates
        }
      } catch (_: Exception) {
        defaultRates
      } finally {
        connection?.disconnect()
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
        UnitCategory.CURRENCY ->
          convertCurrency(
            bd,
            fromUnitId,
            toUnitId,
            if (liveRates.isNullOrEmpty()) defaultRates else liveRates,
          )
      }
    } catch (_: Exception) {
      "0"
    }
  }

  private fun convertLength(value: BigDecimal, from: String, to: String): String {
    val meters =
      when (from) {
        "m" -> value
        "km" -> value.multiply(BD_1000)
        "cm" -> value.divide(BD_100, 12, RoundingMode.HALF_UP)
        "mm" -> value.divide(BD_1000, 12, RoundingMode.HALF_UP)
        "mi" -> value.multiply(BD_MILE_IN_METERS)
        "yd" -> value.multiply(BD_YARD_IN_METERS)
        "ft" -> value.multiply(BD_FOOT_IN_METERS)
        "in" -> value.multiply(BD_INCH_IN_METERS)
        else -> value
      }

    val result =
      when (to) {
        "m" -> meters
        "km" -> meters.divide(BD_1000, 12, RoundingMode.HALF_UP)
        "cm" -> meters.multiply(BD_100)
        "mm" -> meters.multiply(BD_1000)
        "mi" -> meters.divide(BD_MILE_IN_METERS, 12, RoundingMode.HALF_UP)
        "yd" -> meters.divide(BD_YARD_IN_METERS, 12, RoundingMode.HALF_UP)
        "ft" -> meters.divide(BD_FOOT_IN_METERS, 12, RoundingMode.HALF_UP)
        "in" -> meters.divide(BD_INCH_IN_METERS, 12, RoundingMode.HALF_UP)
        else -> meters
      }

    return formatResult(result)
  }

  private fun convertWeight(value: BigDecimal, from: String, to: String): String {
    val grams =
      when (from) {
        "kg" -> value.multiply(BD_1000)
        "g" -> value
        "mg" -> value.divide(BD_1000, 12, RoundingMode.HALF_UP)
        "lb" -> value.multiply(BD_LB_IN_GRAMS)
        "oz" -> value.multiply(BD_OZ_IN_GRAMS)
        "t" -> value.multiply(BD_1000000)
        else -> value
      }

    val result =
      when (to) {
        "kg" -> grams.divide(BD_1000, 12, RoundingMode.HALF_UP)
        "g" -> grams
        "mg" -> grams.multiply(BD_1000)
        "lb" -> grams.divide(BD_LB_IN_GRAMS, 12, RoundingMode.HALF_UP)
        "oz" -> grams.divide(BD_OZ_IN_GRAMS, 12, RoundingMode.HALF_UP)
        "t" -> grams.divide(BD_1000000, 12, RoundingMode.HALF_UP)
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

    return formatResult(BigDecimal(resDbl, MC_10))
  }

  private fun convertCurrency(
    value: BigDecimal,
    from: String,
    to: String,
    rates: Map<String, Double>,
  ): String {
    val fromRate = rates[from.lowercase(Locale.US)] ?: 1.0
    val toRate = rates[to.lowercase(Locale.US)] ?: 1.0
    if (fromRate <= 0.0) return "0"

    val inUsd = value.divide(BigDecimal.valueOf(fromRate), 12, RoundingMode.HALF_UP)
    val result = inUsd.multiply(BigDecimal.valueOf(toRate), MC_12)
    return formatResult(result)
  }

  private fun formatResult(value: BigDecimal): String {
    if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
    val stripped = value.stripTrailingZeros()
    val absDbl = abs(stripped.toDouble())
    if (absDbl >= 1e12 || (absDbl > 0.0 && absDbl < 1e-6)) {
      return stripped.round(MC_6).toString()
    }
    return stripped.toPlainString()
  }
}
