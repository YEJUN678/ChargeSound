package com.example.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.battery.BatteryInsights
import com.example.data.ChargeRecord
import com.example.data.ChargeSettings
import com.example.data.PremiumCatalog
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate600
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 주간 리포트 — 최근 7일 충전 기록을 요약해 공유합니다.
 *
 * ## 잠금 상태
 * 프로 기능입니다. 관리자 선물(pro) 또는 보상형 광고 2회로 열립니다.
 * 잠겨 있어도 **통계 시트 자체는 그대로 열립니다** — 공유 기능만 닫혀 있을 뿐
 * 기록을 보는 것이 막히지 않습니다(광고 정책).
 *
 * ## 개인정보
 * 공유되는 값은 모두 기기에 저장된 집계치입니다. 기기 ID·모델 같은 식별자는
 * 넣지 않고, 원본 세목 기록도 함께 붙여 보내지 않습니다.
 */
@Composable
fun WeeklyReportSheet(
    settings: ChargeSettings,
    records: List<ChargeRecord>,
    onDismiss: () -> Unit,
    onWatchAd: () -> Unit,
) {
    val unlocked = settings.isUnlocked(PremiumCatalog.WEEKLY_REPORT_ID)
    val context = LocalContext.current
    val report = remember(records) { buildWeeklyReport(records) }

    SheetScaffold(titleRes = R.string.weekly_report_name, onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.weekly_report_sub),
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        if (unlocked) {
            Text(
                text = report.periodLabel,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            if (report.sessionCount == 0) {
                Text(
                    text = stringResource(R.string.weekly_report_empty),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate600,
                )
            } else {
                report.rows.forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                    ) {
                        Text(
                            text = stringResource(row.labelRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = row.value,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(report.adviceRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate600,
                )

                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { shareReport(context, report.plainText) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.width(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.weekly_report_share),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        } else {
            StudioLockedPanel(
                title = stringResource(R.string.weekly_report_name),
                lockedText = stringResource(
                    R.string.weekly_report_locked,
                    PremiumCatalog.ADS_REQUIRED_PER_UNLOCK
                ),
                adsWatched = settings.rewardProgress[PremiumCatalog.WEEKLY_REPORT_ID] ?: 0,
                adsRequired = PremiumCatalog.ADS_REQUIRED_PER_UNLOCK,
                onWatchAd = onWatchAd,
            )
        }
    }
}

/** 리포트의 한 줄 — 라벨은 리소스 ID로 들고, 값만 계산 결과로 담습니다. */
private data class ReportRow(@androidx.annotation.StringRes val labelRes: Int, val value: String)

private data class WeeklyReport(
    val periodLabel: String,
    val sessionCount: Int,
    val rows: List<ReportRow>,
    @androidx.annotation.StringRes val adviceRes: Int,
    val plainText: String,
)

/**
 * 최근 7일 기록에서 리포트를 만듭니다.
 *
 * 표본이 없으면 빈 리포트를 돌려줍니다. 지어낸 숫자를 쓰지 않기 위해
 * 각 지표는 실제로 값이 있는 경우에만 줄로 들어갑니다.
 */
private fun buildWeeklyReport(records: List<ChargeRecord>): WeeklyReport {
    val cutoff = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
    val week = records.filter { it.startedAt >= cutoff }
    val fmt = SimpleDateFormat("MM/dd", Locale.getDefault())
    val period = "${fmt.format(Date(cutoff))} – ${fmt.format(Date())}"

    if (week.isEmpty()) {
        return WeeklyReport(period, 0, emptyList(), R.string.weekly_report_advice_none, "")
    }

    val totalMinutes = week.sumOf { it.durationMillis } / 60_000L
    val rates = week.mapNotNull { it.percentPerHour }
    val avgRate = rates.takeIf { it.isNotEmpty() }?.average()?.toFloat()
    val avgStart = week.map { it.startLevel }.average().toInt()
    val avgEnd = week.map { it.endLevel }.average().toInt()
    val temps = week.filter { it.peakTempC > 0f && it.peakTempC < 80f }
    val avgTemp = temps.takeIf { it.isNotEmpty() }?.map { it.peakTempC }?.average()?.toFloat()
    val maxTemp = temps.maxOfOrNull { it.peakTempC }
    val alarmHits = week.count { it.reachedAlarmTarget }

    val rows = buildList {
        add(ReportRow(R.string.weekly_report_sessions, week.size.toString()))
        add(ReportRow(R.string.weekly_report_total_time, formatDuration(totalMinutes)))
        avgRate?.let {
            add(ReportRow(R.string.weekly_report_avg_rate, String.format(Locale.getDefault(), "%.0f %%/h", it)))
        }
        add(ReportRow(R.string.weekly_report_levels, "$avgStart% → $avgEnd%"))
        avgTemp?.let {
            add(ReportRow(R.string.weekly_report_avg_temp, String.format(Locale.getDefault(), "%.1f ℃", it)))
        }
        maxTemp?.let {
            add(ReportRow(R.string.weekly_report_max_temp, String.format(Locale.getDefault(), "%.1f ℃", it)))
        }
        add(ReportRow(R.string.weekly_report_alarm_hits, alarmHits.toString()))
    }

    val adviceRes = when (BatteryInsights.habits(week)?.primaryConcern()) {
        BatteryInsights.Concern.PINNED_AT_FULL -> R.string.weekly_report_advice_full
        BatteryInsights.Concern.DEEP_DISCHARGE -> R.string.weekly_report_advice_deep
        BatteryInsights.Concern.PLUGGED_OVERNIGHT -> R.string.weekly_report_advice_overnight
        else -> R.string.weekly_report_advice_none
    }

    val plain = buildString {
        appendLine("ChargeSound weekly charge report")
        appendLine(period)
        appendLine("sessions ${week.size} · total ${formatDuration(totalMinutes)}")
        avgRate?.let { appendLine(String.format(Locale.getDefault(), "avg rate %.0f %%/h", it)) }
        appendLine("avg level $avgStart% -> $avgEnd%")
        avgTemp?.let { appendLine(String.format(Locale.getDefault(), "avg peak temp %.1f C", it)) }
        maxTemp?.let { appendLine(String.format(Locale.getDefault(), "max temp %.1f C", it)) }
        appendLine("alarm reached $alarmHits")
    }

    return WeeklyReport(period, week.size, rows, adviceRes, plain)
}

private fun formatDuration(minutes: Long): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}

private fun shareReport(context: Context, plainText: String) {
    if (plainText.isBlank()) return
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "ChargeSound charge report")
        putExtra(Intent.EXTRA_TEXT, plainText)
    }
    context.startActivity(Intent.createChooser(send, null))
}
