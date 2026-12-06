package com.example.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/**
 * 햅틱 스튜디오 — 충전 알림 진동의 패턴과 강도를 고릅니다.
 *
 * ## 정책
 * 프로 기능(광고 2회 또는 관리자 선물 pro)이지만 [play]는 언제나 동작합니다.
 * 잠겨 있으면 [com.example.data.ChargeSettings]의 기본값("classic", 1.0)으로
 * 떨어지므로, 광고를 거부해도 진동 알림이 사라지지 않습니다.
 *
 * ## 진폭 스케일
 * 0(꺼짐)은 0 그대로 두고, 나머지만 [intensity] 배율을 곱합니다 —
 * "꺼짐" 구간이 다시 진동하지 않도록 하기 위함입니다.
 */
object HapticStudio {

    private const val TAG = "HapticStudio"

    /** 패턴 하나 — timings 와 amplitudes 는 길이가 같아야 합니다. */
    data class Pattern(
        val id: String,
        val timings: LongArray,
        val amplitudes: IntArray,
    )

    /** 사용자가 고를 수 있는 패턴 5종 (기본값 = classic) */
    val PATTERNS: List<Pattern> = listOf(
        Pattern(
            "classic",
            longArrayOf(0, 100, 80, 150),
            intArrayOf(0, 180, 0, 255)
        ),
        Pattern(
            "gentle",
            longArrayOf(0, 60, 140, 60),
            intArrayOf(0, 110, 0, 130)
        ),
        Pattern(
            "strong",
            longArrayOf(0, 180, 60, 240, 60, 320),
            intArrayOf(0, 220, 0, 255, 0, 255)
        ),
        Pattern(
            "pulse",
            longArrayOf(0, 40, 70, 40, 70, 40, 70, 40),
            intArrayOf(0, 200, 0, 200, 0, 200, 0, 220)
        ),
        Pattern(
            "double",
            longArrayOf(0, 90, 130, 90),
            intArrayOf(0, 200, 0, 255)
        ),
    )

    val DEFAULT_PATTERN_ID: String = PATTERNS.first().id

    fun patternOf(id: String): Pattern =
        PATTERNS.firstOrNull { it.id == id } ?: PATTERNS.first()

    /** 패턴을 진동시킵니다. 프로 해제 여부와 상관없이 항상 호출할 수 있습니다. */
    fun play(context: Context, patternId: String, intensity: Float) {
        try {
            val pattern = patternOf(patternId)
            val scale = intensity.coerceIn(0.3f, 1.5f)
            val amps = pattern.amplitudes.map { amp ->
                if (amp == 0) 0 else (amp * scale).toInt().coerceIn(1, 255)
            }.toIntArray()

            val vibrator = vibratorOf(context) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern.timings, amps, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern.timings, -1)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Vibration failed", e)
        }
    }

    private fun vibratorOf(context: Context): Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (e: Exception) {
        Log.w(TAG, "No vibrator", e)
        null
    }
}
