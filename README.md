# Lydicrest

**1.0.0-rc1** is awaiting Android build and device verification. See the [release checklist](docs/V1_READINESS.md).

During a workout, search by exercise or target. After completing a set, **Repeat last set** records a new set with the same values. Use **Add set** for a blank entry. Check the draft count before finishing. Backup files contain unencrypted personal data and should be stored privately.

Lydicrest is a local-first Android workout tracker. The current source contains the agreed 111-set exercise catalog, workout selection, persistent sessions, focused exercise entry with saved completion, weekly progress, history, editable bodyweight entries, an editable exercise library, CSV/XLSX exports, and full JSON backup/restore. Completed workouts can be edited or deleted. During a workout, a Previous tab opens history; focused exercise entry shows recent sessions and best logged sets. The progress screen shows exercise history and selectable month totals; workout summaries show simple personal records.

## Open and build

1. Install Android Studio with Android SDK 36 and JDK 17.
2. Open this directory as a project.
3. Let Android Studio sync the Gradle files. If prompted, generate a Gradle wrapper using Gradle 8.13.
4. Build and run the `app` module on Android 8.0 (API 26) or newer.

The project currently has no Gradle wrapper because the development environment did not have Gradle or network access to generate one. GitHub Actions runs unit tests and builds a debug APK when the user pushes. The user confirmed an earlier debug APK opened on their phone; newer flows still need device testing.

Earlier CI debug APKs used temporary signing keys. The project now has a private stable key in the Git-ignored `.local/` folder, and CI requires the four signing secrets before it will upload another APK. Follow [docs/SIGNING.md](docs/SIGNING.md) for the one-time backup, reinstall, and restore needed to switch from an earlier temporary-key APK. Later APKs signed with the pinned key can update in place while preserving local data.
See [docs/SIGNING.md](docs/SIGNING.md) for the private keystore setup.

GitHub Actions runs a debug build with Gradle 8.13 and uploads the APK as a workflow artifact after each push to `main`.

The debug History screen has an optional **Add sample workouts** action for testing previous performance. It creates three labeled workouts and offers **Remove sample workouts** to clear them. Samples count toward progress until removed. This action is hidden in non-debug builds.

## Data safety

- Application ID: `com.lydicrest.app`. Keep it stable for updates.
- Database: `lydicrest.db`, Room schema version 3 with explicit 1→2 and 2→3 migrations. Never use destructive migration on user data. Full restore validates and previews a selected backup before replacing local tables in one transaction.
- Seed IDs are stable. Exercise names in workout records are snapshots so library edits can preserve history.
- The saved default weight unit is kg and can be changed to lb in Settings. New set and bodyweight entries start in that unit; existing values keep their recorded units. An entered value is converted when its unit is toggled. Pin and machine values remain separate from weight units.
- Core app code does not request internet access.

See [PROJECT_STATUS.md](PROJECT_STATUS.md) for current progress and next steps. The original personal handover is kept outside this public repository.
