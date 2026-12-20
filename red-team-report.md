# Red Team Report – Expensu (`com.expensu.app`)

- **Date:** 2026-12-20
- **Target:** `/home/sumon/code/expensu/expensu` @ `de57c79` (Kotlin / Jetpack Compose / Room)
- **Rules of engagement:** local, read-only, non-destructive; findings only, nothing fixed during the attack phase.
- **Method:** four parallel attacker personas – Mobile/Android, Data Exposure, Logic/Injection, Supply Chain.
- **Outcome:** 2 HIGH, 13 MEDIUM, 19 LOW, 4 INFO (after de-duplication).

## Summary

| # | Severity | Finding | Area |
|---|----------|---------|------|
| 1 | HIGH | JSON restore wipes every table *before* validating the backup contents | Logic |
| 2 | HIGH | `nextDueFrom` loops unbounded when `lastRunDate` is far in the future (main-thread freeze) | Logic |
| 3 | MEDIUM | Biometric lock **fails open** when no credential is enrolled, and never re-locks | AuthN |
| 4 | MEDIUM | Ledger data in plaintext SharedPreferences, swept into cloud backup / device transfer | Data |
| 5 | MEDIUM | Release builds silently fall back to the public debug signing key | Supply |
| 6 | MEDIUM | Refunds double-counted: posted as income *and* subtracted from the expense | Logic |
| 7 | MEDIUM | Refund ledger is a denormalized counter updated non-atomically | Logic |
| 8 | MEDIUM | `payNow` writes a stale bill copy back → duplicate auto-post, reverted card amount | Logic |
| 9 | MEDIUM | Auto-post runs from two code paths without transaction/idempotency | Logic |
| 10 | MEDIUM | Budget rollover double-counts current spending and compounds | Logic |
| 11 | MEDIUM | Loan EMI: unbounded tenure → OOM preallocation / NaN | Logic |
| 12 | MEDIUM | Exact split shares never validated against the expense total | Logic |
| 13 | MEDIUM | Backup values imported without type/range validation | Logic |
| 14 | MEDIUM | GitHub Actions pinned to mutable tags | Supply |
| 15 | MEDIUM | `contents: write` + signing secrets exposed to the whole Gradle invocation | Supply |
| 16 | LOW | DataStore backup exclusion points at the old file name | Data |
| 17 | LOW | Bill reminders show title + amount on the lock screen | Data |
| 18 | LOW | Room DB (whole ledger, policy numbers) stored unencrypted | Data |
| 19 | LOW | JSON backup / CSV export are plaintext with no encryption option | Data |
| 20 | LOW | No `FLAG_SECURE` – ledger visible in recents thumbnail / screenshots | Data |
| 21 | LOW | Widgets display financial data while app lock is enabled | Data |
| 22 | LOW | Exported `MainActivity` navigates an unchecked `open_route` extra | Mobile |
| 23 | LOW | `expensu://add` custom scheme is unverified and BROWSABLE | Mobile |
| 24 | LOW | Unbounded JSON import text / nesting | Logic |
| 25 | LOW | Quick-phrase parser can return Infinity → crash; `"1,234"` parsed as 1.234 | Logic |
| 26 | LOW | `splitByShares` can assign a negative share | Logic |
| 27 | LOW | No upper bound on amounts; aggregates overflow to Infinity | Logic |
| 28 | LOW | Biweekly budget bounds not anchored to a cycle | Logic |
| 29 | LOW | CSV import: no size limits, silent column fallbacks, no dedupe | Logic |
| 30 | LOW | Non-atomic read-modify-write in loan/goal/budget repositories | Logic |
| 31 | LOW | Widget snapshot SharedPreferences read-then-write race | Logic |
| 32 | LOW | Gradle wrapper has no SHA-256 pin; wrapper jar never validated | Supply |
| 33 | LOW | No dependency verification metadata / lockfiles | Supply |
| 34 | LOW | Signing credentials exported to unit-test task too | Supply |
| 35 | INFO | No known-vulnerable dependency versions; offline check only | Supply |
| 36 | INFO | `.gitignore` misses `keystore.properties` (no key material ever committed) | Data |
| 37 | INFO | Demo/showcase seeder ships in release builds | Data |
| 38 | INFO | Market-data egress limited to ticker symbols and typed search terms | Data |


## Blue-team status

