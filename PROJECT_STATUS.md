# Project status

Updated: 2026-12-27

## Completed

- Created native Android project files with Kotlin, Jetpack Compose, Room, and a dark theme.
- Set stable application ID `com.lydicrest.app` and default weight unit to kg.
- Modeled muscle groups, shared target categories, exercises, workouts, workout group order, workout exercises, individual sets, timer state, and bodyweight entries in Room schema version 1.
- Seeded 9 muscle groups, 32 target categories, and all exercises in the handover. Weekly minimums sum to 111 sets, including 4 skill sets.
- Added a library screen with category and group weekly progress, including totals above 100%.
- Added muscle group selection in chosen order, an active workout screen, exercise selection, per-set measurement formats, and immediate Room writes for session changes.
- Added pause, resume, finish, and timestamp-based timer restoration. Draft sets remain incomplete until the required values are entered.

## Repository handoff

- The user pushes local commits to GitHub manually.
- Project folder: `D:\Arvin\Code\Projects\lydicrest`.

## Verification

- Source and catalog structure checked locally. Unit tests cover catalog totals, timer math, set completeness, and local Monday week boundaries (pending execution).
- The second GitHub build reached compilation but stopped on dependency metadata: Compose 1.12 requires Android API 37 and AGP 9. Compose is now pinned to the stable 1.10 BOM for the current API 36/AGP 8 build. This change has not run in CI yet.
- Android build and device test pending: this machine has no Android Studio, Android SDK, JDK 17, or Gradle installation, and network access is restricted.

## Next tasks

1. Run CI on the current local commit, resolve any compiler or test failures, and verify an APK on a device.
2. Add previous performance, the subtle last-picked marker, and a completed workout summary.
3. Add history, completed workout editing, bodyweight, and library/category editing.
4. Add backup/restore and CSV/XLSX export, then upgrade-test with existing workout history.

## Technical decisions

- The detailed personal handover stays outside the public GitHub repository.
- Alternatives in a category share one target; anchor and independent exercises have distinct category IDs.
- Library deletion will archive records; workout rows retain snapshots of exercise and category labels.
- Timer rows store accumulated elapsed time and a running start timestamp; an active workout is restored from Room after app/process restart.
- Incomplete set drafts use a zero completion timestamp. A set receives its timestamp when all fields required by its measurement type are valid.
- Week boundaries use the device's local Monday-to-Sunday calendar; counts use set completion timestamps.

## Known limitations

- The exercise library is read-only. Completed workout history, editing, and summaries are still pending.
- App/device restart recovery and current screen flows need device testing.
- The project has not been compiled or installed.
- Gradle wrapper generation and Android build require a machine with the Android toolchain.
