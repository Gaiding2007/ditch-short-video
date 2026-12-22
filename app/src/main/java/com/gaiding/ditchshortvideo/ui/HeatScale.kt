package com.gaiding.ditchshortvideo.ui

import android.content.Context
import android.graphics.Color
import com.gaiding.ditchshortvideo.R

/**
 * Green heat levels relative to the longest recorded day, not to the daily
 * limit. The longest day is always level 4; a zero-day stays level 0.
 */
object HeatScale {
    fun ratio(seconds: Long, maxSeconds: Long): Float {
        if (seconds <= 0L || maxSeconds <= 0L) return 0f
        return (seconds.toFloat() / maxSeconds.toFloat()).coerceIn(0f, 1f)
    }

    fun colorRes(seconds: Long, maxSeconds: Long): Int {
        if (seconds <= 0L || maxSeconds <= 0L) return R.color.heat_0
        val ratio = ratio(seconds, maxSeconds)
        return when {
            ratio < 0.25f -> R.color.heat_1
            ratio < 0.5f -> R.color.heat_2
            ratio < 0.75f -> R.color.heat_3
            else -> R.color.heat_4
        }
    }

    /**
     * Continuous green ramp from heat_1 to heat_4. Unlike the old fixed
     * thresholds, 60 minutes and 80 minutes no longer collapse into the same
     * darkest cell when the longest day is 80 minutes.
     */
    fun color(context: Context, seconds: Long, maxSeconds: Long): Int {
        if (seconds <= 0L || maxSeconds <= 0L) return context.getColor(R.color.heat_0)
        val ratio = ratio(seconds, maxSeconds)
        val light = context.getColor(R.color.heat_1)
        val dark = context.getColor(R.color.heat_4)
        return Color.rgb(
            (Color.red(light) + (Color.red(dark) - Color.red(light)) * ratio).toInt(),
            (Color.green(light) + (Color.green(dark) - Color.green(light)) * ratio).toInt(),
            (Color.blue(light) + (Color.blue(dark) - Color.blue(light)) * ratio).toInt()
        )
    }
}
