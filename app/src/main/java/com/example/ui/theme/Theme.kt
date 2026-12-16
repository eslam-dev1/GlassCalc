package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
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
)

@Immutable
data class GlassPalette(
  val isDark: Boolean,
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

private val LightGlassPalette =
  GlassPalette(
    isDark = false,
    backdropBrush =
      Brush.verticalGradient(
        colors = listOf(LightBackgroundTop, LightBackgroundMid, LightBackgroundBottom)
      ),
    ambientCyan = LightAmbientCyan,
    ambientIndigo = LightAmbientIndigo,
    ambientAmber = LightAmbientAmber,
    displaySurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(LightDisplayGlassStart, LightDisplayGlassEnd)),
        borderBrush = LightBorderBrush,
        innerHighlight = LightInnerHighlight,
        ambientGlow = LightAmbientCyan.copy(alpha = 0.12f),
      ),
    panelSurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(LightPanelGlassStart, LightPanelGlassEnd)),
        borderBrush = LightBorderBrush,
        innerHighlight = LightInnerHighlight,
        ambientGlow = LightAmbientIndigo.copy(alpha = 0.10f),
      ),
    digitSurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(LightDigitGlassStart, LightDigitGlassEnd)),
        borderBrush = LightBorderBrush,
        innerHighlight = LightInnerHighlight,
        ambientGlow = Color.Transparent,
      ),
    utilitySurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(LightUtilityGlassStart, LightUtilityGlassEnd)),
        borderBrush = LightBorderBrush,
        innerHighlight = Color(0x99FFFFFF),
        ambientGlow = Color.Transparent,
      ),
    operatorSurface =
      GlassSurfaceSpec(
        fillBrush =
          Brush.linearGradient(colors = listOf(LightOperatorGlassStart, LightOperatorGlassEnd)),
        borderBrush =
          Brush.linearGradient(
            colors = listOf(Color(0x99FFFFFF), Color(0x520284C7), Color(0x2E0284C7))
          ),
        innerHighlight = Color(0x80FFFFFF),
        ambientGlow = LightAmbientCyan.copy(alpha = 0.08f),
      ),
    operatorActiveSurface =
      GlassSurfaceSpec(
        fillBrush =
          Brush.linearGradient(colors = listOf(LightOperatorActiveStart, LightOperatorActiveEnd)),
        borderBrush = LightBorderBrush,
        innerHighlight = Color(0x55FFFFFF),
        ambientGlow = LightAmbientCyan.copy(alpha = 0.22f),
      ),
    equalsSurface = EqualsSurfaceSpec,
    pillSurface =
      GlassSurfaceSpec(
        fillBrush = Brush.linearGradient(colors = listOf(LightDisplayGlassStart, LightPanelGlassEnd)),
        borderBrush = LightBorderBrush,
        innerHighlight = LightInnerHighlight,
        ambientGlow = Color.Transparent,
      ),
    operatorText = Color(0xFF0369A1),
    operatorActiveText = Color(0xFFFFFFFF),
    utilityText = Color(0xFF0E7490),
    equalsText = Color(0xFFFFFFFF),
    scrimTint = Color(0x40CBD5E1),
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

@Composable
fun GlassCalcTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val glassPalette = if (darkTheme) DarkGlassPalette else LightGlassPalette

  CompositionLocalProvider(LocalGlassPalette provides glassPalette) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = CalculatorTypography,
      shapes = CalculatorShapes,
      content = content,
    )
  }
}
