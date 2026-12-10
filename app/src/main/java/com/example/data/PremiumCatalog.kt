package com.example.data

import androidx.annotation.StringRes
import com.example.R

/**
 * 보상형 광고로 해제되는 프리미엄 콘텐츠 카탈로그.
 *
 * ## 저작권 정책 (중요)
 * 이 카탈로그의 모든 항목은 **절차적으로 생성**됩니다 (오디오는 PCM 파형 합성,
 * 애니메이션은 실시간 렌더링). 외부 파일이나 라이선스 불명의 에셋을 사용하지 않습니다.
 *
 * 서버 배포를 원한다면 [PremiumSound.remoteUrl] / [PremiumAnimation.remoteUrl]에
 * **직접 제작했거나 상업적 이용이 허가된** URL만 채워야 합니다.
 * 유튜브 등 타 플랫폼에서 다운받은 콘텐츠를 재배포하면 Google Play intellectual
 * property 정책 위반으로 앱과 광고 계정이 함께 정지됩니다.
 *
 * ## 정책 준수
 * 보상형 광고는 사용자가 광고를 거부해도 앱의 기본 기능이 그대로 동작해야 합니다.
 * 프리미엄 콘텐츠는 "추가로 얻는 것"이지, 기본 프리셋을 잠그는 장치가 아닙니다.
 */
object PremiumCatalog {

    /** 해제에 필요한 보상형 광고 시청 횟수 */
    const val ADS_REQUIRED_PER_UNLOCK = 2

    /**
     * "보이스 스튜디오"(프로 기능)의 해제 ID.
     *
     * 카탈로그에 실리는 사운드/애니메이션은 아니지만, 해제 판정은
     * [ChargeSettings.isUnlocked] 로 하므로 같은 ID 규칙을 따릅니다.
     * 광고 2회 또는 관리자 선물(pro)로 열립니다.
     */
    const val VOICE_STUDIO_ID = "voice_studio"

    /**
     * "사운드 스튜디오"(프로 기능)의 해제 ID — 충전 사운드의 재생 속도·음높이
     * 튜닝입니다. 해제 규칙은 [VOICE_STUDIO_ID]와 동일합니다
     * (광고 2회 또는 관리자 선물 pro).
     */
    const val SOUND_STUDIO_ID = "sound_studio"

    /**
     * "햅틱 스튜디오"(프로 기능)의 해제 ID — 충전 알림 진동의 패턴·강도
     * 조절입니다. 해제 규칙은 [VOICE_STUDIO_ID]와 동일합니다.
     */
    const val HAPTIC_STUDIO_ID = "haptic_studio"

    /**
     * "시네마 스튜디오"(프로 기능)의 해제 ID — 충전 애니메이션과 커스텀 비디오
     * 위에 색조·비네트·그레인·빛 번짐을 얹는 시네마틱 그레이딩입니다.
     *
     * 잠겨 있을 때는 기존과 완전히 같은 화면이 나옵니다(오버레이 없음).
     */
    const val CINEMA_STUDIO_ID = "cinema_studio"

    /**
     * "주간 리포트"(프로 기능)의 해제 ID — 최근 7일 충전 기록을 요약본으로
     * 만들어 공유합니다. 기록은 기기에만 저장되므로 공유 시에도 전송되지 않습니다.
     */
    const val WEEKLY_REPORT_ID = "weekly_report"

    /**
     * "장면 스튜디오"(프로 기능)의 해제 ID — 지금의 설정을 이름 붙여 저장하고
     * 다시 부르는 커스텀 충전 장면입니다. 기본 장면 3종은 계속 무료입니다.
     */
    const val SCENE_STUDIO_ID = "scene_studio"

    /**
     * "모션 스튜디오"(프로 기능)의 해제 ID — 충전 애니메이션 전체의 속도를
     * 0.5×~2.0× 로 조절합니다. 배율 1.0 은 기존과 완전히 같습니다.
     */
    const val MOTION_STUDIO_ID = "motion_studio"

    /**
     * "충전 타임라인"(프로 기능)의 해제 ID — 최근 24시간/7일 동언 언제
     * 얼마나 충전했는지를 시간축 위에 그립니다. 기록은 기기에만 저장됩니다.
     */
    const val CHARGE_TIMELINE_ID = "charge_timeline"

    /**
     * "기록 내보내기"(프로 기능)의 해제 ID — 충전 기록을 CSV 파일로
     * 만들어 외부 앱으로 공유합니다. 설정 백업은 계속 무료입니다.
     */
    const val STATS_EXPORT_ID = "stats_export"

