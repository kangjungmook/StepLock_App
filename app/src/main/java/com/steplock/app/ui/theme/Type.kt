package com.steplock.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.steplock.app.R

/**
 * 본문·제목·숫자 글꼴 하나 — StepLock Sans.
 *
 * Pretendard(SIL OFL 1.1)를 라틴 + KS X 1001 한글 2,350자로 줄여 번들한 글꼴입니다.
 * 줄인 판은 원래 이름을 쓸 수 없어서(예약 글꼴 이름 조항) 이름만 바꿨습니다 — 라이선스는
 * `assets/licenses/` 에 있습니다. 2,350자 밖의 드문 글자는 시스템 글꼴로 그려집니다.
 *
 * 둥글고 단정한 고딕이라 큰 굵은 문장 · 큰 숫자가 부드럽게 읽힙니다. 숫자도 같은 글꼴에
 * 고정폭 숫자(tnum)만 켜서 씁니다.
 */
val SlSans = FontFamily(
    Font(R.font.steplock_sans_regular, FontWeight.Normal),
    Font(R.font.steplock_sans_medium, FontWeight.Medium),
    Font(R.font.steplock_sans_semibold, FontWeight.SemiBold),
    Font(R.font.steplock_sans_bold, FontWeight.Bold),
    Font(R.font.steplock_sans_extrabold, FontWeight.ExtraBold),
    // Black 을 요청한 스타일도 가장 굵은 굵기로.
    Font(R.font.steplock_sans_extrabold, FontWeight.Black),
)

val PlexSansKr = SlSans
val Numeral = SlSans

/** 예전 이름을 쓰는 코드를 위해 남겨 둡니다. */
val NotoSansKr = SlSans

private fun slStyle(
    weight: FontWeight,
    size: Float,
    lineHeight: Float = size * 1.35f,
    letterSpacing: Float = 0f,
) = TextStyle(
    fontFamily = SlSans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None,
    ),
    lineBreak = PHRASE_BREAK,
    // 낱말 단위 줄바꿈은 글의 언어를 알아야 합니다. 폰 언어가 영어여도 앱 글은 한국어입니다.
    localeList = LocaleList("ko-KR"),
)

/**
 * "멈추지 않 / 아요"처럼 낱말 한가운데에서 줄이 바뀌지 않게 합니다. 안드로이드 13부터
 * 듣고, 그 아래에서는 시스템이 하던 대로 나눕니다.
 */
private val PHRASE_BREAK: LineBreak
    get() = LineBreak(
        strategy = LineBreak.Strategy.HighQuality,
        strictness = LineBreak.Strictness.Strict,
        wordBreak = LineBreak.WordBreak.Phrase,
    )

private fun numeralStyle(weight: FontWeight, size: Float, lineHeight: Float) =
    slStyle(weight, size, lineHeight).copy(
        fontFamily = Numeral,
        // 자릿수가 바뀌어도 숫자 폭이 같아 카운트다운이 흔들리지 않습니다.
        fontFeatureSettings = "tnum",
    )

/**
 * 글자 크기. 본문 15 를 기준으로 약 1.2배씩 오르내리는 모듈러 스케일입니다
 * (13 · 15 · 17 · 20 · 24 · 28 · 34 · 40). 제목은 크고 굵게, 줄 간격은 넉넉하게 —
 * 숫자 하나보다 **문장 하나**가 화면의 주인공입니다.
 */
object SlText {
    val Wordmark = slStyle(FontWeight.ExtraBold, 22f, 28f, -0.4f)
    val AppTitle = slStyle(FontWeight.ExtraBold, 28f, 38f, -0.8f)
    val Greeting = slStyle(FontWeight.Bold, 24f, 32f, -0.5f)

    /** 홈 맨 위 문장("2,760걸음만 더 걸으면 잠금이 풀려요"). */
    val HeroHeadline = slStyle(FontWeight.ExtraBold, 28f, 38f, -0.8f)

