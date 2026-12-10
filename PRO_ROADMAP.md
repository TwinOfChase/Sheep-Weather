# Sheep Weather Pro — Remix Blueprint & Build Specification

> **Purpose:** This file carries all confirmed product, design, and technical decisions into your remixed **Sheep Weather Pro** project so generation can start immediately without re-asking setup questions.  
> **Note:** This blueprint does not alter the standard **Sheep Weather** app in the original workspace.

---

## 1. Side-by-Side Identity & Separation (Must Apply First in Remixed Project)

To ensure **Sheep Weather** and **Sheep Weather Pro** install and run **side by side** on the same Android phone, foldable, or tablet with separate data, widgets, notifications, and launcher icons:

1. **New Unique `applicationId`** (in `app/build.gradle.kts`):
   - Replace `com.aistudio.sheepweather.kzyxwl` with a unique Pro package ID (e.g., `com.aistudio.sheepweatherpro.<random>`).
   - Keep `namespace = "com.example"` unchanged so existing packages and `R` references stay intact.
2. **App Name & Platform Metadata**:
   - `app/src/main/res/values/strings.xml` → `Sheep Weather Pro` (or `Sheep Pro` if short launcher label preferred—keep full title `"Sheep Weather Pro"` inside splash/settings).
   - `settings.gradle.kts` → `rootProject.name = "Sheep Weather Pro"`.
   - `metadata.json` → update `"name": "Sheep Weather Pro"` and Pro description (preserve `majorCapabilities`).
   - Brand / Copyright: **Pine Software Design Aotearoa**.
3. **Updater & Version Reset**:
   - Update `AppUpdateManager` repo target to the dedicated Pro repo (e.g., `TwinOfChase/Sheep-Weather-Pro` / `SheepWeatherPro-v1.0.0.apk`, or prompt user once they create the Pro GitHub repo) and start Pro versioning cleanly (e.g., `v1.0.0` or `v3.0.0 Pro`).
4. **Obsidian Dark & Gold Pro Sheep Launcher Icon**:
   - Generate a distinctive custom adaptive launcher icon (`app-icon-generation` skill):
     - Background pinned solid **Obsidian Dark (`#0B0E14`)**.
     - Foreground: cute sheep mascot with **Warm Burnished Gold (`#F59E0B` / `#FDE68A`)** accents / subtle Pro crest or golden fleece highlights so it stands out unmistakably beside the sky-blue standard Sheep Weather icon.
   - Replace both adaptive layers and all 5 density mipmaps (`mdpi`–`xxxhdpi`), plus update the optional seasonal/alternate icon aliases if retained.

---

## 2. Core Pro Features & UX Architecture

### A. Theme Studio (Selectable Themes)
- **Obsidian & Gold (Pro Default)**: Deep carbon-obsidian canvas (`#0B0E14`), elevated graphite cards (`#141923`), hairline gold borders (`#F59E0B` subtle alpha), warm ivory text, and amber-gold metric highlights.
- **Additional Built-In Themes**:
  - **Alpine Aotearoa**: Deep slate & pounamu emerald (`#10B981`).
  - **Nordic Frost**: Crisp glacier light surfaces & ice-blue accents (`#38BDF8`).
  - **Classic Sky**: Classic Sheep Weather blue daylight/midnight theme.
  - **Christmas Seasonal**: Pōhutukawa crimson, deep pine green, and warm gold (with Santa-hat & scarf cartoon sheep).
- **Centralized Palette**: Route all cards, charts, radar overlays, splash screen, navigation rail/drawer, and widget previews through `LocalSheepWeatherPalette` + `Theme.kt`.

### B. Refined Multi-Pane Tablet & Foldable Layout (Up to 10.4"+)
- **Phones (`Compact`)**: Clean bottom navigation / slide-out menu across **Today**, **Radar**, **Deep-Dive**, and **Pro Hub / Settings**.
- **Tablets & Unfolded Foldables (`Medium` / `Expanded`)**:
  - Replace stretched single-column scrolling with a **persistent `NavigationRail`** and a **2-Pane / Asymmetric Bento Dashboard**:
    - **Left Anchor Pane**: Edge-to-edge Sheep backdrop + Hero Temperature & Layers/Outfit card + Quick Metrics grid.
    - **Right Supporting Pane**: Interactive **Live Radar Preview** card, **Hourly Strip**, **AI Overview**, and **Extended Daily Forecast** side by side.
  - Preserve full readability, touch targets (`>= 48.dp`), and clean proportions across screen sizes.

### C. Live Interactive Weather Radar
- Dedicated **Radar** screen + compact preview card on the dashboard.
- Powered by public **RainViewer** radar tiles overlaid onto clean dark/light map tiles (plus Open-Meteo wind/cloud/pressure data).
- Controls:
  - **Play / Pause** timeline scrubber (past 2 hours → live → forecast).
  - Layer selector chips: **Precipitation**, **Wind**, **Clouds**.
  - **Center on City** action & zoom/pan gestures.

### D. Extended Deep-Dive (72–120 Hours)
- Upgrade Open-Meteo query (`forecast_days=14`, plus hourly `dew_point_2m`, `pressure_msl`, `wind_gusts_10m`, `visibility`).
- Expand Deep-Dive from 48h to **72–120 hours** with:
  - **Day-Jump Pills** (*Today*, *Tomorrow*, *Day 3*, *Day 4*, *Day 5*) for instant scrolling.
  - **Visual Trend Sparkline / Graph** above the hourly breakdown.
  - Metric selector chips: **Temperature**, **Rain (mm & %)**, **Wind & Gusts**, **Humidity & Dew Point**, **Pressure (hPa)**, **UV Index**, **Cloud Cover & Visibility**.

### E. Customizable Widgets & Smart Notifications
- **Pro Widget Studio**:
  - Live interactive preview with 4 selectable presets (*Obsidian Gold Glass*, *Frosted Light*, *Compact Radar/Hourly*, *Classic Minimal*).
  - Customizable opacity slider, corner roundness, and toggleable Layers / Next-Rain summary line.
- **Smart Notification Rules**:
  - Keep **Morning Summary Notifications** (custom time, current temp + condition + daily high/low).
  - Add configurable Pro alert rules with thresholds & quiet hours: **Rain Starting Soon**, **High Wind / Gusts**, **Frost Warning**, and **High UV**.

### F. Extensible Pro Architecture
- Organize **Radar**, **Extended Deep-Dive**, **Theme Studio**, **Widget Studio**, and **Smart Alerts** as cleanly separated feature modules/screens inside the app shell so future weather-app discoveries (e.g., AQI, Pollen, Moon/Tides, Lightning Tracker) plug in effortlessly.

---

## 3. Quick Start Prompt After Remixing

Once you open your remixed project, paste this into the chat:

> **"Read `PRO_ROADMAP.md` in the root folder and transform this remixed workspace into Sheep Weather Pro with a unique `applicationId`, the Obsidian & Gold Pro sheep icon, Theme Studio, Live Weather Radar, 72–120h Extended Deep-Dive, refined multi-pane tablet layout, customizable Pro widgets, and smart notifications."**
