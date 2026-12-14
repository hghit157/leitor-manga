#!/usr/bin/env bash
# build.sh — compila o app Leitor (módulo :app) num PC com internet.
# Uso: ./scripts/build.sh
# Requer internet. Não inclui credenciais nem conteúdo protegido.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

# 1) JDK 17 (Temurin) — usa o que já existe em .local/, senão descarrega.
export JAVA_HOME="${JAVA_HOME:-$ROOT/.local/jdk-17.0.21.1+2}"
if [ ! -x "$JAVA_HOME/bin/java" ]; then
  echo "A descarregar JDK 17 Temurin..."
  mkdir -p "$ROOT/.local"
  curl -sL -o /tmp/temurin17.tar.gz \
    https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse
  tar -xzf /tmp/temurin17.tar.gz -C "$ROOT/.local"
  JAVA_HOME="$(ls -d "$ROOT"/.local/jdk-17*/)"
  export JAVA_HOME
fi
export PATH="$JAVA_HOME/bin:$PATH"
java -version

# 2) Android SDK command-line tools
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ROOT/.local/android-sdk}"
if [ ! -x "$ANDROID_SDK_ROOT/cmdline-tools/latest/bin/sdkmanager" ]; then
  echo "A descarregar Android command-line tools..."
  mkdir -p "$ANDROID_SDK_ROOT/cmdline-tools"
  curl -sL -o /tmp/cmdtools.zip \
    https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
  unzip -q -o /tmp/cmdtools.zip -d "$ANDROID_SDK_ROOT/cmdline-tools/tmp"
  mv "$ANDROID_SDK_ROOT/cmdline-tools/tmp/cmdline-tools" "$ANDROID_SDK_ROOT/cmdline-tools/latest"
  rmdir "$ANDROID_SDK_ROOT/cmdline-tools/tmp"
fi

# 3) Plataforma + build-tools + Gradle wrapper (8.14)
yes | "$ANDROID_SDK_ROOT/cmdline-tools/latest/bin/sdkmanager" --licenses >/dev/null || true
"$ANDROID_SDK_ROOT/cmdline-tools/latest/bin/sdkmanager" \
  "platform-tools" "platforms;android-34" "build-tools;34.0.0" >/dev/null
if [ ! -f "$ROOT/gradlew" ]; then
  echo "A gerar o Gradle wrapper (8.14)..."
  curl -sL -o "$ROOT/gradle-8.14-bin.zip" \
    https://services.gradle.org/distributions/gradle-8.14-bin.zip
  mkdir -p "$ROOT/.local/gradle-8.14"
  unzip -q -o "$ROOT/gradle-8.14-bin.zip" -d "$ROOT/.local/gradle-8.14-tmp"
  mv "$ROOT/.local/gradle-8.14-tmp/gradle-8.14" "$ROOT/.local/gradle-8.14"
  rmdir "$ROOT/.local/gradle-8.14-tmp"
  "$ROOT/.local/gradle-8.14/bin/gradle" wrapper --gradle-version 8.14 -p "$ROOT" || \
    curl -sL -o "$ROOT/gradlew" https://raw.githubusercontent.com/gradle/gradle/v8.14.0/gradlew
  chmod +x "$ROOT/gradlew"
fi

# 4) Keystore fixa de debug (mesma assinatura em todos os builds)
if [ ! -f "$ROOT/debug.keystore" ]; then
  base64 -d "$ROOT/debug.keystore.b64" > "$ROOT/debug.keystore"
fi

# 5) Compilar
cd "$ROOT"
./gradlew :app:assembleDebug
echo "APK em: $ROOT/app/build/outputs/apk/debug/"
