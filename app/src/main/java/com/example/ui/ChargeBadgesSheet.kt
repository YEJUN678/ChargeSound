package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import com.example.data.ChargeBadge
import com.example.data.ChargeBadges
import com.example.data.ChargeRecord
import com.example.data.ChargeSettings
import com.example.data.PremiumCatalog
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate600

/**
 * 충전 배지 갤러리 — 기록에서 조건을 채운 배지를 모아 봅니다.
 *
 * ## 잠금 상태
 * 프로 기능입니다. 관리자 선물(pro) 또는 보상형 광고 2회로 열립니다.
 * 잠겨 있을 때는 배지가 잠긴 목록으로 나오고, 통계 화면은 그대로 씁니다
 * (광고 정책 — 광고를 거부해도 기록은 계속 남습니다).
 *
 * ## 달성 판정
 * [ChargeBadges.evaluate] 가 기기에 저장된 기록만으로 판정합니다.
 * 서버로 전송되지 않습니다.
 */
@Composable
fun ChargeBadgesSheet(
    settings: ChargeSettings,
    records: List<ChargeRecord>,
    onDismiss: () -> Unit,
    onWatchAd: () -> Unit,
) {
    val unlocked = settings.isUnlocked(PremiumCatalog.CHARGE_BADGES_ID)
    val badges = remember(records) { ChargeBadges.evaluate(records) }
    val doneCount = remember(badges) { badges.count { it.unlocked } }

    SheetScaffold(titleRes = R.string.badge_gallery_name, onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.badge_gallery_sub),
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        if (unlocked) {
            if (records.isEmpty()) {
                Text(
                    text = stringResource(R.string.badge_gallery_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate600,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                Text(
                    text = stringResource(R.string.badge_gallery_count, doneCount, badges.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                    modifier = Modifier.padding(bottom = 10.dp),
                )

                badges.forEach { badge ->
                    BadgeRow(badge)
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.badge_gallery_note),
                style = MaterialTheme.typography.labelSmall,
                color = Slate600,
            )
        } else {
            StudioLockedPanel(
                title = stringResource(R.string.badge_gallery_name),
                lockedText = stringResource(
                    R.string.badge_gallery_locked,
                    PremiumCatalog.ADS_REQUIRED_PER_UNLOCK
                ),
                adsWatched = settings.rewardProgress[PremiumCatalog.CHARGE_BADGES_ID] ?: 0,
                adsRequired = PremiumCatalog.ADS_REQUIRED_PER_UNLOCK,
                onWatchAd = onWatchAd,
            )
        }
    }
}

/** 배지 한 줄 — 메달 + 이름 + 진행 막대 */
@Composable
private fun BadgeRow(badge: ChargeBadge) {
    val done = badge.unlocked

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 메달 — 달성하면 채워지고, 아니면 테두리만 남습니다.
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(
                    color = if (done) ElectricCyan.copy(alpha = 0.18f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (done) "★" else "☆",
                style = MaterialTheme.typography.titleMedium,
                color = if (done) ElectricCyan else Slate600,
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(badge.nameRes),
                    fontWeight = if (done) FontWeight.Bold else FontWeight.Normal,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (done) MaterialTheme.colorScheme.onSurface else Slate400,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = "${badge.current} / ${badge.goal}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (done) ElectricCyan else Slate600,
                )
            }

            Spacer(Modifier.height(5.dp))

            // 진행 막대 — LinearProgressIndicator 대신 직접 그립니다.
            // M3 버전에 따라 생성자 시그니처가 달라져 호환성 위험을 피합니다.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(3.dp),
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = badge.progress.coerceIn(0f, 1f))
                        .height(5.dp)
                        .background(
                            color = if (done) ElectricCyan else Slate600,
                            shape = RoundedCornerShape(3.dp),
                        ),
                )
            }
        }
    }
}
