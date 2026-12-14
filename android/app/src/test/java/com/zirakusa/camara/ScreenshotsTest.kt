package com.zirakusa.camara

import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.matcher.ViewMatchers.isRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.zirakusa.camara.data.MapValues
import com.zirakusa.camara.data.Mode
import com.zirakusa.camara.data.Scene
import com.zirakusa.camara.data.Shot
import com.zirakusa.camara.ui.AppActions
import com.zirakusa.camara.ui.CamaraApp
import com.zirakusa.camara.ui.CamaraState
import com.zirakusa.camara.ui.Page
import com.zirakusa.camara.ui.theme.CamaraTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The camera (photo with grid, video recording), the permission card and Ajustes. A gradient stands in for the picture. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "es-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotsTest {
    @get:Rule val compose = createComposeRule()
    private fun shot(name: String) { compose.waitForIdle(); onView(isRoot()).captureRoboImage("build/screenshots/camara-$name.png") }
    /** Which shots the button next to the shutter asked a picture for (a warm square stands in for the photo). */
    private val pictured = mutableListOf<String>()
    private val fake = AppActions(preview = { m -> Box(m.background(Brush.verticalGradient(listOf(Color(0xFF6A8CAF), Color(0xFF2D3E50))))) },
        thumbnail = { s -> pictured += s.uri; androidx.compose.ui.graphics.ImageBitmap(64, 64).also {
            androidx.compose.ui.graphics.Canvas(it).drawRect(0f, 0f, 64f, 64f, androidx.compose.ui.graphics.Paint().apply { color = Color(0xFFE0A060) }) } })

    @Test fun allScreens() {
        val state = CamaraState(MapValues())
        val taken = mutableListOf<Mode>()
        state.shoot = { taken += it }
        state.zoomMin = 0.6f; state.zoomMax = 10f; state.changeGrid(true)
        state.saved(Shot(0, "content://media/1", "IMG.jpg", Mode.PHOTO, 0))
        compose.setContent { CamaraTheme(state.themeMode, state.accent) { CamaraApp(state, fake) } }
        compose.onNodeWithText("Permitir").assertExists()
        shot("permission")
        state.cameraAllowed = true
        compose.onNodeWithText("2×").assertExists()
        shot("photo")
        assertEquals("content://media/1", pictured.last())                     // the last photo, not a generic icon
        compose.onNodeWithContentDescription("Hacer foto").performClick(); assertEquals(listOf(Mode.PHOTO), taken)
        compose.onNodeWithText("VIDEO").performClick()
        state.started(); state.recorded = 75
        compose.onNodeWithText("● 01:15").assertExists()
        shot("recording")
        state.saved(Shot(0, "content://media/2", "VID.mp4", Mode.VIDEO, 0, 75))
        compose.waitForIdle(); assertEquals("content://media/2", pictured.last())  // a new shot shows at once
        state.page = Page.SETTINGS
        compose.onNodeWithText("Botones de volumen").assertExists()
        shot("settings")
        compose.onNodeWithText("5 s").performScrollTo().performClick(); assertEquals(com.zirakusa.camara.data.Timer.S5, state.timer)   // Ajustes › Temporizador
        compose.onNodeWithText("Temas y personalización").performScrollTo().assertExists()
        shot("settings-timer")
        state.page = Page.CAMERA; state.changeMode(Mode.PHOTO)
        compose.onNodeWithContentDescription("Ajustes rápidos").performClick()
        compose.onNodeWithText("Marca de agua").performScrollTo().performClick(); assertEquals(true, state.watermark)
        shot("quick")
        compose.onNodeWithContentDescription("Ajustes rápidos").performClick()
        compose.onNodeWithContentDescription("Más modos").performClick()
        compose.onNodeWithText("PRO").assertExists(); compose.onNodeWithText("DOCUMENTOS").assertExists()   // every mode, with its icon
        shot("more")
        compose.onNodeWithContentDescription("Ver como lista").performClick(); assertEquals(true, state.moreAsList)
        compose.onNodeWithText("Elige tú la exposición, el ISO, el obturador y el balance de blancos.").assertExists()
        shot("more-list")
        compose.onAllNodesWithContentDescription("Ajustes").onLast().performClick(); assertEquals(Page.SETTINGS, state.page)   // the sheet's gear
        state.page = Page.CAMERA; state.panel = com.zirakusa.camara.ui.Panel.NONE
        compose.onNodeWithContentDescription("Ajustes").performClick(); assertEquals(Page.SETTINGS, state.page)          // the gear on the top bar
        state.page = Page.CAMERA
        compose.onNodeWithContentDescription("Más modos").performClick()
        compose.onNodeWithText("PRO").performClick()
        compose.onNodeWithText("ISO").performClick(); compose.onNodeWithText("800").performClick(); assertEquals(800, state.iso)
        shot("pro")
        state.changeScene(Scene.PORTRAIT)
        compose.onNodeWithText("35 MM").assertExists()
        shot("portrait")
    }

    /** «Estados y errores»: the permission denied for good, a camera that won't open (with a way out) and a lost photo. */
    @Test fun errorStates() {
        val state = CamaraState(MapValues())
        var retried = 0; var left = 0
        val actions = AppActions(preview = fake.preview, retry = { retried++ }, leave = { left++ })
        state.permissionBlocked = true
        compose.setContent { CamaraTheme(state.themeMode, state.accent) { CamaraApp(state, actions) } }
        compose.onNodeWithText("Abrir permisos").assertExists()
        shot("permission-blocked")
        state.cameraAllowed = true; state.cameraBroken = true
        compose.onNodeWithText("No se pudo abrir la cámara").assertExists()
        shot("camera-failed")
        compose.onNodeWithText("Reintentar").performClick(); assertEquals(1, retried)
        compose.onNodeWithText("Volver").performClick(); assertEquals(1, left)
        state.cameraBroken = false; state.failed(Mode.PHOTO)
        compose.onNodeWithText("No se pudo guardar la foto. Prueba otra vez.").assertExists()
        shot("photo-failed")
    }
}
