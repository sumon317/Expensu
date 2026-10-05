# Expensu

Expense tracker Android app (offline-first).

## Stack

- Kotlin + Jetpack Compose (Material 3)
- Hilt (DI), Room (local DB), DataStore (settings), WorkManager (recurring transactions), Navigation Compose, Vico (charts)
- Min SDK 26, Target/Compile SDK 34, Java 17, AGP 8.5.2, Kotlin 2.0.21

## Features (P1–P3 scaffold)

- Dashboard, Add Transaction, History, Budgets, Recurring, Debts, Reports, Settings + CSV export

## Build

Requirements: Android SDK (API 34), JDK 17.

```bash
# Point SDK location (do not commit local.properties)
echo "sdk.dir=/path/to/Android/Sdk" > local.properties

./gradlew :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Tests:

```bash
./gradlew test
./gradlew connectedAndroidTest
```
