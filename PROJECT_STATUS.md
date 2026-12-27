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
- Added local CSV exports for workouts and bodyweight, plus full JSON backup and atomic replace restore through Android's document picker (pending CI and device testing).
- Added an Excel workbook export with Workouts, Sets, Bodyweight, and Targets sheets; completed workout editing; before/after weekly progress in the workout summary; and an adaptive app icon (pending CI and device testing).
- Added exercise performance history, best logged sets per compatible measurement, simple personal records in workout summaries, and selectable month workout/set totals (pending CI and device testing).
- Added kg/lb selection for weight and bodyweight entries, with conversion of an entered value when toggled (pending CI and device testing).
- Added dated bodyweight entry and editing, plus deletion with confirmation (pending CI and device testing).
- Added a compact home layout with an overall weekly set total and direct access to progress, history, library, bodyweight, and backup (pending CI and device testing).
- Added collapsible home library cards and Android Back navigation through subpages and edit views (pending CI and device testing).
- Added a validated restore preview with workout, set, exercise, and bodyweight counts before replacing local data (pending CI and device testing).

## Repository handoff

- The user pushes local commits to GitHub manually.
- Project folder: `D:\Arvin\Code\Projects\lydicrest`.

## Verification

- GitHub Actions runs unit tests and builds a debug APK on pushes. The user handles commits and pushes; current source changes still need a build.
- The user confirmed the earlier debug APK installed and opened on their phone. Workout behavior, backup/restore, and later changes still need device testing. This machine has no Android Studio, Android SDK, JDK 17, or Gradle installation.

## Next tasks

1. Test the full workout flow on a phone, including restart recovery and completed workout editing.
2. Test backup/restore and exports on a device.
3. Establish the private stable signing key, then test in-place APK upgrades with existing workout history.

## Technical decisions

- The detailed personal handover stays outside the public GitHub repository.
- Alternatives in a category share one target; anchor and independent exercises have distinct category IDs.
- Library deletion will archive records; workout rows retain snapshots of exercise and category labels.
- Timer rows store accumulated elapsed time and a running start timestamp; an active workout is restored from Room after app/process restart.
- Incomplete set drafts use a zero completion timestamp. A set receives its timestamp when all fields required by its measurement type are valid.
- Week boundaries use the device's local Monday-to-Sunday calendar; counts use set completion timestamps.
- Library entries are archived instead of physically deleted. Workout exercise rows keep name/category/group snapshots.
- CI can use a stable keystore from four GitHub Actions secrets; without them, it still produces a temporary-key debug APK. The private key is not committed.
- Full restore validates a backup before clearing data, previews its contents, then replaces all tables in a single transaction. Backups capture an active timer as paused.

## Known limitations

- Monthly totals can be browsed month by month; a longer trend visualization is not yet included.
- Personal records use best logged values within compatible measurement formats. Weighted sets compare load first, then reps or time, without estimated strength calculations.
- App/device restart recovery and current screen flows need device testing.
- The latest UI and bodyweight changes still need a build and device test.
- Local Gradle wrapper generation and Android builds require a machine with the Android toolchain; CI can build without a wrapper.
- CI's default debug signing key changes between runners; do not rely on these APKs for in-place updates until stable signing is configured.
