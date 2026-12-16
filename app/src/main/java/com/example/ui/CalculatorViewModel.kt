package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.calculator.AngleMode
import com.example.calculator.CalculationRecord
import com.example.calculator.CalculatorEngine
import com.example.calculator.EngineState
import com.example.calculator.Operator
import com.example.calculator.SciFunction
import com.example.calculator.SpokenMathParser
import com.example.calculator.UnitCategory
import com.example.calculator.UnitConverterEngine
import com.example.data.CalculatorPreferencesRepository
import com.example.util.CalculatorSoundManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CalculatorMode {
  STANDARD,
  SCIENTIFIC,
  GRAPH,
  CONVERTER,
}

data class CalculatorUiState(
  val engine: EngineState = EngineState(),
  val history: List<CalculationRecord> = emptyList(),
  val isDarkTheme: Boolean? = null,
  val mode: CalculatorMode = CalculatorMode.STANDARD,
  val angleMode: AngleMode = AngleMode.DEG,
  val isInverseMode: Boolean = false,
  val isHistoryOpen: Boolean = false,
  val isProDrawerOpen: Boolean = false,
  val hasUndoSnapshot: Boolean = false,
  val graphFunctions: List<GraphFunctionEntry> = DefaultGraphFunctions,
  val selectedGraphFunctionId: String = "f",
  val converterCategory: UnitCategory = UnitCategory.LENGTH,
  val converterFromUnit: String = "m",
  val converterToUnit: String = "km",
  val converterInput: String = "1",
  val liveCurrencyRates: Map<String, Double> = emptyMap(),
  val isSoundEnabled: Boolean = true,
  val isHapticsEnabled: Boolean = true,
) {
  val isScientificMode: Boolean
    get() = mode == CalculatorMode.SCIENTIFIC

  val isGraphMode: Boolean
    get() = mode == CalculatorMode.GRAPH

  val isConverterMode: Boolean
    get() = mode == CalculatorMode.CONVERTER
}

