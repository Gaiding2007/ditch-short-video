package com.gaiding.ditchshortvideo.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.gaiding.ditchshortvideo.R
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/**
 * A month grid for daily usage. Each date is followed by a compact duration
 * such as "1h05m"; zero days stay readable without inventing minutes.
 */
class UsageCalendarView(context: Context) : LinearLayout(context) {
    private val density = resources.displayMetrics.density
    private val cells = ArrayList<TextView>(42)

    init {
        orientation = VERTICAL
        addView(buildWeekHeader())
    }

    fun submit(
        month: YearMonth,
        daySeconds: Map<LocalDate, Long>,
        limitMinutes: Int
    ) {
        while (childCount > 1) removeViewAt(childCount - 1)
        cells.clear()

        val first = month.atDay(1)
        val leading = first.dayOfWeek.value - 1
        val days = month.lengthOfMonth()
        val totalCells = leading + days
        val rows = (totalCells + 6) / 7
        var day = 1
        for (row in 0 until rows) {
            val line = LinearLayout(context).apply {
                orientation = HORIZONTAL
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(54f))
            }
            for (col in 0 until 7) {
                val cell = TextView(context).apply {
                    gravity = Gravity.CENTER
                    setLineSpacing(0f, 0.92f)
                    setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 8.5f)
                    typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                    isSingleLine = false
                    maxLines = 2
                }
                val index = row * 7 + col
                if (index < leading || day > days) {
                    cell.text = ""
                    cell.background = null
                } else {
                    val date = month.atDay(day)
                    val seconds = daySeconds[date] ?: 0L
                    cell.text = "${day}\n${durationText(seconds)}"
                    cell.contentDescription = "${date.monthValue}月${day}日，${contentDuration(seconds)}"
                    val ratio = if (limitMinutes <= 0) 0f else seconds / (limitMinutes * 60f)
                    val colorRes = when {
                        seconds <= 0L -> R.color.heat_0
                        ratio < 0.25f -> R.color.heat_1
                        ratio < 0.55f -> R.color.heat_2
                        ratio < 0.85f -> R.color.heat_3
                        else -> R.color.heat_4
                    }
                    val bg = GradientDrawable().apply {
                        cornerRadius = dp(8f).toFloat()
                        setColor(Ui.colorOf(context, colorRes))
                        if (date == LocalDate.now()) {
                            setStroke(dp(1.4f).toInt(), Ui.colorOf(context, R.color.accent_deep))
                        }
                    }
                    cell.background = bg
                    cell.setTextColor(
                        if (ratio >= 0.85f) 0xFFFFFFFF.toInt()
                        else Ui.colorOf(context, R.color.ink)
                    )
                    day++
                }
                val params = LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
                params.setMargins(dp(1.5f), dp(1.5f), dp(1.5f), dp(1.5f))
                line.addView(cell, params)
                cells.add(cell)
            }
            addView(line)
        }
    }

    private fun buildWeekHeader(): View {
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(22f))
        }
        listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
            val tv = TextView(context).apply {
                text = label
                gravity = Gravity.CENTER
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 9f)
                setTextColor(Ui.colorOf(context, R.color.ink_faint))
            }
            row.addView(tv, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        }
        return row
    }

    private fun durationText(seconds: Long): String {
        if (seconds <= 0L) return "0h0m"
        val totalMinutes = seconds / 60L
        val h = totalMinutes / 60L
        val m = totalMinutes % 60L
        return String.format(Locale.CHINA, "%dh%02dm", h, m)
    }

    private fun contentDuration(seconds: Long): String {
        if (seconds <= 0L) return "没有记录"
        val totalMinutes = seconds / 60L
        val h = totalMinutes / 60L
        val m = totalMinutes % 60L
        return if (h > 0) "${h}小时${m}分钟" else "${m}分钟"
    }

    private fun dp(value: Float): Int = (value * density).toInt()
}
