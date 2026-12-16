package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calculator.AngleMode
import com.example.calculator.RecursiveDescentParser
import com.example.util.CalculatorHapticManager
import com.example.util.CalculatorSoundManager
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.glassSurface
import com.example.ui.theme.rememberPressFeedback
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong

data class GraphFunctionEntry(
  val id: String,
  val label: String,
  val expression: String,
  val isVisible: Boolean = true,
)

private val GraphTokens =
  listOf("x", "sin(", "cos(", "tan(", "ln(", "log(", "sqrt(", "abs(", "^", "π", "e", "(", ")")

private val GraphPresets =
  listOf("sin(x)", "0.25x^2 - 1", "cos(2x)", "1/x", "ln(x)", "abs(x) - 2", "tan(x)")

internal const val GRAPH_MIN_X_SPAN = 0.15
internal const val GRAPH_MAX_X_SPAN = 250.0
internal const val GRAPH_DEFAULT_X_SPAN = 12.0
private const val GRAPH_MAX_CENTER_COORD = 1_000_000.0

internal data class GraphViewport(
  val centerX: Double = 0.0,
  val centerY: Double = 0.0,
  val visibleXSpan: Double = GRAPH_DEFAULT_X_SPAN,
)

internal fun applyGraphTransform(
  viewport: GraphViewport,
  widthPx: Float,
  heightPx: Float,
  centroidX: Float,
  centroidY: Float,
  panX: Float,
  panY: Float,
  zoom: Float,
): GraphViewport {
  if (widthPx <= 0f || heightPx <= 0f) return viewport
  val safeZoom = if (zoom.isFinite() && zoom > 0f) zoom.toDouble() else 1.0
  val oldSpan = viewport.visibleXSpan.coerceIn(GRAPH_MIN_X_SPAN, GRAPH_MAX_X_SPAN)
  val nextSpan = (oldSpan / safeZoom).coerceIn(GRAPH_MIN_X_SPAN, GRAPH_MAX_X_SPAN)
  val oldScale = widthPx / oldSpan
  val newScale = widthPx / nextSpan

  val worldAtCentroidX = viewport.centerX + (centroidX - widthPx / 2.0) / oldScale
  val worldAtCentroidY = viewport.centerY + (heightPx / 2.0 - centroidY) / oldScale

  val nextCenterX =
    (worldAtCentroidX - (centroidX + panX - widthPx / 2.0) / newScale)
      .coerceIn(-GRAPH_MAX_CENTER_COORD, GRAPH_MAX_CENTER_COORD)
  val nextCenterY =
    (worldAtCentroidY - (heightPx / 2.0 - (centroidY + panY)) / newScale)
      .coerceIn(-GRAPH_MAX_CENTER_COORD, GRAPH_MAX_CENTER_COORD)

  return GraphViewport(
    centerX = nextCenterX,
    centerY = nextCenterY,
    visibleXSpan = nextSpan,
  )
}

internal data class GridLevelSpec(
  val lowStep: Double,
  val highStep: Double,
  val lowAlpha: Float,
  val highExclusiveAlpha: Float,
  val isOddFiveHigh: Boolean,
)

internal fun computeGridLevelSpec(rawStep: Double): GridLevelSpec {
  val safe = rawStep.coerceAtLeast(1e-6)
  val exponent = floor(log10(safe))
  val magnitude = 10.0.pow(exponent)
  val mantissa = safe / magnitude

  val lowStep: Double
  val highStep: Double
  val isOddFiveHigh: Boolean
  when {
    mantissa < 2.0 -> {
      lowStep = 1.0 * magnitude
      highStep = 2.0 * magnitude
      isOddFiveHigh = false
    }
    mantissa < 5.0 -> {
      lowStep = 2.0 * magnitude
      highStep = 5.0 * magnitude
      isOddFiveHigh = true
    }
    else -> {
      lowStep = 5.0 * magnitude
      highStep = 10.0 * magnitude
      isOddFiveHigh = false
    }
  }

  val t = ((ln(safe) - ln(lowStep)) / (ln(highStep) - ln(lowStep))).coerceIn(0.0, 1.0)
  val smoothT = t * t * (3.0 - 2.0 * t)
  val lowAlpha = (1.0 - smoothT).toFloat().coerceIn(0f, 1f)

  val highExclusiveAlpha =
    if (!isOddFiveHigh) {
      1f
    } else {
      val fade = (t / 0.38).coerceIn(0.0, 1.0)
      (fade * fade * (3.0 - 2.0 * fade)).toFloat()
    }

  return GridLevelSpec(
    lowStep = lowStep,
    highStep = highStep,
    lowAlpha = lowAlpha,
    highExclusiveAlpha = highExclusiveAlpha,
    isOddFiveHigh = isOddFiveHigh,
  )
}

