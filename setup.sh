#!/usr/bin/env bash
# One-command Linux setup for Universal Phone Controller (TouchPort Enhanced).
# Builds the C uinput receiver, installs the udev rule (with sudo), creates a launcher
# and desktop shortcut, installs the APK on a USB-connected Android phone, and imports profiles.
set -euo pipefail

DIR="$(cd "$(dirname "$(readlink -f "${BASH_SOURCE[0]}")")" && pwd)"
RECEIVER_DIR="$DIR/receiver"
RECEIVER="$RECEIVER_DIR/touchport-receiver"
APK_PATH="${1:-$DIR/android/app/build/outputs/apk/release/app-release.apk}"
PROFILES_JSON="$DIR/minecraft-profile.json"
BIN_DIR="$HOME/.local/bin"
APP_DIR="$HOME/.local/share/applications"

echo "=== 1/5 Building Linux uinput receiver ==="
command -v cc >/dev/null || command -v gcc >/dev/null || { echo "Error: gcc/cc is required." >&2; exit 1; }
command -v make >/dev/null || { echo "Error: make is required." >&2; exit 1; }
make -C "$RECEIVER_DIR"

echo "=== 2/5 Configuring /dev/uinput permissions (requires sudo) ==="
UDEV_RULE="/etc/udev/rules.d/60-touchport-uinput.rules"
echo 'KERNEL=="uinput", MODE="0660", GROUP="input", TAG+="uaccess", OPTIONS+="static_node=uinput"' | sudo tee "$UDEV_RULE" >/dev/null
sudo udevadm control --reload
sudo udevadm trigger /dev/uinput || true

echo "=== 3/5 Installing launcher & desktop entry ==="
mkdir -p "$BIN_DIR" "$APP_DIR"
cat > "$BIN_DIR/universal-phone-controller" <<EOF
#!/usr/bin/env bash
set -euo pipefail
export PATH="\$HOME/Android/Sdk/platform-tools:\$PATH"
DIR="$DIR"
RECEIVER="\$DIR/receiver/touchport-receiver"
APP="dev.touchport/dev.touchport.MainActivity"

if [[ ! -x "\$RECEIVER" ]]; then
    make -s -C "\$DIR/receiver"
fi

if pgrep -x touchport-receiver >/dev/null 2>&1; then
    echo "Stopping previous touchport-receiver instance..."
    pkill -x touchport-receiver 2>/dev/null || sudo pkill -x touchport-receiver || true
    sleep 0.5
fi

cleanup() {
    if command -v adb >/dev/null && adb get-state >/dev/null 2>&1; then
        adb shell am force-stop "dev.touchport" >/dev/null 2>&1 || true
        adb reverse --remove tcp:47800 >/dev/null 2>&1 || true
    fi
    echo "Controller stopped."
}
trap cleanup EXIT

if command -v adb >/dev/null && adb get-state >/dev/null 2>&1; then
    echo "Phone connected over USB: \$(adb shell getprop ro.product.model | tr -d '\r')"
    adb reverse tcp:47800 tcp:47800 >/dev/null 2>&1 || true
    (sleep 1; adb shell am start -n "\$APP" >/dev/null 2>&1 || true) &
else
    echo "No phone detected via ADB. Plug in USB (with USB Debugging on) or use Wi-Fi."
fi

echo "Press Ctrl+C to stop."
if [[ -w /dev/uinput ]]; then
    "\$RECEIVER" "\$@"
else
    sudo "\$RECEIVER" --no-adb "\$@"
fi
EOF
chmod +x "$BIN_DIR/universal-phone-controller"

cat > "$APP_DIR/universal-phone-controller.desktop" <<EOF
[Desktop Entry]
Name=Universal Phone Controller
Comment=Use your USB/Wi-Fi Android phone as a customizable PC game controller
Exec=$BIN_DIR/universal-phone-controller
Icon=$DIR/universal-controller-logo.svg
Terminal=true
Type=Application
Categories=Game;Utility;
EOF
update-desktop-database "$APP_DIR" 2>/dev/null || true

echo "=== 4/5 Installing Android app (if phone is connected via ADB) ==="
export PATH="$HOME/Android/Sdk/platform-tools:$PATH"
if command -v adb >/dev/null && adb get-state >/dev/null 2>&1; then
    if [[ ! -f "$APK_PATH" && -x "$DIR/android/gradlew" ]]; then
        echo "Building Android APK..."
        (cd "$DIR/android" && ./gradlew -PdebugSign assembleRelease)
    fi
    if [[ -f "$APK_PATH" ]]; then
        adb install -r "$APK_PATH" || { adb uninstall dev.touchport || true; adb install "$APK_PATH"; }
        adb shell am start -n dev.touchport/dev.touchport.MainActivity
        sleep 2
        if [[ -f "$PROFILES_JSON" ]]; then
            echo "=== 5/5 Importing game HUD profiles to phone ==="
            adb shell mkdir -p /sdcard/Android/data/dev.touchport/files
            adb push "$PROFILES_JSON" /sdcard/Android/data/dev.touchport/files/import.json
            adb shell am force-stop dev.touchport
            sleep 1
            adb shell am start -n dev.touchport/dev.touchport.MainActivity
        fi
    else
        echo "APK not found at $APK_PATH. Build it with: cd android && ./gradlew -PdebugSign assembleRelease"
    fi
else
    echo "No ADB device connected right now. Connect your phone with USB Debugging enabled and run:"
    echo "  adb install -r $APK_PATH"
fi

echo ""
echo "Setup complete! Launch with: universal-phone-controller"
