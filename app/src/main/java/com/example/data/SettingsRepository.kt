package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.File
import java.io.FileOutputStream

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "charge_settings")

/** 충전 세션 상태 (경과 시간 · ETA 계산용) */
data class ChargingSession(
    val startedAt: Long = 0L,
    val startLevel: Int = 0,
    val lastLevel: Int = 0,
    val lastChangedAt: Long = 0L
)

data class AdFreeRewardResult(
    val completed: Boolean,
    val remainingRewards: Int,
)

class SettingsRepository(private val context: Context) {
    companion object {
        private const val TAG = "SettingsRepository"

        val KEY_SERVICE_ENABLED = booleanPreferencesKey("service_enabled")
        val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val KEY_VOICE_ANNOUNCE = booleanPreferencesKey("voice_announce_enabled")
        val KEY_VOICE_RATE = floatPreferencesKey("voice_rate")
        val KEY_VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val KEY_SOUND_RATE = floatPreferencesKey("sound_rate")
        val KEY_SOUND_PITCH = floatPreferencesKey("sound_pitch")
        val KEY_HAPTIC_PATTERN = stringPreferencesKey("haptic_pattern")
        val KEY_HAPTIC_INTENSITY = floatPreferencesKey("haptic_intensity")
        val KEY_CINEMA_TINT = stringPreferencesKey("cinema_tint")
        val KEY_CINEMA_TINT_STRENGTH = floatPreferencesKey("cinema_tint_strength")
        val KEY_CINEMA_VIGNETTE = floatPreferencesKey("cinema_vignette")
        val KEY_CINEMA_GRAIN = floatPreferencesKey("cinema_grain")
        val KEY_CINEMA_BLOOM = floatPreferencesKey("cinema_bloom")
        val KEY_MOTION_SPEED = floatPreferencesKey("motion_speed")
        val KEY_MY_SCENES = stringPreferencesKey("my_scenes")
        val KEY_VOICE_START_TEMPLATE = stringPreferencesKey("voice_start_template")
        val KEY_VOICE_TARGET_TEMPLATE = stringPreferencesKey("voice_target_template")
        val KEY_LEVEL_TONES = booleanPreferencesKey("level_tones_enabled")
        val KEY_SHUFFLE_SOUNDS = booleanPreferencesKey("shuffle_sounds_enabled")
        val KEY_VOLUME = floatPreferencesKey("volume")
        val KEY_SOUND_MODE = stringPreferencesKey("sound_mode")
        val KEY_PRESET_SOUND_ID = stringPreferencesKey("preset_sound_id")
        val KEY_CUSTOM_SOUND_NAME = stringPreferencesKey("custom_sound_name")
        val KEY_CUSTOM_SOUND_PATH = stringPreferencesKey("custom_sound_path")
        val KEY_VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")

        // ── 사운드 믹서 (채널 볼륨 · 팬 · EQ) ──
        val KEY_CHANNEL_VOLUME = floatPreferencesKey("channel_volume")
        val KEY_PAN = floatPreferencesKey("sound_pan")
        val KEY_EQ_PRESET = stringPreferencesKey("eq_preset")
        /**
         * 내 믹서 프리셋 5슬롯. ";" 로 슬롯을 나누고 슬롯 안은 "볼륨,팬,EQ" 형태입니다.
         * 빈 슬롯은 빈 문자열 — 예: "0.85,0.0,flat;;0.5,-0.2,bass_boost;;"
         */
        val KEY_MIXER_PRESETS = stringPreferencesKey("mixer_presets")
        /** 현재 적용 중인 믹서 슬롯 (-1 = 직접 조정) — 위젯 프리셋 스위치가 씁니다. */
        val KEY_ACTIVE_MIXER_SLOT = intPreferencesKey("active_mixer_slot")

        // ── 충전 방식별 믹서 규칙 ──
        val KEY_PLUG_AUTO_MIX = booleanPreferencesKey("plug_auto_mix_enabled")
        val KEY_AC_MIX_SLOT = intPreferencesKey("ac_mix_slot")
        val KEY_USB_MIX_SLOT = intPreferencesKey("usb_mix_slot")
        val KEY_WIRELESS_MIX_SLOT = intPreferencesKey("wireless_mix_slot")

        // ── 리뷰 유도 ──
        val KEY_COMPLETED_SESSIONS = intPreferencesKey("completed_charge_sessions")
        val KEY_REVIEW_DISMISSED = booleanPreferencesKey("review_prompt_dismissed")

        // ── 커스텀 알림음 ──
        val KEY_CHARGE_COMPLETE_SOUND = stringPreferencesKey("charge_complete_sound_path")
        val KEY_LOW_BATTERY_SOUND = stringPreferencesKey("low_battery_sound_path")
        val KEY_TEMPERATURE_SOUND = stringPreferencesKey("temperature_sound_path")

        // ── 커스텀 위젯 스킨 ──
        val KEY_WIDGET_BG_COLOR = longPreferencesKey("widget_bg_color")
        val KEY_WIDGET_TEXT_COLOR = longPreferencesKey("widget_text_color")
        val KEY_WIDGET_SKIN_STYLE = stringPreferencesKey("widget_skin_style")
        val KEY_RING_THICKNESS = floatPreferencesKey("ring_thickness")
        val KEY_RING_CAP_STYLE = stringPreferencesKey("ring_cap_style")
        val KEY_RING_GLOW = booleanPreferencesKey("ring_glow_enabled")

        val KEY_ANIMATION_ENABLED = booleanPreferencesKey("animation_enabled")
        val KEY_ANIMATION_MODE = stringPreferencesKey("animation_mode")
        val KEY_CUSTOM_VIDEO_NAME = stringPreferencesKey("custom_video_name")
        val KEY_CUSTOM_VIDEO_PATH = stringPreferencesKey("custom_video_path")
        val KEY_VIDEO_DURATION = intPreferencesKey("video_duration")
        val KEY_VIDEO_LOOP = booleanPreferencesKey("video_loop")
        val KEY_PLAY_ON_DISCONNECT = booleanPreferencesKey("play_on_disconnect")

        val KEY_UNLOCKED_PREMIUM = stringSetPreferencesKey("unlocked_premium")
        /**
         * 관리자 선물이 해제해 준 ID 목록.
         *
         * 선물이 준 것과 사용자가광고로 푼 것을 구분해 두지 않으면,
         * 선물 회수(revoked) 시 사용자가 직접 해제한 항목까지 함께잠깁니다.
         */
        val KEY_ADMIN_GRANTED_PREMIUM = stringSetPreferencesKey("admin_granted_premium")
        val KEY_REWARD_PROGRESS = stringPreferencesKey("reward_progress")
        val KEY_AD_FREE_UNTIL = longPreferencesKey("ad_free_until")
        val KEY_AD_FREE_PENDING_MINUTES = intPreferencesKey("ad_free_pending_minutes")
        val KEY_AD_FREE_REWARD_PROGRESS = intPreferencesKey("ad_free_reward_progress")
        val KEY_OVERLAY_GRANTED = booleanPreferencesKey("overlay_granted")
        val KEY_OVERLAY_PROMPT_SEEN = booleanPreferencesKey("overlay_prompt_seen")
        val KEY_PREMIUM_UNLOCKED = booleanPreferencesKey("premium_unlocked")

        // ── 관리자 선물 / 공지 / 기기 등록 ──
        val KEY_DEVICE_ID = stringPreferencesKey("device_id")
        val KEY_ADMIN_GIFT_KIND = stringPreferencesKey("admin_gift_kind")
        val KEY_ADMIN_GIFT_UNTIL = longPreferencesKey("admin_gift_until")
        val KEY_ADMIN_GIFT_AT = longPreferencesKey("admin_gift_at")
        val KEY_ADMIN_GIFT_INTRO_AT = longPreferencesKey("admin_gift_intro_at")
        val KEY_ADMIN_NOTICE_ID = stringPreferencesKey("admin_notice_id")
        val KEY_ADMIN_NOTICE_TEXT = stringPreferencesKey("admin_notice_text")
        val KEY_ADMIN_NOTICE_SEEN_ID = stringPreferencesKey("admin_notice_seen_id")
        val KEY_FREE_UNLOCK_CREDITS = intPreferencesKey("free_unlock_credits")

    // ── 충전 알람 ──
    val KEY_ALARM_ENABLED = booleanPreferencesKey("alarm_enabled")
    val KEY_ALARM_TARGET = intPreferencesKey("alarm_target_percent")
    val KEY_ALARM_FIRED = booleanPreferencesKey("alarm_fired_session")
    val KEY_ALARM_WITH_SOUND = booleanPreferencesKey("alarm_with_sound")
    val KEY_ROUTINE_SOUND = booleanPreferencesKey("completion_routine_sound")
    val KEY_ROUTINE_TTS = booleanPreferencesKey("completion_routine_tts")
    val KEY_ROUTINE_VIBRATION = booleanPreferencesKey("completion_routine_vibration")
    val KEY_ROUTINE_ANIMATION = booleanPreferencesKey("completion_routine_animation")
    val KEY_ROUTINE_NOTIFICATION = booleanPreferencesKey("completion_routine_notification")

    // ── 배터리 경고 ──
    val KEY_TEMP_ALERT_ENABLED = booleanPreferencesKey("temp_alert_enabled")
    val KEY_TEMP_ALERT_THRESHOLD = floatPreferencesKey("temp_alert_threshold")
    val KEY_HEALTH_ALERT_ENABLED = booleanPreferencesKey("health_alert_enabled")

    // ── 잠금 화면 ──
    val KEY_SHOW_ON_LOCK_SCREEN = booleanPreferencesKey("show_on_lock_screen")
    val KEY_EDGE_GLOW = booleanPreferencesKey("edge_glow_enabled")
    val KEY_EDGE_GLOW_PERSISTENT = booleanPreferencesKey("edge_glow_persistent")
    val KEY_EDGE_GLOW_OPACITY = floatPreferencesKey("edge_glow_opacity")
    val KEY_EDGE_GLOW_SWEEP_MS = intPreferencesKey("edge_glow_sweep_ms")
    val KEY_EDGE_GLOW_AUTO_COLOR = booleanPreferencesKey("edge_glow_auto_color")
    val KEY_EDGE_GLOW_COLOR_START = longPreferencesKey("edge_glow_color_start")
    val KEY_EDGE_GLOW_COLOR_MID = longPreferencesKey("edge_glow_color_mid")
    val KEY_EDGE_GLOW_COLOR_END = longPreferencesKey("edge_glow_color_end")
    val KEY_EDGE_GLOW_GAUGE = booleanPreferencesKey("edge_glow_gauge")
    val KEY_EDGE_GLOW_BREATHING = booleanPreferencesKey("edge_glow_breathing")
    val KEY_EDGE_GLOW_COMET = booleanPreferencesKey("edge_glow_comet")
    val KEY_EDGE_GLOW_SPARKS = booleanPreferencesKey("edge_glow_sparks")
    val KEY_EDGE_GLOW_PILL = booleanPreferencesKey("edge_glow_pill")
    val KEY_EDGE_GLOW_LIQUID = booleanPreferencesKey("edge_glow_liquid")
    val KEY_AMBIENT_SOUND = booleanPreferencesKey("ambient_sound_enabled")
    val KEY_AMBIENT_VOLUME = floatPreferencesKey("ambient_sound_volume")

    // ── 충전 방식별 사운드 ──
    val KEY_PLUG_SPECIFIC = booleanPreferencesKey("plug_specific_sounds")
    val KEY_AC_PRESET = stringPreferencesKey("ac_preset_id")
    val KEY_USB_PRESET = stringPreferencesKey("usb_preset_id")
    val KEY_WIRELESS_PRESET = stringPreferencesKey("wireless_preset_id")

    // ── 저전력 · 급방전 ──
    val KEY_LOW_BATTERY_ALERT = booleanPreferencesKey("low_battery_alert")
    val KEY_LOW_BATTERY_THRESHOLD = intPreferencesKey("low_battery_threshold")
    val KEY_RAPID_DISCHARGE_ALERT = booleanPreferencesKey("rapid_discharge_alert")
    val KEY_RAPID_WINDOW_MIN = intPreferencesKey("rapid_window_min")
    val KEY_RAPID_DROP_PERCENT = intPreferencesKey("rapid_drop_percent")

    // ── 조용한 시간 ──
    val KEY_QUIET_ENABLED = booleanPreferencesKey("quiet_enabled")
    val KEY_QUIET_START = intPreferencesKey("quiet_start_minute")
    val KEY_QUIET_END = intPreferencesKey("quiet_end_minute")
    val KEY_ACCENT = stringPreferencesKey("accent_key")
    val KEY_CUSTOM_ACCENT_ARGB = longPreferencesKey("custom_accent_argb")

    // ── 충전 세션 추적 (ETA) ──
    val KEY_SESSION_STARTED_AT = longPreferencesKey("session_started_at")
    val KEY_SESSION_START_LEVEL = intPreferencesKey("session_start_level")
    val KEY_SESSION_LAST_LEVEL = intPreferencesKey("session_last_level")
    val KEY_SESSION_LAST_CHANGED_AT = longPreferencesKey("session_last_changed_at")
    val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    val KEY_AUTO_START = booleanPreferencesKey("auto_start")

    // ── 다중 알람 ──
    val KEY_ALARM_TARGETS = stringPreferencesKey("alarm_targets_csv")
    val KEY_FIRED_TARGETS = stringPreferencesKey("fired_alarm_targets_csv")
    val KEY_SNOOZE_UNTIL = longPreferencesKey("snooze_until")
    val KEY_ALARM_SNOOZE_MIN = intPreferencesKey("alarm_snooze_minutes")

    // ── 충전 중단 알림 ──
    val KEY_CHARGE_LIMIT_ENABLED = booleanPreferencesKey("charge_limit_enabled")
    val KEY_CHARGE_LIMIT_PERCENT = intPreferencesKey("charge_limit_percent")
    val KEY_CHARGE_LIMIT_NOTIFIED = booleanPreferencesKey("charge_limit_notified")

    // ── 접근성 ──
    val KEY_FONT_SCALE = floatPreferencesKey("font_scale")

    // ── Material 3 ──
    val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
    val KEY_HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
    val KEY_LIGHT_THEME = booleanPreferencesKey("light_theme")
    val KEY_PURE_BLACK = booleanPreferencesKey("pure_black")

    // ── 커스텀 미디어 구간 선택 ──
    val KEY_SOUND_START_MS = longPreferencesKey("sound_start_ms")
    val KEY_SOUND_END_MS = longPreferencesKey("sound_end_ms")
    val KEY_VIDEO_START_MS = longPreferencesKey("video_start_ms")
    val KEY_VIDEO_END_MS = longPreferencesKey("video_end_ms")

    // ── 충전 기록 (통계) ──
    val KEY_CHARGE_HISTORY = stringPreferencesKey("charge_history_json")

    /** 내 믹서 프리셋 슬롯 수 (UI 와 저장소가 공유) */
    const val MIXER_PRESET_SLOTS = 5

    /** 저장을 허용하는 EQ 프리셋 이름 — SoundManager.EQ_PRESETS 와 동일해야 합니다. */
    private val MIXER_EQ_PRESETS = setOf("flat", "bass_boost", "treble_boost", "vocal_boost")
    }

