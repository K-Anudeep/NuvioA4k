#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"

CLEAN_RUNTIME=0
for arg in "$@"; do
  case "$arg" in
    --clean) CLEAN_RUNTIME=1 ;;
  esac
done

if [[ ! -f "$ROOT/version.properties" ]]; then
  echo "ERROR: Missing $ROOT/version.properties" >&2
  exit 1
fi

DESKTOP_VERSION="$(grep -E '^desktop\.versionName=' "$ROOT/version.properties" | head -n1 | cut -d= -f2- | tr -d '[:space:]')"
if [[ -z "$DESKTOP_VERSION" ]]; then
  echo "ERROR: Missing desktop.versionName in $ROOT/version.properties" >&2
  exit 1
fi

export JAVA_HOME="${JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")}"
export PATH="$JAVA_HOME/bin:$PATH"

echo "[1/5] Building and syncing desktop runtime JARs (v$DESKTOP_VERSION)..."
chmod +x "$ROOT/gradlew"
"$ROOT/gradlew" :composeApp:syncDesktopRuntime

RUNTIME_DIR="$ROOT/build/portable-runtime-linux"
if [[ "$CLEAN_RUNTIME" -eq 1 && -d "$RUNTIME_DIR" ]]; then
  echo "[2/5] Rebuilding slimmed Linux JRE runtime image with jlink (--clean)..."
  rm -rf "$RUNTIME_DIR"
fi

if [[ ! -x "$RUNTIME_DIR/bin/java" ]]; then
  echo "[2/5] Creating slimmed Linux JRE runtime image with jlink..."
  rm -rf "$RUNTIME_DIR"
  mkdir -p "$ROOT/build"
  "$JAVA_HOME/bin/jlink" \
    --add-modules java.base,java.desktop,java.logging,java.management,java.net.http,java.prefs,java.xml,jdk.crypto.ec,jdk.unsupported,jdk.zipfs,jdk.accessibility \
    --strip-debug \
    --no-man-pages \
    --no-header-files \
    --compress=zip-6 \
    --output "$RUNTIME_DIR"
else
  echo "[2/5] Reusing cached Linux JRE runtime image at build/portable-runtime-linux (pass --clean to rebuild)..."
fi

echo "[3/5] Assembling AppDir..."
APPDIR_BUILD="$ROOT/build/AppDir"
rm -rf "$APPDIR_BUILD"
mkdir -p \
  "$APPDIR_BUILD/usr/lib/app" \
  "$APPDIR_BUILD/usr/lib/runtime" \
  "$APPDIR_BUILD/usr/share/nuvioa4k/desktop-assets/shaders/anime4k" \
  "$APPDIR_BUILD/usr/share/nuvioa4k/desktop-assets/icons"

cp -a "$ROOT/runtime-dist/lib/." "$APPDIR_BUILD/usr/lib/app/"
cp -a "$RUNTIME_DIR/." "$APPDIR_BUILD/usr/lib/runtime/"
cp -a "$ROOT/desktop-assets/shaders/anime4k/." "$APPDIR_BUILD/usr/share/nuvioa4k/desktop-assets/shaders/anime4k/"
cp "$ROOT/desktop-assets/icons/nuvio.ico" "$APPDIR_BUILD/usr/share/nuvioa4k/desktop-assets/icons/"

# Bundle system libmpv if available so AppImage works on distros without mpv installed.
for libpath in /usr/lib/x86_64-linux-gnu/libmpv.so.2 /usr/lib64/libmpv.so.2 /usr/lib/libmpv.so.2; do
  if [[ -f "$libpath" ]]; then
    cp -L "$libpath" "$APPDIR_BUILD/usr/lib/libmpv.so.2"
    break
  fi
done

# Convert .ico to 256x256 PNG for AppImage desktop integration.
ICON_PNG="$APPDIR_BUILD/nuvioa4k.png"
if command -v convert >/dev/null 2>&1; then
  convert "$ROOT/desktop-assets/icons/nuvio.ico[0]" -resize 256x256 "$ICON_PNG" || true
