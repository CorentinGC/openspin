// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin

import org.junit.Assert.assertEquals
import org.junit.Test

class TouchSequenceTest {
    @Test
    fun `steps start at the first frame, follow each other and stay on done`() {
        val sequence = TouchSequence()
        val start = 50_000L
        val seen = (0..9).map { sequence.stepAt(start + it * TouchSequence.STEP_MS) }.distinct()
        assertEquals(TouchSequence.Step.entries.toList(), seen)
        assertEquals(7, sequence.secondsLeft(start))
        assertEquals(1, sequence.secondsLeft(start + TouchSequence.STEP_MS - 1))
    }
}
