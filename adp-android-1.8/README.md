# ADP Tracker 1.8 Android scanner update

This directory targets the ADP Tracker 1.7 APK (com.adptracker, version code 8). The Kotlin app at the repository root is a different application. This patch preserves the 1.7 native code, payment listener, device login, storage and permissions. It does not introduce an online service.

## Build an in-place update

Use Python 3.10 or later. From this folder run:

    python build.py
    node test.cjs

The input base.apk is the original 1.7 installer, not a backup of any user ledger. The script checks its SHA-256, builds the offline reader from the bundled Tesseract code and updates the manifest to version code 9. The generated update-unsigned.apk is **not installable** until signed. The test runs with Node 20+ and Python on PATH. The receipt fixture contains compressed synthetic grayscale pixels, not a real payment.

The original signer must finish the update. With Android SDK build-tools apksigner on PATH, run locally:

    python sign_update.py "/absolute/path/to/original-keystore.jks"

Enter passwords in the local tool prompt. Keep keys outside this repository. The script checks the original and updated APK certificates and only releases ADP-Tracker-1.8.apk on a match. A new key cannot update the installed 1.7 package. Do not uninstall 1.7 to work around a signature mismatch. That can remove local data.

## Scanner changes

The scanner loads a local worker directly and passes embedded WebAssembly bytes to the OCR engine. If the WebView cannot start the worker it retries on the page using the same pixels. No image is uploaded. The fallback may briefly pause the interface. A high-confidence digits-only pass can correct a rupee symbol read as an extra digit. Conflicting readings require review. Payment status and duplicate checks run before saving.

## Device checks

Back up the ledger before testing. After an update, verify the original entries and salary are present. Select Scan payment and choose a completed payment screenshot. Check the amount, date and category, confirm if prompted, then reopen the app and check the saved expense. Scan the same image again and keep the existing entry. Confirm a pending payment adds nothing. Cancel a scan and verify no late addition appears. Run these checks on an Android phone before distributing.
