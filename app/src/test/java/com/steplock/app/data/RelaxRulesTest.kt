package com.steplock.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** 어떤 변경이 느슨해지는 것이고, 기다리는 동안 무엇이 적용되는지. */
class RelaxRulesTest {

    /** 걸음만, 하나만 채워도 열림 — 처음 설치했을 때의 규칙. */
    private val stepsOnly = LockSettings(deviceUuid = "test")
    private val stepsOrSleep = stepsOnly.copy(sleepEnabled = true)
    private val stepsAndSleep = stepsOrSleep.copy(requireAllConditions = true)

    @Test
    fun `하나만 채워도 모드에서 조건을 켜면 느슨해진다`() {
        assertTrue(stepsOrSleep.isLooserThan(stepsOnly))
        // 이미 7시간을 잔 날 수면을 켜도 기다리는 동안에는 걸음만 봅니다.
        val waiting = stepsOrSleep.strictestWith(stepsOnly)
        assertFalse(UnlockEvaluator.isUnlocked(waiting, stat(steps = 100, sleep = 480)))
        assertTrue(UnlockEvaluator.isUnlocked(waiting, stat(steps = 8000)))
    }

    @Test
    fun `하나만 채워도 모드에서 조건을 끄면 엄해진다`() {
        assertFalse(stepsOnly.isLooserThan(stepsOrSleep))
        assertEquals(stepsOnly, stepsOnly.strictestWith(stepsOrSleep))
    }

    @Test
    fun `모두 채워야 모드에서는 켜면 엄해지고 끄면 느슨해진다`() {
        val stepsAll = stepsOnly.copy(requireAllConditions = true)
        assertFalse(stepsAndSleep.isLooserThan(stepsAll))
        assertTrue(stepsAll.isLooserThan(stepsAndSleep))
        assertFalse(UnlockEvaluator.isUnlocked(stepsAll.strictestWith(stepsAndSleep), stat(steps = 8000)))
    }

    @Test
    fun `모두에서 하나만으로 바꾸면 느슨해지고 반대는 엄해진다`() {
        assertTrue(stepsOrSleep.isLooserThan(stepsAndSleep))
        assertFalse(stepsAndSleep.isLooserThan(stepsOrSleep))
    }

    @Test
    fun `목표는 낮추면 느슨해지고 올리면 엄해진다`() {
        assertTrue(stepsOnly.copy(stepGoal = 7500).isLooserThan(stepsOnly))
        assertFalse(stepsOnly.copy(stepGoal = 8500).isLooserThan(stepsOnly))
        // 꺼 둔 조건의 목표는 잠금에 쓰이지 않습니다.
        assertFalse(stepsOnly.copy(sleepGoalHours = 5f).isLooserThan(stepsOnly))
    }

    @Test
    fun `마지막 조건을 끄는 건 느슨해지는 것이라 지금 조건이 남는다`() {
        val none = stepsOnly.copy(stepsEnabled = false)
        assertTrue(none.isLooserThan(stepsOnly))
        assertTrue(none.strictestWith(stepsOnly).stepsEnabled)
        assertFalse(stepsOnly.isLooserThan(none))
    }

    @Test
    fun `걸음을 수면으로 갈아타는 동안에는 걸음이 남는다`() {
        val sleepOnly = stepsOnly.copy(stepsEnabled = false, sleepEnabled = true)
        val waiting = sleepOnly.strictestWith(stepsOnly)
        assertFalse(UnlockEvaluator.isUnlocked(waiting, stat(sleep = 480)))
        assertTrue(UnlockEvaluator.isUnlocked(waiting, stat(steps = 8000)))
    }

    @Test
    fun `완화를 기다리는 동안에도 올린 목표와 새로 고른 앱은 바로 적용된다`() {
        val next = stepsOrSleep.copy(stepGoal = 10_000, blockedAppIds = setOf("a"))
        val waiting = next.strictestWith(stepsOnly)
        assertEquals(10_000, waiting.stepGoal)
        assertEquals(setOf("a"), waiting.blockedAppIds)
        assertFalse(waiting.sleepEnabled)
    }

    /**
     * 조건 · 모드 · 목표의 모든 조합에서, 기다리는 동안의 규칙이 **지금 규칙보다 쉽게 열리는
     * 날이 하루도 없고**, 느슨함 판정이 실제로 열리는 날과 맞는지 하나하나 대조합니다.
     */
    @Test
    fun `어떤 변경도 대기 기간 전에 잠금을 더 쉽게 열지 않는다`() {
        val rules = buildList {
            for (bits in 0 until 16) for (steps in listOf(5000, 8000)) for (focus in listOf(1, 3)) {
                add(
                    stepsOnly.copy(
                        stepsEnabled = bits and 1 != 0,
                        sleepEnabled = bits and 2 != 0,
                        pomodoroEnabled = bits and 4 != 0,
                        requireAllConditions = bits and 8 != 0,
                        stepGoal = steps,
                        pomodoroGoal = focus,
                    ),
                )
            }
        }
        val days = listOf(0, 5000, 8000).flatMap { steps ->
            listOf(0, 420).flatMap { sleep -> listOf(0, 1, 3).map { stat(steps, sleep, it) } }
        }
        for (current in rules) for (next in rules) {
            val label = "$current → $next"
            val easier = days.any { UnlockEvaluator.isUnlocked(next, it) && !UnlockEvaluator.isUnlocked(current, it) }
            assertEquals(label, easier, next.isLooserThan(current))
            val waiting = next.strictestWith(current)
            days.filter { UnlockEvaluator.isUnlocked(waiting, it) }
                .forEach { assertTrue(label, UnlockEvaluator.isUnlocked(current, it)) }
            // 느슨해진 게 없으면 바꾼 규칙이 그대로 적용됩니다 — 기다릴 게 남지 않습니다.
            if (!easier) assertEquals(label, next, waiting)
        }
    }

    private fun stat(steps: Int = 0, sleep: Int = 0, focus: Int = 0) = DailyStat(
        deviceUuid = "test",
        date = LocalDate.of(2026, 12, 22),
        steps = steps,
        sleepMinutes = sleep,
        pomodoroSessions = focus,
    )
}
