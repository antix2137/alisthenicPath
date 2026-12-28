# Cloud save (0.4 preview)

The app still uses Room v6. Sign-in is opt-in. Builds without a matching Firebase Android configuration remain usable offline. The Profile panel explicitly reports local-only mode.

## Stable test builds on GitHub Actions

The script is specific to this repository. On Windows run `./scripts/Setup-TestSigning.ps1` from PowerShell. It creates a single test key at `~/.android/calisthenics-path-test.p12` and reuses it on subsequent runs. Keep a private backup. The standard Android debug password is public, so treat the entire file and its Base64 value as secrets. Never use this for production signing. Never replace an existing key with a different one.

1. Save `CP_TEST_KEYSTORE_BASE64` in this repository's Actions secrets. The script offers GitHub CLI when authenticated or opens the GitHub form for manual entry. Disable clipboard history and sync before manual entry. Only the two public fingerprints may be shared. Use `-FingerprintsOnly` to print them locally without uploading.
2. Register those fingerprints in the Firebase Android app for `calisthenicspath-ebe3b`. Download its updated Android `google-services.json`. Run `./scripts/Setup-TestSigning.ps1 -GoogleServices "$HOME/Downloads/google-services.json"` to validate and set `CP_GOOGLE_SERVICES_BASE64`. Never use an admin credential.
3. Only reviewed main builds and the exact `preview/0.4-signed` branch use these secrets. The signed preview refuses to build unless both secrets are set and the registered certificate matches. CI verifies the final APK certificate. With only a key the build is local-only. With neither secret and in pull requests the debug certificate is temporary. Such CI builds use a separate package ending in `.preview` and the launcher label Calisthenics Preview. Its local progress is isolated. Do not rely on it for durable training history. Do not install temporary builds over a profile with important data. A new persistent certificate cannot update an earlier APK signed with a different certificate. Keep the old app and use a separate test device until data can be transferred.

## Enable on a test build

1. Select the Firebase project for this app. Register Android package `com.example.calisthenicsprogress` and add the SHA-1 and SHA-256 fingerprints of the certificate used for the APK (`gradle :app:signingReport`). Use the same keystore between builds. A fresh CI debug key will not match a registered local certificate.
2. Enable Google under Authentication → Sign-in method. Download the updated Android client configuration with the web OAuth client and place it in `app/google-services.json`. Keep it out of git. Never bundle an Admin SDK key.
3. Create the default Cloud Firestore database. Review `firestore.rules` and deploy to a dedicated project with `firebase deploy --only firestore:rules --project PROJECT_ID`. If sharing a project, integrate the trainingSaves match into existing rules first. Do not overwrite unrelated policies or leave permissive wildcard rules in place.
4. Run `gradle --no-daemon testDebugUnitTest assembleDebug`. Install on a test device. CI pull requests intentionally use no credentials.
5. In Profile → Cloud save choose Sign in with Google. Wait for a successful timestamp before relying on a backup.

## Scope and limits

- One local profile per install. Sign-out stops sync, keeps local data visible and pins the profile to its original Firebase UID. Use a separate device profile for other users. Deleting the cloud account keeps the local copy. Do not sign in with someone else's account.
- One versioned, compressed document per UID. The server transaction reads before writing. Stable event keys deduplicate XP. Skills keep the highest mastery and record, and sessions prefer completion. Distinct results and sessions retain their UUIDs. XP and level are derived from events. Full history is read even when the UI shows fewer rows.
- Sync runs on startup, after tracked Room changes, manually and periodically when connected. Android may defer background work. This is not a real-time listener. A failed transfer leaves Room available. Unknown schemas and damaged payloads must be investigated before retrying.
- The snapshot limit is 900,000 compressed bytes or 12 MB decoded. A larger history needs a paginated format before rollout. No settings, custom plans, goals, camera media or AI analysis are transferred. Only the five persisted training collections are in scope.
- Cloud deletion needs connectivity and fresh Google authentication. Firestore deletion and Firebase Auth deletion are separate operations. Retry if interrupted. Previously downloaded local copies remain on devices.

## Run the rules tests locally

From the repository root, use Node 24 and Java 25 with the Standard edition emulator. No Firebase credentials or production project are needed. The test refuses to run against a non-local host.

```sh
npm install --prefix cloud-tests --no-package-lock --ignore-scripts
npx -y firebase-tools@latest emulators:exec --project demo-calisthenics-path --only firestore "node cloud-tests/firestore.cjs"
```

This checks access for the owner, other users and guests, transaction updates, deletion, the byte limit, field types, server timestamps and blocked collection queries. Mocked Google claims do not exercise the Android OAuth flow.

## Before release

- Verify unauthenticated, wrong-UID, list, oversized and invalid-schema requests fail in the Firestore emulator. Verify owner get, write and delete.
- Test cancelled login, offline guest and sign-out. Verify an unrelated account cannot upload a previously linked profile.
- Use two devices with a disposable test user. Record different results offline and the same milestone on both. Reconnect and sync both twice. Verify the highest result, full history, one reward per event and correct level.
- Restore on an empty test device and compare history, badges and workouts. Test a new result during sync. Use only a disposable account for deletion tests. Confirm no cloud document remains and no stale device recreates it.
