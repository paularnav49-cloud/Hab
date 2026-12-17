package com.arnav.chatgrab

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class CaptureService : AccessibilityService() {

    companion object {
        @Volatile var capturing: Boolean = false
        @Volatile var instance: CaptureService? = null
        private val lines = LinkedHashSet<String>()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!capturing) return
        when (event?.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> collect()
        }
    }

    fun begin() {
        synchronized(lines) { lines.clear() }
        capturing = true
        collect()
    }

    fun end(): String {
        capturing = false
        collect()
        synchronized(lines) {
            val text = lines.joinToString("\n")
            lines.clear()
            return text
        }
    }

    private fun collect() {
        rootInActiveWindow?.let { walk(it) }
    }

    private fun walk(node: AccessibilityNodeInfo) {
        node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let {
            synchronized(lines) { lines.add(it) }
        }
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { child ->
                walk(child)
                child.recycle()
            }
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        capturing = false
        super.onDestroy()
    }
}
