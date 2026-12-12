<div align="center">
  <img src="universal-controller-logo.svg" width="128" height="128" alt="Universal Phone Controller Logo" />
  <h1>Universal Phone Controller (TouchPort Enhanced)</h1>
  <p><strong>Turn any Android phone into an ultra-low-latency (~1 ms) USB/Wi-Fi touch HUD controller, full QWERTY keyboard, and mouse for Linux &amp; Windows PC games.</strong></p>

  <p>
    <a href="https://github.com/Navaneeth-hacker/universal-phone-controller/releases/latest">
      <img src="https://img.shields.io/github/v/release/Navaneeth-hacker/universal-phone-controller?style=flat-square&amp;color=blue" alt="Latest Release" />
    </a>
    <a href="https://github.com/Navaneeth-hacker/universal-phone-controller/actions/workflows/build.yml">
      <img src="https://img.shields.io/github/actions/workflow/status/Navaneeth-hacker/universal-phone-controller/build.yml?branch=main&amp;style=flat-square" alt="Build Status" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/github/license/Navaneeth-hacker/universal-phone-controller?style=flat-square" alt="MIT License" />
    </a>
    <img src="https://img.shields.io/badge/Platforms-Android%209%2B%20%7C%20Linux%20%7C%20Windows%2010%2F11-brightgreen?style=flat-square" alt="Platforms" />
  </p>

  <p>
    <a href="#features">Features</a> •
    <a href="#how-it-works">How It Works</a> •
    <a href="#quick-setup--windows-1011">Windows Setup</a> •
    <a href="#quick-setup--linux-one-command">Linux Setup</a> •
    <a href="#how-to-use">How to Use</a> •
    <a href="#project-structure">Project Structure</a> •
    <a href="#troubleshooting">Troubleshooting</a>
  </p>
</div>

---

## Features

- **USB (ADB) & Wi-Fi Low-Latency Link:** Automatically tunnels over USB via `adb reverse tcp:47800 tcp:47800` (~1 ms latency, no Wi-Fi required) or connects over local Wi-Fi / USB tethering.
- **Cross-Platform PC Receivers:**
  - **Linux:** Kernel-level virtual keyboard & mouse via `/dev/uinput` (`receiver/touchport-receiver.c`) — works natively on **Wayland** (GNOME/Mutter, KDE, Hyprland), **XWayland**, and **X11** with `ID_INPUT_KEYBOARD=1` and `EV_REP` support.
  - **Windows 10/11:** Native Win32 `SendInput` hardware-scancode receiver (`receiver/touchport-receiver-win.c`) — works in DirectInput/RawInput games, browsers, and desktop apps.
- **Built-In On-Screen QWERTY Keyboard (`KEYBD` / `⌨`):** Type Minecraft commands, JEI/Creative recipe searches (`_`, `:`, `/`, `@`, `#`, `$`), chat messages, and `Ctrl`/`Shift`/`Alt` shortcuts directly inside the controller without switching apps.
- **Look-Around Screen Tap Gestures:** Drag anywhere in the open aim zone to move the camera/cursor, **1-finger tap** to Left-Click (`LMB`), and **2-finger tap** to Right-Click (`RMB`)—all customizable in **⚙ → Settings**.
- **Full Self-Service Customization (`⚙ → Edit layout`):** Drag, resize, recolor, and rebind any button; add `+ Shift` / `+ Ctrl` / `+ Alt` modifier combos; toggle **double-tap on press** (e.g., 1-tap double-Space to fly in Minecraft Creative); switch between hold and toggle modes; enable gyro aim.
- **14 Ready-to-Play Game HUD Profiles Across 12 Titles (with Themed Overlays & Logos):**
  1. **Counter-Strike 2** — Minimal white/yellow HUD, radar, timer/score, HP/armor, AK-47 ammo, static crosshair, kill feed
  2. **Dota 2** — Crimson/gold ornate HUD, minimap, timer/score, HP/mana, `Q/W/E/R`, arrow camera pan
  3. **PUBG: Battlegrounds** — Tactical amber HUD, Erangel minimap, compass/alive/kills, boost gauge, lean `Q`/`E`, prone `Z`
  4. **League of Legends** — Hextech gold/teal HUD, Rift minimap, `Q/W/E/R` + `D/F` spells, attack-move, recall
  5. **Valorant** — Red/white angular HUD, Ascent radar, `C/Q/E/X` abilities, spike/buy, tight cyan crosshair
  6. **Fortnite** — Electric blue/gold HUD, storm radar, health/shield, build keys (`WALL`/`FLOOR`/`STAIR`/`ROOF`/`EDIT`)
  7. **Minecraft** *(+ **Minecraft Creative** & **Minecraft Full Keys**)* — Pixel green/cyan HUD, `XYZ` coords, hearts/armor, 9-slot hotbar, built-in `KEYBD` for recipe search
  8. **Roblox** — Clean rounded blue/white HUD, arena zone, shift-lock toggle, tool hotbar `1–4`
  9. **Phantom Blade Zero** — Dark Wuxia crimson/gold HUD, Vitality & Sha-Chi bars, Parry `F`, Light/Heavy, Phantom Arts `Q`/`E`
  10. **Delta Force** — Spec-ops green angular HUD, squad radar, HP/plates, lean `Q`/`E`, gadget/tactical keys
  11. **Free Fire** — Dedicated drag-headshot HUD (left/right `FIRE`, `SCOPE`, `GLOO`, `MED`, `SKILL`, `LOOT`, `PRONE`)
  12. **CPM 2** *(Car Parking Multiplayer 2)* — Steering `◀`/`▶`, `GAS`/`BRAKE`/`H-BRK` pedals, walk stick, gears, lights, horn, signals

