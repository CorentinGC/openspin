// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.io.File

private val lightColors = lightColorScheme(primary = Color(0xFF12507B))
private val darkColors = darkColorScheme(primary = Color(0xFF9CCBF2))

@Composable
fun ProbeScreen(
    state: ProbeState,
    onStart: () -> Unit,
    onStartFake: (() -> Unit)?,
    onStop: () -> Unit,
    onShare: (File) -> Unit,
) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColors else lightColors) {
        Surface(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge)
                Text(stringResource(R.string.subtitle), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.parked_only), color = MaterialTheme.colorScheme.error)
                StatusCard(state)
                Actions(state, onStart, onStartFake, onStop, onShare)
            }
        }
    }
}

@Composable
private fun StatusCard(state: ProbeState) {
    val (title, help) = textsOf(state.phase)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(help))
            Detail(R.string.row_accessory, state.accessory)
            Detail(R.string.row_version, state.version)
            Detail(R.string.row_screen, state.screen)
            Detail(R.string.row_frames, state.framesSent.takeIf { it > 0 }?.toString())
            Detail(R.string.row_touches, state.lastTouch?.let { last -> "${state.touches} · $last" })
            Detail(R.string.row_unknown, state.unknownMessages.takeIf { it > 0 }?.toString())
            Detail(R.string.row_warning, state.warning)
            Detail(R.string.row_error, state.error)
        }
    }
}

@Composable
private fun Detail(label: Int, value: String?) {
    if (value == null) return
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
        Text(value, Modifier.weight(2f))
    }
}

@Composable
private fun Actions(
    state: ProbeState,
    onStart: () -> Unit,
    onStartFake: (() -> Unit)?,
    onStop: () -> Unit,
    onShare: (File) -> Unit,
) {
    val buttonModifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
    if (state.isActive) {
        Button(onStop, buttonModifier) { Text(stringResource(R.string.stop)) }
        return
    }
    Button(onStart, buttonModifier) { Text(stringResource(R.string.start)) }
    if (onStartFake != null) {
        OutlinedButton(onStartFake, buttonModifier) { Text(stringResource(R.string.start_fake)) }
    }
    val journal = state.journal ?: return
    OutlinedButton({ onShare(journal) }, buttonModifier) { Text(stringResource(R.string.share)) }
    Text(stringResource(R.string.share_note), style = MaterialTheme.typography.bodySmall)
}

private fun textsOf(phase: Phase): Pair<Int, Int> = when (phase) {
    Phase.IDLE -> R.string.phase_idle to R.string.phase_idle_help
    Phase.NO_CAR -> R.string.phase_no_car to R.string.phase_no_car_help
    Phase.DENIED -> R.string.phase_denied to R.string.phase_denied_help
    Phase.TALKING -> R.string.phase_talking to R.string.phase_talking_help
    Phase.RUNNING -> R.string.phase_running to R.string.phase_running_help
    Phase.ENDED -> R.string.phase_ended to R.string.phase_ended_help
}
