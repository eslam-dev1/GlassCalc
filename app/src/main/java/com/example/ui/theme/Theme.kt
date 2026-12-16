package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class GlassSurfaceSpec(
  val fillBrush: Brush,
  val borderBrush: Brush,
  val innerHighlight: Color,
  val ambientGlow: Color,
  val glowIntensity: Float = 0f,
)

@Immutable
data class GlassPalette(
  val isDark: Boolean,
  val isHighIntensityGlass: Boolean,
  val glowIntensity: Float,
  val backdropBrush: Brush,
  val ambientCyan: Color,
  val ambientIndigo: Color,
  val ambientAmber: Color,
  val displaySurface: GlassSurfaceSpec,
  val panelSurface: GlassSurfaceSpec,
  val digitSurface: GlassSurfaceSpec,
  val utilitySurface: GlassSurfaceSpec,
  val operatorSurface: GlassSurfaceSpec,
  val operatorActiveSurface: GlassSurfaceSpec,
  val equalsSurface: GlassSurfaceSpec,
  val pillSurface: GlassSurfaceSpec,
  val operatorText: Color,
  val operatorActiveText: Color,
  val utilityText: Color,
  val equalsText: Color,
  val scrimTint: Color,
)

private val DarkBorderBrush =
  Brush.linearGradient(
    colors = listOf(DarkGlassBorderTop, DarkGlassBorderMid, DarkGlassBorderBottom)
  )

private val LightBorderBrush =
  Brush.linearGradient(
    colors = listOf(LightGlassBorderTop, LightGlassBorderMid, LightGlassBorderBottom)
  )

private val EqualsSurfaceSpec =
  GlassSurfaceSpec(
    fillBrush =
      Brush.linearGradient(
        colors = listOf(EqualsGradientStart, EqualsGradientMid, EqualsGradientEnd)
      ),
    borderBrush =
      Brush.linearGradient(
        colors = listOf(Color(0x80FFFFFF), Color(0x33FDE68A), Color(0x1AFFFFFF))
      ),
    innerHighlight = Color(0x4DFFFFFF),
    ambientGlow = EqualsGradientEnd.copy(alpha = 0.28f),
  )

private val DarkGlassPalette =
  GlassPalette(
    isDark = true,
    isHighIntensityGlass = false,
    glowIntensity = 0f,
    backdropBrush =
      Brush.verticalGradient(
        colors = listOf(DarkBackgroundTop, DarkBackgroundMid, DarkBackgroundBottom)
      ),
    ambientCyan = DarkAmbientCyan,
    ambientIndigo = DarkAmbientIndigo,
    ambientAmber = DarkAmbientAmber,
    displaySurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(DarkDisplayGlassStart, DarkDisplayGlassEnd)),
        borderBrush = DarkBorderBrush,
        innerHighlight = DarkInnerHighlight,
        ambientGlow = DarkAmbientCyan.copy(alpha = 0.14f),
      ),
    panelSurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(DarkPanelGlassStart, DarkPanelGlassEnd)),
        borderBrush = DarkBorderBrush,
        innerHighlight = DarkInnerHighlight,
        ambientGlow = DarkAmbientIndigo.copy(alpha = 0.12f),
      ),
    digitSurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(DarkDigitGlassStart, DarkDigitGlassEnd)),
        borderBrush = DarkBorderBrush,
        innerHighlight = Color(0x1FFFFFFF),
        ambientGlow = Color.Transparent,
      ),
    utilitySurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(DarkUtilityGlassStart, DarkUtilityGlassEnd)),
        borderBrush = DarkBorderBrush,
        innerHighlight = Color(0x24FFFFFF),
        ambientGlow = Color.Transparent,
      ),
    operatorSurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(DarkOperatorGlassStart, DarkOperatorGlassEnd)),
        borderBrush =
          Brush.linearGradient(
            colors = listOf(Color(0x6667E8F9), Color(0x2822D3EE), Color(0x140891B2))
          ),
        innerHighlight = Color(0x29A5F3FC),
        ambientGlow = DarkAmbientCyan.copy(alpha = 0.10f),
      ),
    operatorActiveSurface =
      GlassSurfaceSpec(
        fillBrush =
          Brush.linearGradient(colors = listOf(DarkOperatorActiveStart, DarkOperatorActiveEnd)),
        borderBrush = DarkBorderBrush,
        innerHighlight = Color(0x45FFFFFF),
        ambientGlow = DarkAmbientCyan.copy(alpha = 0.24f),
      ),
    equalsSurface = EqualsSurfaceSpec,
    pillSurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(DarkDisplayGlassStart, DarkPanelGlassEnd)),
        borderBrush = DarkBorderBrush,
        innerHighlight = Color(0x24FFFFFF),
        ambientGlow = Color.Transparent,
      ),
    operatorText = Color(0xFF67E8F9),
    operatorActiveText = Color(0xFFFFFFFF),
    utilityText = Color(0xFFA5F3FC),
    equalsText = Color(0xFFFFFFFF),
    scrimTint = Color(0x66040711),
  )

