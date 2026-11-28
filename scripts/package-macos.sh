#!/bin/bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
# Use app_icon_1024.png (square 1024x1024) if available; fall back to logo.png
if [ -f "$PROJECT_DIR/src/main/resources/app_icon_1024.png" ]; then
  ICON_SOURCE="$PROJECT_DIR/src/main/resources/app_icon_1024.png"
else
  ICON_SOURCE="$PROJECT_DIR/src/main/resources/logo.png"
fi
ICONSET_DIR="$PROJECT_DIR/target/VibePlay.iconset"
ICON_FILE="$PROJECT_DIR/target/VibePlay.icns"

if [ ! -f "$ICON_SOURCE" ]; then
  echo "Missing $ICON_SOURCE"
  echo "Export the supplied logo as a square PNG named logo.png in src/main/resources/ first."
  exit 1
fi

rm -rf "$ICONSET_DIR" "$ICON_FILE"
mkdir -p "$ICONSET_DIR"
for size in 16 32 128 256 512; do
  sips -z "$size" "$size" "$ICON_SOURCE" --out "$ICONSET_DIR/icon_${size}x${size}.png" >/dev/null
  double=$((size * 2))
  sips -z "$double" "$double" "$ICON_SOURCE" --out "$ICONSET_DIR/icon_${size}x${size}@2x.png" >/dev/null
done
# iconutil is strict about the PNG color profile; normalize every size to sRGB.
for icon in "$ICONSET_DIR"/*.png; do
  sips --matchTo "/System/Library/ColorSync/Profiles/sRGB Profile.icc" "$icon" --out "$icon" >/dev/null 2>&1 || true
done
ICON_ARGS=()
if iconutil -c icns "$ICONSET_DIR" -o "$ICON_FILE" && [ -f "$ICON_FILE" ]; then
  ICON_ARGS=(--icon "$ICON_FILE")
else
  echo "Warning: iconutil could not create an .icns file on this macOS toolchain; packaging without a bundle icon."
fi

if [ -n "${MAVEN_REPO_LOCAL:-}" ]; then
  mvn -q -Dmaven.repo.local="$MAVEN_REPO_LOCAL" -f "$PROJECT_DIR/pom.xml" clean package
else
  mvn -q -f "$PROJECT_DIR/pom.xml" clean package
fi
rm -rf "$PROJECT_DIR/dist"
mkdir -p "$PROJECT_DIR/dist"
if [ "${#ICON_ARGS[@]}" -eq 2 ]; then
  jpackage --name VibePlay --input "$PROJECT_DIR/target" --main-jar vibeplay-1.0.0.jar --main-class com.vibeplay.Main --type app-image --icon "$ICON_FILE" --dest "$PROJECT_DIR/dist"
else
  jpackage --name VibePlay --input "$PROJECT_DIR/target" --main-jar vibeplay-1.0.0.jar --main-class com.vibeplay.Main --type app-image --dest "$PROJECT_DIR/dist"
fi

echo "Created: $PROJECT_DIR/dist/VibePlay.app"
