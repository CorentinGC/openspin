// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin

import java.net.Socket

/** Debug builds only: reaches fake-car on the computer through `adb reverse tcp:7070 tcp:7070`. */
object FakeCarLink {
    const val IS_AVAILABLE = true

    fun open(): CarLink {
        val socket = Socket("127.0.0.1", 7070)
        return CarLink("fake-car", socket.getInputStream(), socket.getOutputStream(), socket::close)
    }
}
