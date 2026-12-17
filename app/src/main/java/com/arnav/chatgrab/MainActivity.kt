package com.arnav.chatgrab

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        status = TextView(this).apply {
            setPadding(48, 48, 48, 48)
            textSize = 16f
        }
        val startBtn = Button(this).apply { text = "Start floating icon" }
        val overlayBtn = Button(this).apply { text = "1. Grant overlay permission" }
        val a11yBtn = Button(this).apply { text = "2. Enable Chat Grabber in Accessibility" }

        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            addView(status)
            addView(overlayBtn)
            addView(a11yBtn)
            addView(startBtn)
        }
        setContentView(layout)

        overlayBtn.setOnClickListener {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
        }
        a11yBtn.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        startBtn.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Grant overlay permission first", Toast.LENGTH_SHORT).show()
            } else if (!accessibilityEnabled()) {
                Toast.makeText(this, "Enable the accessibility service first", Toast.LENGTH_SHORT).show()
            } else {
                startForegroundService(Intent(this, OverlayService::class.java))
                finish()
            }
        }
        refresh()
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun refresh() {
        status.text = buildString {
            append("Overlay permission: ")
            append(if (Settings.canDrawOverlays(this@MainActivity)) "OK" else "MISSING")
            append("\nAccessibility service: ")
            append(if (accessibilityEnabled()) "OK" else "DISABLED")
            append("\n\nStart the icon, open your chat app, tap the icon once, scroll the chat to the bottom, tap again to get the full transcript.")
        }
    }

    private fun accessibilityEnabled(): Boolean {
        val am = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        return am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_GENERIC)
            .any { it.resolveInfo.serviceInfo.packageName == packageName }
    }
}
