package com.expensu.app.util

import com.expensu.app.util.BudgetPeriodCalc.FREQ_MONTHLY
import com.expensu.app.util.BudgetPeriodCalc.FREQ_WEEKLY
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class BlueTeamRegressionTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private fun millis(y: Int, m: Int, d: Int) =
        LocalDateTime.of(y, m, d, 9, 0).atZone(zone).toInstant().toEpochMilli()

    // ---- HIGH: nextDueFrom must never loop unbounded ----

    @Test
    fun `nextDueFrom returns anchor when never run`() {
        val anchor = millis(2026, 1, 31)
        assertTrue(BudgetPeriodCalc.nextDueFrom(anchor, null, FREQ_MONTHLY, zone) == anchor)
    }

    @Test
    fun `nextDueFrom advances one month`() {
        val anchor = millis(2026, 1, 31)
        val next = BudgetPeriodCalc.nextDueFrom(anchor, millis(2026, 2, 5), FREQ_MONTHLY, zone)
        assertTrue(next > millis(2026, 2, 5))
        assertTrue(next == millis(2026, 2, 28))
    }

    @Test
    fun `nextDueFrom is strictly after a month-end clamped run date`() {
        val anchor = millis(2026, 1, 31)
        val lastRun = millis(2026, 4, 30) // equals anchor + 3 months after clamping
        val next = BudgetPeriodCalc.nextDueFrom(anchor, lastRun, FREQ_MONTHLY, zone)
        assertTrue(next > lastRun)
    }

    @Test
    fun `nextDueFrom survives a corrupt far-future lastRunDate`() {
        val anchor = millis(2026, 1, 31)
        val started = System.nanoTime()
        val next = BudgetPeriodCalc.nextDueFrom(anchor, Long.MAX_VALUE, FREQ_MONTHLY, zone)
        val elapsedMs = (System.nanoTime() - started) / 1_000_000
        assertTrue("must return promptly, took $elapsedMs ms", elapsedMs < 100)
        assertTrue(next > 0)
    }

    @Test
    fun `nextDueFrom handles weekly far-future run date`() {
        val anchor = millis(2026, 1, 5)
        val next = BudgetPeriodCalc.nextDueFrom(anchor, Long.MAX_VALUE, FREQ_WEEKLY, zone)
        assertTrue(next > 0)
    }

    // ---- HIGH: restore must reject non-backup JSON before touching data ----

    @Test
    fun `random json is rejected`() {
        assertNotNull(BackupHelper.validateBackup("""{"a":1}"""))
    }

    @Test
    fun `invalid json text is rejected`() {
        assertNotNull(BackupHelper.validateBackup("not json at all"))
    }

    @Test
    fun `future schema version is rejected`() {
        assertNotNull(BackupHelper.validateBackup("""{"schemaVersion":99,"transactions":[]}"""))
    }

    @Test
    fun `a real backup shape is accepted`() {
        assertNull(BackupHelper.validateBackup("""{"schemaVersion":6,"transactions":[{"id":1}]}"""))
    }

    @Test
    fun `an older supported backup is accepted`() {
        assertNull(BackupHelper.validateBackup("""{"schemaVersion":5,"transactions":[],"accounts":[]}"""))
    }
}
