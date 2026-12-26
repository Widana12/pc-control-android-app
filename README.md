# PC Remote (Android)

Remote control for a Windows PC on your local Wi-Fi. Kotlin + Jetpack Compose app that talks to the PC-side agent.

| Part | Repository | What it is |
| --- | --- | --- |
| **PC Remote** | this repo | Android app |
| **PC Remote Desktop** | [pc-remote-desktop](https://github.com/Widana12/pc-remote-desktop) | Windows tray app on the PC: runs the agent, shows the pairing code, answers auto search — recommended |
| **PC Agent** | [pc-agent](https://github.com/Widana12/pc-agent) | the Node HTTP agent that runs on the PC (bundled inside the desktop app) |

Package `id.senryuu.pcremote`, version 1.7.1 (versionCode 9), minSdk 26 (Android 8.0+), target/compile SDK 35.

## Features

- **Auto search** — finds the PC on the same Wi-Fi without typing an address. The app broadcasts a UDP discovery probe on port `8788` (answered by pc-agent 1.4.0+ and the PC Remote desktop app), with a parallel `/24` `GET /ping` sweep as fallback when broadcast is blocked. The PC's name, address, port and MAC address are filled in automatically. Runs when the Connect screen opens, and from **Auto search for PC** in Connect and Settings.
- **Connect** — the pairing code shown on the PC (plus address/port/MAC when entered manually). The connection is verified with `GET /api/status` before saving; the MAC address is also picked up from `status.mac` when present.
- **Home** — online status, power actions (lock, sleep, restart, shut down with a 5 s cancel window), **Wake PC** (Wake-on-LAN) when the PC is off, and open a new Chrome tab.
- **Apps** — quick apps and installed apps from the PC, tap to launch; also launch any typed app name, path or URI.
- **Control** — trackpad (relative mouse move, left/right click, double click, drag, scroll), keyboard (type text, Enter/Tab/Esc/arrows/shortcuts) and media keys (play/pause, next, previous, stop, mute, volume).
- **Music** — YouTube remote for Chrome on the PC: **Now playing** card (title, artist, live progress bar with drag-to-seek, play/pause, previous/next, ±10 s skip) that refreshes every few seconds while the tab is open, the **Up next** track, and the **Mix playlist** queue with the current track highlighted (read from YouTube's playlist panel on the PC so the order matches what next/previous play; tap any track to play it at its queue position, or show all tracks). Below that, search a song: results are YouTube searches scraped by the PC agent; tapping a result plays it in Chrome on the PC and starts playback — from pc-agent 1.7.2 it reuses the existing YouTube tab instead of opening a new tab every time. The Spotify button opens the same search via the `spotify:search:` URI on the PC. Needs pc-agent 1.7.2+ (bundled in PC Remote Desktop 1.7.2).
- **Running** — list PC processes, close or force-close them.
- **Settings** — connection details (address, port, pairing code, MAC for Wake-on-LAN), **Auto search for PC**, disconnect, and an in-app updater: **Check automatically** looks for a new build when Settings opens, **Check for updates** asks the PC agent for `GET /api/app/latest`, downloads the APK from `GET /api/app/download` with progress and opens the system installer (asking for the "install unknown apps" permission when needed).

The app is LAN-only — it talks directly to the agent's HTTP port on the same Wi-Fi.

Voicemeeter volume/mixer control was removed in 1.6.0 and now lives in the separate **Voicemeeter Remote** apps ([voicemeeter-remote-android](https://github.com/Widana12/voicemeeter-remote-android) + [voicemeeter-remote-desktop](https://github.com/Widana12/voicemeeter-remote-desktop) + [voicemeeter-agent](https://github.com/Widana12/voicemeeter-agent)).

## Getting started

1. On the PC, run **PC Remote Desktop** (the exe from [pc-remote-desktop](https://github.com/Widana12/pc-remote-desktop) Releases), or the console agent from [pc-agent](https://github.com/Widana12/pc-agent). Allow it on Private networks in Windows Firewall (TCP `8787`, UDP `8788`).
2. Install the APK on the phone from this repository's Releases page.
3. Open the app. It scans the Wi-Fi automatically; if the PC is not found, tap **Auto search for PC** or enter the PC's address and port by hand.
4. Enter the pairing code shown on the PC (in the desktop app or the agent console) and connect.

## Wake-on-LAN

The **Wake PC** button appears on the Home screen while the PC is off, and sends a Wake-on-LAN magic packet to the PC's MAC address on the subnet broadcast, then polls the agent for up to ~20 seconds until it answers.

It needs all three of:

- the PC's **Ethernet** MAC address saved — auto search fills it in, or type it in Settings; the PC should be on wired Ethernet for reliable Wake-on-LAN
- **Wake on Magic Packet** enabled on the network adapter in Windows (Device Manager → adapter → Power Management / Advanced)
- Wake-on-LAN enabled in the PC's BIOS/UEFI

Wake-on-LAN is a LAN broadcast: the phone must be on the same network, and the PC still has to be shut down normally (not unplugged).

## In-app updates

Phones get new versions from the PC agent, not from the Play Store: the app checks `GET /api/app/latest` when Settings opens (if **Check automatically** is on) or from **Check for updates**, downloads the APK from the agent with progress and opens the installer. To publish a build, copy the APK and manifest with `publish-apk.cmd` in the [pc-agent](https://github.com/Widana12/pc-agent) folder.

## Build

Requirements: JDK 17 and Android SDK platform 35 with build-tools 35.0.0 (`local.properties` with `sdk.dir`). There is no Gradle wrapper; build with the system Gradle:

```sh
gradle assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Layout

| Path | What it is |
| --- | --- |
| `app/src/main/java/id/senryuu/pcremote/MainActivity.kt` | Activity entry point |
| `.../PcState.kt` | App state holder: connection, status, apps, processes, music, auto search, wake, updater |
| `.../data/PcApi.kt` | HTTP client for the PC agent endpoints |
| `.../data/Discovery.kt` | Auto search: UDP discovery probe + subnet `/ping` sweep |
| `.../data/PcPrefs.kt` | Saved host, port, token, MAC, preferences |
| `.../data/Wol.kt` | Wake-on-LAN magic packet + subnet broadcast helper |
| `.../ui/` | Compose screens: `ConnectScreen`, `HomeScreen`, `AppsScreen`, `ControlScreen`, `MusicScreen`, `RunningScreen`, `SettingsScreen`, shared `AutoSearch`, `Components`, `Theme`, root `App` |
| `app/src/main/res/xml/file_paths.xml` | FileProvider for the downloaded update APK |

## Releases

The APK is published on this repository's GitHub Releases page.
