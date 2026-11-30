> [!WARNING]
> **Personal Project Disclaimer:** This project was built around my personal use case of combining **Anime4K GPU upscaling** and **Surround Sound Audio Passthrough** with the **Nuvio Mobile** experience on Desktop (**Windows & Linux**) for my own needs. Not all features from Nuvio Mobile have been tested, some functionality may be incomplete or unstable, and updates might also be rare.

> [DISCLAIMER]
> Gemini AI has been used for this project.

<div align="center">

  <img src="https://nuvio.tv/assets/nuvio-app-logo-wordmark.webp" alt="Nuvio" width="320" />

  <h1>NuvioA4k - An Anime4k version of Nuvio</h1>

  <p>
    A custom (attempt at) 1:1 Desktop PC port (<strong>Windows &amp; Linux</strong>) of <strong><a href="https://github.com/NuvioMedia/NuvioMobile">NuvioMobile</a></strong> built with Kotlin Multiplatform &amp; Compose Multiplatform, enhanced for desktop with <strong>libmpv</strong>, <strong>Anime4K v4.0.1 GPU upscaling</strong>, <strong>bitstream audio passthrough</strong> (WASAPI on Windows, PipeWire/PulseAudio/ALSA on Linux), and standalone releases (<strong>Portable Windows ZIP</strong> &amp; <strong>Linux AppImage</strong>).
  </p>

</div>

---

## Features

### Full Nuvio Mobile Parity
- **Account & Cloud Sync**: Official Nuvio backend authentication, multi-profile support, and automatic Watch Progress / Watched / Addon / Theme synchronization.
- **Addons & Metadata**: Full Stremio-compatible addon support, Catalogs, Continue Watching, Search, Library, Trakt, Simkl, MDBList, TMDB, IntroDB skip segments, and Watch Party.
- **In-UI Tracking Setup**: Configure Trakt, Simkl, and MDBList API keys directly inside **Settings → Tracking** without editing build files.
- **Native Subtitles & Styling**: Built-in ASS/SSA/SRT rendering via `libmpv`/`libass` with full font, size, color, outline, and offset customization.
- **Themes & Appearance**: All Nuvio themes, AMOLED black mode, custom card styles, and navigation bar options.

### PC-Specific Enhancements
- **Anime4K v4.0.1 GPU Upscaling** (`desktop-assets/shaders/anime4k/`):
  - All **12 active presets** (`Mode A/B/C` and `Mode A+A/B+B/C+C`) across **High-End (HQ)** and **Low-End (Fast)** shader tiers.
  - **Auto-Enable for Anime** option and live **in-player HUD pill** + `Ctrl+0..6` hotkeys.
- **Desktop Audio Bitstream Passthrough (Windows WASAPI & Linux PipeWire/PulseAudio/ALSA)**:
  - **WASAPI Exclusive Mode** (Windows) for bit-perfect hardware output bypassing the Windows audio mixer.
  - **Passthrough All Audio Formats** or per-codec toggles for **AC3**, **E-AC3**, **DTS**, **DTS-HD MA / DTS:X**, and **Dolby TrueHD / Atmos** (with lossless PCM for FLAC/AAC).
  - Live **audio output device** enumeration and switching inside Settings and the player HUD.
- **PC-Native Player Controls & Keyboard Shortcuts**:
  - **Click anywhere** on the video to play/pause (`0ms` delay), **double-click** to toggle fullscreen, and **move the mouse** to wake controls (auto-hides UI and cursor after `5s` of inactivity).
  - Inline **Mute button + Volume slider** and **Fullscreen toggle button** right on the player control bar.

| Shortcut | Action |
|---|---|
| `Space` / `K` | Play / Pause |
| `Left` / `J` | Seek backward `10s` (`Shift` for `30s`) |
| `Right` / `L` | Seek forward `10s` (`Shift` for `30s`) |
| `Up` / `Down` | Volume `±5%` |
| `M` | Mute / Unmute |
| `F` / `F11` | Toggle fullscreen (Win32 borderless on Windows / native fullscreen on Linux) |
| `Esc` | Exit fullscreen, close active panel, or exit player |
| `Ctrl + 0` | Turn Anime4K Off |
| `Ctrl + 1..6` | Switch Anime4K presets (`A`, `B`, `C`, `A+A`, `B+B`, `C+C`) |
| `Ctrl + 1..4` / `Ctrl + K` | Switch tabs (`Home`, `Search`, `Library`, `Settings`) / Quick Search (when browsing) |

