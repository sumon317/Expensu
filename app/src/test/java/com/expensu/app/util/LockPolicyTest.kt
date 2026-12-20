package com.expensu.app.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockPolicyTest {

    @Test
    fun `stays locked until settings load, even with the lock disabled`() {
        assertTrue(LockPolicy.shouldLock(settingsLoaded = false, lockEnabled = false, unlockedThisSession = false))
    }

    @Test
    fun `stays locked until settings load even after an unlock`() {
        assertTrue(LockPolicy.shouldLock(settingsLoaded = false, lockEnabled = true, unlockedThisSession = true))
    }

    @Test
    fun `fails closed when the lock is enabled and not unlocked`() {
        assertTrue(LockPolicy.shouldLock(settingsLoaded = true, lockEnabled = true, unlockedThisSession = false))
    }

    @Test
    fun `an unlocked session passes an enabled lock`() {
        assertFalse(LockPolicy.shouldLock(settingsLoaded = true, lockEnabled = true, unlockedThisSession = true))
    }

    @Test
    fun `a disabled lock does not lock after load`() {
        assertFalse(LockPolicy.shouldLock(settingsLoaded = true, lockEnabled = false, unlockedThisSession = false))
    }
}
