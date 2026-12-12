# Clash Admin Control

A Java-only Android admin-console prototype for reviewing sample player accounts, recording manual local demo grants, and queuing candidate payment notifications for human review. It is not connected to a production game or payment service.

## Safety and credit behavior

A posted notification is untrusted input. The listener extracts a candidate USD amount and a 7–8 digit player ID, then stores a pending item. It never credits resources, confirms a transaction, or treats a notice as proof of payment. A human must inspect the trusted payment record and player identity, choose a resource and quantity, and complete a separate final confirmation. The sample project applies confirmed grants only to local SharedPreferences sample data. It refuses queued credits for IDs absent from the local sample directory.

Do not remove this verification gate or use notification text alone to trigger production credits. For production, verify payment status with a trusted payment provider on a server, verify ownership and identity, use idempotency keys, require authenticated admin authorization, and keep an auditable server-side record.

## Project settings

- Android application ID and namespace: `com.clashadmincontrol` (change both if needed).
- Java only; no Kotlin source.
- `minSdk 23`, `compileSdk 35`, `targetSdk 35`.
- Android Gradle Plugin 8.7.3; Java source compatibility 17; Gradle wrapper targets 8.9.
- UI is composed from native Android views. There are no external UI or Firebase dependencies.

The player list, balances, pending queue, notification deduplication keys, and audit entries are local sample data. The source package setting starts blank because no Jaib/payment package name is assumed. Enter the exact package name from your trusted setup; capture stays off until enabled and the package matches.

## Build

Install JDK 17 and Android SDK Platform 35 plus a compatible Android Build Tools version. Then run from this directory:

```sh
./gradlew assembleDebug
```

Set `ANDROID_HOME` or `ANDROID_SDK_ROOT` to the SDK location if needed. The wrapper uses the Gradle 8.9 binary distribution. Install the generated debug APK with Android Studio or `adb install app/build/outputs/apk/debug/app-debug.apk`.

## Notification access and testing

1. Install and launch the app on a test device or emulator.
2. In **Settings**, enter the exact package name of the notification source. Leave it blank unless you have verified the source.
3. Tap **Open notification access settings** and grant access to Clash Admin Control. Android requires the user to grant this special access in system settings; the app cannot silently grant it.
4. Enable **Auto-notification capture (queue only)** and save settings.
5. Post a test notification from the configured package containing a USD-style amount (for example, `$5.00`) and a standalone 7–8 digit player ID. The parser accepts patterns such as `$5.00`, `USD 5.00`, or `amount: 5.00`.
6. Confirm that a pending row appears. Review the notice, copy the ID if useful, independently verify the transaction and player, select a resource and quantity, and pass the final confirmation dialog. The app will update only a matching sample account on this device.
7. Test deduplication by reposting the same Android notification key. The pending queue will not add a duplicate. Dismiss a pending item to remove it without credit.
8. Test manual grants from the player directory. They also require a separate confirmation and only affect local sample balances.

Notification access is broad. Android may expose the source app's notification text and other notification details to this app while access is enabled. Use a test profile, disable capture when not testing, and do not send private payment messages to logs or external services.

## Firebase integration scaffold

`FirebaseIntegration.java` defines a compile-safe `AdminBackend` seam and a small project configuration value object. The prototype deliberately includes no Firebase SDK, Google Services Gradle plugin, service-account key, admin API secret, or live data writes. Server work remains an explicit integration task.

For a future Firebase client configuration:

1. Create a Firebase project and register the Android app with the exact application ID (`com.clashadmincontrol`, unless changed).
2. Download the matching `google-services.json` from Firebase Console and place it at `app/google-services.json`. The checked-in `app/google-services.json.example` contains conspicuous placeholders only and is not consumed by Gradle.
3. Add the Google Services plugin and Firebase BoM/client libraries using their current official versions, then implement the backend interface. Keep real configuration files out of public repositories when project policy requires it.
4. Configure Firebase Authentication for administrators and enforce authorization in Security Rules and/or trusted server functions. Validate payments server-side. Never place an admin secret, service-account credential, signing secret, or privileged API token in this Android app. A Firebase API key is public project configuration, not an authorization control.
5. Test rules and server authorization independently. Client-side checks, hidden UI, and notification parsing are not security boundaries.

## Permissions and platform behavior

The manifest declares only the notification-listener binding permission required by Android. The user must enable notification access through Settings. No runtime contacts, storage, or location permission is requested. Android notification listener APIs and system settings screens can differ by manufacturer and OS version.

## Package name and player IDs

No Jaib app ID or package name is hard-coded. Copy player IDs from the visible directory with **Copy ID** or the review dialog's copy action. For non-sample production IDs, a trusted authenticated backend must resolve the account and authorize any operation; this local prototype will not grant queued transactions to unknown IDs.

## Repository notes

Generated build output, signing keys, and Firebase credentials should not be committed. Use a release signing configuration stored outside source control before any real distribution.
