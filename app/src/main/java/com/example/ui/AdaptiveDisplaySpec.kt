package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

enum class AdaptiveWidthClass {
  COMPACT,
  MEDIUM,
  EXPANDED,
}

enum class AdaptiveHeightClass {
  COMPACT,
  MEDIUM,
  EXPANDED,
}

@Immutable
data class AdaptiveDisplaySpec(
  val widthClass: AdaptiveWidthClass,
  val heightClass: AdaptiveHeightClass,
  val screenWidthDp: Dp,
  val screenHeightDp: Dp,
  val availableWidth: Dp,
  val availableHeight: Dp,
  val aspectRatio: Float,
  val density: Float,
  val fontScale: Float,
  val isTallNarrow: Boolean,
  val isCompactWidth: Boolean,
  val isDualPane: Boolean,
  val singlePaneMaxWidth: Dp,
  val horizontalPadding: Dp,
  val verticalPadding: Dp,
  val sectionSpacing: Dp,
  val keypadGap: Dp,
  val keypadCornerRadius: Dp,
  val cardCornerRadius: Dp,
  val chipCornerRadius: Dp,
  val toolbarPillHorizontalPadding: Dp,
  val toolbarPillVerticalPadding: Dp,
  val toolbarIconSize: Dp,
  val bottomSheetMaxHeight: Dp,
) {
  /**
   * Respects the user's system fontScale while clamping the rendered size into
   * safe bounds so numeric readouts, expressions, and keypad labels stay legible
   * at small scales and never clip at extreme accessibility scales.
   */
  fun boundedSp(
    baseSp: Float,
    minEffectiveSp: Float = baseSp * 0.85f,
    maxEffectiveSp: Float = baseSp * 1.25f,
  ): TextUnit {
    val safeScale = fontScale.coerceAtLeast(0.5f)
    val effective = (baseSp * safeScale).coerceIn(minEffectiveSp, maxEffectiveSp)
    return (effective / safeScale).sp
  }

  fun displayResultFontSize(
    characterCount: Int,
    hasError: Boolean,
    isScientificMode: Boolean,
    isProDrawerOpen: Boolean,
  ): TextUnit {
    val widthFactor =
      when (widthClass) {
        AdaptiveWidthClass.COMPACT -> (availableWidth.value / 390f).coerceIn(0.82f, 1.12f)
        AdaptiveWidthClass.MEDIUM -> 1.08f
        AdaptiveWidthClass.EXPANDED -> 1.16f
      }
    val heightFactor =
      when {
        heightClass == AdaptiveHeightClass.COMPACT -> 0.78f
        isScientificMode && isProDrawerOpen -> 0.84f
        isScientificMode -> 0.90f
        else -> 1.0f
      }
    val base =
      when {
        hasError -> 24f
        characterCount <= 7 -> 48f
        characterCount <= 11 -> 38f
        characterCount <= 15 -> 30f
        else -> 25f
      }
    val scaledBase = (base * widthFactor * heightFactor).coerceIn(20f, 54f)
    return boundedSp(
      baseSp = scaledBase,
      minEffectiveSp = 18f,
      maxEffectiveSp = (scaledBase * 1.18f).coerceAtMost(58f),
    )
  }

  fun keypadLabelSize(labelLength: Int): TextUnit {
    val widthScale = (availableWidth.value / 390f).coerceIn(0.86f, 1.15f)
    val heightScale =
      if (heightClass == AdaptiveHeightClass.COMPACT) 0.86f else 1.0f
    val base = if (labelLength > 2) 18f else 24f
    val scaled = (base * widthScale * heightScale).coerceIn(15f, 28f)
    return boundedSp(
      baseSp = scaled,
      minEffectiveSp = if (labelLength > 2) 14f else 18f,
      maxEffectiveSp = if (labelLength > 2) 22f else 30f,
    )
  }
}

val LocalAdaptiveDisplaySpec =
  staticCompositionLocalOf {
    computeAdaptiveDisplaySpec(
      screenWidthDp = 412.dp,
      screenHeightDp = 915.dp,
      availableWidth = 412.dp,
      availableHeight = 915.dp,
      density = 2.5f,
      fontScale = 1f,
    )
  }

@Composable
fun rememberAdaptiveDisplaySpec(
  availableWidth: Dp,
  availableHeight: Dp,
): AdaptiveDisplaySpec {
  val configuration = LocalConfiguration.current
  val densityInfo = LocalDensity.current
  val screenWidthDp = configuration.screenWidthDp.dp
  val screenHeightDp = configuration.screenHeightDp.dp
  val density = densityInfo.density
  val fontScale = densityInfo.fontScale

  return remember(
    screenWidthDp,
    screenHeightDp,
    availableWidth,
    availableHeight,
    density,
    fontScale,
  ) {
    computeAdaptiveDisplaySpec(
      screenWidthDp = screenWidthDp,
      screenHeightDp = screenHeightDp,
      availableWidth = availableWidth,
      availableHeight = availableHeight,
      density = density,
      fontScale = fontScale,
    )
  }
}

