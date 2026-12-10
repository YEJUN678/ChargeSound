package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.ad.AdManager
import com.example.battery.BatteryInfo
import com.example.battery.BatteryInfoHelper
import com.example.battery.PlugType
import com.example.data.AdminBackend
import com.example.data.AnimationMode
import com.example.data.AdFreePlan
import com.example.data.ChargeRecord
import com.example.data.ChargeSettings
import com.example.data.PremiumCatalog
import com.example.data.SettingsRepository
import com.example.data.SoundMode
import com.example.service.ChargingMonitorService
import com.example.sound.SoundManager
import com.example.ui.theme.AccentPalette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application)

    val settings: StateFlow<ChargeSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ChargeSettings()
    )

    /** 완료된 충전 기록 (통계 화면). 서버로 나가지 않고 기기에만 남습니다. */
    val chargeHistory: StateFlow<List<ChargeRecord>> = repository.historyFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    /** 사용자가 저장한 커스텀 충전 장면 (장면 스튜디오). 기기에만 남습니다. */
    val myScenes: StateFlow<List<com.example.data.ChargeScene>> = repository.myScenesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    val batteryInfo: StateFlow<BatteryInfo> = BatteryInfoHelper.batteryFlow(application).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BatteryInfoHelper.getBatteryInfo(application)
    )

    private val _isPlayingPreview = MutableStateFlow(false)
    val isPlayingPreview: StateFlow<Boolean> = _isPlayingPreview.asStateFlow()

    private val _activePlayingId = MutableStateFlow<String?>(null)
    val activePlayingId: StateFlow<String?> = _activePlayingId.asStateFlow()

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    /** 스낵바에 띄울 다국어 메시지를 만듭니다. */
    private fun msg(resId: Int, vararg args: Any): String =
        getApplication<Application>().getString(resId, *args)

    /** "다른 앱 위에 표시" 권한 상태. 설정 화면에서 돌아올 때마다 갱신합니다. */
    private val _overlayGranted = MutableStateFlow(false)
    val overlayGranted: StateFlow<Boolean> = _overlayGranted.asStateFlow()

    

    fun refreshOverlayPermission() {
        val context = getApplication<Application>()
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
        _overlayGranted.value = granted
        if (granted != settings.value.overlayPermissionGranted) {
            viewModelScope.launch {
                repository.setOverlayPermissionGranted(granted)
            }
        }
    }

    fun markOverlayPromptSeen() {
        viewModelScope.launch { repository.setOverlayPromptSeen(true) }
    }

    // ─────────────────────── 보상형 광고 ───────────────────────

    /** 선택한 광고 없는 시간 플랜에 보상형 광고 1회를 적립합니다. */
    fun watchAdForAdFree(activity: Activity?, plan: AdFreePlan) {
        val act = activity ?: return
        AdManager.showRewarded(
            activity = act,
            onReward = {
                viewModelScope.launch {
                    val result = repository.recordAdFreeReward(plan.minutes, plan.rewardsRequired)
                    _userMessage.value = if (result.completed) {
                        msg(R.string.msg_adfree_started, plan.minutes)
                    } else {
                        msg(R.string.msg_adfree_rewards_remaining, result.remainingRewards)
                    }
                }
            },
            onDismiss = { },
            onNotAvailable = {
                viewModelScope.launch {
                    _userMessage.value = msg(R.string.msg_ad_unavailable)
                }
            }
        )
    }

    /**
     * 특정 프리미엄 항목의 잠금을 광고로 해제합니다.
     *
     * 정책: 광고를 거부하거나 광고가 실패해도 사용자의 다른 선택은 막히지 않습니다.
     */
    fun watchAdToUnlock(activity: Activity?, premiumId: String) {
        val act = activity ?: return
        if (settings.value.isUnlocked(premiumId)) {
            viewModelScope.launch { _userMessage.value = msg(R.string.msg_already_unlocked) }
            return
        }
        // 보유한 무료 크레딧으로 먼저 해제를 시도합니다 (광고 불필요)
        viewModelScope.launch {
            if (repository.tryUnlockWithFreeCredit(premiumId)) {
                _userMessage.value = msg(R.string.msg_unlocked, displayNameOf(premiumId))
                SoundManager.ensurePremiumSound(getApplication(), premiumId)
                return@launch
            }
            with(act) {
                AdManager.showRewarded(
                    activity = this,
                    onReward = { onRewardEarned(premiumId) },
                    onDismiss = { },
                    onNotAvailable = {
                        _userMessage.value = msg(R.string.msg_ad_load_fail)
                    }
                )
            }
        }
    }

    /** 프리미엄 항목의 현재 언어 표시 이름 (스낵바 메시지용) */
    private fun displayNameOf(premiumId: String): String {
        val context = getApplication<Application>()
        if (premiumId == PremiumCatalog.VOICE_STUDIO_ID) {
            return context.getString(R.string.voice_studio_name)
        }
        if (premiumId == PremiumCatalog.SOUND_STUDIO_ID) {
            return context.getString(R.string.sound_studio_name)
        }
        if (premiumId == PremiumCatalog.HAPTIC_STUDIO_ID) {
            return context.getString(R.string.haptic_studio_name)
        }
        PremiumCatalog.soundById(premiumId)?.let { return context.getString(it.nameRes) }
        PremiumCatalog.animationById(premiumId)?.let { return context.getString(it.nameRes) }
        return context.getString(R.string.premium_generic_name)
    }

    // ─────────────────────── 프리미엄 콘텐츠 ───────────────────────

    /**
     * 프리미엄 콘텐츠 ID의 해제 상태.
     * 이미 해제되었다면 true, 아니면 광고가 필요하므로 false를 반환합니다.
     */
    fun isPremiumUnlocked(premiumId: String): Boolean = settings.value.isUnlocked(premiumId)

    /**
     * 프리미엄 사운드를 선택합니다.
     *
     * 잠긴 콘텐츠면 광고를 거치지 않고 **무료 프리셋으로 되돌립니다** (정책 준수).
     * 광고를 강제로 보여주거나 기능을 막지 않습니다.
     */
    fun selectPresetSound(presetId: String) {
        viewModelScope.launch {
            val current = settings.value
            if (PremiumCatalog.isPremiumSoundId(presetId)) {
                val unlocked = current.isUnlocked(presetId)
                if (!unlocked) {
                    // 광고를 거부해도 사용할 수 있는 경로가 항상 존재해야 합니다.
                    repository.setPresetSoundId("cyber_chime")
                    val itemName = PremiumCatalog.soundById(presetId)?.nameRes
                        ?.let { getApplication<Application>().getString(it) }
                        ?: getApplication<Application>().getString(R.string.premium_generic_name)
                    _userMessage.value = msg(R.string.msg_locked_sound, itemName)
                    return@launch
                }
                // 해제된 사운드: WAV 파일이 필요하면 생성
                val file = SoundManager.ensurePremiumSound(getApplication(), presetId)
                if (file == null) {
                    repository.setPresetSoundId("cyber_chime")
                    _userMessage.value = msg(R.string.msg_premium_sound_fallback)
                    return@launch
                }
            }
            repository.setPresetSoundId(presetId)
            _userMessage.value = msg(R.string.msg_sound_applied)
            previewPlaySound(presetId)
        }
    }

    /**
     * 프리미엄 애니메이션 테마를 선택합니다.
     * 잠겨 있으면 기본 테마로 되돌립니다 (기능을 막지 않음).
     */
    fun selectAnimationMode(mode: AnimationMode) {
        viewModelScope.launch {
            val premiumId = com.example.data.PremiumAnimationModes.premiumIdOf(mode)
            if (premiumId != null) {
                if (!settings.value.isUnlocked(premiumId)) {
                    repository.setAnimationMode(AnimationMode.BUILTIN_LIGHTNING)
                    val nameRes = PremiumCatalog.animationById(premiumId)?.nameRes ?: mode.nameRes
                    val name = getApplication<Application>().getString(nameRes)
                    _userMessage.value = msg(R.string.msg_locked_anim, name)
                    return@launch
                }
            }
            repository.setAnimationMode(mode)
        }
    }

    /**
     * 보상형 광고 1회 시청분을 [premiumId]에 적립합니다.
     * [AdManager]가 광고를 **끝까지 시청했을 때만** 호출되어야 합니다.
     *
     * [SettingsRepository.addRewardCredit]가 완료 횟수에 도달하면 자동으로 잠금을 해제하고
     * 진행도를 초기화하므로, 이미 해제된 항목에 광고를 반복해서 볼 수 없습니다.
     */
    fun onRewardEarned(premiumId: String) {
        viewModelScope.launch {
            if (settings.value.isUnlocked(premiumId)) {
                _userMessage.value = msg(R.string.msg_already_unlocked)
                return@launch
            }
            val watchCount = repository.addRewardCredit(premiumId)
            val required = PremiumCatalog.ADS_REQUIRED_PER_UNLOCK
            val itemName = displayNameOf(premiumId)

            if (watchCount >= required) {
                // addRewardCredit가 잠금을 해제하고 진행도를 초기화했습니다.
                _userMessage.value = msg(R.string.msg_unlocked, itemName)
                SoundManager.ensurePremiumSound(getApplication(), premiumId)
            } else {
                _userMessage.value =
                    msg(R.string.msg_unlock_progress, itemName, watchCount, required)
            }
        }
    }

    /**
     * "광고 없이 N분" 기능을 시작합니다.
     * 광고를 완전히 끄는 유일한 합법적 경로입니다.
     */
    fun startAdFreePeriod(minutes: Int) {
        viewModelScope.launch {
            repository.startAdFreePeriod(minutes)
            _userMessage.value = msg(R.string.msg_adfree_started, minutes)
        }
    }

    fun adFreeRemainingMinutes(): Int = settings.value.adFreeRemainingMinutes(System.currentTimeMillis())

    fun isAdFreeActive(): Boolean =
        settings.value.adminGiftKind == "permanent" ||
            settings.value.adFreeUntil > System.currentTimeMillis()

    // ─────────────────────── 관리자 백엔드 ───────────────────────

    /** 앱 실행당 서버 동기화 1회 시도 — 실패해도 다음 실행에서 다시 시도합니다. */
    private var deviceSynced = false

    /**
     * 기기 등록 + 관리자 선물/공지 수신 — 앱 실행 시 1회 호출합니다.
     *
     * [AdminBackend.BACKEND_URL] 이 비어 있으면(백엔드 미설정) 조용히 건너뜁니다.
     * 회신은 "아직 이 기기가 모르는" 선물/공지만 담겨 있으므로
     * 매 실행마다 같은 팝업이 반복 뜨지 않습니다.
     */
    fun syncDeviceData() {
        if (deviceSynced || !AdminBackend.isEnabled()) return
        deviceSynced = true
        viewModelScope.launch {
            // 프리미엄 체험(trial) 만료 처리 — 만료 시각이 지나면 로컬에서
            // 즉시 회수합니다 (서버에 ack 가 남아 재지급되지 않도록 동일 giftAt 으로).
            val before = settings.value
            if (before.adminGiftKind == "trial" &&
                before.adminGiftUntil in 1..System.currentTimeMillis()
            ) {
                repository.applyAdminGift("revoked", 0L, before.adminGiftAt)
            }
            val current = settings.value
            val result = AdminBackend.register(
                deviceId = repository.getOrCreateDeviceId(),
                settings = current,
                ackGiftAt = current.adminGiftAt,
                ackNoticeId = current.adminNoticeSeenId
            ) ?: return@launch
            result.gift?.let { gift ->
                repository.applyAdminGift(gift.kind, gift.until, gift.at)
            }
            result.notice?.let { notice ->
                repository.setAdminNotice(notice.id, notice.text)
            }
        }
    }

    /** 관리자 공지 팝업을 확인했음을 기록합니다. */
    fun dismissAdminNotice() {
        viewModelScope.launch { repository.markAdminNoticeSeen() }
    }

    /** 관리자 선물 소개 팝업을 봤음을 기록합니다. */
    fun dismissAdminGiftIntro() {
        viewModelScope.launch {
            repository.markAdminGiftIntro(settings.value.adminGiftAt)
        }
    }

    // ─────────────────────── 오디오 / 영상 파일 선택 ───────────────────────

    /**
     * 커스텀 오디오를 적용하고, 보상형 광고 *제안*을 띄웁니다.
     *
     * 정책: 파일 적용 자체는 광고와 무관하게 즉시 완료됩니다.
     * 광고는 사용자가 선택하는 추가 보상(무료 잠금 해제 크레딧)이며,
     * 거부해도 기능에 아무 영향이 없습니다.
     */
    fun selectCustomAudio(uri: Uri) {
        viewModelScope.launch {
            val result = repository.saveCustomAudio(uri)
            if (result.isSuccess) {
                _userMessage.value = msg(R.string.msg_custom_audio_applied)
                previewPlayCurrentSound()
                _offerFreeUnlockCredit.value = getApplication<Application>()
                    .getString(R.string.offer_label_custom_audio)
            } else {
                _userMessage.value = msg(
                    R.string.msg_audio_load_fail,
                    result.exceptionOrNull()?.message ?: ""
                )
            }
        }
    }

    /**
     * 앱에서 직접 녹음한 파일을 커스텀 충전음으로 적용합니다.
     *
     * 녹음 파일은 [VoiceRecorder] 가 만든 임시 파일이며, 성공하면 앱 저장소로
     * 복사된 뒤 임시 파일은 지웁니다. 실패하면 사용자에게 이유를 알려 줍니다.
     */
    fun applyRecordedAudio(file: java.io.File) {
        viewModelScope.launch {
            val result = repository.saveRecordedAudio(file)
            if (result.isSuccess) {
                runCatching { file.delete() }
                _userMessage.value = msg(R.string.msg_recorded_audio_applied)
                previewPlayCurrentSound()
            } else {
                _userMessage.value = msg(
                    R.string.msg_record_fail,
                    result.exceptionOrNull()?.message ?: ""
                )
            }
        }
    }

    /** 크스텀 영상 적용 후 보상형 광고 제안 트리거 */
    private val _offerFreeUnlockCredit = MutableStateFlow<String?>(null)
    val offerFreeUnlockCredit: StateFlow<String?> = _offerFreeUnlockCredit.asStateFlow()

    fun dismissFreeUnlockOffer() {
        _offerFreeUnlockCredit.value = null
    }

    /**
     * 보상형 광고를 시청하고 무료 잠금 해제 크레딧을 받습니다.
     * 광고를 거부하면 아무것도 일어나지 않습니다(기능에 영향 없음).
     */
    fun watchAdForFreeCredit(activity: Activity?) {
        val act = activity ?: run { dismissFreeUnlockOffer(); return }
        val label = _offerFreeUnlockCredit.value
        AdManager.showRewarded(
            activity = act,
            onReward = {
                viewModelScope.launch {
                    repository.grantFreeUnlockCredit()
                    _userMessage.value = msg(
                        R.string.msg_credit_gained,
                        repository.settingsFlow.first().freeUnlockCredits
                    )
                    _offerFreeUnlockCredit.value = null
                }
            },
            onDismiss = { _offerFreeUnlockCredit.value = null },
            onNotAvailable = {
                viewModelScope.launch {
                    _userMessage.value = msg(R.string.msg_ad_retry_later)
                    _offerFreeUnlockCredit.value = null
                }
            }
        )
    }

    fun toggleServiceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setServiceEnabled(enabled)
            val context = getApplication<Application>()
            if (enabled) {
                ChargingMonitorService.start(context)
                _userMessage.value = msg(R.string.msg_monitoring_started)
            } else {
                ChargingMonitorService.stop(context)
                // 감지를 끄면 충전 앰비언트도 함께 멈춥니다.
                com.example.sound.ChargingAmbience.stop()
                // 감지를 끄면 상시 표시 중이던 엣지 라이팅도 함께 내립니다.
                com.example.service.EdgeGlowService.stop(context)
                _userMessage.value = msg(R.string.msg_monitoring_stopped)
            }
        }
    }

    fun toggleSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setSoundEnabled(enabled)
            // 위젯은 DataStore(suspend)를 읽을 수 없어서, 사운드 토글 아이콘용
            // 값을 SharedPreferences 에 같이 남깁니다.
            com.example.service.SessionLive.writeSoundEnabled(getApplication(), enabled)
            com.example.widget.ChargingWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun setVoiceAnnounce(enabled: Boolean) {
        viewModelScope.launch {
            repository.setVoiceAnnounceEnabled(enabled)
        }
    }

    fun setVoiceTemplates(start: String, target: String) {
        viewModelScope.launch { repository.setVoiceTemplates(start, target) }
    }

    /** 발화 속도를 저장하고 TTS 에 즉시 반영합니다 (보이스 스튜디오). */
    fun setVoiceRate(rate: Float) {
        viewModelScope.launch { repository.setVoiceRate(rate) }
        com.example.voice.VoiceAnnouncer.setRate(rate)
    }

    /** 음높이를 저장하고 TTS 에 즉시 반영합니다 (보이스 스튜디오). */
    fun setVoicePitch(pitch: Float) {
        viewModelScope.launch { repository.setVoicePitch(pitch) }
        com.example.voice.VoiceAnnouncer.setPitch(pitch)
    }

    /** 충전 사운드 재생 속도를 저장합니다 (사운드 스튜디오). */
    fun setSoundRate(rate: Float) {
        viewModelScope.launch { repository.setSoundRate(rate) }
    }

    /** 충전 사운드 음높이를 저장합니다 (사운드 스튜디오). */
    fun setSoundPitch(pitch: Float) {
        viewModelScope.launch { repository.setSoundPitch(pitch) }
    }

    /** 진동 패턴을 저장합니다 (햅틱 스튜디오). */
    fun setHapticPattern(patternId: String) {
        viewModelScope.launch { repository.setHapticPattern(patternId) }
    }

    /** 진동 강도를 저장합니다 (햅틱 스튜디오). */
    fun setHapticIntensity(intensity: Float) {
        viewModelScope.launch { repository.setHapticIntensity(intensity) }
    }

    /**
     * 햅틱 스튜디오 미리듣기 — 고른 패턴·강도로 지금 한 번 진동시킵니다.
     * 저장 지연을 피하려고 UI 의 현재 값을 그대로 받습니다.
     */
    fun previewHaptic(patternId: String, intensity: Float) {
        com.example.haptics.HapticStudio.play(getApplication(), patternId, intensity)
    }

    /**
     * 보이스 스튜디오 미리듣기 — 저장된 속도/음높이로 "충전 시작" 문구를
     * 지금 바로 읽습니다.
     *
     * 조용한 시간대여도미리듣기는 합니다 — 사용자가 직접 요청한 소리이므로
     * 알림과 성격이 다릅니다.
     */
    fun previewVoiceAnnouncement() {
        viewModelScope.launch {
            val s = settings.value
            com.example.voice.VoiceAnnouncer.setRate(s.voiceRate)
            com.example.voice.VoiceAnnouncer.setPitch(s.voicePitch)
            val info = batteryInfo.value
            val eta = com.example.service.ChargingSessionTracker
                .snapshot(getApplication(), info).etaMillis
            com.example.voice.VoiceAnnouncer.announce(
                getApplication(),
                com.example.voice.VoiceTemplate.expand(s.voiceStartTemplate, info.level, eta)
            )
        }
    }

    fun setCompletionRoutine(sound: Boolean, tts: Boolean, vibration: Boolean, animation: Boolean, notification: Boolean) {
        viewModelScope.launch {
            repository.setCompletionRoutine(sound, tts, vibration, animation, notification)
        }
    }

    fun setLevelTones(enabled: Boolean) {
        viewModelScope.launch {
            repository.setLevelTonesEnabled(enabled)
        }
    }

    fun setShuffleSounds(enabled: Boolean) {
        viewModelScope.launch {
            repository.setShuffleSoundsEnabled(enabled)
        }
    }

    fun setVolume(volume: Float) {
        viewModelScope.launch {
            repository.setVolume(volume)
        }
    }

    fun setChannelVolume(volume: Float) {
        viewModelScope.launch {
            repository.setChannelVolume(volume)
            // 채널 볼륨은 실시간으로 사운드에 반영
            com.example.sound.ChargingAmbience.setVolume(volume)
        }
    }

    fun setPan(pan: Float) {
        viewModelScope.launch {
            repository.setPan(pan)
            // 팬 균형은 현재 재생 중인 사운드에 즉시 적용
            com.example.sound.SoundManager.updatePlayingSoundParameters(
                settings.value.volume,
                pan,
                settings.value.eqPreset
            )
        }
    }

    fun setEqPreset(eqPreset: String) {
        viewModelScope.launch {
            repository.setEqPreset(eqPreset)
            // EQ 프리셋은 현재 재생 중인 사운드에 즉시 적용
            com.example.sound.SoundManager.updatePlayingSoundParameters(
                settings.value.volume,
                settings.value.pan,
                eqPreset
            )
        }
    }

    // ─────────────────────── 내 믹서 프리셋 ───────────────────────

    /** 현재 볼륨·팬·EQ 조합을 슬롯에 저장합니다. */
    fun saveMixerPreset(slot: Int) {
        val current = settings.value
        viewModelScope.launch {
            repository.saveMixerPreset(
                slot,
                com.example.data.MixerPreset(current.channelVolume, current.pan, current.eqPreset)
            )
            _userMessage.value = msg(R.string.msg_mixer_preset_saved, slot + 1)
        }
    }

    /** 슬롯에 저장된 조합을 불러와 즉시 적용합니다. */
    fun loadMixerPreset(slot: Int) {
        if (settings.value.mixerPresets.getOrNull(slot) == null) return
        viewModelScope.launch {
            // applyMixerPreset 이볼륨·팬·EQ 를 한 번에 저장하고 활성 슬롯으로 기록합니다.
            if (!repository.applyMixerPreset(slot)) return@launch
            val preset = settings.value.mixerPresets.getOrNull(slot) ?: return@launch
            // 재생 중인 사운드에도 즉시 반영
            com.example.sound.ChargingAmbience.setVolume(preset.volume)
            com.example.sound.SoundManager.updatePlayingSoundParameters(
                settings.value.volume,
                preset.pan,
                preset.eqPreset
            )
            _userMessage.value = msg(R.string.msg_mixer_preset_loaded, slot + 1)
        }
    }

    /** 슬롯을 비웁니다. */
    fun clearMixerPreset(slot: Int) {
        viewModelScope.launch {
            repository.clearMixerPreset(slot)
            _userMessage.value = msg(R.string.msg_mixer_preset_cleared, slot + 1)
        }
    }

    fun clearCustomAudio() {
        viewModelScope.launch {
            repository.clearCustomAudio()
            _userMessage.value = msg(R.string.msg_preset_restored)
        }
    }

    fun toggleAnimationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAnimationEnabled(enabled)
        }
    }

    fun setAnimationMode(mode: AnimationMode) {
        viewModelScope.launch {
            repository.setAnimationMode(mode)
        }
    }

    fun handleSelectedVideo(uri: Uri) {
        viewModelScope.launch {
            val result = repository.saveCustomVideo(uri)
            if (result.isSuccess) {
                _userMessage.value =
                    msg(R.string.msg_custom_video_registered, result.getOrNull() ?: "")
                _offerFreeUnlockCredit.value = getApplication<Application>()
                    .getString(R.string.offer_label_custom_video)
            } else {
                _userMessage.value = msg(
                    R.string.msg_video_load_fail,
                    result.exceptionOrNull()?.message ?: ""
                )
            }
        }
    }

    fun clearCustomVideo() {
        viewModelScope.launch {
            repository.clearCustomVideo()
            _userMessage.value = msg(R.string.msg_anim_restored)
        }
    }

    fun setVideoDuration(seconds: Int) {
        viewModelScope.launch {
            repository.setVideoDuration(seconds)
        }
    }

    fun setVideoLoop(loop: Boolean) {
        viewModelScope.launch {
            repository.setVideoLoop(loop)
        }
    }

    fun toggleVibration(enabled: Boolean) {
        viewModelScope.launch {
            repository.setVibrationEnabled(enabled)
        }
    }

    // ─────────────────────── 충전 알람 ───────────────────────

    fun setAlarmEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAlarmEnabled(enabled)
            _userMessage.value = msg(
                if (enabled) R.string.msg_alarm_on else R.string.msg_alarm_off
            )
        }
    }

    fun setAlarmTargets(targets: List<Int>) {
        viewModelScope.launch { repository.setAlarmTargets(targets) }
    }

    /** 알람 임계값 하나를 토글합니다. 목록이 비면 아무것도 하지 않습니다. */
    fun toggleAlarmTarget(percent: Int) {
        val current = settings.value.alarmTargets.toMutableSet()
        if (!current.remove(percent)) current.add(percent)
        // 최소 1개는 남겨야 합니다 — 0개면 알람을 켜도 아무 일도 일어나지 않습니다.
        if (current.isEmpty()) return
        setAlarmTargets(current.toList())
    }

    fun setAlarmSnoozeMinutes(minutes: Int) {
        viewModelScope.launch { repository.setAlarmSnoozeMinutes(minutes) }
    }

    fun setChargeLimitEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setChargeLimitEnabled(enabled) }
    }

    fun setChargeLimitPercent(percent: Int) {
        viewModelScope.launch { repository.setChargeLimitPercent(percent) }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch { repository.setFontScale(scale) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repository.setDynamicColor(enabled) }
    }

    fun setHighContrast(enabled: Boolean) {
        viewModelScope.launch { repository.setHighContrast(enabled) }
    }

    fun setLightTheme(enabled: Boolean) {
        viewModelScope.launch { repository.setLightTheme(enabled) }
    }

    fun setPureBlack(enabled: Boolean) {
        viewModelScope.launch { repository.setPureBlack(enabled) }
    }

    /** 커스텀 오디오 재생 구간 저장 (0L = 전체) */
    fun setCustomSoundRange(startMs: Long, endMs: Long) {
        viewModelScope.launch { repository.setCustomSoundRange(startMs, endMs) }
    }

    /** 커스텀 영상 재생 구간 저장 (0L = 전체) */
    fun setCustomVideoRange(startMs: Long, endMs: Long) {
        viewModelScope.launch { repository.setCustomVideoRange(startMs, endMs) }
    }

    fun clearChargeHistory() {
        viewModelScope.launch { repository.writeHistory(emptyList()) }
    }

    fun setAlarmWithSound(enabled: Boolean) {
        viewModelScope.launch { repository.setAlarmWithSound(enabled) }
    }

    // ─────────────────────── 배터리 경고 ───────────────────────

    fun setTempAlertEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setTempAlertEnabled(enabled) }
    }

    fun setTempAlertThreshold(celsius: Float) {
        viewModelScope.launch { repository.setTempAlertThreshold(celsius) }
    }

    fun setHealthAlertEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHealthAlertEnabled(enabled) }
    }

    // ─────────────────────── 잠금 화면 ───────────────────────

    fun setShowOnLockScreen(enabled: Boolean) {
        viewModelScope.launch { repository.setShowOnLockScreen(enabled) }
    }

    // ─────────────────────── 충전 방식별 사운드 ───────────────────────

    fun setPlugSpecificSounds(enabled: Boolean) {
        viewModelScope.launch { repository.setPlugSpecificSounds(enabled) }
    }

    fun setPlugPreset(plugType: PlugType, presetId: String) {
        viewModelScope.launch { repository.setPlugPreset(plugType, presetId) }
    }

    /** 충전 방식별 믹서 규칙 — 켜고 끕니다. */
    fun setPlugAutoMixEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setPlugAutoMixEnabled(enabled) }
    }

    /** 충전 방식별로 적용할 믹서 슬롯 (-1 = 규칙 없음). */
    fun setPlugMixSlot(plugType: PlugType, slot: Int) {
        viewModelScope.launch { repository.setPlugMixSlot(plugType, slot) }
    }

    // ─────────────────────── 저전력 · 급방전 ───────────────────────

    fun setLowBatteryAlertEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setLowBatteryAlertEnabled(enabled) }
    }

    fun setLowBatteryThreshold(percent: Int) {
        viewModelScope.launch { repository.setLowBatteryThreshold(percent) }
    }

    fun setRapidDischargeAlertEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setRapidDischargeAlertEnabled(enabled) }
    }

    fun setRapidDischargeWindow(minutes: Int) {
        viewModelScope.launch { repository.setRapidDischargeWindow(minutes) }
    }

    fun setRapidDischargeDrop(percent: Int) {
        viewModelScope.launch { repository.setRapidDischargeDrop(percent) }
    }

    // ─────────────────────── 조용한 시간 ───────────────────────

    // ─────────────────────── 강조색 ───────────────────────

    /**
     * 설정 창에서 고른 색의 즉시 미리보기.
     *
     * DataStore 저장은 비동기라 한 박자가 늦게 반영되므로, 고른 순간 이 값을
     * 테마에 먼저 먹여 whole-app 미리보기를 즉시 실행합니다. 저장이 끝나면
     * [settings] 와 같은 값이 되어 자연스럽게 대체됩니다.
     */
    private val _accentPreview = MutableStateFlow<AccentPalette?>(null)
    val accentPreview: StateFlow<AccentPalette?> = _accentPreview.asStateFlow()

    fun setAccentKey(key: String) {
        _accentPreview.value = AccentPalette.fromKey(key, settings.value.customAccentArgb)
        viewModelScope.launch { repository.setAccentKey(key) }
    }

    fun setCustomAccentArgb(argb: Long) {
        // 저장소가 커스텀 색을 고르면 accentKey 를 "custom" 으로 함께 바꿉니다.
        _accentPreview.value = AccentPalette.fromKey("custom", argb)
        viewModelScope.launch { repository.setCustomAccentArgb(argb) }
    }

    fun setQuietHoursEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setQuietHoursEnabled(enabled) }
    }

    fun setQuietHours(startMinute: Int, endMinute: Int) {
        viewModelScope.launch { repository.setQuietHours(startMinute, endMinute) }
    }

    /** 충전기 연결 시 화면 가장자리 네온 효과를 켜고 끕니다. */
    fun setEdgeGlowEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setEdgeGlowEnabled(enabled) }
        if (!enabled) {
            // 충전 중에 껐다면 떠 있는 오버레이를 즉시 내립니다.
            com.example.service.EdgeGlowService.stop(getApplication())
        }
    }

    /** 충전 중 엣지 라이팅을 은은하게 계속 표시할지 정합니다. */
    fun setEdgeGlowPersistent(enabled: Boolean) {
        viewModelScope.launch { repository.setEdgeGlowPersistent(enabled) }
    }

    /** 엣지 라이팅 전체 밝기(불투명도). */
    fun setEdgeGlowOpacity(value: Float) {
        viewModelScope.launch { repository.setEdgeGlowOpacity(value) }
    }

    /** 그라데이션 회전 시간(ms). */
    fun setEdgeGlowSweepMs(value: Int) {
        viewModelScope.launch { repository.setEdgeGlowSweepMs(value) }
    }

    /** 잔량에 따른 자동 색상 사용 여부. */
    fun setEdgeGlowAutoColor(enabled: Boolean) {
        viewModelScope.launch { repository.setEdgeGlowAutoColor(enabled) }
    }

    fun setEdgeGlowColorStart(argb: Long) {
        viewModelScope.launch { repository.setEdgeGlowColorStart(argb) }
    }

    fun setEdgeGlowColorMid(argb: Long) {
        viewModelScope.launch { repository.setEdgeGlowColorMid(argb) }
    }

    fun setEdgeGlowColorEnd(argb: Long) {
        viewModelScope.launch { repository.setEdgeGlowColorEnd(argb) }
    }

    /** 잔량 게이지 · 숨쉬기 · 혜성 꼬리 · 코너 스파크 · 충전 알약 */
    fun setEdgeGlowGauge(enabled: Boolean) {
        viewModelScope.launch { repository.setEdgeGlowGauge(enabled) }
    }

    fun setEdgeGlowBreathing(enabled: Boolean) {
        viewModelScope.launch { repository.setEdgeGlowBreathing(enabled) }
    }

    fun setEdgeGlowComet(enabled: Boolean) {
        viewModelScope.launch { repository.setEdgeGlowComet(enabled) }
    }

    fun setEdgeGlowSparks(enabled: Boolean) {
        viewModelScope.launch { repository.setEdgeGlowSparks(enabled) }
    }

    fun setEdgeGlowPill(enabled: Boolean) {
        viewModelScope.launch { repository.setEdgeGlowPill(enabled) }
    }

    fun setEdgeGlowLiquid(enabled: Boolean) {
        viewModelScope.launch { repository.setEdgeGlowLiquid(enabled) }
    }

    // ── 커스텀 알림음 ──
    fun setChargeCompleteSound(path: String?) {
        viewModelScope.launch { repository.setChargeCompleteSound(path) }
    }

    fun setLowBatterySound(path: String?) {
        viewModelScope.launch { repository.setLowBatterySound(path) }
    }

    fun setTemperatureSound(path: String?) {
        viewModelScope.launch { repository.setTemperatureSound(path) }
    }

    // ── 커스텀 위젯 스킨 ──
    fun setWidgetBackgroundColor(argb: Long?) {
        viewModelScope.launch { repository.setWidgetBackgroundColor(argb) }
    }

    fun setWidgetTextColor(argb: Long?) {
        viewModelScope.launch { repository.setWidgetTextColor(argb) }
    }

    fun setWidgetSkinStyle(style: String) {
        viewModelScope.launch { repository.setWidgetSkinStyle(style) }
    }

    fun applyScene(scene: com.example.data.ChargeScene) {
        viewModelScope.launch { repository.applyScene(scene) }
    }

    // ── 시네마 스튜디오 ──────────────────────────────────────────

    fun setCinemaTint(tint: String) {
        viewModelScope.launch { repository.setCinemaTint(tint) }
    }

    fun setCinemaTintStrength(strength: Float) {
        viewModelScope.launch { repository.setCinemaTintStrength(strength) }
    }

    fun setCinemaVignette(vignette: Float) {
        viewModelScope.launch { repository.setCinemaVignette(vignette) }
    }

    fun setCinemaGrain(grain: Float) {
        viewModelScope.launch { repository.setCinemaGrain(grain) }
    }

    fun setCinemaBloom(bloom: Float) {
        viewModelScope.launch { repository.setCinemaBloom(bloom) }
    }

    // ── 모션 스튜디오 ────────────────────────────────────────────

    fun setMotionSpeed(speed: Float) {
        viewModelScope.launch { repository.setMotionSpeed(speed) }
    }

    // ── 장면 스튜디오 ────────────────────────────────────────────

    /**
     * 지금의 설정을 장면으로 저장합니다.
     *
     * [repository.applyScene] 이 이미 적용 경로로 쓰이므로, 저장한 장면을
     * 부를 때도 같은 코드를 거칩니다 — 기본 장면과 동작이 어긋나지 않습니다.
     */
    fun saveCurrentScene(name: String) {
        val current = settings.value
        val trimmed = name.trim().ifBlank { "내 장면" }
        val scene = com.example.data.ChargeScene(
            id = "mine_" + System.currentTimeMillis(),
            name = trimmed,
            description = "${current.presetSoundId} · ${current.animationMode.name}",
            accentKey = current.accentKey,
            soundId = current.presetSoundId,
            animation = current.animationMode,
            voiceTemplate = current.voiceStartTemplate,
            glowStart = current.edgeGlowColorStart,
            glowMid = current.edgeGlowColorMid,
            glowEnd = current.edgeGlowColorEnd
        )
        viewModelScope.launch {
            val list = repository.readMyScenes()
            repository.writeMyScenes(list + scene)
        }
    }

    fun deleteScene(id: String) {
        viewModelScope.launch {
            val list = repository.readMyScenes()
            repository.writeMyScenes(list.filterNot { it.id == id })
        }
    }

    fun setRingStyle(thickness: Float? = null, capStyle: String? = null, glow: Boolean? = null) {
        viewModelScope.launch { repository.setRingStyle(thickness, capStyle, glow) }
    }

    /** 충전 앰비언트 사운드. 끄면 즉시 재생을 멈춥니다. */
    fun setAmbientSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setAmbientSoundEnabled(enabled) }
        if (!enabled) {
            com.example.sound.ChargingAmbience.stop()
        } else {
            com.example.sound.ChargingAmbience.setVolume(settings.value.ambientSoundVolume)
        }
    }

    /** 충전 앰비언트 볼륨. 재생 중이면 즉시 반영됩니다. */
    fun setAmbientSoundVolume(volume: Float) {
        viewModelScope.launch { repository.setAmbientSoundVolume(volume) }
        com.example.sound.ChargingAmbience.setVolume(volume)
    }

    /** 색상 프리셋(시작·중간·끝)을 한 번에 적용합니다. */
    fun applyEdgeGlowPalette(start: Long, mid: Long, end: Long) {
        viewModelScope.launch { repository.applyEdgeGlowPalette(start, mid, end) }
    }

    /** 설정 화면에서 엣지 라이팅 효과를 즉시 미리 봅니다. */
    fun previewEdgeGlow() {
        val app = getApplication<Application>()
        val info = BatteryInfoHelper.getBatteryInfo(app)
        val current = settings.value
        val style = com.example.service.EdgeGlowStyle(
            opacity = current.edgeGlowOpacity,
            sweepMs = current.edgeGlowSweepMs,
            colorStart = current.edgeGlowColorStart.toInt(),
            colorMid = current.edgeGlowColorMid.toInt(),
            colorEnd = current.edgeGlowColorEnd.toInt(),
            autoColor = current.edgeGlowAutoColor,
            gauge = current.edgeGlowGauge,
            breathing = current.edgeGlowBreathing,
            comet = current.edgeGlowComet,
            sparks = current.edgeGlowSparks,
            pill = current.edgeGlowPill,
            liquid = current.edgeGlowLiquid
        )
        com.example.service.EdgeGlowService.preview(app, info.level, info.plugType, style)
    }

    fun previewPlaySound(presetId: String? = null) {
        val context = getApplication<Application>()
        val currentSettings = settings.value
        // 미리듣기는 앱 핵심 기능이므로 전면류 광고를 차단합니다.
        AdManager.setCoreFeatureBusy(true)

        val targetPath = if (presetId != null) {
            SoundManager.getPresetFile(context, presetId).absolutePath
        } else {
            when (currentSettings.soundMode) {
                SoundMode.CUSTOM -> currentSettings.customSoundPath
                SoundMode.PRESET -> SoundManager.getPresetFile(context, currentSettings.presetSoundId).absolutePath
            }
        }

        _isPlayingPreview.value = true
        _activePlayingId.value = presetId ?: (if (currentSettings.soundMode == SoundMode.CUSTOM) "custom" else currentSettings.presetSoundId)

        SoundManager.playSound(
            context = context,
            filePath = targetPath,
            volume = currentSettings.volume,
            durationSeconds = currentSettings.videoDurationSeconds,
            // 사운드 스튜디오 튜닝 (잠겨 있으면 기본값 1.0)
            speed = currentSettings.studioSpeed(),
            pitch = currentSettings.studioPitch(),
            // 구간 선택은 커스텀 오디오에만 의미가 있습니다.
            // 프리셋은 이미 원하는 길이로 합성되어 있습니다.
            startMs = if (currentSettings.soundMode == SoundMode.CUSTOM) currentSettings.customSoundStartMs else 0L,
            endMs = if (currentSettings.soundMode == SoundMode.CUSTOM) currentSettings.customSoundEndMs else 0L,
            onCompletion = {
                _isPlayingPreview.value = false
                _activePlayingId.value = null
                AdManager.setCoreFeatureBusy(false)
            }
        )
    }

    fun previewPlayCurrentSound() {
        previewPlaySound(null)
    }

    fun stopPreviewSound() {
        SoundManager.fadeOutAndStop(300L)
        _isPlayingPreview.value = false
        _activePlayingId.value = null
        AdManager.setCoreFeatureBusy(false)
    }

    // ─────────────────────── 리뷰 유도 ───────────────────────

    /** 조건(완료 세션 3회)이 채워졌고 아직 거절하지 않았다면 평가 요청을 띄웁니다. */
    fun shouldPromptReview(): Boolean {
        val current = settings.value
        return !current.reviewPromptDismissed &&
            current.completedChargeSessions >= ChargeSettings.REVIEW_PROMPT_MIN_SESSIONS
    }

    /** 스토어 판매 페이지를 엽니다 (OneStore 웹 — 앱 내 리뷰 API 가 없어서). */
    fun openStorePage() {
        val context = getApplication<Application>()
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(com.example.service.UpdateChecker.STORE_URL))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            _userMessage.value = msg(R.string.msg_store_open_failed)
        }
    }

    /** "나중에" — 완료 세션 카운트를 비워 뒤에 한 번 더 묻습니다. */
    fun postponeReviewPrompt() {
        viewModelScope.launch { repository.postponeReviewPrompt() }
    }

    /** "아니요" — 이번 설치에서는 평가 요청을 영구히 닫습니다. */
    fun dismissReviewPrompt() {
        viewModelScope.launch { repository.dismissReviewPrompt() }
    }

    /**
     * 충전 완료 세리머니 알림음 — 100% 도달 시 세션당 한 번만 재생합니다.
     *
     * 커스텀 "충전 완료" 알림음이 있으면 그걸, 없으면 지금쓰는 충전 사운드를 재생합니다.
     * 조용한 시간·소리 설정을 존중하고, 목표 알림 루틴이 이미 100% 소리를
     * 냈으면(중복 방지) 조용히 건너뜁니다.
     */
    fun playChargeCompleteCeremony() {
        val currentSettings = settings.value
        if (!currentSettings.soundEnabled || !currentSettings.completionRoutineSound) return
        // 목표가 100%이고 이미 알림이 울렸다면 소리·진동을 겹쳐서 내지 않습니다.
        if (currentSettings.firedAlarmTargets.contains(100)) return

        val nowMinuteOfDay = java.util.Calendar.getInstance().let {
            it.get(java.util.Calendar.HOUR_OF_DAY) * 60 + it.get(java.util.Calendar.MINUTE)
        }
        if (currentSettings.isQuietHourNow(nowMinuteOfDay)) return

        val context = getApplication<Application>()
        if (currentSettings.vibrationEnabled) triggerVibration(context, currentSettings)

        AdManager.setCoreFeatureBusy(true)
        val customPath = currentSettings.chargeCompleteSoundPath
        val soundPath = customPath ?: when (currentSettings.soundMode) {
            SoundMode.CUSTOM -> currentSettings.customSoundPath
            SoundMode.PRESET -> SoundManager.getPresetFile(context, currentSettings.presetSoundId).absolutePath
        }
        SoundManager.playSound(
            context = context,
            filePath = soundPath,
            volume = currentSettings.volume,
            // 완료음은 길이 제한 없이 끝까지 재생합니다(구간 선택도 적용하지 않습니다).
            durationSeconds = -1,
            speed = currentSettings.studioSpeed(),
            pitch = currentSettings.studioPitch(),
            onCompletion = { AdManager.setCoreFeatureBusy(false) }
        )
    }

    fun simulateCharging(context: Context) {
        val currentSettings = settings.value
        val battery = batteryInfo.value
        AdManager.setCoreFeatureBusy(true)

        // Haptic feedback
        if (currentSettings.vibrationEnabled) {
            triggerVibration(context, currentSettings)
        }

        // Sound with duration sync and fade-out
        if (currentSettings.soundEnabled) {
            val soundPath = when (currentSettings.soundMode) {
                SoundMode.CUSTOM -> currentSettings.customSoundPath
                SoundMode.PRESET -> SoundManager.getPresetFile(context, currentSettings.presetSoundId).absolutePath
            }
            SoundManager.playSound(
                context = context,
                filePath = soundPath,
                volume = currentSettings.volume,
                durationSeconds = currentSettings.videoDurationSeconds,
                speed = currentSettings.studioSpeed(),
                pitch = currentSettings.studioPitch(),
                startMs = if (currentSettings.soundMode == SoundMode.CUSTOM) currentSettings.customSoundStartMs else 0L,
                endMs = if (currentSettings.soundMode == SoundMode.CUSTOM) currentSettings.customSoundEndMs else 0L
            )
        }

        // Animation
        val intent = Intent(context, ChargingAnimationActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(ChargingAnimationActivity.EXTRA_BATTERY_LEVEL, battery.level)
            putExtra(ChargingAnimationActivity.EXTRA_PLUG_NAME, msg(R.string.plug_test_sim))
            putExtra(ChargingAnimationActivity.EXTRA_ANIM_MODE, currentSettings.animationMode.name)
            putExtra(ChargingAnimationActivity.EXTRA_VIDEO_PATH, currentSettings.customVideoPath)
            putExtra(ChargingAnimationActivity.EXTRA_DURATION_SEC, currentSettings.videoDurationSeconds)
            putExtra(ChargingAnimationActivity.EXTRA_LOOP, currentSettings.videoLoop)
            putExtra(ChargingAnimationActivity.EXTRA_VIDEO_START_MS, currentSettings.customVideoStartMs)
            putExtra(ChargingAnimationActivity.EXTRA_VIDEO_END_MS, currentSettings.customVideoEndMs)
        }
        context.startActivity(intent)
    }

    fun previewFullScreenAnimation(context: Context) {
        val currentSettings = settings.value
        val battery = batteryInfo.value
        AdManager.setCoreFeatureBusy(true)

        val intent = Intent(context, ChargingAnimationActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(ChargingAnimationActivity.EXTRA_BATTERY_LEVEL, battery.level)
            putExtra(ChargingAnimationActivity.EXTRA_PLUG_NAME, msg(R.string.plug_preview))
            putExtra(ChargingAnimationActivity.EXTRA_ANIM_MODE, currentSettings.animationMode.name)
            putExtra(ChargingAnimationActivity.EXTRA_VIDEO_PATH, currentSettings.customVideoPath)
            putExtra(ChargingAnimationActivity.EXTRA_DURATION_SEC, currentSettings.videoDurationSeconds)
            putExtra(ChargingAnimationActivity.EXTRA_LOOP, currentSettings.videoLoop)
            putExtra(ChargingAnimationActivity.EXTRA_VIDEO_START_MS, currentSettings.customVideoStartMs)
            putExtra(ChargingAnimationActivity.EXTRA_VIDEO_END_MS, currentSettings.customVideoEndMs)
        }
        context.startActivity(intent)
    }

    /** "다른 앱 위에 표시" 권한 요청 인텐트 */
    fun overlaySettingsIntent(): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${getApplication<Application>().packageName}")
        )

    private fun triggerVibration(context: Context, settings: ChargeSettings) {
        // 패턴·강도는 햅틱 스튜디오 값 (잠겨 있으면 기본 패턴으로 떨어집니다)
        com.example.haptics.HapticStudio.play(
            context,
            settings.studioHapticPattern(),
            settings.studioHapticIntensity()
        )
    }

    fun clearMessage() {
        _userMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        SoundManager.stopSound()
    }
}
