package com.steplock.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.steplock.app.ui.theme.SlColor
import com.steplock.app.ui.theme.SlDimen
import com.steplock.app.ui.theme.SlText
import com.steplock.app.ui.theme.StepLockTheme
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * 홈의 "등산로" — 화면 아래에서 위로 굽이쳐 올라가는 길과, 그 위에 선 스텝이.
 *
 * 길은 산길 나무에 칠한 **표식 칸**으로 그립니다. 걸은 만큼의 칸이 주황으로 칠해지고,
 * 남은 칸은 흐린 회색, 맨 위(정상)에는 흑연색 자물쇠 기둥이 있습니다. 진행 막대를
 * 옆으로 눕히는 대신 **위로 오르는 길**로 세워서, 목표에 다가가는 것이 "올라간다"로
 * 읽히게 했습니다 — 이 앱만의 첫 화면입니다.
 *
 * 길의 모양은 두 구간의 3차 베지에 곡선이고, 칸은 곡선의 **길이 기준으로 고르게** 놓습니다
 * (매개변수 t 로 나누면 굽은 곳에서 칸이 몰립니다).
 *
 * @param progress 0~1. 걸은 만큼.
 * @param ticks 1/4 · 2/4 · 3/4 자리의 이정표 글자(예: 2k · 4k · 6k). 비우면 생략.
 */
@Composable
fun TrailMap(
    progress: Float,
    modifier: Modifier = Modifier,
    ticks: List<String> = emptyList(),
    mood: MascotMood = MascotMood.Walking,
    /**
     * 길 뒤에 산 · 해(다크에서는 달과 별) · 나무를 그립니다. 산은 이만큼 좌우로 더 그려서
     * 화면 여백 바깥 끝까지 이어지게 합니다 — 화면의 좌우 여백과 같은 값을 주세요.
     */
    sceneryBleed: Dp = 0.dp,
    scenery: Boolean = true,
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700),
        label = "trailProgress",
    )
    val textMeasurer = rememberTextMeasurer()
    val tickStyle = SlText.TrailTick.copy(color = SlColor.TextTertiary)
    val markOn = SlColor.Brand
    val markOff = SlColor.TrackOff
    val scene = SceneColors(
        background = SlColor.Background,
        sun = SlColor.SceneSun,
        cloud = SlColor.SceneCloud,
        far = SlColor.SceneFar,
        mid = SlColor.SceneMid,
        near = SlColor.SceneNear,
        tree = SlColor.SceneTree,
        star = SlColor.SceneStar,
    )

    BoxWithConstraints(modifier = modifier) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        val trail = remember(widthPx, heightPx) { Trail(widthPx, heightPx) }
        val density = androidx.compose.ui.platform.LocalDensity.current

        Canvas(modifier = Modifier.fillMaxSize()) {
            if (scenery) drawScenery(scene, sceneryBleed.toPx())
            val markW = 14.dp.toPx()
            val markH = 8.dp.toPx()
            for (i in 0 until MARKS) {
                val f = (i + 0.5f) / MARKS
                val p = trail.at(f * ROAD_END)
                val on = f <= animated
                rotate(p.angle, pivot = Offset(p.x, p.y)) {
                    drawRoundRect(
                        color = if (on) markOn else markOff,
                        topLeft = Offset(p.x - markW / 2, p.y - markH / 2),
                        size = Size(markW, markH),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                }
            }
            if (ticks.size == 3) {
                ticks.forEachIndexed { index, label ->
                    val at = (index + 1) / 4f
                    // 스텝이가 선 자리의 이정표는 그림에 가려 읽히지 않고 겹쳐 지저분해 보입니다.
                    if (kotlin.math.abs(at - animated) < TICK_CLEARANCE) return@forEachIndexed
                    val p = trail.at(at * ROAD_END)
                    val layout = textMeasurer.measure(label, tickStyle)
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(
                            p.x - 18.dp.toPx() - layout.size.width,
                            p.y - layout.size.height / 2f,
                        ),
                    )
                }
            }
        }

        // 정상의 자물쇠 기둥 — 목표에 닿으면 주황으로 칠해집니다.
        val done = animated >= 1f
        val top = trail.at(1f)
        Box(
            modifier = Modifier
                .offset { IntOffset((top.x - LOCK_HALF.toPx(density)).roundToInt(), (top.y - LOCK_HALF.toPx(density) * 2).roundToInt()) }
                .size(LOCK_HALF * 2)
                .clip(RoundedCornerShape(SlDimen.RadiusSmall))
                .background(if (done) SlColor.Brand else SlColor.TextPrimary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = SlIcons.PasswordLock,
                contentDescription = null,
                tint = if (done) SlColor.OnBrand else SlColor.Background,
                modifier = Modifier.size(16.dp),
            )
        }

        // 스텝이 — 걸은 만큼의 자리에 섭니다. 발이 길에 닿도록 그림 높이만큼 올립니다.
        val here = trail.at(animated * ROAD_END)
        StepLockMascot(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (here.x - MASCOT_W.toPx(density) / 2).roundToInt(),
                        (here.y - MASCOT_H.toPx(density) + 6.dp.toPx(density)).roundToInt(),
                    )
                }
                .size(width = MASCOT_W, height = MASCOT_H),
            mood = mood,
        )
    }
}

