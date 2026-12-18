// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import androidx.core.graphics.createBitmap
import io.github.corentingc.openspin.protocol.FrameSource
import java.io.ByteArrayOutputStream

/**
 * Picture for the car: colour bars (is the pixel format right?), a border (is it cropped?), numbered
 * targets (where do touches land?) and a counter (is it live?).
 */
class TestPattern(
    private val context: Context,
    private val onStep: (TouchSequence.Step) -> Unit,
) : FrameSource {
    private val sequence = TouchSequence()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val buffer = ByteArrayOutputStream()
    private var bitmap: Bitmap? = null
    private var lastStep: TouchSequence.Step? = null
    private var frameIndex = 0
    @Volatile private var lastTouch: Pair<Float, Float>? = null

    /** Shows where the car says the finger is, to check the coordinates by eye. */
    fun touchAt(x: Int, y: Int) {
        lastTouch = x.toFloat() to y.toFloat()
    }

    override fun render(width: Int, height: Int): ByteArray {
        val now = SystemClock.elapsedRealtime()
        val step = sequence.stepAt(now)
        if (step != lastStep) {
            lastStep = step
            onStep(step)
        }
        val target = bitmap?.takeIf { it.width == width && it.height == height }
            ?: createBitmap(width, height).also { bitmap = it }
        draw(Canvas(target), width.toFloat(), height.toFloat(), step, sequence.secondsLeft(now))
        buffer.reset()
        target.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, buffer)
        return buffer.toByteArray()
    }

    private fun draw(canvas: Canvas, width: Float, height: Float, step: TouchSequence.Step, secondsLeft: Int) {
        val unit = height / 12
        canvas.drawColor(BACKGROUND)
        drawBorder(canvas, width, height)
        drawColourBars(canvas, width, unit)
        val centres = listOf(
            1.6f * unit to 1.6f * unit,
            width - 1.6f * unit to 1.6f * unit,
            1.6f * unit to height - 1.6f * unit,
            width - 1.6f * unit to height - 1.6f * unit,
            width / 2 to height / 2,
        )
        centres.forEachIndexed { index, (x, y) -> drawTarget(canvas, x, y, unit, index + 1, isActive(step, index + 1)) }
        lastTouch?.let { (x, y) -> drawTouch(canvas, x, y, unit) }

        paint.color = Color.WHITE
        paint.textSize = fitText(instruction(step), width * 0.8f, unit)
        canvas.drawText(instruction(step), width / 2, height / 2 - 2.2f * unit, paint)
        paint.textSize = unit * 0.7f
        val countdown = if (step == TouchSequence.Step.DONE) "" else "  ·  ${secondsLeft}s"
        canvas.drawText("#${++frameIndex}$countdown", width / 2, height - unit, paint)
    }

    private fun drawBorder(canvas: Canvas, width: Float, height: Float) {
        paint.color = Color.WHITE
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        canvas.drawRect(1f, 1f, width - 1, height - 1, paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawColourBars(canvas: Canvas, width: Float, unit: Float) {
        val barWidth = width * 0.5f / BARS.size
        BARS.forEachIndexed { index, color ->
            paint.color = color
            val left = width * 0.25f + index * barWidth
            canvas.drawRect(left, unit * 0.6f, left + barWidth, unit * 1.8f, paint)
        }
    }

    private fun drawTarget(canvas: Canvas, x: Float, y: Float, unit: Float, number: Int, isActive: Boolean) {
        paint.color = if (isActive) ACTIVE else INACTIVE
        canvas.drawCircle(x, y, unit * 1.2f, paint)
        paint.color = if (isActive) Color.BLACK else Color.WHITE
        paint.textSize = unit * 1.4f
        canvas.drawText("$number", x, y + unit * 0.5f, paint)
    }

    private fun drawTouch(canvas: Canvas, x: Float, y: Float, unit: Float) {
        paint.color = Color.WHITE
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = unit * 0.15f
        canvas.drawCircle(x, y, unit * 0.6f, paint)
        canvas.drawLine(x - unit, y, x + unit, y, paint)
        canvas.drawLine(x, y - unit, x, y + unit, paint)
        paint.style = Paint.Style.FILL
    }

    private fun isActive(step: TouchSequence.Step, number: Int) =
        step.target == number || (step == TouchSequence.Step.SLIDE && number <= 2)

    private fun instruction(step: TouchSequence.Step): String = when (step) {
        TouchSequence.Step.WAIT -> context.getString(R.string.step_wait)
        TouchSequence.Step.SLIDE -> context.getString(R.string.step_slide)
        TouchSequence.Step.DONE -> context.getString(R.string.step_done)
        else -> context.getString(R.string.step_touch, step.target)
    }

    private fun fitText(text: String, maxWidth: Float, preferred: Float): Float {
        paint.textSize = preferred
        return preferred * minOf(1f, maxWidth / paint.measureText(text))
    }

    private companion object {
        const val JPEG_QUALITY = 80
        const val ACTIVE = 0xFFFFC83D.toInt()
        const val INACTIVE = 0xFF2E5F86.toInt()
        const val BACKGROUND = 0xFF0B1E2D.toInt()
        val BARS = listOf(Color.RED, Color.GREEN, Color.BLUE, Color.WHITE, Color.GRAY, Color.BLACK)
    }
}
