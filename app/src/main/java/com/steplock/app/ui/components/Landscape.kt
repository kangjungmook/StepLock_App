package com.steplock.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.steplock.app.ui.theme.SlColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * 풍경 그리기 도구 — 홈의 등산로([TrailMap])와 풍경 띠([SceneryBand])가 같이 씁니다.
 *
 * 산 능선은 몇 개의 기준점을 부드럽게 잇고, 그 위에 주파수가 다른 사인 몇 개를 겹쳐
 * 바위 능선처럼 들쭉날쭉하게 만듭니다. 난수를 쓰지 않아 그릴 때마다 모양이 같습니다.
 * 겹마다 위는 제 색, 아래(골짜기)는 바탕색 쪽으로 옅어지게 칠해 안개가 깔린 것처럼 보입니다.
 */

/** 풍경 색 묶음. 그리기 블록 안에서는 테마를 읽을 수 없어 밖에서 꺼내 넘깁니다. */
internal class LandscapeColors(
    val background: Color,
    val sun: Color,
    val cloud: Color,
    val haze: Color,
    val far: Color,
    val mid: Color,
    val hill: Color,
    val near: Color,
    val tree: Color,
    val star: Color,
    val bird: Color,
) {
    val night: Boolean get() = star.alpha > 0f
}

@Composable
internal fun landscapeColors() = LandscapeColors(
    background = SlColor.Background,
    sun = SlColor.SceneSun,
    cloud = SlColor.SceneCloud,
    haze = SlColor.SceneHaze,
    far = SlColor.SceneFar,
    mid = SlColor.SceneMid,
    hill = SlColor.SceneHill,
    near = SlColor.SceneNear,
    tree = SlColor.SceneTree,
    star = SlColor.SceneStar,
    bird = SlColor.TextTertiary,
)

/**
 * 능선 하나. [points] 는 (가로 비율, 세로 비율) 기준점, [rough] 는 들쭉날쭉한 정도(px),
 * [rocky] 면 뾰족한 바위 봉우리, 아니면 둥근 언덕 결입니다.
 */
internal class Ridge(
    private val w: Float,
    private val h: Float,
    private val points: List<Pair<Float, Float>>,
    private val rough: Float,
    private val seed: Int,
    private val rocky: Boolean = false,
) {
    private val phases = FloatArray(4) { i -> ((seed * 7919 + i * 104729) % 628) / 100f }

    /** 화면 x(px)에서 능선 y(px). */
    fun y(x: Float): Float {
        val fx = x / w
        val base = baseAt(fx) * h
        // 주파수를 2배씩 올리며 진폭은 절반씩 — 큰 굴곡 위에 잔 굴곡.
        var n = 0f
        var amp = 1f
        var freq = 3.2f
        var total = 0f
        for (i in 0 until 4) {
            val s = sin(fx * freq * 2f * PI.toFloat() + phases[i])
            n += amp * if (rocky) (1f - abs(s)) * 2f - 1f else s
            total += amp
            amp *= 0.5f
            freq *= 2.1f
        }
        return base - rough * (n / total)
    }

    private fun baseAt(fx: Float): Float {
        if (fx <= points.first().first) return points.first().second
        if (fx >= points.last().first) return points.last().second
        val i = points.indexOfLast { it.first <= fx }.coerceAtMost(points.size - 2)
        val (x0, y0) = points[i]
        val (x1, y1) = points[i + 1]
        val t = (fx - x0) / (x1 - x0)
        val eased = (1f - cos(t * PI.toFloat())) / 2f
        return y0 + (y1 - y0) * eased
    }

    /** 능선 아래를 [bottom] 까지 채우는 면. [from]~[to] 가로 구간만. */
    fun area(from: Float, to: Float, bottom: Float, step: Float): Path = Path().apply {
        moveTo(from, bottom)
        var x = from
        // 기준점을 바닥 아래에 두어 능선이 바닥에서 솟게 한 겹도, 바닥 밖으로는 그리지 않습니다.
        while (x < to) {
            lineTo(x, minOf(y(x), bottom))
            x += step
        }
        lineTo(to, minOf(y(to), bottom))
        lineTo(to, bottom)
        close()
    }

    /** 구간 안에서 능선이 가장 높은 y(px). */
    fun top(from: Float, to: Float, step: Float): Float {
        var m = Float.MAX_VALUE
        var x = from
        while (x <= to) {
            m = minOf(m, y(x)); x += step
        }
        return m
    }
}

/** 산 한 겹 — 능선에서 제 색, 아래로 갈수록 [mist] 쪽으로 옅어집니다. */
internal fun DrawScope.drawRidgeLayer(
    ridge: Ridge,
    from: Float,
    to: Float,
    color: Color,
    mist: Color,
    mistAmount: Float = 0.45f,
) {
    val step = 3f * density
    val top = ridge.top(from, to, step * 2)
    drawPath(
        ridge.area(from, to, size.height, step),
        brush = Brush.verticalGradient(
            0f to color,
            1f to lerp(color, mist, mistAmount),
            startY = top,
            endY = size.height,
        ),
    )
}

/**
 * 전나무 한 그루 — 층층이 겹친 세 단과 짧은 줄기. [x], [baseY] 는 밑동 자리(px).
 */
