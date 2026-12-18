package com.steplock.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 화면이 쓰는 색 한 벌. 라이트와 다크가 같은 이름을 갖고, [StepLockTheme] 이
 * 시스템 설정에 맞는 쪽을 [LocalSlPalette] 로 내려 줍니다.
 *
 * 시안은 OKLCH 로 정의되어 있어 sRGB 변환값 옆에 원본 토큰을 남깁니다.
 */
@Immutable
class SlPalette(
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val border: Color,
    val borderStrong: Color,
    val trackOff: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val brand: Color,
    val brandInk: Color,
    val brandDeep: Color,
    val onBrand: Color,
    val brandTint: Color,
    val brandTintAlt: Color,
    val amber: Color,
    val amberSurface: Color,
    val amberBorder: Color,
    val amberText: Color,
    val amberSubText: Color,
    val onAmber: Color,
    val error: Color,
    val onError: Color,
    val shadow: Color,
    val mascotBody: Color,
    val mascotShade: Color,
    val mascotEye: Color,
    val success: Color,
    val successTint: Color,
)

/**
 * 라이트 — 옅은 회색 바탕 위 흰 묶음, 진한 회색 글자, 강조는 **주황 하나**.
 *
 * 내용은 흰 묶음(모서리 24)으로 나누고, 묶음 사이는 바탕 회색이 띄웁니다. 주황은 지금 할
 * 일 · 주요 버튼 · 진행에만 씁니다. 주황 버튼 위 글자는 흰색이며 4.6:1 입니다.
 * "채웠어요"만 초록([success])으로 말합니다.
 */
val LightPalette = SlPalette(
    background = Color(0xFFF1F4F7), // oklch(96.6% 0.005 255) 옅은 회색 바탕
    surface = Color(0xFFFFFFFF), // oklch(100% 0 0) 흰 묶음
    surfaceAlt = Color(0xFFEDF0F4), // oklch(95.5% 0.006 255) 묶음 안 칸
    border = Color(0xFFE7EAED), // oklch(93.5% 0.006 255)
    borderStrong = Color(0xFFC6CBD1), // oklch(84% 0.01 255)
    trackOff = Color(0xFFE5E8ED), // oklch(93% 0.007 255) 진행 막대 빈 곳
    textPrimary = Color(0xFF1A2029), // oklch(24% 0.02 260) 흰 위 16:1
    textSecondary = Color(0xFF5C646F), // oklch(50% 0.02 255) 흰 위 6.0:1
    textTertiary = Color(0xFF626A73), // oklch(52% 0.018 255) 바탕 위 5.0:1
    brand = Color(0xFFCE4714), // oklch(58% 0.18 38) 주황 — 흰 글자 4.6:1
    brandInk = Color(0xFFB54016), // oklch(53% 0.16 38) 주황 글자 — 바탕 위 5.1:1
    brandDeep = Color(0xFF922F0A), // oklch(45% 0.14 38)
    onBrand = Color(0xFFFFFDFB), // oklch(99.5% 0.004 45)
    brandTint = Color(0xFFFFE0D2), // oklch(93% 0.04 45)
    brandTintAlt = Color(0xFFFFEAE0), // oklch(95.5% 0.03 45)
    amber = Color(0xFF282E38), // oklch(30% 0.02 260) 잠김 = 진한 회색
    amberSurface = Color(0xFFEDF0F4), // oklch(95.5% 0.006 255)
    amberBorder = Color(0xFFE7EAED), // oklch(93.5% 0.006 255)
    amberText = Color(0xFF1A2029), // oklch(24% 0.02 260)
    amberSubText = Color(0xFF5C646F), // oklch(50% 0.02 255)
    onAmber = Color(0xFFFCFEFF), // oklch(99.5% 0.003 255)
    error = Color(0xFFCC272E), // oklch(55% 0.2 25) 흰 위 5.4:1
    onError = Color(0xFFFFFCFC), // oklch(99.5% 0.004 25)
    shadow = Color(0xFF272E38), // oklch(30% 0.02 255)
    mascotBody = Color(0xFFE65719), // oklch(64% 0.19 40)
    mascotShade = Color(0xFFB13C11), // oklch(52% 0.16 38)
    mascotEye = Color(0xFF1A2029), // oklch(24% 0.02 260)
    success = Color(0xFF187C49), // oklch(52% 0.12 155) 채움 초록 — 바탕 위 4.7:1
    successTint = Color(0xFFE1F7E7), // oklch(95.5% 0.03 155)
)

