package com.steplock.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.steplock.app.data.SettingsRepository
import com.steplock.app.data.ThemeMode
import com.steplock.app.ui.screens.HealthPrivacyScreen
import com.steplock.app.ui.theme.StepLockTheme
import com.steplock.app.ui.theme.isDark

/**
 * Health Connect가 "이 앱은 건강 정보를 어떻게 쓰나요?"를 물을 때 여는 화면.
 *
 * Health Connect는 권한을 묻는 앱이 이 경로(Android 13 이하는
 * `ACTION_SHOW_PERMISSIONS_RATIONALE`, 14 이상은 `VIEW_PERMISSION_USAGE`)로
 * **개인정보처리방침을 보여 주기를** 요구하고, 플레이 심사도 이걸 확인합니다.
 * 예전에는 이 인텐트가 홈을 열기만 했습니다.
 */
class HealthPrivacyActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val themeModes = SettingsRepository(this).themeMode
        setContent {
            val themeMode by themeModes.collectAsStateWithLifecycle(initialValue = ThemeMode.System)
            StepLockTheme(darkTheme = themeMode.isDark()) {
                HealthPrivacyScreen(onClose = ::finish)
            }
        }
    }
}
