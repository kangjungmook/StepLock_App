package com.steplock.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.steplock.app.ui.theme.StepLockTheme

/**
 * 화면 한 줄을 가로지르는 작은 풍경 — 해(달), 구름, 겹친 언덕 셋, 나무 몇 그루.
 *
 * 홈의 등산로([TrailMap])와 같은 색으로 그려, 기다리는 화면·빈 화면도 같은 산에 있는
 * 것처럼 보이게 합니다. 언덕은 **오른쪽으로 갈수록 높아지고** 왼쪽 아래는 낮게 깔려,
 * 왼쪽에 글자가 겹쳐도 읽힙니다. 위아래 가장자리는 바탕색으로 서서히 덮어 선 없이 이어집니다.
 *
 * [bleed] 는 화면 여백만큼 좌우로 넘쳐 그려, 패딩 안에 넣어도 화면 끝까지 닿게 합니다.
 * [mascot] 을 켜면 스텝이가 가까운 언덕 위에 섭니다.
 *
 * 움직이지 않습니다. 배경이 움직이면 그 위 안내보다 먼저 눈에 들어옵니다.
 */
@Composable
fun SceneryBand(
    modifier: Modifier = Modifier,
    height: Dp = 140.dp,
    bleed: Dp = 0.dp,
    mascot: MascotMood? = null,
) {
    val colors = landscapeColors()
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            // 좌우로 bleed 만큼 넓혀 그립니다 — 레이아웃 자리는 그대로.
            .layout { measurable, constraints ->
                val extra = bleed.roundToPx() * 2
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = constraints.maxWidth + extra,
                        maxWidth = constraints.maxWidth + extra,
                    ),
                )
                layout(constraints.maxWidth, placeable.height) {
                    placeable.place(-bleed.roundToPx(), 0)
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) { drawBand(colors) }
        if (mascot != null) {
            val w = 40.dp
            val h = 50.dp
            Box(
                Modifier
                    .offset(x = maxWidth * MASCOT_X - w / 2, y = maxHeight * MASCOT_Y - h * 0.78f)
                    .size(width = w, height = h),
            ) {
                StepLockMascot(modifier = Modifier.fillMaxSize(), mood = mascot)
            }
        }
    }
}

private const val MASCOT_X = 0.72f
private const val MASCOT_Y = 0.74f

private val BAND_STARS = listOf(
    Triple(0.12f, 0.14f, 1f),
    Triple(0.26f, 0.08f, 0.8f),
    Triple(0.42f, 0.22f, 1.2f),
    Triple(0.55f, 0.10f, 0.9f),
    Triple(0.68f, 0.30f, 0.7f),
    Triple(0.93f, 0.12f, 1.1f),
)

private fun DrawScope.drawBand(c: LandscapeColors) {
    val w = size.width
    val h = size.height
    fun x(f: Float) = w * f
    fun y(f: Float) = h * f
    val mist = c.background
    // 띠가 낮을수록 해와 나무를 작게 — 120dp 띠를 기준으로 비례.
    val k = (h / 140.dp.toPx()).coerceIn(0.75f, 1.3f)

    if (c.night) drawStars(BAND_STARS, c.star)
    val sunR = 18.dp.toPx() * k
    drawSun(Offset(x(0.82f), maxOf(y(0.26f), sunR * 1.8f)), sunR, c.sun, c.night, glow = 1.8f)

    val haze = Ridge(
        w, h,
        listOf(-0.05f to 0.42f, 0.18f to 0.32f, 0.34f to 0.40f, 0.54f to 0.26f, 0.70f to 0.36f, 0.90f to 0.28f, 1.05f to 0.34f),
        rough = 4.dp.toPx() * k, seed = 4, rocky = true,
    )
    drawRidgeLayer(haze, 0f, w, c.haze, mist, 0.2f)
    drawCloud(x(0.62f), y(0.34f), 7.dp.toPx() * k, c.cloud)
    drawCloud(x(0.20f), y(0.28f), 5.dp.toPx() * k, c.cloud)

    val far = Ridge(
        w, h,
        listOf(-0.05f to 0.58f, 0.16f to 0.44f, 0.32f to 0.54f, 0.50f to 0.46f, 0.66f to 0.54f, 0.86f to 0.36f, 1.05f to 0.48f),
        rough = 6.dp.toPx() * k, seed = 12, rocky = true,
    )
    drawRidgeLayer(far, 0f, w, c.far, mist, 0.25f)

    val mid = Ridge(
        w, h,
        listOf(-0.05f to 0.70f, 0.22f to 0.60f, 0.44f to 0.68f, 0.70f to 0.58f, 1.05f to 0.64f),
        rough = 4.dp.toPx() * k, seed = 22,
    )
    drawRidgeLayer(mid, 0f, w, c.mid, mist, 0.35f)
    drawForest(mid, x(0.02f), x(0.30f), 6.dp.toPx() * k, 9.dp.toPx() * k, lerpTo(c.mid, c.tree, 0.35f), seed = 6)
    drawForest(mid, x(0.60f), w, 6.dp.toPx() * k, 9.dp.toPx() * k, lerpTo(c.mid, c.tree, 0.35f), seed = 7)

    val hill = Ridge(
        w, h,
        listOf(-0.05f to 0.82f, 0.28f to 0.72f, 0.52f to 0.80f, 0.80f to 0.70f, 1.05f to 0.76f),
        rough = 3.dp.toPx() * k, seed = 32,
    )
    drawRidgeLayer(hill, 0f, w, c.hill, mist, 0.35f)
    drawForest(hill, x(0.08f), x(0.40f), 9.dp.toPx() * k, 14.dp.toPx() * k, lerpTo(c.hill, c.tree, 0.55f), seed = 8)

    // 가까운 숲 언덕 — 스텝이가 서는 자리(MASCOT_X, MASCOT_Y)를 지나는 평평한 둔덕.
    val near = Ridge(
        w, h,
        listOf(0.36f to 1.04f, 0.54f to 0.82f, 0.72f to MASCOT_Y, 0.86f to 0.76f, 1.05f to 0.84f),
        rough = 1.dp.toPx(), seed = 48,
    )
    drawRidgeLayer(near, x(0.36f), w, c.near, mist, 0.3f)
    drawForest(
        near, x(0.50f), w, 13.dp.toPx() * k, 20.dp.toPx() * k, c.tree, seed = 14,
        skip = x(MASCOT_X - 0.07f)..x(MASCOT_X + 0.06f),
    )

    if (!c.night) {
        drawBird(x(0.40f), y(0.20f), 4.dp.toPx() * k, c.bird.copy(alpha = 0.55f))
        drawBird(x(0.45f), y(0.26f), 3.dp.toPx() * k, c.bird.copy(alpha = 0.45f))
    }

    fadeBottom(c.background, 0.84f)
}

private fun lerpTo(a: Color, b: Color, t: Float) = androidx.compose.ui.graphics.lerp(a, b, t)

@Preview(widthDp = 412)
@Composable
private fun SceneryBandPreview() {
    StepLockTheme { SceneryBand(height = 200.dp, mascot = MascotMood.Resting) }
}

@Preview(widthDp = 412)
@Composable
private fun SceneryBandDarkPreview() {
    StepLockTheme(darkTheme = true) {
        Box(Modifier.background(com.steplock.app.ui.theme.SlColor.Background)) {
            SceneryBand(height = 200.dp, mascot = MascotMood.Resting)
        }
    }
}
