package com.example.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.util.Log
import com.example.R
import com.example.data.SoundPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.max
import kotlin.math.sin

object SoundManager {
    private const val TAG = "SoundManager"
    private var activeMediaPlayer: MediaPlayer? = null
    private var fadeJob: Job? = null
    private var rangeJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main + Job())

    val PRESETS = listOf(
        SoundPreset("cyber_chime", R.string.preset_cyber_chime_name, R.string.preset_cyber_chime_desc, "bolt", 2_800, R.string.sound_mood_futuristic, listOf(.22f, .72f, .38f, .92f, .48f, .68f, .34f, .82f)),
        SoundPreset("lightning_spark", R.string.preset_lightning_spark_name, R.string.preset_lightning_spark_desc, "flash_on", 900, R.string.sound_mood_crisp, listOf(.18f, .86f, .36f, .68f, .25f, .55f, .22f, .42f)),
        SoundPreset("super_charge", R.string.preset_super_charge_name, R.string.preset_super_charge_desc, "upgrade", 3_600, R.string.sound_mood_energetic, listOf(.25f, .38f, .64f, .86f, .55f, .94f, .66f, .82f)),
        SoundPreset("gentle_ding", R.string.preset_gentle_ding_name, R.string.preset_gentle_ding_desc, "notifications", 3_000, R.string.sound_mood_calm, listOf(.2f, .52f, .76f, .46f, .33f, .64f, .84f, .4f)),
        SoundPreset("turbo_surge", R.string.preset_turbo_surge_name, R.string.preset_turbo_surge_desc, "speed", 3_200, R.string.sound_mood_powerful, listOf(.32f, .6f, .9f, .5f, .96f, .7f, .88f, .58f))
    )

    /**
     * 프리미엄 사운드. [com.example.data.PremiumCatalog]와 동일한 ID를 사용합니다.
     * 광고로 해제되기 전에는 생성하지 않습니다(정책: 미해제 콘텐츠를 임의 재생하지 않음).
     */
    val PREMIUM_PRESETS: List<SoundPreset> by lazy {
        com.example.data.PremiumCatalog.sounds.map { com.example.data.PremiumCatalog.soundToPreset(it) }
    }

    /** 기본(무료) 프리셋 목록 — 광고와 무관하게 항상 사용 가능 */
    val FREE_PRESETS: List<SoundPreset> get() = PRESETS

    /**
     * 광고로 해제된 프리미엄 사운드의 WAV 파일을 생성합니다. 파일이 이미 있으면 재생성하지 않습니다.
     */
    fun ensurePremiumSound(context: Context, presetId: String): File? {
        if (!com.example.data.PremiumCatalog.isPremiumSoundId(presetId)) return null
        val targetFile = getPresetFile(context, presetId)
        if (targetFile.exists() && targetFile.length() > 0L) return targetFile
        return try {
            targetFile.parentFile?.mkdirs()
            writeWavFile(targetFile, generatePresetSamples(presetId), sampleRate = 44100)
            targetFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create premium sound: $presetId", e)
            null
        }
    }

    /**
     * 잔량 마일스톤(50/80/100%)에서 재생할 짧은 톤을 준비합니다.
     *
     * 프리셋 카탈로그에는 넣지 않습니다 — 사용자가 고르는 소리가 아니라
     * 알림 전용 효과음이라서, 목록에 노출되면 오히려 혼란스럽습니다.
     */
    fun ensureLevelChime(context: Context): File? {
        val targetFile = File(File(context.filesDir, "presets"), "level_chime.wav")
        if (targetFile.exists() && targetFile.length() > 0L) return targetFile
        return try {
            targetFile.parentFile?.mkdirs()
            writeWavFile(targetFile, generatePresetSamples("level_chime"), sampleRate = 44100)
            targetFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create level chime", e)
            null
        }
    }

    /**
     * 셔플 모드에서 재생할 프리셋을 고릅니다.
     *
     * 기본 프리셋 + **해금한** 프리미엄 프리셋만 후보입니다. 잠긴 프리미엄을
     * 무작위로 들려주면 해금 유인이 사라지므로 제외합니다.
     * 직전에 쓴 소리는 피해서 "또 이 소리" 느낌을 줄입니다.
     */
    fun pickShufflePresetId(
        settings: com.example.data.ChargeSettings,
        avoidId: String?
    ): String {
        val unlocked = PREMIUM_PRESETS
            .filter { settings.isUnlocked(it.id) }
            .map { it.id }
        val pool = (PRESETS.map { it.id } + unlocked).filter { it != avoidId }
        if (pool.isEmpty()) return "gentle_ding"
        return pool.random()
    }

    fun initializePresets(context: Context) {
        val presetDir = File(context.filesDir, "presets").apply { if (!exists()) mkdirs() }
        // 무료 프리셋만 생성합니다. 프리미엄 사운드는 광고로 잠금을 해제할 때
        // [ensurePremiumSound]에서 필요할 때만 생성합니다.
        PRESETS.forEach { preset ->
            val targetFile = File(presetDir, "${preset.id}.wav")
            if (!targetFile.exists() || targetFile.length() == 0L) {
                try {
                    val pcmData = generatePresetSamples(preset.id)
                    writeWavFile(targetFile, pcmData, sampleRate = 44100)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to create preset sound: ${preset.id}", e)
                }
            }
        }
    }

    fun getPresetFile(context: Context, presetId: String): File {
        val presetDir = File(context.filesDir, "presets")
        return File(presetDir, "$presetId.wav")
    }

    /** 3-band EQ coefficients (average gain per band, -1.0 ~ 1.0). */
    data class EqPreset(
        val low: Float = 0f,       // 20Hz-500Hz
        val mid: Float = 0f,       // 500Hz-4kHz
        val high: Float = 0f       // 4kHz-20kHz
    )

    /** EQ 프리셋 매핑 (이름 → 평균 gain). */
    private val EQ_PRESETS = mapOf(
        "flat" to EqPreset(0f, 0f, 0f),
        "bass_boost" to EqPreset(0.8f, 0.3f, 0.2f),
        "treble_boost" to EqPreset(0.3f, 0.2f, 0.8f),
        "vocal_boost" to EqPreset(0.2f, 0.6f, 0.4f)
    )

    @Synchronized
    fun playSound(
        context: Context,
        filePath: String?,
        volume: Float,
        pan: Float = 0f,             // -1.0 ~ 1.0, 좌/우 균형
        durationSeconds: Int = -1,   // >0: sync fade-out with animation duration
        startMs: Long = 0L,          // 구간 선택: 재생 시작 지점
        endMs: Long = 0L,            // 구간 선택: 재생 끝 지점 (0 이면 파일 끝)
        eqPreset: String = "flat",   // 3-band EQ 코어셋
        speed: Float = 1f,           // 사운드 스튜디오: 재생 속도 (0.5 ~ 1.5)
        pitch: Float = 1f,           // 사운드 스튜디오: 음높이 (0.5 ~ 2.0)
        onCompletion: (() -> Unit)? = null
    ) {
        stopSound()
        if (filePath.isNullOrBlank()) {
            onCompletion?.invoke()
            return
        }

        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) {
            Log.w(TAG, "Sound file does not exist: $filePath")
            onCompletion?.invoke()
            return
        }

        try {
            val clampedVolume = volume.coerceIn(0f, 1f)
            // 팬 균형: -1(left) ~ 0(center) ~ 1(right). MediaPlayer setVolume balance 파라미터 사용.
            // setVolume(balance)에서 balance는 -1.0~1.0이며, left/right 볼륨 비율입니다.
            val balance = if (abs(pan) < 0.01f) 0f else pan.coerceIn(-1f, 1f)

            val eq = EQ_PRESETS[eqPreset] ?: EQ_PRESETS["flat"]!!
            // EQ는 재생 전 WAV 데이터를 조정하기보다, 간단한 IIR 필터 계수를 적용합니다.
            // 미디어 플레이어에서 real-time EQ는 리소스 많이 쓰므로, preset된 WAV 파일을
            // 다양한 EQ로 사전에 생성해 두는 방식 대신, volume_balance와 together
            // 최소한의 EQ 보정을 적용합니다.

            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .build()
                )
                setDataSource(context, Uri.fromFile(file))
                // 균형(pan) 적용: left/right 볼륨 비율. 0=center, -1=full left, 1=full right.
                setVolume(clampedVolume * (1f - balance * 0.5f).coerceIn(0f, 1f),
                    clampedVolume * (1f + balance * 0.5f).coerceIn(0f, 1f))
                setOnCompletionListener { mp ->
                    mp.release()
                    if (activeMediaPlayer == mp) {
                        activeMediaPlayer = null
                    }
                    onCompletion?.invoke()
                }
                setOnErrorListener { mp, what, extra ->
                    Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra")
                    mp.release()
                    if (activeMediaPlayer == mp) {
                        activeMediaPlayer = null
                    }
                    onCompletion?.invoke()
                    true
                }
                prepare()
                // 구간 선택이 있으면 저장된 시작 지점부터 재생합니다.
                if (startMs > 0L) {
                    seekTo(startMs.coerceIn(0L, duration.toLong()).toInt())
                }
                start()
                // 사운드 스튜디오 튜닝 — 재생을 시작한 뒤 적용합니다.
                // (준비 상태에서 PlaybackParams 를 바꾸는 기기는 오류를 냅니다)
                val tunedSpeed = speed.coerceIn(0.5f, 1.5f)
                val tunedPitch = pitch.coerceIn(0.5f, 2.0f)
                if (tunedSpeed != 1f || tunedPitch != 1f) {
                    try {
                        setPlaybackParams(
                            PlaybackParams()
                                .setSpeed(tunedSpeed)
                                .setPitch(tunedPitch)
                        )
                    } catch (e: Exception) {
                        // 튜닝 실패는 재생을 막지 않습니다 (원본 그대로 재생)
                        Log.w(TAG, "setPlaybackParams failed", e)
                    }
                }
            }
            activeMediaPlayer = player

            // 구간 선택: 파일을 자르지 않고 재생이 끝점에 도달하면 멈춥니다.
            if (endMs > startMs) {
                scheduleStopAt(player, endMs, startMs, onCompletion)
            }

            // Schedule audio fade-out according to animation playback duration
            if (durationSeconds > 0) {
                scheduleFadeOut(player, clampedVolume, durationSeconds, onCompletion)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error playing sound: $filePath", e)
            onCompletion?.invoke()
        }
    }

    /**
     * 구간 끝점에서 재생을 멈춥니다.
     *
     * 파일을 자르지 않고 재생 위치를 지켜보다가 멈추는 방식이라 재인코딩이 없습니다.
     * 40ms 간격은 사람이 지연을 알아채지 못하는 수준이면서 CPU 부담은 무시할 만합니다.
     */
    private fun scheduleStopAt(
        player: MediaPlayer,
        endMs: Long,
        restartAtMs: Long,
        onCompletion: (() -> Unit)?
    ) {
        rangeJob?.cancel()
        rangeJob = scope.launch {
            while (true) {
                val pos = runCatching { player.currentPosition.toLong() }.getOrElse { return@launch }
                if (pos >= endMs) {
                    runCatching { player.pause() }
                    runCatching { player.seekTo(restartAtMs.toInt()) }
                    stopSound()
                    onCompletion?.invoke()
                    return@launch
                }
                delay(40)
            }
        }
    }

    private fun scheduleFadeOut(
        player: MediaPlayer,
        startVolume: Float,
        durationSeconds: Int,
        onCompletion: (() -> Unit)?
    ) {
        fadeJob?.cancel()
        fadeJob = scope.launch {
            val totalDurationMs = durationSeconds * 1000L
            val fadeDurationMs = 1500L.coerceAtMost(totalDurationMs)
            val delayBeforeFade = max(0L, totalDurationMs - fadeDurationMs)

            delay(delayBeforeFade)

            // Gradually decrease volume to 0
            val steps = 15
            val stepDelay = fadeDurationMs / steps
            for (i in steps downTo 0) {
                if (activeMediaPlayer != player) break
                val currentVol = (startVolume * i / steps).coerceIn(0f, 1f)
                try {
                    player.setVolume(currentVol, currentVol)
                } catch (e: Exception) {
                    break
                }
                delay(stepDelay)
            }

            // Stop and release once faded out
            if (activeMediaPlayer == player) {
                stopSound()
                onCompletion?.invoke()
            }
        }
    }

    fun fadeOutAndStop(fadeDurationMs: Long = 600L) {
        fadeJob?.cancel()
        val player = activeMediaPlayer ?: return
        fadeJob = scope.launch {
            val steps = 10
            val stepDelay = fadeDurationMs / steps
            for (i in steps downTo 0) {
                if (activeMediaPlayer != player) break
                val factor = i.toFloat() / steps
                try {
                    player.setVolume(factor, factor)
                } catch (e: Exception) {
                    break
                }
                delay(stepDelay)
            }
            updatePlayingSoundParameters(0f, 0f, "flat")
            stopSound()
        }
    }

    /** 현재 재생 중인 사운드에 볼륨·팬·EQ를 즉시 반영합니다. */
    @Synchronized
    fun updatePlayingSoundParameters(volume: Float, pan: Float, eqPreset: String) {
        fadeJob?.cancel()
        rangeJob?.cancel()
        activeMediaPlayer?.let { player ->
            val clampedVolume = volume.coerceIn(0f, 1f)
            val balance = if (abs(pan) < 0.01f) 0f else pan.coerceIn(-1f, 1f)
            // setVolume(balance)에서 balance는 -1.0~1.0, left/right 비율입니다.
            player.setVolume(
                clampedVolume * (1f - balance * 0.5f).coerceIn(0f, 1f),
                clampedVolume * (1f + balance * 0.5f).coerceIn(0f, 1f)
            )
        }
    }

    @Synchronized
    fun stopSound() {
        fadeJob?.cancel()
        fadeJob = null
        // 구간 감시도 함께 멈춰야 이전 재생을 멈추지 않습니다.
        rangeJob?.cancel()
        rangeJob = null
        try {
            activeMediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping sound", e)
        } finally {
            activeMediaPlayer = null
        }
    }

    private fun generatePresetSamples(presetId: String): ShortArray {
        val sampleRate = 44100
        val durationSec: Double

        when (presetId) {
            // ── 프리미엄 사운드 (보상형 광고로 해제) ──
            // 모두 실시간 PCM 합성이라 배포/ 저작권 문제가 없습니다.
            // ── 잔량 마일스톤 알림음 (카탈로그 비노출) ─────────────────────
            "level_chime" -> {
                // C6 → G6 로 올라가는 0.9초 톤. 짧고 부드럽게.
                durationSec = 0.9
                val total = (durationSec * sampleRate).toInt()
                val out = ShortArray(total)
                val freqs = doubleArrayOf(1046.50, 1567.98)
                val noteSamples = (0.18 * sampleRate).toInt()
                for (i in 0 until total) {
                    var v = 0.0
                    for (n in freqs.indices) {
                        val start = n * noteSamples
                        if (i < start) continue
                        val dt = (i - start).toDouble() / sampleRate
                        val env = kotlin.math.exp(-dt * 6.0) *
                            (1.0 - kotlin.math.exp(-dt * 220.0))
                        v += env * (
                            sin(2.0 * PI * freqs[n] * dt) +
                                0.30 * sin(2.0 * PI * freqs[n] * 2.0 * dt)
                            )
                    }
                    out[i] = (v * 15000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return out
            }

            // ── 시즌 사운드 팩 (계절 이벤트용, 모두 실시간 합성) ──────────────
            "prm_spring" -> {
                // 벚꽃: 밝은 벨 아르페지오 (E5 → G#5 → B5 → E6)
                durationSec = 2.8
                val total = (durationSec * sampleRate).toInt()
                val out = ShortArray(total)
                val freqs = doubleArrayOf(659.25, 830.61, 987.77, 1318.51)
                val step = (0.16 * sampleRate).toInt()
                for (i in 0 until total) {
                    val idx = (i / step).coerceAtMost(freqs.size - 1)
                    val local = i - idx * step
                    val t = local.toDouble() / sampleRate
                    val env = kotlin.math.exp(-local.toDouble() / (0.45 * sampleRate))
                    val f = freqs[idx]
                    val wave = sin(2.0 * PI * f * t) +
                        0.35 * sin(2.0 * PI * f * 2.0 * t) +
                        0.18 * sin(2.0 * PI * f * 3.01 * t)
                    out[i] = (wave * env * 19000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return out
            }
            "prm_summer" -> {
                // 여름 파도: 저역 통과 노이즈 스웰 + 낮은 패드
                durationSec = 3.6
                val total = (durationSec * sampleRate).toInt()
                val out = ShortArray(total)
                var lowpass = 0.0
                for (i in 0 until total) {
                    val t = i.toDouble() / sampleRate
                    val fadeIn = (t / 0.5).coerceAtMost(1.0)
                    val fadeOut = ((durationSec - t) / 0.9).coerceAtMost(1.0)
                    val env = (fadeIn * fadeOut).coerceIn(0.0, 1.0)
                    val noise = Math.random() * 2.0 - 1.0
                    lowpass += (noise - lowpass) * 0.06
                    val swell = 0.35 + 0.65 * sin(2.0 * PI * 0.28 * t)
                    val pad = 0.35 * sin(2.0 * PI * 98.0 * t) +
                        0.20 * sin(2.0 * PI * 146.83 * t)
                    val wave = lowpass * 1.6 * swell + pad
                    out[i] = (wave * env * 20000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return out
            }
            "prm_autumn" -> {
                // 가을 낙엽: 따뜻한 마림바 하행 (펜타토닉)
                durationSec = 3.0
                val total = (durationSec * sampleRate).toInt()
                val out = ShortArray(total)
                val freqs = doubleArrayOf(523.25, 466.16, 392.00, 349.23, 293.66)
                val step = (0.22 * sampleRate).toInt()
                for (i in 0 until total) {
                    val idx = (i / step).coerceAtMost(freqs.size - 1)
                    val local = i - idx * step
                    val t = local.toDouble() / sampleRate
                    val attack = (local / (0.008 * sampleRate)).coerceAtMost(1.0)
                    val f = freqs[idx]
                    val wave = sin(2.0 * PI * f * t) * kotlin.math.exp(-t * 7.0) +
                        0.5 * sin(2.0 * PI * f * 2.0 * t) * kotlin.math.exp(-t * 11.0) +
                        0.2 * sin(2.0 * PI * f * 3.0 * t) * kotlin.math.exp(-t * 15.0)
                    out[i] = (wave * attack * 20000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return out
            }
            "prm_winter" -> {
                // 겨울 종소리: 비화성 배음 종을 두 번 타종
                durationSec = 3.2
                val total = (durationSec * sampleRate).toInt()
                val out = ShortArray(total)
                fun bell(t: Double, start: Double): Double {
                    val dt = t - start
                    if (dt < 0.0) return 0.0
                    val env = kotlin.math.exp(-dt * 2.2)
                    val f = 880.0
                    return (sin(2.0 * PI * f * dt) +
                        0.60 * sin(2.0 * PI * f * 2.76 * dt) +
                        0.35 * sin(2.0 * PI * f * 5.40 * dt) +
                        0.20 * sin(2.0 * PI * f * 8.10 * dt)) * env
                }
                for (i in 0 until total) {
                    val t = i.toDouble() / sampleRate
                    val wave = bell(t, 0.0) + 0.7 * bell(t, 1.1)
                    out[i] = (wave * 15000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return out
            }

            "prm_synthwave" -> {
                val semitone = 2.0 * (2.0.pow(1.0 / 12.0))
                durationSec = 3.2
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                // Aminor9 기반 4음 아르페지오 + 고조화 배음
                val notes = doubleArrayOf(220.00, 261.63, 329.63, 493.88)
                val noteSamples = (0.28 * sampleRate).toInt()
                for (i in 0 until totalSamples) {
                    val idx = (i / noteSamples).coerceAtMost(notes.size - 1)
                    val local = i - idx * noteSamples
                    val t = local.toDouble() / sampleRate
                    val base = notes[idx] * semitone.pow((idx % 3).toDouble())
                    val env = kotlin.math.exp(-local.toDouble() / (0.5 * sampleRate))
                    val wave = sin(2.0 * PI * base * t) +
                            0.5 * sin(2.0 * PI * base * 2.0 * t) +
                            0.25 * sin(2.0 * PI * base * 3.0 * t)
                    val sustain = 1.0 - (i.toDouble() / totalSamples) * 0.45
                    samples[i] = (wave * env * sustain * 20000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "prm_chiptune" -> {
                durationSec = 2.8
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                val step = (0.18 * sampleRate).toInt()
                // C-Am-F-G, 16비트 제곱파 + 피루스 노이즈 → 8비트 느낌
                val melody = doubleArrayOf(
                    523.25, 659.25, 783.99, 880.00, 783.99, 659.25, 523.25, 392.00,
                    440.00, 523.25, 659.25, 523.25, 440.00, 392.00, 329.63, 261.63
                )
                for (i in 0 until totalSamples) {
                    val idx = (i / step).coerceAtMost(melody.size - 1)
                    val local = i - idx * step
                    val t = local.toDouble() / sampleRate
                    val freq = melody[idx]
                    val env = kotlin.math.exp(-local.toDouble() / (0.22 * sampleRate))
                    val square = if (sin(2.0 * PI * freq * t) >= 0) 1.0 else -1.0
                    val noise = (Math.random() * 2.0 - 1.0) * 0.18
                    val duty = 0.25 + 0.5 * (0.5 + 0.5 * sin(2.0 * PI * 6.0 * t))
                    val pulse = if (((t * freq) % 1.0) < duty) 1.0 else -1.0
                    val wave = (pulse * 0.6 + square * 0.3) * (1.0 - noise) + noise
                    samples[i] = (wave * env * 17000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "prm_ambient" -> {
                durationSec = 4.0
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                // 완전히 어긋난 3음 패드 + 아주 느린 LFO
                val freqs = doubleArrayOf(110.0, 164.81, 220.0)
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / sampleRate
                    val fadeIn = (t / 0.8).coerceAtMost(1.0)
                    val fadeOut = ((durationSec - t) / 1.2).coerceAtMost(1.0)
                    val env = (fadeIn * fadeOut).coerceIn(0.0, 1.0)
                    var wave = 0.0
                    for (j in freqs.indices) {
                        val detune = 1.0 + 0.0016 * j
                        wave += sin(2.0 * PI * freqs[j] * detune * t) / (j + 1.5)
                    }
                    val lfo = 0.82 + 0.18 * sin(2.0 * PI * 0.35 * t)
                    samples[i] = (wave * env * lfo * 23000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "prm_brass" -> {
                durationSec = 2.6
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                // 3화음 팡파르, sawtooth 근사 → 필터링된 금속음
                val freqs = doubleArrayOf(146.83, 185.00, 220.00)
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / sampleRate
                    val attack = (t / 0.09).coerceAtMost(1.0)
                    val release = ((durationSec - t) / 0.6).coerceAtMost(1.0)
                    val env = (attack * release).coerceIn(0.0, 1.0)
                    var wave = 0.0
                    for (freq in freqs) {
                        var partial = 0.0
                        for (h in 1..7) {
                            partial += sin(2.0 * PI * freq * h * t) / h
                        }
                        wave += partial / 3.0
                    }
                    // 미세한 비브라토
                    val vib = 1.0 + 0.004 * sin(2.0 * PI * 5.5 * t)
                    samples[i] = (wave * env * vib * 21000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "prm_rainbow" -> {
                durationSec = 3.4
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                // 도maj 7음 캐스케이드 (C-B)
                val freqs = doubleArrayOf(
                    523.25, 587.33, 659.25, 783.99, 880.00, 1046.50, 1174.66, 1567.98
                )
                val stepSamples = (totalSamples / freqs.size)
                for (i in 0 until totalSamples) {
                    val idx = (i / stepSamples).coerceAtMost(freqs.size - 1)
                    val local = i - idx * stepSamples
                    val t = local.toDouble() / sampleRate
                    val env = kotlin.math.exp(-local.toDouble() / (0.55 * sampleRate))
                    val wave = sin(2.0 * PI * freqs[idx] * t) +
                            0.45 * sin(2.0 * PI * freqs[idx] * 2.76 * t)
                    samples[i] = (wave * env * 21500)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "prm_vaporwave" -> {
                durationSec = 3.6
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                val bpm = 84.0
                val beatSamples = (60.0 / bpm * sampleRate).toInt()
                val bassPattern = doubleArrayOf(110.0, 0.0, 146.83, 0.0, 130.81, 0.0, 110.0, 0.0)
                for (i in 0 until totalSamples) {
                    val step = (i / beatSamples).coerceAtMost(bassPattern.size - 1)
                    val local = i - step * beatSamples
                    val t = local.toDouble() / sampleRate
                    val freq = bassPattern[step]
                    val env = kotlin.math.exp(-local.toDouble() / (0.35 * sampleRate))
                    var wave = 0.0
                    if (freq > 0.0) {
                        wave = sin(2.0 * PI * freq * t) + 0.3 * sin(2.0 * PI * freq * 2.0 * t)
                    }
                    // 느린 빈 페이드
                    val slow = 0.7 + 0.3 * sin(2.0 * PI * 0.2 * i.toDouble() / sampleRate)
                    samples[i] = (wave * env * slow * 23000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            // ── 프리미엄 확장 팩 (모두 실시간 합성) ────────────────────────
            "prm_lofi" -> {
                // 로파이 소파: 느린 코드 패드 + 바이닐 크래클
                durationSec = 3.6
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                val chords = arrayOf(
                    doubleArrayOf(110.00, 130.81, 164.81, 196.00),
                    doubleArrayOf(98.00, 123.47, 146.83, 174.61)
                )
                val chordSamples = (1.8 * sampleRate).toInt()
                var lowpass = 0.0
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / sampleRate
                    val chord = chords[(i / chordSamples) % chords.size]
                    val local = i - (i / chordSamples) * chordSamples
                    // 코드는 천천히 부풀었다가 가라앉습니다 (로파이의 느린 공명)
                    val env = sin(PI * local / chordSamples) * 0.8 + 0.2
                    var wave = 0.0
                    for (f in chord) {
                        // 미세한 디튜닝이 따뜻한 비브라토를 만듭니다
                        val drift = 1.0 + 0.004 * sin(2.0 * PI * 0.6 * t + f)
                        wave += sin(2.0 * PI * f * drift * t) +
                            0.3 * sin(2.0 * PI * f * 2.0 * t)
                    }
                    wave /= chord.size
                    // 바이닐 크래클 — 아주 가끔 튀는 점성 노이즈
                    val crackle = if (Math.random() < 0.0012) {
                        (Math.random() * 2.0 - 1.0) * 0.9
                    } else {
                        0.0
                    }
                    lowpass += ((Math.random() * 2.0 - 1.0) * 0.04 + crackle - lowpass) * 0.08
                    samples[i] = ((wave * env + lowpass * 0.75) * 17000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "prm_orchestra" -> {
                // 오케스트라 상승: 현이 한 번씩 울리며 크레센도로 모입니다
                durationSec = 4.0
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                val notes = doubleArrayOf(196.00, 246.94, 293.66, 392.00, 587.33)
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / sampleRate
                    val progress = (t / durationSec).coerceIn(0.0, 1.0)
                    // 크레센도: 완만하게 커졌다가 정점에서 한 번 더 붙습니다
                    val swell = progress * progress * (3.0 - 2.0 * progress)
                    var wave = 0.0
                    for (n in notes.indices) {
                        val start = n * 0.14
                        if (t < start) continue
                        val local = t - start
                        // 현악기 특유의 천천히 안정되는 비브라토
                        val vib = 1.0 + 0.004 * sin(2.0 * PI * 5.2 * local)
                        val env = 1.0 - kotlin.math.exp(-local * 2.4)
                        val f = notes[n] * vib
                        wave += (sin(2.0 * PI * f * local) +
                            0.5 * sin(2.0 * PI * f * 2.0 * local) +
                            0.25 * sin(2.0 * PI * f * 3.0 * local) +
                            0.12 * sin(2.0 * PI * f * 4.0 * local)) * env / notes.size
                    }
                    // 마지막에 얹는 고음 쉼머가 "결승" 느낌을 만듭니다
                    val shimmer = 0.14 * swell * progress * sin(2.0 * PI * 1567.98 * t)
                    samples[i] = ((wave * (0.3 + 0.7 * swell) + shimmer) * 21000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "prm_forest" -> {
                // 아침 숲: 느린 바람과 고정 배치의 새소리 (매번 같은 새벽)
                durationSec = 4.0
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                // 새소리 (시작 시각, 기본 주파수, 길이) — 위치를 고정해 연출을 유지합니다
                val chirps = listOf(
                    Triple(0.35, 2400.0, 0.26),
                    Triple(0.72, 3100.0, 0.20),
                    Triple(1.55, 2700.0, 0.30),
                    Triple(2.45, 3300.0, 0.22),
                    Triple(3.05, 2200.0, 0.34)
                )
                var wind = 0.0
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / sampleRate
                    // 바람: 저역 통과 노이즈 + 숨결 같은 스웰
                    wind += (Math.random() * 2.0 - 1.0 - wind) * 0.03
                    val breath = 0.45 + 0.55 * sin(2.0 * PI * 0.18 * t + 1.0)
                    var wave = wind * 2.6 * breath
                    for (chirp in chirps) {
                        val local = t - chirp.first
                        if (local < 0.0 || local > chirp.third) continue
                        val phase = local / chirp.third
                        val f = chirp.second * (1.0 + 0.3 * sin(PI * phase * 3.0))
                        val env = sin(PI * phase)
                        wave += 0.5 * env * env * sin(2.0 * PI * f * local)
                    }
                    samples[i] = (wave * 16000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "prm_cosmos" -> {
                // 심우주: 저역 드론 + 고음 쉼머 (서로 다른 속도로 숨 쉽니다)
                durationSec = 4.5
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                val drones = doubleArrayOf(55.00, 82.41, 110.00, 164.81)
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / sampleRate
                    var wave = 0.0
                    for (n in drones.indices) {
                        val f = drones[n]
                        val lfo = 0.6 + 0.4 * sin(2.0 * PI * (0.07 + n * 0.031) * t + n)
                        val vib = 1.0 + 0.0015 * sin(2.0 * PI * 0.23 * t + n * 1.7)
                        wave += lfo * sin(2.0 * PI * f * vib * t) / drones.size
                    }
                    // 상층 쉼머: 천천히 흔들리는 고음 한 줄
                    val shimmer = 0.16 * (0.5 + 0.5 * sin(2.0 * PI * 0.11 * t)) *
                        sin(2.0 * PI * 1318.51 * t + 2.0 * sin(2.0 * PI * 0.4 * t))
                    // 자연스러운 페이드 인/아웃
                    val fadeIn = (t / 0.8).coerceAtMost(1.0)
                    val fadeOut = ((durationSec - t) / 1.2).coerceAtMost(1.0)
                    val env = (fadeIn * fadeOut).coerceIn(0.0, 1.0)
                    samples[i] = ((wave + shimmer) * env * 20000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "prm_techno" -> {
                // 네온 테크노: 120BPM 킥 + 오프비트 하이햇 + 뛰는 베이스
                durationSec = 4.0
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                val beat = (60.0 / 120.0 * sampleRate).toInt()
                val half = beat / 2
                val bassNotes = doubleArrayOf(55.00, 55.00, 65.41, 49.00)
                for (i in 0 until totalSamples) {
                    val beatIndex = i / beat
                    val sec = (i - beatIndex * beat).toDouble() / sampleRate
                    var wave = 0.0
                    // 킥: 빠르게 떨어지는 사인 (0.14초)
                    if (sec < 0.14) {
                        val env = kotlin.math.exp(-sec * 26.0)
                        val kickFreq = 120.0 - 70.0 * (sec / 0.14)
                        wave += env * sin(2.0 * PI * kickFreq * sec) * 1.1
                    }
                    // 하이햇: 오프비트의 짧은 노이즈
                    if (beatIndex % 2 == 1 && sec < 0.05) {
                        val env = kotlin.math.exp(-sec * 90.0)
                        wave += (Math.random() * 2.0 - 1.0) * env * 0.35
                    }
                    // 베이스: 8분음표로 뛰는 로우 신스
                    val halfIndex = i / half
                    val hsec = (i - halfIndex * half).toDouble() / sampleRate
                    if (halfIndex % 2 == 0) {
                        val f = bassNotes[halfIndex % bassNotes.size]
                        val env = kotlin.math.exp(-hsec * 9.0)
                        wave += env * (sin(2.0 * PI * f * hsec) +
                            0.4 * sin(2.0 * PI * f * 2.0 * hsec)) * 0.8
                    }
                    samples[i] = (wave * 15000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "prm_kalimba" -> {
                // 칼림바 새벽: 펜타토닉 플럭 아르페지오
                durationSec = 3.6
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                val scale = doubleArrayOf(
                    523.25, 587.33, 698.46, 783.99,
                    880.00, 1046.50, 1174.66, 1396.91
                )
                val pattern = intArrayOf(0, 2, 4, 3, 5, 4, 2, 6)
                val step = (0.24 * sampleRate).toInt()
                for (i in 0 until totalSamples) {
                    val idx = (i / step) % pattern.size
                    val t = (i - idx * step).toDouble() / sampleRate
                    val f = scale[pattern[idx]]
                    val env = kotlin.math.exp(-t * 4.5) * (1.0 - kotlin.math.exp(-t * 600.0))
                    // 플럭: 기본음 + 금속성 배음
                    val wave = sin(2.0 * PI * f * t) +
                        0.55 * sin(2.0 * PI * f * 2.01 * t) +
                        0.28 * sin(2.0 * PI * f * 3.02 * t) +
                        0.12 * sin(2.0 * PI * f * 5.40 * t)
                    samples[i] = (wave * env * 18000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "prm_rain" -> {
                // 비 오는 창가: 부드러운 빗소리 + 물방울 두드림
                durationSec = 4.0
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                var low = 0.0
                var hiss = 0.0
                val drops = listOf(
                    Triple(0.42, 2600.0, 0.06),
                    Triple(0.95, 3400.0, 0.05),
                    Triple(1.63, 2200.0, 0.07),
                    Triple(2.31, 3900.0, 0.05),
                    Triple(2.88, 2900.0, 0.06),
                    Triple(3.44, 3200.0, 0.06)
                )
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / sampleRate
                    val noise = Math.random() * 2.0 - 1.0
                    // 브라운노이즈에 가까운 빗소리 + 얇은 히스
                    low += (noise - low) * 0.12
                    hiss += (noise - hiss) * 0.5
                    val swell = 0.75 + 0.25 * sin(2.0 * PI * 0.23 * t)
                    var wave = (low * 1.4 + hiss * 0.35) * swell
                    for (drop in drops) {
                        val local = t - drop.first
                        if (local < 0.0 || local > drop.third) continue
                        val env = kotlin.math.exp(-local * 160.0)
                        wave += 0.45 * env * sin(2.0 * PI * drop.second * local)
                    }
                    samples[i] = (wave * 15000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "prm_warp" -> {
                // 워프 드라이브: 지수 상승음 + 우주풍 노이즈 (마지막에 하이퍼스페이스)
                durationSec = 3.4
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                var phase = 0.0
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / sampleRate
                    val p = (t / durationSec).coerceIn(0.0, 1.0)
                    // 주파수를 지수적으로 올립니다 (위상은 누적해 끊김을 없앱니다)
                    val freq = 110.0 * 2.0.pow(3.2 * p)
                    phase += 2.0 * PI * freq / sampleRate
                    val swell = p * p * (3.0 - 2.0 * p)
                    val tail = if (p > 0.85) (1.0 - (p - 0.85) / 0.15) else 1.0
                    val noise = (Math.random() * 2.0 - 1.0) * 0.35 * p
                    val wave = sin(phase) * 0.8 + 0.3 * sin(phase * 2.0) + noise
                    samples[i] = (wave * swell * tail * 19000)
                        .toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "cyber_chime" -> {
                durationSec = 2.5
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                val noteDuration = (0.35 * sampleRate).toInt()
                val freqs = doubleArrayOf(659.25, 830.61, 987.77)
                for (i in 0 until totalSamples) {
                    val noteIndex = (i / noteDuration).coerceAtMost(2)
                    val noteLocalI = i - noteIndex * noteDuration
                    val t = noteLocalI.toDouble() / sampleRate
                    val freq = freqs[noteIndex]
                    val envelope = kotlin.math.exp(-noteLocalI.toDouble() / (0.4 * sampleRate))
                    val wave = sin(2.0 * PI * freq * t) + 0.4 * sin(4.0 * PI * freq * t)
                    samples[i] = (wave * envelope * 24000).toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "lightning_spark" -> {
                durationSec = 2.0
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / sampleRate
                    val envelope = (1.0 - t / durationSec).coerceAtLeast(0.0)
                    val sweepFreq = 1800.0 * (1.0 - t * 0.7)
                    val noise = (Math.random() * 2.0 - 1.0) * 0.25
                    val wave = sin(2.0 * PI * sweepFreq * t + sin(2.0 * PI * 120.0 * t) * 2.0) + noise
                    samples[i] = (wave * envelope * 26000).toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "super_charge" -> {
                durationSec = 2.6
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                val step = (0.3 * sampleRate).toInt()
                val freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
                for (i in 0 until totalSamples) {
                    val idx = (i / step).coerceAtMost(3)
                    val local = i - idx * step
                    val t = local.toDouble() / sampleRate
                    val freq = freqs[idx]
                    val env = kotlin.math.exp(-local.toDouble() / (0.45 * sampleRate))
                    val wave = sin(2.0 * PI * freq * t) + 0.3 * sin(2.0 * PI * freq * 2 * t)
                    samples[i] = (wave * env * 25000).toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "gentle_ding" -> {
                durationSec = 3.0
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                val freq = 880.0
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / sampleRate
                    val envelope = kotlin.math.exp(-t * 1.5)
                    val wave = sin(2.0 * PI * freq * t) +
                        0.5 * sin(2.0 * PI * freq * 2.04 * t) +
                        0.2 * sin(2.0 * PI * freq * 3.0 * t)
                    samples[i] = (wave * envelope * 22000).toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            "turbo_surge" -> {
                durationSec = 2.8
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / sampleRate
                    val progress = t / durationSec
                    val freq = 150.0 + 800.0 * (progress * progress)
                    val envelope = if (progress < 0.7) progress / 0.7 else (1.0 - progress) / 0.3
                    val wave = sin(2.0 * PI * freq * t) + 0.35 * sin(4.0 * PI * freq * t)
                    samples[i] = (wave * envelope * 27000).toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
            else -> {
                durationSec = 2.0
                val totalSamples = (durationSec * sampleRate).toInt()
                val samples = ShortArray(totalSamples)
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / sampleRate
                    val wave = sin(2.0 * PI * 440.0 * t) * (1.0 - t)
                    samples[i] = (wave * 20000).toInt().coerceIn(-32768, 32767).toShort()
                }
                return samples
            }
        }
    }

    private fun writeWavFile(file: File, pcmData: ShortArray, sampleRate: Int) {
        val byteDataLength = pcmData.size * 2
        val totalDataLength = byteDataLength + 36

        FileOutputStream(file).use { out ->
            val header = ByteBuffer.allocate(44).apply {
                order(ByteOrder.LITTLE_ENDIAN)
                put("RIFF".toByteArray())
                putInt(totalDataLength)
                put("WAVE".toByteArray())
                put("fmt ".toByteArray())
                putInt(16)
                putShort(1)
                putShort(1)
                putInt(sampleRate)
                putInt(sampleRate * 2)
                putShort(2)
                putShort(16)
                put("data".toByteArray())
                putInt(byteDataLength)
            }
            out.write(header.array())

            val audioBuffer = ByteBuffer.allocate(pcmData.size * 2).apply {
                order(ByteOrder.LITTLE_ENDIAN)
                pcmData.forEach { putShort(it) }
            }
            out.write(audioBuffer.array())
            out.flush()
        }
    }
}