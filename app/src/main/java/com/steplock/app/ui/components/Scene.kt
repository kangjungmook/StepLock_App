package com.steplock.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.steplock.app.ui.theme.SlColor
import com.steplock.app.ui.theme.SlDimen
import com.steplock.app.ui.theme.SlText

/**
 * 화면 위쪽의 하늘. 스텝이가 서는 자리입니다.
 *
 * [Day] 는 평소, [Done] 은 목표를 채운 노을, [Lock] 은 잠금 화면입니다. 가까운 색 두 개만
 * 이어서 글자 뒤에서 튀지 않습니다.
 */
enum class Sky { Day, Done, Lock }

@Composable
@ReadOnlyComposable
fun skyBrush(sky: Sky): Brush = when (sky) {
    Sky.Day -> Brush.verticalGradient(0f to SlColor.SkyTop, 0.6f to SlColor.SkyMid, 1f to SlColor.Background)
    Sky.Done -> Brush.verticalGradient(0f to SlColor.DoneTop, 0.6f to SlColor.DoneMid, 1f to SlColor.Background)
    Sky.Lock -> Brush.verticalGradient(0f to SlColor.LockTop, 1f to SlColor.LockBottom)
}

/** 화면 아래에서 올라온 면. 화면마다 하나만 두고, 안에서는 여백과 [SlBand] 로 나눕니다. */
@Composable
fun SlSheet(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(SlDimen.ScreenPadding),
    content: @Composable ColumnScope.() -> Unit,
) {
    val radius = SlDimen.RadiusSheet
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = radius, topEnd = radius))
            .background(SlColor.Surface)
            .padding(contentPadding),
        content = content,
    )
}

/** 흰 면 안에서 성격이 다른 내용 사이를 가르는 굵은 띠. */
@Composable
fun SlBand(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(12.dp).background(SlColor.Background))
}

/**
 * 진행 링. 위에서 시계 방향으로, 살구에서 주황으로 진해지며 찹니다.
 * 값이 바뀌면 0.6초 동안 따라갑니다.
 */
@Composable
fun StepRing(
    progress: Float,
    size: Dp,
    modifier: Modifier = Modifier,
    stroke: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val sweep by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "stepRing",
    )
    val track = SlColor.RingTrack
    val start = SlColor.GradStart
    val end = SlColor.GradEnd
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val width = stroke.toPx()
            val arc = Size(this.size.width - width, this.size.height - width)
            val topLeft = Offset(width / 2, width / 2)
            drawCircle(color = track, radius = arc.width / 2, alpha = 0.55f)
            drawArc(track, 0f, 360f, false, topLeft, arc, style = Stroke(width))
            if (sweep > 0f) {
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(start, end),
                        start = Offset(0f, this.size.height),
                        end = Offset(this.size.width, 0f),
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arc,
                    style = Stroke(width, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

/**
 * 시간대별 걸음 막대 24개. 빈 시간도 옅은 기둥으로 남겨 하루의 어디쯤인지 보이게 합니다.
 */
@Composable
fun HourlyBars(hours: List<Int>, modifier: Modifier = Modifier) {
    val track = SlColor.TrackOff
    val fill = SlColor.Accent
    val max = (hours.maxOrNull() ?: 0).coerceAtLeast(1)
    Canvas(modifier.fillMaxWidth()) {
        val gap = 5.dp.toPx()
        val width = (size.width - gap * (hours.size - 1)) / hours.size
        val radius = CornerRadius(4.dp.toPx())
        hours.forEachIndexed { index, value ->
            val x = index * (width + gap)
            drawRoundRect(track, Offset(x, 0f), Size(width, size.height), radius)
            if (value > 0) {
                val h = (size.height * value / max).coerceAtLeast(8.dp.toPx())
                drawRoundRect(fill, Offset(x, size.height - h), Size(width, h), radius)
            }
        }
    }
}

/** 글자 탭. 고른 탭만 진하게 하고 밑줄을 긋습니다. */
@Composable
fun SlTextTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val underline = SlColor.TextPrimary
    Row(modifier) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                    .padding(horizontal = 12.dp)
                    .drawWithContent {
                        drawContent()
                        if (selected) {
                            val h = 3.dp.toPx()
                            drawRect(underline, Offset(0f, size.height - h), Size(size.width, h))
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = if (selected) SlText.TabActive else SlText.Tab,
                    color = if (selected) SlColor.TextPrimary else SlColor.TextSecondary,
                )
            }
        }
    }
}

/** 스텝이가 하는 말. 스텝이 바로 위에 둡니다. */
@Composable
fun StepiSays(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = SlText.RowTitle,
        color = SlColor.TextPrimary,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(RoundedCornerShape(SlDimen.RadiusPanel))
            .background(SlColor.Surface)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    )
}

/**
 * 목표를 채운 날의 종이 조각. 멈춰 있는 그림이고, 글자가 놓이는 가운데는 비워 둡니다.
 */
@Composable
fun Confetti(modifier: Modifier = Modifier) {
    val colors = listOf(SlColor.Accent, SlColor.GradStart, SlColor.Success, SlColor.GradEnd)
    Canvas(modifier) {
        PIECES.forEachIndexed { index, (fx, fy, angle) ->
            val w = (7 + index % 3).dp.toPx()
            val h = (11 + index % 4).dp.toPx()
            val at = Offset(size.width * fx, size.height * fy)
            rotate(angle, pivot = at) {
                drawRoundRect(
                    color = colors[index % colors.size],
                    topLeft = Offset(at.x - w / 2, at.y - h / 2),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
            }
        }
    }
}

/** 가로 · 세로 자리(0..1)와 기울기. 양옆에만 흩어 둡니다. */
private val PIECES = listOf(
    Triple(0.05f, 0.08f, 20f), Triple(0.14f, 0.22f, -35f), Triple(0.04f, 0.38f, 60f),
    Triple(0.18f, 0.46f, 12f), Triple(0.09f, 0.60f, -20f), Triple(0.20f, 0.72f, 48f),
    Triple(0.05f, 0.82f, -50f), Triple(0.15f, 0.94f, 30f),
    Triple(0.94f, 0.12f, -25f), Triple(0.85f, 0.26f, 40f), Triple(0.96f, 0.36f, 10f),
    Triple(0.82f, 0.48f, -55f), Triple(0.92f, 0.58f, 25f), Triple(0.80f, 0.70f, -10f),
    Triple(0.95f, 0.80f, 55f), Triple(0.86f, 0.92f, -30f),
)

/** 몇 장 중 몇 번째인지. 지금 자리만 길쭉하고 주황입니다. */
@Composable
fun SlPageDots(count: Int, current: Int, description: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            Box(
                modifier = Modifier
                    .size(width = if (index == current) 24.dp else 8.dp, height = 8.dp)
                    .clip(CircleShape)
                    .background(if (index == current) SlColor.Accent else SlColor.BorderStrong),
            )
        }
    }
}
