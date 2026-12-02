package com.zirakusa.camara.ui.screens

import com.zirakusa.camara.data.Timer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zirakusa.camara.data.Quality
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.unit.sp
import com.zirakusa.camara.R
import com.zirakusa.camara.mcp.McpMode
import com.zirakusa.camara.mcp.RelayLink
import com.zirakusa.camara.ui.Page
import com.zirakusa.camara.ui.CamaraState
import com.zirakusa.camara.ui.theme.CamaraColors
import androidx.compose.runtime.saveable.rememberSaveable
import com.zirakusa.familia.ui.FamiliaPage
import com.zirakusa.familia.ui.FamiliaPageScreen
import com.zirakusa.familia.ui.FamiliaSettingsRows
import com.zirakusa.familia.ui.FamiliaMcp

/**
 * «Ajustes»: the app's own options, then the family's settings from Stone (module `familia`): Temas y personalización,
 * Pantalla inmersiva, Idioma, Modo MCP (opens Arka), Opiniones y sugerencias and Sobre Cámara.
 */
@Composable fun SettingsScreen(state: CamaraState, openArka: () -> Unit = {}) {
    var page by rememberSaveable { mutableStateOf<FamiliaPage?>(null) }
    page?.let { shown ->
        FamiliaPageScreen(shown, { page = it }) { AppLook(state.themeMode, state.accent, state::changeTheme, state::changeAccent) }
        return
    }
    Column(Modifier.fillMaxSize().background(CamaraColors.Background).systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PageTop(stringResource(R.string.settings)) { state.page = Page.CAMERA }
        Caption(stringResource(R.string.photo))
        Group {
            SwitchItem(stringResource(R.string.grid), stringResource(R.string.grid_hint), state.grid, onChange = state::changeGrid)
            Divider()
            SwitchItem(stringResource(R.string.sound), null, state.sound, onChange = state::changeSound)
            Divider()
            SwitchItem(stringResource(R.string.volume_keys), stringResource(R.string.volume_keys_hint), state.volumeKeys, onChange = state::changeVolumeKeys)
            Divider()
            SwitchItem(stringResource(R.string.watermark), stringResource(R.string.watermark_hint), state.watermark, onChange = state::changeWatermark)
        }
        Caption(stringResource(R.string.timer))
        Group {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.timer_use), fontSize = 18.sp)
                Segmented(Timer.entries.map { if (it == Timer.OFF) stringResource(R.string.timer_off) else "${it.seconds} s" }, state.timer.ordinal, Modifier.fillMaxWidth()) {
                    state.changeTimer(Timer.entries[it])
                }
                Text(stringResource(R.string.timer_hint), color = CamaraColors.Muted, fontSize = 14.sp)
            }
        }
        Caption(stringResource(R.string.video))
        Group {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.quality), fontSize = 18.sp)
                Segmented(Quality.entries.map { it.label }, state.quality.ordinal, Modifier.fillMaxWidth()) { state.changeQuality(Quality.entries[it]) }
            }
            Divider()
            SwitchItem(stringResource(R.string.audio), stringResource(R.string.audio_hint), state.audio, onChange = state::changeAudio)
            Divider()
            SwitchItem(stringResource(R.string.stabilization), stringResource(R.string.stabilization_hint), state.stabilization, onChange = state::changeStabilization)
        }
        val status = when {
            !McpMode.remote -> stringResource(R.string.mcp_status_off)
            McpMode.state == RelayLink.State.ONLINE -> stringResource(R.string.mcp_online)
            McpMode.state == RelayLink.State.CONNECTING -> stringResource(R.string.mcp_connecting)
            else -> stringResource(R.string.mcp_offline)
        }
        FamiliaSettingsRows({ page = it }, FamiliaMcp(McpMode.remote, status, openArka))
        Text("", Modifier.padding(bottom = 16.dp))
    }
}
