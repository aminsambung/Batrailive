package com.aminsambung.batterymonitor

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews

class BatteryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateWidget(context, mgr, it) }
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { WidgetPrefs.remove(context, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED,
            Intent.ACTION_BATTERY_LOW,
            Intent.ACTION_BATTERY_OKAY -> {
                updateAll(context)
                // status "charging" kadang baru valid beberapa saat setelah dicolok
                val pending = goAsync()
                Handler(Looper.getMainLooper()).postDelayed({
                    try {
                        updateAll(context)
                    } finally {
                        pending.finish()
                    }
                }, 1500)
            }
        }
    }

    companion object {
        @Volatile
        private var lastKey = ""

        fun updateWidget(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val info = BatteryInfo.read(ctx)
            val bmp = WidgetRenderer.render(info, WidgetPrefs.model(ctx, id), WidgetPrefs.theme(ctx, id))
            val views = RemoteViews(ctx.packageName, R.layout.widget_battery)
            views.setImageViewBitmap(R.id.widget_image, bmp)
            val pi = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_root, pi)
            mgr.updateAppWidget(id, views)
        }

        fun updateAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, BatteryWidgetProvider::class.java))
            ids.forEach { updateWidget(ctx, mgr, it) }
        }

        fun refreshIfChanged(ctx: Context, info: BatteryInfo) {
            val key = "${info.level}-${info.charging}-${info.full}"
            if (key != lastKey) {
                lastKey = key
                updateAll(ctx)
            }
        }
    }
}