/**
 * 다크 — 눈이 편한 짙은 회색(밝기 20%)과 한 단계 밝은 묶음(24.5%).
 *
 * 라이트를 뒤집지 않았습니다. 글자는 순백이 아닌 93%, 주황 글자는 밝기를 올리고 채도를
 * 내려 형광처럼 뜨지 않게 했습니다. 버튼의 주황은 흰 글자 대비 때문에 라이트와 같습니다.
 */
val DarkPalette = SlPalette(
    background = Color(0xFF13161B), // oklch(20% 0.01 255) 짙은 회색 — 검정 아님
    surface = Color(0xFF1D2126), // oklch(24.5% 0.012 255) 묶음
    surfaceAlt = Color(0xFF262A30), // oklch(28.5% 0.012 255)
    border = Color(0xFF2C3136), // oklch(31% 0.012 255)
    borderStrong = Color(0xFF484E55), // oklch(42% 0.014 255)
    trackOff = Color(0xFF34383E), // oklch(34% 0.012 255)
    textPrimary = Color(0xFFE5E8EC), // oklch(93% 0.006 255) 13:1
    textSecondary = Color(0xFFACB2B9), // oklch(76% 0.012 255) 7.6:1
    textTertiary = Color(0xFF8D939A), // oklch(66% 0.012 255) 5.2:1
    brand = Color(0xFFCE4714), // oklch(58% 0.18 38) 버튼 — 흰 글자 4.6:1
    brandInk = Color(0xFFF59569), // oklch(76% 0.13 45) 주황 글자 7.2:1
    brandDeep = Color(0xFFFCB997), // oklch(84% 0.09 48)
    onBrand = Color(0xFFFFFDFB), // oklch(99.5% 0.004 45)
    brandTint = Color(0xFF43251A), // oklch(30% 0.05 40)
    brandTintAlt = Color(0xFF371F17), // oklch(27% 0.04 40)
    amber = Color(0xFFDBDEE2), // oklch(90% 0.006 255)
    amberSurface = Color(0xFF262A30), // oklch(28.5% 0.012 255)
    amberBorder = Color(0xFF2C3136), // oklch(31% 0.012 255)
    amberText = Color(0xFFE5E8EC), // oklch(93% 0.006 255)
    amberSubText = Color(0xFFACB2B9), // oklch(76% 0.012 255)
    onAmber = Color(0xFF13161B), // oklch(20% 0.01 255)
    error = Color(0xFFF17074), // oklch(70% 0.16 20)
    onError = Color(0xFF221010), // oklch(20% 0.03 20)
    shadow = Color(0xFF020306), // oklch(10% 0.01 255)
    mascotBody = Color(0xFFEC6E38), // oklch(68% 0.17 42)
    mascotShade = Color(0xFFB84A27), // oklch(55% 0.15 38)
    mascotEye = Color(0xFF13161B), // oklch(20% 0.01 255)
    success = Color(0xFF6DC88F), // oklch(76% 0.12 155) 7.9:1
    successTint = Color(0xFF152C1E), // oklch(27% 0.04 155)
)

val LocalSlPalette = staticCompositionLocalOf { LightPalette }

/**
 * 색 토큰. 이름은 그대로 두고 값만 테마를 따라 바뀝니다 — 화면 코드는
 * `SlColor.Background` 처럼 예전과 똑같이 씁니다.
 *
 * 컴포저블 안에서만 읽을 수 있습니다. `Canvas { }` 처럼 그리기 블록 안에서
 * 쓰려면 블록 밖에서 먼저 꺼내 두세요.
 */
