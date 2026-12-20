package com.aminsambung.batterymonitor

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat

class BatteryApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Selama proses app hidup, widget ikut update tiap level/status berubah.
        ContextCompat.registerReceiver(
            this,
            object : BroadcastReceiver() {
                override fun onReceive(c: Context, i: Intent) {
                    BatteryWidgetProvider.refreshIfChanged(c, BatteryInfo.from(i))
                }
            },
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }
}
