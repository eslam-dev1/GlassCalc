package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class PressFeedbackState(
  val interactionSource: MutableInteractionSource,
  val scale: Float,
)

@Composable
fun rememberPressFeedback(
  pressedScale: Float = 0.94f,
  label: String = "press_scale",
): PressFeedbackState {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) pressedScale else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.68f),
      label = label,
    )
  return PressFeedbackState(interactionSource = interactionSource, scale = scale)
}

/**
 * Applies a layered Android glassmorphic surface:
 * 1. Multi-stop translucent gradient fill
 * 2. Cached internal specular sheen across the upper glass edge
 * 3. Luminous directional rim border
 */
fun Modifier.glassSurface(
  spec: GlassSurfaceSpec,
  shape: Shape,
  borderWidth: Dp = 1.dp,
): Modifier {
  val hasNeonGlow = spec.glowIntensity > 0.01f && spec.ambientGlow.alpha > 0.005f
  val effectiveBorderWidth = if (spec.glowIntensity > 0.01f) borderWidth + (0.45f * spec.glowIntensity).dp else borderWidth

  return this
    .then(
      if (hasNeonGlow) {
        Modifier.drawWithCache {
          val glowSpread = (10.dp.toPx() * spec.glowIntensity).coerceAtLeast(2f)
          val glowRadius = CornerRadius(24.dp.toPx() + glowSpread, 24.dp.toPx() + glowSpread)
          val outerGlowBrush =
            Brush.radialGradient(
              colors =
                listOf(
                  spec.ambientGlow.copy(alpha = (spec.ambientGlow.alpha * 0.55f).coerceAtMost(0.42f)),
                  spec.ambientGlow.copy(alpha = (spec.ambientGlow.alpha * 0.18f).coerceAtMost(0.18f)),
                  Color.Transparent,
                ),
              center = Offset(size.width * 0.5f, size.height * 0.5f),
              radius = (size.maxDimension * 0.72f + glowSpread).coerceAtLeast(1f),
            )
          val topLeft = Offset(-glowSpread * 0.45f, -glowSpread * 0.35f)
          val glowSize = Size(size.width + glowSpread * 0.9f, size.height + glowSpread * 0.7f)
          onDrawBehind {
            drawRoundRect(
              brush = outerGlowBrush,
              topLeft = topLeft,
              size = glowSize,
              cornerRadius = glowRadius,
            )
          }
        }
      } else {
        Modifier
      }
    )
    .clip(shape)
    .background(brush = spec.fillBrush, shape = shape)
    .drawWithCache {
      val sheenHeight = size.height * (0.48f + 0.12f * spec.glowIntensity)
      val sheenBrush =
        Brush.verticalGradient(
          colors = listOf(spec.innerHighlight, Color.Transparent),
          startY = 0f,
          endY = sheenHeight,
        )
      val cornerPx = 24.dp.toPx()
      val radius = CornerRadius(cornerPx, cornerPx)
      val sheenSize = Size(size.width, sheenHeight)
      val innerNeonBrush =
        if (hasNeonGlow) {
          Brush.verticalGradient(
            colors =
              listOf(
                spec.ambientGlow.copy(alpha = (spec.ambientGlow.alpha * 0.38f).coerceAtMost(0.26f)),
                Color.Transparent,
                spec.ambientGlow.copy(alpha = (spec.ambientGlow.alpha * 0.24f).coerceAtMost(0.18f)),
              ),
          )
        } else {
          null
        }
      onDrawBehind {
        if (innerNeonBrush != null) {
          drawRoundRect(
            brush = innerNeonBrush,
            cornerRadius = radius,
            size = size,
          )
        }
        drawRoundRect(
          brush = sheenBrush,
          cornerRadius = radius,
          size = sheenSize,
        )
      }
    }
    .border(width = effectiveBorderWidth, brush = spec.borderBrush, shape = shape)
}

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
 * Full-bleed atmospheric backdrop using pre-softened radial gradients
 * with optional high-intensity frosted RenderEffect diffusion and neon bloom.
 */
@Composable
fun GlassAuroraBackdrop(modifier: Modifier = Modifier) {
  val glass = LocalGlassPalette.current
  val baseAlphaScale = if (glass.isDark) 1f else 0.78f
  val orbAlphaScale = baseAlphaScale * (1f + 0.65f * glass.glowIntensity)
  val orbRadiusScale = 1f + 0.18f * glass.glowIntensity

  Box(modifier = modifier.fillMaxSize().background(glass.backdropBrush)) {
    Canvas(
      modifier =
        Modifier.fillMaxSize()
          .androidBackdropBlur(
            enabled = glass.isHighIntensityGlass,
            radius = (26 * glass.glowIntensity.coerceAtLeast(0.25f)).dp,
          )
    ) {
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                glass.ambientCyan.copy(alpha = (0.26f * orbAlphaScale).coerceAtMost(0.55f)),
                glass.ambientCyan.copy(alpha = (0.09f * orbAlphaScale).coerceAtMost(0.26f)),
                Color.Transparent,
              ),
            center = Offset(size.width * 0.86f, size.height * 0.14f),
            radius = size.maxDimension * 0.52f * orbRadiusScale,
          ),
        radius = size.maxDimension * 0.52f * orbRadiusScale,
        center = Offset(size.width * 0.86f, size.height * 0.14f),
      )

      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                glass.ambientIndigo.copy(alpha = (0.19f * orbAlphaScale).coerceAtMost(0.48f)),
                glass.ambientIndigo.copy(alpha = (0.06f * orbAlphaScale).coerceAtMost(0.22f)),
                Color.Transparent,
              ),
            center = Offset(size.width * 0.18f, size.height * 0.42f),
            radius = size.maxDimension * 0.48f * orbRadiusScale,
          ),
        radius = size.maxDimension * 0.48f * orbRadiusScale,
        center = Offset(size.width * 0.18f, size.height * 0.42f),
      )

      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                glass.ambientAmber.copy(alpha = (0.22f * orbAlphaScale).coerceAtMost(0.45f)),
                glass.ambientAmber.copy(alpha = (0.07f * orbAlphaScale).coerceAtMost(0.20f)),
                Color.Transparent,
              ),
            center = Offset(size.width * 0.24f, size.height * 0.86f),
            radius = size.maxDimension * 0.54f * orbRadiusScale,
          ),
        radius = size.maxDimension * 0.54f * orbRadiusScale,
        center = Offset(size.width * 0.24f, size.height * 0.86f),
      )

      if (glass.glowIntensity > 0.02f) {
        drawCircle(
          brush =
            Brush.radialGradient(
              colors =
                listOf(
                  glass.ambientCyan.copy(alpha = 0.20f * glass.glowIntensity * baseAlphaScale),
                  glass.ambientIndigo.copy(alpha = 0.08f * glass.glowIntensity * baseAlphaScale),
                  Color.Transparent,
                ),
              center = Offset(size.width * 0.72f, size.height * 0.62f),
              radius = size.maxDimension * 0.44f,
            ),
          radius = size.maxDimension * 0.44f,
          center = Offset(size.width * 0.72f, size.height * 0.62f),
        )
      }
    }
  }
}
