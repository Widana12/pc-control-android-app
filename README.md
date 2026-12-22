# PC Remote (Android)

Android remote control for a Windows PC on the local network. Kotlin + Jetpack Compose app that talks to the **PC Agent** Node server ([pc-agent](https://github.com/Widana12/pc-agent)).

Package `id.senryuu.pcremote`, version 1.3.0 (versionCode 4), minSdk 26, target/compile SDK 35.

## Features

- **Connect** — enter the PC's IP address, port (default 8787) and the pairing code shown in the PC Agent console; optional MAC address for Wake-on-LAN. The connection is verified with `GET /api/status` before saving.
- **Home** — online status, power actions (lock, sleep, restart, shutdown with 5 s cancel), Wake-on-LAN (sends the magic packet to the subnet broadcast and polls until the PC answers), open a new Chrome tab.
- **Apps** — quick apps and installed apps from the PC, tap to launch; also launch any typed app name, path or URI.
- **Control** — trackpad (relative mouse move, left/right click, double click, drag, scroll), keyboard (type text, Enter/Tab/Esc/arrows/shortcuts) and media keys (play/pause, next, previous, stop, mute, volume).
- **Music** — search a song; results are YouTube searches scraped by the PC agent. Tapping a result opens it in Chrome on the PC and starts playback. A Spotify button opens the same search via the `spotify:search:` URI on the PC.
- **Running** — list PC processes, close or force-close them.
- **Settings** — connection details, MAC for Wake-on-LAN, toggle for checking app updates on launch, and an in-app updater: the app asks the PC agent for `GET /api/app/latest`, downloads the APK from `GET /api/app/download` with progress, and launches the system installer (asks for the "install unknown apps" permission when needed).

The app is LAN-only — it talks directly to the agent's HTTP port.

## Build

Requirements: JDK 17 and Android SDK platform 35 with build-tools 35.0.0 (`local.properties` with `sdk.dir`). There is no Gradle wrapper; build with the system Gradle:

```sh
gradle assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`.

To push an update to phones through the agent's in-app updater, copy the APK and manifest with `publish-apk.cmd` in the ([pc-agent](https://github.com/Widana12/pc-agent)) folder.

## Layout

| Path | What it is |
| --- | --- |
| `app/src/main/java/id/senryuu/pcremote/MainActivity.kt` | Activity entry point |
| `.../PcState.kt` | App state holder: connection, status, apps, processes, music, updater |
| `.../data/PcApi.kt` | HTTP client for the PC agent endpoints |
| `.../data/PcPrefs.kt` | Saved host, port, token, MAC, preferences |
| `.../data/Wol.kt` | Wake-on-LAN magic packet + subnet broadcast helper |
| `.../ui/` | Compose screens: `ConnectScreen`, `HomeScreen`, `AppsScreen`, `ControlScreen`, `MusicScreen`, `RunningScreen`, `SettingsScreen`, shared `Components`, `Theme`, root `App` |
| `app/src/main/res/xml/file_paths.xml` | FileProvider for the downloaded update APK |

## Releases

The APK is published on this repository's GitHub Releases page (currently `v1.3.0`).
