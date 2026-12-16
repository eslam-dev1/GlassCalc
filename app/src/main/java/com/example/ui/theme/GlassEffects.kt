package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Applies a layered Android glassmorphic surface:
 * 1. Multi-stop translucent gradient fill
 * 2. Soft internal specular sheen across the upper glass edge (behind content)
 * 3. Luminous directional rim border
 */
fun Modifier.glassSurface(
  spec: GlassSurfaceSpec,
  shape: Shape,
  borderWidth: Dp = 1.dp,
): Modifier =
  this.clip(shape)
    .background(brush = spec.fillBrush, shape = shape)
    .drawBehind {
      drawRoundRect(
        brush =
          Brush.verticalGradient(
            colors = listOf(spec.innerHighlight, Color.Transparent),
            startY = 0f,
            endY = size.height * 0.48f,
          ),
        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
        size = Size(size.width, size.height * 0.48f),
      )
    }
    .border(width = borderWidth, brush = spec.borderBrush, shape = shape)

/**
 * Applies hardware-accelerated RenderEffect blur on Android 12+ (API 31+)
 * when a modal glass overlay is active above underlying content.
 */
fun Modifier.androidBackdropBlur(enabled: Boolean, radius: Dp = 14.dp): Modifier {
  return if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    this.blur(radius = radius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
  } else {
    this
  }
}

/**
 * Full-bleed atmospheric backdrop with GPU-blurred aurora orbs on Android 12+
 * and smooth radial gradient falloff on API 24-30.
 */
@Composable
fun GlassAuroraBackdrop(modifier: Modifier = Modifier) {
  val glass = LocalGlassPalette.current
  val orbAlphaScale = if (glass.isDark) 1f else 0.78f

  Box(modifier = modifier.fillMaxSize().background(glass.backdropBrush)) {
    val blurModifier =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.fillMaxSize().blur(radius = 48.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
      } else {
        Modifier.fillMaxSize()
      }

    Canvas(modifier = blurModifier) {
      // Top-right electric cyan orb
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                glass.ambientCyan.copy(alpha = 0.28f * orbAlphaScale),
                glass.ambientCyan.copy(alpha = 0.08f * orbAlphaScale),
                Color.Transparent,
              ),
            center = Offset(size.width * 0.86f, size.height * 0.14f),
            radius = size.maxDimension * 0.46f,
          ),
        radius = size.maxDimension * 0.46f,
        center = Offset(size.width * 0.86f, size.height * 0.14f),
      )

      // Center-left indigo depth orb
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                glass.ambientIndigo.copy(alpha = 0.20f * orbAlphaScale),
                glass.ambientIndigo.copy(alpha = 0.05f * orbAlphaScale),
                Color.Transparent,
              ),
            center = Offset(size.width * 0.18f, size.height * 0.42f),
            radius = size.maxDimension * 0.42f,
          ),
        radius = size.maxDimension * 0.42f,
        center = Offset(size.width * 0.18f, size.height * 0.42f),
      )

      // Bottom-left warm amber orb behind Equals / lower keypad
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                glass.ambientAmber.copy(alpha = 0.24f * orbAlphaScale),
                glass.ambientAmber.copy(alpha = 0.06f * orbAlphaScale),
                Color.Transparent,
              ),
            center = Offset(size.width * 0.24f, size.height * 0.86f),
            radius = size.maxDimension * 0.48f,
          ),
        radius = size.maxDimension * 0.48f,
        center = Offset(size.width * 0.24f, size.height * 0.86f),
      )
    }
  }
}
