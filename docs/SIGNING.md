# Stable APK signing and updates

Lydicrest uses application ID `com.lydicrest.app`. Android retains installed app data during an APK update when the new APK has the same application ID, the same signing certificate, and a higher version code. The database uses explicit migrations; it never falls back to destructive migration.

## Private key prepared on this computer

The signing key was created once with `scripts/create-signing-key.ps1`. These files are in the Git-ignored `.local/` directory:

- `.local/lydicrest-signing.p12` — the private signing key. Back this file up privately outside this computer.
- `.local/signing-secrets.txt` — the store password, key alias, and key password. Back this up privately with the key.
- `.local/keystore-base64.txt` — the encoded key for the GitHub Actions secret.

The public certificate SHA-256 digest is pinned in `signing-cert.sha256`. It is safe to commit. Never commit the `.local/` files or paste their contents into an issue, chat, or build log. Do not generate a new key for later builds; losing the original key prevents in-place updates.

## Configure the build once

Create four GitHub Actions repository secrets using the exact names below:

| Secret name | Value on this computer |
| --- | --- |
| `LYDICREST_KEYSTORE_B64` | The entire single line from `.local/keystore-base64.txt` |
| `LYDICREST_STORE_PASSWORD` | The value after `=` for this name in `.local/signing-secrets.txt` |
| `LYDICREST_KEY_ALIAS` | The value after `=` for this name in `.local/signing-secrets.txt` |
| `LYDICREST_KEY_PASSWORD` | The value after `=` for this name in `.local/signing-secrets.txt` |

The CI build now stops if any signing secret is absent. It also checks the built APK certificate against `signing-cert.sha256` before uploading the artifact. The artifact is named `lydicrest-stable-debug-apk`.

For a local signed build, provide `LYDICREST_KEYSTORE_PATH` pointing to the private `.p12` file plus the three password/alias variables above. Do not put the secrets in source files or Gradle properties tracked by Git.

## One-time switch from earlier APKs

Earlier CI APKs used temporary keys. Those keys are unavailable, so a stable-signed APK cannot install over an earlier copy. To preserve any current data:

1. In the currently installed app, use **Export and backup → Create full backup**. Keep the JSON file somewhere you can access after uninstalling the app. Check that the file exists.
2. Configure the four secrets and obtain a successful `lydicrest-stable-debug-apk` artifact. Do not uninstall the old app before this is ready.
3. Uninstall the old Lydicrest APK, then install the stable-signed APK.
4. Open **Export and backup → Restore backup**, select the JSON file, check the preview counts, and confirm. Verify your workouts, sets, bodyweight, and library.

This is the only required reinstall. Future APKs built with the pinned key and a higher version code should install over the stable-signed copy while retaining local data. Keep making full backups before major upgrades.
