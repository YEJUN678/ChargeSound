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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import com.example.ui.theme.Slate800

/**
 * 보이스 스튜디오 — 충전 안내 목소리의 발화 속도·음높이를 조절하고
 * 바로 미리듣습니다.
 *
 * ## 잠금 상태
 * 프로 기능입니다. 관리자 선물(pro) 또는 보상형 광고 2회로 열립니다.
 * 잠겨 있어도 **음성 안내 자체는 그대로 쓸 수 있습니다** — 광고를 거부해도
 * 기본 기능이 막히면 안 되기 때문입니다(광고 정책).
 */
@Composable
fun VoiceStudioSheet(
    settings: ChargeSettings,
    onDismiss: () -> Unit,
    onRateChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onPreview: () -> Unit,
    onWatchAd: () -> Unit,
) {
    val unlocked = settings.isUnlocked(PremiumCatalog.VOICE_STUDIO_ID)

    SheetScaffold(titleRes = R.string.voice_studio_name, onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.voice_studio_sub),
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        if (unlocked) {
            StudioControls(
                rate = settings.voiceRate,
                pitch = settings.voicePitch,
                onRateChange = onRateChange,
                onPitchChange = onPitchChange,
                onPreview = onPreview,
            )
        } else {
            StudioLockedPanel(
                title = stringResource(R.string.voice_studio_name),
                lockedText = stringResource(R.string.voice_studio_locked, PremiumCatalog.ADS_REQUIRED_PER_UNLOCK),
                adsWatched = settings.rewardProgress[PremiumCatalog.VOICE_STUDIO_ID] ?: 0,
                adsRequired = PremiumCatalog.ADS_REQUIRED_PER_UNLOCK,
                onWatchAd = onWatchAd,
            )
        }
    }
}

/** 해제된 상태 — 속도/음높이 슬라이더와 미리듣기 버튼. */
@Composable
private fun StudioControls(
    rate: Float,
    pitch: Float,
    onRateChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onPreview: () -> Unit,
) {
    // 드래그 중에는 로컬 값을 즉시 보여줍니다 (DataStore 반영 지연 방지).
    val rateState = rememberInteractiveValue(rate)
    val pitchState = rememberInteractiveValue(pitch)
    val shownRate = rateState.local ?: rate
    val shownPitch = pitchState.local ?: pitch

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SliderLabel(
            label = stringResource(R.string.voice_studio_rate),
            value = percentLabel(shownRate),
        )
        Slider(
            value = shownRate,
            onValueChange = {
                rateState.local = it
                rateState.dragging = true
                onRateChange(it)
            },
            onValueChangeFinished = { rateState.dragging = false },
            valueRange = 0.5f..1.5f,
            steps = 19,
            colors = studioSliderColors(),
        )

        Spacer(Modifier.height(10.dp))

        SliderLabel(
            label = stringResource(R.string.voice_studio_pitch),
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
            text = stringResource(R.string.voice_studio_applies),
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
            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.voice_studio_preview),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** 잠긴 상태 — 무엇을 얻는지, 어떻게 여는지, 거부해도 괜찮은지를 모두 표시. */
@Composable
internal fun StudioLockedPanel(
    title: String,
    lockedText: String,
    adsWatched: Int,
    adsRequired: Int,
    onWatchAd: () -> Unit,
) {
    val remaining = (adsRequired - adsWatched).coerceAtLeast(0)
    val progress = if (adsRequired > 0) adsWatched.toFloat() / adsRequired else 0f

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = Slate400,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = lockedText,
                style = MaterialTheme.typography.bodySmall,
                color = Slate600,
            )

            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp),
                color = ElectricCyan,
                trackColor = Slate800,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.premium_progress, adsWatched, adsRequired),
                style = MaterialTheme.typography.labelSmall,
                color = Slate600,
            )

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onWatchAd,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan.copy(alpha = 0.18f),
                    contentColor = ElectricCyan,
                ),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (remaining <= 0) {
                        stringResource(R.string.premium_btn_unlock)
                    } else {
                        stringResource(R.string.premium_btn_ads_left, remaining)
                    },
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** 슬라이더 위/아래 한 줄 — 이름과 현재 값을 양끝에 표시합니다. */
@Composable
internal fun SliderLabel(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = value,
            fontWeight = FontWeight.ExtraBold,
            style = MaterialTheme.typography.bodyMedium,
            color = ElectricCyan,
        )
    }
}

@Composable
internal fun studioSliderColors() = SliderDefaults.colors(
    thumbColor = ElectricCyan,
    activeTrackColor = ElectricCyan,
    inactiveTrackColor = Slate800,
)

/** 값을 "95%" 형태로 표시합니다 — 소수점 자리수 로케일 문제를 피합니다. */
internal fun percentLabel(value: Float): String = "${(value * 100).toInt()}%"
