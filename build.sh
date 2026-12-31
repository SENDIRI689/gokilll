#!/usr/bin/env bash
# RZZ Launcher local build check. Does not modify or delete sources.
set -u
ok=1
say() { printf '%s\n' "$*"; }
if ! command -v java >/dev/null 2>&1; then say "[FAIL] JDK tidak ditemukan. Pasang JDK 17."; ok=0
else
  v=$(java -version 2>&1 | head -1); say "[OK] $v"
  case "$v" in *\"17.*|*\"21.*) ;; *) say "[WARN] AGP 8.5 butuh JDK 17+";; esac
fi
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$SDK" ] && [ -f local.properties ]; then SDK=$(grep '^sdk.dir=' local.properties | cut -d= -f2-); fi
if [ -z "$SDK" ] || [ ! -d "$SDK" ]; then say "[FAIL] Android SDK tidak ditemukan. Set ANDROID_HOME atau sdk.dir di local.properties."; ok=0
else say "[OK] Android SDK: $SDK"; [ -d "$SDK/platforms/android-34" ] || say "[WARN] platform android-34 belum terpasang"; fi
if [ ! -f gradle/wrapper/gradle-wrapper.jar ] || [ ! -f gradlew ]; then
  if command -v gradle >/dev/null 2>&1; then say "[INFO] Membuat wrapper..."; gradle wrapper --gradle-version 8.7 || ok=0
  else say "[FAIL] Gradle Wrapper belum ada dan 'gradle' tidak terpasang."; ok=0; fi
else say "[OK] Gradle Wrapper ditemukan"; fi
[ "$ok" = 1 ] || { say "Pemeriksaan lingkungan gagal. Build tidak dijalankan."; exit 1; }
chmod +x gradlew
./gradlew --console=plain testDebugUnitTest assembleDebug && say "[PASS] Build dan unit test selesai. APK: app/build/outputs/apk/debug/" || { say "[FAIL] Build gagal. Baca error di atas."; exit 2; }
