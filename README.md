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
- **Full Firefox Gecko engine (`GeckoView`)** with real Firefox `.xpi` WebExtensions, Enhanced Tracking Protection, DNS-over-HTTPS, and clean OAuth/Google Sign-In popup handling.
- **Broad Android Compatibility**: Supports **Android 8.0 (Oreo) through Android 17** (`minSdk 26`, `arm64-v8a`).

---

## Live Screenshots (Pixel 8)

### Frosted Glass + Custom Wallpaper
<table>
  <tr>
    <td align="center"><b>Start Page &amp; Compact Widget</b></td>
    <td align="center"><b>Tab Switcher (Frosted)</b></td>
    <td align="center"><b>Appearance &amp; Live Preview</b></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/home.png" width="240" alt="Luna Frosted Start Page" /></td>
    <td><img src="docs/screenshots/tabs.png" width="240" alt="Luna Frosted Tabs" /></td>
    <td><img src="docs/screenshots/settings.png" width="240" alt="Luna Frosted Settings" /></td>
  </tr>
</table>

### Default True AMOLED Black
<table>
  <tr>
    <td align="center"><b>Start Page (AMOLED)</b></td>
    <td align="center"><b>Live Telemetry HUD</b></td>
    <td align="center"><b>Tab Switcher (AMOLED)</b></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/amoled_home.png" width="240" alt="Luna AMOLED Start Page" /></td>
    <td><img src="docs/screenshots/amoled_telemetry.png" width="240" alt="Luna Telemetry HUD" /></td>
    <td><img src="docs/screenshots/amoled_tabs.png" width="240" alt="Luna AMOLED Tabs" /></td>
  </tr>
  <tr>
    <td align="center"><b>Menu</b></td>
    <td align="center"><b>Settings (AMOLED)</b></td>
    <td align="center"></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/amoled_menu.png" width="240" alt="Luna Menu" /></td>
    <td><img src="docs/screenshots/amoled_settings.png" width="240" alt="Luna Settings" /></td>
    <td></td>
  </tr>
</table>

---

## What Makes Luna Different

- **Interactive 1:1 Tab Swipe**: Swipe left or right on the navigation pill to preview and glide directly into adjacent tabs with live captured previews.
- **4 Tab Switcher Modes + Drag-to-Reorder**: Switch between **Grid**, **Chrome** (tall preview cards with favicon header), **Icons**, and **List**; drag tabs to reorder, multi-select to **Group / Pin / Close**, or **Close All** at once (auto-opens a fresh tab).
- **Color-Coded Tab Groups**: Organize tabs into collapsible groups with 6 matte color tags and one-tap close + Undo.
- **Live Wallpaper & Widget Studio**: Real-time blur & dim sliders, saved wallpaper carousel, hourly/daily/weekly slideshows, dynamic ambient palettes, 6 clock styles (**Anurati**, **Zen**, **Layered**, **Classic**, **Stacked**, **Compact**), custom `.ttf`/`.otf` fonts (with app-wide font toggle), and weather badge.
- **Offline Document & Office Viewer**: Open `.pdf` (PDF.js), `.docx` (`mammoth.js`), `.xlsx` (`SheetJS`), and `.pptx` (`JSZip`) completely offline in dark obsidian mode — no cloud uploads required.
- **Built-In Live Telemetry HUD**: One-tap top-right overlay showing RAM, CPU/GPU, real-time network up/down speeds & RX/TX usage, battery stats, and total time spent in Luna.
- **Zero-Trace Privacy Mode**: Browse in normal tabs without saving history or search suggestions, plus optional automatic cookie/cache wipe when leaving the app.
- **Encrypted Password Vault & Importer**: AES-256-GCM credential vault backed by Android Keystore with GeckoView autofill & save prompts, plus CSV/JSON/HTML import from other browsers.
- **Zen-Style Downloads Manager**: Animated download-starting pulse indicator, live progress, Open, Share, Copy URL, Retry, and Delete.
- **Tactile UI Sound Effects**: Optional low-latency `SoundPool` audio feedback with volume slider.
- **In-App Remote Updater**: Automatically notifies you on the top-right when a new release is available, showing version bumps, release dates, changelogs, and fast in-app APK updates.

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
