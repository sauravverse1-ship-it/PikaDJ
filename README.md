<div align="center">
  <h1>PikaDJ</h1>
  <p><strong>AI Auto-DJ Party Mixer &amp; Dual-Deck Web Audio Studio powered by PikaMusic's Liquid Glass Design &amp; InnerTube Backend</strong></p>

  <p>
    <a href="https://github.com/sauravverse1-ship-it/PikaDJ/releases">
      <img src="https://img.shields.io/github/v/release/sauravverse1-ship-it/PikaDJ?style=for-the-badge&color=FA2D48&logo=android&logoColor=white" alt="Latest Release" />
    </a>
    <a href="https://github.com/sauravverse1-ship-it/PikaDJ/actions">
      <img src="https://img.shields.io/github/actions/workflow/status/sauravverse1-ship-it/PikaDJ/build.yml?style=for-the-badge&label=APK%20Build&logo=githubactions&logoColor=white" alt="APK Build Status" />
    </a>
    <a href="https://github.com/sauravverse1-ship-it/PikaDJ/blob/main/LICENSE">
      <img src="https://img.shields.io/badge/License-GPL--3.0-1C1C1E?style=for-the-badge" alt="GPL-3.0 License" />
    </a>
  </p>
</div>

---

## Overview

**PikaDJ** combines **NAUX**-style autonomous party DJ mixing with **PikaMusic**'s signature Apple-inspired Liquid Glass interface, `AppleTokens` / `AppleColors` adaptive album-art tinting, and InnerTube music catalog backend — available both as a **Node.js + React Web Studio** and as a standalone **Android APK**.

## Features

- **PikaMusic Liquid Glass Interface**:
  - `AppleTokens` palette (`#FA2D48` accent, `#121212` soft obsidian canvas, `Plus Jakarta Sans`, frosted `backdrop-filter` capsules, and `AppleColors` dynamic album-cover gradient extraction).
  - Full-bleed dissolving **Now Playing** screen with **Song | Dual Deck | Party TV** switcher, Hook-highlighted scrub bar, bitrate badge, Star favorites, and live InnerTube lyrics.
  - 5-tab Liquid Glass bottom dock: **Home**, **Radio**, **Library**, **Explore** (Moods & Genres), and **Search** (live suggestions + filters).
- **NAUX-Style AI Party Mode**:
  - **Multi-Language & Energy Builder**: Mix across Hindi, Punjabi, English, Desi Hip-Hop, Bollywood Retro, Bhojpuri, Tamil, Sufi, Romantic, and EDM with *Warming Up*, *Peak*, and *Only Bangers* energy presets.
  - **Jump to Hook (Best Part)**: Automatically detects high-energy chorus windows and cues incoming tracks straight into the drop.
  - **Party TV Visualizer**: Beat-reactive FFT spectrum canvas for living-room TVs and projectors.
- **Dual-Deck Web Audio DJ Engine**:
  - Independent **Deck A** & **Deck B** with **3-Band EQ** (`HIGH` / `MID` / `LOW`), **Sweep Filter** (`LPF` / `HPF`), equal-power crossfader, tempo sync, and synthesized Reverb & Delay FX sends.
  - PikaMusic transition DSP modes: `Reverb Bloom`, `Delay Blend`, `Echo Freeze`, `Tape Stop`, and `Transparent`.
- **Listen Together Party Rooms**:
  - WebSocket rooms with 6-character join codes, live host playback sync, guest track requests/upvotes, and crowd energy voting.
- **Standalone Android APK**:
  - Embedded Kotlin `LocalDjServer` (`android/app/src/main/java/com/pikadj/app/LocalDjServer.kt`) with 256 KiB bounded chunked Range streaming so InnerTube audio streams play natively inside the APK without any external server.

## Project Structure

| Path | Description |
| --- | --- |
| `src/` | React + TypeScript Liquid Glass UI, `AppleColors` theme engine, Web Audio `DjAudioEngine`, BPM/Key/Hook `TrackAnalyzer`, and `DjMixPlanner` |
| `server/src/` | Node.js + Express InnerTube backend (`innertube.ts`), 256 KiB chunked Range stream proxy (`index.ts`), and WebSocket party rooms (`rooms.ts`) |
| `android/` | Standalone Android Gradle project (`MainActivity.kt` + `LocalDjServer.kt`) bundling `dist/` for APK releases |
| `.github/workflows/build.yml` | CI/CD workflow building the web bundle, compiling the signed Android APK, and publishing GitHub Releases |

## Quick Start (Web & Local Server)

```bash
npm install
npm run build
npm start
```

Open `http://127.0.0.1:3000` in your browser, or run in development mode (`Vite` on `:5173`, `Express` on `:3000`):

```bash
npm run dev
```

## Download Android APK

Download the latest signed APK from the [**Releases**](https://github.com/sauravverse1-ship-it/PikaDJ/releases) page.

## License

Licensed under the [GNU General Public License v3.0](LICENSE), aligned with [PikaMusic](https://github.com/sauravverse1-ship-it/PikaMusic).
