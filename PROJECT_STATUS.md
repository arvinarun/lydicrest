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
- Added previous set comparison, a subtle last-picked hint for alternatives, and read-only workout history and detail screens.
- Added dated bodyweight entries and an exercise library editor for categories, weekly targets, alternatives, measurement defaults, group reassignment, and archive/restore.

## Repository handoff

- The user pushes local commits to GitHub manually.
- Project folder: `D:\Arvin\Code\Projects\lydicrest`.

## Verification

- GitHub Actions passed unit tests and built debug APKs through commit `445f545`. The newest local signing changes have not run in CI yet.
- Device install and behavior test pending. This machine has no Android Studio, Android SDK, JDK 17, or Gradle installation.

## Next tasks

1. Run CI on the signing change and verify the current APK on a device.
2. Add weekly before/after progress and personal records to the completed workout summary.
3. Add completed workout editing and a configurable weight unit.
4. Add backup/restore and CSV/XLSX export. Establish stable signing, then upgrade-test with existing workout history.

## Technical decisions

- The detailed personal handover stays outside the public GitHub repository.
- Alternatives in a category share one target; anchor and independent exercises have distinct category IDs.
- Library deletion will archive records; workout rows retain snapshots of exercise and category labels.
- Timer rows store accumulated elapsed time and a running start timestamp; an active workout is restored from Room after app/process restart.
- Incomplete set drafts use a zero completion timestamp. A set receives its timestamp when all fields required by its measurement type are valid.
- Week boundaries use the device's local Monday-to-Sunday calendar; counts use set completion timestamps.
- Library entries are archived instead of physically deleted. Workout exercise rows keep name/category/group snapshots.
- CI can use a stable keystore from four GitHub Actions secrets; without them, it still produces a temporary-key debug APK. The private key is not committed.

## Known limitations

- Workout history and the basic summary are read-only; completed workout editing, before/after weekly progress, and personal records are pending.
- App/device restart recovery and current screen flows need device testing.
- The signing changes have not been compiled; the current debug APK has not been installed and tested.
- Local Gradle wrapper generation and Android builds require a machine with the Android toolchain; CI can build without a wrapper.
- CI's default debug signing key changes between runners; do not rely on these APKs for in-place updates until stable signing is configured.
