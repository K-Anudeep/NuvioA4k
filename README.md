> [!WARNING]
> **Personal Project Disclaimer:** This project was built around my personal use case of combining **Anime4K GPU upscaling** and **Surround Sound (WASAPI) Passthrough** with the **Nuvio Mobile** experience on Windows for my own needs. Not all features from Nuvio Mobile have been tested, some functionality may be incomplete or unstable, and updates might also be rare.

> [DISCLAIMER]
> Gemini AI has been used for this project.

<div align="center">

  <img src="https://nuvio.tv/assets/nuvio-app-logo-wordmark.webp" alt="Nuvio" width="320" />

  <h1>NuvioA4k - An Anime4k version of Nuvio</h1>

  <p>
    A custom (attempt at) 1:1 Windows PC port of <strong><a href="https://github.com/NuvioMedia/NuvioMobile">NuvioMobile</a></strong> built with Kotlin Multiplatform &amp; Compose Multiplatform, enhanced for desktop with <strong>libmpv</strong>, <strong>Anime4K v4.0.1 GPU upscaling</strong>, <strong>native Windows WASAPI bitstream audio passthrough</strong>, and a standalone portable Windows GUI release.
  </p>

</div>

---

## Features

### Full Nuvio Mobile Parity
- **Account & Cloud Sync**: Official Nuvio backend authentication, multi-profile support, and automatic Watch Progress / Watched / Addon / Theme synchronization.
- **Addons & Metadata**: Full Stremio-compatible addon support, Catalogs, Continue Watching, Search, Library, Trakt, Simkl, MDBList, TMDB, IntroDB skip segments, and Watch Party.
- **Native Subtitles & Styling**: Built-in ASS/SSA/SRT rendering via `libmpv`/`libass` with full font, size, color, outline, and offset customization.
- **Themes & Appearance**: All Nuvio themes, AMOLED black mode, custom card styles, and navigation bar options.

### PC-Specific Enhancements
- **Anime4K v4.0.1 GPU Upscaling** (`desktop-assets/shaders/anime4k/`):
  - All **12 active presets** (`Mode A/B/C` and `Mode A+A/B+B/C+C`) across **High-End (HQ)** and **Low-End (Fast)** shader tiers.
  - **Auto-Enable for Anime** option and live **in-player HUD pill** + `Ctrl+0..6` hotkeys.
- **Native Windows WASAPI Audio Passthrough**:
  - **WASAPI Exclusive Mode** for bit-perfect hardware output bypassing the Windows audio mixer.
  - **Passthrough All Audio Formats** or per-codec toggles for **AC3**, **E-AC3**, **DTS**, **DTS-HD MA / DTS:X**, and **Dolby TrueHD / Atmos** (with lossless PCM for FLAC/AAC).
  - Live **WASAPI output device** enumeration and switching inside Settings and the player HUD.
- **PC-Native Player Controls & Keyboard Shortcuts**:
  - **Click anywhere** on the video to play/pause (`0ms` delay), **double-click** to toggle borderless fullscreen, and **move the mouse** to wake controls.
  - Inline **Mute button + Volume slider** and **Fullscreen toggle button** right on the player control bar.

| Shortcut | Action |
|---|---|
| `Space` / `K` | Play / Pause |
| `Left` / `J` | Seek backward `10s` (`Shift` for `30s`) |
| `Right` / `L` | Seek forward `10s` (`Shift` for `30s`) |
| `Up` / `Down` | Volume `±5%` |
| `M` | Mute / Unmute |
| `F` / `F11` | Toggle instant Win32 borderless fullscreen |
| `Esc` | Exit fullscreen, close active panel, or exit player |
| `Ctrl + 0` | Turn Anime4K Off |
| `Ctrl + 1..6` | Switch Anime4K presets (`A`, `B`, `C`, `A+A`, `B+B`, `C+C`) |

- **Instant Win32 Borderless Fullscreen & Dark Window Chrome**:
  - Implemented via JNA (`User32` / `Dwmapi`) stripping windowed styles and snapping to `rcMonitor` bounds — no exclusive-fullscreen monitor blackout.
