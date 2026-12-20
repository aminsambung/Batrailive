package com.aminsambung.batterymonitor

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

data class BatteryInfo(
    val level: Int,
    val charging: Boolean,
    val full: Boolean,
    val source: String,
    val voltageMv: Int,
    val tempC: Float,
    val health: String,
    val technology: String
) {
    val statusText: String
        get() = when {
            full -> "Penuh"
            charging -> "Mengisi daya"
            else -> "Tidak mengisi"
        }

    val shortStatus: String
        get() = when {
            full -> "Penuh"
            charging -> "Mengisi"
            else -> "Baterai"
        }

    companion object {
        fun read(ctx: Context): BatteryInfo =
            from(ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))

        fun from(i: Intent?): BatteryInfo {
            if (i == null) return BatteryInfo(0, false, false, "-", 0, 0f, "-", "-")
            val lvl = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            val pct = if (lvl >= 0 && scale > 0) (lvl * 100f / scale).toInt().coerceIn(0, 100) else 0
            val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            val source = when (plugged) {
                BatteryManager.BATTERY_PLUGGED_AC -> "Charger (AC)"
                BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Nirkabel"
                0 -> "Baterai"
                else -> "Dock"
            }
            val health = when (i.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Baik"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Terlalu panas"
                BatteryManager.BATTERY_HEALTH_DEAD -> "Rusak"
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Tegangan berlebih"
                BatteryManager.BATTERY_HEALTH_COLD -> "Terlalu dingin"
                BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Gagal"
                else -> "Tidak diketahui"
            }
            return BatteryInfo(
                level = pct,
                charging = status == BatteryManager.BATTERY_STATUS_CHARGING,
                full = status == BatteryManager.BATTERY_STATUS_FULL,
                source = source,
                voltageMv = i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0),
                tempC = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f,
                health = health,
                technology = i.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "-"
            )
        }
    }
}
