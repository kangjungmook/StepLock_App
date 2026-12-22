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
    /** 화면 바탕. */
    val background: Color,
    /** 아래에서 올라온 흰 면. */
    val surface: Color,
    /** 면 안의 칸. */
    val surfaceAlt: Color,
    val border: Color,
    val borderStrong: Color,
    /** 막대 빈 곳. */
    val trackOff: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    /** 글자가 올라가는 주황(스위치·달력). */
    val brand: Color,
    /** 글자 없는 주황(막대·링·아이콘). */
    val accent: Color,
    /** 주황 글자. */
    val brandInk: Color,
    val brandDeep: Color,
    val onBrand: Color,
    val brandTint: Color,
    val brandTintAlt: Color,
    /** 주요 버튼. */
    val action: Color,
    val onAction: Color,
    /** 링·막대 시작. */
    val gradStart: Color,
    /** 링·막대 끝. */
    val gradEnd: Color,
    /** 하늘 위 링의 빈 곳. */
    val ringTrack: Color,
    /** 홈 하늘. */
    val skyTop: Color,
    val skyMid: Color,
    /** 목표를 채운 하늘. */
    val doneTop: Color,
    val doneMid: Color,
    /** 잠금 화면 하늘. */
    val lockTop: Color,
    val lockBottom: Color,
    val error: Color,
    val onError: Color,
    /** 스텝이 그림자·스위치 손잡이. */
    val shadow: Color,
    val success: Color,
    val successTint: Color,
)

/**
 * 라이트 — 따뜻한 살구빛 하늘과 거의 흰 면, 갈색이 살짝 도는 진한 글자.
 *
 * 하늘([skyTop] → [skyMid] → [background])이 화면 위쪽을 채우고 스텝이가 그 앞에 섭니다.
 * 내용은 아래에서 올라온 면([surface]) 하나에 놓습니다. 주요 버튼은 진한 글자색
 * ([action]), 주황은 남은 양 · 진행 · 켜짐에만 씁니다. 순수 검정 · 순수 흰색은 없습니다.
 */
val LightPalette = SlPalette(
    background = Color(0xFFFBF5F1), // oklch(97.3% 0.008 55)
    surface = Color(0xFFFFFDFC), // oklch(99.6% 0.002 55)
    surfaceAlt = Color(0xFFF7EEE9), // oklch(95.5% 0.012 55)
    border = Color(0xFFEDE6E2), // oklch(93% 0.01 55)
    borderStrong = Color(0xFFCFC1B9), // oklch(82% 0.02 50)
    trackOff = Color(0xFFF1E7E1), // oklch(93.5% 0.014 55)
    textPrimary = Color(0xFF291F1B), // oklch(25% 0.018 45)
    textSecondary = Color(0xFF655852), // oklch(47% 0.02 45)
    textTertiary = Color(0xFF6F615B), // oklch(50.5% 0.02 45)
    brand = Color(0xFFCE4714), // oklch(58% 0.18 38)
    accent = Color(0xFFE65719), // oklch(64% 0.19 40)
    brandInk = Color(0xFFAA3606), // oklch(50% 0.16 38)
    brandDeep = Color(0xFF8F2C05), // oklch(44% 0.14 38)
    onBrand = Color(0xFFFFFDFB), // oklch(99.5% 0.004 45)
    brandTint = Color(0xFFFFDDC6), // oklch(92% 0.05 55)
    brandTintAlt = Color(0xFFFFECDD), // oklch(95.5% 0.03 60)
    action = Color(0xFF291F1B), // oklch(25% 0.018 45)
    onAction = Color(0xFFFBF8F5), // oklch(98% 0.005 55)
    gradStart = Color(0xFFFAB45F), // oklch(82% 0.13 70)
    gradEnd = Color(0xFFE3531A), // oklch(63% 0.19 39)
    ringTrack = Color(0xFFFFFBF6), // oklch(99% 0.008 60)
    skyTop = Color(0xFFFFD0AF), // oklch(89% 0.07 56)
    skyMid = Color(0xFFFFECDC), // oklch(95.5% 0.03 62)
    doneTop = Color(0xFFFCB775), // oklch(83% 0.115 64)
    doneMid = Color(0xFFFFE1C2), // oklch(93% 0.055 66)
    lockTop = Color(0xFFFDD5B7), // oklch(90% 0.06 60)
    lockBottom = Color(0xFFFCBA89), // oklch(84% 0.1 58)
    error = Color(0xFFC2272D), // oklch(53% 0.19 25)
    onError = Color(0xFFFFFCFC), // oklch(99.5% 0.004 25)
    shadow = Color(0xFF7B290C), // oklch(40% 0.12 38)
    success = Color(0xFF156F41), // oklch(48% 0.11 155)
    successTint = Color(0xFFDDF6E4), // oklch(95% 0.035 155)
)