internal fun DrawScope.drawPine(x: Float, baseY: Float, height: Float, color: Color) {
    val trunkW = height * 0.07f
    drawRect(color, topLeft = Offset(x - trunkW / 2, baseY - height * 0.16f), size = Size(trunkW, height * 0.18f))
    val tiers = 3
    for (i in 0 until tiers) {
        val tierTop = baseY - height * (1f - i * 0.24f)
        val tierBottom = baseY - height * (0.42f - i * 0.15f)
        val half = height * (0.20f + i * 0.08f)
        drawPath(
            Path().apply {
                moveTo(x, tierTop)
                // 가지 끝이 살짝 처지도록 밑변을 오목하게.
                lineTo(x + half, tierBottom)
                quadraticBezierTo(x, tierBottom - height * 0.06f, x - half, tierBottom)
                close()
            },
            color,
        )
    }
}

/**
 * 능선을 따라 늘어선 숲. 키와 간격은 [seed] 로 정해져 늘 같습니다.
 * [skip] 구간(px)에는 심지 않습니다 — 캐릭터가 서는 자리 등.
 */
internal fun DrawScope.drawForest(
    ridge: Ridge,
    from: Float,
    to: Float,
    minHeight: Float,
    maxHeight: Float,
    color: Color,
    seed: Int,
    spacing: Float = minHeight * 0.55f,
    skip: ClosedFloatingPointRange<Float>? = null,
) {
    var x = from
    var i = 0
    while (x < to) {
        val r = hash(seed, i)
        // 숲은 무리 지어 자랍니다 — 느린 물결이 낮은 곳은 비워 빈터를 만듭니다.
        val grove = sin(x / size.width * 11f + seed * 1.7f) + 0.6f * sin(x / size.width * 27f + seed)
        if ((skip == null || x !in skip) && grove > -0.35f) {
            // 몇 그루는 건너뛰어 숲 가장자리가 고르지 않게.
            if (r > 0.18f) {
                val ht = minHeight + (maxHeight - minHeight) * hash(seed + 1, i) * hash(seed + 2, i).coerceAtLeast(0.5f)
                drawPine(x, ridge.y(x) + ht * 0.08f, ht, color)
            }
        }
        x += spacing * (0.7f + 0.6f * r)
        i++
    }
}

/** 해(달) — 둥근 몸과 아주 옅은 빛무리. 빛무리는 [glow] 배까지. */
internal fun DrawScope.drawSun(center: Offset, radius: Float, color: Color, night: Boolean, glow: Float = 2.2f) {
    drawCircle(
        brush = Brush.radialGradient(
            0f to color.copy(alpha = if (night) 0.22f else 0.45f),
            1f to color.copy(alpha = 0f),
            center = center,
            radius = radius * glow,
        ),
        radius = radius * glow,
        center = center,
    )
    drawCircle(color, radius, center)
    if (night) {
        // 달 표면의 옅은 얼룩 둘.
        val spot = lerp(color, Color.Gray, 0.18f)
        drawCircle(spot, radius * 0.22f, center + Offset(-radius * 0.3f, -radius * 0.15f))
        drawCircle(spot, radius * 0.14f, center + Offset(radius * 0.32f, radius * 0.28f))
    }
}

/** 납작한 뭉게구름 — 둥근 덩어리 다섯을 겹치고 밑을 평평하게. */
internal fun DrawScope.drawCloud(cx: Float, cy: Float, unit: Float, color: Color) {
    val c = color.copy(alpha = 0.92f)
    drawCircle(c, unit * 0.9f, Offset(cx - unit * 1.6f, cy + unit * 0.35f))
    drawCircle(c, unit * 1.25f, Offset(cx - unit * 0.6f, cy - unit * 0.1f))
    drawCircle(c, unit * 1.55f, Offset(cx + unit * 0.6f, cy - unit * 0.3f))
    drawCircle(c, unit * 1.05f, Offset(cx + unit * 1.9f, cy + unit * 0.2f))
    drawRoundRect(
        c,
        topLeft = Offset(cx - unit * 2.5f, cy + unit * 0.2f),
        size = Size(unit * 5.4f, unit * 1.1f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(unit * 0.55f),
    )
}

/** 멀리 나는 새 — 획 두 개. 낮에만. */
internal fun DrawScope.drawBird(cx: Float, cy: Float, span: Float, color: Color) {
    drawPath(
        Path().apply {
            moveTo(cx - span, cy - span * 0.2f)
            quadraticBezierTo(cx - span * 0.45f, cy - span * 0.55f, cx, cy)
            quadraticBezierTo(cx + span * 0.45f, cy - span * 0.55f, cx + span, cy - span * 0.2f)
        },
        color,
        style = Stroke(width = 1.2f * density, cap = StrokeCap.Round),
    )
}

/** 별 — 정해 둔 자리(가로 비율, 세로 비율, 반지름 dp). */
internal fun DrawScope.drawStars(stars: List<Triple<Float, Float, Float>>, color: Color, left: Float = 0f, width: Float = size.width) {
    stars.forEachIndexed { i, (fx, fy, r) ->
        drawCircle(
            color.copy(alpha = 0.45f + 0.4f * hash(31, i)),
            radius = r * density,
            center = Offset(left + width * fx, size.height * fy),
        )
    }
}

/** 아래 가장자리를 바탕색으로 덮어 다음 내용과 선 없이 잇습니다. */
internal fun DrawScope.fadeBottom(background: Color, fromFraction: Float, left: Float = 0f, right: Float = size.width) {
    val top = size.height * fromFraction
    drawRect(
        brush = Brush.verticalGradient(
            0f to background.copy(alpha = 0f),
            1f to background,
            startY = top,
            endY = size.height,
        ),
        topLeft = Offset(left, top),
        size = Size(right - left, size.height - top),
    )
}

/** 0..1 사이의 고정된 값 — 같은 입력이면 늘 같습니다. */
internal fun hash(seed: Int, i: Int): Float {
    var x = seed * 374761393 + i * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    x = x xor (x ushr 16)
    return (x and 0xFFFF) / 65535f
}