@Composable
fun GraphingPanel(
  functions: List<GraphFunctionEntry>,
  selectedFunctionId: String,
  angleMode: AngleMode,
  isVoiceListening: Boolean,
  isHapticsEnabled: Boolean = true,
  isSoundEnabled: Boolean = true,
  onToggleVoiceInput: () -> Unit,
  onSelectFunction: (String) -> Unit,
  onUpdateExpression: (String, String) -> Unit,
  onToggleVisibility: (String) -> Unit,
  onToggleAngleMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassPalette.current
  val spec = LocalAdaptiveDisplaySpec.current
  val parser = remember { RecursiveDescentParser() }
  val coroutineScope = rememberCoroutineScope()

  var centerX by remember { mutableDoubleStateOf(0.0) }
  var centerY by remember { mutableDoubleStateOf(0.0) }
  var visibleXSpan by remember { mutableDoubleStateOf(GRAPH_DEFAULT_X_SPAN) }
  var isTraceMode by remember { mutableStateOf(false) }
  var traceXValue by remember { mutableStateOf<Double?>(null) }
  var canvasSize by remember { mutableStateOf(IntSize.Zero) }
  var isGestureTransforming by remember { mutableStateOf(false) }
  var activeAnimJob by remember { mutableStateOf<Job?>(null) }

  fun cancelViewportAnimation() {
    activeAnimJob?.cancel()
    activeAnimJob = null
  }

  fun animateViewportTo(target: GraphViewport) {
    cancelViewportAnimation()
    val start = GraphViewport(centerX, centerY, visibleXSpan)
    activeAnimJob =
      coroutineScope.launch {
        try {
          val progress = Animatable(0f)
          val startLnSpan = ln(start.visibleXSpan.coerceIn(GRAPH_MIN_X_SPAN, GRAPH_MAX_X_SPAN))
          val endLnSpan = ln(target.visibleXSpan.coerceIn(GRAPH_MIN_X_SPAN, GRAPH_MAX_X_SPAN))
          progress.animateTo(
            targetValue = 1f,
            animationSpec =
              spring(
                dampingRatio = 0.86f,
                stiffness = Spring.StiffnessMediumLow,
              ),
          ) {
            val t = value.toDouble()
            centerX = start.centerX + (target.centerX - start.centerX) * t
            centerY = start.centerY + (target.centerY - start.centerY) * t
            visibleXSpan =
              exp(startLnSpan + (endLnSpan - startLnSpan) * t)
                .coerceIn(GRAPH_MIN_X_SPAN, GRAPH_MAX_X_SPAN)
          }
        } finally {
          activeAnimJob = null
        }
      }
  }

  fun launchFlingPan(velocityX: Float, velocityY: Float, canvasWidthPx: Float) {
    if (canvasWidthPx <= 0f) return
    cancelViewportAnimation()
    activeAnimJob =
      coroutineScope.launch {
        try {
          var prev = Offset.Zero
          val animState =
            AnimationState(
              typeConverter = Offset.VectorConverter,
              initialValue = Offset.Zero,
              initialVelocity = Offset(velocityX, velocityY),
            )
          animState.animateDecay(
            animationSpec = exponentialDecay(frictionMultiplier = 1.8f),
          ) {
            val delta = value - prev
            prev = value
            val scale = canvasWidthPx / visibleXSpan
            if (scale > 0.0) {
              centerX = (centerX - delta.x / scale).coerceIn(-GRAPH_MAX_CENTER_COORD, GRAPH_MAX_CENTER_COORD)
              centerY = (centerY + delta.y / scale).coerceIn(-GRAPH_MAX_CENTER_COORD, GRAPH_MAX_CENTER_COORD)
            }
          }
        } finally {
          activeAnimJob = null
        }
      }
  }

  val primaryColor = MaterialTheme.colorScheme.primary
  val secondaryColor = MaterialTheme.colorScheme.secondary
  val tertiaryColor = MaterialTheme.colorScheme.tertiary
  val curveColors =
    remember(primaryColor, secondaryColor, tertiaryColor) {
      listOf(primaryColor, secondaryColor, tertiaryColor)
    }

  val selectedFunction = functions.firstOrNull { it.id == selectedFunctionId } ?: functions.first()
  val selectedColorIndex = functions.indexOfFirst { it.id == selectedFunction.id }.coerceAtLeast(0)
  val selectedColor = curveColors[selectedColorIndex % curveColors.size]

  val isSelectedValid =
    remember(selectedFunction.expression, angleMode) {
      selectedFunction.expression.isBlank() ||
        parser.validateGraphExpression(selectedFunction.expression, angleMode)
    }

  val sampledCurvePaths =
    remember(functions, angleMode, centerX, centerY, visibleXSpan, canvasSize) {
      if (canvasSize.width <= 0 || canvasSize.height <= 0) {
        emptyList()
      } else {
        val width = canvasSize.width.toFloat()
        val height = canvasSize.height.toFloat()
        val scale = width / visibleXSpan
        val visibleYSpan = height / scale
        val xMin = centerX - visibleXSpan / 2.0
        val yMax = centerY + visibleYSpan / 2.0
        val samples = (width / 2.2f).toInt().coerceIn(220, 620)
        val jumpLimit = visibleYSpan * 1.45

        functions.mapIndexed { idx, fn ->
          if (!fn.isVisible || fn.expression.isBlank()) {
            null
          } else {
            val path = Path()
            var needsMoveTo = true
            var prevY: Double? = null

            for (i in 0..samples) {
              val sx = (i.toFloat() / samples) * width
              val wx = xMin + (i.toDouble() / samples) * visibleXSpan
              val wy = parser.evaluateGraphPoint(fn.expression, wx, angleMode)

              if (wy == null || abs(wy - centerY) > visibleYSpan * 4.0) {
                needsMoveTo = true
                prevY = null
                continue
              }

              val lastY = prevY
              if (lastY != null && abs(wy - lastY) > jumpLimit && ((wy > 0) != (lastY > 0))) {
                needsMoveTo = true
              }

              val sy = ((yMax - wy) * scale).toFloat()
              if (needsMoveTo) {
                path.moveTo(sx, sy)
                needsMoveTo = false
              } else {
                path.lineTo(sx, sy)
              }
              prevY = wy
            }
            idx to path
          }
        }
      }
    }

  val activeTraceX = if (isTraceMode) (traceXValue ?: centerX) else null
  val activeTraceY =
    remember(activeTraceX, selectedFunction.expression, angleMode) {
      if (activeTraceX != null && selectedFunction.expression.isNotBlank()) {
        parser.evaluateGraphPoint(selectedFunction.expression, activeTraceX, angleMode)
      } else {
        null
      }
    }

  val density = LocalDensity.current
  val ambientBloomStroke =
    remember(density) {
      with(density) {
        Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
      }
    }
  val glowStroke =
    remember(density) {
      with(density) {
        Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
      }
    }
  val lineStroke =
    remember(density) {
      with(density) {
        Stroke(width = 2.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
      }
    }
  val traceDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) }

  Column(
    modifier = modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(spec.sectionSpacing),
  ) {
    // 1. Live Interactive Graph Canvas Card
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .weight(1f)
          .heightIn(
            min = if (spec.heightClass == AdaptiveHeightClass.COMPACT) 140.dp else 190.dp
          )
          .glassSurface(spec = glass.displaySurface, shape = RoundedCornerShape(spec.cardCornerRadius))
          .testTag("graph_canvas_card")
    ) {
      val textMeasurer = rememberTextMeasurer()
      val axisLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
      val axisLabelStyle =
        remember(axisLabelColor) {
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            color = axisLabelColor,
          )
        }
      val labelLayoutCache =
        remember(textMeasurer, axisLabelStyle) { HashMap<String, TextLayoutResult>(64) }
      val majorGridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (glass.isDark) 0.12f else 0.105f)
      val minorGridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (glass.isDark) 0.05f else 0.042f)
      val axisColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (glass.isDark) 0.44f else 0.38f)
      val labelPillBg =
        MaterialTheme.colorScheme.surface.copy(alpha = if (glass.isDark) 0.68f else 0.78f)
      val crosshairColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)

      val currentScalePx =
        if (canvasSize.width > 0) canvasSize.width.toDouble() / visibleXSpan else 0.0
      val currentYSpan =
        if (currentScalePx > 0.0) canvasSize.height.toDouble() / currentScalePx else visibleXSpan
      val isXAxisPinned =
        canvasSize.height > 0 && (0.0 !in (centerY - currentYSpan / 2.0)..(centerY + currentYSpan / 2.0))
      val isYAxisPinned =
        canvasSize.width > 0 && (0.0 !in (centerX - visibleXSpan / 2.0)..(centerX + visibleXSpan / 2.0))
      val isTransforming = isGestureTransforming || activeAnimJob != null

      val gridActivityBoost by
        animateFloatAsState(
          targetValue = if (isTransforming) 1f else 0f,
          animationSpec =
            spring(
              dampingRatio = Spring.DampingRatioNoBouncy,
              stiffness = Spring.StiffnessMediumLow,
            ),
          label = "graph_grid_activity_boost",
        )
      val xPinnedPillAlpha by
        animateFloatAsState(
          targetValue = if (isXAxisPinned) 1f else 0f,
          animationSpec =
            spring(
              dampingRatio = Spring.DampingRatioNoBouncy,
              stiffness = Spring.StiffnessMedium,
            ),
          label = "graph_x_axis_pinned_alpha",
        )
      val yPinnedPillAlpha by
        animateFloatAsState(
          targetValue = if (isYAxisPinned) 1f else 0f,
          animationSpec =
            spring(
              dampingRatio = Spring.DampingRatioNoBouncy,
              stiffness = Spring.StiffnessMedium,
            ),
          label = "graph_y_axis_pinned_alpha",
        )
      val xPinSpringOffsetPx by
        animateFloatAsState(
          targetValue = if (isXAxisPinned) with(density) { 4.dp.toPx() } else 0f,
          animationSpec =
            spring(
              dampingRatio = 0.72f,
              stiffness = Spring.StiffnessMediumLow,
            ),
          label = "graph_x_pin_spring_offset",
        )
      val yPinSpringOffsetPx by
        animateFloatAsState(
          targetValue = if (isYAxisPinned) with(density) { 4.dp.toPx() } else 0f,
          animationSpec =
            spring(
              dampingRatio = 0.72f,
              stiffness = Spring.StiffnessMediumLow,
            ),
          label = "graph_y_pin_spring_offset",
        )

      val gridLogRawStepAnim = remember { Animatable(ln(78.0 / 50.0).toFloat()) }
      var hasInitializedGridStep by remember { mutableStateOf(false) }

      LaunchedEffect(currentScalePx) {
        if (currentScalePx > 0.0) {
          val targetLog = ln(78.0 / currentScalePx).toFloat()
          if (!hasInitializedGridStep) {
            hasInitializedGridStep = true
            gridLogRawStepAnim.snapTo(targetLog)
          } else {
            gridLogRawStepAnim.animateTo(
              targetValue = targetLog,
              animationSpec =
                spring(
                  dampingRatio = 0.84f,
                  stiffness = Spring.StiffnessMediumLow,
                ),
            )
          }
        }
      }

      Canvas(
        modifier =
          Modifier.fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
              awaitEachGesture {
                val firstDown = awaitFirstDown(requireUnconsumed = false)
                cancelViewportAnimation()
                val velocityTracker = VelocityTracker()
                val touchSlop = viewConfiguration.touchSlop
                var pastTouchSlop = false
                var panAccum = Offset.Zero
                var zoomAccum = 1f
                var hadMultiTouch = false
                var didTraceDrag = false

                if (isTraceMode && size.width > 0) {
                  val xMin = centerX - visibleXSpan / 2.0
                  traceXValue = xMin + (firstDown.position.x / size.width) * visibleXSpan
                }

                try {
                  do {
                    val event = awaitPointerEvent()
                    if (event.changes.any { it.isConsumed }) break

                    val pressedChanges = event.changes.filter { it.pressed }
                    if (pressedChanges.size > 1) {
                      hadMultiTouch = true
                    }

                    if (isTraceMode && !hadMultiTouch) {
                      val active = pressedChanges.firstOrNull() ?: event.changes.firstOrNull()
                      if (active != null) {
                        if (active.positionChanged()) {
                          didTraceDrag = true
                          active.consume()
                        }
                        if (size.width > 0) {
                          val xMin = centerX - visibleXSpan / 2.0
                          traceXValue = xMin + (active.position.x / size.width) * visibleXSpan
                        }
                      }
                    } else {
                      val zoomChange = event.calculateZoom()
                      val panChange = event.calculatePan()
                      val centroid = event.calculateCentroid(useCurrent = false)

                      if (!pastTouchSlop) {
                        zoomAccum *= zoomChange
                        panAccum += panChange
                        val centroidSize = event.calculateCentroidSize(useCurrent = false)
                        val zoomMotion = abs(1f - zoomAccum) * centroidSize
                        val panMotion = panAccum.getDistance()
                        if (zoomMotion > touchSlop || panMotion > touchSlop) {
                          pastTouchSlop = true
                          isGestureTransforming = true
                        }
                      }

                      if (pastTouchSlop &&
                        size.width > 0 &&
                        size.height > 0 &&
                        centroid != Offset.Unspecified &&
                        (zoomChange != 1f || panChange != Offset.Zero)
                      ) {
                        val appliedZoom = if (hadMultiTouch) zoomChange else 1f
                        val next =
                          applyGraphTransform(
                            viewport = GraphViewport(centerX, centerY, visibleXSpan),
                            widthPx = size.width.toFloat(),
                            heightPx = size.height.toFloat(),
                            centroidX = centroid.x,
                            centroidY = centroid.y,
                            panX = panChange.x,
                            panY = panChange.y,
                            zoom = appliedZoom,
                          )
                        centerX = next.centerX
                        centerY = next.centerY
                        visibleXSpan = next.visibleXSpan

                        if (!hadMultiTouch && pressedChanges.size == 1) {
                          velocityTracker.addPointerInputChange(pressedChanges[0])
                        } else {
                          velocityTracker.resetTracking()
                        }

                        event.changes.forEach { change ->
                          if (change.positionChanged()) {
                            change.consume()
                          }
                        }
                      }
                    }
                  } while (event.changes.any { it.pressed })
                } finally {
                  isGestureTransforming = false
                }

                if (!isTraceMode && !hadMultiTouch && !didTraceDrag && pastTouchSlop && size.width > 0) {
                  val velocity = velocityTracker.calculateVelocity()
                  if (hypot(velocity.x, velocity.y) > 120f) {
                    launchFlingPan(
                      velocityX = velocity.x,
                      velocityY = velocity.y,
                      canvasWidthPx = size.width.toFloat(),
                    )
                  }
                }
              }
            }
            .pointerInput(Unit) {
              detectTapGestures(
                onDoubleTap = { tapOffset ->
                  if (!isTraceMode && size.width > 0 && size.height > 0) {
                    val current = GraphViewport(centerX, centerY, visibleXSpan)
                    val target =
                      if (current.visibleXSpan <= GRAPH_MIN_X_SPAN * 1.5) {
                        GraphViewport(centerX = 0.0, centerY = 0.0, visibleXSpan = GRAPH_DEFAULT_X_SPAN)
                      } else {
                        applyGraphTransform(
                          viewport = current,
                          widthPx = size.width.toFloat(),
                          heightPx = size.height.toFloat(),
                          centroidX = tapOffset.x,
                          centroidY = tapOffset.y,
                          panX = 0f,
                          panY = 0f,
                          zoom = 2.0f,
                        )
                      }
                    animateViewportTo(target)
                  }
                },
              )
            }
            .testTag("graph_canvas")
      ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        val scale = size.width / visibleXSpan // pixels per unit (1:1 aspect ratio)
        val visibleYSpan = size.height / scale
        val xMin = centerX - visibleXSpan / 2.0
        val xMax = centerX + visibleXSpan / 2.0
        val yMin = centerY - visibleYSpan / 2.0
        val yMax = centerY + visibleYSpan / 2.0

        fun worldToScreenX(wx: Double): Float = ((wx - xMin) * scale).toFloat()
        fun worldToScreenY(wy: Double): Float = ((yMax - wy) * scale).toFloat()

        // Continuous spring-animated 1-2-5 adaptive grid steps
        val effectiveGridRawStep =
          if (hasInitializedGridStep) exp(gridLogRawStepAnim.value.toDouble()) else (78.0 / scale)
        val gridSpec = computeGridLevelSpec(effectiveGridRawStep)
        val minorStep = gridSpec.lowStep / 2.0
        val minorFade = 0.35f + 0.65f * gridSpec.lowAlpha
        val activeGridAlphaBoost = 1f + 0.42f * gridActivityBoost
        val activeLabelAlphaFloor = 0.88f + 0.12f * gridActivityBoost

        fun measureCachedLabel(text: String): TextLayoutResult {
          return labelLayoutCache.getOrPut(text) {
            if (labelLayoutCache.size >= 160) labelLayoutCache.clear()
            textMeasurer.measure(text, axisLabelStyle)
          }
        }

        // Minor vertical grid lines (odd subdivisions fading smoothly with spring zoom)
        val minorStartKx = floor(xMin / minorStep).roundToLong() - 1L
        val minorEndKx = ceil(xMax / minorStep).roundToLong() + 1L
        if (minorEndKx - minorStartKx <= 260L) {
          for (k in minorStartKx..minorEndKx) {
            if (k % 2L == 0L) continue
            val sx = worldToScreenX(k * minorStep)
            drawLine(
              color = minorGridColor.copy(alpha = (minorGridColor.alpha * minorFade * activeGridAlphaBoost).coerceAtMost(0.25f)),
              start = Offset(sx, 0f),
              end = Offset(sx, size.height),
              strokeWidth = 0.9f + 0.15f * gridActivityBoost,
            )
          }
        }

        // Minor horizontal grid lines
        val minorStartKy = floor(yMin / minorStep).roundToLong() - 1L
        val minorEndKy = ceil(yMax / minorStep).roundToLong() + 1L
        if (minorEndKy - minorStartKy <= 260L) {
          for (k in minorStartKy..minorEndKy) {
            if (k % 2L == 0L) continue
            val sy = worldToScreenY(k * minorStep)
            drawLine(
              color = minorGridColor.copy(alpha = (minorGridColor.alpha * minorFade * activeGridAlphaBoost).coerceAtMost(0.25f)),
              start = Offset(0f, sy),
              end = Offset(size.width, sy),
              strokeWidth = 0.9f + 0.15f * gridActivityBoost,
            )
          }
        }

        val rawAxisScreenX = worldToScreenX(0.0)
        val rawAxisScreenY = worldToScreenY(0.0)
        val originScreenY =
          when {
            rawAxisScreenY < 14f -> 14f + xPinSpringOffsetPx
            rawAxisScreenY > size.height - 24f -> size.height - 24f - xPinSpringOffsetPx
            else -> rawAxisScreenY
          }
        val originScreenX =
          when {
            rawAxisScreenX < 6f -> 6f + yPinSpringOffsetPx
            rawAxisScreenX > size.width - 44f -> size.width - 44f - yPinSpringOffsetPx
            else -> rawAxisScreenX
          }
        val isXAxisOnScreen = 0.0 in xMin..xMax
        val isYAxisOnScreen = 0.0 in yMin..yMax
        val pillCornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        val pillPadH = 4.dp.toPx()
        val pillPadV = 1.5.dp.toPx()

        fun drawXGridAndLabel(wx: Double, sx: Float, lineAlpha: Float, labelAlpha: Float) {
          if (lineAlpha > 0.01f) {
            val lineWidth = 0.9f + 0.4f * lineAlpha + 0.2f * gridActivityBoost
            drawLine(
              color = majorGridColor.copy(alpha = (majorGridColor.alpha * lineAlpha * activeGridAlphaBoost).coerceAtMost(0.35f)),
              start = Offset(sx, 0f),
              end = Offset(sx, size.height),
              strokeWidth = lineWidth,
            )
          }
          if (abs(wx) > gridSpec.lowStep * 0.08 && labelAlpha > 0.02f) {
            val edgeAlpha = (min(sx, size.width - sx) / 28f).coerceIn(0f, 1f)
            val originClearance =
              if (isXAxisOnScreen) ((abs(sx - rawAxisScreenX) - 12f) / 18f).coerceIn(0f, 1f) else 1f
            val finalAlpha =
              (labelAlpha * edgeAlpha * originClearance * activeLabelAlphaFloor).coerceIn(0f, 1f)
            if (finalAlpha > 0.02f) {
              val measured = measureCachedLabel(formatAxisNumber(wx))
              val lx = sx - measured.size.width / 2f
              val ly = originScreenY + 4f
              if (xPinnedPillAlpha * finalAlpha > 0.02f) {
                drawRoundRect(
                  color = labelPillBg.copy(alpha = labelPillBg.alpha * xPinnedPillAlpha * finalAlpha),
                  topLeft = Offset(lx - pillPadH, ly - pillPadV),
                  size =
                    Size(
                      measured.size.width + pillPadH * 2f,
                      measured.size.height + pillPadV * 2f,
                    ),
                  cornerRadius = pillCornerRadius,
                )
              }
              drawText(measured, topLeft = Offset(lx, ly), alpha = finalAlpha)
            }
          }
        }

        fun drawYGridAndLabel(wy: Double, sy: Float, lineAlpha: Float, labelAlpha: Float) {
          if (lineAlpha > 0.01f) {
            val lineWidth = 0.9f + 0.4f * lineAlpha + 0.2f * gridActivityBoost
            drawLine(
              color = majorGridColor.copy(alpha = (majorGridColor.alpha * lineAlpha * activeGridAlphaBoost).coerceAtMost(0.35f)),
              start = Offset(0f, sy),
              end = Offset(size.width, sy),
              strokeWidth = lineWidth,
            )
          }
          if (abs(wy) > gridSpec.lowStep * 0.08 && labelAlpha > 0.02f) {
            val edgeAlpha = (min(sy, size.height - sy) / 24f).coerceIn(0f, 1f)
            val originClearance =
              if (isYAxisOnScreen) ((abs(sy - rawAxisScreenY) - 10f) / 16f).coerceIn(0f, 1f) else 1f
            val finalAlpha =
              (labelAlpha * edgeAlpha * originClearance * activeLabelAlphaFloor).coerceIn(0f, 1f)
            if (finalAlpha > 0.02f) {
              val measured = measureCachedLabel(formatAxisNumber(wy))
              val lx = originScreenX + 5f
              val ly = sy - measured.size.height / 2f
              if (yPinnedPillAlpha * finalAlpha > 0.02f) {
                drawRoundRect(
                  color = labelPillBg.copy(alpha = labelPillBg.alpha * yPinnedPillAlpha * finalAlpha),
                  topLeft = Offset(lx - pillPadH, ly - pillPadV),
                  size =
                    Size(
                      measured.size.width + pillPadH * 2f,
                      measured.size.height + pillPadV * 2f,
                    ),
                  cornerRadius = pillCornerRadius,
                )
              }
              drawText(measured, topLeft = Offset(lx, ly), alpha = finalAlpha)
            }
          }
        }

        // High-step major vertical grid & labels
        val highStartKx = floor(xMin / gridSpec.highStep).roundToLong() - 1L
        val highEndKx = ceil(xMax / gridSpec.highStep).roundToLong() + 1L
        if (highEndKx - highStartKx <= 140L) {
          for (k in highStartKx..highEndKx) {
            val wx = k * gridSpec.highStep
            val alpha =
              if (gridSpec.isOddFiveHigh && k % 2L != 0L) gridSpec.highExclusiveAlpha else 1f
            drawXGridAndLabel(wx, worldToScreenX(wx), lineAlpha = alpha, labelAlpha = alpha)
          }
        }

        // Low-step subdividing vertical grid & labels (crossfading smoothly with zoom)
        if (gridSpec.lowAlpha > 0.02f) {
          val skipMod = if (gridSpec.isOddFiveHigh) 5L else 2L
          val lowStartKx = floor(xMin / gridSpec.lowStep).roundToLong() - 1L
          val lowEndKx = ceil(xMax / gridSpec.lowStep).roundToLong() + 1L
          if (lowEndKx - lowStartKx <= 140L) {
            for (k in lowStartKx..lowEndKx) {
              if (k % skipMod == 0L) continue
              val wx = k * gridSpec.lowStep
              drawXGridAndLabel(
                wx,
                worldToScreenX(wx),
                lineAlpha = gridSpec.lowAlpha,
                labelAlpha = gridSpec.lowAlpha,
              )
            }
          }
        }

        // High-step major horizontal grid & labels
        val highStartKy = floor(yMin / gridSpec.highStep).roundToLong() - 1L
        val highEndKy = ceil(yMax / gridSpec.highStep).roundToLong() + 1L
        if (highEndKy - highStartKy <= 140L) {
          for (k in highStartKy..highEndKy) {
            val wy = k * gridSpec.highStep
            val alpha =
              if (gridSpec.isOddFiveHigh && k % 2L != 0L) gridSpec.highExclusiveAlpha else 1f
            drawYGridAndLabel(wy, worldToScreenY(wy), lineAlpha = alpha, labelAlpha = alpha)
          }
        }

        // Low-step subdividing horizontal grid & labels
        if (gridSpec.lowAlpha > 0.02f) {
          val skipMod = if (gridSpec.isOddFiveHigh) 5L else 2L
          val lowStartKy = floor(yMin / gridSpec.lowStep).roundToLong() - 1L
          val lowEndKy = ceil(yMax / gridSpec.lowStep).roundToLong() + 1L
          if (lowEndKy - lowStartKy <= 140L) {
            for (k in lowStartKy..lowEndKy) {
              if (k % skipMod == 0L) continue
              val wy = k * gridSpec.lowStep
              drawYGridAndLabel(
                wy,
                worldToScreenY(wy),
                lineAlpha = gridSpec.lowAlpha,
                labelAlpha = gridSpec.lowAlpha,
              )
            }
          }
        }

        // Primary X and Y axes
        val axisStrokeWidth = 2.2f + 0.55f * gridActivityBoost
        if (isXAxisOnScreen) {
          drawLine(
            axisColor,
            Offset(rawAxisScreenX, 0f),
            Offset(rawAxisScreenX, size.height),
            strokeWidth = axisStrokeWidth,
          )
        }
        if (isYAxisOnScreen) {
          drawLine(
            axisColor,
            Offset(0f, rawAxisScreenY),
            Offset(size.width, rawAxisScreenY),
            strokeWidth = axisStrokeWidth,
          )
        }

        // Render memoized curve paths
        sampledCurvePaths.forEach { entry ->
          if (entry != null) {
            val (idx, path) = entry
            val color = curveColors[idx % curveColors.size]
            if (glass.glowIntensity > 0.01f) {
              drawPath(
                path = path,
                color = color.copy(alpha = 0.14f * glass.glowIntensity),
                style = ambientBloomStroke,
              )
            }
            drawPath(
              path = path,
              color = color.copy(alpha = 0.24f + 0.22f * glass.glowIntensity),
              style = glowStroke,
            )
            drawPath(
              path = path,
              color = color,
              style = lineStroke,
            )
          }
        }

        // Crosshair Trace Overlay on active function
        if (activeTraceX != null && selectedFunction.expression.isNotBlank()) {
          val tx = worldToScreenX(activeTraceX)
          drawLine(
            color = crosshairColor,
            start = Offset(tx, 0f),
            end = Offset(tx, size.height),
            strokeWidth = 1.5f,
            pathEffect = traceDashEffect,
          )
          val tyWorld = activeTraceY
          if (tyWorld != null && tyWorld in (yMin - visibleYSpan)..(yMax + visibleYSpan)) {
            val ty = worldToScreenY(tyWorld)
            drawLine(
              color = crosshairColor,
              start = Offset(0f, ty),
              end = Offset(size.width, ty),
              strokeWidth = 1.5f,
              pathEffect = traceDashEffect,
            )
            drawCircle(
              color = selectedColor.copy(alpha = 0.28f + 0.20f * glass.glowIntensity),
              radius = (12f + 4f * glass.glowIntensity).dp.toPx(),
              center = Offset(tx, ty),
            )
            drawCircle(color = selectedColor, radius = 5.5.dp.toPx(), center = Offset(tx, ty))
            drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = Offset(tx, ty))
          }
        }
      }

      // Top-left floating coordinate trace pill & angle pill
      Row(
        modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val angleBadgePress = rememberPressFeedback(label = "graph_angle_badge_scale")
        Box(
          modifier =
            Modifier.scale(angleBadgePress.scale)
              .glassSurface(spec = glass.operatorSurface, shape = CircleShape)
              .clickable(
                interactionSource = angleBadgePress.interactionSource,
                indication = ripple(),
              ) {
                CalculatorHapticManager.vibrateKey(isHapticsEnabled)
                CalculatorSoundManager.playOperator(isSoundEnabled)
                onToggleAngleMode()
              }
              .padding(horizontal = 10.dp, vertical = 5.dp)
              .testTag("graph_angle_badge")
        ) {
          Text(
            text = angleMode.name,
            style = MaterialTheme.typography.labelMedium,
            fontSize = spec.boundedSp(12f, minEffectiveSp = 10f, maxEffectiveSp = 14.5f),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            softWrap = false,
          )
        }

        val zoomFactor = GRAPH_DEFAULT_X_SPAN / visibleXSpan
        if (abs(zoomFactor - 1.0) > 0.04) {
          val zoomBadgePress = rememberPressFeedback(label = "graph_zoom_badge_scale")
          Box(
            modifier =
              Modifier.scale(zoomBadgePress.scale)
                .glassSurface(spec = glass.pillSurface, shape = CircleShape)
                .clickable(
                  interactionSource = zoomBadgePress.interactionSource,
                  indication = ripple(),
                ) {
                  CalculatorHapticManager.vibrateKey(isHapticsEnabled)
                  CalculatorSoundManager.playClick(isSoundEnabled)
                  animateViewportTo(
                    GraphViewport(centerX = centerX, centerY = centerY, visibleXSpan = GRAPH_DEFAULT_X_SPAN)
                  )
                }
                .padding(horizontal = 9.dp, vertical = 5.dp)
                .testTag("graph_zoom_badge")
          ) {
            Text(
              text = "${formatTraceNum(zoomFactor)}×",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = spec.boundedSp(11f, minEffectiveSp = 9.5f, maxEffectiveSp = 13.5f),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              softWrap = false,
            )
          }
        }

        if (activeTraceX != null) {
          val traceText =
            if (activeTraceY != null) {
              "x=${formatTraceNum(activeTraceX)}  ${selectedFunction.label}=${formatTraceNum(activeTraceY)}"
            } else {
              "x=${formatTraceNum(activeTraceX)}  ${selectedFunction.label}=undef"
            }
          Box(
            modifier =
              Modifier.glassSurface(spec = glass.pillSurface, shape = CircleShape)
                .padding(horizontal = 10.dp, vertical = 5.dp)
                .testTag("graph_trace_readout")
          ) {
            Text(
              text = traceText,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = spec.boundedSp(11f, minEffectiveSp = 9.5f, maxEffectiveSp = 14f),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      // Bottom-right floating glass viewport controls
      Row(
        modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        GraphControlChip(
          icon = Icons.Rounded.MyLocation,
          contentDescription = stringResource(R.string.cd_graph_trace),
          isActive = isTraceMode,
          isHapticsEnabled = isHapticsEnabled,
          isSoundEnabled = isSoundEnabled,
          testTag = "graph_trace_toggle",
          onClick = {
            isTraceMode = !isTraceMode
            if (isTraceMode && traceXValue == null) {
              traceXValue = centerX
            }
          },
        )
        GraphControlChip(
          icon = Icons.Rounded.Remove,
          contentDescription = stringResource(R.string.cd_graph_zoom_out),
          isHapticsEnabled = isHapticsEnabled,
          isSoundEnabled = isSoundEnabled,
          testTag = "graph_zoom_out",
          onClick = {
            animateViewportTo(
              GraphViewport(
                centerX = centerX,
                centerY = centerY,
                visibleXSpan = (visibleXSpan * 1.4).coerceAtMost(GRAPH_MAX_X_SPAN),
              )
            )
          },
        )
        GraphControlChip(
          icon = Icons.Rounded.Add,
          contentDescription = stringResource(R.string.cd_graph_zoom_in),
          isHapticsEnabled = isHapticsEnabled,
          isSoundEnabled = isSoundEnabled,
          testTag = "graph_zoom_in",
          onClick = {
            animateViewportTo(
              GraphViewport(
                centerX = centerX,
                centerY = centerY,
                visibleXSpan = (visibleXSpan / 1.4).coerceAtLeast(GRAPH_MIN_X_SPAN),
              )
            )
          },
        )
        GraphControlChip(
          icon = Icons.Rounded.CenterFocusStrong,
          contentDescription = stringResource(R.string.cd_graph_reset),
          isHapticsEnabled = isHapticsEnabled,
          isSoundEnabled = isSoundEnabled,
          testTag = "graph_reset_view",
          onClick = {
            animateViewportTo(
              GraphViewport(centerX = 0.0, centerY = 0.0, visibleXSpan = GRAPH_DEFAULT_X_SPAN)
            )
            if (isTraceMode) {
              traceXValue = 0.0
            }
          },
        )
      }
    }

    // 2. Function Slots + Live Equation Editor Card
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .glassSurface(spec = glass.panelSurface, shape = RoundedCornerShape(spec.cardCornerRadius))
          .padding((spec.keypadGap + 2.dp).coerceAtLeast(8.dp)),
      verticalArrangement = Arrangement.spacedBy(spec.sectionSpacing),
    ) {
      // Function slot selector tabs (f(x), g(x), h(x))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spec.keypadGap),
      ) {
        functions.forEachIndexed { idx, fn ->
          val color = curveColors[idx % curveColors.size]
          val isSelected = fn.id == selectedFunction.id
          val slotPress = rememberPressFeedback(pressedScale = 0.96f, label = "graph_slot_scale_${fn.id}")
          val visPress = rememberPressFeedback(pressedScale = 0.88f, label = "graph_vis_scale_${fn.id}")
          Row(
            modifier =
              Modifier.weight(1f)
                .scale(slotPress.scale)
                .minimumInteractiveComponentSize()
                .glassSurface(
                  spec = if (isSelected) glass.operatorSurface else glass.digitSurface,
                  shape = RoundedCornerShape(spec.chipCornerRadius),
                )
                .clickable(
                  interactionSource = slotPress.interactionSource,
                  indication = ripple(),
                ) {
                  CalculatorHapticManager.vibrateKey(isHapticsEnabled)
                  CalculatorSoundManager.playClick(isSoundEnabled)
                  onSelectFunction(fn.id)
                }
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("graph_slot_${fn.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f),
            ) {
              Box(
                modifier =
                  Modifier.size(8.dp)
                    .clip(CircleShape)
                    .background(if (fn.isVisible) color else color.copy(alpha = 0.25f))
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = fn.label,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = spec.boundedSp(12f, minEffectiveSp = 10.5f, maxEffectiveSp = 15f),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Icon(
              imageVector =
                if (fn.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
              contentDescription = stringResource(R.string.cd_graph_toggle_visibility),
              tint =
                if (fn.isVisible) color
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
              modifier =
                Modifier.scale(visPress.scale)
                  .size(18.dp)
                  .clickable(
                    interactionSource = visPress.interactionSource,
                    indication = ripple(bounded = false),
                  ) {
                    CalculatorHapticManager.vibrateKey(isHapticsEnabled)
                    CalculatorSoundManager.playClick(isSoundEnabled)
                    onToggleVisibility(fn.id)
                  }
                  .testTag("graph_visibility_${fn.id}"),
            )

          }
        }
      }

      // Active function expression input
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .glassSurface(spec = glass.digitSurface, shape = RoundedCornerShape(spec.chipCornerRadius))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${selectedFunction.label} =",
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = spec.boundedSp(15f, minEffectiveSp = 12f, maxEffectiveSp = 18f),
          color = selectedColor,
          maxLines = 1,
          softWrap = false,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
          if (selectedFunction.expression.isEmpty()) {
            Text(
              text = stringResource(R.string.graph_expression_hint),
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 15.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
          }
          BasicTextField(
            value = selectedFunction.expression,
            onValueChange = { updated -> onUpdateExpression(selectedFunction.id, updated) },
            singleLine = true,
            textStyle =
              TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color =
                  if (isSelectedValid) MaterialTheme.colorScheme.onSurface
                  else MaterialTheme.colorScheme.error,
              ),
            cursorBrush = SolidColor(selectedColor),
            modifier = Modifier.fillMaxWidth().testTag("graph_expression_input"),
          )
        }
        val voicePress = rememberPressFeedback(pressedScale = 0.90f, label = "graph_voice_scale")
        IconButton(
          onClick = {
            CalculatorHapticManager.vibrateKey(isHapticsEnabled)
            CalculatorSoundManager.playClick(isSoundEnabled)
            onToggleVoiceInput()
          },
          interactionSource = voicePress.interactionSource,
          modifier =
            Modifier.scale(voicePress.scale)
              .minimumInteractiveComponentSize()
              .testTag("graph_voice_input_button"),
        ) {
          Icon(
            imageVector = if (isVoiceListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
            contentDescription =
              stringResource(
                if (isVoiceListening) R.string.cd_stop_voice else R.string.cd_voice_input
              ),
            tint =
              if (isVoiceListening) selectedColor
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp),
          )
        }
        if (selectedFunction.expression.isNotEmpty()) {
          val clearPress = rememberPressFeedback(pressedScale = 0.90f, label = "graph_clear_scale")
          IconButton(
            onClick = {
              CalculatorHapticManager.vibrateBackspace(isHapticsEnabled)
              CalculatorSoundManager.playBackspace(isSoundEnabled)
              onUpdateExpression(selectedFunction.id, "")
            },
            interactionSource = clearPress.interactionSource,
            modifier =
              Modifier.scale(clearPress.scale)
                .minimumInteractiveComponentSize()
                .testTag("graph_clear_expr"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.cd_graph_clear_expr),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      // Quick math tokens row
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(spec.keypadGap),
      ) {
        GraphTokens.forEach { token ->
          val tokenPress = rememberPressFeedback(label = "graph_token_scale_$token")
          Box(
            modifier =
              Modifier.scale(tokenPress.scale)
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .glassSurface(
                  spec = glass.utilitySurface,
                  shape = RoundedCornerShape(spec.chipCornerRadius),
                )
                .clickable(
                  interactionSource = tokenPress.interactionSource,
                  indication = ripple(),
                ) {
                  CalculatorHapticManager.vibrateKey(isHapticsEnabled)
                  CalculatorSoundManager.playOperator(isSoundEnabled)
                  onUpdateExpression(selectedFunction.id, selectedFunction.expression + token)
                }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = token,
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = spec.boundedSp(13f, minEffectiveSp = 11.5f, maxEffectiveSp = 16.5f),
              color = glass.utilityText,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }

      // Quick curve presets row
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(spec.keypadGap),
      ) {
        GraphPresets.forEach { preset ->
          val presetPress = rememberPressFeedback(pressedScale = 0.95f, label = "graph_preset_scale_$preset")
          Box(
            modifier =
              Modifier.scale(presetPress.scale)
                .minimumInteractiveComponentSize()
                .glassSurface(spec = glass.operatorSurface, shape = CircleShape)
                .clickable(
                  interactionSource = presetPress.interactionSource,
                  indication = ripple(),
                ) {
                  CalculatorHapticManager.vibrateKey(isHapticsEnabled)
                  CalculatorSoundManager.playClick(isSoundEnabled)
                  onUpdateExpression(selectedFunction.id, preset)
                }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = preset,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = spec.boundedSp(12f, minEffectiveSp = 10.5f, maxEffectiveSp = 15.5f),
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun GraphControlChip(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  testTag: String,
  onClick: () -> Unit,
  isActive: Boolean = false,
  isHapticsEnabled: Boolean = true,
  isSoundEnabled: Boolean = true,
) {
  val glass = LocalGlassPalette.current
  val press = rememberPressFeedback(label = "graph_ctrl_scale")
  Box(
    modifier =
      Modifier.scale(press.scale)
        .minimumInteractiveComponentSize()
        .size(44.dp)
        .glassSurface(
          spec = if (isActive) glass.operatorActiveSurface else glass.pillSurface,
          shape = CircleShape,
        )
        .clickable(
          interactionSource = press.interactionSource,
          indication = ripple(),
          onClick = {
            CalculatorHapticManager.vibrateKey(isHapticsEnabled)
            CalculatorSoundManager.playClick(isSoundEnabled)
            onClick()
          },
        )
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = if (isActive) glass.operatorActiveText else MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.size(18.dp),
    )
  }
}

private fun formatAxisNumber(value: Double): String {
  if (abs(value) < 1e-9) return "0"
  return if (abs(value) >= 1000.0 || abs(value) < 0.01) {
    String.format(Locale.US, "%.1e", value)
  } else if (abs(value - value.toLong()) < 1e-6) {
    value.toLong().toString()
  } else {
    String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
  }
}

private fun formatTraceNum(value: Double): String {
  if (abs(value) < 1e-9) return "0"
  return if (abs(value) >= 10000.0 || abs(value) < 0.001) {
    String.format(Locale.US, "%.2e", value)
  } else {
    String.format(Locale.US, "%.3f", value).trimEnd('0').trimEnd('.')
  }
}
