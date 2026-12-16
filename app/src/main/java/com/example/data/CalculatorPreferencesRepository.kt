package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.calculator.CalculationRecord
import com.example.util.HapticIntensity
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.calculatorDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "glasscalc_prefs")

class CalculatorPreferencesRepository(private val context: Context) {

  private val safeData: Flow<Preferences> =
    context.calculatorDataStore.data.catch { exception ->
      if (exception is IOException) {
        emit(emptyPreferences())
      } else {
        throw exception
      }
    }

  val isDarkThemeFlow: Flow<Boolean?> =
    safeData.map { prefs -> prefs[KEY_DARK_THEME] }

  val isScientificModeFlow: Flow<Boolean> =
    safeData.map { prefs -> prefs[KEY_SCIENTIFIC_MODE] ?: false }

  val isRadModeFlow: Flow<Boolean> =
    safeData.map { prefs -> prefs[KEY_RAD_MODE] ?: false }

  val isSoundEnabledFlow: Flow<Boolean> =
    safeData.map { prefs -> prefs[KEY_SOUND_ENABLED] ?: true }

  val isHapticsEnabledFlow: Flow<Boolean> =
    safeData.map { prefs -> prefs[KEY_HAPTICS_ENABLED] ?: true }

  val hapticIntensityFlow: Flow<HapticIntensity> =
    safeData.map { prefs ->
      HapticIntensity.fromLevel(prefs[KEY_HAPTIC_INTENSITY] ?: HapticIntensity.MEDIUM.level)
    }

  val isNotificationsEnabledFlow: Flow<Boolean> =
    safeData.map { prefs -> prefs[KEY_NOTIFICATIONS_ENABLED] ?: false }

  val isHighIntensityGlassFlow: Flow<Boolean> =
    safeData.map { prefs -> prefs[KEY_HIGH_INTENSITY_GLASS] ?: false }

  val historyFlow: Flow<List<CalculationRecord>> =
    safeData
      .map { prefs -> prefs[KEY_HISTORY_JSON].orEmpty() }
      .distinctUntilChanged()
      .map { raw -> parseHistory(raw) }

  val cachedRatesFlow: Flow<Map<String, Double>> =
    safeData
      .map { prefs -> prefs[KEY_RATES_JSON].orEmpty() }
      .distinctUntilChanged()
      .map { raw -> parseRates(raw) }

  suspend fun setDarkTheme(isDark: Boolean?) {
    updateCachedThemeMode(context, isDark)
    context.calculatorDataStore.edit { prefs ->
      if (isDark == null) {
        prefs.remove(KEY_DARK_THEME)
      } else {
        prefs[KEY_DARK_THEME] = isDark
      }
    }
  }

  suspend fun setScientificMode(enabled: Boolean) {
    context.calculatorDataStore.edit { prefs -> prefs[KEY_SCIENTIFIC_MODE] = enabled }
  }

  suspend fun setRadMode(isRad: Boolean) {
    context.calculatorDataStore.edit { prefs -> prefs[KEY_RAD_MODE] = isRad }
  }

  suspend fun setSoundEnabled(enabled: Boolean) {
    context.calculatorDataStore.edit { prefs -> prefs[KEY_SOUND_ENABLED] = enabled }
  }

  suspend fun setHapticsEnabled(enabled: Boolean) {
    context.calculatorDataStore.edit { prefs -> prefs[KEY_HAPTICS_ENABLED] = enabled }
  }

  suspend fun setHapticIntensity(intensity: HapticIntensity) {
    context.calculatorDataStore.edit { prefs -> prefs[KEY_HAPTIC_INTENSITY] = intensity.level }
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    context.calculatorDataStore.edit { prefs -> prefs[KEY_NOTIFICATIONS_ENABLED] = enabled }
  }

  suspend fun setHighIntensityGlass(enabled: Boolean) {
    updateCachedHighIntensity(context, enabled)
    context.calculatorDataStore.edit { prefs -> prefs[KEY_HIGH_INTENSITY_GLASS] = enabled }
  }

  suspend fun addHistoryEntry(record: CalculationRecord) {
    context.calculatorDataStore.edit { prefs ->
      val existing = parseHistory(prefs[KEY_HISTORY_JSON].orEmpty())
      val updated = (listOf(record) + existing).take(MAX_HISTORY_ITEMS)
      prefs[KEY_HISTORY_JSON] = serializeHistory(updated)
    }
  }

  suspend fun deleteHistoryEntry(id: String) {
    context.calculatorDataStore.edit { prefs ->
      val existing = parseHistory(prefs[KEY_HISTORY_JSON].orEmpty())
      val updated = existing.filterNot { it.id == id }
      prefs[KEY_HISTORY_JSON] = serializeHistory(updated)
    }
  }

