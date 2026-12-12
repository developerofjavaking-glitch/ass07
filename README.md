<div align="center">

<img src="app/src/main/res/drawable/img_studio_banner.jpg" alt="RAIGEN AudixFF Studio Banner" width="100%" />

# RAIGEN AudixFF

**Classic-Premium Real-Time Voice Changer, Soundboard & Shizuku/Root Audio Studio**

[![Platform](https://img.shields.io/badge/Android-SDK%2026%E2%80%9336-6DD58C?style=for-the-badge&logo=android&logoColor=0E1015)](https://developer.android.com)
[![UI](https://img.shields.io/badge/Jetpack%20Compose-Material%203-A8C7FA?style=for-the-badge&logo=jetpackcompose&logoColor=0E1015)](https://developer.android.com/jetpack/compose)
[![Package](https://img.shields.io/badge/Package-raigen.audiovoicechanger.backgrod-1F2430?style=for-the-badge)](#)
[![Build](https://img.shields.io/badge/CI-GitHub%20Actions-A8C7FA?style=for-the-badge&logo=githubactions&logoColor=0E1015)](.github/workflows/build.yml)

<img src="https://readme-typing-svg.demolab.com?font=Space+Grotesk&weight=600&size=18&pause=1200&color=A8C7FA&center=true&vCenter=true&width=640&lines=Real-Time+48kHz+STFT+Formant+Voice+Morphing;Shizuku+Non-Root+%26+Magisk%2FKernelSU+Root+Bridge;Floating+Overlay+Bubble+%26+Offline+Soundboard+FX" alt="Animated Feature Highlights" />

</div>

---

## Features

| Module | Highlights |
| :--- | :--- |
| **Voice Morph Studio** | 10 real-time presets (`Normal`, `Female`, `Sweet Girl`, `Mature Girl`, `Child`, `Anime Girl`, `Deep Male`, `Monster`, `Robot`, `Army Radio`) powered by a 48 kHz STFT `FormantVoiceProcessor`, biquad filters, ring modulator, echo buffer, and live spectrum visualizer. |
| **Live DSP Tuner** | Fine-tune Pitch (`-12` to `+12 st`), Formant (`-8` to `+8 st`), High-Pass Filter, Bass Warmth, Softness, Echo Mix, Drive, Ring Modulator, Output Gain, Walkie-Talkie Bandpass, and Ear Monitor routing. |
| **Audio Studio Deck** | Scans local `MediaStore` audio or imports files via zero-permission SAF picker, includes seekable player dock, loop toggle, and 4 EQ boost modes (`Normal`, `Bass+`, `DJ Club`, `Max Loud`). |
| **Soundboard Clips** | Instant gaming & meme cues with synthesized offline fallback + local clip import, rename, delete, likes, and favorites. |
| **Web & Offline UX** | Embedded YouTube / web audio deck with Desktop mode toggle and an animated radar-pulse **No Internet** view when offline. |
| **Shizuku & Root Wizard** | Interactive 4-step Shizuku setup & AIDL `UserService` binding alongside Magisk / KernelSU / APatch `su` probe and Priv-App module installer. |
| **Floating Overlay** | Foreground `OverlayService` providing a draggable floating bubble and quick-switch preset panel over games. |

---

## Shizuku & Root Setup

### Option A: Shizuku (No Root Required)
1. Install **Shizuku** (`moe.shizuku.privileged.api`).
2. Start the Shizuku service via **Wireless Debugging** (Android 11+) or **ADB**:
   ```bash
   adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh
   ```
3. Open **RAIGEN AudixFF -> Setup** tab, tap **Authorize**, and allow the Shizuku prompt.
4. Tap **Bind Service** to verify the privileged `IShizukuAudioService` UID.

### Option B: Root (Magisk / KernelSU / APatch)
1. Grant Superuser permission to `raigen.audiovoicechanger.backgrod`.
2. Open **Setup -> Root & Module Studio** and tap **Probe** to verify `UID 0`.
3. Optionally tap **Install Module** to stage the `/data/adb/modules_update/audixff` priv-app audio routing module, then reboot.

---

## Project Structure

```text
├── .github/workflows/build.yml                 # Automated Debug & Release APK workflow
├── gradle/libs.versions.toml                   # Centralized dependency catalog
├── app/
│   ├── build.gradle.kts                        # Application ID: raigen.audiovoicechanger.backgrod
│   ├── proguard-rules.pro                      # Keep rules for Shizuku & RootInjector
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── aidl/raigen/audiovoicechanger/backgrod/IShizukuAudioService.aidl
│       ├── java/raigen/audiovoicechanger/backgrod/
│       │   ├── MainActivity.kt                 # Edge-to-edge Compose shell & adaptive nav
│       │   ├── audio/AudioEngineManager.kt     # Player, EQ, mic monitor & soundboard
│       │   ├── dsp/AudioDsp.kt                 # FastFFT, Biquad & FormantVoiceProcessor
│       │   ├── engine/                         # ShizukuBridge, RootManager & InjectionController
│       │   ├── model/AudioModels.kt            # Presets, clips & backend state models
│       │   ├── network/ConnectivityObserver.kt # Live ConnectivityManager observer
│       │   ├── service/OverlayService.kt       # Floating studio bubble & panel
│       │   └── ui/
│       │       ├── AudixViewModel.kt           # Lifecycle-aware state coordinator
│       │       ├── components/AnimatedVisuals.kt # Spectrum, No-Internet & Splash animations
│       │       ├── screens/                    # Voice, Audio, Clips, Web & Setup screens
│       │       └── theme/                      # Color, Type (Space Grotesk/Jakarta/Mono), Theme
│       └── res/
│           ├── drawable/                       # Generated studio banners & adaptive icon foreground
│           ├── font/                           # Local Space Grotesk, Plus Jakarta Sans & JetBrains Mono
│           └── mipmap-*/                       # Custom adaptive & round launcher icons
```

---

## Building from Source (Local & GitHub Actions)

### GitHub Actions
Push this repository to GitHub on `main` or trigger **Actions -> Build RAIGEN AudixFF APK -> Run workflow** to automatically download both Debug and Release APKs from workflow artifacts.

### Local CLI
```bash
gradle assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`
