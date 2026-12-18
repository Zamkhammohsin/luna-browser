# Luna Browser

> **Android has no shortage of web browsers — yet almost all of them feel cluttered, bloated, or visually stuck in the past.**
> **Luna** was built to fix that: a calm, distraction-free, **matte smoked frosted-glass** browser powered by **Firefox's Gecko engine (`GeckoView`)**, engineered for **120Hz** fluidity, deep customization, and uncompromising privacy.

---

## Why Luna?

Most Android browsers force you to choose between:
- **Heavy, ad-ridden interfaces** covered in news feeds, shopping widgets, and promo banners, or
- **Barebones privacy wrappers** that sacrifice design, tab ergonomics, and extension support.

**Luna** takes a different approach:
- **Zen-inspired matte obsidian UI** (`#0E0E12` & `#000000` true AMOLED) with smoked translucent cards, crisp `1dp` hairline borders, and zero visual noise.
- **Full GeckoView engine** with real Firefox `.xpi` WebExtensions, Enhanced Tracking Protection, DNS-over-HTTPS, and clean OAuth/Google Sign-In popup handling.
- **Built for daily drivers & power users** — from customizable Anurati start-page widgets and Chrome-style tab previews to an encrypted password vault, offline Office/PDF viewer, live system telemetry HUD, and in-app remote updates.

---

## Live Screenshots (Pixel 8)

<table>
  <tr>
    <td align="center"><b>Start Page &amp; Anurati Widget</b></td>
    <td align="center"><b>Live Telemetry HUD</b></td>
    <td align="center"><b>Tab Switcher &amp; Groups</b></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/home.png" width="240" alt="Luna Start Page" /></td>
    <td><img src="docs/screenshots/telemetry.png" width="240" alt="Luna Telemetry HUD" /></td>
    <td><img src="docs/screenshots/tabs.png" width="240" alt="Luna Tab Switcher" /></td>
  </tr>
  <tr>
    <td align="center"><b>Frosted Menu</b></td>
    <td align="center"><b>Appearance &amp; Live Preview</b></td>
    <td align="center"></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/menu.png" width="240" alt="Luna Menu" /></td>
    <td><img src="docs/screenshots/settings.png" width="240" alt="Luna Settings" /></td>
    <td></td>
  </tr>
</table>

---

## Key Features

### Design, Display & Sound
- **120Hz High-Refresh-Rate Support**: Automatically locks onto the highest refresh rate supported by your display.
- **Default & Frosted Glass Theme Modes** + **True AMOLED Black** across every screen, sheet, and dialog.
- **Configurable Address Bar Position**: Place the floating navigation pill at the **Bottom** or **Top** with 1:1 interactive horizontal tab-swipe gestures.
- **Landscape & Tablet Optimized**: Adaptive multi-column grids, constrained sheets, and compact toolbars for landscape phones and tablets.
- **Custom Wallpapers & Slideshows**: Real-time blur & dim sliders, saved wallpaper carousel, dynamic ambient palettes, and hourly/daily/weekly rotation.
- **Start Page Widgets & Favorites**: **Anurati**, **Zen**, **Layered**, **Classic**, **Stacked**, and **Compact** clock styles, custom `.ttf`/`.otf` font import (optionally app-wide), weather badge, and a customizable **Quick-Access Favorites** grid with Chrome-style inline URL prefill.
- **Tactile UI Sound Effects**: Optional low-latency `SoundPool` click/tab/toggle audio with adjustable volume.

### Tabs & Browsing
- **Four Tab Switcher Layouts**: **Grid**, **Chrome** (tall preview cards with favicon header), **Icons**, and **List**.
- **Drag-to-Reorder & Multi-Select**: Drag tabs to reorder, select multiple tabs to **Group**, **Pin**, or **Close**, or **Close All** at once (automatically opening a fresh tab).
- **Tab Groups**: Color-coded collapsible groups with one-tap close + Undo.
- **Extensions (Add-ons)**: Browse & install from Mozilla Add-ons (AMO) or sideload local `.xpi` files.

### Privacy & Security
- **Zero-Trace Privacy Mode**: Disable history logging, live search suggestions, and optionally wipe cookies & cache automatically on background/exit.
- **Incognito Mode**: `FLAG_SECURE` screen-capture protection in Android Recents, minimalist lunar-eclipse backdrop, and optional biometric lock for Incognito or individual locked tabs.
- **Encrypted Password Vault**: AES-256-GCM backed by Android Keystore with GeckoView autofill & save prompts, plus CSV/JSON/HTML import from other browsers.
- **Network Privacy**: Strict Tracking Protection, HTTPS-Only mode, Global Privacy Control (GPC), and DNS-over-HTTPS (Cloudflare, NextDNS, AdGuard, or Custom).

### Built-In Utilities
- **Downloads Manager**: Zen-style download starting/completion pill animations, live progress, Open, Share, Copy URL, Retry, and Delete.
- **Offline Document Viewer**: Open `.pdf` (PDF.js), `.docx` (`mammoth.js`), `.xlsx` (`SheetJS`), and `.pptx` (`JSZip`) offline, or hand off via Android's **Open With** / **Share**.
- **Live Telemetry HUD**: One-tap overlay showing RAM, CPU/GPU, live network up/down speeds & usage, battery stats, and total time spent in Luna.
- **In-App Updates**: Check for new releases, view version bumps & release notes, and download/install updates directly from Settings.

---

## Building from Source

```bash
gradle --no-daemon :app:assembleDebug
```

Requirements:
- JDK 17
- Android SDK (`compileSdk 37`, `minSdk 26`, `targetSdk 35`)
- Gradle `9.3.1`

---

<p align="center">Made by zam with love 💝</p>
