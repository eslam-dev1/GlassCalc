package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calculator.AngleMode
import com.example.calculator.BaseConversions
import com.example.calculator.CalculationRecord
import com.example.calculator.CalculatorError
import com.example.calculator.EngineState
import com.example.calculator.Operator
import com.example.calculator.SciFunction
import com.example.calculator.UnitCategory
import com.example.ui.theme.GlassAuroraBackdrop
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.androidBackdropBlur
import com.example.ui.theme.glassSurface
import com.example.util.CalculatorHapticManager
import com.example.util.CalculatorSoundManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val LocalSoundFeedback = compositionLocalOf { {} }

private class TactileFeedback(
  val vibrateKey: () -> Unit,
  val vibrateEquals: () -> Unit,
  val vibrateBackspace: () -> Unit,
  val vibrateLongPress: () -> Unit,
)

private val LocalTactileFeedback =
  compositionLocalOf { TactileFeedback({}, {}, {}, {}) }

private enum class KeyKind {
  DIGIT,
  UTILITY,
  OPERATOR,
  EQUALS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
  state: CalculatorUiState,
  isDarkTheme: Boolean,
  snackbarHostState: SnackbarHostState,
  isVoiceListening: Boolean,
  voicePartialTranscript: String,
  onStartVoiceInput: () -> Unit,
  onStopVoiceInput: () -> Unit,
  onDigit: (Char) -> Unit,
  onDecimal: () -> Unit,
  onToggleSign: () -> Unit,
  onPercent: () -> Unit,
  onOperator: (Operator) -> Unit,
  onOpenParen: () -> Unit,
  onCloseParen: () -> Unit,
  onFunction: (SciFunction) -> Unit,
  onConstant: (Char) -> Unit,
  onPower: () -> Unit,
  onTenPower: () -> Unit,
  onExpPower: () -> Unit,
  onFactorial: () -> Unit,
  onSquare: () -> Unit,
  onSqrt: () -> Unit,
  onReciprocal: () -> Unit,
  onEquals: () -> Unit,
  onBackspace: () -> Unit,
  onClearEntry: () -> Unit,
  onClearAll: () -> Unit,
  onToggleTheme: () -> Unit,
  onSelectMode: (CalculatorMode) -> Unit,
  onToggleAngleMode: () -> Unit,
  onToggleInverseMode: () -> Unit,
  onToggleProDrawer: () -> Unit,
  onSelectGraphFunction: (String) -> Unit,
  onUpdateGraphExpression: (String, String) -> Unit,
  onToggleGraphVisibility: (String) -> Unit,
  onOpenHistory: () -> Unit,
  onCloseHistory: () -> Unit,
  onSelectHistoryItem: (CalculationRecord) -> Unit,
  onDeleteHistoryItem: (String) -> Unit,
  onClearHistory: () -> Unit,
  onUndoClearHistory: () -> Unit,
  onDismissUndo: () -> Unit,
  onExportHistoryJson: () -> Unit,
  buildShareableEquation: () -> String,
  onSelectConverterCategory: (UnitCategory) -> Unit,
  onSelectConverterFromUnit: (String) -> Unit,
  onSelectConverterToUnit: (String) -> Unit,
  onUpdateConverterInput: (String) -> Unit,
  onSwapConverterUnits: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
) {
  val glass = LocalGlassPalette.current
  val clipboardManager = LocalClipboardManager.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val focusRequester = remember { FocusRequester() }
  var copiedFeedbackText by remember { mutableStateOf<String?>(null) }

  val copiedLabel = stringResource(R.string.copied_feedback)
  val historyClearedMsg = stringResource(R.string.history_cleared_message)
  val undoActionLabel = stringResource(R.string.undo_action)

  LaunchedEffect(state.mode) {
    if (!state.isGraphMode && !state.isConverterMode) {
      focusRequester.requestFocus()
    }
  }

  LaunchedEffect(copiedFeedbackText) {
    if (copiedFeedbackText != null) {
      delay(1_600L)
      copiedFeedbackText = null
    }
  }

  val copyText: (String, String) -> Unit = { value, label ->
    clipboardManager.setText(AnnotatedString(value))
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    copiedFeedbackText = label
  }

  val handleClearHistory = {
    onClearHistory()
    scope.launch {
      val result =
        snackbarHostState.showSnackbar(
          message = historyClearedMsg,
          actionLabel = undoActionLabel,
          duration = SnackbarDuration.Long,
        )
      if (result == SnackbarResult.ActionPerformed) {
        onUndoClearHistory()
      } else {
        onDismissUndo()
      }
    }
    Unit
  }

  BackHandler(enabled = state.isHistoryOpen || state.isGraphMode || state.isConverterMode) {
    if (state.isHistoryOpen) {
      onCloseHistory()
    } else if (state.isGraphMode || state.isConverterMode) {
      onSelectMode(CalculatorMode.STANDARD)
    }
  }

  val modalBlurRadius by
    animateDpAsState(
      targetValue = if (state.isHistoryOpen) 14.dp else 0.dp,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "modal_backdrop_blur",
    )

  val soundFeedback = {
    CalculatorSoundManager.playClick(state.isSoundEnabled)
  }

  val tactileFeedback =
    remember(state.isHapticsEnabled) {
      TactileFeedback(
        vibrateKey = { CalculatorHapticManager.vibrateKey(state.isHapticsEnabled) },
        vibrateEquals = { CalculatorHapticManager.vibrateEquals(state.isHapticsEnabled) },
        vibrateBackspace = { CalculatorHapticManager.vibrateBackspace(state.isHapticsEnabled) },
        vibrateLongPress = { CalculatorHapticManager.vibrateLongPress(state.isHapticsEnabled) },
      )
    }

  CompositionLocalProvider(
    LocalSoundFeedback provides soundFeedback,
    LocalTactileFeedback provides tactileFeedback,
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .focusRequester(focusRequester)
          .focusable()
          .onPreviewKeyEvent { keyEvent ->
            if (state.isGraphMode || state.isConverterMode || keyEvent.type != KeyEventType.KeyDown) {
              return@onPreviewKeyEvent false
            }
            val handled =
              when (keyEvent.key) {
                Key.Zero,
                Key.NumPad0 -> {
                  if (keyEvent.isShiftPressed) onCloseParen() else onDigit('0')
                  true
                }
            Key.One,
            Key.NumPad1 -> {
              if (keyEvent.isShiftPressed) onFactorial() else onDigit('1')
              true
            }
            Key.Two,
            Key.NumPad2 -> {
              onDigit('2')
              true
            }
            Key.Three,
            Key.NumPad3 -> {
              onDigit('3')
              true
            }
            Key.Four,
            Key.NumPad4 -> {
              onDigit('4')
              true
            }
            Key.Five,
            Key.NumPad5 -> {
              if (keyEvent.isShiftPressed) onPercent() else onDigit('5')
              true
            }
            Key.Six,
            Key.NumPad6 -> {
              if (keyEvent.isShiftPressed) onPower() else onDigit('6')
              true
            }
            Key.Seven,
            Key.NumPad7 -> {
              onDigit('7')
              true
            }
            Key.Eight,
            Key.NumPad8 -> {
              if (keyEvent.isShiftPressed) onOperator(Operator.MULTIPLY) else onDigit('8')
              true
            }
            Key.Nine,
            Key.NumPad9 -> {
              if (keyEvent.isShiftPressed) onOpenParen() else onDigit('9')
              true
            }
            Key.Period,
            Key.NumPadDot -> {
              onDecimal()
              true
            }
            Key.Plus,
            Key.NumPadAdd -> {
              onOperator(Operator.ADD)
              true
            }
            Key.Minus,
            Key.NumPadSubtract -> {
              onOperator(Operator.SUBTRACT)
              true
            }
            Key.NumPadMultiply -> {
              onOperator(Operator.MULTIPLY)
              true
            }
            Key.Slash,
            Key.NumPadDivide -> {
              onOperator(Operator.DIVIDE)
              true
            }
            Key.Equals -> {
              if (keyEvent.isShiftPressed) onOperator(Operator.ADD) else onEquals()
              true
            }
            Key.Enter,
            Key.NumPadEnter -> {
              onEquals()
              true
            }
            Key.Backspace -> {
              onBackspace()
              true
            }
            Key.Delete -> {
              onClearEntry()
              true
            }
            Key.Escape,
            Key.C -> {
              onClearAll()
              true
            }
            Key.P -> {
              onToggleProDrawer()
              true
            }
            Key.S -> {
              onFunction(if (state.isInverseMode) SciFunction.ASIN else SciFunction.SIN)
              true
            }
            Key.O -> {
              onFunction(if (state.isInverseMode) SciFunction.ACOS else SciFunction.COS)
              true
            }
            Key.T -> {
              onFunction(if (state.isInverseMode) SciFunction.ATAN else SciFunction.TAN)
              true
            }
            Key.L -> {
              onFunction(SciFunction.LOG)
              true
            }
            Key.N -> {
              onFunction(SciFunction.LN)
              true
            }
            Key.R -> {
              onFunction(SciFunction.SQRT)
              true
            }
            Key.I -> {
              onConstant('π')
              true
            }
            Key.E -> {
              onConstant('e')
              true
            }
            else -> false
          }
        if (handled) {
          tactileFeedback.vibrateKey()
          soundFeedback()
        }
        handled
      }
  ) {
    GlassAuroraBackdrop()

    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .androidBackdropBlur(enabled = state.isHistoryOpen, radius = modalBlurRadius)
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
      val isWideLayout = maxWidth >= 700.dp

      val displayWeight =
        when {
          state.isScientificMode && state.isProDrawerOpen -> 0.19f
          state.isScientificMode -> 0.22f
          state.isProDrawerOpen -> 0.24f
          else -> 0.31f
        }
      val keypadWeight =
        when {
          state.isScientificMode && state.isProDrawerOpen -> 0.44f
          state.isScientificMode -> 0.50f
          else -> 0.64f
        }

      if (isWideLayout) {
        Row(
          modifier = Modifier.fillMaxSize(),
          horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
          Column(
            modifier = Modifier.weight(1.15f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            TopToolbar(
              isDarkTheme = isDarkTheme,
              showProToggle = !state.isGraphMode && !state.isConverterMode,
              isProOpen = state.isProDrawerOpen,
              historyCount = state.history.size,
              showHistoryButton = false,
              isSoundEnabled = state.isSoundEnabled,
              isHapticsEnabled = state.isHapticsEnabled,
              onTogglePro = onToggleProDrawer,
              onToggleTheme = onToggleTheme,
              onOpenHistory = onOpenHistory,
              onToggleSound = onToggleSound,
              onToggleHaptics = onToggleHaptics,
            )
            ModeSwitcherBar(
              selectedMode = state.mode,
              onSelectMode = onSelectMode,
            )
            VoiceListeningBanner(
              visible = isVoiceListening,
              partialTranscript = voicePartialTranscript,
              onStopVoiceInput = onStopVoiceInput,
            )

            AnimatedContent(
              targetState = state.mode,
              transitionSpec = { fadeIn() togetherWith fadeOut() },
              modifier = Modifier.fillMaxWidth().weight(1f),
              label = "calculator_main_pane_wide",
            ) { currentMode ->
              when (currentMode) {
                CalculatorMode.CONVERTER -> {
                  UnitConverterPanel(
                    category = state.converterCategory,
                    fromUnitId = state.converterFromUnit,
                    toUnitId = state.converterToUnit,
                    inputValue = state.converterInput,
                    liveRates = state.liveCurrencyRates,
                    onSelectCategory = onSelectConverterCategory,
                    onSelectFromUnit = onSelectConverterFromUnit,
                    onSelectToUnit = onSelectConverterToUnit,
                    onUpdateInput = onUpdateConverterInput,
                    onSwapUnits = onSwapConverterUnits,
                    modifier = Modifier.fillMaxSize(),
                  )
                }
                CalculatorMode.GRAPH -> {
                  GraphingPanel(
                    functions = state.graphFunctions,
                    selectedFunctionId = state.selectedGraphFunctionId,
                    angleMode = state.angleMode,
                    isVoiceListening = isVoiceListening,
                    onToggleVoiceInput = {
                      if (isVoiceListening) onStopVoiceInput() else onStartVoiceInput()
                    },
                    onSelectFunction = onSelectGraphFunction,
                    onUpdateExpression = onUpdateGraphExpression,
                    onToggleVisibility = onToggleGraphVisibility,
                    onToggleAngleMode = onToggleAngleMode,
                    modifier = Modifier.fillMaxSize(),
                  )
                }
                else -> {
                  Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    DisplayGlassCard(
                      engineState = state.engine,
                      isScientificMode = state.isScientificMode,
                      angleMode = state.angleMode,
                      isVoiceListening = isVoiceListening,
                      copiedFeedbackText = copiedFeedbackText,
                      onToggleVoiceInput = {
                        if (isVoiceListening) onStopVoiceInput() else onStartVoiceInput()
                      },
                      onToggleAngleMode = onToggleAngleMode,
                      onCopyResult = {
                        if (state.engine.error == null) {
                          copyText(state.engine.activeValue, copiedLabel)
                        }
                      },
                      onSwipeBackspace = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        soundFeedback()
                        onBackspace()
                      },
                      modifier = Modifier.fillMaxWidth().weight(displayWeight),
                    )
                    ProDrawerSection(
                      visible = state.isProDrawerOpen,
                      conversions = state.engine.conversions,
                      hasError = state.engine.error != null,
                      onOpenParen = onOpenParen,
                      onCloseParen = onCloseParen,
                      onSquare = onSquare,
                      onSqrt = onSqrt,
                      onReciprocal = onReciprocal,
                      onCopyBase = { label, value -> copyText(value, "$label $copiedLabel") },
                    )
                    ScientificKeypadSection(
                      visible = state.isScientificMode,
                      angleMode = state.angleMode,
                      isInverseMode = state.isInverseMode,
                      onToggleAngleMode = onToggleAngleMode,
                      onToggleInverseMode = onToggleInverseMode,
                      onFunction = onFunction,
                      onConstant = onConstant,
                      onPower = onPower,
                      onTenPower = onTenPower,
                      onExpPower = onExpPower,
                      onFactorial = onFactorial,
                      onSquare = onSquare,
                      onOpenParen = onOpenParen,
                      onCloseParen = onCloseParen,
                    )
                    KeypadGrid(
                      engineState = state.engine,
                      onDigit = onDigit,
                      onDecimal = onDecimal,
                      onToggleSign = onToggleSign,
                      onPercent = onPercent,
                      onOperator = onOperator,
                      onEquals = onEquals,
                      onBackspace = onBackspace,
                      onClearEntry = onClearEntry,
                      onClearAll = onClearAll,
                      modifier = Modifier.fillMaxWidth().weight(keypadWeight),
                    )
                  }
                }
              }
            }
          }

          HistoryPanel(
            history = state.history,
            onSelectRecord = onSelectHistoryItem,
            onDeleteRecord = onDeleteHistoryItem,
            onClearHistory = handleClearHistory,
            onExportJson = onExportHistoryJson,
            onClose = null,
            modifier = Modifier.weight(0.85f).fillMaxHeight(),
          )
        }
      } else {
        Column(
          modifier = Modifier.widthIn(max = 520.dp).fillMaxSize().align(Alignment.Center),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TopToolbar(
            isDarkTheme = isDarkTheme,
            showProToggle = !state.isGraphMode && !state.isConverterMode,
            isProOpen = state.isProDrawerOpen,
            historyCount = state.history.size,
            showHistoryButton = true,
            isSoundEnabled = state.isSoundEnabled,
            isHapticsEnabled = state.isHapticsEnabled,
            onTogglePro = onToggleProDrawer,
            onToggleTheme = onToggleTheme,
            onOpenHistory = onOpenHistory,
            onToggleSound = onToggleSound,
            onToggleHaptics = onToggleHaptics,
          )
          ModeSwitcherBar(
            selectedMode = state.mode,
            onSelectMode = onSelectMode,
          )
          VoiceListeningBanner(
            visible = isVoiceListening,
            partialTranscript = voicePartialTranscript,
            onStopVoiceInput = onStopVoiceInput,
          )

          AnimatedContent(
            targetState = state.mode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.fillMaxWidth().weight(1f),
            label = "calculator_main_pane_compact",
          ) { currentMode ->
            when (currentMode) {
              CalculatorMode.CONVERTER -> {
                UnitConverterPanel(
                  category = state.converterCategory,
                  fromUnitId = state.converterFromUnit,
                  toUnitId = state.converterToUnit,
                  inputValue = state.converterInput,
                  liveRates = state.liveCurrencyRates,
                  onSelectCategory = onSelectConverterCategory,
                  onSelectFromUnit = onSelectConverterFromUnit,
                  onSelectToUnit = onSelectConverterToUnit,
                  onUpdateInput = onUpdateConverterInput,
                  onSwapUnits = onSwapConverterUnits,
                  modifier = Modifier.fillMaxSize(),
                )
              }
              CalculatorMode.GRAPH -> {
                GraphingPanel(
                  functions = state.graphFunctions,
                  selectedFunctionId = state.selectedGraphFunctionId,
                  angleMode = state.angleMode,
                  isVoiceListening = isVoiceListening,
                  onToggleVoiceInput = {
                    if (isVoiceListening) onStopVoiceInput() else onStartVoiceInput()
                  },
                  onSelectFunction = onSelectGraphFunction,
                  onUpdateExpression = onUpdateGraphExpression,
                  onToggleVisibility = onToggleGraphVisibility,
                  onToggleAngleMode = onToggleAngleMode,
                  modifier = Modifier.fillMaxSize(),
                )
              }
              else -> {
                Column(
                  modifier = Modifier.fillMaxSize(),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  DisplayGlassCard(
                    engineState = state.engine,
                    isScientificMode = state.isScientificMode,
                    angleMode = state.angleMode,
                    isVoiceListening = isVoiceListening,
                    copiedFeedbackText = copiedFeedbackText,
                    onToggleVoiceInput = {
                      if (isVoiceListening) onStopVoiceInput() else onStartVoiceInput()
                    },
                    onToggleAngleMode = onToggleAngleMode,
                    onCopyResult = {
                      if (state.engine.error == null) {
                        copyText(state.engine.activeValue, copiedLabel)
                      }
                    },
                    onSwipeBackspace = {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onBackspace()
                    },
                    modifier = Modifier.fillMaxWidth().weight(displayWeight),
                  )
                  ProDrawerSection(
                    visible = state.isProDrawerOpen,
                    conversions = state.engine.conversions,
                    hasError = state.engine.error != null,
                    onOpenParen = onOpenParen,
                    onCloseParen = onCloseParen,
                    onSquare = onSquare,
                    onSqrt = onSqrt,
                    onReciprocal = onReciprocal,
                    onCopyBase = { label, value -> copyText(value, "$label $copiedLabel") },
                  )
                  ScientificKeypadSection(
                    visible = state.isScientificMode,
                    angleMode = state.angleMode,
                    isInverseMode = state.isInverseMode,
                    onToggleAngleMode = onToggleAngleMode,
                    onToggleInverseMode = onToggleInverseMode,
                    onFunction = onFunction,
                    onConstant = onConstant,
                    onPower = onPower,
                    onTenPower = onTenPower,
                    onExpPower = onExpPower,
                    onFactorial = onFactorial,
                    onSquare = onSquare,
                    onOpenParen = onOpenParen,
                    onCloseParen = onCloseParen,
                  )
                  KeypadGrid(
                    engineState = state.engine,
                    onDigit = onDigit,
                    onDecimal = onDecimal,
                    onToggleSign = onToggleSign,
                    onPercent = onPercent,
                    onOperator = onOperator,
                    onEquals = onEquals,
                    onBackspace = onBackspace,
                    onClearEntry = onClearEntry,
                    onClearAll = onClearAll,
                    modifier = Modifier.fillMaxWidth().weight(keypadWeight),
                  )
                }
              }
            }
          }
        }

        if (state.isHistoryOpen) {
          val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
          ModalBottomSheet(
            onDismissRequest = onCloseHistory,
            sheetState = sheetState,
            containerColor = Color.Transparent,
            scrimColor = glass.scrimTint,
            dragHandle = null,
          ) {
            HistoryPanel(
              history = state.history,
              onSelectRecord = onSelectHistoryItem,
              onDeleteRecord = onDeleteHistoryItem,
              onClearHistory = handleClearHistory,
              onExportJson = onExportHistoryJson,
              onClose = onCloseHistory,
              modifier =
                Modifier.fillMaxWidth()
                  .heightIn(min = 340.dp, max = 560.dp)
                  .padding(horizontal = 12.dp, vertical = 8.dp),
            )
          }
        }
      }

      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
      )
    }
  }
}
}

