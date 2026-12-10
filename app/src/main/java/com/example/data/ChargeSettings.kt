package com.example.data

import android.content.Context
import androidx.annotation.StringRes
import com.example.R

enum class SoundMode {
    PRESET,
    CUSTOM
}

/**
 * 애니메이션 테마.
 *
 * 표시 이름/설명은 컴포저블이 아닌 여기서 만들어지므로 문자열이 아니라
 * 리소스 ID로 들고 있습니다. 실제 문자열은 UI에서 `stringResource()`로 꺼냅니다.
 */
enum class AnimationMode(
    @StringRes val nameRes: Int,
    @StringRes val descRes: Int
) {
    BUILTIN_LIGHTNING(R.string.mode_lightning_name, R.string.mode_lightning_desc),
    BUILTIN_REACTOR(R.string.mode_reactor_name, R.string.mode_reactor_desc),
    BUILTIN_PLASMA(R.string.mode_plasma_name, R.string.mode_plasma_desc),
    PREMIUM_NEBULA(R.string.mode_nebula_name, R.string.mode_nebula_desc),
    PREMIUM_MATRIX(R.string.mode_matrix_name, R.string.mode_matrix_desc),
    PREMIUM_ABYSS(R.string.mode_abyss_name, R.string.mode_abyss_desc),
    PREMIUM_PRISM(R.string.mode_prism_name, R.string.mode_prism_desc),
    PREMIUM_FIREWORKS(R.string.mode_fireworks_name, R.string.mode_fireworks_desc),
    PREMIUM_BLACKHOLE(R.string.mode_blackhole_name, R.string.mode_blackhole_desc),
    PREMIUM_AURORA(R.string.mode_aurora_name, R.string.mode_aurora_desc),
    PREMIUM_STARDRIFT(R.string.mode_stardrift_name, R.string.mode_stardrift_desc),
    PREMIUM_SAKURA(R.string.mode_sakura_name, R.string.mode_sakura_desc),
    PREMIUM_SOLAR(R.string.mode_solar_name, R.string.mode_solar_desc),
    CUSTOM_VIDEO(R.string.mode_custom_video_name, R.string.mode_custom_video_desc);

    /** 프리미엄 테마는 광고 시청으로 해제해야 사용할 수 있습니다. */
    val isPremium: Boolean
        get() = name.startsWith("PREMIUM_")
}

/**
 * 프리미엄 애니메이션 테마 ID ↔ [AnimationMode] 매핑.
 * 잠금 해제 상태는 테마 ID로 저장하므로, 카탈로그를 확장해도 기존 사용자 데이터가 유지됩니다.
 */
object PremiumAnimationModes {
    val byMode: Map<AnimationMode, String> = mapOf(
        AnimationMode.PREMIUM_NEBULA to "prm_anim_nebula",
        AnimationMode.PREMIUM_MATRIX to "prm_anim_matrix",
        AnimationMode.PREMIUM_ABYSS to "prm_anim_ocean",
        AnimationMode.PREMIUM_PRISM to "prm_anim_prism",
        AnimationMode.PREMIUM_FIREWORKS to "prm_anim_fireworks",
        AnimationMode.PREMIUM_BLACKHOLE to "prm_anim_blackhole",
        AnimationMode.PREMIUM_AURORA to "prm_anim_aurora",
        AnimationMode.PREMIUM_STARDRIFT to "prm_anim_stardrift",
        AnimationMode.PREMIUM_SAKURA to "prm_anim_sakura",
        AnimationMode.PREMIUM_SOLAR to "prm_anim_solar"
    )

    fun premiumIdOf(mode: AnimationMode): String? = byMode[mode]

    fun modeOfPremiumId(id: String): AnimationMode? =
        byMode.entries.firstOrNull { it.value == id }?.key
}

/**
 * 믹서 프리셋 슬롯 하나 — 채널 볼륨·팬·EQ 조합을 그대로 담습니다.
 * 슬롯이 비어 있으면 [ChargeSettings.mixerPresets] 에서 null 로 표현됩니다.
 */
