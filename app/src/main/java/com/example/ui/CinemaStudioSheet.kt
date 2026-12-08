package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
 * 시네마 스튜디오 — 충전 애니메이션과 커스텀 비디오 위에 그레이딩을 얹습니다.
 *
 * ## 잠금 상태
 * 프로 기능입니다. 관리자 선물(pro) 또는 보상형 광고 2회로 열립니다.
 * 잠겨 있을 때는 색조 "없음"·그레인 0·번짐 0·비네트 1.0 으로 떨어지므로
 * 화면은 기존과 **완전히 같아집니다** — 광고를 거부해도 보고 싶은 애니메이션은
 * 그대로 나옵니다(광고 정책).
 */
@Composable
fun CinemaStudioSheet(
    settings: ChargeSettings,
    onDismiss: () -> Unit,
    onTintChange: (String) -> Unit,
    onTintStrengthChange: (Float) -> Unit,
    onVignetteChange: (Float) -> Unit,
    onGrainChange: (Float) -> Unit,
    onBloomChange: (Float) -> Unit,
    onWatchAd: () -> Unit,
) {
    val unlocked = settings.isUnlocked(PremiumCatalog.CINEMA_STUDIO_ID)

    SheetScaffold(titleRes = R.string.cinema_studio_name, onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.cinema_studio_sub),
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        if (unlocked) {
            val tintState = rememberInteractiveValue(settings.cinemaTintStrength)
            val vignetteState = rememberInteractiveValue(settings.cinemaVignette)
            val grainState = rememberInteractiveValue(settings.cinemaGrain)
            val bloomState = rememberInteractiveValue(settings.cinemaBloom)

            val shownTint = tintState.local ?: settings.cinemaTintStrength
            val shownVignette = vignetteState.local ?: settings.cinemaVignette
            val shownGrain = grainState.local ?: settings.cinemaGrain
            val shownBloom = bloomState.local ?: settings.cinemaBloom

            Text(
                text = stringResource(R.string.cinema_tint_section),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // 색조 프리셋 — 가로 줄로 나열하고 선택한 것만 강조합니다.
            CinemaTints.ORDER.forEach { tintId ->
                TintRow(
                    tintId = tintId,
                    selected = settings.cinemaTint == tintId,
                    onSelect = { onTintChange(tintId) },
                )
            }

            Spacer(Modifier.height(6.dp))

            // 색조는 "없음"이면 의미가 없으니 비활성 표시를 줍니다.
            SliderLabel(
                label = stringResource(R.string.cinema_tint_strength),
                value = percentLabel(shownTint),
            )
            Slider(
                value = shownTint,
                onValueChange = {
                    tintState.local = it
                    tintState.dragging = true
                    onTintStrengthChange(it)
                },
                onValueChangeFinished = { tintState.dragging = false },
                valueRange = 0f..1f,
                steps = 19,
                enabled = settings.cinemaTint != "none",
                colors = studioSliderColors(),
            )

            Spacer(Modifier.height(10.dp))

            SliderLabel(
                label = stringResource(R.string.cinema_vignette),
                value = percentLabel(shownVignette / 1.5f),
            )
            Slider(
                value = shownVignette,
                onValueChange = {
                    vignetteState.local = it
                    vignetteState.dragging = true
                    onVignetteChange(it)
                },
                onValueChangeFinished = { vignetteState.dragging = false },
                valueRange = 0f..1.5f,
                steps = 29,
                colors = studioSliderColors(),
            )

            Spacer(Modifier.height(10.dp))

            SliderLabel(
                label = stringResource(R.string.cinema_grain),
                value = percentLabel(shownGrain),
            )
            Slider(
                value = shownGrain,
                onValueChange = {
                    grainState.local = it
                    grainState.dragging = true
                    onGrainChange(it)
                },
                onValueChangeFinished = { grainState.dragging = false },
                valueRange = 0f..1f,
                steps = 19,
                colors = studioSliderColors(),
            )

            Spacer(Modifier.height(10.dp))

            SliderLabel(
                label = stringResource(R.string.cinema_bloom),
                value = percentLabel(shownBloom),
            )
            Slider(
                value = shownBloom,
                onValueChange = {
                    bloomState.local = it
                    bloomState.dragging = true
                    onBloomChange(it)
                },
                onValueChangeFinished = { bloomState.dragging = false },
                valueRange = 0f..1f,
                steps = 19,
                colors = studioSliderColors(),
            )

            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.cinema_studio_applies),
                style = MaterialTheme.typography.labelSmall,
                color = Slate600,
            )
        } else {
            StudioLockedPanel(
                title = stringResource(R.string.cinema_studio_name),
                lockedText = stringResource(
                    R.string.cinema_studio_locked,
                    PremiumCatalog.ADS_REQUIRED_PER_UNLOCK
                ),
                adsWatched = settings.rewardProgress[PremiumCatalog.CINEMA_STUDIO_ID] ?: 0,
                adsRequired = PremiumCatalog.ADS_REQUIRED_PER_UNLOCK,
                onWatchAd = onWatchAd,
            )
        }
    }
}

/** 색조 하나 — 색 점 + 이름 + 선택 표시 */
@Composable
private fun TintRow(
    tintId: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val color = CinemaTints.COLORS[tintId]
    val name = when (tintId) {
        "none" -> stringResource(R.string.cinema_tint_none)
        "cyan" -> stringResource(R.string.cinema_tint_cyan)
        "amber" -> stringResource(R.string.cinema_tint_amber)
        "violet" -> stringResource(R.string.cinema_tint_violet)
        "green" -> stringResource(R.string.cinema_tint_green)
        else -> stringResource(R.string.cinema_tint_rose)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(
                    color = color ?: MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(6.dp)
                )
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = name,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else Slate400,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Text(
                text = "●",
                color = ElectricCyan,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
