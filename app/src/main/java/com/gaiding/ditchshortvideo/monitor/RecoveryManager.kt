package com.gaiding.ditchshortvideo.monitor

import android.app.Activity
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import com.gaiding.ditchshortvideo.system.SystemStatus

/**
 * Automates the "swipe the app away from recents, then open it again" repair
 * used when Accessibility is still enabled in Settings but ColorOS has left
 * the service process unbound.
 *
 * Android does not expose a public API that can re-enable an accessibility
 * service. What we can do is kill our own process and ask AlarmManager to
 * launch the launcher activity a moment later. The launcher process then asks
 * the system to bind the still-enabled service again. Attempts are kept in a
 * small persistent ledger so a failed restart cannot turn into a hot loop.
 */
object RecoveryManager {
    private const val PREFS = "recovery_state"
    private const val KEY_LAST = "last_attempt_wall"
    private const val KEY_WINDOW = "window_start_wall"
    private const val KEY_COUNT = "attempts_in_window"
    private const val KEY_EXHAUSTED = "exhausted"
    private const val REQUEST_RELAUNCH = 4301

    private const val COOLDOWN_MS = 20_000L
    private const val WINDOW_MS = 15 * 60 * 1000L
    private const val MAX_ATTEMPTS = 2
    private const val KILL_DELAY_MS = 180L

    /**
     * @param force manual retry from the preparation row; it clears the
     * attempt window and bypasses the cooldown.
     * @return true when a relaunch has been scheduled.
     */
    fun tryRecover(context: Context, trigger: String, force: Boolean = false): Boolean {
        if (MonitorRuntime.state.connected && !force) return false
        if (!SystemStatus.accessibilityEnabled(context)) return false

        val app = context.applicationContext
        val sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val windowStart = sp.getLong(KEY_WINDOW, 0L)
        var count = if (windowStart == 0L || now - windowStart > WINDOW_MS) {
            0
        } else {
            sp.getInt(KEY_COUNT, 0)
        }
        val last = sp.getLong(KEY_LAST, 0L)
        if (!force) {
            if (now - last < COOLDOWN_MS) return false
            if (count >= MAX_ATTEMPTS) return false
        } else {
            count = 0
        }

        val newWindow = if (count == 0) now else windowStart
        val saved = sp.edit()
            .putLong(KEY_WINDOW, newWindow)
            .putInt(KEY_COUNT, count + 1)
            .putLong(KEY_LAST, now)
            .putBoolean(KEY_EXHAUSTED, false)
            .commit()
        if (!saved) return false

        val pending = PendingIntent.getBroadcast(
            app,
            REQUEST_RELAUNCH,
            Intent(app, RecoveryLaunchReceiver::class.java)
                .setAction(RecoveryLaunchReceiver.ACTION_RELAUNCH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarm = app.getSystemService(AlarmManager::class.java)
        val scheduled = runCatching {
            alarm?.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + 700L,
                pending
            )
            alarm != null
        }.getOrDefault(false)
        if (!scheduled) {
            sp.edit().putBoolean(KEY_EXHAUSTED, true).commit()
            return false
        }

        MonitorLog.add("自动恢复：重启 App（$trigger，第 ${count + 1} 次）")
        // Mimic removing the task from recents, then let the alarm recreate it.
        (context as? Activity)?.finishAndRemoveTask()
        Handler(Looper.getMainLooper()).postDelayed({
            Process.killProcess(Process.myPid())
        }, KILL_DELAY_MS)
        return true
    }

    fun exhausted(context: Context): Boolean {
        val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val windowStart = sp.getLong(KEY_WINDOW, 0L)
        if (windowStart == 0L || now - windowStart > WINDOW_MS) return false
        return sp.getBoolean(KEY_EXHAUSTED, false) || sp.getInt(KEY_COUNT, 0) >= MAX_ATTEMPTS
    }

    fun reset(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}