/** 풍경 색 묶음. 그리기 블록 안에서는 테마를 읽을 수 없어 밖에서 꺼내 넘깁니다. */
private class SceneColors(
    val background: Color,
    val sun: Color,
    val cloud: Color,
    val far: Color,
    val mid: Color,
    val near: Color,
    val tree: Color,
    val star: Color,
)

/**
 * 길 뒤의 풍경. 길이 오르는 **오른쪽 위 봉우리**가 정상(자물쇠 자리)이고, 큰 숫자가 놓이는
 * 왼쪽은 가장 옅은 먼 산만 지나갑니다. 가까운 언덕은 글자가 없는 오른쪽 아래에만 둡니다.
 * 맨 아래는 바탕색으로 서서히 덮어 다음 구역과 경계선 없이 이어집니다.
 *
 * 좌표는 이 상자 크기에 대한 비율입니다(길과 같은 기준). [bleed] 만큼 좌우로 더 그립니다.
 */
private fun DrawScope.drawScenery(c: SceneColors, bleed: Float) {
    val w = size.width
    val h = size.height
    val left = -bleed
    val right = w + bleed
    fun x(f: Float) = w * f
    fun y(f: Float) = h * f

    // 별 — 다크에서만. 정해 둔 자리에 작은 점 몇 개(무작위면 그릴 때마다 바뀝니다).
    if (c.star.alpha > 0f) {
        STARS.forEach { (fx, fy, r) ->
            drawCircle(c.star.copy(alpha = 0.7f), radius = r * density, center = Offset(x(fx), y(fy)))
        }
    }

    // 해(달) — 정상 왼쪽 위.
    drawCircle(c.sun, radius = 30.dp.toPx(), center = Offset(x(0.64f), y(0.10f)))

    // 구름 — 둥근 덩어리 셋을 겹칩니다.
    fun cloud(cx: Float, cy: Float, s: Float) {
        val r = 11.dp.toPx() * s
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
    cloud(x(0.86f), y(0.30f), 1f)
    cloud(right - 4.dp.toPx(), y(0.47f), 0.7f)

    // 먼 산 — 정상이 길 끝(자물쇠)에 닿는 큰 산.
    val far = Path().apply {
        moveTo(left, y(0.78f))
        quadraticBezierTo(x(0.22f), y(0.60f), x(0.42f), y(0.58f))
        quadraticBezierTo(x(0.62f), y(0.56f), x(0.76f), y(0.30f))
        quadraticBezierTo(x(0.84f), y(0.14f), x(0.90f), y(0.13f))
        quadraticBezierTo(x(0.97f), y(0.14f), right, y(0.34f))
        lineTo(right, h)
        lineTo(left, h)
        close()
    }
    drawPath(far, c.far)

    // 중간 언덕 — 길이 굽이치는 오른쪽 가운데.
    val mid = Path().apply {
        moveTo(x(0.40f), h)
        quadraticBezierTo(x(0.56f), y(0.66f), x(0.74f), y(0.62f))
        quadraticBezierTo(x(0.92f), y(0.58f), right, y(0.52f))
        lineTo(right, h)
        close()
    }
    drawPath(mid, c.mid)

    // 가까운 언덕 — 길이 시작하는 오른쪽 아래.
    val near = Path().apply {
        moveTo(x(0.58f), h)
        quadraticBezierTo(x(0.74f), y(0.80f), x(0.90f), y(0.80f))
        quadraticBezierTo(right - bleed * 0.5f, y(0.80f), right, y(0.76f))
        lineTo(right, h)
        close()
    }
    drawPath(near, c.near)

    // 나무 — 언덕 능선에 작은 삼각형 몇 그루.
    fun tree(fx: Float, fy: Float, s: Float = 1f) {
        val tw = 10.dp.toPx() * s
        val th = 18.dp.toPx() * s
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
    tree(0.60f, 0.71f, 0.8f)
    tree(0.64f, 0.69f)
    tree(0.95f, 0.60f, 0.9f)
    tree(0.80f, 0.82f, 1.1f)
    tree(0.84f, 0.81f, 0.85f)

    // 아래쪽을 바탕색으로 서서히 덮습니다 — 상자 끝에 산이 칼로 자른 듯 끊기지 않게.
    drawRect(
        brush = Brush.verticalGradient(
            0f to c.background.copy(alpha = 0f),
            1f to c.background,
            startY = y(0.86f),
            endY = h,
        ),
        topLeft = Offset(left, y(0.86f)),
        size = Size(right - left, h - y(0.86f)),
    )
}

/** 밤하늘 별 자리(가로 비율, 세로 비율, 반지름 dp). */
private val STARS = listOf(
    Triple(0.52f, 0.06f, 1.2f),
    Triple(0.61f, 0.22f, 0.9f),
    Triple(0.83f, 0.05f, 1.4f),
    Triple(0.95f, 0.18f, 1f),
    Triple(0.68f, 0.36f, 1f),
    Triple(0.99f, 0.40f, 0.8f),
)

private fun Dp.toPx(density: androidx.compose.ui.unit.Density) = with(density) { this@toPx.toPx() }

/** 길 위 한 점 — 위치와 그 자리의 방향(도). */
private data class TrailPoint(val x: Float, val y: Float, val angle: Float)

/**
 * 길의 모양. 기준 크기 372×460 에서 고른 점들을 실제 크기로 늘립니다.
 * 아래쪽(시작)은 오른쪽 아래, 위쪽(자물쇠)은 오른쪽 위 — 왼쪽에는 큰 숫자가 놓입니다.
 */
private class Trail(width: Float, height: Float) {
    private val points: List<Offset>
    private val lengths: FloatArray

    init {
        val sx = width / REF_W
        val sy = height / REF_H
        fun o(x: Float, y: Float) = Offset(x * sx, y * sy)
        val segments = listOf(
            listOf(o(280f, 440f), o(410f, 370f), o(150f, 330f), o(265f, 250f)),
            listOf(o(265f, 250f), o(380f, 170f), o(220f, 120f), o(332f, 52f)),
        )
        val pts = mutableListOf<Offset>()
        for (seg in segments) {
            for (i in 0 until SAMPLES) pts += cubic(seg[0], seg[1], seg[2], seg[3], i / SAMPLES.toFloat())
        }
        pts += segments.last()[3]
        points = pts
        lengths = FloatArray(pts.size)
        for (i in 1 until pts.size) {
            lengths[i] = lengths[i - 1] + hypot(pts[i].x - pts[i - 1].x, pts[i].y - pts[i - 1].y)
        }
    }

    /** 길 전체 길이의 [fraction] 지점. */
    fun at(fraction: Float): TrailPoint {
        val target = fraction.coerceIn(0f, 1f) * lengths.last()
        var i = 1
        while (i < lengths.size - 1 && lengths[i] < target) i++
        val a = points[i - 1]
        val b = points[i]
        val span = (lengths[i] - lengths[i - 1]).coerceAtLeast(1e-3f)
        val t = ((target - lengths[i - 1]) / span).coerceIn(0f, 1f)
        val angle = Math.toDegrees(atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())).toFloat()
        return TrailPoint(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, angle)
    }

    private fun cubic(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
        val u = 1 - t
        val a = u * u * u
        val b = 3 * u * u * t
        val c = 3 * u * t * t
        val d = t * t * t
        return Offset(
            a * p0.x + b * p1.x + c * p2.x + d * p3.x,
            a * p0.y + b * p1.y + c * p2.y + d * p3.y,
        )
    }

    private companion object {
        const val REF_W = 372f
        const val REF_H = 460f
        const val SAMPLES = 200
    }
}

/** 표식 칸 수. 8,000보 목표면 한 칸이 약 300보 — 한 블록 걸으면 한 칸이 찹니다. */
private const val MARKS = 26

/** 칸이 놓이는 마지막 지점. 그 위는 자물쇠 기둥 자리입니다. */
private const val ROAD_END = 0.94f

/** 스텝이 곁에서 이정표를 숨기는 거리(진행률). 그림 높이(60dp)가 길의 약 1/8 입니다. */
private const val TICK_CLEARANCE = 0.1f

private val LOCK_HALF = 16.dp
private val MASCOT_W = 48.dp
private val MASCOT_H = 60.dp

@Preview(widthDp = 372, heightDp = 460)
@Composable
private fun TrailMapPreview() {
    StepLockTheme {
        TrailMap(
            progress = 0.66f,
            ticks = listOf("2k", "4k", "6k"),
            modifier = Modifier.fillMaxSize(),
        )
    }
}
