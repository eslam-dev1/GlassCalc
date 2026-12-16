package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calculator.AngleMode
import com.example.calculator.RecursiveDescentParser
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.glassSurface
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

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

@Composable
fun GraphingPanel(
  functions: List<GraphFunctionEntry>,
  selectedFunctionId: String,
  angleMode: AngleMode,
  isVoiceListening: Boolean,
  onToggleVoiceInput: () -> Unit,
  onSelectFunction: (String) -> Unit,
  onUpdateExpression: (String, String) -> Unit,
  onToggleVisibility: (String) -> Unit,
  onToggleAngleMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassPalette.current
  val parser = remember { RecursiveDescentParser() }

  var centerX by remember { mutableDoubleStateOf(0.0) }
  var centerY by remember { mutableDoubleStateOf(0.0) }
  var visibleXSpan by remember { mutableDoubleStateOf(12.0) }
  var isTraceMode by remember { mutableStateOf(false) }
  var traceXValue by remember { mutableStateOf<Double?>(null) }

  val curveColors =
    listOf(
      MaterialTheme.colorScheme.primary,
      MaterialTheme.colorScheme.secondary,
      MaterialTheme.colorScheme.tertiary,
    )

  val selectedFunction = functions.firstOrNull { it.id == selectedFunctionId } ?: functions.first()
  val selectedColorIndex = functions.indexOfFirst { it.id == selectedFunction.id }.coerceAtLeast(0)
  val selectedColor = curveColors[selectedColorIndex % curveColors.size]

  val isSelectedValid =
    remember(selectedFunction.expression, angleMode) {
      selectedFunction.expression.isBlank() ||
        parser.validateGraphExpression(selectedFunction.expression, angleMode)
    }

  Column(
    modifier = modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // 1. Live Interactive Graph Canvas Card
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .weight(1f)
          .glassSurface(spec = glass.displaySurface, shape = RoundedCornerShape(26.dp))
          .testTag("graph_canvas_card")
    ) {
      val textMeasurer = rememberTextMeasurer()
      val axisLabelStyle =
        TextStyle(
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 10.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      val majorGridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (glass.isDark) 0.11f else 0.10f)
      val minorGridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (glass.isDark) 0.045f else 0.04f)
      val axisColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (glass.isDark) 0.42f else 0.36f)
      val crosshairColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)

      Canvas(
        modifier =
          Modifier.fillMaxSize()
            .pointerInput(isTraceMode) {
              if (!isTraceMode) {
                detectTransformGestures { _, pan, zoom, _ ->
                  if (size.width > 0) {
                    val nextSpan = (visibleXSpan / zoom.toDouble()).coerceIn(0.4, 200.0)
                    val scale = size.width / nextSpan
                    centerX -= pan.x / scale
                    centerY += pan.y / scale
                    visibleXSpan = nextSpan
                  }
                }
              }
            }
            .pointerInput(isTraceMode, visibleXSpan, centerX) {
              if (isTraceMode) {
                detectTapGestures { offset ->
                  if (size.width > 0) {
                    val xMin = centerX - visibleXSpan / 2.0
                    traceXValue = xMin + (offset.x / size.width) * visibleXSpan
                  }
                }
              }
            }
            .pointerInput(isTraceMode, visibleXSpan, centerX) {
              if (isTraceMode) {
                detectDragGestures(
                  onDragStart = { offset ->
                    if (size.width > 0) {
                      val xMin = centerX - visibleXSpan / 2.0
                      traceXValue = xMin + (offset.x / size.width) * visibleXSpan
                    }
                  },
                  onDrag = { change, _ ->
                    change.consume()
                    if (size.width > 0) {
                      val xMin = centerX - visibleXSpan / 2.0
                      traceXValue = xMin + (change.position.x / size.width) * visibleXSpan
                    }
                  },
                )
              }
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

        // Adaptive grid step
        val step = niceGridStep(72.0 / scale)
        val minorStep = step / 2.0

        // Minor vertical grid lines
        val firstMinorX = floor(xMin / minorStep) * minorStep
        var gx = firstMinorX
        var guard = 0
        while (gx <= xMax && guard++ < 200) {
          val sx = worldToScreenX(gx)
          drawLine(minorGridColor, Offset(sx, 0f), Offset(sx, size.height), strokeWidth = 1f)
          gx += minorStep
        }

        // Minor horizontal grid lines
        val firstMinorY = floor(yMin / minorStep) * minorStep
        var gy = firstMinorY
        guard = 0
        while (gy <= yMax && guard++ < 200) {
          val sy = worldToScreenY(gy)
          drawLine(minorGridColor, Offset(0f, sy), Offset(size.width, sy), strokeWidth = 1f)
          gy += minorStep
        }

        // Major vertical grid lines & X labels
        val originScreenY = worldToScreenY(0.0).coerceIn(14f, size.height - 24f)
        val firstMajorX = ceil(xMin / step) * step
        gx = firstMajorX
        guard = 0
        while (gx <= xMax && guard++ < 100) {
          val sx = worldToScreenX(gx)
          drawLine(majorGridColor, Offset(sx, 0f), Offset(sx, size.height), strokeWidth = 1.25f)
          if (abs(gx) > step * 0.1) {
            val label = formatAxisNumber(gx)
            val measured = textMeasurer.measure(label, axisLabelStyle)
            val lx = (sx - measured.size.width / 2f).coerceIn(4f, size.width - measured.size.width - 4f)
            drawText(measured, topLeft = Offset(lx, originScreenY + 4f))
          }
          gx += step
        }

        // Major horizontal grid lines & Y labels
        val originScreenX = worldToScreenX(0.0).coerceIn(6f, size.width - 44f)
        val firstMajorY = ceil(yMin / step) * step
        gy = firstMajorY
        guard = 0
        while (gy <= yMax && guard++ < 100) {
          val sy = worldToScreenY(gy)
          drawLine(majorGridColor, Offset(0f, sy), Offset(size.width, sy), strokeWidth = 1.25f)
          if (abs(gy) > step * 0.1) {
            val label = formatAxisNumber(gy)
            val measured = textMeasurer.measure(label, axisLabelStyle)
            val ly = (sy - measured.size.height / 2f).coerceIn(4f, size.height - measured.size.height - 4f)
            drawText(measured, topLeft = Offset(originScreenX + 5f, ly))
          }
          gy += step
        }

        // Primary X and Y axes
        if (0.0 in xMin..xMax) {
          val ax = worldToScreenX(0.0)
          drawLine(axisColor, Offset(ax, 0f), Offset(ax, size.height), strokeWidth = 2.2f)
        }
        if (0.0 in yMin..yMax) {
          val ay = worldToScreenY(0.0)
          drawLine(axisColor, Offset(0f, ay), Offset(size.width, ay), strokeWidth = 2.2f)
        }

        // Sample and render each visible function in real time
        val samples = (size.width / 2.2f).toInt().coerceIn(220, 620)
        val jumpLimit = visibleYSpan * 1.45

        functions.forEachIndexed { idx, fn ->
          if (!fn.isVisible || fn.expression.isBlank()) return@forEachIndexed
          val color = curveColors[idx % curveColors.size]
          val path = Path()
          var needsMoveTo = true
          var prevY: Double? = null

          for (i in 0..samples) {
            val sx = (i.toFloat() / samples) * size.width
            val wx = xMin + (i.toDouble() / samples) * visibleXSpan
            val wy = parser.evaluateGraphPoint(fn.expression, wx, angleMode)

            if (wy == null || abs(wy - centerY) > visibleYSpan * 4.0) {
              needsMoveTo = true
              prevY = null
              continue
            }

            // Detect asymptote discontinuity (e.g., 1/x or tan(x))
            val lastY = prevY
            if (lastY != null && abs(wy - lastY) > jumpLimit && ((wy > 0) != (lastY > 0))) {
              needsMoveTo = true
            }

            val sy = worldToScreenY(wy)
            if (needsMoveTo) {
              path.moveTo(sx, sy)
              needsMoveTo = false
            } else {
              path.lineTo(sx, sy)
            }
            prevY = wy
          }

          // Soft ambient glow underlay + crisp foreground curve
          drawPath(
            path = path,
            color = color.copy(alpha = 0.24f),
            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
        }

        // Crosshair Trace Overlay on active function
        val activeTraceX = if (isTraceMode) (traceXValue ?: centerX) else null
        if (activeTraceX != null && selectedFunction.expression.isNotBlank()) {
          val tx = worldToScreenX(activeTraceX)
          drawLine(
            color = crosshairColor,
            start = Offset(tx, 0f),
            end = Offset(tx, size.height),
            strokeWidth = 1.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
          )
          val tyWorld = parser.evaluateGraphPoint(selectedFunction.expression, activeTraceX, angleMode)
          if (tyWorld != null && tyWorld in (yMin - visibleYSpan)..(yMax + visibleYSpan)) {
            val ty = worldToScreenY(tyWorld)
            drawLine(
              color = crosshairColor,
              start = Offset(0f, ty),
              end = Offset(size.width, ty),
              strokeWidth = 1.5f,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
            )
            drawCircle(color = selectedColor.copy(alpha = 0.28f), radius = 12.dp.toPx(), center = Offset(tx, ty))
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
        Box(
          modifier =
            Modifier.glassSurface(spec = glass.operatorSurface, shape = CircleShape)
              .clickable(onClick = onToggleAngleMode)
              .padding(horizontal = 10.dp, vertical = 5.dp)
              .testTag("graph_angle_badge")
        ) {
          Text(
            text = angleMode.name,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        if (isTraceMode) {
          val tx = traceXValue ?: centerX
          val ty =
            if (selectedFunction.expression.isNotBlank()) {
              parser.evaluateGraphPoint(selectedFunction.expression, tx, angleMode)
            } else {
              null
            }
          val traceText =
            if (ty != null) {
              "x=${formatTraceNum(tx)}  ${selectedFunction.label}=${formatTraceNum(ty)}"
            } else {
              "x=${formatTraceNum(tx)}  ${selectedFunction.label}=undef"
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
              fontSize = 11.sp,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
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
          testTag = "graph_zoom_out",
          onClick = { visibleXSpan = (visibleXSpan * 1.35).coerceAtMost(200.0) },
        )
        GraphControlChip(
          icon = Icons.Rounded.Add,
          contentDescription = stringResource(R.string.cd_graph_zoom_in),
          testTag = "graph_zoom_in",
          onClick = { visibleXSpan = (visibleXSpan / 1.35).coerceAtLeast(0.4) },
        )
        GraphControlChip(
          icon = Icons.Rounded.CenterFocusStrong,
          contentDescription = stringResource(R.string.cd_graph_reset),
          testTag = "graph_reset_view",
          onClick = {
            centerX = 0.0
            centerY = 0.0
            visibleXSpan = 12.0
            traceXValue = 0.0
          },
        )
      }
    }

    // 2. Function Slots + Live Equation Editor Card
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .glassSurface(spec = glass.panelSurface, shape = RoundedCornerShape(22.dp))
          .padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Function slot selector tabs (f(x), g(x), h(x))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        functions.forEachIndexed { idx, fn ->
          val color = curveColors[idx % curveColors.size]
          val isSelected = fn.id == selectedFunction.id
          Row(
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .glassSurface(
                  spec = if (isSelected) glass.operatorSurface else glass.digitSurface,
                  shape = RoundedCornerShape(14.dp),
                )
                .clickable { onSelectFunction(fn.id) }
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
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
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
                Modifier.size(18.dp)
                  .clickable { onToggleVisibility(fn.id) }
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
            .glassSurface(spec = glass.digitSurface, shape = RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${selectedFunction.label} =",
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 15.sp,
          color = selectedColor,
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
        IconButton(
          onClick = onToggleVoiceInput,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("graph_voice_input_button"),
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
          IconButton(
            onClick = { onUpdateExpression(selectedFunction.id, "") },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("graph_clear_expr"),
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
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        GraphTokens.forEach { token ->
          Box(
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .heightIn(min = 42.dp)
                .glassSurface(spec = glass.utilitySurface, shape = RoundedCornerShape(11.dp))
                .clickable {
                  onUpdateExpression(selectedFunction.id, selectedFunction.expression + token)
                }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = token,
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 13.sp,
              color = glass.utilityText,
            )
          }
        }
      }

      // Quick curve presets row
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        GraphPresets.forEach { preset ->
          Box(
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .glassSurface(spec = glass.operatorSurface, shape = CircleShape)
                .clickable { onUpdateExpression(selectedFunction.id, preset) }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = preset,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 12.sp,
              color = MaterialTheme.colorScheme.primary,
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
) {
  val glass = LocalGlassPalette.current
  Box(
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .size(44.dp)
        .glassSurface(
          spec = if (isActive) glass.operatorActiveSurface else glass.pillSurface,
          shape = CircleShape,
        )
        .clickable(onClick = onClick)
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

private fun niceGridStep(rawStep: Double): Double {
  val safe = rawStep.coerceAtLeast(1e-6)
  val exponent = floor(log10(safe))
  val magnitude = 10.0.pow(exponent)
  val fraction = safe / magnitude
  val niceFraction =
    when {
      fraction <= 1.5 -> 1.0
      fraction <= 3.5 -> 2.0
      fraction <= 7.5 -> 5.0
      else -> 10.0
    }
  return niceFraction * magnitude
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