**FIXED (15):** #1 restore validation · #2 bounded next-due · #3 lock fail-closed/re-lock/loaded-gate ·
#4 widget-prefs backup exclusion · #5 release signing guard · #6 refund income double-count · #7 refund
atomicity + guards · #8 `payNow` stale write · #11 EMI clamp · #14 actions pinned to SHAs · #15 secrets
scoped to the signing step + `persist-credentials: false` · #16 DataStore backup path · #17 notification
lock-screen redaction · #22 route allowlist · #25 Infinity guard · #26 negative share clamp ·
#27 amount cap · #32 wrapper SHA-256 pin.

**OPEN (deferred with reason):** #9 worker/dashboard auto-post unification (needs a single-path refactor) ·
#10 rollover overlap · #12 exact-split validation · #13 per-field backup validation · #18 SQLCipher ·
#19 backup encryption · #20 FLAG_SECURE (deliberately deferred while screenshot-based QA is in use) ·
#21 locked widgets · #23 App Links · #24 JSON size caps · #28 biweekly anchor · #29 CSV limits ·
#30 repository transactions · #31 widget prefs race · #33 dependency verification (needs an online build) ·
#34 token scoping remainder.

**INFO #35-38:** awaiting explicit accept-risk sign-off; the demo seeder is the one I recommend gating.

---

## HIGH

### 1. [HIGH] JSON restore wipes every table before validating the backup
- **Location:** `util/BackupHelper.kt:339-357`, `ui/settings/SettingsViewModel.kt:238-251`
- **Class:** CWE-20 / CWE-1284
- **Evidence:** `schemaVersion` is written on export but never read on import. `db.withTransaction { transactionDao().deleteAll(); … }` runs before any content checks, and every section is optional (`root.optJSONArray("profiles")?.let { … }`). The SAF picker accepts generic JSON/text with no confirmation.
- **Repro:** save `{"a":1}` → Settings → Restore From JSON Backup → pick it → "Restored 0 records"; all transactions, groups, accounts and budgets are gone.
- **Impact:** irreversible total data loss from any unrelated/partial JSON file.
- **Fix:** validate fully first (schemaVersion, expected arrays, field types); refuse invalid files; confirm explicitly; keep a pre-restore snapshot.

### 2. [HIGH] `nextDueFrom` loops unbounded for a far-future `lastRunDate`
- **Location:** `util/BudgetPeriodCalc.kt:167-189`; sinks `ui/dashboard/DashboardViewModel.kt:179`, `ui/recurring/RecurringViewModel.kt:50`; source `util/BackupHelper.kt:575`
- **Class:** CWE-835 / DoS
- **Evidence:** `while (true) { … plusMonths(step) … if (candidateMillis > lastRunMillis) return … step++ }` runs on the main dispatcher inside `combine{}.stateIn(...)`. `lastRunDate` is restored unvalidated.
- **Repro:** restore a backup with `"lastRunDate": 9223372036854775807` on an active monthly bill → app freezes on launch (50M iterations ≈ 1.2 s measured; the full climb takes minutes before `DateTimeException`).
- **Impact:** persistent ANR on every launch and worker run.
- **Fix:** validate timestamps at import; compute the step directly (`ChronoUnit.MONTHS.between(anchor, lastRun) + 1`); cap iterations; move off the main thread.

## MEDIUM

### 3. [MEDIUM] Biometric lock fails open and never re-locks
- **Location:** `MainActivity.kt:269-271, 337-340, 250`
- **Class:** OWASP M4 / CWE-636, CWE-613
- **Evidence:** `if (manager.canAuthenticate(...) != BIOMETRIC_SUCCESS) { unlockedThisSession = true; return }`. `unlockedThisSession` is only ever set to `true`; there is no `onStop` reset, and `isLocked` starts from the default `biometricLockEnabled = false` until DataStore emits.
- **Repro:** enable the lock on a device with no PIN/biometrics → relaunch → ledger opens unprompted. Unlock once, press Home, return from Recents → still unlocked.
- **Impact:** the only in-app access control is silently disabled exactly when it cannot be enforced, and lasts for the whole process lifetime.
- **Fix:** fail closed, keep a locked placeholder until settings load, re-lock on `ON_STOP`, add `FLAG_SECURE`.

