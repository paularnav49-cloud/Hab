package com.arnav.chatgrab

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var icon: FrameLayout? = null
    private var panel: LinearLayout? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        startForegroundWithNotification()
        if (icon == null) showIcon()
        return START_STICKY
    }

    private fun startForegroundWithNotification() {
        val id = "grabber"
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(
                NotificationChannel(id, "Chat Grabber", NotificationManager.IMPORTANCE_LOW)
            )
        val n: Notification = Notification.Builder(this, id)
            .setContentTitle("Chat Grabber running")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
        startForeground(1, n)
    }

    private fun overlayParams(w: Int, h: Int, y: Int): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            w, h,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = resources.displayMetrics.widthPixels - w - 12
            this.y = y
        }

    private fun showIcon() {
        val size = 120
        val circle = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.argb(220, 21, 101, 192))
        }
        val label = TextView(this).apply {
            setText("G")
            setTextColor(Color.WHITE)
            textSize = 22f
            gravity = Gravity.CENTER
        }
        icon = FrameLayout(this).apply {
            background = circle
            addView(label, FrameLayout.LayoutParams(size, size))
        }

        val params = overlayParams(size, size, 400)
        var downX = 0f; var downY = 0f; var moved = false

        icon!!.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX; downY = ev.rawY; moved = false; true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(ev.rawX - downX) > 12 || abs(ev.rawY - downY) > 12) moved = true
                    params.x += (ev.rawX - downX).toInt()
                    params.y += (ev.rawY - downY).toInt()
                    downX = ev.rawX; downY = ev.rawY
                    try { wm.updateViewLayout(icon, params) } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) onIconTap()
                    true
                }
                else -> false
            }
        }
        wm.addView(icon, params)
    }

    private fun onIconTap() {
        val cap = CaptureService.instance ?: return
        if (!CaptureService.capturing) {
            cap.begin()
            toast("Capturing. Scroll the chat now.")
        } else {
            val captured = cap.end()
            showPanel(captured)
        }
    }

    private fun showPanel(captured: String) {
        removePanel()
        val edit = EditText(this).apply {
            setText(captured)
            minLines = 6
            gravity = Gravity.TOP
        }
        val copy = Button(this).apply {
            setText("Copy all")
            setOnClickListener {
                val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("chat", edit.text.toString()))
                toast("Copied")
            }
        }
        val close = Button(this).apply {
            setText("Close")
            setOnClickListener { removePanel() }
        }
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.argb(245, 255, 255, 255))
            setPadding(32, 32, 32, 32)
            val heading = TextView(this@OverlayService).apply {
                setText("Captured chat transcript")
                textSize = 16f
            }
            addView(heading)
            addView(edit, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            addView(LinearLayout(this@OverlayService).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(copy, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                addView(close, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            })
        }
        val p = overlayParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            (resources.displayMetrics.heightPixels * 0.6).toInt(),
            resources.displayMetrics.heightPixels / 5
        ).apply { flags = flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv() }
        wm.addView(panel, p)
    }

    private fun removePanel() {
        panel?.let { runCatching { wm.removeView(it) } }
        panel = null
    }

    private fun toast(msg: String) {
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        removePanel()
        icon?.let { runCatching { wm.removeView(it) } }
        icon = null
        super.onDestroy()
    }
}
