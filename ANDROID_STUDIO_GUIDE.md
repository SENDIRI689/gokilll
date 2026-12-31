# Membuka dan membangun RZZ Launcher di Android Studio
1. Pasang Android Studio versi terbaru dan JDK 17. Android Studio membawa JDK 17 (JetBrains Runtime).
2. Buka folder repository ini sebagai project Android Studio.
3. File > Settings > Build, Execution, Deployment > Build Tools > Gradle: set Gradle JDK ke 17.
4. Tools > SDK Manager: pasang Android SDK Platform 34 dan Build-Tools. Android Studio akan membuat `local.properties` berisi `sdk.dir`.
5. Gradle Wrapper 8.7 disertakan; Gradle perlu internet untuk mengunduh distribusi dan dependensi saat build pertama.
6. Klik Sync Project with Gradle Files. Proyek memakai KSP/Room, DataStore, dan Shizuku API.
7. Build dan unit test: `./gradlew clean testDebugUnitTest assembleDebug` (APK di `app/build/outputs/apk/debug/`). Instrumented tests memerlukan perangkat/emulator.
8. Pasang APK, lalu pilih RZZ di Pengaturan Android > Aplikasi default > Aplikasi layar utama.
