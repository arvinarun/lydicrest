# Lydicrest

Lydicrest is a local-first Android workout tracker. The current development build contains the agreed 111-set exercise catalog, workout selection, a persistent active session, per-set entry, a pauseable timer, and weekly progress. History editing, exports, and backup are still being built.

## Open and build

1. Install Android Studio with Android SDK 36 and JDK 17.
2. Open this directory as a project.
3. Let Android Studio sync the Gradle files. If prompted, generate a Gradle wrapper using Gradle 8.13.
4. Build and run the `app` module on Android 8.0 (API 26) or newer.

The project currently has no Gradle wrapper because the development environment did not have Gradle or network access to generate one. GitHub Actions built the first debug APK from commit `9227205`; it has not yet been installed and tested on a device.

GitHub Actions runs a debug build with Gradle 8.13 and uploads the APK as a workflow artifact after each push to `main`.

## Data safety

- Application ID: `com.lydicrest.app`. Keep it stable for updates.
- Database: `lydicrest.db`, Room schema version 1. Never use destructive migration on user data.
- Seed IDs are stable. Exercise names in workout records are snapshots so library edits can preserve history.
- Set entry defaults to kg where weight is used; pin and machine values remain separate from kg. A unit preference is still to be added.
- Core app code does not request internet access.

See [PROJECT_STATUS.md](PROJECT_STATUS.md) for current progress and next steps. The original personal handover is kept outside this public repository.
