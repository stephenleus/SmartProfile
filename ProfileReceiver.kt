package com.example.smartprofile

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.app.NotificationManager
import android.os.Build
import android.widget.Toast

class ProfileReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val profile = intent.getStringExtra("profile") ?: return
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        when (profile) {
            "silent", "sleep" -> {
                if (Build.VERSION.SDK_INT < 23) audio.ringerMode = AudioManager.RINGER_MODE_SILENT
                else {
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    if (nm.isNotificationPolicyAccessGranted) {
                        audio.ringerMode = AudioManager.RINGER_MODE_SILENT
                    }
                }
            }
            "work" -> audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
            "home" -> audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
        }
        Toast.makeText(context, "Smart Profile: $profile mode activated", Toast.LENGTH_SHORT).show()
    }
}
