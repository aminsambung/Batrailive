package com.aminsambung.batterymonitor

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.RadioGroup
import androidx.appcompat.app.AppCompatActivity

class WidgetConfigActivity : AppCompatActivity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var rgModel: RadioGroup
    private lateinit var rgTheme: RadioGroup
    private lateinit var preview: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        setContentView(R.layout.activity_widget_config)

        widgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        rgModel = findViewById(R.id.rg_model)
        rgTheme = findViewById(R.id.rg_theme)
        preview = findViewById(R.id.preview)

        rgModel.check(
            when (WidgetPrefs.model(this, widgetId)) {
                WidgetRenderer.BAR -> R.id.rb_bar
                WidgetRenderer.SQUARE -> R.id.rb_square
                WidgetRenderer.COMPACT -> R.id.rb_compact
                else -> R.id.rb_ring
            }
        )
        rgTheme.check(
            when (WidgetPrefs.theme(this, widgetId)) {
                "light" -> R.id.rb_light
                "clear" -> R.id.rb_clear
                else -> R.id.rb_dark
            }
        )

        rgModel.setOnCheckedChangeListener { _, _ -> refreshPreview() }
        rgTheme.setOnCheckedChangeListener { _, _ -> refreshPreview() }
        refreshPreview()

        findViewById<Button>(R.id.btn_save).setOnClickListener {
            WidgetPrefs.save(this, widgetId, selectedModel(), selectedTheme())
            BatteryWidgetProvider.updateWidget(this, AppWidgetManager.getInstance(this), widgetId)
            setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
            finish()
        }
    }

    private fun selectedModel() = when (rgModel.checkedRadioButtonId) {
        R.id.rb_bar -> WidgetRenderer.BAR
        R.id.rb_square -> WidgetRenderer.SQUARE
        R.id.rb_compact -> WidgetRenderer.COMPACT
        else -> WidgetRenderer.RING
    }

    private fun selectedTheme() = when (rgTheme.checkedRadioButtonId) {
        R.id.rb_light -> "light"
        R.id.rb_clear -> "clear"
        else -> "dark"
    }

    private fun refreshPreview() {
        preview.setImageBitmap(WidgetRenderer.render(BatteryInfo.read(this), selectedModel(), selectedTheme()))
    }
}