elif command -v magick >/dev/null 2>&1; then
  magick "$ROOT/desktop-assets/icons/nuvio.ico[0]" -resize 256x256 "$ICON_PNG" || true
fi
if [[ ! -f "$ICON_PNG" ]]; then
  # Minimal valid 1x1 PNG fallback if ImageMagick is not installed.
  printf '\x89PNG\r\n\x1a\n\x00\x00\x00\rIHDR\x00\x00\x00\x01\x00\x00\x00\x01\x08\x06\x00\x00\x00\x1f\x15c4\x00\x00\x00\nIDATx\x9cc\x00\x01\x00\x00\x05\x00\x01\r\n-\xb4\x00\x00\x00\x00IEND\xaeB`\x82' > "$ICON_PNG"
fi

cat > "$APPDIR_BUILD/NuvioA4k.desktop" <<'EOF'
[Desktop Entry]
Type=Application
Name=NuvioA4k
Comment=NuvioA4k Desktop Media Center with Anime4K and libmpv
Exec=AppRun %u
Icon=nuvioa4k
Categories=AudioVideo;Video;Player;
Terminal=false
StartupWMClass=com-nuvio-app-MainKt
MimeType=x-scheme-handler/nuvio;x-scheme-handler/stremio;
EOF

cat > "$APPDIR_BUILD/AppRun" <<'EOF'
#!/usr/bin/env bash
set -euo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
export APPDIR="$HERE"
export LD_LIBRARY_PATH="$HERE/usr/lib:${LD_LIBRARY_PATH:-}"
exec "$HERE/usr/lib/runtime/bin/java" \
  -Xms64m \
  -Xmx512m \
  -XX:+UseG1GC \
  -XX:MaxGCPauseMillis=10 \
  -XX:G1PeriodicGCInterval=15000 \
  -XX:+G1PeriodicGCInvokesConcurrent \
  -XX:MinHeapFreeRatio=15 \
  -XX:MaxHeapFreeRatio=35 \
  -XX:+UseStringDeduplication \
  -Dskiko.vsync.enabled=true \
  -Dnuvio.desktop.root="$HERE/usr/share/nuvioa4k" \
  --add-opens=java.desktop/java.awt=ALL-UNNAMED \
  --add-opens=java.desktop/sun.awt.X11=ALL-UNNAMED \
  -cp "$HERE/usr/lib/app/*" \
  com.nuvio.app.MainKt "$@"
EOF
chmod +x "$APPDIR_BUILD/AppRun"

echo "[4/5] Ensuring appimagetool-x86_64.AppImage is available..."
TOOLS_DIR="$ROOT/.toolchain/linux"
mkdir -p "$TOOLS_DIR"
APPIMAGETOOL="$TOOLS_DIR/appimagetool-x86_64.AppImage"
if [[ ! -x "$APPIMAGETOOL" ]]; then
  curl -fsSL -L -o "$APPIMAGETOOL" \
    "https://github.com/AppImage/appimagetool/releases/download/continuous/appimagetool-x86_64.AppImage"
  chmod +x "$APPIMAGETOOL"
fi

echo "[5/5] Building release/NuvioA4k-Linux-x64-v${DESKTOP_VERSION}.AppImage..."
mkdir -p "$ROOT/release"
rm -f "$ROOT"/release/NuvioA4k-Linux-x64*.AppImage
OUT_APPIMAGE="$ROOT/release/NuvioA4k-Linux-x64-v${DESKTOP_VERSION}.AppImage"
ARCH=x86_64 APPIMAGE_EXTRACT_AND_RUN=1 "$APPIMAGETOOL" "$APPDIR_BUILD" "$OUT_APPIMAGE"
chmod +x "$OUT_APPIMAGE"

echo "DONE! Linux AppImage created at:"
echo "  - $OUT_APPIMAGE"
