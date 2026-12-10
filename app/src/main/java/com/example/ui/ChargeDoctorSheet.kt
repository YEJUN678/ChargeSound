package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.battery.BatteryInsights
import com.example.data.ChargeRecord
import com.example.data.ChargeSettings
import com.example.data.PremiumCatalog
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricGreen
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate600

/** 판정 — 초록은 그대로 두면 되고, 주황은 바꿀 게 있다는 뜻입니다. */
private enum class Verdict { GOOD, WARN, BAD }

/**
 * 진단 항목 한 개 — 판정은 데이터, 문장은 UI 에서 만듭니다.
 *
 * [detailRes] + [detailArgs] 로 두는 이유: [buildChecks] 는 remember 안에서
 * 도는 순수 함수라 `stringResource` 를 부를 수 없습니다. 인자만 담아 두고
 * 문장 조립은 [CheckRow] 에서 합니다.
 */
private data class Check(
    @androidx.annotation.StringRes val titleRes: Int,
    @androidx.annotation.StringRes val detailRes: Int,
    val detailArgs: List<Any>,
    val verdict: Verdict,
    /** verdict 가 GOOD 이 아닐 때만 보이는 실행 제안. */
    @androidx.annotation.StringRes val adviceRes: Int,
)

/**
 * 충전 진단 — 느린 충전·뜨거운 충전의 원인을 기록에서 찾아 제안으로 바꿉니다.
 *
 * ## 주간 리포트와의 차이
 * 주간 리포트는 "지난주에 무엇이었는지"를 **숫자로 요약**하고,
 * 이 화면은 "지금 뭘 고쳐야 하는지"를 **판정과 제안**으로 줍니다.
 * 같은 기록을 보지만 읽는 사람이 원하는 답이 다릅니다.
 *
 * ## 잠금 상태
 * 프로 기능입니다. 관리자 선물(pro) 또는 보상형 광고 2회로 열립니다.
 * 잠겨 있을 때는 잠금 패널만 나오고 통계 화면은 그대로 씁니다
 * (광고 정책 — 광고를 거부해도 기록은 계속 남습니다).
 */
@Composable
fun ChargeDoctorSheet(
    settings: ChargeSettings,
    records: List<ChargeRecord>,
    onDismiss: () -> Unit,
    onWatchAd: () -> Unit,
) {
    val unlocked = settings.isUnlocked(PremiumCatalog.CHARGE_DOCTOR_ID)

    SheetScaffold(titleRes = R.string.doctor_name, onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.doctor_sub),
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        if (unlocked) {
            if (records.size < BatteryInsights.MIN_HABIT_SAMPLES) {
                Text(
                    text = stringResource(R.string.doctor_empty, BatteryInsights.MIN_HABIT_SAMPLES),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate600,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                val checks = remember(records) { buildChecks(records) }
                val bad = checks.count { it.verdict == Verdict.BAD }
                val warn = checks.count { it.verdict == Verdict.WARN }
                val overall = when {
                    bad > 0 -> Verdict.BAD
                    warn > 0 -> Verdict.WARN
                    else -> Verdict.GOOD
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.doctor_overall),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.width(10.dp))
                    VerdictChip(overall)
                }

                checks.forEach { check ->
                    CheckRow(check)
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.doctor_note),
                style = MaterialTheme.typography.labelSmall,
                color = Slate600,
            )
        } else {
            StudioLockedPanel(
                title = stringResource(R.string.doctor_name),
                lockedText = stringResource(
                    R.string.doctor_locked,
                    PremiumCatalog.ADS_REQUIRED_PER_UNLOCK
                ),
                adsWatched = settings.rewardProgress[PremiumCatalog.CHARGE_DOCTOR_ID] ?: 0,
                adsRequired = PremiumCatalog.ADS_REQUIRED_PER_UNLOCK,
                onWatchAd = onWatchAd,
            )
        }
    }
}

