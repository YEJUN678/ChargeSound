package com.example.data

import android.util.Base64

/**
 * 믹서 프리셋 공유 코드 — 볼륨·팬·EQ 조합을 짧은 문자열로 주고받습니다.
 *
 * 형식: `CS1-XXXXXX`
 * - `CS1-`: 접두사(버전 1). 다른 문자열과 구분하고 향후 형식 변경을 받습니다.
 * - `XXXXXX`: 4바이트(버전, 볼륨, 팬, EQ 인덱스)를 URL-safe Base64 로 압축한 값.
 *
 * 4바이트라 코드가 10자리로 끝나, 메신저·커뮤니티 어디에 붙여넣어도
 * 줄바꿈이 끼어들지 않습니다. 값을 검증하지 않고 통과시키지 않으므로
 * 이상한 문자열이 와도 앱이 깨지지 않습니다.
 */
object PresetShareCodec {

    private const val PREFIX = "CS1-"
    private const val VERSION = 1

    /** EQ 프리셋 순서 — SettingsRepository.MIXER_EQ_PRESETS 와 같은 집합입니다. */
    private val EQ_ORDER = listOf("flat", "bass_boost", "treble_boost", "vocal_boost")

    fun encode(preset: MixerPreset): String {
        val volume = (preset.volume.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
        val pan = (((preset.pan.coerceIn(-1f, 1f) + 1f) * 127.5f).toInt()).coerceIn(0, 255)
        val eq = EQ_ORDER.indexOf(preset.eqPreset).coerceAtLeast(0)
        val bytes = byteArrayOf(
            VERSION.toByte(),
            volume.toByte(),
            pan.toByte(),
            eq.toByte()
        )
        val body = Base64.encodeToString(
            bytes,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        return PREFIX + body
    }

    /** 코드가 아니거나 손상됐으면 null — 호출자가 안내 문구를 띄웁니다. */
    fun decode(raw: String): MixerPreset? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith(PREFIX, ignoreCase = true)) return null
        val body = trimmed.substring(PREFIX.length)
        if (body.isEmpty()) return null

        // 붙여넣기 과정에서 '+'/'/' 표준 표기가 섞이면 DEFAULT 로 한 번 더 시도합니다.
        val bytes = try {
            Base64.decode(body, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        } catch (_: IllegalArgumentException) {
            try {
                Base64.decode(body, Base64.DEFAULT or Base64.NO_WRAP or Base64.NO_PADDING)
            } catch (_: IllegalArgumentException) {
                return null
            }
        }
        if (bytes.size != 4) return null
        if (bytes[0].toInt() != VERSION) return null

        val volume = (bytes[1].toInt() and 0xFF) / 255f
        val pan = (bytes[2].toInt() and 0xFF) / 127.5f - 1f
        val eqPreset = EQ_ORDER.getOrNull(bytes[3].toInt() and 0xFF) ?: return null

        return MixerPreset(
            volume = volume.coerceIn(0f, 1f),
            pan = pan.coerceIn(-1f, 1f),
            eqPreset = eqPreset
        )
    }
}
