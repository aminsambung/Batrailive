package com.aminsambung.batterymonitor

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context

object WidgetPrefs {
    private fun p(c: Context) = c.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)

    fun model(c: Context, id: Int): String =
        p(c).getString("model_$id", defaultModel(c)) ?: defaultModel(c)

    fun theme(c: Context, id: Int): String =
        p(c).getString("theme_$id", "dark") ?: "dark"

    fun save(c: Context, id: Int, model: String, theme: String) {
        p(c).edit().putString("model_$id", model).putString("theme_$id", theme).apply()
    }

    fun remove(c: Context, id: Int) {
        p(c).edit().remove("model_$id").remove("theme_$id").apply()
    }

    fun realtime(c: Context): Boolean = p(c).getBoolean("realtime", false)

    fun setRealtime(c: Context, v: Boolean) {
        p(c).edit().putBoolean("realtime", v).apply()
    }

    // ==== BARU ====
    fun defaultModel(c: Context): String =
        p(c).getString("main_model", WidgetRenderer.RING) ?: WidgetRenderer.RING

    fun setDefaultModel(c: Context, model: String) {
        val ed = p(c).edit().putString("main_model", model)
        val mgr = AppWidgetManager.getInstance(c)
        val ids = mgr.getAppWidgetIds(ComponentName(c, BatteryWidgetProvider::class.java))
        ids.forEach { ed.putString("model_$it", model) }
        ed.apply()
    }
}
