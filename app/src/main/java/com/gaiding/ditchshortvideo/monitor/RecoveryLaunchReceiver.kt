package com.gaiding.ditchshortvideo.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gaiding.ditchshortvideo.MainActivity

/**
 * AlarmManager delivers this broadcast in a freshly-created process. Starting
 * the activity from the alarm's broadcast is allowed where a direct activity
 * PendingIntent is blocked as a background activity launch.
 */
class RecoveryLaunchReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_RELAUNCH) return
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(context, MainActivity::class.java)
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        runCatching { context.startActivity(launch) }
    }

    companion object {
        const val ACTION_RELAUNCH =
            "com.gaiding.ditchshortvideo.action.RELAUNCH_AFTER_RECOVERY"
    }
}
