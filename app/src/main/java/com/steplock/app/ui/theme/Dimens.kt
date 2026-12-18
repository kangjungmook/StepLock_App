package com.steplock.app.ui.theme

import androidx.compose.ui.unit.dp

/**
 * 간격은 4dp 그리드를 따릅니다.
 *
 * 모서리는 크기에 따라 셋입니다 — 흰 묶음 24, 버튼 · 입력 칸 16, 칩 · 작은 칸 8~12.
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
    val RadiusPanel = 24.dp
    val RadiusCta = 16.dp
    val RadiusBadge = 14.dp
    val RadiusBadgeSmall = 12.dp
    /** 작은 요소와 누르는 영역의 리플 모서리 (체크박스, 텍스트 링크). */
    val RadiusSmall = 8.dp

    /** 흰 묶음이 놓이는 화면의 좌우 여백. 묶음 안쪽은 [PanelPadding] 24 를 한 번 더 둡니다. */
    val ScreenPadding = 16.dp

    /**
     * 하단 탭 없이 내용만 있는 화면(로그인·온보딩·잠금)의 좌우 여백.
     * 가운데 정렬된 내용에 숨 쉴 자리를 더 줍니다.
     */
    val ScreenPaddingWide = 24.dp

    val PanelPadding = 24.dp

    /**
     * 하단 탭에 가리지 않도록 스크롤 끝에 두는 여백 — 탭 높이 64 + 숨 쉴 자리 24.
     */
    val FloatingNavReserve = 88.dp
}
