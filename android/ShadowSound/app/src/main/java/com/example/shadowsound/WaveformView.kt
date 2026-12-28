package com.example.shadowsound

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import kotlin.math.abs

class WaveformView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#22C55E")
        strokeWidth = 5f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val centerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#263147")
        strokeWidth = 2f
        style = Paint.Style.STROKE
    }

    private val path = Path()
    private var samples = FloatArray(64)

    fun updateWaveform(newSamples: FloatArray, accentColor: Int) {
        samples = newSamples
        linePaint.color = accentColor
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val midY = h / 2f

        canvas.drawLine(0f, midY, w, midY, centerLinePaint)

        if (samples.isEmpty()) return
        path.reset()
        val stepX = w / (samples.size - 1).coerceAtLeast(1)
        for (i in samples.indices) {
            val x = i * stepX
            val amp = samples[i].coerceIn(-1f, 1f)
            val y = midY - amp * (h * 0.44f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, linePaint)
    }

    fun downsampleFromPcm(pcm: FloatArray, points: Int = 64): FloatArray {
        if (pcm.isEmpty()) return FloatArray(points)
        val out = FloatArray(points)
        val chunk = (pcm.size / points).coerceAtLeast(1)
        for (i in 0 until points) {
            val start = i * chunk
            val end = (start + chunk).coerceAtMost(pcm.size)
            var peak = 0f
            for (j in start until end) {
                if (abs(pcm[j]) > abs(peak)) peak = pcm[j]
            }
            out[i] = (peak * 2.5f).coerceIn(-1f, 1f)
        }
        return out
    }
}
