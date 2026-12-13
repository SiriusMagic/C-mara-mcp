package com.zirakusa.camara.ui.screens

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.NoPhotography
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.camara.R
import com.zirakusa.camara.data.Lens
import com.zirakusa.camara.data.Mode
import com.zirakusa.camara.data.Portrait
import com.zirakusa.camara.data.Scene
import com.zirakusa.camara.ui.AppActions
import com.zirakusa.camara.ui.CamaraState
import com.zirakusa.camara.ui.Notice
import com.zirakusa.camara.ui.Panel
import com.zirakusa.camara.ui.theme.CamaraColors
import com.zirakusa.familia.ui.FamiliaErrorState

internal val White = Color.White
internal val Glass = Color(0x55000000)
internal val Red = Color(0xFFFF453A)

/**
 * The camera: the top bar (flash, HDR, ˅ quick settings, colour style, shape); the picture in its shape with thirds, the
 * document frame and the countdown; zoom (or Retrato's 24/35/50 mm), Pro's dials, the modes and «Más»; the last shot, the
 * big button and the lens switch. Pinch zooms and a tap focuses.
 */
@Composable fun CameraScreen(state: CamaraState, actions: AppActions) = Box(Modifier.fillMaxSize().background(Color.Black)) {
    if (!state.cameraAllowed) return@Box Column(Modifier.align(Alignment.Center).padding(24.dp).clip(RoundedCornerShape(28.dp)).background(CamaraColors.Card).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Icon(Icons.Outlined.PhotoCamera, null, Modifier.size(48.dp), tint = CamaraColors.AccentText)
        Text(stringResource(R.string.allow_text), color = CamaraColors.Muted, textAlign = TextAlign.Center)
        if (state.permissionBlocked) Text(stringResource(R.string.allow_blocked), color = CamaraColors.Text, textAlign = TextAlign.Center)
        MainButton(stringResource(if (state.permissionBlocked) R.string.allow_settings else R.string.allow), onClick = actions.allow)
    }
    // The camera would not open: what happened and a way out (Reintentar or leave), never a black screen.
    if (state.cameraBroken) return@Box FamiliaErrorState(actions.leave, Modifier.background(CamaraColors.Background),
        title = stringResource(R.string.camera_failed_title), message = stringResource(R.string.camera_failed_text),
        icon = Icons.Outlined.NoPhotography, onRetry = actions.retry)
    val video = state.mode == Mode.VIDEO
    Box(Modifier.fillMaxWidth().align(Alignment.Center).aspectRatio(if (video) 9f / 16f else state.ratio.w.toFloat() / state.ratio.h)) {
        actions.preview(Modifier.fillMaxSize())
        FocusLayer(state)
        if (state.grid) Thirds()
        if (state.scene == Scene.DOCUMENT) DocumentFrame()
        if (state.flashBlink) Box(Modifier.fillMaxSize().background(Color(0xAAFFFFFF)))
        state.countdown?.let { Countdown(it, state.countdownFrom, Modifier.align(Alignment.Center)) }
        val notice = state.notice
        if (notice != null) NoticeLine(notice, Modifier.align(Alignment.TopCenter))
        else hint(state)?.let { Text(stringResource(it), Modifier.align(Alignment.TopCenter).padding(12.dp).clip(RoundedCornerShape(8.dp)).background(Glass)
            .padding(horizontal = 12.dp, vertical = 6.dp), color = White, fontSize = 14.sp) }
    }
    TopBar(state, Modifier.align(Alignment.TopCenter))
    Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (state.panel == Panel.NONE) {
            if (state.scene == Scene.PRO) ProPanel(state)
            if (state.scene == Scene.PORTRAIT) Focals(state) else if (state.scene != Scene.DUAL) ZoomPill(state)
        }
        when (state.panel) {
            Panel.QUICK -> QuickRow(state)
            Panel.FLASH -> FlashRow(state)
            else -> if (!state.recording) ModeStrip(state)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 36.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(Glass).border(2.dp, Color(0x66FFFFFF), RoundedCornerShape(14.dp))
                .clickable(enabled = state.last != null, onClickLabel = stringResource(R.string.last_shot), onClick = actions.openLast), contentAlignment = Alignment.Center) {
                LastShot(state, actions)
            }
            Shutter(state)
            Box(Modifier.size(52.dp).clip(CircleShape).background(Glass).clickable(enabled = !state.recording, onClickLabel = stringResource(R.string.flip), onClick = state::flip),
                contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Cameraswitch, stringResource(R.string.flip), tint = White) }
        }
    }
    if (state.panel == Panel.MORE) MoreSheet(state)
}

private fun hint(state: CamaraState): Int? = when {
    state.recording || state.countdown != null -> null
    state.scene == Scene.NIGHT -> R.string.night_hint
    state.scene == Scene.PORTRAIT && Scene.PORTRAIT in state.extensions -> R.string.portrait_hint
    state.scene == Scene.DOCUMENT -> R.string.document_hint
    else -> null
}

