package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ─────────────────────────────────────────────────────────────────
// 강조색(accent) 테마
//
// 앱 전체가 네온 팔레트를 쓰기 때문에 색 상수 9종이 UI 파일 6개에서
// 168회 참조됩니다. 사용자 강조색을 적용하려면 이 값들이 런타임에
// 교체되어야 하므로 val 대신 var 를 사용합니다.
//
// 적용 방식은 MyApplicationTheme 이 진입점에서 AccentPalette.apply() 로
// 값을 덮어쓴 뒤, 하위 모든 컴포저블이 이 값을 읽는 구조입니다.
// MyApplicationTheme 이 recompose 되면 하위도 전부 다시 그려집니다.
//
// ⚠️ 단점: 전역 가변 상태라 Compose 가 값 변화를 직접 관찰하지는 못합니다.
//    설정 변경 시 테마가 재조합되도록 MainScreen 이 설정 흐름을 상태로 읽고
//    MyApplicationTheme 에 전달합니다 (그래야 안전합니다).
// ─────────────────────────────────────────────────────────────────

/** 강조색 프리셋. 사용자가 이 중 하나를 고릅니다. */
data class AccentPalette(
    val cyan: Color,
    val cyanDark: Color,
    val cyanContainer: Color,
    val amber: Color,
    val amberDark: Color,
    val amberContainer: Color,
    val green: Color,
    val greenDark: Color,
    val purple: Color
) {
    companion object {
        /** 기본 네온 시안 */
        val Default = AccentPalette(
            cyan = Color(0xFF00E5FF),
            cyanDark = Color(0xFF00B0FF),
            cyanContainer = Color(0xFF004D61),
            amber = Color(0xFFFFD600),
            amberDark = Color(0xFFFFAB00),
            amberContainer = Color(0xFF664D00),
            green = Color(0xFF00E676),
            greenDark = Color(0xFF00C853),
            purple = Color(0xFFD500F9)
        )

        /** 마젠타/핑크 — 복잡한 앱 아이콘 배경 위에서 대비가 큽니다. */
        val Magenta = AccentPalette(
            cyan = Color(0xFFFF2D92),
            cyanDark = Color(0xFFE5006E),
            cyanContainer = Color(0xFF5A0025),
            amber = Color(0xFFFFB300),
            amberDark = Color(0xFFE09600),
            amberContainer = Color(0xFF5A3D00),
            green = Color(0xFF00E5A0),
            greenDark = Color(0xFF00C484),
            purple = Color(0xFFB388FF)
        )

        /** 보라/인디고 — 차분한 톤을 선호하는 경우 */
        val Violet = AccentPalette(
            cyan = Color(0xFF9D7BFF),
            cyanDark = Color(0xFF7E5BFF),
            cyanContainer = Color(0xFF2E1A5E),
            amber = Color(0xFFFFC94D),
            amberDark = Color(0xFFE8B230),
            amberContainer = Color(0xFF5C4300),
            green = Color(0xFF4ADE80),
            greenDark = Color(0xFF22C55E),
            purple = Color(0xFFE879F9)
        )

        /** 라임/민트 — 밝은 배경에서도 잘 보입니다. */
        val Lime = AccentPalette(
            cyan = Color(0xFF76FF03),
            cyanDark = Color(0xFF5BD600),
            cyanContainer = Color(0xFF274800),
            amber = Color(0xFFFFE082),
            amberDark = Color(0xFFEFC55B),
            amberContainer = Color(0xFF5A4A00),
            green = Color(0xFF00E676),
            greenDark = Color(0xFF00C853),
            purple = Color(0xFFEA80FC)
        )

        /** 오렌지/웜톤 */
        val Ember = AccentPalette(
            cyan = Color(0xFFFF8A3D),
            cyanDark = Color(0xFFF26D1B),
            cyanContainer = Color(0xFF5C2A00),
            amber = Color(0xFFFFD54F),
            amberDark = Color(0xFFFFC107),
            amberContainer = Color(0xFF5E4A00),
            green = Color(0xFF6EE7A8),
            greenDark = Color(0xFF34C77B),
            purple = Color(0xFFC77DFF)
        )

        /** 완충 상태용: 눈부신 네온 대신 안정적인 그린 톤을 사용합니다. */
        val FullyCharged = AccentPalette(
            cyan = Color(0xFF5EE6A8),
            cyanDark = Color(0xFF28B978),
            cyanContainer = Color(0xFF123D2B),
            amber = Color(0xFFA7F3D0),
            amberDark = Color(0xFF5ACF91),
            amberContainer = Color(0xFF1A4A34),
            green = Color(0xFF86EFAC),
            greenDark = Color(0xFF35B86A),
            purple = Color(0xFF9DE8C1)
        )

        val ALL = listOf(Default, Magenta, Violet, Lime, Ember)

        /** 프리셋 이름을 안정적으로 저장하기 위한 키 */
        fun keyOf(palette: AccentPalette): String = when (palette) {
            Default -> "cyan"
            Magenta -> "magenta"
            Violet -> "violet"
            Lime -> "lime"
            Ember -> "ember"
            else -> "cyan"
        }

        fun fromKey(key: String?, customArgb: Long = 0xFF00E5FF): AccentPalette = when (key) {
            "magenta" -> Magenta
            "violet" -> Violet
            "lime" -> Lime
            "ember" -> Ember
            "custom" -> custom(Color(customArgb.toInt()))
            else -> Default
        }

        /**
         * 한 가지 사용자 선택색으로부터 대비가 유지되는 팔레트를 만듭니다.
         * 같은 계열을 쓰되 명도만 달리해 버튼·배지·컨테이너가 섞이지 않게 합니다.
         */
        fun custom(base: Color): AccentPalette {
            fun mix(to: Color, amount: Float) = androidx.compose.ui.graphics.lerp(base, to, amount)
            return AccentPalette(
                cyan = base,
                cyanDark = mix(Color.Black, 0.28f),
                cyanContainer = mix(Color.Black, 0.68f),
                amber = mix(Color.White, 0.22f),
                amberDark = mix(Color.Black, 0.12f),
                amberContainer = mix(Color.Black, 0.58f),
                green = mix(Color.White, 0.12f),
                greenDark = mix(Color.Black, 0.18f),
                purple = mix(Color.White, 0.34f),
            )
        }
    }
}

