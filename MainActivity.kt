package com.example.smartprofile

import android.app.Activity
import android.app.AlarmManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.app.PendingIntent
import android.app.NotificationManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.graphics.Color
import java.util.Calendar

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("profiles", Context.MODE_PRIVATE) }
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(Color.rgb(246, 248, 252))
        }
        val title = TextView(this).apply {
            text = "Smart Profile"
            textSize = 30f
            setTextColor(Color.rgb(24, 36,  sixty()))
            setTypeface(null, Typeface.BOLD)
        }
        layout.addView(title)
        layout.addView(TextView(this).apply {
            text = "Your phone, automatically managed."
            textSize = 15f
            setTextColor(Color.DKGRAY)
            setPadding(0, 4, 0, 20)
        })
        status = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.rgb(20, 110, 70))
            setPadding(16, 14, 16, 14)
            setBackgroundColor(Color.WHITE)
        }
        layout.addView(status, matchWrap())
        refreshStatus()

        addProfileCard(layout, "🏠  Home Mode", "Set a daily time for Home mode", "home")
        addProfileCard(layout, "💼  Work Mode", "Set a daily time for Work mode", "work")
        addProfileCard(layout, "🌙  Sleep Mode", "Set a daily time for Sleep mode", "sleep")
        addProfileCard(layout, "🔕  Silent Mode", "Set a daily time for Silent mode", "silent")

        val batteryLabel = TextView(this).apply {
            text = "Battery automation"
            textSize = 19f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.BLACK)
            setPadding(0, 22, 0, 6)
        }
        layout.addView(batteryLabel)
        val batteryButton = Button(this).apply {
            text = "Set battery threshold (currently ${prefs.getInt("battery_threshold", 20)}%)"
            setOnClickListener { chooseBatteryThreshold() }
        }
        layout.addView(batteryButton, matchWrap())

        val locationButton = Button(this).apply {
            text = "Location automation – setup"
            setOnClickListener {
                Toast.makeText(this@MainActivity,
                    "Location triggers need location permission and a configured geofence. This starter build includes the permission declaration but does not activate background geofencing yet.",
                    Toast.LENGTH_LONG).show()
                if (Build.VERSION.SDK_INT >= 23) {
                    requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION), 101)
                }
            }
        }
        layout.addView(locationButton, matchWrap())

        val dndButton = Button(this).apply {
            text = "Grant Do Not Disturb access"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= 23) {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                }
            }
        }
        layout.addView(dndButton, matchWrap())

        val scroll = ScrollView(this).apply { addView(layout) }
        setContentView(scroll)
    }

    private fun addProfileCard(parent: LinearLayout, heading: String, description: String, key: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 12, 16, 12)
            setBackgroundColor(Color.WHITE)
        }
        val h = TextView(this).apply {
            text = heading
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.rgb(25, 35, 55))
        }
        card.addView(h)
        card.addView(TextView(this).apply {
            text = description
            textSize = 13f
            setTextColor(Color.DKGRAY)
        })
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val enabled = Switch(this).apply {
            text = "Enable schedule"
            isChecked = prefs.getBoolean("${key}_enabled", false)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("${key}_enabled", checked).apply()
                if (checked) chooseTime(key) else cancelAlarm(key)
                refreshStatus()
            }
        }
        val time = Button(this).apply {
            text = prefs.getString("${key}_time", "Choose time")
            setOnClickListener { chooseTime(key) }
        }
        row.addView(enabled, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(time)
        card.addView(row)
        val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.setMargins(0, 10, 0, 0)
        parent.addView(card, params)
    }

    private fun chooseTime(key: String) {
        val cal = Calendar.getInstance()
        TimePickerDialog(this, { _, hour, minute ->
            val formatted = String.format("%02d:%02d", hour, minute)
            prefs.edit().putString("${key}_time", formatted).putBoolean("${key}_enabled", true).apply()
            scheduleAlarm(key, hour, minute)
            recreate()
        }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
    }

    private fun scheduleAlarm(key: String, hour: Int, minute: Int) {
        val alarm = getSystemService(ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= 31 && !alarm.canScheduleExactAlarms()) {
            startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            Toast.makeText(this, "Allow exact alarms, then set the schedule again.", Toast.LENGTH_LONG).show()
            return
        }
        val intent = Intent(this, ProfileReceiver::class.java).putExtra("profile", key)
        val pi = PendingIntent.getBroadcast(this, key.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute); set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pi)
    }

    private fun cancelAlarm(key: String) {
        val intent = Intent(this, ProfileReceiver::class.java)
        val pi = PendingIntent.getBroadcast(this, key.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (getSystemService(ALARM_SERVICE) as AlarmManager).cancel(pi)
    }

    private fun chooseBatteryThreshold() {
        val current = prefs.getInt("battery_threshold", 20)
        val edit = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(current.toString())
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Battery threshold (%)")
            .setView(edit)
            .setPositiveButton("Save") { _, _ ->
                val value = (edit.text.toString().toIntOrNull() ?: 20).coerceIn(1, 100)
                prefs.edit().putInt("battery_threshold", value).apply()
                Toast.makeText(this, "Threshold saved: $value%. Battery trigger receiver can be added in the next build.", Toast.LENGTH_LONG).show()
                recreate()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun refreshStatus() {
        val active = listOf("home", "work", "sleep", "silent")
            .filter { prefs.getBoolean("${it}_enabled", false) }
        status.text = if (active.isEmpty()) "●  Ready – no schedules enabled"
            else "●  Scheduled: ${active.joinToString(", ") { it.replaceFirstChar(Char::uppercase) }}"
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun sixty() = 60
}
