// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin

/** Release builds only talk to USB. */
object FakeCarLink {
    const val IS_AVAILABLE = false

    fun open(): CarLink = throw UnsupportedOperationException("fake car is a debug feature")
}