- **Desktop Display Scaling & High-Resolution Artwork**:
  - Configurable **Desktop UI Scale** (`100%`–`140%`, default `120%`) in **Settings → Appearance → Display**.
  - Widescreen desktop hero proportions and `1920×1080` decoded TMDB `/original/` & Metahub `/large/` hero/detail backdrops.
- **Low-RAM & Smooth Performance Architecture**:
  - Double-buffered async OpenGL PBO `libmpv` renderer, zero-recomposition video canvas, G1GC with concurrent periodic heap uncommit, AppCDS support, `72 MB` Coil RAM cache, disabled desktop per-frame Haze blur, and IPv4-first DNS.
- **GitHub Releases Auto-Updater & Dual Version Info**:
  - Checks `K-Anudeep/NuvioA4k` GitHub Releases automatically (or via **Settings → System → About → Check for updates**) and downloads the matching **Windows Portable ZIP** or **Linux AppImage** in-place while preserving your data.
  - **Settings → System → About** displays both the **NuvioA4k** version and the **Original NuvioMobile Build** version.

---

## Releases (Windows & Linux)

### Windows (Portable ZIP)
1. Download **`NuvioA4k-Windows-Portable-x64-v<version>.zip`** from the [GitHub Releases](https://github.com/K-Anudeep/NuvioA4k/releases) page.
2. Extract the `NuvioA4k` folder anywhere on your PC.
3. Run **`NuvioA4k.exe`** (no installer, no Java installation, and no terminal window required).
4. All preferences, caches, and downloads stay portable inside `NuvioA4k\data\` right next to `NuvioA4k.exe`.

### Linux (AppImage)
1. Download **`NuvioA4k-Linux-x64-v<version>.AppImage`** from the [GitHub Releases](https://github.com/K-Anudeep/NuvioA4k/releases) page.
2. Ensure `libmpv` is installed on your distro (e.g., `sudo apt install libmpv2` on Ubuntu/Debian, or `mpv` on Arch/Fedora).
3. Make it executable and launch:
   ```bash
   chmod +x NuvioA4k-Linux-x64-v<version>.AppImage
   ./NuvioA4k-Linux-x64-v<version>.AppImage
   ```
4. User data and caches follow XDG directories (`~/.local/share/NuvioA4k` and `~/.cache/NuvioA4k`).

---

## Build & Package from Source

### Windows
- **Prerequisites**: **JDK 21** at `.toolchain\jdk` (or `JAVA_HOME`), `local.properties` with `NUVIO_SUPABASE_URL` & `NUVIO_SUPABASE_ANON_KEY`, and `libmpv-2.dll` from [shinchiro/mpv-winbuild-cmake](https://github.com/shinchiro/mpv-winbuild-cmake/releases) at `desktop-assets\libmpv\libmpv-2.dll`.
```cmd
:: Build and sync runtime JARs into runtime-dist\lib
.\build.cmd

:: Launch NuvioA4k silently (no terminal window)
.\run.cmd

:: Run desktop unit tests
.\test.cmd --tests "com.nuvio.app.DesktopPcFeaturesTest"

:: Package portable GUI release (release\NuvioA4k\NuvioA4k.exe + release\NuvioA4k-Windows-Portable-x64-v<version>.zip)
.\package-portable.cmd
```

### Linux
- **Prerequisites**: **JDK 21**, `libmpv2` (`libmpv.so.2`), and `local.properties` with your Supabase keys.
```bash
# Run desktop unit tests
./gradlew :composeApp:desktopTest --tests "com.nuvio.app.DesktopPcFeaturesTest"

# Package Linux AppImage (release/NuvioA4k-Linux-x64-v<version>.AppImage)
bash package-appimage.sh
```

---

## Credits & License

- Upstream app: [NuvioMedia/NuvioMobile](https://github.com/NuvioMedia/NuvioMobile)
- Desktop reference: [NuvioMedia/NuvioDesktop](https://github.com/NuvioMedia/NuvioDesktop)
- Anime4K shaders: [bloc97/Anime4K](https://github.com/bloc97/Anime4K)
- Windows `libmpv`: [shinchiro/mpv-winbuild-cmake](https://github.com/shinchiro/mpv-winbuild-cmake)

Licensed under [GNU General Public License v3.0](./LICENSE).
