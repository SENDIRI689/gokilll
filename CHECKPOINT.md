# Project status

The uploaded Android project is extracted at the repository root and remains based on the original RZZ Launcher implementation. The Gradle 8.7 wrapper files are included.

Implemented:
- RZZ Permissions page with live checks for the Home role, Usage Access, Notification Access, overlay, wallpaper, vibration, app discovery, widgets, and unused notification posting.
- Dedicated optional Shizuku integration using the official Shizuku API/provider, Binder and permission-result listeners, UID/mode detection, and safe disconnected behavior.
- Permission onboarding after the existing launcher setup steps.
- GitHub Actions workflow for JDK 17, Android SDK 34, unit tests, debug APK build, and APK artifact upload.

Local validation is currently limited by Android build repository access: the environment cannot resolve Google's Android Maven host, so the Android Gradle Plugin could not be resolved. The Android SDK is also not installed locally. See `TESTING_REPORT.md`; GitHub Actions is configured to perform the full build in its hosted Android environment.
