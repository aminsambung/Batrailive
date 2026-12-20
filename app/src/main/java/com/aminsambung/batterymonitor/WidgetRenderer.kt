package com.aminsambung.batterymonitor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import java.util.Calendar
import java.util.Locale

object WidgetRenderer {
    const val RING = "ring"
    const val BAR = "bar"
    const val SQUARE = "square"
    const val COMPACT = "compact"

    class Pal(val bg: Int, val track: Int, val text: Int, val sub: Int)

    fun palette(theme: String): Pal = when (theme) {
        "light" -> Pal(0xFFF8FAFC.toInt(), 0xFFE2E8F0.toInt(), 0xFF0F172A.toInt(), 0xFF64748B.toInt())
        "clear" -> Pal(Color.TRANSPARENT, 0x44FFFFFF, Color.WHITE, 0xCCFFFFFF.toInt())
        else -> Pal(0xFF111827.toInt(), 0xFF2B3548.toInt(), Color.WHITE, 0xFF94A3B8.toInt())
    }

    fun accent(level: Int, charging: Boolean): Int = when {
        charging -> 0xFF22D3EE.toInt()
        level >= 50 -> 0xFF22C55E.toInt()
        level >= 20 -> 0xFFF59E0B.toInt()
        else -> 0xFFEF4444.toInt()
    }

    fun render(info: BatteryInfo, model: String, theme: String): Bitmap {
        val pal = palette(theme)
        return when (model) {
            BAR -> bar(info, pal)
            SQUARE -> square(info, pal)
            COMPACT -> compact(info, pal)
            else -> ring(info, pal)
        }
    }

