package com.aminsambung.batterymonitor

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.switchmaterial.SwitchMaterial
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var ring: BatteryRingView
    private lateinit var container: LinearLayout
    private val rows = HashMap<String, TextView>()
    private var lastCharging: Boolean? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            render(BatteryInfo.from(i))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        ring = findViewById(R.id.ring)
        container = findViewById(R.id.info_container)
        listOf("Status", "Sumber daya", "Tegangan", "Suhu", "Kesehatan", "Teknologi").forEach { rows[it] = addRow(it) }

        val sw = findViewById<SwitchMaterial>(R.id.switch_realtime)
        sw.isChecked = WidgetPrefs.realtime(this)
        sw.setOnCheckedChangeListener { _, on ->
            WidgetPrefs.setRealtime(this, on)
            val svc = Intent(this, BatteryService::class.java)
            if (on) {
                if (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
                }
                ContextCompat.startForegroundService(this, svc)
            } else {
                stopService(svc)
            }
        }

        // ==== BARU: pilihan model widget ====
        val modelGroup = findViewById<RadioGroup>(R.id.model_group)
        when (WidgetPrefs.defaultModel(this)) {
            WidgetRenderer.BAR -> modelGroup.check(R.id.model_bar)
            WidgetRenderer.SQUARE -> modelGroup.check(R.id.model_square)
            else -> modelGroup.check(R.id.model_ring)
        }
        modelGroup.setOnCheckedChangeListener { _, checkedId ->
            val model = when (checkedId) {
                R.id.model_bar -> WidgetRenderer.BAR
                R.id.model_square -> WidgetRenderer.SQUARE
                else -> WidgetRenderer.RING
            }
            WidgetPrefs.setDefaultModel(this, model)
            BatteryWidgetProvider.updateAll(this)
        }
        // ==== AKHIR BARU ====

        findViewById<Button>(R.id.btn_add_widget).setOnClickListener {
            val mgr = AppWidgetManager.getInstance(this)
            if (Build.VERSION.SDK_INT >= 26 && mgr.isRequestPinAppWidgetSupported) {
                mgr.requestPinAppWidget(ComponentName(this, BatteryWidgetProvider::class.java), null, null)
            } else {
                Toast.makeText(this, "Tekan lama layar utama → Widget → Baterai Live", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val sticky = ContextCompat.registerReceiver(
            this, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED
        )
        render(BatteryInfo.from(sticky))
    }

    override fun onStop() {
        unregisterReceiver(receiver)
        super.onStop()
    }

    private fun render(info: BatteryInfo) {
        ring.setBattery(info.level, info.charging, info.full, info.statusText)
        if (lastCharging == false && info.charging) ring.playPlugBurst()
        lastCharging = info.charging

        rows["Status"]?.text = info.statusText
        rows["Sumber daya"]?.text = info.source
        rows["Tegangan"]?.text = String.format(Locale.getDefault(), "%.2f V", info.voltageMv / 1000f)
        rows["Suhu"]?.text = String.format(Locale.getDefault(), "%.1f °C", info.tempC)
        rows["Kesehatan"]?.text = info.health
        rows["Teknologi"]?.text = info.technology
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun addRow(label: String): TextView {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }
        val l = TextView(this).apply {
            text = label
            setTextColor(0xFF94A3B8.toInt())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val v = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
        }
        row.addView(l)
        row.addView(v)
        container.addView(row)
        return v
    }
}
