package com.example.data

/** 사운드·빛·애니메이션·음성 안내를 한 번에 바꾸는 충전 장면 프리셋. */
data class ChargeScene(
    val id: String,
    val name: String,
    val description: String,
    val accentKey: String,
    val soundId: String,
    val animation: AnimationMode,
    val voiceTemplate: String,
    val glowStart: Long,
    val glowMid: Long,
    val glowEnd: Long
)

object ChargeScenes {
    val defaults = listOf(
        ChargeScene("cyber_night", "Cyber Night", "네온 시안과 리액터 사운드", "cyan", "cyber_chime", AnimationMode.BUILTIN_REACTOR, "충전을 시작합니다. 현재 (%)퍼센트입니다.", 0xFF22D3EEL, 0xFF4ADE80L, 0xFF8B5CF6L),
        ChargeScene("quiet_night", "조용한 밤", "차분한 라임과 짧은 안내", "lime", "gentle_ding", AnimationMode.BUILTIN_PLASMA, "조용히 충전을 시작합니다. 현재 (%)퍼센트입니다.", 0xFF4ADE80L, 0xFF86EFACL, 0xFF22D3EEL),
        ChargeScene("game_charge", "게임 충전", "보랏빛 펄스와 강한 전기음", "violet", "lightning_spark", AnimationMode.BUILTIN_LIGHTNING, "전원 연결. 배터리 (%)퍼센트.", 0xFF8B5CF6L, 0xFFEC4899L, 0xFF22D3EEL)
    )
}

/**
 * 사용자가 저장한 커스텀 충전 장면의 직렬화.
 *
 * 기본 장면 3종은 코드에 박혀 있고, 여기에 저장된 것만 "내 장면"으로 분리해
 * 보여줍니다. [ChargeScene] 을 그대로 쓰기 때문에 적용 경로는 기본 장면과
 * 완전히 동일합니다 — 별도 적용 로직이 두 개로 갈라지지 않습니다.
 *
 * 한 필드라도 깨져도 나머지는 살려서 읽습니다 (장면은 부가 기능이므로).
 */
object SavedSceneCodec {

    const val MAX_SCENES = 12

    fun encode(scenes: List<ChargeScene>): String {
        val array = org.json.JSONArray()
        scenes.forEach { s ->
            array.put(
                org.json.JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("description", s.description)
                    put("accentKey", s.accentKey)
                    put("soundId", s.soundId)
                    put("animation", s.animation.name)
                    put("voiceTemplate", s.voiceTemplate)
                    put("glowStart", s.glowStart)
                    put("glowMid", s.glowMid)
                    put("glowEnd", s.glowEnd)
                }
            )
        }
        return array.toString()
    }

    fun decode(raw: String?): List<ChargeScene> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = org.json.JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val o = array.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id")
                val name = o.optString("name")
                if (id.isBlank() || name.isBlank()) return@mapNotNull null
                ChargeScene(
                    id = id,
                    name = name,
                    description = o.optString("description"),
                    accentKey = o.optString("accentKey", "cyan"),
                    soundId = o.optString("soundId", "gentle_ding"),
                    animation = runCatching {
                        AnimationMode.valueOf(o.optString("animation", AnimationMode.BUILTIN_REACTOR.name))
                    }.getOrDefault(AnimationMode.BUILTIN_REACTOR),
                    voiceTemplate = o.optString("voiceTemplate"),
                    glowStart = o.optLong("glowStart", 0xFF22D3EEL),
                    glowMid = o.optLong("glowMid", 0xFF4ADE80L),
                    glowEnd = o.optLong("glowEnd", 0xFF8B5CF6L)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
