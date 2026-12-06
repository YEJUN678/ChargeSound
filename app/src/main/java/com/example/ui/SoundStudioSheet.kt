package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

/**
 * 사운드 스튜디오 — 충전 사운드의 재생 속도·음높이를 조절하고 바로 미리듣습니다.
 *
 * ## 잠금 상태
 * 프로 기능입니다. 관리자 선물(pro) 또는 보상형 광고 2회로 열립니다.
 * 잠겨 있어도 **충전 사운드는 원래대로 재생됩니다** — 광고를 거부해도 기본
 * 기능이 막히면 안 되기 때문입니다(광고 정책).
 */
@Composable
fun SoundStudioSheet(
    settings: ChargeSettings,
    onDismiss: () -> Unit,
    onRateChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onPreview: () -> Unit,
    onWatchAd: () -> Unit,
) {
    val unlocked = settings.isUnlocked(PremiumCatalog.SOUND_STUDIO_ID)

    SheetScaffold(titleRes = R.string.sound_studio_name, onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.sound_studio_sub),
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        if (unlocked) {
            SoundStudioControls(
                speed = settings.soundRate,
                pitch = settings.soundPitch,
                onSpeedChange = onRateChange,
                onPitchChange = onPitchChange,
                onPreview = onPreview,
            )
        } else {
            StudioLockedPanel(
                title = stringResource(R.string.sound_studio_name),
                lockedText = stringResource(
                    R.string.sound_studio_locked,
                    PremiumCatalog.ADS_REQUIRED_PER_UNLOCK
                ),
                adsWatched = settings.rewardProgress[PremiumCatalog.SOUND_STUDIO_ID] ?: 0,
                adsRequired = PremiumCatalog.ADS_REQUIRED_PER_UNLOCK,
                onWatchAd = onWatchAd,
            )
        }
    }
}

/** 해제된 상태 — 속도/음높이 슬라이더와 미리듣기 버튼. */
@Composable
private fun SoundStudioControls(
    speed: Float,
    pitch: Float,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onPreview: () -> Unit,
) {
    // 드래그 중에는 로컬 값을 즉시 보여줍니다 (DataStore 반영 지연 방지).
    val speedState = rememberInteractiveValue(speed)
    val pitchState = rememberInteractiveValue(pitch)
    val shownSpeed = speedState.local ?: speed
    val shownPitch = pitchState.local ?: pitch

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SliderLabel(
            label = stringResource(R.string.sound_studio_rate),
            value = percentLabel(shownSpeed),
        )
        Slider(
            value = shownSpeed,
            onValueChange = {
                speedState.local = it
                speedState.dragging = true
                onSpeedChange(it)
            },
            onValueChangeFinished = { speedState.dragging = false },
            valueRange = 0.5f..1.5f,
            steps = 19,
            colors = studioSliderColors(),
        )

        Spacer(Modifier.height(10.dp))

        SliderLabel(
            label = stringResource(R.string.sound_studio_pitch),
            value = percentLabel(shownPitch),
        )
        Slider(
            value = shownPitch,
            onValueChange = {
                pitchState.local = it
                pitchState.dragging = true
                onPitchChange(it)
            },
            onValueChangeFinished = { pitchState.dragging = false },
            valueRange = 0.5f..2.0f,
            steps = 29,
            colors = studioSliderColors(),
        )

        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.sound_studio_applies),
            style = MaterialTheme.typography.labelSmall,
            color = Slate600,
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = onPreview,
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.sound_studio_preview),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
