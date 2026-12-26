package com.steplock.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeHintTest {

    private fun hint(health: Boolean = false, battery: Boolean = true, notifications: Boolean = true, apps: Boolean = true) =
        homeHint(health, battery, notifications, apps)

    @Test
    fun `해 둘 일이 없으면 아무것도 권하지 않는다`() = assertNull(hint())

    @Test
    fun `알림이 꺼져 있으면 켜자고 한다`() =
        assertEquals(HomeHint.Notifications, hint(notifications = false))

    @Test
    fun `여럿이면 잃는 것이 큰 순서로 하나만`() {
        assertEquals(HomeHint.HealthSteps, hint(health = true, battery = false, notifications = false))
        assertEquals(HomeHint.Battery, hint(battery = false, notifications = false))
    }

    @Test
    fun `잠근 앱이 없으면 배터리와 알림은 권하지 않는다`() {
        assertNull(hint(battery = false, notifications = false, apps = false))
        assertEquals(HomeHint.HealthSteps, hint(health = true, apps = false))
    }
}
