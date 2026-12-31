# Project status

The uploaded Android project is extracted at the repository root and remains based on the original RZZ Launcher implementation. The Gradle 8.7 wrapper files are included.

Implemented:
- RZZ Permissions page with live checks for the Home role, Usage Access, Notification Access, overlay, wallpaper, vibration, app discovery, widgets, and unused notification posting.
- Dedicated optional Shizuku integration using the official Shizuku API/provider, Binder and permission-result listeners, UID/mode detection, and safe disconnected behavior.
- Permission onboarding after the existing launcher setup steps.
- GitHub Actions workflow for JDK 17, Android SDK 34, unit tests, debug APK build, and APK artifact upload.

GitHub Actions completed the JDK 17/Android SDK 34 build and uploaded the installable debug APK. Device/emulator installation and instrumented tests were not run. See `TESTING_REPORT.md` for the workflow run and artifact.
