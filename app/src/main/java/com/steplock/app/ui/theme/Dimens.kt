package com.steplock.app.ui.theme

import androidx.compose.ui.unit.dp

/**
 * 간격은 4dp 그리드를 따릅니다.
 *
 * 모서리는 크기에 따라 넷입니다 — 아래에서 올라온 면 32, 안내 칸 20, 버튼 18, 칩 · 작은 칸 8~14.
 * 큰 면일수록 더 둥글게 해서 손에 쥐는 물건처럼 부드럽게 보이게 합니다.
 */
object SlDimen {
    val TouchTarget = 44.dp
    val CtaHeight = 56.dp
    val SwitchWidth = 52.dp
    val SwitchHeight = 32.dp
    val SwitchKnob = 26.dp

    val RadiusField = 16.dp
    val RadiusCard = 20.dp
    /** 아래에서 올라온 면의 위쪽 모서리. */
    val RadiusSheet = 32.dp
    val RadiusPanel = 24.dp
    val RadiusCta = 18.dp
    val RadiusBadge = 14.dp
    val RadiusBadgeSmall = 12.dp
    /** 작은 요소와 누르는 영역의 리플 모서리 (체크박스, 텍스트 링크). */
    val RadiusSmall = 8.dp

    /** 모든 화면의 좌우 여백. */
    val ScreenPadding = 24.dp
}
