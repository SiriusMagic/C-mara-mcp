package com.zirakusa.camara

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.zirakusa.camara.data.ColorStyle
import androidx.compose.ui.graphics.asImageBitmap
import com.zirakusa.camara.data.Mode
import com.zirakusa.camara.data.SharedValues
import com.zirakusa.camara.mcp.McpMode
import com.zirakusa.camara.ui.AppActions
import com.zirakusa.camara.ui.CamaraApp
import com.zirakusa.camara.ui.CamaraState
import com.zirakusa.camara.ui.Page
import com.zirakusa.camara.ui.Panel
import com.zirakusa.camara.ui.theme.CamaraTheme
import kotlinx.coroutines.launch
import android.content.Context
import com.zirakusa.familia.Languages

/** Creates the state and the camera, asks for permissions, keeps the camera in step with the settings, and the volume buttons shoot. */
class MainActivity : ComponentActivity() {
    /** Ajustes › Idioma (family module, as in Stone). */
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(Languages.wrap(newBase))

    private lateinit var state: CamaraState
    private lateinit var camera: Camera
    private val allow = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permissions()
        // Denied and Android won't ask again: «Permitir» then opens the app's permissions, so the card is never a dead end.
        state.permissionBlocked = !state.cameraAllowed && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppIcon.load(this)
        enableEdgeToEdge()
        state = CamaraState(SharedValues(this), launch = { block -> lifecycleScope.launch { block() } })
        camera = Camera(this, state)
        McpMode.onChanged = { state.reload() }
        McpMode.load(this)
        voice(intent)
        lifecycleScope.launch { snapshotFlow { listOf(state.scene, state.front, state.hdr, state.ultra) }.collect { camera.bind() } }
        lifecycleScope.launch { snapshotFlow { state.flashNow }.collect { camera.flash() } }
        lifecycleScope.launch { snapshotFlow { state.ratio to state.processed }.collect { camera.resolution() } }
        lifecycleScope.launch { snapshotFlow { state.quality }.collect(camera::quality) }
        lifecycleScope.launch { snapshotFlow { state.zoom }.collect(camera::zoom) }
        lifecycleScope.launch { snapshotFlow { listOf(state.ev, state.iso, state.shutter, state.balance, state.stabilization) }.collect { camera.tune() } }
        val actions = AppActions(preview = { m -> Preview(m) },
            allow = ::ask, openLast = ::openLast, thumbnail = ::thumbnail, openArka = ::openArka, retry = ::recreate, leave = ::finish)
        permissions()
        if (!state.cameraAllowed) ask()
        setContent {
            CamaraTheme(state.themeMode, state.accent) {
                // The camera is always dark: light bars on it.
                SideEffect { WindowCompat.getInsetsController(window, window.decorView).run { isAppearanceLightStatusBars = false; isAppearanceLightNavigationBars = false } }
                BackHandler(state.page != Page.CAMERA || state.panel != Panel.NONE) {
                    if (state.page == Page.CAMERA) state.panel = Panel.NONE else state.page = Page.CAMERA
                }
                CamaraApp(state, actions)
            }
        }
    }

    /** The live picture, with the colour style on it (Android 12 and later; the saved photo always has it). */
    @Composable private fun Preview(modifier: Modifier) {
        val style = state.color
        val effect = if (Build.VERSION.SDK_INT >= 31 && style != ColorStyle.NATURAL) colorEffect(style.matrix) else null
        val look = if (effect != null) modifier.graphicsLayer { renderEffect = effect } else modifier
        // TextureView (COMPATIBLE) so the colour style can be drawn over the picture.
        AndroidView({ PreviewView(it).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE; camera.view = this } }, look)
    }

    @RequiresApi(31) private fun colorEffect(m: FloatArray) = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(m)).asComposeRenderEffect()

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); voice(intent) }

    /** Lucía's «toma una foto» (only apps signed like Cámara may send it: the ACT permission on the alias). */
    private fun voice(i: Intent?) {
        if (i?.action != CAPTURE) return
        permissions()
        state.voiceCapture(selfie = i.getBooleanExtra("selfie", false))
        i.action = null                                    // not again when the screen turns
    }

    override fun onResume() {
        super.onResume()
        permissions(); state.reload()
        // Photos deleted in the gallery are forgotten here too.
        state.forget { s -> runCatching { contentResolver.query(s.uri.toUri(), arrayOf("_id"), null, null, null)?.use { it.count > 0 } ?: false }.getOrDefault(true) }
    }

    override fun onDestroy() { camera.release(); super.onDestroy() }

    /** The volume buttons take the photo or start and stop the video, as on most cameras. */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if ((keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) && state.volumeKeys && state.page == Page.CAMERA && state.cameraAllowed) {
            if (event?.repeatCount == 0) state.press()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun granted(p: String) = ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED
    private fun permissions() {
        state.cameraAllowed = granted(Manifest.permission.CAMERA) && (Build.VERSION.SDK_INT >= 29 || granted(Manifest.permission.WRITE_EXTERNAL_STORAGE))
        state.micAllowed = granted(Manifest.permission.RECORD_AUDIO)
    }
    private fun ask() = if (state.permissionBlocked) appPermissions() else allow.launch(buildList {
        add(Manifest.permission.CAMERA); add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT < 29) add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    }.toTypedArray())

    /** Android's page of this app (Permisos), for a camera denied for good. */
    private fun appPermissions() {
        try { startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri())) }
        catch (_: ActivityNotFoundException) { state.permissionBlocked = false; allow.launch(arrayOf(Manifest.permission.CAMERA)) }
    }

    /** The last photo or video, in Luma when installed, otherwise the phone's gallery. */
    private fun openLast() {
        val last = state.last ?: return
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(last.uri.toUri(), if (last.mode == Mode.PHOTO) "image/*" else "video/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try { startActivity(Intent(view).setPackage(LUMA)) } catch (_: ActivityNotFoundException) {
            try { startActivity(view) } catch (_: ActivityNotFoundException) { state.notice = com.zirakusa.camara.ui.Notice.NO_APP }
        }
    }

    /**
     * The last shot's small picture: Android's own thumbnail (10+), or on older phones a scaled-down photo or a video
     * frame. Only Cámara's own shots, which it may read without asking; nothing leaves the phone.
     */
    private suspend fun thumbnail(shot: com.zirakusa.camara.data.Shot): androidx.compose.ui.graphics.ImageBitmap? =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val uri = shot.uri.toUri()
            val bitmap = try {
                if (Build.VERSION.SDK_INT >= 29) contentResolver.loadThumbnail(uri, android.util.Size(256, 256), null)
                else if (shot.mode == Mode.PHOTO) contentResolver.openInputStream(uri)?.use {
                    android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = 8 })
                } else android.media.MediaMetadataRetriever().run { try { setDataSource(this@MainActivity, uri); getFrameAtTime(0) } finally { release() } }
            } catch (_: java.io.IOException) { null } catch (_: RuntimeException) { null }   // deleted meanwhile, unreadable, no frame
            bitmap?.asImageBitmap()
        }


    /** «Modo MCP» in Ajustes: it is turned on, allowed on the phone and given tokens in Arka, so this opens Arka. */
    private fun openArka() {
        val open = packageManager.getLaunchIntentForPackage("com.zirakusa.gatewayhub")
        if (open != null) startActivity(open) else Toast.makeText(this, R.string.mcp_no_arka, Toast.LENGTH_LONG).show()
    }

    companion object { const val LUMA = "app.luma.gallery"; const val CAPTURE = "com.zirakusa.family.action.CAPTURE" }
}
