package com.steplock.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.steplock.app.R
import com.steplock.app.ui.theme.SlColor
import com.steplock.app.ui.theme.SlDimen
import com.steplock.app.ui.theme.SlText
import com.steplock.app.ui.theme.StepLockTheme

enum class NavTab(val icon: ImageVector, @StringRes val labelRes: Int) {
    Home(SlIcons.Home, R.string.nav_home),
    Stats(SlIcons.Stats, R.string.nav_stats),
    Settings(SlIcons.Settings, R.string.nav_settings),
}

/**
 * 화면 아래에 붙은 흰 탭 막대 — 위쪽 가는 선 하나로 내용과 나뉩니다.
 *
 * 아이콘 위, 이름 아래. 지금 탭은 진한 글자, 나머지는 옅은 회색입니다 — 색을 더하지 않고
 * 진하기만으로 구분해 주황은 화면 안의 "할 일"에만 남겨 둡니다.
 * 쓰는 화면은 이 막대를 내용 위에 겹쳐 두고 스크롤 끝에 [SlDimen.FloatingNavReserve] 만큼 여백을 둡니다.
 */
@Composable
fun BottomNavBar(
    selected: NavTab,
    onSelect: (NavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SlColor.Surface),
    ) {
        SlDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(NAV_HEIGHT)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavTab.entries.forEach { tab ->
                val active = tab == selected
                val tint = if (active) SlColor.TextPrimary else SlColor.TextTertiary
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(SlDimen.RadiusBadge))
                        .selectable(
                            selected = active,
                            role = Role.Tab,
                            onClick = { onSelect(tab) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = stringResource(tab.labelRes),
                        style = if (active) SlText.NavLabelActive else SlText.NavLabel,
                        color = tint,
                    )
                }
            }
        }
    }
}

/** 탭 막대 높이. 탭 하나는 56dp — 44dp 터치 기준을 넉넉히 넘깁니다. */
private val NAV_HEIGHT = 64.dp

@Preview(widthDp = 412)
@Composable
private fun BottomNavBarPreview() {
    StepLockTheme {
        BottomNavBar(selected = NavTab.Home, onSelect = {})
    }
}
