package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.example.R
import kotlinx.coroutines.launch

@Stable
class VoiceInputController internal constructor(
  isListeningProvider: () -> Boolean,
  partialTranscriptProvider: () -> String,
  private val onStartAction: () -> Unit,
  private val onStopAction: () -> Unit,
) {
  private val _isListening = isListeningProvider
  private val _partialTranscript = partialTranscriptProvider

  val isListening: Boolean
    get() = _isListening()

  val partialTranscript: String
    get() = _partialTranscript()

  fun startListening() = onStartAction()

  fun stopListening() = onStopAction()
}

@Composable
fun rememberVoiceInputController(
  snackbarHostState: SnackbarHostState,
  onTranscriptResult: (String) -> Boolean,
): VoiceInputController {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val latestOnTranscript by rememberUpdatedState(onTranscriptResult)

  var isListening by remember { mutableStateOf(false) }
  var partialTranscript by remember { mutableStateOf("") }

  val permissionDeniedMsg = stringResource(R.string.voice_permission_denied)
  val unavailableMsg = stringResource(R.string.voice_unavailable)
  val unrecognizedMsg = stringResource(R.string.voice_unrecognized)
  val promptTitle = stringResource(R.string.cd_voice_input)

  fun showMessage(message: String) {
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(message)
    }
  }

  fun handleFinalTranscript(transcript: String?) {
    val clean = transcript?.trim().orEmpty()
    if (clean.isEmpty()) {
      showMessage(unrecognizedMsg)
      return
    }
    val accepted = latestOnTranscript(clean)
    if (!accepted) {
      showMessage(unrecognizedMsg)
    }
  }

  val speechDialogLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
      isListening = false
      partialTranscript = ""
      if (result.resultCode == Activity.RESULT_OK) {
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        handleFinalTranscript(matches?.firstOrNull())
      }
    }

  fun launchSpeechIntentFallback() {
    val intent =
      Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        putExtra(RecognizerIntent.EXTRA_PROMPT, promptTitle)
      }
    try {
      speechDialogLauncher.launch(intent)
    } catch (_: ActivityNotFoundException) {
      isListening = false
      partialTranscript = ""
      showMessage(unavailableMsg)
    }
  }

  val speechRecognizer =
    remember(context) {
      if (SpeechRecognizer.isRecognitionAvailable(context)) {
        try {
          SpeechRecognizer.createSpeechRecognizer(context)
        } catch (_: Exception) {
          null
        }
      } else {
        null
      }
    }

  DisposableEffect(speechRecognizer) {
    if (speechRecognizer != null) {
      speechRecognizer.setRecognitionListener(
        object : RecognitionListener {
          override fun onReadyForSpeech(params: Bundle?) {
            isListening = true
          }

          override fun onBeginningOfSpeech() {
            isListening = true
          }

          override fun onRmsChanged(rmsdB: Float) = Unit

          override fun onBufferReceived(buffer: ByteArray?) = Unit

          override fun onEndOfSpeech() = Unit

          override fun onError(error: Int) {
            val wasListening = isListening
            isListening = false
            partialTranscript = ""
            when (error) {
              SpeechRecognizer.ERROR_NO_MATCH,
              SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> showMessage(unrecognizedMsg)
              SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> showMessage(permissionDeniedMsg)
              SpeechRecognizer.ERROR_CLIENT,
              SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                if (wasListening) {
                  launchSpeechIntentFallback()
                }
              }
              else -> {
                launchSpeechIntentFallback()
              }
            }
          }

          override fun onResults(results: Bundle?) {
            isListening = false
            partialTranscript = ""
            val candidates = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            handleFinalTranscript(candidates?.firstOrNull())
          }

          override fun onPartialResults(partialResults: Bundle?) {
            val partial =
              partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            if (partial.isNotBlank()) {
              partialTranscript = partial
            }
          }

          override fun onEvent(eventType: Int, params: Bundle?) = Unit
        }
      )
    }

    onDispose {
      try {
        speechRecognizer?.destroy()
      } catch (_: Exception) {
      }
    }
  }

  fun startRecognitionNow() {
    partialTranscript = ""
    if (speechRecognizer != null) {
      val intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
          putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
          putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
          putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
          putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
      try {
        isListening = true
        speechRecognizer.startListening(intent)
      } catch (_: Exception) {
        isListening = false
        launchSpeechIntentFallback()
      }
    } else {
      launchSpeechIntentFallback()
    }
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
      if (granted) {
        startRecognitionNow()
      } else {
        isListening = false
        partialTranscript = ""
        showMessage(permissionDeniedMsg)
      }
    }

  val startAction: () -> Unit = {
    val hasMicPermission =
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    if (hasMicPermission) {
      startRecognitionNow()
    } else {
      permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }

  val stopAction: () -> Unit = {
    isListening = false
    try {
      speechRecognizer?.stopListening()
    } catch (_: Exception) {
    }
    Unit
  }

  return remember {
    VoiceInputController(
      isListeningProvider = { isListening },
      partialTranscriptProvider = { partialTranscript },
      onStartAction = startAction,
      onStopAction = stopAction,
    )
  }
}