object SlColor {
    val Background: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.background
    val Surface: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.surface
    val SurfaceAlt: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.surfaceAlt
    val Border: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.border
    val BorderStrong: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.borderStrong
    val TrackOff: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.trackOff
    val TextPrimary: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.textPrimary
    val TextSecondary: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.textSecondary
    val TextTertiary: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.textTertiary
    val Brand: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.brand
    val BrandInk: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.brandInk
    val BrandDeep: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.brandDeep
    val OnBrand: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.onBrand
    val BrandTint: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.brandTint
    val BrandTintAlt: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.brandTintAlt
    val Amber: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.amber
    val AmberSurface: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.amberSurface
    val AmberBorder: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.amberBorder
    val AmberText: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.amberText
    val AmberSubText: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.amberSubText
    val OnAmber: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.onAmber
    val Error: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.error
    val OnError: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.onError
    val Shadow: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.shadow
    val MascotBody: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.mascotBody
    val MascotShade: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.mascotShade
    val MascotEye: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.mascotEye
    val Success: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.success
    val SuccessTint: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.successTint

    /** 앱 뱃지는 식별을 위해 각 서비스 색을 유지합니다. */
    object Social {
        val GoogleBlue = Color(0xFF4285F4)
        val GoogleGreen = Color(0xFF34A853)
        val GoogleYellow = Color(0xFFFBBC05)
        val GoogleRed = Color(0xFFEA4335)
        val Kakao = Color(0xFFF6D653) // oklch(88% 0.15 95)
        val KakaoInk = Color(0xFF362512) // oklch(28% 0.04 70)
    }

    /**
     * 잠금 화면 전용 색. 앱의 다크 모드([DarkPalette])와 별개로 **언제나** 이 색입니다 —
     * 잠금 화면은 "여기서 멈춤"을 알리는 자리라, 라이트 모드에서도 어둡게 떠야 앱과
     * 구분됩니다. 순수 검정은 쓰지 않습니다.
     */
    object Dark {
        val Background = Color(0xFF12171B) // oklch(19% 0.012 235) — 앱 다크와 같은 흑연
        val Surface = Color(0xFF1A2025)
        val SurfaceAlt = Color(0xFF222A30)
        val Border = Color(0xFF2C353C)

        val TextPrimary = Color(0xFFE9EDEF)
        val TextBright = Color(0xFFE3E8EB)
        val TextChip = Color(0xFFD6DFEC) // oklch(90% 0.02 260)
        val TextIcon = Color(0xFFB6BECB) // oklch(80% 0.02 260)
        val TextMuted = Color(0xFF9DA5B1) // oklch(72% 0.02 260)
        val TextLink = Color(0xFF9199A5) // oklch(68% 0.02 260)

        // 잠금 화면의 강조도 앱과 같은 표식 주황 하나입니다.
        val AmberTint = Color(0xFF3A2219)
        val AmberIcon = Color(0xFFF7743F)
        val AmberText = Color(0xFFFF9B72) // 바탕 위 8.9:1
        // 가장 큰 면적을 차지하는 링 — 주황을 한 단계 눌러 눈이 덜 피로합니다.
        val AmberRing = Color(0xFFE8693A)

        // "채움(달성)"은 두 번째 색 대신 밝은 흑연으로 — 주황은 "아직 가야 할 길"에만.
        val GreenTint = Color(0xFF2A333A)
        val GreenBorder = Color(0xFF46515A)
        val GreenIcon = Color(0xFFE3E8EB)
        val GreenText = Color(0xFFE3E8EB)
        val GreenDeep = Color(0xFFC14A1C)

        /** 잠금 화면의 스텝이 — 앱과 같은 주황 몸. */
        val MascotBody = Color(0xFFF7743F)
        val MascotShade = Color(0xFFC14A1C)
    }
}

