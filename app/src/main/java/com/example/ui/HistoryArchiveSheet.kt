package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChargeHistoryRepository
import com.example.data.ChargeSettings
import com.example.data.PremiumCatalog
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate600

/**
 * 기록 아카이브 — 보관 한도를 늘리는 프로 기능의 상태 화면.
 *
 * ## 잠금 상태
 * 관리자 선물(pro) 또는 보상형 광고 2회로 열립니다. 잠겨 있을 때는 잠금
 * 패널만 나오고 통계 화면은 그대로 씁니다 (광고 정책 — 광고를 거부해도
 * 기록은 계속 남습니다).
 *
 * ## 이 화면이 파는 것
 * 기능 자체는 "숫자 한 개"([ChargeHistoryRepository.PRO_MAX_RECORDS])와
 * 타임라인 30일 뷰입니다. 그래서 상태(지금 몇 건을 몇 건까지 보관하는지)를
 * 그대로 보여 주고, 그 아래에 무엇이 달라지는지 적습니다.
 */
@Composable
fun HistoryArchiveSheet(
    settings: ChargeSettings,
    recordCount: Int,
    onDismiss: () -> Unit,
    onWatchAd: () -> Unit,
) {
    val unlocked = settings.isUnlocked(PremiumCatalog.HISTORY_ARCHIVE_ID)
    val cap = if (unlocked) {
        ChargeHistoryRepository.PRO_MAX_RECORDS
    } else {
        ChargeHistoryRepository.FREE_MAX_RECORDS
    }

    SheetScaffold(titleRes = R.string.archive_name, onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.archive_sub),
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        if (unlocked) {
            Text(
                text = stringResource(R.string.archive_status, recordCount, cap),
                style = MaterialTheme.typography.titleSmall,
                color = ElectricCyan,
                modifier = Modifier.padding(bottom = 8.dp),
            )

            // 채움 진행 막대 — LinearProgressIndicator 대신 직접 그립니다.
            // M3 버전에 따라 생성자 시그니처가 달라져 호환성 위험을 피합니다.
            val fraction = if (cap <= 0) 0f else recordCount.toFloat() / cap
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(3.dp),
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = fraction.coerceIn(0f, 1f))
                        .height(6.dp)
                        .background(
                            color = ElectricCyan,
                            shape = RoundedCornerShape(3.dp),
                        ),
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.archive_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.archive_timeline_note),
                style = MaterialTheme.typography.bodySmall,
                color = Slate400,
            )

            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.archive_privacy),
                style = MaterialTheme.typography.labelSmall,
                color = Slate600,
            )
        } else {
            StudioLockedPanel(
                title = stringResource(R.string.archive_name),
                lockedText = stringResource(
                    R.string.archive_locked,
                    PremiumCatalog.ADS_REQUIRED_PER_UNLOCK
                ),
                adsWatched = settings.rewardProgress[PremiumCatalog.HISTORY_ARCHIVE_ID] ?: 0,
                adsRequired = PremiumCatalog.ADS_REQUIRED_PER_UNLOCK,
                onWatchAd = onWatchAd,
            )
        }
    }
}
