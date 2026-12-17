package com.steplock.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.steplock.app.ui.theme.SlColor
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
    val colors = BandColors(
        background = SlColor.Background,
        sun = SlColor.SceneSun,
        cloud = SlColor.SceneCloud,
        far = SlColor.SceneFar,
        mid = SlColor.SceneMid,
        near = SlColor.SceneNear,
        tree = SlColor.SceneTree,
        star = SlColor.SceneStar,
    )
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
                    .offset(x = maxWidth * MASCOT_X - w / 2, y = maxHeight * MASCOT_Y - h)
                    .size(width = w, height = h),
            ) {
                StepLockMascot(modifier = Modifier.fillMaxSize(), mood = mascot)
            }
        }
    }
}

private const val MASCOT_X = 0.72f
private const val MASCOT_Y = 0.70f

private class BandColors(
    val background: Color,
    val sun: Color,
    val cloud: Color,
    val far: Color,
    val mid: Color,
    val near: Color,
    val tree: Color,
    val star: Color,
)

private fun DrawScope.drawBand(c: BandColors) {
    val w = size.width
    val h = size.height
    fun x(f: Float) = w * f
    fun y(f: Float) = h * f

    if (c.star.alpha > 0f) {
        listOf(
            Triple(0.18f, 0.12f, 1f),
            Triple(0.42f, 0.22f, 1.2f),
            Triple(0.58f, 0.08f, 0.9f),
            Triple(0.93f, 0.14f, 1.1f),
        ).forEach { (fx, fy, r) ->
            drawCircle(c.star.copy(alpha = 0.7f), radius = r * density, center = Offset(x(fx), y(fy)))
        }
    }

    drawCircle(c.sun, radius = 22.dp.toPx(), center = Offset(x(0.80f), y(0.22f)))

    fun cloud(cx: Float, cy: Float, s: Float) {
        val r = 9.dp.toPx() * s
        drawCircle(c.cloud, r, Offset(cx - r * 1.1f, cy + r * 0.25f))
        drawCircle(c.cloud, r * 1.35f, Offset(cx, cy))
        drawCircle(c.cloud, r, Offset(cx + r * 1.2f, cy + r * 0.3f))
        drawRoundRect(
            c.cloud,
            topLeft = Offset(cx - r * 2.1f, cy + r * 0.2f),
            size = Size(r * 4.3f, r * 1.05f),
            cornerRadius = CornerRadius(r * 0.5f),
        )
    }
    cloud(x(0.66f), y(0.32f), 1f)
    cloud(x(0.30f), y(0.26f), 0.7f)

    // 먼 산 — 왼쪽은 낮게, 오른쪽에서 봉우리.
    drawPath(
        Path().apply {
            moveTo(0f, y(0.74f))
            quadraticBezierTo(x(0.30f), y(0.58f), x(0.52f), y(0.56f))
            quadraticBezierTo(x(0.74f), y(0.54f), x(0.88f), y(0.34f))
            quadraticBezierTo(x(0.95f), y(0.26f), w, y(0.36f))
            lineTo(w, h)
            lineTo(0f, h)
            close()
        },
        c.far,
    )
    // 중간 언덕.
    drawPath(
        Path().apply {
            moveTo(0f, y(0.88f))
            quadraticBezierTo(x(0.24f), y(0.70f), x(0.46f), y(0.74f))
            quadraticBezierTo(x(0.70f), y(0.78f), w, y(0.58f))
            lineTo(w, h)
            lineTo(0f, h)
            close()
        },
        c.mid,
    )
    // 가까운 언덕 — 스텝이가 서는 자리(MASCOT_X, MASCOT_Y)를 지납니다.
    drawPath(
        Path().apply {
            moveTo(x(0.40f), h)
            quadraticBezierTo(x(0.58f), y(0.72f), x(0.76f), y(0.70f))
            quadraticBezierTo(x(0.90f), y(0.68f), w, y(0.76f))
            lineTo(w, h)
            close()
        },
        c.near,
    )

    fun tree(fx: Float, fy: Float, s: Float = 1f) {
        val tw = 9.dp.toPx() * s
        val th = 16.dp.toPx() * s
        val bx = x(fx)
        val by = y(fy)
        drawPath(
            Path().apply {
                moveTo(bx, by - th)
                lineTo(bx + tw / 2, by)
                lineTo(bx - tw / 2, by)
                close()
            },
            c.tree,
        )
    }
    tree(0.14f, 0.80f, 0.8f)
    tree(0.18f, 0.78f)
    tree(0.56f, 0.80f, 0.9f)
    tree(0.88f, 0.71f, 1.1f)
    tree(0.92f, 0.72f, 0.8f)

    // 아래 가장자리를 바탕색으로 덮어 다음 내용과 선 없이 잇습니다.
    drawRect(
        brush = Brush.verticalGradient(
            0f to c.background.copy(alpha = 0f),
            1f to c.background,
            startY = y(0.82f),
            endY = h,
        ),
        topLeft = Offset(0f, y(0.82f)),
        size = Size(w, h - y(0.82f)),
    )
}

@Preview(widthDp = 412)
@Composable
private fun SceneryBandPreview() {
    StepLockTheme { SceneryBand(mascot = MascotMood.Resting) }
}
