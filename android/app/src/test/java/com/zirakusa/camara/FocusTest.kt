package com.zirakusa.camara

import androidx.compose.ui.geometry.Offset
import com.zirakusa.camara.data.Focus
import com.zirakusa.camara.data.Lens
import com.zirakusa.camara.data.MapValues
import com.zirakusa.camara.ui.CamaraState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** El zoom .6, la cámara gran angular aparte, y tocar para enfocar con el sol de la exposición. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FocusTest {
    @Test fun theWidestStepIsWhateverTheCameraReaches() {
        assertEquals(listOf(0.5f, 1f, 2f, 5f), Lens.steps(0.5f, 10f))
        assertEquals(listOf(0.6f, 1f, 2f, 5f), Lens.steps(0.6f, 10f))      // no se perdía el .6 de la cámara del teléfono
        assertEquals(listOf(1f, 2f), Lens.steps(1f, 4f))
        assertEquals("0.6×", Lens.label(0.6f))
    }

    @Test fun aSeparateUltraWideCameraGetsItsOwnButton() {
        assertEquals(listOf(0.6f, 1f, 2f), Lens.steps(1f, 3f, 0.6f))
        assertEquals(listOf(1f, 2f), Lens.steps(1f, 3f, null))
        assertEquals(0.6f, Lens.ultraZoom(0.5f, 0.3f)!!, 0.001f)
        assertNull(Lens.ultraZoom(0.5f, 0.45f))                              // casi igual de ancha: no es gran angular
        assertNull(Lens.ultraZoom(0f, 0.3f))
    }

    @Test fun sunSlidesTheExposureAndStaysInRange() {
        assertEquals(0, Focus.index(0, 0f, 28f, 6))
        assertEquals(2, Focus.index(0, -56f, 28f, 6))                        // hacia arriba, más luz
        assertEquals(-3, Focus.index(0, 84f, 28f, 6))
        assertEquals(6, Focus.index(0, -9999f, 28f, 6))
        assertEquals(0, Focus.index(0, 50f, 28f, 0))
    }

    @Test fun swipesNeedToBeLongAndStraight() {
        assertEquals(1, Focus.swipe(5f, -200f, 100f)); assertEquals(-1, Focus.swipe(5f, 200f, 100f))
        assertEquals(0, Focus.swipe(0f, -40f, 100f)); assertEquals(0, Focus.swipe(250f, -200f, 100f))
    }

    @Test fun tappingFocusesAndSlidingChangesTheExposureOfThatPoint() {
        val state = CamaraState(MapValues())
        state.cameraAllowed = true; state.evMax = 6
        var at: Offset? = null; var ev: Int? = null
        state.focusAt = { at = it }; state.exposureTo = { ev = it }
        state.tapFocus(Offset(10f, 20f))
        assertEquals(Offset(10f, 20f), at); assertEquals(0, ev)
        state.focusExposure(3); assertEquals(3, state.focusEv); assertEquals(3, ev)
        state.focusExposure(99); assertEquals(6, state.focusEv)
        state.clearFocus(); assertNull(state.focusPoint); assertEquals(0, state.focusEv)
        state.focusExposure(2); assertEquals(0, state.focusEv)               // sin anillo no cambia nada
    }

    @Test fun ultraWideSwitchesOnTheCameraAndBackToTheMainOne() {
        val state = CamaraState(MapValues())
        state.zoomMin = 1f; state.zoomMax = 8f; state.ultraZoom = 0.6f
        assertEquals(listOf(0.6f, 1f, 2f, 5f), state.steps)
        state.zoomTo(0.6f); assertTrue(state.ultra); assertEquals(0.6f, state.zoomShown, 0.001f)
        state.zoomMax = 4f                                                   // el rango de la gran angular es menor
        assertEquals(listOf(0.6f, 1f, 2f, 5f), state.steps)
        state.zoomTo(2f); assertFalse(state.ultra); assertEquals(2f, state.zoom, 0.001f)
    }
}
