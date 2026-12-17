# NurseryGuard preview
Native Android two-phone monitoring prototype. Not a validated child-safety device. Keep a responsible adult nearby. Test alarms, locked-screen operation, connection loss and battery life before use. No trained cry classifier or hosted relay is included.
Install the debug APK on both phones. On the same Wi-Fi, start Baby Unit, privately copy its generated pairing key and note the IP address. On Parent Unit enter the same key and baby IP, connect, then test alarm, camera, audio and talk. For different networks configure a private TCP relay (relay/relay.py) or a private VPN.
Build: gradle :app:assembleDebug with JDK 17, Android SDK 35 and Gradle 8.9. GitHub Actions uploads the debug APK as an artifact.
Version 2: QR pairing, local six-digit pairing with J-PAKE, YAMNet optional AI-assisted cry detection. The Android build downloads the official model. Remote access still requires a private relay or VPN. No child-safety claims; test each session.

Version 3: authenticated LAN discovery, automatic reconnection on network changes, optional local-first private relay fallback, adaptive JPEG streaming, custom looping siren, native QR scanner, motion notices, and toggle talkback. Internet relay must be deployed separately; same host and port on both devices. Test alarm with DND and Bluetooth settings. Never assume a monitor replaces adult supervision.