private val DefaultGraphFunctions =
  listOf(
    GraphFunctionEntry(id = "f", label = "f(x)", expression = "sin(x)", isVisible = true),
    GraphFunctionEntry(id = "g", label = "g(x)", expression = "0.25x^2 - 1", isVisible = true),
    GraphFunctionEntry(id = "h", label = "h(x)", expression = "", isVisible = false),
  )

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

  private val engine = CalculatorEngine()
  private val repository = CalculatorPreferencesRepository(application.applicationContext)

  private val engineState = MutableStateFlow(EngineState())
  private val modeState = MutableStateFlow(CalculatorMode.STANDARD)
  private val historyOpenState = MutableStateFlow(false)
  private val proDrawerOpenState = MutableStateFlow(false)
  private val inverseModeState = MutableStateFlow(false)
  private val currentAngleMode = MutableStateFlow(AngleMode.DEG)
  private val lastClearedSnapshot = MutableStateFlow<List<CalculationRecord>>(emptyList())
  private val graphFunctionsState = MutableStateFlow(DefaultGraphFunctions)
  private val selectedGraphIdState = MutableStateFlow("f")

  private val converterCategoryState = MutableStateFlow(UnitCategory.LENGTH)
  private val converterFromState = MutableStateFlow("m")
  private val converterToState = MutableStateFlow("km")
  private val converterInputState = MutableStateFlow("1")
  private val liveRatesState = MutableStateFlow<Map<String, Double>>(emptyMap())

  init {
    viewModelScope.launch {
      val rad = repository.isRadModeFlow.first()
      currentAngleMode.value = if (rad) AngleMode.RAD else AngleMode.DEG
      val savedSci = repository.isScientificModeFlow.first()
      if (savedSci) {
        modeState.value = CalculatorMode.SCIENTIFIC
      }
      val rates = UnitConverterEngine.fetchLiveRates()
      liveRatesState.value = rates
    }
  }

  val uiState: StateFlow<CalculatorUiState> =
    combine(
      engineState,
      repository.historyFlow,
      repository.isDarkThemeFlow,
      modeState,
      repository.isRadModeFlow,
      inverseModeState,
      historyOpenState,
      proDrawerOpenState,
      lastClearedSnapshot,
      graphFunctionsState,
      selectedGraphIdState,
      converterCategoryState,
      converterFromState,
      converterToState,
      converterInputState,
      liveRatesState,
      repository.isSoundEnabledFlow,
      repository.isHapticsEnabledFlow,
    ) { values ->
      val eng = values[0] as EngineState
      @Suppress("UNCHECKED_CAST")
      val history = values[1] as List<CalculationRecord>
      val darkTheme = values[2] as Boolean?
      val mode = values[3] as CalculatorMode
      val isRad = values[4] as Boolean
      val invMode = values[5] as Boolean
      val historyOpen = values[6] as Boolean
      val proOpen = values[7] as Boolean
      @Suppress("UNCHECKED_CAST")
      val undoSnapshot = values[8] as List<CalculationRecord>
      @Suppress("UNCHECKED_CAST")
      val graphFns = values[9] as List<GraphFunctionEntry>
      val selectedGraphId = values[10] as String
      val convCat = values[11] as UnitCategory
      val convFrom = values[12] as String
      val convTo = values[13] as String
      val convInput = values[14] as String
      @Suppress("UNCHECKED_CAST")
      val rates = values[15] as Map<String, Double>
      val soundEnabled = values[16] as Boolean
      val hapticsEnabled = values[17] as Boolean

      val angle = if (isRad) AngleMode.RAD else AngleMode.DEG
      currentAngleMode.value = angle

      CalculatorUiState(
        engine = eng,
        history = history,
        isDarkTheme = darkTheme,
        mode = mode,
        angleMode = angle,
        isInverseMode = invMode,
        isHistoryOpen = historyOpen,
        isProDrawerOpen = proOpen,
        hasUndoSnapshot = undoSnapshot.isNotEmpty(),
        graphFunctions = graphFns,
        selectedGraphFunctionId = selectedGraphId,
        converterCategory = convCat,
        converterFromUnit = convFrom,
        converterToUnit = convTo,
        converterInput = convInput,
        liveCurrencyRates = rates,
        isSoundEnabled = soundEnabled,
        isHapticsEnabled = hapticsEnabled,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = CalculatorUiState(),
    )

  fun onSelectMode(newMode: CalculatorMode) {
    modeState.value = newMode
    if (newMode != CalculatorMode.GRAPH) {
      viewModelScope.launch { repository.setScientificMode(newMode == CalculatorMode.SCIENTIFIC) }
    }
  }

  fun onSelectGraphFunction(id: String) {
    selectedGraphIdState.value = id
  }

  fun onUpdateGraphExpression(id: String, expression: String) {
    graphFunctionsState.value =
      graphFunctionsState.value.map { fn ->
        if (fn.id == id) {
          fn.copy(expression = expression, isVisible = if (expression.isNotBlank()) true else fn.isVisible)
        } else {
          fn
        }
      }
  }

  fun onToggleGraphVisibility(id: String) {
    graphFunctionsState.value =
      graphFunctionsState.value.map { fn ->
        if (fn.id == id) fn.copy(isVisible = !fn.isVisible) else fn
      }
  }

  fun onDigit(digit: Char) {
    engineState.value = engine.onDigit(engineState.value, digit, currentAngleMode.value)
  }

  fun onDecimal() {
    engineState.value = engine.onDecimal(engineState.value, currentAngleMode.value)
  }

  fun onToggleSign() {
    engineState.value = engine.onToggleSign(engineState.value, currentAngleMode.value)
  }

  fun onPercent() {
    engineState.value = engine.onPercent(engineState.value, currentAngleMode.value)
  }

  fun onOperator(op: Operator) {
    engineState.value = engine.onOperator(engineState.value, op, currentAngleMode.value)
  }

  fun onOpenParen() {
    engineState.value = engine.onOpenParen(engineState.value, currentAngleMode.value)
  }

  fun onCloseParen() {
    engineState.value = engine.onCloseParen(engineState.value, currentAngleMode.value)
  }

  fun onFunction(func: SciFunction) {
    engineState.value = engine.onFunction(engineState.value, func, currentAngleMode.value)
  }

  fun onConstant(symbol: Char) {
    engineState.value = engine.onConstant(engineState.value, symbol, currentAngleMode.value)
  }

  fun onPower() {
    engineState.value = engine.onPower(engineState.value, currentAngleMode.value)
  }

  fun onTenPower() {
    engineState.value = engine.onTenPower(engineState.value, currentAngleMode.value)
  }

  fun onExpPower() {
    engineState.value = engine.onExpPower(engineState.value, currentAngleMode.value)
  }

  fun onFactorial() {
    engineState.value = engine.onFactorial(engineState.value, currentAngleMode.value)
  }

  fun onSquare() {
    engineState.value = engine.onSquare(engineState.value, currentAngleMode.value)
  }

  fun onSqrt() {
    engineState.value = engine.onSqrt(engineState.value, currentAngleMode.value)
  }

  fun onReciprocal() {
    engineState.value = engine.onReciprocal(engineState.value, currentAngleMode.value)
  }

  fun onEquals() {
    val result = engine.onEquals(engineState.value, System.currentTimeMillis(), currentAngleMode.value)
    engineState.value = result.state
    result.completedRecord?.let { record ->
      viewModelScope.launch { repository.addHistoryEntry(record) }
    }
  }

  fun onBackspace() {
    engineState.value = engine.onBackspace(engineState.value, currentAngleMode.value)
  }

  fun onClearEntry() {
    engineState.value = engine.onClearEntry(engineState.value, currentAngleMode.value)
  }

  fun onClearAll() {
    engineState.value = engine.onClearAll()
  }

  fun onVoiceResult(transcript: String): Boolean {
    val trimmed = transcript.trim()
    if (trimmed.isEmpty()) return false
    if (modeState.value == CalculatorMode.GRAPH) {
      val parsed = SpokenMathParser.parse(trimmed, allowVariableX = true)
      if (parsed.isBlank()) return false
      onUpdateGraphExpression(selectedGraphIdState.value, parsed)
      return true
    }
    val step = engine.onVoiceTranscript(trimmed, System.currentTimeMillis(), currentAngleMode.value)
    engineState.value = step.state
    step.completedRecord?.let { record ->
      viewModelScope.launch { repository.addHistoryEntry(record) }
    }
    return step.state.error == null
  }

  fun onSelectHistoryItem(record: CalculationRecord) {
    engineState.value = engine.onUseHistoryItem(record)
    historyOpenState.value = false
    if (modeState.value == CalculatorMode.GRAPH) {
      modeState.value = CalculatorMode.STANDARD
    }
  }

  fun onDeleteHistoryItem(id: String) {
    viewModelScope.launch { repository.deleteHistoryEntry(id) }
  }

  fun onClearHistoryWithUndo() {
    val snapshot = uiState.value.history
    if (snapshot.isEmpty()) return
    lastClearedSnapshot.value = snapshot
    viewModelScope.launch { repository.clearHistory() }
  }

  fun onUndoClearHistory() {
    val snapshot = lastClearedSnapshot.value
    if (snapshot.isEmpty()) return
    lastClearedSnapshot.value = emptyList()
    viewModelScope.launch { repository.restoreHistory(snapshot) }
  }

  fun dismissUndoSnapshot() {
    lastClearedSnapshot.value = emptyList()
  }

  fun onToggleTheme(currentlyDark: Boolean) {
    viewModelScope.launch { repository.setDarkTheme(!currentlyDark) }
  }

  fun onToggleAngleMode() {
    val next = if (currentAngleMode.value == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
    currentAngleMode.value = next
    engineState.value = engine.onAngleModeChanged(engineState.value, next)
    viewModelScope.launch { repository.setRadMode(next == AngleMode.RAD) }
  }

  fun onToggleInverseMode() {
    inverseModeState.value = !inverseModeState.value
  }

  fun setHistoryOpen(open: Boolean) {
    historyOpenState.value = open
  }

  fun toggleProDrawer() {
    proDrawerOpenState.value = !proDrawerOpenState.value
  }

  fun buildShareableEquation(): String {
    val eng = engineState.value
    val expr = eng.expression.trim().removeSuffix("=").trim()
    return if (expr.isNotEmpty() && expr != eng.activeValue) {
      "$expr = ${eng.activeValue}"
    } else {
      eng.activeValue
    }
  }

  fun onSelectConverterCategory(category: UnitCategory) {
    converterCategoryState.value = category
  }

  fun onSelectConverterFromUnit(unitId: String) {
    converterFromState.value = unitId
  }

  fun onSelectConverterToUnit(unitId: String) {
    converterToState.value = unitId
  }

  fun onUpdateConverterInput(input: String) {
    converterInputState.value = input
  }

  fun onSwapConverterUnits() {
    val temp = converterFromState.value
    converterFromState.value = converterToState.value
    converterToState.value = temp
  }

  fun onToggleSound() {
    val next = !uiState.value.isSoundEnabled
    viewModelScope.launch { repository.setSoundEnabled(next) }
  }

  fun onToggleHaptics() {
    val next = !uiState.value.isHapticsEnabled
    viewModelScope.launch { repository.setHapticsEnabled(next) }
  }

  fun exportHistoryJson(): String {
    return repository.exportHistoryPrettyJson(uiState.value.history)
  }
}
