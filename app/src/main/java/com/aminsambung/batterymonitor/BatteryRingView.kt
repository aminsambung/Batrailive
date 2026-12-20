package com.aminsambung.batterymonitor

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Tampilan baterai dengan animasi charging.
 * Mendukung 4 model: RING, BAR, SQUARE (ring luar tebal), COMPACT (jam+tanggal + ring kanan).
 */
class BatteryRingView @JvmOverloads constructor(
    ctx: Context, attrs: AttributeSet? = null, defStyle: Int = 0
) : View(ctx, attrs, defStyle) {

    private val dp = resources.displayMetrics.density
    private var shownLevel = 0f
    private var charging = false
    private var full = false
    private var label = "Tidak mengisi"
    private var accent = 0xFF22C55E.toInt()
    private var phase = 0f

    private var model: String = WidgetRenderer.RING

    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = 0xFF1E293B.toInt() }
    private val prog = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val comet = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = 0xFFFFFFFF.toInt() }
    private val ripple = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val numP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); typeface = Typeface.DEFAULT_BOLD }
    private val pctP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF94A3B8.toInt(); typeface = Typeface.DEFAULT_BOLD }
    private val labP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF94A3B8.toInt(); textAlign = Paint.Align.CENTER }
    private val boltP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val cardP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFF111827.toInt() }

    private val phaseAnim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 2200
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { phase = it.animatedValue as Float; invalidate() }
    }
    private var levelAnim: ValueAnimator? = null

    private val clockTick = object : Runnable {
        override fun run() {
            if (model == WidgetRenderer.COMPACT) invalidate()
            postDelayed(this, 1000)
        }
    }

    fun setModel(m: String) {
        if (m != model) {
            model = m
            invalidate()
        }
    }

    fun setBattery(level: Int, charging: Boolean, full: Boolean, label: String) {
        this.charging = charging
        this.full = full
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

    fun playPlugBurst() {
        animate().cancel()
        animate().scaleX(0.9f).scaleY(0.9f).setDuration(120).withEndAction {
            animate().scaleX(1f).scaleY(1f).setInterpolator(OvershootInterpolator(3f)).setDuration(500).start()
        }.start()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (charging && !phaseAnim.isRunning) phaseAnim.start()
        postDelayed(clockTick, 1000)
    }

    override fun onDetachedFromWindow() {
        phaseAnim.cancel()
        levelAnim?.cancel()
        removeCallbacks(clockTick)
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        when (model) {
            WidgetRenderer.BAR -> drawBar(canvas)
            WidgetRenderer.SQUARE -> drawSquare(canvas)
            WidgetRenderer.COMPACT -> drawCompact(canvas)
            else -> drawRing(canvas)
        }
    }

    // ---------- Model 1: Lingkaran ----------
    private fun drawRing(canvas: Canvas) {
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

    // ---------- Model 2: Balok ----------
    private fun drawBar(canvas: Canvas) {
        val pad = 24 * dp
        val left = pad
        val right = width - pad
        val cx = width / 2f

        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 24 * dp, 24 * dp, cardP)

        numP.textSize = height * 0.30f
        val num = shownLevel.toInt().toString()
        val baselineNum = height * 0.46f
        canvas.drawText(num, left, baselineNum, numP)
        val wNum = numP.measureText(num)
        pctP.textSize = height * 0.14f
        canvas.drawText("%", left + wNum + 4 * dp, baselineNum, pctP)

        labP.textAlign = Paint.Align.RIGHT
        labP.textSize = height * 0.11f
        labP.color = if (charging) accent else 0xFF94A3B8.toInt()
        canvas.drawText(label, right, height * 0.30f, labP)
        labP.textAlign = Paint.Align.CENTER

        val barTop = height * 0.62f
        val barH = height * 0.20f
        val barBottom = barTop + barH
        val radius = barH / 2f
        track.style = Paint.Style.FILL
        canvas.drawRoundRect(RectF(left, barTop, right, barBottom), radius, radius, track)

        val totalW = right - left
        val fw = maxOf(barH, totalW * shownLevel / 100f)
        fillP.color = accent
        canvas.drawRoundRect(RectF(left, barTop, left + fw, barBottom), radius, radius, fillP)

        if (charging && fw > barH) {
            val shimmerX = left + ((phase * (fw - barH)) + barH / 2f)
            comet.strokeWidth = barH * 0.5f
            comet.alpha = 120
            canvas.drawCircle(shimmerX, barTop + barH / 2f, barH * 0.25f, comet)
        }

        if (charging) {
            val size = height * 0.22f * (1f + 0.12f * sin(phase * 2f * PI.toFloat() * 2f))
            boltP.color = accent
            canvas.drawPath(Shapes.bolt(cx, height * 0.30f, size), boltP)
        }
    }

    // ---------- Model 3: Persegi dengan ring luar tebal ----------
    private fun drawSquare(canvas: Canvas) {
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

        val innerR = r - stroke / 2f - 18 * dp
        val boxSize = innerR * 1.55f
        val half = boxSize / 2f
        val left = cx - half
        val top = cy - half
        val right = cx + half
        val bottom = cy + half
        val boxRadius = 22 * dp

        track.style = Paint.Style.FILL
        canvas.drawRoundRect(RectF(left, top, right, bottom), boxRadius, boxRadius, track)

        val clipPath = Path().apply {
            addRoundRect(RectF(left, top, right, bottom), boxRadius, boxRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)
        val fh = boxSize * shownLevel / 100f
        fillP.color = accent
        fillP.alpha = 130
        canvas.drawRect(left, bottom - fh, right, bottom, fillP)
        if (shownLevel in 1f..99f) {
            fillP.alpha = 255
            canvas.drawRect(left, bottom - fh - 4 * dp, right, bottom - fh, fillP)
        }
        canvas.restore()
        fillP.alpha = 255

        val num = shownLevel.toInt().toString()
        numP.textSize = boxSize * 0.36f
        pctP.textSize = boxSize * 0.15f
        val wNum = numP.measureText(num)
        val wPct = pctP.measureText("%")
        val gap = 4 * dp
        val startX = cx - (wNum + gap + wPct) / 2f
        val baseline = cy + numP.textSize * 0.30f
        canvas.drawText(num, startX, baseline, numP)
        canvas.drawText("%", startX + wNum + gap, baseline, pctP)

        labP.textSize = boxSize * 0.085f
        labP.color = if (charging) accent else 0xFF94A3B8.toInt()
        canvas.drawText(label, cx, baseline + boxSize * 0.14f, labP)

        if (charging) {
            val size = boxSize * 0.18f * (1f + 0.12f * sin(phase * 2f * PI.toFloat() * 2f))
            boltP.color = accent
            canvas.drawPath(Shapes.bolt(cx, top + boxSize * 0.14f, size), boltP)
        }
    }

    // ---------- Model 4: Kompak (jam+tanggal kiri, ring kanan) ----------
    private fun drawCompact(canvas: Canvas) {
        val cal = Calendar.getInstance()
        val hh = String.format(Locale.US, "%02d", cal.get(Calendar.HOUR_OF_DAY))
        val mm = String.format(Locale.US, "%02d", cal.get(Calendar.MINUTE))

        val timeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = height * 0.24f
            typeface = Typeface.DEFAULT
            textAlign = Paint.Align.LEFT
        }
        val leftX = 24 * dp
        canvas.drawText(hh, leftX, height * 0.40f, timeP)
        canvas.drawText(mm, leftX, height * 0.68f, timeP)

        val dayNames = arrayOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
        val monthNames = arrayOf(
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
        )
        val day = dayNames[cal.get(Calendar.DAY_OF_WEEK) - 1]
        val dom = cal.get(Calendar.DAY_OF_MONTH)
        val mon = monthNames[cal.get(Calendar.MONTH)]
        val year = cal.get(Calendar.YEAR)

        val dateP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            textSize = height * 0.085f
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("$day, $dom $mon $year", leftX, height * 0.88f, dateP)

        val cx = width * 0.72f
        val cy = height / 2f
        val r = min(width, height) * 0.34f
        val stroke = r * 0.25f

        track.strokeWidth = stroke
        canvas.drawCircle(cx, cy, r, track)

        val sweep = shownLevel * 3.6f
        if (sweep > 0.5f) {
            prog.strokeWidth = stroke
            prog.strokeCap = Paint.Cap.BUTT
            prog.color = accent
            canvas.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -80f, sweep, false, prog)
            prog.strokeCap = Paint.Cap.ROUND
        }

        numP.textSize = r * 0.80f
        pctP.textSize = r * 0.32f
        val num = shownLevel.toInt().toString()
        val wNum = numP.measureText(num)
        val wPct = pctP.measureText("%")
        val gap = 4 * dp
        val startX = cx - (wNum + gap + wPct) / 2f
        val baseline = cy + numP.textSize * 0.30f
        canvas.drawText(num, startX, baseline, numP)
        canvas.drawText("%", startX + wNum + gap, baseline, pctP)

        labP.textSize = r * 0.22f
        labP.color = 0xFF94A3B8.toInt()
        canvas.drawText("Baterai", cx, cy + r * 0.55f, labP)
    }
}