internal fun computeAdaptiveDisplaySpec(
  screenWidthDp: Dp,
  screenHeightDp: Dp,
  availableWidth: Dp,
  availableHeight: Dp,
  density: Float,
  fontScale: Float,
): AdaptiveDisplaySpec {
  val effectiveWidth = availableWidth.value.coerceAtLeast(240f)
  val effectiveHeight = availableHeight.value.coerceAtLeast(320f)
  val aspectRatio = effectiveHeight / effectiveWidth

  val widthClass =
    when {
      effectiveWidth < 600f -> AdaptiveWidthClass.COMPACT
      effectiveWidth < 840f -> AdaptiveWidthClass.MEDIUM
      else -> AdaptiveWidthClass.EXPANDED
    }

  val heightClass =
    when {
      effectiveHeight < 520f -> AdaptiveHeightClass.COMPACT
      effectiveHeight < 780f -> AdaptiveHeightClass.MEDIUM
      else -> AdaptiveHeightClass.EXPANDED
    }

  val isTallNarrow = aspectRatio >= 1.95f && widthClass == AdaptiveWidthClass.COMPACT
  val isDualPane =
    widthClass == AdaptiveWidthClass.EXPANDED ||
      (widthClass == AdaptiveWidthClass.MEDIUM &&
        effectiveWidth >= 700f &&
        heightClass != AdaptiveHeightClass.COMPACT)

  val minDim = min(effectiveWidth, effectiveHeight)
  val horizontalPadding = (effectiveWidth * 0.032f).coerceIn(10f, 24f).dp
  val verticalPadding = (effectiveHeight * 0.012f).coerceIn(6f, 16f).dp
  val sectionSpacing =
    when (heightClass) {
      AdaptiveHeightClass.COMPACT -> 6.dp
      AdaptiveHeightClass.MEDIUM -> (effectiveHeight * 0.010f).coerceIn(6f, 10f).dp
      AdaptiveHeightClass.EXPANDED -> (effectiveHeight * 0.011f).coerceIn(8f, 12f).dp
    }
  val keypadGap = (minDim * 0.018f).coerceIn(5f, 12f).dp
  val keypadCornerRadius = (minDim * 0.045f).coerceIn(14f, 24f).dp
  val cardCornerRadius = (minDim * 0.056f).coerceIn(18f, 28f).dp
  val chipCornerRadius = (minDim * 0.034f).coerceIn(11f, 16f).dp

  val compactWidth = effectiveWidth < 360f
  val toolbarPillHorizontalPadding =
    if (compactWidth) 8.dp else (effectiveWidth * 0.024f).coerceIn(9f, 14f).dp
  val toolbarPillVerticalPadding =
    if (heightClass == AdaptiveHeightClass.COMPACT) 6.dp else 8.dp
  val toolbarIconSize = if (compactWidth) 17.dp else 19.dp

  val singlePaneMaxWidth =
    when (widthClass) {
      AdaptiveWidthClass.COMPACT -> effectiveWidth.dp
      AdaptiveWidthClass.MEDIUM -> 580.dp
      AdaptiveWidthClass.EXPANDED -> 640.dp
    }

  val bottomSheetMaxHeight = (effectiveHeight * 0.80f).coerceAtLeast(260f).dp

  return AdaptiveDisplaySpec(
    widthClass = widthClass,
    heightClass = heightClass,
    screenWidthDp = screenWidthDp,
    screenHeightDp = screenHeightDp,
    availableWidth = availableWidth,
    availableHeight = availableHeight,
    aspectRatio = aspectRatio,
    density = density,
    fontScale = fontScale,
    isTallNarrow = isTallNarrow,
    isCompactWidth = widthClass == AdaptiveWidthClass.COMPACT,
    isDualPane = isDualPane,
    singlePaneMaxWidth = singlePaneMaxWidth,
    horizontalPadding = horizontalPadding,
    verticalPadding = verticalPadding,
    sectionSpacing = sectionSpacing,
    keypadGap = keypadGap,
    keypadCornerRadius = keypadCornerRadius,
    cardCornerRadius = cardCornerRadius,
    chipCornerRadius = chipCornerRadius,
    toolbarPillHorizontalPadding = toolbarPillHorizontalPadding,
    toolbarPillVerticalPadding = toolbarPillVerticalPadding,
    toolbarIconSize = toolbarIconSize,
    bottomSheetMaxHeight = bottomSheetMaxHeight,
  )
}
