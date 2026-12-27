# Lydicrest 0.11.0 verification handoff

## Monthly Progress

ProgressScreen.kt displays a calendar, muscle coverage and comparable improvements. MonthlyReview.kt computes the selected period against the previous one. The open month compares elapsed calendar days up to the end of the shorter previous month. Past months compare full calendar months. Session counts use start dates and completed sets use completion dates. Exercise charts cover six months ending with the selection. AppDatabase.kt adds two read queries with no schema migration.

25 standalone JVM tests passed, including six new monthly checks. The two SQL statements passed in-memory SQLite fixture tests. Android compilation, interaction tests and device performance remain unverified. Follow the Android commands below. Verify previous and current month navigation, all three rings, empty months, crossing a month boundary, editing and deleting a session, search and chart selection, and comma input in bodyweight. Check the report against a restored backup on a disposable device.

## Landscape and navigation pass

MainActivity.kt switches screens directly and retains tab state. TabData.kt shares Room catalog and history flows across visits for 15 seconds. Progress reuses weekly counts. Atmosphere.kt decodes drawable-nodpi/summit.png off the main thread. Home uses scroll-linked landscape shading. Glass.kt animates the selection indicator. Library target controls are under Manage.

The 40 Kotlin sources parsed successfully, the 1536 × 1024 PNG decoded locally, and the previously compiled standalone suite passed 19 tests. Android compilation, rendering and frame performance remain unverified. Run the Android commands under Resume here before release.

Compare 0.9.2 and 0.10.0 on the same device with the same saved data. Record first and repeated Home → Progress → History → Library visits and repeat after 20 seconds idle. Check frame times and slow frames with Android Studio System Trace. Verify current history after deletion and restore, expansion and scroll restoration, the Manage controls, text contrast while scrolling and system animations off. NavigationTest includes rapid touch and Home expansion checks.

## Earlier 0.9.2 motion pass

Motion.kt adds shared Material button feedback and a startup skeleton after 140 ms. Glass.kt handles lens travel and reflections. Atmosphere.kt animates two radial gradients on graphics layers for up to 6.8 seconds after navigation. Design.kt keeps the serif wordmark separate from sans-serif headings. Panel resizing is now limited to explicit expanding sections. MainActivity.kt uses a short fade without page movement.

Local checks passed for Kotlin syntax across 39 files and the existing 19 standalone JVM tests. The latter reran the previously compiled pure logic suite. All 71 button calls retained the same filled, outlined or text style. These checks do not compile Compose or measure responsiveness.

Run the Android build and device steps below next. MotionTest covers delayed startup feedback and button release and disable behaviour. NavigationTest includes a second tab tap during a transition. Both require an Android test device. Compare scrolling and frame timing against 0.9.1 with the same history data while the light moves and after it settles. Check animations disabled, rapid switching, press cancellation by scrolling, mouse hover, keyboard focus and expansion at large text sizes.

## Espresso refinement

Glass.kt provides the floating dock, session and unit controls. Atmosphere.kt draws the Home ridgeline, lighting and wordmark. The shared crest.xml vector appears in the adaptive launcher and Home tab. Design.kt provides espresso, charcoal, amber and cream colours with system serif headings and sans-serif body text. NavigationTest now checks tab selection semantics.

Before release, inspect the launcher under circular and rounded masks. Check the wordmark at 320 dp and large font sizes, both directions of the session switch, tab highlights after rapid taps and selected units after restart. Compare blur on Android 12+ with the fallback on older devices. Verify overlaid contrast on hardware. Static colour samples measured 5.75 to 16.25 against their chosen backgrounds.

## Implemented locally

- Design.kt and ProgressIndicator.kt define the theme, panels, weekly dial, progress bars and motion.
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
4. Verify an update over the installed stable version with the same signing certificate and a backup. Do not uninstall. Check history, active timer, units, library, progress and bodyweight after restart.

## Manual device checks still pending

- Home and dock — empty, partial and over-target weeks, expand and collapse targets, change tabs and return, Back and rotation.
- Session — group order, pause, resume, background, restart, previous details, exercise picker, historical stats, all measurement formats, decimal separator, invalid values, conversion, edit previous sets, remove, cancel, complete, reopen and finish. Verify summary appears once.
- History and progress — edit completed session, cancel and confirm deletion, compare weekly and monthly counts and records, month navigation, group and exercise drill-down, previous and next sessions. Use disposable data for deletion and sample tools.
- Library — filter, search, clear, empty results, create, validate, edit and archive. Check snapshots in old workouts.
- Bodyweight and settings — empty state, date and value errors, add, edit, delete, unit change and restart.
- Data — cancel picker, simulate failure, open CSV and XLSX, preview valid backup, reject invalid backup, cancel and confirm restore in a disposable install. Verify all data and paused timer.
