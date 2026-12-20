package com.aminsambung.batterymonitor

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** Lingkaran baterai dengan animasi charging: gelombang, komet berjalan, dan petir berdenyut. */
class BatteryRingView @JvmOverloads constructor(
    ctx: Context, attrs: AttributeSet? = null, defStyle: Int = 0
) : View(ctx, attrs, defStyle) {

    private val dp = resources.displayMetrics.density
    private var shownLevel = 0f
    private var charging = false
    private var label = "Tidak mengisi"
    private var accent = 0xFF22C55E.toInt()
    private var phase = 0f

    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = 0xFF1E293B.toInt() }
    private val prog = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val comet = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = 0xFFFFFFFF.toInt() }
    private val ripple = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val numP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); typeface = android.graphics.Typeface.DEFAULT_BOLD }
    private val pctP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF94A3B8.toInt(); typeface = android.graphics.Typeface.DEFAULT_BOLD }
    private val labP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF94A3B8.toInt(); textAlign = Paint.Align.CENTER }
    private val boltP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val phaseAnim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 2200
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { phase = it.animatedValue as Float; invalidate() }
    }
    private var levelAnim: ValueAnimator? = null

    fun setBattery(level: Int, charging: Boolean, full: Boolean, label: String) {
        this.charging = charging
        this.label = label
        accent = WidgetRenderer.accent(level, charging || full)
        levelAnim?.cancel()
        levelAnim = ValueAnimator.ofFloat(shownLevel, level.toFloat()).apply {
            duration = 800
            interpolator = DecelerateInterpolator()
            addUpdateListener { shownLevel = it.animatedValue as Float; invalidate() }
            start()
        }
        if (charging) {
            if (!phaseAnim.isRunning) phaseAnim.start()
        } else {
            phaseAnim.cancel()
            phase = 0f
        }
        invalidate()
    }

    /** Efek "pop" saat charger baru dicolok. */
    fun playPlugBurst() {
        animate().cancel()
        animate().scaleX(0.9f).scaleY(0.9f).setDuration(120).withEndAction {
            animate().scaleX(1f).scaleY(1f).setInterpolator(OvershootInterpolator(3f)).setDuration(500).start()
        }.start()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (charging && !phaseAnim.isRunning) phaseAnim.start()
    }

    override fun onDetachedFromWindow() {
        phaseAnim.cancel()
        levelAnim?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val stroke = 22 * dp
        val r = min(width, height) / 2f - 46 * dp
        val oval = RectF(cx - r, cy - r, cx + r, cy + r)
        val sweep = shownLevel * 3.6f

        if (charging) {
            for (k in 0..1) {
                val p = (phase + k * 0.5f) % 1f
                ripple.strokeWidth = 2 * dp
                ripple.color = accent
                ripple.alpha = ((1f - p) * 90).toInt()
                canvas.drawCircle(cx, cy, r + stroke / 2f + p * 38 * dp, ripple)
            }
        }

        track.strokeWidth = stroke
        canvas.drawCircle(cx, cy, r, track)

        if (sweep > 0.5f) {
            if (charging) {
                glow.strokeWidth = stroke + 12 * dp
                glow.color = accent
                glow.alpha = 45
                canvas.drawArc(oval, -90f, sweep, false, glow)
            }
            prog.strokeWidth = stroke
            prog.color = accent
            if (sweep >= 359f) canvas.drawCircle(cx, cy, r, prog)
            else canvas.drawArc(oval, -90f, sweep, false, prog)

            if (charging) {
                val pos = phase * sweep
                val len = min(40f, pos)
                if (len > 1f) {
                    comet.strokeWidth = stroke * 0.55f
                    comet.alpha = 170
                    canvas.drawArc(oval, -90f + pos - len, len, false, comet)
                }
            }
        }

        // teks tengah
        val num = shownLevel.toInt().toString()
        numP.textSize = r * 0.62f
        pctP.textSize = r * 0.26f
        val gap = 4 * dp
        val wNum = numP.measureText(num)
        val wPct = pctP.measureText("%")
        val startX = cx - (wNum + gap + wPct) / 2f
        val baseline = cy + numP.textSize * 0.33f
        canvas.drawText(num, startX, baseline, numP)
        canvas.drawText("%", startX + wNum + gap, baseline, pctP)

        labP.textSize = r * 0.15f
        labP.color = if (charging) accent else 0xFF94A3B8.toInt()
        canvas.drawText(label, cx, baseline + r * 0.26f, labP)

        if (charging) {
            val pulse = 1f + 0.12f * sin(phase * 2f * PI.toFloat() * 2f)
            val size = r * 0.3f * pulse
            boltP.color = accent
            canvas.drawPath(Shapes.bolt(cx, cy - r * 0.62f - (size - r * 0.3f) / 2f, size), boltP)
        }
    }
}
