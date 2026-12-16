package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.calculator.CalculationRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.calculatorDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "glasscalc_prefs")

class CalculatorPreferencesRepository(private val context: Context) {

  val isDarkThemeFlow: Flow<Boolean?> =
    context.calculatorDataStore.data.map { prefs -> prefs[KEY_DARK_THEME] }

  val isScientificModeFlow: Flow<Boolean> =
    context.calculatorDataStore.data.map { prefs -> prefs[KEY_SCIENTIFIC_MODE] ?: false }

  val isRadModeFlow: Flow<Boolean> =
    context.calculatorDataStore.data.map { prefs -> prefs[KEY_RAD_MODE] ?: false }

  val isSoundEnabledFlow: Flow<Boolean> =
    context.calculatorDataStore.data.map { prefs -> prefs[KEY_SOUND_ENABLED] ?: true }

  val isHapticsEnabledFlow: Flow<Boolean> =
    context.calculatorDataStore.data.map { prefs -> prefs[KEY_HAPTICS_ENABLED] ?: true }

  val historyFlow: Flow<List<CalculationRecord>> =
    context.calculatorDataStore.data.map { prefs ->
      val raw = prefs[KEY_HISTORY_JSON].orEmpty()
      parseHistory(raw)
    }

  suspend fun setDarkTheme(isDark: Boolean) {
    context.calculatorDataStore.edit { prefs -> prefs[KEY_DARK_THEME] = isDark }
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
    private val KEY_DARK_THEME = booleanPreferencesKey("dark_theme")
    private val KEY_SCIENTIFIC_MODE = booleanPreferencesKey("scientific_mode")
    private val KEY_RAD_MODE = booleanPreferencesKey("rad_mode")
    private val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    private val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    private val KEY_HISTORY_JSON = stringPreferencesKey("history_json")
    private const val MAX_HISTORY_ITEMS = 50
  }
}
