package com.steplock.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.steplock.app.R
import com.steplock.app.data.DailyStat
import com.steplock.app.data.LockSettings
import com.steplock.app.ui.theme.SlColor
import com.steplock.app.ui.theme.SlDimen
import com.steplock.app.ui.theme.SlText
import com.steplock.app.ui.util.UnlockCondition
import com.steplock.app.ui.util.currentText
import com.steplock.app.ui.util.goalText
import com.steplock.app.ui.util.icon
import com.steplock.app.ui.util.isAchieved
import com.steplock.app.ui.util.progress

/**
 * 조건 한 줄 — 아이콘, 지금까지 한 만큼, 목표, 막대. 홈과 잠금 화면이 함께 씁니다.
 * 채운 조건은 목표 자리에 초록 "채웠어요"가 들어갑니다.
 */
@Composable
fun ConditionProgressRow(
    condition: UnlockCondition,
    stat: DailyStat,
    settings: LockSettings,
    modifier: Modifier = Modifier,
    /** 줄 끝의 버튼("집중 시작하기"). 없으면 막대가 끝까지 갑니다. */
    trailing: (@Composable () -> Unit)? = null,
) {
    val achieved = condition.isAchieved(stat, settings)
    val name = stringResource(condition.titleRes)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = condition.icon,
            contentDescription = null,
            tint = SlColor.BrandInk,
            modifier = Modifier.size(24.dp),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) { contentDescription = name },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = condition.currentText(stat),
                    style = SlText.RowTitle,
                    color = SlColor.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (achieved) {
                        stringResource(R.string.home_row_done)
                    } else {
                        stringResource(R.string.home_goal_value, condition.goalText(settings))
                    },
                    style = SlText.LabelSm,
                    color = if (achieved) SlColor.Success else SlColor.TextSecondary,
                )
            }
            Spacer(Modifier.height(8.dp))
            SlProgressBar(progress = condition.progress(stat, settings))
        }
        trailing?.invoke()
    }
}

/** 줄 끝에 붙는 작은 버튼 — 옅은 면, 44dp. */
@Composable
fun SlSmallButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(SlDimen.RadiusBadge))
            .background(SlColor.SurfaceAlt)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = SlDimen.TouchTarget)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = SlText.Remaining, color = SlColor.TextPrimary)
    }
}
