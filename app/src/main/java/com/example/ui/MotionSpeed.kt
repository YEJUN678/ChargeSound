package com.example.ui

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween

/**
 * 모션 스튜디오 — 충전 애니메이션 전체의 속도 배율.
 *
 * ## 왜 정적 필드인가
 * 충전 화면은 액티비티가 새로 뜰 때마다 설정을 한 번 읽습니다(강조색·시네마 값과
 * 같은 경로). 화면이 열려 있는 동안 설정을 바꿀 수 없으므로 리액티브한 상태보다
 * [ChargingAnimationActivity.onCreate] 에서 한 번 세우는 편이 단순합니다.
 *
 * ## 배율의 방향
 * [scale] 이 클수록 **빠릅니다** — 지속시간을 나누기 때문입니다.
 * 2.0 이면 절반 시간에 끝나고, 0.5 이면 두 배 느려집니다.
 *
 * 프로에 잠겨 있으면 [com.example.data.ChargeSettings.studioMotionSpeed] 가
 * 1.0 을 반환하므로 어디서도 기존 화면과 다른 점이 없습니다.
 */
object MotionSpeed {

    /** 0.5 ~ 2.0. 기본값 1.0 은 기존 속도와 동일합니다. */
    @Volatile
    var scale: Float = 1f
}

/**
 * 모션 배율이 적용된 [tween].
 *
 * 지속시간을 [MotionSpeed.scale] 로 나눠 돌려주므로, 배율 1.0 일 때는
 * [tween] 을 직접 쓴 것과 결과가 완전히 같습니다.
 *
 * @param durationMillis 배율을 적용하기 전의 원래 지속시간
 */
internal fun motionTween(durationMillis: Int, easing: Easing = FastOutSlowInEasing): TweenSpec<Float> {
    val scaled = (durationMillis / MotionScale).toInt().coerceAtLeast(1)
    return tween(durationMillis = scaled, easing = easing)
}

/** 현재 배율. 0 으로 떨어지지 않도록 한 번 더 방어합니다. */
private val MotionScale: Float
    get() = MotionSpeed.scale.coerceIn(0.5f, 2.0f)
