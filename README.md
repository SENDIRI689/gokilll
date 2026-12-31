# RZZ Launcher

Android launcher project (`com.rzz.launcher`), minimum Android 12 (API 31), JDK 17, compile/target SDK 34. The existing launcher, app drawer, widgets, wallpaper, notification center, backup, lock screen, and customisation features are preserved.

## Build

```bash
./gradlew clean testDebugUnitTest assembleDebug
```

The installable debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions performs the same tests and build on pushes and pull requests to `main`; download the `rzz-launcher-debug` artifact from the completed workflow run. Debug builds use the standard debug signing key.

To also build a signed release artifact, add these repository Actions secrets: `ANDROID_KEYSTORE_BASE64` (base64-encoded private JKS/PKCS12 keystore), `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD`. The workflow skips release signing when all are unset, and rejects partial configuration. Never commit the keystore or signing passwords.

## Permission Manager

Open **Settings → RZZ Permissions** to check actual Android permission/role status and jump to the relevant system settings. Status is refreshed when the page resumes.

| Access | Used for | How to enable |
|---|---|---|
| Default Home role | Receiving the Home action | Select RZZ under Android Default Apps → Home app |
| Usage Access | Recent Apps from UsageStatsManager | Allow RZZ under Usage Access; without it Recent Apps explains the limitation |
| Notification Access | RZZ Notification Center | Enable RZZ under Notification Access; notifications are not read before consent |
| Display over other apps | RZZ app and notes floating panels | Allow “Display over other apps” for RZZ; not needed for in-app UI |
| Wallpaper (`SET_WALLPAPER`) | Apply selected Home/Lock wallpaper | Choose an image using the system document picker |
| Vibration (`VIBRATE`) | RZZ lock-screen haptic feedback | Normal install permission; Android grants it automatically |
| Launcher app visibility | App drawer and launcher activity discovery | Uses a `MAIN` + `LAUNCHER` package query; does not request `QUERY_ALL_PACKAGES` |
| Widgets | Official Android widget binding/configuration | No extra permission; Android displays its binding approval flow |
| Post notifications | Not currently used by RZZ | Not requested; distinct from Notification Access |

Shizuku is optional and available at **Settings → Advanced → Shizuku Integration**. Install and start Shizuku/Sui separately, then connect and grant RZZ permission from that page. The screen identifies the service UID (root UID 0 or ADB/shell UID 2000); the app does not assume root privileges or perform privileged operations. Normal launcher functionality does not depend on Shizuku.

See [ANDROID_STUDIO_GUIDE.md](ANDROID_STUDIO_GUIDE.md) for local setup.
