package com.steplock.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.steplock.app.ui.theme.SlColor
import com.steplock.app.ui.theme.SlDimen
import com.steplock.app.ui.theme.SlText
import com.steplock.app.ui.theme.StepLockTheme

/**
 * 보여 줄 내용이 없는 화면 — 스텝이와 두 문장.
 *
 * 빈 면을 그대로 두면 고장처럼 보이므로, 무엇이 없는지와 다음에 무엇을 하면 되는지를
 * 같이 적습니다. 스텝이는 멈춰 서 있습니다 — 움직이면 읽어야 할 안내보다 먼저 보입니다.
 */
@Composable
fun SlEmptyState(title: String, description: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SlDimen.ScreenPadding, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StepLockMascot(height = 200.dp, mood = MascotMood.Standing)
        Spacer(Modifier.height(24.dp))
        Text(
            text = title,
            style = SlText.FigureValue,
            color = SlColor.TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = description,
            style = SlText.Body,
            color = SlColor.TextSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview
@Composable
private fun SlEmptyStatePreview() {
    StepLockTheme {
        SlEmptyState(
            title = "아직 같이 걸은 날이 없어요",
            description = "하루를 보내고 오면 걸음과 달성 기록을 여기 모아 둘게요",
        )
    }
}