/**
 * 라이트 모드용 명도 보정 — 다크 모드에서는 절대 부르지 않습니다.
 *
 * 네온 원색은 흰 배경 위에서 대비가 1.3~1.6:1 로 떨어져 글자·아이콘·
 * 테두리가 거의 보이지 않습니다. 검정 쪽으로 45% 를 섞어 4.5:1 이상을
 * 확보합니다. 다크 배경에서는 이 보정을 거치면 어두워지므로 반드시
 * `darkTheme` 일 때만 원본 팔레트를 씁니다.
 *
 * 컨테이너 색(cyanContainer 등)은 원래도 어두워 그대로 둡니다.
 */
fun AccentPalette.darkenedForLight(): AccentPalette {
    fun dark(c: Color) = androidx.compose.ui.graphics.lerp(c, Color.Black, 0.45f)
    return AccentPalette(
        cyan = dark(cyan),
        cyanDark = dark(cyanDark),
        cyanContainer = cyanContainer,
        amber = dark(amber),
        amberDark = dark(amberDark),
        amberContainer = amberContainer,
        green = dark(green),
        greenDark = dark(greenDark),
        purple = dark(purple)
    )
}

/** 두 팔레트 사이의 색을 보간해 상태 전환을 부드럽게 만듭니다. */
fun AccentPalette.interpolateTo(target: AccentPalette, fraction: Float): AccentPalette {
    fun blend(from: Color, to: Color) = androidx.compose.ui.graphics.lerp(from, to, fraction)
    return AccentPalette(
        cyan = blend(cyan, target.cyan), cyanDark = blend(cyanDark, target.cyanDark),
        cyanContainer = blend(cyanContainer, target.cyanContainer), amber = blend(amber, target.amber),
        amberDark = blend(amberDark, target.amberDark), amberContainer = blend(amberContainer, target.amberContainer),
        green = blend(green, target.green), greenDark = blend(greenDark, target.greenDark),
        purple = blend(purple, target.purple)
    )
}

// Electric High-Tech Palette
// (앱 시작 시 AccentPalette.apply() 로 사용자 선택이 덮어씁니다)
var ElectricCyan = AccentPalette.Default.cyan
var ElectricCyanDark = AccentPalette.Default.cyanDark
var ElectricCyanContainer = AccentPalette.Default.cyanContainer

var ElectricAmber = AccentPalette.Default.amber
var ElectricAmberDark = AccentPalette.Default.amberDark
var ElectricAmberContainer = AccentPalette.Default.amberContainer

var ElectricGreen = AccentPalette.Default.green
var ElectricGreenDark = AccentPalette.Default.greenDark

var ElectricPurple = AccentPalette.Default.purple

// 중립 색은 강조색과 무관하지만, 라이트 모드에서는 밝은 팔레트로 바뀝니다.
// MyApplicationTheme 이 darkTheme 에 맞춰 applyNeutralPalette() 를 부릅니다.
// (var 인 이유는 AccentPalette.apply() 와 같은 방식 — 전역 상수를 교체하고
//  하위 컴포저블이 그 값을 그대로 읽습니다. 테마가 재조합되면 다시 적용됩니다.)
var Slate950 = DarkNeutrals.slate950
var Slate900 = DarkNeutrals.slate900
var Slate800 = DarkNeutrals.slate800
var Slate700 = DarkNeutrals.slate700
var Slate600 = DarkNeutrals.slate600
var Slate400 = DarkNeutrals.slate400
var Slate200 = DarkNeutrals.slate200
var Slate50 = DarkNeutrals.slate50

