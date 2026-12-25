# WakePC — Android Wake-on-LAN App

A lightweight, native Android (Kotlin + Jetpack Compose + Material 3) app that wakes up your sleeping or shut-down computer over Wi-Fi/LAN or remotely via DDNS/VPN using Wake-on-LAN (Magic Packets).

## Features

- **Wake-on-LAN Magic Packet Engine** — Sends standard 102-byte IEEE/AMD Magic Packets (and optional 4-byte or 6-byte SecureON passwords) in a 3-packet UDP burst across your active Wi-Fi subnet broadcast address and `255.255.255.255`.
- **Wake From Anywhere (Automatic Home / Away Routing)** — Configure an optional Remote DDNS/Public IP + UDP port and/or an HTTPS Relay Webhook URL. WakePC automatically uses local LAN broadcast on your home Wi-Fi and switches to Remote Wake on 4G/5G cellular or away Wi-Fi (including from the Home Screen Widget and Quick Settings tile).
- **Live PC Status & Boot Tracking** — Optionally enter your PC's IP/hostname to see live **Awake / Asleep** status and automatic boot polling for 35 seconds after sending a wake packet.
- **Built-in LAN Scanner** — Quickly scan your local Wi-Fi `/24` subnet while your PC is awake to auto-fill its IP address and hostname.
- **Home Screen Widget & Quick Settings Tile** — Star your primary computer as default to wake it with one tap from your Android home screen or Quick Settings pull-down shade.
- **Import / Export Settings (`.json`)** — Back up and restore all saved computers to a `.json` file or copy/paste JSON directly (supports both merge and replace modes).
- **Multi-Computer Support** — Manage multiple PCs (Desktop, Gaming PC, Home Server, Workstation) with MAC auto-formatting and validation.
- **Built-in Setup Guide** — Step-by-step instructions for finding your PC's MAC address, enabling Wake-on-LAN in BIOS and Windows, and configuring Remote Wake over the Internet.

## Building & Installing

1. **Open in Android Studio** or build from the command line:
   ```powershell
   .\gradlew.bat assembleDebug
   ```
2. The APK is generated at:
   `app/build/outputs/apk/debug/app-debug.apk`
3. Install on your Android phone (Android 8.0 / API 26 or newer):
   - Copy `app-debug.apk` to your phone and tap to install (allow installing from unknown sources), **or**
   - Connect your phone via USB with USB Debugging enabled and run:
     ```powershell
     adb install -r app\build\outputs\apk\debug\app-debug.apk
     ```

## Preparing Your Computer for Wake-on-LAN (Windows)

1. **Find your PC's MAC address**:
   Open PowerShell or Command Prompt and run:
   ```powershell
   ipconfig /all
   ```
   Use the **Physical Address** of your **Ethernet** adapter (wired Ethernet is far more reliable for Wake-on-LAN than Wi-Fi).
2. **Enable Wake-on-LAN in BIOS/UEFI**:
   Restart into BIOS/UEFI and enable **Wake on LAN** / **Power On By PCI-E** (and disable **ErP / Deep Sleep** if present).
3. **Enable Magic Packet in Windows Device Manager**:
   Open **Device Manager → Network adapters → your Ethernet adapter → Properties**:
   - **Power Management** tab: check *Allow this device to wake the computer* and *Only allow a magic packet to wake the computer*.
   - **Advanced** tab: enable *Wake on Magic Packet* and *Shutdown Wake-On-Lan*.
4. **Disable Windows Fast Startup (for waking from Shut Down)**:
   Go to **Control Panel → Power Options → Choose what the power buttons do → Change settings that are currently unavailable** and uncheck **Turn on fast startup**.

## Running Unit Tests

```powershell
.\gradlew.bat testDebugUnitTest
```
