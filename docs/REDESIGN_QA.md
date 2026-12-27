# Lydicrest 0.9.0 verification handoff

## Implemented locally

- Design.kt and ProgressIndicator.kt define the dark sage and espresso theme, glass panels, dock, weekly dial, progress bars and motion.
- MainActivity.kt owns tab state, Home, Back and session completion. Only dock tabs retain their position between visits. A fresh workout starts with no groups selected.
- WorkoutScreens.kt and SetEditor.kt cover group selection, timer, previous workouts, exercise focus, set editing and completion. WorkoutRepository.kt rejects incomplete sets on completion.
- WorkoutHistoryScreen.kt and ProgressScreen.kt cover summaries, edits, deletion, monthly training days and exercise records.
- LibraryManagerScreen.kt, BodyweightScreen.kt, SettingsScreen.kt and ExportScreen.kt cover search, filters, forms, units, transfers and restore.
- No schema migration or signing change. NavigationTest.kt uses an isolated in-memory Room database at up to 320 dp wide.

## Local verification

All 19 existing JUnit tests passed in a standalone Kotlin/JVM run. The harness in ignored .local used the original tests and pure code, stripping Room annotations from entity copies and extracting standalone functions from Android-dependent sources. Coverage includes dates, seed data, conversion, workout rules, performance, backup validation and export helpers. This does not exercise Android, Room transactions, file providers or real export files.

## Resume here

1. Use JDK 17, Gradle 8.13 and Android SDK 36. Run `gradle :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest`. Fix any build errors before device testing. Android SDK, emulator and cached Android dependencies were unavailable on the development machine.
2. On a disposable emulator run `gradle :app:connectedDebugAndroidTest`. Check NavigationTest for settings and weight persistence, tab navigation, search, workout completion, deletion and reset of group selection. These tests have not run yet.
3. Run the manual checks below on compact and large screens. Inspect Logcat and capture screenshots of any clipping or inconsistent states. Use large text, TalkBack, system animations off, landscape and the keyboard open. Inspect transitions and scrolling with frame profiling enabled.
4. Verify an update over 0.8.0 with the same signing certificate and a backup. Do not uninstall. Check history, active timer, units, library, progress and bodyweight after restart.

## Manual device checks still pending

- Home and dock — empty, partial and over-target weeks, expand and collapse targets, change tabs and return, Back and rotation.
- Session — group order, pause, resume, background, restart, previous details, exercise picker, historical stats, all measurement formats, decimal separator, invalid values, conversion, edit previous sets, remove, cancel, complete, reopen and finish. Verify summary appears once.
- History and progress — edit completed session, cancel and confirm deletion, compare weekly and monthly counts and records, month navigation, group and exercise drill-down, previous and next sessions. Use disposable data for deletion and sample tools.
- Library — filter, search, clear, empty results, create, validate, edit and archive. Check snapshots in old workouts.
- Bodyweight and settings — empty state, date and value errors, add, edit, delete, unit change and restart.
- Data — cancel picker, simulate failure, open CSV and XLSX, preview valid backup, reject invalid backup, cancel and confirm restore in a disposable install. Verify all data and paused timer.
