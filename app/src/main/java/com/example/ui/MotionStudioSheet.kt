package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChargeSettings
import com.example.data.PremiumCatalog
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate600
import java.util.Locale

/**
 * 모션 스튜디오 — 충전 애니메이션 전체의 속도 배율을 바꿉니다.
 *
 * ## 잠금 상태
 * 프로 기능입니다. 관리자 선물(pro) 또는 보상형 광고 2회로 열립니다.
 * 잠겨 있을 때는 배율이 1.0 으로 강제되므로 화면은 기존과 **완전히 같아집니다**
 * (광고 정책 — 광고를 거부해도 애니메이션은 그대로 재생됩니다).
 *
 * ## 배율의 방향
 * 값이 클수록 **빠릅니다** — 지속시간에 1/배율을 곱하기 때문입니다.
 * 2.0 이면 반쯤 빨라지고, 0.5 이면 절반으로 느려집니다.
 */
@Composable
fun MotionStudioSheet(
    settings: ChargeSettings,
    onDismiss: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onWatchAd: () -> Unit,
) {
    val unlocked = settings.isUnlocked(PremiumCatalog.MOTION_STUDIO_ID)

    SheetScaffold(titleRes = R.string.motion_studio_name, onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.motion_studio_sub),
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        if (unlocked) {
            // 슬라이더를 만지는 동안에는 즉시 반영된 값을 보여 주고,
            // 손을 떼면 설정 저장값이 따라옵니다.
            var local by remember(settings.motionSpeed) { mutableStateOf(settings.motionSpeed) }
            val shown = local

            SliderLabel(
                label = stringResource(R.string.motion_studio_speed),
                value = speedLabel(shown),
            )
            Slider(
                value = shown,
                onValueChange = {
                    local = it
                    onSpeedChange(it)
                },
                valueRange = 0.5f..2.0f,
                steps = 14,
                colors = studioSliderColors(),
            )

            // 프리셋 줄 — 자주 쓰는 배율을 한 번에 고릅니다.
            Spacer(Modifier.height(6.dp))
            SpeedPresetRow(
                label = stringResource(R.string.motion_studio_preset_slow),
                value = 0.75f,
                selected = shown in 0.74f..0.76f,
                onSelect = {
                    local = 0.75f
                    onSpeedChange(0.75f)
                },
            )
            SpeedPresetRow(
                label = stringResource(R.string.motion_studio_preset_normal),
                value = 1.0f,
                selected = shown in 0.99f..1.01f,
                onSelect = {
                    local = 1.0f
                    onSpeedChange(1.0f)
                },
            )
            SpeedPresetRow(
                label = stringResource(R.string.motion_studio_preset_fast),
                value = 1.5f,
                selected = shown in 1.49f..1.51f,
                onSelect = {
                    local = 1.5f
                    onSpeedChange(1.5f)
                },
            )

            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.motion_studio_applies),
                style = MaterialTheme.typography.labelSmall,
                color = Slate600,
            )
        } else {
            StudioLockedPanel(
                title = stringResource(R.string.motion_studio_name),
                lockedText = stringResource(
                    R.string.motion_studio_locked,
                    PremiumCatalog.ADS_REQUIRED_PER_UNLOCK
                ),
                adsWatched = settings.rewardProgress[PremiumCatalog.MOTION_STUDIO_ID] ?: 0,
                adsRequired = PremiumCatalog.ADS_REQUIRED_PER_UNLOCK,
                onWatchAd = onWatchAd,
            )
        }
    }
}

/** 배율 표시 — "1.0×" 형태. 소수점 한 자리로 통일해 눈에 비교가 쉽습니다. */
internal fun speedLabel(value: Float): String =
    String.format(Locale.US, "%.2f×", value)

/** 배율 프리셋 한 줄 — 이름 + 값 + 선택 표시 */
@Composable
private fun SpeedPresetRow(
    label: String,
    value: Float,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else Slate400,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = speedLabel(value),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) ElectricCyan else Slate600,
        )
        if (selected) {
            Text(
                text = "  ●",
                color = ElectricCyan,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
