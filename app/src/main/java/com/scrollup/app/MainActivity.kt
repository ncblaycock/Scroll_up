package com.scrollup.app

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val prefs = Prefs.get(this)

        status = findViewById(R.id.status)
        findViewById<Button>(R.id.open_settings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Switch>(R.id.show_area).apply {
            isChecked = Prefs.showArea(prefs)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(Prefs.KEY_SHOW_AREA, checked).apply()
            }
        }
        findViewById<Switch>(R.id.haptics).apply {
            isChecked = Prefs.haptics(prefs)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(Prefs.KEY_HAPTICS, checked).apply()
            }
        }

        val label = findViewById<TextView>(R.id.height_label)
        fun showHeight(extra: Int) {
            label.text = "${getString(R.string.pref_height)}: status bar + $extra dp"
        }
        findViewById<SeekBar>(R.id.height).apply {
            progress = Prefs.extraHeightDp(prefs)
            showHeight(progress)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, value: Int, fromUser: Boolean) {
                    showHeight(value)
                    if (fromUser) prefs.edit().putInt(Prefs.KEY_EXTRA_HEIGHT_DP, value).apply()
                }
                override fun onStartTrackingTouch(s: SeekBar) = Unit
                override fun onStopTrackingTouch(s: SeekBar) = Unit
            })
        }
    }

    override fun onResume() {
        super.onResume()
        status.setText(if (isServiceEnabled()) R.string.status_on else R.string.status_off)
    }

    private fun isServiceEnabled(): Boolean {
        val me = ComponentName(this, ScrollTopService::class.java)
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
    }
}
