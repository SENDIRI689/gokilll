@echo off
rem RZZ Launcher local build check. Does not modify or delete sources.
where java >nul 2>nul || (echo [FAIL] JDK tidak ditemukan. Pasang JDK 17. & exit /b 1)
java -version
if "%ANDROID_HOME%"=="" if "%ANDROID_SDK_ROOT%"=="" if not exist local.properties (echo [FAIL] Android SDK tidak dikonfigurasi. Set ANDROID_HOME atau buat local.properties dengan sdk.dir. & exit /b 1)
if not exist gradle\wrapper\gradle-wrapper.jar (
  where gradle >nul 2>nul || (echo [FAIL] Gradle Wrapper belum ada dan gradle tidak terpasang. & exit /b 1)
  gradle wrapper --gradle-version 8.7 || exit /b 1
)
call gradlew.bat --console=plain testDebugUnitTest assembleDebug
if errorlevel 1 (echo [FAIL] Build gagal. Baca error di atas. & exit /b 2)
echo [PASS] Build dan unit test selesai. APK: app\build\outputs\apk\debug\