val LocalGlassPalette = staticCompositionLocalOf { DarkGlassPalette }

private val DarkColorScheme =
  darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    tertiary = DarkTertiary,
    background = DarkBackgroundTop,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = DarkOnSurfaceVariant,
    error = DarkError,
    onError = Color.White,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    tertiary = LightTertiary,
    background = LightBackgroundTop,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = Color(0xFFE2EDF8),
    onSurfaceVariant = LightOnSurfaceVariant,
    error = LightError,
    onError = Color.White,
  )

private val CalculatorShapes =
  Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

private val ThemeAnimationSpec = tween<Color>(durationMillis = 420, easing = FastOutSlowInEasing)

@Composable
private fun animateThemeColor(target: Color, label: String): Color {
  val animated by animateColorAsState(targetValue = target, animationSpec = ThemeAnimationSpec, label = label)
  return animated
}

@Composable
private fun animatedColorScheme(darkTheme: Boolean): ColorScheme {
  val target = if (darkTheme) DarkColorScheme else LightColorScheme
  return target.copy(
    primary = animateThemeColor(target.primary, "primary"),
    onPrimary = animateThemeColor(target.onPrimary, "onPrimary"),
    secondary = animateThemeColor(target.secondary, "secondary"),
    onSecondary = animateThemeColor(target.onSecondary, "onSecondary"),
    tertiary = animateThemeColor(target.tertiary, "tertiary"),
    background = animateThemeColor(target.background, "background"),
    onBackground = animateThemeColor(target.onBackground, "onBackground"),
    surface = animateThemeColor(target.surface, "surface"),
    onSurface = animateThemeColor(target.onSurface, "onSurface"),
    surfaceVariant = animateThemeColor(target.surfaceVariant, "surfaceVariant"),
    onSurfaceVariant = animateThemeColor(target.onSurfaceVariant, "onSurfaceVariant"),
    error = animateThemeColor(target.error, "error"),
    onError = animateThemeColor(target.onError, "onError"),
  )
}

