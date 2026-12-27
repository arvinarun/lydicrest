# Stable APK signing

The CI debug APK currently uses a runner generated key, which changes between clean GitHub runners. An APK signed with another key cannot update an installed copy while keeping its app data. Set up stable signing before treating any APK as an upgrade path.

1. Create a private keystore and store a backup outside this repository. Android Studio's **Generate Signed Bundle / APK** flow can create one. Put a working copy in `.local/` if desired; that directory is ignored by Git.
2. In the GitHub repository, open **Settings → Secrets and variables → Actions** and create these repository secrets:
   - `LYDICREST_KEYSTORE_B64`: Base64 encoding of the entire keystore file.
   - `LYDICREST_STORE_PASSWORD`: keystore password.
   - `LYDICREST_KEY_ALIAS`: alias of the signing key.
   - `LYDICREST_KEY_PASSWORD`: password for that key.
3. The workflow decodes the keystore on its temporary runner and signs the debug APK with it. All four values must be set. The Gradle build fails if the signing settings are incomplete.
4. Keep the keystore and passwords backed up privately. Use the same key and stable application ID for every future installable update.

For a local signed build, set `LYDICREST_KEYSTORE_PATH`, `LYDICREST_STORE_PASSWORD`, `LYDICREST_KEY_ALIAS`, and `LYDICREST_KEY_PASSWORD` in the build environment. The keystore path should point to the private file on that machine.

If you installed an earlier CI APK with the temporary runner key, you must remove that early copy before installing the first stable signed APK. Do this before recording data you need to keep; later APKs signed with the stable key can update in place.
