package com.steplock.app.data

import com.steplock.app.ui.util.UnlockCondition
import com.steplock.app.ui.util.opensAlone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** "걸으면 열려요"라고 말해도 되는 때 — 저녁 산책 알림과 홈 · 잠금 화면의 큰 문장. */
class WalkNudgeTest {

    private val stepsOnly = LockSettings(deviceUuid = "test", blockedAppIds = setOf("a"))
    private val stepsOrSleep = stepsOnly.copy(sleepEnabled = true)
    private val stepsAndSleep = stepsOrSleep.copy(requireAllConditions = true)

    @Test
    fun `저녁에 걸음만 모자라면 권한다`() {
        assertTrue(nudge(stepsOnly, stat(steps = 5000)))
        assertTrue(nudge(stepsAndSleep, stat(steps = 5000, sleep = 430)))
        assertEquals(listOf(19, 20, 21), (0..23).filter { nudge(stepsOnly, stat(steps = 5000), hour = it) })
    }

    @Test
    fun `모두 채워야에서 수면도 모자라면 권하지 않는다`() {
        // 저녁에 걸어도 오늘 잠이 늘지 않아 열리지 않습니다.
        assertFalse(nudge(stepsAndSleep, stat(steps = 5000, sleep = 300)))
        // 하나만 채워도 되면 걷기만으로 열립니다.
        assertTrue(nudge(stepsOrSleep, stat(steps = 5000, sleep = 300)))
    }

    @Test
    fun `이미 열렸거나 막는 앱이 없거나 걸음 조건이 꺼져 있으면 권하지 않는다`() {
        assertFalse(nudge(stepsOnly, stat(steps = 8000)))
        assertFalse(nudge(stepsOrSleep, stat(steps = 5000, sleep = 430)))
        assertFalse(nudge(stepsOnly.copy(blockedAppIds = emptySet()), stat(steps = 5000)))
        assertFalse(nudge(stepsOrSleep.copy(stepsEnabled = false), stat(steps = 5000)))
    }

    @Test
    fun `집중 중에는 권하지 않는다`() {
        assertFalse(nudge(stepsOnly, stat(steps = 5000), focusing = true))
    }

    @Test
    fun `이 조건만으로 열리는지는 남은 다른 조건에 달렸다`() {
        assertFalse(UnlockCondition.Steps.opensAlone(stat(steps = 5000, sleep = 300), stepsAndSleep))
        assertTrue(UnlockCondition.Steps.opensAlone(stat(steps = 5000, sleep = 430), stepsAndSleep))
        assertTrue(UnlockCondition.Sleep.opensAlone(stat(steps = 8000), stepsAndSleep))
        assertTrue(UnlockCondition.Steps.opensAlone(stat(), stepsOrSleep))
        val focusOnly = stepsOnly.copy(stepsEnabled = false, pomodoroEnabled = true)
        assertTrue(UnlockCondition.Pomodoro.opensAlone(stat(), focusOnly))
    }

    private fun nudge(settings: LockSettings, stat: DailyStat, focusing: Boolean = false, hour: Int = 20) =
        shouldNudgeWalk(settings, stat, focusing, hour)

    private fun stat(steps: Int = 0, sleep: Int = 0) = DailyStat(
        deviceUuid = "test",
        date = LocalDate.of(2026, 12, 23),
        steps = steps,
        sleepMinutes = sleep,
        pomodoroSessions = 0,
    )
}