### 4. [MEDIUM] Ledger data mirrored to backup-included SharedPreferences
- **Location:** `widget/WidgetSnapshot.kt:26-44`, `ui/dashboard/DashboardViewModel.kt:239-248`, `AndroidManifest.xml:9`, `res/xml/backup_rules.xml:8-13`, `res/xml/data_extraction_rules.xml:9-20`
- **Class:** MASVS-STORAGE-1 / CWE-312, CWE-524
- **Evidence:** recent-transaction text, budget, group balance, next bill and goal amounts are persisted to `expensu_widget_snapshot` prefs; `allowBackup="true"` and the rules exclude only the DB and a stale DataStore path, so `shared_prefs` is backed up.
- **Repro:** use the dashboard, then read `shared_prefs/expensu_widget_snapshot.xml` (debug build) or inspect the auto-backup payload.
- **Impact:** financial data leaves the sandbox into Google backup / device transfer in plaintext, readable despite the lock.
- **Fix:** exclude the prefs (or use `noBackupFilesDir`); stop persisting transaction text; consider `allowBackup="false"`.

### 5. [MEDIUM] Release builds fall back to the public debug signing key
- **Location:** `app/build.gradle.kts:26-46`
- **Class:** CWE-321, CWE-1188
- **Evidence:** `signingConfig = if (releaseKeystoreFile != null) release else debug`.
- **Repro:** `env -u KEYSTORE_FILE ./gradlew :app:assembleRelease` → `CN=Android Debug`; anyone can sign an accepted "update".
- **Impact:** forged updates for any debug-signed release.
- **Fix:** fail the release build when no keystore is configured.

### 6. [MEDIUM] Refunds double-counted
- **Location:** `data/repository/TransactionRepository.kt:46-59`, `util/RefundCalc.kt:22-23`, `ui/insights/InsightsViewModel.kt:133-134`, `ui/dashboard/DashboardViewModel.kt:156-157`
- **Class:** CWE-682
- **Evidence:** a refund is stored as `income`, and `netSpend` also subtracts `refundedAmount` from the original expense.
- **Repro:** ₹1000 refundable expense, ₹1000 refund → Insights: Spent ₹0, Income ₹1000 (net +₹1000, real cash flow 0); Dashboard counts gross expense + refund income → the two screens disagree.
- **Impact:** inflated income, savings rate and PDF totals.
- **Fix:** one representation – either gross expense + refund income (drop the `netSpend` subtraction) or netted expense with refund rows excluded from income.

### 7. [MEDIUM] Refund counter is denormalized and non-atomic
- **Location:** `data/repository/TransactionRepository.kt:39-61`
- **Class:** CWE-362 / CWE-682
- **Evidence:** `getById` → `update` → `upsert` without `@Transaction`; no `type == "expense"` check; `NaN` passes the `<= 0` guard.
- **Repro:** double-tap refund → two income rows, one increment. Delete the refund row → the original stays reduced. Delete the original → the income row remains.
- **Impact:** refund center drifts from the real ledger.
- **Fix:** `@Transaction`; derive `refundedAmount` from refund rows (or cascade delete); reject non-expense originals and non-finite amounts.

### 8. [MEDIUM] `payNow` lost update → duplicate auto-post
- **Location:** `ui/recurring/RecurringViewModel.kt:96-110`, `data/repository/RecurringRepository.kt:28-50`
- **Class:** CWE-362
- **Evidence:** `recordBillPayment(bill, …)` advances `lastRunDate`, then `upsert(bill.copy(installmentPaid = paid …))` writes the stale copy back.
- **Repro:** autoPost bill with installments → Pay now → reopen dashboard → the same occurrence is posted again; a credit card's reset `amount` is reverted.
- **Impact:** duplicate expenses, reverted card state.
- **Fix:** one `@Transaction` re-reading the row; move installment advancement into `recordBillPayment`.

### 9. [MEDIUM] Auto-post duplicated across two code paths
- **Location:** `work/RecurringReminderWorker.kt:30-63`, `data/repository/RecurringRepository.kt:53-81`, `ui/dashboard/DashboardViewModel.kt:87`
- **Class:** CWE-362
- **Evidence:** both read `lastRunDate`, insert, and write back – with different caps (6 vs 12), no transaction, and the worker opening a second Room connection with `fallbackToDestructiveMigration(dropAllTables = true)`.
- **Repro:** due autoPost bill, app open while the 12-hour worker fires → both post.
- **Impact:** duplicate entries; latent destructive fallback in the worker.
- **Fix:** single path; conditional `UPDATE … WHERE lastRunDate = :expected`; unique index; reuse the singleton DB.

