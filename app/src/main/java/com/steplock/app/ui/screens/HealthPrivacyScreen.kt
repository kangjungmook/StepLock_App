package com.steplock.app.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.steplock.app.R
import com.steplock.app.ui.PolicyLinks
import com.steplock.app.ui.components.GhostButton
import com.steplock.app.ui.components.PrimaryButton
import com.steplock.app.ui.components.SlPanel
import com.steplock.app.ui.theme.SlColor
import com.steplock.app.ui.theme.SlDimen
import com.steplock.app.ui.theme.SlText
import com.steplock.app.ui.theme.StepLockTheme

/**
 * 건강 정보를 어떻게 쓰는지 — Health Connect 권한 화면에서 넘어옵니다.
 *
 * 개인정보처리방침의 건강 정보 부분을 앱 안에 그대로 옮겨 두고(인터넷이 없어도 보이게),
 * 전체 방침은 버튼으로 엽니다. 문구는 `docs/privacy-policy.md` 1-3과 같아야 합니다.
 */
@Composable
fun HealthPrivacyScreen(onClose: () -> Unit, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlColor.Background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SlDimen.ScreenPadding)
                .padding(top = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.health_privacy_title),
                style = SlText.HeroHeadline,
                color = SlColor.TextPrimary,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .semantics { heading() },
            )
            Text(
                text = stringResource(R.string.health_privacy_intro),
                style = SlText.Body,
                color = SlColor.TextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(Modifier.height(4.dp))
            PrivacyGroup(
                R.string.health_privacy_read_title,
                R.string.health_privacy_read_steps,
                R.string.health_privacy_read_sleep,
            )
            PrivacyGroup(
                R.string.health_privacy_use_title,
                R.string.health_privacy_use_unlock,
                R.string.health_privacy_use_server,
            )
            PrivacyGroup(
                R.string.health_privacy_never_title,
                R.string.health_privacy_never_ads,
                R.string.health_privacy_never_share,
            )
            PrivacyGroup(
                R.string.health_privacy_revoke_title,
                R.string.health_privacy_revoke_body,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SlDimen.ScreenPadding)
                .padding(top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PrimaryButton(
                text = stringResource(R.string.health_privacy_open_policy),
                onClick = { uriHandler.openUri(PolicyLinks.PRIVACY_POLICY) },
                modifier = Modifier.fillMaxWidth(),
            )
            GhostButton(
                text = stringResource(R.string.health_privacy_close),
                onClick = onClose,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PrivacyGroup(@StringRes title: Int, @StringRes vararg lines: Int) {
    SlPanel(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(SlDimen.PanelPadding),
    ) {
        Text(
            text = stringResource(title),
            style = SlText.SectionTitle,
            color = SlColor.TextPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            lines.forEach { line ->
                Row(verticalAlignment = Alignment.Top) {
                    // 글줄 첫 줄 가운데에 맞춘 점 — 22sp 줄 높이의 가운데.
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .size(6.dp)
                            .background(SlColor.TextTertiary, CircleShape),
                    )
                    Spacer(Modifier.size(12.dp))
                    Text(
                        text = stringResource(line),
                        style = SlText.Body,
                        color = SlColor.TextSecondary,
                    )
                }
            }
        }
    }
}

@Preview(widthDp = 412, heightDp = 892)
@Composable
private fun HealthPrivacyScreenPreview() {
    StepLockTheme { HealthPrivacyScreen(onClose = {}) }
}

@Preview(widthDp = 412, heightDp = 892, name = "Dark")
@Composable
private fun HealthPrivacyScreenDarkPreview() {
    StepLockTheme(darkTheme = true) { HealthPrivacyScreen(onClose = {}) }
}