@Composable
private fun TopToolbar(
  isDarkTheme: Boolean,
  showProToggle: Boolean,
  isProOpen: Boolean,
  historyCount: Int,
  showHistoryButton: Boolean,
  isSoundEnabled: Boolean,
  isHapticsEnabled: Boolean,
  onTogglePro: () -> Unit,
  onToggleTheme: () -> Unit,
  onOpenHistory: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
) {
  val glass = LocalGlassPalette.current

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier =
          Modifier.size(36.dp)
            .glassSurface(spec = glass.operatorSurface, shape = RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Calculate,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (showProToggle) {
        Box(
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .glassSurface(
                spec = if (isProOpen) glass.operatorActiveSurface else glass.pillSurface,
                shape = CircleShape,
              )
              .clickable(onClick = onTogglePro)
              .padding(horizontal = 11.dp, vertical = 8.dp)
              .testTag("pro_drawer_toggle"),
          contentAlignment = Alignment.Center,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = stringResource(R.string.cd_toggle_pro),
              tint = if (isProOpen) glass.operatorActiveText else MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = stringResource(R.string.pro_label),
              style = MaterialTheme.typography.labelLarge,
              color = if (isProOpen) glass.operatorActiveText else MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      if (showHistoryButton) {
        Box(
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .glassSurface(spec = glass.pillSurface, shape = CircleShape)
              .clickable(onClick = onOpenHistory)
              .padding(horizontal = 11.dp, vertical = 8.dp)
              .testTag("history_button"),
          contentAlignment = Alignment.Center,
        ) {
          BadgedBox(
            badge = {
              if (historyCount > 0) {
                Badge(
                  containerColor = MaterialTheme.colorScheme.secondary,
                  contentColor = MaterialTheme.colorScheme.onSecondary,
                ) {
                  Text(text = if (historyCount > 99) "99+" else historyCount.toString())
                }
              }
            }
          ) {
            Icon(
              imageVector = Icons.Rounded.History,
              contentDescription = stringResource(R.string.cd_open_history),
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(19.dp),
            )
          }
        }
      }

      Box(
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .glassSurface(spec = glass.pillSurface, shape = CircleShape)
            .clickable(onClick = onToggleSound)
            .padding(horizontal = 11.dp, vertical = 8.dp)
            .testTag("sound_toggle_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector =
            if (isSoundEnabled) Icons.AutoMirrored.Rounded.VolumeUp
            else Icons.AutoMirrored.Rounded.VolumeOff,
          contentDescription = stringResource(R.string.cd_toggle_sound),
          tint =
            if (isSoundEnabled) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.size(19.dp),
        )
      }

      Box(
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .glassSurface(spec = glass.pillSurface, shape = CircleShape)
            .clickable(onClick = onToggleHaptics)
            .padding(horizontal = 11.dp, vertical = 8.dp)
            .testTag("haptic_toggle_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Vibration,
          contentDescription = stringResource(R.string.cd_toggle_haptics),
          tint =
            if (isHapticsEnabled) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.size(19.dp),
        )
      }

      Box(
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .glassSurface(spec = glass.pillSurface, shape = CircleShape)
            .clickable(onClick = onToggleTheme)
            .padding(horizontal = 11.dp, vertical = 8.dp)
            .testTag("theme_toggle_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
          contentDescription = stringResource(R.string.cd_toggle_theme),
          tint =
            if (isDarkTheme) MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(19.dp),
        )
      }
    }
  }
}

@Composable
private fun ModeSwitcherBar(
  selectedMode: CalculatorMode,
  onSelectMode: (CalculatorMode) -> Unit,
) {
  val glass = LocalGlassPalette.current
  val modes =
    listOf(
      Triple(CalculatorMode.STANDARD, R.string.standard_label, Icons.Rounded.Calculate),
      Triple(CalculatorMode.SCIENTIFIC, R.string.sci_label, Icons.Rounded.Functions),
      Triple(CalculatorMode.GRAPH, R.string.graph_label, Icons.Rounded.ShowChart),
      Triple(CalculatorMode.CONVERTER, R.string.conv_label, Icons.Rounded.Transform),
    )

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .glassSurface(spec = glass.panelSurface, shape = CircleShape)
        .padding(4.dp)
        .testTag("mode_switcher_bar"),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    modes.forEach { (mode, labelRes, icon) ->
      val isSelected = selectedMode == mode
      Row(
        modifier =
          Modifier.weight(1f)
            .minimumInteractiveComponentSize()
            .glassSurface(
              spec = if (isSelected) glass.operatorActiveSurface else glass.digitSurface,
              shape = CircleShape,
            )
            .clickable { onSelectMode(mode) }
            .padding(horizontal = 8.dp, vertical = 7.dp)
            .testTag("mode_tab_${mode.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (isSelected) glass.operatorActiveText else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
          text = stringResource(labelRes),
          style = MaterialTheme.typography.labelLarge,
          color = if (isSelected) glass.operatorActiveText else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun VoiceListeningBanner(
  visible: Boolean,
  partialTranscript: String,
  onStopVoiceInput: () -> Unit,
) {
  val glass = LocalGlassPalette.current
  val infiniteTransition = rememberInfiniteTransition(label = "voice_pulse_transition")
  val pulseScale by
    infiniteTransition.animateFloat(
      initialValue = 0.92f,
      targetValue = 1.12f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 650),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "voice_pulse_scale",
    )

  AnimatedVisibility(
    visible = visible,
    enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
    exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .glassSurface(spec = glass.operatorActiveSurface, shape = RoundedCornerShape(18.dp))
          .clickable(onClick = onStopVoiceInput)
          .padding(horizontal = 12.dp, vertical = 8.dp)
          .testTag("voice_listening_banner"),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.GraphicEq,
        contentDescription = null,
        tint = glass.operatorActiveText,
        modifier = Modifier.size(20.dp).scale(pulseScale),
      )
      Text(
        text = partialTranscript.ifBlank { stringResource(R.string.voice_listening_default) },
        style = MaterialTheme.typography.bodyMedium,
        color = glass.operatorActiveText,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f).testTag("voice_partial_transcript"),
      )
      Row(
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .glassSurface(spec = glass.pillSurface, shape = CircleShape)
            .clickable(onClick = onStopVoiceInput)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("voice_stop_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Stop,
          contentDescription = stringResource(R.string.cd_stop_voice),
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = stringResource(R.string.voice_tap_to_stop),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

@Composable
private fun DisplayGlassCard(
  engineState: EngineState,
  isScientificMode: Boolean,
  angleMode: AngleMode,
  isVoiceListening: Boolean,
  copiedFeedbackText: String?,
  onToggleVoiceInput: () -> Unit,
  onToggleAngleMode: () -> Unit,
  onCopyResult: () -> Unit,
  onSwipeBackspace: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassPalette.current
  val expressionScrollState = rememberScrollState()
  val displayScrollState = rememberScrollState()
  var dragAccumulator by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(engineState.activeValue) {
    displayScrollState.scrollTo(displayScrollState.maxValue)
  }
  LaunchedEffect(engineState.expression) {
    expressionScrollState.scrollTo(expressionScrollState.maxValue)
  }

  val errorMessage =
    when (engineState.error) {
      CalculatorError.DIVISION_BY_ZERO -> stringResource(R.string.error_division_by_zero)
      CalculatorError.INVALID_OPERATION -> stringResource(R.string.error_invalid_expression)
      CalculatorError.DOMAIN_ERROR -> stringResource(R.string.error_domain)
      CalculatorError.OVERFLOW -> stringResource(R.string.error_overflow)
      null -> null
    }

  val displayText = errorMessage ?: engineState.activeValue
  val dynamicFontSize =
    when {
      errorMessage != null -> 26.sp
      displayText.length <= 8 -> 48.sp
      displayText.length <= 12 -> 36.sp
      else -> 27.sp
    }

  Column(
    modifier =
      modifier
        .glassSurface(spec = glass.displaySurface, shape = RoundedCornerShape(26.dp))
        .pointerInput(Unit) {
          detectHorizontalDragGestures(
            onDragStart = { dragAccumulator = 0f },
            onHorizontalDrag = { _, dragAmount -> dragAccumulator += dragAmount },
            onDragEnd = {
              if (dragAccumulator < -65f) {
                onSwipeBackspace()
              }
              dragAccumulator = 0f
            },
          )
        }
        .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onCopyResult,
          enabled = engineState.error == null,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("copy_result_button"),
        ) {
          Icon(
            imageVector =
              if (copiedFeedbackText != null) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
            contentDescription = stringResource(R.string.cd_copy_result),
            tint =
              if (copiedFeedbackText != null) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }

        IconButton(
          onClick = onToggleVoiceInput,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("voice_input_button"),
        ) {
          Icon(
            imageVector = if (isVoiceListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
            contentDescription =
              stringResource(
                if (isVoiceListening) R.string.cd_stop_voice else R.string.cd_voice_input
              ),
            tint =
              if (isVoiceListening) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp),
          )
        }

        if (isScientificMode) {
          Surface(
            color = Color.Transparent,
            shape = CircleShape,
            modifier =
              Modifier.glassSurface(spec = glass.operatorSurface, shape = CircleShape)
                .clickable(onClick = onToggleAngleMode)
                .testTag("display_angle_badge"),
          ) {
            Text(
              text = angleMode.name,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            )
          }
        }

        AnimatedVisibility(
          visible = copiedFeedbackText != null,
          enter = fadeIn() + scaleIn(initialScale = 0.85f),
          exit = fadeOut() + scaleOut(targetScale = 0.85f),
        ) {
          Box(
            modifier =
              Modifier.padding(start = 6.dp)
                .glassSurface(spec = glass.operatorSurface, shape = CircleShape)
          ) {
            Text(
              text = copiedFeedbackText.orEmpty(),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier.weight(1f).padding(start = 8.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = engineState.expression.ifEmpty { " " },
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          modifier =
            Modifier.weight(1f, fill = false)
              .horizontalScroll(expressionScrollState)
              .testTag("expression_text"),
          textAlign = TextAlign.End,
        )
        if (engineState.livePreview != null && !engineState.justEvaluated) {
          Spacer(modifier = Modifier.width(8.dp))
          Box(
            modifier =
              Modifier.glassSurface(
                spec = glass.operatorSurface,
                shape = RoundedCornerShape(10.dp),
              )
          ) {
            Text(
              text = "= ${engineState.livePreview}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              modifier =
                Modifier.padding(horizontal = 8.dp, vertical = 3.dp).testTag("live_preview_text"),
            )
          }
        }
      }
    }

    Box(
      modifier =
        Modifier.fillMaxWidth()
          .clickable(enabled = engineState.error == null, onClick = onCopyResult)
          .horizontalScroll(displayScrollState),
      contentAlignment = Alignment.CenterEnd,
    ) {
      Text(
        text = displayText,
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = dynamicFontSize,
        lineHeight = dynamicFontSize * 1.1f,
        color =
          if (errorMessage != null) MaterialTheme.colorScheme.error
          else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.testTag("display_text"),
      )
    }
  }
}

@Composable
private fun ScientificKeypadSection(
  visible: Boolean,
  angleMode: AngleMode,
  isInverseMode: Boolean,
  onToggleAngleMode: () -> Unit,
  onToggleInverseMode: () -> Unit,
  onFunction: (SciFunction) -> Unit,
  onConstant: (Char) -> Unit,
  onPower: () -> Unit,
  onTenPower: () -> Unit,
  onExpPower: () -> Unit,
  onFactorial: () -> Unit,
  onSquare: () -> Unit,
  onOpenParen: () -> Unit,
  onCloseParen: () -> Unit,
) {
  val glass = LocalGlassPalette.current

  AnimatedVisibility(
    visible = visible,
    enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
    exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .glassSurface(spec = glass.panelSurface, shape = RoundedCornerShape(22.dp))
          .padding(8.dp)
          .testTag("scientific_keypad_panel"),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        SciOpChip(
          label = "INV",
          testTag = "sci_key_inv",
          isActive = isInverseMode,
          onClick = onToggleInverseMode,
          modifier = Modifier.weight(1f),
        )
        SciOpChip(
          label = angleMode.name,
          testTag = "sci_key_angle",
          isActive = angleMode == AngleMode.RAD,
          onClick = onToggleAngleMode,
          modifier = Modifier.weight(1f),
        )
        SciOpChip("(", "sci_key_open_paren", onClick = onOpenParen, modifier = Modifier.weight(1f))
        SciOpChip(")", "sci_key_close_paren", onClick = onCloseParen, modifier = Modifier.weight(1f))
        SciOpChip("x!", "sci_key_factorial", onClick = onFactorial, modifier = Modifier.weight(1f))
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        SciOpChip(
          label = if (isInverseMode) "sin⁻¹" else "sin",
          testTag = "sci_key_sin",
          onClick = { onFunction(if (isInverseMode) SciFunction.ASIN else SciFunction.SIN) },
          modifier = Modifier.weight(1f),
        )
        SciOpChip(
          label = if (isInverseMode) "cos⁻¹" else "cos",
          testTag = "sci_key_cos",
          onClick = { onFunction(if (isInverseMode) SciFunction.ACOS else SciFunction.COS) },
          modifier = Modifier.weight(1f),
        )
        SciOpChip(
          label = if (isInverseMode) "tan⁻¹" else "tan",
          testTag = "sci_key_tan",
          onClick = { onFunction(if (isInverseMode) SciFunction.ATAN else SciFunction.TAN) },
          modifier = Modifier.weight(1f),
        )
        SciOpChip(
          label = if (isInverseMode) "10ˣ" else "log",
          testTag = "sci_key_log",
          onClick = { if (isInverseMode) onTenPower() else onFunction(SciFunction.LOG) },
          modifier = Modifier.weight(1f),
        )
        SciOpChip(
          label = if (isInverseMode) "eˣ" else "ln",
          testTag = "sci_key_ln",
          onClick = { if (isInverseMode) onExpPower() else onFunction(SciFunction.LN) },
          modifier = Modifier.weight(1f),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        SciOpChip("xʸ", "sci_key_power", onClick = onPower, modifier = Modifier.weight(1f))
        SciOpChip("x²", "sci_key_square", onClick = onSquare, modifier = Modifier.weight(1f))
        SciOpChip(
          label = "√",
          testTag = "sci_key_sqrt",
          onClick = { onFunction(SciFunction.SQRT) },
          modifier = Modifier.weight(1f),
        )
        SciOpChip(
          label = "π",
          testTag = "sci_key_pi",
          onClick = { onConstant('π') },
          modifier = Modifier.weight(1f),
        )
        SciOpChip(
          label = "e",
          testTag = "sci_key_e",
          onClick = { onConstant('e') },
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun SciOpChip(
  label: String,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isActive: Boolean = false,
) {
  val glass = LocalGlassPalette.current
  val haptics = LocalHapticFeedback.current
  val soundFeedback = LocalSoundFeedback.current
  val tactile = LocalTactileFeedback.current

  Box(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .glassSurface(
          spec = if (isActive) glass.operatorActiveSurface else glass.operatorSurface,
          shape = RoundedCornerShape(14.dp),
        )
        .clickable {
          tactile.vibrateKey()
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          soundFeedback()
          onClick()
        }
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = if (label.length > 3) 12.sp else 14.sp,
      color = if (isActive) glass.operatorActiveText else glass.operatorText,
      maxLines = 1,
    )
  }
}

@Composable
private fun ProDrawerSection(
  visible: Boolean,
  conversions: BaseConversions?,
  hasError: Boolean,
  onOpenParen: () -> Unit,
  onCloseParen: () -> Unit,
  onSquare: () -> Unit,
  onSqrt: () -> Unit,
  onReciprocal: () -> Unit,
  onCopyBase: (String, String) -> Unit,
) {
  val glass = LocalGlassPalette.current

  AnimatedVisibility(
    visible = visible,
    enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
    exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .glassSurface(spec = glass.panelSurface, shape = RoundedCornerShape(22.dp))
          .padding(10.dp)
          .testTag("pro_drawer_panel"),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        BaseChip(
          label = "HEX",
          value = if (hasError || conversions == null) "—" else conversions.hex,
          onClick = { conversions?.let { onCopyBase("HEX", it.hex) } },
          modifier = Modifier.weight(1f),
        )
        BaseChip(
          label = "DEC",
          value = if (hasError || conversions == null) "—" else conversions.dec,
          onClick = { conversions?.let { onCopyBase("DEC", it.dec) } },
          modifier = Modifier.weight(1f),
        )
        BaseChip(
          label = "OCT",
          value = if (hasError || conversions == null) "—" else conversions.oct,
          onClick = { conversions?.let { onCopyBase("OCT", it.oct) } },
          modifier = Modifier.weight(1f),
        )
        BaseChip(
          label = "BIN",
          value = if (hasError || conversions == null) "—" else conversions.bin,
          onClick = { conversions?.let { onCopyBase("BIN", it.bin) } },
          modifier = Modifier.weight(1.35f),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        ProOpChip("(", "key_open_paren", onOpenParen, Modifier.weight(1f))
        ProOpChip(")", "key_close_paren", onCloseParen, Modifier.weight(1f))
        ProOpChip("x²", "key_square", onSquare, Modifier.weight(1f))
        ProOpChip("√x", "key_sqrt", onSqrt, Modifier.weight(1f))
        ProOpChip("1/x", "key_reciprocal", onReciprocal, Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun BaseChip(
  label: String,
  value: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassPalette.current
  val haptics = LocalHapticFeedback.current
  val soundFeedback = LocalSoundFeedback.current
  val tactile = LocalTactileFeedback.current

  Column(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .glassSurface(spec = glass.digitSurface, shape = RoundedCornerShape(14.dp))
        .clickable(
          enabled = value != "—",
          onClick = {
            tactile.vibrateKey()
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            soundFeedback()
            onClick()
          },
        )
        .padding(horizontal = 8.dp, vertical = 6.dp)
        .testTag("base_chip_${label.lowercase()}"),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.primary,
      fontSize = 10.sp,
    )
    Text(
      text = value,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 12.sp,
      fontWeight = FontWeight.Medium,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun ProOpChip(
  label: String,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassPalette.current
  val haptics = LocalHapticFeedback.current
  val soundFeedback = LocalSoundFeedback.current
  val tactile = LocalTactileFeedback.current

  Box(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .glassSurface(spec = glass.utilitySurface, shape = RoundedCornerShape(14.dp))
        .clickable {
          tactile.vibrateKey()
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          soundFeedback()
          onClick()
        }
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 15.sp,
      color = glass.utilityText,
    )
  }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeypadGrid(
  engineState: EngineState,
  onDigit: (Char) -> Unit,
  onDecimal: () -> Unit,
  onToggleSign: () -> Unit,
  onPercent: () -> Unit,
  onOperator: (Operator) -> Unit,
  onEquals: () -> Unit,
  onBackspace: () -> Unit,
  onClearEntry: () -> Unit,
  onClearAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val gap: Dp = 8.dp
  val isClearEntryActive =
    engineState.expression.isNotEmpty() && !engineState.justEvaluated && engineState.error == null
  val clearLabel = if (isClearEntryActive) "CE" else "AC"
  val trimmedExpr = engineState.expression.trimEnd()
  val trailingOp = trimmedExpr.lastOrNull()

  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(gap),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().weight(1f),
      horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
      ClearKeyButton(
        label = clearLabel,
        onClick = { if (isClearEntryActive) onClearEntry() else onClearAll() },
        onLongClick = onClearAll,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalcKeyButton(
        label = "+/-",
        kind = KeyKind.UTILITY,
        testTag = "key_sign",
        onClick = onToggleSign,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalcKeyButton(
        label = "%",
        kind = KeyKind.UTILITY,
        testTag = "key_percent",
        onClick = onPercent,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalcKeyButton(
        label = Operator.DIVIDE.symbol,
        kind = KeyKind.OPERATOR,
        isSelected = trailingOp == '÷',
        testTag = "key_divide",
        onClick = { onOperator(Operator.DIVIDE) },
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth().weight(1f),
      horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
      CalcKeyButton("7", KeyKind.DIGIT, "key_7", { onDigit('7') }, Modifier.weight(1f).fillMaxHeight())
      CalcKeyButton("8", KeyKind.DIGIT, "key_8", { onDigit('8') }, Modifier.weight(1f).fillMaxHeight())
      CalcKeyButton("9", KeyKind.DIGIT, "key_9", { onDigit('9') }, Modifier.weight(1f).fillMaxHeight())
      CalcKeyButton(
        label = Operator.MULTIPLY.symbol,
        kind = KeyKind.OPERATOR,
        isSelected = trailingOp == '×',
        testTag = "key_multiply",
        onClick = { onOperator(Operator.MULTIPLY) },
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth().weight(1f),
      horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
      CalcKeyButton("4", KeyKind.DIGIT, "key_4", { onDigit('4') }, Modifier.weight(1f).fillMaxHeight())
      CalcKeyButton("5", KeyKind.DIGIT, "key_5", { onDigit('5') }, Modifier.weight(1f).fillMaxHeight())
      CalcKeyButton("6", KeyKind.DIGIT, "key_6", { onDigit('6') }, Modifier.weight(1f).fillMaxHeight())
      CalcKeyButton(
        label = Operator.SUBTRACT.symbol,
        kind = KeyKind.OPERATOR,
        isSelected = trailingOp == '−',
        testTag = "key_subtract",
        onClick = { onOperator(Operator.SUBTRACT) },
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth().weight(1f),
      horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
      CalcKeyButton("1", KeyKind.DIGIT, "key_1", { onDigit('1') }, Modifier.weight(1f).fillMaxHeight())
      CalcKeyButton("2", KeyKind.DIGIT, "key_2", { onDigit('2') }, Modifier.weight(1f).fillMaxHeight())
      CalcKeyButton("3", KeyKind.DIGIT, "key_3", { onDigit('3') }, Modifier.weight(1f).fillMaxHeight())
      CalcKeyButton(
        label = Operator.ADD.symbol,
        kind = KeyKind.OPERATOR,
        isSelected = trailingOp == '+',
        testTag = "key_add",
        onClick = { onOperator(Operator.ADD) },
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth().weight(1f),
      horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
      CalcKeyButton("0", KeyKind.DIGIT, "key_0", { onDigit('0') }, Modifier.weight(1f).fillMaxHeight())
      CalcKeyButton(".", KeyKind.DIGIT, "key_decimal", onDecimal, Modifier.weight(1f).fillMaxHeight())
      CalcKeyIconButton(
        icon = Icons.AutoMirrored.Rounded.Backspace,
        contentDescription = stringResource(R.string.cd_backspace),
        kind = KeyKind.UTILITY,
        testTag = "key_backspace",
        onClick = onBackspace,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      CalcKeyButton(
        label = "=",
        kind = KeyKind.EQUALS,
        testTag = "key_equals",
        onClick = onEquals,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClearKeyButton(
  label: String,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassPalette.current
  val haptics = LocalHapticFeedback.current
  val soundFeedback = LocalSoundFeedback.current
  val tactile = LocalTactileFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.93f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.65f),
      label = "clear_key_scale",
    )

  val shape = RoundedCornerShape(20.dp)

  Box(
    modifier =
      modifier
        .scale(scale)
        .minimumInteractiveComponentSize()
        .glassSurface(spec = glass.utilitySurface, shape = shape)
        .combinedClickable(
          interactionSource = interactionSource,
          indication = androidx.compose.material3.ripple(),
          onClick = {
            tactile.vibrateBackspace()
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            soundFeedback()
            onClick()
          },
          onLongClick = {
            tactile.vibrateLongPress()
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            soundFeedback()
            onLongClick()
          },
        )
        .testTag("key_clear"),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      fontFamily = SpaceGroteskFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 19.sp,
      color = glass.utilityText,
      maxLines = 1,
    )
  }
}

@Composable
private fun CalcKeyButton(
  label: String,
  kind: KeyKind,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isSelected: Boolean = false,
) {
  val glass = LocalGlassPalette.current
  val haptics = LocalHapticFeedback.current
  val soundFeedback = LocalSoundFeedback.current
  val tactile = LocalTactileFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.93f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.65f),
      label = "key_scale",
    )

  val surfaceSpec =
    when {
      kind == KeyKind.EQUALS -> glass.equalsSurface
      kind == KeyKind.OPERATOR && isSelected -> glass.operatorActiveSurface
      kind == KeyKind.OPERATOR -> glass.operatorSurface
      kind == KeyKind.UTILITY -> glass.utilitySurface
      else -> glass.digitSurface
    }

  val textColor =
    when {
      kind == KeyKind.EQUALS -> glass.equalsText
      kind == KeyKind.OPERATOR && isSelected -> glass.operatorActiveText
      kind == KeyKind.OPERATOR -> glass.operatorText
      kind == KeyKind.UTILITY -> glass.utilityText
      else -> MaterialTheme.colorScheme.onSurface
    }

  val shape = RoundedCornerShape(20.dp)

  Box(
    modifier =
      modifier
        .scale(scale)
        .minimumInteractiveComponentSize()
        .glassSurface(spec = surfaceSpec, shape = shape)
        .clickable(
          interactionSource = interactionSource,
          indication = androidx.compose.material3.ripple(),
          onClick = {
            if (kind == KeyKind.EQUALS) {
              tactile.vibrateEquals()
            } else {
              tactile.vibrateKey()
            }
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            soundFeedback()
            onClick()
          },
        )
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      fontFamily = SpaceGroteskFontFamily,
      fontWeight = if (kind == KeyKind.DIGIT) FontWeight.Medium else FontWeight.SemiBold,
      fontSize = if (label.length > 2) 18.sp else 24.sp,
      color = textColor,
      maxLines = 1,
    )
  }
}

@Composable
private fun CalcKeyIconButton(
  icon: ImageVector,
  contentDescription: String,
  kind: KeyKind,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassPalette.current
  val haptics = LocalHapticFeedback.current
  val soundFeedback = LocalSoundFeedback.current
  val tactile = LocalTactileFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.93f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.65f),
      label = "icon_key_scale",
    )

  val shape = RoundedCornerShape(20.dp)

  Box(
    modifier =
      modifier
        .scale(scale)
        .minimumInteractiveComponentSize()
        .glassSurface(spec = glass.utilitySurface, shape = shape)
        .clickable(
          interactionSource = interactionSource,
          indication = androidx.compose.material3.ripple(),
          onClick = {
            tactile.vibrateBackspace()
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            soundFeedback()
            onClick()
          },
        )
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = if (kind == KeyKind.UTILITY) glass.utilityText else MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.size(22.dp),
    )
  }
}