/**
 * 기록에서 진단 항목을 만듭니다 — 순수 함수입니다 (remember 에서 돌아야 하므로
 * Composable 이나 문자열 리소스 참조를 쓰지 않습니다).
 *
 * 임계값은 [BatteryInsights] 가 이미 쓰는 기준(40℃·95%·15%)을 그대로 씁니다 —
 * 통계 화면과 다른 숫자를 말하지 않습니다.
 */
private fun buildChecks(records: List<ChargeRecord>): List<Check> {
    val habits = BatteryInsights.habits(records)
    val rates = records.mapNotNull { it.percentPerHour }
    val avgRate = if (rates.isEmpty()) 0f else rates.average().toFloat()
    val bestRate = rates.maxOrNull() ?: 0f
    val total = records.size
    val hot = records.count { it.peakTempC >= BatteryInsights.HOT_THRESHOLD_C }

    val checks = mutableListOf(
        Check(
            titleRes = R.string.doctor_speed_title,
            detailRes = R.string.doctor_speed_detail,
            detailArgs = listOf(avgRate.toDouble(), bestRate.toDouble()),
            verdict = when {
                avgRate >= 40f -> Verdict.GOOD
                avgRate >= 20f -> Verdict.WARN
                else -> Verdict.BAD
            },
            adviceRes = R.string.doctor_advice_speed,
        ),
        Check(
            titleRes = R.string.doctor_temp_title,
            detailRes = R.string.doctor_temp_detail,
            detailArgs = listOf(total, hot),
            verdict = when {
                hot == 0 -> Verdict.GOOD
                hot * 5 < total -> Verdict.WARN
                else -> Verdict.BAD
            },
            adviceRes = R.string.doctor_advice_temp,
        ),
    )

    // 습관 항목은 표본이 모자라면 계산하지 않습니다 — 없는 숫자를 지어내지 않습니다.
    habits?.let { h ->
        val fullPct = (h.fullChargeRatio * 100f).toInt()
        val deepPct = (h.deepDischargeRatio * 100f).toInt()

        checks += Check(
            titleRes = R.string.doctor_full_title,
            detailRes = R.string.doctor_full_detail,
            detailArgs = listOf(fullPct),
            verdict = when {
                h.fullChargeRatio <= 0.3f -> Verdict.GOOD
                h.fullChargeRatio <= 0.6f -> Verdict.WARN
                else -> Verdict.BAD
            },
            adviceRes = R.string.doctor_advice_full,
        )
        checks += Check(
            titleRes = R.string.doctor_deep_title,
            detailRes = R.string.doctor_deep_detail,
            detailArgs = listOf(deepPct),
            verdict = when {
                h.deepDischargeRatio <= 0.2f -> Verdict.GOOD
                h.deepDischargeRatio <= 0.4f -> Verdict.WARN
                else -> Verdict.BAD
            },
            adviceRes = R.string.doctor_advice_deep,
        )
    }

    return checks
}

/** 진단 한 줄 — 제목 + 판정 + 수치, 나쁜 항목에는 제안을 붙입니다. */
@Composable
private fun CheckRow(check: Check) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(check.titleRes),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            VerdictChip(check.verdict)
        }

        Spacer(Modifier.height(3.dp))

        Text(
            text = stringResource(check.detailRes, *check.detailArgs.toTypedArray()),
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
        )

        if (check.verdict != Verdict.GOOD) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(check.adviceRes),
                style = MaterialTheme.typography.bodySmall,
                color = ElectricCyan,
            )
        }
    }
}

/** 판정 칩 — 색만으로도 구분되도록 글자도 함께 줍니다. */
@Composable
private fun VerdictChip(verdict: Verdict) {
    val (textRes, color) = when (verdict) {
        Verdict.GOOD -> R.string.doctor_good to ElectricGreen
        Verdict.WARN -> R.string.doctor_warn to ElectricAmber
        Verdict.BAD -> R.string.doctor_bad to MaterialTheme.colorScheme.error
    }

    Row(
        modifier = Modifier
            .background(
                color = color.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp),
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(textRes),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}
