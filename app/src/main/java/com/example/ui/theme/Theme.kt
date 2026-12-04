package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DefaultDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF0A0F1D),
    primaryContainer = ElectricCyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = ElectricAmber,
    onSecondary = Color(0xFF0A0F1D),
    secondaryContainer = ElectricAmberContainer,
    onSecondaryContainer = ElectricAmber,
    tertiary = ElectricGreen,
    onTertiary = Color(0xFF0A0F1D),
    background = Color(0xFF0A0F1D),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0F172A),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFE2E8F0),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B)
)

private val DefaultLightColorScheme = lightColorScheme(
    primary = Color(0xFF007A8C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB8EAFF),
    onPrimaryContainer = Color(0xFF001F28),
    secondary = Color(0xFF805600),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDF9E),
    onSecondaryContainer = Color(0xFF2B1700),
    tertiary = Color(0xFF006D37),
    onTertiary = Color.White,
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF334155),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0)
)

/**
 * 강조색 팔레트로 색상 스킴을 만듭니다.
 *
 * 스킴도 함수로 만들어야 합니다 — 팔레트가 바뀔 때 스킴이 갱신되도록.
 */
private fun darkSchemeOf(palette: AccentPalette) = darkColorScheme(
    primary = palette.cyan,
    onPrimary = Color(0xFF0A0F1D),
    primaryContainer = palette.cyanContainer,
    onPrimaryContainer = palette.cyan,
    secondary = palette.amber,
    onSecondary = Color(0xFF0A0F1D),
    secondaryContainer = palette.amberContainer,
    onSecondaryContainer = palette.amber,
    tertiary = palette.green,
    onTertiary = Color(0xFF0A0F1D),
    background = Color(0xFF0A0F1D),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0F172A),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFE2E8F0),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B)
)

private fun lightSchemeOf(palette: AccentPalette) = lightColorScheme(
    // 단순히 palette.cyanDark 를 쓰면 2.4:1 로 흰 배경에 묻힙니다.
    // darkenedForLight() 를 거친 값이 들어오므로 그대로 써도 4.5:1 이상입니다.
    primary = palette.cyanDark,
    onPrimary = Color.White,
    // 컨테이너는 밝은 틴트, 글자는 어두운 잉크 (기본 팔레트는 어두워 대비가 없습니다).
    primaryContainer = androidx.compose.ui.graphics.lerp(palette.cyan, Color.White, 0.85f),
    onPrimaryContainer = palette.cyanDark,
    secondary = palette.amberDark,
    onSecondary = Color.White,
    secondaryContainer = androidx.compose.ui.graphics.lerp(palette.amber, Color.White, 0.85f),
    onSecondaryContainer = palette.amberDark,
    tertiary = palette.greenDark,
    onTertiary = Color.White,
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF334155),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0)
)

/**
 * 앱 테마.
 *
 * [accent] 를 바꾸면 전역 색 상수와 MaterialTheme 스킴이 함께 갱신됩니다.
 * 호출부(MainActivity)가 설정 값을 상태로 읽어 넘겨주므로, 강조색을 바꾸면
 * 이 컴포저블과 그 아래 전부가 다시 그려집니다.
 *
 * @param dynamicColor Android 12(Material You) 배경색을 쓸지 여부.
 *   켜면 브랜드 색이 기기 월피퍼 색으로 바뀝니다. 앱 정체성을 유지하려면 꺼 두세요.
 * @param highContrast 대비를 올립니다. 저视力 사용자와 밝은 햇빛 아래를 위한 옵션입니다.
 * @param applyNeutrals 중립(회색) 전역 색 상수도 함께 교체할지 여부.
 *   기본값은 true 입니다. 충전 애니메이션 오버레이처럼 "항상 다크"로
 *   그려야 하는 화면은 false 를 넘겨 전역 상태를 건드리지 않습니다.
 * @param pureBlack 순수 검정(AMOLED) 모드. 다크일 때만 적용되어
 *   배경·표면을 #000000 으로 내립니다. 라이트 모드와 함께 켜져 있어도
 *   무시됩니다.
 */
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    highContrast: Boolean = false,
    accent: AccentPalette = AccentPalette.Default,
    applyNeutrals: Boolean = true,
    pureBlack: Boolean = false,
    content: @Composable () -> Unit,
) {
    // 전역 색 상수에 사용자 선택을 반영합니다.
    // 하위 168개 참조 지점이 이 값을 그대로 읽습니다.
    // 라이트 모드에서는 흰 배경 대비를 위해 강조색 명도를 낮춰 적용합니다.
    // (충전 오버레이는 darkTheme = true 를 넘기므로 네온 원본이 유지됩니다.)
    val appliedAccent = if (darkTheme) accent else accent.darkenedForLight()
    appliedAccent.apply()
    // 중립 색도 모드에 맞춰 교체합니다 (라이트 모드 / 순수 검정).
    val effectivePureBlack = pureBlack && darkTheme
    if (applyNeutrals) applyNeutralPalette(darkTheme, effectivePureBlack)

    val context = LocalContext.current
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val baseScheme = when {
        dynamicColor && supportsDynamic ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

        darkTheme -> darkSchemeOf(appliedAccent)
        else -> lightSchemeOf(appliedAccent)
    }

    // 순수 검정(AMOLED): 다크일 때만 배경·표면·구분선 단계를 #000000 으로 내립니다.
    // Material You 스킴도 같은 규칙을 적용합니다 — 사용자가 "검정"을 택했으면
    // 월피퍼 유래 배경색보다 검정이 우선입니다.
    val blackScheme = if (effectivePureBlack) {
        baseScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceVariant = Color(0xFF121212),
            outlineVariant = Color(0xFF2B2B2B)
        )
    } else baseScheme

    // 고대비는 색 자체를 어둡게/밝게 조정하는 게 아니라, 대비가 낮은
    // 보조 역할 색만 단계적으로 분리해 줍니다. 그러면 어떤 팔레트에서도
    // 텍스트가 배경에 묻히지 않습니다.
    val colorScheme = if (highContrast) blackScheme.boostContrast(darkTheme) else blackScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapeScheme,
        content = content
    )
}

/**
 * 표면 역할 색을 단계적으로 분리합니다.
 *
 * Material 3 의 `surfaceContainer*` 역할은 카드가 층층이 쌓인 화면에서
 * 깊이감을 만듭니다. 이 앱은 다크 배경 위의 네온 UI 라 카드가 전부 같은
 * 회색이라 평평해 보였습니다. 여기서 역할을 나눠서 카드·시트가
 * 실제로 "떠 있는" 것처럼 보이게 합니다.
 *
 * 다크에서는 밝은 방향으로, 라이트에서는 어두운 방향으로 단계화합니다.
 */
private fun ColorScheme.boostContrast(dark: Boolean): ColorScheme = if (dark) {
    copy(
        surface = Slate900,
        surfaceContainerLowest = Slate950,
        surfaceContainerLow = Slate800,
        surfaceContainer = Slate800,
        surfaceContainerHigh = Slate700,
        surfaceContainerHighest = Slate700,
        surfaceBright = Slate700,
        surfaceDim = Slate950,
    )
} else {
    copy(
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF1F5F9),
        surfaceContainer = Color(0xFFEDF2F7),
        surfaceContainerHigh = Color(0xFFE2E8F0),
        surfaceContainerHighest = Color(0xFFCBD5E1),
    )
}