    /**
     * "충전 배지"(프로 기능)의 해제 ID — 충전 기록에서 조건을 채운 배지를
     * 모아 보는 갤러리입니다. 배지 판정은 기기에만 있는 기록으로 하므로
     * 달성 여부도 서버로 전송되지 않습니다.
     */
    const val CHARGE_BADGES_ID = "charge_badges"

    /**
     * "충전 진단"(프로 기능)의 해제 ID — 충전이 느린 이유, 배터리가 더운
     * 이유를 기록에서 찾아 실행할 수 있는 제안으로 바꿉니다.
     */
    const val CHARGE_DOCTOR_ID = "charge_doctor"

    /**
     * "기록 아카이브"(프로 기능)의 해제 ID — 충전 기록 보관 한도를
     * 1,000건으로 늘리고 타임라인에 30일 뷰를 엽니다.
     */
    const val HISTORY_ARCHIVE_ID = "history_archive"

    /** 광고 또는 관리자 선물로 열 수 있는 모든 프리미엄 ID */
    fun allPremiumIds(): Set<String> =
        sounds.map { it.id }.toSet() +
            animations.map { it.id }.toSet() +
            setOf(
                VOICE_STUDIO_ID, SOUND_STUDIO_ID, HAPTIC_STUDIO_ID,
                CINEMA_STUDIO_ID, WEEKLY_REPORT_ID, SCENE_STUDIO_ID,
                MOTION_STUDIO_ID, CHARGE_TIMELINE_ID, STATS_EXPORT_ID,
                CHARGE_BADGES_ID, CHARGE_DOCTOR_ID, HISTORY_ARCHIVE_ID
            )

    /** 관리자 선물(pro)이 여는 프로 기능 ID 모음 */
    fun allProFeatureIds(): Set<String> =
        setOf(
            VOICE_STUDIO_ID, SOUND_STUDIO_ID, HAPTIC_STUDIO_ID,
            CINEMA_STUDIO_ID, WEEKLY_REPORT_ID, SCENE_STUDIO_ID,
            MOTION_STUDIO_ID, CHARGE_TIMELINE_ID, STATS_EXPORT_ID,
            CHARGE_BADGES_ID, CHARGE_DOCTOR_ID, HISTORY_ARCHIVE_ID
        )

    /** 광고 없이 배너를 숨기는 시간별 보상형 광고 시청 횟수입니다. */
    val AD_FREE_DURATION_OPTIONS = listOf(
        AdFreePlan(minutes = 30, rewardsRequired = 2),
        AdFreePlan(minutes = 60, rewardsRequired = 3),
        AdFreePlan(minutes = 180, rewardsRequired = 5),
        AdFreePlan(minutes = 720, rewardsRequired = 8),
    )

    val DEFAULT_AD_FREE_PLAN: AdFreePlan = AD_FREE_DURATION_OPTIONS.first()