/** What went wrong with the last shot, on the picture where the eyes are, until the next press or mode. */
@Composable private fun NoticeLine(notice: Notice, modifier: Modifier) =
    Row(modifier.padding(12.dp).clip(RoundedCornerShape(8.dp)).background(Glass).padding(horizontal = 12.dp, vertical = 6.dp)
        .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Outlined.ErrorOutline, null, Modifier.size(18.dp), tint = Red)
        Text(stringResource(when (notice) {
            Notice.PHOTO_FAILED -> R.string.photo_failed
            Notice.VIDEO_FAILED -> R.string.video_failed
            Notice.DUAL_FAILED -> R.string.dual_failed
            Notice.NO_APP -> R.string.no_app
        }), color = White, fontSize = 14.sp)
    }

/** The self-timer: the seconds left, big, inside a ring that fills as they pass, and how to cancel. */
@Composable private fun Countdown(left: Int, from: Int, modifier: Modifier) =
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(190.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator({ if (from <= 0) 0f else (from - left + 1).toFloat() / from }, Modifier.fillMaxSize(), color = White,
                strokeWidth = 6.dp, trackColor = Color(0x44FFFFFF))
            Text("$left", color = White, fontSize = 110.sp, fontWeight = FontWeight.Light)
        }
        Text(stringResource(R.string.countdown_cancel), Modifier.clip(RoundedCornerShape(8.dp)).background(Glass).padding(horizontal = 12.dp, vertical = 6.dp),
            color = White, fontSize = 14.sp)
    }

/**
 * The last photo or video, small, like the phone's own camera: its picture as soon as it is saved (a ▶ on videos), or the
 * gallery icon while it loads or if Android can't make one.
 */
@Composable private fun LastShot(state: CamaraState, actions: AppActions) {
    val last = state.last ?: return
    val picture by produceState<ImageBitmap?>(null, last.uri) { value = runCatching { actions.thumbnail(last) }.getOrNull() }
    val shown = picture
    if (shown == null) Icon(Icons.Outlined.Image, stringResource(R.string.last_shot), tint = White)
    else Image(shown, stringResource(R.string.last_shot), Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    if (last.mode == Mode.VIDEO && shown != null) Icon(Icons.Filled.PlayArrow, null, Modifier.size(22.dp), tint = White)
}

/** The big round button: white for photos, red for video (a square while recording). */
@Composable private fun Shutter(state: CamaraState) {
    val video = state.mode == Mode.VIDEO
    val label = stringResource(when { state.recording -> R.string.stop; video -> R.string.record; else -> R.string.take })
    Box(Modifier.size(80.dp).clip(CircleShape).border(4.dp, White, CircleShape).clickable(onClickLabel = label, onClick = state::press)
        .semantics { contentDescription = label }.padding(8.dp),
        contentAlignment = Alignment.Center) {
        Box(Modifier.size(if (state.recording) 30.dp else 64.dp).clip(if (state.recording) RoundedCornerShape(6.dp) else CircleShape).background(if (video) Red else White))
    }
}

/** .6 · 1× · 3, as far as the camera reaches. */
@Composable private fun ZoomPill(state: CamaraState) {
    if (state.steps.size > 1) Row(Modifier.liquidGlass(CircleShape).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        state.steps.forEach { r ->
            val on = kotlin.math.abs(state.zoomShown - r) < 0.05f
            Text(if (on) Lens.label(state.zoomShown) else Lens.label(r), Modifier.size(42.dp).clip(CircleShape).background(if (on) Color(0x33FFFFFF) else Color.Transparent)
                .clickable { state.zoomTo(r) }.padding(top = 11.dp), color = if (on) CamaraColors.Accent else White, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}

/** Retrato: 24 MM · 35 MM · 50 MM. */
@Composable private fun Focals(state: CamaraState) = Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
    state.focals.forEach { mm ->
        val on = kotlin.math.abs(state.zoom - Portrait.zoom(mm)) < 0.05f
        Text(stringResource(R.string.mm, mm), Modifier.clip(CircleShape).clickable { state.zoomTo(Portrait.zoom(mm)) }.padding(horizontal = 8.dp, vertical = 6.dp),
            color = if (on) CamaraColors.Accent else White, fontSize = 15.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
    }
}

/** Lines of thirds, to place things well. */
@Composable private fun Thirds() = Canvas(Modifier.fillMaxSize()) {
    val c = Color(0x66FFFFFF); val w = 1.dp.toPx()
    for (i in 1..2) {
        drawLine(c, Offset(size.width * i / 3, 0f), Offset(size.width * i / 3, size.height), w)
        drawLine(c, Offset(0f, size.height * i / 3), Offset(size.width, size.height * i / 3), w)
    }
}

/** A sheet-shaped frame to line the page up with. */
@Composable private fun DocumentFrame() = Canvas(Modifier.fillMaxSize().padding(28.dp)) {
    drawRoundRect(Color(0xCCFFFFFF), Offset.Zero, Size(size.width, size.height), CornerRadius(12.dp.toPx()), style = Stroke(2.dp.toPx()))
}
