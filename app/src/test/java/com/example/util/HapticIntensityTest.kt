package com.example.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticIntensityTest {

  @Test
  fun fromLevel_mapsLightMediumStrongAndFallsBackToMedium() {
    assertEquals(HapticIntensity.LIGHT, HapticIntensity.fromLevel(0))
    assertEquals(HapticIntensity.MEDIUM, HapticIntensity.fromLevel(1))
    assertEquals(HapticIntensity.STRONG, HapticIntensity.fromLevel(2))
    assertEquals(HapticIntensity.MEDIUM, HapticIntensity.fromLevel(-1))
    assertEquals(HapticIntensity.MEDIUM, HapticIntensity.fromLevel(99))
  }

  @Test
  fun intensityScalesIncreaseMonotonically() {
    assertTrue(HapticIntensity.LIGHT.amplitudeScale < HapticIntensity.MEDIUM.amplitudeScale)
    assertTrue(HapticIntensity.MEDIUM.amplitudeScale < HapticIntensity.STRONG.amplitudeScale)
    assertTrue(HapticIntensity.LIGHT.durationScale < HapticIntensity.MEDIUM.durationScale)
    assertTrue(HapticIntensity.MEDIUM.durationScale < HapticIntensity.STRONG.durationScale)
  }
}