    // ---------- helpers ----------
    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color
    }

    private fun textPaint(color: Int, size: Float, bold: Boolean = true) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun Canvas.centerText(t: String, cx: Float, cy: Float, p: Paint) {
        p.textAlign = Paint.Align.CENTER
        drawText(t, cx, cy - (p.ascent() + p.descent()) / 2f, p)
    }

    private fun bg(c: Canvas, w: Float, h: Float, pal: Pal, radius: Float) {
        if (pal.bg != Color.TRANSPARENT) {
            c.drawRoundRect(RectF(0f, 0f, w, h), radius, radius, fill(pal.bg))
        }
    }

    private fun drawRing(c: Canvas, cx: Float, cy: Float, r: Float, stroke: Float, level: Int, acc: Int, track: Int) {
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = stroke; color = track
        }
        c.drawCircle(cx, cy, r, tp)
        if (level <= 0) return
        val pp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = stroke; color = acc; strokeCap = Paint.Cap.ROUND
        }
        if (level >= 100) c.drawCircle(cx, cy, r, pp)
        else c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -90f, level * 3.6f, false, pp)
    }

    private fun newBitmap(w: Int, h: Int) = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)

    // ---------- model 1: lingkaran ----------
    private fun ring(info: BatteryInfo, pal: Pal): Bitmap {
        val s = 400
        val bmp = newBitmap(s, s)
        val c = Canvas(bmp)
        bg(c, s.toFloat(), s.toFloat(), pal, 72f)
        val acc = accent(info.level, info.charging)
        drawRing(c, 200f, 200f, 138f, 30f, info.level, acc, pal.track)
        val showBolt = info.charging
        if (showBolt) c.drawPath(Shapes.bolt(200f, 108f, 46f), fill(acc))
        c.centerText("${info.level}%", 200f, if (showBolt) 208f else 192f, textPaint(pal.text, 104f))
        c.centerText(info.shortStatus, 200f, if (showBolt) 272f else 262f, textPaint(pal.sub, 28f, false))
        return bmp
    }

    // ---------- model 2: balok ----------
    private fun bar(info: BatteryInfo, pal: Pal): Bitmap {
        val w = 640
        val h = 260
        val bmp = newBitmap(w, h)
        val c = Canvas(bmp)
        bg(c, w.toFloat(), h.toFloat(), pal, 64f)
        val acc = accent(info.level, info.charging)

        val tp = textPaint(pal.text, 92f)
        tp.textAlign = Paint.Align.LEFT
        val label = "${info.level}%"
        c.drawText(label, 44f, 118f, tp)
        if (info.charging) c.drawPath(Shapes.bolt(44f + tp.measureText(label) + 34f, 52f, 60f), fill(acc))

        val sp = textPaint(if (info.charging) acc else pal.sub, 30f, false)
        sp.textAlign = Paint.Align.RIGHT
        c.drawText(info.statusText, 596f, 100f, sp)

        val left = 44f
        val right = 596f
        val track = RectF(left, 150f, right, 216f)
        c.drawRoundRect(track, 33f, 33f, fill(pal.track))
        if (info.level > 0) {
            val fw = maxOf(66f, (right - left) * info.level / 100f)
            c.drawRoundRect(RectF(left, 150f, left + fw, 216f), 33f, 33f, fill(acc))
        }
        return bmp
    }

    // ---------- model 3: persegi dengan ring luar tebal ----------
    private fun square(info: BatteryInfo, pal: Pal): Bitmap {
        val s = 400
        val bmp = newBitmap(s, s)
        val c = Canvas(bmp)
        bg(c, s.toFloat(), s.toFloat(), pal, 72f)
        val acc = accent(info.level, info.charging)

        drawRing(c, 200f, 200f, 138f, 30f, info.level, acc, pal.track)

        val boxSize = 176f
        val half = boxSize / 2f
        val left = 200f - half
        val top = 200f - half
        val right = 200f + half
        val bottom = 200f + half
        val boxRadius = 30f
        val boxRect = RectF(left, top, right, bottom)

        c.drawRoundRect(boxRect, boxRadius, boxRadius, fill(pal.track))

        val clip = Path().apply {
            addRoundRect(boxRect, boxRadius, boxRadius, Path.Direction.CW)
        }
        c.save()
        c.clipPath(clip)
        val fh = boxSize * info.level / 100f
        val fp = fill(acc).apply { alpha = 130 }
        c.drawRect(left, bottom - fh, right, bottom, fp)
        if (info.level in 1..99) {
            c.drawRect(left, bottom - fh - 3f, right, bottom - fh, fill(acc))
        }
        c.restore()

        if (info.charging) {
            c.drawPath(Shapes.bolt(200f, 132f, 30f), fill(pal.text))
        }
        c.centerText("${info.level}%", 200f, if (info.charging) 210f else 198f, textPaint(pal.text, 64f))
        c.centerText(info.shortStatus, 200f, if (info.charging) 248f else 240f, textPaint(pal.sub, 22f, false))

        return bmp
    }

    // ---------- model 4: kompak (jam+tanggal kiri, ring kanan) ----------
    private fun compact(info: BatteryInfo, pal: Pal): Bitmap {
        val w = 640
        val h = 300
        val bmp = newBitmap(w, h)
        val c = Canvas(bmp)
        bg(c, w.toFloat(), h.toFloat(), pal, 72f)
        val acc = accent(info.level, info.charging)

        // ---- Jam & tanggal (kiri) ----
        val cal = Calendar.getInstance()
        val hh = String.format(Locale.US, "%02d", cal.get(Calendar.HOUR_OF_DAY))
        val mm = String.format(Locale.US, "%02d", cal.get(Calendar.MINUTE))

        val timePaint = textPaint(pal.text, 96f, false)
        timePaint.textAlign = Paint.Align.LEFT
        c.drawText(hh, 40f, 130f, timePaint)
        c.drawText(mm, 40f, 230f, timePaint)

        val dayNames = arrayOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
        val monthNames = arrayOf(
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
        )
        val day = dayNames[cal.get(Calendar.DAY_OF_WEEK) - 1]
        val dom = cal.get(Calendar.DAY_OF_MONTH)
        val mon = monthNames[cal.get(Calendar.MONTH)]
        val year = cal.get(Calendar.YEAR)

        val datePaint = textPaint(pal.sub, 30f, false)
        datePaint.textAlign = Paint.Align.LEFT
        c.drawText("$day, $dom $mon $year", 40f, 276f, datePaint)

        // ---- Ring baterai (kanan) ----
        val cx = 480f
        val cy = 150f
        val r = 104f
        val stroke = 26f

        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = stroke; color = pal.track
        }
        c.drawCircle(cx, cy, r, tp)

        if (info.level > 0) {
            val pp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = stroke; color = acc
                strokeCap = Paint.Cap.BUTT
            }
            c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -80f, info.level * 3.6f, false, pp)
        }

        c.centerText("${info.level}%", cx, cy - 12f, textPaint(pal.text, 72f))
        c.centerText("Baterai", cx, cy + 44f, textPaint(pal.sub, 24f, false))

        return bmp
    }
}