    /**
     * IntSet 직렬화 — "50,80,100" 형태.
     *
     * 빈 값은 빈 문자열이 됩니다. DataStore 에 빈 문자열을 쓰는 것은
     * 키가 "없음"인 상태와 구분하기 위해 필요합니다(마이그레이션 판단용).
     */
    private fun encodeIntSet(values: Set<Int>): String =
        values.sorted().joinToString(",")

    private fun decodeIntSet(raw: String?): Set<Int> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
    }

    /** List<Int> 직렬화. 범위를 벗어나는 값과 빈 리스트는 걸러냅니다. */
    private fun encodeIntList(values: List<Int>): String =
        values.distinct().sorted().joinToString(",")

    private fun decodeIntList(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 10..100 }
            .distinct()
            .sorted()
    }

    /** "id:count,id:count" 형태의 직렬화 */
    private fun encodeProgress(map: Map<String, Int>): String =
        map.entries.joinToString(",") { "${it.key}:${it.value}" }

    /**
     * 내 믹서 프리셋 5슬롯 직렬화 — "볼륨,팬,EQ" 를 ";" 로 나눠 저장합니다.
     * 빈 슬롯은 빈 조각이므로 슬롯 인덱스가 그대로 유지됩니다.
     */
    internal fun encodeMixerPresets(slots: List<MixerPreset?>): String =
        List(MIXER_PRESET_SLOTS) { i ->
            slots.getOrNull(i)?.let { "${it.volume},${it.pan},${it.eqPreset}" } ?: ""
        }.joinToString(";")

    /** 잘못된 값이 저장돼도 슬롯 5개를 항상 돌려주어 UI 가 크래시하지 않게 합니다. */
    internal fun decodeMixerPresets(raw: String?): List<MixerPreset?> {
        val parts = (raw ?: "").split(";")
        return List(MIXER_PRESET_SLOTS) { i ->
            val slot = parts.getOrNull(i).orEmpty()
            if (slot.isBlank()) return@List null
            val bits = slot.split(",")
            val volume = bits.getOrNull(0)?.toFloatOrNull() ?: return@List null
            val pan = bits.getOrNull(1)?.toFloatOrNull() ?: return@List null
            val eq = bits.getOrNull(2) ?: return@List null
            if (eq !in MIXER_EQ_PRESETS) return@List null
            MixerPreset(
                volume = volume.coerceIn(0f, 1f),
                pan = pan.coerceIn(-1f, 1f),
                eqPreset = eq
            )
        }
    }

    private fun decodeProgress(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(",").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size != 2) return@mapNotNull null
            val count = parts[1].toIntOrNull() ?: return@mapNotNull null
            parts[0] to count
        }.toMap()
    }

    val settingsFlow: Flow<ChargeSettings> = context.dataStore.data.map { prefs ->
        val soundModeStr = prefs[KEY_SOUND_MODE] ?: SoundMode.PRESET.name
        val soundMode = try {
            SoundMode.valueOf(soundModeStr)
        } catch (e: Exception) {
            SoundMode.PRESET
        }

        val animModeStr = prefs[KEY_ANIMATION_MODE] ?: AnimationMode.BUILTIN_LIGHTNING.name
        val animMode = try {
            AnimationMode.valueOf(animModeStr)
        } catch (e: Exception) {
            AnimationMode.BUILTIN_LIGHTNING
        }

        // 단일 임계값 → 다중 임계값 마이그레이션.
        // KEY_ALARM_TARGETS 키 자체가 없을 때만 이전 단일 값을 목록으로 승격합니다.
        // 한 번 마이그레이션되면 목록이 단일값의 유일한 원천이 됩니다.
        val legacyTarget = (prefs[KEY_ALARM_TARGET] ?: 80).coerceIn(10, 100)
        val alarmTargets = if (prefs.contains(KEY_ALARM_TARGETS)) {
            decodeIntList(prefs[KEY_ALARM_TARGETS]).ifEmpty { listOf(legacyTarget) }
        } else {
            listOf(legacyTarget)
        }
        // 이전 KEY_ALARM_FIRED(불리언)가 참이면 현재 목록의 모든 임계값을 발화된 것으로 봅니다.
        // 한 개뿐인 알람에서 마이그레이션하므로 정확한 동작입니다.
        val legacyFired = prefs[KEY_ALARM_FIRED] ?: false
        val firedTargets = decodeIntSet(prefs[KEY_FIRED_TARGETS])
            .let { if (prefs.contains(KEY_FIRED_TARGETS)) it else if (legacyFired) alarmTargets.toSet() else emptySet() }

        ChargeSettings(
            isServiceEnabled = prefs[KEY_SERVICE_ENABLED] ?: true,
            soundEnabled = prefs[KEY_SOUND_ENABLED] ?: true,
            voiceAnnounceEnabled = prefs[KEY_VOICE_ANNOUNCE] ?: false,
            voiceRate = (prefs[KEY_VOICE_RATE] ?: 0.95f).coerceIn(0.5f, 1.5f),
            voicePitch = (prefs[KEY_VOICE_PITCH] ?: 1.0f).coerceIn(0.5f, 2.0f),
            soundRate = (prefs[KEY_SOUND_RATE] ?: 1.0f).coerceIn(0.5f, 1.5f),
            soundPitch = (prefs[KEY_SOUND_PITCH] ?: 1.0f).coerceIn(0.5f, 2.0f),
            hapticPattern = prefs[KEY_HAPTIC_PATTERN] ?: com.example.haptics.HapticStudio.DEFAULT_PATTERN_ID,
            hapticIntensity = (prefs[KEY_HAPTIC_INTENSITY] ?: 1.0f).coerceIn(0.3f, 1.5f),
            cinemaTint = prefs[KEY_CINEMA_TINT] ?: "none",
            cinemaTintStrength = (prefs[KEY_CINEMA_TINT_STRENGTH] ?: 0.45f).coerceIn(0f, 1f),
            cinemaVignette = (prefs[KEY_CINEMA_VIGNETTE] ?: 1.0f).coerceIn(0f, 1.5f),
            cinemaGrain = (prefs[KEY_CINEMA_GRAIN] ?: 0f).coerceIn(0f, 1f),
            cinemaBloom = (prefs[KEY_CINEMA_BLOOM] ?: 0f).coerceIn(0f, 1f),
            motionSpeed = (prefs[KEY_MOTION_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            voiceStartTemplate = prefs[KEY_VOICE_START_TEMPLATE] ?: "충전을 시작합니다. 현재 배터리는 (%)퍼센트입니다.",
            voiceTargetTemplate = prefs[KEY_VOICE_TARGET_TEMPLATE] ?: "배터리가 (%)퍼센트입니다. 오늘은 (d)입니다.",
            levelTonesEnabled = prefs[KEY_LEVEL_TONES] ?: false,
            shuffleSoundsEnabled = prefs[KEY_SHUFFLE_SOUNDS] ?: false,
            volume = prefs[KEY_VOLUME] ?: 0.85f,
            soundMode = soundMode,
            presetSoundId = prefs[KEY_PRESET_SOUND_ID] ?: "cyber_chime",
            customSoundName = prefs[KEY_CUSTOM_SOUND_NAME],
            customSoundPath = prefs[KEY_CUSTOM_SOUND_PATH],
            vibrationEnabled = prefs[KEY_VIBRATION_ENABLED] ?: true,
            animationEnabled = prefs[KEY_ANIMATION_ENABLED] ?: true,
            animationMode = animMode,
            customVideoName = prefs[KEY_CUSTOM_VIDEO_NAME],
            customVideoPath = prefs[KEY_CUSTOM_VIDEO_PATH],
            videoDurationSeconds = prefs[KEY_VIDEO_DURATION] ?: 5,
            videoLoop = prefs[KEY_VIDEO_LOOP] ?: true,
            playOnDisconnect = prefs[KEY_PLAY_ON_DISCONNECT] ?: false,
            unlockedPremiumIds = prefs[KEY_UNLOCKED_PREMIUM] ?: emptySet(),
            rewardProgress = decodeProgress(prefs[KEY_REWARD_PROGRESS]),
            adFreeUntil = prefs[KEY_AD_FREE_UNTIL] ?: 0L,
            adFreePendingMinutes = prefs[KEY_AD_FREE_PENDING_MINUTES] ?: 0,
            adFreeRewardProgress = prefs[KEY_AD_FREE_REWARD_PROGRESS] ?: 0,
            overlayPermissionGranted = prefs[KEY_OVERLAY_GRANTED] ?: false,
            overlayPromptSeen = prefs[KEY_OVERLAY_PROMPT_SEEN] ?: false,
            premiumUnlocked = prefs[KEY_PREMIUM_UNLOCKED] ?: false,
            adminGiftKind = prefs[KEY_ADMIN_GIFT_KIND] ?: "",
            adminGiftUntil = prefs[KEY_ADMIN_GIFT_UNTIL] ?: 0L,
            adminGiftAt = prefs[KEY_ADMIN_GIFT_AT] ?: 0L,
            adminGiftIntroAt = prefs[KEY_ADMIN_GIFT_INTRO_AT] ?: 0L,
            adminNoticeId = prefs[KEY_ADMIN_NOTICE_ID] ?: "",
            adminNoticeText = prefs[KEY_ADMIN_NOTICE_TEXT] ?: "",
            adminNoticeSeenId = prefs[KEY_ADMIN_NOTICE_SEEN_ID] ?: "",
            onboardingDone = prefs[KEY_ONBOARDING_DONE] ?: false,
            autoStartAnimation = prefs[KEY_AUTO_START] ?: true,
            freeUnlockCredits = prefs[KEY_FREE_UNLOCK_CREDITS] ?: 0,
            alarmEnabled = prefs[KEY_ALARM_ENABLED] ?: false,
            alarmTargetPercent = alarmTargets.last(),
            alarmTargets = alarmTargets,
            firedAlarmTargets = firedTargets,
            snoozeUntilMillis = prefs[KEY_SNOOZE_UNTIL] ?: 0L,
            alarmSnoozeMinutes = (prefs[KEY_ALARM_SNOOZE_MIN] ?: 10).coerceIn(1, 60),
            alarmWithSound = prefs[KEY_ALARM_WITH_SOUND] ?: true,
            completionRoutineSound = prefs[KEY_ROUTINE_SOUND] ?: (prefs[KEY_ALARM_WITH_SOUND] ?: true),
            completionRoutineTts = prefs[KEY_ROUTINE_TTS] ?: true,
            completionRoutineVibration = prefs[KEY_ROUTINE_VIBRATION] ?: true,
            completionRoutineAnimation = prefs[KEY_ROUTINE_ANIMATION] ?: false,
            completionRoutineNotification = prefs[KEY_ROUTINE_NOTIFICATION] ?: true,
            chargeLimitEnabled = prefs[KEY_CHARGE_LIMIT_ENABLED] ?: false,
            chargeLimitPercent = (prefs[KEY_CHARGE_LIMIT_PERCENT] ?: 80).coerceIn(50, 95),
            chargeLimitNotifiedThisSession = prefs[KEY_CHARGE_LIMIT_NOTIFIED] ?: false,
            tempAlertEnabled = prefs[KEY_TEMP_ALERT_ENABLED] ?: false,
            tempAlertThresholdC = prefs[KEY_TEMP_ALERT_THRESHOLD] ?: 45f,
            healthAlertEnabled = prefs[KEY_HEALTH_ALERT_ENABLED] ?: true,
            showOnLockScreen = prefs[KEY_SHOW_ON_LOCK_SCREEN] ?: true,
            edgeGlowEnabled = prefs[KEY_EDGE_GLOW] ?: true,
            edgeGlowPersistent = prefs[KEY_EDGE_GLOW_PERSISTENT] ?: true,
            edgeGlowOpacity = (prefs[KEY_EDGE_GLOW_OPACITY] ?: 0.9f).coerceIn(0.15f, 1f),
            edgeGlowSweepMs = (prefs[KEY_EDGE_GLOW_SWEEP_MS] ?: 5_500).coerceIn(1_500, 15_000),
            edgeGlowAutoColor = prefs[KEY_EDGE_GLOW_AUTO_COLOR] ?: true,
            edgeGlowColorStart = prefs[KEY_EDGE_GLOW_COLOR_START] ?: 0xFF22D3EEL,
            edgeGlowColorMid = prefs[KEY_EDGE_GLOW_COLOR_MID] ?: 0xFF4ADE80L,
            edgeGlowColorEnd = prefs[KEY_EDGE_GLOW_COLOR_END] ?: 0xFFFBBF24L,
            edgeGlowGauge = prefs[KEY_EDGE_GLOW_GAUGE] ?: false,
            edgeGlowBreathing = prefs[KEY_EDGE_GLOW_BREATHING] ?: true,
            edgeGlowComet = prefs[KEY_EDGE_GLOW_COMET] ?: true,
            edgeGlowSparks = prefs[KEY_EDGE_GLOW_SPARKS] ?: true,
            edgeGlowPill = prefs[KEY_EDGE_GLOW_PILL] ?: true,
            edgeGlowLiquid = prefs[KEY_EDGE_GLOW_LIQUID] ?: true,
            ambientSoundEnabled = prefs[KEY_AMBIENT_SOUND] ?: false,
            ambientSoundVolume = (prefs[KEY_AMBIENT_VOLUME] ?: 0.32f).coerceIn(0.05f, 1f),
            plugSpecificSounds = prefs[KEY_PLUG_SPECIFIC] ?: false,
            acPresetId = prefs[KEY_AC_PRESET] ?: "cyber_chime",
            usbPresetId = prefs[KEY_USB_PRESET] ?: "lightning_spark",
            wirelessPresetId = prefs[KEY_WIRELESS_PRESET] ?: "gentle_ding",
            lowBatteryAlertEnabled = prefs[KEY_LOW_BATTERY_ALERT] ?: true,
            lowBatteryThreshold = (prefs[KEY_LOW_BATTERY_THRESHOLD] ?: 20).coerceIn(5, 50),
            rapidDischargeAlertEnabled = prefs[KEY_RAPID_DISCHARGE_ALERT] ?: true,
            rapidDischargeWindowMinutes = (prefs[KEY_RAPID_WINDOW_MIN] ?: 30).coerceIn(5, 180),
            rapidDischargeDropPercent = (prefs[KEY_RAPID_DROP_PERCENT] ?: 10).coerceIn(3, 40),
            quietHoursEnabled = prefs[KEY_QUIET_ENABLED] ?: false,
            quietStartMinute = (prefs[KEY_QUIET_START] ?: 1320).coerceIn(0, 1440),
            quietEndMinute = (prefs[KEY_QUIET_END] ?: 420).coerceIn(0, 1440),
            accentKey = prefs[KEY_ACCENT] ?: "cyan",
            customAccentArgb = prefs[KEY_CUSTOM_ACCENT_ARGB] ?: 0xFF00E5FF,
            fontScale = (prefs[KEY_FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.5f),
            dynamicColor = prefs[KEY_DYNAMIC_COLOR] ?: false,
            highContrast = prefs[KEY_HIGH_CONTRAST] ?: false,
            lightTheme = prefs[KEY_LIGHT_THEME] ?: false,
            pureBlack = prefs[KEY_PURE_BLACK] ?: false,
            customSoundStartMs = prefs[KEY_SOUND_START_MS] ?: 0L,
            customSoundEndMs = prefs[KEY_SOUND_END_MS] ?: 0L,
            customVideoStartMs = prefs[KEY_VIDEO_START_MS] ?: 0L,
            customVideoEndMs = prefs[KEY_VIDEO_END_MS] ?: 0L,
            channelVolume = (prefs[KEY_CHANNEL_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            pan = (prefs[KEY_PAN] ?: 0f).coerceIn(-1f, 1f),
            eqPreset = prefs[KEY_EQ_PRESET] ?: "flat",
            mixerPresets = decodeMixerPresets(prefs[KEY_MIXER_PRESETS]),
            activeMixerSlot = (prefs[KEY_ACTIVE_MIXER_SLOT] ?: -1).coerceIn(-1, MIXER_PRESET_SLOTS - 1),
            plugAutoMixEnabled = prefs[KEY_PLUG_AUTO_MIX] ?: false,
            acMixSlot = (prefs[KEY_AC_MIX_SLOT] ?: -1).coerceIn(-1, MIXER_PRESET_SLOTS - 1),
            usbMixSlot = (prefs[KEY_USB_MIX_SLOT] ?: -1).coerceIn(-1, MIXER_PRESET_SLOTS - 1),
            wirelessMixSlot = (prefs[KEY_WIRELESS_MIX_SLOT] ?: -1).coerceIn(-1, MIXER_PRESET_SLOTS - 1),
            completedChargeSessions = (prefs[KEY_COMPLETED_SESSIONS] ?: 0).coerceAtLeast(0),
            reviewPromptDismissed = prefs[KEY_REVIEW_DISMISSED] ?: false,
            chargeCompleteSoundPath = prefs[KEY_CHARGE_COMPLETE_SOUND],
            lowBatterySoundPath = prefs[KEY_LOW_BATTERY_SOUND],
            temperatureSoundPath = prefs[KEY_TEMPERATURE_SOUND],
            widgetBackgroundColor = prefs[KEY_WIDGET_BG_COLOR],
            widgetTextColor = prefs[KEY_WIDGET_TEXT_COLOR],
            widgetSkinStyle = prefs[KEY_WIDGET_SKIN_STYLE] ?: "default",
            ringThickness = (prefs[KEY_RING_THICKNESS] ?: 1f).coerceIn(0.55f, 1.8f),
            ringCapStyle = prefs[KEY_RING_CAP_STYLE] ?: "round",
            ringGlowEnabled = prefs[KEY_RING_GLOW] ?: true
        )
    }

    suspend fun readSession(): ChargingSession = context.dataStore.data.first().let { prefs ->
        ChargingSession(
            startedAt = prefs[KEY_SESSION_STARTED_AT] ?: 0L,
            startLevel = prefs[KEY_SESSION_START_LEVEL] ?: 0,
            lastLevel = prefs[KEY_SESSION_LAST_LEVEL] ?: 0,
            lastChangedAt = prefs[KEY_SESSION_LAST_CHANGED_AT] ?: 0L
        )
    }

    suspend fun writeSession(session: ChargingSession) {
        context.dataStore.edit {
            it[KEY_SESSION_STARTED_AT] = session.startedAt
            it[KEY_SESSION_START_LEVEL] = session.startLevel
            it[KEY_SESSION_LAST_LEVEL] = session.lastLevel
            it[KEY_SESSION_LAST_CHANGED_AT] = session.lastChangedAt
        }
    }

    // ── 충전 방식별 사운드 ──

    suspend fun setPlugSpecificSounds(enabled: Boolean) {
        context.dataStore.edit { it[KEY_PLUG_SPECIFIC] = enabled }
    }

    suspend fun setPlugPreset(plugType: com.example.battery.PlugType, presetId: String) {
        context.dataStore.edit {
            when (plugType) {
                com.example.battery.PlugType.AC -> it[KEY_AC_PRESET] = presetId
                com.example.battery.PlugType.USB -> it[KEY_USB_PRESET] = presetId
                com.example.battery.PlugType.WIRELESS -> it[KEY_WIRELESS_PRESET] = presetId
                com.example.battery.PlugType.NONE -> Unit
            }
        }
    }

    // ── 저전력 · 급방전 ──

    suspend fun setLowBatteryAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_LOW_BATTERY_ALERT] = enabled }
    }

    suspend fun setLowBatteryThreshold(percent: Int) {
        context.dataStore.edit { it[KEY_LOW_BATTERY_THRESHOLD] = percent }
    }

    suspend fun setRapidDischargeAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_RAPID_DISCHARGE_ALERT] = enabled }
    }

    suspend fun setRapidDischargeWindow(minutes: Int) {
        context.dataStore.edit { it[KEY_RAPID_WINDOW_MIN] = minutes }
    }

    suspend fun setRapidDischargeDrop(percent: Int) {
        context.dataStore.edit { it[KEY_RAPID_DROP_PERCENT] = percent }
    }

    // ── 조용한 시간 ──

    suspend fun setAccentKey(key: String) {
        context.dataStore.edit { it[KEY_ACCENT] = key }
    }

    /** 직접 선택한 색을 저장하고 즉시 커스텀 팔레트를 활성화합니다. */
    suspend fun setCustomAccentArgb(argb: Long) {
        context.dataStore.edit {
            it[KEY_CUSTOM_ACCENT_ARGB] = argb
            it[KEY_ACCENT] = "custom"
            // 직접 색을 고른 의도가 월페이퍼 팔레트보다 우선합니다.
            it[KEY_DYNAMIC_COLOR] = false
        }
    }

    suspend fun setQuietHoursEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_QUIET_ENABLED] = enabled }
    }

    suspend fun setQuietHours(startMinute: Int, endMinute: Int) {
        context.dataStore.edit {
            it[KEY_QUIET_START] = startMinute.coerceIn(0, 1440)
            it[KEY_QUIET_END] = endMinute.coerceIn(0, 1440)
        }
    }

    suspend fun setServiceEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SERVICE_ENABLED] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SOUND_ENABLED] = enabled }
    }

    suspend fun setVolume(volume: Float) {
        context.dataStore.edit { it[KEY_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setSoundMode(mode: SoundMode) {
        context.dataStore.edit { it[KEY_SOUND_MODE] = mode.name }
    }

    suspend fun setPresetSoundId(id: String) {
        context.dataStore.edit {
            it[KEY_PRESET_SOUND_ID] = id
            it[KEY_SOUND_MODE] = SoundMode.PRESET.name
        }
    }

    // ── 사운드 믹서 ──

    /** 값을 직접 만지면 "프리셋 적용 중" 표시(활성 슬롯)를 지웁니다. */
    private suspend fun MutablePreferences.clearActiveMixerSlot() {
        this[KEY_ACTIVE_MIXER_SLOT] = -1
    }

    suspend fun setChannelVolume(volume: Float) {
        context.dataStore.edit {
            it[KEY_CHANNEL_VOLUME] = volume.coerceIn(0f, 1f)
            it.clearActiveMixerSlot()
        }
    }

    suspend fun setPan(pan: Float) {
        context.dataStore.edit {
            it[KEY_PAN] = pan.coerceIn(-1f, 1f)
            it.clearActiveMixerSlot()
        }
    }

    suspend fun setEqPreset(eqPreset: String) {
        context.dataStore.edit {
            it[KEY_EQ_PRESET] = eqPreset
            it.clearActiveMixerSlot()
        }
    }

    /**
     * 믹서 프리셋을 슬롯에 저장합니다. 슬롯이 범위를 벗어나면 아무것도 하지 않습니다.
     * 빈 슬롯이 아닌 곳에 덮어써도 됩니다(재저장).
     */
    suspend fun saveMixerPreset(slot: Int, preset: MixerPreset) {
        if (slot !in 0 until MIXER_PRESET_SLOTS) return
        context.dataStore.edit { prefs ->
            val slots = decodeMixerPresets(prefs[KEY_MIXER_PRESETS]).toMutableList()
            slots[slot] = preset
            prefs[KEY_MIXER_PRESETS] = encodeMixerPresets(slots)
        }
    }

    /** 믹서 프리셋 슬롯 개수 — UI와 저장소가 같은 값을 씁니다. */
    suspend fun clearMixerPreset(slot: Int) {
        if (slot !in 0 until MIXER_PRESET_SLOTS) return
        context.dataStore.edit { prefs ->
            val slots = decodeMixerPresets(prefs[KEY_MIXER_PRESETS]).toMutableList()
            slots[slot] = null
            prefs[KEY_MIXER_PRESETS] = encodeMixerPresets(slots)
        }
    }

    /**
     * 저장된 믹서 프리셋을 실제 설정(볼륨·팬·EQ)에 적용하고 활성 슬롯으로 기록합니다.
     * 슬롯이 비어 있거나 범위를 벗어나면 false.
     *
     * 위젯 프리셋 스위치와 충전 방식별 규칙이 같은 경로로 적용합니다.
     */
    suspend fun applyMixerPreset(slot: Int): Boolean {
        if (slot !in 0 until MIXER_PRESET_SLOTS) return false
        val preset = settingsFlow.first().mixerPresets.getOrNull(slot) ?: return false
        context.dataStore.edit {
            it[KEY_CHANNEL_VOLUME] = preset.volume
            it[KEY_PAN] = preset.pan
            it[KEY_EQ_PRESET] = preset.eqPreset
            it[KEY_ACTIVE_MIXER_SLOT] = slot
        }
        return true
    }

    // ─────────────────────── 충전 방식별 믹서 규칙 ───────────────────────

    suspend fun setPlugAutoMixEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_PLUG_AUTO_MIX] = enabled }
    }

    /** [slot] 은 -1(규칙 없음) ~ 4. */
    suspend fun setPlugMixSlot(plug: com.example.battery.PlugType, slot: Int) {
        val key = when (plug) {
            com.example.battery.PlugType.AC -> KEY_AC_MIX_SLOT
            com.example.battery.PlugType.USB -> KEY_USB_MIX_SLOT
            com.example.battery.PlugType.WIRELESS -> KEY_WIRELESS_MIX_SLOT
            com.example.battery.PlugType.NONE -> return
        }
        context.dataStore.edit { it[key] = slot.coerceIn(-1, MIXER_PRESET_SLOTS - 1) }
    }

    // ─────────────────────── 리뷰 유도 ───────────────────────

    /** 완료된 충전 세션 1건을 기록합니다. */
    suspend fun recordCompletedChargeSession() {
        context.dataStore.edit {
            it[KEY_COMPLETED_SESSIONS] = (it[KEY_COMPLETED_SESSIONS] ?: 0) + 1
        }
    }

    /** "나중에" — 카운트를 비워 평가 요청 조건이 다시 채워지면 한 번 더 묻습니다. */
    suspend fun postponeReviewPrompt() {
        context.dataStore.edit { it[KEY_COMPLETED_SESSIONS] = 0 }
    }

    /** "아니요" — 이번 설치에서는 더 이상 평가를 요청하지 않습니다. */
    suspend fun dismissReviewPrompt() {
        context.dataStore.edit { it[KEY_REVIEW_DISMISSED] = true }
    }

    // ── 커스텀 알림음 ──

    suspend fun setChargeCompleteSound(path: String?) {
        context.dataStore.edit {
            if (path == null) it.remove(KEY_CHARGE_COMPLETE_SOUND)
            else it[KEY_CHARGE_COMPLETE_SOUND] = path
        }
    }

    suspend fun setLowBatterySound(path: String?) {
        context.dataStore.edit {
            if (path == null) it.remove(KEY_LOW_BATTERY_SOUND)
            else it[KEY_LOW_BATTERY_SOUND] = path
        }
    }

    suspend fun setTemperatureSound(path: String?) {
        context.dataStore.edit {
            if (path == null) it.remove(KEY_TEMPERATURE_SOUND)
            else it[KEY_TEMPERATURE_SOUND] = path
        }
    }

    // ── 커스텀 위젯 스킨 ──

    suspend fun setWidgetBackgroundColor(color: Long?) {
        context.dataStore.edit {
            if (color == null) it.remove(KEY_WIDGET_BG_COLOR)
            else it[KEY_WIDGET_BG_COLOR] = color
        }
        com.example.widget.ChargingWidgetProvider.requestUpdate(context)
    }

    suspend fun setWidgetTextColor(color: Long?) {
        context.dataStore.edit {
            if (color == null) it.remove(KEY_WIDGET_TEXT_COLOR)
            else it[KEY_WIDGET_TEXT_COLOR] = color
        }
        com.example.widget.ChargingWidgetProvider.requestUpdate(context)
    }

    suspend fun setWidgetSkinStyle(style: String) {
        context.dataStore.edit { it[KEY_WIDGET_SKIN_STYLE] = style }
        com.example.widget.ChargingWidgetProvider.requestUpdate(context)
    }

    suspend fun setRingStyle(thickness: Float? = null, capStyle: String? = null, glow: Boolean? = null) {
        context.dataStore.edit {
            thickness?.let { value -> it[KEY_RING_THICKNESS] = value.coerceIn(0.55f, 1.8f) }
            capStyle?.let { value -> it[KEY_RING_CAP_STYLE] = if (value == "square") "square" else "round" }
            glow?.let { value -> it[KEY_RING_GLOW] = value }
        }
    }

    suspend fun applyScene(scene: ChargeScene) {
        context.dataStore.edit {
            it[KEY_ACCENT] = scene.accentKey
            it[KEY_PRESET_SOUND_ID] = scene.soundId
            it[KEY_SOUND_MODE] = SoundMode.PRESET.name
            it[KEY_ANIMATION_MODE] = scene.animation.name
            it[KEY_VOICE_START_TEMPLATE] = scene.voiceTemplate
            it[KEY_EDGE_GLOW_COLOR_START] = scene.glowStart
            it[KEY_EDGE_GLOW_COLOR_MID] = scene.glowMid
            it[KEY_EDGE_GLOW_COLOR_END] = scene.glowEnd
        }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_VIBRATION_ENABLED] = enabled }
    }

    suspend fun setVoiceAnnounceEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_VOICE_ANNOUNCE] = enabled }
    }

    suspend fun setVoiceRate(rate: Float) {
        context.dataStore.edit { it[KEY_VOICE_RATE] = rate.coerceIn(0.5f, 1.5f) }
    }

    /** 음높이를 저장합니다 (0.5 ~ 2.0) — 보이스 스튜디오에서 조절합니다. */
    suspend fun setVoicePitch(pitch: Float) {
        context.dataStore.edit { it[KEY_VOICE_PITCH] = pitch.coerceIn(0.5f, 2.0f) }
    }

    /** 충전 사운드 재생 속도를 저장합니다 (0.5 ~ 1.5) — 사운드 스튜디오. */
    suspend fun setSoundRate(rate: Float) {
        context.dataStore.edit { it[KEY_SOUND_RATE] = rate.coerceIn(0.5f, 1.5f) }
    }

    /** 충전 사운드 음높이를 저장합니다 (0.5 ~ 2.0) — 사운드 스튜디오. */
    suspend fun setSoundPitch(pitch: Float) {
        context.dataStore.edit { it[KEY_SOUND_PITCH] = pitch.coerceIn(0.5f, 2.0f) }
    }

    /** 진동 패턴을 저장합니다 — 햅틱 스튜디오. */
    suspend fun setHapticPattern(patternId: String) {
        context.dataStore.edit { it[KEY_HAPTIC_PATTERN] = patternId }
    }

    /** 진동 강도를 저장합니다 (0.3 ~ 1.5) — 햅틱 스튜디오. */
    suspend fun setHapticIntensity(intensity: Float) {
        context.dataStore.edit { it[KEY_HAPTIC_INTENSITY] = intensity.coerceIn(0.3f, 1.5f) }
    }

    // ── 시네마 스튜디오 ──────────────────────────────────────────
    // 값은 저장만 하고, 적용 여부는 ChargeSettings.studioCinema*() 가
    // 프로 해제 여부를 판정합니다. 잠겨 있으면 기본 화면으로 떨어집니다.

    suspend fun setCinemaTint(tint: String) {
        val allowed = setOf("none", "cyan", "amber", "violet", "green", "rose")
        context.dataStore.edit { it[KEY_CINEMA_TINT] = if (tint in allowed) tint else "none" }
    }

    suspend fun setCinemaTintStrength(strength: Float) {
        context.dataStore.edit { it[KEY_CINEMA_TINT_STRENGTH] = strength.coerceIn(0f, 1f) }
    }

    suspend fun setCinemaVignette(vignette: Float) {
        context.dataStore.edit { it[KEY_CINEMA_VIGNETTE] = vignette.coerceIn(0f, 1.5f) }
    }

    suspend fun setCinemaGrain(grain: Float) {
        context.dataStore.edit { it[KEY_CINEMA_GRAIN] = grain.coerceIn(0f, 1f) }
    }

    suspend fun setCinemaBloom(bloom: Float) {
        context.dataStore.edit { it[KEY_CINEMA_BLOOM] = bloom.coerceIn(0f, 1f) }
    }

    suspend fun setMotionSpeed(speed: Float) {
        context.dataStore.edit { it[KEY_MOTION_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setCompletionRoutine(sound: Boolean, tts: Boolean, vibration: Boolean, animation: Boolean, notification: Boolean) {
        context.dataStore.edit {
            it[KEY_ROUTINE_SOUND] = sound
            it[KEY_ROUTINE_TTS] = tts
            it[KEY_ROUTINE_VIBRATION] = vibration
            it[KEY_ROUTINE_ANIMATION] = animation
            it[KEY_ROUTINE_NOTIFICATION] = notification
        }
    }

    suspend fun setVoiceTemplates(start: String, target: String) {
        context.dataStore.edit {
            it[KEY_VOICE_START_TEMPLATE] = start.take(240)
            it[KEY_VOICE_TARGET_TEMPLATE] = target.take(240)
        }
    }

    suspend fun setLevelTonesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_LEVEL_TONES] = enabled }
    }

    suspend fun setShuffleSoundsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SHUFFLE_SOUNDS] = enabled }
    }

    suspend fun setAnimationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_ANIMATION_ENABLED] = enabled }
    }

    suspend fun setAnimationMode(mode: AnimationMode) {
        context.dataStore.edit { it[KEY_ANIMATION_MODE] = mode.name }
    }

    suspend fun setVideoDuration(seconds: Int) {
        context.dataStore.edit { it[KEY_VIDEO_DURATION] = seconds }
    }

    suspend fun setVideoLoop(loop: Boolean) {
        context.dataStore.edit { it[KEY_VIDEO_LOOP] = loop }
    }

    suspend fun setPlayOnDisconnect(enabled: Boolean) {
        context.dataStore.edit { it[KEY_PLAY_ON_DISCONNECT] = enabled }
    }

    suspend fun setUnlockedPremiumIds(ids: Set<String>) {
        context.dataStore.edit { it[KEY_UNLOCKED_PREMIUM] = ids }
    }

    suspend fun setRewardProgress(progress: Map<String, Int>) {
        context.dataStore.edit {
            if (progress.isEmpty()) it.remove(KEY_REWARD_PROGRESS)
            else it[KEY_REWARD_PROGRESS] = encodeProgress(progress)
        }
    }

    suspend fun setAdFreeUntil(epochMillis: Long) {
        context.dataStore.edit { it[KEY_AD_FREE_UNTIL] = epochMillis }
    }

    suspend fun setOverlayPermissionGranted(granted: Boolean) {
        context.dataStore.edit { it[KEY_OVERLAY_GRANTED] = granted }
    }

    suspend fun setOverlayPromptSeen(seen: Boolean) {
        context.dataStore.edit { it[KEY_OVERLAY_PROMPT_SEEN] = seen }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[KEY_ONBOARDING_DONE] = done }
    }

    suspend fun setAutoStartAnimation(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_START] = enabled }
    }

    suspend fun setPremiumUnlocked(unlocked: Boolean) {
        context.dataStore.edit { it[KEY_PREMIUM_UNLOCKED] = unlocked }
    }

    /**
     * 기기 등록용 UUID — 첫 호출에서 만들어 DataStore 에 보관합니다.
     * 앱 삭제 시 같이 사라지므로 재설치는 새 기기로 집계됩니다.
     */
    suspend fun getOrCreateDeviceId(): String {
        context.dataStore.data.first().let { prefs ->
            prefs[KEY_DEVICE_ID]?.let { return it }
        }
        val fresh = java.util.UUID.randomUUID().toString()
        context.dataStore.edit { it[KEY_DEVICE_ID] = fresh }
        return fresh
    }

    /**
     * 선물로프리미엄을 열어준 ID를 기록합니다.
     *
     * 해제 ID는 [KEY_UNLOCKED_PREMIUM] 에 넣고, 그중 어떤 것이 선물 때문인지
     * [KEY_ADMIN_GRANTED_PREMIUM] 에 따로 남깁니다 — 선물을 회수할 때
     * **선물이 준 것만** 되돌리고 사용자가광고로 푼 항목은 남기기 위함입니다.
     */
    private fun grantGiftPremium(prefs: MutablePreferences, ids: Set<String>) {
        if (ids.isEmpty()) return
        prefs[KEY_UNLOCKED_PREMIUM] = (prefs[KEY_UNLOCKED_PREMIUM] ?: emptySet()) + ids
        prefs[KEY_ADMIN_GRANTED_PREMIUM] =
            (prefs[KEY_ADMIN_GRANTED_PREMIUM] ?: emptySet()) + ids
    }

    /**
     * 관리자 선물을 적용합니다.
     *
     * - "adfree": 선물 만료까지 광고 없는 시간을 연장합니다 (기존 광고 보상
     *   [KEY_AD_FREE_UNTIL] 을 그대로 쓰므로 광고가 숨기는 모든 동작이 그대로
     *   동작합니다).
     * - "permanent": 광고 없는 시간 + 프리미엄을 영구 해금합니다.
     * - "premium": 프리미엄 콘텐츠만 해금합니다 (광고는 그대로 표시).
     * - "trial": [until] 동안 프리미엄을 해금합니다 (만료 시 자동 회수).
     * - "pro": 보이스 스튜디오(프로 기능)만 해금합니다 (기간 없음).
     * - "credits": 무료 잠금 해제 크레딧을 [until] 개수만큼 지급합니다
     *   (개수를 [adminGiftUntil] 에 함께 보관해 소개 팝업에 표시합니다).
     * - "revoked": 선물을 회수합니다 — 영구/프리미엄/프로였으면 선물이 준
     *   해제 ID만 되돌리고, 기간제 광고 없는 시간이면 선물 만료 시각이면
     *   종료합니다. (크레딧은 이미 쓸 수 있는 것이므로 회수하지 않습니다.
     *   [adminGiftAt] 은 남아서 같은 지급이 반복 적용되지 않습니다.)
     */
    suspend fun applyAdminGift(kind: String, until: Long, at: Long) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ADMIN_GIFT_AT] = at
            when (kind) {
                "adfree" -> {
                    prefs[KEY_ADMIN_GIFT_KIND] = "adfree"
                    prefs[KEY_ADMIN_GIFT_UNTIL] = until
                    val current = prefs[KEY_AD_FREE_UNTIL] ?: 0L
                    if (until > current) prefs[KEY_AD_FREE_UNTIL] = until
                }
                "permanent" -> {
                    prefs[KEY_ADMIN_GIFT_KIND] = "permanent"
                    prefs[KEY_ADMIN_GIFT_UNTIL] = 0L
                    prefs[KEY_PREMIUM_UNLOCKED] = true
                    grantGiftPremium(prefs, PremiumCatalog.allPremiumIds())
                }
                "premium" -> {
                    prefs[KEY_ADMIN_GIFT_KIND] = "premium"
                    prefs[KEY_ADMIN_GIFT_UNTIL] = 0L
                    prefs[KEY_PREMIUM_UNLOCKED] = true
                    grantGiftPremium(prefs, PremiumCatalog.allPremiumIds())
                }
                // 프리미엄 체험 — [until] 은 만료 시각. 만료되면 앱이
                // 실행 시 (syncDeviceData) 자동으로 "revoked" 처리합니다.
                "trial" -> {
                    prefs[KEY_ADMIN_GIFT_KIND] = "trial"
                    prefs[KEY_ADMIN_GIFT_UNTIL] = until
                    prefs[KEY_PREMIUM_UNLOCKED] = true
                    grantGiftPremium(prefs, PremiumCatalog.allPremiumIds())
                }
                // 프로 기능 팩 — allProFeatureIds() 의 모든 스튜디오를 엽니다. 기간은 없습니다.
                // 판정은 ChargeSettings.isUnlocked() 가 현재 카탈로그로 하므로,
                // 이후 프로 기능을 추가해도 재지급 없이 바로 열립니다.
                "pro" -> {
                    prefs[KEY_ADMIN_GIFT_KIND] = "pro"
                    prefs[KEY_ADMIN_GIFT_UNTIL] = 0L
                    prefs[KEY_PREMIUM_UNLOCKED] = true
                    grantGiftPremium(prefs, PremiumCatalog.allProFeatureIds())
                }
                "credits" -> {
                    prefs[KEY_ADMIN_GIFT_KIND] = "credits"
                    prefs[KEY_ADMIN_GIFT_UNTIL] = until
                    val credits = prefs[KEY_FREE_UNLOCK_CREDITS] ?: 0
                    prefs[KEY_FREE_UNLOCK_CREDITS] = credits + until.toInt()
                }
                "revoked" -> {
                    val prevKind = prefs[KEY_ADMIN_GIFT_KIND] ?: ""
                    val prevUntil = prefs[KEY_ADMIN_GIFT_UNTIL] ?: 0L
                    if (prevKind == "permanent" || prevKind == "premium" ||
                        prevKind == "trial" || prevKind == "pro"
                    ) {
                        // 선물이 준 해제 ID만 되돌립니다 — 사용자가광고로
                        // 직접 푼 항목은 그대로 남습니다.
                        val granted = prefs[KEY_ADMIN_GRANTED_PREMIUM] ?: emptySet()
                        val remaining = (prefs[KEY_UNLOCKED_PREMIUM] ?: emptySet()) - granted
                        if (remaining.isEmpty()) prefs.remove(KEY_UNLOCKED_PREMIUM)
                        else prefs[KEY_UNLOCKED_PREMIUM] = remaining
                        prefs.remove(KEY_ADMIN_GRANTED_PREMIUM)
                        prefs[KEY_PREMIUM_UNLOCKED] = remaining.isNotEmpty()
                    }
                    if (prevKind == "adfree" && prevUntil > 0L) {
                        val adFree = prefs[KEY_AD_FREE_UNTIL] ?: 0L
                        // 선물이 만료 시각의 원본이면 종료 — 사용자가 따로 받은
                        // 광고 없는 시간(adFree > prevUntil)은 그대로 둡니다.
                        if (adFree <= prevUntil) {
                            prefs[KEY_AD_FREE_UNTIL] = System.currentTimeMillis()
                        }
                    }
                    // 크레딧(credits)은 회수하지 않습니다 — 이미 사용했을 수 있습니다.
                    prefs[KEY_ADMIN_GIFT_KIND] = ""
                    prefs[KEY_ADMIN_GIFT_UNTIL] = 0L
                }
                else -> {
                    prefs[KEY_ADMIN_GIFT_KIND] = ""
                    prefs[KEY_ADMIN_GIFT_UNTIL] = 0L
                }
            }
        }
    }

    /** 새 공지를 저장합니다 — [adminNoticeSeenId] 와 다르면 앱이 팝업을 띄웁니다. */
    suspend fun setAdminNotice(id: String, text: String) {
        context.dataStore.edit {
            it[KEY_ADMIN_NOTICE_ID] = id
            it[KEY_ADMIN_NOTICE_TEXT] = text
        }
    }

    suspend fun markAdminNoticeSeen() {
        val id = context.dataStore.data.first()[KEY_ADMIN_NOTICE_ID] ?: ""
        context.dataStore.edit { it[KEY_ADMIN_NOTICE_SEEN_ID] = id }
    }

    /** 선물 소개 팝업을 봤음을 기록합니다. */
    suspend fun markAdminGiftIntro(at: Long) {
        context.dataStore.edit { it[KEY_ADMIN_GIFT_INTRO_AT] = at }
    }

    // ── 충전 알람 ──

    suspend fun setAlarmEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[KEY_ALARM_ENABLED] = enabled
            // 새로 켜면 발화 기록을 초기화합니다.
            if (enabled) it[KEY_ALARM_FIRED] = false
        }
    }

    /**
     * 알람 임계값 목록을 교체합니다.
     *
     * 목록이 바뀌면 이번 세션의 발화 기록도 초기화합니다 — 새 임계값이
     * 이미 울렸다고 잘못 판단하지 않도록 하기 위함입니다.
     */
    suspend fun setAlarmTargets(targets: List<Int>) {
        val clean = targets.filter { it in 10..100 }.distinct().sorted()
        if (clean.isEmpty()) return
        context.dataStore.edit {
            it[KEY_ALARM_TARGETS] = encodeIntList(clean)
            // 구버전에서 읽는 단일 임계값도 갱신해 두어 상호 호환성을 유지합니다.
            it[KEY_ALARM_TARGET] = clean.last()
            it[KEY_FIRED_TARGETS] = ""
            it[KEY_ALARM_FIRED] = false
        }
    }

    /** 이번 충전 세션에서 발화된 임계값을 기록합니다. */
    suspend fun markAlarmFired(targets: Collection<Int>) {
        if (targets.isEmpty()) return
        context.dataStore.edit { prefs ->
            val merged = decodeIntSet(prefs[KEY_FIRED_TARGETS]) + targets
            prefs[KEY_FIRED_TARGETS] = encodeIntSet(merged)
            prefs[KEY_ALARM_FIRED] = true
        }
    }

    /** 전원을 뽑었을 때 발화 기록을 비웁니다. */
    suspend fun resetAlarmFired() {
        context.dataStore.edit {
            it[KEY_FIRED_TARGETS] = ""
            it[KEY_ALARM_FIRED] = false
        }
    }

    /** 스누즈: now + minutes 분 동안 알람을 보류합니다. */
    suspend fun snoozeAlarm(minutes: Int) {
        val until = System.currentTimeMillis() + minutes.coerceAtLeast(1) * 60_000L
        context.dataStore.edit {
            it[KEY_SNOOZE_UNTIL] = until
            // 스누즈한 알람은 발화한 것으로 표시해 중복 발화를 막습니다.
            it[KEY_FIRED_TARGETS] = ""
            it[KEY_ALARM_FIRED] = false
        }
    }

    suspend fun setAlarmSnoozeMinutes(minutes: Int) {
        context.dataStore.edit { it[KEY_ALARM_SNOOZE_MIN] = minutes.coerceIn(1, 60) }
    }

    suspend fun setChargeLimitEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[KEY_CHARGE_LIMIT_ENABLED] = enabled
            it[KEY_CHARGE_LIMIT_NOTIFIED] = false
        }
    }

    suspend fun setChargeLimitPercent(percent: Int) {
        context.dataStore.edit { it[KEY_CHARGE_LIMIT_PERCENT] = percent.coerceIn(50, 95) }
    }

    suspend fun setChargeLimitNotified() {
        context.dataStore.edit { it[KEY_CHARGE_LIMIT_NOTIFIED] = true }
    }

    suspend fun resetChargeLimitNotified() {
        context.dataStore.edit { it[KEY_CHARGE_LIMIT_NOTIFIED] = false }
    }

    suspend fun setFontScale(scale: Float) {
        context.dataStore.edit { it[KEY_FONT_SCALE] = scale.coerceIn(0.85f, 1.5f) }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[KEY_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        context.dataStore.edit { it[KEY_HIGH_CONTRAST] = enabled }
    }

    suspend fun setLightTheme(enabled: Boolean) {
        context.dataStore.edit { it[KEY_LIGHT_THEME] = enabled }
    }

    suspend fun setPureBlack(enabled: Boolean) {
        context.dataStore.edit { it[KEY_PURE_BLACK] = enabled }
    }

    suspend fun setCustomSoundRange(startMs: Long, endMs: Long) {
        context.dataStore.edit {
            it[KEY_SOUND_START_MS] = startMs.coerceAtLeast(0L)
            it[KEY_SOUND_END_MS] = endMs.coerceAtLeast(0L)
        }
    }

    suspend fun setCustomVideoRange(startMs: Long, endMs: Long) {
        context.dataStore.edit {
            it[KEY_VIDEO_START_MS] = startMs.coerceAtLeast(0L)
            it[KEY_VIDEO_END_MS] = endMs.coerceAtLeast(0L)
        }
    }

    // ── 충전 기록 (통계) ──

    val historyFlow: Flow<List<ChargeRecord>> = context.dataStore.data.map { prefs ->
        ChargeHistoryRepository.decode(prefs[KEY_CHARGE_HISTORY])
    }

    suspend fun readHistory(): List<ChargeRecord> =
        ChargeHistoryRepository.decode(context.dataStore.data.first()[KEY_CHARGE_HISTORY])

    suspend fun writeHistory(records: List<ChargeRecord>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CHARGE_HISTORY] = ChargeHistoryRepository.encode(records)
        }
    }

    // ── 내 장면 (장면 스튜디오) ──

    /** 저장한 커스텀 장면 목록. 기본 장면 3종은 여기에 들어오지 않습니다. */
    val myScenesFlow: Flow<List<ChargeScene>> = context.dataStore.data.map { prefs ->
        SavedSceneCodec.decode(prefs[KEY_MY_SCENES])
    }

    suspend fun readMyScenes(): List<ChargeScene> =
        SavedSceneCodec.decode(context.dataStore.data.first()[KEY_MY_SCENES])

    /**
     * 장면 목록을 통째로 저장합니다.
     *
     * [SavedSceneCodec.MAX_SCENES] 를 넘으면 가장 오래된 것을 버립니다 —
     * 장면은 자주 바꾸는 것이 아니라 몇 개만 모아 쓰는 도구이기 때문입니다.
     */
    suspend fun writeMyScenes(scenes: List<ChargeScene>) {
        val trimmed = scenes.takeLast(SavedSceneCodec.MAX_SCENES)
        context.dataStore.edit { prefs ->
            prefs[KEY_MY_SCENES] = SavedSceneCodec.encode(trimmed)
        }
    }

    suspend fun setAlarmWithSound(enabled: Boolean) {
        context.dataStore.edit {
            it[KEY_ALARM_WITH_SOUND] = enabled
            it[KEY_ROUTINE_SOUND] = enabled
        }
    }

    // 발화 기록은 [markAlarmFired] / [resetAlarmFired] 로 관리합니다.
    // 불리언 하나로는 "어느 임계값이 울렸는지"를 표현할 수 없어 다중 알람에서 쓸 수 없습니다.
    suspend fun setAlarmFiredLegacy(fired: Boolean) {
        context.dataStore.edit {
            it[KEY_ALARM_FIRED] = fired
            it[KEY_FIRED_TARGETS] = if (fired) (it[KEY_ALARM_TARGETS] ?: "") else ""
        }
    }

    // ── 배터리 경고 ──

    suspend fun setTempAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_TEMP_ALERT_ENABLED] = enabled }
    }

    suspend fun setTempAlertThreshold(celsius: Float) {
        context.dataStore.edit { it[KEY_TEMP_ALERT_THRESHOLD] = celsius }
    }

    suspend fun setHealthAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_HEALTH_ALERT_ENABLED] = enabled }
    }

    // ── 잠금 화면 ──

    suspend fun setShowOnLockScreen(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_ON_LOCK_SCREEN] = enabled }
    }

    suspend fun setEdgeGlowEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_EDGE_GLOW] = enabled }
    }

    suspend fun setEdgeGlowPersistent(enabled: Boolean) {
        context.dataStore.edit { it[KEY_EDGE_GLOW_PERSISTENT] = enabled }
    }

    suspend fun setEdgeGlowOpacity(value: Float) {
        context.dataStore.edit { it[KEY_EDGE_GLOW_OPACITY] = value.coerceIn(0.15f, 1f) }
    }

    suspend fun setEdgeGlowSweepMs(value: Int) {
        context.dataStore.edit { it[KEY_EDGE_GLOW_SWEEP_MS] = value.coerceIn(1_500, 15_000) }
    }

    suspend fun setEdgeGlowAutoColor(enabled: Boolean) {
        context.dataStore.edit { it[KEY_EDGE_GLOW_AUTO_COLOR] = enabled }
    }

    suspend fun setEdgeGlowColorStart(argb: Long) {
        context.dataStore.edit { it[KEY_EDGE_GLOW_COLOR_START] = argb }
    }

    suspend fun setEdgeGlowColorMid(argb: Long) {
        context.dataStore.edit { it[KEY_EDGE_GLOW_COLOR_MID] = argb }
    }

    suspend fun setEdgeGlowColorEnd(argb: Long) {
        context.dataStore.edit { it[KEY_EDGE_GLOW_COLOR_END] = argb }
    }

    suspend fun setEdgeGlowGauge(enabled: Boolean) {
        context.dataStore.edit { it[KEY_EDGE_GLOW_GAUGE] = enabled }
    }

    suspend fun setEdgeGlowBreathing(enabled: Boolean) {
        context.dataStore.edit { it[KEY_EDGE_GLOW_BREATHING] = enabled }
    }

    suspend fun setEdgeGlowComet(enabled: Boolean) {
        context.dataStore.edit { it[KEY_EDGE_GLOW_COMET] = enabled }
    }

    suspend fun setEdgeGlowSparks(enabled: Boolean) {
        context.dataStore.edit { it[KEY_EDGE_GLOW_SPARKS] = enabled }
    }

    suspend fun setEdgeGlowPill(enabled: Boolean) {
        context.dataStore.edit { it[KEY_EDGE_GLOW_PILL] = enabled }
    }

    suspend fun setEdgeGlowLiquid(enabled: Boolean) {
        context.dataStore.edit { it[KEY_EDGE_GLOW_LIQUID] = enabled }
    }

    suspend fun setAmbientSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AMBIENT_SOUND] = enabled }
    }

    suspend fun setAmbientSoundVolume(volume: Float) {
        context.dataStore.edit { it[KEY_AMBIENT_VOLUME] = volume.coerceIn(0.05f, 1f) }
    }

    /** 색상 프리셋을 한 번에 적용하고 자동 색상을 끕니다. */
    suspend fun applyEdgeGlowPalette(start: Long, mid: Long, end: Long) {
        context.dataStore.edit {
            it[KEY_EDGE_GLOW_COLOR_START] = start
            it[KEY_EDGE_GLOW_COLOR_MID] = mid
            it[KEY_EDGE_GLOW_COLOR_END] = end
            it[KEY_EDGE_GLOW_AUTO_COLOR] = false
        }
    }

    /**
     * 보상형 광고 1회 시청분(1 credit)을 적립합니다.
     *
     * 정책: 광고가 미노출(fill 실패)되어도 기능이 막히지 않아야 하므로,
     * 이 함수는 **광고를 끝까지 시청했을 때만** 호출됩니다.
     *
     * 누적 [KEY_FREE_UNLOCK_CREDITS] 크레딧은 광고 1회와 동일한 가치로 취급하며,
     * 잠금 해제 시 1개 소비됩니다.
     *
     * 완료 횟수에 도달하면 잠금을 해제하고 진행도를 초기화합니다.
     * 초기화하지 않으면 이미 해제된 항목을 무한정 반복 시청할 수 있어
     * 보상형 광고 정책 위반이 됩니다.
     *
     * @return 적립 직후의 누적 시청 횟수 (해제 완료 시 required 값으로 보고됨)
     */
    suspend fun addRewardCredit(premiumId: String): Int {
        var watchCount = 0
        val required = PremiumCatalog.ADS_REQUIRED_PER_UNLOCK
        context.dataStore.edit { prefs ->
            if ((prefs[KEY_UNLOCKED_PREMIUM] ?: emptySet()).contains(premiumId)) return@edit
            val current = decodeProgress(prefs[KEY_REWARD_PROGRESS])
            val next = (current[premiumId] ?: 0) + 1
            watchCount = next

            val freeCredits = prefs[KEY_FREE_UNLOCK_CREDITS] ?: 0
            if (next + freeCredits >= required) {
                prefs[KEY_UNLOCKED_PREMIUM] = (prefs[KEY_UNLOCKED_PREMIUM] ?: emptySet()) + premiumId
                prefs[KEY_PREMIUM_UNLOCKED] = true
                // 광고 시청분을 소모했으므로 무료 크레딧은 그대로 두고 진행도만 초기화
                val remaining = current.toMutableMap()
                remaining.remove(premiumId)
                if (remaining.isEmpty()) prefs.remove(KEY_REWARD_PROGRESS)
                else prefs[KEY_REWARD_PROGRESS] = encodeProgress(remaining)
                watchCount = required
            } else {
                prefs[KEY_REWARD_PROGRESS] = encodeProgress(current + (premiumId to next))
            }
        }
        return watchCount
    }

    /**
     * 무료 크레딧으로 즉시 잠금을 해제합니다.
     *
     * 누적 광고 시청 횟수 + 보유 크레딧이 필요한 횟수 이상이면 광고를 보지 않고
     * 바로 해제합니다. 크레딧은 1개 소비됩니다.
     *
     * @return 해제되었으면 true, 크레딧이 부족하면 false (광고를 보여줘야 함)
     */
    suspend fun tryUnlockWithFreeCredit(premiumId: String): Boolean {
        var unlocked = false
        val required = PremiumCatalog.ADS_REQUIRED_PER_UNLOCK
        context.dataStore.edit { prefs ->
            if ((prefs[KEY_UNLOCKED_PREMIUM] ?: emptySet()).contains(premiumId)) {
                unlocked = true
                return@edit
            }
            val freeCredits = prefs[KEY_FREE_UNLOCK_CREDITS] ?: 0
            val current = decodeProgress(prefs[KEY_REWARD_PROGRESS])
            val seen = current[premiumId] ?: 0
            if (freeCredits <= 0 || seen + freeCredits < required) return@edit

            prefs[KEY_UNLOCKED_PREMIUM] = (prefs[KEY_UNLOCKED_PREMIUM] ?: emptySet()) + premiumId
            prefs[KEY_PREMIUM_UNLOCKED] = true
            prefs[KEY_FREE_UNLOCK_CREDITS] = freeCredits - 1
            val remaining = current.toMutableMap()
            remaining.remove(premiumId)
            if (remaining.isEmpty()) prefs.remove(KEY_REWARD_PROGRESS)
            else prefs[KEY_REWARD_PROGRESS] = encodeProgress(remaining)
            unlocked = true
        }
        return unlocked
    }

    /**
     * 무료 잠금 해제 크레딧을 1개 지급합니다.
     * 커스텀 오디오/영상 적용 후 보상형 광고를 시청했을 때 호출됩니다.
     */
    suspend fun grantFreeUnlockCredit() {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_FREE_UNLOCK_CREDITS] ?: 0
            // 무한 축적을 막기 위해 상한을 둡니다
            prefs[KEY_FREE_UNLOCK_CREDITS] = (current + 1)
                .coerceAtMost(PremiumCatalog.ADS_REQUIRED_PER_UNLOCK)
        }
    }

    /**
     * 광고를 N분 동안 숨깁니다 (배너/네이티브 비표시).
     */
    suspend fun startAdFreePeriod(minutes: Int) {
        val until = System.currentTimeMillis() + minutes * 60_000L
        context.dataStore.edit {
            it[KEY_AD_FREE_UNTIL] = until
            it.remove(KEY_AD_FREE_PENDING_MINUTES)
            it.remove(KEY_AD_FREE_REWARD_PROGRESS)
        }
    }

    /**
     * 선택된 광고 없는 시간 플랜에 보상 시청 1회를 적립합니다.
     * 플랜을 바꾸면 이전 플랜의 적립은 새 플랜에 섞이지 않도록 초기화합니다.
     */
    suspend fun recordAdFreeReward(minutes: Int, rewardsRequired: Int): AdFreeRewardResult {
        var result = AdFreeRewardResult(completed = false, remainingRewards = rewardsRequired)
        context.dataStore.edit { prefs ->
            val previousMinutes = prefs[KEY_AD_FREE_PENDING_MINUTES] ?: 0
            val previousProgress = if (previousMinutes == minutes) {
                prefs[KEY_AD_FREE_REWARD_PROGRESS] ?: 0
            } else {
                0
            }
            val progress = (previousProgress + 1).coerceAtMost(rewardsRequired)
            if (progress >= rewardsRequired) {
                prefs[KEY_AD_FREE_UNTIL] = System.currentTimeMillis() + minutes * 60_000L
                prefs.remove(KEY_AD_FREE_PENDING_MINUTES)
                prefs.remove(KEY_AD_FREE_REWARD_PROGRESS)
                result = AdFreeRewardResult(completed = true, remainingRewards = 0)
            } else {
                prefs[KEY_AD_FREE_PENDING_MINUTES] = minutes
                prefs[KEY_AD_FREE_REWARD_PROGRESS] = progress
                result = AdFreeRewardResult(
                    completed = false,
                    remainingRewards = rewardsRequired - progress
                )
            }
        }
        return result
    }

    suspend fun saveCustomAudio(uri: Uri): Result<String> {
        return try {
            val fileName = queryFileName(uri) ?: "custom_audio.mp3"
            val extension = fileName.substringAfterLast('.', "mp3")
            val targetFile = File(context.filesDir, "custom_charge_sound.$extension")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return Result.failure(Exception("Cannot read audio URI"))

            context.dataStore.edit {
                it[KEY_CUSTOM_SOUND_NAME] = fileName
                it[KEY_CUSTOM_SOUND_PATH] = targetFile.absolutePath
                it[KEY_SOUND_MODE] = SoundMode.CUSTOM.name
            }
            Result.success(fileName)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save custom audio", e)
            Result.failure(e)
        }
    }

    suspend fun clearCustomAudio() {
        context.dataStore.edit {
            it.remove(KEY_CUSTOM_SOUND_NAME)
            it.remove(KEY_CUSTOM_SOUND_PATH)
            it[KEY_SOUND_MODE] = SoundMode.PRESET.name
        }
    }

    /** 앱에서 직접 녹음한 파일을 커스텀 충전음으로 저장한다. */
    suspend fun saveRecordedAudio(file: File): Result<String> {
        return try {
            val targetFile = File(context.filesDir, "custom_charge_sound.m4a")
            file.copyTo(targetFile, overwrite = true)
            context.dataStore.edit {
                it[KEY_CUSTOM_SOUND_NAME] = targetFile.name
                it[KEY_CUSTOM_SOUND_PATH] = targetFile.absolutePath
                it[KEY_SOUND_MODE] = SoundMode.CUSTOM.name
                // 이전 파일에 맞춰 둔 구간이 새 녹음(최대 10초)보다 길면 무음이 되므로 초기화합니다.
                it[KEY_SOUND_START_MS] = 0L
                it[KEY_SOUND_END_MS] = 0L
            }
            Result.success(targetFile.name)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save recorded audio", e)
            Result.failure(e)
        }
    }

    suspend fun saveCustomVideo(uri: Uri): Result<String> {
        return try {
            val fileName = queryFileName(uri) ?: "custom_video.mp4"
            val extension = fileName.substringAfterLast('.', "mp4")
            val targetFile = File(context.filesDir, "custom_charge_anim.$extension")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return Result.failure(Exception("Cannot read video URI"))

            context.dataStore.edit {
                it[KEY_CUSTOM_VIDEO_NAME] = fileName
                it[KEY_CUSTOM_VIDEO_PATH] = targetFile.absolutePath
                it[KEY_ANIMATION_MODE] = AnimationMode.CUSTOM_VIDEO.name
            }
            Result.success(fileName)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save custom video", e)
            Result.failure(e)
        }
    }

    suspend fun clearCustomVideo() {
        context.dataStore.edit {
            it.remove(KEY_CUSTOM_VIDEO_NAME)
            it.remove(KEY_CUSTOM_VIDEO_PATH)
            it[KEY_ANIMATION_MODE] = AnimationMode.BUILTIN_LIGHTNING.name
        }
    }

    private fun queryFileName(uri: Uri): String? {
        var name: String? = null
        if (uri.scheme == "content") {
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1 && cursor.moveToFirst()) {
                        name = cursor.getString(nameIndex)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to query file name for URI: $uri", e)
            }
        }
        return name ?: uri.lastPathSegment
    }

    /** 온보딩 완료 여부를 한 번만 읽습니다. */
    suspend fun onboardingDone(): Boolean = context.dataStore.data.first()[KEY_ONBOARDING_DONE] ?: false

    /** 자동실행 설정(충전 시 애니메이션 자동 시작)을 읽습니다. */
    suspend fun autoStartAnimation(): Boolean = context.dataStore.data.first()[KEY_AUTO_START] ?: true

}
