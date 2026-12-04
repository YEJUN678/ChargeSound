package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ad.AdManager
import com.example.ui.MainScreen
import com.example.ui.MainViewModel
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.interpolateTo

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    /**
     * 재조합 트리거 카운터.
     *
     * 충전 오버레이는 "항상 다크" 테마라 전역 강조색을 밝은 값으로 덮어씁니다.
     * 돌아와도 재조합이 일어나지 않으면 라이트 모드에 밝은 강조색(대비 1.3:1)
     * 이 남습니다. resume 때 값을 올려 MyApplicationTheme 이 강조색 명도
     * 보정과 중립 팔레트를 다시 적용하게 합니다.
     */
    private var paletteRevision by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // ironSource LevelPlay SDK 초기화 (배너/스폰서 카드/보상형 프리로드 시작)
        AdManager.initialize(applicationContext)

        setContent {
            // 강조색은 설정에서 바꾸므로 상태로 읽어야 테마가 다시 그려집니다.
            // (전역 색 상수에 반영하는 방식은 MyApplicationTheme 참조)
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val batteryInfo by viewModel.batteryInfo.collectAsStateWithLifecycle()
            // 설정 창에서 고른 색 즉시 미리보기 — 저장이 끝나기 전에 whole-app 미리보기가 돌아갑니다.
            val accentPreview by viewModel.accentPreview.collectAsStateWithLifecycle()

            // resume 시 전역 색을 다시 적용하기 위한 재조합 트리거입니다.
            // (충전 오버레이는 다크 전용 테마로 강조색을 덮어쓴 채 돌아옵니다.)
            // key() 를 쓰지 않는 이유: 구조가 바뀌면 MainScreen 의 remember
            // 상태(선택 탭·스크롤 위치)가 전부 초기화되기 때문입니다.
            @Suppress("UNUSED_VARIABLE")
            val revision = paletteRevision

            // 충전 중에는 선명한 네온, 완충 상태에서는 차분한 그린으로 자연스럽게 전환합니다.
            // 연결이 끊긴 평소 화면에서는 사용자가 선택한 팔레트를 그대로 유지합니다.
            val userAccent = accentPreview
                ?: AccentPalette.fromKey(settings.accentKey, settings.customAccentArgb)
            val completionProgress by animateFloatAsState(
                targetValue = if (batteryInfo.isCharging && batteryInfo.level >= 100) 1f else 0f,
                animationSpec = tween(durationMillis = 1_100),
                label = "full_charge_green_transition"
            )
            val activeAccent = when {
                batteryInfo.isCharging -> AccentPalette.Default.interpolateTo(
                    AccentPalette.FullyCharged,
                    completionProgress
                )
                else -> userAccent
            }

            // 앱 전용 글자 크기 배율.
            // Density 의 fontScale 만 올려서 sp 단위가 전부 함께 커집니다 —
            // 개별 컴포저블에 fontScale 을 흘려보내는 것보다 훨씬 덜 번집니다.
            val density = LocalDensity.current
            val scaled = remember(settings.fontScale) {
                Density(density = density.density, fontScale = density.fontScale * settings.fontScale)
            }

            CompositionLocalProvider(LocalDensity provides scaled) {
                MyApplicationTheme(
                    darkTheme = !settings.lightTheme,
                    dynamicColor = settings.dynamicColor,
                    highContrast = settings.highContrast,
                    accent = activeAccent,
                    // 순수 검정은 다크에서만 의미가 있으므로 라이트 모드와 함께
                    // 켜져 있을 때는 무시합니다 (테마 내부에서도 다시 한번 걸러집니다).
                    pureBlack = settings.pureBlack && !settings.lightTheme
                ) {
                    MainScreen(viewModel = viewModel)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // 사용자가 설정 화면에서 "다른 앱 위에 표시" 권한을 허용하고 돌아올 수 있습니다.
        viewModel.refreshOverlayPermission()
        // 런처 롱프레스 바로가기를 등록합니다 (앱을 한 번 실행하면 자동 생성).
        com.example.service.ShortcutsHelper.install(this)
        // 홈 화면 위젯도 현재 배터리 값으로 맞춰둡니다.
        com.example.widget.ChargingWidgetProvider.requestUpdate(this)
        // 워치 앱이 마지막 값을 들고 있으면 여기서 최신으로 갱신합니다.
        com.example.wear.PhoneWearSync.requestPush(this)
    }

    override fun onResume() {
        super.onResume()
        // ironSource SDK는 포그라운드/백그라운드 전환을 직접 추적해야 합니다.
        AdManager.onResume(this)
        AdManager.loadRewarded(applicationContext)
        // 충전 오버레이(다크 전용 테마)가 전역 색을 덮어쓴 채 돌아오지 않도록
        // 재조합을 한 번 유도해 라이트 모드의 강조색 명도 보정·중립 팔레트를
        // 복원합니다.
        paletteRevision++
    }

    override fun onPause() {
        super.onPause()
        AdManager.onPause(this)
        // 충전 애니메이션 화면(다른 Activity)이 광고를 차단한 상태로 넘어왔을 수 있으므로 해제합니다.
        AdManager.setCoreFeatureBusy(false)
    }
}