/**
 * 두 모드의 중립 팔레트가 같은 "자리(역할)"를 공유하도록 합니다.
 * [applyNeutralPalette] 가 두 객체를 한 타입으로 다룰 수 있게 하는 장치입니다.
 */
private interface NeutralPalette {
    val slate950: Color
    val slate900: Color
    val slate800: Color
    val slate700: Color
    val slate600: Color
    val slate400: Color
    val slate200: Color
    val slate50: Color
}

/** 다크 모드 중립 팔레트 (기본값). */
private object DarkNeutrals : NeutralPalette {
    override val slate950 = Color(0xFF0A0F1D)
    override val slate900 = Color(0xFF0F172A)
    override val slate800 = Color(0xFF1E293B)
    override val slate700 = Color(0xFF334155)
    override val slate600 = Color(0xFF475569)
    override val slate400 = Color(0xFF94A3B8)
    override val slate200 = Color(0xFFE2E8F0)
    override val slate50 = Color(0xFFF8FAFC)
}

/**
 * 라이트 모드 중립 팔레트 — 이름의 "자리(역할)"는 다크와 같습니다.
 *
 * - 400/600: 본문보다 흐린 글자 → 밝은 배경에서는 더 진해야 대비가 같습니다.
 *   (다크에서는 400 이 600보다 밝으므로, 라이트에서는 400 이 600보다 어둡습니다.)
 * - 700/800: 테두리·비활성 트랙·구분선 → 밝은 배경에서는 더 옅습니다.
 * - 900: 표면(다이얼 본체·다이얼로그 컨테이너) → 흰색 계열.
 * - 200/50: 다크에서 "밝은 글자" 자리 → 라이트에서는 "어두운 글자".
 *
 * Slate950 만 두 모드 모두 진하게 둡니다 — 다크 전용 미리보기 배경
 * (위젯 스킨 미리보기)으로 쓰이기 때문입니다. 강조색 위에 얹는 글자는
 * `colorScheme.onPrimary` 로 따로 관리합니다. 라이트 모드에서 강조색이
 * 명도를 낮추므로 잉크 색도 함께 달라져야 하기 때문입니다.
 */
private object LightNeutrals : NeutralPalette {
    override val slate950 = Color(0xFF0A0F1D)
    override val slate900 = Color(0xFFFFFFFF)
    override val slate800 = Color(0xFFE2E8F0)
    override val slate700 = Color(0xFFCBD5E1)
    override val slate600 = Color(0xFF64748B)
    override val slate400 = Color(0xFF475569)
    override val slate200 = Color(0xFF334155)
    override val slate50 = Color(0xFF0F172A)
}

/**
 * 순수 검정(AMOLED) 다크 팔레트 — [DarkNeutrals] 의 배경 단계만 검정으로 내립니다.
 *
 * - 950/900: 앱 배경·표면 → 순수 검정 (#000000). AMOLED 에서 픽셀 소등.
 * - 800: 카드 → 아주 미세하게 떠 있는 #121212 (완전 검정과의 경계 유지).
 * - 700: 테두리·구분선 → #2B2B2B (검정 위에서 여전히 보이도록).
 * - 글자/강조 역할(600/400/200/50)은 다크와 동일 — 대비가 이미 맞습니다.
 */
private object PureBlackNeutrals : NeutralPalette {
    override val slate950 = Color.Black
    override val slate900 = Color.Black
    override val slate800 = Color(0xFF121212)
    override val slate700 = Color(0xFF2B2B2B)
    override val slate600 = DarkNeutrals.slate600
    override val slate400 = DarkNeutrals.slate400
    override val slate200 = DarkNeutrals.slate200
    override val slate50 = DarkNeutrals.slate50
}

/** 현재 모드의 중립 팔레트를 전역 색 상수에 적용합니다.
 *  [pureBlack] 은 다크일 때만 의미가 있습니다 — 라이트에서는 LightNeutrals 를 씁니다. */
fun applyNeutralPalette(dark: Boolean, pureBlack: Boolean = false) {
    val palette = when {
        !dark -> LightNeutrals
        pureBlack -> PureBlackNeutrals
        else -> DarkNeutrals
    }
    Slate950 = palette.slate950
    Slate900 = palette.slate900
    Slate800 = palette.slate800
    Slate700 = palette.slate700
    Slate600 = palette.slate600
    Slate400 = palette.slate400
    Slate200 = palette.slate200
    Slate50 = palette.slate50
}

/** 선택된 팔레트를 전역 색 상수에 반영합니다. */
fun AccentPalette.apply() {
    ElectricCyan = cyan
    ElectricCyanDark = cyanDark
    ElectricCyanContainer = cyanContainer
    ElectricAmber = amber
    ElectricAmberDark = amberDark
    ElectricAmberContainer = amberContainer
    ElectricGreen = green
    ElectricGreenDark = greenDark
    ElectricPurple = purple
}
