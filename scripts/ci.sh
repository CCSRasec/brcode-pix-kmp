#!/usr/bin/env bash
# Pipeline completa na máquina, sem custo. O GitHub Actions chama este mesmo script.
# Uso: scripts/ci.sh [android|ios]   (sem argumento: tudo)
set -euo pipefail
cd "$(dirname "$0")/.."

TARGET="${1:-all}"
case "$TARGET" in
  all|android|ios) ;;
  *) echo "Uso: scripts/ci.sh [android|ios]" >&2; exit 2 ;;
esac

# AGP e Kotlin 2.3 pedem JDK 17+; na máquina de desenvolvimento uso o JDK 21 do Android Studio.
STUDIO_JDK="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
if [[ -z "${JAVA_HOME:-}" && -d "$STUDIO_JDK" ]]; then
  export JAVA_HOME="$STUDIO_JDK"
fi

GRADLE=(./gradlew --console=plain)

if [[ "$TARGET" == "all" || "$TARGET" == "android" ]]; then
  echo "==> ktlint (Kotlin)"
  "${GRADLE[@]}" ktlintCheck

  echo "==> Testes do shared (JVM e Android unit) e do app Android"
  "${GRADLE[@]}" :shared:jvmTest :shared:testDebugUnitTest :androidApp:testDebugUnitTest

  echo "==> Android lint (warnings viram erro)"
  "${GRADLE[@]}" :androidApp:lintDebug

  echo "==> APK debug"
  "${GRADLE[@]}" :androidApp:assembleDebug
  echo "APK: androidApp/build/outputs/apk/debug/androidApp-debug.apk"
fi

if [[ "$TARGET" == "all" || "$TARGET" == "ios" ]]; then
  if [[ "$(uname)" != "Darwin" ]]; then
    echo "Etapa iOS precisa de macOS com Xcode." >&2
    exit 1
  fi

  echo "==> swift-format (Swift)"
  xcrun swift-format lint --strict -r iosApp/iosApp

  echo "==> Framework Shared e binário de teste Kotlin/Native (iosSimulatorArm64, só compila)"
  "${GRADLE[@]}" :shared:linkDebugFrameworkIosSimulatorArm64 :shared:linkDebugTestIosSimulatorArm64

  echo "==> App iOS (build genérico de simulador, sem aparelho e sem assinatura)"
  xcodebuild build \
    -project iosApp/iosApp.xcodeproj \
    -scheme iosApp \
    -configuration Debug \
    -destination 'generic/platform=iOS Simulator' \
    -derivedDataPath iosApp/build/DerivedData \
    CODE_SIGNING_ALLOWED=NO \
    -quiet
fi

echo "==> OK ($TARGET)"