    val sounds: List<PremiumSound> = listOf(
        PremiumSound(
            id = "prm_synthwave",
            nameRes = R.string.prm_synthwave_name,
            descriptionRes = R.string.prm_synthwave_desc,
            iconName = "bolt",
            accentArgb = 0xFFFF6BA8,
            remoteUrl = null
        ),
        PremiumSound(
            id = "prm_chiptune",
            nameRes = R.string.prm_chiptune_name,
            descriptionRes = R.string.prm_chiptune_desc,
            iconName = "music",
            accentArgb = 0xFF4ADE80,
            remoteUrl = null
        ),
        PremiumSound(
            id = "prm_ambient",
            nameRes = R.string.prm_ambient_name,
            descriptionRes = R.string.prm_ambient_desc,
            iconName = "waves",
            accentArgb = 0xFF60A5FA,
            remoteUrl = null
        ),
        PremiumSound(
            id = "prm_brass",
            nameRes = R.string.prm_brass_name,
            descriptionRes = R.string.prm_brass_desc,
            iconName = "trumpet",
            accentArgb = 0xFFFBBF24,
            remoteUrl = null
        ),
        PremiumSound(
            id = "prm_rainbow",
            nameRes = R.string.prm_rainbow_name,
            descriptionRes = R.string.prm_rainbow_desc,
            iconName = "bell",
            accentArgb = 0xFFC084FC,
            remoteUrl = null
        ),
        PremiumSound(
            id = "prm_vaporwave",
            nameRes = R.string.prm_vaporwave_name,
            descriptionRes = R.string.prm_vaporwave_desc,
            iconName = "speed",
            accentArgb = 0xFF22D3EE,
            remoteUrl = null
        ),
        // ── 시즌 사운드 팩 ────────────────────────────────────────────────
        PremiumSound(
            id = "prm_spring",
            nameRes = R.string.prm_spring_name,
            descriptionRes = R.string.prm_spring_desc,
            iconName = "bell",
            accentArgb = 0xFFF9A8D4,
            remoteUrl = null
        ),
        PremiumSound(
            id = "prm_summer",
            nameRes = R.string.prm_summer_name,
            descriptionRes = R.string.prm_summer_desc,
            iconName = "waves",
            accentArgb = 0xFF38BDF8,
            remoteUrl = null
        ),
        PremiumSound(
            id = "prm_autumn",
            nameRes = R.string.prm_autumn_name,
            descriptionRes = R.string.prm_autumn_desc,
            iconName = "music",
            accentArgb = 0xFFF59E0B,
            remoteUrl = null
        ),
        PremiumSound(
            id = "prm_winter",
            nameRes = R.string.prm_winter_name,
            descriptionRes = R.string.prm_winter_desc,
            iconName = "bell",
            accentArgb = 0xFFA5B4FC,
            remoteUrl = null
        ),
        // ── 프리미엄 확장 팩 (절차 합성) ──────────────────────────────────
        PremiumSound(
            id = "prm_lofi",
            nameRes = R.string.prm_lofi_name,
            descriptionRes = R.string.prm_lofi_desc,
            iconName = "waves",
            accentArgb = 0xFFFFB37A,
            remoteUrl = null
        ),
        PremiumSound(
            id = "prm_orchestra",
            nameRes = R.string.prm_orchestra_name,
            descriptionRes = R.string.prm_orchestra_desc,
            iconName = "music",
            accentArgb = 0xFFFCD34D,
            remoteUrl = null
        ),
        PremiumSound(
            id = "prm_forest",
            nameRes = R.string.prm_forest_name,
            descriptionRes = R.string.prm_forest_desc,
            iconName = "bell",
            accentArgb = 0xFF6EE7B7,
            remoteUrl = null
        ),
        PremiumSound(
            id = "prm_cosmos",
            nameRes = R.string.prm_cosmos_name,
            descriptionRes = R.string.prm_cosmos_desc,
            iconName = "bolt",
            accentArgb = 0xFF818CF8,
            remoteUrl = null
        ),
        PremiumSound(
            id = "prm_techno",
            nameRes = R.string.prm_techno_name,
            descriptionRes = R.string.prm_techno_desc,
            iconName = "speed",
            accentArgb = 0xFFF472B6,
            remoteUrl = null
        ),
        PremiumSound(
            id = "prm_kalimba",
            nameRes = R.string.prm_kalimba_name,
            descriptionRes = R.string.prm_kalimba_desc,
            iconName = "bell",
            accentArgb = 0xFFFBBF24,
            remoteUrl = null
        ),
        PremiumSound(
            id = "prm_rain",
            nameRes = R.string.prm_rain_name,
            descriptionRes = R.string.prm_rain_desc,
            iconName = "waves",
            accentArgb = 0xFF38BDF8,
            remoteUrl = null
        ),
        PremiumSound(
            id = "prm_warp",
            nameRes = R.string.prm_warp_name,
            descriptionRes = R.string.prm_warp_desc,
            iconName = "bolt",
            accentArgb = 0xFFA78BFA,
            remoteUrl = null
        )
    )

