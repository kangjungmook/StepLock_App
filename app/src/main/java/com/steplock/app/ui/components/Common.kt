package com.steplock.app.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.steplock.app.ui.theme.SlColor
import com.steplock.app.ui.theme.SlDimen
import com.steplock.app.ui.theme.SlText

/**
 * 구역 제목. 작은 회색 라벨(12sp) 대신 본문보다 한 단계 큰 흑연 제목(17sp)입니다 —
 * 구역이 "분류 표시"가 아니라 읽을 거리의 첫머리로 보이게 합니다.
 */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = SlText.SectionTitle,
        color = SlColor.TextPrimary,
        modifier = modifier,
    )
}

/**
 * 색을 칠한 안내 칸 — "내일부터 적용돼요"처럼 본문과 구분해야 하는 한 덩어리에만 씁니다.
 * 보통 내용은 칸에 넣지 않고 화면 면 위에 바로 놓습니다.
 */
@Composable
fun SlPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(SlDimen.RadiusCard),
    containerColor: Color = SlColor.SurfaceAlt,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
            .padding(contentPadding),
        content = content,
    )
}

/** 면 없는 버튼 — 물러서는 선택(“5분만 쓰기”, “닫기”). */
@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) = PrimaryButton(
    text = text,
    onClick = onClick,
    modifier = modifier,
    height = 48.dp,
    containerColor = Color.Transparent,
    contentColor = SlColor.TextSecondary,
    enabled = enabled,
)

/**
 * 굵은 진행 막대 — 둥근 끝, 빈 곳은 옅은 회색. 값이 바뀌면 0.6초 동안 늘어납니다.
 */
@Composable
fun SlProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    /** 화면의 주인공 막대만 살구 → 주황으로 이어 칠합니다. */
    gradient: Boolean = false,
    track: Color = SlColor.TrackOff,
) {
    val fill = if (gradient) {
        Brush.horizontalGradient(listOf(SlColor.GradStart, SlColor.GradEnd))
    } else {
        SolidColor(SlColor.Accent)
    }
    val p by androidx.compose.animation.core.animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "progressBar",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(track),
    ) {
        if (p > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(p)
                    .height(height)
                    .clip(CircleShape)
                    .background(fill),
            )
        }
    }
}

/**
 * 제목 + 설명 + 뒤쪽 컨트롤 한 줄.
 *
 * 빈 상태·권한 경고·계정 줄·전부 만족 토글이 모두 같은 구조를 따로 그리고 있어서
 * 제목과 설명의 글자 크기·간격이 조금씩 달랐습니다. 배치만 여기서 맡고
 * 면과 뜻(색·테두리·뒤쪽 컨트롤)은 호출하는 쪽이 정합니다.
 */
@Composable
fun SlDetailRow(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    titleColor: Color = SlColor.TextPrimary,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = SlText.RowTitle, color = titleColor)
            Text(
                text = description,
                style = SlText.RowValue,
                color = SlColor.TextSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        trailing?.invoke()
    }
}

@Composable
fun SlDivider(modifier: Modifier = Modifier, color: Color = SlColor.Border) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color),
    )
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = SlDimen.CtaHeight,
    shape: Shape = RoundedCornerShape(SlDimen.RadiusCta),
    containerColor: Color = SlColor.Action,
    contentColor: Color = SlColor.OnAction,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = SlColor.TrackOff,
            disabledContentColor = SlColor.TextSecondary,
        ),
        contentPadding = PaddingValues(0.dp),
    ) {
        Text(text = text, style = SlText.Cta)
    }
}

/**
 * "눌러서 더 볼 수 있다"를 나타내는 셰브론. 목록 줄·빈 상태·경고 줄에서
 * 같은 크기·같은 색으로 써야 눌리는 줄과 아닌 줄이 구분됩니다.
 */
@Composable
fun SlChevron(modifier: Modifier = Modifier, tint: Color = SlColor.TextTertiary) {
    Icon(
        imageVector = SlIcons.ChevronRight,
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(18.dp),
    )
}

/** 텍스트 링크 — 44dp 터치 영역을 확보합니다. */
@Composable
fun TextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = SlText.Link,
    color: Color = SlColor.TextSecondary,
    underline: Boolean = true,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(SlDimen.RadiusSmall))
            .defaultMinSize(minHeight = SlDimen.TouchTarget)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = style,
            color = color,
            textAlign = TextAlign.Center,
            textDecoration = if (underline) TextDecoration.Underline else null,
        )
    }
}

/** 아이콘만 있는 버튼 — 터치 영역 44dp, 원형 리플. */
@Composable
fun IconTapTarget(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = SlColor.TextPrimary,
    iconSize: Dp = 22.dp,
    background: Color = Color.Transparent,
) {
    Box(
        modifier = modifier
            .size(SlDimen.TouchTarget)
            .clip(CircleShape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** 앱 식별 뱃지 — 이니셜 한 글자와 서비스 색. */
@Composable
fun AppBadge(initial: String, color: Color, size: Dp, modifier: Modifier = Modifier) {
    val large = size >= 40.dp
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(if (large) SlDimen.RadiusBadge else SlDimen.RadiusBadgeSmall))
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initial,
            style = if (large) SlText.BadgeInitial else SlText.BadgeInitialSmall,
            color = SlColor.TextPrimary,
        )
    }
}

@Composable
fun SlSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val knobOffset by animateDpAsState(
        targetValue = if (checked) SlDimen.SwitchWidth - SlDimen.SwitchKnob - 6.dp else 0.dp,
        animationSpec = tween(durationMillis = 180),
        label = "switchKnob",
    )
    Box(
        modifier = modifier
            .size(width = SlDimen.SwitchWidth, height = SlDimen.TouchTarget)
            .semantics { this.contentDescription = contentDescription }
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(width = SlDimen.SwitchWidth, height = SlDimen.SwitchHeight)
                .clip(CircleShape)
                // 켜짐은 주황 — 무엇이 켜져 있는지 한눈에 보입니다.
                .background(if (checked) SlColor.Brand else SlColor.BorderStrong)
                .padding(3.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = knobOffset)
                    .size(SlDimen.SwitchKnob)
                    .shadow(
                        elevation = 2.dp,
                        shape = CircleShape,
                        ambientColor = SlColor.Shadow,
                        spotColor = SlColor.Shadow,
                    )
                    .clip(CircleShape)
                    .background(SwitchKnob),
            )
        }
    }
}

/** 스위치 손잡이 — 라이트 · 다크 모두 밝은 크림색. oklch(98% 0.005 55) */
private val SwitchKnob = Color(0xFFFBF8F5)

/** 체크 상태만 그리는 체크박스 — 클릭은 감싸는 행이 받습니다. */
@Composable
fun CheckboxMark(
    checked: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    cornerRadius: Dp = 12.dp,
    borderWidth: Dp = 2.dp,
    checkIcon: ImageVector = SlIcons.CheckBold,
    checkSize: Dp = 14.dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (checked) SlColor.Brand else Color.Transparent)
            .border(borderWidth, if (checked) SlColor.Brand else SlColor.BorderStrong, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(
                imageVector = checkIcon,
                contentDescription = null,
                tint = SlColor.OnBrand,
                modifier = Modifier.size(checkSize),
            )
        }
    }
}

/** Steplock 워드마크 — 첫 글자만 주황. */
@Composable
fun Wordmark(text: String, modifier: Modifier = Modifier, style: TextStyle = SlText.Wordmark) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = SlColor.BrandInk)) { append(text.take(1)) }
            append(text.drop(1))
        },
        style = style,
        color = SlColor.TextPrimary,
        modifier = modifier,
    )
}
