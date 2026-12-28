# Lydicrest 1.0.0-rc1

**Decision — hold public release.** Version code 17 is prepared for Android verification. Application ID, Room version 3, existing migrations, signing configuration, offline operation and JSON version 1 are unchanged. No new permissions or dependencies.

## Audit and priorities

| Priority | Finding | Work and evidence |
| --- | --- | --- |
| High | Pending set edits could be cancelled when a lazy row left composition. | A lifecycle ViewModel owns the write scope for sets, library, preferences and bodyweight. Confirm on a device during scrolling, Back and rotation. Process termination can still interrupt an uncommitted write. |
| High | Restore validated a provider file twice and could replace data from different contents than the preview. | Restore consumes the validated snapshot within one Room transaction. Invalid IDs, unknown measurement types, inconsistent workout groups and a missing active selection are rejected. The write path checks the same 50 MB limit as import. Exercise the provider and Room tests before release. |
| High | Android compilation, device testing and upgrade evidence missing. | The local offline build failed during Android plugin configuration on Gradle 9.8.1. It never reached Kotlin compilation or lint. Use Gradle 8.13, JDK 17 and SDK 36. |
| Medium | Every summary fetched all completed sets and repeatedly filtered the result. | Scope prior sets to the workout’s exercise IDs and earlier sessions. Group once for record comparisons. |
| Medium | Set entry and exercise selection required excessive scrolling and typing. | Search the picker by exercise or target. Repeat the latest valid set only on explicit tap. Recheck the full snapshot and order inside the transaction. Repeated sets are independent, editable and counted immediately. |
| Medium | Draft sets, file transfer errors and selection state were easy to miss. | Show draft count before finishing, selection ticks, actionable validation, file operation status and a leave warning. Bodyweight saves reject a second tap while pending. |
| Medium | Spreadsheet applications could interpret user-entered CSV text as formulas. | Prefix formula-like text with a single quote in CSV. Numeric values and backup data stay unchanged. Backups are unencrypted and the UI now explains that. |
| Medium | Clock updates could invalidate a large part of the workout UI. | Keep the second-by-second state in the visible clock. Reuse grouped sets and prior choices. |
| Low | Small charts and separate row/checkbox hit targets made selection harder. | Give monthly bars a 48 dp minimum width with horizontal overflow and expose group selection as one checkbox. |

## Evidence and design decisions

- [Android Compose performance](https://developer.android.com/develop/ui/compose/performance/bestpractices) informed deferred clock reads and caching list transformations.
- [Android accessibility defaults](https://developer.android.com/develop/ui/compose/accessibility/api-defaults) informed minimum touch targets and a single actionable parent for group selection.
- [Nielsen's usability heuristics](https://www.nngroup.com/articles/ten-usability-heuristics/) informed validation, transfer feedback and preview-before-replace.
- [Hevy previous workout values](https://help.hevyapp.com/hc/en-us/articles/34105442929943-Previous-Workout-Values-Vs-Routine-Values-How-to-Adjust-in-Settings) informed the distinction between previous performance and a deliberate new log. Previous values remain read-only until the user records a set.

## Local verification

- 45 Kotlin files parsed using Kotlin PSI. This does not type-check Android or Compose APIs.
- 29 JUnit tests passed in a standalone JVM build. The harness under ignored .local compiles original tests, pure sources, copied model declarations with Room annotations stripped, and functions extracted from repositories and exporters. Coverage includes training dates, performance, repeated sets, backup validation, conversions and export helpers. Run Gradle tests separately.
- Synthetic SQLite experiment with 1,000 sessions, six exercises each, four sets each and 60 exercise IDs. Median query plus fetch over seven warm runs was 81.12 ms for 24,000 rows and 7.14 ms for the 2,376 relevant rows. A second run measured 84.36 ms and 6.88 ms respectively. Compared rows exactly against filtered baseline. Run `python -B scripts/benchmark_history.py`. This is a desktop query benchmark only.
- Manifest review found no requested permissions. Automatic Android backup stays disabled. Signing is environment-based. Private key and signing helper files are ignored. A complete dependency vulnerability scan requires the resolved dependency graph and remains open.

## Release gates in order

1. Use an SDK-equipped build environment. Run `gradle :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest`. Resolve compiler and lint errors. Inspect resolved runtime dependencies and advisory reports. Check production signing and verify the release build does not expose debug sample tools.
2. Use a disposable Android emulator for `gradle :app:connectedDebugAndroidTest`. NavigationTest, MotionTest and DataIntegrityTest cover UI flows, timing, stale repeats, deletion, changed provider contents and paused restore. These tests are written and unexecuted.
3. Verify the following on compact and large screens, API 26 and 36, with TalkBack, large text, keyboard, reduced motion, portrait and landscape.

| Area | Checks |
| --- | --- |
| Startup and Home | Fresh launch, saved lb preference, resume paused/running workout, rotate, midnight/week boundary, repeated tabs, expanded target preservation |
| Session | Group ordering, search and clear, previous sessions, edit last digit then rapidly scroll and return, switch unit, all seven measurement types, repeat, remove, cancel, pause, complete, finish with drafts |
| History and Progress | Edit a completed workout, record comparisons and deletion, month navigation, short months, zero data, switch rings, exercise search and six-month selection |
| Library and bodyweight | Create and move targets, add and edit exercises, filter, invalid numbers, commas, date errors, conversion, duplicate taps, edit and delete |
| Data and settings | Cancel file picker, storage error, rotate during export, inspect CSV and workbook, reject malformed backups, restore only in isolation, verify preferences and timers |
| Upgrade | Back up first. Install over the last signed build with matching certificate on a test device. Compare counts, sets, record dates and preferences before and after. Do not uninstall. |

4. Capture cold start, memory, APK size and frame timing for tab changes and long lists on the same device in comparable builds. No phone speed or rendering claims are established by the SQLite benchmark.

## After V1

1. Automate release-device benchmarks and migration fixtures for each supported schema.
2. Consider an optional rest timer after observing real logging sessions.
3. Consider encrypted portable backups after agreeing on key recovery. This needs a separate product decision.
