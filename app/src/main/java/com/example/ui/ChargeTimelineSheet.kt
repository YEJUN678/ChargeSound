package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChargeRecord
import com.example.data.ChargeSettings
import com.example.data.PremiumCatalog
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate600
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 타임라인 창 — 최근 24시간, 7일, 그리고 아카이브를 연 경우 30일. */
private const val WINDOW_HOURS_24 = 24
private const val WINDOW_HOURS_7D = 24 * 7
private const val WINDOW_HOURS_30D = 24 * 30

/**
 * 충전 타임라인 — 언제, 얼마나 충전했는지를 시간축 위에 그립니다.
 *
 * ## 잠금 상태
 * 프로 기능입니다. 관리자 선물(pro) 또는 보상형 광고 2회로 열립니다.
 * 잠겨 있을 때는 그래프 대신 잠금 패널이 나오고, 통계 화면 자체는 그대로
 * 작동합니다(광고 정책 — 광고를 거부해도 기록은 계속 남습니다).
 *
 * ## 30일 뷰
 * 30일 칩은 "기록 아카이브"([PremiumCatalog.HISTORY_ARCHIVE_ID])를 연
 * 경우에만 나옵니다. 보관 한도가 100건인 동안 30일을 그려 봤자 남는
 * 기록이 없기 때문입니다 — 없는 데이터를 오래된 것처럼 그리지 않습니다.
 *
 * ## 그리는 방식
 * 세션 1건 = 막대 1개. 막대의 왼쪽 끝은 시작 시각, 길이는 충전 시간입니다.
 * 창 밖으로 나간 세션은 창 경계에 맞춰 자릅니다 — 7일 보기를 24시간 세션
 * 하나가 화면을 다 차지하지 않습니다.
 */
@Composable
fun ChargeTimelineSheet(
    settings: ChargeSettings,
    records: List<ChargeRecord>,
    onDismiss: () -> Unit,
    onWatchAd: () -> Unit,
) {
    val unlocked = settings.isUnlocked(PremiumCatalog.CHARGE_TIMELINE_ID)

    SheetScaffold(titleRes = R.string.charge_timeline_name, onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.charge_timeline_sub),
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        if (unlocked) {
            var windowHours by remember { mutableIntStateOf(WINDOW_HOURS_24) }
            val archiveUnlocked = settings.isUnlocked(PremiumCatalog.HISTORY_ARCHIVE_ID)

            // 아카이브가 해제된 동안 30일이 선택돼 있으면 24시간으로 되돌립니다 —
            // 칩이 사라진 뒤에도 30일 데이터를 그리지 않기 위해서입니다.
            val effectiveHours =
                if (!archiveUnlocked && windowHours == WINDOW_HOURS_30D) WINDOW_HOURS_24
                else windowHours

            val now = remember(records, effectiveHours) { System.currentTimeMillis() }
            val windowStart = now - effectiveHours * 3_600_000L

            // 창 안에 걸친 세션만 그립니다.
            val visible = remember(records, windowStart, now) {
                records.filter { it.endedAt >= windowStart && it.startedAt <= now }
            }

            // 범위 선택 — 24시간 / 7일 / (아카이브를 연 경우) 30일.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RangeChip(
                    label = stringResource(R.string.charge_timeline_24h),
                    selected = effectiveHours == WINDOW_HOURS_24,
                    modifier = Modifier.weight(1f),
                ) { windowHours = WINDOW_HOURS_24 }
                RangeChip(
                    label = stringResource(R.string.charge_timeline_7d),
                    selected = effectiveHours == WINDOW_HOURS_7D,
                    modifier = Modifier.weight(1f),
                ) { windowHours = WINDOW_HOURS_7D }
                if (archiveUnlocked) {
                    RangeChip(
                        label = stringResource(R.string.charge_timeline_30d),
                        selected = effectiveHours == WINDOW_HOURS_30D,
                        modifier = Modifier.weight(1f),
                    ) { windowHours = WINDOW_HOURS_30D }
                }
            }

            Spacer(Modifier.height(14.dp))

            if (visible.isEmpty()) {
                Text(
                    text = stringResource(R.string.charge_timeline_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate600,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                TimelineCanvas(
                    records = visible,
                    windowStart = windowStart,
                    windowEnd = now,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp),
                )

                Spacer(Modifier.height(6.dp))

                // 축 눈금 — 24시간은 시각, 나머지는 날짜로 표시합니다.
                val pattern = if (effectiveHours == WINDOW_HOURS_24) "HH:mm" else "MM/dd"
                val format = remember(pattern) { SimpleDateFormat(pattern, Locale.getDefault()) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    (0..4).forEach { i ->
                        val t = windowStart + (now - windowStart) * i / 4
                        Text(
                            text = format.format(Date(t)),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate600,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.charge_timeline_legend),
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate600,
                    )
                    Text(
                        text = stringResource(R.string.charge_timeline_count, visible.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.charge_timeline_note),
                style = MaterialTheme.typography.labelSmall,
                color = Slate600,
            )

            // 아카이브를 연 경우에만 — 어떤 한도로 기록이 남는지 알려 줍니다.
            if (archiveUnlocked) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.archive_timeline_hint,
                        com.example.data.ChargeHistoryRepository.PRO_MAX_RECORDS,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate600,
                )
            }
        } else {
            StudioLockedPanel(
                title = stringResource(R.string.charge_timeline_name),
                lockedText = stringResource(
                    R.string.charge_timeline_locked,
                    PremiumCatalog.ADS_REQUIRED_PER_UNLOCK
                ),
                adsWatched = settings.rewardProgress[PremiumCatalog.CHARGE_TIMELINE_ID] ?: 0,
                adsRequired = PremiumCatalog.ADS_REQUIRED_PER_UNLOCK,
                onWatchAd = onWatchAd,
            )
        }
    }
}