    val animations: List<PremiumAnimation> = listOf(
        PremiumAnimation(
            id = "prm_anim_nebula",
            nameRes = R.string.mode_nebula_name,
            descriptionRes = R.string.mode_nebula_desc,
            accentArgb = 0xFFA78BFA,
            mode = AnimationMode.PREMIUM_NEBULA,
            remoteUrl = null
        ),
        PremiumAnimation(
            id = "prm_anim_matrix",
            nameRes = R.string.mode_matrix_name,
            descriptionRes = R.string.mode_matrix_desc,
            accentArgb = 0xFF4ADE80,
            mode = AnimationMode.PREMIUM_MATRIX,
            remoteUrl = null
        ),
        PremiumAnimation(
            id = "prm_anim_ocean",
            nameRes = R.string.mode_abyss_name,
            descriptionRes = R.string.mode_abyss_desc,
            accentArgb = 0xFF38BDF8,
            mode = AnimationMode.PREMIUM_ABYSS,
            remoteUrl = null
        ),
        PremiumAnimation(
            id = "prm_anim_prism",
            nameRes = R.string.mode_prism_name,
            descriptionRes = R.string.mode_prism_desc,
            accentArgb = 0xFFF472B6,
            mode = AnimationMode.PREMIUM_PRISM,
            remoteUrl = null
        ),
        PremiumAnimation(
            id = "prm_anim_fireworks",
            nameRes = R.string.mode_fireworks_name,
            descriptionRes = R.string.mode_fireworks_desc,
            accentArgb = 0xFFFB923C,
            mode = AnimationMode.PREMIUM_FIREWORKS,
            remoteUrl = null
        ),
        PremiumAnimation(
            id = "prm_anim_blackhole",
            nameRes = R.string.mode_blackhole_name,
            descriptionRes = R.string.mode_blackhole_desc,
            accentArgb = 0xFF818CF8,
            mode = AnimationMode.PREMIUM_BLACKHOLE,
            remoteUrl = null
        ),
        PremiumAnimation(
            id = "prm_anim_aurora",
            nameRes = R.string.mode_aurora_name,
            descriptionRes = R.string.mode_aurora_desc,
            accentArgb = 0xFF34D399,
            mode = AnimationMode.PREMIUM_AURORA,
            remoteUrl = null
        ),
        PremiumAnimation(
            id = "prm_anim_stardrift",
            nameRes = R.string.mode_stardrift_name,
            descriptionRes = R.string.mode_stardrift_desc,
            accentArgb = 0xFF93C5FD,
            mode = AnimationMode.PREMIUM_STARDRIFT,
            remoteUrl = null
        ),
        PremiumAnimation(
            id = "prm_anim_sakura",
            nameRes = R.string.mode_sakura_name,
            descriptionRes = R.string.mode_sakura_desc,
            accentArgb = 0xFFF9A8D4,
            mode = AnimationMode.PREMIUM_SAKURA,
            remoteUrl = null
        ),
        PremiumAnimation(
            id = "prm_anim_solar",
            nameRes = R.string.mode_solar_name,
            descriptionRes = R.string.mode_solar_desc,
            accentArgb = 0xFFFDBA74,
            mode = AnimationMode.PREMIUM_SOLAR,
            remoteUrl = null
        )
    )

    /** 사용자 데이터를 훼손하지 않으면서 안전하게 조회 */
    fun soundById(id: String): PremiumSound? = sounds.firstOrNull { it.id == id }
    fun animationById(id: String): PremiumAnimation? = animations.firstOrNull { it.id == id }

    fun isPremiumSoundId(id: String?): Boolean = id != null && sounds.any { it.id == id }
    fun isPremiumAnimationId(id: String?): Boolean = id != null && animations.any { it.id == id }

    /** 현재 잠금이 해제되었는지 판정 */
    fun isSoundUnlocked(id: String, unlocked: Set<String>): Boolean = id in unlocked
    fun isAnimationUnlocked(id: String, unlocked: Set<String>): Boolean = id in unlocked

    /**
     * 사람이 읽을 수 있는 이름 → SoundPreset 형태 변환.
     * 프리미엄 사운드는 [com.example.sound.SoundManager]가 합성 WAV를 생성합니다.
     */
    fun soundToPreset(sound: PremiumSound): SoundPreset =
        SoundPreset(sound.id, sound.nameRes, sound.descriptionRes, sound.iconName)
}

/** 광고 없는 시간 하나를 얻기 위한 보상형 광고 계획입니다. */
data class AdFreePlan(
    val minutes: Int,
    val rewardsRequired: Int,
)

data class PremiumSound(
    val id: String,
    @StringRes val nameRes: Int,
    @StringRes val descriptionRes: Int,
    val iconName: String,
    val accentArgb: Long,
    /** 합법적으로 라이선스한 원본 WAV URL (없으면 로컬 합성 사용) */
    val remoteUrl: String? = null
)

data class PremiumAnimation(
    val id: String,
    @StringRes val nameRes: Int,
    @StringRes val descriptionRes: Int,
    val accentArgb: Long,
    val mode: AnimationMode,
    /** 합법적으로 라이선스한 원본 MP4 URL (없으면 실시간 렌더링 사용) */
    val remoteUrl: String? = null
)
