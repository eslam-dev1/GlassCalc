package com.example.ui

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveDisplaySpecTest {

  @Test
  fun compactNarrowPhone_classifiesCompactAndPreservesUsableGaps() {
    val spec =
      computeAdaptiveDisplaySpec(
        screenWidthDp = 320.dp,
        screenHeightDp = 640.dp,
        availableWidth = 320.dp,
        availableHeight = 640.dp,
        density = 2.0f,
        fontScale = 1.0f,
      )

    assertEquals(AdaptiveWidthClass.COMPACT, spec.widthClass)
    assertEquals(AdaptiveHeightClass.MEDIUM, spec.heightClass)
    assertTrue(spec.isTallNarrow)
    assertTrue(spec.isCompactWidth)
    assertFalse(spec.isDualPane)
    assertTrue(spec.keypadGap >= 5.dp)
    assertTrue(spec.bottomSheetMaxHeight >= 260.dp)
  }

  @Test
  fun compactHeightLandscape_usesCompactHeightGuardrails() {
    val spec =
      computeAdaptiveDisplaySpec(
        screenWidthDp = 720.dp,
        screenHeightDp = 380.dp,
        availableWidth = 720.dp,
        availableHeight = 360.dp,
        density = 2.5f,
        fontScale = 1.0f,
      )

    assertEquals(AdaptiveWidthClass.MEDIUM, spec.widthClass)
    assertEquals(AdaptiveHeightClass.COMPACT, spec.heightClass)
    assertFalse(spec.isDualPane)
    assertEquals(6.dp, spec.sectionSpacing)
  }

  @Test
  fun mediumAndExpandedViewports_enableDualPane() {
    val foldableSpec =
      computeAdaptiveDisplaySpec(
        screenWidthDp = 720.dp,
        screenHeightDp = 820.dp,
        availableWidth = 720.dp,
        availableHeight = 760.dp,
        density = 2.5f,
        fontScale = 1.0f,
      )
    assertEquals(AdaptiveWidthClass.MEDIUM, foldableSpec.widthClass)
    assertTrue(foldableSpec.isDualPane)

    val tabletSpec =
      computeAdaptiveDisplaySpec(
        screenWidthDp = 1024.dp,
        screenHeightDp = 768.dp,
        availableWidth = 1024.dp,
        availableHeight = 720.dp,
        density = 2.0f,
        fontScale = 1.0f,
      )
    assertEquals(AdaptiveWidthClass.EXPANDED, tabletSpec.widthClass)
    assertTrue(tabletSpec.isDualPane)
    assertEquals(640.dp, tabletSpec.singlePaneMaxWidth)
  }

  @Test
  fun boundedSp_respectsFontScaleWithinMinAndMaxBounds() {
    val normalSpec =
      computeAdaptiveDisplaySpec(
        screenWidthDp = 412.dp,
        screenHeightDp = 915.dp,
        availableWidth = 412.dp,
        availableHeight = 860.dp,
        density = 2.5f,
        fontScale = 1.0f,
      )
    val largeFontSpec = normalSpec.copy(fontScale = 2.0f)
    val smallFontSpec = normalSpec.copy(fontScale = 0.7f)

    val normalRendered = normalSpec.boundedSp(20f).value * normalSpec.fontScale
    val largeRendered = largeFontSpec.boundedSp(20f).value * largeFontSpec.fontScale
    val smallRendered = smallFontSpec.boundedSp(20f).value * smallFontSpec.fontScale

    assertEquals(20f, normalRendered, 0.05f)
    assertEquals(25f, largeRendered, 0.05f)
    assertEquals(17f, smallRendered, 0.05f)

    val largeResultRendered =
      largeFontSpec.displayResultFontSize(
        characterCount = 6,
        hasError = false,
        isScientificMode = false,
        isProDrawerOpen = false,
      ).value * largeFontSpec.fontScale
    assertTrue(largeResultRendered <= 58.1f)
    assertTrue(largeResultRendered >= 18f)
  }
}
