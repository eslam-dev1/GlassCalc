package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.content.res.Configuration
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CalculatorPreferencesRepository
import com.example.ui.CalculatorScreen
import com.example.ui.CalculatorViewModel
import com.example.ui.rememberVoiceInputController
import com.example.ui.theme.GlassCalcTheme
import com.example.util.CalculatorHapticManager
import com.example.util.GlassCalcNotificationManager
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    CalculatorHapticManager.init(applicationContext)
    GlassCalcNotificationManager.ensureChannel(applicationContext)

    val cachedTheme = CalculatorPreferencesRepository.getCachedThemeMode(applicationContext)
    val isSystemDark =
      (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val initialDark = cachedTheme ?: isSystemDark
    enableEdgeToEdge(
      statusBarStyle =
        if (initialDark) SystemBarStyle.dark(Color.TRANSPARENT)
        else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
      navigationBarStyle =
        if (initialDark) SystemBarStyle.dark(Color.TRANSPARENT)
        else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
    )

    setContent {
      val viewModel: CalculatorViewModel = viewModel()
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val systemDark = isSystemInDarkTheme()
      val isDark = uiState.isDarkTheme ?: systemDark
      val snackbarHostState = remember { SnackbarHostState() }
      val scope = rememberCoroutineScope()
      val exportedMsg = stringResource(R.string.exported_json_feedback)
      val exportFailedMsg = stringResource(R.string.export_failed_feedback)

      val voiceController =
        rememberVoiceInputController(
          snackbarHostState = snackbarHostState,
          onTranscriptResult = viewModel::onVoiceResult,
        )

      val exportJsonLauncher =
        rememberLauncherForActivityResult(
          contract = ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
          if (uri != null) {
            val wroteOk =
              try {
                contentResolver.openOutputStream(uri)?.use { stream ->
                  stream.write(viewModel.exportHistoryJson().toByteArray(Charsets.UTF_8))
                }
                true
              } catch (_: Exception) {
                false
              }
            if (wroteOk && uiState.isNotificationsEnabled) {
              GlassCalcNotificationManager.showExportNotification(applicationContext)
            }
            scope.launch {
              snackbarHostState.showSnackbar(if (wroteOk) exportedMsg else exportFailedMsg)
            }
          }
        }

      var lastAppliedDark by remember { mutableStateOf<Boolean?>(initialDark) }
      LaunchedEffect(isDark) {
        if (lastAppliedDark != isDark) {
          lastAppliedDark = isDark
          enableEdgeToEdge(
            statusBarStyle =
              if (isDark) SystemBarStyle.dark(Color.TRANSPARENT)
              else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle =
              if (isDark) SystemBarStyle.dark(Color.TRANSPARENT)
              else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
          )
        }
      }

      GlassCalcTheme(
        darkTheme = isDark,
        highIntensityGlass = uiState.isHighIntensityGlass,
      ) {
        CalculatorScreen(
          state = uiState,
          isDarkTheme = isDark,
          snackbarHostState = snackbarHostState,
          isVoiceListening = voiceController.isListening,
          voicePartialTranscript = voiceController.partialTranscript,
          onStartVoiceInput = voiceController::startListening,
          onStopVoiceInput = voiceController::stopListening,
          onDigit = viewModel::onDigit,
          onDecimal = viewModel::onDecimal,
          onToggleSign = viewModel::onToggleSign,
          onPercent = viewModel::onPercent,
          onOperator = viewModel::onOperator,
          onOpenParen = viewModel::onOpenParen,
          onCloseParen = viewModel::onCloseParen,
          onFunction = viewModel::onFunction,
          onConstant = viewModel::onConstant,
          onPower = viewModel::onPower,
          onTenPower = viewModel::onTenPower,
          onExpPower = viewModel::onExpPower,
          onFactorial = viewModel::onFactorial,
          onSquare = viewModel::onSquare,
          onSqrt = viewModel::onSqrt,
          onReciprocal = viewModel::onReciprocal,
          onEquals = viewModel::onEquals,
          onBackspace = viewModel::onBackspace,
          onClearEntry = viewModel::onClearEntry,
          onClearAll = viewModel::onClearAll,
          onToggleTheme = { viewModel.onToggleTheme(isDark) },
          onSelectMode = viewModel::onSelectMode,
          onToggleAngleMode = viewModel::onToggleAngleMode,
          onToggleInverseMode = viewModel::onToggleInverseMode,
          onToggleProDrawer = viewModel::toggleProDrawer,
          onSelectGraphFunction = viewModel::onSelectGraphFunction,
          onUpdateGraphExpression = viewModel::onUpdateGraphExpression,
          onToggleGraphVisibility = viewModel::onToggleGraphVisibility,
          onOpenHistory = { viewModel.setHistoryOpen(true) },
          onCloseHistory = { viewModel.setHistoryOpen(false) },
          onSelectHistoryItem = viewModel::onSelectHistoryItem,
          onDeleteHistoryItem = viewModel::onDeleteHistoryItem,
          onClearHistory = viewModel::onClearHistoryWithUndo,
          onUndoClearHistory = viewModel::onUndoClearHistory,
          onDismissUndo = viewModel::dismissUndoSnapshot,
          onExportHistoryJson = {
            exportJsonLauncher.launch("glasscalc-history.json")
          },
          onSelectConverterCategory = viewModel::onSelectConverterCategory,
          onSelectConverterFromUnit = viewModel::onSelectConverterFromUnit,
          onSelectConverterToUnit = viewModel::onSelectConverterToUnit,
          onUpdateConverterInput = viewModel::onUpdateConverterInput,
          onSwapConverterUnits = viewModel::onSwapConverterUnits,
          onToggleSound = viewModel::onToggleSound,
          onToggleHaptics = viewModel::onToggleHaptics,
          onSelectHapticIntensity = viewModel::setHapticIntensity,
          onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
          onOpenSettings = { viewModel.setSettingsOpen(true) },
          onCloseSettings = { viewModel.setSettingsOpen(false) },
          onSelectTheme = viewModel::setThemeMode,
          onToggleHighIntensityGlass = viewModel::onToggleHighIntensityGlass,
        )
      }
    }
  }
}