  suspend fun restoreHistory(records: List<CalculationRecord>) {
    context.calculatorDataStore.edit { prefs ->
      prefs[KEY_HISTORY_JSON] = serializeHistory(records.take(MAX_HISTORY_ITEMS))
    }
  }

  suspend fun clearHistory() {
    context.calculatorDataStore.edit { prefs -> prefs.remove(KEY_HISTORY_JSON) }
  }

  fun exportHistoryPrettyJson(records: List<CalculationRecord>): String {
    val root = JSONObject()
    root.put("app", "GlassCalc")
    root.put("exportedAtMillis", System.currentTimeMillis())
    root.put("count", records.size)
    val items = JSONArray()
    records.forEach { record ->
      items.put(
        JSONObject().apply {
          put("id", record.id)
          put("expression", record.expression)
          put("result", record.result)
          put("timestampMillis", record.timestampMillis)
        }
      )
    }
    root.put("history", items)
    return root.toString(2)
  }

  suspend fun saveCurrencyRates(rates: Map<String, Double>) {
    if (rates.isEmpty()) return
    val json = JSONObject()
    rates.forEach { (code, rate) -> json.put(code, rate) }
    context.calculatorDataStore.edit { prefs -> prefs[KEY_RATES_JSON] = json.toString() }
  }

  private fun parseRates(raw: String): Map<String, Double> {
    if (raw.isBlank()) return emptyMap()
    return try {
      val json = JSONObject(raw)
      buildMap {
        val keys = json.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val v = json.optDouble(k, Double.NaN)
          if (v.isFinite() && v > 0.0) put(k, v)
        }
      }
    } catch (_: Exception) {
      emptyMap()
    }
  }

  private fun parseHistory(json: String): List<CalculationRecord> {
    if (json.isBlank()) return emptyList()
    return try {
      val array = JSONArray(json)
      buildList {
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val id = obj.optString("id")
          val expression = obj.optString("expression")
          val result = obj.optString("result")
          val ts = obj.optLong("timestampMillis", 0L)
          if (expression.isNotEmpty() && result.isNotEmpty()) {
            add(CalculationRecord(id = id, expression = expression, result = result, timestampMillis = ts))
          }
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun serializeHistory(records: List<CalculationRecord>): String {
    val array = JSONArray()
    records.forEach { record ->
      array.put(
        JSONObject().apply {
          put("id", record.id)
          put("expression", record.expression)
          put("result", record.result)
          put("timestampMillis", record.timestampMillis)
        }
      )
    }
    return array.toString()
  }

  companion object {
    private const val FAST_PREFS_NAME = "glasscalc_fast_cache"
    private const val FAST_KEY_DARK_THEME = "fast_dark_theme"
    private const val FAST_KEY_HIGH_INTENSITY = "fast_high_intensity"

    private val KEY_DARK_THEME = booleanPreferencesKey("dark_theme")
    private val KEY_SCIENTIFIC_MODE = booleanPreferencesKey("scientific_mode")
    private val KEY_RAD_MODE = booleanPreferencesKey("rad_mode")
    private val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    private val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    private val KEY_HAPTIC_INTENSITY = intPreferencesKey("haptic_intensity")
    private val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    private val KEY_HIGH_INTENSITY_GLASS = booleanPreferencesKey("high_intensity_glass")
    private val KEY_HISTORY_JSON = stringPreferencesKey("history_json")
    private val KEY_RATES_JSON = stringPreferencesKey("currency_rates_json")
    private const val MAX_HISTORY_ITEMS = 50

    fun getCachedThemeMode(context: Context): Boolean? {
      val prefs = context.getSharedPreferences(FAST_PREFS_NAME, Context.MODE_PRIVATE)
      return if (prefs.contains(FAST_KEY_DARK_THEME)) {
        prefs.getBoolean(FAST_KEY_DARK_THEME, false)
      } else {
        null
      }
    }

    fun getCachedHighIntensity(context: Context): Boolean {
      val prefs = context.getSharedPreferences(FAST_PREFS_NAME, Context.MODE_PRIVATE)
      return prefs.getBoolean(FAST_KEY_HIGH_INTENSITY, false)
    }

    fun updateCachedThemeMode(context: Context, isDark: Boolean?) {
      context.getSharedPreferences(FAST_PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
        if (isDark == null) remove(FAST_KEY_DARK_THEME) else putBoolean(FAST_KEY_DARK_THEME, isDark)
        apply()
      }
    }

    fun updateCachedHighIntensity(context: Context, enabled: Boolean) {
      context.getSharedPreferences(FAST_PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
        putBoolean(FAST_KEY_HIGH_INTENSITY, enabled)
        apply()
      }
    }
  }
}
