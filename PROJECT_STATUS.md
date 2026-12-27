# Project status

Updated: 2026-12-27

## Completed

- Created native Android project files with Kotlin, Jetpack Compose, Room, and a dark theme.
- Set stable application ID `com.lydicrest.app` and default weight unit to kg.
- Modeled muscle groups, shared target categories, exercises, workouts, workout group order, workout exercises, individual sets, timer state, and bodyweight entries in Room schema version 1.
- Seeded 9 muscle groups, 32 target categories, and all exercises in the handover. Weekly minimums sum to 111 sets, including 4 skill sets.
- Added a read-only exercise library screen.

## Repository handoff

- Local branch main has two local commits ahead of GitHub. The user will push manually.
- Keep using this project folder after the user renames it to lowercase lydicrest.

## Verification

- Source and catalog structure checked locally. Catalog invariants now have a unit test (pending execution).
- The first GitHub build failed during SDK setup because the workflow requested the obsolete `tools` package. That request has been removed locally; the corrected workflow has not run yet.
- Android build and device test pending: this machine has no Android Studio, Android SDK, JDK 17, or Gradle installation, and network access is restricted.

## Next tasks

1. Add active workout selection and immediate Room persistence for every change.
2. Add per-set measurement formats and timer recovery across app and device restarts.
3. Add weekly progress calculation, history, completed workout editing, and bodyweight.
4. Add backup/restore and CSV/XLSX export, then build and upgrade-test an APK.

## Technical decisions

- The detailed personal handover stays outside the public GitHub repository.
- Alternatives in a category share one target; anchor and independent exercises have distinct category IDs.
- Library deletion will archive records; workout rows retain snapshots of exercise and category labels.
- Timer rows store accumulated elapsed time and a running start timestamp. Final recovery behavior will be implemented with session logging.
- Week boundaries will use the device's local Monday-to-Sunday calendar.

## Known limitations

- The library screen is read-only and no workouts can yet be logged.
- The project has not been compiled or installed.
- Gradle wrapper generation and Android build require a machine with the Android toolchain.
