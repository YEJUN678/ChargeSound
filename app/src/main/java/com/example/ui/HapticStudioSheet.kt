package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChargeSettings
import com.example.data.PremiumCatalog
import com.example.haptics.HapticStudio
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate600

/**
 * 햅틱 스튜디오 — 충전 알림 진동의 패턴과 강도를 고르고 바로 테스트합니다.
 *
 * ## 잠금 상태
 * 프로 기능입니다. 관리자 선물(pro) 또는 보상형 광고 2회로 열립니다.
 * 잠겨 있어도 **진동 알림은 기본 패턴으로 그대로 울립니다** — 광고를 거부해도
 * 알림이 사라지면 안 되기 때문입니다(광고 정책).
 */
@Composable
fun HapticStudioSheet(
    settings: ChargeSettings,
    onDismiss: () -> Unit,
    onPatternChange: (String) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onPreview: (String, Float) -> Unit,
    onWatchAd: () -> Unit,
) {
    val unlocked = settings.isUnlocked(PremiumCatalog.HAPTIC_STUDIO_ID)

    SheetScaffold(titleRes = R.string.haptic_studio_name, onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.haptic_studio_sub),
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        if (unlocked) {
            val intensityState = rememberInteractiveValue(settings.hapticIntensity)
            val shownIntensity = intensityState.local ?: settings.hapticIntensity

            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text(
                    text = stringResource(R.string.haptic_pattern_section),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                HapticStudio.PATTERNS.forEach { pattern ->
                    PatternRow(
                        name = stringResource(patternNameRes(pattern.id)),
                        selected = settings.hapticPattern == pattern.id,
                        onSelect = { onPatternChange(pattern.id) },
                        onTest = { onPreview(pattern.id, shownIntensity) },
                    )
                }

                Spacer(Modifier.height(10.dp))

                SliderLabel(
                    label = stringResource(R.string.haptic_intensity),
                    value = percentLabel(shownIntensity),
                )
                Slider(
                    value = shownIntensity,
                    onValueChange = {
                        intensityState.local = it
                        intensityState.dragging = true
                        onIntensityChange(it)
                    },
                    onValueChangeFinished = { intensityState.dragging = false },
                    valueRange = 0.3f..1.5f,
                    steps = 23,
                    colors = studioSliderColors(),
                )

                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.haptic_studio_applies),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate600,
                )
            }
        } else {
            StudioLockedPanel(
                title = stringResource(R.string.haptic_studio_name),
                lockedText = stringResource(
                    R.string.haptic_studio_locked,
                    PremiumCatalog.ADS_REQUIRED_PER_UNLOCK
                ),
                adsWatched = settings.rewardProgress[PremiumCatalog.HAPTIC_STUDIO_ID] ?: 0,
                adsRequired = PremiumCatalog.ADS_REQUIRED_PER_UNLOCK,
                onWatchAd = onWatchAd,
            )
        }
    }
}

/** 패턴 id → 이름 문자열 리소스 */
private fun patternNameRes(id: String): Int = when (id) {
    "gentle" -> R.string.haptic_pattern_gentle
    "strong" -> R.string.haptic_pattern_strong
    "pulse" -> R.string.haptic_pattern_pulse
    "double" -> R.string.haptic_pattern_double
    else -> R.string.haptic_pattern_classic
}

/** 패턴 한 줄 — 선택 라디오 + 이름 + 테스트 버튼 */
@Composable
private fun PatternRow(
    name: String,
    selected: Boolean,
    onSelect: () -> Unit,
    onTest: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onSelect,
            colors = RadioButtonDefaults.colors(
                selectedColor = ElectricCyan,
                unselectedColor = Slate600,
            ),
        )
        Text(
            text = name,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                Slate400
            },
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onTest) {
            Text(
                text = stringResource(R.string.haptic_test),
                color = ElectricCyan,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
