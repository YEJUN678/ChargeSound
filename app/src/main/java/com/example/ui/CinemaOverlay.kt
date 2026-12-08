package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import kotlinx.coroutines.delay
import kotlin.random.Random

/** 시네마 스튜디오 색조 프리셋. "none" 은 오버레이를 그리지 않습니다. */
object CinemaTints {
    val COLORS: Map<String, Color> = mapOf(
        "cyan" to Color(0xFF22D3EE),
        "amber" to Color(0xFFF59E0B),
        "violet" to Color(0xFF8B5CF6),
        "green" to Color(0xFF4ADE80),
        "rose" to Color(0xFFFB7185)
    )

    /** 순서가 곧 UI 에서의 나열 순서입니다. */
    val ORDER = listOf("none", "cyan", "amber", "violet", "green", "rose")
}

/**
 * 시네마 스튜디오 오버레이 — 애니메이션과 커스텀 비디오 위에 그레이딩을 얹습니다.
 *
 * ## 정책
 * 프로 기능이지만 [tint] = "none", [grain] = 0, [bloom] = 0 이면
 * 아무것도 그리지 않습니다. 프로에 잠겨 있을 때 기본값이 이런 상태로 떨어지므로
 * 광고를 거부해도 화면은 기존과 완전히 같아집니다(광고 정책).
 *
 * ## 레이어 순서
 * 기존 비네트보다 위에 그려집니다 — 비네트가 가장자리를 어둡게 한 뒤
 * 색조와 그레인이 그 위에서 살아나야 영화처럼 보입니다.
 */
@Composable
fun CinemaOverlay(
    tint: String,
    tintStrength: Float,
    grain: Float,
    bloom: Float,
    accent: Color,
) {
    val tintColor = CinemaTints.COLORS[tint]
    val showTint = tintColor != null && tintStrength > 0.01f
    val showGrain = grain > 0.01f
    val showBloom = bloom > 0.01f
    if (!showTint && !showGrain && !showBloom) return

    // 그레인 점군 — 초당 약 11회 갱신합니다. 60fps로 새로 그릴 필요는 없고
    // "살아 움직이는" 느낌만 내면 되며, 그 편이 훨씬 싸습니다.
    var grainDots by remember { mutableStateOf(emptyList<Offset>()) }
    LaunchedEffect(showGrain) {
        if (!showGrain) return@LaunchedEffect
        val random = Random(20261206)
        while (true) {
            grainDots = List(340) { Offset(random.nextFloat(), random.nextFloat()) }
            delay(90)
        }
    }

    // 빛 번짐은 천천히 호흡합니다 — 정지한 빛은 스티커처럼 보입니다.
    val infinite = rememberInfiniteTransition(label = "cinema_bloom")
    val breathe by infinite.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            tween(2800, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "cinema_bloom_breathe"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        // 1. 빛 번짐 — 화면 중앙의 부드러운 광휘 (Screen 혼합이라 어두운 곳에서만 올라옵니다)
        if (showBloom) {
            val radius = size.minDimension * (0.55f + 0.06f * breathe)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        accent.copy(alpha = 0.30f * bloom * breathe),
                        accent.copy(alpha = 0.10f * bloom),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height * 0.42f),
                    radius = radius
                ),
                radius = radius,
                center = Offset(size.width / 2f, size.height * 0.42f),
                blendMode = BlendMode.Screen
            )
        }

        // 2. 색조 — Softlight 는 위·아래 톤을 깨지 않고 색만 입힙니다.
        if (showTint) {
            drawRect(
                color = tintColor.copy(alpha = tintStrength * 0.55f),
                blendMode = BlendMode.Softlight
            )
        }

        // 3. 필름 그레인 — 미세한 밝기 점. 그린 위에 얹어야 "필름"처럼 느껴집니다.
        //
        // 어두운 점은 별도 혼합 모드 없이 검정을 낮은 불투명도로 얹습니다.
        // 기본 SrcOver 가 곧 "어둡게 겹치기"이고, 이 Compose 버전에 Min 혼합이
        // 없어 굳이 우회할 이유도 없습니다.
        if (showGrain && grainDots.isNotEmpty()) {
            val cell = 3.2f * density
            grainDots.forEach { dot ->
                drawRect(
                    color = Color.White.copy(alpha = 0.10f * grain),
                    topLeft = Offset(dot.x * size.width, dot.y * size.height),
                    size = Size(cell, cell),
                    blendMode = BlendMode.Plus
                )
                drawRect(
                    color = Color.Black.copy(alpha = 0.10f * grain),
                    topLeft = Offset(dot.x * size.width + cell, dot.y * size.height + cell),
                    size = Size(cell, cell)
                )
            }
        }
    }
}
