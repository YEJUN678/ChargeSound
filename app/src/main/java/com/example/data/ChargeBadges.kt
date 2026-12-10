package com.example.data

import androidx.annotation.StringRes
import com.example.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * 충전 배지 하나의 정의와 현재 달성률.
 *
 * [progress] 는 0f~1f 입니다. 배지 이름에 목표가 적혀 있으므로
 * UI 는 이름 + 진행 막대만 그립니다 — 배지마다 문구를 두 배로 쓰지 않습니다.
 */
data class ChargeBadge(
    val id: String,
    @StringRes val nameRes: Int,
    val current: Int,
    val goal: Int,
) {
    val progress: Float
        get() = if (goal <= 0) 0f else (current.toFloat() / goal).coerceIn(0f, 1f)

    val unlocked: Boolean get() = current >= goal
}

/**
 * 충전 배지 판정.
 *
 * ## 왜 여기에 있나
 * 배지는 **기기에 저장된 충전 기록**으로만 판정합니다. 서버로 올릴 일이 없고
 * 올릴 수도 없습니다 — 기록이 기기를 떠나지 않는 것과 같은 원칙입니다.
 *
 * ## 계산 비용
 * 기록은 최대 [ChargeHistoryRepository] 보관 한도(1,000건)까지만 있으므로
 * 한 번에 도는 계산입니다. 시트에서는 remember 로 한 번만 평가합니다.
 */
object ChargeBadges {

    /** 완충으로 인정하는 잔량 ([BatteryInsights.FULL_THRESHOLD]와 같은 기준). */
    private const val FULL_LEVEL = 95

    /** 서늘한 충전으로 인정하는 온도 상한 (℃). 온도 측정이 없는 기록(0)도 여기에 포함됩니다 — */
    private const val COOL_TEMP_C = 40f

    /** "빠른 충전" 기준 (％/h). */
    private const val FAST_RATE = 60f

    /** 누적 충전 시간 배지 목표 (시간). */
    private const val TOTAL_HOURS_GOAL = 100

    fun evaluate(records: List<ChargeRecord>): List<ChargeBadge> {
        val fullCount = records.count { it.endLevel >= FULL_LEVEL }
        val coolCount = records.count { it.peakTempC < COOL_TEMP_C }
        val fastCount = records.count { (it.percentPerHour ?: 0f) >= FAST_RATE }
        val lowCount = records.count { it.startLevel <= 15 }
        val alarmCount = records.count { it.reachedAlarmTarget }
        val totalMinutes = records.sumOf { it.durationMillis } / 60_000L
        val streak = longestStreakDays(records)

        return listOf(
            ChargeBadge(
                id = "first",
                nameRes = R.string.badge_first,
                current = if (records.isEmpty()) 0 else 1,
                goal = 1,
            ),
            ChargeBadge("sessions10", R.string.badge_sessions10, records.size, 10),
            ChargeBadge("sessions50", R.string.badge_sessions50, records.size, 50),
            ChargeBadge("streak7", R.string.badge_streak7, streak, 7),
            ChargeBadge("full10", R.string.badge_full10, fullCount, 10),
            ChargeBadge("cool20", R.string.badge_cool20, coolCount, 20),
            ChargeBadge("fast60", R.string.badge_fast60, fastCount, 1),
            ChargeBadge("deep5", R.string.badge_deep5, lowCount, 5),
            ChargeBadge("alarm10", R.string.badge_alarm10, alarmCount, 10),
            ChargeBadge(
                id = "total100h",
                nameRes = R.string.badge_total100h,
                current = (totalMinutes / 60L).toInt(),
                goal = TOTAL_HOURS_GOAL,
            ),
        )
    }

    /**
     * 가장 긴 "연속 충전일" 길이.
     *
     * 날짜는 기기의 로컬 시간대로 끊습니다 — UTC 로 끊으면 새벽 충전이
     * 하루 건너뛰는 것처럼 보입니다.
     *
     * 이미 이전 날에 충전한 경우는 시작점으로 삼지 않습니다. 그래야
     * O(고유 날짜 수) 로 끝나고, 긴 연속 구간에서도 반복 계산이 없습니다.
     */
    private fun longestStreakDays(records: List<ChargeRecord>): Int {
        if (records.isEmpty()) return 0
        val fmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        val days = HashSet<String>()
        records.forEach { days += fmt.format(Date(it.startedAt)) }

        var best = 0
        days.forEach { key ->
            val start = fmt.parse(key) ?: return@forEach
            // 전날이 이미 충전했다면 이날은 구간 중간 — 시작점으로 삼지 않습니다.
            val prev = Calendar.getInstance()
            prev.time = start
            prev.add(Calendar.DAY_OF_YEAR, -1)
            if (days.contains(fmt.format(prev.time))) return@forEach

            val cur = Calendar.getInstance()
            cur.time = start
            var run = 0
            while (days.contains(fmt.format(cur.time))) {
                run++
                cur.add(Calendar.DAY_OF_YEAR, 1)
            }
            if (run > best) best = run
        }
        return best
    }
}
