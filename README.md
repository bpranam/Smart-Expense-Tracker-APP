# ADP Tracker

ADP Tracker helps people record daily expenses, compare spending with category budgets and spot unusual payments on Android.

**Already using ADP Tracker 1.7?** Go to the [1.8 screenshot scanner update](adp-android-1.8/README.md). Keep 1.7 installed to preserve your local records. The update requires the original signing key.

## Choose the right project

| Goal | Start here | Android application ID |
| --- | --- | --- |
| Run or edit the Kotlin expense tracker | [Android Studio project](app/) | `com.aistudio.smartexpense.mkrxqp` |
| Fix screenshot scanning in the existing 1.7 app | [Android 1.8 update tools](adp-android-1.8/) | `com.adptracker` |

These apps have separate storage. Building the Kotlin project will leave your 1.7 installation unchanged.

## Kotlin app features

- **Dashboard and passbook** — Review spending, add purchases and edit past entries.
- **Budgets** — Set category limits and check how much remains.
- **CSV import** — Bring in expenses from a spreadsheet. The importer cleans category names and checks for duplicates.
- **Smart insights** — K-Means groups similar spending amounts, Apriori finds recurring combinations and Isolation Forest flags unusual expenses for review.

The app uses Kotlin, Jetpack Compose, Material 3 and Room with SQLite for local storage.

## Run the Kotlin app

1. Clone the repository and open its root folder in Android Studio.
2. Install Android SDK Platform 36.1 and sync Gradle.
3. Check the debug signing configuration in [app/build.gradle.kts](app/build.gradle.kts). It expects a local `debug.keystore` at the repository root. Keep private keys and passwords out of Git.
4. Select the **app** configuration and run it on an emulator or device with Android 7.0 or later.

Run the unit tests from the repository root in a Bash terminal.

```bash
bash gradlew :app:testDebugUnitTest
```

## Screenshot scanner update for 1.7

The 1.8 patch reads screenshots on the phone. If the background reader cannot start, the scanner retries using the same image. When two readings disagree about the amount, the app asks you to check it before saving.

To build the unsigned update and run the scanner tests, install Python 3.10+ and Node.js 20+, then run the following from the repository root.

```bash
cd adp-android-1.8
python build.py
node test.cjs
```

The tests use a synthetic payment image and cover offline scanning, rupee recognition, payment status and duplicate detection. Physical-device testing is still pending.

**Installation status** — `base.apk` is the original 1.7 installer. The generated `update-unsigned.apk` needs signing before installation. Follow the [signing and device test instructions](adp-android-1.8/README.md) to prepare an in-place update.