- **Desktop Display Scaling & High-Resolution Artwork**:
  - Configurable **Desktop UI Scale** (`100%`–`140%`, default `120%`) in **Settings → Appearance → Display**.
  - Widescreen desktop hero proportions and `1920×1080` decoded TMDB `/original/` & Metahub `/large/` hero/detail backdrops.
- **Low-RAM & Smooth Performance Architecture**:
  - Standalone `jpackage` GUI executable (`NuvioA4k.exe`, **no terminal window**) using ~485 MB RAM at idle/browsing (`-Xmx512m` G1GC with periodic heap uncommit, `72 MB` Coil RAM cache, double-buffered zero-GC `libmpv` OpenGL renderer, disabled desktop per-frame Haze blur, and IPv4-first DNS).
- **GitHub Releases Auto-Updater & Dual Version Info**:
  - Checks `K-Anudeep/NuvioA4k-Windows` GitHub Releases automatically (or via **Settings → System → About → Check for updates**), downloads the portable ZIP with progress, and updates `NuvioA4k.exe` in-place while preserving your `NuvioA4k\data\` folder.
  - **Settings → System → About** displays both the **NuvioA4k - Windows** version and the **Original NuvioMobile Build** version.

---

## Portable Windows Release

1. Download **`NuvioA4k-Windows-Portable-x64.zip`** from the GitHub Releases page.
2. Extract the `NuvioA4k` folder anywhere on your PC.
3. Run **`NuvioA4k.exe`** (no installer, no Java installation, and no terminal window required).
4. All preferences, caches, and downloads stay portable inside `NuvioA4k\data\` right next to `NuvioA4k.exe`.

---

## What Was Built in This Port

- **Desktop Platform Layer (`composeApp/src/desktopMain/`)**:
  - Implemented all desktop `actual` bindings for storage (`DesktopAppPaths`, atomic `DesktopKeyValueStore`), networking (`OkHttp` + `DesktopIPv4FirstDns`), audio/video playback (`LibMpv` JNA bindings, `DesktopMpvRenderer`, `DesktopAnime4k`, `DesktopAudioPassthrough`), Win32 windowing (`DesktopAppFullscreen`), and display scaling (`DesktopDisplaySettings`).
- **Standalone Build & Portable Packaging**:
  - Configured `composeApp/build.gradle.kts` for standalone `jvm("desktop")` (Java 21, zero Android SDK required) with `syncDesktopRuntime`.
  - Added `build.cmd`, silent `run.cmd` (`javaw.exe`), `test.cmd`, and `package-portable.cmd` (`jlink` + `jpackage` GUI app-image + ZIP release).

---

## Build & Package from Source (Windows)

### Prerequisites
- **JDK 21** placed at `.toolchain\jdk` (or on `JAVA_HOME`).
- **`local.properties`** in the repo root with your Nuvio Supabase configuration (`NUVIO_SUPABASE_URL` and `NUVIO_SUPABASE_ANON_KEY`).
- **`libmpv-2.dll`** (x86_64 Windows build from [shinchiro/mpv-winbuild-cmake](https://github.com/shinchiro/mpv-winbuild-cmake/releases)) placed at `desktop-assets\libmpv\libmpv-2.dll`.

### Commands

```cmd
:: Build and sync runtime JARs into runtime-dist\lib
.\build.cmd

:: Launch Nuvio silently (no terminal window)
.\run.cmd

:: Run desktop unit tests
.\test.cmd --tests "com.nuvio.app.DesktopPcFeaturesTest"

:: Package portable GUI release (release\NuvioA4k\NuvioA4k.exe + release\NuvioA4k-Windows-Portable-x64.zip)
.\package-portable.cmd
```

---

## Credits & License

- Upstream app: [NuvioMedia/NuvioMobile](https://github.com/NuvioMedia/NuvioMobile)
- Desktop reference: [NuvioMedia/NuvioDesktop](https://github.com/NuvioMedia/NuvioDesktop)
- Anime4K shaders: [bloc97/Anime4K](https://github.com/bloc97/Anime4K)
- Windows `libmpv`: [shinchiro/mpv-winbuild-cmake](https://github.com/shinchiro/mpv-winbuild-cmake)

Licensed under [GNU General Public License v3.0](./LICENSE).
