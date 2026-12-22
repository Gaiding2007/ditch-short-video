package com.gaiding.ditchshortvideo.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gaiding.ditchshortvideo.data.Prefs
import com.gaiding.ditchshortvideo.system.SystemStatus

/** Wakes up every five minutes to repair or report a broken accessibility link. */
class GuardReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = Prefs(context)
        Guardian.schedule(context)

        if (SystemStatus.accessibilityEnabled(context)) {
            if (MonitorRuntime.state.connected) {
                Guardian.resetDisconnected(context)
            } else if (!RecoveryManager.tryRecover(context, "watchdog")) {
                // While an attempt is cooling down stay quiet; after the window
                // is used up, leave one dismissible notification instead.
                if (RecoveryManager.exhausted(context)) {
                    Guardian.notifyDisconnected(context)
                }
            }
        } else {
            if (prefs.guardArmed) Guardian.notifyDisconnected(context)
        }
    }
}
