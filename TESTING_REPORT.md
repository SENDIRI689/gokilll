# Build and test report

| Check | Result |
|---|---|
| Project extraction, root structure, manifest/resource XML | Passed |
| Gradle wrapper 8.7 and pinned distribution SHA-256 | Passed |
| Shizuku API 13.1.5 symbols and provider manifest | Verified against official Maven artifacts |
| Hosted JDK 17 / Android SDK 34 project verification | Passed |
| `clean testDebugUnitTest assembleDebug` | Passed in GitHub Actions |
| Debug APK artifact | Downloaded and ZIP integrity checked; 5.7 MiB APK with Android APK signing block |
| Signed release APK | Skipped; signing secrets are not configured |
| Device installation / instrumented tests | Not run; no device or emulator was available |

Final workflow run: [52971621731](https://github.com/SENDIRI689/gokilll/actions/runs/52971621731). Download the `rzz-launcher-debug` artifact from that run. It contains `app-debug.apk`; GitHub retains the artifact for 14 days.

Release signing is configured to use repository secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD`. No keystore or signing credentials are stored in the repository.
