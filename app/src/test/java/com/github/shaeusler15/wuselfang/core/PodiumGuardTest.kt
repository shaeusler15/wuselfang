package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PodiumGuardTest {
    @Test
    fun podiumKnoepfeErstNachSperreAktiv() {
        assertFalse(PodiumGuard.unlocked(0))
        assertFalse(PodiumGuard.unlocked(600))
        assertFalse(PodiumGuard.unlocked(PodiumGuard.LOCK_MS - 1))
        assertTrue(PodiumGuard.unlocked(PodiumGuard.LOCK_MS))
        assertTrue(PodiumGuard.unlocked(5_000))
    }
}
