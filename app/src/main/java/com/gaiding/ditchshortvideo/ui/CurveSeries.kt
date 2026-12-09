package com.gaiding.ditchshortvideo.ui

import com.gaiding.ditchshortvideo.data.DayUtils
import com.gaiding.ditchshortvideo.data.PlanEngine
import com.gaiding.ditchshortvideo.data.Prefs
import com.gaiding.ditchshortvideo.data.UsageStore
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class CurvePeriod {
    WEEK, MONTH, YEAR, CUSTOM
}

data class CurveWindow(
    val period: CurvePeriod,
    val start: LocalDate,
    val end: LocalDate,
    val label: String
) {
    val dayCount: Int get() = (ChronoUnit.DAYS.between(start, end) + 1).toInt()
}

/**
 * One source of truth for both the on-screen curve and the exported image.
 * Plan values are overlaid on the visible window; a 14-day forecast is added
 * only when the window ends today.
 */
object CurveSeries {
    private val customFormat = DateTimeFormatter.ofPattern("yyyy/M/d", Locale.CHINA)

    fun window(
        period: CurvePeriod,
        customStart: LocalDate? = null,
        customEnd: LocalDate? = null
    ): CurveWindow {
        val today = DayUtils.today()
        return when (period) {
            CurvePeriod.WEEK -> CurveWindow(
                period, today.minusDays(6), today, "近 7 天"
            )
            CurvePeriod.MONTH -> CurveWindow(
                period, today.minusDays(29), today, "近 30 天"
            )
            CurvePeriod.YEAR -> CurveWindow(
                period, LocalDate.of(today.year, 1, 1), today, "${today.year} 年"
            )
            CurvePeriod.CUSTOM -> {
                var start = customStart ?: today.minusDays(29)
                var end = customEnd ?: today
                if (end.isAfter(today)) end = today
                if (start.isAfter(end)) start = end
                CurveWindow(
                    period,
                    start,
                    end,
                    "${start.format(customFormat)}–${end.format(customFormat)}"
                )
            }
        }
    }

    fun points(
        window: CurveWindow,
        prefs: Prefs,
        usage: UsageStore
    ): List<DailyPoint> {
        val today = DayUtils.today()
        val state = PlanEngine.state(prefs, usage)
        val planStart = state.startDate
        val result = ArrayList<DailyPoint>(window.dayCount + 14)
        var date = window.start
        while (!date.isAfter(window.end)) {
            val planned = if (state.enabled && planStart != null && !date.isBefore(planStart)) {
                PlanEngine.limitFor(date, state.goalMinutes, state.baselineMinutes, planStart)
            } else {
                null
            }
            result.add(DailyPoint(date, usage.secondsFor(date), planned))
            date = date.plusDays(1)
        }

        if (state.enabled && planStart != null && window.end == today) {
            for (offset in 1..PlanEngine.HORIZON_DAYS) {
                val future = today.plusDays(offset.toLong())
                result.add(
                    DailyPoint(
                        future,
                        null,
                        PlanEngine.limitFor(
                            future,
                            state.goalMinutes,
                            state.baselineMinutes,
                            planStart
                        )
                    )
                )
            }
        }
        return result
    }
}
