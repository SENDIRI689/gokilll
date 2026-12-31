# Static review log (manual read-through; no compiler available)
| File | Finding | Action | Status |
|---|---|---|---|
| app/.../HomeActivity.kt | `widgets.render()` ran inside every `refresh()`, recreating AppWidgetHostViews on each search keystroke/drag | Moved to onCreate; widget controller re-renders itself on add/resize/remove | Fixed (uncompiled) |
| app/.../Backup.kt | `InputStream.readNBytes` is Java 11 API, risky on Android 12 | Replaced with manual bounded read | Fixed (uncompiled) |
| app/.../HomeActivity.kt | Long-press menu indices shifted when icon actions were added | Re-indexed all branches | Fixed (uncompiled) |
| app/src/main/AndroidManifest.xml | PACKAGE_USAGE_STATS needs tools:ignore for lint | Added tools namespace + ignore | Fixed (uncompiled) |
| app/build.gradle.kts | org.json stub in android.jar can make JVM tests throw "not mocked" | Added testImplementation org.json:json (should shadow the stub) | Unverified |
| gradle-wrapper.jar, gradlew, gradlew.bat | Missing | Cannot be generated without Gradle; build.sh/build.bat run `gradle wrapper` | OPEN |
Other files read (Prefs, HomeLayout, Theme, Widgets, CenterUi, SettingsActivity, RzzNotificationService, RzzApp): no definite error found by reading; unresolved references can only be confirmed by compiling.

## Round 7 audit (manual, after implementing features)
- Brace/paren balance of all main Kotlin files: balanced (scripted check).
- Every class referenced across files has a definition (scripted check): LockActivity, LockState, PerfProfile, L, Fonts, Backup, CenterUi, SetupWizard, WidgetController, RzzNotificationService.
- Manifest: LockActivity, VIBRATE, usage-stats permission and notification listener declared; app label moved to @string/app_name (values + values-in).
- Prefs gained a `name` constructor parameter so instrumented tests use a separate store and never touch real user data.
- Not verifiable without a compiler: unresolved references, type inference, resource linking.

## Round 8 audit (manual + scripted; no compiler)
- Scripted check: every `prefs.<member>` used in the code exists in the new DataStore-backed `Prefs`; no remaining reference to the removed `layoutJson` property in main sources.
- Scripted check: every new class (LayoutRepo, IconPacks, WallpaperFx, FloatingService, RzzDb, HomeRow, Stores, LockState, PerfProfile) is defined.
- Design decision: Prefs keeps a synchronous API over DataStore (one blocking read at first use, async writes, PIN writes synchronous) so existing call sites did not need rewriting. Blocking the main thread once at startup is a known trade-off.
- Old SharedPreferences data: migrated by `SharedPreferencesMigration`; old JSON layout key `layout` is imported into Room by `LayoutRepo.loadOrMigrate`.
- Instrumented test updated to use per-run store names, Room layout and legacy migration tests.
- Open risks (need a compiler): KSP/Room annotation processing, DataStore generics, nested string templates in Settings, `Intent.setAction` chaining on startService calls.
- gradle-wrapper.jar: still cannot be obtained (no network). The official jar can only be fetched from Gradle; not faked.

## Manifest fixes
- Launcher icon moved from a plain vector drawable to adaptive icons (mipmap-anydpi-v26 ic_launcher and ic_launcher_round, with monochrome layer); old drawable/ic_launcher.xml removed. Uncompiled.
- SettingsActivity and notification service labels now use string resources (values and values-in).