data class MixerPreset(
    val volume: Float,
    val pan: Float,
    val eqPreset: String
)

data class SoundPreset(
    val id: String,
    @StringRes val nameRes: Int,
    @StringRes val descriptionRes: Int,
    val iconName: String,
    /** 목록에서 보여 주는 실제 합성 사운드의 대략적인 길이 */
    val previewDurationMs: Int = 2_000,
    /** 사용자가 빠르게 분위기를 파악할 수 있는 짧은 태그 */
    @StringRes val moodRes: Int? = null,
    /** 재생하지 않아도 성격을 보여 주는 정규화 파형 막대 */
    val waveform: List<Float> = listOf(0.35f, 0.7f, 0.48f, 0.85f, 0.42f, 0.65f)
)

data class ChargeSettings(
    val isServiceEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    /** 충전 중 은은한 앰비언트 패드를 계속 재생 */
    val ambientSoundEnabled: Boolean = false,
    /** 충전 앰비언트 볼륨. 0.05 ~ 1.0 */
    val ambientSoundVolume: Float = 0.32f,
    /** 충전 시작/목표 도달을 음성(TTS)으로 안내 */
    val voiceAnnounceEnabled: Boolean = false,
    /** TTS 발화 속도 (0.5 ~ 1.5). */
    val voiceRate: Float = 0.95f,
    /** TTS 음높이 (0.5 ~ 2.0). 보이스 스튜디오에서 조절합니다. */
    val voicePitch: Float = 1.0f,
    /** 충전 사운드 재생 속도 (0.5 ~ 1.5). 사운드 스튜디오에서 조절합니다. */
    val soundRate: Float = 1.0f,
    /** 충전 사운드 음높이 (0.5 ~ 2.0). 사운드 스튜디오에서 조절합니다. */
    val soundPitch: Float = 1.0f,
    /** 진동 패턴 id ("classic", "gentle", "strong", "pulse", "double"). 햅틱 스튜디오. */
    val hapticPattern: String = "classic",
    /** 진동 강도 배율 (0.3 ~ 1.5). 햅틱 스튜디오에서 조절합니다. */
    val hapticIntensity: Float = 1.0f,
    /**
     * 시네마 스튜디오 — 애니메이션/비디오 위 색조 프리셋.
     * "none" 이면 오버레이가 없어 기본 화면과 완전히 같습니다.
     */
    val cinemaTint: String = "none",
    /** 색조 강도 (0 ~ 1). */
    val cinemaTintStrength: Float = 0.45f,
    /** 비네트 강도 (0 ~ 1.5). 1.0 이 기본값과 같습니다. */
    val cinemaVignette: Float = 1.0f,
    /** 필름 그레인 세기 (0 ~ 1). 0 이면 없습니다. */
    val cinemaGrain: Float = 0f,
    /** 빛 번짐(bloom) 세기 (0 ~ 1). 0 이면 없습니다. */
    val cinemaBloom: Float = 0f,
    /**
     * 모션 스튜디오 — 충전 애니메이션 전체의 속도 배율 (0.5 ~ 2.0).
     * 1.0 이 기본값이라 프로에 잠겨 있을 때 기존과 같습니다.
     */
    val motionSpeed: Float = 1.0f,
    /** TTS 문구 템플릿. (%), (t), (d)는 발화 직전에 실제 값으로 바뀝니다. */
    val voiceStartTemplate: String = "충전을 시작합니다. 현재 배터리는 (%)퍼센트입니다.",
    val voiceTargetTemplate: String = "배터리가 (%)퍼센트입니다. 오늘은 (d)입니다.",
    /** 50/80/100% 를 지날 때 짧은 톤으로 알림 (충전 알람과 별개) */
    val levelTonesEnabled: Boolean = false,
    /** 충전할 때마다 프리셋을 무작위로 재생 */
    val shuffleSoundsEnabled: Boolean = false,
    val volume: Float = 0.85f,
    val soundMode: SoundMode = SoundMode.PRESET,
    val presetSoundId: String = "cyber_chime",
    /** 채널별 볼륨 (0.0 ~ 1.0). 프리셋, 앰비언트, 알림 각각 독립적 조절 */
    val channelVolume: Float = 0.85f,
    /** 스테레오 팬(-1.0 ~ 1.0, -1:left, 0:center, 1:right). MediaPlayer setVolume 균형 조정 */
    val pan: Float = 0f,
    /** EQ 프리셋. "flat", "bass_boost", "treble_boost", "vocal_boost" 중 하나 */
    val eqPreset: String = "flat",
    /** 내 믹서 프리셋 슬롯 5개 (null = 빈 슬롯). 볼륨·팬·EQ 조합을 저장합니다. */
    val mixerPresets: List<MixerPreset?> = List(5) { null },
    /**
     * 현재 적용 중인 믹서 프리셋 슬롯 (-1 = 직접 조정한 상태).
     * 위젯의 프리셋 스위치 버튼이 이 값 다음 슬롯으로 넘어갑니다.
     */
    val activeMixerSlot: Int = -1,

    // ── 충전 방식별 믹서 규칙 ──
    /**
     * 충전기(AC/USB/무선)를 꽂으면 지정한 믹서 프리셋을 자동 적용합니다.
     * 사무실·차량처럼 상황이 정해지는 사용자를 위한 규칙입니다.
     */
    val plugAutoMixEnabled: Boolean = false,
    /** 충전 방식별로 적용할 믹서 슬롯 (-1 = 규칙 없음) */
    val acMixSlot: Int = -1,
    val usbMixSlot: Int = -1,
    val wirelessMixSlot: Int = -1,

    // ── 리뷰 유도 ──
    /** 끝까지 완료된 충전 세션 수. [REVIEW_PROMPT_MIN_SESSIONS] 회가 되면 평가를 요청합니다. */
    val completedChargeSessions: Int = 0,
    /** 사용자가 평가 요청을 "아니요"로 영구히 닫았는지 */
    val reviewPromptDismissed: Boolean = false,
    val customSoundName: String? = null,
    val customSoundPath: String? = null,
    val vibrationEnabled: Boolean = true,
    val animationEnabled: Boolean = true,
    val animationMode: AnimationMode = AnimationMode.BUILTIN_LIGHTNING,
    val customVideoName: String? = null,
    val customVideoPath: String? = null,
    val videoDurationSeconds: Int = 5, // 3, 5, 10, 15, 30, -1 (전체 재생), 0 (터치할 때까지)
    val videoLoop: Boolean = true,
    val playOnDisconnect: Boolean = false,
    // ── 프리미엄 / 수익화 ──
    /** 보상형 광고로 해제된 프리미엄 콘텐츠 ID 집합 (사운드 + 애니메이션 혼용) */
    val unlockedPremiumIds: Set<String> = emptySet(),
    /** 광고 시청 진행도. key = 프리미엄 ID, value = 지금까지 본 광고 횟수 */
    val rewardProgress: Map<String, Int> = emptyMap(),
    /** 광고가 숨겨질 때까지의 epoch millis. 0이면 비활성 */
    val adFreeUntil: Long = 0L,
    /** 광고 없는 시간을 위해 현재 선택한 플랜과 누적 보상 시청 횟수 */
    val adFreePendingMinutes: Int = 0,
    val adFreeRewardProgress: Int = 0,
    /** 사용자가 "다른 앱 위에 표시" 권한을 부여했는지 (캐시, 실제값은 설정 화면에서 재확인) */
    val overlayPermissionGranted: Boolean = false,
    /** 사용자가 권한 안내를 이미 확인했는지 */
    val overlayPromptSeen: Boolean = false,
    /** 사용자 맞춤 고빈도 설정 (프리미엄 콘텐츠 용량 해제 후 활성화) */
    val premiumUnlocked: Boolean = false,

    // ── 관리자 선물 / 공지 ──
    /**
     * 관리자 선물 종류. "" = 없음, "adfree" = 기간제 광고 없는 시간,
     * "permanent" = 영구(광고 없음 + 프리미엄). 선물 회수는 ""로 돌아옵니다.
     * [adminGiftAt] 은 서버의 지급 시각(ACK용)으로, 회수 후에도 남아
     * 같은 선물을 반복 적용하지 않게 합니다.
     */
    val adminGiftKind: String = "",
    /** 기간제 선물의 만료 시각 (permanent 는 0) */
    val adminGiftUntil: Long = 0L,
    /** 서버가 기록한 지급/회수 시각 */
    val adminGiftAt: Long = 0L,
    /** 선물 소개 팝업을 띄운 시각 — 같으면 이미 본 것 */
    val adminGiftIntroAt: Long = 0L,
    // ── 관리자 공지 ──
    val adminNoticeId: String = "",
    val adminNoticeText: String = "",
    /** 확인한 공지 id — 다르면 팝업을 띄웁니다 */
    val adminNoticeSeenId: String = "",

    /** 온보딩(권한 안내 + 자동실행 토글)을 완료했는지 */
    val onboardingDone: Boolean = false,
    /** 충전기 연결 시 애니메이션을 자동으로 시작할지 */
    val autoStartAnimation: Boolean = true,
    /**
     * 광고 시청으로 지급된 무료 잠금 해제 크레딧.
     * 커스텀 오디오/영상 적용 후 보상형 광고를 시청하면 1개씩 쌓입니다.
     * [PremiumCatalog.ADS_REQUIRED_PER_UNLOCK] 회 대신 이 크레딧으로 잠금을 열 수 있습니다.
     */
    val freeUnlockCredits: Int = 0,

    // ── 충전 알람 ──
    /** 설정된 충전율에 도달하면 알람을 울립니다 */
    val alarmEnabled: Boolean = false,
    /**
     * 알람을 울릴 충전율 목록 (오름차순, 10~100).
     *
     * 예: [50, 80, 100] → 50·80·100% 에서 각각 울립니다.
     * 단일 값으로 시작하는 사용자에게는 목록 크기가 1입니다.
     */
    val alarmTargets: List<Int> = listOf(80),
    /**
     * 알람을 울릴 충전율 (10~100).
     * @deprecated 다중 알람으로 대체되었습니다. [alarmTargets] 를 사용하세요.
     *   이 값은 기존 사용자를 위한 마이그레이션 용도로만 남겨둡니다.
     */
    val alarmTargetPercent: Int = 80,
    /**
     * 이번 충전 세션에서 이미 울린 알람 임계값 집합.
     * 한 번 울린 임계값은 전원을 뽑을 때까지 다시 울리지 않습니다.
     */
    val firedAlarmTargets: Set<Int> = emptySet(),
    /**
     * 알람이 울린 뒤 사용자가 스누즈한 시각 (epoch millis). 0이면 스누즈 없음.
     * 이 시각 전까지는 어떤 임계값도 새로 발화시키지 않습니다.
     */
    val snoozeUntilMillis: Long = 0L,
    /** 스누즈 시 추가되는 시간(분) */
    val alarmSnoozeMinutes: Int = 10,
    /** 알람에 사운드를 함께 재생할지 (off면 진동 + 알림만) */
    val alarmWithSound: Boolean = true,
    /** 목표 충전율 도달 루틴. 각 동작은 독립적으로 선택할 수 있습니다. */
    val completionRoutineSound: Boolean = true,
    val completionRoutineTts: Boolean = true,
    val completionRoutineVibration: Boolean = true,
    val completionRoutineAnimation: Boolean = false,
    val completionRoutineNotification: Boolean = true,

    // ── 충전 중단 알림 (배터리 수명 보호) ──
    /**
     * 설정한 충전율에 도달하면 "이제 충분합니다" 알림을 보냅니다.
     *
     * 리튬 배터리는 100%까지 계속 충전할 필요가 없습니다. 80%에서 끊으면
     * 수명이 눈에 띄게 늘어나기 때문에, 앱을 여쭤봐 대신 알려드립니다.
     */
    val chargeLimitEnabled: Boolean = false,
    /** 충전을 멈추라고 알릴 충전율 (50~95) */
    val chargeLimitPercent: Int = 80,
    /** 이번 충전 세션에서 충전 중단 알림을 이미 보냈는지 */
    val chargeLimitNotifiedThisSession: Boolean = false,

    // ── 배터리 경고 ──
    /** 배터리가 설정 온도를 넘으면 경고 알림을 보냅니다 */
    val tempAlertEnabled: Boolean = false,
    /** 경고 온도 (℃) */
    val tempAlertThresholdC: Float = 45f,
    /** 배터리 건강이 좋지 않을 때 경고합니다 */
    val healthAlertEnabled: Boolean = true,

    // ── 잠금 화면 ──
    /** 잠금 화면에서도 충전 애니메이션을 재생합니다 */
    val showOnLockScreen: Boolean = true,
    /** 충전기 연결 시 화면 가장자리에 네온 빛이 잠깐 번지는 효과 */
    val edgeGlowEnabled: Boolean = true,
    /** 충전 중에는 엣지 라이팅을 은은하게 계속 표시합니다 */
    val edgeGlowPersistent: Boolean = true,
    /** 엣지 라이팅 전체 밝기(불투명도). 0.15 ~ 1.0 */
    val edgeGlowOpacity: Float = 0.9f,
    /** 그라데이션이 한 바퀴 도는 시간(ms). 1500 ~ 15000 */
    val edgeGlowSweepMs: Int = 5_500,
    /** 잔량에 따라 색을 자동으로 바꿀지 여부 (false 면 사용자 지정 색 사용) */
    val edgeGlowAutoColor: Boolean = true,
    /** 사용자 지정 그라데이션 시작 색 (ARGB) */
    val edgeGlowColorStart: Long = 0xFF22D3EEL,
    /** 사용자 지정 그라데이션 중간 색 (ARGB) */
    val edgeGlowColorMid: Long = 0xFF4ADE80L,
    /** 사용자 지정 그라데이션 끝 색 (ARGB) */
    val edgeGlowColorEnd: Long = 0xFFFBBF24L,
    /** 잔량만큼 테두리를 채우는 게이지 모드 */
    val edgeGlowGauge: Boolean = false,
    /** 밝기가 천천히 오르내리는 숨쉬기 효과 */
    val edgeGlowBreathing: Boolean = true,
    /** 회전하는 빛에 혜성 꼬리를 붙임 */
    val edgeGlowComet: Boolean = true,
    /** 모서리에서 짧게 터지는 불꽃 */
    val edgeGlowSparks: Boolean = true,
    /** 충전 시작 시 상단에 뜨는 다이나믹 아일랜드 알약 */
    val edgeGlowPill: Boolean = true,
    /** 화면 아래에서 잔량만큼 차오르는 물결 게이지 */
    val edgeGlowLiquid: Boolean = true,

    // ── 충전 방식별 사운드 ──
    /** AC / USB / 무선에 각각 다른 프리셋 사운드를 지정합니다 */
    val plugSpecificSounds: Boolean = false,
    val acPresetId: String = "cyber_chime",
    val usbPresetId: String = "lightning_spark",
    val wirelessPresetId: String = "gentle_ding",

    // ── 저전력 · 급방전 경고 ──
    /** 낮은 배터리(기본 20% 이하) 경고 */
    val lowBatteryAlertEnabled: Boolean = true,
    val lowBatteryThreshold: Int = 20,
    /** 비충전 중 급격한 배터리 감소 감지 */
    val rapidDischargeAlertEnabled: Boolean = true,
    /** 급방전으로 판단하는 시간 창(분) */
    val rapidDischargeWindowMinutes: Int = 30,
    /** 해당 시간 동안 이 % 이상 떨어지면 급방전으로 판단 */
    val rapidDischargeDropPercent: Int = 10,

    // ── 조용한 시간 ──
    /** 지정한 시간대에는 충전 사운드를 재생하지 않습니다 (알림·진동은 유지) */
    val quietHoursEnabled: Boolean = false,
    /** 시작 시각 (0~1439 분, 0=00:00) */
    val quietStartMinute: Int = 1320,
    /** 종료 시각 (0~1439 분, 1440=24:00) */
    val quietEndMinute: Int = 420,
    /** 강조색 프리셋 키 (com.example.ui.theme.AccentPalette.keyOf 참조) */
    val accentKey: String = "cyan",
    /** 사용자가 직접 고른 강조색(ARGB). accentKey 가 custom 일 때 사용합니다. */
    val customAccentArgb: Long = 0xFF00E5FF,

    // ── 접근성 ──
    /**
     * 앱 전체 글자 크기 배율 (0.85 ~ 1.5).
     *
     * 시스템 폰트 크기 설정과 별개로, 앱 안에서만 적용됩니다.
     * 1.0 이 기본값입니다.
     */
    val fontScale: Float = 1.0f,

    // ── 커스텀 미디어 구간 선택 (자르기) ──
    /**
     * 커스텀 오디오 재생 시작 지점 (밀리초).
     *
     * 파일 자체를 잘라 저장하지 않습니다. 재생할 때 이 지점부터 건너뛰기만 합니다.
     * 재인코딩 없이 모든 포맷에서 동작하고, 저장 공간도 쓰지 않습니다.
     */
    val customSoundStartMs: Long = 0L,
    /** 커스텀 오디오 재생 끝 지점(밀리초). 0 이면 파일 끝까지 재생 */
    val customSoundEndMs: Long = 0L,
    /** 커스텀 영상 재생 시작 지점 (밀리초) */
    val customVideoStartMs: Long = 0L,
    /** 커스텀 영상 재생 끝 지점 (밀리초). 0 이면 파일 끝까지 재생 */
    val customVideoEndMs: Long = 0L,

    // ── 커스텀 알림음 ──
    /** 충전 완료 시 재생할 커스텀 사운드 경로 (null이면 기본 사운드) */
    val chargeCompleteSoundPath: String? = null,
    /** 저전력 경고 시 재생할 커스텀 사운드 경로 */
    val lowBatterySoundPath: String? = null,
    /** 온도 경고 시 재생할 커스텀 사운드 경로 */
    val temperatureSoundPath: String? = null,

    // ── 커스텀 위젯 스킨 ──
    /** 위젯 배경색 (ARGB). null이면 기본 테마 사용 */
    val widgetBackgroundColor: Long? = null,
    /** 위젯 텍스트색 (ARGB). null이면 기본 테마 사용 */
    val widgetTextColor: Long? = null,
    /** 위젯 스킨 스타일: "default", "minimal", "glass", "neon" */
    val widgetSkinStyle: String = "default",
    /** 위젯·충전 HUD의 링 굵기 배율 */
    val ringThickness: Float = 1f,
    /** 링 끝 모양: round / square */
    val ringCapStyle: String = "round",
    /** 충전 중 링 안쪽 발광 */
    val ringGlowEnabled: Boolean = true,

    // ── Material 3 ──
    /**
     * 기기 월피퍼(Material You)에서 색을 가져옵니다.
     *
     * 켜면 브랜드 색이 사라지고 안드로이드 색이 됩니다. 앱 정체성을 유지하려면
     * 꺼 두는 게 기본값입니다. Android 12 미만에서는 자동으로 무시됩니다.
     */
    val dynamicColor: Boolean = false,
    /**
     * 표면 역할 색을 단계적으로 분리해 대비를 올립니다.
     * 작은 글씨가 많거나 밝은 야외에서 쓰는 경우에 도움이 됩니다.
     */
    val highContrast: Boolean = false,
    /**
     * 라이트 모드.
     *
     * 기본값은 다크입니다 — 앱 전체가 네온 다크 디자인이라 이미지·리뷰
     * 스크린샷도 여기에 맞춰져 있습니다. 켜면 배경·카드·글자가 밝은 계열로
     * 바뀝니다 (com.example.ui.theme.applyNeutralPalette 참조).
     */
    val lightTheme: Boolean = false,

    /**
     * 순수 검정(AMOLED) 모드 — 다크 모드에서만 적용됩니다.
     *
     * 배경·표면을 순수 검정(#000000)으로 내려 AMOLED 화면에서
     * 픽셀이 꺼져 배터리를 절약하고, 블랙 의존 화면이 더 깊어 보입니다.
     * 라이트 모드가 켜져 있으면 무시됩니다.
     */
    val pureBlack: Boolean = false
) {

    /**
     * 영상 재생 시간 라벨.
     * 컴포저블 밖에서 호출될 수 있어 Context를 직접 받습니다.
     */
    fun durationLabel(context: Context): String = when (videoDurationSeconds) {
        -1 -> context.getString(R.string.duration_label_full)
        0 -> context.getString(R.string.duration_label_touch)
        else -> context.getString(R.string.duration_label_seconds, videoDurationSeconds)
    }

    /**
     * 프리미엄 항목이 열려 있는지.
     *
     * ## 왜 선물 스냅샷을 그대로 쓰지 않나
     * 관리자 선물은 지급 시점의 ID 목록을 [unlockedPremiumIds] 에 복사해 둡니다.
     * 그대로 두면 다음 배치의 프로 기능이 추가돼도 선물이 이미 지급된 기기에서는
     * **열리지 않고**, 관리자가 매번 재지급해야 하는 실수가 생깁니다.
     *
     * 그래서 선물이 살아 있는 동안([adminGiftKind] 가 남아 있을 때)에는 지급
     * 시점 목록이 아니라 **현재** 카탈로그 기준으로 판정합니다. 회수되면
     * [SettingsRepository.applyAdminGift] 가 [adminGiftKind] 를 비우므로
     * 사용자가 광고로 직접 푼 항목만 남습니다.
     */
    fun isUnlocked(premiumId: String): Boolean {
        if (premiumId in unlockedPremiumIds) return true
        return when (adminGiftKind) {
            "permanent", "premium", "trial" -> premiumId in PremiumCatalog.allPremiumIds()
            "pro" -> premiumId in PremiumCatalog.allProFeatureIds()
            else -> false
        }
    }

    /** 해당 프리미엄 항목을 해제하려면 앞으로 몇 번 더 광고를 봐야 하는지. 0이면 이미 해제됨. */
    fun remainingAdsToUnlock(premiumId: String): Int {
        // isUnlocked() 를 통과하면 선물로 이미 열린 것이므로 광고가 남지 않습니다.
        if (isUnlocked(premiumId)) return 0
        val seen = rewardProgress[premiumId] ?: 0
        val required = com.example.data.PremiumCatalog.ADS_REQUIRED_PER_UNLOCK
        return (required - seen - freeUnlockCredits).coerceAtLeast(0)
    }

    fun adFreeRemainingMinutes(nowMillis: Long): Int {
        if (adFreeUntil <= nowMillis) return 0
        return ((adFreeUntil - nowMillis) / 60_000L).toInt()
    }

    /**
     * 사운드 스튜디오 튜닝 — 프로 기능이 잠겨 있으면 항상 기본값(1.0)을
     * 돌려줍니다. 광고를 거부해도 충전 사운드는 원래대로 재생됩니다.
     */
    fun studioSpeed(): Float =
        if (isUnlocked(com.example.data.PremiumCatalog.SOUND_STUDIO_ID)) soundRate else 1.0f

    /** 사운드 스튜디오 음높이 — 잠겨 있을 때는 기본값(1.0). */
    fun studioPitch(): Float =
        if (isUnlocked(com.example.data.PremiumCatalog.SOUND_STUDIO_ID)) soundPitch else 1.0f

    /** 햅틱 스튜디오 진동 패턴 — 잠겨 있을 때는 기본 패턴(classic). */
    fun studioHapticPattern(): String =
        if (isUnlocked(com.example.data.PremiumCatalog.HAPTIC_STUDIO_ID)) {
            hapticPattern
        } else {
            com.example.haptics.HapticStudio.DEFAULT_PATTERN_ID
        }

    /** 햅틱 스튜디오 진동 강도 — 잠겨 있을 때는 기본값(1.0). */
    fun studioHapticIntensity(): Float =
        if (isUnlocked(com.example.data.PremiumCatalog.HAPTIC_STUDIO_ID)) hapticIntensity else 1.0f

    /**
     * 시네마 스튜디오 색조 — 잠겨 있을 때는 "none". 오버레이가 없으므로
     * 화면은 기본 상태 그대로입니다.
     */
    fun studioCinemaTint(): String =
        if (isUnlocked(com.example.data.PremiumCatalog.CINEMA_STUDIO_ID)) cinemaTint else "none"

    /** 시네마 스튜디오 색조 강도 — 잠겨 있을 때는 0. */
    fun studioCinemaTintStrength(): Float =
        if (isUnlocked(com.example.data.PremiumCatalog.CINEMA_STUDIO_ID)) {
            cinemaTintStrength.coerceIn(0f, 1f)
        } else {
            0f
        }

    /**
     * 시네마 스튜디오 비네트 — 잠겨 있을 때는 1.0 (앱 기본 비네트).
     * 프로 해제 여부와 무관하게 HUD 글자가 읽히는 기본값은 항상 보장됩니다.
     */
    fun studioCinemaVignette(): Float =
        if (isUnlocked(com.example.data.PremiumCatalog.CINEMA_STUDIO_ID)) {
            cinemaVignette.coerceIn(0f, 1.5f)
        } else {
            1.0f
        }

    /** 시네마 스튜디오 필름 그레인 — 잠겨 있을 때는 0. */
    fun studioCinemaGrain(): Float =
        if (isUnlocked(com.example.data.PremiumCatalog.CINEMA_STUDIO_ID)) cinemaGrain.coerceIn(0f, 1f) else 0f

    /** 시네마 스튜디오 빛 번짐 — 잠겨 있을 때는 0. */
    fun studioCinemaBloom(): Float =
        if (isUnlocked(com.example.data.PremiumCatalog.CINEMA_STUDIO_ID)) cinemaBloom.coerceIn(0f, 1f) else 0f

    /**
     * 모션 스튜디오 속도 배율 — 잠겨 있을 때는 1.0 (기존 속도).
     * 애니메이션 전체의 지속시간을 이 값으로 나누지 곱하므로,
     * 1.0 은 어디서도 기존 화면과 다른 점이 없습니다.
     */
    fun studioMotionSpeed(): Float =
        if (isUnlocked(com.example.data.PremiumCatalog.MOTION_STUDIO_ID)) {
            motionSpeed.coerceIn(0.5f, 2.0f)
        } else {
            1.0f
        }

    /** 현재 시각이 조용한 시간대에 해당하는지 */
    fun isQuietHourNow(nowMinuteOfDay: Int): Boolean {
        if (!quietHoursEnabled) return false
        return if (quietStartMinute <= quietEndMinute) {
            nowMinuteOfDay in quietStartMinute until quietEndMinute
        } else {
            // 자정을 넘어가는 범위 (예: 22:00 ~ 07:00)
            nowMinuteOfDay >= quietStartMinute || nowMinuteOfDay < quietEndMinute
        }
    }

    /** 충전 방식에 지정된 믹서 슬롯. 규칙이 꺼져 있거나 미지정이면 -1. */
    fun plugMixSlot(plug: com.example.battery.PlugType): Int {
        if (!plugAutoMixEnabled) return -1
        return when (plug) {
            com.example.battery.PlugType.AC -> acMixSlot
            com.example.battery.PlugType.USB -> usbMixSlot
            com.example.battery.PlugType.WIRELESS -> wirelessMixSlot
            com.example.battery.PlugType.NONE -> -1
        }
    }

    /** 평가 요청에 필요한 완료 세션 수. */
    companion object {
        const val REVIEW_PROMPT_MIN_SESSIONS = 3
    }
}