### 10. [MEDIUM] Budget rollover compounds
- **Location:** `ui/dashboard/DashboardViewModel.kt:277-287`, `data/repository/BudgetRepository.kt:42-53`, `util/BudgetPeriodCalc.kt:75-79`
- **Class:** CWE-682
- **Evidence:** rollover = current remaining, then `budgetAmount + rolloverAmount` for a window that still contains the same spending.
- **Repro:** ₹10,000 budget, ₹3,000 spent → new period ₹17,000 instead of ₹14,000 effective; repeating inflates further.
- **Impact:** budget and safe-to-spend inflate on each tap.
- **Fix:** carry over only across non-overlapping windows; atomic deactivate+insert.

### 11. [MEDIUM] Loan EMI: unbounded tenure → OOM / NaN
- **Location:** `util/LoanEmiCalc.kt:42`, `ui/loans/LoansScreen.kt:481-483`, `ui/loans/LoansViewModel.kt:55-56`, `util/BackupHelper.kt:464`
- **Class:** CWE-400 / CWE-682
- **Evidence:** `ArrayList<EmiInstallment>(tenureMonths)` with no range check; `(1.01)^100000 = Infinity` → NaN EMI stored.
- **Repro:** tenure `2147483647` → OOM; tenure `100000` at 12% → NaN schedule.
- **Fix:** clamp 1..600 at UI and sink; compute only the EMI when the schedule isn't needed; guard non-finite factors.

### 12. [MEDIUM] Exact split shares not validated
- **Location:** `ui/groups/GroupsViewModel.kt:177-190, 210-224`, `util/GroupSettlementCalc.kt:88-99`
- **Class:** CWE-682 / CWE-20
- **Evidence:** exact shares are saved as-is; nothing checks `sum == amountPrimary`.
- **Repro:** ₹1000 paid by Alice, exact {Bob:100} → balances sum to 900; Alice's +900 never settles.
- **Impact:** phantom receivables, unsettleable suggestions.
- **Fix:** require `|sum − amount| < 0.005` before saving; show the delta.

### 13. [MEDIUM] Backup values imported without validation
- **Location:** `util/BackupHelper.kt:382, 400, 464, 575, 672, 690`
- **Class:** CWE-20
- **Evidence:** `optDouble` accepts `"NaN"`, `"Infinity"`, `"1e400"`; negatives accepted; `type = "Transfer"` falls into the expense branch of `AccountBalanceCalc`.
- **Repro:** restore a crafted backup with `"openingBalance": "NaN"` → net worth NaN; `refundedAmount: 999999` on a ₹10 expense → refund summary broken.
- **Impact:** corrupted financial state that can't be repaired in the UI.
- **Fix:** validate all fields (finite, ≥ 0, `0 ≤ refunded ≤ amount`, whitelisted type, transfer needs `toAccountId`); reject the whole file on violation.

### 14. [MEDIUM] GitHub Actions pinned to mutable tags
- **Location:** `.github/workflows/release.yml:26, 32, 38, 43`
- **Class:** CICD-SEC-3 / CWE-829
- **Evidence:** `actions/checkout@v4`, `setup-java@v4`, `setup-android@v3`, `cache@v4` – movable tags.
- **Impact:** a compromised action runs with `contents: write` and the signing secrets.
- **Fix:** pin to full commit SHAs with version comments; let Dependabot update them.

### 15. [MEDIUM] Release workflow over-privileged
- **Location:** `.github/workflows/release.yml:8-9, 60-66`
- **Class:** CWE-250 / CICD-SEC-7
- **Evidence:** workflow-level `contents: write`; signing env vars are exported to the whole Gradle invocation including tests; checkout persists the token.
- **Impact:** any compromised build dependency or test can read the signing secrets and push tags/releases.
- **Fix:** split build and publish jobs; build job: `contents: read`, `persist-credentials: false`; scope secrets to the signing/publish step.

## LOW

