package com.steplock.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.steplock.app.R
import com.steplock.app.ui.theme.SlColor
import com.steplock.app.ui.theme.StepLockTheme

/**
 * 스텝이의 모습. 그림은 같은 3D 모형을 같은 자리에서 찍은 것이라 바꿔 끼워도 발 위치가
 * 흔들리지 않습니다.
 *
 * - [Walking] 모자를 쓰고 걷는 중 — 걸음 목표가 남았을 때
 * - [Standing] 서서 바라보기 — 말을 걸 때
 * - [Resting] 눈웃음 짓고 서 있기 — 할 일이 없을 때
 * - [Sleeping] 잠모자를 쓰고 자는 중 — 수면 조건
 * - [Happy] 고리가 열린 채 웃기 — 목표를 채웠을 때
 * - [Focusing] 헤드폰을 끼고 눈 감기 — 집중 세션
 */
enum class MascotMood(@DrawableRes internal val image: Int, internal val motion: Motion) {
    Walking(R.drawable.stepi_walk, Motion.Walk),
    Standing(R.drawable.stepi_stand, Motion.Still),
    Resting(R.drawable.stepi_rest, Motion.Still),
    Sleeping(R.drawable.stepi_sleep, Motion.Breathe),
    Happy(R.drawable.stepi_happy, Motion.Still),
    Focusing(R.drawable.stepi_focus, Motion.Breathe),
}

/** 움직임은 위치와 기울기만 바꿉니다. [Still] 은 값을 읽지 않아 다시 그리지 않습니다. */
internal enum class Motion { Walk, Breathe, Still }

/**
 * 스텝락 캐릭터. [height] 만 정하면 가로는 그림 비율(100:124)을 따릅니다.
 *
 * 기기에서 "애니메이션 삭제"를 켜 두면 Compose 가 반복을 멈추므로 따로 확인하지 않습니다.
 */
@Composable
fun StepLockMascot(
    height: Dp,
    modifier: Modifier = Modifier,
    mood: MascotMood = MascotMood.Walking,
    /** 발밑 그림자. 아주 작게 쓸 때는 끕니다. */
    shadow: Boolean = true,
    animated: Boolean = true,
) {
    val swing = if (animated) rememberSwing(mood.motion) else null
    val shadowColor = SlColor.Shadow

    Box(modifier = modifier.height(height).aspectRatio(ASPECT)) {
        if (shadow) {
            Canvas(Modifier.fillMaxSize()) { groundShadow(shadowColor) }
        }
        Image(
            painter = painterResource(mood.image),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = swing?.value ?: return@graphicsLayer
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    when (mood.motion) {
                        Motion.Walk -> {
                            rotationZ = t * 3f
                            translationY = -(1f - kotlin.math.abs(t)) * size.height * 0.02f
                        }
                        Motion.Breathe -> scaleY = 1f + (t + 1f) * 0.006f
                        Motion.Still -> Unit
                    }
                },
        )
    }
}

/** -1 ↔ 1 을 오가는 값. 걸음은 0.5초에 한 발, 숨결은 2.6초에 한 번입니다. */
@Composable
private fun rememberSwing(motion: Motion): State<Float>? {
    if (motion == Motion.Still) return null
    val transition = rememberInfiniteTransition(label = "stepi")
    return transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (motion == Motion.Walk) 520 else 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "stepiSwing",
    )
}

/** 발밑의 옅은 타원. 흐림 효과 대신 방사형 그라데이션이라 모든 안드로이드 버전에서 같습니다. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.groundShadow(color: Color) {
    val center = Offset(size.width / 2f, size.height * 0.965f)
    val radius = size.width * 0.44f
    scale(scaleX = 1f, scaleY = 0.13f, pivot = center) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to color.copy(alpha = 0.34f),
                0.55f to color.copy(alpha = 0.18f),
                1f to color.copy(alpha = 0f),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
    }
}

private const val ASPECT = 100f / 124f

@Preview
@Composable
private fun StepLockMascotPreview() {
    StepLockTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MascotMood.entries.forEach { StepLockMascot(height = 124.dp, mood = it) }
        }
    }
}
