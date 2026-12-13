package com.zirakusa.camara.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.zirakusa.camara.R
import com.zirakusa.camara.data.Focus
import com.zirakusa.camara.data.Lens
import com.zirakusa.camara.ui.CamaraState
import com.zirakusa.camara.ui.Panel
import com.zirakusa.camara.ui.theme.CamaraColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Over the picture: a tap focuses and meters there (a ring and a sun appear), sliding up or down changes how bright that
 * point is, a pinch zooms, and a swipe up (down) with no ring opens (closes) the quick settings.
 */
@Composable fun BoxScope.FocusLayer(state: CamaraState) {
    val density = LocalDensity.current
    val stepPx = with(density) { 28.dp.toPx() }
    val swipePx = with(density) { 70.dp.toPx() }
    Box(Modifier.matchParentSize().pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val slop = viewConfiguration.touchSlop
            var total = Offset.Zero; var moved = false; var pinched = false
            val startEv = state.focusEv
            do {
                val e = awaitPointerEvent()
                if (e.changes.count { it.pressed } >= 2) {
                    pinched = true
                    val z = e.calculateZoom()
                    if (z != 1f && state.scene != com.zirakusa.camara.data.Scene.DUAL)
                        state.zoomTo(Lens.pinch(state.zoomShown, z, state.steps.first(), maxOf(state.zoomMax, state.steps.last())))
                    e.changes.forEach { it.consume() }
                } else if (!pinched) {
                    total += e.changes[0].positionChange()
                    if (!moved && total.getDistance() > slop) moved = true
                    if (moved) {
                        if (state.focusPoint != null) state.focusExposure(Focus.index(startEv, total.y, stepPx, state.evMax))
                        e.changes.forEach { it.consume() }
                    }
                }
            } while (e.changes.any { it.pressed })
            if (pinched) return@awaitEachGesture
            if (!moved) state.tapFocus(down.position)
            else if (state.focusPoint == null) when (Focus.swipe(total.x, total.y, swipePx)) {
                1 -> state.panel = Panel.QUICK
                -1 -> if (state.panel == Panel.QUICK) state.panel = Panel.NONE
            }
        }
    })
    val at = state.focusPoint ?: return
    LaunchedEffect(state.focusStamp) { delay(Focus.SHOW_MS); state.clearFocus() }
    val ring = 34.dp; val track = 130.dp
    val accent = CamaraColors.Accent
    Canvas(Modifier.size(ring * 2).offset { IntOffset((at.x - ring.toPx()).roundToInt(), (at.y - ring.toPx()).roundToInt()) }) {
        drawCircle(accent, size.minDimension / 2f - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
    }
    if (state.scene != com.zirakusa.camara.data.Scene.PRO) {
        // The glass track beside the ring and the sun on it: up is brighter.
        val max = state.evMax.coerceAtLeast(1)
        val trackX = at.x + with(density) { (ring + 18.dp).toPx() }
        val trackTop = at.y - with(density) { (track / 2).toPx() }
        Box(Modifier.size(width = 4.dp, height = track).offset { IntOffset(trackX.roundToInt(), trackTop.roundToInt()) }
            .liquidGlass(RoundedCornerShape(2.dp), tint = .15f))
        val sunY = at.y - with(density) { (track / 2 * state.focusEv / max).toPx() }
        Box(Modifier.size(32.dp).offset { IntOffset((trackX - with(density) { 14.dp.toPx() }).roundToInt(), (sunY - with(density) { 16.dp.toPx() }).roundToInt()) }
            .liquidGlass(CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.WbSunny, stringResource(R.string.exposure), Modifier.size(20.dp), tint = accent)
        }
    }
}