/** 범위 선택 칩 — 선택된 것만 강조색으로 채웁니다. */
@Composable
private fun RangeChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .background(
                color = if (selected) ElectricCyan.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) ElectricCyan else Slate400,
        )
    }
}

/**
 * 세션 막대를 그리는 캔버스.
 *
 * 온도가 높은 세션(40℃ 이상)은 주황색으로 그려, 같은 시간대에
 * 왜 더웠는지 한눈에 구분되게 합니다.
 */
@Composable
private fun TimelineCanvas(
    records: List<ChargeRecord>,
    windowStart: Long,
    windowEnd: Long,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val normalColor = ElectricCyan
    val hotColor = ElectricAmber

    Canvas(modifier = modifier) {
        val span = (windowEnd - windowStart).coerceAtLeast(1L)
        val barHeight = size.height * 0.42f
        val top = (size.height - barHeight) / 2f

        // 시간 눈금 — 24시간이면 6시간마다, 7일이면 하루마다, 30일이면 5일마다.
        val divisions = when {
            span <= 25L * 3_600_000L -> 4
            span <= 10L * 24L * 3_600_000L -> 7
            else -> 6
        }
        for (i in 0..divisions) {
            val x = size.width * i / divisions
            drawLine(
                color = gridColor,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1.dp.toPx(),
            )
        }

        records.forEach { r ->
            val s = maxOf(r.startedAt, windowStart)
            val e = minOf(r.endedAt, windowEnd)
            if (e <= s) return@forEach

            val x0 = (s - windowStart) / span.toFloat() * size.width
            val x1 = (e - windowStart) / span.toFloat() * size.width
            // 아주 짧은 세션도 눈에 보이게 최소 폭을 줍니다.
            val w = (x1 - x0).coerceAtLeast(3.dp.toPx())

            drawRoundRect(
                color = if (r.peakTempC >= 40f) hotColor else normalColor,
                topLeft = Offset(x0, top),
                size = Size(w, barHeight),
                cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f),
            )
        }
    }
}