| # | Finding | Location | Class | Fix |
|---|---------|----------|-------|-----|
| 16 | DataStore backup exclusion uses the old file name (`settings.preferences_pb` vs real `expensu_settings.preferences_pb`) | `SettingsRepository.kt:19`, `backup_rules.xml:12`, `data_extraction_rules.xml:13,19` | CWE-312 | correct the path |
| 17 | Bill reminder shows title + amount on lock screen (no `VISIBILITY_PRIVATE`, no `LOCAL_ONLY`) | `work/RecurringReminderWorker.kt:79-88`, `NotificationHelper.kt:63-70` | CWE-200 | redact public version |
| 18 | Room DB stored unencrypted (amounts, notes, policy numbers) | `di/AppModule.kt:33` | MASVS-STORAGE-1 | SQLCipher with Keystore-wrapped key |
| 19 | JSON backup / CSV export plaintext, no encryption option | `util/BackupHelper.kt:52-336`, `ui/settings/SettingsViewModel.kt:223-236` | CWE-312 | optional password encryption |
| 20 | No `FLAG_SECURE` – recents thumbnail / screenshots expose the ledger | `MainActivity.kt:252-257` | CWE-200 | add the flag |
| 21 | Widgets show balances/recent lines while the lock is enabled | `widget/ExpensuWidgets.kt:103`, `widget/WidgetSnapshot.kt:26` | CWE-200 | hide values when locked |
| 22 | Exported `MainActivity` navigates an unchecked `open_route` extra → crash / internal screens from any app | `MainActivity.kt:321`, `107-112`, `AndroidManifest.xml:18-33` | CWE-926 / CWE-20 | allowlist routes, wrap navigate |
| 23 | `expensu://add` custom scheme unverified and BROWSABLE | `AndroidManifest.xml:27-32` | CWE-939 | use https App Links or confirm |
| 24 | JSON import reads unbounded text and recurses on nesting | `ui/settings/SettingsViewModel.kt:241`, `util/BackupHelper.kt:340` | CWE-400 | cap size/depth |
| 25 | Quick phrase can yield Infinity → `BigDecimal.valueOf` crash; `"1,234"` → 1.234 | `util/QuickExpenseParser.kt:17,43-47`, `ui/add/AddTransactionViewModel.kt:199` | CWE-20 | `isFinite()` guard; MoneyParser |
| 26 | `splitByShares` can assign a negative last share | `util/GroupSettlementCalc.kt:54-72` | CWE-682 | largest-remainder + clamp |
| 27 | No upper amount bound; `sumOf` can overflow to Infinity | `util/MoneyParser.kt:61`, `ui/add/AddTransactionViewModel.kt:420-425`, `util/CsvExporter.kt:100` | CWE-20 | max amount at every sink |
| 28 | Biweekly budget bounds not anchored to a cycle | `util/BudgetPeriodCalc.kt:70-74` | CWE-682 | store cycle start |
| 29 | CSV import: no size/row cap, silent column fallbacks, no dedupe | `util/CsvExporter.kt:82-115`, `ui/settings/SettingsViewModel.kt:194-221` | CWE-400 / CWE-20 | caps, strict headers, preview |
| 30 | Non-atomic read-modify-write in loan/goal/budget repos | `DebtLoanRepository.kt:21-35`, `PlanningRepository.kt:29-38`, `BudgetRepository.kt:60-81` | CWE-362 | `@Transaction` + conditional updates |
| 31 | Widget prefs read-then-write race with async `apply()` | `widget/WidgetSnapshot.kt:28-46` | CWE-362 | serialize writers / DataStore |
| 32 | Gradle wrapper: no `distributionSha256Sum`, wrapper jar never validated | `gradle/wrapper/gradle-wrapper.properties:3` | CWE-494 | pin checksum + validation action |
| 33 | No dependency verification metadata / lockfiles | `gradle/libs.versions.toml:4-47` | CWE-1104 | `--write-verification-metadata sha256` |
| 34 | Signing credentials exported to the unit-test task as well | `.github/workflows/release.yml:60-66` | CWE-522 | scope secrets to the signing step |

## INFO

- **Dependencies:** all versions exact-pinned; only trusted repos (`google()`, `mavenCentral()`, `gradlePluginPortal()`); `org.json:json:20240303` is past its known CVEs. Offline CVE verification was not possible – run an SCA scan in CI.
- **`.gitignore`:** ignores `*.jks`/`*.keystore` but not `keystore.properties`; a full-history scan found **no key material ever committed**.
- **Demo seeder in release builds:** "Load Sample Budget…" is available to real users; cleanup relies on DataStore ID lists that a JSON restore clears.
- **Market-data egress:** only ticker symbols and typed search terms go to Yahoo (plus the static AMFI file); no amounts, names, IDs or auth headers. Suggestion: document it, drop the spoofed `Mozilla/5.0` UA, search on submit instead of per keystroke.

## Not covered
- Dynamic analysis on a rooted device (Frida, traffic interception) – static + device spot checks only.
- Play Console / distribution signing review; iOS equivalent.
- Full DAST of any backend – the app is offline-first and has no backend.