    /** 화면 안의 큰 문장 제목("이번 달 14일 채웠어요"). */
    val HomeBig = slStyle(FontWeight.ExtraBold, 28f, 38f, -0.8f)

    /** 큰 숫자(타이머 "14:13" 등). */
    val HomeNumeral = numeralStyle(FontWeight.ExtraBold, 48f, 56f)

    /** 홈의 오늘 걸음("5,240"). */
    val HeroNumeral = numeralStyle(FontWeight.ExtraBold, 40f, 48f).copy(letterSpacing = (-1.2f).sp)

    /** 기록 화면 글자 탭. */
    val Tab = slStyle(FontWeight.SemiBold, 17f, 24f, -0.2f)
    val TabActive = slStyle(FontWeight.Bold, 17f, 24f, -0.2f)

    /** 목록 오른쪽 숫자("32분"). */
    val RowNumeral = numeralStyle(FontWeight.SemiBold, 17f, 24f)

    /** 흰 묶음 안의 제목("오늘 채울 조건"). */
    val SectionTitle = slStyle(FontWeight.Bold, 18f, 26f, -0.2f)

    val RuleSentence = slStyle(FontWeight.Bold, 22f, 38f, -0.4f)
    val FigureValue = slStyle(FontWeight.Bold, 20f, 28f, -0.3f)
    val LockTitle = slStyle(FontWeight.ExtraBold, 28f, 38f, -0.8f)
    val RingValue = numeralStyle(FontWeight.ExtraBold, 48f, 56f)
    val DialogTitle = slStyle(FontWeight.Bold, 20f, 28f, -0.3f)
    val StatusTitle = slStyle(FontWeight.Bold, 18f, 26f)

    val ScreenTitle = slStyle(FontWeight.Bold, 20f, 28f, -0.3f)
    val RowTitle = slStyle(FontWeight.SemiBold, 16f, 22f)
    val Cta = slStyle(FontWeight.SemiBold, 17f, 24f)
    val StepperValue = slStyle(FontWeight.Bold, 17f, 24f)
    val BadgeInitial = slStyle(FontWeight.Bold, 16f, 20f)
    val BadgeInitialSmall = slStyle(FontWeight.Bold, 15f, 20f)
    val Chip = slStyle(FontWeight.SemiBold, 13f, 18f)
    val Remaining = slStyle(FontWeight.SemiBold, 15f, 20f)
    val NavLabelActive = slStyle(FontWeight.Bold, 12f, 16f)

    val Tagline = slStyle(FontWeight.Normal, 16f, 24f)
    val Body = slStyle(FontWeight.Normal, 15f, 22f)
    val BodySm = slStyle(FontWeight.Normal, 14f, 20f)
    val RowValue = slStyle(FontWeight.Normal, 14f, 20f)
    val Input = slStyle(FontWeight.Normal, 16f, 24f)
    val Caption = slStyle(FontWeight.Normal, 13f, 18f)
    val Signup = slStyle(FontWeight.Normal, 14f, 20f)

    val ListItem = slStyle(FontWeight.Medium, 16f, 22f)
    val CaptionMedium = slStyle(FontWeight.Medium, 14f, 20f)
    val Label = slStyle(FontWeight.Medium, 14f, 20f)
    val LabelSm = slStyle(FontWeight.Medium, 13f, 18f)
    val Link = slStyle(FontWeight.Medium, 14f, 20f)
    val LinkSm = slStyle(FontWeight.Medium, 13f, 20f)
    val NavLabel = slStyle(FontWeight.Medium, 12f, 16f)
}

val SlTypography = Typography(
    headlineLarge = SlText.AppTitle,
    headlineMedium = SlText.Greeting,
    titleLarge = SlText.ScreenTitle,
    titleMedium = SlText.RowTitle,
    bodyLarge = SlText.Tagline,
    bodyMedium = SlText.Body,
    bodySmall = SlText.BodySm,
    labelLarge = SlText.Cta,
    labelMedium = SlText.Label,
    labelSmall = SlText.Caption,
)