---

## How It Works

The Android client (`dev.touchport`) streams compact **32-byte state packets** over port `47800` to the lightweight C receiver running on your PC:

- **USB Mode (Recommended):** Automatically establishes `adb reverse tcp:47800 tcp:47800` and streams over TCP `127.0.0.1:47800` (~1 ms latency, zero Wi-Fi jitter, no firewall rules needed).
- **Wi-Fi / USB Tethering Mode:** Discovers the PC receiver over UDP `0.0.0.0:47800` on the local network.
- **Zero Stuck Keys by Design:** Every packet carries the full held-key state plus cumulative mouse deltas, and the receiver automatically releases all inputs after a 500 ms idle or disconnect timeout.

---

## Requirements

- **Linux PC:** `/dev/uinput`, `gcc`/`cc`, `make`, and `adb` (`android-tools` or Android SDK `platform-tools`).
- **Windows 10/11 PC:** `touchport-receiver.exe` (prebuilt on Releases or compiled with MSVC/MinGW) and `adb.exe` (auto-downloaded by `setup.ps1`).
- **Phone:** Android 9.0+ with **Developer Options → USB Debugging** enabled (for USB mode).
- **Building the APK (optional):** Java 17+ / 21 / 25 + Android SDK (`compileSdk 36`, `build-tools 35.0.0`).

---

## Quick Setup — Windows 10/11

1. Plug your Android phone into your PC via USB and accept **Allow USB debugging** on your phone.
2. Clone this repository (or download & unzip from GitHub) and run PowerShell in the repo folder:

```powershell
Set-ExecutionPolicy -Scope Process Bypass
.\setup.ps1
```

What `.\setup.ps1` does automatically:
- Downloads (or compiles) `receiver\touchport-receiver.exe`
- Downloads official Android `platform-tools` (`adb.exe`) if not already installed
- Installs `app-release.apk` onto your USB-connected phone and imports all 14 game HUD profiles
- Adds a Windows Firewall rule for UDP `47800` if run as Administrator (not needed for USB ADB mode)

Then start the controller anytime by double-clicking **`start.bat`** (or running `.\start.bat`).

*(Note: If a game runs as Administrator on Windows, run `start.bat` as Administrator so `SendInput` can deliver keys to elevated windows.)*

---

## Quick Setup — Linux (One Command)

1. Plug your Android phone into your PC via USB and accept the **Allow USB debugging** prompt on your phone.
2. Clone this repository and run `./setup.sh`:

```bash
git clone https://github.com/Navaneeth-hacker/universal-phone-controller.git
cd universal-phone-controller
chmod +x setup.sh start.sh
./setup.sh
```

What `./setup.sh` does automatically:
- Compiles `receiver/touchport-receiver`
- Installs `/etc/udev/rules.d/60-touchport-uinput.rules` so your desktop user can access `/dev/uinput` without `sudo`
- Installs the `universal-phone-controller` CLI command (`~/.local/bin/`) and **Universal Phone Controller** app-menu shortcut (`~/.local/share/applications/`)
- Builds/installs the Android APK onto your connected phone via `adb install`
- Imports all game HUD profiles (`minecraft-profile.json`) onto your phone

---

## Manual Setup Guide

### 1. Build the Linux Receiver
```bash
make -C receiver
```

### 2. Grant `/dev/uinput` Permission (One-Time)
Without this rule, Linux restricts `/dev/uinput` to `root` and games on Wayland/X11 will receive `0 input`:

```bash
echo 'KERNEL=="uinput", MODE="0660", GROUP="input", TAG+="uaccess", OPTIONS+="static_node=uinput"' | sudo tee /etc/udev/rules.d/60-touchport-uinput.rules
sudo udevadm control --reload
sudo udevadm trigger /dev/uinput
```