@Composable
private fun animatedGlassPalette(
  darkTheme: Boolean,
  highIntensityGlass: Boolean,
): GlassPalette {
  val glowIntensity by
    animateFloatAsState(
      targetValue = if (highIntensityGlass) 1f else 0f,
      animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
      label = "glass_glow_intensity",
    )

  val bgTop = animateThemeColor(if (darkTheme) DarkBackgroundTop else LightBackgroundTop, "bgTop")
  val bgMid = animateThemeColor(if (darkTheme) DarkBackgroundMid else LightBackgroundMid, "bgMid")
  val bgBottom = animateThemeColor(if (darkTheme) DarkBackgroundBottom else LightBackgroundBottom, "bgBottom")

  val ambientCyan = animateThemeColor(if (darkTheme) DarkAmbientCyan else LightAmbientCyan, "ambientCyan")
  val ambientIndigo = animateThemeColor(if (darkTheme) DarkAmbientIndigo else LightAmbientIndigo, "ambientIndigo")
  val ambientAmber = animateThemeColor(if (darkTheme) DarkAmbientAmber else LightAmbientAmber, "ambientAmber")

  val borderTopTarget =
    when {
      highIntensityGlass && darkTheme -> Color(0x99A5F3FC)
      highIntensityGlass -> Color(0xFFFFFFFF)
      darkTheme -> DarkGlassBorderTop
      else -> LightGlassBorderTop
    }
  val borderMidTarget =
    when {
      highIntensityGlass && darkTheme -> Color(0x6638BDF8)
      highIntensityGlass -> Color(0x9938BDF8)
      darkTheme -> DarkGlassBorderMid
      else -> LightGlassBorderMid
    }
  val borderBottomTarget =
    when {
      highIntensityGlass && darkTheme -> Color(0x40818CF8)
      highIntensityGlass -> Color(0x666366F1)
      darkTheme -> DarkGlassBorderBottom
      else -> LightGlassBorderBottom
    }

  val borderTop = animateThemeColor(borderTopTarget, "borderTop")
  val borderMid = animateThemeColor(borderMidTarget, "borderMid")
  val borderBottom = animateThemeColor(borderBottomTarget, "borderBottom")
  val borderBrush = Brush.linearGradient(colors = listOf(borderTop, borderMid, borderBottom))

  val innerHighlight =
    animateThemeColor(
      if (highIntensityGlass) {
        if (darkTheme) Color(0x42A5F3FC) else Color(0xE0FFFFFF)
      } else {
        if (darkTheme) DarkInnerHighlight else LightInnerHighlight
      },
      "innerHighlight",
    )

  val fillAlphaScale = 1f - 0.14f * glowIntensity
  val displayStart = animateThemeColor(
    (if (darkTheme) DarkDisplayGlassStart else LightDisplayGlassStart).let { it.copy(alpha = it.alpha * fillAlphaScale) },
    "displayStart",
  )
  val displayEnd = animateThemeColor(
    (if (darkTheme) DarkDisplayGlassEnd else LightDisplayGlassEnd).let { it.copy(alpha = it.alpha * fillAlphaScale) },
    "displayEnd",
  )

  val panelStart = animateThemeColor(
    (if (darkTheme) DarkPanelGlassStart else LightPanelGlassStart).let { it.copy(alpha = it.alpha * fillAlphaScale) },
    "panelStart",
  )
  val panelEnd = animateThemeColor(
    (if (darkTheme) DarkPanelGlassEnd else LightPanelGlassEnd).let { it.copy(alpha = it.alpha * fillAlphaScale) },
    "panelEnd",
  )

  val digitStart = animateThemeColor(if (darkTheme) DarkDigitGlassStart else LightDigitGlassStart, "digitStart")
  val digitEnd = animateThemeColor(if (darkTheme) DarkDigitGlassEnd else LightDigitGlassEnd, "digitEnd")

  val utilityStart = animateThemeColor(if (darkTheme) DarkUtilityGlassStart else LightUtilityGlassStart, "utilityStart")
  val utilityEnd = animateThemeColor(if (darkTheme) DarkUtilityGlassEnd else LightUtilityGlassEnd, "utilityEnd")

  val opStart = animateThemeColor(if (darkTheme) DarkOperatorGlassStart else LightOperatorGlassStart, "opStart")
  val opEnd = animateThemeColor(if (darkTheme) DarkOperatorGlassEnd else LightOperatorGlassEnd, "opEnd")

  val opBorder0 = animateThemeColor(
    if (darkTheme) {
      if (highIntensityGlass) Color(0xB367E8F9) else Color(0x6667E8F9)
    } else {
      Color(0xB8FFFFFF)
    },
    "opBorder0",
  )
  val opBorder1 = animateThemeColor(
    if (darkTheme) {
      if (highIntensityGlass) Color(0x6622D3EE) else Color(0x2822D3EE)
    } else {
      if (highIntensityGlass) Color(0x880284C7) else Color(0x520284C7)
    },
    "opBorder1",
  )
  val opBorder2 = animateThemeColor(if (darkTheme) Color(0x2E0891B2) else Color(0x3D0284C7), "opBorder2")

  val opActiveStart = animateThemeColor(if (darkTheme) DarkOperatorActiveStart else LightOperatorActiveStart, "opActiveStart")
  val opActiveEnd = animateThemeColor(if (darkTheme) DarkOperatorActiveEnd else LightOperatorActiveEnd, "opActiveEnd")

  val displayGlowAlpha = (if (darkTheme) 0.14f else 0.12f) + 0.24f * glowIntensity
  val panelGlowAlpha = (if (darkTheme) 0.12f else 0.10f) + 0.22f * glowIntensity
  val keyGlowAlpha = 0.10f * glowIntensity
  val opGlowAlpha = (if (darkTheme) 0.10f else 0.08f) + 0.20f * glowIntensity
  val opActiveGlowAlpha = (if (darkTheme) 0.24f else 0.22f) + 0.22f * glowIntensity

  return GlassPalette(
    isDark = darkTheme,
    isHighIntensityGlass = highIntensityGlass,
    glowIntensity = glowIntensity,
    backdropBrush = Brush.verticalGradient(colors = listOf(bgTop, bgMid, bgBottom)),
    ambientCyan = ambientCyan,
    ambientIndigo = ambientIndigo,
    ambientAmber = ambientAmber,
    displaySurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(displayStart, displayEnd)),
        borderBrush = borderBrush,
        innerHighlight = innerHighlight,
        ambientGlow = ambientCyan.copy(alpha = displayGlowAlpha),
        glowIntensity = glowIntensity,
      ),
    panelSurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(panelStart, panelEnd)),
        borderBrush = borderBrush,
        innerHighlight = innerHighlight,
        ambientGlow = ambientIndigo.copy(alpha = panelGlowAlpha),
        glowIntensity = glowIntensity,
      ),
    digitSurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(digitStart, digitEnd)),
        borderBrush = borderBrush,
        innerHighlight = animateThemeColor(if (darkTheme) Color(0x1FFFFFFF) else LightInnerHighlight, "digitHighlight"),
        ambientGlow = ambientCyan.copy(alpha = keyGlowAlpha),
        glowIntensity = glowIntensity * 0.45f,
      ),
    utilitySurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(utilityStart, utilityEnd)),
        borderBrush = borderBrush,
        innerHighlight = animateThemeColor(if (darkTheme) Color(0x24FFFFFF) else Color(0x99FFFFFF), "utilityHighlight"),
        ambientGlow = ambientIndigo.copy(alpha = keyGlowAlpha),
        glowIntensity = glowIntensity * 0.55f,
      ),
    operatorSurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(opStart, opEnd)),
        borderBrush = Brush.linearGradient(colors = listOf(opBorder0, opBorder1, opBorder2)),
        innerHighlight = animateThemeColor(if (darkTheme) Color(0x29A5F3FC) else Color(0x80FFFFFF), "opHighlight"),
        ambientGlow = ambientCyan.copy(alpha = opGlowAlpha),
        glowIntensity = glowIntensity,
      ),
    operatorActiveSurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(opActiveStart, opActiveEnd)),
        borderBrush = borderBrush,
        innerHighlight = animateThemeColor(if (darkTheme) Color(0x45FFFFFF) else Color(0x55FFFFFF), "opActiveHighlight"),
        ambientGlow = ambientCyan.copy(alpha = opActiveGlowAlpha),
        glowIntensity = glowIntensity,
      ),
    equalsSurface = EqualsSurfaceSpec.copy(glowIntensity = glowIntensity),
    pillSurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(displayStart, panelEnd)),
        borderBrush = borderBrush,
        innerHighlight = animateThemeColor(if (darkTheme) Color(0x24FFFFFF) else LightInnerHighlight, "pillHighlight"),
        ambientGlow = ambientCyan.copy(alpha = 0.14f * glowIntensity),
        glowIntensity = glowIntensity * 0.6f,
      ),
    operatorText = animateThemeColor(if (darkTheme) Color(0xFF67E8F9) else Color(0xFF0369A1), "opText"),
    operatorActiveText = Color(0xFFFFFFFF),
    utilityText = animateThemeColor(if (darkTheme) Color(0xFFA5F3FC) else Color(0xFF0E7490), "utilityText"),
    equalsText = Color(0xFFFFFFFF),
    scrimTint = animateThemeColor(if (darkTheme) Color(0x66040711) else Color(0x40CBD5E1), "scrimTint"),
  )
}

@Composable
fun GlassCalcTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  highIntensityGlass: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = animatedColorScheme(darkTheme = darkTheme)
  val glassPalette = animatedGlassPalette(darkTheme = darkTheme, highIntensityGlass = highIntensityGlass)

  CompositionLocalProvider(LocalGlassPalette provides glassPalette) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = CalculatorTypography,
      shapes = CalculatorShapes,
      content = content,
    )
  }
}
