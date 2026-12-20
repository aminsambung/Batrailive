package com.aminsambung.batterymonitor

import android.graphics.Path

object Shapes {
    /** Bentuk petir. cx = titik tengah horizontal, top = sisi atas, size = tinggi. */
    fun bolt(cx: Float, top: Float, size: Float): Path {
        val w = size * 0.8f
        val left = cx - w / 2f
        val pts = floatArrayOf(0.6f, 0f, 0.1f, 0.58f, 0.45f, 0.58f, 0.35f, 1f, 0.9f, 0.38f, 0.55f, 0.38f)
        return Path().apply {
            moveTo(left + pts[0] * w, top + pts[1] * size)
            for (i in 1 until 6) lineTo(left + pts[i * 2] * w, top + pts[i * 2 + 1] * size)
            close()
        }
    }
}
