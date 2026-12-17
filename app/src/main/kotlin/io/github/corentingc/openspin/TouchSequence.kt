// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin

/**
 * Timed script shown on the car screen. The touch message format is unknown, so the journal records
 * which step was on display when each unknown message arrived: comparing steps reveals the format.
 */
class TouchSequence {
    enum class Step(val target: Int = 0) {
        WAIT, TOUCH_1(1), TOUCH_2(2), TOUCH_3(3), TOUCH_4(4), TOUCH_5(5), SLIDE, DONE
    }

    private var startedAt: Long? = null

    fun stepAt(now: Long): Step {
        val start = startedAt ?: now.also { startedAt = it }
        val index = ((now - start) / STEP_MS).toInt()
        return Step.entries.getOrElse(index) { Step.DONE }
    }

    fun secondsLeft(now: Long): Int {
        val elapsed = now - (startedAt ?: now)
        return ((STEP_MS - elapsed % STEP_MS + 999) / 1000).toInt()
    }

    companion object {
        const val STEP_MS = 7_000L
    }
}
