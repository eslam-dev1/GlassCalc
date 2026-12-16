package com.example.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class GraphViewportTest {

  @Test
  fun panGesture_movesCenterOppositeToDragDirection() {
    val initial = GraphViewport(centerX = 0.0, centerY = 0.0, visibleXSpan = 12.0)
    // Width = 600px => scale = 50 px/unit. Panning +100px right moves centerX to -2.0, +50px down moves centerY to +1.0.
    val next =
      applyGraphTransform(
        viewport = initial,
        widthPx = 600f,
        heightPx = 400f,
        centroidX = 300f,
        centroidY = 200f,
        panX = 100f,
        panY = 50f,
        zoom = 1f,
      )

    assertEquals(-2.0, next.centerX, 1e-6)
    assertEquals(1.0, next.centerY, 1e-6)
    assertEquals(12.0, next.visibleXSpan, 1e-6)
  }

  @Test
  fun pinchToZoom_anchorsWorldCoordinateUnderFocalCentroid() {
    val initial = GraphViewport(centerX = 0.0, centerY = 0.0, visibleXSpan = 12.0)
    // Width = 600px, height = 400px => scale = 50 px/unit.
    // Centroid at (450, 100) => world (3.0, 2.0).
    val next =
      applyGraphTransform(
        viewport = initial,
        widthPx = 600f,
        heightPx = 400f,
        centroidX = 450f,
        centroidY = 100f,
        panX = 0f,
        panY = 0f,
        zoom = 2f,
      )

    assertEquals(6.0, next.visibleXSpan, 1e-6)
    val newScale = 600.0 / next.visibleXSpan
    val anchoredWorldX = next.centerX + (450.0 - 300.0) / newScale
    val anchoredWorldY = next.centerY + (200.0 - 100.0) / newScale

    assertEquals(3.0, anchoredWorldX, 1e-6)
    assertEquals(2.0, anchoredWorldY, 1e-6)
  }

  @Test
  fun pinchToZoom_clampsSpanAtMinAndMaxBoundsWithoutDrifting() {
    val zoomedIn = GraphViewport(centerX = 4.0, centerY = -2.0, visibleXSpan = GRAPH_MIN_X_SPAN)
    val clampedIn =
      applyGraphTransform(
        viewport = zoomedIn,
        widthPx = 600f,
        heightPx = 400f,
        centroidX = 450f,
        centroidY = 100f,
        panX = 0f,
        panY = 0f,
        zoom = 3f,
      )
    assertEquals(GRAPH_MIN_X_SPAN, clampedIn.visibleXSpan, 1e-6)
    assertEquals(4.0, clampedIn.centerX, 1e-6)
    assertEquals(-2.0, clampedIn.centerY, 1e-6)

    val zoomedOut = GraphViewport(centerX = -1.0, centerY = 5.0, visibleXSpan = GRAPH_MAX_X_SPAN)
    val clampedOut =
      applyGraphTransform(
        viewport = zoomedOut,
        widthPx = 600f,
        heightPx = 400f,
        centroidX = 120f,
        centroidY = 80f,
        panX = 0f,
        panY = 0f,
        zoom = 0.2f,
      )
    assertEquals(GRAPH_MAX_X_SPAN, clampedOut.visibleXSpan, 1e-6)
    assertEquals(-1.0, clampedOut.centerX, 1e-6)
    assertEquals(5.0, clampedOut.centerY, 1e-6)
  }

  @Test
  fun gridLevelSpec_crossfadesContinuouslyAcrossBoundaries() {
    val justBelowTwo = computeGridLevelSpec(1.9999)
    val justAboveTwo = computeGridLevelSpec(2.0001)
    assertEquals(0f, justBelowTwo.lowAlpha, 1e-3f)
    assertEquals(1f, justAboveTwo.lowAlpha, 1e-3f)
    assertEquals(0f, justAboveTwo.highExclusiveAlpha, 1e-3f)

    val justBelowFive = computeGridLevelSpec(4.9999)
    val justAboveFive = computeGridLevelSpec(5.0001)
    assertEquals(0f, justBelowFive.lowAlpha, 1e-3f)
    assertEquals(1f, justBelowFive.highExclusiveAlpha, 1e-3f)
    assertEquals(1f, justAboveFive.lowAlpha, 1e-3f)
  }
}
