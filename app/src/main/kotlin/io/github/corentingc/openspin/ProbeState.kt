// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin

import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class Phase { IDLE, NO_CAR, DENIED, TALKING, RUNNING, ENDED }

data class ProbeState(
    val phase: Phase = Phase.IDLE,
    val accessory: String? = null,
    val version: String? = null,
    val screen: String? = null,
    val framesSent: Int = 0,
    val unknownMessages: Int = 0,
    val touches: Int = 0,
    val lastTouch: String? = null,
    val warning: String? = null,
    val error: String? = null,
    val journal: File? = null,
) {
    val isActive: Boolean get() = phase == Phase.TALKING || phase == Phase.RUNNING
}

/** Shared by the service, which writes, and the screen, which reads. One probe runs at a time. */
object Probe {
    private val mutableState = MutableStateFlow(ProbeState())
    val state: StateFlow<ProbeState> = mutableState.asStateFlow()

    fun update(change: (ProbeState) -> ProbeState) = mutableState.update(change)
}
