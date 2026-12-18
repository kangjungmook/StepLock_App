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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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
import androidx.compose.ui.unit.sp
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
 * 흰 묶음 — 회색 바탕 위에 놓이는 모서리 24 의 흰 면. 묶음끼리는 바탕 회색 12dp 로
 * 띄우고, 묶음 안에서는 줄을 선이 아니라 여백으로 나눕니다. 묶음 안에 묶음을 넣지 않습니다.
 */
@Composable
fun SlPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(SlDimen.RadiusPanel),
    containerColor: Color = SlColor.Surface,
    borderColor: Color = Color.Transparent,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = SlDimen.PanelPadding,
        vertical = 8.dp,
    ),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
            .then(if (borderColor.alpha > 0f) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * 제목이 있는 흰 묶음("오늘 채울 조건"). 제목은 묶음 안 맨 위에 두고, 줄들은 [content] 로
 * 받습니다. 줄은 자기 좌우 여백(24)을 스스로 갖습니다 — 눌림 리플이 묶음 끝까지 닿게.
 */
@Composable
fun SlSection(
    title: String?,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    SlPanel(modifier = modifier, contentPadding = PaddingValues(vertical = 8.dp)) {
        if (title != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = SlDimen.PanelPadding, end = 12.dp, top = 12.dp, bottom = 4.dp)
                    .defaultMinSize(minHeight = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = SlText.SectionTitle,
                    color = SlColor.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                trailing?.invoke()
            }
        }
        content()
    }
}

/**
 * 이모지 아이콘 칸 — 둥근 회색 칸 안의 이모지 하나. 그림 대신 쓰는 작은 표지입니다.
 * 이모지 모양은 기기(제조사) 글꼴을 따릅니다.
 */
@Composable
fun EmojiTile(
    emoji: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    background: Color = SlColor.SurfaceAlt,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(SlDimen.RadiusBadge))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = emoji, style = TextStyle(fontSize = (size.value * 0.5f).sp))
    }
}

/** 옅은 주황 버튼 — 주요 버튼 다음 순위(“세션 끝나면 알려 주기”). */
@Composable
fun SoftButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) = PrimaryButton(
    text = text,
    onClick = onClick,
    modifier = modifier,
    containerColor = SlColor.BrandTintAlt,
    contentColor = SlColor.BrandInk,
    enabled = enabled,
)

/** 회색 버튼 — 물러서는 선택(“5분만 쓰기”, “닫기”). */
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
    containerColor = SlColor.SurfaceAlt,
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
    height: Dp = 12.dp,
    color: Color = SlColor.Brand,
    track: Color = SlColor.TrackOff,
) {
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
                    .background(color),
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
    containerColor: Color = SlColor.Brand,
    contentColor: Color = SlColor.OnBrand,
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

@Composable
fun IconTile(
    icon: ImageVector,
    tint: Color,
    background: Color,
    size: Dp,
    shape: Shape,
    iconSize: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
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
            color = SlColor.OnAmber,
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
                    .background(SlColor.Surface),
            )
        }
    }
}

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
            withStyle(SpanStyle(color = SlColor.Brand)) { append(text.take(1)) }
            append(text.drop(1))
        },
        style = style,
        color = SlColor.TextPrimary,
        modifier = modifier,
    )
}
