package com.focus.app
import android.accessibilityservice.AccessibilityService
import android.content.*
import android.os.*
import android.view.accessibility.AccessibilityEvent
import java.time.LocalDate

class FocusService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var current = ""
    private val tick = object : Runnable {
        override fun run() {
            check()
            if (current in limits()) handler.postDelayed(this, 3000) // polls only inside monitored apps
        }
    }
    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        val p = e.packageName?.toString() ?: return
        val c = e.className?.toString() ?: return
        // Ignore keyboards, dialogs and the notification shade: only real screens count.
        if (runCatching { packageManager.getActivityInfo(ComponentName(p, c), 0) }.isFailure) return
        current = p
        handler.removeCallbacks(tick); handler.post(tick)
    }
    private fun check() {
        val limit = limits()[current] ?: return
        if (!getSystemService(PowerManager::class.java).isInteractive) return
        if ((usage()[current] ?: 0) < limit * 60_000L) return
        history(LocalDate.now())
        startActivity(Intent(this, ReminderActivity::class.java).putExtra("pkg", current)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    override fun onInterrupt() {}
    override fun onDestroy() { handler.removeCallbacks(tick) }
}
