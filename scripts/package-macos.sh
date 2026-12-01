#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

JAVA_VERSION_LINE=""
if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/java" ]]; then
  JAVA_VERSION_LINE="$("$JAVA_HOME/bin/java" -version 2>&1 | sed -n '1p')"
fi

if ! grep -Eq '"21([.+-]|")' <<<"$JAVA_VERSION_LINE" && [[ -x /usr/libexec/java_home ]]; then
  JAVA_HOME="$(/usr/libexec/java_home -v 21 2>/dev/null || true)"
fi

if [[ -z "${JAVA_HOME:-}" || ! -x "$JAVA_HOME/bin/java" ]]; then
  echo "JDK 21 is required. Set JAVA_HOME to a JDK 21 installation." >&2
  exit 1
fi

export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

JAVA_VERSION_LINE="$(java -version 2>&1 | sed -n '1p')"
if ! grep -Eq '"21([.+-]|")' <<<"$JAVA_VERSION_LINE"; then
  echo "JAVA_HOME must point to JDK 21; found: $JAVA_VERSION_LINE" >&2
  exit 1
fi

if ! javac -version 2>&1 | grep -Eq '^javac 21([.+-]|$)'; then
  echo "The javac selected by JAVA_HOME must be version 21." >&2
  exit 1
fi

if ! jpackage --version 2>&1 | grep -Eq '^21([.+-]|$)'; then
  echo "The jpackage selected by JAVA_HOME must be version 21." >&2
  exit 1
fi

./mvnw -Pdesktop-package clean package
mkdir -p target/package-input target/dist target/tatak-swap.iconset
cp target/tatak-swap-desktop-1.0.0.jar target/package-input/

SOURCE="src/main/resources/images/ts-monogram.png"
ICONSET="target/tatak-swap.iconset"
sips -z 16 16 "$SOURCE" --out "$ICONSET/icon_16x16.png" >/dev/null
sips -z 32 32 "$SOURCE" --out "$ICONSET/icon_16x16@2x.png" >/dev/null
sips -z 32 32 "$SOURCE" --out "$ICONSET/icon_32x32.png" >/dev/null
sips -z 64 64 "$SOURCE" --out "$ICONSET/icon_32x32@2x.png" >/dev/null
sips -z 128 128 "$SOURCE" --out "$ICONSET/icon_128x128.png" >/dev/null
sips -z 256 256 "$SOURCE" --out "$ICONSET/icon_128x128@2x.png" >/dev/null
sips -z 256 256 "$SOURCE" --out "$ICONSET/icon_256x256.png" >/dev/null
sips -z 512 512 "$SOURCE" --out "$ICONSET/icon_256x256@2x.png" >/dev/null
sips -z 512 512 "$SOURCE" --out "$ICONSET/icon_512x512.png" >/dev/null
sips -z 1024 1024 "$SOURCE" --out "$ICONSET/icon_512x512@2x.png" >/dev/null
iconutil -c icns "$ICONSET" -o target/tatak-swap.icns

jpackage \
  --type dmg \
  --name "Tatak Swap" \
  --app-version 1.0.0 \
  --vendor "Tatak.Swap" \
  --mac-package-identifier com.tatakswap.desktop \
  --module-path target/package-input \
  --module com.tatakswap.desktop/com.tatakswap.desktop.TatakSwapApplication \
  --icon target/tatak-swap.icns \
  --dest target/dist

echo "Created target/dist/Tatak Swap-1.0.0.dmg"