/**
 * 다크 — 갈색이 살짝 도는 짙은 회색. 라이트를 뒤집지 않고 역할마다 다시 골랐습니다.
 *
 * 하늘은 해 진 뒤의 낮은 노을(밝기 34% → 26%)이라 눈부시지 않고, 주요 버튼은 순백 대신
 * 한 단계 눌러 둔 크림색입니다. 주황은 채도를 내려 형광처럼 뜨지 않게 했습니다.
 */
val DarkPalette = SlPalette(
    background = Color(0xFF1A1614), // oklch(20.5% 0.008 50)
    surface = Color(0xFF251F1C), // oklch(24.5% 0.01 50)
    surfaceAlt = Color(0xFF302A26), // oklch(29% 0.012 50)
    border = Color(0xFF362F2B), // oklch(31% 0.012 50)
    borderStrong = Color(0xFF5A504B), // oklch(44% 0.016 50)
    trackOff = Color(0xFF3E3632), // oklch(34% 0.014 50)
    textPrimary = Color(0xFFECE7E3), // oklch(93% 0.008 60)
    textSecondary = Color(0xFFBCB2AC), // oklch(77% 0.014 55)
    textTertiary = Color(0xFFA39993), // oklch(69% 0.014 55)
    brand = Color(0xFFE56731), // oklch(66% 0.17 42)
    accent = Color(0xFFE56731), // oklch(66% 0.17 42)
    brandInk = Color(0xFFF79F6C), // oklch(78% 0.125 50)
    brandDeep = Color(0xFFFCBF95), // oklch(85% 0.09 55)
    onBrand = Color(0xFF190F0A), // oklch(18% 0.02 45)
    brandTint = Color(0xFF4B2D1F), // oklch(33% 0.05 45)
    brandTintAlt = Color(0xFF38271E), // oklch(29% 0.03 48)
    action = Color(0xFFE5D8CE), // oklch(89% 0.02 60)
    onAction = Color(0xFF241A16), // oklch(23% 0.018 45)
    gradStart = Color(0xFFF1AF64), // oklch(80% 0.12 68)
    gradEnd = Color(0xFFE56731), // oklch(66% 0.17 42)
    ringTrack = Color(0xFF382E28), // oklch(31% 0.018 50)
    skyTop = Color(0xFF4E2F22), // oklch(34% 0.05 45)
    skyMid = Color(0xFF2E211A), // oklch(26% 0.024 48)
    doneTop = Color(0xFF643D20), // oklch(40% 0.07 55)
    doneMid = Color(0xFF372419), // oklch(28% 0.035 52)
    lockTop = Color(0xFF33221A), // oklch(27% 0.03 48)
    lockBottom = Color(0xFF5E3722), // oklch(38% 0.065 48)
    error = Color(0xFFEF7E7C), // oklch(72% 0.14 22)
    onError = Color(0xFF221010), // oklch(20% 0.03 20)
    shadow = Color(0xFF090504), // oklch(12% 0.01 45)
    success = Color(0xFF78C995), // oklch(77% 0.11 155)
    successTint = Color(0xFF182F20), // oklch(28% 0.04 155)
)

val LocalSlPalette = staticCompositionLocalOf { LightPalette }

/**
 * 색 토큰. 화면 코드는 `SlColor.Background` 처럼 이름으로만 쓰고, 값은 테마를 따라 바뀝니다.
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
    val Accent: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.accent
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
    val Action: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.action
    val OnAction: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.onAction
    val GradStart: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.gradStart
    val GradEnd: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.gradEnd
    val RingTrack: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.ringTrack
    val SkyTop: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.skyTop
    val SkyMid: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.skyMid
    val DoneTop: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.doneTop
    val DoneMid: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.doneMid
    val LockTop: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.lockTop
    val LockBottom: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.lockBottom
    val Error: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.error
    val OnError: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.onError
    val Shadow: Color
        @Composable @ReadOnlyComposable get() = LocalSlPalette.current.shadow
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
}
