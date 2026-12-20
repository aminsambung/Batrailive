package com.aminsambung.batterymonitor

import android.Manifest
import android.app.AlertDialog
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
import android.view.Menu
import android.view.MenuItem
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.appbar.MaterialToolbar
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

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        ring = findViewById(R.id.ring)
        ring.setModel(WidgetPrefs.defaultModel(this))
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
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_model -> {
                showModelDialog()
                true
            }
            R.id.action_add_widget -> {
                addWidgetToHome()
                true
            }
            R.id.action_about -> {
                showAboutDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showModelDialog() {
        val models = arrayOf("Lingkaran", "Balok", "Persegi", "Kompak")
        val values = arrayOf(
            WidgetRenderer.RING,
            WidgetRenderer.BAR,
            WidgetRenderer.SQUARE,
            WidgetRenderer.COMPACT
        )
        val current = WidgetPrefs.defaultModel(this)
        val checked = values.indexOf(current).coerceAtLeast(0)

        AlertDialog.Builder(this)
            .setTitle("Model baterai")
            .setSingleChoiceItems(models, checked) { dialog, which ->
                val model = values[which]
                WidgetPrefs.setDefaultModel(this, model)
                ring.setModel(model)
                BatteryWidgetProvider.updateAll(this)
                dialog.dismiss()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun addWidgetToHome() {
        val mgr = AppWidgetManager.getInstance(this)
        if (Build.VERSION.SDK_INT >= 26 && mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(ComponentName(this, BatteryWidgetProvider::class.java), null, null)
        } else {
            Toast.makeText(this, "Tekan lama layar utama → Widget → Baterai Live", Toast.LENGTH_LONG).show()
        }
    }

    private fun showAboutDialog() {
        AlertDialog.Builder(this)
            .setTitle("Tentang")
            .setMessage(
                "Baterai Live\n" +
                "Versi 1.0\n\n" +
                "Aplikasi pemantau baterai dengan widget real-time.\n" +
                "Model: Lingkaran, Balok, Persegi, Kompak.\n\n" +
                "Dibuat oleh Aminsambung."
            )
            .setPositiveButton("Tutup", null)
            .show()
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
