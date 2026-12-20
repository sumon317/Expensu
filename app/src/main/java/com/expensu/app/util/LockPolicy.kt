package com.expensu.app.util

/**
 * Pure decision for the biometric app lock, so the security-relevant behaviour
 * is unit-testable: the UI must stay locked until settings are loaded, and it
 * must fail closed - never treat an unavailable authenticator as "unlocked".
 */
object LockPolicy {

    fun shouldLock(
        settingsLoaded: Boolean,
        lockEnabled: Boolean,
        unlockedThisSession: Boolean
    ): Boolean = !settingsLoaded || (lockEnabled && !unlockedThisSession)
}