Verify your user has write access:
```bash
ls -la /dev/uinput
# Should show rw- for your user ACL or group (e.g., crw-rw----+ 1 root input ...)
```

### 3. Build or Download the Android App
Download `app-release.apk` from the [Releases](https://github.com/Navaneeth-hacker/universal-phone-controller/releases) page, or build it from source:
```bash
cd android
./gradlew -PdebugSign assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

### 4. Import All 14 Game HUD Profiles (Optional)
Launch the app once on your phone so Android creates its data folder, then push `minecraft-profile.json` as `import.json`:

```bash
adb shell am start -n dev.touchport/dev.touchport.MainActivity
sleep 2
adb shell mkdir -p /sdcard/Android/data/dev.touchport/files
adb push minecraft-profile.json /sdcard/Android/data/dev.touchport/files/import.json
adb shell am force-stop dev.touchport
adb shell am start -n dev.touchport/dev.touchport.MainActivity
```

---

## How to Use

1. Connect your phone via USB (with USB Debugging enabled) and run:
   ```bash
   universal-phone-controller
   ```
   *(Or run `./start.sh` from the repository directory.)*
2. TouchPort opens automatically on your phone and connects via `USB (ADB)`.
3. **Switch Games:** Tap the **`⚙` gear** (top-left) → **Profiles** → pick any game (`Counter-Strike 2`, `Minecraft Creative`, `Valorant`, `Free Fire`, `CPM 2`, etc.).
4. **Customize Buttons & Functions:** Tap **`⚙` → Edit layout**:
   - Drag any button or joystick to reposition it.
   - Tap a button to change its **Label**, **Key / Function** (includes `/`, `F1`–`F12`, `Delete`, `Home`, `End`, mouse clicks, wheel, `Keyboard`, `Gyro`), **Modifiers** (`+ Shift`, `+ Ctrl`, `+ Alt`), **Double-tap**, **Color**, **Size**, **Opacity**, **Toggle**, or **Drag-to-aim**.
5. **Customize Screen Tap Gestures & HUD Theme:** Tap **`⚙` → Settings**:
   - Configure **1-finger tap** (default `Mouse left`) and **2-finger tap** (default `Mouse right`) on the look-around area.
   - Adjust touch sensitivity, gyro aim mode, joystick zone, vibration, and toggle **Show themed game HUD overlay**.
6. **Built-In Keyboard:** Tap **`⌨`** (top-left) or any **`KEYBD`** button to type searches, commands, or shortcuts; tap **`HIDE`**, tap above the keyboard, or press Back to return to gameplay.
7. **Stop:** Press `Ctrl+C` in the PC terminal to cleanly close the app on the phone and release all virtual keys.

---

## Project Structure

```text
universal-phone-controller/
├── android/                       # Kotlin Android app (TouchPort client, HUD themes, QWERTY overlay, gyro)
├── receiver/
│   ├── touchport-receiver.c       # Linux /dev/uinput virtual keyboard & mouse receiver (Wayland & X11)
│   ├── touchport-receiver-win.c   # Windows Win32 SendInput hardware-scancode receiver
│   └── Makefile
├── minecraft-profile.json         # Importable bundle containing all 14 ready-to-play game profiles
├── game-hud-profiles.json         # Themed HUD overlay definitions & logos
├── setup.sh / start.sh            # One-command Linux setup & launcher
├── setup.ps1 / start.bat          # One-command Windows setup & launcher
└── .github/workflows/build.yml    # GitHub Actions CI building Linux & Windows receivers
```

---

## Troubleshooting

- **0 input / keyboard doesn't work on Wayland or XWayland:**
  - Make sure `/dev/uinput` permissions are set (step 2 above) and no stale `touchport-receiver` process is running (`pkill -x touchport-receiver`).
  - Verify `udevadm info --query=all --name=/dev/input/eventX` shows `ID_INPUT_KEYBOARD=1` on `TouchPort Keyboard` and `ID_INPUT_MOUSE=1` on `TouchPort Mouse`.
- **`adb: command not found`:**
  - Install `android-tools` (`sudo dnf install android-tools` on Fedora / `sudo apt install adb` on Ubuntu) or add `$HOME/Android/Sdk/platform-tools` to `PATH`.
- **Wi-Fi mode doesn't connect:**
  - Open UDP port `47800` in your PC firewall (USB ADB mode does not require any firewall changes).

---

## Credits & License

- Built on top of **[TouchPort](https://github.com/9u3u3/TouchPort)**, licensed under the [MIT License](LICENSE).
- All game titles and logos displayed in the HUD theme overlays belong to their respective owners and are included purely for personal HUD identification.
